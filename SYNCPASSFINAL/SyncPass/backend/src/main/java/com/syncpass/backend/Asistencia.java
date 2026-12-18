package com.syncpass.backend;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Asistencia {

    @Id
    public String id;

    public String eventoId;
    public String correoAsistente;
    public String nombreAsistente;
    public long marcaTiempo;
    public double latitud;
    public double longitud;
    public int valida;
    public String registradoPor;

    public long recibidoEn;
}
