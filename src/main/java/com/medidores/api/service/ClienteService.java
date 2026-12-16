package com.medidores.api.service;

import com.medidores.api.common.exception.DuplicateResourceException;
import com.medidores.api.common.exception.ResourceNotFoundException;
import com.medidores.api.dto.cliente.ClienteHistorialResponse;
import com.medidores.api.dto.cliente.ClienteRequest;
import com.medidores.api.dto.cliente.ClienteResponse;
import com.medidores.api.dto.cliente.ReporteMensualResponse;
import com.medidores.api.model.entity.Cliente;
import com.medidores.api.model.entity.Lectura;
import com.medidores.api.model.entity.Medidor;
import com.medidores.api.model.entity.Periodo;
import com.medidores.api.model.enums.TipoIncidencia;
import com.medidores.api.repository.ClienteRepository;
import com.medidores.api.repository.LecturaRepository;
import com.medidores.api.repository.MedidorRepository;
import com.medidores.api.repository.PeriodoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ClienteService {

    private final ClienteRepository clienteRepository;
    private final MedidorRepository medidorRepository;
    private final LecturaRepository lecturaRepository;
    private final PeriodoRepository periodoRepository;

    @Transactional(readOnly = true)
    public Page<ClienteResponse> buscar(String q, boolean soloActivos, Pageable pageable) {
        String filtro = (q == null || q.isBlank()) ? "" : q.trim().toLowerCase();
        return clienteRepository.buscar(filtro, soloActivos, pageable).map(ClienteResponse::from);
    }

    @Transactional(readOnly = true)
    public ClienteResponse obtenerPorId(UUID id) {
        return ClienteResponse.from(findEntity(id));
    }

    @Transactional
    public ClienteResponse crear(ClienteRequest request) {
        String codigo = request.codigoCliente().trim().toUpperCase();
        if (clienteRepository.existsByCodigoClienteIgnoreCase(codigo)) {
            throw new DuplicateResourceException("Ya existe un cliente con el código: " + codigo);
        }

        Cliente cliente = Cliente.builder()
                .codigoCliente(codigo)
                .nombreCompleto(request.nombreCompleto().trim())
                .documentoIdentidad(trimOrNull(request.documentoIdentidad()))
                .telefono(trimOrNull(request.telefono()))
                .direccion(request.direccion().trim())
                .referencia(trimOrNull(request.referencia()))
                .activo(request.activo() == null || request.activo())
                .build();

        return ClienteResponse.from(clienteRepository.save(cliente));
    }

    @Transactional
    public ClienteResponse actualizar(UUID id, ClienteRequest request) {
        Cliente cliente = findEntity(id);
        String nuevoCodigo = request.codigoCliente().trim().toUpperCase();

        if (!cliente.getCodigoCliente().equalsIgnoreCase(nuevoCodigo)
                && clienteRepository.existsByCodigoClienteIgnoreCase(nuevoCodigo)) {
            throw new DuplicateResourceException("Ya existe otro cliente con el código: " + nuevoCodigo);
        }

        cliente.setCodigoCliente(nuevoCodigo);
        cliente.setNombreCompleto(request.nombreCompleto().trim());
        cliente.setDocumentoIdentidad(trimOrNull(request.documentoIdentidad()));
        cliente.setTelefono(trimOrNull(request.telefono()));
        cliente.setDireccion(request.direccion().trim());
        cliente.setReferencia(trimOrNull(request.referencia()));
        if (request.activo() != null) {
            cliente.setActivo(request.activo());
        }

        return ClienteResponse.from(clienteRepository.save(cliente));
    }

    @Transactional(readOnly = true)
    public ClienteHistorialResponse obtenerHistorial(UUID clienteId) {
        Cliente cliente = findEntity(clienteId);
        List<ClienteHistorialResponse.LecturaHistorialItem> items = lecturaRepository
                .findHistorialByClienteId(clienteId)
                .stream()
                .map(l -> new ClienteHistorialResponse.LecturaHistorialItem(
                        l.getId(),
                        l.getMedidor().getId(),
                        l.getMedidor().getNumeroSerie(),
                        l.getPeriodo().getAnio(),
                        l.getPeriodo().getMes(),
                        l.getLecturaAnterior(),
                        l.getLecturaActual(),
                        l.getConsumoM3(),
                        l.getTipoIncidencia(),
                        l.getObservaciones(),
                        l.getLatitudCaptura(),
                        l.getLongitudCaptura(),
                        l.getDistanciaMedidorM(),
                        l.getLecturador().getNombre(),
                        l.getFechaLecturaDispositivo(),
                        l.getFechaSincronizacion()
                ))
                .toList();

        return new ClienteHistorialResponse(ClienteResponse.from(cliente), items);
    }

    @Transactional(readOnly = true)
    public ReporteMensualResponse obtenerReporteMensual(Integer anio, Integer mes) {
        Periodo periodo = periodoRepository.findByAnioAndMes(anio, mes)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe un período registrado para %d-%02d".formatted(anio, mes)));

        List<Medidor> medidoresActivos = medidorRepository.findAllActivosWithCliente();
        Map<UUID, Lectura> lecturasPorMedidor = lecturaRepository.findByPeriodoIdWithDetails(periodo.getId())
                .stream()
                .collect(Collectors.toMap(l -> l.getMedidor().getId(), Function.identity()));

        int leidos = 0;
        int conIncidencia = 0;
        int pendientes = 0;
        BigDecimal consumoTotal = BigDecimal.ZERO;
        List<ReporteMensualResponse.ReporteMensualItem> items = new ArrayList<>(medidoresActivos.size());

        for (Medidor medidor : medidoresActivos) {
            Cliente cliente = medidor.getCliente();
            Lectura lectura = lecturasPorMedidor.get(medidor.getId());

            if (lectura == null) {
                pendientes++;
                items.add(new ReporteMensualResponse.ReporteMensualItem(
                        cliente.getId(),
                        cliente.getCodigoCliente(),
                        cliente.getNombreCompleto(),
                        cliente.getDireccion(),
                        medidor.getId(),
                        medidor.getNumeroSerie(),
                        "PENDIENTE",
                        medidor.getUltimaLectura(),
                        null,
                        null,
                        null,
                        null,
                        null
                ));
            } else {
                boolean esIncidencia = lectura.getTipoIncidencia() != TipoIncidencia.NINGUNA;
                if (esIncidencia) {
                    conIncidencia++;
                } else {
                    leidos++;
                    if (lectura.getConsumoM3() != null) {
                        consumoTotal = consumoTotal.add(lectura.getConsumoM3());
                    }
                }
                items.add(new ReporteMensualResponse.ReporteMensualItem(
                        cliente.getId(),
                        cliente.getCodigoCliente(),
                        cliente.getNombreCompleto(),
                        cliente.getDireccion(),
                        medidor.getId(),
                        medidor.getNumeroSerie(),
                        esIncidencia ? "CON_INCIDENCIA" : "LEIDO",
                        lectura.getLecturaAnterior(),
                        lectura.getLecturaActual(),
                        lectura.getConsumoM3(),
                        lectura.getTipoIncidencia(),
                        lectura.getObservaciones(),
                        lectura.getFechaLecturaDispositivo()
                ));
            }
        }

        return new ReporteMensualResponse(
                periodo.getId(),
                periodo.getAnio(),
                periodo.getMes(),
                medidoresActivos.size(),
                leidos,
                conIncidencia,
                pendientes,
                consumoTotal,
                items
        );
    }

    private Cliente findEntity(UUID id) {
        return clienteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente no encontrado: " + id));
    }

    private String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
