package com.corpaliv.albalab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.corpaliv.albalab.data.model.UiState
import com.corpaliv.albalab.navigation.Pantalla
import com.corpaliv.albalab.ui.components.BarraNavegacion
import com.corpaliv.albalab.ui.components.MenuOpciones
import com.corpaliv.albalab.ui.screens.CatalogoScreen
import com.corpaliv.albalab.ui.screens.ColaborarScreen
import com.corpaliv.albalab.ui.screens.ContactoScreen
import com.corpaliv.albalab.ui.screens.DetalleProductoScreen
import com.corpaliv.albalab.ui.screens.ImpactoScreen
import com.corpaliv.albalab.ui.screens.InicioScreen
import com.corpaliv.albalab.ui.screens.PerfilScreen
import com.corpaliv.albalab.ui.screens.ProgramasScreen
import com.corpaliv.albalab.ui.screens.RegistrosScreen
import com.corpaliv.albalab.ui.theme.CorpalivTheme
import com.corpaliv.albalab.viewmodel.CatalogoViewModel
import com.corpaliv.albalab.viewmodel.IndicadoresViewModel
import com.corpaliv.albalab.viewmodel.InstitucionalViewModel
import com.corpaliv.albalab.viewmodel.PerfilViewModel
import com.corpaliv.albalab.repository.PerfilRepository
import androidx.compose.ui.platform.LocalContext
import com.corpaliv.albalab.viewmodel.RegistrosViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CorpalivTheme {
                CorpalivApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CorpalivApp(
    catalogoVm: CatalogoViewModel = viewModel(),
    institucionalVm: InstitucionalViewModel = viewModel(),
    registrosVm: RegistrosViewModel = viewModel(),
    indicadoresVm: IndicadoresViewModel = viewModel(),
    // PerfilViewModel necesita el Context para abrir la base Room, por eso se crea con un initializer.
    perfilVm: PerfilViewModel = LocalContext.current.applicationContext.let { app ->
        viewModel { PerfilViewModel(PerfilRepository(app)) }
    }
) {
    var pantallaActual by remember { mutableStateOf<Pantalla>(Pantalla.Inicio) }
    var menuAbierto by remember { mutableStateOf(false) }

    // Cada ViewModel consulta su microservicio cada 3 s; al cambiar un dato, Compose redibuja solo.
    val productos by catalogoVm.productos.collectAsState()
    val programas by institucionalVm.programas.collectAsState()
    val casosExito by institucionalVm.casosExito.collectAsState()
    val registros by registrosVm.registros.collectAsState()
    val dolar by indicadoresVm.dolar.collectAsState()          // API externa
    val perfil by perfilVm.perfil.collectAsState()             // Room (local)
    val mensajePerfil by perfilVm.mensaje.collectAsState()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                title = {
                    Text(text = pantallaActual.titulo)
                },
                actions = {
                    IconButton(onClick = { menuAbierto = true }) {
                        Icon(
                            imageVector = Icons.Filled.Menu,
                            contentDescription = "Opciones de menú"
                        )
                        MenuOpciones(
                            isExpanded = menuAbierto,
                            onItemClick = { opcion ->
                                pantallaActual = when (opcion) {
                                    "Contacto" -> Pantalla.Contacto
                                    "Registros" -> Pantalla.Registros
                                    "Mi perfil" -> Pantalla.Perfil
                                    else -> Pantalla.Inicio
                                }
                                menuAbierto = false
                            },
                            onDismiss = { menuAbierto = false }
                        )
                    }
                }
            )
        },
        bottomBar = {
            BarraNavegacion(
                pantallaActual = pantallaActual,
                onNavegar = { pantallaActual = it }
            )
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            val pantalla = pantallaActual
            when (pantalla) {
                Pantalla.Inicio -> InicioScreen(onNavegar = { pantallaActual = it })

                Pantalla.Programas -> ProgramasScreen(programas)

                Pantalla.Catalogo -> CatalogoScreen(productos, onVerProducto = { producto ->
                    pantallaActual = Pantalla.DetalleProducto(producto)
                })

                Pantalla.Impacto -> ImpactoScreen(casosExito)

                Pantalla.Colaborar -> ColaborarScreen(
                    onContacto = { pantallaActual = Pantalla.Contacto }
                )

                Pantalla.Contacto -> ContactoScreen(
                    perfil = perfil, // si hay perfil guardado, el nombre y el correo vienen llenos
                    onVolver = { pantallaActual = Pantalla.Colaborar },
                    onEnviar = { registro, onError ->
                        registrosVm.enviar(
                            registro,
                            onExito = { pantallaActual = Pantalla.Registros },
                            onError = onError
                        )
                    }
                )

                Pantalla.Registros -> RegistrosScreen(
                    registros = registros,
                    onVolver = { pantallaActual = Pantalla.Inicio }
                )

                Pantalla.Perfil -> PerfilScreen(
                    perfil = perfil,
                    mensaje = mensajePerfil,
                    onGuardar = perfilVm::guardar,
                    onFotoCamara = perfilVm::guardarFotoCamara,
                    onFotoGaleria = perfilVm::guardarFotoGaleria,
                    onMensajeVisto = perfilVm::limpiarMensaje,
                    onVolver = { pantallaActual = Pantalla.Inicio }
                )

                is Pantalla.DetalleProducto -> DetalleProductoScreen(
                    dolar = dolar,
                    // Busca la versión más reciente del producto para que el detalle también se actualice en vivo.
                    producto = (productos as? UiState.Exito)?.datos?.find { it.id == pantalla.producto.id }
                        ?: pantalla.producto,
                    onVolver = { pantallaActual = Pantalla.Catalogo }
                )
            }
        }
    }
}
