package com.example.syncpass

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import java.util.UUID
import kotlin.math.roundToInt

@Composable
fun EscanerScreen(
    usuario: Usuario,
    baseDatos: BaseDatos,
    eventoId: String,
    onVolver: () -> Unit
) {
    val context = LocalContext.current
    val evento = remember { baseDatos.buscarEvento(eventoId) }

    var mensaje by remember { mutableStateOf("Listo para escanear") }
    var detalle by remember { mutableStateOf("") }
    var total by remember { mutableStateOf(0) }

    val procesarCodigo: (String) -> Unit = { contenido ->
        val partes = contenido.split("|")
        if (evento == null) {
            mensaje = "Actividad no encontrada"
            detalle = ""
        } else if (partes.size < 4 || partes[0] != "SYNCPASS") {
            mensaje = "Código QR no válido"
            detalle = ""
        } else if (partes[1] != eventoId && partes[1] != "general") {
            mensaje = "El QR pertenece a otra actividad"
            detalle = ""
        } else if (baseDatos.yaRegistrada(eventoId, partes[2])) {
            mensaje = "Esta persona ya fue registrada"
            detalle = partes[3]
        } else {
            val correoAsistente = partes[2]
            val nombreAsistente = partes[3]
            obtenerUbicacion(context) { ubicacion ->
                var valida = 0
                var lat = 0.0
                var lon = 0.0
                var textoUbicacion = "Sin ubicación: no se pudo validar el lugar"
                if (ubicacion != null) {
                    lat = ubicacion.latitude
                    lon = ubicacion.longitude
                    val distancia = distanciaMetros(lat, lon, evento.latitud, evento.longitud)
                    if (distancia <= evento.radio) {
                        valida = 1
                        textoUbicacion = "Ubicación válida (a ${distancia.toInt()} m de la actividad)"
                    } else {
                        textoUbicacion = "Fuera del radio permitido (a ${distancia.toInt()} m)"
                    }
                }
                val registro = AsistenciaDto(
                    id = UUID.randomUUID().toString(),
                    eventoId = eventoId,
                    correoAsistente = correoAsistente,
                    nombreAsistente = nombreAsistente,
                    marcaTiempo = System.currentTimeMillis(),
                    latitud = lat,
                    longitud = lon,
                    valida = valida,
                    registradoPor = usuario.correo
                )
                baseDatos.guardarAsistencia(registro, 0)
                total += 1
                mensaje = "Asistencia registrada"
                detalle = "$nombreAsistente\n$textoUbicacion\nPendiente de sincronizar"
            }
        }
    }

    val lanzadorEscaner = rememberLauncherForActivityResult(ScanContract()) { resultado ->
        val contenido = resultado.contents
        if (contenido != null) {
            procesarCodigo(contenido)
        } else {
            mensaje = "Escaneo cancelado"
            detalle = ""
        }
    }

    val lanzadorPermisoUbicacion = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    LaunchedEffect(Unit) {
        if (!hayPermisoUbicacion(context)) {
            lanzadorPermisoUbicacion.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val nombresPrueba = listOf(
        "Juan Pérez Yáñez",
        "Marcos Bustos Rodríguez",
        "Laura Palmer Pérez",
        "William Graham Gonzales",
        "Aníbal Rojas Coria",
        "Paula Villanueva Rivas"
    )

    Scaffold(topBar = { BarraSyncPass(onVolver) }) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(24.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Pasar lista", fontSize = 24.sp)
            Text(evento?.nombre ?: "", fontSize = 14.sp)
            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .background(Color.LightGray),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.QrCodeScanner,
                    contentDescription = null,
                    modifier = Modifier.size(110.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(mensaje, fontSize = 20.sp, color = MaterialTheme.colorScheme.primary)

            if (detalle.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Text(detalle, modifier = Modifier.padding(16.dp))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text("Lecturas en esta sesión: $total")
            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    val opciones = ScanOptions()
                    opciones.setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                    opciones.setPrompt("Enfoque el código QR")
                    opciones.setBeepEnabled(false)
                    opciones.setOrientationLocked(false)
                    lanzadorEscaner.launch(opciones)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text("Escanear código QR")
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = {
                    val posicion = (0 until nombresPrueba.size).random()
                    val correo = "asistente${posicion + 1}@syncpass.cl"
                    procesarCodigo("SYNCPASS|$eventoId|$correo|${nombresPrueba[posicion]}")
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text("Simular lectura de QR")
            }
        }
    }
}

@Composable
fun MiQRScreen(
    usuario: Usuario,
    baseDatos: BaseDatos,
    eventoId: String,
    onVolver: () -> Unit
) {
    val evento = remember { if (eventoId == "general") null else baseDatos.buscarEvento(eventoId) }
    val contenido = "SYNCPASS|$eventoId|${usuario.correo}|${usuario.nombre}"
    val imagen = remember(contenido) { generarQR(contenido).asImageBitmap() }

    Scaffold(topBar = { BarraSyncPass(onVolver) }) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(24.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Mi código QR", fontSize = 26.sp)
            Text(evento?.nombre ?: "Código personal para cualquier actividad", fontSize = 14.sp)
            Spacer(modifier = Modifier.height(24.dp))

            Image(
                bitmap = imagen,
                contentDescription = "Código QR de asistencia",
                modifier = Modifier.size(280.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))
            Text(usuario.nombre, fontSize = 18.sp)
            Text(usuario.correo, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(16.dp))
            Text("Muestra este código al voluntario para registrar tu asistencia")
        }
    }
}

@Composable
fun EncuestaScreen(
    usuario: Usuario,
    baseDatos: BaseDatos,
    eventoId: String,
    onVolver: () -> Unit
) {
    val context = LocalContext.current
    val yaRespondio = remember { baseDatos.yaRespondio(eventoId, usuario.correo) }

    var satisfaccion by remember { mutableStateOf(5f) }
    var utilidad by remember { mutableStateOf(5f) }
    var comentario by remember { mutableStateOf("") }

    Scaffold(topBar = { BarraSyncPass(onVolver) }) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(24.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Text("Encuesta de satisfacción", fontSize = 26.sp)
            Spacer(modifier = Modifier.height(16.dp))

            if (yaRespondio) {
                Text("Ya respondiste la encuesta de esta actividad. ¡Gracias!", fontSize = 18.sp)
            } else {
                Text("Satisfacción: ${satisfaccion.roundToInt()} de 5")
                Slider(
                    value = satisfaccion,
                    onValueChange = { satisfaccion = it },
                    valueRange = 1f..5f,
                    steps = 3
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text("Utilidad del taller: ${utilidad.roundToInt()} de 5")
                Slider(
                    value = utilidad,
                    onValueChange = { utilidad = it },
                    valueRange = 1f..5f,
                    steps = 3
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = comentario,
                    onValueChange = { comentario = it },
                    label = { Text("Comentarios (opcional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        val encuesta = EncuestaDto(
                            id = UUID.randomUUID().toString(),
                            eventoId = eventoId,
                            correo = usuario.correo,
                            satisfaccion = satisfaccion.roundToInt(),
                            utilidad = utilidad.roundToInt(),
                            comentario = comentario.trim(),
                            marcaTiempo = System.currentTimeMillis()
                        )
                        baseDatos.guardarEncuesta(encuesta, 0)
                        aviso(context, "Gracias por responder la encuesta")
                        onVolver()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Text("Enviar encuesta")
                }
            }
        }
    }
}
