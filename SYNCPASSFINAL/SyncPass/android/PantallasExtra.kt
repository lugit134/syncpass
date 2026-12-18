package com.example.syncpass

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

fun eventosVisibles(usuario: Usuario, baseDatos: BaseDatos): Pair<List<EventoDto>, Boolean> {
    if (usuario.rol == Roles.VOLUNTARIO) {
        val asignados = baseDatos.listarEventosDeVoluntario(usuario.correo)
        if (asignados.isEmpty()) {
            return Pair(baseDatos.listarEventos(), true)
        }
        return Pair(asignados, false)
    }
    return Pair(baseDatos.listarEventos(), false)
}

fun textoEstado(registro: AsistenciaDto): String {
    return if (registro.correoAsistente.startsWith("manual-")) {
        "Registro manual"
    } else if (registro.valida == 1) {
        "Ubicación válida"
    } else {
        "Ubicación no válida"
    }
}

@Composable
fun ElegirEventoScreen(
    usuario: Usuario,
    baseDatos: BaseDatos,
    destino: String,
    onVolver: () -> Unit,
    onElegir: (String) -> Unit
) {
    val visibles = remember { eventosVisibles(usuario, baseDatos) }
    val eventos = visibles.first
    val titulo = when (destino) {
        "escaner" -> "Elige la actividad para pasar lista"
        "lista" -> "Elige la actividad para ver la asistencia"
        "asignar" -> "Elige la actividad para asignar voluntarios"
        "informe" -> "Elige la actividad para ver el informe"
        "encuesta" -> "Elige la actividad para responder la encuesta"
        else -> "Elige una actividad"
    }

    Scaffold(topBar = { BarraSyncPass(onVolver) }) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(24.dp)
                .fillMaxSize()
        ) {
            Text(titulo, fontSize = 22.sp)
            Spacer(modifier = Modifier.height(12.dp))

            if (visibles.second) {
                Text("Aún no tienes actividades asignadas, se muestran todas.", fontSize = 13.sp)
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (eventos.isEmpty()) {
                Text("No hay actividades todavía. Crea una o sincroniza los datos.", fontSize = 16.sp)
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(eventos) { evento ->
                    Button(
                        onClick = { onElegir(evento.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(evento.nombre, fontSize = 17.sp)
                            Text("${evento.fecha} · ${evento.lugar}", fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PersonasScreen(usuario: Usuario, baseDatos: BaseDatos, onVolver: () -> Unit) {
    val asistentes = remember { baseDatos.listarUsuariosPorRol(Roles.ASISTENTE) }
    val voluntarios = remember { baseDatos.listarUsuariosPorRol(Roles.VOLUNTARIO) }
    val registros = remember { baseDatos.listarTodasAsistencias() }

    Scaffold(topBar = { BarraSyncPass(onVolver) }) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .padding(24.dp)
                .fillMaxSize()
        ) {
            item {
                Text("Asistentes registrados (${asistentes.size})", fontSize = 20.sp)
                Spacer(modifier = Modifier.height(8.dp))
                if (asistentes.isEmpty()) {
                    Text("Aún no hay cuentas con el perfil Asistente (externo).")
                }
            }
            items(asistentes) { persona ->
                Row(
                    modifier = Modifier.padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Person, contentDescription = null)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(persona.nombre)
                        Text(persona.correo, fontSize = 12.sp)
                    }
                }
                Divider()
            }

            if (usuario.rol == Roles.COORDINADOR) {
                item {
                    Spacer(modifier = Modifier.height(20.dp))
                    Text("Voluntarios (${voluntarios.size})", fontSize = 20.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    if (voluntarios.isEmpty()) {
                        Text("Aún no hay cuentas con el perfil Alumno (voluntario).")
                    }
                }
                items(voluntarios) { persona ->
                    Row(
                        modifier = Modifier.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(persona.nombre)
                            Text(persona.correo, fontSize = 12.sp)
                        }
                    }
                    Divider()
                }
            }

            item {
                Spacer(modifier = Modifier.height(20.dp))
                Text("Asistencias registradas (${registros.size})", fontSize = 20.sp)
                Spacer(modifier = Modifier.height(8.dp))
                if (registros.isEmpty()) {
                    Text("Todavía no se ha pasado lista en ninguna actividad.")
                }
            }
            items(registros) { par ->
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(par.first.nombreAsistente, fontSize = 16.sp)
                    Text("${par.second} · ${formatearFecha(par.first.marcaTiempo)}", fontSize = 12.sp)
                    Text(
                        textoEstado(par.first),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Divider()
            }
        }
    }
}

@Composable
fun MisAsistenciasScreen(usuario: Usuario, baseDatos: BaseDatos, onVolver: () -> Unit) {
    val registros = remember { baseDatos.listarAsistenciasDePersona(usuario.correo) }

    Scaffold(topBar = { BarraSyncPass(onVolver) }) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(24.dp)
                .fillMaxSize()
        ) {
            Text("Mis asistencias", fontSize = 26.sp)
            Spacer(modifier = Modifier.height(12.dp))

            if (registros.isEmpty()) {
                Text("Todavía no tienes asistencias registradas.")
            }

            LazyColumn {
                items(registros) { par ->
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        Text(par.second, fontSize = 16.sp)
                        Text(formatearFecha(par.first.marcaTiempo), fontSize = 12.sp)
                        Text(
                            textoEstado(par.first),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Divider()
                }
            }
        }
    }
}

@Composable
fun FormularioFuturoScreen(tipo: String, onVolver: () -> Unit) {
    val context = LocalContext.current
    val titulo: String
    val campos: List<String>
    val textoBoton: String
    if (tipo == "informe") {
        titulo = "Redactar informe"
        campos = listOf("Título del informe", "Resumen de la actividad", "Observaciones")
        textoBoton = "Guardar informe"
    } else {
        titulo = "Enviar formulario a los asistentes"
        campos = listOf("Pregunta de satisfacción (1 a 5)", "Pregunta sobre la utilidad del taller", "Comentarios")
        textoBoton = "Enviar formulario"
    }

    val valores = remember { mutableStateMapOf<String, String>() }

    Scaffold(topBar = { BarraSyncPass(onVolver) }) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(24.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Text(titulo, fontSize = 26.sp)
            Spacer(modifier = Modifier.height(16.dp))

            campos.forEach { campo ->
                OutlinedTextField(
                    value = valores[campo] ?: "",
                    onValueChange = { valores[campo] = it },
                    label = { Text(campo) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = { aviso(context, "Para una futura actualización") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text(textoBoton)
            }
        }
    }
}
