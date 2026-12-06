package com.basqueteac.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.basqueteac.app.ui.AppRoot
import com.basqueteac.app.ui.theme.BasqueteTheme

class MainActivity : ComponentActivity() {

    private val viewModel: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setKeepOnScreenCondition { viewModel.state.value is AppState.Loading }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BasqueteTheme {
                val state by viewModel.state.collectAsStateWithLifecycle()
                AppRoot(
                    state = state,
                    onSignIn = { viewModel.signIn(this) },
                    onSignOut = viewModel::signOut,
                    onRetry = viewModel::refresh,
                )
            }
        }
    }
}
