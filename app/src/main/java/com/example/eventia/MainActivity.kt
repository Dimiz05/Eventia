package com.example.eventia

import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.eventia.data.connectivity.AndroidCatalogConnectivity
import com.example.eventia.data.local.ThemePreferences
import com.example.eventia.ui.navigation.EventiaNavigation
import com.example.eventia.ui.screens.session.LaunchSplash
import com.example.eventia.ui.screens.session.SessionForm
import com.example.eventia.ui.screens.session.SessionStartup
import com.example.eventia.ui.screens.session.SessionUiState
import com.example.eventia.ui.screens.session.SessionViewModel
import com.example.eventia.ui.theme.EventiaTheme
import dagger.hilt.android.AndroidEntryPoint
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val SplashDurationMillis = 1_000L

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var connectivity: AndroidCatalogConnectivity
    @Inject lateinit var themePreferences: ThemePreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val preference by themePreferences.darkTheme.collectAsStateWithLifecycle(initialValue = null)
            val darkTheme = preference ?: isSystemInDarkTheme()
            val scope = rememberCoroutineScope()
            EventiaTheme(darkTheme = darkTheme) {
                Surface {
                    val session: SessionViewModel = hiltViewModel()
                    val navigationState = rememberSaveableStateHolder()
                    val state = session.state.collectAsStateWithLifecycle().value
                    var splashDeadline by rememberSaveable { mutableStateOf(0L) }
                    var splashFinished by rememberSaveable { mutableStateOf(false) }
                    var startupFinished by rememberSaveable { mutableStateOf(false) }
                    val showingCatalog = startupFinished &&
                        (state == SessionUiState.Guest || state is SessionUiState.Active)
                    SideEffect {
                        val bars = WindowCompat.getInsetsController(window, window.decorView)
                        bars.isAppearanceLightNavigationBars = !darkTheme
                        if (!showingCatalog) bars.isAppearanceLightStatusBars = !darkTheme
                    }
                    if (!startupFinished) {
                        if (splashFinished) SessionStartup(false, session::retryStartup) else LaunchSplash()
                        LaunchedEffect(session) {
                            if (!splashFinished) {
                                if (splashDeadline == 0L) {
                                    withFrameNanos { }
                                    splashDeadline = SystemClock.elapsedRealtime() + SplashDurationMillis
                                }
                                delay((splashDeadline - SystemClock.elapsedRealtime()).coerceAtLeast(0L))
                                splashFinished = true
                            }
                            session.state.first { startup ->
                                startup != SessionUiState.Starting &&
                                    !(startup is SessionUiState.Active && startup.loading)
                            }
                            startupFinished = true
                        }
                        return@Surface
                    }

                    val returnEventId = session.returnEventId
                    when (state) {
                        SessionUiState.Starting -> SessionStartup(false, session::retryStartup)
                        SessionUiState.StartupError -> SessionStartup(true, session::retryStartup)
                        is SessionUiState.Form -> {
                            if (returnEventId == null) {
                                LaunchedEffect(navigationState) { navigationState.removeState("catalog") }
                            } else {
                                BackHandler(onBack = session::continueAsGuest)
                            }
                            SessionForm(
                                state, session::submit, session::switchForm,
                                session::clearError, session::continueAsGuest
                            )
                        }
                        SessionUiState.Guest, is SessionUiState.Active -> {
                            navigationState.SaveableStateProvider("catalog") {
                                EventiaNavigation(
                                    currentSession = state as? SessionUiState.Active,
                                    onRetryAccount = session::retryAccount,
                                    onProfileSessionExpired = { session.expireSession() },
                                    onSignIn = session::openSignIn,
                                    onSignOut = session::signOut,
                                    online = connectivity.online,
                                    returnEventId = returnEventId,
                                    onEventReturnHandled = session::eventReturnHandled,
                                    onEventSignIn = session::requestEventSignIn,
                                    onEventSessionExpired = session::expireEventSession,
                                    onAttendanceChanged = session::retryAccount,
                                    darkTheme = darkTheme,
                                    onToggleTheme = {
                                        scope.launch {
                                            try {
                                                themePreferences.setDarkTheme(!darkTheme)
                                            } catch (error: IOException) {
                                                Log.w("Eventia", "Unable to save the theme preference", error)
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
