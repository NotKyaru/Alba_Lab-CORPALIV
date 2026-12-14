package com.corpaliv.albalab.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.corpaliv.albalab.data.model.Producto
import com.corpaliv.albalab.data.model.UiState
import com.corpaliv.albalab.viewmodel.precioEnDolares
import com.corpaliv.albalab.ui.components.TextoVolver

@Composable
fun DetalleProductoScreen(
    producto: Producto,
    onVolver: () -> Unit,
    dolar: UiState<Double> = UiState.Cargando
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        TextoVolver(onVolver)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = producto.nombre,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = producto.descripcion,
            style = MaterialTheme.typography.bodyLarge
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Precio: \$${producto.precio}",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(8.dp))
        // Dato de la API externa (mindicador.cl): el precio convertido a dólares.
        when (dolar) {
            is UiState.Cargando -> Text("Consultando el valor del dólar…", style = MaterialTheme.typography.bodySmall)
            is UiState.Error -> Text(
                dolar.mensaje,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
            is UiState.Exito -> Text(
                text = "Aprox. US\$ ${precioEnDolares(producto.precio, dolar.datos)} " +
                        "(dólar a \$${"%.2f".format(dolar.datos)}, fuente: mindicador.cl)",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}


