package com.lucas.amorimscore.data

import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Camada única de acesso ao SofaStats.
 * Regra de ouro: nunca inventa estatística. Se a API não retorna, o campo some.
 * Cache curto para não abusar da API pública não-oficial.
 */
class SofaStatsRepository {

    private val statsCache = LruCache<Long, Map<String, Any>>(50)
    private val standingsCache = LruCache<String, Map<String, Any>>(20)
    private val lineupsCache = LruCache<Long, Map<String, Any>>(30)

    suspend fun getStatistics(eventId: Long, forceRefresh: Boolean = false): Map<String, Any> =
        withContext(Dispatchers.IO) {
            if (!forceRefresh) statsCache.get(eventId)?.let { return@withContext it }
            val data = SofaApi.service.eventStatistics(eventId)
            statsCache.put(eventId, data)
            data
        }

    suspend fun getLineups(eventId: Long): Map<String, Any> =
        withContext(Dispatchers.IO) {
            lineupsCache.get(eventId)?.let { return@withContext it }
            val data = SofaApi.service.eventLineups(eventId)
            lineupsCache.put(eventId, data)
            data
        }

    suspend fun getStandings(tournamentId: Long, seasonId: Long): Map<String, Any> =
        withContext(Dispatchers.IO) {
            val key = "$tournamentId-$seasonId"
            standingsCache.get(key)?.let { return@withContext it }
            val data = SofaApi.service.standings(tournamentId, seasonId)
            standingsCache.put(key, data)
            data
        }

    suspend fun getH2H(eventId: Long): Map<String, Any> =
        withContext(Dispatchers.IO) { SofaApi.service.eventH2H(eventId) }

    suspend fun getLive(sport: String): Map<String, Any> =
        withContext(Dispatchers.IO) { SofaApi.service.liveEvents(sport) }

    suspend fun getScheduled(sport: String, date: String): Map<String, Any> =
        withContext(Dispatchers.IO) { SofaApi.service.scheduledEvents(sport, date) }

    suspend fun search(query: String): Map<String, Any> =
        withContext(Dispatchers.IO) { SofaApi.service.search(query) }

    /**
     * Extrai apenas estatísticas que a API realmente retornou.
     * Se uma chave não existir no payload, ela não entra na lista.
     */
    fun parseStats(raw: Map<String, Any>): List<StatPair> {
        val out = mutableListOf<StatPair>()
        val groups = raw["statistics"] as? List<*> ?: return emptyList()
        for (g in groups) {
            val groupMap = g as? Map<*, *> ?: continue
            val items = groupMap["statisticsItems"] as? List<*> ?: continue
            for (item in items) {
                val m = item as? Map<*, *> ?: continue
                val name = m["name"] as? String ?: continue
                val home = m["home"]?.toString() ?: continue
                val away = m["away"]?.toString() ?: continue
                if (home.isBlank() && away.isBlank()) continue
                out.add(StatPair(name, home, away))
            }
        }
        return out
    }
}

data class StatPair(val name: String, val home: String, val away: String)