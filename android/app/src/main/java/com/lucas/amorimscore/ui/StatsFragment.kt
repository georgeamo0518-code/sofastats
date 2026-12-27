package com.lucas.amorimscore.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.lucas.amorimscore.R
import com.lucas.amorimscore.data.SofaStatsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class StatsFragment : Fragment() {

    private lateinit var repo: SofaStatsRepository
    private var eventId: Long = 0

    private lateinit var recycler: RecyclerView
    private lateinit var progress: ProgressBar
    private lateinit var errorBox: View
    private lateinit var tvError: TextView
    private lateinit var btnRetry: Button

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_stats, container, false)
        recycler = view.findViewById(R.id.recyclerStats)
        progress = view.findViewById(R.id.progressStats)
        errorBox = view.findViewById(R.id.errorBox)
        tvError = view.findViewById(R.id.tvError)
        btnRetry = view.findViewById(R.id.btnRetry)
        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        eventId = arguments?.getLong("EVENT_ID") ?: 0
        repo = SofaStatsRepository()
        btnRetry.setOnClickListener { load() }
        load()
    }

    private fun load() {
        progress.visibility = View.VISIBLE
        errorBox.visibility = View.GONE
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val raw = repo.getStatistics(eventId)
                val stats = repo.parseStats(raw)
                withContext(Dispatchers.Main) {
                    progress.visibility = View.GONE
                    if (stats.isEmpty()) {
                        showError("Nenhuma estatística disponível para esta partida.")
                    } else {
                        recycler.layoutManager = LinearLayoutManager(requireContext())
                        recycler.adapter = StatsAdapter(stats)
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    progress.visibility = View.GONE
                    showError("Não foi possível carregar as estatísticas.")
                }
            }
        }
    }

    private fun showError(msg: String) {
        tvError.text = msg
        errorBox.visibility = View.VISIBLE
    }

    companion object {
        fun newInstance(eventId: Long) = StatsFragment().apply {
            arguments = Bundle().apply { putLong("EVENT_ID", eventId) }
        }
    }
}