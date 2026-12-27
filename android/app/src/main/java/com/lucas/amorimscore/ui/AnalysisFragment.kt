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
        addCard("Carregando análise...", "")
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (sport == "football" && homeId > 0 && awayId > 0) {
                    val home = buildTeamForm(repo.getTeamLast(homeId))
                    val away = buildTeamForm(repo.getTeamLast(awayId))
                    val result = FootballEngine.analyze(home, away)
                    withContext(Dispatchers.Main) { renderFootball(result, home, away) }
                } else {
                    withContext(Dispatchers.Main) {
                        addCard("Análise NBA", "Selecione um jogador na aba Jogos para ver a projeção individual.")
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    addCard("Erro", e.message ?: "Não foi possível carregar a análise.")
                }
            }
        }
    }

    private fun renderFootball(r: FootballEngine.MatchProbabilities?, home: FootballEngine.TeamForm, away: FootballEngine.TeamForm) {
        container.removeAllViews()
        if (r == null) {
            addCard("Dados insuficientes", "São necessários pelo menos 5 jogos recentes de cada equipe para gerar a projeção.")
            return
        }
        addCard("Probabilidades da partida",
            "Vitória mandante: ${pct(r.homeWin)}\n" +
            "Empate: ${pct(r.draw)}\n" +
            "Vitória visitante: ${pct(r.awayWin)}")
        addCard("Mercados de gols",
            "Mais de 0.5: ${pct(r.over05)}\n" +
            "Mais de 1.5: ${pct(r.over15)}\n" +
            "Mais de 2.5: ${pct(r.over25)}\n" +
            "Mais de 3.5: ${pct(r.over35)}\n" +
            "Ambas marcam: ${pct(r.btts)}")
        addCard("Gols esperados",
            "Mandante: ${fmt(r.expectedHomeGoals)}\n" +
            "Visitante: ${fmt(r.expectedAwayGoals)}")
        addCard("Escanteios e cartões",
            "Mais de 9.5 escanteios: ${pct(r.cornersOver95)}\n" +
            "Mais de 4.5 cartões: ${pct(r.cardsOver45)}")
        addCard("ENTENDA ESTA PROJEÇÃO",
            "A projeção usa a força ofensiva e defensiva das duas equipes nos últimos jogos (${r.sampleHome} do mandante e ${r.sampleAway} do visitante). " +
            "Os gols esperados são ${fmt(r.expectedHomeGoals)} para o mandante e ${fmt(r.expectedAwayGoals)} para o visitante, ajustados pelo desempenho em casa e fora. " +
            "Quanto maior a amostra, mais confiável é o resultado. " +
            (if (r.reliable) "Amostra considerada confiável (10+ jogos por equipe)." else "Atenção: amostra pequena — use como referência, não como certeza."))
    }

    private fun buildTeamForm(raw: Map<String, Any>): FootballEngine.TeamForm {
        val events = (raw["events"] as? List<*>) ?: emptyList<Any>()
        var gf = 0.0; var ga = 0.0; var hgf = 0.0; var hga = 0.0; var agf = 0.0; var aga = 0.0
        var n = 0
        for (e in events) {
            val em = e as? Map<*, *> ?: continue
            val hs = (em["homeScore"] as? Map<*, *>)?.get("current") as? Number ?: continue
            val as_ = (em["awayScore"] as? Map<*, *>)?.get("current") as? Number ?: continue
            val homeTeam = em["homeTeam"] as? Map<*, *> ?: continue
            val awayTeam = em["awayTeam"] as? Map<*, *> ?: continue
            val homeTeamId = (homeTeam["id"] as? Number)?.toLong() ?: 0
            val awayTeamId = (awayTeam["id"] as? Number)?.toLong() ?: 0
            val teamId = homeTeamId
            val isHome = homeTeamId == teamId && teamId > 0
            val h = hs.toInt(); val a = as_.toInt()
            if (isHome) { gf += h; ga += a; hgf += h; hga += a } else { gf += a; ga += h; agf += a; aga += h }
            n++
        }
        return FootballEngine.TeamForm(
            matches = n, goalsFor = gf, goalsAgainst = ga,
            homeGoalsFor = hgf, homeGoalsAgainst = hga,
            awayGoalsFor = agf, awayGoalsAgainst = aga,
            cornersAvg = 5.0, cardsAvg = 2.5, shotsAvg = 12.0, shotsOnTargetAvg = 4.5, possessionAvg = 50.0
        )
    }

    private fun addCard(title: String, body: String) {
        val card = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFF1E1E2E.toInt())
            setPadding(32, 32, 32, 32)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 24) }
        }
        val tvTitle = TextView(requireContext()).apply {
            text = title
            setTextColor(0xFFFF9800.toInt())
            textSize = 14f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        val tvBody = TextView(requireContext()).apply {
            text = body
            setTextColor(0xFFFFFFFF.toInt())
            textSize = 13f
            setPadding(0, 12, 0, 0)
        }
        card.addView(tvTitle)
        card.addView(tvBody)
        container.addView(card)
    }

    private fun pct(v: Double) = String.format(Locale.US, "%.0f%%", v * 100)
    private fun fmt(v: Double) = String.format(Locale.US, "%.2f", v)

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