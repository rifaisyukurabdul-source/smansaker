package com.example.ui.portal

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import kotlinx.coroutines.launch

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PortalScreen(
  viewModel: PortalViewModel = viewModel(),
  modifier: Modifier = Modifier,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val snackbarHostState = remember { SnackbarHostState() }
  val coroutineScope = rememberCoroutineScope()

  var webViewRef by remember { mutableStateOf<WebView?>(null) }
  var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
  var customVideoView by remember { mutableStateOf<View?>(null) }
  var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

  fun showMessage(message: String) {
    coroutineScope.launch {
      snackbarHostState.currentSnackbarData?.dismiss()
      snackbarHostState.showSnackbar(message)
    }
  }

  val fileChooserLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
      val callback = pendingFileCallback
      pendingFileCallback = null
      if (callback != null) {
        val uris = WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
        if (uris != null) {
          callback.onReceiveValue(uris)
        } else {
          val clipData = result.data?.clipData
          if (result.resultCode == android.app.Activity.RESULT_OK && clipData != null) {
            val picked = Array(clipData.itemCount) { idx -> clipData.getItemAt(idx).uri }
            callback.onReceiveValue(picked)
          } else {
            callback.onReceiveValue(null)
          }
        }
      }
    }

  BackHandler(enabled = customVideoView != null || uiState.canGoBack) {
    when {
      customVideoView != null -> {
        customViewCallback?.onCustomViewHidden()
        customVideoView = null
        customViewCallback = null
      }
      webViewRef?.canGoBack() == true -> {
        webViewRef?.goBack()
      }
    }
  }

  DisposableEffect(lifecycleOwner, webViewRef) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> webViewRef?.onResume()
        Lifecycle.Event.ON_PAUSE -> webViewRef?.onPause()
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      pendingFileCallback?.onReceiveValue(null)
      pendingFileCallback = null
      webViewRef?.apply {
        stopLoading()
        destroy()
      }
      webViewRef = null
    }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    snackbarHost = {
      SnackbarHost(
        hostState = snackbarHostState,
        modifier =
          if (uiState.isFullscreenMode || customVideoView != null) {
            Modifier.windowInsetsPadding(WindowInsets.navigationBars)
          } else {
            Modifier
          },
      )
    },
    bottomBar = {
      if (!uiState.isFullscreenMode && customVideoView == null) {
        PortalBottomBar(
          uiState = uiState,
          onBack = { webViewRef?.goBack() },
          onReload = {
            viewModel.clearError()
            webViewRef?.reload()
          },
          onForward = { webViewRef?.goForward() },
          onHome = {
            viewModel.clearError()
            webViewRef?.loadUrl(PortalConstants.PORTAL_HOME_URL)
          },
          onToggleFullscreen = { viewModel.toggleFullscreenMode() },
          onShare = {
            val shareIntent =
              Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, uiState.pageTitle)
                putExtra(Intent.EXTRA_TEXT, uiState.currentUrl)
              }
            context.startActivity(
              Intent.createChooser(
                shareIntent,
                context.getString(R.string.share_chooser_title),
              )
            )
          },
          onOpenInBrowser = {
            openExternalUri(
              context = context,
              uri = Uri.parse(uiState.currentUrl),
              onError = { showMessage(context.getString(R.string.msg_no_external_app)) },
            )
          },
          onClearCache = {
            webViewRef?.clearCache(true)
            showMessage(context.getString(R.string.msg_cache_cleared))
            webViewRef?.reload()
          },
          onShowAbout = { viewModel.setShowAboutDialog(true) },
        )
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .then(
          if (uiState.isFullscreenMode || customVideoView != null) {
            Modifier.windowInsetsPadding(WindowInsets.navigationBars)
          } else {
            Modifier
          }
        ),
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .then(
            if (customVideoView == null) {
              Modifier.windowInsetsPadding(WindowInsets.statusBars)
            } else {
              Modifier
            }
          ),
      ) {
        Box(modifier = Modifier.weight(1f)) {
          AndroidView(
            modifier = Modifier.fillMaxSize().testTag("portal_webview"),
            factory = { ctx ->
              WebView(ctx).apply {
                layoutParams =
                  ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                  )

                val webView = this
                CookieManager.getInstance().apply {
                  setAcceptCookie(true)
                  setAcceptThirdPartyCookies(webView, true)
                }

                settings.apply {
                  javaScriptEnabled = true
                  domStorageEnabled = true
                  databaseEnabled = true
                  loadWithOverviewMode = true
                  useWideViewPort = true
                  setSupportZoom(true)
                  builtInZoomControls = true
                  displayZoomControls = false
                  cacheMode = WebSettings.LOAD_DEFAULT
                  mediaPlaybackRequiresUserGesture = false
                  javaScriptCanOpenWindowsAutomatically = true
                  mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                  allowFileAccess = false
                  allowContentAccess = true
                }

                webViewClient =
                  object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                      view: WebView?,
                      request: WebResourceRequest?,
                    ): Boolean {
                      val uri = request?.url ?: return false
                      return handleUrlNavigation(
                        context = ctx,
                        uri = uri,
                        onLoadFallbackUrl = { fallback -> view?.loadUrl(fallback) },
                        onExternalError = {
                          showMessage(ctx.getString(R.string.msg_no_external_app))
                        },
                      )
                    }

                    override fun onPageStarted(
                      view: WebView?,
                      url: String?,
                      favicon: Bitmap?,
                    ) {
                      viewModel.onPageStarted(
                        url = url,
                        canGoBack = view?.canGoBack() == true,
                        canGoForward = view?.canGoForward() == true,
                      )
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                      CookieManager.getInstance().flush()
                      viewModel.onPageFinished(
                        url = url,
                        canGoBack = view?.canGoBack() == true,
                        canGoForward = view?.canGoForward() == true,
                      )
                    }

                    override fun onReceivedError(
                      view: WebView?,
                      request: WebResourceRequest?,
                      error: WebResourceError?,
                    ) {
                      if (request?.isForMainFrame == true) {
                        val description = error?.description?.toString()
                        viewModel.onMainFrameError(description)
                      }
                    }

                    override fun doUpdateVisitedHistory(
                      view: WebView?,
                      url: String?,
                      isReload: Boolean,
                    ) {
                      viewModel.onNavigationHistoryUpdated(
                        canGoBack = view?.canGoBack() == true,
                        canGoForward = view?.canGoForward() == true,
                      )
                    }
                  }

                webChromeClient =
                  object : WebChromeClient() {
                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                      viewModel.onProgressChanged(newProgress)
                    }

                    override fun onReceivedTitle(view: WebView?, title: String?) {
                      viewModel.onTitleReceived(title)
                    }

                    override fun onShowFileChooser(
                      webView: WebView?,
                      filePathCallback: ValueCallback<Array<Uri>>?,
                      fileChooserParams: FileChooserParams?,
                    ): Boolean {
                      pendingFileCallback?.onReceiveValue(null)
                      pendingFileCallback = filePathCallback
                      return try {
                        val intent =
                          fileChooserParams?.createIntent()
                            ?: Intent(Intent.ACTION_GET_CONTENT).apply {
                              addCategory(Intent.CATEGORY_OPENABLE)
                              type = "*/*"
                            }
                        fileChooserLauncher.launch(intent)
                        true
                      } catch (_: ActivityNotFoundException) {
                        pendingFileCallback?.onReceiveValue(null)
                        pendingFileCallback = null
                        showMessage(ctx.getString(R.string.msg_no_external_app))
                        false
                      }
                    }

                    override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                      if (customVideoView != null) {
                        callback?.onCustomViewHidden()
                        return
                      }
                      customVideoView = view
                      customViewCallback = callback
                    }

                    override fun onHideCustomView() {
                      customVideoView = null
                      customViewCallback?.onCustomViewHidden()
                      customViewCallback = null
                    }
                  }

                setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                  startFileDownload(
                    context = ctx,
                    url = url,
                    userAgent = userAgent,
                    contentDisposition = contentDisposition,
                    mimeType = mimeType,
                    onStarted = { fileName ->
                      showMessage(ctx.getString(R.string.msg_download_started, fileName))
                    },
                    onError = { showMessage(ctx.getString(R.string.msg_download_failed)) },
                  )
                }

                webViewRef = this
                loadUrl(PortalConstants.PORTAL_HOME_URL)
              }
            },
          )
        }
      }

      if (uiState.errorDescription != null || (!uiState.isOnline && !uiState.hasCompletedInitialLoad)) {
        PortalErrorView(
          isOnline = uiState.isOnline,
          errorDescription = uiState.errorDescription,
          onRetry = {
            viewModel.clearError()
            webViewRef?.reload()
          },
          onGoHome = {
            viewModel.clearError()
            webViewRef?.loadUrl(PortalConstants.PORTAL_HOME_URL)
          },
        )
      }

      PortalProgressOverlay(
        isLoading = uiState.isLoading && uiState.hasCompletedInitialLoad && customVideoView == null,
        progress = uiState.progress,
        modifier = Modifier
          .align(Alignment.TopCenter)
          .windowInsetsPadding(WindowInsets.statusBars),
      )

      if (uiState.isFullscreenMode && customVideoView == null) {
        FullscreenFloatingControls(
          onReload = {
            viewModel.clearError()
            webViewRef?.reload()
          },
          onExitFullscreen = { viewModel.toggleFullscreenMode() },
          modifier = Modifier.align(Alignment.TopEnd),
        )
      }

      InitialSplashOverlay(
        visible = !uiState.hasCompletedInitialLoad && uiState.errorDescription == null && uiState.isOnline,
        progress = uiState.progress,
      )

      customVideoView?.let { videoView ->
        AndroidView(
          factory = { ctx ->
            FrameLayout(ctx).apply {
              (videoView.parent as? ViewGroup)?.removeView(videoView)
              addView(
                videoView,
                FrameLayout.LayoutParams(
                  ViewGroup.LayoutParams.MATCH_PARENT,
                  ViewGroup.LayoutParams.MATCH_PARENT,
                ),
              )
            }
          },
          modifier = Modifier.fillMaxSize(),
        )
      }
    }
  }

  if (uiState.showAboutDialog) {
    AboutPortalDialog(
      onDismiss = { viewModel.setShowAboutDialog(false) },
      onOpenInBrowser = {
        openExternalUri(
          context = context,
          uri = Uri.parse(PortalConstants.PORTAL_HOME_URL),
          onError = { showMessage(context.getString(R.string.msg_no_external_app)) },
        )
      },
    )
  }
}

