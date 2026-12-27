package com.lucas.amorimscore.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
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

class DetailPagerAdapter(
    activity: AppCompatActivity,
    private val eventId: Long,
    private val homeId: Long,
    private val awayId: Long
) : FragmentStateAdapter(activity) {

    override fun getItemCount(): Int = 4

    override fun createFragment(position: Int): Fragment = when (position) {
        0 -> SummaryFragment.newInstance(eventId)
        1 -> StatsFragment.newInstance(eventId)
        2 -> LineupsFragment.newInstance(eventId)
        else -> H2HFragment.newInstance(homeId, awayId)
    }
}