package com.medidores.api.dto.auth;

import com.medidores.api.model.entity.Usuario;
import com.medidores.api.model.enums.RolUsuario;

import java.time.Instant;
import java.util.UUID;

public record UsuarioResponse(
        UUID id,
        String nombre,
        String email,
        RolUsuario rol,
        boolean activo,
        Instant createdAt
) {
    public static UsuarioResponse from(Usuario u) {
        return new UsuarioResponse(
                u.getId(),
                u.getNombre(),
                u.getEmail(),
                u.getRol(),
                u.isActivo(),
                u.getCreatedAt()
        );
    }
}
