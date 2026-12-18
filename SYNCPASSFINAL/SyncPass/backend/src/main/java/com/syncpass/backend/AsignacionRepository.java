package com.syncpass.backend;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AsignacionRepository extends JpaRepository<Asignacion, String> {
    List<Asignacion> findByRecibidoEnGreaterThan(long desde);
}
