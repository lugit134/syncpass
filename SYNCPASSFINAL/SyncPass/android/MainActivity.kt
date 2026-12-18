package com.example.syncpass

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavGraph.Companion.findStartDestination
import kotlinx.coroutines.delay
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val baseDatos = BaseDatos(this)

        setContent {
            val colores = lightColorScheme(
                primary = Color(0xFF6750A4),
                primaryContainer = Color(0xFFEADDFF),
                onPrimaryContainer = Color(0xFF21005D),
                background = Color(0xFFFEF7FF),
                surface = Color(0xFFFEF7FF)
            )
            MaterialTheme(colorScheme = colores) {
                SyncPassApp(baseDatos)
            }
        }
    }
}

@Composable
fun Protegida(
    usuario: Usuario?,
    rolesPermitidos: List<String>,
    navController: NavHostController,
    contenido: @Composable (Usuario) -> Unit
) {
    val context = LocalContext.current
    if (usuario == null) {
        LaunchedEffect(Unit) {
            navController.navigate("login") {
                popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
            }
        }
    } else if (!rolesPermitidos.contains(usuario.rol)) {
        LaunchedEffect(Unit) {
            Toast.makeText(context, "No tienes permiso para entrar aquí", Toast.LENGTH_SHORT).show()
            navController.popBackStack()
        }
    } else {
        contenido(usuario)
    }
}

