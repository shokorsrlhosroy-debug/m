package com.example.data.remote

import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

object NetworkClient {
    val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(45, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }
}
