package com.medidores.api.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

@ConfigurationProperties(prefix = "app.sync")
public record SyncProperties(
        BigDecimal maxGpsAccuracyMeters,
        double defaultProximityRadiusMeters
) {}
