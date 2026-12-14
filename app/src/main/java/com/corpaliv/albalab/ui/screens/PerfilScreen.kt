package com.corpaliv.albalab.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.corpaliv.albalab.data.local.Perfil
import com.corpaliv.albalab.ui.components.BotonAccion
import com.corpaliv.albalab.ui.components.EncabezadoPantalla
import com.corpaliv.albalab.ui.components.TextoVolver
import kotlinx.coroutines.delay

@Composable
fun PerfilScreen(
    perfil: Perfil?,
    mensaje: String?,
    onGuardar: (nombre: String, correo: String) -> Map<String, String>,
    onFotoCamara: (android.graphics.Bitmap) -> Unit,
    onFotoGaleria: (Uri) -> Unit,
    onMensajeVisto: () -> Unit,
    onVolver: () -> Unit
) {
    val context = LocalContext.current
    // El mensaje se oculta solo después de 2,5 s (y AnimatedVisibility lo desvanece).
    LaunchedEffect(mensaje) {
        if (mensaje != null) {
            delay(2_500)
            onMensajeVisto()
        }
    }
    // remember(clave): si el perfil guardado cambia, los campos toman el valor nuevo.
    var nombre by remember(perfil?.nombre) { mutableStateOf(perfil?.nombre.orEmpty()) }
    var correo by remember(perfil?.correo) { mutableStateOf(perfil?.correo.orEmpty()) }
    var errores by remember { mutableStateOf(mapOf<String, String>()) }
    var avisoPermiso by remember { mutableStateOf("") }

    // Recurso nativo 1: cámara. Devuelve una foto pequeña (Bitmap) o null si el usuario cancela.
    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { foto ->
        if (foto != null) onFotoCamara(foto)
    }
    // Permiso CAMERA en tiempo de ejecución: se pide solo cuando el usuario toca "Tomar foto".
    val pedirPermisoCamara = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        if (concedido) {
            avisoPermiso = ""
            camara.launch(null)
        } else {
            avisoPermiso = "Sin permiso de cámara no se puede tomar la foto. Puedes activarlo en Ajustes."
        }
    }
    // Recurso nativo 2: galería con el selector de fotos del sistema (no necesita permiso de almacenamiento).
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onFotoGaleria(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        TextoVolver(onVolver)
        Spacer(modifier = Modifier.height(8.dp))
        EncabezadoPantalla("Mi perfil")
        Spacer(modifier = Modifier.height(16.dp))

        FotoPerfil(perfil?.rutaFoto, modifier = Modifier.align(Alignment.CenterHorizontally))
        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                modifier = Modifier.weight(1f),
                onClick = {
                    val tienePermiso = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                            PackageManager.PERMISSION_GRANTED
                    if (tienePermiso) camara.launch(null) else pedirPermisoCamara.launch(Manifest.permission.CAMERA)
                }
            ) { Text("Tomar foto") }
            OutlinedButton(
                modifier = Modifier.weight(1f),
                onClick = {
                    galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            ) { Text("Elegir de galería") }
        }
        if (avisoPermiso.isNotEmpty()) {
            Text(avisoPermiso, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(modifier = Modifier.height(16.dp))

        // Al escribir en un campo se borra su error: el usuario ve que ya lo está corrigiendo.
        CampoConError("Nombre", nombre, errores["nombre"]) { nombre = it; errores = errores - "nombre" }
        CampoConError("Correo", correo, errores["correo"]) { correo = it; errores = errores - "correo" }
        Spacer(modifier = Modifier.height(8.dp))

        // Animación: el mensaje de resultado aparece y desaparece con un fundido.
        AnimatedVisibility(visible = mensaje != null, enter = fadeIn(), exit = fadeOut()) {
            Text(
                text = mensaje.orEmpty(),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        BotonAccion("Guardar perfil") { errores = onGuardar(nombre, correo) }
    }
}

// Foto circular de 140 dp con borde del color principal; si no hay foto, un ícono de persona.
@Composable
private fun FotoPerfil(ruta: String?, modifier: Modifier = Modifier) {
    val foto = remember(ruta) { ruta?.let { BitmapFactory.decodeFile(it) } }
    val forma = Modifier
        .size(140.dp)
        .clip(CircleShape)
        .border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
    if (foto != null) {
        Image(
            bitmap = foto.asImageBitmap(),
            contentDescription = "Foto de perfil",
            contentScale = ContentScale.Crop, // recorta al centro para llenar el círculo sin deformar
            modifier = modifier.then(forma)
        )
    } else {
        Box(
            modifier = modifier.then(forma).background(MaterialTheme.colorScheme.surface),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.Person,
                contentDescription = "Sin foto de perfil",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(72.dp)
            )
        }
    }
}

// Campo de texto con borde rojo, ícono de advertencia y mensaje bajo el campo cuando hay error.
@Composable
private fun CampoConError(etiqueta: String, valor: String, error: String?, onCambio: (String) -> Unit) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        isError = error != null,
        supportingText = { if (error != null) Text(error) },
        trailingIcon = { if (error != null) Icon(Icons.Filled.Warning, contentDescription = "Error en $etiqueta") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
}
