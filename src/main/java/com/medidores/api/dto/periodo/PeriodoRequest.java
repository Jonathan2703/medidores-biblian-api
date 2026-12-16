package com.medidores.api.dto.periodo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record PeriodoRequest(
        @NotNull(message = "El año es obligatorio")
        @Min(value = 2020, message = "Año mínimo 2020")
        @Max(value = 2100, message = "Año máximo 2100")
        Integer anio,

        @NotNull(message = "El mes es obligatorio")
        @Min(value = 1, message = "Mes entre 1 y 12")
        @Max(value = 12, message = "Mes entre 1 y 12")
        Integer mes,

        LocalDate fechaInicio,
        LocalDate fechaFin
) {}
