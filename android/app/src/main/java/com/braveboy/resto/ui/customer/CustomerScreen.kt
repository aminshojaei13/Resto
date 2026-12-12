package com.braveboy.resto.ui.customer

import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.braveboy.resto.R
import com.braveboy.resto.domain.treasury.PartyFinancialSummary
import com.braveboy.resto.domain.validation.PhoneValidator
import com.braveboy.resto.data.model.Customer
import com.braveboy.resto.ui.components.RestoBottomSheet
import com.braveboy.resto.ui.components.RestoButton
import com.braveboy.resto.ui.components.RestoButtonVariant
import com.braveboy.resto.ui.components.RestoCard
import com.braveboy.resto.ui.components.RestoDialog
import com.braveboy.resto.ui.components.RestoEmptyState
import com.braveboy.resto.ui.components.RestoLoadingState
import com.braveboy.resto.ui.components.RestoSearchField
import com.braveboy.resto.ui.components.RestoTextField
import com.braveboy.resto.ui.components.RestoTopBar
import com.braveboy.resto.ui.theme.RestoSpacing
import com.braveboy.resto.util.PersianFormatter

@Composable
fun CustomerScreen(
    viewModel: CustomerViewModel,
    modifier: Modifier = Modifier,
    currencyUnit: String = "تومان",
    onOpenChequesAndCredits: () -> Unit = {},
    onBackClick: () -> Unit = {}
) {
    val customers by viewModel.customers.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isAddCustomerDialogOpen by viewModel.isAddCustomerDialogOpen.collectAsState()
    val selectedCustomerForEdit by viewModel.selectedCustomerForEdit.collectAsState()
    val selectedCustomerForDetail by viewModel.selectedCustomerForDetail.collectAsState()
    val selectedCustomerSummary by viewModel.selectedCustomerSummary.collectAsState()
    val snackbarMessage by viewModel.snackbarMessage.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()

    val currencyUnit = stringResource(R.string.currency_unit)
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbarMessage()
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { com.braveboy.resto.ui.components.RestoSnackbarHost(snackbarHostState) },
        topBar = {
            RestoTopBar(
                title = stringResource(R.string.customers_title),
                onNavigationClick = onBackClick
            )
        },
        floatingActionButton = {
            if (customers.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { viewModel.openAddCustomerDialog() },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PersonAdd,
                        contentDescription = stringResource(R.string.add_new_customer)
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(top = innerPadding.calculateTopPadding())
                .fillMaxSize()
                .padding(horizontal = RestoSpacing.md)
        ) {
            Spacer(modifier = Modifier.height(RestoSpacing.sm))

            RestoSearchField(
                query = searchQuery,
                onQueryChange = { viewModel.setSearchQuery(it) },
                placeholder = stringResource(R.string.search_customer)
            )

            Spacer(modifier = Modifier.height(RestoSpacing.sm))

            if (isLoading && customers.isEmpty()) {
                RestoLoadingState(
                    modifier = Modifier.weight(1f),
                    message = stringResource(R.string.loading_customers)
                )
            } else if (customers.isEmpty()) {
                RestoEmptyState(
                    title = stringResource(R.string.no_customers_title),
                    description = stringResource(R.string.no_customers_desc),
                    actionText = stringResource(R.string.add_customer),
                    onActionClick = { viewModel.openAddCustomerDialog() },
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 100.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(customers, key = { it.id }) { customer ->
                        CustomerItemCard(
                            customer = customer,
                            currencyUnit = currencyUnit,
                            onClick = { viewModel.selectCustomerForDetail(customer) }
                        )
                    }
                }
            }
        }
    }

    // Consolidated Customer Form Dialog (For Add and Edit)
    if (isAddCustomerDialogOpen) {
        CustomerFormDialog(
            title = stringResource(R.string.add_new_customer),
            initialCustomer = null,
            confirmLoading = isSaving,
            onSubmit = { name, email, phone, address ->
                viewModel.addCustomer(name, email, phone, address)
            },
            onDismiss = { viewModel.closeAddCustomerDialog() }
        )
    }

    selectedCustomerForEdit?.let { customer ->
        CustomerFormDialog(
            title = stringResource(R.string.edit_customer_title),
            initialCustomer = customer,
            confirmLoading = isSaving,
            onSubmit = { name, email, phone, address ->
                viewModel.updateCustomer(
                    customer.copy(name = name, email = email, phone = phone, address = address)
                )
            },
            onDismiss = { viewModel.closeEditCustomer() }
        )
    }

    // Customer Detail Sheet
    selectedCustomerForDetail?.let { customer ->
        CustomerDetailSheet(
            customer = customer,
            summary = selectedCustomerSummary,
            currencyUnit = currencyUnit,
            onOpenChequesAndCredits = {
                viewModel.selectCustomerForDetail(null)
                onOpenChequesAndCredits()
            },
            onEditClick = {
                viewModel.selectCustomerForDetail(null)
                viewModel.openEditCustomer(customer)
            },
            onDismiss = { viewModel.selectCustomerForDetail(null) }
        )
    }
}

