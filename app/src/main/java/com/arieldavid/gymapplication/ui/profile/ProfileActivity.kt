package com.arieldavid.gymapplication.ui.profile

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.arieldavid.gymapplication.AuthClass
import com.arieldavid.gymapplication.local.QrLocal.NetworkScanner
import com.arieldavid.gymapplication.local.QrLocal.SpringRepository
import com.arieldavid.gymapplication.local.database.DatabaseProvider
import com.arieldavid.gymapplication.local.entity.ClientEntity
import com.arieldavid.gymapplication.ui.PerfilRepository
import com.arieldavid.gymapplication.ui.colores.*
import com.arieldavid.gymapplication.ui.theme.ThemeManager
import com.arieldavid.gymapplication.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.CardMembership
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.border
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.sp

@Serializable
data class Cliente(

    @SerialName("id_clientes")
    val uuid: String,

    val nombre: String,
    val id_membresia: Int? = null,
    val numero_cliente: Int? = null,
    val email: String? = null,
    val id_entrenador: String? = null,
    val id_turno: Int? = null,
    val plan: String? = null,
    val entrenador: String? = null,
    val Payment: List<Payment> = emptyList(),
    val eliminado: Boolean = false
) {

}

@Serializable
data class Payment(
    val fecha_pago: String? = null,
    val fecha_sig_pago: String? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(navController: NavController) {

    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var perfil by remember {
        mutableStateOf<Cliente?>(null)
    }

    var loading by remember {
        mutableStateOf(true)
    }

    var errorCarga by remember {
        mutableStateOf(false)
    }

    // Se incrementa para reintentar la carga tras un error
    var reintento by remember {
        mutableIntStateOf(0)
    }


    val db = DatabaseProvider.getDatabase(context)
    val dao = db.clientDAO()


    LaunchedEffect(reintento) {

        loading = true
        errorCarga = false

        val prefs = context.getSharedPreferences(
            "auth",
            Context.MODE_PRIVATE
        )

        //////////////////////////////////////////////////////
        // 1. CARGAR ROOM SIEMPRE
        //////////////////////////////////////////////////////

        val local = withContext(Dispatchers.IO) {
            dao.getProfile()
        }

        if (local != null) {

            val planNombre = withContext(Dispatchers.IO) {
                db.MembresiaDAO()
                    .getAll()
                    .firstOrNull { it.id_membresia == local.idMembresia }
                    ?.nombre
            }

            val entrenadorNombre = withContext(Dispatchers.IO) {
                db.TrainersDAO()
                    .getAll()
                    .firstOrNull { it.id_entrenadores == local.idEntrenador }
                    ?.nombre
            }

            perfil = Cliente(
                uuid = local.uuid,
                nombre = local.nombre ?: "",
                id_membresia = local.idMembresia,
                numero_cliente = local.numeroCliente,
                email = local.email,
                id_entrenador = local.idEntrenador,
                id_turno = local.idTurno,
                plan = planNombre,
                entrenador = entrenadorNombre,
                Payment = listOf(
                    Payment(
                        fecha_sig_pago = local.fechaSigPago
                    )
                )
            )

            loading = false
        }

        //////////////////////////////////////////////////////
        // 2. TOKEN
        //////////////////////////////////////////////////////

        val token = AuthClass.getAccessToken(context)

        val userId = prefs.getString(
            "user_id",
            null
        )

        Log.d("PERFIL_DEBUG", "TOKEN: $token")
        Log.d("PERFIL_DEBUG", "USER: $userId")

        //////////////////////////////////////////////////////
        // 3. SIN INTERNET -> USAR ROOM
        //////////////////////////////////////////////////////

        if (token == null || userId == null) {

            if (perfil != null) {

                Log.d("PERFIL_DEBUG", "Modo offline")

                loading = false
                return@LaunchedEffect
            }

            errorCarga = true
            loading = false
            return@LaunchedEffect
        }

        //////////////////////////////////////////////////////
        // 4. SINCRONIZAR ONLINE
        //////////////////////////////////////////////////////

        try {

            val json =
                PerfilRepository.cargarPerfil(
                    token,
                    userId
                )

            Log.d(
                "PERFIL_DEBUG",
                "JSON: $json"
            )

            if (!json.isNullOrEmpty()) {

                val parsed =
                    Json {
                        ignoreUnknownKeys = true
                    }.decodeFromString<List<Cliente>>(json)

                val cliente =
                    parsed.firstOrNull()

                if (cliente != null) {

                    withContext(Dispatchers.IO) {

                        dao.deleteAll()

                        dao.insert(
                            ClientEntity(
                                uuid = cliente.uuid,
                                nombre = cliente.nombre,
                                idMembresia = cliente.id_membresia,
                                numeroCliente = cliente.numero_cliente,
                                email = cliente.email,
                                idEntrenador = cliente.id_entrenador,
                                idTurno = cliente.id_turno,
                                fechaSigPago =
                                cliente.Payment
                                    .firstOrNull()
                                    ?.fecha_sig_pago
                            )
                        )
                    }

                    // Resuelve el nombre del plan y del entrenador
                    // desde las tablas locales.
                    val planNombre = withContext(Dispatchers.IO) {
                        db.MembresiaDAO()
                            .getAll()
                            .firstOrNull { it.id_membresia == cliente.id_membresia }
                            ?.nombre
                    }

                    val entrenadorNombre = withContext(Dispatchers.IO) {
                        db.TrainersDAO()
                            .getAll()
                            .firstOrNull { it.id_entrenadores == cliente.id_entrenador }
                            ?.nombre
                    }

                    prefs.edit()
                        .putString(
                            "nombre",
                            cliente.nombre
                        )
                        .apply()

                    perfil = cliente.copy(
                        plan = planNombre,
                        entrenador = entrenadorNombre
                    )
                }
            }

        } catch (e: Exception) {

            Log.e(
                "PERFIL_DEBUG",
                "Error sincronizando: ${e.message}"
            )

            if (perfil == null) {
                errorCarga = true
            }
        

        } finally {

            loading = false
        }

        ///////////////////////////////////////////////////////
        // 5. REFRESCO LOCAL: SI EL CELULAR ESTA EN LA MISMA RED
        //    DEL GIMNASIO, EL ESCRITORIO TIENE LOS DATOS MAS FRESCOS
        //    (se actualiza solo cuando hay un cambio: plan, turno,
        //     entrenador, pago, etc.)
        ///////////////////////////////////////////////////////

        try {

            // OJO: el API local busca por id_clientes (no por user_id,
            // que es el UUID de auth de Supabase).
            val idClienteLocal = prefs.getString("id_clientes", null)
                ?: prefs.getString("linked_client_id", null)

            if (idClienteLocal != null &&
                NetworkScanner.asegurarServidor(context)
            ) {

                val cliLocal = withContext(Dispatchers.IO) {
                    SpringRepository.obtenerCliente(idClienteLocal)
                }

                if (cliLocal != null) {

                    val pagoLocal = withContext(Dispatchers.IO) {
                        SpringRepository.ultimoPago(idClienteLocal)
                    }

                    val idTurnoLocal =
                        idDesdeEnumTurno(cliLocal.optString("turno", ""))

                    Log.d(
                        "PERFIL_DEBUG",
                        "LOCAL: idCliente=$idClienteLocal"
                                + " turno='${cliLocal.optString("turno", "")}'"
                                + " -> idTurno=$idTurnoLocal"
                                + " entrenador=${cliLocal.optString("nombreEntrenador", "")}"
                    )

                    val fechaSig = pagoLocal
                        ?.optString("fecha_sig_pago", "")
                        ?.takeIf { it.isNotBlank() && it != "null" }

                    // Datos que ya tenía Room: sirven de respaldo para no
                    // borrar el turno/pago si el servidor no los mandó.
                    val roomActual = withContext(Dispatchers.IO) {
                        dao.getProfile()
                    }

                    val entity = ClientEntity(
                        uuid = cliLocal.optString(
                            "idClientes",
                            idClienteLocal
                        ),
                        nombre = cliLocal.optString("nombre", ""),
                        email = cliLocal
                            .optString("email", "")
                            .takeIf {
                                it.isNotBlank() && it != "null"
                            }
                            ?: roomActual?.email,
                        idMembresia = cliLocal
                            .optInt("id_membresia", -1)
                            .takeIf { it > 0 },
                        numeroCliente = cliLocal
                            .optInt("numeroCliente", -1)
                            .takeIf { it > 0 },
                        idEntrenador = cliLocal
                            .optString("id_entrenador", "")
                            .takeIf { it.isNotBlank() && it != "null" },
                        idTurno = idTurnoLocal ?: roomActual?.idTurno,
                        fechaSigPago = fechaSig
                            ?: roomActual?.fechaSigPago
                    )

                    withContext(Dispatchers.IO) {

                        dao.deleteAll()
                        dao.insert(entity)
                    }

                    // Mantener el saludo del Home al dia
                    if (!entity.nombre.isNullOrBlank()) {
                        prefs.edit()
                            .putString("nombre", entity.nombre)
                            .apply()
                    }

                    val planNombre = withContext(Dispatchers.IO) {
                        db.MembresiaDAO()
                            .getAll()
                            .firstOrNull {
                                it.id_membresia == entity.idMembresia
                            }
                            ?.nombre
                    } ?: cliLocal
                        .optString("nombreMembresia", "")
                        .takeIf { it.isNotBlank() && it != "null" }

                    val entrenadorNombre = withContext(Dispatchers.IO) {
                        db.TrainersDAO()
                            .getAll()
                            .firstOrNull {
                                it.id_entrenadores == entity.idEntrenador
                            }
                            ?.nombre
                    } ?: cliLocal
                        .optString("nombreEntrenador", "")
                        .takeIf { it.isNotBlank() && it != "null" }

                    perfil = Cliente(
                        uuid = entity.uuid,
                        nombre = entity.nombre ?: "",
                        id_membresia = entity.idMembresia,
                        numero_cliente = entity.numeroCliente,
                        email = entity.email,
                        id_entrenador = entity.idEntrenador,
                        id_turno = entity.idTurno,
                        plan = planNombre,
                        entrenador = entrenadorNombre,
                        Payment = listOf(
                            Payment(
                                fecha_sig_pago = entity.fechaSigPago
                            )
                        )
                    )

                    loading = false
                    errorCarga = false

                    Log.d(
                        "PERFIL_DEBUG",
                        "Perfil refrescado desde el servidor local"
                    )
                }
            }

        } catch (e: Exception) {

            Log.e(
                "PERFIL_DEBUG",
                "Refresco local no disponible: ${e.message}"
            )
        }
    }
    when {

        loading -> {

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MainBackground),
                contentAlignment = Alignment.Center
            ) {

                CircularProgressIndicator()
            }
        }

        errorCarga -> {

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MainBackground),
                contentAlignment = Alignment.Center
            ) {

                Column(horizontalAlignment = Alignment.CenterHorizontally) {

                    Text(
                        text = "No se pudo cargar tu perfil",
                        color = TextoPrincipal,
                        style = MaterialTheme.typography.titleMedium
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = {
                            reintento++
                        }
                    ) {

                        Text("Reintentar")
                    }
                }
            }
        }

        perfil != null -> {
            perfil?.let { cliente ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MainBackground)
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),

                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {

                        val iniciales = cliente.nombre.trim()
                            .split(Regex("\\s+"))
                            .filter { it.isNotBlank() }
                            .take(2)
                            .joinToString("") { it.first().uppercase() }

                        Surface(
                            modifier = Modifier
                                .size(110.dp)
                                .shadow(
                                    elevation = 12.dp,
                                    shape = CircleShape
                                )
                                .border(
                                    width = 3.dp,
                                    color = EstadoPagado.copy(alpha = 0.35f),
                                    shape = CircleShape
                                ),
                            shape = CircleShape,
                            color = EstadoPagado
                        ) {

                            Box(contentAlignment = Alignment.Center) {

                                if (iniciales.isBlank()) {

                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier
                                            .padding(24.dp)
                                            .fillMaxSize()
                                    )

                                } else {

                                    Text(
                                        text = iniciales,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Text(
                            text = cliente.nombre,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextoPrincipal
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        if (cliente.numero_cliente != null) {

                            Surface(
                                color = CardSelect,
                                shape = RoundedCornerShape(50)
                            ) {

                                Text(
                                    text = "Cliente #${cliente.numero_cliente}",
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(
                                        horizontal = 16.dp,
                                        vertical = 6.dp
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )

                            }
                        }

                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    MembershipCard(
                        cliente.Payment.firstOrNull()?.fecha_sig_pago ?: "-"
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    ProfileInfoCard(cliente)

                    Spacer(modifier = Modifier.height(20.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Cards
                        )
                    ) {

                        Column(
                            modifier = Modifier.padding(20.dp)
                        ) {

                            Text(
                                text = "Apariencia",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextoPrincipal
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "Elige el tema de la app",
                                color = TextoSecundario,
                                style = MaterialTheme.typography.bodySmall
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            SingleChoiceSegmentedButtonRow(
                                modifier = Modifier.fillMaxWidth()
                            ) {

                                SegmentedButton(
                                    selected = ThemeManager.mode == ThemeMode.SYSTEM,
                                    onClick = {
                                        ThemeManager.setMode(context, ThemeMode.SYSTEM)
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = 0,
                                        count = 3
                                    )
                                ) {

                                    Text("Sistema")
                                }

                                SegmentedButton(
                                    selected = ThemeManager.mode == ThemeMode.LIGHT,
                                    onClick = {
                                        ThemeManager.setMode(context, ThemeMode.LIGHT)
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = 1,
                                        count = 3
                                    )
                                ) {

                                    Text("Claro")
                                }

                                SegmentedButton(
                                    selected = ThemeManager.mode == ThemeMode.DARK,
                                    onClick = {
                                        ThemeManager.setMode(context, ThemeMode.DARK)
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = 2,
                                        count = 3
                                    )
                                ) {

                                    Text("Oscuro")
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    RecordatoriosPagoCard()

                    Spacer(modifier = Modifier.height(20.dp))

                    OutlinedButton(

                        onClick = {

                            scope.launch {

                                dao.deleteAll()

                                // La racha es de cada cliente: se borra con la sesión
                                db.entradaDAO().deleteAll()

                                val prefs = context.getSharedPreferences(
                                    "auth",
                                    Context.MODE_PRIVATE
                                )

                                // Se conserva el tema elegido aunque se borre la sesión
                                val temaActual = ThemeManager.mode

                                prefs.edit()
                                    .clear()
                                    .apply()

                                ThemeManager.setMode(context, temaActual)

                                navController.navigate("login") {
                                    popUpTo(0)
                                }
                            }
                        },

                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),

                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.error
                        ),

                        modifier = Modifier
                            .fillMaxWidth()
                            .height(55.dp)
                    ) {

                        Text(
                            "CERRAR SESIÓN",
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }

                }
            }
        }

    }

}

@Composable
fun MembershipCard(
    fechaPago: String
) {

    val hoy = java.time.LocalDate.now()

    val fecha = try {
        java.time.LocalDate.parse(fechaPago)
    } catch (e: Exception) {
        null
    }

    val diasRestantes = fecha?.let {
        java.time.temporal.ChronoUnit.DAYS.between(hoy, it)
    } ?: 999

    val cargando = fechaPago == "-"

    val colorEstado = when {

        diasRestantes < 0 -> Color(0xFFE5484D)

        diasRestantes <= 5 -> Color(0xFFF59E0B)

        else -> EstadoPagado
    }

    val colorAnimado by animateColorAsState(
        targetValue = colorEstado,
        label = "colorEstado"
    )

    val titulo = when {

        diasRestantes < 0 -> "Membresía vencida"

        diasRestantes <= 5 -> "Próxima a vencer"

        else -> "Membresía activa"
    }

    // Progreso dentro del ciclo mensual (aprox. 30 días)
    val progreso = when {

        cargando -> 0f

        diasRestantes < 0 -> 1f

        else -> ((30 - diasRestantes).coerceIn(0, 30)) / 30f
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Cards
        ),
        shape = RoundedCornerShape(20.dp)
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),

            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            if (cargando) {

                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = colorAnimado,
                    strokeWidth = 2.dp
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Consultando tu membresía...",
                    color = TextoSecundario,
                    style = MaterialTheme.typography.bodyMedium
                )

            } else {

                Surface(
                    color = colorAnimado.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(50)
                ) {

                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(colorAnimado, CircleShape)
                        )

                        Spacer(modifier = Modifier.width(7.dp))

                        Text(
                            text = titulo,
                            color = colorAnimado,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Próximo pago",
                color = TextoSecundario
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = if (cargando) "—" else formatDate(fechaPago),
                color = TextoPrincipal,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(14.dp))

            LinearProgressIndicator(
                progress = { progreso },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = colorAnimado,
                trackColor = colorAnimado.copy(alpha = 0.15f)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = when {

                    cargando -> "Membresía no sincronizada"

                    diasRestantes < 0 -> "Pago pendiente"

                    else -> "Faltan $diasRestantes días"
                },
                color = if (cargando) TextoSecundario else colorAnimado,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (cargando) FontWeight.Normal else FontWeight.SemiBold
            )

        }

    }
}
fun formatDate(date: String): String {

    return try {

        val formatter =
            DateTimeFormatter.ofPattern("yyyy-MM-dd")

        val localDate =
            LocalDate.parse(date, formatter)

        localDate.format(

            DateTimeFormatter.ofPattern(
                "dd 'de' MMMM yyyy",
                Locale("es")
            )
        )

    } catch (e: Exception) {

        date

    }

}

    @Composable
    fun RecordatoriosPagoCard() {

        val context = LocalContext.current

        val powerManager = remember {
            context.getSystemService(
                Context.POWER_SERVICE
            ) as PowerManager
        }

        var exentoDeBateria by remember {
            mutableStateOf(
                powerManager.isIgnoringBatteryOptimizations(
                    context.packageName
                )
            )
        }

        // Al volver de Ajustes se refresca el estado
        val lifecycleOwner = LocalLifecycleOwner.current

        DisposableEffect(lifecycleOwner) {

            val observador = LifecycleEventObserver { _, event ->

                if (event == Lifecycle.Event.ON_RESUME) {

                    exentoDeBateria =
                        powerManager.isIgnoringBatteryOptimizations(
                            context.packageName
                        )
                }
            }

            lifecycleOwner.lifecycle.addObserver(observador)

            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observador)
            }
        }

        val notificacionesActivas =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED

            } else {
                true
            }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = Cards
            )
        ) {

            Column(
                modifier = Modifier.padding(20.dp)
            ) {

                Text(
                    text = "Recordatorios de pago",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextoPrincipal
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "El aviso llega a las 9:00 aunque no abras la app",
                    color = TextoSecundario,
                    style = MaterialTheme.typography.bodySmall
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = null,
                        tint = EstadoPagado,
                        modifier = Modifier.size(22.dp)
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(
                        modifier = Modifier.weight(1f)
                    ) {

                        Text(
                            text = "Notificaciones",
                            color = TextoPrincipal,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )

                        Text(
                            text = if (notificacionesActivas) {
                                "Activadas"
                            } else {
                                "Desactivadas en los ajustes del teléfono"
                            },
                            color = TextoSecundario,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    if (!notificacionesActivas) {

                        Spacer(modifier = Modifier.width(10.dp))

                        Button(
                            onClick = {

                                try {
                                    context.startActivity(
                                        Intent(
                                            Settings.ACTION_APP_NOTIFICATION_SETTINGS
                                        ).putExtra(
                                            Settings.EXTRA_APP_PACKAGE,
                                            context.packageName
                                        )
                                    )
                                } catch (e: Exception) {
                                    // Algunos fabricantes no muestran este ajuste
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EstadoPagado,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {

                            Text("Activar")
                        }
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Icon(
                        imageVector = Icons.Default.BatterySaver,
                        contentDescription = null,
                        tint = EstadoPagado,
                        modifier = Modifier.size(22.dp)
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(
                        modifier = Modifier.weight(1f)
                    ) {

                        Text(
                            text = "Ahorro de batería",
                            color = TextoPrincipal,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )

                        Text(
                            text = if (exentoDeBateria) {
                                "Sin restricción: el aviso llega puntual"
                            } else {
                                "Optimizada: el aviso puede retrasarse"
                            },
                            color = TextoSecundario,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    if (!exentoDeBateria) {

                        Spacer(modifier = Modifier.width(10.dp))

                        Button(
                            onClick = {

                                try {
                                    context.startActivity(
                                        Intent(
                                            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                            Uri.parse("package:${context.packageName}")
                                        )
                                    )
                                } catch (e: Exception) {
                                    // Algunos fabricantes no muestran este ajuste
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EstadoPagado,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {

                            Text("Activar")
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun ProfileInfoCard(cliente: Cliente) {

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = Cards
            ),
            elevation = CardDefaults.cardElevation(
                defaultElevation = 6.dp
            )
        ) {

            Column(
                modifier = Modifier.padding(20.dp)
            ) {

                Text(
                    text = "Información Personal",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextoPrincipal
                )

                Spacer(modifier = Modifier.height(20.dp))

                InfoRow(
                    Icons.Default.Person,
                    "Nombre",
                    cliente.nombre
                )

                HorizontalDivider()

                InfoRow(
                    Icons.Default.Badge,
                    "Número de Cliente",
                    cliente.numero_cliente?.toString() ?: "-"
                )

                HorizontalDivider()

                InfoRow(
                    Icons.Default.CardMembership,
                    "Plan",
                    cliente.plan ?: "-"
                )

                if (cliente.entrenador != null) {

                    HorizontalDivider()

                    InfoRow(
                        Icons.Default.FitnessCenter,
                        "Entrenador",
                        cliente.entrenador!!
                    )
                }

                val turno = nombreTurnoDesdeId(cliente.id_turno)

                if (turno != null) {

                    HorizontalDivider()

                    InfoRow(
                        Icons.Default.Schedule,
                        "Turno",
                        turno
                    )
                }
            }
        }
    }


    @Composable
    fun InfoRow(
        icon: ImageVector,
        titulo: String,
        valor: String
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = EstadoPagado,
                modifier = Modifier.size(24.dp)
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column {

                Text(
                    text = titulo,
                    color = TextoSecundario,
                    style = MaterialTheme.typography.bodySmall
                )

                Text(
                    text = valor,
                    color = TextoPrincipal,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    /** Convierte el turno que manda el escritorio a su id.
     *
     *  El API manda el turno en dos formas posibles según
     *  la versión del servidor:
     *  - "Turno 14:00 - 15:00"   (toString del enum)
     *  - "turno_02_03"           (name del enum)
     *  Las dos se aceptan para que no dependa del jar.
     */
    fun idDesdeEnumTurno(valor: String): Int? {

        // ----------------------------------------------------
        // 1. FORMA "turno_02_03"
        // ----------------------------------------------------

        val porName = when (valor) {

            "turno_7_8" -> 1
            "turno_8_9" -> 2
            "turno_9_10" -> 3
            "turno_10_11" -> 4
            "turno_11_12" -> 5
            "turno_02_03" -> 6
            "turno_03_04" -> 7
            "turno_04_05" -> 8
            "turno_05_06" -> 9
            "turno_06_07" -> 10
            "turno_07_08" -> 11
            "turno_08_09" -> 12

            else -> null
        }

        if (porName != null) return porName

        // ----------------------------------------------------
        // 2. FORMA "Turno 14:00 - 15:00": nos quedamos con la
        //    hora de inicio. No hay turno de mañana y de tarde
        //    que empiecen a la misma hora, así no hay empate.
        // ----------------------------------------------------

        val hora = Regex("""(\d{1,2}):\d{2}""")
            .find(valor)
            ?.groupValues
            ?.get(1)
            ?.toIntOrNull()
            ?: return null

        return when (hora) {

            7 -> 1
            8 -> 2
            9 -> 3
            10 -> 4
            11 -> 5
            14 -> 6
            15 -> 7
            16 -> 8
            17 -> 9
            18 -> 10
            19 -> 11
            20 -> 12

            else -> null
        }
    }

    /** Inverso de [idDesdeEnumTurno]: id del turno -> etiqueta legible. */
    fun nombreTurnoDesdeId(id: Int?): String? = when (id) {

        1 -> "07:00 - 08:00"
        2 -> "08:00 - 09:00"
        3 -> "09:00 - 10:00"
        4 -> "10:00 - 11:00"
        5 -> "11:00 - 12:00"
        6 -> "14:00 - 15:00"
        7 -> "15:00 - 16:00"
        8 -> "16:00 - 17:00"
        9 -> "17:00 - 18:00"
        10 -> "18:00 - 19:00"
        11 -> "19:00 - 20:00"
        12 -> "20:00 - 21:00"

        else -> null
    }

