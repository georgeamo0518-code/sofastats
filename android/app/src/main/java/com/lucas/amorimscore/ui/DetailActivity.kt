package com.lucas.amorimscore.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import com.lucas.amorimscore.R

class DetailActivity : AppCompatActivity() {

    private var eventId: Long = 0
    private var homeId: Long = 0
    private var awayId: Long = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail)

        eventId = intent.getLongExtra("EVENT_ID", 0)
        homeId = intent.getLongExtra("HOME_ID", 0)
        awayId = intent.getLongExtra("AWAY_ID", 0)

        val pager = findViewById<ViewPager2>(R.id.viewPager)
        val tabs = findViewById<TabLayout>(R.id.tabLayout)

        pager.adapter = DetailPagerAdapter(this, eventId, homeId, awayId)

        TabLayoutMediator(tabs, pager) { tab, position ->
            tab.text = when (position) {
                0 -> "Resumo"
                1 -> "Estatísticas"
                2 -> "Escalações"
                else -> "H2H"
            }
        }.attach()
    }
}

