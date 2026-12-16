package com.medidores.api.repository;

import com.medidores.api.model.entity.Lectura;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LecturaRepository extends JpaRepository<Lectura, UUID> {

    Optional<Lectura> findByMedidorIdAndPeriodoId(UUID medidorId, UUID periodoId);

    @Query("""
            SELECT l FROM Lectura l
            JOIN FETCH l.medidor m
            JOIN FETCH l.periodo p
            JOIN FETCH l.lecturador u
            WHERE m.cliente.id = :clienteId
            ORDER BY p.anio DESC, p.mes DESC, m.numeroSerie ASC
            """)
    List<Lectura> findHistorialByClienteId(@Param("clienteId") UUID clienteId);

    @Query("""
            SELECT l FROM Lectura l
            JOIN FETCH l.medidor m
            JOIN FETCH m.cliente c
            JOIN FETCH l.periodo p
            JOIN FETCH l.lecturador u
            WHERE p.id = :periodoId
            ORDER BY c.nombreCompleto ASC, m.numeroSerie ASC
            """)
    List<Lectura> findByPeriodoIdWithDetails(@Param("periodoId") UUID periodoId);

    List<Lectura> findByPeriodoIdAndMedidorIdIn(UUID periodoId, Collection<UUID> medidorIds);
}
