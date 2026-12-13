package com.epubreader.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Divider
import androidx.compose.material3.FilledButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetValue
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonItem
import androidx.compose.material3.Slider
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.epubreader.core.domain.*
import com.epubreader.settings.viewmodel.SettingsViewModel
import com.epubreader.ui.theme.EpubReaderTheme
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject
import dagger.hilt.android.lifecycle.HiltViewModel
import androidx.navigation.NavController

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBackClick: () -> Unit,
    navController: NavController? = null
) {
    val readingSettings by viewModel.readingSettings.observeAsState(GlobalReadingSettings())
    val librarySettings by viewModel.librarySettings.observeAsState(LibrarySettings())
    val appSettings by viewModel.appSettings.observeAsState(AppSettings())
    val isLoading by viewModel.isLoading.observeAsState(false)

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showClearCacheDialog by remember { mutableStateOf(false) }
    var showExportBackupDialog by remember { mutableStateOf(false) }
    var showImportBackupDialog by remember { mutableStateOf(false) }
    var showLicensesDialog by remember { mutableStateOf(false) }
    var showPrivacyPolicyDialog by remember { mutableStateOf(false) }
    var showRateAppDialog by remember { mutableStateOf(false) } = false

    // Custom theme color pickers
    var customBgColor by remember { mutableStateOf(readingSettings.defaultTheme == ReadingTheme.Custom) }
    var customTextColor by remember { mutableStateOf(readingSettings.defaultTheme == ReadingTheme.Custom) }

    val versionName = "1.0.0" // Would come from BuildConfig

    SnackbarHost(hostState = snackbarHostState)

    androidx.compose.material3.Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontSize = 20.sp) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            androidx.compose.material.icons.Icons.Default.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = EpubReaderTheme.colorScheme.surface,
                    titleContentColor = EpubReaderTheme.colorScheme.onSurface
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.material3.CircularProgressIndicator()
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    // Reading Settings Section
                    SettingsSection(title = "Reading") {
                        // Typography
                        SettingsGroup(title = "Typography") {
                            SettingItem(
                                title = "Font Family",
                                subtitle = readingSettings.defaultFontFamily,
                                onClick = { /* Show font picker */ }
                            ) {
                                Icon(
                                    androidx.compose.material.icons.Icons.Default.FontDownload,
                                    contentDescription = null,
                                    tint = EpubReaderTheme.colorScheme.primary
                                )
                            }

                            SettingItem(
                                title = "Font Size",
                                subtitle = "${readingSettings.defaultFontSize}px",
                                onClick = { } // Show slider in bottom sheet
                            ) {
                                FontSizeSlider(
                                    value = readingSettings.defaultFontSize.toFloat(),
                                    onValueChange = { viewModel.updateFontSize(it.toInt()) },
                                    min = 12f,
                                    max = 36f
                                )
                            }

                            SettingItem(
                                title = "Line Height",
                                subtitle = String.format("%.1f", readingSettings.defaultLineHeight),
                                onClick = { }
                            ) {
                                LineHeightSlider(
                                    value = readingSettings.defaultLineHeight,
                                    onValueChange = { viewModel.updateLineHeight(it) },
                                    min = 1.0f,
                                    max = 2.5f
                                )
                            }

                            SettingItem(
                                title = "Text Alignment",
                                subtitle = readingSettings.defaultTextAlignment.name
                            ) {
                                TextAlignmentSelector(
                                    selected = readingSettings.defaultTextAlignment,
                                    onChange = { viewModel.updateTextAlignment(it) }
                                )
                            }
                        }

                        // Layout
                        SettingsGroup(title = "Layout") {
                            SettingItem(
                                title = "Margins",
                                subtitle = "H: ${readingSettings.defaultMarginHorizontal}dp V: ${readingSettings.defaultMarginVertical}dp"
                            ) {
                                MarginSliders(
                                    horizontal = readingSettings.defaultMarginHorizontal,
                                    vertical = readingSettings.defaultMarginVertical,
                                    onHorizontalChange = { h ->
                                        viewModel.updateMargins(h, readingSettings.defaultMarginVertical)
                                    },
                                    onVerticalChange = { v ->
                                        viewModel.updateMargins(readingSettings.defaultMarginHorizontal, v)
                                    }
                                )
                            }

                            SettingItem(
                                title = "Theme",
                                subtitle = when (readingSettings.defaultTheme) {
                                    ReadingTheme.System -> "System Default"
                                    ReadingTheme.Custom -> "Custom"
                                    else -> readingSettings.defaultTheme.name
                                }
                            ) {
                                ThemeSelector(
                                    selected = readingSettings.defaultTheme,
                                    onChange = { viewModel.updateTheme(it) }
                                )
                            }

                            SettingItem(
                                title = "Page Turn Animation",
                                subtitle = readingSettings.defaultPageTurnAnimation.name
                            ) {
                                PageTurnAnimationSelector(
                                    selected = readingSettings.defaultPageTurnAnimation,
                                    onChange = { viewModel.updatePageTurnAnimation(it) }
                                )
                            }

                            SettingItem(
                                title = "Hyphenation",
                                subtitle = if (readingSettings.defaultHyphenation) "Enabled" else "Disabled"
                            ) {
                                Switch(
                                    checked = readingSettings.defaultHyphenation,
                                    onCheckedChange = { viewModel.updateReadingSettings(
                                        readingSettings.copy(defaultHyphenation = it)
                                    ) }
                                )
                            }

                            SettingItem(
                                title = "Justify Text",
                                subtitle = if (readingSettings.defaultJustifyText) "Enabled" else "Disabled"
                            ) {
                                Switch(
                                    checked = readingSettings.defaultJustifyText,
                                    onCheckedChange = { viewModel.updateReadingSettings(
                                        readingSettings.copy(defaultJustifyText = it)
                                    ) }
                                )
                            }
                        }

                        // Reading Behavior
                        SettingsGroup(title = "Reading Behavior") {
                            SettingItem(
                                title = "Keep Screen On",
                                subtitle = if (readingSettings.defaultKeepScreenOn) "Enabled" else "Disabled"
                            ) {
                                Switch(
                                    checked = readingSettings.defaultKeepScreenOn,
                                    onCheckedChange = { viewModel.toggleKeepScreenOn(it) }
                                )
                            }

                            SettingItem(
                                title = "Show Page Numbers",
                                subtitle = if (readingSettings.defaultShowPageNumbers) "Enabled" else "Disabled"
                            ) {
                                Switch(
                                    checked = readingSettings.defaultShowPageNumbers,
                                    onCheckedChange = { viewModel.toggleShowPageNumbers(it) }
                                )
                            }

                            SettingItem(
                                title = "Show Progress Bar",
                                subtitle = if (readingSettings.defaultShowProgressBar) "Enabled" else "Disabled"
                            ) {
                                Switch(
                                    checked = readingSettings.defaultShowProgressBar,
                                    onCheckedChange = { viewModel.updateReadingSettings(
                                        readingSettings.copy(defaultShowProgressBar = it)
                                    ) }
                                )
                            }

                            SettingItem(
                                title = "Swipe Navigation",
                                subtitle = if (readingSettings.defaultEnableSwipeNavigation) "Enabled" else "Disabled"
                            ) {
                                Switch(
                                    checked = readingSettings.defaultEnableSwipeNavigation,
                                    onCheckedChange = { viewModel.toggleSwipeNavigation(it) }
                                )
                            }

                            SettingItem(
                                title = "Tap Navigation",
                                subtitle = if (readingSettings.defaultEnableTapNavigation) "Enabled" else "Disabled"
                            ) {
                                Switch(
                                    checked = readingSettings.defaultEnableTapNavigation,
                                    onCheckedChange = { viewModel.updateReadingSettings(
                                        readingSettings.copy(defaultEnableTapNavigation = it)
                                    ) }
                                )
                            }
                        }
                    }

                    // Library Settings Section
                    SettingsSection(title = "Library") {
                        SettingsGroup(title = "Display") {
                            SettingItem(
                                title = "Default Sort",
                                subtitle = "${librarySettings.defaultSortBy.name} (${librarySettings.defaultSortOrder.name})"
                            ) {
                                SortSelector(
                                    sortBy = librarySettings.defaultSortBy,
                                    sortOrder = librarySettings.defaultSortOrder,
                                    onSortByChange = { sb ->
                                        viewModel.updateDefaultSort(sb, librarySettings.defaultSortOrder)
                                    },
                                    onSortOrderChange = { so ->
                                        viewModel.updateDefaultSort(librarySettings.defaultSortBy, so)
                                    }
                                )
                            }

                            SettingItem(
                                title = "Grid Columns (Portrait)",
                                subtitle = "${librarySettings.gridColumnsPortrait} columns"
                            ) {
                                ColumnSlider(
                                    value = librarySettings.gridColumnsPortrait,
                                    onValueChange = { viewModel.setGridColumns(it, librarySettings.gridColumnsLandscape) },
                                    min = 1,
                                    max = 5
                                )
                            }

                            SettingItem(
                                title = "Grid Columns (Landscape)",
                                subtitle = "${librarySettings.gridColumnsLandscape} columns"
                            ) {
                                ColumnSlider(
                                    value = librarySettings.gridColumnsLandscape,
                                    onValueChange = { viewModel.setGridColumns(librarySettings.gridColumnsPortrait, it) },
                                    min = 2,
                                    max = 8
                                )
                            }

                            SettingItem(
                                title = "Show Cover Thumbnails",
                                subtitle = if (librarySettings.showCoverThumbnails) "Enabled" else "Disabled"
                            ) {
                                Switch(
                                    checked = librarySettings.showCoverThumbnails,
                                    onCheckedChange = { viewModel.toggleShowCovers(it) }
                                )
                            }

                            SettingItem(
                                title = "Group by Series",
                                subtitle = if (librarySettings.groupBySeries) "Enabled" else "Disabled"
                            ) {
                                Switch(
                                    checked = librarySettings.groupBySeries,
                                    onCheckedChange = { viewModel.updateLibrarySettings(
                                        librarySettings.copy(groupBySeries = it)
                                    ) }
                                )
                            }
                        }

                        SettingsGroup(title = "Show in Grid") {
                            SettingItem(
                                title = "Reading Progress",
                                subtitle = if (librarySettings.showReadingProgress) "Enabled" else "Disabled"
                            ) {
                                Switch(
                                    checked = librarySettings.showReadingProgress,
                                    onCheckedChange = { viewModel.updateLibrarySettings(
                                        librarySettings.copy(showReadingProgress = it)
                                    ) }
                                )
                            }

                            SettingItem(
                                title = "File Size",
                                subtitle = if (librarySettings.showFileSize) "Enabled" else "Disabled"
                            ) {
                                Switch(
                                    checked = librarySettings.showFileSize,
                                    onCheckedChange = { viewModel.updateLibrarySettings(
                                        librarySettings.copy(showFileSize = it)
                                    ) }
                                )
                            }

                            SettingItem(
                                title = "Page Count",
                                subtitle = if (librarySettings.showPageCount) "Enabled" else "Disabled"
                            ) {
                                Switch(
                                    checked = librarySettings.showPageCount,
                                    onCheckedChange = { viewModel.updateLibrarySettings(
                                        librarySettings.copy(showPageCount = it)
                                    ) }
                                )
                            }
                        }
                    }

                    // App Settings Section
                    SettingsSection(title = "App") {
                        SettingsGroup(title = "Appearance") {
                            SettingItem(
                                title = "App Theme",
                                subtitle = appSettings.theme.name
                            ) {
                                AppThemeSelector(
                                    selected = appSettings.theme,
                                    onChange = { viewModel.updateAppTheme(it) }
                                )
                            }

                            SettingItem(
                                title = "Language",
                                subtitle = appSettings.language
                            ) {
                                LanguageSelector(
                                    selected = appSettings.language,
                                    onChange = { viewModel.updateLanguage(it) }
                                )
                            }
                        }

                        SettingsGroup(title = "Privacy & Data") {
                            SettingItem(
                                title = "Analytics",
                                subtitle = if (appSettings.enableAnalytics) "Enabled" else "Disabled",
                                description = "Help improve the app by sending anonymous usage data"
                            ) {
                                Switch(
                                    checked = appSettings.enableAnalytics,
                                    onCheckedChange = { viewModel.toggleAnalytics(it) }
                                )
                            }

                            SettingItem(
                                title = "Crash Reporting",
                                subtitle = if (appSettings.enableCrashReporting) "Enabled" else "Disabled",
                                description = "Automatically send crash reports to help fix bugs"
                            ) {
                                Switch(
                                    checked = appSettings.enableCrashReporting,
                                    onCheckedChange = { viewModel.updateAppSettings(
                                        appSettings.copy(enableCrashReporting = it)
                                    ) }
                                )
                            }
                        }

                        SettingsGroup(title = "Backup") {
                            SettingItem(
                                title = "Auto Backup",
                                subtitle = if (appSettings.autoBackup) "Enabled" else "Disabled"
                            ) {
                                Switch(
                                    checked = appSettings.autoBackup,
                                    onCheckedChange = { viewModel.toggleAutoBackup(it) }
                                )
                            }

                            SettingItem(
                                title = "Backup Frequency",
                                subtitle = appSettings.backupFrequency.name
                            ) {
                                BackupFrequencySelector(
                                    selected = appSettings.backupFrequency,
                                    onChange = { viewModel.setBackupFrequency(it) }
                                )
                            }

                            SettingItem(
                                title = "Export Library",
                                subtitle = "Export all books and settings to a file",
                                onClick = { showExportBackupDialog = true }
                            ) {
                                Icon(
                                    androidx.compose.material.icons.Icons.Default.Download,
                                    contentDescription = null,
                                    tint = EpubReaderTheme.colorScheme.primary
                                )
                            }

                            SettingItem(
                                title = "Import Library",
                                subtitle = "Import books and settings from a backup file",
                                onClick = { showImportBackupDialog = true }
                            ) {
                                Icon(
                                    androidx.compose.material.icons.Icons.Default.Upload,
                                    contentDescription = null,
                                    tint = EpubReaderTheme.colorScheme.primary
                                )
                            }
                        }

                        SettingsGroup(title = "Storage") {
                            SettingItem(
                                title = "Clear Cache",
                                subtitle = "Remove temporary files and cached covers",
                                onClick = { showClearCacheDialog = true }
                            ) {
                                Icon(
                                    androidx.compose.material.icons.Icons.Default.DeleteSweep,
                                    contentDescription = null,
                                    tint = EpubReaderTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    // About Section
                    SettingsSection(title = "About") {
                        SettingsGroup(title = "Information") {
                            SettingItem(
                                title = "Version",
                                subtitle = versionName
                            ) { }

                            SettingItem(
                                title = "Open Source Licenses",
                                subtitle = "View licenses for third-party libraries",
                                onClick = { showLicensesDialog = true }
                            ) {
                                Icon(
                                    androidx.compose.material.icons.Icons.Default.Description,
                                    contentDescription = null,
                                    tint = EpubReaderTheme.colorScheme.primary
                                )
                            }

                            SettingItem(
                                title = "Privacy Policy",
                                subtitle = "Read our privacy policy",
                                onClick = { showPrivacyPolicyDialog = true }
                            ) {
                                Icon(
                                    androidx.compose.material.icons.Icons.Default.PrivacyTip,
                                    contentDescription = null,
                                    tint = EpubReaderTheme.colorScheme.primary
                                )
                            }

                            SettingItem(
                                title = "Rate App",
                                subtitle = "Leave a review on the Play Store",
                                onClick = { showRateAppDialog = true }
                            ) {
                                Icon(
                                    androidx.compose.material.icons.Icons.Default.StarRate,
                                    contentDescription = null,
                                    tint = EpubReaderTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialogs
    ClearCacheDialog(
        onConfirm = {
            scope.launch { snackbarHostState.showSnackbar("Cache cleared (not implemented)") }
            showClearCacheDialog = false
        },
        onDismiss = { showClearCacheDialog = false },
        isVisible = showClearCacheDialog
    )

    ExportBackupDialog(
        onExport = {
            scope.launch { snackbarHostState.showSnackbar("Export not implemented") }
            showExportBackupDialog = false
        },
        onCancel = { showExportBackupDialog = false },
        isVisible = showExportBackupDialog
    )

    ImportBackupDialog(
        onImport = {
            scope.launch { snackbarHostState.showSnackbar("Import not implemented") }
            showImportBackupDialog = false
        },
        onCancel = { showImportBackupDialog = false },
        isVisible = showImportBackupDialog
    )

    LicensesDialog(
        onDismiss = { showLicensesDialog = false },
        isVisible = showLicensesDialog
    )

    PrivacyPolicyDialog(
        onDismiss = { showPrivacyPolicyDialog = false },
        isVisible = showPrivacyPolicyDialog
    )

    RateAppDialog(
        onRate = {
            scope.launch { snackbarHostState.showSnackbar("Opening Play Store... (not implemented)") }
            showRateAppDialog = false
        },
        onLater = { showRateAppDialog = false },
        onNever = { showRateAppDialog = false },
        isVisible = showRateAppDialog
    )
}

// Section Components

@Composable
fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = EpubReaderTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp, bottom = 4.dp)
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = androidx.compose.material3.CardDefaults.cardColors(
                containerColor = EpubReaderTheme.colorScheme.surfaceContainerLow
            )
        ) {
            Column(
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
fun SettingsGroup(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = title,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = EpubReaderTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, top = 8.dp, bottom = 4.dp)
        )
        content()
        Divider(modifier = Modifier.padding(vertical = 4.dp))
    }
}

@Composable
fun SettingItem(
    title: String,
    subtitle: String? = null,
    description: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    val modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp)
        .then(if (onClick != null) Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .background(EpubReaderTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(8.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp)
        else Modifier)

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = androidx.compose.ui.text.TextOverflow.Ellipsis
            )
            subtitle?.let {
                Text(
                    text = it,
                    fontSize = 13.sp,
                    color = EpubReaderTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.TextOverflow.Ellipsis
                )
            }
            description?.let {
                Text(
                    text = it,
                    fontSize = 11.sp,
                    color = EpubReaderTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.TextOverflow.Ellipsis
                )
            }
        }
        trailing?.invoke()
    }
}

// Selector Components

@Composable
fun FontSizeSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    min: Float,
    max: Float
) {
    Row(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(text = "${min.toInt()}", fontSize = 12.sp, color = EpubReaderTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(24.dp))
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = min..max,
            steps = ((max - min) / 1).toInt(),
            modifier = Modifier.weight(1f)
        )
        Text(text = "${max.toInt()}", fontSize = 12.sp, color = EpubReaderTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(32.dp))
        Text(text = "${value.toInt()}px", fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.width(48.dp))
    }
}

