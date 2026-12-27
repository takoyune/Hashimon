package com.takoyune.apkgate

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.takoyune.apkgate.data.shizuku.ShizukuManager
import com.takoyune.apkgate.ui.MainViewModel
import com.takoyune.apkgate.ui.MainViewModelFactory
import com.takoyune.apkgate.ui.screen.HomeScreen
import com.takoyune.apkgate.ui.theme.APKGateTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        MainViewModelFactory(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            APKGateTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                // Storage Access Framework (SAF) picker: requires zero storage permissions.
                val apkPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri: Uri? ->
                    if (uri != null) {
                        viewModel.onApkUriSelected(uri)
                    }
                }

                HomeScreen(
                    uiState = uiState,
                    onRefreshShizuku = viewModel::refreshShizukuStatus,
                    onRequestShizukuPermission = viewModel::requestShizukuPermission,
                    onOpenShizukuApp = ::openShizukuManagerOrSite,
                    onPickApkClick = {
                        apkPickerLauncher.launch(
                            arrayOf(
                                "application/vnd.android.package-archive",
                                // Some OEM file managers label APKs as octet-stream;
                                // ApkValidator still enforces extension, ZIP magic bytes, and manifest checks.
                                "application/octet-stream"
                            )
                        )
                    },
                    onConfirmInstall = viewModel::confirmAndInstall,
                    onCancelConfirmation = viewModel::cancelPendingConfirmation,
                    onDismissFeedback = viewModel::dismissFeedback
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Re-check Shizuku status immediately when returning from Shizuku Manager.
        viewModel.refreshShizukuStatus()
    }

    private fun openShizukuManagerOrSite() {
        val launchIntent = packageManager.getLaunchIntentForPackage(ShizukuManager.SHIZUKU_PACKAGE_NAME)
        if (launchIntent != null) {
            startActivity(launchIntent)
        } else {
            val browserIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://shizuku.rikka.app/")
            )
            runCatching { startActivity(browserIntent) }
        }
    }
}
