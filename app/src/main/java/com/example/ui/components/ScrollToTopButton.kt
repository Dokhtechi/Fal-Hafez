package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import kotlinx.coroutines.launch

/**
 * Pure threshold calculation for showing the scroll-to-top button in a LazyColumn.
 */
fun shouldShowScrollToTop(
    firstVisibleItemIndex: Int,
    firstVisibleItemScrollOffset: Int,
    canScrollBackward: Boolean,
    minItemIndex: Int = 2,
    fallbackAtPrevIndexOffsetPx: Int = Int.MAX_VALUE,
): Boolean {
    if (!canScrollBackward) return false
    if (firstVisibleItemIndex >= minItemIndex) return true
    return minItemIndex > 0 &&
        firstVisibleItemIndex == minItemIndex - 1 &&
        firstVisibleItemScrollOffset >= fallbackAtPrevIndexOffsetPx
}

/**
 * Pure threshold calculation for showing the scroll-to-top button in a vertical ScrollState.
 */
fun shouldShowScrollToTopForOffset(
    scrollValuePx: Int,
    canScrollBackward: Boolean,
    minScrollOffsetPx: Int,
): Boolean = canScrollBackward && scrollValuePx >= minScrollOffsetPx

/**
 * Reusable scroll-to-top floating button bound directly to the screen's [LazyListState].
 */
@Composable
fun LazyScrollToTopButton(
    listState: LazyListState,
    modifier: Modifier = Modifier,
    minItemIndex: Int = 2,
    fallbackAtPrevIndexOffsetPx: Int = Int.MAX_VALUE,
    enabled: Boolean = true,
    testTag: String = "scroll_to_top_fab",
) {
    val scope = rememberCoroutineScope()
    val visible by remember(listState, minItemIndex, fallbackAtPrevIndexOffsetPx, enabled) {
        derivedStateOf {
            enabled && shouldShowScrollToTop(
                firstVisibleItemIndex = listState.firstVisibleItemIndex,
                firstVisibleItemScrollOffset = listState.firstVisibleItemScrollOffset,
                canScrollBackward = listState.canScrollBackward,
                minItemIndex = minItemIndex,
                fallbackAtPrevIndexOffsetPx = fallbackAtPrevIndexOffsetPx,
            )
        }
    }

    ScrollToTopButton(
        visible = visible,
        onClick = {
            scope.launch {
                if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) {
                    listState.animateScrollToItem(index = 0, scrollOffset = 0)
                }
            }
        },
        modifier = modifier,
        testTag = testTag,
    )
}

/**
 * Reusable scroll-to-top floating button bound directly to a vertical [ScrollState].
 */
@Composable
fun VerticalScrollToTopButton(
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
    minScrollOffsetPx: Int = 480,
    enabled: Boolean = true,
    testTag: String = "scroll_to_top_fab",
) {
    val scope = rememberCoroutineScope()
    val visible by remember(scrollState, minScrollOffsetPx, enabled) {
        derivedStateOf {
            enabled && shouldShowScrollToTopForOffset(
                scrollValuePx = scrollState.value,
                canScrollBackward = scrollState.canScrollBackward,
                minScrollOffsetPx = minScrollOffsetPx,
            )
        }
    }

    ScrollToTopButton(
        visible = visible,
        onClick = {
            scope.launch {
                if (scrollState.value > 0) {
                    scrollState.animateScrollTo(0)
                }
            }
        },
        modifier = modifier,
        testTag = testTag,
    )
}

@Composable
fun ScrollToTopButton(
    visible: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "scroll_to_top_fab",
) {
    val interactionSource = remember { MutableInteractionSource() }

    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(animationSpec = tween(durationMillis = 180)) +
            scaleIn(
                initialScale = 0.85f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            ),
        exit = fadeOut(animationSpec = tween(durationMillis = 140)) +
            scaleOut(targetScale = 0.85f, animationSpec = tween(durationMillis = 140)),
    ) {
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.34f)),
            tonalElevation = 4.dp,
            shadowElevation = 6.dp,
            modifier = Modifier
                .size(50.dp)
                .pressBounceScale(interactionSource, pressedScale = 0.92f)
                .semantics { role = Role.Button }
                .testTag(testTag),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.ArrowUpward,
                    contentDescription = stringResource(R.string.action_scroll_to_top),
                    modifier = Modifier.size(23.dp),
                )
            }
        }
    }
}
