package com.arieldavid.gymapplication.ui.home

import android.content.Context
import android.util.Log
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.arieldavid.gymapplication.AuthClass
import com.arieldavid.gymapplication.local.database.DatabaseProvider
import com.arieldavid.gymapplication.ui.colores.Cards
import com.arieldavid.gymapplication.ui.colores.CardSelect
import com.arieldavid.gymapplication.ui.colores.EstadoPagado
import com.arieldavid.gymapplication.ui.colores.MainBackground
import com.arieldavid.gymapplication.ui.colores.TextoPrincipal
import com.arieldavid.gymapplication.ui.colores.TextoSecundario
import com.arieldavid.gymapplication.ui.plans.PlansRepository
import com.arieldavid.gymapplication.ui.theme.DoradoPremium
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import java.util.Locale

@Serializable
data class Membresia(
    val id_membresia: Int? = null,
    val nombre: String? = null,
    val precio_normal: Double? = null,
    val precio_transferencia: Double? = null,
    val beneficio: String? = null
)


@Composable
fun PlanesScreen(navController: NavController) {

    val context = LocalContext.current

    var idMembresiaActual by remember {
        mutableStateOf<Int?>(null)
    }

    var membresias by remember {
        mutableStateOf<List<Membresia>>(emptyList())
    }

    val repository = remember {
        PlansRepository()
    }

    LaunchedEffect(Unit) {

        val db = DatabaseProvider.getDatabase(context)

        val cliente = withContext(Dispatchers.IO) {
            db.clientDAO().getProfile()
        }

        idMembresiaActual = cliente?.idMembresia

        // Primero cargar desde Room
        membresias = repository.obtenerMembresiaLocal(context)

        Log.d("PLANES", "ROOM -> ${membresias.size}")

        val token = AuthClass.getAccessToken(context)

        if (token == null) {

            val linkedId = context
                .getSharedPreferences("auth", Context.MODE_PRIVATE)
                .getString("linked_client_id", null)

            if (membresias.isNotEmpty() || linkedId != null) {
                Log.d("PLANES", "Modo vinculado/offline (linked=$linkedId, membresias=${membresias.size})")
                return@LaunchedEffect
            }

            navController.navigate("login") {
                popUpTo(0)
            }

            return@LaunchedEffect
        }

        try {

            // actualizarOnline() ya guarda en Room
            membresias = repository.actualizarOnline(
                context,
                token
            )

            Log.d("PLANES", "ONLINE -> ${membresias.size}")

        } catch (e: Exception) {

            Log.e("PLANES", "Error sincronizando", e)

        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MainBackground)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {

        Text(
            text = "Planes de Membresía",
            color = TextoPrincipal,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Elige el plan que mejor se adapte a tus objetivos.",
            color = TextoSecundario,
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(modifier = Modifier.height(20.dp))

        val basic = membresias.find { it.id_membresia == 1 }
        val premium = membresias.find { it.id_membresia == 2 }

        basic?.let {

            PlanCardBasic(
                membresia = it,
                esActual = it.id_membresia == idMembresiaActual
            )

            Spacer(modifier = Modifier.height(16.dp))
        }

        premium?.let {

            PlanCardPremium(
                membresia = it,
                esActual = it.id_membresia == idMembresiaActual
            )
        }
    }
}

// Precio sin decimales raros: 12000.0 -> "12.000"
fun formatoPrecio(precio: Double?): String =
    precio?.let { String.format(Locale("es", "AR"), "%,.0f", it) } ?: "-"


@Composable
fun PlanCardBasic(
    membresia: Membresia,
    esActual: Boolean
) {

    val colorBorde by animateColorAsState(
        targetValue = if (esActual) EstadoPagado else Color.Transparent,
        label = "bordeBasico"
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = Cards),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.5.dp, colorBorde),
        modifier = Modifier.fillMaxWidth()
    ) {

        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = TextoPrincipal
                    )

                    Text(
                        text = "BÁSICO",
                        color = TextoPrincipal,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                BadgePlan(esActual = esActual, premium = false)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                "Precio normal: $${formatoPrecio(membresia.precio_normal)}",
                color = TextoPrincipal,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                "Transferencia: $${formatoPrecio(membresia.precio_transferencia)} /Mes",
                color = TextoSecundario,
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                "• ${membresia.beneficio}",
                color = TextoSecundario
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun PlanCardPremium(
    membresia: Membresia,
    esActual: Boolean
) {

    val colorBorde by animateColorAsState(
        targetValue = if (esActual) EstadoPagado else Color.Transparent,
        label = "bordePremium"
    )

    Card(
        colors = CardDefaults.cardColors(
            containerColor = Cards
        ),

        shape = RoundedCornerShape(20.dp),

        border = BorderStroke(1.5.dp, colorBorde),

        modifier = Modifier.fillMaxWidth()
    ) {

        Column(
            modifier = Modifier.padding(16.dp)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Icon(
                        imageVector = Icons.Default.WorkspacePremium,
                        contentDescription = null,
                        tint = DoradoPremium
                    )

                    Text(
                        text = "PREMIUM",
                        color = TextoPrincipal,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                BadgePlan(esActual = esActual, premium = true)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                "Precio normal: $${formatoPrecio(membresia.precio_normal)}",
                color = TextoPrincipal,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                "Transferencia: $${formatoPrecio(membresia.precio_transferencia)} /Mes",
                color = TextoSecundario,
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                "• ${membresia.beneficio}",
                color = TextoSecundario
            )

            Spacer(modifier = Modifier.height(16.dp))

        }
    }
}

// Chip del extremo superior derecho: "TU PLAN" si es la membresía del
// cliente, "RECOMENDADO" en el Premium si no lo es.
@Composable
fun BadgePlan(
    esActual: Boolean,
    premium: Boolean
) {

    if (esActual) {

        Surface(
            color = CardSelect,
            shape = RoundedCornerShape(50)
        ) {

            Text(
                text = "TU PLAN",
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }

    } else if (premium) {

        Surface(
            color = DoradoPremium.copy(alpha = 0.15f),
            shape = RoundedCornerShape(50)
        ) {

            Text(
                text = "RECOMENDADO",
                color = DoradoPremium,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}
