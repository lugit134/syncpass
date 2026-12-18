package com.syncpass.backend;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/eventos")
public class EventoController {

    private final EventoRepository eventos;
    private final AsistenciaRepository asistencias;
    private final EncuestaRepository encuestas;

    public EventoController(EventoRepository eventos,
                            AsistenciaRepository asistencias,
                            EncuestaRepository encuestas) {
        this.eventos = eventos;
        this.asistencias = asistencias;
        this.encuestas = encuestas;
    }

    @GetMapping
    public List<Evento> listar() {
        return eventos.findAll();
    }

    @GetMapping("/{id}/asistencias")
    public List<Asistencia> asistencias(@PathVariable String id) {
        return asistencias.findByEventoId(id);
    }

    @GetMapping("/{id}/encuestas")
    public List<Encuesta> encuestas(@PathVariable String id) {
        return encuestas.findByEventoId(id);
    }
}
