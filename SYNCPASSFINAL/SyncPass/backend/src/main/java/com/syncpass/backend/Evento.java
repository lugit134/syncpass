package com.syncpass.backend;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Evento {

    @Id
    public String id;

    public String nombre;
    public String fecha;
    public int cupos;
    public String lugar;
    public double latitud;
    public double longitud;
    public int radio;
    public String creadoPor;
    public long updatedAt;

    public long recibidoEn;
}
