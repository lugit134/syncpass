package com.syncpass.backend;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AsistenciaRepository extends JpaRepository<Asistencia, String> {
    List<Asistencia> findByEventoId(String eventoId);

    List<Asistencia> findByRecibidoEnGreaterThan(long desde);
}
