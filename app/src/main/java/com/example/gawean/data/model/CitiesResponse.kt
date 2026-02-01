package com.example.gawean.data.model

import com.google.gson.annotations.SerializedName

/**
 * Response for GET /api/jobs/cities
 */
data class CitiesResponse(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("message")
    val message: String,

    @SerializedName("data")
    val data: List<String>
)

