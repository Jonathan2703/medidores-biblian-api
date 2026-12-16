package com.medidores.api.repository;

import com.medidores.api.model.entity.Periodo;
import com.medidores.api.model.enums.EstadoPeriodo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PeriodoRepository extends JpaRepository<Periodo, UUID> {

    Optional<Periodo> findByAnioAndMes(Integer anio, Integer mes);

    boolean existsByAnioAndMes(Integer anio, Integer mes);

    List<Periodo> findAllByOrderByAnioDescMesDesc();

    Optional<Periodo> findFirstByEstadoOrderByAnioDescMesDesc(EstadoPeriodo estado);
}
