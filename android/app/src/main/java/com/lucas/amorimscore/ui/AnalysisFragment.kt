package com.lucas.amorimscore.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.lucas.amorimscore.R
import com.lucas.amorimscore.data.SofaStatsRepository
import com.lucas.amorimscore.engine.FootballEngine
import com.lucas.amorimscore.engine.NbaEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class AnalysisFragment : Fragment() {

    private lateinit var repo: SofaStatsRepository
    private lateinit var container: LinearLayout
    private var homeId: Long = 0
    private var awayId: Long = 0
    private var eventId: Long = 0
    private var sport: String = "football"

    override fun onCreateView(inflater: LayoutInflater, parent: ViewGroup?, state: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_analysis, parent, false)
    }

    override fun onViewCreated(view: View, state: Bundle?) {
        repo = SofaStatsRepository()
        container = view.findViewById(R.id.analysisContainer)
        arguments?.let {
            homeId = it.getLong("HOME_ID", 0)
            awayId = it.getLong("AWAY_ID", 0)
            eventId = it.getLong("EVENT_ID", 0)
            sport = it.getString("SPORT", "football") ?: "football"
        }
        loadAnalysis()
    }

    private fun loadAnalysis() {
        container.removeAllViews()
        if (eventId == 0L) {
            addCard("Atenção", "Selecione um jogo na aba Jogos primeiro.")
            return
        }

        addCard("Analisando...", "Buscando dados de $sport...")

        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (sport == "football") {
                    val homeForm = buildTeamForm(repo.getTeamLast(homeId), homeId)
                    val awayForm = buildTeamForm(repo.getTeamLast(awayId), awayId)
                    val result = FootballEngine.analyze(homeForm, awayForm)
                    withContext(Dispatchers.Main) {
                        container.removeAllViews()
                        renderFootball(result)
                    }
                } else {
                    // NBA Flow
                    var players = parseNbaPlayers(repo.getEventLineups(eventId))
                    var fromFallback = false

                    // Fallback: se nao tem escalacao, pega jogadores do ultimo jogo de cada time
                    if (players.isEmpty()) {
                        fromFallback = true
                        val homeLast = repo.getTeamLast(homeId)
                        val awayLast = repo.getTeamLast(awayId)
                        players = parsePlayersFromLastEvents(homeLast) + parsePlayersFromLastEvents(awayLast)
                    }

                    if (players.isEmpty()) {
                        withContext(Dispatchers.Main) {
                            container.removeAllViews()
                            addCard("NBA", "Escalações e histórico de jogadores indisponíveis para este jogo no momento.")
                        }
                        return@launch
                    }

                    val topPlayer = players[0]
                    val statsRaw = repo.getPlayerLastStats(topPlayer.id)
                    val games = parseNbaGames(statsRaw)
                    val projection = NbaEngine.project(games)

                    withContext(Dispatchers.Main) {
                        container.removeAllViews()
                        if (fromFallback) {
                            addCard("Aviso", "Escalações oficiais ainda não saíram. Usando último jogo dos times como base.")
                        }
                        renderNba(topPlayer.name, projection)
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    container.removeAllViews()
                    addCard("Erro na Análise", "Detalhe: ${e.message ?: "Erro desconhecido"}")
                }
            }
        }
    }

    private fun renderNba(name: String, p: NbaEngine.PlayerProjection?) {
        if (p == null) {
            addCard("Dados Insuficientes", "Não há histórico recente para $name.")
            return
        }
        addCard("Projeção NBA: $name",
            "🏀 Pontos: ${fmt(p.projectedPoints)}\n" +
            "🛡️ Rebotes: ${fmt(p.projectedRebounds)}\n" +
            "🪄 Assistências: ${fmt(p.projectedAssists)}")

        addCard("Consistência (Últimos 10)",
            "Média Pontos: ${fmt(p.pointsAvg10)}\n" +
            "Média Minutos: ${fmt(p.minutesAvg)}min\n" +
            "Confiabilidade: ${if (p.reliable) "Alta" else "Média"}")
    }

    private fun parseNbaPlayers(raw: Map<String, Any>): List<NbaPlayer> {
        val out = mutableListOf<NbaPlayer>()
        val home = (raw["home"] as? Map<*, *>)?.get("players") as? List<*> ?: emptyList<Any>()
        val away = (raw["away"] as? Map<*, *>)?.get("players") as? List<*> ?: emptyList<Any>()

        for (p in (home + away)) {
            val pm = (p as? Map<*, *>)?.get("player") as? Map<*, *> ?: continue
            val id = (pm["id"] as? Number)?.toLong() ?: continue
            val name = pm["name"] as? String ?: "Jogador"
            out.add(NbaPlayer(id, name))
        }
        return out
    }

    // Fallback: extrai jogadores do ultimo evento de cada time (lineups do evento passado)
    private fun parsePlayersFromLastEvents(raw: Map<String, Any>): List<NbaPlayer> {
        val out = mutableListOf<NbaPlayer>()
        val events = raw["events"] as? List<*> ?: return out
        for (e in events) {
            val em = e as? Map<*, *> ?: continue
            val eid = (em["id"] as? Number)?.toLong() ?: continue
            val lineups = try { repo.getEventLineups(eid) } catch (ex: Exception) { continue }
            out.addAll(parseNbaPlayers(lineups))
            if (out.isNotEmpty()) break
        }
        return out
    }

    private fun parseNbaGames(raw: Map<String, Any>): List<NbaEngine.PlayerGame> {
        val out = mutableListOf<NbaEngine.PlayerGame>()
        val stats = raw["statistics"] as? List<*> ?: return out
        for (s in stats) {
            val sm = s as? Map<*, *> ?: continue
            val inner = (sm["statistics"] as? Map<*, *>) ?: sm
            out.add(NbaEngine.PlayerGame(
                points = (inner["points"] as? Number)?.toInt() ?: 0,
                rebounds = (inner["rebounds"] as? Number)?.toInt() ?: 0,
                assists = (inner["assists"] as? Number)?.toInt() ?: 0,
                threes = (inner["threePointsMade"] as? Number)?.toInt() ?: 0,
                steals = (inner["steals"] as? Number)?.toInt() ?: 0,
                blocks = (inner["blocks"] as? Number)?.toInt() ?: 0,
                minutes = (inner["secondsPlayed"] as? Number)?.toDouble()?.div(60.0) ?: 0.0,
                isHome = true
            ))
        }
        return out
    }

    private fun renderFootball(r: FootballEngine.MatchProbabilities?) {
        if (r == null) return
        addCard("Probabilidades", "Casa: ${pct(r.homeWin)} | Empate: ${pct(r.draw)} | Fora: ${pct(r.awayWin)}")
        addCard("Mercados de Gols", "Over 1.5: ${pct(r.over15)} | Over 2.5: ${pct(r.over25)} | BTTS: ${pct(r.btts)}")
        addCard("Expectativa (xG)", "Mandante: ${fmt(r.expectedHomeGoals)} | Visitante: ${fmt(r.expectedAwayGoals)}")
    }

    private fun buildTeamForm(raw: Map<String, Any>, teamId: Long): FootballEngine.TeamForm {
        val events = (raw["events"] as? List<*>) ?: emptyList<Any>()
        var gf = 0.0; var ga = 0.0; var n = 0
        for (e in events) {
            val em = e as? Map<*, *> ?: continue
            val hs = (em["homeScore"] as? Map<*, *>)?.get("current") as? Number ?: continue
            val as_ = (em["awayScore"] as? Map<*, *>)?.get("current") as? Number ?: continue
            val hId = ((em["homeTeam"] as? Map<*, *>)?.get("id") as? Number)?.toLong() ?: 0
            if (hId == teamId) { gf += hs.toInt(); ga += as_.toInt() } else { gf += as_.toInt(); ga += hs.toInt() }
            n++
        }
        return FootballEngine.TeamForm(n, gf, ga, gf, ga, gf, ga, 5.0, 2.5, 12.0, 4.5, 50.0)
    }

    private fun addCard(title: String, body: String) {
        val context = context ?: return
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_card_dark)
            setPadding(40, 40, 40, 40)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 0, 0, 32) }
        }
        card.addView(TextView(context).apply { text = title; setTextColor(0xFFFF9800.toInt()); textSize = 15f; setTypeface(null, 1) })
        card.addView(TextView(context).apply { text = body; setTextColor(0xFFFFFFFF.toInt()); textSize = 14f; setPadding(0, 16, 0, 0) })
        container.addView(card)
    }

    private fun pct(v: Double) = String.format(Locale.US, "%.0f%%", v * 100)
    private fun fmt(v: Double) = String.format(Locale.US, "%.2f", v)

    data class NbaPlayer(val id: Long, val name: String)

    companion object {
        fun newInstance(eventId: Long, homeId: Long, awayId: Long, sport: String): AnalysisFragment {
            return AnalysisFragment().apply {
                arguments = Bundle().apply {
                    putLong("EVENT_ID", eventId)
                    putLong("HOME_ID", homeId)
                    putLong("AWAY_ID", awayId)
                    putString("SPORT", sport)
                }
            }
        }
    }
}