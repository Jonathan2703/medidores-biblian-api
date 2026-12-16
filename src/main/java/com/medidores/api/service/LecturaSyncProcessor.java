package com.medidores.api.service;

import com.medidores.api.common.util.GeoUtils;
import com.medidores.api.config.SyncProperties;
import com.medidores.api.dto.sync.LecturaOfflineRequest;
import com.medidores.api.dto.sync.SyncLecturasBatchResponse.EstadoSync;
import com.medidores.api.dto.sync.SyncLecturasBatchResponse.SyncItemResult;
import com.medidores.api.model.entity.Lectura;
import com.medidores.api.model.entity.Medidor;
import com.medidores.api.model.entity.Periodo;
import com.medidores.api.model.entity.Ruta;
import com.medidores.api.model.entity.RutaMedidor;
import com.medidores.api.model.entity.Usuario;
import com.medidores.api.model.enums.EstadoPeriodo;
import com.medidores.api.model.enums.EstadoRuta;
import com.medidores.api.model.enums.EstadoRutaMedidor;
import com.medidores.api.model.enums.RolUsuario;
import com.medidores.api.model.enums.TipoIncidencia;
import com.medidores.api.repository.LecturaRepository;
import com.medidores.api.repository.MedidorRepository;
import com.medidores.api.repository.PeriodoRepository;
import com.medidores.api.repository.RutaMedidorRepository;
import com.medidores.api.repository.RutaRepository;
import com.medidores.api.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Procesa cada lectura offline en su propia transacción REQUIRES_NEW para garantizar:
 * 1) Idempotencia por UUID y por (medidor, período).
 * 2) Resiliencia parcial en lotes: si una lectura falla, las demás se guardan sin rollback global.
 * 3) Auto-georreferenciación inteligente del medidor cuando la precisión GPS es adecuada.
 */
@Component
@RequiredArgsConstructor
public class LecturaSyncProcessor {

    private final LecturaRepository lecturaRepository;
    private final MedidorRepository medidorRepository;
    private final PeriodoRepository periodoRepository;
    private final RutaMedidorRepository rutaMedidorRepository;
    private final RutaRepository rutaRepository;
    private final UsuarioRepository usuarioRepository;
    private final SyncProperties syncProperties;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public SyncItemResult procesarLectura(LecturaOfflineRequest req, UUID usuarioId, RolUsuario rol) {
        // 1. Idempotencia directa por UUID generado en Flutter
        Optional<Lectura> existentePorId = lecturaRepository.findById(req.id());
        if (existentePorId.isPresent()) {
            Lectura l = existentePorId.get();
            return new SyncItemResult(
                    req.id(), req.medidorId(), EstadoSync.YA_EXISTIA,
                    l.getConsumoM3(), l.getDistanciaMedidorM(), false,
                    "Lectura ya sincronizada previamente"
            );
        }

        // 2. Idempotencia / conflicto por (medidor, período)
        Optional<Lectura> existentePorPeriodo = lecturaRepository
                .findByMedidorIdAndPeriodoId(req.medidorId(), req.periodoId());
        if (existentePorPeriodo.isPresent()) {
            Lectura l = existentePorPeriodo.get();
            if (l.getLecturador().getId().equals(usuarioId)) {
                return new SyncItemResult(
                        req.id(), req.medidorId(), EstadoSync.YA_EXISTIA,
                        l.getConsumoM3(), l.getDistanciaMedidorM(), false,
                        "Ya existía una lectura tuya para este medidor en el período"
                );
            }
            return rechazar(req, "Este medidor ya fue leído en este período por otro usuario");
        }

        // 3. Validar período abierto
        Periodo periodo = periodoRepository.findById(req.periodoId()).orElse(null);
        if (periodo == null) {
            return rechazar(req, "Período no encontrado: " + req.periodoId());
        }
        if (periodo.getEstado() != EstadoPeriodo.ABIERTO) {
            return rechazar(req, "El período %d-%02d ya está CERRADO".formatted(periodo.getAnio(), periodo.getMes()));
        }

        // 4. Validar medidor y lecturador
        Medidor medidor = medidorRepository.findById(req.medidorId()).orElse(null);
        if (medidor == null) {
            return rechazar(req, "Medidor no encontrado: " + req.medidorId());
        }

        Usuario lecturador = usuarioRepository.findById(usuarioId).orElse(null);
        if (lecturador == null || !lecturador.isActivo()) {
            return rechazar(req, "Lecturador inválido o inactivo");
        }

        // 5. Resolver RutaMedidor y validar pertenencia de la ruta
        RutaMedidor rutaMedidor = resolverRutaMedidor(req);
        if (rutaMedidor != null && rol != RolUsuario.ADMIN
                && !rutaMedidor.getRuta().getLecturador().getId().equals(usuarioId)) {
            return rechazar(req, "Este medidor no pertenece a tu ruta asignada en este período");
        }

        // 6. Validar lectura vs incidencia y calcular consumo en m3
        TipoIncidencia incidencia = req.tipoIncidencia() != null ? req.tipoIncidencia() : TipoIncidencia.NINGUNA;
        BigDecimal lecturaAnterior = medidor.getUltimaLectura();
        BigDecimal lecturaActual = req.lecturaActual();
        BigDecimal consumoM3 = null;

        if (incidencia == TipoIncidencia.NINGUNA) {
            if (lecturaActual == null) {
                return rechazar(req, "La lectura actual es obligatoria cuando no hay incidencia");
            }
            if (lecturaActual.compareTo(lecturaAnterior) < 0) {
                return rechazar(req, "La lectura actual (" + lecturaActual
                        + ") no puede ser menor que la lectura anterior (" + lecturaAnterior + ")");
            }
            consumoM3 = lecturaActual.subtract(lecturaAnterior);
        } else {
            lecturaActual = null;
        }

        // 7. Calcular distancia contra ubicación conocida del medidor + auto-georreferenciación
        BigDecimal distanciaMedidorM = GeoUtils.distanceMeters(
                medidor.getLatitud(), medidor.getLongitud(),
                req.latitudCaptura(), req.longitudCaptura()
        );
        boolean ubicacionActualizada = actualizarUbicacionMedidorSiAplica(medidor, req);

        // 8. Persistir lectura
        Lectura lectura = Lectura.builder()
                .id(req.id())
                .medidor(medidor)
                .periodo(periodo)
                .rutaMedidor(rutaMedidor)
                .lecturador(lecturador)
                .lecturaAnterior(lecturaAnterior)
                .lecturaActual(lecturaActual)
                .consumoM3(consumoM3)
                .tipoIncidencia(incidencia)
                .observaciones(req.observaciones() != null && !req.observaciones().isBlank()
                        ? req.observaciones().trim() : null)
                .latitudCaptura(req.latitudCaptura())
                .longitudCaptura(req.longitudCaptura())
                .precisionGpsM(req.precisionGpsM())
                .distanciaMedidorM(distanciaMedidorM)
                .fechaLecturaDispositivo(req.fechaLecturaDispositivo())
                .fechaSincronizacion(Instant.now())
                .build();

        lecturaRepository.saveAndFlush(lectura);

        // 9. Actualizar caché de última lectura del medidor
        if (incidencia == TipoIncidencia.NINGUNA) {
            medidor.setUltimaLectura(lecturaActual);
            medidor.setFechaUltimaLectura(req.fechaLecturaDispositivo());
        }
        medidorRepository.save(medidor);

        // 10. Actualizar estado del punto en la ruta y estado global de la ruta
        if (rutaMedidor != null) {
            rutaMedidor.setEstado(incidencia == TipoIncidencia.NINGUNA
                    ? EstadoRutaMedidor.LEIDO
                    : EstadoRutaMedidor.CON_INCIDENCIA);
            rutaMedidorRepository.saveAndFlush(rutaMedidor);

            Ruta ruta = rutaMedidor.getRuta();
            long pendientes = rutaMedidorRepository.countByRutaIdAndEstado(ruta.getId(), EstadoRutaMedidor.PENDIENTE);
            ruta.setEstado(pendientes == 0 ? EstadoRuta.COMPLETADA : EstadoRuta.EN_PROGRESO);
            rutaRepository.save(ruta);
        }

        return new SyncItemResult(
                req.id(),
                req.medidorId(),
                EstadoSync.ACEPTADA,
                consumoM3,
                distanciaMedidorM,
                ubicacionActualizada,
                "Lectura sincronizada correctamente"
        );
    }

