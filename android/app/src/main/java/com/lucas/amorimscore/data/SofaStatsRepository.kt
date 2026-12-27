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

    // A API NÃO tem lista do dia por esporte
    // (/sport/{esporte}/scheduled-events/{data} responde 404).
    // A lista do dia é por liga: /unique-tournament/{id}/scheduled-events/{data}
    private val NBA_ID = 132L
    private val FOOTBALL_LEAGUES = listOf(
        325L, // Brasileirão Série A
        373L, // Copa do Brasil
        384L, // Libertadores
        480L, // Sul-Americana
        17L,  // Premier League
        8L,   // LaLiga
        35L,  // Bundesliga
        23L,  // Serie A (Itália)
        34L,  // Ligue 1
        238L, // Liga Portugal
        37L,  // Eredivisie
        7L,   // Champions League
        679L, // Europa League
        17015L, // Conference League
        52L,  // Süper Lig
        36L,  // Scottish Premiership
        155L, // Liga Profesional (Argentina)
        242L, // MLS
        955L  // Saudi Pro League
    )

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
            } catch (e: Exception) {
                // Liga sem jogo no dia pode responder erro; só falha
                // de verdade se nenhuma liga responder.
                lastError = e
            }
        }
        if (!anyOk && lastError != null) throw lastError
        return mapOf("events" to events)
    }

    // Jogos do dia
    fun getFootballEvents(date: String): Map<String, Any> =
        leagueEvents(FOOTBALL_LEAGUES, date)

    fun getBasketballEvents(date: String): Map<String, Any> =
        leagueEvents(listOf(NBA_ID), date)

    // Jogos do dia (futebol + basquete) — usado pela MainActivity
    fun getEvents(date: String): Map<String, Any> =
        leagueEvents(listOf(NBA_ID) + FOOTBALL_LEAGUES, date)

    // Ao vivo
    fun getLiveBasketball(): Map<String, Any> = get("/sport/basketball/events/live")
    fun getLiveFootball(): Map<String, Any> = get("/sport/football/events/live")

    // Partida
    fun getEvent(eventId: Long): Map<String, Any> = get("/event/$eventId")
    fun getStatistics(eventId: Long): Map<String, Any> = get("/event/$eventId/statistics")
    fun getLineups(eventId: Long): Map<String, Any> = get("/event/$eventId/lineups")
    fun getIncidents(eventId: Long): Map<String, Any> = get("/event/$eventId/incidents")

    // H2H: usado pelo H2HFragment (homeId, awayId)
    fun getH2H(homeId: Long, awayId: Long): Map<String, Any> =
        get("/team/$homeId/events/last/0")

    // Time
    fun getTeamLast(teamId: Long): Map<String, Any> = get("/team/$teamId/events/last/0")
    fun getTeamNext(teamId: Long): Map<String, Any> = get("/team/$teamId/events/next/0")

    // Classificação e busca
    fun getStandings(tournamentId: Long, seasonId: Long): Map<String, Any> =
        get("/unique-tournament/$tournamentId/season/$seasonId/standings/total")

    fun search(term: String): Map<String, Any> =
        get("/search/all?q=${java.net.URLEncoder.encode(term, "UTF-8")}")

    // Imagens
    fun teamImageUrl(teamId: Long) = "$BASE/team/$teamId/image"
    fun playerImageUrl(playerId: Long) = "$BASE/player/$playerId/image"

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
