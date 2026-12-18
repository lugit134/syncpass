package com.syncpass.backend;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

@RestController
@RequestMapping("/api/sync")
public class SyncController {

    private final UsuarioRepository usuarios;
    private final EventoRepository eventos;
    private final AsignacionRepository asignaciones;
    private final AsistenciaRepository asistencias;
    private final EncuestaRepository encuestas;

    public SyncController(UsuarioRepository usuarios,
                          EventoRepository eventos,
                          AsignacionRepository asignaciones,
                          AsistenciaRepository asistencias,
                          EncuestaRepository encuestas) {
        this.usuarios = usuarios;
        this.eventos = eventos;
        this.asignaciones = asignaciones;
        this.asistencias = asistencias;
        this.encuestas = encuestas;
    }

    @PostMapping
    @Transactional
    public SyncResponse subir(@RequestBody SyncRequest datos) {
        long ahora = System.currentTimeMillis();
        int recibidos = 0;

        for (Usuario u : datos.usuarios) {
            String correo = u.correo.toLowerCase();
            if (usuarios.findByCorreo(correo).isEmpty()) {
                u.id = null;
                u.correo = correo;
                u.recibidoEn = ahora;
                usuarios.save(u);
            }
            recibidos++;
        }

        for (Evento e : datos.eventos) {
            Optional<Evento> actual = eventos.findById(e.id);
            if (actual.isEmpty() || actual.get().updatedAt <= e.updatedAt) {
                e.recibidoEn = ahora;
                eventos.save(e);
            }
            recibidos++;
        }

        for (Asignacion a : datos.asignaciones) {
            Optional<Asignacion> actual = asignaciones.findById(a.id);
            if (actual.isEmpty() || actual.get().updatedAt <= a.updatedAt) {
                a.recibidoEn = ahora;
                asignaciones.save(a);
            }
            recibidos++;
        }

        for (Asistencia a : datos.asistencias) {
            a.recibidoEn = ahora;
            asistencias.save(a);
            recibidos++;
        }

        for (Encuesta e : datos.encuestas) {
            e.recibidoEn = ahora;
            encuestas.save(e);
            recibidos++;
        }

        return new SyncResponse(recibidos, ahora);
    }

    @GetMapping("/descarga")
    public DescargaResponse descargar(@RequestParam(defaultValue = "0") long desde) {
        long ahora = System.currentTimeMillis();
        return new DescargaResponse(
                eventos.findByRecibidoEnGreaterThan(desde),
                asignaciones.findByRecibidoEnGreaterThan(desde),
                asistencias.findByRecibidoEnGreaterThan(desde),
                encuestas.findByRecibidoEnGreaterThan(desde),
                usuarios.findByRecibidoEnGreaterThan(desde),
                ahora
        );
    }
}
