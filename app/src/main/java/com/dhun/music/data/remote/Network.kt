package com.dhun.music.data.remote

import com.google.gson.GsonBuilder
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object Network {

    private const val JAMENDO_BASE = "https://api.jamendo.com/"
    private const val LYRICS_BASE = "https://lrclib.net/"
    private const val AUDIUS_BASE = "https://api.audius.co/"

    /** Shared client; also used by the download repository. */
    val http: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .addInterceptor(HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            })
            .build()
    }

    private val gson = GsonBuilder().setLenient().create()

    private fun retrofit(baseUrl: String): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(http)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()

    val jamendo: JamendoApi by lazy { retrofit(JAMENDO_BASE).create(JamendoApi::class.java) }

    val lyrics: LyricsApi by lazy { retrofit(LYRICS_BASE).create(LyricsApi::class.java) }

    val audius: com.dhun.music.data.source.AudiusApi by lazy {
        retrofit(AUDIUS_BASE).create(com.dhun.music.data.source.AudiusApi::class.java)
    }
}