@Composable
fun LineHeightSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    min: Float,
    max: Float
) {
    Row(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(text = String.format("%.1f", min), fontSize = 12.sp, color = EpubReaderTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(24.dp))
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = min..max,
            steps = ((max - min) / 0.1f).toInt(),
            modifier = Modifier.weight(1f)
        )
        Text(text = String.format("%.1f", max), fontSize = 12.sp, color = EpubReaderTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(32.dp))
        Text(text = String.format("%.1f", value), fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.width(48.dp))
    }
}

@Composable
fun MarginSliders(
    horizontal: Int,
    vertical: Int,
    onHorizontalChange: (Int) -> Unit,
    onVerticalChange: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("H:", fontSize = 12.sp, color = EpubReaderTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(24.dp))
            Slider(
                value = horizontal.toFloat(),
                onValueChange = { onHorizontalChange(it.toInt()) },
                valueRange = 0f..48f,
                steps = 48,
                modifier = Modifier.weight(1f)
            )
            Text("${horizontal}dp", fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.width(48.dp))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("V:", fontSize = 12.sp, color = EpubReaderTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(24.dp))
            Slider(
                value = vertical.toFloat(),
                onValueChange = { onVerticalChange(it.toInt()) },
                valueRange = 0f..48f,
                steps = 48,
                modifier = Modifier.weight(1f)
            )
            Text("${vertical}dp", fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.width(48.dp))
        }
    }
}

