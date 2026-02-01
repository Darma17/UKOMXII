package com.example.gawean.data.api

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiClient {
    // PENTING: Ganti dengan IP yang sesuai:
    // - Untuk emulator Android Studio: gunakan 10.0.2.2
    // - Untuk device fisik: gunakan IP komputer Anda (contoh: 192.168.x.x)
    // - Jangan gunakan 127.0.0.1 karena itu localhost di device, bukan di komputer
    //
    // Pastikan server Laravel berjalan dengan:
    // php artisan serve --host=0.0.0.0 --port=8000

    // Uncomment salah satu sesuai kebutuhan:
    // const val BASE_URL = "http://10.0.2.2:8000/"      // Untuk Emulator
    const val BASE_URL = "http://192.168.30.228:8000/"   // Untuk Device Fisik

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val apiService: ApiService = retrofit.create(ApiService::class.java)
}
