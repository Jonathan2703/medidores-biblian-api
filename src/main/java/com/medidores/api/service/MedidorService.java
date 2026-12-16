package com.medidores.api.service;

import com.medidores.api.common.exception.DuplicateResourceException;
import com.medidores.api.common.exception.ResourceNotFoundException;
import com.medidores.api.dto.medidor.ActualizarUbicacionRequest;
import com.medidores.api.dto.medidor.MedidorRequest;
import com.medidores.api.dto.medidor.MedidorResponse;
import com.medidores.api.model.entity.Cliente;
import com.medidores.api.model.entity.Medidor;
import com.medidores.api.model.enums.EstadoMedidor;
import com.medidores.api.repository.ClienteRepository;
import com.medidores.api.repository.MedidorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MedidorService {

    private final MedidorRepository medidorRepository;
    private final ClienteRepository clienteRepository;

    @Transactional(readOnly = true)
    public List<MedidorResponse> listar(UUID clienteId, EstadoMedidor estado) {
        return medidorRepository.findAllWithCliente(clienteId, estado)
                .stream()
                .map(MedidorResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public MedidorResponse obtenerPorId(UUID id) {
        Medidor medidor = medidorRepository.findByIdWithCliente(id)
                .orElseThrow(() -> new ResourceNotFoundException("Medidor no encontrado: " + id));
        return MedidorResponse.from(medidor);
    }

    @Transactional
    public MedidorResponse crear(MedidorRequest request) {
        String serie = request.numeroSerie().trim().toUpperCase();
        if (medidorRepository.existsByNumeroSerieIgnoreCase(serie)) {
            throw new DuplicateResourceException("Ya existe un medidor con número de serie: " + serie);
        }

        Cliente cliente = clienteRepository.findById(request.clienteId())
                .orElseThrow(() -> new ResourceNotFoundException("Cliente no encontrado: " + request.clienteId()));

        BigDecimal lecturaInicial = request.lecturaInicial() != null ? request.lecturaInicial() : BigDecimal.ZERO;

        Medidor medidor = Medidor.builder()
                .cliente(cliente)
                .numeroSerie(serie)
                .ubicacionMedidor(trimOrNull(request.ubicacionMedidor()))
                .lecturaInicial(lecturaInicial)
                .ultimaLectura(lecturaInicial)
                .latitud(request.latitud())
                .longitud(request.longitud())
                .ubicacionVerificada(Boolean.TRUE.equals(request.ubicacionVerificada())
                        && request.latitud() != null && request.longitud() != null)
                .estado(request.estado() != null ? request.estado() : EstadoMedidor.ACTIVO)
                .build();

        return MedidorResponse.from(medidorRepository.save(medidor));
    }

    @Transactional
    public MedidorResponse actualizar(UUID id, MedidorRequest request) {
        Medidor medidor = medidorRepository.findByIdWithCliente(id)
                .orElseThrow(() -> new ResourceNotFoundException("Medidor no encontrado: " + id));

        String nuevaSerie = request.numeroSerie().trim().toUpperCase();
        if (!medidor.getNumeroSerie().equalsIgnoreCase(nuevaSerie)
                && medidorRepository.existsByNumeroSerieIgnoreCase(nuevaSerie)) {
            throw new DuplicateResourceException("Ya existe otro medidor con número de serie: " + nuevaSerie);
        }

        if (!medidor.getCliente().getId().equals(request.clienteId())) {
            Cliente nuevoCliente = clienteRepository.findById(request.clienteId())
                    .orElseThrow(() -> new ResourceNotFoundException("Cliente no encontrado: " + request.clienteId()));
            medidor.setCliente(nuevoCliente);
        }

        medidor.setNumeroSerie(nuevaSerie);
        medidor.setUbicacionMedidor(trimOrNull(request.ubicacionMedidor()));
        if (request.latitud() != null && request.longitud() != null) {
            medidor.setLatitud(request.latitud());
            medidor.setLongitud(request.longitud());
        }
        if (request.ubicacionVerificada() != null) {
            medidor.setUbicacionVerificada(request.ubicacionVerificada());
        }
        if (request.estado() != null) {
            medidor.setEstado(request.estado());
        }

        return MedidorResponse.from(medidorRepository.save(medidor));
    }

    @Transactional
    public MedidorResponse actualizarUbicacion(UUID id, ActualizarUbicacionRequest request) {
        Medidor medidor = medidorRepository.findByIdWithCliente(id)
                .orElseThrow(() -> new ResourceNotFoundException("Medidor no encontrado: " + id));

        medidor.setLatitud(request.latitud());
        medidor.setLongitud(request.longitud());
        medidor.setPrecisionUbicacionM(request.precisionUbicacionM());
        medidor.setUbicacionVerificada(request.ubicacionVerificada() == null || request.ubicacionVerificada());

        return MedidorResponse.from(medidorRepository.save(medidor));
    }

    private String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
