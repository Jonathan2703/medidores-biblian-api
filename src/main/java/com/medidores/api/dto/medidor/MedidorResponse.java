package com.medidores.api.dto.medidor;

import com.medidores.api.model.entity.Medidor;
import com.medidores.api.model.enums.EstadoMedidor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record MedidorResponse(
        UUID id,
        UUID clienteId,
        String codigoCliente,
        String clienteNombre,
        String numeroSerie,
        String ubicacionMedidor,
        BigDecimal lecturaInicial,
        BigDecimal ultimaLectura,
        Instant fechaUltimaLectura,
        BigDecimal latitud,
        BigDecimal longitud,
        BigDecimal precisionUbicacionM,
        boolean ubicacionVerificada,
        EstadoMedidor estado
) {
    public static MedidorResponse from(Medidor m) {
        return new MedidorResponse(
                m.getId(),
                m.getCliente().getId(),
                m.getCliente().getCodigoCliente(),
                m.getCliente().getNombreCompleto(),
                m.getNumeroSerie(),
                m.getUbicacionMedidor(),
                m.getLecturaInicial(),
                m.getUltimaLectura(),
                m.getFechaUltimaLectura(),
                m.getLatitud(),
                m.getLongitud(),
                m.getPrecisionUbicacionM(),
                m.isUbicacionVerificada(),
                m.getEstado()
        );
    }
}
