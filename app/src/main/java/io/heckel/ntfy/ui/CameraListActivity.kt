package io.heckel.ntfy.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import io.heckel.ntfy.R
import io.heckel.ntfy.RtspPlayerActivity
import io.heckel.ntfy.data.Camera
import io.heckel.ntfy.stream.StreamManager
import io.heckel.ntfy.util.cameraRepository
import kotlinx.coroutines.launch

class CameraListActivity : AppCompatActivity() {

    private val viewModel: CameraListViewModel by viewModels {
        CameraListViewModelFactory(cameraRepository)
    }

    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyView: View
    private lateinit var fab: FloatingActionButton
    private lateinit var adapter: CameraAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_camera_list)

        setupToolbar()
        setupRecyclerView()
        setupFab()
        observeCameras()
    }

    private fun setupToolbar() {
        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }
    }

    private fun setupRecyclerView() {
        recyclerView = findViewById(R.id.cameraRecyclerView)
        emptyView    = findViewById(R.id.emptyView)

        adapter = CameraAdapter { camera ->
            openStream(camera)
        }

        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        attachSwipeToDelete()
    }

    private fun setupFab() {
        fab = findViewById(R.id.addCameraFab)
        fab.setOnClickListener { showAddCameraDialog() }
    }

    private fun observeCameras() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.cameras.collect { cameras ->
                    adapter.submitList(cameras)
                    emptyView.visibility    = if (cameras.isEmpty()) View.VISIBLE else View.GONE
                    recyclerView.visibility = if (cameras.isEmpty()) View.GONE else View.VISIBLE
                }
            }
        }
    }

    private fun openStream(camera: Camera) {
        // Camera list = dedicated single-camera view.
        // Always isolated from the notification multi-stream session.
        // Release all active notification streams first so nothing bleeds through.
        StreamManager.releaseAll()

        // Always use the single full-screen player.
        // Never MultiStreamActivity for this use case.
        startActivity(
            Intent(this, RtspPlayerActivity::class.java).apply {
                putExtra("RTSP_URL",    camera.rtspUrl)
                putExtra("CAMERA_NAME", camera.name)
            }
        )
    }

    private fun showAddCameraDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_camera, null)

        val nameLayout = dialogView.findViewById<TextInputLayout>(R.id.cameraNameLayout)
        val urlLayout  = dialogView.findViewById<TextInputLayout>(R.id.cameraUrlLayout)
        val nameInput  = dialogView.findViewById<TextInputEditText>(R.id.cameraNameInput)
        val urlInput   = dialogView.findViewById<TextInputEditText>(R.id.cameraUrlInput)
        val errorText  = dialogView.findViewById<TextView>(R.id.dialogErrorText)

        val dialog = MaterialAlertDialogBuilder(this)
            .setView(dialogView)
            .create()

        dialogView.findViewById<View>(R.id.dialogCancelButton).setOnClickListener {
            dialog.dismiss()
        }

        dialogView.findViewById<View>(R.id.dialogSaveButton).setOnClickListener {
            val name = nameInput.text.toString().trim()
            val url  = urlInput.text.toString().trim()

            nameLayout.error = null
            urlLayout.error  = null
            errorText.visibility = View.GONE

            // Validate
            var hasError = false
            if (name.isEmpty()) {
                nameLayout.error = "Name is required"
                hasError = true
            }
            if (url.isEmpty()) {
                urlLayout.error = "RTSP URL is required"
                hasError = true
            } else if (!url.startsWith("rtsp://") && !url.startsWith("rtsps://")) {
                urlLayout.error = "URL must start with rtsp:// or rtsps://"
                hasError = true
            }
            if (hasError) return@setOnClickListener

            viewModel.addCamera(name = name, rtspUrl = url)
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun attachSwipeToDelete() {
        val swipeCallback = object : ItemTouchHelper.SimpleCallback(
            0,
            ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT
        ) {
            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ) = false  // no drag-to-reorder

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.adapterPosition
                val camera   = adapter.getCameraAt(position)

                viewModel.deleteCamera(camera)

                // Undo snackbar
                Snackbar.make(recyclerView, "${camera.name} removed", Snackbar.LENGTH_LONG)
                    .setAction("Undo") {
                        // Re-insert the same camera object (keeps same ID)
                        lifecycleScope.launch {
                            cameraRepository.addCameraObject(camera)
                        }
                    }
                    .show()
            }
        }
        ItemTouchHelper(swipeCallback).attachToRecyclerView(recyclerView)
    }
}