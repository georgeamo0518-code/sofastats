package com.lucas.amorimscore

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.lucas.amorimscore.data.SofaStatsRepository
import com.lucas.amorimscore.ui.DetailActivity
import com.lucas.amorimscore.ui.Match
import com.lucas.amorimscore.ui.MatchAdapter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var repo: SofaStatsRepository
    private lateinit var recycler: RecyclerView
    private lateinit var adapter: MatchAdapter
    private lateinit var tvStatus: TextView
    private lateinit var btnRetry: Button
    private lateinit var pageToday: View
    private lateinit var pageLab: View
    private lateinit var pageEv: View
    private lateinit var tvLabTitle: TextView
    private lateinit var tvLabResult: TextView
    private var selectedMatch: Match? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        repo = SofaStatsRepository()
        recycler = findViewById(R.id.recyclerMatches)
        tvStatus = findViewById(R.id.tvStatus)
        btnRetry = findViewById(R.id.btnRetry)
        pageToday = findViewById(R.id.pageToday)
        pageLab = findViewById(R.id.pageLab)
        pageEv = findViewById(R.id.pageEv)
        tvLabTitle = findViewById(R.id.tvLabTitle)
        tvLabResult = findViewById(R.id.tvLabResult)

        recycler.layoutManager = LinearLayoutManager(this)
        adapter = MatchAdapter(emptyList()) { match ->
            selectedMatch = match
            val intent = Intent(this, DetailActivity::class.java).apply {
                putExtra("EVENT_ID", match.id)
                putExtra("HOME_ID", match.homeId)
                putExtra("AWAY_ID", match.awayId)
            }
            startActivity(intent)
        }
        recycler.adapter = adapter

        findViewById<Button>(R.id.tabToday).setOnClickListener { showTab(0) }
        findViewById<Button>(R.id.tabLab).setOnClickListener { showTab(1) }
        findViewById<Button>(R.id.tabEv).setOnClickListener { showTab(2) }
        btnRetry.setOnClickListener { load() }

        findViewById<Button>(R.id.btnLabRun).setOnClickListener { runLab() }
        findViewById<Button>(R.id.btnCalcEv).setOnClickListener { calcEv() }

        showTab(0)
        load()
    }

    private fun showTab(index: Int) {
        pageToday.visibility = if (index == 0) View.VISIBLE else View.GONE
        pageLab.visibility = if (index == 1) View.VISIBLE else View.GONE
        pageEv.visibility = if (index == 2) View.VISIBLE else View.GONE
    }

    private fun load() {
        tvStatus.text = "Carregando jogos…"
        tvStatus.visibility = View.VISIBLE
        btnRetry.visibility = View.GONE
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                val football = parseMatches(repo.getFootballEvents(today))
                val basketball = parseMatches(repo.getBasketballEvents(today))
                val all = football + basketball
                withContext(Dispatchers.Main) {
                    adapter.update(all)
                    if (all.isEmpty()) {
                        tvStatus.text = "Nenhum jogo encontrado hoje."
                        tvStatus.visibility = View.VISIBLE
                    } else {
                        tvStatus.visibility = View.GONE
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    tvStatus.text = "Erro: ${e.message}"
                    tvStatus.visibility = View.VISIBLE
                    btnRetry.visibility = View.VISIBLE
                }
            }
        }
    }

    private fun runLab() {
        val m = selectedMatch
        if (m == null) {
            tvLabResult.text = "Toque em um jogo na aba Hoje primeiro."
            return
        }
        tvLabTitle.text = "${m.home} x ${m.away}"
        tvLabResult.text = "Analisando últimos 10 jogos..."
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val homeLast = repo.getTeamLast(m.homeId)
                val awayLast = repo.getTeamLast(m.awayId)
                val homeEvents = (homeLast["events"] as? List<*>) ?: emptyList<Any>()
                val awayEvents = (awayLast["events"] as? List<*>) ?: emptyList<Any>()
                val text = buildLabText(m, homeEvents, awayEvents)
                withContext(Dispatchers.Main) { tvLabResult.text = text }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) { tvLabResult.text = "Erro: ${e.message}" }
            }
        }
    }

    private fun buildLabText(m: Match, homeEvents: List<*>, awayEvents: List<*>): String {
        val sb = StringBuilder()
        sb.append("Amostra: últimos ${homeEvents.size} jogos do mandante e ${awayEvents.size} do visitante\n\n")
        sb.append("Frequência por linha (últimos jogos)\n")
        sb.append("Mercado: total de gols do jogo\n")
        val lines = listOf(1.5, 2.5, 3.5)
        for (line in lines) {
            val overHome = countOver(homeEvents, line)
            val overAway = countOver(awayEvents, line)
            val n = homeEvents.size + awayEvents.size
            val over = overHome + overAway
            val pct = if (n > 0) (over * 100 / n) else 0
            sb.append("Over ${line}: ${over}/${n} (${pct}%)\n")
        }
        return sb.toString()
    }

    private fun countOver(events: List<*>, line: Double): Int {
        var count = 0
        for (e in events) {
            val em = e as? Map<*, *> ?: continue
            val hs = (em["homeScore"] as? Map<*, *>)?.get("current") as? Number ?: continue
            val as_ = (em["awayScore"] as? Map<*, *>)?.get("current") as? Number ?: continue
            val total = hs.toInt() + as_.toInt()
            if (total > line) count++
        }
        return count
    }

    private fun calcEv() {
        val oddsStr = findViewById<EditText>(R.id.etOdds).text.toString().replace(',', '.')
        val probStr = findViewById<EditText>(R.id.etProb).text.toString().replace(',', '.')
        val odds = oddsStr.toDoubleOrNull()
        val prob = probStr.toDoubleOrNull()
        val result = findViewById<TextView>(R.id.tvEvResult)
        if (odds == null || prob == null || odds <= 1.0 || prob <= 0.0 || prob > 100.0) {
            result.text = "Informe valores válidos."
            return
        }
        val p = prob / 100.0
        val implied = 1.0 / odds
        val ev = (p * odds) - 1.0
        result.text = "Implícita: ${String.format(Locale.US, "%.1f", implied * 100)}%\n" +
            "Sua estimativa: ${String.format(Locale.US, "%.1f", prob)}%\n" +
            "EV: ${String.format(Locale.US, "%+.1f", ev * 100)}%"
    }

    private fun parseMatches(raw: Map<String, Any>): List<Match> {
        val out = mutableListOf<Match>()
        val events = raw["events"] as? List<*> ?: return out
        for (e in events) {
            val em = e as? Map<*, *> ?: continue
            val id = (em["id"] as? Number)?.toLong() ?: continue
            val homeTeam = em["homeTeam"] as? Map<*, *>
            val awayTeam = em["awayTeam"] as? Map<*, *>
            val homeName = homeTeam?.get("name") as? String ?: continue
            val awayName = awayTeam?.get("name") as? String ?: continue
            val homeId = (homeTeam?.get("id") as? Number)?.toLong() ?: 0
            val awayId = (awayTeam?.get("id") as? Number)?.toLong() ?: 0
            val hs = (em["homeScore"] as? Map<*, *>)?.get("current") as? Number ?: 0
            val as_ = (em["awayScore"] as? Map<*, *>)?.get("current") as? Number ?: 0
            out.add(Match(id, homeName, awayName, hs.toInt(), as_.toInt(), homeId, awayId))
        }
        return out
    }
}