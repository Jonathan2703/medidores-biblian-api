package com.medidores.api.controller;

import com.medidores.api.dto.periodo.PeriodoRequest;
import com.medidores.api.dto.periodo.PeriodoResponse;
import com.medidores.api.service.PeriodoService;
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
@RequestMapping("/api/periodos")
@RequiredArgsConstructor
@Tag(name = "Períodos", description = "Ciclos mensuales de lectura")
public class PeriodoController {

    private final PeriodoService periodoService;

    @GetMapping
    @Operation(summary = "Listar períodos ordenados del más reciente al más antiguo")
    public List<PeriodoResponse> listar() {
        return periodoService.listar();
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Abrir un nuevo período mensual")
    public PeriodoResponse crear(@Valid @RequestBody PeriodoRequest request) {
        return periodoService.crear(request);
    }

    @PostMapping("/{id}/cerrar")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Cerrar un período mensual para impedir nuevas lecturas")
    public PeriodoResponse cerrar(@PathVariable UUID id) {
        return periodoService.cerrar(id);
    }
}
