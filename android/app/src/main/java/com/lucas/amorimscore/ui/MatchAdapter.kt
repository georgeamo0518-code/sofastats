package com.lucas.amorimscore.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.lucas.amorimscore.R

// A classe Match agora e definida apenas aqui
data class Match(
    val id: Long,
    val home: String,
    val away: String,
    val homeScore: Int,
    val awayScore: Int,
    val homeId: Long,
    val awayId: Long
)

class MatchAdapter(
    private var matches: List<Match>,
    private val onClick: (Match) -> Unit
) : RecyclerView.Adapter<MatchAdapter.VH>() {

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val tvHome: TextView = view.findViewById(R.id.tvHome)
        val tvAway: TextView = view.findViewById(R.id.tvAway)
        val tvScore: TextView = view.findViewById(R.id.tvScore)
        val ivHome: ImageView = view.findViewById(R.id.ivHomeLogo)
        val ivAway: ImageView = view.findViewById(R.id.ivAwayLogo)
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

        val base = "https://api.sofascore.com/api/v1/team"
        holder.ivHome.load("$base/${m.homeId}/image") {
            crossfade(true)
            placeholder(R.drawable.ic_launcher_foreground)
            error(R.drawable.ic_launcher_foreground)
        }
        holder.ivAway.load("$base/${m.awayId}/image") {
            crossfade(true)
            placeholder(R.drawable.ic_launcher_foreground)
            error(R.drawable.ic_launcher_foreground)
        }

        holder.itemView.setOnClickListener { onClick(m) }
    }

    fun update(newMatches: List<Match>) {
        matches = newMatches
        notifyDataSetChanged()
    }
}