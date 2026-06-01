package io.heckel.ntfy.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import io.heckel.ntfy.R
import io.heckel.ntfy.data.Camera

class CameraAdapter(
    private val onClick: (Camera) -> Unit
) : ListAdapter<Camera, CameraAdapter.CameraViewHolder>(CameraDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CameraViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_camera, parent, false)
        return CameraViewHolder(view, onClick)
    }

    override fun onBindViewHolder(holder: CameraViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    // Exposes current list for swipe-to-delete to get the item at a position
    fun getCameraAt(position: Int): Camera = getItem(position)

    class CameraViewHolder(
        itemView: View,
        private val onClick: (Camera) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {

        private val nameText: TextView = itemView.findViewById(R.id.cameraName)
        private val urlText: TextView  = itemView.findViewById(R.id.cameraUrl)

        fun bind(camera: Camera) {
            nameText.text = camera.name
            urlText.text  = camera.rtspUrl
            itemView.setOnClickListener { onClick(camera) }
        }
    }

    // DiffUtil tells RecyclerView exactly what changed — avoids full redraws
    class CameraDiffCallback : DiffUtil.ItemCallback<Camera>() {
        override fun areItemsTheSame(old: Camera, new: Camera) = old.id == new.id
        override fun areContentsTheSame(old: Camera, new: Camera) = old == new
    }
}