package io.heckel.ntfy.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.heckel.ntfy.data.Camera
import io.heckel.ntfy.repo.CameraRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CameraListViewModel(private val repository: CameraRepository) : ViewModel() {

    // Converts the Flow from Room into a StateFlow the UI can safely collect
    val cameras: StateFlow<List<Camera>> = repository
        .getAllCameras()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun addCamera(name: String, rtspUrl: String) {
        viewModelScope.launch {
            repository.addCamera(name = name, rtspUrl = rtspUrl)
        }
    }

    fun deleteCamera(camera: Camera) {
        viewModelScope.launch {
            repository.deleteCamera(camera)
        }
    }
}