@Composable
fun SyncPassApp(baseDatos: BaseDatos) {
    val navController = rememberNavController()

    var nombreSesion by rememberSaveable { mutableStateOf("") }
    var correoSesion by rememberSaveable { mutableStateOf("") }
    var rolSesion by rememberSaveable { mutableStateOf("") }

    val usuario: Usuario? =
        if (correoSesion.isBlank()) null else Usuario(nombreSesion, correoSesion, rolSesion)

    val todos = Roles.lista
    val soloDocente = listOf(Roles.COORDINADOR)
    val docenteYVoluntario = listOf(Roles.COORDINADOR, Roles.VOLUNTARIO)
    val soloAsistente = listOf(Roles.ASISTENTE)

    val contexto = LocalContext.current
    LaunchedEffect(correoSesion) {
        if (correoSesion.isNotBlank()) {
            while (true) {
                Sincronizador.sincronizar(baseDatos, contexto)
                delay(60000)
            }
        }
    }

    NavHost(navController = navController, startDestination = "login") {

        composable("login") {
            LoginScreen(
                baseDatos = baseDatos,
                onLoginExitoso = { u ->
                    nombreSesion = u.nombre
                    correoSesion = u.correo
                    rolSesion = u.rol
                    navController.navigate("inicio") {
                        popUpTo("login") { inclusive = true }
                    }
                },
                onIrARegistro = { navController.navigate("registro") }
            )
        }

        composable("registro") {
            RegistroScreen(
                baseDatos = baseDatos,
                onVolver = { navController.popBackStack() }
            )
        }

        composable("inicio") {
            Protegida(usuario, todos, navController) { u ->
                InicioScreen(
                    usuario = u,
                    onIr = { ruta -> navController.navigate(ruta) },
                    onCerrarSesion = {
                        nombreSesion = ""
                        correoSesion = ""
                        rolSesion = ""
                        navController.navigate("login") {
                            popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
                        }
                    }
                )
            }
        }

        composable("sync") {
            Protegida(usuario, todos, navController) {
                SincronizacionScreen(
                    baseDatos = baseDatos,
                    onVolver = { navController.popBackStack() }
                )
            }
        }

        composable("eventos") {
            Protegida(usuario, todos, navController) { u ->
                EventosScreen(
                    usuario = u,
                    baseDatos = baseDatos,
                    onVolver = { navController.popBackStack() },
                    onElegir = { id -> navController.navigate("evento/$id") },
                    onCrear = { navController.navigate("crear") }
                )
            }
        }

        composable("crear") {
            Protegida(usuario, soloDocente, navController) { u ->
                CrearEventoScreen(
                    usuario = u,
                    baseDatos = baseDatos,
                    onVolver = { navController.popBackStack() }
                )
            }
        }

        composable("evento/{id}") { entrada ->
            val id = entrada.arguments?.getString("id") ?: ""
            Protegida(usuario, todos, navController) { u ->
                DetalleEventoScreen(
                    usuario = u,
                    baseDatos = baseDatos,
                    eventoId = id,
                    onVolver = { navController.popBackStack() },
                    onIr = { ruta -> navController.navigate(ruta) }
                )
            }
        }

        composable("asignar/{id}") { entrada ->
            val id = entrada.arguments?.getString("id") ?: ""
            Protegida(usuario, soloDocente, navController) {
                AsignarVoluntariosScreen(
                    baseDatos = baseDatos,
                    eventoId = id,
                    onVolver = { navController.popBackStack() }
                )
            }
        }

        composable("lista/{id}") { entrada ->
            val id = entrada.arguments?.getString("id") ?: ""
            Protegida(usuario, docenteYVoluntario, navController) { u ->
                ListaAsistenciaScreen(
                    usuario = u,
                    baseDatos = baseDatos,
                    eventoId = id,
                    onVolver = { navController.popBackStack() }
                )
            }
        }

        composable("informe/{id}") { entrada ->
            val id = entrada.arguments?.getString("id") ?: ""
            Protegida(usuario, soloDocente, navController) {
                InformeScreen(
                    baseDatos = baseDatos,
                    eventoId = id,
                    onVolver = { navController.popBackStack() }
                )
            }
        }

        composable("escaner/{id}") { entrada ->
            val id = entrada.arguments?.getString("id") ?: ""
            Protegida(usuario, docenteYVoluntario, navController) { u ->
                EscanerScreen(
                    usuario = u,
                    baseDatos = baseDatos,
                    eventoId = id,
                    onVolver = { navController.popBackStack() }
                )
            }
        }

        composable("miqr/{id}") { entrada ->
            val id = entrada.arguments?.getString("id") ?: ""
            Protegida(usuario, soloAsistente, navController) { u ->
                MiQRScreen(
                    usuario = u,
                    baseDatos = baseDatos,
                    eventoId = id,
                    onVolver = { navController.popBackStack() }
                )
            }
        }

        composable("elegir/{destino}") { entrada ->
            val destino = entrada.arguments?.getString("destino") ?: ""
            Protegida(usuario, todos, navController) { u ->
                ElegirEventoScreen(
                    usuario = u,
                    baseDatos = baseDatos,
                    destino = destino,
                    onVolver = { navController.popBackStack() },
                    onElegir = { id -> navController.navigate("$destino/$id") }
                )
            }
        }

        composable("personas") {
            Protegida(usuario, docenteYVoluntario, navController) { u ->
                PersonasScreen(
                    usuario = u,
                    baseDatos = baseDatos,
                    onVolver = { navController.popBackStack() }
                )
            }
        }

        composable("misasistencias") {
            Protegida(usuario, soloAsistente, navController) { u ->
                MisAsistenciasScreen(
                    usuario = u,
                    baseDatos = baseDatos,
                    onVolver = { navController.popBackStack() }
                )
            }
        }

        composable("futuro/{tipo}") { entrada ->
            val tipo = entrada.arguments?.getString("tipo") ?: ""
            Protegida(usuario, soloDocente, navController) {
                FormularioFuturoScreen(
                    tipo = tipo,
                    onVolver = { navController.popBackStack() }
                )
            }
        }

        composable("encuesta/{id}") { entrada ->
            val id = entrada.arguments?.getString("id") ?: ""
            Protegida(usuario, soloAsistente, navController) { u ->
                EncuestaScreen(
                    usuario = u,
                    baseDatos = baseDatos,
                    eventoId = id,
                    onVolver = { navController.popBackStack() }
                )
            }
        }
    }
}
