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
        // Debug: adb shell am start -n com.basqueteac.app/.MainActivity --es demo_uid <uid> --es demo_roles admin,atleta
        if (BuildConfig.DEBUG && savedInstanceState == null) {
            intent.getStringExtra("demo_uid")?.let { uid ->
                val roles = intent.getStringExtra("demo_roles")?.split(',') ?: listOf("atleta")
                viewModel.demo(uid, roles)
            }
        }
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
