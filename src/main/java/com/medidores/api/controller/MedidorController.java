package com.medidores.api.controller;

import com.medidores.api.dto.medidor.ActualizarUbicacionRequest;
import com.medidores.api.dto.medidor.MedidorRequest;
import com.medidores.api.dto.medidor.MedidorResponse;
import com.medidores.api.model.enums.EstadoMedidor;
import com.medidores.api.service.MedidorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/medidores")
@RequiredArgsConstructor
@Tag(name = "Medidores", description = "Gestión de medidores y coordenadas GPS")
public class MedidorController {

    private final MedidorService medidorService;

    @GetMapping
    @Operation(summary = "Listar medidores por cliente o estado")
    public List<MedidorResponse> listar(@RequestParam(required = false) UUID clienteId,
                                        @RequestParam(required = false) EstadoMedidor estado) {
        return medidorService.listar(clienteId, estado);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener medidor por ID")
    public MedidorResponse obtenerPorId(@PathVariable UUID id) {
        return medidorService.obtenerPorId(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear medidor asociado a un cliente")
    public MedidorResponse crear(@Valid @RequestBody MedidorRequest request) {
        return medidorService.crear(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Actualizar datos de un medidor")
    public MedidorResponse actualizar(@PathVariable UUID id, @Valid @RequestBody MedidorRequest request) {
        return medidorService.actualizar(id, request);
    }

    @PatchMapping("/{id}/ubicacion")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Fijar o verificar coordenadas GPS de un medidor")
    public MedidorResponse actualizarUbicacion(@PathVariable UUID id,
                                               @Valid @RequestBody ActualizarUbicacionRequest request) {
        return medidorService.actualizarUbicacion(id, request);
    }
}
