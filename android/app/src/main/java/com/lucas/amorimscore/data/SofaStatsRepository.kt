package com.lucas.amorimscore.data

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class SofaStatsRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val BASE = "https://api.sofascore.com/api/v1"

    private val UA = "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

    fun getEvents(date: String): Map<String, Any> =
        get("$BASE/sport/football/scheduled-events/$date")

    fun getEvent(eventId: Long): Map<String, Any> =
        get("$BASE/event/$eventId")

    fun getStatistics(eventId: Long): Map<String, Any> =
        get("$BASE/event/$eventId/statistics")

    fun getLineups(eventId: Long): Map<String, Any> =
        get("$BASE/event/$eventId/lineups")

    fun getIncidents(eventId: Long): Map<String, Any> =
        get("$BASE/event/$eventId/incidents")

    fun getH2H(homeId: Long, awayId: Long): Map<String, Any> =
        get("$BASE/team/$homeId/events/last/0")

    private fun get(url: String): Map<String, Any> {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", UA)
            .header("Accept", "application/json")
            .header("Referer", "https://www.sofascore.com/")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
            val body = resp.body?.string() ?: "{}"
            return jsonToMap(JSONObject(body))
        }
    }

    private fun jsonToMap(jo: JSONObject): Map<String, Any> {
        val map = mutableMapOf<String, Any>()
        val keys = jo.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            map[k] = when (val v = jo.get(k)) {
                is JSONObject -> jsonToMap(v)
                is JSONArray -> jsonArrayToList(v)
                else -> v
            }
        }
        return map
    }

    private fun jsonArrayToList(arr: JSONArray): List<Any> {
        val list = mutableListOf<Any>()
        for (i in 0 until arr.length()) {
            list.add(when (val v = arr.get(i)) {
                is JSONObject -> jsonToMap(v)
                is JSONArray -> jsonArrayToList(v)
                else -> v
            })
        }
        return list
    }
}