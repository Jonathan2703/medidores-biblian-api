package com.medidores.api.dto.cliente;

import com.medidores.api.model.enums.TipoIncidencia;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ClienteHistorialResponse(
        ClienteResponse cliente,
        List<LecturaHistorialItem> historial
) {
    public record LecturaHistorialItem(
            UUID lecturaId,
            UUID medidorId,
            String numeroSerie,
            Integer anio,
            Integer mes,
            BigDecimal lecturaAnterior,
            BigDecimal lecturaActual,
            BigDecimal consumoM3,
            TipoIncidencia tipoIncidencia,
            String observaciones,
            BigDecimal latitudCaptura,
            BigDecimal longitudCaptura,
            BigDecimal distanciaMedidorM,
            String lecturadorNombre,
            Instant fechaLecturaDispositivo,
            Instant fechaSincronizacion
    ) {}
}
