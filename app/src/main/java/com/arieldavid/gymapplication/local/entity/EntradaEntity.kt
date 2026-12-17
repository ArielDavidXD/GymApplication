package com.arieldavid.gymapplication.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "EntradasLocales")
data class EntradaEntity(

    // Día de la entrada (yyyy-MM-dd): una fila por día
    @PrimaryKey
    @ColumnInfo(name = "fecha")
    val fecha: String
)
