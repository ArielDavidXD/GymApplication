package com.arieldavid.gymapplication.local.database

import android.content.Context
import androidx.room.Room

object DatabaseProvider {

    private var INSTANCE: ClientDatabase? = null

    fun getDatabase(context: Context): ClientDatabase {

        if (INSTANCE == null) {

            INSTANCE = Room.databaseBuilder(
                context.applicationContext,
                ClientDatabase::class.java,
                "gym_database"
            )
                // La 10->11 crea la tabla de entradas sin borrar nada
                .addMigrations(ClientDatabase.MIGRATION_10_11)
                .fallbackToDestructiveMigration()
                .build()
        }

        return INSTANCE!!
    }
}