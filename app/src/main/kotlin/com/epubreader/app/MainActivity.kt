package com.epubreader.app

import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.ui.platform.ComposeView
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.epubreader.core.domain.AppTheme
import com.epubreader.ui.navigation.AppNavHost
import com.epubreader.ui.theme.EpubReaderTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private val settingsViewModel: com.epubreader.settings.viewmodel.SettingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.setStatusBarColor(android.graphics.Color.TRANSPARENT)
        window.setNavigationBarColor(android.graphics.Color.TRANSPARENT)

        val composeView = ComposeView(this)
        setContentView(composeView)

        composeView.setViewCompositionStrategy(androidx.compose.ui.platform.ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)

        composeView.setContent {
            val appSettings by settingsViewModel.appSettings.collectAsStateWithLifecycle()

            EpubReaderTheme(theme = convertAppTheme(appSettings.theme)) {
                AppNavHost()
            }
        }

        setupBackPress()
        handleIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent) {
        if (intent.action == Intent.ACTION_VIEW && intent.data != null) {
            val uri = intent.data
            if (uri != null && isEpubFile(uri)) {
                launchUriHandling(uri)
            }
        }
    }

    private fun isEpubFile(uri: Uri): Boolean {
        val path = uri.path?.lowercase() ?: ""
        return path.endsWith(".epub") || uri.getScheme() == "content"
    }

    private fun launchUriHandling(uri: Uri) {
        lifecycleScope.launch {
            // Handle EPUB URI - navigate to add book screen with the URI
            // This would typically navigate to a screen that processes the EPUB
        }
    }

    private fun setupBackPress() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Let navigation handle back press, fallback to exit
                moveTaskToBack(true)
            }
        })
    }

    private fun convertAppTheme(appTheme: AppTheme): com.epubreader.ui.theme.AppTheme {
        return when (appTheme) {
            AppTheme.Light -> com.epubreader.ui.theme.AppTheme.Light
            AppTheme.Dark -> com.epubreader.ui.theme.AppTheme.Dark
            AppTheme.Sepia -> com.epubreader.ui.theme.AppTheme.Sepia
            AppTheme.System -> com.epubreader.ui.theme.AppTheme.System
            AppTheme.Custom -> com.epubreader.ui.theme.AppTheme.System // Custom handled in reader
            AppTheme.Dynamic -> com.epubreader.ui.theme.AppTheme.System
        }
    }
}