@Composable
fun CustomerItemCard(
    customer: Customer,
    currencyUnit: String,
    onClick: () -> Unit
) {
    val formattedSpent = "${PersianFormatter.formatTomans(customer.totalPurchases)} $currencyUnit"

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    // نام خالی/پیش‌فرض «(بی نام)» → آیکن ب؛ بدون پرانتز تنها
                    text = customer.name.trim()
                        .takeIf { it.isNotBlank() && !it.startsWith("(") }
                        ?.take(1)?.uppercase() ?: "ب",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = customer.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (customer.phone.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = PersianFormatter.toPersianDigits(customer.phone),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formattedSpent,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.total_spent),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun CustomerFormDialog(
    title: String,
    initialCustomer: Customer?,
    onSubmit: (name: String, email: String, phone: String, address: String) -> Unit,
    onDismiss: () -> Unit,
    confirmLoading: Boolean = false
) {
    var name by remember { mutableStateOf(initialCustomer?.name ?: "") }
    var phone by remember { mutableStateOf(initialCustomer?.phone ?: "") }
    var email by remember { mutableStateOf(initialCustomer?.email ?: "") }
    var address by remember { mutableStateOf(initialCustomer?.address ?: "") }
    var showErrors by remember { mutableStateOf(false) }

    val context = androidx.compose.ui.platform.LocalContext.current
    var hasContactsPermission by remember {
        mutableStateOf(
            androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.READ_CONTACTS
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasContactsPermission = isGranted
    }

    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickContact()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val contentResolver = context.contentResolver
                val cursor = contentResolver.query(uri, null, null, null, null)
                cursor?.use { c ->
                    if (c.moveToFirst()) {
                        val idIdx = c.getColumnIndex(ContactsContract.Contacts._ID)
                        val nameIdx = c.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME)
                        val hasPhoneIdx = c.getColumnIndex(ContactsContract.Contacts.HAS_PHONE_NUMBER)

                        if (nameIdx >= 0) {
                            val pickedName = c.getString(nameIdx)
                            if (!pickedName.isNullOrBlank()) {
                                name = pickedName
                            }
                        }

                        val contactId = if (idIdx >= 0) c.getString(idIdx) else ""
                        val hasPhone = if (hasPhoneIdx >= 0) c.getString(hasPhoneIdx) else "0"

                        if (hasPhone == "1" && contactId.isNotBlank()) {
                            val phoneCursor = contentResolver.query(
                                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                                null,
                                "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                                arrayOf(contactId),
                                null
                            )
                            phoneCursor?.use { pc ->
                                // Move to first to get the primary number
                                if (pc.moveToFirst()) {
                                    // There are multiple columns; we specifically want NORMALIZED_NUMBER or NUMBER
                                    var phoneIdx = pc.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NORMALIZED_NUMBER)
                                    if (phoneIdx < 0) {
                                        phoneIdx = pc.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                                    }
                                    if (phoneIdx >= 0) {
                                        val rawPhone = pc.getString(phoneIdx) ?: ""
                                        // Some contacts have spaces or dashes, strip them out.
                                        val clean = rawPhone.replace(Regex("[^0-9+]"), "")
                                        if (clean.isNotBlank()) {
                                            phone = clean
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                // Fallback if query fails
            }
        }
    }

    // P2-02: همان قاعدهٔ ViewModel (PhoneValidator) برای فرم و ذخیره
    val isPhoneValid = PhoneValidator.isValid(phone)

    RestoDialog(
        title = title,
        confirmText = stringResource(R.string.save_info),
        confirmLoading = confirmLoading,
        onConfirm = {
            if (isPhoneValid) {
                val finalName = name.trim().ifBlank { "(بی نام)" }
                onSubmit(finalName, email.trim(), phone.trim(), address.trim())
            } else {
                showErrors = true
            }
        },
        confirmEnabled = true,
        onDismissRequest = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(RestoSpacing.sm)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable { 
                        if (hasContactsPermission) {
                            contactPickerLauncher.launch(null) 
                        } else {
                            permissionLauncher.launch(android.Manifest.permission.READ_CONTACTS)
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Contacts,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "انتخاب از مخاطبین دستگاه",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            RestoTextField(
                value = name,
                onValueChange = { name = it },
                label = stringResource(R.string.customer_name_optional_label)
            )

            RestoTextField(
                value = phone,
                onValueChange = { phone = it },
                label = stringResource(R.string.phone_number_label) + " (اجباری - یونیک)",
                errorText = if (showErrors && !isPhoneValid) "شماره تماس معتبر نیست؛ مثال: ۰۹۱۲۱۲۳۴۵۶۷ یا تلفن ثابت با کد شهر" else null,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone)
            )

            RestoTextField(
                value = email,
                onValueChange = { email = it },
                label = stringResource(R.string.email_address_label),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Email)
            )

            RestoTextField(
                value = address,
                onValueChange = { address = it },
                label = stringResource(R.string.address_label),
                singleLine = false,
                maxLines = 2
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDetailSheet(
    customer: Customer,
    summary: PartyFinancialSummary = PartyFinancialSummary(),
    currencyUnit: String,
    onOpenChequesAndCredits: () -> Unit = {},
    onEditClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val formattedSpent = "${PersianFormatter.formatTomans(customer.totalPurchases)} $currencyUnit"

    RestoBottomSheet(
        onDismissRequest = onDismiss,
        title = customer.name,
        subtitle = stringResource(R.string.customer_profile)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = RestoSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(RestoSpacing.md)
        ) {
            RestoCard(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.total_purchases),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = formattedSpent,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = stringResource(R.string.loyalty_points_balance),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = stringResource(R.string.points_suffix, PersianFormatter.toPersianDigits(customer.loyaltyPoints)),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            if (summary.totalInvoiced > 0L || summary.totalExposure > 0L) {
                RestoCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "خلاصه حساب دفتری و چک‌ها",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("مانده نسیه باز:", fontSize = 12.sp)
                            Text(
                                "${PersianFormatter.formatTomans(summary.openCredit.toDouble())} $currencyUnit",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (summary.openCredit > 0L) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("چک‌های در جریان:", fontSize = 12.sp)
                            Text(
                                "${PersianFormatter.formatTomans(summary.chequesPending.toDouble())} $currencyUnit",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (summary.chequesBounced > 0L) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("چک برگشتی:", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                                Text(
                                    "${PersianFormatter.formatTomans(summary.chequesBounced.toDouble())} $currencyUnit",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        RestoButton(
                            text = "مدیریت چک‌ها و تسویه نسیه",
                            onClick = onOpenChequesAndCredits,
                            variant = RestoButtonVariant.Outlined,
                            compact = true,
                            fullWidth = true
                        )
                    }
                }
            }

            if (customer.phone.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Rounded.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(RestoSpacing.sm))
                    Text(
                        text = PersianFormatter.toPersianDigits(customer.phone),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }

            if (customer.email.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Rounded.Email, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(RestoSpacing.sm))
                    Text(text = customer.email, style = MaterialTheme.typography.bodyLarge)
                }
            }

            if (customer.address.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(RestoSpacing.sm))
                    Text(text = customer.address, style = MaterialTheme.typography.bodyLarge)
                }
            }

            Spacer(modifier = Modifier.height(RestoSpacing.sm))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(RestoSpacing.sm)
            ) {
                RestoButton(
                    text = stringResource(R.string.edit_profile),
                    onClick = onEditClick,
                    variant = RestoButtonVariant.Outlined,
                    modifier = Modifier.weight(1f)
                )

                RestoButton(
                    text = stringResource(R.string.close),
                    onClick = onDismiss,
                    variant = RestoButtonVariant.Primary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
