package com.lucas.amorimscore.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import com.lucas.amorimscore.R

class DetailActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail)

        val eventId = intent.getLongExtra("EVENT_ID", 0)
        val homeId = intent.getLongExtra("HOME_ID", 0)
        val awayId = intent.getLongExtra("AWAY_ID", 0)

        val tabs = findViewById<TabLayout>(R.id.tabLayout)
        val pager = findViewById<ViewPager2>(R.id.viewPager)
        pager.adapter = DetailPagerAdapter(this, eventId, homeId, awayId)

        TabLayoutMediator(tabs, pager) { tab, pos ->
            tab.text = when (pos) {
                0 -> "Resumo"
                1 -> "Estatísticas"
                2 -> "Escalações"
                else -> "H2H"
            }
        }.attach()
    }
}