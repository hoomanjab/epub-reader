package com.epubreader.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.ProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.transform.RoundedCornersTransformation
import com.epubreader.core.domain.Book
import com.epubreader.ui.theme.EpubReaderTheme
import java.text.NumberFormat

@Composable
fun BookCoverCard(
    book: Book,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val aspectRatio = 2f / 3f
    val progress = book.readingProgress
    val showProgress by remember { mutableStateOf(progress > 0f && progress < 1f) }

    Card(
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clip(RoundedCornerShape(12.dp)),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface,
            contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // Cover image
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
            ) {
                book.coverImagePath?.let { path ->
                    AsyncImage(
                        model = coil.request.ImageRequest.Builder(LocalContext.current).data(path).build(),
                        contentDescription = "Cover for ${book.title}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        error = { drawErrorIndicator() },
                        placeholder = { drawPlaceholder() }
                    )
                } ?: drawPlaceholder()
                
                // Subtle progress overlay when reading
                if (showProgress) {
                    val progressAlpha by animateFloatAsState(
                        targetValue = 0.3f,
                        animationSpec = tween(200)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = progressAlpha)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "${(progress * 100).toInt()}%",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                
                // Favorite indicator - subtle and in corner
                if (book.isFavorite) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp),
                        contentAlignment = Alignment.TopEnd
                    ) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.Favorite,
                            contentDescription = "Favorite",
                            tint = androidx.compose.material3.MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Book info with better typography hierarchy
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, bottom = 8.dp)
            ) {
                Text(
                    text = book.title,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.TextOverflow.Ellipsis,
                    fontSize = 14.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = book.author,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.TextOverflow.Ellipsis,
                    fontSize = 12.sp,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (book.pageCount > 0) {
                    Text(
                        text = "${NumberFormat.getInstance().format(book.pageCount)} pages",
                        fontSize = 11.sp,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}

@Composable
private fun drawPlaceholder() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            Icon(
                imageVector = androidx.compose.material.icons.Icons.Default.MenuBook,
                contentDescription = "Book placeholder",
                tint = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(48.dp)
            )
        }
}

@Composable
private fun drawErrorIndicator() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.material3.MaterialTheme.colorScheme.errorContainer)
        ) {
            Icon(
                imageVector = androidx.compose.material.icons.Icons.Default.ErrorOutline,
                contentDescription = "Error loading cover",
                tint = androidx.compose.material3.MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(48.dp)
            )
        }
}
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                "${(progress * 100).toInt()}%",
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                            )
                        }
                    }
                }

                // Favorite indicator
                if (book.isFavorite) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        contentAlignment = Alignment.TopEnd
                    ) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.Favorite,
                            contentDescription = "Favorite",
                            tint = androidx.compose.material3.MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Book info
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, bottom = 8.dp)
            ) {
                Text(
                    text = book.title,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.TextOverflow.Ellipsis,
                    fontSize = 14.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Medium
                )
                Text(
                    text = book.author,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.TextOverflow.Ellipsis,
                    fontSize = 12.sp,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (book.pageCount > 0) {
                    Text(
                        text = "${NumberFormat.getInstance().format(book.pageCount)} pages",
                        fontSize = 11.sp,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}

@Composable
private fun drawPlaceholder() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerHighest)
    ) {
        Icon(
            imageVector = androidx.compose.material.icons.Icons.Default.MenuBook,
            contentDescription = "Book placeholder",
            tint = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(48.dp)
        )
    }
}

@Composable
private fun drawErrorIndicator() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.material3.MaterialTheme.colorScheme.errorContainer)
    ) {
        Icon(
            imageVector = androidx.compose.material.icons.Icons.Default.ErrorOutline,
            contentDescription = "Error loading cover",
            tint = androidx.compose.material3.MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.size(48.dp)
        )
    }
}

// Need LocalContext import
import androidx.compose.ui.platform.LocalContext

@Composable
fun EmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(64.dp)
        )
        androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(16.dp))
        Text(
            text = title,
            fontSize = 20.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
        )
        androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(8.dp))
        Text(
            text = subtitle,
            fontSize = 14.sp,
            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.TextAlign.Center
        )
        actionText?.let { text ->
            onAction?.let { action ->
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(24.dp))
                androidx.compose.material3.FilledButton(onClick = action) {
                    Text(text)
                }
            }
        }
    }
}

@Composable
fun FilterBottomSheet(
    filter: LibraryFilter,
    show: Boolean,
    onFilterChange: (LibraryFilter) -> Unit,
    onDismiss: () -> Unit
) {
    // Implementation for filter bottom sheet
    val sheetState = rememberModalBottomSheetState(initialValue = ModalBottomSheetValue.Hidden)

    androidx.compose.material3.ModalBottomSheet(
        sheetState = sheetState,
        sheetContent = {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Filter & Sort", style = androidx.compose.material3.MaterialTheme.typography.titleLarge)
                
                // Search field
                androidx.compose.material3.TextField(
                    value = filter.query,
                    onValueChange = { onFilterChange(filter.copy(query = it)) },
                    label = { Text("Search") },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(androidx.compose.material.icons.Icons.Default.Search, contentDescription = null) }
                )

                // Sort options
                Text("Sort by", style = androidx.compose.material3.MaterialTheme.typography.titleMedium)
                androidx.compose.material3.SegmentedButton(
                    selectedIndex = SortBy.values().indexOf(filter.sortBy),
                    onClick = { index -> onFilterChange(filter.copy(sortBy = SortBy.values()[index])) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SortBy.values().forEach { sortBy ->
                        androidx.compose.material3.SegmentedButtonItem(
                            label = { Text(sortBy.name) }
                        )
                    }
                }

                // Filter toggles
                androidx.compose.material3.Switch(
                    checked = filter.favoritesOnly,
                    onCheckedChange = { onFilterChange(filter.copy(favoritesOnly = it)) },
                    label = { Text("Favorites only") }
                )

                androidx.compose.material3.FilledButton(
                    onClick = { onDismiss() },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Apply") }

                LaunchedEffect(show) {
                    if (show) sheetState.show()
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

import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonItem
import androidx.compose.material3.Switch
import androidx.compose.material3.TextField
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.material.icons.Icons