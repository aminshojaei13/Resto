package com.braveboy.resto.ui.settings

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.braveboy.resto.R
import com.braveboy.resto.data.model.TenantState
import com.braveboy.resto.ui.components.RestoButtonVariant
import com.braveboy.resto.ui.components.RestoCard
import com.braveboy.resto.ui.components.RestoDialog
import com.braveboy.resto.ui.components.RestoListItem
import com.braveboy.resto.ui.components.RestoSection
import com.braveboy.resto.ui.components.RestoTextField
import com.braveboy.resto.ui.components.RestoTopBar
import com.braveboy.resto.ui.theme.RestoSpacing
import com.braveboy.resto.ui.theme.RestoTheme
import com.braveboy.resto.util.PersianFormatter

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    tenantState: TenantState,
    currentTaxRate: Double = 0.0,
    currentCurrencyUnit: String = "تومان",
    hasExistingData: Boolean = false,
    totalRecordsCount: Int = 0,
    isBackupInProgress: Boolean = false,
    imageStorageDisplayPath: String = "",
    hasCustomStorageFolder: Boolean = false,
    receiptImagesCount: Int = 0,
    receiptImagesSizeLabel: String = "۰ کیلوبایت",
    lastBackupTimestamp: Long = 0L,
    onExportBackupToUri: (Uri) -> Unit = {},
    onShareBackupNow: () -> Unit = {},
    onRestoreBackupFromUri: (Uri) -> Unit = {},
    onSelectImageStorageFolder: (Uri) -> Unit = {},
    onClearImageStorageFolder: () -> Unit = {},
    onSyncImagesToFolder: () -> Unit = {},
    onUpdateTaxRate: (Double) -> Unit = {},
    onUpdateStoreName: (String) -> Unit = {},
    onUpdateCurrencyUnit: (String) -> Unit = {},
    onConvertDataAndCurrency: (targetUnit: String, multiplier: Double) -> Unit = { _, _ -> },
    onLogout: () -> Unit = {},
    onAvatarClick: () -> Unit = {},
    onOpenTenantSwitcher: () -> Unit = {},
    onBackClick: () -> Unit = {},
    dueRemindersEnabled: Boolean = true,
    dueReminderLeadDays: Int = 1,
    onToggleDueReminders: (Boolean) -> Unit = {},
    onChangeReminderLeadDays: (Int) -> Unit = {},
    onTestReminderNow: () -> Unit = {}
) {
    SettingsScreenContent(
        modifier = modifier,
        tenantState = tenantState,
        currentTaxRate = currentTaxRate,
        currentCurrencyUnit = currentCurrencyUnit,
        hasExistingData = hasExistingData,
        totalRecordsCount = totalRecordsCount,
        isBackupInProgress = isBackupInProgress,
        imageStorageDisplayPath = imageStorageDisplayPath,
        hasCustomStorageFolder = hasCustomStorageFolder,
        receiptImagesCount = receiptImagesCount,
        receiptImagesSizeLabel = receiptImagesSizeLabel,
        lastBackupTimestamp = lastBackupTimestamp,
        onExportBackupToUri = onExportBackupToUri,
        onShareBackupNow = onShareBackupNow,
        onRestoreBackupFromUri = onRestoreBackupFromUri,
        onSelectImageStorageFolder = onSelectImageStorageFolder,
        onClearImageStorageFolder = onClearImageStorageFolder,
        onSyncImagesToFolder = onSyncImagesToFolder,
        onUpdateTaxRate = onUpdateTaxRate,
        onUpdateStoreName = onUpdateStoreName,
        onUpdateCurrencyUnit = onUpdateCurrencyUnit,
        onConvertDataAndCurrency = onConvertDataAndCurrency,
        onLogout = onLogout,
        onAvatarClick = onAvatarClick,
        onOpenTenantSwitcher = onOpenTenantSwitcher,
        onBackClick = onBackClick,
        dueRemindersEnabled = dueRemindersEnabled,
        dueReminderLeadDays = dueReminderLeadDays,
        onToggleDueReminders = onToggleDueReminders,
        onChangeReminderLeadDays = onChangeReminderLeadDays,
        onTestReminderNow = onTestReminderNow
    )
}

