package com.medidores.api.repository;

import com.medidores.api.model.entity.Ruta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RutaRepository extends JpaRepository<Ruta, UUID> {

    @Query("""
            SELECT r FROM Ruta r
            JOIN FETCH r.periodo p
            JOIN FETCH r.lecturador l
            JOIN FETCH r.asignadoPor a
            WHERE r.id = :id
            """)
    Optional<Ruta> findByIdWithDetails(@Param("id") UUID id);

    @Query("""
            SELECT r FROM Ruta r
            JOIN FETCH r.periodo p
            JOIN FETCH r.lecturador l
            JOIN FETCH r.asignadoPor a
            WHERE (:periodoId IS NULL OR p.id = :periodoId)
              AND (:lecturadorId IS NULL OR l.id = :lecturadorId)
            ORDER BY p.anio DESC, p.mes DESC, r.fechaAsignacion DESC
            """)
    List<Ruta> findAllWithDetails(@Param("periodoId") UUID periodoId, @Param("lecturadorId") UUID lecturadorId);

    @Query("""
            SELECT r FROM Ruta r
            JOIN FETCH r.periodo p
            JOIN FETCH r.lecturador l
            JOIN FETCH r.asignadoPor a
            WHERE l.id = :lecturadorId AND p.id = :periodoId
            ORDER BY r.fechaAsignacion ASC
            """)
    List<Ruta> findByLecturadorAndPeriodoWithDetails(@Param("lecturadorId") UUID lecturadorId,
                                                     @Param("periodoId") UUID periodoId);
}
