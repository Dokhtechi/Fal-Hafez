package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.Ghazal
import com.example.model.IntentionTopic
import com.example.model.VerseInterpretationSection
import com.example.ui.theme.AmiriPoemFontFamily
import com.example.ui.theme.FalTheme
import com.example.ui.theme.NavyHeadingDark
import com.example.ui.theme.NavyHeadingLight
import com.example.util.PersianNumbers
import com.example.util.SingleLineHemistich
import com.example.util.rememberHighlightedPersianText

@Composable
fun StructuredInterpretationCard(
    ghazal: Ghazal,
    fontScale: Float,
    selectedIntention: IntentionTopic?,
    selectedIntentionNote: String?,
    onSelectIntention: (IntentionTopic) -> Unit,
    modifier: Modifier = Modifier,
    highlightQuery: String = "",
) {
    val interp = ghazal.interpretation
    val bodySize = (15.5f * fontScale).sp
    val bodyLineHeight = (29.5f * fontScale).sp
    val extended = FalTheme.extendedColors

    // Open, frameless editorial interpretation layout (no enclosing cards/boxes)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
            .testTag("interpretation_card"),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // Section Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(extended.ctaGradientStart, extended.ctaGradientEnd),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.MenuBook,
                    contentDescription = null,
                    tint = extended.onCtaGradient,
                    modifier = Modifier.size(21.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.section_interpretation_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "تحلیل معنایی ابیات، جمع‌بندی و پیام نیت",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // 1. Opening Semantic Meaning (Frameless with vertical accent stripe)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
        ) {
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.verticalGradient(
                            listOf(extended.ctaGradientStart, MaterialTheme.colorScheme.tertiary),
                        ),
                    ),
            )
            Text(
                text = rememberHighlightedPersianText(interp.openingMeaning, highlightQuery),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = bodySize,
                    lineHeight = bodyLineHeight,
                ),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp, top = 2.dp, bottom = 2.dp),
            )
        }

        // 2. Numbered Key-Verse Sections (Open, frameless)
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            interp.verseSections.forEachIndexed { index, section ->
                NumberedVerseSectionBlock(
                    section = section,
                    fontScale = fontScale,
                    highlightQuery = highlightQuery,
                )
                if (index < interp.verseSections.lastIndex) {
                    HorizontalDivider(
                        thickness = 0.8.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    )
                }
            }
        }

        PersianOrnamentalDivider()

        // 3. Summary Section (Frameless)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("fal_summary_section"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.section_summary_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.secondary,
                )
            }

            Text(
                text = rememberHighlightedPersianText(interp.summaryHeadline, highlightQuery),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = (16.2f * fontScale).sp,
                    lineHeight = (28.5f * fontScale).sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onBackground,
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                interp.summaryBullets.forEach { bullet ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 10.dp)
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondary),
                        )
                        Text(
                            text = rememberHighlightedPersianText(bullet, highlightQuery),
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = (14.8f * fontScale).sp,
                                lineHeight = (27f * fontScale).sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        HorizontalDivider(
            thickness = 0.8.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
        )

        // 4A. Personal Reflection (Frameless)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Spa,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.section_personal_reflection_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }

            Text(
                text = rememberHighlightedPersianText(interp.personalReflection, highlightQuery),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = bodySize,
                    lineHeight = bodyLineHeight,
                ),
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        HorizontalDivider(
            thickness = 0.8.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
        )

        // 4B. Interactive Intention Selection (2x2 Tiles + Frameless Note Reveal)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("intention_selector_section"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.section_intention_prompt),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onBackground,
            )

            Text(
                text = "یکی از گزینه‌های زیر را انتخاب کن تا یادداشت ویژهٔ نیت تو نمایش داده شود:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            val topics = IntentionTopic.entries
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                topics.chunked(2).forEach { rowTopics ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        rowTopics.forEach { topic ->
                            IntentionOptionTile(
                                topic = topic,
                                isSelected = selectedIntention == topic,
                                onClick = { onSelectIntention(topic) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (rowTopics.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = selectedIntention != null && !selectedIntentionNote.isNullOrBlank(),
                enter = fadeIn(tween(220)) + expandVertically(
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = 360f),
                ),
                exit = fadeOut(tween(160)) + shrinkVertically(tween(180)),
            ) {
                if (selectedIntention != null && !selectedIntentionNote.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .padding(top = 6.dp)
                            .testTag("intention_offline_note_card"),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.5.dp)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.primary),
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 12.dp, top = 2.dp, bottom = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bookmark,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "${stringResource(R.string.intention_note_header)}: ${selectedIntention.persianTitle}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Text(
                                text = rememberHighlightedPersianText(selectedIntentionNote, highlightQuery),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = (15f * fontScale).sp,
                                    lineHeight = (28f * fontScale).sp,
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NumberedVerseSectionBlock(
    section: VerseInterpretationSection,
    fontScale: Float,
    highlightQuery: String = "",
) {
    val extended = FalTheme.extendedColors
    val textMeasurer = rememberTextMeasurer()
    val headingNavyColor = if (extended.isDark) NavyHeadingDark else NavyHeadingLight
    val badgeGradient = if (extended.isDark) {
        listOf(extended.ctaGradientStart, extended.ctaGradientEnd)
    } else {
        listOf(Color(0xFF0A1D56), Color(0xFF1D4ED8))
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Numbered heading in bold italic Navy Blue (سرمه‌ای)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Brush.linearGradient(badgeGradient)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = PersianNumbers.toPersian(section.number),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                )
            }
            Text(
                text = rememberHighlightedPersianText(
                    text = section.title,
                    query = highlightQuery,
                ),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = (16f * fontScale).sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontStyle = FontStyle.Italic,
                ),
                color = headingNavyColor,
                modifier = Modifier.weight(1f),
            )
        }

        // Quoted verse block — strictly single-line per hemistich with compact word spacing
        val quotedList = section.allQuotedBeyts
        if (quotedList.isNotEmpty()) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
            ) {
                val availableWidthPx = with(LocalDensity.current) {
                    (maxWidth - 13.dp).coerceAtLeast(1.dp).toPx()
                }.toInt().coerceAtLeast(1)
                val targetQuoteSp = (17.5f * fontScale).coerceIn(13f, 23.5f)
                val preferredSpaceRatio = if (fontScale >= 1.15f) 0.56f else 0.66f

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.secondary,
                                        MaterialTheme.colorScheme.tertiary,
                                    ),
                                ),
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 10.dp, top = 2.dp, bottom = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        quotedList.forEachIndexed { qIdx, qb ->
                            val firstDisplay = if (qIdx == 0) "«${qb.first}" else qb.first
                            val secondDisplay = if (qIdx == quotedList.lastIndex) "${qb.second}»" else qb.second

                            val firstHighlighted = rememberHighlightedPersianText(firstDisplay, highlightQuery)
                            val secondHighlighted = rememberHighlightedPersianText(secondDisplay, highlightQuery)

                            val fit1 = remember(firstDisplay, targetQuoteSp, preferredSpaceRatio, availableWidthPx) {
                                SingleLineHemistich.fitSingleLine(
                                    text = firstDisplay,
                                    startFontSp = targetQuoteSp,
                                    minFontSp = 9.5f,
                                    preferredSpaceRatio = preferredSpaceRatio,
                                    fontWeight = FontWeight.Bold,
                                    availableWidthPx = availableWidthPx,
                                    textMeasurer = textMeasurer,
                                )
                            }
                            val fit2 = remember(secondDisplay, targetQuoteSp, preferredSpaceRatio, availableWidthPx) {
                                SingleLineHemistich.fitSingleLine(
                                    text = secondDisplay,
                                    startFontSp = targetQuoteSp,
                                    minFontSp = 9.5f,
                                    preferredSpaceRatio = preferredSpaceRatio,
                                    fontWeight = FontWeight.Bold,
                                    availableWidthPx = availableWidthPx,
                                    textMeasurer = textMeasurer,
                                )
                            }
                            val quoteFontSp = minOf(fit1.fontSizeSp, fit2.fontSizeSp)
                            val quoteSpaceRatio = minOf(fit1.spaceRatio, fit2.spaceRatio)
                            val quoteLineHeight = (quoteFontSp * 1.68f).sp

                            val compactFirst = remember(firstHighlighted, quoteFontSp, quoteSpaceRatio) {
                                SingleLineHemistich.applyCompactWordSpacing(
                                    annotated = firstHighlighted,
                                    fontSizeSp = quoteFontSp,
                                    spaceRatio = quoteSpaceRatio,
                                )
                            }
                            val compactSecond = remember(secondHighlighted, quoteFontSp, quoteSpaceRatio) {
                                SingleLineHemistich.applyCompactWordSpacing(
                                    annotated = secondHighlighted,
                                    fontSizeSp = quoteFontSp,
                                    spaceRatio = quoteSpaceRatio,
                                )
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (qb.first.isNotBlank()) {
                                    Text(
                                        text = compactFirst,
                                        fontFamily = AmiriPoemFontFamily,
                                        fontSize = quoteFontSp.sp,
                                        lineHeight = quoteLineHeight,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        textAlign = TextAlign.Start,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Clip,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                if (qb.second.isNotBlank()) {
                                    Text(
                                        text = compactSecond,
                                        fontFamily = AmiriPoemFontFamily,
                                        fontSize = quoteFontSp.sp,
                                        lineHeight = quoteLineHeight,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        textAlign = TextAlign.End,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Clip,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                            if (qIdx < quotedList.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                )
                            }
                        }
                    }
                }
            }
        }

        Text(
            text = rememberHighlightedPersianText(section.explanation, highlightQuery),
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = (15f * fontScale).sp,
                lineHeight = (28f * fontScale).sp,
                fontWeight = FontWeight.Bold,
            ),
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Composable
private fun IntentionOptionTile(
    topic: IntentionTopic,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val icon: ImageVector = when (topic) {
        IntentionTopic.CAREER -> Icons.Outlined.WorkOutline
        IntentionTopic.FINANCE -> Icons.Outlined.AccountBalanceWallet
        IntentionTopic.FAMILY -> Icons.Outlined.FavoriteBorder
        IntentionTopic.SPIRITUAL -> Icons.Outlined.SelfImprovement
    }

    val containerColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(220),
        label = "intention_bg_${topic.id}",
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = tween(220),
        label = "intention_fg_${topic.id}",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = tween(220),
        label = "intention_border_${topic.id}",
    )
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .heightIn(min = 76.dp)
            .pressBounceScale(interactionSource, pressedScale = 0.96f)
            .testTag("intention_option_${topic.id}"),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
        shadowElevation = if (isSelected) 4.dp else 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isSelected) {
                                contentColor.copy(alpha = 0.2f)
                            } else {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isSelected) contentColor else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "انتخاب شده",
                        tint = contentColor,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
            Text(
                text = topic.persianTitle,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