@Composable
fun ThemeSelector(
    selected: ReadingTheme,
    onChange: (ReadingTheme) -> Unit
) {
    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReadingTheme.values().forEach { theme ->
                val isSelected = theme == selected
                val name = when (theme) {
                    ReadingTheme.System -> "System"
                    else -> theme.name
                }
                val color = when (theme) {
                    ReadingTheme.Light -> Color.White
                    ReadingTheme.Dark -> Color(0xFF121212)
                    ReadingTheme.Sepia -> Color(0xFFF4ECD8)
                    ReadingTheme.System -> EpubReaderTheme.colorScheme.surface
                    ReadingTheme.Custom -> EpubReaderTheme.colorScheme.surfaceContainerHighest
                }
                val textColor = when (theme) {
                    ReadingTheme.Dark -> Color.White
                    ReadingTheme.Sepia -> Color(0xFF3A3328)
                    else -> EpubReaderTheme.colorScheme.onSurface
                }

                OutlinedButton(
                    onClick = { onChange(theme) },
                    modifier = Modifier.weight(1f),
                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                        containerColor = if (isSelected) EpubReaderTheme.colorScheme.primaryContainer else color,
                        contentColor = if (isSelected) EpubReaderTheme.colorScheme.onPrimaryContainer else textColor,
                        outlineColor = if (isSelected) EpubReaderTheme.colorScheme.primary else EpubReaderTheme.colorScheme.outlineVariant
                    ),
                    border = if (isSelected) androidx.compose.ui.graphics.drawscope.Stroke(2.dp, EpubReaderTheme.colorScheme.primary) else null
                ) {
                    Text(name, fontSize = 12.sp, maxLines = 1, overflow = androidx.compose.ui.text.TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun TextAlignmentSelector(
    selected: TextAlignment,
    onChange: (TextAlignment) -> Unit
) {
    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth()
    ) {
        androidx.compose.material3.SegmentedButton(
            selectedIndex = TextAlignment.values().indexOf(selected),
            onClick = { index -> onChange(TextAlignment.values()[index]) },
            modifier = Modifier.fillMaxWidth(),
            singleChoice = true
        ) {
            TextAlignment.values().forEach { alignment ->
                androidx.compose.material3.SegmentedButtonItem(
                    label = { Text(alignment.name.substring(0, 1), fontSize = 12.sp) },
                    icon = { alignmentIcon(alignment) }
                )
            }
        }
    }
}

@Composable
fun alignmentIcon(alignment: TextAlignment) {
    val icon = when (alignment) {
        TextAlignment.Left -> androidx.compose.material.icons.Icons.Default.FormatAlignLeft
        TextAlignment.Center -> androidx.compose.material.icons.Icons.Default.FormatAlignCenter
        TextAlignment.Right -> androidx.compose.material.icons.Icons.Default.FormatAlignRight
        TextAlignment.Justified -> androidx.compose.material.icons.Icons.Default.FormatAlignJustify
    }
    Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
}

@Composable
fun PageTurnAnimationSelector(
    selected: PageTurnAnimation,
    onChange: (PageTurnAnimation) -> Unit
) {
    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth()
    ) {
        androidx.compose.material3.SegmentedButton(
            selectedIndex = PageTurnAnimation.values().indexOf(selected),
            onClick = { index -> onChange(PageTurnAnimation.values()[index]) },
            modifier = Modifier.fillMaxWidth(),
            singleChoice = true
        ) {
            PageTurnAnimation.values().forEach { anim ->
                androidx.compose.material3.SegmentedButtonItem(
                    label = { Text(anim.name, fontSize = 12.sp) }
                )
            }
        }
    }
}

@Composable
fun ColumnSlider(
    value: Int,
    onValueChange: (Int) -> Unit,
    min: Int,
    max: Int
) {
    Row(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(text = min.toString(), fontSize = 12.sp, color = EpubReaderTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(24.dp))
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.toInt()) },
            valueRange = min.toFloat()..max.toFloat(),
            steps = max - min,
            modifier = Modifier.weight(1f)
        )
        Text(text = max.toString(), fontSize = 12.sp, color = EpubReaderTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(24.dp))
        Text(text = "$value", fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.width(32.dp))
    }
}

