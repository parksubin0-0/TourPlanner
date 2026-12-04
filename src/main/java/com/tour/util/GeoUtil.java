package com.tour.util;

// 좌표(위도/경도) 계산
public class GeoUtil {
    private static final double EARTH_RADIUS_KM = 6371.0;
    // 도로는 직선보다 돌아가므로 직선거리에 곱하는 보정값, 차량 평균 속도(km/h)
    public static final double ROAD_FACTOR = 1.3;
    public static final double AVG_SPEED_KMH = 40.0;

    // 쓸 수 있는 좌표인지: 0(좌표 없음)이 아니고 위도 -90~90, 경도 -180~180 안
    // (API 데이터에 범위를 벗어난 값이 섞이면 MySQL ST_Distance_Sphere 가 오류를 내므로 미리 걸러냄)
    public static boolean isValid(double lat, double lng) {
        return lat != 0 && lng != 0 && lat >= -90 && lat <= 90 && lng >= -180 && lng <= 180;
    }

    // 두 지점 사이 직선거리(km) - 하버사인(Haversine) 공식
    public static double distanceKm(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double h = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                 + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                 * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return 2 * EARTH_RADIUS_KM * Math.asin(Math.sqrt(h));
    }

    // 직선거리 → 예상 차량 이동 시간(분)
    public static int estimateMinutes(double straightKm) {
        return (int) Math.round(straightKm * ROAD_FACTOR / AVG_SPEED_KMH * 60);
    }

    // 분 → "1시간 20분"
    public static String formatMinutes(int minutes) {
        if (minutes < 60) return minutes + "분";
        return (minutes / 60) + "시간" + (minutes % 60 == 0 ? "" : " " + (minutes % 60) + "분");
    }
}
