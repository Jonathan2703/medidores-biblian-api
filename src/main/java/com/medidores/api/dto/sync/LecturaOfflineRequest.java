package com.medidores.api.dto.sync;

import com.medidores.api.model.enums.TipoIncidencia;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record LecturaOfflineRequest(
        @NotNull(message = "El id (UUID generado en el dispositivo) es obligatorio para idempotencia")
        UUID id,

        @NotNull(message = "El medidorId es obligatorio")
        UUID medidorId,

        @NotNull(message = "El periodoId es obligatorio")
        UUID periodoId,

        UUID rutaMedidorId,

        @DecimalMin(value = "0.00", message = "La lectura actual no puede ser negativa")
        BigDecimal lecturaActual,

        TipoIncidencia tipoIncidencia,

        String observaciones,

        @NotNull(message = "La latitud de captura GPS es obligatoria")
        @DecimalMin(value = "-90.0", message = "Latitud fuera de rango")
        @DecimalMax(value = "90.0", message = "Latitud fuera de rango")
        BigDecimal latitudCaptura,

        @NotNull(message = "La longitud de captura GPS es obligatoria")
        @DecimalMin(value = "-180.0", message = "Longitud fuera de rango")
        @DecimalMax(value = "180.0", message = "Longitud fuera de rango")
        BigDecimal longitudCaptura,

        @DecimalMin(value = "0.0", message = "La precisión GPS no puede ser negativa")
        BigDecimal precisionGpsM,

        @NotNull(message = "La fecha de lectura del dispositivo es obligatoria")
        Instant fechaLecturaDispositivo
) {}
