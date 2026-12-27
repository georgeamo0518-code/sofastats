package com.lucas.amorimscore.data

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

object SofaApi {
    const val BASE_URL = "https://api.sofascore.com/api/v1/"
    const val USER_AGENT = "SofaScore/25.1.0 (Android)"

    val service: SofaApiService by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.NONE
        }
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "application/json")
                    .build()
                chain.proceed(req)
            }
            .addInterceptor(logging)
            .connectTimeout(15, TimeUnit.SECONDS)
            .build()

        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SofaApiService::class.java)
    }
}

interface SofaApiService {
    @GET("sport/{sport}/scheduled-events/{date}")
    suspend fun scheduledEvents(@Path("sport") sport: String, @Path("date") date: String): Map<String, Any>

    @GET("sport/{sport}/events/live")
    suspend fun liveEvents(@Path("sport") sport: String): Map<String, Any>

    @GET("event/{id}/statistics")
    suspend fun eventStatistics(@Path("id") id: Long): Map<String, Any>

    @GET("event/{id}/lineups")
    suspend fun eventLineups(@Path("id") id: Long): Map<String, Any>

    @GET("event/{id}/h2h")
    suspend fun eventH2H(@Path("id") id: Long): Map<String, Any>

    @GET("unique-tournament/{tournamentId}/season/{seasonId}/standings/total")
    suspend fun standings(@Path("tournamentId") tId: Long, @Path("seasonId") sId: Long): Map<String, Any>

    @GET("search/all")
    suspend fun search(@Query("q") query: String): Map<String, Any>
}