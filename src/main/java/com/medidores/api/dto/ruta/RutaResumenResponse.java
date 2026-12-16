package com.medidores.api.dto.ruta;

import com.medidores.api.model.enums.EstadoRuta;

import java.time.Instant;
import java.util.UUID;

public record RutaResumenResponse(
        UUID id,
        UUID periodoId,
        Integer anio,
        Integer mes,
        String nombre,
        EstadoRuta estado,
        UUID lecturadorId,
        String lecturadorNombre,
        Instant fechaAsignacion,
        long totalMedidores,
        long leidos,
        long conIncidencia,
        long pendientes
) {}
