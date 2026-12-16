package com.medidores.api.service;

import com.medidores.api.config.SyncProperties;
import com.medidores.api.dto.sync.LecturaOfflineRequest;
import com.medidores.api.dto.sync.MiRutaOfflineResponse;
import com.medidores.api.dto.sync.SyncLecturasBatchRequest;
import com.medidores.api.dto.sync.SyncLecturasBatchResponse;
import com.medidores.api.dto.sync.SyncLecturasBatchResponse.EstadoSync;
import com.medidores.api.dto.sync.SyncLecturasBatchResponse.SyncItemResult;
import com.medidores.api.model.entity.Cliente;
import com.medidores.api.model.entity.Lectura;
import com.medidores.api.model.entity.Medidor;
import com.medidores.api.model.entity.Periodo;
import com.medidores.api.model.entity.Ruta;
import com.medidores.api.model.entity.RutaMedidor;
import com.medidores.api.model.enums.RolUsuario;
import com.medidores.api.repository.LecturaRepository;
import com.medidores.api.repository.RutaMedidorRepository;
import com.medidores.api.repository.RutaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SyncService {

    private final PeriodoService periodoService;
    private final RutaRepository rutaRepository;
    private final RutaMedidorRepository rutaMedidorRepository;
    private final LecturaRepository lecturaRepository;
    private final LecturaSyncProcessor lecturaSyncProcessor;
    private final SyncProperties syncProperties;

    @Transactional(readOnly = true)
    public MiRutaOfflineResponse descargarMiRuta(UUID lecturadorId, Integer anio, Integer mes) {
        Periodo periodo = periodoService.resolverPeriodoParaRuta(anio, mes);
        List<Ruta> rutas = rutaRepository.findByLecturadorAndPeriodoWithDetails(lecturadorId, periodo.getId());

        if (rutas.isEmpty()) {
            return new MiRutaOfflineResponse(
                    periodo.getId(),
                    periodo.getAnio(),
                    periodo.getMes(),
                    periodo.getEstado(),
                    syncProperties.defaultProximityRadiusMeters(),
                    Instant.now(),
                    List.of()
            );
        }

        List<UUID> rutaIds = rutas.stream().map(Ruta::getId).toList();
        List<RutaMedidor> todosItems = rutaMedidorRepository.findByRutaIdsWithDetails(rutaIds);

        List<UUID> medidorIds = todosItems.stream()
                .map(rm -> rm.getMedidor().getId())
                .toList();

        Map<UUID, Lectura> lecturasExistentes = medidorIds.isEmpty()
                ? Collections.emptyMap()
                : lecturaRepository.findByPeriodoIdAndMedidorIdIn(periodo.getId(), medidorIds)
                .stream()
                .collect(Collectors.toMap(l -> l.getMedidor().getId(), Function.identity()));

        Map<UUID, List<RutaMedidor>> itemsPorRuta = todosItems.stream()
                .collect(Collectors.groupingBy(rm -> rm.getRuta().getId()));

        List<MiRutaOfflineResponse.RutaOffline> rutasOffline = rutas.stream()
                .map(ruta -> {
                    List<RutaMedidor> rutaItems = itemsPorRuta.getOrDefault(ruta.getId(), List.of());
                    List<MiRutaOfflineResponse.MedidorRutaOffline> medidoresDto = rutaItems.stream()
                            .map(rm -> toMedidorOffline(rm, lecturasExistentes.get(rm.getMedidor().getId())))
                            .toList();
                    return new MiRutaOfflineResponse.RutaOffline(
                            ruta.getId(),
                            ruta.getNombre(),
                            ruta.getEstado(),
                            medidoresDto
                    );
                })
                .toList();

        return new MiRutaOfflineResponse(
                periodo.getId(),
                periodo.getAnio(),
                periodo.getMes(),
                periodo.getEstado(),
                syncProperties.defaultProximityRadiusMeters(),
                Instant.now(),
                rutasOffline
        );
    }

    public SyncLecturasBatchResponse sincronizarLecturas(UUID usuarioId,
                                                         RolUsuario rol,
                                                         SyncLecturasBatchRequest request) {
        List<SyncItemResult> resultados = new ArrayList<>(request.lecturas().size());
        int aceptadas = 0;
        int yaExistian = 0;
        int rechazadas = 0;

        for (LecturaOfflineRequest item : request.lecturas()) {
            SyncItemResult result;
            try {
                result = lecturaSyncProcessor.procesarLectura(item, usuarioId, rol);
            } catch (Exception ex) {
                log.error("Error procesando lectura offline id={}: {}", item.id(), ex.getMessage(), ex);
                result = new SyncItemResult(
                        item.id(),
                        item.medidorId(),
                        EstadoSync.RECHAZADA,
                        null,
                        null,
                        false,
                        "Error interno al procesar la lectura: " + ex.getMessage()
                );
            }

            resultados.add(result);
            switch (result.estado()) {
                case ACEPTADA -> aceptadas++;
                case YA_EXISTIA -> yaExistian++;
                case RECHAZADA -> rechazadas++;
            }
        }

        return new SyncLecturasBatchResponse(
                request.lecturas().size(),
                aceptadas,
                yaExistian,
                rechazadas,
                Instant.now(),
                resultados
        );
    }

    private MiRutaOfflineResponse.MedidorRutaOffline toMedidorOffline(RutaMedidor rm, Lectura lectura) {
        Medidor m = rm.getMedidor();
        Cliente c = m.getCliente();

        MiRutaOfflineResponse.LecturaExistente lecturaDto = (lectura == null)
                ? null
                : new MiRutaOfflineResponse.LecturaExistente(
                        lectura.getId(),
                        lectura.getLecturaActual(),
                        lectura.getConsumoM3(),
                        lectura.getTipoIncidencia(),
                        lectura.getObservaciones(),
                        lectura.getFechaLecturaDispositivo()
                );

        return new MiRutaOfflineResponse.MedidorRutaOffline(
                rm.getId(),
                m.getId(),
                rm.getOrdenVisita(),
                rm.getEstado(),
                c.getId(),
                c.getCodigoCliente(),
                c.getNombreCompleto(),
                c.getTelefono(),
                c.getDireccion(),
                c.getReferencia(),
                m.getNumeroSerie(),
                m.getUbicacionMedidor(),
                lectura != null ? lectura.getLecturaAnterior() : m.getUltimaLectura(),
                m.getLatitud(),
                m.getLongitud(),
                m.isUbicacionVerificada(),
                lecturaDto
        );
    }
}
