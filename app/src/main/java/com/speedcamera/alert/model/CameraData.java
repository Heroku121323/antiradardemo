package com.speedcamera.alert.model;

import java.util.Objects;

/**
 * Data model for speed camera information
 * Written in Java as per project requirements
 */
public class CameraData {
    
    private long id;
    private double latitude;
    private double longitude;
    private String description;
    private Integer speedLimit;
    private String direction;
    private long lastUpdated;
    
    public CameraData() {
        this.lastUpdated = System.currentTimeMillis();
    }
    
    public CameraData(long id, double latitude, double longitude) {
        this();
        this.id = id;
        this.latitude = latitude;
        this.longitude = longitude;
    }
    
    public CameraData(long id, double latitude, double longitude, String description, Integer speedLimit, String direction) {
        this(id, latitude, longitude);
        this.description = description;
        this.speedLimit = speedLimit;
        this.direction = direction;
    }
    
    // Getters and Setters
    public long getId() {
        return id;
    }
    
    public void setId(long id) {
        this.id = id;
    }
    
    public double getLatitude() {
        return latitude;
    }
    
    public void setLatitude(double latitude) {
        this.latitude = latitude;
    }
    
    public double getLongitude() {
        return longitude;
    }
    
    public void setLongitude(double longitude) {
        this.longitude = longitude;
    }
    
    public String getDescription() {
        return description;
    }
    
    public void setDescription(String description) {
        this.description = description;
    }
    
    public Integer getSpeedLimit() {
        return speedLimit;
    }
    
    public void setSpeedLimit(Integer speedLimit) {
        this.speedLimit = speedLimit;
    }
    
    public String getDirection() {
        return direction;
    }
    
    public void setDirection(String direction) {
        this.direction = direction;
    }
    
    public long getLastUpdated() {
        return lastUpdated;
    }
    
    public void setLastUpdated(long lastUpdated) {
        this.lastUpdated = lastUpdated;
    }
    
    /**
     * Check if camera has speed limit information
     * @return true if speed limit is available
     */
    public boolean hasSpeedLimit() {
        return speedLimit != null && speedLimit > 0;
    }
    
    /**
     * Get formatted speed limit string
     * @return Formatted speed limit or "Unknown"
     */
    public String getFormattedSpeedLimit() {
        return hasSpeedLimit() ? speedLimit + " км/ч" : "Неизвестно";
    }
    
    /**
     * Get formatted description or default text
     * @return Description or default text
     */
    public String getFormattedDescription() {
        return description != null && !description.isEmpty() ? description : "Камера контроля скорости";
    }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        CameraData that = (CameraData) o;
        return id == that.id;
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
    
    @Override
    public String toString() {
        return "CameraData{" +
                "id=" + id +
                ", latitude=" + latitude +
                ", longitude=" + longitude +
                ", description='" + description + '\'' +
                ", speedLimit=" + speedLimit +
                ", direction='" + direction + '\'' +
                ", lastUpdated=" + lastUpdated +
                '}';
    }
}