@Composable
fun SettingsScreenContent(
    modifier: Modifier = Modifier,
    tenantState: TenantState,
    currentTaxRate: Double = 0.0,
    currentCurrencyUnit: String = "تومان",
    hasExistingData: Boolean = false,
    totalRecordsCount: Int = 0,
    isBackupInProgress: Boolean = false,
    imageStorageDisplayPath: String = "",
    hasCustomStorageFolder: Boolean = false,
    receiptImagesCount: Int = 0,
    receiptImagesSizeLabel: String = "۰ کیلوبایت",
    lastBackupTimestamp: Long = 0L,
    onExportBackupToUri: (Uri) -> Unit = {},
    onShareBackupNow: () -> Unit = {},
    onRestoreBackupFromUri: (Uri) -> Unit = {},
    onSelectImageStorageFolder: (Uri) -> Unit = {},
    onClearImageStorageFolder: () -> Unit = {},
    onSyncImagesToFolder: () -> Unit = {},
    onUpdateTaxRate: (Double) -> Unit = {},
    onUpdateStoreName: (String) -> Unit = {},
    onUpdateCurrencyUnit: (String) -> Unit = {},
    onConvertDataAndCurrency: (targetUnit: String, multiplier: Double) -> Unit = { _, _ -> },
    onLogout: () -> Unit = {},
    onAvatarClick: () -> Unit = {},
    onOpenTenantSwitcher: () -> Unit = {},
    onBackClick: () -> Unit = {},
    dueRemindersEnabled: Boolean = true,
    dueReminderLeadDays: Int = 1,
    onToggleDueReminders: (Boolean) -> Unit = {},
    onChangeReminderLeadDays: (Int) -> Unit = {},
    onTestReminderNow: () -> Unit = {}
) {
    var isTaxDialogOpened by remember { mutableStateOf(false) }
    var isCurrencyDialogOpened by remember { mutableStateOf(false) }
    var isStoreNameDialogOpened by remember { mutableStateOf(false) }
    var storeNameInputText by remember { mutableStateOf(tenantState.storeName) }
    var taxRateInputText by remember {
        mutableStateOf(
            if (currentTaxRate % 1.0 == 0.0) currentTaxRate.toInt()
                .toString() else currentTaxRate.toString()
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        topBar = {
            RestoTopBar(
                title = "تنظیمات",
                onNavigationClick = onBackClick,
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .padding(top = innerPadding.calculateTopPadding())
                .fillMaxSize()
                .padding(RestoSpacing.md),
            contentPadding = PaddingValues(bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(RestoSpacing.md)
        ) {
            item {
                UserProfileHeaderCard(
                    tenantState = tenantState,
                    onAvatarClick = onAvatarClick
                )
            }

            item {
                RestoSection(
                    title = "تصاویر فیش‌ها و پشتیبان‌گیری کامل"
                )
                Spacer(modifier = Modifier.height(RestoSpacing.xs))
                RestoCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(RestoSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(RestoSpacing.xs)
                    ) {
                        val backupPickerLauncher = rememberLauncherForActivityResult(
                            contract = ActivityResultContracts.CreateDocument("application/octet-stream")
                        ) { uri: Uri? ->
                            if (uri != null) {
                                onExportBackupToUri(uri)
                            }
                        }

                        val restorePickerLauncher = rememberLauncherForActivityResult(
                            contract = ActivityResultContracts.OpenDocument()
                        ) { uri: Uri? ->
                            if (uri != null) {
                                onRestoreBackupFromUri(uri)
                            }
                        }

                        val folderPickerLauncher = rememberLauncherForActivityResult(
                            contract = ActivityResultContracts.OpenDocumentTree()
                        ) { uri: Uri? ->
                            if (uri != null) {
                                onSelectImageStorageFolder(uri)
                            }
                        }

                        // اطلاع‌رسانی شفاف به کاربر درباره فشرده‌سازی و ارسال پشتیبان
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "تصاویر فیش‌ها و چک‌ها به‌صورت خودکار با حفظ خوانایی ارقام (فرمت کم‌حجم WebP) فشرده می‌شوند. فایل پشتیبان (.resto) شامل کل دیتابیس و تصاویر است و می‌توانید آن را مستقیماً به تلگرام یا واتساپ ارسال کنید تا در صورت تغییر گوشی هیچ سندی از بین نرود.",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    lineHeight = 16.sp
                                )
                            }
                        }

                        // وضعیت محل ذخیره و حجم تصاویر
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "محل ذخیره تصاویر فیش و چک:",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = imageStorageDisplayPath.ifBlank { "حافظه داخلی امن برنامه (پوشه receipts و cheques)" },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "تعداد تصاویر ثبت‌شده: ${PersianFormatter.toPersianDigits(receiptImagesCount)} فایل · حجم کل: $receiptImagesSizeLabel",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (lastBackupTimestamp > 0L) {
                                    Text(
                                        text = "آخرین پشتیبان‌گیری: ${PersianFormatter.formatShamsiDate(lastBackupTimestamp)}",
                                        fontSize = 11.sp,
                                        color = RestoTheme.colors.success
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            com.braveboy.resto.ui.components.RestoButton(
                                text = "انتخاب پوشه ذخیره تصاویر",
                                onClick = { folderPickerLauncher.launch(null) },
                                leadingIcon = Icons.Rounded.FolderOpen,
                                variant = RestoButtonVariant.Outlined,
                                compact = true,
                                modifier = Modifier.weight(1f)
                            )
                            if (hasCustomStorageFolder) {
                                com.braveboy.resto.ui.components.RestoButton(
                                    text = "کپی به پوشه",
                                    onClick = onSyncImagesToFolder,
                                    variant = RestoButtonVariant.Outlined,
                                    compact = true,
                                    modifier = Modifier.weight(0.65f)
                                )
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                        com.braveboy.resto.ui.components.RestoButton(
                            text = "ارسال سریع پشتیبان (تلگرام، واتساپ...)",
                            onClick = onShareBackupNow,
                            isLoading = isBackupInProgress,
                            enabled = !isBackupInProgress,
                            leadingIcon = Icons.Rounded.Share,
                            variant = RestoButtonVariant.Primary,
                            fullWidth = true
                        )

                        com.braveboy.resto.ui.components.RestoButton(
                            text = "ذخیره فایل پشتیبان کامل (.resto) در گوشی",
                            onClick = {
                                val dateStr =
                                    java.text.SimpleDateFormat("yyyy_MM_dd", java.util.Locale.US)
                                        .format(java.util.Date())
                                val defaultFileName = "Resto_Backup_$dateStr.resto"
                                backupPickerLauncher.launch(defaultFileName)
                            },
                            isLoading = isBackupInProgress,
                            enabled = !isBackupInProgress,
                            variant = RestoButtonVariant.Outlined,
                            fullWidth = true
                        )

                        com.braveboy.resto.ui.components.RestoButton(
                            text = "بازگردانی اطلاعات و تصاویر از فایل Backup",
                            onClick = {
                                restorePickerLauncher.launch(
                                    arrayOf(
                                        "application/zip",
                                        "application/json",
                                        "application/octet-stream",
                                        "*/*"
                                    )
                                )
                            },
                            isLoading = isBackupInProgress,
                            enabled = !isBackupInProgress,
                            variant = RestoButtonVariant.Outlined,
                            fullWidth = true
                        )
                    }
                }
            }

            item {
                RestoSection(
                    title = "اطلاعات کسب‌وکار و شعب"
                )
                Spacer(modifier = Modifier.height(RestoSpacing.xs))
                RestoCard {
                    Column {
                        RestoListItem(
                            title = "نام رسمی فروشگاه",
                            subtitle = tenantState.storeName.ifBlank { "فروشگاه" },
                            leadingIcon = Icons.Rounded.Storefront,
                            onClick = {
                                storeNameInputText = tenantState.storeName.ifBlank { "فروشگاه" }
                                isStoreNameDialogOpened = true
                            }
                        )

                        HorizontalDivider()

                        RestoListItem(
                            title = "تغییر شعبه فعال",
                            subtitle = "سازمان و شعبه‌ای را که می‌خواهید استفاده کنید انتخاب کنید",
                            leadingIcon = Icons.Rounded.Storefront,
                            onClick = onOpenTenantSwitcher
                        )
                    }
                }
            }

            item {
                RestoSection(
                    title = "ترجیحات برنامه و مالیات"
                )
                Spacer(modifier = Modifier.height(RestoSpacing.xs))
                RestoCard {
                    Column {
                        val taxRateDisplayStr =
                            if (currentTaxRate % 1.0 == 0.0) currentTaxRate.toInt()
                                .toString() else currentTaxRate.toString()
                        RestoListItem(
                            title = "نرخ مالیات بر ارزش افزوده",
                            subtitle = "${PersianFormatter.toPersianDigits(taxRateDisplayStr)}٪ (محاسبه خودکار در فاکتورهای فروش)",
                            leadingIcon = Icons.AutoMirrored.Rounded.ReceiptLong,
                            onClick = {
                                taxRateInputText = taxRateDisplayStr
                                isTaxDialogOpened = true
                            }
                        )

                        RestoListItem(
                            title = "واحد پولی پیش‌فرض",
                            subtitle = currentCurrencyUnit,
                            leadingIcon = Icons.Rounded.Tune,
                            onClick = {
                                isCurrencyDialogOpened = true
                            }
                        )
                    }
                }
            }

            item {
                val notificationPermLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    if (granted) {
                        onToggleDueReminders(true)
                    }
                }
                RestoSection(title = "یادآور سررسید چک و نسیه")
                Spacer(modifier = Modifier.height(RestoSpacing.xs))
                RestoCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(RestoSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = "اعلان روزانه سررسیدها",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "هشدار خودکار برای چک‌ها و اقساط نسیه",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = dueRemindersEnabled,
                                onCheckedChange = { enable ->
                                    if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onToggleDueReminders(enable)
                                    }
                                }
                            )
                        }

                        if (dueRemindersEnabled) {
                            Text(
                                text = "زمان هشدار پیش از سررسید:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(0 to "روز سررسید", 1 to "۱ روز قبل", 3 to "۳ روز قبل").forEach { (days, lbl) ->
                                    FilterChip(
                                        selected = dueReminderLeadDays == days,
                                        onClick = { onChangeReminderLeadDays(days) },
                                        label = { Text(lbl, fontSize = 12.sp) }
                                    )
                                }
                            }
                            com.braveboy.resto.ui.components.RestoButton(
                                text = "بررسی و ارسال یادآور آزمایشی",
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    onTestReminderNow()
                                },
                                variant = RestoButtonVariant.Outlined,
                                compact = true,
                                fullWidth = true
                            )
                        }
                    }
                }
            }

            // Account & Sign Out Section
            item {
                Spacer(modifier = Modifier.height(RestoSpacing.xs))
                RestoCard {
                    Column {
                        RestoListItem(
                            title = "خروج از حساب کاربری",
                            subtitle = "اتمام نشست فعلی و خروج امن از سیستم",
                            leadingIcon = Icons.AutoMirrored.Rounded.Logout,
                            onClick = onLogout
                        )
                    }
                }
            }
        }

        if (isTaxDialogOpened) {
            RestoDialog(
                title = "تنظیم نرخ مالیات بر ارزش افزوده",
                confirmText = "ثبت و ذخیره",
                onConfirm = {
                    val parsedRate = PersianFormatter.parsePrice(taxRateInputText)
                    onUpdateTaxRate(parsedRate)
                    isTaxDialogOpened = false
                },
                onDismissRequest = { isTaxDialogOpened = false }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(RestoSpacing.sm)) {
                    Text(
                        text = "درصد مالیات بر ارزش افزوده را وارد کنید. این درصد به طور خودکار در محاسبات فاکتور فروش و ثبت کالا اعمال می‌شود.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    RestoTextField(
                        value = taxRateInputText,
                        onValueChange = {
                            taxRateInputText =
                                it.filter { ch -> ch.isDigit() || ch == '.' || ch in '۰'..'۹' }
                        },
                        label = "درصد مالیات (مثلاً ۹ یا ۰)",
                        placeholder = "9"
                    )
                }
            }
        }

        if (isCurrencyDialogOpened) {
            val isToman = currentCurrencyUnit.contains("تومان")
            val targetUnit = if (isToman) "ریال" else "تومان"
            val multiplier = if (isToman) 10.0 else 0.1
            val multiplierDisplay = if (isToman) "۱۰" else "۰٫۱"

            if (hasExistingData) {
                RestoDialog(
                    title = "⚠️ تبدیل واحد پولی ($currentCurrencyUnit ⇄ $targetUnit)",
                    confirmText = "تبدیل مبالغ کالاها (ضرب در $multiplierDisplay)",
                    confirmVariant = RestoButtonVariant.Destructive,
                    dismissText = "انصراف",
                    onConfirm = {
                        onConvertDataAndCurrency(targetUnit, multiplier)
                        isCurrencyDialogOpened = false
                    },
                    onDismissRequest = { isCurrencyDialogOpened = false }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(RestoSpacing.sm)) {
                        Text(
                            text = "تعداد ${PersianFormatter.toPersianDigits(totalRecordsCount)} کالا/سند در دیتابیس ثبت شده است.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = "تغییر واحد پولی از «$currentCurrencyUnit» به «$targetUnit» انجام می‌شود. آیا مایلید قیمت تمام کالاهای موجود نیز در ضریب $multiplierDisplay ضرب شوند؟",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        com.braveboy.resto.ui.components.RestoButton(
                            text = "فقط تغییر برچسب واحد پولی (بدون تغییر مبالغ)",
                            variant = RestoButtonVariant.Outlined,
                            fullWidth = true,
                            onClick = {
                                onUpdateCurrencyUnit(targetUnit)
                                isCurrencyDialogOpened = false
                            }
                        )
                    }
                }
            } else {
                RestoDialog(
                    title = "تغییر واحد پولی ($currentCurrencyUnit ⇄ $targetUnit)",
                    confirmText = "تغییر واحد پولی به $targetUnit",
                    onConfirm = {
                        onConvertDataAndCurrency(targetUnit, multiplier)
                        isCurrencyDialogOpened = false
                    },
                    onDismissRequest = { isCurrencyDialogOpened = false }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(RestoSpacing.sm)) {
                        Text(
                            text = "آیا مایلید واحد پولی پیش‌فرض برنامه را از «$currentCurrencyUnit» به «$targetUnit» تغییر دهید؟",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (isStoreNameDialogOpened) {
            RestoDialog(
                title = "ویرایش نام فروشگاه / کسب‌وکار",
                confirmText = "ثبت و ذخیره",
                onConfirm = {
                    if (storeNameInputText.isNotBlank()) {
                        onUpdateStoreName(storeNameInputText.trim())
                        isStoreNameDialogOpened = false
                    }
                },
                confirmEnabled = storeNameInputText.isNotBlank(),
                onDismissRequest = { isStoreNameDialogOpened = false }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(RestoSpacing.sm)) {
                    Text(
                        text = "نام رسمی فروشگاه یا کسب‌وکار خود را برای درج در بالای فاکتورها، رسیدها و پیام‌ها وارد کنید:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    RestoTextField(
                        value = storeNameInputText,
                        onValueChange = { storeNameInputText = it },
                        label = "نام فروشگاه / کسب‌وکار",
                        placeholder = "مثلاً: فروشگاه مواد غذایی علوی"
                    )
                }
            }
        }
    }
}

