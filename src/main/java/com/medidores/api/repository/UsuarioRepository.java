package com.medidores.api.repository;

import com.medidores.api.model.entity.Usuario;
import com.medidores.api.model.enums.RolUsuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UsuarioRepository extends JpaRepository<Usuario, UUID> {

    Optional<Usuario> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    List<Usuario> findByRolAndActivoTrueOrderByNombreAsc(RolUsuario rol);

    List<Usuario> findAllByOrderByNombreAsc();
}
