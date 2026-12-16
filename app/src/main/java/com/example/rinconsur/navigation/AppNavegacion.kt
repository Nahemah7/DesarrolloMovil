package com.example.rinconsur.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import kotlinx.coroutines.launch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.rinconsur.model.PerfilUsuario
import com.example.rinconsur.ui.components.BarraNavegacion
import com.example.rinconsur.ui.components.esRaiz
import com.example.rinconsur.ui.components.menuDe
import com.example.rinconsur.ui.screens.PantallaCierre
import com.example.rinconsur.ui.screens.PantallaCargaDia
import com.example.rinconsur.ui.screens.PantallaEditarPersona
import com.example.rinconsur.ui.screens.PantallaColaboradores
import com.example.rinconsur.ui.screens.PantallaNuevaPersona
import com.example.rinconsur.ui.screens.PantallaPrimerAcceso
import com.example.rinconsur.ui.screens.PantallaReporte
import com.example.rinconsur.ui.screens.PantallaDetalleSesion
import com.example.rinconsur.ui.screens.PantallaEvento
import com.example.rinconsur.ui.screens.PantallaLogin
import com.example.rinconsur.ui.screens.PantallaMiSesion
import com.example.rinconsur.ui.screens.PantallaConexion
import com.example.rinconsur.ui.screens.PantallaPerfil
import com.example.rinconsur.ui.screens.PantallaProgramar
import com.example.rinconsur.ui.screens.PantallaPlantilla
import com.example.rinconsur.ui.screens.PantallaRechazar
import com.example.rinconsur.ui.screens.PantallaRegistro
import com.example.rinconsur.ui.screens.PantallaSesiones
import com.example.rinconsur.ui.screens.PantallaSinSenal
import com.example.rinconsur.viewmodel.EncabezadoViewModel
import com.example.rinconsur.viewmodel.LoginViewModel
import com.example.rinconsur.ui.screens.PantallaIndicadores
import com.example.rinconsur.ui.theme.Fondo

