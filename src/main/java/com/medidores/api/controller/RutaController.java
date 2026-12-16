package com.medidores.api.controller;

import com.medidores.api.dto.ruta.CrearRutaRequest;
import com.medidores.api.dto.ruta.RutaDetalleResponse;
import com.medidores.api.dto.ruta.RutaResumenResponse;
import com.medidores.api.security.CustomUserDetails;
import com.medidores.api.service.RutaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/rutas")
@RequiredArgsConstructor
@Tag(name = "Rutas", description = "Asignación mensual de medidores a lecturadores")
public class RutaController {

    private final RutaService rutaService;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Listar rutas con métricas de avance")
    public List<RutaResumenResponse> listar(@RequestParam(required = false) UUID periodoId,
                                            @RequestParam(required = false) UUID lecturadorId) {
        return rutaService.listar(periodoId, lecturadorId);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Consultar el detalle de una ruta y sus medidores")
    public RutaDetalleResponse obtenerDetalle(@PathVariable UUID id) {
        return rutaService.obtenerDetalle(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear ruta y asignar uno o varios medidores a un lecturador")
    public RutaDetalleResponse crear(@Valid @RequestBody CrearRutaRequest request,
                                     @AuthenticationPrincipal CustomUserDetails admin) {
        return rutaService.crear(request, admin.getId());
    }
}