@Composable
fun SortSelector(
    sortBy: SortBy,
    sortOrder: SortOrder,
    onSortByChange: (SortBy) -> Unit,
    onSortOrderChange: (SortOrder) -> Unit
) {
    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            androidx.compose.material3.SegmentedButton(
                selectedIndex = SortBy.values().indexOf(sortBy),
                onClick = { index -> onSortByChange(SortBy.values()[index]) },
                modifier = Modifier.weight(2f),
                singleChoice = true
            ) {
                SortBy.values().forEach { sb ->
                    androidx.compose.material3.SegmentedButtonItem(
                        label = { Text(sb.name, fontSize = 11.sp) }
                    )
                }
            }
            OutlinedButton(
                onClick = { onSortOrderChange(if (sortOrder == SortOrder.Ascending) SortOrder.Descending else SortOrder.Ascending) },
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    if (sortOrder == SortOrder.Ascending)
                        androidx.compose.material.icons.Icons.Default.ArrowUpward
                    else
                        androidx.compose.material.icons.Icons.Default.ArrowDownward,
                    contentDescription = "Sort order",
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun AppThemeSelector(
    selected: AppTheme,
    onChange: (AppTheme) -> Unit
) {
    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth()
    ) {
        androidx.compose.material3.SegmentedButton(
            selectedIndex = AppTheme.values().indexOf(selected),
            onClick = { index -> onChange(AppTheme.values()[index]) },
            modifier = Modifier.fillMaxWidth(),
            singleChoice = true
        ) {
            AppTheme.values().forEach { theme ->
                androidx.compose.material3.SegmentedButtonItem(
                    label = { Text(theme.name, fontSize = 12.sp) }
                )
            }
        }
    }
}

@Composable
fun LanguageSelector(
    selected: String,
    onChange: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth()
    ) {
        androidx.compose.material3.SegmentedButton(
            selectedIndex = supportedLanguages.indexOf(selected),
            onClick = { index -> if (index >= 0 && index < supportedLanguages.size) onChange(supportedLanguages[index]) },
            modifier = Modifier.fillMaxWidth(),
            singleChoice = true
        ) {
            supportedLanguages.forEach { lang ->
                androidx.compose.material3.SegmentedButtonItem(
                    label = { Text(langNames[lang] ?: lang, fontSize = 12.sp) }
                )
            }
        }
    }
}

