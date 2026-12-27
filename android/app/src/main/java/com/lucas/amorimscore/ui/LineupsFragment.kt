package com.lucas.amorimscore.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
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

class LineupsFragment : Fragment() {

    private lateinit var repo: SofaStatsRepository
    private var eventId: Long = 0

    private lateinit var recycler: RecyclerView
    private lateinit var progress: ProgressBar
    private lateinit var tvError: TextView

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_lineups, container, false)
        recycler = view.findViewById(R.id.recyclerLineups)
        progress = view.findViewById(R.id.progressLineups)
        tvError = view.findViewById(R.id.tvLineupsError)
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
                val raw = repo.getLineups(eventId)
                val players = parsePlayers(raw)
                withContext(Dispatchers.Main) {
                    progress.visibility = View.GONE
                    if (players.isEmpty()) {
                        tvError.visibility = View.VISIBLE
                        tvError.text = "Escalações não disponíveis para esta partida."
                    } else {
                        recycler.layoutManager = LinearLayoutManager(requireContext())
                        recycler.adapter = LineupsAdapter(players)
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    progress.visibility = View.GONE
                    tvError.visibility = View.VISIBLE
                    tvError.text = "Não foi possível carregar as escalações."
                }
            }
        }
    }

    /**
     * Extrai jogadores titulares de ambos os times.
     * Só inclui jogador se tiver nome e nota (rating) — regra de não inventar dado.
     */
    private fun parsePlayers(raw: Map<String, Any>): List<PlayerRating> {
        val out = mutableListOf<PlayerRating>()
        val lineups = raw["lineups"] as? List<*> ?: return out
        for (team in lineups) {
            val tm = team as? Map<*, *> ?: continue
            val teamName = (tm["team"] as? Map<*, *>)?.get("name") as? String ?: ""
            val starters = tm["players"] as? List<*> ?: continue
            for (p in starters) {
                val pm = p as? Map<*, *> ?: continue
                val name = pm["name"] as? String ?: continue
                val rating = pm["statistics"]?.let { s ->
                    (s as? Map<*, *>)?.get("rating")?.toString()
                }
                if (rating.isNullOrBlank()) continue // sem nota, não mostra
                out.add(PlayerRating(name, teamName, rating.toDoubleOrNull() ?: 0.0))
            }
        }
        return out
    }

    companion object {
        fun newInstance(eventId: Long) = LineupsFragment().apply {
            arguments = Bundle().apply { putLong("EVENT_ID", eventId) }
        }
    }
}

data class PlayerRating(val name: String, val team: String, val rating: Double)