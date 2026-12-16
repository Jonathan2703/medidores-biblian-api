package com.medidores.api.model.entity;

import com.medidores.api.model.enums.EstadoMedidor;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "medidores")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Medidor {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @Column(name = "numero_serie", nullable = false, unique = true, length = 50)
    private String numeroSerie;

    @Column(name = "ubicacion_medidor", length = 150)
    private String ubicacionMedidor;

    @Builder.Default
    @Column(name = "lectura_inicial", nullable = false, precision = 12, scale = 2)
    private BigDecimal lecturaInicial = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "ultima_lectura", nullable = false, precision = 12, scale = 2)
    private BigDecimal ultimaLectura = BigDecimal.ZERO;

    @Column(name = "fecha_ultima_lectura")
    private Instant fechaUltimaLectura;

    @Column(precision = 9, scale = 6)
    private BigDecimal latitud;

    @Column(precision = 9, scale = 6)
    private BigDecimal longitud;

    @Column(name = "precision_ubicacion_m", precision = 6, scale = 2)
    private BigDecimal precisionUbicacionM;

    @Builder.Default
    @Column(name = "ubicacion_verificada", nullable = false)
    private boolean ubicacionVerificada = false;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoMedidor estado = EstadoMedidor.ACTIVO;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }
}
