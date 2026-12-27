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

class StatsFragment : Fragment() {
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
                val data = repo.getStatistics(eventId)
                val periods = data["statistics"] as? List<*> ?: emptyList<Any>()
                val sbHome = StringBuilder()
                val sbAway = StringBuilder()
                for (period in periods) {
                    val pm = period as? Map<*, *> ?: continue
                    val groups = pm["groups"] as? List<*> ?: continue
                    for (g in groups) {
                        val gm = g as? Map<*, *> ?: continue
                        val items = gm["statisticsItems"] as? List<*> ?: continue
                        for (item in items) {
                            val im = item as? Map<*, *> ?: continue
                            val name = im["name"] as? String ?: continue
                            val home = im["home"] ?: "-"
                            val away = im["away"] ?: "-"
                            sbHome.append("$name: $home\n")
                            sbAway.append("$away\n")
                        }
                    }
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
        fun newInstance(id: Long) = StatsFragment().apply {
            arguments = Bundle().apply { putLong("EVENT_ID", id) }
        }
    }
}