@Composable
fun UserProfileHeaderCard(
    tenantState: TenantState,
    onAvatarClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Avatar Container with Overlapping Camera Badge
                Box(
                    modifier = Modifier.clickable { onAvatarClick() },
                    contentAlignment = Alignment.BottomStart
                ) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .border(
                                2.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (tenantState.userAvatarUrl.isNotBlank()) {
                            AsyncImage(
                                model = tenantState.userAvatarUrl,
                                contentDescription = stringResource(R.string.cd_avatar),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = tenantState.userName.ifBlank { "M" }.take(1).uppercase(),
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontSize = 24.sp
                            )
                        }
                    }

                    // Camera Edit Badge
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = stringResource(R.string.cd_change_photo),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                // Name & Role Info
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = tenantState.userName.ifBlank { "مدیر سیستم" },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Role Badge
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = roleDisplayLabel(tenantState.userRole),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SettingsScreenPreview() {
    RestoTheme {
        SettingsScreenContent(
            tenantState = TenantState(
                userName = "مدیر سیستم",
                userRole = "ADMIN",
                activeOrgId = "org_1",
                activeStoreId = "شعبه مرکزی",
                language = "fa"
            ),
            onLogout = {},
            onOpenTenantSwitcher = {},
        )
    }
}

/** P3-10: نقش خام سرور (مثلاً ADMIN) به برچسب فارسی تبدیل می‌شود. */
internal fun roleDisplayLabel(raw: String): String = when (raw.trim().lowercase()) {
    "admin", "owner", "superadmin" -> "مدیر"
    "manager" -> "مدیر شعبه"
    "cashier" -> "صندوقدار"
    "staff", "employee" -> "کارمند"
    "viewer" -> "مشاهده‌گر"
    else -> "کاربر"
}
