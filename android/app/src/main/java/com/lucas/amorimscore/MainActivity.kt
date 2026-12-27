package com.lucas.amorimscore

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButtonToggleGroup
import com.lucas.amorimscore.data.SofaStatsRepository
import com.lucas.amorimscore.ui.AnalysisFragment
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
    private lateinit var container: View
    private lateinit var bottomNav: BottomNavigationView
    private lateinit var toggleSport: MaterialButtonToggleGroup
    private var sport: String = "football"
    private var selectedMatch: Match? = null
    private var selectedSport: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        repo = SofaStatsRepository()
        container = findViewById(R.id.container)
        bottomNav = findViewById(R.id.bottom_navigation)
        toggleSport = findViewById(R.id.toggleSport)

        toggleSport.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val newSport = if (checkedId == R.id.btnNBA) "basketball" else "football"
            if (newSport != sport) {
                sport = newSport
                selectedMatch = null
                selectedSport = null
            }
            showCurrentTab()
        }

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_matches -> { showMatches(); true }
                R.id.nav_analysis -> { showAnalysis(); true }
                R.id.nav_favorites -> { showPlaceholder("Favoritos", "Seus jogos e jogadores favoritos aparecerão aqui."); true }
                R.id.nav_reports -> { showPlaceholder("Relatórios", "O histórico de precisão das projeções aparecerá aqui."); true }
                else -> false
            }
        }

        bottomNav.selectedItemId = R.id.nav_matches
        showMatches()
    }

    private var currentTab = R.id.nav_matches

    private fun showCurrentTab() {
        when (currentTab) {
            R.id.nav_matches -> showMatches()
            R.id.nav_analysis -> showAnalysis()
            R.id.nav_favorites -> showPlaceholder("Favoritos", "Seus jogos e jogadores favoritos aparecerão aqui.")
            R.id.nav_reports -> showPlaceholder("Relatórios", "O histórico de precisão das projeções aparecerá aqui.")
        }
    }

    private fun showMatches() {
        currentTab = R.id.nav_matches
        val view = layoutInflater.inflate(R.layout.fragment_matches, container as android.view.ViewGroup, false)
        (container as android.view.ViewGroup).removeAllViews()
        (container as android.view.ViewGroup).addView(view)

        val recycler = view.findViewById<RecyclerView>(R.id.recyclerMatches)
        val tvStatus = view.findViewById<TextView>(R.id.tvStatus)
        val btnRetry = view.findViewById<Button>(R.id.btnRetry)

        recycler.layoutManager = LinearLayoutManager(this)
        val adapter = MatchAdapter(emptyList()) { match ->
            selectedMatch = match
            selectedSport = sport
            val intent = Intent(this, DetailActivity::class.java).apply {
                putExtra("EVENT_ID", match.id)
                putExtra("HOME_ID", match.homeId)
                putExtra("AWAY_ID", match.awayId)
                putExtra("SPORT", sport)
            }
            startActivity(intent)
        }
        recycler.adapter = adapter
        btnRetry.setOnClickListener { loadMatches(adapter, tvStatus, btnRetry) }
        loadMatches(adapter, tvStatus, btnRetry)
    }

    private fun loadMatches(adapter: MatchAdapter, tvStatus: TextView, btnRetry: Button) {
        tvStatus.text = "Carregando jogos…"
        tvStatus.visibility = View.VISIBLE
        btnRetry.visibility = View.GONE
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                val raw = if (sport == "basketball") repo.getBasketballEvents(today) else repo.getFootballEvents(today)
                val matches = parseMatches(raw)
                withContext(Dispatchers.Main) {
                    adapter.update(matches)
                    if (matches.isEmpty()) {
                        tvStatus.text = "Nenhum jogo encontrado hoje."
                        tvStatus.visibility = View.VISIBLE
                    } else {
                        tvStatus.visibility = View.GONE
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    tvStatus.text = "Erro: ${e.message}"
                    tvStatus.visibility = View.VISIBLE
                    btnRetry.visibility = View.VISIBLE
                }
            }
        }
    }

    private fun showAnalysis() {
        currentTab = R.id.nav_analysis
        val m = selectedMatch
        val fragment: Fragment = if (m != null && selectedSport == sport) {
            AnalysisFragment.newInstance(m.id, m.homeId, m.awayId, sport)
        } else {
            AnalysisFragment.newInstance(0, 0, 0, sport)
        }
        supportFragmentManager.beginTransaction()
            .replace(R.id.container, fragment)
            .commit()
    }

    private fun showPlaceholder(title: String, body: String) {
        currentTab = R.id.nav_matches
        val view = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
            setBackgroundColor(0xFF0b1018.toInt())
        }
        val tvTitle = TextView(this).apply {
            text = title
            setTextColor(0xFFFF9800.toInt())
            textSize = 20f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        val tvBody = TextView(this).apply {
            text = body
            setTextColor(0xFF9AA7B8.toInt())
            textSize = 14f
            setPadding(0, 16, 0, 0)
        }
        view.addView(tvTitle)
        view.addView(tvBody)
        (container as android.view.ViewGroup).removeAllViews()
        (container as android.view.ViewGroup).addView(view)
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