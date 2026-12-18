package com.example.ui.portal

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PreferencesRepository
import com.example.data.SavedCredentials
import com.example.data.SecureCredentialManager
import com.example.util.NetworkMonitor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PortalViewModel(application: Application) : AndroidViewModel(application) {

  private val preferencesRepository = PreferencesRepository(application.applicationContext)
  private val networkMonitor = NetworkMonitor(application.applicationContext)
  private val credentialManager = SecureCredentialManager(application.applicationContext)

  private val _uiState = MutableStateFlow(PortalUiState())
  val uiState: StateFlow<PortalUiState> = _uiState.asStateFlow()

  private val _autoReloadEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
  val autoReloadEvents: SharedFlow<Unit> = _autoReloadEvents.asSharedFlow()

  private val _autoLoginFailedEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
  val autoLoginFailedEvents: SharedFlow<Unit> = _autoLoginFailedEvents.asSharedFlow()

  private var autoLoginAttemptsOnForm = 0
  private var lastAutoLoginAttemptMs = 0L

  init {
    viewModelScope.launch {
      val saved = withContext(Dispatchers.IO) { credentialManager.getCredentials() }
      if (saved != null) {
        _uiState.update { state ->
          state.copy(
            savedUsername = saved.username,
            savedPassword = saved.password,
            hasSavedCredentials = true,
            autoLoginEnabled = saved.autoLoginEnabled,
          )
        }
      }
    }

    viewModelScope.launch {
      var wasOnline = true
      networkMonitor.isOnline.collect { online ->
        val shouldReload = !wasOnline && online && _uiState.value.errorDescription != null
        wasOnline = online
        _uiState.update { state ->
          if (state.isOnline == online) state else state.copy(isOnline = online)
        }
        if (shouldReload) {
          clearError()
          _autoReloadEvents.tryEmit(Unit)
        }
      }
    }

    viewModelScope.launch {
      preferencesRepository.isFullscreenMode.collect { fullscreen ->
        _uiState.update { state ->
          if (state.isFullscreenMode == fullscreen) state
          else state.copy(isFullscreenMode = fullscreen)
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

  fun onPageCommitVisible() {
    _uiState.update { state ->
      if (state.hasCompletedInitialLoad) state
      else state.copy(hasCompletedInitialLoad = true)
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
    val clamped = newProgress.coerceIn(0, 100)
    val finished = clamped >= 100
    val visuallyReady = clamped >= 85
    _uiState.update { state ->
      val nextInitialDone = state.hasCompletedInitialLoad || visuallyReady
      if (
        state.progress == clamped &&
          state.isLoading == !finished &&
          state.hasCompletedInitialLoad == nextInitialDone
      ) {
        state
      } else {
        state.copy(
          progress = clamped,
          isLoading = !finished,
          hasCompletedInitialLoad = nextInitialDone,
        )
      }
    }
  }

  fun onTitleReceived(title: String?) {
    val cleaned = title?.trim().orEmpty()
    if (cleaned.isNotEmpty() && !cleaned.startsWith("http", ignoreCase = true)) {
      _uiState.update { state ->
        if (state.pageTitle == cleaned) state else state.copy(pageTitle = cleaned)
      }
    }
  }

  fun onNavigationHistoryUpdated(canGoBack: Boolean, canGoForward: Boolean) {
    _uiState.update { state ->
      if (state.canGoBack == canGoBack && state.canGoForward == canGoForward) {
        state
      } else {
        state.copy(canGoBack = canGoBack, canGoForward = canGoForward)
      }
    }
  }

  fun onMainFrameError(description: String?) {
    val resolved = description?.takeIf { it.isNotBlank() } ?: "NETWORK_ERROR"
    _uiState.update { state ->
      state.copy(
        isLoading = false,
        hasCompletedInitialLoad = true,
        errorDescription = resolved,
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
    _uiState.update { state ->
      if (state.showAboutDialog == show) state else state.copy(showAboutDialog = show)
    }
  }

  fun setShowCredentialsDialog(show: Boolean) {
    _uiState.update { state ->
      if (state.showCredentialsDialog == show) state else state.copy(showCredentialsDialog = show)
    }
  }

  fun saveCredentials(
    username: String,
    password: String,
    autoLoginEnabled: Boolean,
  ) {
    val trimmedUser = username.trim()
    if (trimmedUser.isBlank() || password.isEmpty()) return

    autoLoginAttemptsOnForm = 0
    lastAutoLoginAttemptMs = 0L

    _uiState.update { state ->
      state.copy(
        savedUsername = trimmedUser,
        savedPassword = password,
        hasSavedCredentials = true,
        autoLoginEnabled = autoLoginEnabled,
        showCredentialsDialog = false,
        pendingSavePrompt = null,
      )
    }

    viewModelScope.launch(Dispatchers.IO) {
      credentialManager.saveCredentials(trimmedUser, password, autoLoginEnabled)
    }
  }

  fun clearSavedCredentials() {
    autoLoginAttemptsOnForm = 0
    lastAutoLoginAttemptMs = 0L

    _uiState.update { state ->
      state.copy(
        savedUsername = "",
        savedPassword = "",
        hasSavedCredentials = false,
        autoLoginEnabled = true,
        showCredentialsDialog = false,
        pendingSavePrompt = null,
      )
    }

    viewModelScope.launch(Dispatchers.IO) {
      credentialManager.clearCredentials()
    }
  }

  fun onCredentialsSubmittedFromWeb(username: String, password: String) {
    val trimmedUser = username.trim()
    if (trimmedUser.isBlank() || password.isEmpty()) return

    val state = _uiState.value
    if (
      state.hasSavedCredentials &&
        state.savedUsername == trimmedUser &&
        state.savedPassword == password
    ) {
      return
    }

    _uiState.update { current ->
      current.copy(pendingSavePrompt = PendingCredentials(trimmedUser, password))
    }
  }

  fun dismissSavePrompt() {
    _uiState.update { state -> state.copy(pendingSavePrompt = null) }
  }

  fun confirmSavePrompt() {
    val pending = _uiState.value.pendingSavePrompt ?: return
    saveCredentials(
      username = pending.username,
      password = pending.password,
      autoLoginEnabled = true,
    )
  }

  fun consumeAutoLoginCredentialsIfEligible(): SavedCredentials? {
    val state = _uiState.value
    if (!state.hasSavedCredentials || !state.autoLoginEnabled) return null
    val now = System.currentTimeMillis()
    if (autoLoginAttemptsOnForm >= 2) return null
    if (now - lastAutoLoginAttemptMs < 5000L) return null
    return SavedCredentials(
      username = state.savedUsername,
      password = state.savedPassword,
      autoLoginEnabled = state.autoLoginEnabled,
    )
  }

  fun onAutoLoginSubmitted() {
    lastAutoLoginAttemptMs = System.currentTimeMillis()
    autoLoginAttemptsOnForm++
    if (autoLoginAttemptsOnForm >= 2) {
      _autoLoginFailedEvents.tryEmit(Unit)
    }
  }

  fun onLoginFormAbsent() {
    autoLoginAttemptsOnForm = 0
  }
}
