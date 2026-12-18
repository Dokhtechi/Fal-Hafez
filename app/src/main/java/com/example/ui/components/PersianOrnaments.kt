package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.FalTheme

/**
 * Modern Persian Tazhib-inspired geometric rosette divider with fading gradient hairlines
 * and dual-tone diamond star medallion. Dynamically adapts to container width.
 */
@Composable
fun PersianOrnamentalDivider(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.secondary,
    accentColor: Color = MaterialTheme.colorScheme.tertiary,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(20.dp),
    ) {
        val cy = size.height / 2f
        val cx = size.width / 2f
        val lineStroke = 1.1.dp.toPx()
        val outerDiamond = 7.dp.toPx()
        val innerDiamond = 3.6.dp.toPx()
        val smallDotOffset = 18.dp.toPx()
        val lineGap = 28.dp.toPx()

        if (size.width > lineGap * 2.6f) {
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, color.copy(alpha = 0.55f)),
                    startX = 0f,
                    endX = cx - lineGap,
                ),
                start = Offset(0f, cy),
                end = Offset(cx - lineGap, cy),
                strokeWidth = lineStroke,
            )
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(color.copy(alpha = 0.55f), Color.Transparent),
                    startX = cx + lineGap,
                    endX = size.width,
                ),
                start = Offset(cx + lineGap, cy),
                end = Offset(size.width, cy),
                strokeWidth = lineStroke,
            )
        }

        // Flanking accent dots
        drawCircle(
            color = accentColor.copy(alpha = 0.85f),
            radius = 2.1.dp.toPx(),
            center = Offset(cx - smallDotOffset, cy),
        )
        drawCircle(
            color = accentColor.copy(alpha = 0.85f),
            radius = 2.1.dp.toPx(),
            center = Offset(cx + smallDotOffset, cy),
        )

        // Central layered Shamsa diamond
        val outerPath = Path().apply {
            moveTo(cx, cy - outerDiamond)
            lineTo(cx + outerDiamond, cy)
            lineTo(cx, cy + outerDiamond)
            lineTo(cx - outerDiamond, cy)
            close()
        }
        drawPath(
            path = outerPath,
            color = color.copy(alpha = 0.85f),
            style = Stroke(width = 1.3.dp.toPx()),
        )

        val innerPath = Path().apply {
            moveTo(cx, cy - innerDiamond)
            lineTo(cx + innerDiamond, cy)
            lineTo(cx, cy + innerDiamond)
            lineTo(cx - innerDiamond, cy)
            close()
        }
        drawPath(
            path = innerPath,
            color = accentColor.copy(alpha = 0.9f),
        )
    }
}

/**
 * Tactile spring press-scale micro-interaction for buttons and interactive cards.
 */
fun Modifier.pressBounceScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.965f,
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "press_bounce_scale",
    )
    this.scale(scale)
}

/**
 * Subtle dual-radial atmospheric glow drawn behind screens without impacting scroll performance.
 */
fun Modifier.ambientPersianBackdrop(): Modifier = composed {
    val glowPrimary = FalTheme.extendedColors.ambientGlowPrimary
    val glowSecondary = FalTheme.extendedColors.ambientGlowSecondary
    this.drawBehind {
        if (size.width <= 0f || size.height <= 0f) return@drawBehind
        if (glowPrimary == Color.Transparent && glowSecondary == Color.Transparent) return@drawBehind
        val topRadius = size.width * 0.85f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glowPrimary, Color.Transparent),
                center = Offset(size.width * 0.85f, size.height * 0.06f),
                radius = topRadius,
            ),
            radius = topRadius,
            center = Offset(size.width * 0.85f, size.height * 0.06f),
        )
        val bottomRadius = size.width * 0.78f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glowSecondary, Color.Transparent),
                center = Offset(size.width * 0.12f, size.height * 0.78f),
                radius = bottomRadius,
            ),
            radius = bottomRadius,
            center = Offset(size.width * 0.12f, size.height * 0.78f),
        )
    }
}

/**
 * Modern gradient Call-To-Action button with spring press feedback and guaranteed >= 48dp touch target.
 */
@Composable
fun GradientPrimaryButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    minHeight: Dp = 56.dp,
    shape: Shape = RoundedCornerShape(20.dp),
    gradientColors: List<Color> = listOf(
        FalTheme.extendedColors.ctaGradientStart,
        FalTheme.extendedColors.ctaGradientEnd,
    ),
    contentColor: Color = FalTheme.extendedColors.onCtaGradient,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
) {
    val interactionSource = remember { MutableInteractionSource() }
    val activeColors = if (enabled) {
        gradientColors
    } else {
        listOf(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.surfaceVariant,
        )
    }
    val activeContentColor = if (enabled) {
        contentColor
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .pressBounceScale(interactionSource)
            .clip(shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = shape,
            color = Color.Transparent,
            shadowElevation = if (enabled) 5.dp else 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(activeColors))
                    .padding(contentPadding),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = activeContentColor,
                        modifier = Modifier.size(19.dp),
                    )
                    Text(
                        text = text,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                        color = activeContentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
