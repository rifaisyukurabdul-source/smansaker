package com.example.ui.portal

object PortalConstants {
  const val PORTAL_HOME_URL = "https://app-smansaker.netlify.app/"
  const val PORTAL_HOST = "app-smansaker.netlify.app"
}

data class PendingCredentials(
  val username: String,
  val password: String,
)

data class PortalUiState(
  val currentUrl: String = PortalConstants.PORTAL_HOME_URL,
  val pageTitle: String = "SMANSAKER",
  val progress: Int = 0,
  val isLoading: Boolean = true,
  val hasCompletedInitialLoad: Boolean = false,
  val canGoBack: Boolean = false,
  val canGoForward: Boolean = false,
  val isOnline: Boolean = true,
  val errorDescription: String? = null,
  val isFullscreenMode: Boolean = false,
  val showAboutDialog: Boolean = false,
  val savedUsername: String = "",
  val savedPassword: String = "",
  val hasSavedCredentials: Boolean = false,
  val autoLoginEnabled: Boolean = true,
  val showCredentialsDialog: Boolean = false,
  val pendingSavePrompt: PendingCredentials? = null,
)
