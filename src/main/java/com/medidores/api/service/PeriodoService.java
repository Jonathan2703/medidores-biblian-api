package com.medidores.api.service;

import com.medidores.api.common.exception.BusinessRuleException;
import com.medidores.api.common.exception.DuplicateResourceException;
import com.medidores.api.common.exception.ResourceNotFoundException;
import com.medidores.api.dto.periodo.PeriodoRequest;
import com.medidores.api.dto.periodo.PeriodoResponse;
import com.medidores.api.model.entity.Periodo;
import com.medidores.api.model.enums.EstadoPeriodo;
import com.medidores.api.repository.PeriodoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PeriodoService {

    private final PeriodoRepository periodoRepository;

    @Transactional(readOnly = true)
    public List<PeriodoResponse> listar() {
        return periodoRepository.findAllByOrderByAnioDescMesDesc()
                .stream()
                .map(PeriodoResponse::from)
                .toList();
    }

    @Transactional
    public PeriodoResponse crear(PeriodoRequest request) {
        if (periodoRepository.existsByAnioAndMes(request.anio(), request.mes())) {
            throw new DuplicateResourceException(
                    "Ya existe un período para %d-%02d".formatted(request.anio(), request.mes()));
        }

        YearMonth ym = YearMonth.of(request.anio(), request.mes());
        LocalDate inicio = request.fechaInicio() != null ? request.fechaInicio() : ym.atDay(1);
        LocalDate fin = request.fechaFin() != null ? request.fechaFin() : ym.atEndOfMonth();

        if (fin.isBefore(inicio)) {
            throw new BusinessRuleException("La fecha de fin no puede ser anterior a la fecha de inicio");
        }

        Periodo periodo = Periodo.builder()
                .anio(request.anio())
                .mes(request.mes())
                .fechaInicio(inicio)
                .fechaFin(fin)
                .estado(EstadoPeriodo.ABIERTO)
                .build();

        return PeriodoResponse.from(periodoRepository.save(periodo));
    }

    @Transactional
    public PeriodoResponse cerrar(UUID id) {
        Periodo periodo = periodoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Período no encontrado: " + id));
        periodo.setEstado(EstadoPeriodo.CERRADO);
        return PeriodoResponse.from(periodoRepository.save(periodo));
    }

    @Transactional(readOnly = true)
    public Periodo resolverPeriodoParaRuta(Integer anio, Integer mes) {
        if (anio != null && mes != null) {
            return periodoRepository.findByAnioAndMes(anio, mes)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "No existe un período para %d-%02d".formatted(anio, mes)));
        }
        return periodoRepository.findFirstByEstadoOrderByAnioDescMesDesc(EstadoPeriodo.ABIERTO)
                .orElseThrow(() -> new ResourceNotFoundException("No hay ningún período ABIERTO actualmente"));
    }
}
