package com.example.syncpass

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarraSyncPass(onVolver: (() -> Unit)?) {
    CenterAlignedTopAppBar(
        title = { Text("SyncPass") },
        navigationIcon = {
            if (onVolver != null) {
                IconButton(onClick = onVolver) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                }
            }
        }
    )
}

@Composable
fun BotonGrande(texto: String, icono: ImageVector, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        Icon(icono, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(texto, fontSize = 16.sp)
    }
}

fun aviso(context: Context, texto: String) {
    Toast.makeText(context, texto, Toast.LENGTH_LONG).show()
}

fun formatearFecha(milisegundos: Long): String {
    return SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.getDefault()).format(Date(milisegundos))
}

fun generarQR(texto: String): Bitmap {
    val tamano = 500
    val matriz = QRCodeWriter().encode(texto, BarcodeFormat.QR_CODE, tamano, tamano)
    val bitmap = Bitmap.createBitmap(tamano, tamano, Bitmap.Config.RGB_565)
    for (x in 0 until tamano) {
        for (y in 0 until tamano) {
            val color = if (matriz.get(x, y)) android.graphics.Color.BLACK else android.graphics.Color.WHITE
            bitmap.setPixel(x, y, color)
        }
    }
    return bitmap
}

fun hayPermisoUbicacion(context: Context): Boolean {
    val fina = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
    val gruesa = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
    return fina == PackageManager.PERMISSION_GRANTED || gruesa == PackageManager.PERMISSION_GRANTED
}

@SuppressLint("MissingPermission")
fun obtenerUbicacion(context: Context, alTerminar: (Location?) -> Unit) {
    if (!hayPermisoUbicacion(context)) {
        alTerminar(null)
        return
    }
    val cliente = LocationServices.getFusedLocationProviderClient(context)
    cliente.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
        .addOnSuccessListener { ubicacion ->
            if (ubicacion != null) {
                alTerminar(ubicacion)
            } else {
                buscarUltimaUbicacion(context, cliente, alTerminar)
            }
        }
        .addOnFailureListener {
            buscarUltimaUbicacion(context, cliente, alTerminar)
        }
}

@SuppressLint("MissingPermission")
private fun buscarUltimaUbicacion(
    context: Context,
    cliente: FusedLocationProviderClient,
    alTerminar: (Location?) -> Unit
) {
    cliente.lastLocation
        .addOnSuccessListener { ultima ->
            if (ultima != null) {
                alTerminar(ultima)
            } else {
                buscarConGestor(context, alTerminar)
            }
        }
        .addOnFailureListener {
            buscarConGestor(context, alTerminar)
        }
}

@SuppressLint("MissingPermission")
private fun buscarConGestor(context: Context, alTerminar: (Location?) -> Unit) {
    val gestor = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    val proveedores = gestor.getProviders(true).filter { it != LocationManager.PASSIVE_PROVIDER }

    var mejor: Location? = null
    for (proveedor in proveedores) {
        val ultima = gestor.getLastKnownLocation(proveedor)
        val actual = mejor
        if (ultima != null && (actual == null || ultima.time > actual.time)) {
            mejor = ultima
        }
    }
    if (mejor != null) {
        alTerminar(mejor)
        return
    }

    if (proveedores.isEmpty()) {
        alTerminar(null)
        return
    }

    var terminado = false
    val manejador = Handler(Looper.getMainLooper())

    val oyente = object : LocationListener {
        override fun onLocationChanged(ubicacion: Location) {
            if (!terminado) {
                terminado = true
                manejador.removeCallbacksAndMessages(null)
                gestor.removeUpdates(this)
                alTerminar(ubicacion)
            }
        }

        override fun onStatusChanged(proveedor: String?, estado: Int, extras: Bundle?) {
        }

        override fun onProviderEnabled(proveedor: String) {
        }

        override fun onProviderDisabled(proveedor: String) {
        }
    }

    try {
        for (proveedor in proveedores) {
            gestor.requestLocationUpdates(proveedor, 0L, 0f, oyente, Looper.getMainLooper())
        }
    } catch (e: Exception) {
        terminado = true
        alTerminar(null)
        return
    }

    manejador.postDelayed({
        if (!terminado) {
            terminado = true
            gestor.removeUpdates(oyente)
            alTerminar(null)
        }
    }, 10000)
}

fun distanciaMetros(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
    val resultado = FloatArray(1)
    Location.distanceBetween(lat1, lon1, lat2, lon2, resultado)
    return resultado[0]
}

@Composable
fun rememberSolicitarUbicacion(alRecibir: (Location?) -> Unit): () -> Unit {
    val context = LocalContext.current
    val destino by rememberUpdatedState(alRecibir)
    val lanzador = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permisos ->
        if (permisos.values.any { it }) {
            obtenerUbicacion(context) { destino(it) }
        } else {
            destino(null)
        }
    }
    return {
        if (hayPermisoUbicacion(context)) {
            obtenerUbicacion(context) { destino(it) }
        } else {
            lanzador.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }
}
