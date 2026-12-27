package com.lucas.amorimscore

import android.content.Intent
import android.os.Bundle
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        
        repo = SofaStatsRepository()
        recycler = findViewById(R.id.recyclerMatches)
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
        load()
    }

    private fun load() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                val raw = repo.getEvents(today)
                val matches = parseMatches(raw)
                withContext(Dispatchers.Main) {
                    adapter.update(matches)
                }
            } catch (e: Exception) {
                e.printStackTrace()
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
            val hs = (em["homeScore"] as? Map<*, *>)?.get("current") as? Int ?: 0
            val as_ = (em["awayScore"] as? Map<*, *>)?.get("current") as? Int ?: 0
            out.add(Match(id, homeName, awayName, hs, as_, homeId, awayId))
        }
        return out
    }
}