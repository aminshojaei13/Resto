package com.braveboy.resto.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.braveboy.resto.ui.theme.RestoDimensions
import com.braveboy.resto.ui.theme.RestoShapes
import com.braveboy.resto.ui.theme.RestoSpacing
import com.braveboy.resto.ui.theme.RestoTheme

import androidx.compose.foundation.basicMarquee

enum class RestoButtonVariant {
    Primary,
    Secondary,
    Outlined,
    Destructive,
    Text
}

@Composable
fun RestoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: RestoButtonVariant = RestoButtonVariant.Primary,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    fullWidth: Boolean = false,
    compact: Boolean = false,
    singleLine: Boolean = true,
    useMarquee: Boolean = false,
    contentPadding: PaddingValues? = null,
    containerColor: Color? = null,
    contentColor: Color? = null
) {
    val minHeight = if (compact) 36.dp else RestoDimensions.buttonHeight
    val buttonModifier = modifier
        .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
        .defaultMinSize(minHeight = minHeight)

    val resolvedPadding = contentPadding ?: when {
        compact -> PaddingValues(horizontal = RestoSpacing.xs, vertical = RestoSpacing.xxs)
        variant == RestoButtonVariant.Text -> PaddingValues(horizontal = RestoSpacing.xs, vertical = RestoSpacing.xxs)
        else -> PaddingValues(horizontal = RestoSpacing.sm, vertical = RestoSpacing.xs)
    }

    val defaultContentColor = LocalContentColor.current

    when (variant) {
        RestoButtonVariant.Primary -> {
            val bg = containerColor ?: MaterialTheme.colorScheme.primary
            val fg = contentColor ?: MaterialTheme.colorScheme.onPrimary
            Button(
                onClick = onClick,
                enabled = enabled && !isLoading,
                shape = RestoShapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = bg,
                    contentColor = fg
                ),
                contentPadding = resolvedPadding,
                modifier = buttonModifier
            ) {
                ButtonContent(text, isLoading, leadingIcon, trailingIcon, fg, compact, singleLine, useMarquee)
            }
        }
        RestoButtonVariant.Secondary -> {
            val bg = containerColor ?: MaterialTheme.colorScheme.surfaceContainerHigh
            val fg = contentColor ?: MaterialTheme.colorScheme.onSurface
            Button(
                onClick = onClick,
                enabled = enabled && !isLoading,
                shape = RestoShapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = bg,
                    contentColor = fg
                ),
                contentPadding = resolvedPadding,
                modifier = buttonModifier
            ) {
                ButtonContent(text, isLoading, leadingIcon, trailingIcon, fg, compact, singleLine, useMarquee)
            }
        }
        RestoButtonVariant.Outlined -> {
            val fg = contentColor ?: MaterialTheme.colorScheme.onSurface
            val borderColor = contentColor?.copy(alpha = 0.5f) ?: MaterialTheme.colorScheme.outline
            OutlinedButton(
                modifier = buttonModifier,
                onClick = onClick,
                enabled = enabled && !isLoading,
                shape = RestoShapes.medium,
                border = BorderStroke(1.dp, borderColor),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = containerColor ?: Color.Transparent,
                    contentColor = fg
                ),
                contentPadding = resolvedPadding
            ) {
                ButtonContent(text, isLoading, leadingIcon, trailingIcon, fg, compact, singleLine, useMarquee)
            }
        }
        RestoButtonVariant.Destructive -> {
            val bg = containerColor ?: MaterialTheme.colorScheme.error
            val fg = contentColor ?: MaterialTheme.colorScheme.onError
            Button(
                onClick = onClick,
                enabled = enabled && !isLoading,
                shape = RestoShapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = bg,
                    contentColor = fg
                ),
                contentPadding = resolvedPadding,
                modifier = buttonModifier
            ) {
                ButtonContent(text, isLoading, leadingIcon, trailingIcon, fg, compact, singleLine, useMarquee)
            }
        }
        RestoButtonVariant.Text -> {
            val fg = contentColor ?: defaultContentColor
            TextButton(
                onClick = onClick,
                enabled = enabled && !isLoading,
                shape = RestoShapes.medium,
                colors = ButtonDefaults.textButtonColors(
                    containerColor = containerColor ?: Color.Transparent,
                    contentColor = fg
                ),
                contentPadding = resolvedPadding,
                modifier = buttonModifier
            ) {
                ButtonContent(text, isLoading, leadingIcon, trailingIcon, fg, compact, singleLine, useMarquee)
            }
        }
    }
}

@Composable
private fun ButtonContent(
    text: String,
    isLoading: Boolean,
    leadingIcon: ImageVector?,
    trailingIcon: ImageVector?,
    contentColor: Color,
    compact: Boolean = false,
    singleLine: Boolean = true,
    useMarquee: Boolean = false
) {
    if (isLoading) {
        CircularProgressIndicator(
            modifier = Modifier.size(if (compact) 16.dp else 20.dp),
            color = contentColor,
            strokeWidth = 2.dp
        )
    } else {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            leadingIcon?.let {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(if (compact) 14.dp else RestoDimensions.iconSmall)
                )
                Spacer(modifier = Modifier.width(if (compact) RestoSpacing.xxs else RestoSpacing.xs))
            }
            Text(
                modifier = if (useMarquee) Modifier.basicMarquee() else Modifier,
                text = text,
                style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                color = contentColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = if (singleLine) 1 else 2,
                overflow = TextOverflow.Ellipsis,
                softWrap = !singleLine
            )
            trailingIcon?.let {
                Spacer(modifier = Modifier.width(if (compact) RestoSpacing.xxs else RestoSpacing.xs))
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(if (compact) 14.dp else RestoDimensions.iconSmall)
                )
            }
        }
    }
}

@Composable
fun RestoIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = MaterialTheme.colorScheme.onSurface
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minWidth = RestoDimensions.touchTarget, minHeight = RestoDimensions.touchTarget)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(RestoDimensions.iconMedium)
        )
    }
}

@Preview(name = "Resto Button Variants Preview", showBackground = true)
@Composable
fun RestoButtonPreview() {
    RestoTheme {
        Column(
            modifier = Modifier.padding(RestoSpacing.md),
            verticalArrangement = Arrangement.spacedBy(RestoSpacing.sm)
        ) {
            RestoButton(
                text = "دکمه اصلی (Primary)",
                onClick = {},
                variant = RestoButtonVariant.Primary,
                leadingIcon = Icons.Rounded.Add
            )
            RestoButton(
                text = "دکمه ثانویه (Secondary)",
                onClick = {},
                variant = RestoButtonVariant.Secondary,
                trailingIcon = Icons.Rounded.Check
            )
            RestoButton(
                text = "دکمه حاشیه‌دار (Outlined)",
                onClick = {},
                variant = RestoButtonVariant.Outlined
            )
            RestoButton(
                text = "دکمه هشدار (Destructive)",
                onClick = {},
                variant = RestoButtonVariant.Destructive,
                leadingIcon = Icons.Rounded.Delete
            )
            RestoButton(
                text = "دکمه متنی (Text)",
                onClick = {},
                variant = RestoButtonVariant.Text
            )
            RestoButton(
                text = "در حال بارگذاری...",
                onClick = {},
                isLoading = true
            )
            RestoButton(
                text = "غیرفعال",
                onClick = {},
                enabled = false
            )
            RestoIconButton(
                icon = Icons.Rounded.Add,
                contentDescription = "افزودن",
                onClick = {}
            )
        }
    }
}

