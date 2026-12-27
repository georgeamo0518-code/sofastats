package com.lucas.amorimscore.ui

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter

class DetailPagerAdapter(
    fa: FragmentActivity,
    private val eventId: Long,
    private val homeId: Long,
    private val awayId: Long
) : FragmentStateAdapter(fa) {
    override fun getItemCount(): Int = 4
    override fun createFragment(position: Int): Fragment = when (position) {
        0 -> SummaryFragment.newInstance(eventId)
        1 -> StatsFragment.newInstance(eventId)
        2 -> LineupsFragment.newInstance(eventId)
        else -> H2HFragment.newInstance(homeId, awayId)
    }
}