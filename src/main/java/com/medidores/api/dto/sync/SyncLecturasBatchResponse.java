package com.medidores.api.dto.sync;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record SyncLecturasBatchResponse(
        int totalRecibidas,
        int aceptadas,
        int yaExistian,
        int rechazadas,
        Instant fechaSincronizacion,
        List<SyncItemResult> resultados
) {
    public enum EstadoSync {
        ACEPTADA,
        YA_EXISTIA,
        RECHAZADA
    }

    public record SyncItemResult(
            UUID lecturaId,
            UUID medidorId,
            EstadoSync estado,
            BigDecimal consumoM3,
            BigDecimal distanciaMedidorM,
            boolean ubicacionMedidorActualizada,
            String mensaje
    ) {}
}
