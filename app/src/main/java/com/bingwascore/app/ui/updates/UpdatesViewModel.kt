package com.bingwascore.app.ui.updates

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bingwascore.app.updates.UpdateState
import com.bingwascore.app.updates.UpdatesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.File
import javax.inject.Inject

@HiltViewModel
class UpdatesViewModel @Inject constructor(
    private val repository: UpdatesRepository
) : ViewModel() {

    val updateState: StateFlow<UpdateState> = repository.state
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UpdateState.Idle)

    private var downloadedApk: File? = null

    fun checkForUpdates() {
        viewModelScope.launch {
            repository.checkForUpdates()
        }
    }

    fun downloadUpdate() {
        val state = updateState.value
        if (state is UpdateState.Available) {
            viewModelScope.launch {
                val result = repository.downloadApk(state.apkUrl)
                result.onSuccess { apkFile ->
                    downloadedApk = apkFile
                }.onFailure { t ->
                    Timber.e(t, "Download failed")
                }
            }
        }
    }

    fun installUpdate(context: Context) {
        val apkFile = downloadedApk ?: run {
            Timber.w("No downloaded APK found")
            return
        }
        val success = repository.installApk(apkFile)
        if (!success) {
            // Launch Settings for REQUEST_INSTALL_PACKAGES permission
            try {
                val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (t: Throwable) {
                Timber.e(t, "Could not open install settings")
            }
        }
    }

    fun reset() {
        repository.reset()
    }
}
