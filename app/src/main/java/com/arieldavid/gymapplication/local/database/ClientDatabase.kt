package com.arieldavid.gymapplication.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.arieldavid.gymapplication.local.DAO.ClientDAO
import com.arieldavid.gymapplication.local.DAO.EntradaDAO
import com.arieldavid.gymapplication.local.DAO.MembresiaDAO
import com.arieldavid.gymapplication.local.DAO.TrainersDAO
import com.arieldavid.gymapplication.local.entity.ClientEntity
import com.arieldavid.gymapplication.local.entity.EntradaEntity
import com.arieldavid.gymapplication.local.entity.MembresiaEntity
import com.arieldavid.gymapplication.local.entity.TrainerEntity


@Database(
    entities = [
        ClientEntity::class,
        MembresiaEntity::class,
        TrainerEntity::class,
        EntradaEntity::class
    ],
    version = 11
)
abstract class ClientDatabase :RoomDatabase() {
    abstract fun clientDAO(): ClientDAO
    abstract fun MembresiaDAO(): MembresiaDAO
    abstract fun TrainersDAO(): TrainersDAO
    abstract fun entradaDAO(): EntradaDAO

    companion object {

        // Suma la tabla de entradas sin borrar lo demás: actualizar
        // la app no debe desvincular al cliente ni perder planes.
        val MIGRATION_10_11 = object : Migration(10, 11) {

            override fun migrate(db: SupportSQLiteDatabase) {

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `EntradasLocales` (" +
                            "`fecha` TEXT NOT NULL, " +
                            "PRIMARY KEY(`fecha`))"
                )
            }
        }
    }
}