    private RutaMedidor resolverRutaMedidor(LecturaOfflineRequest req) {
        if (req.rutaMedidorId() != null) {
            Optional<RutaMedidor> byId = rutaMedidorRepository.findById(req.rutaMedidorId());
            if (byId.isPresent()
                    && byId.get().getMedidor().getId().equals(req.medidorId())
                    && byId.get().getPeriodo().getId().equals(req.periodoId())) {
                return byId.get();
            }
        }
        return rutaMedidorRepository.findByPeriodoIdAndMedidorId(req.periodoId(), req.medidorId()).orElse(null);
    }

    /**
     * Si el medidor aún no tiene coordenadas, las aprende de la lectura.
     * Si ya tiene pero no está verificada manualmente, solo la mejora si el nuevo GPS es más preciso
     * y cumple el umbral configurado (ej. <= 25 metros).
     */
    private boolean actualizarUbicacionMedidorSiAplica(Medidor medidor, LecturaOfflineRequest req) {
        if (medidor.getLatitud() == null || medidor.getLongitud() == null) {
            medidor.setLatitud(req.latitudCaptura());
            medidor.setLongitud(req.longitudCaptura());
            medidor.setPrecisionUbicacionM(req.precisionGpsM());
            return true;
        }

        if (medidor.isUbicacionVerificada() || req.precisionGpsM() == null) {
            return false;
        }

        boolean precisionAceptable = req.precisionGpsM().compareTo(syncProperties.maxGpsAccuracyMeters()) <= 0;
        boolean mejoraPrecision = medidor.getPrecisionUbicacionM() == null
                || req.precisionGpsM().compareTo(medidor.getPrecisionUbicacionM()) < 0;

        if (precisionAceptable && mejoraPrecision) {
            medidor.setLatitud(req.latitudCaptura());
            medidor.setLongitud(req.longitudCaptura());
            medidor.setPrecisionUbicacionM(req.precisionGpsM());
            return true;
        }
        return false;
    }

    private SyncItemResult rechazar(LecturaOfflineRequest req, String motivo) {
        return new SyncItemResult(
                req.id(), req.medidorId(), EstadoSync.RECHAZADA,
                null, null, false, motivo
        );
    }
}
