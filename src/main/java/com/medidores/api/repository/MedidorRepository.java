package com.medidores.api.repository;

import com.medidores.api.model.entity.Medidor;
import com.medidores.api.model.enums.EstadoMedidor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MedidorRepository extends JpaRepository<Medidor, UUID> {

    boolean existsByNumeroSerieIgnoreCase(String numeroSerie);

    @Query("""
            SELECT m FROM Medidor m
            JOIN FETCH m.cliente c
            WHERE m.id = :id
            """)
    Optional<Medidor> findByIdWithCliente(@Param("id") UUID id);

    @Query("""
            SELECT m FROM Medidor m
            JOIN FETCH m.cliente c
            WHERE (:clienteId IS NULL OR c.id = :clienteId)
              AND (:estado IS NULL OR m.estado = :estado)
            ORDER BY c.nombreCompleto ASC, m.numeroSerie ASC
            """)
    List<Medidor> findAllWithCliente(@Param("clienteId") UUID clienteId, @Param("estado") EstadoMedidor estado);

    @Query("""
            SELECT m FROM Medidor m
            JOIN FETCH m.cliente c
            WHERE c.activo = TRUE AND m.estado = 'ACTIVO'
            ORDER BY c.nombreCompleto ASC, m.numeroSerie ASC
            """)
    List<Medidor> findAllActivosWithCliente();
}
