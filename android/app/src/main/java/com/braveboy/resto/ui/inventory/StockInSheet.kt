package com.braveboy.resto.ui.inventory

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.braveboy.resto.data.model.Product
import com.braveboy.resto.data.model.Warehouse
import com.braveboy.resto.domain.money.Money
import com.braveboy.resto.domain.pricing.PricingEngine
import com.braveboy.resto.domain.pricing.SalePriceMode
import com.braveboy.resto.domain.quantity.Quantity
import com.braveboy.resto.ui.components.RestoButton
import com.braveboy.resto.ui.components.RestoButtonVariant
import com.braveboy.resto.ui.components.RestoTextField
import com.braveboy.resto.ui.components.RestoTopBar
import com.braveboy.resto.ui.theme.RestoTheme
import com.braveboy.resto.util.PersianFormatter

/** دادهٔ نهایی افزایش موجودی کالا. */
data class StockInInput(
    val supplierId: String,
    val supplierName: String,
    val warehouseId: String,
    val qty: Double,
    val unit: String = "",
    val conversionToBase: Double = 1.0,
    val unitCostToman: Long,
    val salePriceToman: Long,
    val updateProductSalePrice: Boolean
)

/** ارقام فارسی و لاتین را به رقم لاتین تبدیل می‌کند تا ورودی کاربر هر شکلی بود قابل محاسبه باشد. */
private fun String.onlyDigits(): String = buildString {
    for (ch in this@onlyDigits) {
        when (ch) {
            in '0'..'9' -> append(ch)
            in '۰'..'۹' -> append('0' + (ch - '۰'))
        }
    }
}

private fun String.toToman(): Long = onlyDigits().take(15).toLongOrNull() ?: 0L

/**
 * صفحه مجزای «افزایش موجودی» — ثبت فاکتور خرید و افزایش موجودی کالا.
 */
