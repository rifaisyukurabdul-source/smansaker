package com.example.ui.portal

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R

@Composable
fun PortalProgressOverlay(
  isLoading: Boolean,
  progress: Int,
  modifier: Modifier = Modifier,
) {
  if (!isLoading) return
  if (progress in 1..99) {
    LinearProgressIndicator(
      progress = { progress / 100f },
      modifier = modifier.fillMaxWidth().height(3.dp).testTag("page_progress_bar"),
      color = MaterialTheme.colorScheme.secondary,
      trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
    )
  } else {
    LinearProgressIndicator(
      modifier = modifier.fillMaxWidth().height(3.dp).testTag("page_progress_bar"),
      color = MaterialTheme.colorScheme.secondary,
      trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
    )
  }
}

@Composable
fun OfflineBanner(
  visible: Boolean,
  modifier: Modifier = Modifier,
) {
  AnimatedVisibility(
    visible = visible,
    enter = fadeIn(),
    exit = fadeOut(),
    modifier = modifier,
  ) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = MaterialTheme.colorScheme.errorContainer,
      shadowElevation = 4.dp,
      modifier = Modifier.padding(top = 8.dp),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          painter = painterResource(id = R.drawable.ic_wifi_off),
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onErrorContainer,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = stringResource(R.string.offline_banner),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onErrorContainer,
        )
      }
    }
  }
}

@Composable
fun PortalBottomBar(
  uiState: PortalUiState,
  onBack: () -> Unit,
  onReload: () -> Unit,
  onForward: () -> Unit,
  onHome: () -> Unit,
  onToggleFullscreen: () -> Unit,
  onOpenCredentials: () -> Unit,
  onShare: () -> Unit,
  onOpenInBrowser: () -> Unit,
  onClearCache: () -> Unit,
  onShowAbout: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var menuExpanded by remember { mutableStateOf(false) }

  Surface(
    modifier = modifier.fillMaxWidth(),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 3.dp,
    shadowElevation = 6.dp,
  ) {
    Column(modifier = Modifier.navigationBarsPadding()) {
      HorizontalDivider(
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
      )
      Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
      ) {
        Row(
          modifier = Modifier
            .widthIn(max = 600.dp)
            .fillMaxWidth()
            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          TextButton(
            onClick = onBack,
            enabled = uiState.canGoBack,
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = stringResource(R.string.action_back),
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.action_back),
              style = MaterialTheme.typography.labelLarge,
            )
          }

          TextButton(
            onClick = onReload,
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("reload_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = stringResource(R.string.action_reload),
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.action_reload),
              style = MaterialTheme.typography.labelLarge,
            )
          }

          Box {
            IconButton(
              onClick = { menuExpanded = true },
              modifier = Modifier.testTag("more_options_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = stringResource(R.string.action_more_options),
                modifier = Modifier.size(22.dp),
              )
            }

            DropdownMenu(
              expanded = menuExpanded,
              onDismissRequest = { menuExpanded = false },
              modifier = Modifier.testTag("portal_options_menu"),
            ) {
              DropdownMenuItem(
                text = { Text(stringResource(R.string.action_forward)) },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                  )
                },
                enabled = uiState.canGoForward,
                onClick = {
                  menuExpanded = false
                  onForward()
                },
              )
              DropdownMenuItem(
                text = { Text(stringResource(R.string.action_home)) },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Rounded.Home,
                    contentDescription = null,
                  )
                },
                onClick = {
                  menuExpanded = false
                  onHome()
                },
                modifier = Modifier.testTag("menu_home_item"),
              )
              DropdownMenuItem(
                text = {
                  Text(
                    if (uiState.isFullscreenMode) {
                      stringResource(R.string.action_exit_fullscreen)
                    } else {
                      stringResource(R.string.action_fullscreen)
                    }
                  )
                },
                leadingIcon = {
                  Icon(
                    painter = painterResource(
                      id =
                        if (uiState.isFullscreenMode) {
                          R.drawable.ic_fullscreen_exit
                        } else {
                          R.drawable.ic_fullscreen
                        }
                    ),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                  )
                },
                onClick = {
                  menuExpanded = false
                  onToggleFullscreen()
                },
                modifier = Modifier.testTag("menu_fullscreen_item"),
              )
              HorizontalDivider()
              DropdownMenuItem(
                text = { Text(stringResource(R.string.action_auto_login)) },
                leadingIcon = {
                  Icon(
                    painter = painterResource(id = R.drawable.ic_key),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                  )
                },
                onClick = {
                  menuExpanded = false
                  onOpenCredentials()
                },
                modifier = Modifier.testTag("menu_credentials_item"),
              )
              DropdownMenuItem(
                text = { Text(stringResource(R.string.action_share)) },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = null,
                  )
                },
                onClick = {
                  menuExpanded = false
                  onShare()
                },
              )
              DropdownMenuItem(
                text = { Text(stringResource(R.string.action_open_browser)) },
                leadingIcon = {
                  Icon(
                    painter = painterResource(id = R.drawable.ic_open_in_browser),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                  )
                },
                onClick = {
                  menuExpanded = false
                  onOpenInBrowser()
                },
              )
              DropdownMenuItem(
                text = { Text(stringResource(R.string.action_clear_cache)) },
                leadingIcon = {
                  Icon(
                    painter = painterResource(id = R.drawable.ic_delete_sweep),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                  )
                },
                onClick = {
                  menuExpanded = false
                  onClearCache()
                },
              )
              HorizontalDivider()
              DropdownMenuItem(
                text = { Text(stringResource(R.string.action_about)) },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                  )
                },
                onClick = {
                  menuExpanded = false
                  onShowAbout()
                },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun FullscreenFloatingControls(
  onReload: () -> Unit,
  onExitFullscreen: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier
      .safeDrawingPadding()
      .padding(12.dp),
    shape = RoundedCornerShape(28.dp),
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
    tonalElevation = 6.dp,
    shadowElevation = 6.dp,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(
        onClick = onReload,
        modifier = Modifier.testTag("fullscreen_reload_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Refresh,
          contentDescription = stringResource(R.string.action_reload),
          modifier = Modifier.size(20.dp),
        )
      }
      IconButton(
        onClick = onExitFullscreen,
        modifier = Modifier.testTag("exit_fullscreen_button"),
      ) {
        Icon(
          painter = painterResource(id = R.drawable.ic_fullscreen_exit),
          contentDescription = stringResource(R.string.action_exit_fullscreen),
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}

@Composable
fun InitialSplashOverlay(
  visible: Boolean,
  progress: Int,
  modifier: Modifier = Modifier,
) {
  AnimatedVisibility(
    visible = visible,
    enter = fadeIn(),
    exit = fadeOut(),
    modifier = modifier,
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(
              MaterialTheme.colorScheme.primary,
              MaterialTheme.colorScheme.primaryContainer,
            )
          )
        )
        .padding(32.dp),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.widthIn(max = 360.dp),
      ) {
        Image(
          painter = painterResource(id = R.drawable.logo_smansaker),
          contentDescription = stringResource(R.string.cd_school_emblem),
          contentScale = ContentScale.Fit,
          modifier = Modifier.size(136.dp),
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
          text = stringResource(R.string.app_name),
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onPrimary,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = stringResource(R.string.school_subtitle),
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(32.dp))
        LinearProgressIndicator(
          progress = { (progress.coerceIn(5, 100)) / 100f },
          modifier = Modifier
            .fillMaxWidth(0.7f)
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp)),
          color = MaterialTheme.colorScheme.secondary,
          trackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.25f),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = stringResource(R.string.loading_portal),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
        )
      }
    }
  }
}

