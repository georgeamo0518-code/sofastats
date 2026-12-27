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

class H2HFragment : Fragment() {

    private lateinit var repo: SofaStatsRepository
    private var homeId: Long = 0
    private var awayId: Long = 0

    private lateinit var progress: ProgressBar
    private lateinit var tvHomeWins: TextView
    private lateinit var tvDraws: TextView
    private lateinit var tvAwayWins: TextView
    private lateinit var tvError: TextView

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_h2h, container, false)
        progress = view.findViewById(R.id.progressH2H)
        tvHomeWins = view.findViewById(R.id.tvHomeWins)
        tvDraws = view.findViewById(R.id.tvDraws)
        tvAwayWins = view.findViewById(R.id.tvAwayWins)
        tvError = view.findViewById(R.id.tvH2HError)
        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        homeId = arguments?.getLong("HOME_ID") ?: 0
        awayId = arguments?.getLong("AWAY_ID") ?: 0
        repo = SofaStatsRepository()
        load()
    }

    private fun load() {
        progress.visibility = View.VISIBLE
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val raw = repo.getH2H(homeId, awayId)
                val (hw, d, aw) = parseH2H(raw)
                withContext(Dispatchers.Main) {
                    progress.visibility = View.GONE
                    tvHomeWins.text = hw.toString()
                    tvDraws.text = d.toString()
                    tvAwayWins.text = aw.toString()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    progress.visibility = View.GONE
                    tvError.visibility = View.VISIBLE
                    tvError.text = "Não foi possível carregar o confronto direto."
                }
            }
        }
    }

    private fun parseH2H(raw: Map<String, Any>): Triple<Int, Int, Int> {
        var hw = 0; var d = 0; var aw = 0
        val teamDuel = raw["teamDuel"] as? Map<*, *> ?: return Triple(0, 0, 0)
        val events = teamDuel["events"] as? List<*> ?: return Triple(0, 0, 0)
        for (e in events) {
            val em = e as? Map<*, *> ?: continue
            val winner = (em["winner"] as? Number)?.toInt()
            when (winner) {
                1 -> hw++
                2 -> aw++
                else -> d++
            }
        }
        return Triple(hw, d, aw)
    }

    companion object {
        fun newInstance(homeId: Long, awayId: Long) = H2HFragment().apply {
            arguments = Bundle().apply {
                putLong("HOME_ID", homeId)
                putLong("AWAY_ID", awayId)
            }
        }
    }
}