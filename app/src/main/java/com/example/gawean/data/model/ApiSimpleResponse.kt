package com.example.gawean.data.model

import com.google.gson.annotations.SerializedName

data class ApiSimpleResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("message") val message: String? = null,
    @SerializedName("data") val data: Map<String, Any>? = null
)