@Composable
fun PortalErrorView(
  isOnline: Boolean,
  errorDescription: String?,
  onRetry: () -> Unit,
  onGoHome: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .verticalScroll(rememberScrollState())
      .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Card(
      modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
      shape = RoundedCornerShape(24.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_offline_state_1797495031178),
          contentDescription = stringResource(R.string.cd_offline_illustration),
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(RoundedCornerShape(16.dp)),
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
          text =
            if (!isOnline) {
              stringResource(R.string.offline_title)
            } else {
              stringResource(R.string.error_title)
            },
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface,
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
          text =
            if (!isOnline) {
              stringResource(R.string.offline_description)
            } else {
              stringResource(
                R.string.error_description,
                errorDescription ?: "NETWORK_ERROR",
              )
            },
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(24.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          OutlinedButton(
            onClick = onGoHome,
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("home_error_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Home,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = stringResource(R.string.btn_open_home))
          }

          Button(
            onClick = onRetry,
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("retry_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = stringResource(R.string.btn_retry))
          }
        }
      }
    }
  }
}

@Composable
fun AboutPortalDialog(
  onDismiss: () -> Unit,
  onOpenInBrowser: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Image(
        painter = painterResource(id = R.drawable.logo_smansaker),
        contentDescription = stringResource(R.string.cd_school_emblem),
        contentScale = ContentScale.Fit,
        modifier = Modifier.size(64.dp),
      )
    },
    title = {
      Text(
        text = stringResource(R.string.about_title),
        style = MaterialTheme.typography.titleLarge,
        textAlign = TextAlign.Center,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text = stringResource(R.string.about_body),
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            Text(
              text = stringResource(R.string.about_url_label),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = PortalConstants.PORTAL_HOME_URL,
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onDismiss,
        modifier = Modifier.testTag("about_close_button"),
      ) {
        Text(text = stringResource(R.string.about_close))
      }
    },
    dismissButton = {
      TextButton(
        onClick = {
          onDismiss()
          onOpenInBrowser()
        },
        modifier = Modifier.testTag("about_open_browser_button"),
      ) {
        Text(text = stringResource(R.string.action_open_browser))
      }
    },
  )
}

