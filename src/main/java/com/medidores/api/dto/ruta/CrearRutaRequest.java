package com.medidores.api.dto.ruta;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record CrearRutaRequest(
        @NotNull(message = "El periodoId es obligatorio")
        UUID periodoId,

        @NotNull(message = "El lecturadorId es obligatorio")
        UUID lecturadorId,

        @NotBlank(message = "El nombre de la ruta es obligatorio")
        @Size(max = 100)
        String nombre,

        @NotEmpty(message = "Debe asignar al menos un medidor a la ruta")
        List<UUID> medidorIds
) {}
