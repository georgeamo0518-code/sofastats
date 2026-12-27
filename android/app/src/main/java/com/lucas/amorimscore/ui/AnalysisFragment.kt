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
        if (homeId == 0L || awayId == 0L) {
            addCard("Nenhum jogo selecionado", "Selecione um jogo na aba Jogos para ver a análise detalhada.")
            return
        }

        addCard("Buscando dados...", "Aguarde enquanto analisamos o histórico das equipes.")
        
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (sport == "football") {
                    val homeRaw = repo.getTeamLast(homeId)
                    val awayRaw = repo.getTeamLast(awayId)
                    val homeForm = buildTeamForm(homeRaw, homeId)
                    val awayForm = buildTeamForm(awayRaw, awayId)
                    val result = FootballEngine.analyze(homeForm, awayForm)
                    
                    withContext(Dispatchers.Main) {
                        container.removeAllViews()
                        renderFootball(result, homeForm, awayForm)
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        container.removeAllViews()
                        addCard("Análise NBA", "O motor de projeção para NBA está sendo integrado. Por enquanto, use a aba Jogos para ver o placar real.")
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    container.removeAllViews()
                    addCard("Erro na análise", "Não foi possível obter os dados: ${e.message}\n\nVerifique sua conexão ou tente outro jogo.")
                }
            }
        }
    }

    private fun renderFootball(r: FootballEngine.MatchProbabilities?, home: FootballEngine.TeamForm, away: FootballEngine.TeamForm) {
        if (r == null) {
            addCard("Dados insuficientes", "São necessários pelo menos 5 jogos recentes de cada equipe para gerar a projeção.")
            return
        }
        addCard("Probabilidades da Partida",
            "Vitória Mandante: ${pct(r.homeWin)}\n" +
            "Empate: ${pct(r.draw)}\n" +
            "Vitória Visitante: ${pct(r.awayWin)}")
        
        addCard("Mercados de Gols",
            "Mais de 1.5: ${pct(r.over15)}\n" +
            "Mais de 2.5: ${pct(r.over25)}\n" +
            "Ambas Marcam: ${pct(r.btts)}")

        addCard("Expectativa de Gols",
            "Mandante: ${fmt(r.expectedHomeGoals)}\n" +
            "Visitante: ${fmt(r.expectedAwayGoals)}")

        addCard("Entenda a Projeção",
            "Baseada nos últimos ${r.sampleHome} jogos do mandante e ${r.sampleAway} do visitante. " +
            (if (r.reliable) "Amostra confiável." else "Atenção: amostra pequena."))
    }

    private fun buildTeamForm(raw: Map<String, Any>, teamId: Long): FootballEngine.TeamForm {
        val events = (raw["events"] as? List<*>) ?: emptyList<Any>()
        var gf = 0.0; var ga = 0.0; var hgf = 0.0; var hga = 0.0; var agf = 0.0; var aga = 0.0
        var n = 0
        for (e in events) {
            val em = e as? Map<*, *> ?: continue
            val hs = (em["homeScore"] as? Map<*, *>)?.get("current") as? Number ?: continue
            val as_ = (em["awayScore"] as? Map<*, *>)?.get("current") as? Number ?: continue
            val homeTeam = em["homeTeam"] as? Map<*, *> ?: continue
            val hId = (homeTeam["id"] as? Number)?.toLong() ?: 0
            
            val isHome = hId == teamId
            val h = hs.toInt(); val a = as_.toInt()
            
            if (isHome) {
                gf += h; ga += a; hgf += h; hga += a
            } else {
                gf += a; ga += h; agf += a; aga += h
            }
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
        val context = context ?: return
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_card_dark)
            setPadding(40, 40, 40, 40)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 32) }
        }
        val tvTitle = TextView(context).apply {
            text = title
            setTextColor(0xFFFF9800.toInt())
            textSize = 15f
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        val tvBody = TextView(context).apply {
            text = body
            setTextColor(0xFFFFFFFF.toInt())
            textSize = 14f
            setPadding(0, 16, 0, 0)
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