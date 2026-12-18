package com.syncpass.backend;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Encuesta {

    @Id
    public String id;

    public String eventoId;
    public String correo;
    public int satisfaccion;
    public int utilidad;

    @Column(length = 1000)
    public String comentario;

    public long marcaTiempo;

    public long recibidoEn;
}