@Composable
fun AppNavegacion() {
    val contexto = LocalContext.current
    LaunchedEffect(Unit) {
        publicarPendientesAlAbrir(contexto)
    }

    val navController = rememberNavController()
    val loginViewModel: LoginViewModel = viewModel()
    val encabezado: EncabezadoViewModel = viewModel()
    val duracion = 250

    val entrada by navController.currentBackStackEntryAsState()
    val rutaActual = entrada?.destination?.route ?: Ruta.Login.ruta
    val perfil by encabezado.perfil.collectAsStateWithLifecycle()
    val titulo by encabezado.titulo.collectAsStateWithLifecycle()
    val subtitulo by encabezado.subtitulo.collectAsStateWithLifecycle()

    LaunchedEffect(rutaActual, entrada?.arguments) {
        encabezado.actualizar(
            ruta = rutaActual,
            numeroPlantilla = entrada?.arguments?.getString("numero"),
            idSesion = entrada?.arguments?.getString("idSesion")
        )
    }

    val opciones = menuDe(perfil)
    val volver: (() -> Unit)? =
        if (esRaiz(rutaActual, opciones)) null else ({ navController.navigateUp() })

    val conBarra = rutaActual != Ruta.Login.ruta && rutaActual != Ruta.Conexion.ruta

    Scaffold(
        containerColor = Fondo,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (conBarra) {
                BarraNavegacion(
                    titulo = titulo,
                    subtitulo = subtitulo,
                    opciones = opciones,
                    rutaActual = rutaActual,
                    onIr = { destino ->
                        if (!navController.popBackStack(destino, inclusive = false)) {
                            navController.navigate(destino) { launchSingleTop = true }
                        }
                    },
                    onVolver = volver
                )
            }
        }
    ) { espacio ->
        NavHost(
            navController = navController,
            startDestination = Ruta.Login.ruta,
            modifier = Modifier.padding(espacio),
            enterTransition = {
                slideIntoContainer(
                    AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = tween(duracion)
                ) + fadeIn(animationSpec = tween(duracion))
            },
            exitTransition = {
                slideOutOfContainer(
                    AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = tween(duracion)
                ) + fadeOut(animationSpec = tween(duracion))
            },
            popEnterTransition = {
                slideIntoContainer(
                    AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(duracion)
                ) + fadeIn(animationSpec = tween(duracion))
            },
            popExitTransition = {
                slideOutOfContainer(
                    AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(duracion)
                ) + fadeOut(animationSpec = tween(duracion))
            }
        ) {

            composable(Ruta.Login.ruta) {
                PantallaLogin(
                    onConexion = { navController.navigate(Ruta.Conexion.ruta) },
                    onEntrar = { perfil, pendiente ->

                        val destino = if (pendiente) Ruta.PrimerAcceso.ruta else inicioDe(perfil)
                        navController.navigate(destino) { popUpTo(Ruta.Login.ruta) { inclusive = true } }
                    }
                )
            }

            composable(Ruta.PrimerAcceso.ruta) {
                PantallaPrimerAcceso(
                    onListo = { perfil ->
                        navController.navigate(inicioDe(perfil)) {
                            popUpTo(Ruta.PrimerAcceso.ruta) { inclusive = true }
                        }
                    }
                )
            }

            composable(Ruta.MiSesion.ruta) {
                PantallaMiSesion(
                    onIniciar = { navController.navigate(Ruta.Registro.ruta) },
                    onIrA = { navController.navegar(it) }
                )
            }
            composable(Ruta.Registro.ruta) {
                PantallaRegistro(
                    onPlantilla = { numero -> navController.navigate(rutaDePlantilla(numero)) },
                    onCerrar = { navController.navigate(Ruta.Cierre.ruta) },
                    onIrA = { navController.navegar(it) }
                )
            }
            composable(Ruta.Plantilla.ruta) { entrada ->
                PantallaPlantilla(
                    numero = entrada.arguments?.getString("numero")?.toIntOrNull() ?: 1,
                    onVolver = { navController.navigateUp() }
                )
            }
            composable(Ruta.Cierre.ruta) {
                PantallaCierre(
                    onEnviar = { navController.navigate(Ruta.SinSenal.ruta) },
                    onIrA = { navController.navegar(it) }
                )
            }

            composable(Ruta.SinSenal.ruta) {
                PantallaSinSenal(
                    onVolver = {
                        navController.navigate(Ruta.MiSesion.ruta) {
                            popUpTo(Ruta.MiSesion.ruta) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(Ruta.Sesiones.ruta) {
                PantallaSesiones(
                    onRechazar = { idSesion -> navController.navigate(rutaDeRechazar(idSesion)) },
                    onProgramar = { navController.navigate(Ruta.Programar.ruta) },
                    onAbrir = { idSesion -> navController.navigate(rutaDeDetalleSesion(idSesion)) }
                )
            }
            composable(Ruta.Programar.ruta) {
                PantallaProgramar(onIrA = { navController.navegar(it) })
            }

            composable(Ruta.EditarSesion.ruta) { entrada ->
                PantallaProgramar(
                    idSesionEditar = entrada.arguments?.getString("idSesion")?.toLongOrNull() ?: 0L,
                    onIrA = { navController.navegar(it) },
                    onVolver = { navController.navigateUp() }
                )
            }
            composable(Ruta.Evento.ruta) { PantallaEvento(onVolver = { navController.navigateUp() }) }
            composable(Ruta.Rechazar.ruta) { entrada ->
                PantallaRechazar(
                    idSesion = entrada.arguments?.getString("idSesion")?.toLongOrNull() ?: 0L,
                    onVolver = { navController.navigateUp() }
                )
            }

            composable(Ruta.Indicadores.ruta) {
                PantallaIndicadores(
                    onIrA = { navController.navegar(it) }
                )
            }

            composable(Ruta.Reporte.ruta) { PantallaReporte() }

            composable(Ruta.Carga.ruta) { PantallaCargaDia() }

            composable(Ruta.Colaboradores.ruta) {
                PantallaColaboradores(
                    onNuevaPersona = { navController.navigate(Ruta.NuevaPersona.ruta) },
                    onEditar = { idColaborador -> navController.navigate(rutaDeEditarColaborador(idColaborador)) }
                )
            }

            composable(Ruta.NuevaPersona.ruta) {
                PantallaNuevaPersona(onVolver = { navController.navigateUp() })
            }

            composable(Ruta.ColaboradorEditar.ruta) { entrada ->
                PantallaEditarPersona(
                    idUsuario = entrada.arguments?.getString("idColaborador")?.toLongOrNull() ?: 0L,
                    onVolver = { navController.navigateUp() }
                )
            }

            composable(Ruta.SesionDetalle.ruta) { entrada ->
                PantallaDetalleSesion(
                    idSesion = entrada.arguments?.getString("idSesion")?.toLongOrNull() ?: 0L,
                    onRechazar = { idSesion -> navController.navigate(rutaDeRechazar(idSesion)) },
                    onEditar = { idSesion -> navController.navigate(rutaDeEditarSesion(idSesion)) }
                )
            }

            composable(Ruta.Conexion.ruta) {
                PantallaConexion(onVolver = { navController.navigateUp() })
            }
            composable(Ruta.Perfil.ruta) {
                PantallaPerfil(
                    onSalir = {
                        loginViewModel.cerrarSesion()
                        navController.navigate(Ruta.Login.ruta) { popUpTo(0) }
                    },
                    onDatosCambiados = { encabezado.actualizar(rutaActual) },
                    onConexion = { navController.navigate(Ruta.Conexion.ruta) }
                )
            }
        }
    }
}

private fun NavHostController.navegar(pestana: String) {
    val destino = when (pestana) {
        "Registrar" -> Ruta.Registro.ruta
        "Mis sesiones" -> Ruta.MiSesion.ruta
        "Indicadores" -> Ruta.Indicadores.ruta
        "Reporte" -> Ruta.Reporte.ruta
        "Carga" -> Ruta.Carga.ruta
        "Sesiones" -> Ruta.Sesiones.ruta
        "Medir" -> Ruta.Evento.ruta
        "Colaboradores" -> Ruta.Colaboradores.ruta
        else -> Ruta.Perfil.ruta
    }
    navigate(destino) { launchSingleTop = true }
}

internal fun inicioDe(perfil: PerfilUsuario): String = when (perfil) {
    PerfilUsuario.OBSERVADOR -> Ruta.MiSesion.ruta
    PerfilUsuario.ADMINISTRADOR -> Ruta.Colaboradores.ruta
    PerfilUsuario.SUPERVISOR -> Ruta.Sesiones.ruta
    PerfilUsuario.JEFE_TIENDA -> Ruta.Reporte.ruta
    PerfilUsuario.SUBGERENTE -> Ruta.Carga.ruta
}

private fun publicarPendientesAlAbrir(contexto: android.content.Context) {
    val repositorio = com.example.rinconsur.data.FlujoRepository(contexto)
    val tokens = com.example.rinconsur.data.remoto.TokenPreferencias(contexto)
    val direccion = com.example.rinconsur.data.remoto.DireccionServidor(contexto)
    com.example.rinconsur.data.remoto.TrabajoDeFondo.alcance.launch {
        runCatching {
            com.example.rinconsur.data.remoto.SincronizadorSesiones(repositorio, tokens, direccion).publicarPendientes()
        }
        runCatching {
            com.example.rinconsur.data.remoto.SincronizadorCierres(
                com.example.rinconsur.data.remoto.CierresPendientes(contexto), tokens, direccion
            ).enviarPendientes()
        }
        runCatching {
            com.example.rinconsur.data.remoto.SincronizadorAnulaciones(
                com.example.rinconsur.data.remoto.AnulacionesPendientes(contexto), tokens, direccion
            ).enviarPendientes()
        }
        runCatching {
            com.example.rinconsur.data.remoto.SincronizadorPadron(repositorio, tokens, direccion).traer()
        }
    }
}
