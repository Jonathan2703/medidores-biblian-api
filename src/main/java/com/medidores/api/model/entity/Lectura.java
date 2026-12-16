package com.medidores.api.model.entity;

import com.medidores.api.model.enums.TipoIncidencia;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.domain.Persistable;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "lecturas")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Lectura implements Persistable<UUID> {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "medidor_id", nullable = false)
    private Medidor medidor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "periodo_id", nullable = false)
    private Periodo periodo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ruta_medidor_id")
    private RutaMedidor rutaMedidor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lecturador_id", nullable = false)
    private Usuario lecturador;

    @Column(name = "lectura_anterior", nullable = false, precision = 12, scale = 2)
    private BigDecimal lecturaAnterior;

    @Column(name = "lectura_actual", precision = 12, scale = 2)
    private BigDecimal lecturaActual;

    @Column(name = "consumo_m3", precision = 12, scale = 2)
    private BigDecimal consumoM3;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_incidencia", nullable = false, length = 30)
    private TipoIncidencia tipoIncidencia = TipoIncidencia.NINGUNA;

    @Column(columnDefinition = "TEXT")
    private String observaciones;

    @Column(name = "latitud_captura", nullable = false, precision = 9, scale = 6)
    private BigDecimal latitudCaptura;

    @Column(name = "longitud_captura", nullable = false, precision = 9, scale = 6)
    private BigDecimal longitudCaptura;

    @Column(name = "precision_gps_m", precision = 6, scale = 2)
    private BigDecimal precisionGpsM;

    @Column(name = "distancia_medidor_m", precision = 8, scale = 2)
    private BigDecimal distanciaMedidorM;

    @Column(name = "fecha_lectura_dispositivo", nullable = false)
    private Instant fechaLecturaDispositivo;

    @Column(name = "fecha_sincronizacion", nullable = false)
    private Instant fechaSincronizacion;

    @Transient
    @Builder.Default
    private boolean isNew = true;

    @Override
    public boolean isNew() {
        return isNew;
    }

    @PrePersist
    void onCreate() {
        if (this.id == null) {
            this.id = UUID.randomUUID();
        }
        if (this.fechaSincronizacion == null) {
            this.fechaSincronizacion = Instant.now();
        }
    }

    @PostLoad
    @PostPersist
    void markNotNew() {
        this.isNew = false;
    }
}
