package com.corpaliv.albalab.viewmodel

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.corpaliv.albalab.data.local.Perfil
import com.corpaliv.albalab.repository.PerfilRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException

class PerfilViewModel(private val repo: PerfilRepository) : ViewModel() {

    // El perfil guardado en Room; null mientras no exista.
    val perfil: StateFlow<Perfil?> = repo.perfil.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    // Mensaje de resultado para la pantalla ("Perfil guardado", un error, o null).
    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje

    /** Valida y guarda nombre y correo. Devuelve los errores por campo (vacío = se guardó). */
    fun guardar(nombre: String, correo: String): Map<String, String> {
        val errores = validarPerfil(nombre, correo)
        if (errores.isNotEmpty()) return errores
        viewModelScope.launch {
            try {
                repo.guardar(Perfil(nombre.trim(), correo.trim(), perfil.value?.rutaFoto))
                _mensaje.value = "Perfil guardado."
            } catch (e: Exception) { // Room lanza SQLiteException si falla la escritura
                _mensaje.value = "No se pudo guardar el perfil."
            }
        }
        return errores
    }

    fun guardarFotoCamara(foto: Bitmap) = cambiarFoto { repo.guardarFoto(foto) }

    fun guardarFotoGaleria(uri: Uri) = cambiarFoto { repo.guardarFotoDeGaleria(uri) }

    fun limpiarMensaje() {
        _mensaje.value = null
    }

    private fun cambiarFoto(guardarArchivo: suspend () -> String) {
        viewModelScope.launch {
            try {
                val anterior = perfil.value
                val ruta = guardarArchivo()
                repo.guardar((anterior ?: Perfil("", "")).copy(rutaFoto = ruta))
                repo.borrarFoto(anterior?.rutaFoto)
                _mensaje.value = "Foto actualizada."
            } catch (e: IOException) {
                _mensaje.value = "No se pudo guardar la foto."
            }
        }
    }
}

/** Validación del perfil, separada de la UI para poder probarla sin emulador. */
fun validarPerfil(nombre: String, correo: String): Map<String, String> {
    val errores = mutableMapOf<String, String>()
    if (nombre.isBlank()) errores["nombre"] = "El nombre es obligatorio."
    else if (nombre.trim().length < 3) errores["nombre"] = "El nombre debe tener al menos 3 caracteres."

    if (correo.isBlank()) errores["correo"] = "El correo es obligatorio."
    else if (!Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(correo.trim()))
        errores["correo"] = "El correo no es válido (ejemplo: ana@correo.cl)."
    return errores
}
