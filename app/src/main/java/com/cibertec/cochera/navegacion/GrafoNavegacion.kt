package com.cibertec.cochera.navegacion

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.cibertec.cochera.modelo.ResultadoOperacion
import com.cibertec.cochera.utilidades.MonitorRedUtilidad
import com.cibertec.cochera.vistamodelo.AutenticacionViewModel
import com.cibertec.cochera.vistamodelo.TarifasViewModel
import com.cibertec.cochera.vistamodelo.VehiculosViewModel
import kotlinx.coroutines.launch
import com.cibertec.cochera.vistas.PantallaCalendarioVehiculo
import com.cibertec.cochera.vistas.PantallaContabilidadLista
import com.cibertec.cochera.vistas.PantallaContabilidadVehiculo
import com.cibertec.cochera.vistas.PantallaFormularioVehiculo
import com.cibertec.cochera.vistas.PantallaInicio
import com.cibertec.cochera.vistas.PantallaListaVehiculos
import com.cibertec.cochera.vistas.PantallaLogin
import com.cibertec.cochera.vistas.PantallaRegistro
import com.cibertec.cochera.vistas.PantallaSplash
import com.cibertec.cochera.vistas.PantallaTarifas

@Composable
fun GrafoNavegacion(
    navController: NavHostController = rememberNavController(),
    authViewModel: AutenticacionViewModel = viewModel(),
    vehiculosViewModel: VehiculosViewModel = viewModel(),
    tarifasViewModel: TarifasViewModel = viewModel()
) {
    val authEstado by authViewModel.estadoUI.collectAsState()
    val vehiculosEstado by vehiculosViewModel.estadoUI.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val inicioSnackbarState = remember { SnackbarHostState() }

    // Sincronización automática en segundo plano cuando el usuario ya está autenticado y vuelve internet
    LaunchedEffect(authEstado.sesionActiva, authEstado.usuario) {
        val usuarioActivo = authEstado.usuario
        if (authEstado.sesionActiva && usuarioActivo != null) {
            vehiculosViewModel.establecerUsuarioActual(usuarioActivo)
            vehiculosViewModel.actualizarConteoPendientes()
            MonitorRedUtilidad.observarConectividad(context).collect { conectado ->
                if (conectado) {
                    tarifasViewModel.sincronizarPendientesEnSegundoPlano()
                    vehiculosViewModel.sincronizarAutomaticamenteEnSegundoPlano(usuarioActivo)
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = RutasNavegacion.Splash.ruta
    ) {
        composable(RutasNavegacion.Splash.ruta) {
            PantallaSplash(
                alFinalizar = {
                    val destino = if (authEstado.sesionActiva) {
                        RutasNavegacion.Inicio.ruta
                    } else {
                        RutasNavegacion.Login.ruta
                    }
                    navController.navigate(destino) {
                        popUpTo(RutasNavegacion.Splash.ruta) { inclusive = true }
                    }
                }
            )
        }

        composable(RutasNavegacion.Login.ruta) {
            PantallaLogin(
                authViewModel = authViewModel,
                alIrARegistro = { navController.navigate(RutasNavegacion.Registro.ruta) },
                alLoginExitoso = {
                    navController.navigate(RutasNavegacion.Inicio.ruta) {
                        popUpTo(RutasNavegacion.Login.ruta) { inclusive = true }
                    }
                }
            )
        }

        composable(RutasNavegacion.Registro.ruta) {
            PantallaRegistro(
                authViewModel = authViewModel,
                alVolver = { navController.popBackStack() },
                alRegistroExitoso = {
                    navController.navigate(RutasNavegacion.Inicio.ruta) {
                        popUpTo(RutasNavegacion.Login.ruta) { inclusive = true }
                    }
                }
            )
        }

        composable(RutasNavegacion.Inicio.ruta) {
            PantallaInicio(
                usuario = authEstado.usuario,
                estaCargando = (authEstado.resultado is ResultadoOperacion.Cargando) || vehiculosEstado.estaCargando,
                pendientesSync = vehiculosEstado.pendientesSync,
                snackbarHostState = inicioSnackbarState,
                alSincronizar = {
                    tarifasViewModel.sincronizarPendientesEnSegundoPlano()
                    vehiculosViewModel.sincronizarManualmente(authEstado.usuario) { _, mensaje ->
                        scope.launch { inicioSnackbarState.showSnackbar(mensaje) }
                    }
                },
                alNavegarALista = { navController.navigate(RutasNavegacion.ListaVehiculos.ruta) },
                alNavegarARegistroIngreso = { navController.navigate(RutasNavegacion.FormularioVehiculo.ruta) },
                alNavegarAContabilidad = { navController.navigate(RutasNavegacion.ContabilidadLista.ruta) },
                alNavegarATarifas = { navController.navigate(RutasNavegacion.Tarifas.ruta) },
                alCerrarSesion = {
                    authViewModel.cerrarSesion()
                    navController.navigate(RutasNavegacion.Login.ruta) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        // Listado de Vehículos registrados en el Padrón
        composable(RutasNavegacion.ListaVehiculos.ruta) {
            PantallaListaVehiculos(
                usuario = authEstado.usuario,
                viewModel = vehiculosViewModel,
                alIrACalendarioVehiculo = { vehiculoId ->
                    navController.navigate(RutasNavegacion.CalendarioVehiculo.crearRuta(vehiculoId))
                },
                alEditarVehiculo = { vehiculoId ->
                    navController.navigate(RutasNavegacion.EditarVehiculo.crearRuta(vehiculoId))
                },
                alVolver = { navController.popBackStack() }
            )
        }

        // Pantalla de Calendario Individual por Vehículo
        composable(
            route = RutasNavegacion.CalendarioVehiculo.ruta,
            arguments = listOf(navArgument("vehiculoId") { type = NavType.StringType })
        ) { backStackEntry ->
            val vehiculoId = backStackEntry.arguments?.getString("vehiculoId") ?: ""
            PantallaCalendarioVehiculo(
                vehiculoId = vehiculoId,
                usuario = authEstado.usuario,
                viewModel = vehiculosViewModel,
                alVolver = { navController.popBackStack() }
            )
        }

        composable(RutasNavegacion.FormularioVehiculo.ruta) {
            PantallaFormularioVehiculo(
                viewModel = vehiculosViewModel,
                alGuardarExitoso = { navController.popBackStack() },
                alVolver = { navController.popBackStack() }
            )
        }

        composable(
            route = RutasNavegacion.EditarVehiculo.ruta,
            arguments = listOf(navArgument("vehiculoId") { type = NavType.StringType })
        ) { backStackEntry ->
            val vehiculoId = backStackEntry.arguments?.getString("vehiculoId") ?: ""
            PantallaFormularioVehiculo(
                vehiculoId = vehiculoId,
                viewModel = vehiculosViewModel,
                alGuardarExitoso = { navController.popBackStack() },
                alVolver = { navController.popBackStack() }
            )
        }

        composable(RutasNavegacion.ContabilidadLista.ruta) {
            PantallaContabilidadLista(
                usuario = authEstado.usuario,
                viewModel = vehiculosViewModel,
                alSeleccionarVehiculo = { vehiculoId ->
                    navController.navigate(RutasNavegacion.ContabilidadVehiculo.crearRuta(vehiculoId))
                },
                alVolver = { navController.popBackStack() }
            )
        }

        composable(
            route = RutasNavegacion.ContabilidadVehiculo.ruta,
            arguments = listOf(navArgument("vehiculoId") { type = NavType.StringType })
        ) { backStackEntry ->
            val vehiculoId = backStackEntry.arguments?.getString("vehiculoId") ?: ""
            PantallaContabilidadVehiculo(
                vehiculoId = vehiculoId,
                usuario = authEstado.usuario,
                viewModel = vehiculosViewModel,
                alVolver = { navController.popBackStack() }
            )
        }

        composable(RutasNavegacion.Tarifas.ruta) {
            PantallaTarifas(
                usuario = authEstado.usuario,
                viewModel = tarifasViewModel,
                alVolver = { navController.popBackStack() }
            )
        }
    }
}
