package com.epubreader.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.haptics.HapticFeedbackType
import androidx.compose.foundation.haptics.LocalHapticFeedback
import androidx.compose.foundation.haptics.performHaptic
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetDefaults
import androidx.compose.material3.ModalBottomSheetValue
import androidx.compose.material3.ScrimProps
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.epubreader.core.domain.EpubChapter
import com.epubreader.ui.theme.EpubReaderTheme
import androidx.compose.ui.platform.LocalContext

@OptIn androidx.compose.material3.ExperimentalMaterial3Api::class
@Composable
fun ChapterListBottomSheet(
    chapters: List<EpubChapter>,
    currentIndex: Int,
    onChapterClick: (Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val sheetState = androidx.compose.material3.rememberModalBottomSheetState(
        initialValue = ModalBottomSheetValue.Hidden
    )
    val filterQuery by remember { mutableStateOf("") }
    val expandedChapters by remember { mutableStateOf<MutableSet<String>>(mutableSetOf()) }

    val filteredChapters = chapters.filter {
        filterQuery.isBlank() || it.title.lowercase().contains(filterQuery.lowercase())
    }

    ModalBottomSheet(
        sheetState = sheetState,
        modifier = modifier,
        scrimProps = ScrimProps(
            dismissOnBackPress = true,
            dismissOnSemiExpandedPress = true,
            scrimColor = Color.Black.copy(alpha = 0.35f)
        ),
        sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        sheetBackgroundColor = EpubReaderTheme.ColorScheme.surface,
        sheetElevation = ModalBottomSheetDefaults.SheetElevation(
            collapsed = 8.dp,
            halfExpanded = 8.dp,
            expanded = 8.dp
        ),
        sheetContent = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, top = 20.dp, bottom = 40.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Chapters",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = EpubReaderTheme.ColorScheme.onSurface
                    )
                    IconButton(
                        onClick = {
                            sheetState.hide()
                            haptic.performHaptic(HapticFeedbackType.Click)
                        }
                    ) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.Close,
                            contentDescription = "Close",
                            tint = EpubReaderTheme.ColorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                TextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    label = { Text("Search chapters") },
                    leadingIcon = {
                        Icon(androidx.compose.material.icons.Icons.Default.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (filterQuery.isNotBlank()) {
                            IconButton(onClick = { filterQuery = "" }) {
                                Icon(
                                    imageVector = androidx.compose.material.icons.Icons.Default.Clear,
                                    contentDescription = "Clear search",
                                    tint = EpubReaderTheme.ColorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(24.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    itemsIndexed(filteredChapters) { globalIndex, chapter ->
                        val isCurrent = globalIndex == currentIndex
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onChapterClick(globalIndex)
                                    sheetState.hide()
                                    haptic.performHaptic(HapticFeedbackType.SelectionStart)
                                }
                        ) {
                            ChapterListItem(
                                chapter = chapter,
                                globalIndex = globalIndex,
                                currentIndex = currentIndex,
                                isCurrent = isCurrent,
                                expandedChapters = expandedChapters,
                                onToggleExpand = { chapterId ->
                                    if (expandedChapters.contains(chapterId)) {
                                        expandedChapters.remove(chapterId)
                                    } else {
                                        expandedChapters.add(chapterId)
                                    }
                                    haptic.performHaptic(HapticFeedbackType.VirtualKey)
                                }
                            )

                            if (expandedChapters.contains(chapter.id) && chapter.subChapters.isNotEmpty()) {
                                for (subChapter in chapter.subChapters) {
                                    ChapterListItem(
                                        chapter = subChapter,
                                        globalIndex = globalIndex,
                                        currentIndex = currentIndex,
                                        isCurrent = false,
                                        indentLevel = 1,
                                        expandedChapters = expandedChapters,
                                        onToggleExpand = {}
                                    )
                                }
                            }
                        }
                    }
                }

                LaunchedEffect(Unit) {
                    sheetState.show()
                }
                LaunchedEffect(sheetState.currentValue) {
                    if (sheetState.currentValue == ModalBottomSheetValue.Hidden) {
                        onDismiss()
                    }
                }
            }
        }
    )
}

@Composable
private fun ChapterListItem(
    chapter: EpubChapter,
    globalIndex: Int,
    currentIndex: Int,
    isCurrent: Boolean,
    indentLevel: Int = 0,
    expandedChapters: MutableSet<String>,
    onToggleExpand: (String) -> Unit
) {
    val hasSubChapters = chapter.subChapters.isNotEmpty()
    val isExpanded = expandedChapters.contains(chapter.id)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isCurrent) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(EpubReaderTheme.ColorScheme.primary)
                    .clip(androidx.compose.foundation.shape.CircleShape)
            )
        } else {
            Spacer(modifier = Modifier.size(10.dp))
        }

        if (hasSubChapters) {
            IconButton(onClick = { onToggleExpand(chapter.id) }) {
                Icon(
                    imageVector = if (isExpanded)
                        androidx.compose.material.icons.Icons.Default.ExpandLess
                    else
                        androidx.compose.material.icons.Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse" else "Expand",
                    tint = EpubReaderTheme.ColorScheme.onSurfaceVariant
                )
            }
        } else {
            Spacer(modifier = Modifier.width(32.dp))
        }

        Column(
            modifier = Modifier.weight(1f).padding(vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = chapter.title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                fontSize = 15.sp,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                color = if (isCurrent)
                    EpubReaderTheme.ColorScheme.primary
                else
                    EpubReaderTheme.ColorScheme.onSurface
            )
            Text(
                text = "${chapter.estimatedReadingTimeMinutes} min read · ${chapter.wordCount} words",
                fontSize = 12.sp,
                color = EpubReaderTheme.ColorScheme.onSurfaceVariant
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { /* handled by parent */ }) {
                Icon(
                    imageVector = androidx.compose.material.icons.Icons.Default.BookmarkAdd,
                    contentDescription = "Bookmark chapter",
                    tint = EpubReaderTheme.ColorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = { /* handled by parent */ }) {
                Icon(
                    imageVector = androidx.compose.material.icons.Icons.Default.EditNote,
                    contentDescription = "Annotate chapter",
                    tint = EpubReaderTheme.ColorScheme.onSurfaceVariant
                )
            }
        }
    }
}
