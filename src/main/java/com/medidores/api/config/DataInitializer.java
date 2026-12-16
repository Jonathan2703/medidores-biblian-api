package com.medidores.api.config;

import com.medidores.api.model.entity.Usuario;
import com.medidores.api.model.enums.RolUsuario;
import com.medidores.api.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DataInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (usuarioRepository.count() > 0) {
            return;
        }

        Usuario admin = Usuario.builder()
                .nombre("Administrador General")
                .email("admin@medidores.local")
                .passwordHash(passwordEncoder.encode("Admin123!"))
                .rol(RolUsuario.ADMIN)
                .activo(true)
                .build();

        Usuario lecturador = Usuario.builder()
                .nombre("Juan Lecturador")
                .email("lecturador@medidores.local")
                .passwordHash(passwordEncoder.encode("Lecturador123!"))
                .rol(RolUsuario.LECTURADOR)
                .activo(true)
                .build();

        usuarioRepository.save(admin);
        usuarioRepository.save(lecturador);

        log.info("Usuarios iniciales creados -> ADMIN: admin@medidores.local / Admin123! | LECTURADOR: lecturador@medidores.local / Lecturador123!");
    }
}
