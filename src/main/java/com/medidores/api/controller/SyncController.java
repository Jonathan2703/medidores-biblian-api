package com.medidores.api.controller;

import com.medidores.api.dto.sync.MiRutaOfflineResponse;
import com.medidores.api.dto.sync.SyncLecturasBatchRequest;
import com.medidores.api.dto.sync.SyncLecturasBatchResponse;
import com.medidores.api.security.CustomUserDetails;
import com.medidores.api.service.SyncService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/sync")
@RequiredArgsConstructor
@Tag(name = "Sincronización Offline", description = "Descarga de rutas con GPS y sincronización en lote de lecturas offline")
public class SyncController {

    private final SyncService syncService;

    @GetMapping("/mi-ruta")
    @Operation(summary = "Descargar la ruta mensual del lecturador (incluye latitud/longitud y lectura anterior para trabajar offline)")
    public MiRutaOfflineResponse descargarMiRuta(@AuthenticationPrincipal CustomUserDetails user,
                                                 @RequestParam(required = false) Integer anio,
                                                 @RequestParam(required = false) Integer mes) {
        return syncService.descargarMiRuta(user.getId(), anio, mes);
    }

    @PostMapping("/lecturas")
    @Operation(summary = "Sincronizar lote de lecturas tomadas offline con idempotencia por UUID y auto-georreferenciación GPS")
    public SyncLecturasBatchResponse sincronizarLecturas(@AuthenticationPrincipal CustomUserDetails user,
                                                         @Valid @RequestBody SyncLecturasBatchRequest request) {
        return syncService.sincronizarLecturas(user.getId(), user.getRol(), request);
    }
}
