package com.example.syncpass

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Divider
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.UUID

@Composable
fun EventosScreen(
    usuario: Usuario,
    baseDatos: BaseDatos,
    onVolver: () -> Unit,
    onElegir: (String) -> Unit,
    onCrear: () -> Unit
) {
    val visibles = remember { eventosVisibles(usuario, baseDatos) }
    val eventos = visibles.first

    Scaffold(
        topBar = { BarraSyncPass(onVolver) },
        floatingActionButton = {
            if (usuario.rol == Roles.COORDINADOR) {
                FloatingActionButton(onClick = onCrear) {
                    Icon(Icons.Default.Add, contentDescription = "Crear actividad")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(24.dp)
                .fillMaxSize()
        ) {
            Text("Actividades", fontSize = 26.sp)
            Spacer(modifier = Modifier.height(16.dp))

            if (visibles.second) {
                Text("Aún no tienes actividades asignadas, se muestran todas.", fontSize = 13.sp)
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (eventos.isEmpty()) {
                val ayuda = when (usuario.rol) {
                    Roles.COORDINADOR -> "Aún no hay actividades. Toca el botón + para crear una."
                    Roles.VOLUNTARIO -> "Todavía no tienes actividades asignadas."
                    else -> "No hay actividades disponibles. Prueba sincronizando los datos."
                }
                Text(ayuda, fontSize = 16.sp)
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
fun CrearEventoScreen(usuario: Usuario, baseDatos: BaseDatos, onVolver: () -> Unit) {
    val context = LocalContext.current

    var nombre by remember { mutableStateOf("") }
    var fecha by remember { mutableStateOf("") }
    var cupos by remember { mutableStateOf("") }
    var lugar by remember { mutableStateOf("") }
    var latitud by remember { mutableStateOf("") }
    var longitud by remember { mutableStateOf("") }
    var radio by remember { mutableStateOf("100") }
    var mensajeError by remember { mutableStateOf("") }

    val pedirUbicacion: () -> Unit = {
        obtenerUbicacion(context) { ubicacion ->
            if (ubicacion != null) {
                latitud = ubicacion.latitude.toString()
                longitud = ubicacion.longitude.toString()
            } else {
                aviso(context, "No se pudo obtener la ubicación. Revisa que el GPS esté activado (en el emulador: botón ... > Location > Set Location)")
            }
        }
    }

    val lanzadorPermiso = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permisos ->
        if (permisos.values.any { it }) {
            pedirUbicacion()
        } else {
            aviso(context, "Se necesita el permiso de ubicación")
        }
    }

    Scaffold(topBar = { BarraSyncPass(onVolver) }) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(24.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Text("Crear actividad", fontSize = 26.sp)
            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it },
                label = { Text("Nombre de la actividad") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = fecha,
                onValueChange = { fecha = it },
                label = { Text("Fecha y hora (ej: 10-12-2026 15:00)") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = cupos,
                onValueChange = { cupos = it },
                label = { Text("Cupos máximos") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = lugar,
                onValueChange = { lugar = it },
                label = { Text("Recinto / dirección") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = latitud,
                onValueChange = { latitud = it },
                label = { Text("Latitud") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = longitud,
                onValueChange = { longitud = it },
                label = { Text("Longitud") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    if (hayPermisoUbicacion(context)) {
                        pedirUbicacion()
                    } else {
                        lanzadorPermiso.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text("Usar mi ubicación actual")
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = radio,
                onValueChange = { radio = it },
                label = { Text("Radio permitido (metros)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            if (mensajeError.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(mensajeError, color = MaterialTheme.colorScheme.error)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    val numeroCupos = cupos.toIntOrNull()
                    val lat = latitud.trim().toDoubleOrNull()
                    val lon = longitud.trim().toDoubleOrNull()
                    val metros = radio.toIntOrNull()
                    if (nombre.isBlank() || fecha.isBlank() || lugar.isBlank()) {
                        mensajeError = "Completa nombre, fecha y lugar"
                    } else if (numeroCupos == null || numeroCupos <= 0) {
                        mensajeError = "Los cupos deben ser un número mayor a 0"
                    } else if (lat == null || lon == null) {
                        mensajeError = "Ingresa la latitud y la longitud (o usa tu ubicación)"
                    } else if (metros == null || metros <= 0) {
                        mensajeError = "El radio debe ser un número mayor a 0"
                    } else {
                        val evento = EventoDto(
                            id = UUID.randomUUID().toString(),
                            nombre = nombre.trim(),
                            fecha = fecha.trim(),
                            cupos = numeroCupos,
                            lugar = lugar.trim(),
                            latitud = lat,
                            longitud = lon,
                            radio = metros,
                            creadoPor = usuario.correo,
                            updatedAt = System.currentTimeMillis()
                        )
                        baseDatos.guardarEvento(evento, 0)
                        aviso(context, "Actividad creada")
                        onVolver()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text("Guardar actividad")
            }
        }
    }
}

@Composable
fun DetalleEventoScreen(
    usuario: Usuario,
    baseDatos: BaseDatos,
    eventoId: String,
    onVolver: () -> Unit,
    onIr: (String) -> Unit
) {
    val evento = remember { baseDatos.buscarEvento(eventoId) }
    var textoUbicacion by remember { mutableStateOf("") }

    val verificarUbicacion = rememberSolicitarUbicacion { ubicacion ->
        if (ubicacion == null || evento == null) {
            textoUbicacion = "No se pudo obtener la ubicación. Revisa que el GPS esté activado"
        } else {
            val distancia = distanciaMetros(
                ubicacion.latitude,
                ubicacion.longitude,
                evento.latitud,
                evento.longitud
            )
            textoUbicacion = if (distancia <= evento.radio) {
                "Estás dentro del radio permitido (a ${distancia.toInt()} m de la actividad)"
            } else {
                "Estás fuera del radio permitido (a ${distancia.toInt()} m de la actividad)"
            }
        }
    }

    Scaffold(topBar = { BarraSyncPass(onVolver) }) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(24.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            if (evento == null) {
                Text("Actividad no encontrada", fontSize = 20.sp)
            } else {
                Text(evento.nombre, fontSize = 26.sp)
                Spacer(modifier = Modifier.height(12.dp))

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Fecha: ${evento.fecha}")
                        Text("Lugar: ${evento.lugar}")
                        Text("Cupos: ${evento.cupos}")
                        Text("Coordenadas: ${evento.latitud}, ${evento.longitud}")
                        Text("Radio permitido: ${evento.radio} m")
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                BotonGrande("Verificar mi ubicación", Icons.Default.LocationOn) { verificarUbicacion() }
                if (textoUbicacion.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(textoUbicacion, fontSize = 15.sp, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.height(12.dp))

                if (usuario.rol == Roles.COORDINADOR) {
                    BotonGrande("Asignar voluntarios", Icons.Default.Person) { onIr("asignar/$eventoId") }
                    Spacer(modifier = Modifier.height(12.dp))
                    BotonGrande("Pasar lista (escanear QR)", Icons.Default.QrCodeScanner) { onIr("escaner/$eventoId") }
                    Spacer(modifier = Modifier.height(12.dp))
                    BotonGrande("Ver lista de asistencia", Icons.Default.Search) { onIr("lista/$eventoId") }
                    Spacer(modifier = Modifier.height(12.dp))
                    BotonGrande("Informe de la actividad", Icons.Default.Edit) { onIr("informe/$eventoId") }
                }

                if (usuario.rol == Roles.VOLUNTARIO) {
                    BotonGrande("Pasar lista (escanear QR)", Icons.Default.QrCodeScanner) { onIr("escaner/$eventoId") }
                    Spacer(modifier = Modifier.height(12.dp))
                    BotonGrande("Ver lista de asistencia", Icons.Default.Search) { onIr("lista/$eventoId") }
                }

                if (usuario.rol == Roles.ASISTENTE) {
                    BotonGrande("Mi código QR", Icons.Default.QrCodeScanner) { onIr("miqr/$eventoId") }
                    Spacer(modifier = Modifier.height(12.dp))
                    BotonGrande("Responder encuesta", Icons.Default.Star) { onIr("encuesta/$eventoId") }
                }
            }
        }
    }
}

@Composable
fun AsignarVoluntariosScreen(baseDatos: BaseDatos, eventoId: String, onVolver: () -> Unit) {
    val context = LocalContext.current
    val voluntarios = remember { baseDatos.listarVoluntarios() }
    val seleccionados = remember {
        mutableStateListOf<String>().apply { addAll(baseDatos.correosAsignados(eventoId)) }
    }

    Scaffold(topBar = { BarraSyncPass(onVolver) }) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(24.dp)
                .fillMaxSize()
        ) {
            Text("Asignar voluntarios", fontSize = 26.sp)
            Spacer(modifier = Modifier.height(12.dp))

            if (voluntarios.isEmpty()) {
                Text("No hay voluntarios registrados. Crea cuentas con el perfil Alumno (voluntario).")
            }

            LazyColumn(modifier = Modifier.weight(1f)) {
                items(voluntarios) { voluntario ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = seleccionados.contains(voluntario.correo),
                            onCheckedChange = { marcado ->
                                if (marcado) {
                                    if (!seleccionados.contains(voluntario.correo)) {
                                        seleccionados.add(voluntario.correo)
                                    }
                                } else {
                                    seleccionados.remove(voluntario.correo)
                                }
                            }
                        )
                        Column {
                            Text(voluntario.nombre)
                            Text(voluntario.correo, fontSize = 12.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = {
                    baseDatos.guardarAsignaciones(
                        eventoId,
                        seleccionados.toSet(),
                        voluntarios.map { it.correo }
                    )
                    aviso(context, "Voluntarios asignados")
                    onVolver()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text("Guardar asignación")
            }
        }
    }
}

@Composable
fun ListaAsistenciaScreen(
    usuario: Usuario,
    baseDatos: BaseDatos,
    eventoId: String,
    onVolver: () -> Unit
) {
    var recarga by remember { mutableStateOf(0) }
    val asistencias = remember(recarga) { baseDatos.listarAsistencias(eventoId) }
    var nombreManual by remember { mutableStateOf("") }

    Scaffold(topBar = { BarraSyncPass(onVolver) }) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(24.dp)
                .fillMaxSize()
        ) {
            Text("Lista de asistencia", fontSize = 26.sp)
            Text("Total registrados: ${asistencias.size}", fontSize = 14.sp)
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = nombreManual,
                onValueChange = { nombreManual = it },
                label = { Text("Registrar manualmente (nombre)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    val nombre = nombreManual.trim()
                    if (nombre.isNotEmpty()) {
                        val registro = AsistenciaDto(
                            id = UUID.randomUUID().toString(),
                            eventoId = eventoId,
                            correoAsistente = "manual-" + UUID.randomUUID().toString().take(6),
                            nombreAsistente = nombre,
                            marcaTiempo = System.currentTimeMillis(),
                            latitud = 0.0,
                            longitud = 0.0,
                            valida = 1,
                            registradoPor = usuario.correo
                        )
                        baseDatos.guardarAsistencia(registro, 0)
                        nombreManual = ""
                        recarga += 1
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Agregar a la lista")
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(modifier = Modifier.weight(1f)) {
                items(asistencias) { registro ->
                    val estado = if (registro.correoAsistente.startsWith("manual-")) {
                        "Registro manual"
                    } else if (registro.valida == 1) {
                        "Ubicación válida"
                    } else {
                        "Ubicación no válida"
                    }
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        Text(registro.nombreAsistente, fontSize = 16.sp)
                        Text(formatearFecha(registro.marcaTiempo), fontSize = 12.sp)
                        Text(estado, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    }
                    Divider()
                }
            }
        }
    }
}

@Composable
fun InformeScreen(baseDatos: BaseDatos, eventoId: String, onVolver: () -> Unit) {
    val evento = remember { baseDatos.buscarEvento(eventoId) }
    val asistencias = remember { baseDatos.listarAsistencias(eventoId) }
    val resumen = remember { baseDatos.resumenEncuestas(eventoId) }

    Scaffold(topBar = { BarraSyncPass(onVolver) }) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(24.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Text("Informe de la actividad", fontSize = 26.sp)
            Spacer(modifier = Modifier.height(16.dp))

            if (evento == null) {
                Text("Actividad no encontrada")
            } else {
                val validas = asistencias.count { it.valida == 1 }
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(evento.nombre, fontSize = 20.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Fecha: ${evento.fecha}")
                        Text("Lugar: ${evento.lugar}")
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Asistentes registrados: ${asistencias.size} de ${evento.cupos} cupos")
                        Text("Con ubicación válida: $validas")
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Encuestas respondidas: ${resumen.first}")
                        Text("Satisfacción promedio: ${"%.1f".format(resumen.second)} de 5")
                        Text("Utilidad promedio: ${"%.1f".format(resumen.third)} de 5")
                    }
                }
            }
        }
    }
}
