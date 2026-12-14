package com.braveboy.resto.ui.components

import android.app.Activity
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.braveboy.resto.ui.theme.RestoShapes
import com.braveboy.resto.ui.theme.RestoSpacing
import com.braveboy.resto.ui.theme.RestoTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestoDialog(
    title: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    confirmText: String = "تایید",
    confirmVariant: RestoButtonVariant = RestoButtonVariant.Primary,
    onConfirm: (() -> Unit)? = null,
    confirmEnabled: Boolean = true,
    confirmLoading: Boolean = false,
    dismissText: String = "انصراف",
    errorMessage: String? = null,
    stackButtons: Boolean = (confirmText.length + dismissText.length > 20),
    content: @Composable ColumnScope.() -> Unit
) {
    if (LocalInspectionMode.current) {
        Card(
            shape = RestoShapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = modifier.fillMaxWidth()
        ) {
            RestoDialogInnerContent(
                title = title,
                confirmText = confirmText,
                confirmVariant = confirmVariant,
                onConfirm = onConfirm,
                confirmEnabled = confirmEnabled,
                confirmLoading = confirmLoading,
                dismissText = dismissText,
                onDismissRequest = onDismissRequest,
                errorMessage = errorMessage,
                stackButtons = stackButtons,
                content = content
            )
        }
    } else {
        val view = LocalView.current
        DisposableEffect(view) {
            val window = (view.parent as? DialogWindowProvider)?.window
                ?: (view.context as? Activity)?.window
            val originalMode = window?.attributes?.softInputMode
            window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            onDispose {
                if (originalMode != null) {
                    window.setSoftInputMode(originalMode)
                }
            }
        }

        BasicAlertDialog(
            onDismissRequest = onDismissRequest,
            modifier = modifier
                .padding(horizontal = RestoSpacing.md, vertical = RestoSpacing.sm)
                .imePadding(),
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            Card(
                shape = RestoShapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                RestoDialogInnerContent(
                    title = title,
                    confirmText = confirmText,
                    confirmVariant = confirmVariant,
                    onConfirm = onConfirm,
                    confirmEnabled = confirmEnabled,
                    confirmLoading = confirmLoading,
                    dismissText = dismissText,
                    onDismissRequest = onDismissRequest,
                    errorMessage = errorMessage,
                    stackButtons = stackButtons,
                    content = content
                )
            }
        }
    }
}

@Composable
private fun RestoDialogInnerContent(
    title: String,
    confirmText: String,
    confirmVariant: RestoButtonVariant,
    onConfirm: (() -> Unit)?,
    confirmEnabled: Boolean,
    confirmLoading: Boolean,
    dismissText: String,
    onDismissRequest: () -> Unit,
    errorMessage: String?,
    stackButtons: Boolean,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .padding(RestoSpacing.md)
            .fillMaxWidth()
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(RestoSpacing.sm))

        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            content = content
        )

        if (!errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(RestoSpacing.sm))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(RestoSpacing.md))

        if (stackButtons) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(RestoSpacing.xs)
            ) {
                if (onConfirm != null) {
                    RestoButton(
                        text = confirmText,
                        onClick = onConfirm,
                        enabled = confirmEnabled,
                        isLoading = confirmLoading,
                        variant = confirmVariant,
                        fullWidth = true
                    )
                }

                RestoButton(
                    text = dismissText,
                    onClick = onDismissRequest,
                    variant = RestoButtonVariant.Outlined,
                    fullWidth = true
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(RestoSpacing.sm)
            ) {
                RestoButton(
                    text = dismissText,
                    onClick = onDismissRequest,
                    variant = RestoButtonVariant.Outlined,
                    modifier = Modifier.weight(1f)
                )

                if (onConfirm != null) {
                    RestoButton(
                        text = confirmText,
                        onClick = onConfirm,
                        enabled = confirmEnabled,
                        isLoading = confirmLoading,
                        variant = confirmVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Preview(name = "Resto Dialog Preview", showBackground = true)
@Composable
fun RestoDialogPreview() {
    RestoTheme {
        RestoDialog(
            title = "عنوان گفتگو",
            onDismissRequest = {},
            onConfirm = {},
            confirmText = "تایید",
            dismissText = "انصراف"
        ) {
            Text(
                text = "این یک متن نمونه برای محتوای درون گفتگو است.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview(name = "Resto Dialog Inner Content Preview", showBackground = true)
@Composable
private fun RestoDialogInnerContentPreview() {
    RestoTheme {
        Card(
            shape = RestoShapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            RestoDialogInnerContent(
                title = "عنوان دیالوگ نمونه",
                confirmText = "تایید",
                confirmVariant = RestoButtonVariant.Primary,
                onConfirm = {},
                confirmEnabled = true,
                confirmLoading = false,
                dismissText = "انصراف",
                onDismissRequest = {},
                errorMessage = null,
                stackButtons = false,
                content = {
                    Text(
                        text = "این یک متن نمونه برای محتوای داخل دیالوگ است.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            )
        }
    }
}
