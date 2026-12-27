package com.lucas.amorimscore.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.lucas.amorimscore.R
import com.lucas.amorimscore.data.SofaStatsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class StatsFragment : Fragment() {

    private lateinit var repo: SofaStatsRepository
    private var eventId: Long = 0

    private lateinit var progress: ProgressBar
    private lateinit var tvError: TextView
    private lateinit var tvHomeStats: TextView
    private lateinit var tvAwayStats: TextView

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_stats, container, false)
        progress = view.findViewById(R.id.progressStats)
        tvError = view.findViewById(R.id.tvStatsError)
        tvHomeStats = view.findViewById(R.id.tvHomeStats)
        tvAwayStats = view.findViewById(R.id.tvAwayStats)
        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        eventId = arguments?.getLong("EVENT_ID") ?: 0
        repo = SofaStatsRepository()
        load()
    }

    private fun load() {
        progress.visibility = View.VISIBLE
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val raw = repo.getStatistics(eventId)
                val (home, away) = parseStats(raw)
                withContext(Dispatchers.Main) {
                    progress.visibility = View.GONE
                    tvHomeStats.text = home
                    tvAwayStats.text = away
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    progress.visibility = View.GONE
                    tvError.visibility = View.VISIBLE
                    tvError.text = "Não foi possível carregar as estatísticas."
                }
            }
        }
    }

    private fun parseStats(raw: Map<String, Any>): Pair<String, String> {
        val sbHome = StringBuilder()
        val sbAway = StringBuilder()
        val stats = raw["statistics"] as? List<*> ?: return Pair("", "")
        for (s in stats) {
            val sm = s as? Map<*, *> ?: continue
            val name = sm["name"] as? String ?: continue
            val homeVal = sm["home"] as? String ?: ""
            val awayVal = sm["away"] as? String ?: ""
            sbHome.append("$name: $homeVal\n")
            sbAway.append("$name: $awayVal\n")
        }
        return Pair(sbHome.toString(), sbAway.toString())
    }

    companion object {
        fun newInstance(eventId: Long) = StatsFragment().apply {
            arguments = Bundle().apply { putLong("EVENT_ID", eventId) }
        }
    }
}