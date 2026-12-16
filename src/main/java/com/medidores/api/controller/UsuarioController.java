package com.medidores.api.controller;

import com.medidores.api.dto.auth.UsuarioResponse;
import com.medidores.api.dto.usuario.CreateUsuarioRequest;
import com.medidores.api.model.enums.RolUsuario;
import com.medidores.api.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Usuarios", description = "Administración de administradores y lecturadores")
public class UsuarioController {

    private final UsuarioService usuarioService;

    @GetMapping
    @Operation(summary = "Listar usuarios (opcionalmente filtrado por rol)")
    public List<UsuarioResponse> listar(@RequestParam(required = false) RolUsuario rol) {
        return usuarioService.listar(rol);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear nuevo usuario")
    public UsuarioResponse crear(@Valid @RequestBody CreateUsuarioRequest request) {
        return usuarioService.crear(request);
    }

    @PatchMapping("/{id}/estado")
    @Operation(summary = "Activar o desactivar un usuario")
    public UsuarioResponse cambiarEstado(@PathVariable UUID id, @RequestParam boolean activo) {
        return usuarioService.cambiarEstado(id, activo);
    }
}
