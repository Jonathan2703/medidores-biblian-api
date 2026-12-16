package com.medidores.api.dto.cliente;

import com.medidores.api.model.entity.Cliente;

import java.time.Instant;
import java.util.UUID;

public record ClienteResponse(
        UUID id,
        String codigoCliente,
        String nombreCompleto,
        String documentoIdentidad,
        String telefono,
        String direccion,
        String referencia,
        boolean activo,
        Instant createdAt
) {
    public static ClienteResponse from(Cliente c) {
        return new ClienteResponse(
                c.getId(),
                c.getCodigoCliente(),
                c.getNombreCompleto(),
                c.getDocumentoIdentidad(),
                c.getTelefono(),
                c.getDireccion(),
                c.getReferencia(),
                c.isActivo(),
                c.getCreatedAt()
        );
    }
}