@Composable
fun CredentialsDialog(
  initialUsername: String,
  initialPassword: String,
  initialAutoLogin: Boolean,
  hasSavedCredentials: Boolean,
  onSave: (username: String, password: String, autoLogin: Boolean) -> Unit,
  onDelete: () -> Unit,
  onDismiss: () -> Unit,
) {
  var username by remember(initialUsername) { mutableStateOf(initialUsername) }
  var password by remember(initialPassword) { mutableStateOf(initialPassword) }
  var autoLogin by remember(initialAutoLogin) { mutableStateOf(initialAutoLogin) }
  var passwordVisible by remember { mutableStateOf(false) }

  val canSave = username.trim().isNotEmpty() && password.isNotEmpty()

  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        painter = painterResource(id = R.drawable.ic_key),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(28.dp),
      )
    },
    title = {
      Text(
        text = stringResource(R.string.creds_title),
        style = MaterialTheme.typography.titleLarge,
        textAlign = TextAlign.Center,
      )
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = stringResource(R.string.creds_subtitle),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
          value = username,
          onValueChange = { username = it },
          label = { Text(stringResource(R.string.creds_username_label)) },
          singleLine = true,
          keyboardOptions =
            KeyboardOptions(
              keyboardType = KeyboardType.Email,
              imeAction = ImeAction.Next,
            ),
          modifier = Modifier.fillMaxWidth().testTag("creds_username_input"),
        )

        OutlinedTextField(
          value = password,
          onValueChange = { password = it },
          label = { Text(stringResource(R.string.creds_password_label)) },
          singleLine = true,
          visualTransformation =
            if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
          keyboardOptions =
            KeyboardOptions(
              keyboardType = KeyboardType.Password,
              imeAction = ImeAction.Done,
            ),
          keyboardActions =
            KeyboardActions(
              onDone = {
                if (canSave) onSave(username, password, autoLogin)
              }
            ),
          trailingIcon = {
            IconButton(
              onClick = { passwordVisible = !passwordVisible },
              modifier = Modifier.testTag("creds_toggle_password"),
            ) {
              Icon(
                painter = painterResource(
                  id =
                    if (passwordVisible) {
                      R.drawable.ic_visibility_off
                    } else {
                      R.drawable.ic_visibility
                    }
                ),
                contentDescription = stringResource(R.string.creds_toggle_visibility),
                modifier = Modifier.size(20.dp),
              )
            }
          },
          modifier = Modifier.fillMaxWidth().testTag("creds_password_input"),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = stringResource(R.string.creds_auto_login_switch),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
          )
          Switch(
            checked = autoLogin,
            onCheckedChange = { autoLogin = it },
            modifier = Modifier.testTag("creds_autologin_switch"),
          )
        }

        if (hasSavedCredentials) {
          TextButton(
            onClick = onDelete,
            modifier = Modifier.align(Alignment.End).testTag("creds_delete_button"),
          ) {
            Text(
              text = stringResource(R.string.creds_delete_btn),
              color = MaterialTheme.colorScheme.error,
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(username, password, autoLogin) },
        enabled = canSave,
        modifier = Modifier.testTag("creds_save_button"),
      ) {
        Text(text = stringResource(R.string.creds_save_btn))
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("creds_cancel_button"),
      ) {
        Text(text = stringResource(R.string.creds_cancel_btn))
      }
    },
  )
}

@Composable
fun SaveLoginPromptDialog(
  username: String,
  onSave: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        painter = painterResource(id = R.drawable.ic_key),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(28.dp),
      )
    },
    title = {
      Text(
        text = stringResource(R.string.save_prompt_title),
        style = MaterialTheme.typography.titleLarge,
        textAlign = TextAlign.Center,
      )
    },
    text = {
      Text(
        text = stringResource(R.string.save_prompt_body, username),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    },
    confirmButton = {
      Button(
        onClick = onSave,
        modifier = Modifier.testTag("save_prompt_confirm_button"),
      ) {
        Text(text = stringResource(R.string.save_prompt_confirm))
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("save_prompt_dismiss_button"),
      ) {
        Text(text = stringResource(R.string.save_prompt_dismiss))
      }
    },
  )
}

