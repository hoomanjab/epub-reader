package com.epubreader.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Alignment
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.epubreader.ui.theme.EpubReaderTheme
import com.epubreader.ui.theme.motion.ReaderMotion
import androidx.compose.foundation.haptics.HapticFeedbackType
import androidx.compose.foundation.haptics.LocalHapticFeedback
import androidx.compose.foundation.haptics.performHaptic
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures

/** Consolidated toolbar actions for cleaner API */
sealed interface ToolbarAction {
    data class OnBackClick : ToolbarAction
    data class OnToggleToolbar : ToolbarAction
    data class OnChapterListClick : ToolbarAction
    data class OnSettingsClick : ToolbarAction
    data class OnBookmarkClick : ToolbarAction
    data class OnNightModeClick : ToolbarAction
    data class OnShareClick : ToolbarAction
    data class OnTtsClick : ToolbarAction
    data class OnSearchClick : ToolbarAction
    data class OnAddAnnotationClick : ToolbarAction
    data class OnSaveQuoteClick : ToolbarAction
}

@Composable
fun ReaderToolbar(
    show: Boolean,
    onAction: (ToolbarAction) -> Unit,
    title: String,
    author: String,
    progress: Float = 0f,
    currentChapter: Int = 1,
    totalChapters: Int = 1,
    isBookmarked: Boolean = false,
    isNightMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var overflowExpanded by remember { mutableStateOf(false) }

    val click = {
        onAction(ToolbarAction.OnToggleToolbar)
        haptic.performHaptic(HapticFeedbackType.Click)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
    ) {
        AnimatedVisibility(
            visible = show,
            modifier = Modifier.fillMaxWidth(),
            enter = fadeIn(animationSpec = tween(ReaderMotion.DurationS))
                + slideInVertically(
                    initialOffsetY = { size -> -size.height },
                    animationSpec = spring(dampingRatio = 0.2f, stiffness = 500f)
                ),
            exit = fadeOut(animationSpec = tween(ReaderMotion.DurationS))
                + slideOutVertically(
                    targetOffsetY = { size -> -size.height },
                    animationSpec = tween(ReaderMotion.DurationS)
                )
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                TopAppBar(
                    modifier = Modifier.fillMaxWidth(),
                    title = {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = title,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.TextOverflow.Ellipsis,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = EpubReaderTheme.ColorScheme.onSurface
                            )
                            Text(
                                text = author,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.TextOverflow.Ellipsis,
                                fontSize = 12.sp,
                                color = EpubReaderTheme.ColorScheme.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { onAction(ToolbarAction.OnBackClick); haptic.performHaptic(HapticFeedbackType.Click) }) {
                            Icon(
                                imageVector = androidx.compose.material.icons.Icons.Default.ArrowBack,
                                contentDescription = "Back",
                                tint = EpubReaderTheme.ColorScheme.onSurface
                            )
                        }
                    },
                    actions = {
                        Row(
                            modifier = Modifier.padding(end = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Chapter $currentChapter of $totalChapters",
                                fontSize = 12.sp,
                                color = EpubReaderTheme.ColorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(end = 8.dp)
                            )

                            IconButton(onClick = { onAction(ToolbarAction.OnBookmarkClick); haptic.performHaptic(HapticFeedbackType.Click) }) {
                                Icon(
                                    imageVector = if (isBookmarked)
                                        androidx.compose.material.icons.Icons.Default.Bookmark
                                    else
                                        androidx.compose.material.icons.Icons.Default.BookmarkAdd,
                                    contentDescription = if (isBookmarked) "Bookmarked" else "Add bookmark",
                                    tint = if (isBookmarked)
                                        EpubReaderTheme.ColorScheme.secondary
                                    else
                                        EpubReaderTheme.ColorScheme.onSurface
                                )
                            }

                            IconButton(onClick = { onAction(ToolbarAction.OnNightModeClick); haptic.performHaptic(HapticFeedbackType.Click) }) {
                                Icon(
                                    imageVector = if (isNightMode)
                                        androidx.compose.material.icons.Icons.Default.WbSunny
                                    else
                                        androidx.compose.material.icons.Icons.Default.NightlightRound,
                                    contentDescription = if (isNightMode) "Light mode" else "Dark mode",
                                    tint = EpubReaderTheme.ColorScheme.onSurface
                                )
                            }

                            IconButton(onClick = { onAction(ToolbarAction.OnChapterListClick); haptic.performHaptic(HapticFeedbackType.Click) }) {
                                Icon(
                                    imageVector = androidx.compose.material.icons.Icons.Default.MenuBook,
                                    contentDescription = "Chapter list",
                                    tint = EpubReaderTheme.ColorScheme.onSurface
                                )
                            }

                            IconButton(onClick = { onAction(ToolbarAction.OnSettingsClick); haptic.performHaptic(HapticFeedbackType.Click) }) {
                                Icon(
                                    imageVector = androidx.compose.material.icons.Icons.Default.Settings,
                                    contentDescription = "Settings",
                                    tint = EpubReaderTheme.ColorScheme.onSurface
                                )
                            }

                            overflowMenu(overflowExpanded) { overflowExpanded = it }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = EpubReaderTheme.ColorScheme.surface.copy(alpha = 0.92f),
                        titleContentColor = EpubReaderTheme.ColorScheme.onSurface,
                        navigationIconContentColor = EpubReaderTheme.ColorScheme.onSurface,
                        actionIconContentColor = EpubReaderTheme.ColorScheme.onSurface
                    )
                )

                if (progress > 0f) {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width("${progress.coerceIn(0f, 1f) * 100}%")
                                .fillMaxHeight()
                                .background(EpubReaderTheme.ColorScheme.primary)
                        )
                    }
                }
            }

            if (overflowExpanded) {
                DropdownMenu(
                    expanded = true,
                    onDismissRequest = { overflowExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Add annotation") },
                        leadingIcon = { Icon(androidx.compose.material.icons.Icons.Default.EditNote, contentDescription = null) },
                        onClick = { onAction(ToolbarAction.OnAddAnnotationClick); overflowExpanded = false; haptic.performHaptic(HapticFeedbackType.Click) }
                    )
                    DropdownMenuItem(
                        text = { Text("Save Quote") },
                        leadingIcon = { Icon(androidx.compose.material.icons.Icons.Default.FormatQuote, contentDescription = null) },
                        onClick = { onAction(ToolbarAction.OnSaveQuoteClick); overflowExpanded = false; haptic.performHaptic(HapticFeedbackType.Click) }
                    )
                    DropdownMenuItem(
                        text = { Text("Share") },
                        leadingIcon = { Icon(androidx.compose.material.icons.Icons.Default.Share, contentDescription = null) },
                        onClick = { onAction(ToolbarAction.OnShareClick); overflowExpanded = false; haptic.performHaptic(HapticFeedbackType.Click) }
                    )
                    DropdownMenuItem(
                        text = { Text("Read aloud (TTS)") },
                        leadingIcon = { Icon(androidx.compose.material.icons.Icons.Default.TextToSpeech, contentDescription = null) },
                        onClick = { onAction(ToolbarAction.OnTtsClick); overflowExpanded = false; haptic.performHaptic(HapticFeedbackType.Click) }
                    )
                    DropdownMenuItem(
                        text = { Text("Search in book") },
                        leadingIcon = { Icon(androidx.compose.material.icons.Icons.Default.Search, contentDescription = null) },
                        onClick = { onAction(ToolbarAction.OnSearchClick); overflowExpanded = false; haptic.performHaptic(HapticFeedbackType.Click) }
                    )
                }
            }
        }

        Box(
            modifier = Modifier.fillMaxWidth().clickable(onClick = click)
        )
    }
}

@Composable
private fun overflowMenu(
    expanded: Boolean,
    onExpandChange: (Boolean) -> Unit
) {
    IconButton(onClick = { onExpandChange(!expanded) }) {
        Icon(
            imageVector = androidx.compose.material.icons.Icons.Default.MoreVert,
            contentDescription = "More options",
            tint = EpubReaderTheme.ColorScheme.onSurface
        )
    }
}

/**
 * Transparent full-bleed scrim that dims the reader when an overlay is open.
 */
@Composable
fun ReaderScrim(
    alpha: Float,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = alpha.coerceIn(0f, 1f)))
            .clickable(onClick = onClick)
    )
}
