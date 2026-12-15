package com.ketabkhaneh.app.designsystem

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ketabkhaneh.app.database.ProfilePresentationStyle
import java.io.File

@Composable
fun EditorialCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = LocalKetabkhanehColors.current
    val style = LocalProfileStyle.current
    val isMagical = style == ProfilePresentationStyle.MAGICAL
    val shape = RoundedCornerShape(if (isMagical) 18.dp else 12.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.985f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "card_press_scale"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            ),
        shape = shape,
        color = c.surface,
        border = BorderStroke(1.dp, if (isMagical) c.primaryGold.copy(alpha = 0.28f) else c.hairlineBorder),
        tonalElevation = 0.dp
    ) {
        if (isMagical) {
            Box(
                modifier = Modifier
                    .padding(4.dp)
                    .border(0.75.dp, c.primaryGold.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp), content = content)
            }
        } else {
            Column(modifier = Modifier.padding(16.dp), content = content)
        }
    }
}

@Composable
fun BookCoverView(
    coverPath: String?,
    title: String,
    modifier: Modifier = Modifier,
    width: Dp? = 76.dp,
    height: Dp? = 112.dp
) {
    val c = LocalKetabkhanehColors.current
    val style = LocalProfileStyle.current
    val isMagical = style == ProfilePresentationStyle.MAGICAL
    val cornerRadius = if (isMagical) 12.dp else 8.dp
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .then(if (width != null && height != null) Modifier.size(width = width, height = height) else Modifier)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(c.elevatedSurface, c.surface)
                )
            )
            .border(
                width = 1.dp,
                color = if (isMagical) c.primaryGold.copy(alpha = 0.35f) else c.hairlineBorder,
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (!coverPath.isNullOrBlank() && File(coverPath).exists()) {
            AsyncImage(
                model = File(coverPath),
                contentDescription = "جلد کتاب $title",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(
                modifier = Modifier.padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoStories,
                    contentDescription = null,
                    tint = c.primaryGold,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = c.primaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }

        if (isMagical) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .width(5.dp)
                    .background(c.primaryGold.copy(alpha = 0.20f))
            )
        }
    }
}

@Composable
fun LiteraryEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val c = LocalKetabkhanehColors.current
    val worldConfig = LocalReadingWorldConfig.current
    val isMagical = LocalProfileStyle.current == ProfilePresentationStyle.MAGICAL
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(worldConfig.ambientGlowColor.copy(alpha = if (isMagical) 0.26f else 0.16f), c.surface)
                    )
                )
                .border(1.dp, if (isMagical) c.primaryGold.copy(alpha = 0.38f) else c.hairlineBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = c.primaryGold,
                modifier = Modifier.size(38.dp)
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = c.primaryText,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = c.secondaryText,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(if (isMagical) 24.dp else 12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = c.primaryGold,
                    contentColor = c.background
                ),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
            ) {
                Text(text = actionLabel, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

data class SegmentedFilterOption<T>(
    val value: T,
    val label: String,
    val accessibilityLabel: String = label
)

@Composable
fun <T> SegmentedFilterBar(
    options: List<SegmentedFilterOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    itemHeight: Dp = 42.dp
) {
    val c = LocalKetabkhanehColors.current
    val isMagical = LocalProfileStyle.current == ProfilePresentationStyle.MAGICAL
    val outerCorner = if (isMagical) 14.dp else 12.dp
    val innerCorner = if (isMagical) 10.dp else 8.dp
    val baseLabelStyle = MaterialTheme.typography.labelMedium

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val isNarrow = maxWidth < 330.dp
        val isCompact = maxWidth < 380.dp
        val gap = if (isNarrow) 2.dp else 4.dp
        val innerHorizontalPadding = if (isNarrow) 2.dp else 4.dp
        val adaptiveFontSize = when {
            isNarrow -> (baseLabelStyle.fontSize.value * 0.88f).sp
            isCompact -> (baseLabelStyle.fontSize.value * 0.94f).sp
            else -> baseLabelStyle.fontSize
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(outerCorner),
            color = c.surface,
            border = BorderStroke(1.dp, c.hairlineBorder),
            tonalElevation = 0.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp)
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                options.forEach { option ->
                    val isSelected = option.value == selected
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(itemHeight)
                            .clip(RoundedCornerShape(innerCorner))
                            .background(if (isSelected) c.primaryGold else Color.Transparent)
                            .selectable(
                                selected = isSelected,
                                role = Role.Tab,
                                onClick = { onSelect(option.value) }
                            )
                            .semantics {
                                contentDescription = option.accessibilityLabel
                            }
                            .padding(horizontal = innerHorizontalPadding),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = option.label,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            style = baseLabelStyle.copy(
                                fontSize = adaptiveFontSize,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (isSelected) c.background else c.primaryText
                        )
                    }
                }
            }
        }
    }
}

