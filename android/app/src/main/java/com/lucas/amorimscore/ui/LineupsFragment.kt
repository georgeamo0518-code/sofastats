package com.lucas.amorimscore.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.lucas.amorimscore.R
import com.lucas.amorimscore.data.SofaStatsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LineupsFragment : Fragment() {
    private var eventId: Long = 0
    private lateinit var tvHome: TextView
    private lateinit var tvAway: TextView

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val v = inflater.inflate(R.layout.fragment_stats, container, false)
        tvHome = v.findViewById(R.id.tvHomeStats)
        tvAway = v.findViewById(R.id.tvAwayStats)
        return v
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        eventId = arguments?.getLong("EVENT_ID") ?: 0
        load()
    }

    private fun load() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = SofaStatsRepository()
                val data = repo.getLineups(eventId)
                val home = data["home"] as? Map<*, *>
                val away = data["away"] as? Map<*, *>
                val homePlayers = home?.get("players") as? List<*> ?: emptyList<Any>()
                val awayPlayers = away?.get("players") as? List<*> ?: emptyList<Any>()
                val sbHome = StringBuilder()
                val sbAway = StringBuilder()
                for (p in homePlayers) {
                    val pm = p as? Map<*, *> ?: continue
                    val name = (pm["player"] as? Map<*, *>)?.get("name") ?: ""
                    sbHome.append("$name\n")
                }
                for (p in awayPlayers) {
                    val pm = p as? Map<*, *> ?: continue
                    val name = (pm["player"] as? Map<*, *>)?.get("name") ?: ""
                    sbAway.append("$name\n")
                }
                withContext(Dispatchers.Main) {
                    tvHome.text = sbHome.toString()
                    tvAway.text = sbAway.toString()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    companion object {
        fun newInstance(id: Long) = LineupsFragment().apply {
            arguments = Bundle().apply { putLong("EVENT_ID", id) }
        }
    }
}