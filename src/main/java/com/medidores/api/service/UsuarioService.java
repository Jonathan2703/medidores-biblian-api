package com.medidores.api.service;

import com.medidores.api.common.exception.DuplicateResourceException;
import com.medidores.api.common.exception.ResourceNotFoundException;
import com.medidores.api.dto.auth.UsuarioResponse;
import com.medidores.api.dto.usuario.CreateUsuarioRequest;
import com.medidores.api.model.entity.Usuario;
import com.medidores.api.model.enums.RolUsuario;
import com.medidores.api.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar(RolUsuario rol) {
        List<Usuario> usuarios = (rol != null)
                ? usuarioRepository.findByRolAndActivoTrueOrderByNombreAsc(rol)
                : usuarioRepository.findAllByOrderByNombreAsc();
        return usuarios.stream().map(UsuarioResponse::from).toList();
    }

    @Transactional
    public UsuarioResponse crear(CreateUsuarioRequest request) {
        String email = request.email().trim().toLowerCase();
        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Ya existe un usuario con el email: " + email);
        }

        Usuario usuario = Usuario.builder()
                .nombre(request.nombre().trim())
                .email(email)
                .passwordHash(passwordEncoder.encode(request.password()))
                .rol(request.rol())
                .activo(true)
                .build();

        return UsuarioResponse.from(usuarioRepository.save(usuario));
    }

    @Transactional
    public UsuarioResponse cambiarEstado(UUID id, boolean activo) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado: " + id));
        usuario.setActivo(activo);
        return UsuarioResponse.from(usuarioRepository.save(usuario));
    }
}
