package com.lucas.amorimscore.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.lucas.amorimscore.R

class MatchAdapter(
    private var matches: List<Match>,
    private val onClick: (Match) -> Unit
) : RecyclerView.Adapter<MatchAdapter.VH>() {

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val tvHome: TextView = view.findViewById(R.id.tvHome)
        val tvAway: TextView = view.findViewById(R.id.tvAway)
        val tvScore: TextView = view.findViewById(R.id.tvScore)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_match_row, parent, false)
        return VH(v)
    }

    override fun getItemCount(): Int = matches.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val m = matches[position]
        holder.tvHome.text = m.home
        holder.tvAway.text = m.away
        holder.tvScore.text = "${m.homeScore} - ${m.awayScore}"
        holder.itemView.setOnClickListener { onClick(m) }
    }

    fun update(newMatches: List<Match>) {
        matches = newMatches
        notifyDataSetChanged()
    }
}

data class Match(
    val id: Long,
    val home: String,
    val away: String,
    val homeScore: Int,
    val awayScore: Int,
    val homeId: Long,
    val awayId: Long
)