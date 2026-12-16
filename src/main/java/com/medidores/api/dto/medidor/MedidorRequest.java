package com.medidores.api.dto.medidor;

import com.medidores.api.model.enums.EstadoMedidor;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record MedidorRequest(
        @NotNull(message = "El clienteId es obligatorio")
        UUID clienteId,

        @NotBlank(message = "El número de serie es obligatorio")
        @Size(max = 50)
        String numeroSerie,

        @Size(max = 150)
        String ubicacionMedidor,

        @DecimalMin(value = "0.00", message = "La lectura inicial no puede ser negativa")
        BigDecimal lecturaInicial,

        @DecimalMin(value = "-90.0", message = "Latitud inválida")
        @DecimalMax(value = "90.0", message = "Latitud inválida")
        BigDecimal latitud,

        @DecimalMin(value = "-180.0", message = "Longitud inválida")
        @DecimalMax(value = "180.0", message = "Longitud inválida")
        BigDecimal longitud,

        Boolean ubicacionVerificada,

        EstadoMedidor estado
) {}
