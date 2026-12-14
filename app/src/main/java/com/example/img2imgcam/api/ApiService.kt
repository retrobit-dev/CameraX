package com.example.img2imgcam.api

import okhttp3.RequestBody
import retrofit2.http.*

data class Img2ImgResponse(
    val output: List<String>? = null,
    val imageBase64: String? = null,
    val error: String? = null
)

interface ApiService {

    @Multipart
    @POST("img2img")
    suspend fun process(
        @Header("Authorization") token: String,
        @Part("image") image: RequestBody,
        @Part("prompt") prompt: RequestBody
    ): Img2ImgResponse
}

object ApiClient {

    // Ganti dengan URL API kamu. WAJIB diakhiri "/" agar Retrofit valid
    // (contoh: "https://api.example.com/")
    private const val BASE_URL = "https://api.contohmu.com/"

    private val gson = com.google.gson.GsonBuilder().setLenient().create()

    val service: ApiService by lazy {
        retrofit2.Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(retrofit2.converter.gson.GsonConverterFactory.create(gson))
            .build()
            .create(ApiService::class.java)
    }

    // Ganti dengan token asli kamu (format "Bearer xxx")
    const val API_TOKEN = "Bearer YOUR_TOKEN_HERE"
}
