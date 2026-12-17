package com.arieldavid.gymapplication.local.DAO

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.arieldavid.gymapplication.local.entity.EntradaEntity

@Dao
interface EntradaDAO {

    @Query("SELECT fecha FROM EntradasLocales ORDER BY fecha DESC LIMIT 120")
    suspend fun getRecent(): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entrada: EntradaEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(entradas: List<EntradaEntity>)

    @Query("DELETE FROM EntradasLocales")
    suspend fun deleteAll()
}
