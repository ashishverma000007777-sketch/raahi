package in.raahi.backend.service;

public final class GeoUtil {
    private GeoUtil() {}

    /** Haversine distance in metres. */
    public static double distanceMeters(double lat1, double lng1, double lat2, double lng2) {
        double r = 6371000.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    /** Haversine distance in kilometres. */
    public static double distanceKm(double lat1, double lng1, double lat2, double lng2) {
        return distanceMeters(lat1, lng1, lat2, lng2) / 1000.0;
    }
}
