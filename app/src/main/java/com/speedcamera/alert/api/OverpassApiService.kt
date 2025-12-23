package com.speedcamera.alert.api

import com.speedcamera.alert.model.OverpassResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface OverpassApiService {
    @GET("interpreter")
    suspend fun getSpeedCameras(
        @Query("data") query: String
    ): Response<OverpassResponse>
}
