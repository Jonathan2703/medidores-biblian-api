package com.medidores.api.dto.periodo;

import com.medidores.api.model.entity.Periodo;
import com.medidores.api.model.enums.EstadoPeriodo;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record PeriodoResponse(
        UUID id,
        Integer anio,
        Integer mes,
        LocalDate fechaInicio,
        LocalDate fechaFin,
        EstadoPeriodo estado,
        Instant createdAt
) {
    public static PeriodoResponse from(Periodo p) {
        return new PeriodoResponse(
                p.getId(),
                p.getAnio(),
                p.getMes(),
                p.getFechaInicio(),
                p.getFechaFin(),
                p.getEstado(),
                p.getCreatedAt()
        );
    }
}
