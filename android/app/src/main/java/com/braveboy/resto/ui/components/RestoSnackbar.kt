package com.braveboy.resto.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.braveboy.resto.ui.theme.RestoSpacing
import com.braveboy.resto.ui.theme.RestoTheme

@Composable
fun RestoSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    SnackbarHost(
        hostState = hostState,
        modifier = modifier.padding(horizontal = RestoSpacing.md, vertical = RestoSpacing.sm)
    ) { snackbarData ->
        RestoSnackbar(snackbarData = snackbarData)
    }
}

@Composable
fun RestoSnackbar(
    snackbarData: SnackbarData,
    modifier: Modifier = Modifier
) {
    val message = snackbarData.visuals.message
    val actionLabel = snackbarData.visuals.actionLabel

    val isSuccess = message.contains("موفقیت") || message.contains("ثبت شد") || message.contains("اضافه شد") || message.contains("ذخیره شد")
    val isWarningOrError = message.contains("خطا") || message.contains("هشدار") || message.contains("امکان‌پذیر نیست") || message.contains("حذف شد")
    val isPurchaseOrInventory = message.contains("خرید") || message.contains("انبار") || message.contains("ورود")

    val icon = when {
        isPurchaseOrInventory -> Icons.Rounded.ShoppingBag
        isWarningOrError -> Icons.Rounded.Warning
        isSuccess -> Icons.Rounded.CheckCircle
        else -> Icons.Rounded.Info
    }

    val iconContainerBg = when {
        isWarningOrError -> MaterialTheme.colorScheme.errorContainer
        isPurchaseOrInventory -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2F)
        isSuccess -> RestoTheme.colors.successContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }

    val iconTint = when {
        isWarningOrError -> MaterialTheme.colorScheme.error
        isPurchaseOrInventory -> MaterialTheme.colorScheme.primary
        isSuccess -> RestoTheme.colors.success
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val borderColor = when {
        isWarningOrError -> MaterialTheme.colorScheme.error.copy(alpha = 0.3f)
        isPurchaseOrInventory -> MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
        isSuccess -> RestoTheme.colors.success.copy(alpha = 0.3f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        tonalElevation = 6.dp,
        shadowElevation = 8.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(iconContainerBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 20.sp,
                    modifier = Modifier.weight(1f)
                )
            }

            if (!actionLabel.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(10.dp))

                Surface(
                    onClick = { snackbarData.performAction() },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = actionLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun RestoSnackbarPreviewSuccess() {
    RestoTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            RestoSnackbar(
                snackbarData = object : SnackbarData {
                    override val visuals = object : androidx.compose.material3.SnackbarVisuals {
                        override val actionLabel = "تایید ورود به انبار"
                        override val duration = androidx.compose.material3.SnackbarDuration.Short
                        override val message = "سند افزایش موجودی ثبت شد. برای تایید کلیک کنید."
                        override val withDismissAction = false
                    }
                    override fun dismiss() {}
                    override fun performAction() {}
                }
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun RestoSnackbarPreviewWarning() {
    RestoTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            RestoSnackbar(
                snackbarData = object : SnackbarData {
                    override val visuals = object : androidx.compose.material3.SnackbarVisuals {
                        override val actionLabel = "تایید خروج از انبار"
                        override val duration = androidx.compose.material3.SnackbarDuration.Short
                        override val message = "سند خطای موجودی ثبت شد. برای تایید کلیک کنید."
                        override val withDismissAction = false
                    }
                    override fun dismiss() {}
                    override fun performAction() {}
                }
            )
        }
    }
}
@Preview(showBackground = true)
@Composable
fun RestoSnackbarPreviewPurchase() {
    RestoTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            RestoSnackbar(
                snackbarData = object : SnackbarData {
                    override val visuals = object : androidx.compose.material3.SnackbarVisuals {
                        override val actionLabel = "تایید ورود به انبار"
                        override val duration = androidx.compose.material3.SnackbarDuration.Short
                        override val message = "سند ورود موجودی ثبت شد. برای تایید کلیک کنید."
                        override val withDismissAction = false
                    }
                    override fun dismiss() {}
                    override fun performAction() {}
                }
            )
        }
    }
}