val supportedLanguages = listOf("en", "es", "fr", "de", "it", "pt", "ru", "zh", "ja", "ko")
val langNames = mapOf(
    "en" to "English",
    "es" to "Español",
    "fr" to "Français",
    "de" to "Deutsch",
    "it" to "Italiano",
    "pt" to "Português",
    "ru" to "Русский",
    "zh" to "中文",
    "ja" to "日本語",
    "ko" to "한국어"
)

@Composable
fun BackupFrequencySelector(
    selected: BackupFrequency,
    onChange: (BackupFrequency) -> Unit
) {
    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth()
    ) {
        androidx.compose.material3.SegmentedButton(
            selectedIndex = BackupFrequency.values().indexOf(selected),
            onClick = { index -> onChange(BackupFrequency.values()[index]) },
            modifier = Modifier.fillMaxWidth(),
            singleChoice = true
        ) {
            BackupFrequency.values().forEach { freq ->
                androidx.compose.material3.SegmentedButtonItem(
                    label = { Text(freq.name, fontSize = 12.sp) }
                )
            }
        }
    }
}

// Dialogs

@Composable
fun ClearCacheDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isVisible: Boolean
) {
    if (!isVisible) return

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Clear Cache") },
        text = { Text("This will remove all cached cover images and temporary files. Your books and reading progress will not be affected.") },
        confirmButton = {
            FilledButton(
                onClick = onConfirm,
                colors = androidx.compose.material3.ButtonDefaults.filledButtonColors(
                    containerColor = EpubReaderTheme.colorScheme.error
                )
            ) { Text("Clear Cache") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun ExportBackupDialog(
    onExport: () -> Unit,
    onCancel: () -> Unit,
    isVisible: Boolean
) {
    if (!isVisible) return

    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Export Library") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .width(300.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Export all your books, reading progress, annotations, bookmarks, and settings to a single backup file.")
                Text("The backup will be saved to your Downloads folder.", fontSize = 13.sp, color = EpubReaderTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            FilledButton(onClick = onExport) { Text("Export") }
        },
        dismissButton = {
            OutlinedButton(onClick = onCancel) { Text("Cancel") }
        }
    )
}

@Composable
fun ImportBackupDialog(
    onImport: () -> Unit,
    onCancel: () -> Unit,
    isVisible: Boolean
) {
    if (!isVisible) return

    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Import Library") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .width(300.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Import a previously exported library backup. This will restore all books, progress, annotations, bookmarks, and settings.")
                Text("Note: This will overwrite your current library data.", fontSize = 13.sp, color = EpubReaderTheme.colorScheme.error)
            }
        },
        confirmButton = {
            FilledButton(
                onClick = onImport,
                colors = androidx.compose.material3.ButtonDefaults.filledButtonColors(
                    containerColor = EpubReaderTheme.colorScheme.warning
                )
            ) { Text("Import") }
        },
        dismissButton = {
            OutlinedButton(onClick = onCancel) { Text("Cancel") }
        }
    )
}

