package com.corpaliv.albalab.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

// Perfil del usuario guardado en el teléfono (Room). Hay uno solo, por eso el id fijo.
@Entity(tableName = "perfil")
data class Perfil(
    val nombre: String,
    val correo: String,
    val rutaFoto: String? = null, // archivo en el almacenamiento interno de la app
    @PrimaryKey val id: Int = ID_UNICO
) {
    companion object {
        const val ID_UNICO = 1
    }
}
