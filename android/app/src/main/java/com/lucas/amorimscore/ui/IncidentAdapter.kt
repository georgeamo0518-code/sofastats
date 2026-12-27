package com.lucas.amorimscore.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.lucas.amorimscore.R

class IncidentAdapter(
    private val incidents: List<Incident>
) : RecyclerView.Adapter<IncidentAdapter.VH>() {

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val tvMinute: TextView = view.findViewById(R.id.tvIncidentMinute)
        val tvDesc: TextView = view.findViewById(R.id.tvIncidentDesc)
        val tvTeam: TextView = view.findViewById(R.id.tvIncidentTeam)
        val imgIcon: ImageView = view.findViewById(R.id.imgIncidentIcon)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_incident_row, parent, false)
        return VH(v)
    }

    override fun getItemCount(): Int = incidents.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val inc = incidents[position]
        holder.tvMinute.text = "${inc.minute}'"
        holder.tvTeam.text = inc.team
        holder.tvDesc.text = inc.player
        holder.imgIcon.setImageResource(iconFor(inc.type))
    }

    /**
     * Ícone por tipo de lance. Fallback para ícone genérico se o tipo for desconhecido.
     */
    private fun iconFor(type: String): Int = when (type) {
        "goal" -> R.drawable.ic_goal
        "yellowcard" -> R.drawable.ic_yellow_card
        "redcard" -> R.drawable.ic_red_card
        "substitution" -> R.drawable.ic_substitution
        else -> R.drawable.ic_goal
    }
}