package com.medidores.api.common.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Utilidad geoespacial pura para calcular distancias en metros con la fórmula de Haversine.
 */
public final class GeoUtils {

    private static final double EARTH_RADIUS_METERS = 6_371_000.0;

    private GeoUtils() {
    }

    public static BigDecimal distanceMeters(BigDecimal lat1, BigDecimal lon1,
                                            BigDecimal lat2, BigDecimal lon2) {
        if (lat1 == null || lon1 == null || lat2 == null || lon2 == null) {
            return null;
        }
        double dLat = Math.toRadians(lat2.doubleValue() - lat1.doubleValue());
        double dLon = Math.toRadians(lon2.doubleValue() - lon1.doubleValue());

        double rLat1 = Math.toRadians(lat1.doubleValue());
        double rLat2 = Math.toRadians(lat2.doubleValue());

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(rLat1) * Math.cos(rLat2)
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        double meters = EARTH_RADIUS_METERS * c;

        return BigDecimal.valueOf(meters).setScale(2, RoundingMode.HALF_UP);
    }
}
