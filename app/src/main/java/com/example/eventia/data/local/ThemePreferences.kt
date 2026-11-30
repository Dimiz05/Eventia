package com.example.eventia.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.themeDataStore by preferencesDataStore(name = "appearance")

@Singleton
class ThemePreferences @Inject constructor(@ApplicationContext context: Context) {
    private val store = context.themeDataStore
    private val darkThemeKey = booleanPreferencesKey("dark_theme")

    val darkTheme = store.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { it[darkThemeKey] }

    suspend fun setDarkTheme(enabled: Boolean) {
        store.edit { it[darkThemeKey] = enabled }
    }
}
