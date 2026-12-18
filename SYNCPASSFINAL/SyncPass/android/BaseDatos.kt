package com.example.syncpass

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

object Roles {
    const val COORDINADOR = "Docente (administrador)"
    const val VOLUNTARIO = "Alumno (voluntario)"
    const val ASISTENTE = "Asistente (externo)"
    val lista = listOf(COORDINADOR, VOLUNTARIO, ASISTENTE)
}

data class Usuario(val nombre: String, val correo: String, val rol: String)

private fun Cursor.texto(columna: String): String = getString(getColumnIndexOrThrow(columna))
private fun Cursor.entero(columna: String): Int = getInt(getColumnIndexOrThrow(columna))
private fun Cursor.largo(columna: String): Long = getLong(getColumnIndexOrThrow(columna))
private fun Cursor.decimal(columna: String): Double = getDouble(getColumnIndexOrThrow(columna))

class BaseDatos(context: Context) : SQLiteOpenHelper(context, "syncpass.db", null, 2) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE usuarios (id INTEGER PRIMARY KEY AUTOINCREMENT, nombre TEXT NOT NULL, " +
                    "correo TEXT NOT NULL UNIQUE, clave TEXT NOT NULL, rol TEXT NOT NULL, " +
                    "is_synced INTEGER NOT NULL DEFAULT 0)"
        )
        db.execSQL(
            "CREATE TABLE eventos (id TEXT PRIMARY KEY, nombre TEXT NOT NULL, fecha TEXT NOT NULL, " +
                    "cupos INTEGER NOT NULL, lugar TEXT NOT NULL, latitud REAL NOT NULL, " +
                    "longitud REAL NOT NULL, radio INTEGER NOT NULL, creado_por TEXT NOT NULL, " +
                    "updated_at INTEGER NOT NULL, is_synced INTEGER NOT NULL DEFAULT 0)"
        )
        db.execSQL(
            "CREATE TABLE asignaciones (id TEXT PRIMARY KEY, evento_id TEXT NOT NULL, " +
                    "correo_voluntario TEXT NOT NULL, activa INTEGER NOT NULL, " +
                    "updated_at INTEGER NOT NULL, is_synced INTEGER NOT NULL DEFAULT 0)"
        )
        db.execSQL(
            "CREATE TABLE asistencias (id TEXT PRIMARY KEY, evento_id TEXT NOT NULL, " +
                    "correo_asistente TEXT NOT NULL, nombre_asistente TEXT NOT NULL, " +
                    "marca_tiempo INTEGER NOT NULL, latitud REAL NOT NULL, longitud REAL NOT NULL, " +
                    "valida INTEGER NOT NULL, registrado_por TEXT NOT NULL, " +
                    "is_synced INTEGER NOT NULL DEFAULT 0)"
        )
        db.execSQL(
            "CREATE TABLE encuestas (id TEXT PRIMARY KEY, evento_id TEXT NOT NULL, " +
                    "correo TEXT NOT NULL, satisfaccion INTEGER NOT NULL, utilidad INTEGER NOT NULL, " +
                    "comentario TEXT NOT NULL, marca_tiempo INTEGER NOT NULL, " +
                    "is_synced INTEGER NOT NULL DEFAULT 0)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS usuarios")
        db.execSQL("DROP TABLE IF EXISTS eventos")
        db.execSQL("DROP TABLE IF EXISTS asignaciones")
        db.execSQL("DROP TABLE IF EXISTS asistencias")
        db.execSQL("DROP TABLE IF EXISTS encuestas")
        onCreate(db)
    }

    private fun <T> consultar(sql: String, args: Array<String>? = null, leer: (Cursor) -> T): List<T> {
        val lista = ArrayList<T>()
        val cursor = readableDatabase.rawQuery(sql, args)
        while (cursor.moveToNext()) {
            lista.add(leer(cursor))
        }
        cursor.close()
        return lista
    }

    private fun contar(sql: String, args: Array<String>? = null): Int {
        val cursor = readableDatabase.rawQuery(sql, args)
        var numero = 0
        if (cursor.moveToFirst()) {
            numero = cursor.getInt(0)
        }
        cursor.close()
        return numero
    }

    fun registrarUsuario(nombre: String, correo: String, clave: String, rol: String): Boolean {
        val valores = ContentValues()
        valores.put("nombre", nombre)
        valores.put("correo", correo.lowercase())
        valores.put("clave", clave)
        valores.put("rol", rol)
        valores.put("is_synced", 0)
        return writableDatabase.insert("usuarios", null, valores) != -1L
    }

    fun guardarUsuarioDescargado(usuario: UsuarioDto) {
        val valores = ContentValues()
        valores.put("nombre", usuario.nombre)
        valores.put("correo", usuario.correo.lowercase())
        valores.put("clave", usuario.clave)
        valores.put("rol", usuario.rol)
        valores.put("is_synced", 1)
        writableDatabase.insertWithOnConflict("usuarios", null, valores, SQLiteDatabase.CONFLICT_IGNORE)
    }

    fun iniciarSesion(correo: String, clave: String): Usuario? {
        val lista = consultar(
            "SELECT nombre, correo, rol FROM usuarios WHERE correo = ? AND clave = ?",
            arrayOf(correo.lowercase(), clave)
        ) { Usuario(it.texto("nombre"), it.texto("correo"), it.texto("rol")) }
        return lista.firstOrNull()
    }

    fun listarVoluntarios(): List<Usuario> {
        return consultar(
            "SELECT nombre, correo, rol FROM usuarios WHERE rol = ? ORDER BY nombre",
            arrayOf(Roles.VOLUNTARIO)
        ) { Usuario(it.texto("nombre"), it.texto("correo"), it.texto("rol")) }
    }

    private fun leerEvento(c: Cursor): EventoDto {
        return EventoDto(
            c.texto("id"),
            c.texto("nombre"),
            c.texto("fecha"),
            c.entero("cupos"),
            c.texto("lugar"),
            c.decimal("latitud"),
            c.decimal("longitud"),
            c.entero("radio"),
            c.texto("creado_por"),
            c.largo("updated_at")
        )
    }

    fun guardarEvento(e: EventoDto, sincronizado: Int) {
        val valores = ContentValues()
        valores.put("id", e.id)
        valores.put("nombre", e.nombre)
        valores.put("fecha", e.fecha)
        valores.put("cupos", e.cupos)
        valores.put("lugar", e.lugar)
        valores.put("latitud", e.latitud)
        valores.put("longitud", e.longitud)
        valores.put("radio", e.radio)
        valores.put("creado_por", e.creadoPor)
        valores.put("updated_at", e.updatedAt)
        valores.put("is_synced", sincronizado)
        writableDatabase.insertWithOnConflict("eventos", null, valores, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun listarEventos(): List<EventoDto> {
        return consultar("SELECT * FROM eventos ORDER BY updated_at DESC") { leerEvento(it) }
    }

    fun listarEventosDeVoluntario(correo: String): List<EventoDto> {
        return consultar(
            "SELECT e.* FROM eventos e INNER JOIN asignaciones a ON a.evento_id = e.id " +
                    "WHERE a.correo_voluntario = ? AND a.activa = 1 ORDER BY e.updated_at DESC",
            arrayOf(correo.lowercase())
        ) { leerEvento(it) }
    }

    fun buscarEvento(id: String): EventoDto? {
        return consultar("SELECT * FROM eventos WHERE id = ?", arrayOf(id)) { leerEvento(it) }.firstOrNull()
    }

    fun guardarAsignacion(a: AsignacionDto, sincronizado: Int) {
        val valores = ContentValues()
        valores.put("id", a.id)
        valores.put("evento_id", a.eventoId)
        valores.put("correo_voluntario", a.correoVoluntario)
        valores.put("activa", a.activa)
        valores.put("updated_at", a.updatedAt)
        valores.put("is_synced", sincronizado)
        writableDatabase.insertWithOnConflict("asignaciones", null, valores, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun guardarAsignaciones(eventoId: String, seleccionados: Set<String>, todos: List<String>) {
        val ahora = System.currentTimeMillis()
        for (correo in todos) {
            val activa = if (seleccionados.contains(correo)) 1 else 0
            guardarAsignacion(AsignacionDto("$eventoId|$correo", eventoId, correo, activa, ahora), 0)
        }
    }

    fun correosAsignados(eventoId: String): List<String> {
        return consultar(
            "SELECT correo_voluntario FROM asignaciones WHERE evento_id = ? AND activa = 1",
            arrayOf(eventoId)
        ) { it.texto("correo_voluntario") }
    }

    private fun leerAsistencia(c: Cursor): AsistenciaDto {
        return AsistenciaDto(
            c.texto("id"),
            c.texto("evento_id"),
            c.texto("correo_asistente"),
            c.texto("nombre_asistente"),
            c.largo("marca_tiempo"),
            c.decimal("latitud"),
            c.decimal("longitud"),
            c.entero("valida"),
            c.texto("registrado_por")
        )
    }

    fun guardarAsistencia(a: AsistenciaDto, sincronizado: Int) {
        val valores = ContentValues()
        valores.put("id", a.id)
        valores.put("evento_id", a.eventoId)
        valores.put("correo_asistente", a.correoAsistente)
        valores.put("nombre_asistente", a.nombreAsistente)
        valores.put("marca_tiempo", a.marcaTiempo)
        valores.put("latitud", a.latitud)
        valores.put("longitud", a.longitud)
        valores.put("valida", a.valida)
        valores.put("registrado_por", a.registradoPor)
        valores.put("is_synced", sincronizado)
        writableDatabase.insertWithOnConflict("asistencias", null, valores, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun listarAsistencias(eventoId: String): List<AsistenciaDto> {
        return consultar(
            "SELECT * FROM asistencias WHERE evento_id = ? ORDER BY marca_tiempo DESC",
            arrayOf(eventoId)
        ) { leerAsistencia(it) }
    }

    fun yaRegistrada(eventoId: String, correo: String): Boolean {
        return contar(
            "SELECT COUNT(*) FROM asistencias WHERE evento_id = ? AND correo_asistente = ?",
            arrayOf(eventoId, correo)
        ) > 0
    }

    private fun leerEncuesta(c: Cursor): EncuestaDto {
        return EncuestaDto(
            c.texto("id"),
            c.texto("evento_id"),
            c.texto("correo"),
            c.entero("satisfaccion"),
            c.entero("utilidad"),
            c.texto("comentario"),
            c.largo("marca_tiempo")
        )
    }

    fun guardarEncuesta(e: EncuestaDto, sincronizado: Int) {
        val valores = ContentValues()
        valores.put("id", e.id)
        valores.put("evento_id", e.eventoId)
        valores.put("correo", e.correo)
        valores.put("satisfaccion", e.satisfaccion)
        valores.put("utilidad", e.utilidad)
        valores.put("comentario", e.comentario)
        valores.put("marca_tiempo", e.marcaTiempo)
        valores.put("is_synced", sincronizado)
        writableDatabase.insertWithOnConflict("encuestas", null, valores, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun yaRespondio(eventoId: String, correo: String): Boolean {
        return contar(
            "SELECT COUNT(*) FROM encuestas WHERE evento_id = ? AND correo = ?",
            arrayOf(eventoId, correo)
        ) > 0
    }

    fun resumenEncuestas(eventoId: String): Triple<Int, Double, Double> {
        val cursor = readableDatabase.rawQuery(
            "SELECT COUNT(*), AVG(satisfaccion), AVG(utilidad) FROM encuestas WHERE evento_id = ?",
            arrayOf(eventoId)
        )
        var resumen = Triple(0, 0.0, 0.0)
        if (cursor.moveToFirst()) {
            resumen = Triple(cursor.getInt(0), cursor.getDouble(1), cursor.getDouble(2))
        }
        cursor.close()
        return resumen
    }

    fun obtenerPendientes(): SyncRequest {
        val usuarios = consultar("SELECT * FROM usuarios WHERE is_synced = 0") {
            UsuarioDto(null, it.texto("nombre"), it.texto("correo"), it.texto("clave"), it.texto("rol"))
        }
        val eventos = consultar("SELECT * FROM eventos WHERE is_synced = 0") { leerEvento(it) }
        val asignaciones = consultar("SELECT * FROM asignaciones WHERE is_synced = 0") {
            AsignacionDto(
                it.texto("id"),
                it.texto("evento_id"),
                it.texto("correo_voluntario"),
                it.entero("activa"),
                it.largo("updated_at")
            )
        }
        val asistencias = consultar("SELECT * FROM asistencias WHERE is_synced = 0") { leerAsistencia(it) }
        val encuestas = consultar("SELECT * FROM encuestas WHERE is_synced = 0") { leerEncuesta(it) }
        return SyncRequest(usuarios, eventos, asignaciones, asistencias, encuestas)
    }

    fun marcarSincronizados(p: SyncRequest) {
        val db = writableDatabase
        for (u in p.usuarios) {
            db.execSQL("UPDATE usuarios SET is_synced = 1 WHERE correo = ?", arrayOf<Any>(u.correo))
        }
        for (e in p.eventos) {
            db.execSQL("UPDATE eventos SET is_synced = 1 WHERE id = ?", arrayOf<Any>(e.id))
        }
        for (a in p.asignaciones) {
            db.execSQL("UPDATE asignaciones SET is_synced = 1 WHERE id = ?", arrayOf<Any>(a.id))
        }
        for (a in p.asistencias) {
            db.execSQL("UPDATE asistencias SET is_synced = 1 WHERE id = ?", arrayOf<Any>(a.id))
        }
        for (e in p.encuestas) {
            db.execSQL("UPDATE encuestas SET is_synced = 1 WHERE id = ?", arrayOf<Any>(e.id))
        }
    }

    fun listarUsuariosPorRol(rol: String): List<Usuario> {
        return consultar(
            "SELECT nombre, correo, rol FROM usuarios WHERE rol = ? ORDER BY nombre",
            arrayOf(rol)
        ) { Usuario(it.texto("nombre"), it.texto("correo"), it.texto("rol")) }
    }

    fun listarTodasAsistencias(): List<Pair<AsistenciaDto, String>> {
        return consultar(
            "SELECT a.*, COALESCE(e.nombre, 'Actividad') AS evento_nombre FROM asistencias a " +
                    "LEFT JOIN eventos e ON e.id = a.evento_id ORDER BY a.marca_tiempo DESC"
        ) { Pair(leerAsistencia(it), it.texto("evento_nombre")) }
    }

    fun listarAsistenciasDePersona(correo: String): List<Pair<AsistenciaDto, String>> {
        return consultar(
            "SELECT a.*, COALESCE(e.nombre, 'Actividad') AS evento_nombre FROM asistencias a " +
                    "LEFT JOIN eventos e ON e.id = a.evento_id WHERE a.correo_asistente = ? " +
                    "ORDER BY a.marca_tiempo DESC",
            arrayOf(correo.lowercase())
        ) { Pair(leerAsistencia(it), it.texto("evento_nombre")) }
    }

    fun guardarDescarga(d: DescargaResponse) {
        for (u in d.usuarios) {
            guardarUsuarioDescargado(u)
        }
        for (a in d.asistencias) {
            if (contar("SELECT COUNT(*) FROM asistencias WHERE id = ?", arrayOf(a.id)) == 0) {
                guardarAsistencia(a, 1)
            }
        }
        for (e in d.encuestas) {
            if (contar("SELECT COUNT(*) FROM encuestas WHERE id = ?", arrayOf(e.id)) == 0) {
                guardarEncuesta(e, 1)
            }
        }
        for (e in d.eventos) {
            val locales = consultar("SELECT updated_at FROM eventos WHERE id = ?", arrayOf(e.id)) {
                it.largo("updated_at")
            }
            if (locales.isEmpty() || e.updatedAt > locales[0]) {
                guardarEvento(e, 1)
            }
        }
        for (a in d.asignaciones) {
            val locales = consultar("SELECT updated_at FROM asignaciones WHERE id = ?", arrayOf(a.id)) {
                it.largo("updated_at")
            }
            if (locales.isEmpty() || a.updatedAt > locales[0]) {
                guardarAsignacion(a, 1)
            }
        }
    }

    fun pendientesPorTabla(): List<Pair<String, Int>> {
        return listOf(
            "Usuarios" to contar("SELECT COUNT(*) FROM usuarios WHERE is_synced = 0"),
            "Actividades" to contar("SELECT COUNT(*) FROM eventos WHERE is_synced = 0"),
            "Voluntarios asignados" to contar("SELECT COUNT(*) FROM asignaciones WHERE is_synced = 0"),
            "Asistencias" to contar("SELECT COUNT(*) FROM asistencias WHERE is_synced = 0"),
            "Encuestas" to contar("SELECT COUNT(*) FROM encuestas WHERE is_synced = 0")
        )
    }
}
