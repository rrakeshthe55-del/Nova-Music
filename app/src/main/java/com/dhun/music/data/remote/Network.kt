package com.dhun.music.data.remote

import android.content.Context
import com.google.gson.GsonBuilder
import okhttp3.Cache
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit

object Network {

    private const val JAMENDO_BASE = "https://api.jamendo.com/"
    private const val LYRICS_BASE = "https://lrclib.net/"
    private const val AUDIUS_BASE = "https://api.audius.co/"

    private var httpCache: Cache? = null

    /** Called once from the Application so API responses can be cached on disk. */
    fun init(context: Context) {
        if (httpCache == null) {
            httpCache = Cache(File(context.cacheDir, "http-cache"), 25L * 1024L * 1024L)
        }
    }

    fun cacheSizeBytes(): Long = httpCache?.size() ?: 0L

    fun clearCache() {
        runCatching { httpCache?.evictAll() }
    }

    /** Shared client; also used by the download repository. */
    val http: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .cache(httpCache)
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
