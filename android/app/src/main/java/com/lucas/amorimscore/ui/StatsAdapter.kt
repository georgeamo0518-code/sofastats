package com.lucas.amorimscore.ui

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.lucas.amorimscore.R
import com.lucas.amorimscore.data.StatPair

/**
 * Renderiza cada estatística com valor dos dois lados e barra comparativa proporcional.
 * Cor do melhor desempenho: laranja (casa) / azul (visitante).
 */
class StatsAdapter(
    private val items: List<StatPair>
) : RecyclerView.Adapter<StatsAdapter.VH>() {

    private val colorHome = Color.parseColor("#FF8C00")
    private val colorAway = Color.parseColor("#1E90FF")
    private val colorNeutral = Color.parseColor("#808080")

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val tvHome: TextView = view.findViewById(R.id.tvHomeValue)
        val tvAway: TextView = view.findViewById(R.id.tvAwayValue)
        val tvName: TextView = view.findViewById(R.id.tvStatName)
        val barHome: View = view.findViewById(R.id.viewHomeBar)
        val barAway: View = view.findViewById(R.id.viewAwayBar)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_stat_row, parent, false)
        return VH(v)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val stat = items[position]
        holder.tvName.text = stat.name
        holder.tvHome.text = stat.home
        holder.tvAway.text = stat.away

        val h = stat.home.replace("%", "").toDoubleOrNull() ?: 0.0
        val a = stat.away.replace("%", "").toDoubleOrNull() ?: 0.0
        val total = h + a

        val homeWeight = if (total > 0) ((h / total) * 100).toInt() else 50
        val awayWeight = 100 - homeWeight

        // Aplica os pesos nas barras
        (holder.barHome.layoutParams as LinearLayout.LayoutParams).weight = homeWeight.toFloat()
        (holder.barAway.layoutParams as LinearLayout.LayoutParams).weight = awayWeight.toFloat()
        holder.barHome.requestLayout()

        // Destaque do melhor desempenho
        holder.tvHome.setTextColor(if (h > a) colorHome else colorNeutral)
        holder.tvAway.setTextColor(if (a > h) colorAway else colorNeutral)
    }
}