package com.syncpass.backend;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Asignacion {

    @Id
    public String id;

    public String eventoId;
    public String correoVoluntario;
    public int activa;
    public long updatedAt;

    public long recibidoEn;
}
