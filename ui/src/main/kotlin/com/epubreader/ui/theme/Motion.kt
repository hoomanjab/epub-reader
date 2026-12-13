package com.epubreader.ui.theme.motion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateFloatAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawArc
import androidx.compose.ui.graphics.drawscope.drawText
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import com.epubreader.core.domain.PageTurnAnimation

/** ---------- Motion constants (Material 3 motion system) ---------- */

object ReaderMotion {
    /** Durations */
    val DurationXs = 60.milliseconds      // haptic / micro interactions
    val DurationS = 180.milliseconds      // toggles, chips
    val DurationM = 320.milliseconds      // bottom sheets, dialogs
    val DurationL = 520.milliseconds      // page turns, shared element
    val DurationPage = 750.milliseconds   // chapter transitions

    /** Easings */
    val EasingStandard = FastOutSlowInEasing
    val EasingDecelerate = LinearOutSlowInEasing
    val EasingAccelerate = FastOutLinearInEasing
    val EasingBounce = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1.0f)
    val EasingExpressive = CubicBezierEasing(0.28f, -0.13f, 0.26f, 1.39f)

    /** Springs */
    val SpringGentle = spring(dampingRatio = 0.2, stiffness = 300.0)
    val SpringSnappy = spring(dampingRatio = 0.5, stiffness = 500.0)
    val SpringPlayful = spring(dampingRatio = 0.05, stiffness = 600.0)
}

/** ---------- Shimmer loading ---------- */

/**
 * A shimmering placeholder rect with an infinite gradient sweep.
 * Use while content loads to imply "something is arriving".
 */
@Composable
fun ShimmerRect(
    modifier: Modifier = Modifier,
    height: Dp = 16.dp,
    borderRadius: Dp = 8.dp
) {
    val infiniteTransition = rememberInfiniteTransition()
    val shift by infiniteTransition.animateFloat(
        initialValue = -1.2f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, delayMillis = 400, easing = ReaderMotion.EasingStandard),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart
        )
    )

    val baseColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val highlightColor = MaterialTheme.colorScheme.surfaceContainer
    val shimmerBrush = Brush.linearGradient(
        colors = listOf(baseColor, highlightColor, baseColor),
        start = Offset(x = shift - 0.2f, y = 0f),
        end = Offset(x = shift + 0.2f, y = 0f)
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(borderRadius))
            .background(shimmerBrush),
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent,
            contentColor = Color.Transparent
        ),
        elevation = 0.dp
    ) {
        Box(modifier = Modifier.fillMaxSize())
    }
}

/**
 * Vertical list of shimmer lines mimicking a book card skeleton.
 */
@Composable
fun ShimmerBookCard(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(2f / 3f)
    ) {
        ShimmerRect(modifier = Modifier.fillMaxWidth().height(210.dp), borderRadius = 12.dp)
        Spacer(modifier = Modifier.size(12.dp))
        ShimmerRect(modifier = Modifier.fillMaxWidth(0.9f).height(18.dp), borderRadius = 4.dp)
        Spacer(modifier = Modifier.size(8.dp))
        ShimmerRect(modifier = Modifier.fillMaxWidth(0.65f).height(14.dp), borderRadius = 4.dp)
        Spacer(modifier = Modifier.size(8.dp))
        ShimmerRect(modifier = Modifier.fillMaxWidth(0.5f).height(12.dp), borderRadius = 4.dp)
    }
}

/** ---------- Determinate progress ring ---------- */

/**
 * Circular reading-progress ring with smooth interpolation and centered % label.
 */
@Composable
fun ReadingProgressRing(
    progress: Float,
    size: Dp = 64.dp,
    strokeWidth: Dp = 5.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.outlineVariant,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 800, easing = ReaderMotion.EasingStandard),
        label = "readingProgress"
    )
    val percent = (animatedProgress * 100).roundToInt()

    androidx.compose.foundation.layout.Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = size.center
            val radius = (min(size.width, size.height) - strokeWidth.toPx()) / 2f

            drawArc(
                color = trackColor,
                startAngle = 270f,
                sweepAngle = 360f,
                useCenter = false,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            )
            val sweep = animatedProgress * 360f
            if (sweep > 0f) {
                drawArc(
                    color = color,
                    startAngle = 270f,
                    sweepAngle = sweep,
                    useCenter = false,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
                )
            }
        }
        Text(
            text = "$percent%",
            style = TextStyle(
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            ),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
    }
}

/** ---------- Chapter/page transitions ---------- */

/**
 * Animated chapter navigation: Slide, Curl (scale simulation), Fade, None.
 */
@Composable
fun <T> ChapterTransition(
    targetState: T,
    animation: PageTurnAnimation = PageTurnAnimation.Slide,
    modifier: Modifier = Modifier.fillMaxSize(),
    content: @Composable (T) -> Unit
) {
    AnimatedContent(
        targetState = targetState,
        key = targetState,
        modifier = modifier,
        contentLabel = "Chapter content",
        transitionSpec = {
            when (animation) {
                PageTurnAnimation.None -> {}
                PageTurnAnimation.Fade -> {
                    fadeIn(animationSpec = tween(ReaderMotion.DurationM, easing = ReaderMotion.EasingStandard)) {
                        fadeOut(animationSpec = tween(ReaderMotion.DurationS, easing = ReaderMotion.EasingDecelerate))
                    }
                }
                PageTurnAnimation.Slide -> {
                    slideInVertically(
                        animationSpec = tween(ReaderMotion.DurationPage, easing = ReaderMotion.EasingDecelerate),
                        initialOffsetY = { size -> size.height },
                        targetOffsetY = { size -> -size.height }
                    ) {
                        slideOutVertically(
                            animationSpec = tween(ReaderMotion.DurationS, easing = ReaderMotion.EasingAccelerate),
                            targetOffsetY = { size -> -size.height }
                        )
                    }
                }
                PageTurnAnimation.Curl -> {
                    scaleIn(
                        animationSpec = tween(ReaderMotion.DurationL, easing = ReaderMotion.SpringSnappy),
                        initialScale = 0.94f
                    ) {
                        scaleOut(
                            animationSpec = tween(ReaderMotion.DurationS, easing = ReaderMotion.EasingAccelerate),
                            targetScale = 0.94f
                        )
                    }
                }
            }
        }
    ) { page ->
        content(page)
    }
}
