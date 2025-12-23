package com.speedcamera.alert.api

object OverpassQueryBuilder {
    
    fun buildRussiaSpeedCameraQuery(): String {
        return """
            [out:json][timeout:60];
            (
              node["highway"="speed_camera"](41.2,19.6,81.8,169.0);
              node["camera:type"="speed"](41.2,19.6,81.8,169.0);
              node["camera:type"="traffic"](41.2,19.6,81.8,169.0);
              node["enforcement"="speed"](41.2,19.6,81.8,169.0);
              node["enforcement"="traffic"](41.2,19.6,81.8,169.0);
              node["traffic_sign"="speed_camera"](41.2,19.6,81.8,169.0);
              node["traffic_sign"="speed_limit"](41.2,19.6,81.8,169.0);
              node["camera:direction"](41.2,19.6,81.8,169.0);
              way["highway"="speed_camera"](41.2,19.6,81.8,169.0);
              way["camera:type"="speed"](41.2,19.6,81.8,169.0);
              way["camera:type"="traffic"](41.2,19.6,81.8,169.0);
              way["enforcement"="speed"](41.2,19.6,81.8,169.0);
              way["enforcement"="traffic"](41.2,19.6,81.8,169.0);
              way["traffic_sign"="speed_camera"](41.2,19.6,81.8,169.0);
              way["traffic_sign"="speed_limit"](41.2,19.6,81.8,169.0);
              way["camera:direction"](41.2,19.6,81.8,169.0);
              relation["highway"="speed_camera"](41.2,19.6,81.8,169.0);
              relation["camera:type"="speed"](41.2,19.6,81.8,169.0);
              relation["camera:type"="traffic"](41.2,19.6,81.8,169.0);
              relation["enforcement"="speed"](41.2,19.6,81.8,169.0);
              relation["enforcement"="traffic"](41.2,19.6,81.8,169.0);
              relation["traffic_sign"="speed_camera"](41.2,19.6,81.8,169.0);
              relation["traffic_sign"="speed_limit"](41.2,19.6,81.8,169.0);
              relation["camera:direction"](41.2,19.6,81.8,169.0);
            );
            out center meta;
        """.trimIndent()
    }
    
    fun buildBoundingBoxQuery(minLat: Double, minLon: Double, maxLat: Double, maxLon: Double): String {
        return """
            [out:json][timeout:30];
            (
              node["highway"="speed_camera"]($minLat,$minLon,$maxLat,$maxLon);
              way["highway"="speed_camera"]($minLat,$minLon,$maxLat,$maxLon);
              relation["highway"="speed_camera"]($minLat,$minLon,$maxLat,$maxLon);
            );
            out center meta;
        """.trimIndent()
    }
    
    fun buildMoscowRegionQuery(): String {
        return """
            [out:json][timeout:60];
            (
              node["highway"="speed_camera"](55.0,36.0,56.5,38.5);
              node["camera:type"="speed"](55.0,36.0,56.5,38.5);
              node["camera:type"="traffic"](55.0,36.0,56.5,38.5);
              node["enforcement"="speed"](55.0,36.0,56.5,38.5);
              node["enforcement"="traffic"](55.0,36.0,56.5,38.5);
              node["traffic_sign"="speed_camera"](55.0,36.0,56.5,38.5);
              node["traffic_sign"="speed_limit"](55.0,36.0,56.5,38.5);
              node["camera:direction"](55.0,36.0,56.5,38.5);
              way["highway"="speed_camera"](55.0,36.0,56.5,38.5);
              way["camera:type"="speed"](55.0,36.0,56.5,38.5);
              way["camera:type"="traffic"](55.0,36.0,56.5,38.5);
              way["enforcement"="speed"](55.0,36.0,56.5,38.5);
              way["enforcement"="traffic"](55.0,36.0,56.5,38.5);
              way["traffic_sign"="speed_camera"](55.0,36.0,56.5,38.5);
              way["traffic_sign"="speed_limit"](55.0,36.0,56.5,38.5);
              way["camera:direction"](55.0,36.0,56.5,38.5);
              relation["highway"="speed_camera"](55.0,36.0,56.5,38.5);
              relation["camera:type"="speed"](55.0,36.0,56.5,38.5);
              relation["camera:type"="traffic"](55.0,36.0,56.5,38.5);
              relation["enforcement"="speed"](55.0,36.0,56.5,38.5);
              relation["enforcement"="traffic"](55.0,36.0,56.5,38.5);
              relation["traffic_sign"="speed_camera"](55.0,36.0,56.5,38.5);
              relation["traffic_sign"="speed_limit"](55.0,36.0,56.5,38.5);
              relation["camera:direction"](55.0,36.0,56.5,38.5);
            );
            out center meta;
        """.trimIndent()
    }
}
