package com.syncpass.backend;

import java.util.List;

public class DescargaResponse {
    public List<Evento> eventos;
    public List<Asignacion> asignaciones;
    public List<Asistencia> asistencias;
    public List<Encuesta> encuestas;
    public List<Usuario> usuarios;
    public long serverTime;

    public DescargaResponse(List<Evento> eventos,
                            List<Asignacion> asignaciones,
                            List<Asistencia> asistencias,
                            List<Encuesta> encuestas,
                            List<Usuario> usuarios,
                            long serverTime) {
        this.eventos = eventos;
        this.asignaciones = asignaciones;
        this.asistencias = asistencias;
        this.encuestas = encuestas;
        this.usuarios = usuarios;
        this.serverTime = serverTime;
    }
}
