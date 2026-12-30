package com.ruda.wcp.global.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * UTM-K(EPSG:5179) 좌표를 지도에서 쓰는 위도·경도(WGS84)로 바꾼다. 좌표 라이브러리를 추가하지 않고 횡단 메르카토르 역변환 공식을 쓴다.
 * 기준값: 원점 위도 38°, 경도 127.5°, 축척 0.9996, 가산값 X 1,000,000m / Y 2,000,000m, GRS80 타원체(WGS84 와의 차이는 1m 미만).
 */
public final class UtmkConverter {

    private static final double A = 6378137.0;
    private static final double F = 1 / 298.257222101;
    private static final double E2 = F * (2 - F);
    private static final double EP2 = E2 / (1 - E2);
    private static final double K0 = 0.9996;
    private static final double LAT0 = Math.toRadians(38);
    private static final double LON0 = Math.toRadians(127.5);
    private static final double FALSE_EASTING = 1_000_000;
    private static final double FALSE_NORTHING = 2_000_000;

    private UtmkConverter() {
    }

    /** @return {위도, 경도} 소수점 7자리 */
    public static BigDecimal[] toWgs84(BigDecimal x, BigDecimal y) {
        double m = meridian(LAT0) + (y.doubleValue() - FALSE_NORTHING) / K0;
        double mu = m / (A * (1 - E2 / 4 - 3 * E2 * E2 / 64 - 5 * E2 * E2 * E2 / 256));
        double e1 = (1 - Math.sqrt(1 - E2)) / (1 + Math.sqrt(1 - E2));
        double phi = mu + (3 * e1 / 2 - 27 * Math.pow(e1, 3) / 32) * Math.sin(2 * mu)
                + (21 * e1 * e1 / 16 - 55 * Math.pow(e1, 4) / 32) * Math.sin(4 * mu)
                + 151 * Math.pow(e1, 3) / 96 * Math.sin(6 * mu)
                + 1097 * Math.pow(e1, 4) / 512 * Math.sin(8 * mu);
        double sin = Math.sin(phi);
        double cos = Math.cos(phi);
        double t = Math.tan(phi) * Math.tan(phi);
        double c = EP2 * cos * cos;
        double n = A / Math.sqrt(1 - E2 * sin * sin);
        double r = A * (1 - E2) / Math.pow(1 - E2 * sin * sin, 1.5);
        double d = (x.doubleValue() - FALSE_EASTING) / (n * K0);
        double lat = phi - (n * Math.tan(phi) / r) * (d * d / 2
                - (5 + 3 * t + 10 * c - 4 * c * c - 9 * EP2) * Math.pow(d, 4) / 24
                + (61 + 90 * t + 298 * c + 45 * t * t - 252 * EP2 - 3 * c * c) * Math.pow(d, 6) / 720);
        double lon = LON0 + (d - (1 + 2 * t + c) * Math.pow(d, 3) / 6
                + (5 - 2 * c + 28 * t - 3 * c * c + 8 * EP2 + 24 * t * t) * Math.pow(d, 5) / 120) / cos;
        return new BigDecimal[] { degrees(lat), degrees(lon) };
    }

    /** 적도에서 해당 위도까지의 자오선 길이(m). */
    private static double meridian(double lat) {
        return A * ((1 - E2 / 4 - 3 * E2 * E2 / 64 - 5 * E2 * E2 * E2 / 256) * lat
                - (3 * E2 / 8 + 3 * E2 * E2 / 32 + 45 * E2 * E2 * E2 / 1024) * Math.sin(2 * lat)
                + (15 * E2 * E2 / 256 + 45 * E2 * E2 * E2 / 1024) * Math.sin(4 * lat)
                - 35 * E2 * E2 * E2 / 3072 * Math.sin(6 * lat));
    }

    private static BigDecimal degrees(double radians) {
        return BigDecimal.valueOf(Math.toDegrees(radians)).setScale(7, RoundingMode.HALF_UP);
    }
}
