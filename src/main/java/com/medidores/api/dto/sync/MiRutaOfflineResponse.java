package com.medidores.api.dto.sync;

import com.medidores.api.model.enums.EstadoPeriodo;
import com.medidores.api.model.enums.EstadoRuta;
import com.medidores.api.model.enums.EstadoRutaMedidor;
import com.medidores.api.model.enums.TipoIncidencia;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Paquete completo descargado por Flutter para operar 100% offline durante el mes,
 * incluyendo coordenadas GPS de cada medidor para búsqueda local por cercanía.
 */
public record MiRutaOfflineResponse(
        UUID periodoId,
        Integer anio,
        Integer mes,
        EstadoPeriodo estadoPeriodo,
        double radioCercaniaRecomendadoM,
        Instant fechaDescargaServidor,
        List<RutaOffline> rutas
) {
    public record RutaOffline(
            UUID rutaId,
            String nombre,
            EstadoRuta estado,
            List<MedidorRutaOffline> medidores
    ) {}

    public record MedidorRutaOffline(
            UUID rutaMedidorId,
            UUID medidorId,
            Integer ordenVisita,
            EstadoRutaMedidor estado,
            UUID clienteId,
            String codigoCliente,
            String clienteNombre,
            String telefono,
            String direccion,
            String referencia,
            String numeroSerie,
            String ubicacionMedidor,
            BigDecimal lecturaAnterior,
            BigDecimal latitud,
            BigDecimal longitud,
            boolean ubicacionVerificada,
            LecturaExistente lecturaRegistrada
    ) {}

    public record LecturaExistente(
            UUID lecturaId,
            BigDecimal lecturaActual,
            BigDecimal consumoM3,
            TipoIncidencia tipoIncidencia,
            String observaciones,
            Instant fechaLecturaDispositivo
    ) {}
}
