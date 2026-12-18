package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "smansaker_prefs")

class PreferencesRepository(private val context: Context) {

  private object Keys {
    val FULLSCREEN_MODE = booleanPreferencesKey("fullscreen_mode")
  }

  val isFullscreenMode: Flow<Boolean> =
    context.dataStore.data.map { preferences ->
      preferences[Keys.FULLSCREEN_MODE] ?: false
    }

  suspend fun setFullscreenMode(enabled: Boolean) {
    context.dataStore.edit { preferences ->
      preferences[Keys.FULLSCREEN_MODE] = enabled
    }
  }
}
