package io.heckel.ntfy.ui

import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter
import io.heckel.ntfy.stream.StreamManager

class StreamPagerAdapter(
    activity: FragmentActivity
) : FragmentStateAdapter(activity) {

    private var pageCount: Int = 0

    override fun getItemCount(): Int = pageCount

    override fun createFragment(position: Int): StreamPageFragment {
        return StreamPageFragment.newInstance(position)
    }

    // Called when a new stream is added and page count may have changed.
    // Returns true if a new page was created.
    fun refresh(): Boolean {
        val newCount = StreamManager.pageCount()
        val pageAdded = newCount > pageCount
        pageCount = newCount
        notifyDataSetChanged()
        return pageAdded
    }

    // Each page must have a stable unique ID so ViewPager2 doesn't
    // recreate existing fragments when new pages are added
    override fun getItemId(position: Int): Long = position.toLong()

    override fun containsItem(itemId: Long): Boolean {
        return itemId < pageCount
    }
}