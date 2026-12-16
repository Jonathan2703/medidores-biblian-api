package com.medidores.api.repository;

import com.medidores.api.model.entity.RutaMedidor;
import com.medidores.api.model.enums.EstadoRutaMedidor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RutaMedidorRepository extends JpaRepository<RutaMedidor, UUID> {

    @Query("""
            SELECT rm FROM RutaMedidor rm
            JOIN FETCH rm.medidor m
            JOIN FETCH m.cliente c
            WHERE rm.ruta.id = :rutaId
            ORDER BY rm.ordenVisita ASC
            """)
    List<RutaMedidor> findByRutaIdWithDetails(@Param("rutaId") UUID rutaId);

    @Query("""
            SELECT rm FROM RutaMedidor rm
            JOIN FETCH rm.medidor m
            JOIN FETCH m.cliente c
            WHERE rm.ruta.id IN :rutaIds
            ORDER BY rm.ruta.id ASC, rm.ordenVisita ASC
            """)
    List<RutaMedidor> findByRutaIdsWithDetails(@Param("rutaIds") Collection<UUID> rutaIds);

    Optional<RutaMedidor> findByPeriodoIdAndMedidorId(UUID periodoId, UUID medidorId);

    List<RutaMedidor> findByPeriodoIdAndMedidorIdIn(UUID periodoId, Collection<UUID> medidorIds);

    long countByRutaId(UUID rutaId);

    long countByRutaIdAndEstado(UUID rutaId, EstadoRutaMedidor estado);
}
