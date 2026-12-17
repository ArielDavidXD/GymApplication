package com.arieldavid.gymapplication.ui.theme

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Tema elegido por el usuario, guardado en SharedPreferences.
 *  Es un estado global para que el cambio se aplique al instante. */
object ThemeManager {

    var mode by mutableStateOf(ThemeMode.SYSTEM)
        private set

    fun init(context: Context) {
        val guardado = context
            .getSharedPreferences("auth", Context.MODE_PRIVATE)
            .getString("theme_mode", null)

        mode = ThemeMode.entries.firstOrNull { it.name == guardado }
            ?: ThemeMode.SYSTEM
    }

    fun setMode(context: Context, nuevo: ThemeMode) {
        mode = nuevo
        context.getSharedPreferences("auth", Context.MODE_PRIVATE)
            .edit()
            .putString("theme_mode", nuevo.name)
            .apply()
    }
}

/** True si la app debe mostrarse en tema oscuro según el modo elegido. */
@Composable
fun esTemaOscuro(): Boolean = when (ThemeManager.mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}
