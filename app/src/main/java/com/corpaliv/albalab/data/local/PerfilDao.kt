package com.corpaliv.albalab.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PerfilDao {
    // Flow: cada vez que cambia la tabla, Room emite el perfil nuevo y la pantalla se redibuja.
    @Query("SELECT * FROM perfil WHERE id = ${Perfil.ID_UNICO}")
    fun observar(): Flow<Perfil?>

    // Inserta si no existe, actualiza si ya existe.
    @Upsert
    suspend fun guardar(perfil: Perfil)
}
