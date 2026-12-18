package com.syncpass.backend;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EncuestaRepository extends JpaRepository<Encuesta, String> {
    List<Encuesta> findByEventoId(String eventoId);

    List<Encuesta> findByRecibidoEnGreaterThan(long desde);
}