private val EXTERNAL_APP_HOSTS =
  setOf(
    "wa.me",
    "api.whatsapp.com",
    "play.google.com",
    "maps.google.com",
    "goo.gl",
    "t.me",
  )

private fun handleUrlNavigation(
  context: Context,
  uri: Uri,
  onLoadFallbackUrl: (String) -> Unit,
  onExternalError: () -> Unit,
): Boolean {
  val scheme = uri.scheme?.lowercase().orEmpty()
  if (scheme == "http" || scheme == "https") {
    val host = uri.host?.lowercase().orEmpty()
    if (host in EXTERNAL_APP_HOSTS) {
      openExternalUri(context = context, uri = uri, onError = onExternalError)
      return true
    }
    return false
  }

  if (scheme == "intent") {
    return try {
      val parsed = Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME)
      parsed.addCategory(Intent.CATEGORY_BROWSABLE)
      parsed.component = null
      parsed.selector = null
      try {
        context.startActivity(parsed)
      } catch (_: ActivityNotFoundException) {
        val fallbackUrl = parsed.getStringExtra("browser_fallback_url")
        if (!fallbackUrl.isNullOrBlank()) {
          onLoadFallbackUrl(fallbackUrl)
        } else {
          onExternalError()
        }
      }
      true
    } catch (_: Exception) {
      onExternalError()
      true
    }
  }

  openExternalUri(context = context, uri = uri, onError = onExternalError)
  return true
}

private fun openExternalUri(
  context: Context,
  uri: Uri,
  onError: () -> Unit,
) {
  try {
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
  } catch (_: Exception) {
    onError()
  }
}

private fun startFileDownload(
  context: Context,
  url: String,
  userAgent: String,
  contentDisposition: String,
  mimeType: String,
  onStarted: (String) -> Unit,
  onError: () -> Unit,
) {
  val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
  try {
    val request =
      DownloadManager.Request(Uri.parse(url)).apply {
        setMimeType(mimeType)
        val cookies = CookieManager.getInstance().getCookie(url)
        if (!cookies.isNullOrEmpty()) {
          addRequestHeader("Cookie", cookies)
        }
        addRequestHeader("User-Agent", userAgent)
        setTitle(fileName)
        setNotificationVisibility(
          DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
        )
        setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
      }
    val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    dm.enqueue(request)
    onStarted(fileName)
  } catch (_: Exception) {
    openExternalUri(context = context, uri = Uri.parse(url), onError = onError)
  }
}
