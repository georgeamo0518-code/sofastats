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

class H2HFragment : Fragment() {
    private var homeId: Long = 0
    private var awayId: Long = 0
    private lateinit var tvH2H: TextView

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val v = inflater.inflate(R.layout.fragment_stats, container, false)
        tvH2H = v.findViewById(R.id.tvHomeStats)
        v.findViewById<View>(R.id.tvAwayStats).visibility = View.GONE
        return v
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        homeId = arguments?.getLong("HOME_ID") ?: 0
        awayId = arguments?.getLong("AWAY_ID") ?: 0
        load()
    }

    private fun load() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = SofaStatsRepository()
                val data = repo.getH2H(homeId, awayId)
                val events = data["events"] as? List<*> ?: emptyList<Any>()
                val sb = StringBuilder()
                for (e in events) {
                    val em = e as? Map<*, *> ?: continue
                    val home = (em["homeTeam"] as? Map<*, *>)?.get("name") ?: ""
                    val away = (em["awayTeam"] as? Map<*, *>)?.get("name") ?: ""
                    val hs = (em["homeScore"] as? Map<*, *>)?.get("current") ?: ""
                    val as_ = (em["awayScore"] as? Map<*, *>)?.get("current") ?: ""
                    sb.append("$home $hs - $as_ $away\n")
                }
                withContext(Dispatchers.Main) { tvH2H.text = sb.toString() }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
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