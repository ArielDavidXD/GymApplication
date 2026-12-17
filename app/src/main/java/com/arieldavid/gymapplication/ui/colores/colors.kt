package com.arieldavid.gymapplication.ui.colores

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Tokens de diseño: leen del colorScheme activo para que el cambio
// de tema (claro/oscuro) se aplique en toda la app sin tocar pantallas.
val MainBackground: Color
    @Composable get() = MaterialTheme.colorScheme.background

val Sidebar: Color
    @Composable get() = MaterialTheme.colorScheme.surface

val Cards: Color
    @Composable get() = MaterialTheme.colorScheme.surfaceVariant

val TextoPrincipal: Color
    @Composable get() = MaterialTheme.colorScheme.onBackground

val TextoSecundario: Color
    @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant

val Botones: Color
    @Composable get() = MaterialTheme.colorScheme.secondaryContainer

val EstadoPagado: Color
    @Composable get() = MaterialTheme.colorScheme.primary

val CardSelect: Color
    @Composable get() = MaterialTheme.colorScheme.primaryContainer
