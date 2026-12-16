package com.medidores.api.service;

import com.medidores.api.common.exception.ResourceNotFoundException;
import com.medidores.api.dto.auth.LoginRequest;
import com.medidores.api.dto.auth.LoginResponse;
import com.medidores.api.dto.auth.UsuarioResponse;
import com.medidores.api.model.entity.Usuario;
import com.medidores.api.repository.UsuarioRepository;
import com.medidores.api.security.CustomUserDetails;
import com.medidores.api.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UsuarioRepository usuarioRepository;

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email().trim().toLowerCase(), request.password())
        );

        CustomUserDetails principal = (CustomUserDetails) authentication.getPrincipal();
        String token = jwtService.generateToken(principal);

        Usuario usuario = usuarioRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));

        return new LoginResponse(
                token,
                "Bearer",
                jwtService.calculateExpirationInstant(),
                UsuarioResponse.from(usuario)
        );
    }

    @Transactional(readOnly = true)
    public UsuarioResponse obtenerPerfil(UUID usuarioId) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
        return UsuarioResponse.from(usuario);
    }
}
