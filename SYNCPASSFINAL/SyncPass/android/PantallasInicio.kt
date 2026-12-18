package com.example.syncpass

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@Composable
private fun Espacio() {
    Spacer(modifier = Modifier.height(12.dp))
}

@Composable
fun InicioScreen(usuario: Usuario, onIr: (String) -> Unit, onCerrarSesion: () -> Unit) {
    Scaffold(topBar = { BarraSyncPass(null) }) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(24.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("👋", fontSize = 64.sp)
            Text(
                "¡Bienvenido, ${usuario.nombre}!",
                fontSize = 26.sp,
                textAlign = TextAlign.Center
            )
            Text(usuario.rol, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)

            Spacer(modifier = Modifier.height(24.dp))

            if (usuario.rol == Roles.COORDINADOR) {
                BotonGrande("Crear actividad", Icons.Default.Add) { onIr("crear") }
                Espacio()
                BotonGrande("Actividades", Icons.Default.Search) { onIr("eventos") }
                Espacio()
                BotonGrande("Asignar voluntarios", Icons.Default.Person) { onIr("elegir/asignar") }
                Espacio()
                BotonGrande("Pasar lista (escanear QR)", Icons.Default.QrCodeScanner) { onIr("elegir/escaner") }
                Espacio()
                BotonGrande("Lista de asistencia", Icons.Default.Search) { onIr("elegir/lista") }
                Espacio()
                BotonGrande("Asistentes y voluntarios", Icons.Default.Person) { onIr("personas") }
                Espacio()
                BotonGrande("Informe de una actividad", Icons.Default.Edit) { onIr("elegir/informe") }
                Espacio()
                BotonGrande("Redactar informe", Icons.Default.Edit) { onIr("futuro/informe") }
                Espacio()
                BotonGrande("Enviar formulario a los asistentes", Icons.Default.Email) { onIr("futuro/formulario") }
                Espacio()
            }

            if (usuario.rol == Roles.VOLUNTARIO) {
                BotonGrande("Mis actividades", Icons.Default.Search) { onIr("eventos") }
                Espacio()
                BotonGrande("Escanear QR (pasar lista)", Icons.Default.QrCodeScanner) { onIr("elegir/escaner") }
                Espacio()
                BotonGrande("Lista de asistencia", Icons.Default.Search) { onIr("elegir/lista") }
                Espacio()
                BotonGrande("Asistentes registrados", Icons.Default.Person) { onIr("personas") }
                Espacio()
            }

            if (usuario.rol == Roles.ASISTENTE) {
                BotonGrande("Actividades disponibles", Icons.Default.Search) { onIr("eventos") }
                Espacio()
                BotonGrande("Generar mi código QR", Icons.Default.QrCodeScanner) { onIr("miqr/general") }
                Espacio()
                BotonGrande("Responder encuesta", Icons.Default.Star) { onIr("elegir/encuesta") }
                Espacio()
                BotonGrande("Mis asistencias", Icons.Default.Person) { onIr("misasistencias") }
                Espacio()
            }

            BotonGrande("Sincronizar datos", Icons.Default.Refresh) { onIr("sync") }

            Spacer(modifier = Modifier.height(24.dp))

            OutlinedButton(
                onClick = onCerrarSesion,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text("Cerrar sesión")
            }
        }
    }
}

@Composable
fun SincronizacionScreen(baseDatos: BaseDatos, onVolver: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = context.getSharedPreferences("syncpass", Context.MODE_PRIVATE)

    var pendientes by remember { mutableStateOf(baseDatos.pendientesPorTabla()) }
    var mensaje by remember { mutableStateOf("") }
    var trabajando by remember { mutableStateOf(false) }
    var ultima by remember { mutableStateOf(prefs.getLong("ultima_hora", 0L)) }

    Scaffold(topBar = { BarraSyncPass(onVolver) }) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(24.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Text("Sincronización", fontSize = 26.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Text("Servidor: ${Config.BASE_URL}", fontSize = 13.sp)
            Text(
                if (ultima == 0L) "Última sincronización: nunca"
                else "Última sincronización: ${formatearFecha(ultima)}",
                fontSize = 13.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Pendientes de enviar (is_synced = 0)", fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    pendientes.forEach { par ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(par.first)
                            Text(par.second.toString())
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    trabajando = true
                    mensaje = "Sincronizando..."
                    scope.launch {
                        mensaje = Sincronizador.sincronizar(baseDatos, context)
                        pendientes = baseDatos.pendientesPorTabla()
                        ultima = prefs.getLong("ultima_hora", 0L)
                        trabajando = false
                    }
                },
                enabled = !trabajando,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text("Sincronizar ahora")
            }

            if (mensaje.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(mensaje, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
