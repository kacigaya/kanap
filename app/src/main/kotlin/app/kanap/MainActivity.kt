package app.kanap

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kanap.ui.components.LocalOfflineMode
import app.kanap.ui.navigation.KanapRoot
import app.kanap.ui.settings.UpdateOffer
import app.kanap.ui.theme.KanapTheme
import app.kanap.viewmodel.MainViewModel
import app.kanap.viewmodel.themeMode
import app.kit.theme.SystemBarIcons
import app.kit.theme.setAppNightMode

class MainActivity : AppCompatActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setAppNightMode(this, themeMode(kanap.preferences.run { getValue(theme) }))
        enableEdgeToEdge()

        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()

            if (!state.isLoading) {
                SystemBarIcons(state.themeMode)
                KanapTheme(dynamicColor = state.isDynamicColors, themeMode = state.themeMode) {
                    Box(
                        modifier =
                            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                    )
                    CompositionLocalProvider(LocalOfflineMode provides state.isOfflineMode) {
                        KanapRoot(
                            hasServers = state.hasServers,
                            hasCurrentServer = state.hasCurrentServer,
                            hasCurrentUser = state.hasCurrentUser,
                        )
                        if (state.hasCurrentUser && !BuildConfig.DEBUG) UpdateOffer()
                    }
                }
            }
        }
    }
}
