package com.epubreader.ui.component

import androidx.compose.foundation.haptics.HapticFeedbackType
import androidx.compose.foundation.haptics.LocalHapticFeedback
import androidx.compose.foundation.haptics.performHaptic
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetDefaults
import androidx.compose.material3.ModalBottomSheetValue
import androidx.compose.material3.ScrimProps
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.epubreader.core.domain.ReadingSettings
import com.epubreader.core.domain.ReadingTheme
import com.epubreader.ui.theme.EpubReaderTheme
import androidx.compose.ui.text.font.FontWeight
import kotlin.ranges.FloatingPointRange
import kotlin.math.roundToInt
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadingSettingsBottomSheet(
    settings: ReadingSettings,
    onSettingsChange: (ReadingSettings) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val sheetState = androidx.compose.material3.rememberModalBottomSheetState(
        initialValue = ModalBottomSheetValue.Hidden
    )

    var fontSize by remember { mutableStateOf(settings.fontSize.toFloat()) }
    var lineHeight by remember { mutableStateOf(settings.lineHeight) }
    var marginHorizontal by remember { mutableStateOf(settings.marginHorizontal.toFloat()) }

    LaunchedEffect(settings) {
        fontSize = settings.fontSize.toFloat()
        lineHeight = settings.lineHeight
        marginHorizontal = settings.marginHorizontal.toFloat()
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
                        text = "Reading settings",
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

                Spacer(modifier = Modifier.height(24.dp))

                SliderSettingRow(
                    label = "Font size",
                    value = fontSize,
                    valueText = "${fontSize.roundToInt()} sp",
                    stepsCount = stepsCount(12f, 34f, 2f),
                    onValueChange = {
                        fontSize = it
                        haptic.performHaptic(HapticFeedbackType.Touch)
                        onSettingsChange(settings.copy(fontSize = it.roundToInt()))
                    },
                    valueRange = 12f..34f
                )

                SliderSettingRow(
                    label = "Line height",
                    value = lineHeight,
                    valueText = "${"%.1f".format(lineHeight)}",
                    stepsCount = stepsCount(1.0f, 2.4f, 0.1f),
                    onValueChange = {
                        lineHeight = it
                        haptic.performHaptic(HapticFeedbackType.Touch)
                        onSettingsChange(settings.copy(lineHeight = it))
                    },
                    valueRange = 1.0f..2.4f
                )

                SliderSettingRow(
                    label = "Margins",
                    value = marginHorizontal,
                    valueText = "${marginHorizontal.roundToInt()} dp",
                    stepsCount = stepsCount(12f, 40f, 2f),
                    onValueChange = {
                        marginHorizontal = it
                        haptic.performHaptic(HapticFeedbackType.Touch)
                        onSettingsChange(settings.copy(
                            marginHorizontal = it.roundToInt(),
                            marginVertical = max(8, (it * 0.75f).roundToInt())
                        ))
                    },
                    valueRange = 12f..40f
                )

                Spacer(modifier = Modifier.height(24.dp))
                Divider(modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(20.dp))

                SettingRow(
                    label = "Justify text",
                    trailing = {
                        Switch(
                            checked = settings.justifyText,
                            onCheckedChange = { checked ->
                                haptic.performHaptic(HapticFeedbackType.Click)
                                onSettingsChange(settings.copy(justifyText = checked))
                            }
                        )
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))

                SettingRow(
                    label = "Keep screen on",
                    trailing = {
                        Switch(
                            checked = settings.keepScreenOn,
                            onCheckedChange = { checked ->
                                haptic.performHaptic(HapticFeedbackType.Click)
                                onSettingsChange(settings.copy(keepScreenOn = checked))
                            }
                        )
                    }
                )

                LaunchedEffect(sheetState.currentValue) {
                    if (sheetState.currentValue == ModalBottomSheetValue.Hidden) {
                        onDismiss()
                    }
                }

                LaunchedEffect(Unit) {
                    sheetState.show()
                }
            }
        }
    )
}

@Composable
private fun SliderSettingRow(
    label: String,
    value: Float,
    valueText: String,
    stepsCount: Int,
    onValueChange: (Float) -> Unit,
    valueRange: FloatingPointRange
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = EpubReaderTheme.ColorScheme.onSurface
            )
            Text(
                text = valueText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = EpubReaderTheme.ColorScheme.primary
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = stepsCount,
            colors = SliderDefaults.colors(
                activeTrackColor = EpubReaderTheme.ColorScheme.primary,
                inactiveTrackColor = EpubReaderTheme.ColorScheme.outlineVariant,
                thumbColor = EpubReaderTheme.ColorScheme.primary
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SettingRow(
    label: String,
    trailing: @Composable () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            color = EpubReaderTheme.ColorScheme.onSurface
        )
        Spacer(modifier = Modifier.weight(1f))
        trailing()
    }
}

/** Number of discrete steps covering [min]..[max] with [step] granularity. */
private fun stepsCount(min: Float, max: Float, step: Float): Int =
    ((max - min) / step).roundToInt()
