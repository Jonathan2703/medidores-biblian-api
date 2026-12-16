package com.medidores.api.controller;

import com.medidores.api.dto.cliente.ClienteHistorialResponse;
import com.medidores.api.dto.cliente.ClienteRequest;
import com.medidores.api.dto.cliente.ClienteResponse;
import com.medidores.api.dto.cliente.ReporteMensualResponse;
import com.medidores.api.service.ClienteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/clientes")
@RequiredArgsConstructor
@Tag(name = "Clientes", description = "Padrón de clientes, historial mes a mes y reporte mensual")
public class ClienteController {

    private final ClienteService clienteService;

    @GetMapping
    @Operation(summary = "Buscar y paginar clientes")
    public Page<ClienteResponse> buscar(@RequestParam(required = false) String q,
                                        @RequestParam(defaultValue = "true") boolean soloActivos,
                                        @PageableDefault(size = 20) Pageable pageable) {
        return clienteService.buscar(q, soloActivos, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener detalle de un cliente")
    public ClienteResponse obtenerPorId(@PathVariable UUID id) {
        return clienteService.obtenerPorId(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar un nuevo cliente")
    public ClienteResponse crear(@Valid @RequestBody ClienteRequest request) {
        return clienteService.crear(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Actualizar datos de un cliente")
    public ClienteResponse actualizar(@PathVariable UUID id, @Valid @RequestBody ClienteRequest request) {
        return clienteService.actualizar(id, request);
    }

    @GetMapping("/{id}/historial")
    @Operation(summary = "Consultar consumos y lecturas mes a mes de un cliente")
    public ClienteHistorialResponse historial(@PathVariable UUID id) {
        return clienteService.obtenerHistorial(id);
    }

    @GetMapping("/reporte-mensual")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Listar todos los clientes y sus lecturas/consumos de un mes específico")
    public ReporteMensualResponse reporteMensual(@RequestParam Integer anio, @RequestParam Integer mes) {
        return clienteService.obtenerReporteMensual(anio, mes);
    }
}
