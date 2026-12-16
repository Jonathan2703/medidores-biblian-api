package com.medidores.api.dto.cliente;

import com.medidores.api.model.enums.TipoIncidencia;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ReporteMensualResponse(
        UUID periodoId,
        Integer anio,
        Integer mes,
        int totalMedidoresActivos,
        int totalLeidos,
        int totalConIncidencia,
        int totalPendientes,
        BigDecimal consumoTotalM3,
        List<ReporteMensualItem> items
) {
    public record ReporteMensualItem(
            UUID clienteId,
            String codigoCliente,
            String nombreCompleto,
            String direccion,
            UUID medidorId,
            String numeroSerie,
            String estadoLectura, // LEIDO, CON_INCIDENCIA, PENDIENTE
            BigDecimal lecturaAnterior,
            BigDecimal lecturaActual,
            BigDecimal consumoM3,
            TipoIncidencia tipoIncidencia,
            String observaciones,
            Instant fechaLectura
    ) {}
}
