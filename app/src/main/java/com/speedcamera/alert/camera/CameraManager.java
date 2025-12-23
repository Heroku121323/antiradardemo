package com.speedcamera.alert.camera;

import com.speedcamera.alert.model.CameraData;
import com.speedcamera.alert.util.DistanceCalculator;

import java.util.ArrayList;
import java.util.List;

/**
 * Manager class for camera operations and calculations
 * Written in Java as per project requirements
 */
public class CameraManager {
    
    private final List<CameraData> cameras;
    
    public CameraManager() {
        this.cameras = new ArrayList<>();
    }
    
    public CameraManager(List<CameraData> cameras) {
        this.cameras = new ArrayList<>(cameras);
    }
    
    /**
     * Add a camera to the list
     * @param camera Camera to add
     */
    public void addCamera(CameraData camera) {
        if (camera != null && !cameras.contains(camera)) {
            cameras.add(camera);
        }
    }
    
    /**
     * Add multiple cameras to the list
     * @param cameras List of cameras to add
     */
    public void addCameras(List<CameraData> cameras) {
        if (cameras != null) {
            for (CameraData camera : cameras) {
                addCamera(camera);
            }
        }
    }
    
    /**
     * Remove a camera from the list
     * @param camera Camera to remove
     */
    public void removeCamera(CameraData camera) {
        cameras.remove(camera);
    }
    
    /**
     * Clear all cameras
     */
    public void clearCameras() {
        cameras.clear();
    }
    
    /**
     * Get all cameras
     * @return List of all cameras
     */
    public List<CameraData> getAllCameras() {
        return new ArrayList<>(cameras);
    }
    
    /**
     * Get cameras within specified distance from a point
     * @param latitude Current latitude
     * @param longitude Current longitude
     * @param maxDistanceMeters Maximum distance in meters
     * @return List of nearby cameras
     */
    public List<CameraData> getNearbyCameras(double latitude, double longitude, double maxDistanceMeters) {
        List<CameraData> nearbyCameras = new ArrayList<>();
        
        for (CameraData camera : cameras) {
            double distance = DistanceCalculator.calculateDistance(
                latitude, longitude,
                camera.getLatitude(), camera.getLongitude()
            );
            
            if (distance <= maxDistanceMeters) {
                nearbyCameras.add(camera);
            }
        }
        
        return nearbyCameras;
    }
    
    /**
     * Find the nearest camera to a point
     * @param latitude Current latitude
     * @param longitude Current longitude
     * @return Nearest camera or null if no cameras
     */
    public CameraData getNearestCamera(double latitude, double longitude) {
        if (cameras.isEmpty()) {
            return null;
        }
        
        CameraData nearest = null;
        double minDistance = Double.MAX_VALUE;
        
        for (CameraData camera : cameras) {
            double distance = DistanceCalculator.calculateDistance(
                latitude, longitude,
                camera.getLatitude(), camera.getLongitude()
            );
            
            if (distance < minDistance) {
                minDistance = distance;
                nearest = camera;
            }
        }
        
        return nearest;
    }
    
    /**
     * Get cameras in a bounding box
     * @param minLat Minimum latitude
     * @param maxLat Maximum latitude
     * @param minLon Minimum longitude
     * @param maxLon Maximum longitude
     * @return List of cameras in the bounding box
     */
    public List<CameraData> getCamerasInBounds(double minLat, double maxLat, double minLon, double maxLon) {
        List<CameraData> camerasInBounds = new ArrayList<>();
        
        for (CameraData camera : cameras) {
            double lat = camera.getLatitude();
            double lon = camera.getLongitude();
            
            if (lat >= minLat && lat <= maxLat && lon >= minLon && lon <= maxLon) {
                camerasInBounds.add(camera);
            }
        }
        
        return camerasInBounds;
    }
    
    /**
     * Get total number of cameras
     * @return Number of cameras
     */
    public int getCameraCount() {
        return cameras.size();
    }
    
    /**
     * Check if there are any cameras
     * @return true if cameras exist
     */
    public boolean hasCameras() {
        return !cameras.isEmpty();
    }
    
    /**
     * Get cameras with speed limit information
     * @return List of cameras with speed limits
     */
    public List<CameraData> getCamerasWithSpeedLimit() {
        List<CameraData> camerasWithLimit = new ArrayList<>();
        
        for (CameraData camera : cameras) {
            if (camera.hasSpeedLimit()) {
                camerasWithLimit.add(camera);
            }
        }
        
        return camerasWithLimit;
    }
    
    /**
     * Get cameras by direction
     * @param direction Direction to filter by
     * @return List of cameras in the specified direction
     */
    public List<CameraData> getCamerasByDirection(String direction) {
        List<CameraData> camerasByDirection = new ArrayList<>();
        
        for (CameraData camera : cameras) {
            if (direction != null && direction.equals(camera.getDirection())) {
                camerasByDirection.add(camera);
            }
        }
        
        return camerasByDirection;
    }
}
