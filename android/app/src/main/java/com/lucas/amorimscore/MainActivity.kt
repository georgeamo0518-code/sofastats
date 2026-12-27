package com.lucas.amorimscore

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.lucas.amorimscore.data.SofaStatsRepository
import com.lucas.amorimscore.ui.MatchAdapter
import com.lucas.amorimscore.ui.DetailActivity
import com.lucas.amorimscore.ui.Match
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        repo = SofaStatsRepository()
        recycler = findViewById(R.id.recyclerMatches)
        tvStatus = findViewById(R.id.tvStatus)
        btnRetry = findViewById(R.id.btnRetry)
        recycler.layoutManager = LinearLayoutManager(this)

        adapter = MatchAdapter(emptyList()) { match ->
            val intent = Intent(this, DetailActivity::class.java).apply {
                putExtra("EVENT_ID", match.id)
                putExtra("HOME_ID", match.homeId)
                putExtra("AWAY_ID", match.awayId)
            }
            startActivity(intent)
        }
        recycler.adapter = adapter
        btnRetry.setOnClickListener { load() }
        load()
    }

    private fun showStatus(text: String?, retry: Boolean = false) {
        tvStatus.text = text ?: ""
        tvStatus.visibility = if (text.isNullOrEmpty()) View.GONE else View.VISIBLE
        btnRetry.visibility = if (retry) View.VISIBLE else View.GONE
    }

    private fun load() {
        showStatus("Carregando jogos…")
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                val raw = repo.getEvents(today)
                val matches = parseMatches(raw)
                withContext(Dispatchers.Main) {
                    adapter.update(matches)
                    if (matches.isEmpty()) {
                        showStatus("Nenhum jogo hoje nas ligas acompanhadas.", retry = true)
                    } else {
                        showStatus(null)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    showStatus(
                        "Não consegui carregar os jogos (${e.message ?: "erro de rede"}).",
                        retry = true
                    )
                }
            }
        }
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
            val homeId = (homeTeam["id"] as? Number)?.toLong() ?: 0
            val awayId = (awayTeam["id"] as? Number)?.toLong() ?: 0
            val hs = ((em["homeScore"] as? Map<*, *>)?.get("current") as? Number)?.toInt() ?: 0
            val as_ = ((em["awayScore"] as? Map<*, *>)?.get("current") as? Number)?.toInt() ?: 0
            out.add(Match(id, homeName, awayName, hs, as_, homeId, awayId))
        }
        return out
    }
}
