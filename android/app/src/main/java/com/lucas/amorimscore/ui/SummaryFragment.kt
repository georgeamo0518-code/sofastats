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

class SummaryFragment : Fragment() {
    private var eventId: Long = 0
    private lateinit var tvSummary: TextView

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val v = inflater.inflate(R.layout.fragment_stats, container, false)
        tvSummary = v.findViewById(R.id.tvHomeStats)
        v.findViewById<View>(R.id.tvAwayStats).visibility = View.GONE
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
                val data = repo.getIncidents(eventId)
                val incidents = data["incidents"] as? List<*> ?: emptyList<Any>()
                val sb = StringBuilder()
                for (it in incidents) {
                    val m = it as? Map<*, *> ?: continue
                    val type = m["incidentType"] as? String ?: ""
                    val time = m["time"] ?: ""
                    val player = (m["player"] as? Map<*, *>)?.get("name") ?: ""
                    sb.append("[$time'] $type: $player\n")
                }
                withContext(Dispatchers.Main) { tvSummary.text = sb.toString() }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    companion object {
        fun newInstance(id: Long) = SummaryFragment().apply {
            arguments = Bundle().apply { putLong("EVENT_ID", id) }
        }
    }
}