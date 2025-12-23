package com.speedcamera.alert.util;

/**
 * Utility class for calculating distances between geographic coordinates
 * Written in Java as per project requirements
 */
public class DistanceCalculator {
    
    private static final double EARTH_RADIUS_METERS = 6371000.0;
    
    /**
     * Calculate the distance between two geographic points using Haversine formula
     * @param lat1 Latitude of first point
     * @param lon1 Longitude of first point
     * @param lat2 Latitude of second point
     * @param lon2 Longitude of second point
     * @return Distance in meters
     */
    public static double calculateDistance(double lat1, double lon1, double lat2, double lon2) {
        double lat1Rad = Math.toRadians(lat1);
        double lat2Rad = Math.toRadians(lat2);
        double deltaLatRad = Math.toRadians(lat2 - lat1);
        double deltaLonRad = Math.toRadians(lon2 - lon1);
        
        double a = Math.sin(deltaLatRad / 2) * Math.sin(deltaLatRad / 2) +
                   Math.cos(lat1Rad) * Math.cos(lat2Rad) *
                   Math.sin(deltaLonRad / 2) * Math.sin(deltaLonRad / 2);
        
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        
        return EARTH_RADIUS_METERS * c;
    }
    
    /**
     * Check if two points are within specified distance
     * @param lat1 Latitude of first point
     * @param lon1 Longitude of first point
     * @param lat2 Latitude of second point
     * @param lon2 Longitude of second point
     * @param maxDistanceMeters Maximum distance in meters
     * @return true if points are within distance
     */
    public static boolean isWithinDistance(double lat1, double lon1, double lat2, double lon2, double maxDistanceMeters) {
        return calculateDistance(lat1, lon1, lat2, lon2) <= maxDistanceMeters;
    }
    
    /**
     * Convert meters per second to kilometers per hour
     * @param metersPerSecond Speed in m/s
     * @return Speed in km/h
     */
    public static int convertToKmh(double metersPerSecond) {
        return (int) Math.round(metersPerSecond * 3.6);
    }
    
    /**
     * Convert kilometers per hour to meters per second
     * @param kmh Speed in km/h
     * @return Speed in m/s
     */
    public static double convertToMs(int kmh) {
        return kmh / 3.6;
    }
}
