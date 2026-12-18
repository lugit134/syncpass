package com.syncpass.backend;

import java.util.List;
import java.util.ArrayList;

public class SyncRequest {
    public List<Usuario> usuarios = new ArrayList<>();
    public List<Evento> eventos = new ArrayList<>();
    public List<Asignacion> asignaciones = new ArrayList<>();
    public List<Asistencia> asistencias = new ArrayList<>();
    public List<Encuesta> encuestas = new ArrayList<>();
}
