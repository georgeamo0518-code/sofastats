package com.lucas.amorimscore.ui

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.lucas.amorimscore.R

class LineupsAdapter(
    private val players: List<PlayerRating>
) : RecyclerView.Adapter<LineupsAdapter.VH>() {

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val tvName: TextView = view.findViewById(R.id.tvPlayerName)
        val tvTeam: TextView = view.findViewById(R.id.tvPlayerTeam)
        val tvRating: TextView = view.findViewById(R.id.tvPlayerRating)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_player_row, parent, false)
        return VH(v)
    }

    override fun getItemCount(): Int = players.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val p = players[position]
        holder.tvName.text = p.name
        holder.tvTeam.text = p.team
        holder.tvRating.text = String.format("%.1f", p.rating)
        holder.tvRating.setTextColor(ratingColor(p.rating))
    }

    /**
     * Cor da nota seguindo o padrão Sofascore:
     * >= 7.5 verde, >= 6.5 laranja, < 6.5 vermelho.
     */
    private fun ratingColor(r: Double): Int = when {
        r >= 7.5 -> Color.parseColor("#4CAF50")
        r >= 6.5 -> Color.parseColor("#FF8C00")
        else -> Color.parseColor("#F44336")
    }
}