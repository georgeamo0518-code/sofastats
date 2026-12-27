package com.lucas.amorimscore.ui

import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.bumptech.glide.Glide
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import com.lucas.amorimscore.R

class MatchDetailActivity : AppCompatActivity() {

    private var eventId: Long = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_match_detail)

        eventId = intent.getLongExtra("EVENT_ID", 0)
        val homeId = intent.getLongExtra("HOME_ID", 0)
        val awayId = intent.getLongExtra("AWAY_ID", 0)

        setupHeader(homeId, awayId)
        setupTabs()
    }

    private fun setupHeader(homeId: Long, awayId: Long) {
        val imgHome = findViewById<ImageView>(R.id.imgHome)
        val imgAway = findViewById<ImageView>(R.id.imgAway)

        // Carrega escudos direto da API do Sofascore
        val baseUrl = "https://api.sofascore.com/api/v1/team/"
        Glide.with(this).load("$baseUrl$homeId/image").into(imgHome)
        Glide.with(this).load("$baseUrl$awayId/image").into(imgAway)

        findViewById<TextView>(R.id.tvHomeName).text = intent.getStringExtra("HOME_NAME")
        findViewById<TextView>(R.id.tvAwayName).text = intent.getStringExtra("AWAY_NAME")
        findViewById<TextView>(R.id.tvScore).text = intent.getStringExtra("SCORE") ?: "0 - 0"
    }

    private fun setupTabs() {
        val tabLayout = findViewById<TabLayout>(R.id.tabLayout)
        val viewPager = findViewById<ViewPager2>(R.id.viewPager)

        viewPager.adapter = object : FragmentStateAdapter(this) {
            override fun getItemCount(): Int = 3
            override fun createFragment(position: Int) = when (position) {
                0 -> SummaryFragment.newInstance(eventId)
                1 -> StatsFragment.newInstance(eventId)
                else -> LineupsFragment.newInstance(eventId)
            }
        }

        TabLayoutMediator(tabLayout, viewPager) { tab, position ->
            tab.text = when (position) {
                0 -> "RESUMO"
                1 -> "ESTATÍSTICAS"
                else -> "ESCALAÇÃO"
            }
        }.attach()
    }
}