@Composable
fun StockInScreen(
    product: Product,
    warehouses: List<Warehouse>,
    suppliers: List<com.braveboy.resto.data.model.Supplier>,
    activeWarehouseId: String,
    currencyUnit: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onAddSupplierClick: () -> Unit = {},
    onSubmit: (StockInInput) -> Unit,
    roundTo: Long = 1_000
) {
    Scaffold(
        topBar = {
            RestoTopBar(
                title = "افزایش موجودی",
                onNavigationClick = onDismiss
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            StockInSheetContent(
                product = product,
                warehouses = warehouses,
                suppliers = suppliers,
                activeWarehouseId = activeWarehouseId,
                currencyUnit = currencyUnit,
                isSaving = isSaving,
                onDismiss = onDismiss,
                onAddSupplierClick = onAddSupplierClick,
                onSubmit = onSubmit,
                roundTo = roundTo
            )
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockInSheetContent(
    modifier: Modifier = Modifier,
    product: Product,
    warehouses: List<Warehouse>,
    suppliers: List<com.braveboy.resto.data.model.Supplier>,
    activeWarehouseId: String,
    currencyUnit: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onAddSupplierClick: () -> Unit = {},
    onSubmit: (StockInInput) -> Unit,
    roundTo: Long = 1_000
) {
    var qtyText by remember { mutableStateOf("") }
    var unitCostText by remember { mutableStateOf("") }
    var salePriceText by remember { mutableStateOf("") }
    var salePriceTouched by remember { mutableStateOf(false) }
    var updateSalePrice by remember { mutableStateOf(true) }

    var selectedMarkupPercent by remember { mutableIntStateOf(30) }
    var isCustomMarkup by remember { mutableStateOf(false) }
    var customMarkupText by remember { mutableStateOf("30") }

    var selectedWarehouse by remember {
        mutableStateOf(warehouses.find { it.id == activeWarehouseId } ?: warehouses.firstOrNull())
    }
    var warehouseExpanded by remember { mutableStateOf(false) }

    val availableUnits = remember(product) { product.effectiveTradeUnits() }
    var selectedUnit by remember(product.id) { mutableStateOf(availableUnits.first()) }
    var unitExpanded by remember { mutableStateOf(false) }

    val qty = Quantity.parseDecimal(qtyText) ?: 0.0
    val unitCost = unitCostText.toToman()
    val salePrice = salePriceText.toToman()

    val activeMarkupPercent = if (isCustomMarkup) {
        customMarkupText.onlyDigits().toIntOrNull() ?: 0
    } else {
        selectedMarkupPercent
    }

    val activeMarkupBp = (activeMarkupPercent * 100).toLong()

    val suggestedPrice = remember(unitCost, activeMarkupBp, roundTo) {
        if (unitCost <= 0L || activeMarkupBp <= 0L) 0L else
            PricingEngine.suggestSalePrice(
                landedUnitCost = unitCost,
                mode = SalePriceMode.MARKUP_PERCENT,
                markupValue = activeMarkupBp,
                roundTo = roundTo
            )
    }

    val currentStock = selectedWarehouse?.let { product.stockQuantityByWarehouse[it.id] ?: 0.0 } ?: 0.0
    val isQtyValid = Quantity.toMicros(qty) > 0L
    val isUnitCostValid = unitCost > 0L
    val effectiveSalePrice = if (salePrice > 0L) salePrice
    else if (suggestedPrice > 0L) suggestedPrice
    else com.braveboy.resto.domain.money.MoneyAdapter.toLong(product.priceForUnit(selectedUnit.unitName))
    val isSalePriceValid = effectiveSalePrice > 0L
    val canSubmit =
        isQtyValid && isUnitCostValid && isSalePriceValid && selectedWarehouse != null && !isSaving

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {

        // کالا و انبار
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = product.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Box(
                modifier = Modifier
                    .background(RestoTheme.colors.successContainer, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "موجودی ${PersianFormatter.formatQuantity(currentStock)} ${product.unit}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = RestoTheme.colors.onSuccessContainer
                )
            }
        }

        // انتخاب تامین‌کننده و انبار در یک سطر
        var supplierExpanded by remember { mutableStateOf(false) }
        var selectedSupplier by remember { mutableStateOf<com.braveboy.resto.data.model.Supplier?>(null) }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // تامین کننده
            ExposedDropdownMenuBox(
                expanded = supplierExpanded,
                onExpandedChange = { supplierExpanded = it },
                modifier = Modifier.weight(1f)
            ) {
                OutlinedTextField(
                    value = selectedSupplier?.name ?: "نامشخص",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("تأمین‌کننده") },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = supplierExpanded,
                    onDismissRequest = { supplierExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("تأمین‌کننده نامشخص") },
                        onClick = {
                            selectedSupplier = null
                            supplierExpanded = false
                        }
                    )
                    suppliers.forEach { supplier ->
                        DropdownMenuItem(
                            text = { Text(supplier.name) },
                            onClick = {
                                selectedSupplier = supplier
                                supplierExpanded = false
                            },
                            contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                        )
                    }
                    androidx.compose.material3.HorizontalDivider()
                    DropdownMenuItem(
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "افزودن تأمین‌کننده جدید",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                            }
                        },
                        onClick = {
                            supplierExpanded = false
                            onAddSupplierClick()
                        }
                    )
                }
            }

            // انبار
            ExposedDropdownMenuBox(
                expanded = warehouseExpanded,
                onExpandedChange = { warehouseExpanded = it },
                modifier = Modifier.weight(1f)
            ) {
                OutlinedTextField(
                    value = selectedWarehouse?.name ?: "انتخاب انبار",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("انبار") },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = warehouseExpanded,
                    onDismissRequest = { warehouseExpanded = false }
                ) {
                    warehouses.forEach { warehouse ->
                        DropdownMenuItem(
                            text = { Text(warehouse.name) },
                            onClick = {
                                selectedWarehouse = warehouse
                                warehouseExpanded = false
                            },
                            contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                        )
                    }
                }
            }
        }

        // واحد ورود (اگر کالا چندواحدی است)
        if (availableUnits.size > 1) {
            ExposedDropdownMenuBox(
                expanded = unitExpanded,
                onExpandedChange = { unitExpanded = it }
            ) {
                OutlinedTextField(
                    value = if (selectedUnit.conversionToBase == 1.0) {
                        "${selectedUnit.unitName} (واحد پایه)"
                    } else {
                        "${selectedUnit.unitName} (معادل ${PersianFormatter.formatQuantity(selectedUnit.conversionToBase)} ${product.unit})"
                    },
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("واحد ورود / خرید") },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = unitExpanded,
                    onDismissRequest = { unitExpanded = false }
                ) {
                    availableUnits.forEach { u ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (u.conversionToBase == 1.0) "${u.unitName} (واحد پایه)"
                                    else "${u.unitName} (هر ۱ ${u.unitName} = ${PersianFormatter.formatQuantity(u.conversionToBase)} ${product.unit})"
                                )
                            },
                            onClick = {
                                selectedUnit = u
                                unitExpanded = false
                            },
                            contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                        )
                    }
                }
            }
        }

        // تعداد و قیمت خرید
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            RestoTextField(
                value = qtyText,
                onValueChange = { qtyText = Quantity.normalizeDecimalInput(it) },
                label = "مقدار",
                helperText = if (selectedUnit.conversionToBase != 1.0 && qty > 0.0) {
                    "${selectedUnit.unitName} (معادل ${PersianFormatter.formatQuantity(Quantity.multiply(qty, selectedUnit.conversionToBase))} ${product.unit})"
                } else {
                    selectedUnit.unitName
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                isError = !isQtyValid,
                errorText = if (!isQtyValid) "مقدار لازم است" else null,
                modifier = Modifier.weight(1f)
            )
            RestoTextField(
                value = unitCostText,
                onValueChange = {
                    unitCostText = PersianFormatter.formatPriceInput(it.onlyDigits(), true)
                },
                label = "قیمت خرید هر ${selectedUnit.unitName}",
                helperText = currencyUnit,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                isError = !isUnitCostValid,
                errorText = if (!isUnitCostValid) "بدون قیمت خرید ثبت نمی‌شود" else null,
                modifier = Modifier.weight(1f)
            )
        }

        // قیمت خرید واقعی هر واحد انتخاب‌شده (+ معادل واحد پایه)
        val unitFactorMicros = Quantity.toMicros(selectedUnit.conversionToBase.takeIf { it > 0.0 } ?: 1.0)
        val baseUnitCostPreview = if (selectedUnit.conversionToBase == 1.0 || unitCost <= 0L) unitCost
        else Money.roundMulDiv(unitCost, Quantity.SCALE, unitFactorMicros).coerceAtLeast(1L)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(RestoTheme.colors.successContainer, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Column {
                Text(
                    text = "قیمت خرید واقعی هر ${selectedUnit.unitName}",
                    fontSize = 12.sp,
                    color = RestoTheme.colors.onSuccessContainer
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${PersianFormatter.formatTomans(unitCost.toDouble())} $currencyUnit",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = RestoTheme.colors.onSuccessContainer
                )
                Text(
                    text = "${PersianFormatter.formatQuantity(qty)} ${selectedUnit.unitName} × ${
                        PersianFormatter.formatTomans(
                            unitCost.toDouble()
                        )
                    } $currencyUnit",
                    fontSize = 11.sp,
                    color = RestoTheme.colors.onSuccessContainer.copy(alpha = 0.75f)
                )
                if (selectedUnit.conversionToBase != 1.0 && unitCost > 0L) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "معادل هر ${product.unit}: ${PersianFormatter.formatTomans(baseUnitCostPreview.toDouble())} $currencyUnit",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = RestoTheme.colors.onSuccessContainer
                    )
                }
            }
        }

        // چیپ‌های درصد سود (مارک‌آپ)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "درصد سود پیشنهادی (مارک‌آپ)",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val presetMarkups = listOf(15, 20, 25, 30, 50)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                presetMarkups.forEach { percent ->
                    val isSelected = selectedMarkupPercent == percent && !isCustomMarkup
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            .border(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable {
                                isCustomMarkup = false
                                selectedMarkupPercent = percent
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${PersianFormatter.toPersianDigits(percent)}٪",
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                val isCustomSelected = isCustomMarkup
                Box(
                    modifier = Modifier
                        .weight(1.3f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isCustomSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                        .border(
                            1.dp,
                            if (isCustomSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable {
                            isCustomMarkup = true
                        }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isCustomSelected && customMarkupText.isNotBlank()) "${
                            PersianFormatter.toPersianDigits(
                                customMarkupText
                            )
                        }٪" else "سفارشی...",
                        fontSize = 12.sp,
                        fontWeight = if (isCustomSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isCustomSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (isCustomMarkup) {
                RestoTextField(
                    value = customMarkupText,
                    onValueChange = { customMarkupText = it.onlyDigits() },
                    label = "درصد سود دلخواه",
                    helperText = "٪",
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        }

        // کارت توضیحات و تفکیک فرمول محاسبه
        if (unitCost > 0L && activeMarkupPercent > 0) {
            val rawMarkupAmount = Money.percentOf(unitCost, activeMarkupPercent * 100)
            val rawTotalPrice = unitCost + rawMarkupAmount

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        MaterialTheme.colorScheme.surfaceContainerLow,
                        RoundedCornerShape(12.dp)
                    )
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(12.dp)
                    )
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "فرمول محاسبه قیمت پیشنهادی (سود ${
                            PersianFormatter.toPersianDigits(
                                activeMarkupPercent
                            )
                        }٪)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "قیمت خرید پایه:",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "${PersianFormatter.formatTomans(unitCost.toDouble())} $currencyUnit",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "+ سود (${PersianFormatter.toPersianDigits(activeMarkupPercent)}٪):",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "${PersianFormatter.formatTomans(rawMarkupAmount.toDouble())} $currencyUnit",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "= حاصل محاسبه:",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "${PersianFormatter.formatTomans(rawTotalPrice.toDouble())} $currencyUnit",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .background(
                            MaterialTheme.colorScheme.primaryContainer,
                            RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "🎯 قیمت پیشنهادی گردشده (ضریب ۱٬۰۰۰):",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            "${PersianFormatter.formatTomans(suggestedPrice.toDouble())} $currencyUnit",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        val baseSalePreview = if (selectedUnit.conversionToBase == 1.0 || effectiveSalePrice <= 0L) effectiveSalePrice
        else Money.roundMulDiv(effectiveSalePrice, Quantity.SCALE, unitFactorMicros).coerceAtLeast(1L)

        // قیمت فروش و پیشنهاد
        RestoTextField(
            value = salePriceText,
            modifier = Modifier.testTag("sale_price_field"),
            onValueChange = {
                salePriceTouched = true
                salePriceText = PersianFormatter.formatPriceInput(it.onlyDigits(), true)
            },
            label = "قیمت فروش هر ${selectedUnit.unitName}",
            helperText = if (selectedUnit.conversionToBase != 1.0 && effectiveSalePrice > 0L) {
                "$currencyUnit • معادل هر ${product.unit}: ${PersianFormatter.formatTomans(baseSalePreview.toDouble())} $currencyUnit"
            } else {
                currencyUnit
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            isError = salePriceTouched && !isSalePriceValid,
            errorText = if (salePriceTouched && !isSalePriceValid) "قیمت فروش لازم است" else null
        )

        if (unitCost > 0L && effectiveSalePrice in 1L until unitCost) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.errorContainer, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "هشدار: قیمت فروش هر ${selectedUnit.unitName} از قیمت خرید کمتر است و فروش این کالا با زیان ثبت می‌شود.",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }

        if (suggestedPrice > 0L) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                        RoundedCornerShape(12.dp)
                    )
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "قیمت پیشنهادی برای فروش (سود ${
                            PersianFormatter.toPersianDigits(
                                activeMarkupPercent
                            )
                        }٪)",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${PersianFormatter.formatTomans(suggestedPrice.toDouble())} $currencyUnit",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Box(
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
                        .clickable {
                            salePriceText = PersianFormatter.formatPriceInput(
                                suggestedPrice.toString(),
                                true
                            )
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "اعمال",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "قیمت فروش کالا هم به‌روز شود",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Switch(checked = updateSalePrice, onCheckedChange = { updateSalePrice = it })
        }

        RestoButton(
            text = "ثبت خرید",
            fullWidth = true,
            enabled = canSubmit,
            isLoading = isSaving,
            onClick = {
                val warehouse = selectedWarehouse ?: return@RestoButton
                onSubmit(
                    StockInInput(
                        supplierId = selectedSupplier?.id ?: "",
                        supplierName = selectedSupplier?.name ?: "تأمین‌کننده نامشخص",
                        warehouseId = warehouse.id,
                        qty = qty,
                        unit = selectedUnit.unitName,
                        conversionToBase = selectedUnit.conversionToBase,
                        unitCostToman = unitCost,
                        salePriceToman = effectiveSalePrice,
                        updateProductSalePrice = updateSalePrice
                    )
                )
            }
        )

        RestoButton(
            text = "انصراف",
            fullWidth = true,
            variant = RestoButtonVariant.Destructive,
            onClick = onDismiss
        )

        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Preview(name = "Stock In Screen Preview", showBackground = true, widthDp = 380, heightDp = 640)
@Composable
fun StockInScreenPreview() {
    RestoTheme {
        StockInScreen(
            product = Product(
                id = "1",
                orgId = "org",
                sku = "PRD-001",
                barcode = "123456",
                name = "کیک شکلاتی مخصوص",
                description = "کیک شکلاتی",
                price = 150000.0,
                costPrice = 0.0,
                category = "شیرینی",
                unit = "عدد",
                stockQuantityByWarehouse = mapOf("wh1" to 20.0)
            ),
            warehouses = listOf(
                Warehouse(
                    id = "wh1",
                    storeId = "st1",
                    orgId = "org",
                    name = "انبار مرکزی",
                    code = "WH1",
                    address = "تهران"
                )
            ),
            suppliers = emptyList(),
            activeWarehouseId = "wh1",
            currencyUnit = "تومان",
            isSaving = false,
            onDismiss = {},
            onSubmit = {}
        )
    }
}
