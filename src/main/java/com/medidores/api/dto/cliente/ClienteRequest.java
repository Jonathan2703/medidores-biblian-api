package com.medidores.api.dto.cliente;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClienteRequest(
        @NotBlank(message = "El código de cliente es obligatorio")
        @Size(max = 30)
        String codigoCliente,

        @NotBlank(message = "El nombre completo es obligatorio")
        @Size(max = 150)
        String nombreCompleto,

        @Size(max = 30)
        String documentoIdentidad,

        @Size(max = 30)
        String telefono,

        @NotBlank(message = "La dirección es obligatoria")
        String direccion,

        String referencia,

        Boolean activo
) {}
