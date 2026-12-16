package com.medidores.api.service;

import com.medidores.api.common.exception.BusinessRuleException;
import com.medidores.api.common.exception.DuplicateResourceException;
import com.medidores.api.common.exception.ResourceNotFoundException;
import com.medidores.api.dto.ruta.CrearRutaRequest;
import com.medidores.api.dto.ruta.RutaDetalleResponse;
import com.medidores.api.dto.ruta.RutaResumenResponse;
import com.medidores.api.model.entity.Medidor;
import com.medidores.api.model.entity.Periodo;
import com.medidores.api.model.entity.Ruta;
import com.medidores.api.model.entity.RutaMedidor;
import com.medidores.api.model.entity.Usuario;
import com.medidores.api.model.enums.EstadoMedidor;
import com.medidores.api.model.enums.EstadoPeriodo;
import com.medidores.api.model.enums.EstadoRuta;
import com.medidores.api.model.enums.EstadoRutaMedidor;
import com.medidores.api.model.enums.RolUsuario;
import com.medidores.api.repository.MedidorRepository;
import com.medidores.api.repository.PeriodoRepository;
import com.medidores.api.repository.RutaMedidorRepository;
import com.medidores.api.repository.RutaRepository;
import com.medidores.api.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RutaService {

    private final RutaRepository rutaRepository;
    private final RutaMedidorRepository rutaMedidorRepository;
    private final PeriodoRepository periodoRepository;
    private final UsuarioRepository usuarioRepository;
    private final MedidorRepository medidorRepository;

    @Transactional
    public RutaDetalleResponse crear(CrearRutaRequest request, UUID asignadoPorId) {
        Periodo periodo = periodoRepository.findById(request.periodoId())
                .orElseThrow(() -> new ResourceNotFoundException("Período no encontrado: " + request.periodoId()));

        if (periodo.getEstado() != EstadoPeriodo.ABIERTO) {
            throw new BusinessRuleException("No se pueden crear rutas en un período CERRADO");
        }

        Usuario lecturador = usuarioRepository.findById(request.lecturadorId())
                .orElseThrow(() -> new ResourceNotFoundException("Lecturador no encontrado: " + request.lecturadorId()));

        if (!lecturador.isActivo() || lecturador.getRol() != RolUsuario.LECTURADOR) {
            throw new BusinessRuleException("El usuario seleccionado debe estar activo y tener rol LECTURADOR");
        }

        Usuario asignadoPor = usuarioRepository.findById(asignadoPorId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario asignador no encontrado"));

        // Preserva el orden de visita y elimina duplicados del payload
        Set<UUID> medidorIdsOrdenados = new LinkedHashSet<>(request.medidorIds());
        Map<UUID, Medidor> medidoresPorId = medidorRepository.findAllById(medidorIdsOrdenados)
                .stream()
                .collect(Collectors.toMap(Medidor::getId, Function.identity()));

        if (medidoresPorId.size() != medidorIdsOrdenados.size()) {
            throw new ResourceNotFoundException("Uno o más medidores indicados no existen");
        }

        List<String> inactivos = medidoresPorId.values().stream()
                .filter(m -> m.getEstado() != EstadoMedidor.ACTIVO)
                .map(Medidor::getNumeroSerie)
                .toList();
        if (!inactivos.isEmpty()) {
            throw new BusinessRuleException("No se pueden asignar medidores inactivos o averiados: " + inactivos);
        }

        List<RutaMedidor> yaAsignados = rutaMedidorRepository
                .findByPeriodoIdAndMedidorIdIn(periodo.getId(), medidorIdsOrdenados);
        if (!yaAsignados.isEmpty()) {
            List<String> seriesDuplicadas = yaAsignados.stream()
                    .map(rm -> medidoresPorId.get(rm.getMedidor().getId()).getNumeroSerie())
                    .toList();
            throw new DuplicateResourceException(
                    "Los siguientes medidores ya están asignados en este período: " + seriesDuplicadas);
        }

        Ruta ruta = rutaRepository.save(Ruta.builder()
                .periodo(periodo)
                .lecturador(lecturador)
                .asignadoPor(asignadoPor)
                .nombre(request.nombre().trim())
                .estado(EstadoRuta.ASIGNADA)
                .build());

        List<RutaMedidor> items = new ArrayList<>(medidorIdsOrdenados.size());
        int orden = 1;
        for (UUID medidorId : medidorIdsOrdenados) {
            items.add(RutaMedidor.builder()
                    .ruta(ruta)
                    .periodo(periodo)
                    .medidor(medidoresPorId.get(medidorId))
                    .ordenVisita(orden++)
                    .estado(EstadoRutaMedidor.PENDIENTE)
                    .build());
        }
        rutaMedidorRepository.saveAll(items);

        return obtenerDetalle(ruta.getId());
    }

    @Transactional(readOnly = true)
    public List<RutaResumenResponse> listar(UUID periodoId, UUID lecturadorId) {
        List<Ruta> rutas = rutaRepository.findAllWithDetails(periodoId, lecturadorId);
        return rutas.stream().map(r -> {
            long total = rutaMedidorRepository.countByRutaId(r.getId());
            long leidos = rutaMedidorRepository.countByRutaIdAndEstado(r.getId(), EstadoRutaMedidor.LEIDO);
            long conIncidencia = rutaMedidorRepository.countByRutaIdAndEstado(r.getId(), EstadoRutaMedidor.CON_INCIDENCIA);
            long pendientes = Math.max(0, total - leidos - conIncidencia);
            return new RutaResumenResponse(
                    r.getId(),
                    r.getPeriodo().getId(),
                    r.getPeriodo().getAnio(),
                    r.getPeriodo().getMes(),
                    r.getNombre(),
                    r.getEstado(),
                    r.getLecturador().getId(),
                    r.getLecturador().getNombre(),
                    r.getFechaAsignacion(),
                    total,
                    leidos,
                    conIncidencia,
                    pendientes
            );
        }).toList();
    }

    @Transactional(readOnly = true)
    public RutaDetalleResponse obtenerDetalle(UUID rutaId) {
        Ruta ruta = rutaRepository.findByIdWithDetails(rutaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ruta no encontrada: " + rutaId));

        List<RutaMedidor> items = rutaMedidorRepository.findByRutaIdWithDetails(rutaId);
        long leidos = items.stream().filter(i -> i.getEstado() == EstadoRutaMedidor.LEIDO).count();
        long conIncidencia = items.stream().filter(i -> i.getEstado() == EstadoRutaMedidor.CON_INCIDENCIA).count();
        long pendientes = items.size() - leidos - conIncidencia;

        List<RutaDetalleResponse.RutaMedidorItem> medidoresDto = items.stream()
                .map(rm -> {
                    Medidor m = rm.getMedidor();
                    return new RutaDetalleResponse.RutaMedidorItem(
                            rm.getId(),
                            m.getId(),
                            rm.getOrdenVisita(),
                            rm.getEstado(),
                            m.getNumeroSerie(),
                            m.getUbicacionMedidor(),
                            m.getUltimaLectura(),
                            m.getLatitud(),
                            m.getLongitud(),
                            m.getCliente().getId(),
                            m.getCliente().getCodigoCliente(),
                            m.getCliente().getNombreCompleto(),
                            m.getCliente().getDireccion(),
                            m.getCliente().getReferencia()
                    );
                })
                .toList();

        return new RutaDetalleResponse(
                ruta.getId(),
                ruta.getPeriodo().getId(),
                ruta.getPeriodo().getAnio(),
                ruta.getPeriodo().getMes(),
                ruta.getNombre(),
                ruta.getEstado(),
                ruta.getLecturador().getId(),
                ruta.getLecturador().getNombre(),
                ruta.getAsignadoPor().getNombre(),
                ruta.getFechaAsignacion(),
                items.size(),
                leidos,
                conIncidencia,
                pendientes,
                medidoresDto
        );
    }
}
