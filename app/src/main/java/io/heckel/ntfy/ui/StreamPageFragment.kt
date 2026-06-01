package io.heckel.ntfy.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.fragment.app.Fragment
import io.heckel.ntfy.R
import io.heckel.ntfy.stream.StreamManager

class StreamPageFragment : Fragment() {

    companion object {
        private const val ARG_PAGE_INDEX = "page_index"

        fun newInstance(pageIndex: Int): StreamPageFragment {
            return StreamPageFragment().apply {
                arguments = Bundle().apply {
                    putInt(ARG_PAGE_INDEX, pageIndex)
                }
            }
        }
    }

    private var pageIndex = 0
    private val cellViews = arrayOfNulls<StreamCellView>(4)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pageIndex = arguments?.getInt(ARG_PAGE_INDEX) ?: 0
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_stream_page, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val cellIds = intArrayOf(R.id.cell0, R.id.cell1, R.id.cell2, R.id.cell3)

        for (i in 0..3) {
            val cellRoot = view.findViewById<FrameLayout>(cellIds[i])
            cellViews[i] = StreamCellView(
                context        = requireContext(),
                cellRoot       = cellRoot,
                onStreamRemoved = { cameraId ->
                    // Tell the activity to refresh all pages
                    (activity as? MultiStreamActivity)?.onStreamRemoved(cameraId)
                }
            )
        }

        bindStreams()
    }

    // Called by MultiStreamActivity whenever StreamManager state changes
    fun bindStreams() {
        val pages = StreamManager.getPages()
        val cameraIdsOnThisPage = if (pageIndex < pages.size) pages[pageIndex] else emptyList()

        for (i in 0..3) {
            cellViews[i]?.bind(cameraIdsOnThisPage.getOrNull(i))
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        cellViews.forEach { it?.release() }
    }
}