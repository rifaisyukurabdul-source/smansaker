package com.example.ui.portal

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PreferencesRepository
import com.example.util.NetworkMonitor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PortalViewModel(application: Application) : AndroidViewModel(application) {

  private val preferencesRepository = PreferencesRepository(application.applicationContext)
  private val networkMonitor = NetworkMonitor(application.applicationContext)

  private val _uiState = MutableStateFlow(PortalUiState())
  val uiState: StateFlow<PortalUiState> = _uiState.asStateFlow()

  init {
    viewModelScope.launch {
      networkMonitor.isOnline.collect { online ->
        _uiState.update { state ->
          state.copy(isOnline = online)
        }
      }
    }

    viewModelScope.launch {
      preferencesRepository.isFullscreenMode.collect { fullscreen ->
        _uiState.update { state ->
          state.copy(isFullscreenMode = fullscreen)
        }
      }
    }
  }

  fun onPageStarted(url: String?, canGoBack: Boolean, canGoForward: Boolean) {
    _uiState.update { state ->
      state.copy(
        currentUrl = url ?: state.currentUrl,
        isLoading = true,
        errorDescription = null,
        canGoBack = canGoBack,
        canGoForward = canGoForward,
      )
    }
  }

  fun onPageFinished(url: String?, canGoBack: Boolean, canGoForward: Boolean) {
    _uiState.update { state ->
      state.copy(
        currentUrl = url ?: state.currentUrl,
        isLoading = false,
        progress = 100,
        hasCompletedInitialLoad = true,
        canGoBack = canGoBack,
        canGoForward = canGoForward,
      )
    }
  }

  fun onProgressChanged(newProgress: Int) {
    _uiState.update { state ->
      val finished = newProgress >= 100
      state.copy(
        progress = newProgress.coerceIn(0, 100),
        isLoading = !finished,
        hasCompletedInitialLoad = state.hasCompletedInitialLoad || finished,
      )
    }
  }

  fun onTitleReceived(title: String?) {
    val cleaned = title?.trim().orEmpty()
    if (cleaned.isNotEmpty() && !cleaned.startsWith("http", ignoreCase = true)) {
      _uiState.update { state -> state.copy(pageTitle = cleaned) }
    }
  }

  fun onNavigationHistoryUpdated(canGoBack: Boolean, canGoForward: Boolean) {
    _uiState.update { state ->
      state.copy(canGoBack = canGoBack, canGoForward = canGoForward)
    }
  }

  fun onMainFrameError(description: String?) {
    _uiState.update { state ->
      state.copy(
        isLoading = false,
        hasCompletedInitialLoad = true,
        errorDescription = description?.takeIf { it.isNotBlank() } ?: "NETWORK_ERROR",
      )
    }
  }

  fun clearError() {
    _uiState.update { state -> state.copy(errorDescription = null, isLoading = true) }
  }

  fun toggleFullscreenMode() {
    val target = !_uiState.value.isFullscreenMode
    viewModelScope.launch {
      preferencesRepository.setFullscreenMode(target)
    }
  }

  fun setShowAboutDialog(show: Boolean) {
    _uiState.update { state -> state.copy(showAboutDialog = show) }
  }
}
