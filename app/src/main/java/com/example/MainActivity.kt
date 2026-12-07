package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.setup.WatchSimulatorScreen
import com.example.ui.setup.WatchSimulatorViewModel
import com.example.ui.theme.WatchKeyTheme

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_REQUEST_MIC = "extra_request_mic"
    }

    private val viewModel: WatchSimulatorViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            WatchKeyTheme {
                val requestMicEvent by viewModel.requestMicEvent.collectAsStateWithLifecycle()

                val micPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) {
                    viewModel.refreshSystemStatus()
                }

                LaunchedEffect(requestMicEvent) {
                    if (requestMicEvent) {
                        viewModel.consumeMicPermissionEvent()
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }

                LaunchedEffect(intent?.getBooleanExtra(EXTRA_REQUEST_MIC, false)) {
                    if (intent?.getBooleanExtra(EXTRA_REQUEST_MIC, false) == true) {
                        intent?.removeExtra(EXTRA_REQUEST_MIC)
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }

                WatchSimulatorScreen(
                    viewModel = viewModel,
                    onOpenImeSettings = {
                        startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                    },
                    onShowImePicker = {
                        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                        imm?.showInputMethodPicker()
                    },
                    onRequestMicPermission = {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshSystemStatus()
    }
}
