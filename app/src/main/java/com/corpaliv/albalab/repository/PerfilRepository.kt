package com.corpaliv.albalab.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.corpaliv.albalab.data.local.AppDatabase
import com.corpaliv.albalab.data.local.Perfil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

// Datos locales: el perfil va en Room y la foto en un archivo del almacenamiento interno de la app
// (context.filesDir), que solo esta app puede leer y no necesita permisos.
class PerfilRepository(private val context: Context) {

    private val dao = AppDatabase.obtener(context).perfilDao()

    val perfil: Flow<Perfil?> = dao.observar()

    suspend fun guardar(perfil: Perfil) = dao.guardar(perfil)

    /** Guarda la foto de la cámara como JPG y devuelve la ruta del archivo. */
    suspend fun guardarFoto(foto: Bitmap): String = withContext(Dispatchers.IO) {
        // Nombre nuevo en cada foto: así Compose sabe que cambió y la vuelve a cargar.
        val archivo = File(context.filesDir, "perfil_${System.currentTimeMillis()}.jpg")
        archivo.outputStream().use { foto.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        archivo.absolutePath
    }

    /** Copia la imagen elegida en la galería al almacenamiento interno y devuelve la ruta. */
    suspend fun guardarFotoDeGaleria(uri: Uri): String {
        val foto = withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
        } ?: throw IOException("No se pudo leer la imagen.")
        return guardarFoto(foto)
    }

    /** Borra la foto anterior para no acumular archivos. */
    suspend fun borrarFoto(ruta: String?) {
        if (ruta != null) withContext(Dispatchers.IO) { File(ruta).delete() }
    }
}
