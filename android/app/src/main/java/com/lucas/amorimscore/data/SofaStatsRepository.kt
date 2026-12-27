package com.lucas.amorimscore.data

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class SofaStatsRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val BASE = "https://api.sofascore.com/api/v1"
    private val UA = "SofaScore/25.1.0 (Android)"

    private val NBA_ID = 132L
    private val FOOTBALL_LEAGUES = listOf(325L, 373L, 384L, 480L, 17L, 8L, 35L, 23L, 34L, 238L, 37L, 7L, 679L, 17015L, 52L, 36L, 155L, 242L, 955L)

    private fun leagueEvents(leagueIds: List<Long>, date: String): Map<String, Any> {
        val events = mutableListOf<Any>()
        val seen = mutableSetOf<Long>()
        var lastError: Exception? = null
        var anyOk = false
        for (id in leagueIds) {
            try {
                val raw = get("/unique-tournament/$id/scheduled-events/$date")
                anyOk = true
                for (e in (raw["events"] as? List<*>) ?: emptyList<Any>()) {
                    val em = e as? Map<*, *> ?: continue
                    val eid = (em["id"] as? Number)?.toLong() ?: continue
                    if (seen.add(eid)) events.add(e)
                }
            } catch (e: Exception) { lastError = e }
        }
        if (!anyOk && lastError != null) throw lastError
        return mapOf("events" to events)
    }

    fun getFootballEvents(date: String) = leagueEvents(FOOTBALL_LEAGUES, date)
    fun getBasketballEvents(date: String) = leagueEvents(listOf(NBA_ID), date)

    fun getTeamLast(teamId: Long) = get("/team/$teamId/events/last/0")
    
    // Novos endpoints para NBA
    fun getEventLineups(eventId: Long) = get("/event/$eventId/lineups")
    fun getPlayerLastStats(playerId: Long) = get("/player/$playerId/statistics/last/0")

    private fun get(path: String): Map<String, Any> {
        val req = Request.Builder()
            .url(BASE + path)
            .header("User-Agent", UA)
            .header("Accept", "application/json")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code} em $path")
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