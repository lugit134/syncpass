package com.syncpass.backend;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EventoRepository extends JpaRepository<Evento, String> {
    List<Evento> findByRecibidoEnGreaterThan(long desde);
}
