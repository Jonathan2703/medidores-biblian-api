package com.medidores.api.dto.ruta;

import com.medidores.api.model.enums.EstadoRuta;
import com.medidores.api.model.enums.EstadoRutaMedidor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record RutaDetalleResponse(
        UUID id,
        UUID periodoId,
        Integer anio,
        Integer mes,
        String nombre,
        EstadoRuta estado,
        UUID lecturadorId,
        String lecturadorNombre,
        String asignadoPorNombre,
        Instant fechaAsignacion,
        long totalMedidores,
        long leidos,
        long conIncidencia,
        long pendientes,
        List<RutaMedidorItem> medidores
) {
    public record RutaMedidorItem(
            UUID rutaMedidorId,
            UUID medidorId,
            Integer ordenVisita,
            EstadoRutaMedidor estado,
            String numeroSerie,
            String ubicacionMedidor,
            BigDecimal ultimaLectura,
            BigDecimal latitud,
            BigDecimal longitud,
            UUID clienteId,
            String codigoCliente,
            String clienteNombre,
            String direccion,
            String referencia
    ) {}
}