@Composable
fun LicensesDialog(
    onDismiss: () -> Unit,
    isVisible: Boolean
) {
    if (!isVisible) return

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Open Source Licenses") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .width(300.dp)
                    .height(400.dp)
                    .padding(16.dp)
            ) {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    licenseEntry("Jetpack Compose", "Apache 2.0", "Google LLC")
                    licenseEntry("Room Database", "Apache 2.0", "Google LLC")
                    licenseEntry("Hilt", "Apache 2.0", "Google LLC")
                    licenseEntry("Coil", "Apache 2.0", "Instacart")
                    licenseEntry("Kotlinx Serialization", "Apache 2.0", "JetBrains")
                    licenseEntry("Kotlinx Coroutines", "Apache 2.0", "JetBrains")
                    licenseEntry("Kotlinx Datetime", "Apache 2.0", "JetBrains")
                    licenseEntry("OkHttp", "Apache 2.0", "Square Inc.")
                    licenseEntry("Okio", "Apache 2.0", "Square Inc.")
                    licenseEntry("Material Icons", "Apache 2.0", "Google LLC")
                }
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun licenseEntry(name: String, license: String, author: String) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(name, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Text("$license - $author", fontSize = 12.sp, color = EpubReaderTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun PrivacyPolicyDialog(
    onDismiss: () -> Unit,
    isVisible: Boolean
) {
    if (!isVisible) return

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Privacy Policy") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .width(300.dp)
                    .height(400.dp)
                    .padding(16.dp)
            ) {
                Text(
                    text = """
                        EpubReader Privacy Policy

                        Data Collection:
                        • We do not collect any personal data
                        • No analytics by default (opt-in available)
                        • No crash reporting by default (opt-in available)
                        • All data stored locally on your device

                        Local Storage:
                        • Books and reading progress
                        • Annotations and bookmarks
                        • App settings and preferences
                        • Backup files (user-initiated)

                        Your Rights:
                        • Export all data anytime
                        • Delete all data anytime
                        • No account required

                        Third-party:
                        • No third-party tracking
                        • No advertisements
                        • Open source libraries only

                        Contact: privacy@epubreader.example.com
                    """.trimIndent(),
                    fontSize = 13.sp,
                    lineHeight = 20.sp
                )
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun RateAppDialog(
    onRate: () -> Unit,
    onLater: () -> Unit,
    onNever: () -> Unit,
    isVisible: Boolean
) {
    if (!isVisible) return

    AlertDialog(
        onDismissRequest = onLater,
        title = { Text("Enjoying EpubReader?") },
        text = { Text("If you like the app, please consider leaving a rating on the Play Store. It helps us improve and reach more readers!") },
        confirmButton = {
            FilledButton(onClick = onRate) { Text("Rate Now") }
        },
        dismissButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = onLater, modifier = Modifier.weight(1f)) { Text("Later") }
                androidx.compose.material3.TextButton(onClick = onNever) { Text("Never") }
            }
        }
    )
}