package com.medidores.api.common.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class GeoUtilsTest {

    @Test
    void shouldReturnZeroForSameCoordinates() {
        BigDecimal lat = new BigDecimal("-0.180653");
        BigDecimal lon = new BigDecimal("-78.467834");

        BigDecimal distance = GeoUtils.distanceMeters(lat, lon, lat, lon);

        assertThat(distance).isEqualByComparingTo("0.00");
    }

    @Test
    void shouldCalculateShortDistanceBetweenAdjacentHouses() {
        // ~11.1 meters north (0.0001 degrees latitude)
        BigDecimal distance = GeoUtils.distanceMeters(
                new BigDecimal("-0.180653"), new BigDecimal("-78.467834"),
                new BigDecimal("-0.180553"), new BigDecimal("-78.467834")
        );

        assertThat(distance).isBetween(new BigDecimal("10.00"), new BigDecimal("12.50"));
    }

    @Test
    void shouldReturnNullWhenAnyCoordinateIsMissing() {
        assertThat(GeoUtils.distanceMeters(null, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO)).isNull();
        assertThat(GeoUtils.distanceMeters(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, null)).isNull();
    }
}
