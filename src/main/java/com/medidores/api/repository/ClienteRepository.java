package com.medidores.api.repository;

import com.medidores.api.model.entity.Cliente;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ClienteRepository extends JpaRepository<Cliente, UUID> {

    boolean existsByCodigoClienteIgnoreCase(String codigoCliente);

    Optional<Cliente> findByCodigoClienteIgnoreCase(String codigoCliente);

    @Query("""
            SELECT c FROM Cliente c
            WHERE (:soloActivos = FALSE OR c.activo = TRUE)
              AND (
                    :q IS NULL
                    OR LOWER(c.nombreCompleto) LIKE LOWER(CONCAT('%', :q, '%'))
                    OR LOWER(c.codigoCliente)  LIKE LOWER(CONCAT('%', :q, '%'))
                    OR LOWER(c.direccion)      LIKE LOWER(CONCAT('%', :q, '%'))
                  )
            ORDER BY c.nombreCompleto ASC
            """)
    Page<Cliente> buscar(@Param("q") String q, @Param("soloActivos") boolean soloActivos, Pageable pageable);
}
