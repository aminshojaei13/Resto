package com.braveboy.resto.ui.auth

import androidx.compose.ui.res.stringResource

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview
import com.braveboy.resto.R
import com.braveboy.resto.ui.components.RestoButton
import com.braveboy.resto.ui.components.RestoButtonVariant
import com.braveboy.resto.ui.components.RestoTextField
import com.braveboy.resto.ui.theme.RestoShapes
import com.braveboy.resto.ui.theme.RestoSpacing
import com.braveboy.resto.ui.theme.RestoTheme

@Composable
fun BusinessSetupScreen(
    modifier: Modifier = Modifier,
    viewModel: BusinessSetupViewModel,
    onSetupSuccess: () -> Unit,
    onOpenOnlineLogin: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    BusinessSetupScreenContent(
        modifier = modifier,
        isSuccess = uiState.isSuccess,
        storeName = uiState.storeName,
        ownerName = uiState.ownerName,
        isLoading = uiState.isLoading,
        errorMessage = uiState.errorMessage,
        onStoreNameChanged = viewModel::onStoreNameChanged,
        onOwnerNameChanged = viewModel::onOwnerNameChanged,
        onSetupBusiness = viewModel::setupBusiness,
        onSetupSuccess = onSetupSuccess,
        onOpenOnlineLogin = onOpenOnlineLogin
    )
}

@Composable
fun BusinessSetupScreenContent(
    modifier: Modifier = Modifier,
    isSuccess: Boolean,
    storeName: String,
    ownerName: String,
    isLoading: Boolean,
    errorMessage: String?,
    onStoreNameChanged: (String) -> Unit,
    onOwnerNameChanged: (String) -> Unit,
    onSetupBusiness: () -> Unit,
    onSetupSuccess: () -> Unit,
    onOpenOnlineLogin: () -> Unit
) {
    val focusManager = LocalFocusManager.current

    LaunchedEffect(isSuccess) {
        if (isSuccess) {
            onSetupSuccess()
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .imePadding()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = RestoSpacing.lg),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = RestoShapes.large,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(76.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(R.drawable.ic_resto),
                            contentDescription = stringResource(R.string.cd_resto_logo),
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(RestoSpacing.md))

                Text(
                    text = "راه‌اندازی سریع کسب‌وکار",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(RestoSpacing.xs))

                Text(
                    text = "بدون نیاز به اینترنت؛ نام فروشگاه خود را وارد کنید و بلافاصله کار خود را شروع کنید.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(RestoSpacing.xl))

                // Setup Card Form
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RestoShapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(RestoSpacing.lg)
                    ) {
                        // Error notification if present
                        if (errorMessage != null) {
                            Surface(
                                shape = RestoShapes.medium,
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = RestoSpacing.md)
                            ) {
                                Row(
                                    modifier = Modifier.padding(RestoSpacing.sm),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(RestoSpacing.xs))
                                    Text(
                                        text = errorMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }

                        // Store Name Input
                        RestoTextField(
                            value = storeName,
                            onValueChange = onStoreNameChanged,
                            label = "نام فروشگاه / کسب‌وکار",
                            placeholder = "مثال: پوشاک ایران",
                            leadingIcon = Icons.Rounded.Storefront,
                            keyboardOptions = KeyboardOptions(
                                imeAction = ImeAction.Next
                            ),
                            enabled = !isLoading,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(RestoSpacing.md))

                        // Owner Name Input
                        RestoTextField(
                            value = ownerName,
                            onValueChange = onOwnerNameChanged,
                            label = "نام و نام خانوادگی مدیر",
                            placeholder = "مثال: ایران علوی",
                            leadingIcon = Icons.Rounded.Person,
                            keyboardOptions = KeyboardOptions(
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    onSetupBusiness()
                                }
                            ),
                            enabled = !isLoading,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(RestoSpacing.lg))

                        // Primary Start Button
                        RestoButton(
                            text = "شروع به کار (رایگان و آفلاین)",
                            onClick = {
                                focusManager.clearFocus()
                                onSetupBusiness()
                            },
                            isLoading = isLoading,
                            enabled = !isLoading,
                            fullWidth = true,
                            variant = RestoButtonVariant.Primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(RestoSpacing.xl))

                // Secondary Link to Online Login
                Text(
                    text = "قبلاً حساب آنلاین ساخته‌اید؟ ورود به حساب ابری",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF2563EB),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.clickable { onOpenOnlineLogin() }
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "Default")
@Composable
fun BusinessSetupScreenPreview() {
    RestoTheme {
        BusinessSetupScreenContent(
            isSuccess = false,
            storeName = "",
            ownerName = "",
            isLoading = false,
            errorMessage = null,
            onStoreNameChanged = {},
            onOwnerNameChanged = {},
            onSetupBusiness = {},
            onSetupSuccess = {},
            onOpenOnlineLogin = {}
        )
    }
}

@Preview(showBackground = true, name = "With Data")
@Composable
fun BusinessSetupScreenWithDataPreview() {
    RestoTheme {
        BusinessSetupScreenContent(
            isSuccess = false,
            storeName = "پوشاک ایران",
            ownerName = "ایران علوی",
            isLoading = false,
            errorMessage = null,
            onStoreNameChanged = {},
            onOwnerNameChanged = {},
            onSetupBusiness = {},
            onSetupSuccess = {},
            onOpenOnlineLogin = {}
        )
    }
}

@Preview(showBackground = true, name = "Loading")
@Composable
fun BusinessSetupScreenLoadingPreview() {
    RestoTheme {
        BusinessSetupScreenContent(
            isSuccess = false,
            storeName = "پوشاک ایران",
            ownerName = "ایران علوی",
            isLoading = true,
            errorMessage = null,
            onStoreNameChanged = {},
            onOwnerNameChanged = {},
            onSetupBusiness = {},
            onSetupSuccess = {},
            onOpenOnlineLogin = {}
        )
    }
}

@Preview(showBackground = true, name = "Error")
@Composable
fun BusinessSetupScreenErrorPreview() {
    RestoTheme {
        BusinessSetupScreenContent(
            isSuccess = false,
            storeName = "",
            ownerName = "",
            isLoading = false,
            errorMessage = "لطفاً نام فروشگاه یا کسب‌وکار خود را وارد کنید.",
            onStoreNameChanged = {},
            onOwnerNameChanged = {},
            onSetupBusiness = {},
            onSetupSuccess = {},
            onOpenOnlineLogin = {}
        )
    }
}
