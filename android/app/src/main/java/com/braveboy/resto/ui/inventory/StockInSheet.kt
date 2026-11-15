package com.braveboy.resto.ui.inventory

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.braveboy.resto.data.model.Product
import com.braveboy.resto.data.model.Warehouse
import com.braveboy.resto.domain.pricing.PricingEngine
import com.braveboy.resto.domain.pricing.SalePriceMode
import com.braveboy.resto.ui.components.RestoBottomSheet
import com.braveboy.resto.ui.components.RestoButton
import com.braveboy.resto.ui.components.RestoButtonVariant
import com.braveboy.resto.ui.components.RestoTextField
import com.braveboy.resto.ui.theme.RestoTheme
import com.braveboy.resto.util.PersianFormatter

/** دادهٔ نهایی شیت ثبت کالا. */
data class StockInInput(
    val warehouseId: String,
    val qty: Int,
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
 * شیت «ثبت کالا» — همان طراحی تأییدشدهٔ گام ۳: تعداد، بهای خرید، قیمت فروش،
 * بهای واقعی هر واحد و قیمت پیشنهادی، با قاعدهٔ «بدون قیمت، ثبت نمی‌شود».
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockInSheet(
    product: Product,
    warehouses: List<Warehouse>,
    activeWarehouseId: String,
    currencyUnit: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (StockInInput) -> Unit,
    markupBasisPoints: Int = 5_000,
    roundTo: Long = 1_000
) {
    var qtyText by remember { mutableStateOf("۱") }
    var unitCostText by remember { mutableStateOf("") }
    var salePriceText by remember { mutableStateOf("") }
    var updateSalePrice by remember { mutableStateOf(true) }

    var selectedWarehouse by remember {
        mutableStateOf(warehouses.find { it.id == activeWarehouseId } ?: warehouses.firstOrNull())
    }
    var warehouseExpanded by remember { mutableStateOf(false) }

    val qty = qtyText.onlyDigits().toIntOrNull() ?: 0
    val unitCost = unitCostText.toToman()
    val salePrice = salePriceText.toToman()

    val suggestedPrice = remember(unitCost, markupBasisPoints, roundTo) {
        if (unitCost <= 0L) 0L else
            PricingEngine.suggestSalePrice(
                landedUnitCost = unitCost,
                mode = SalePriceMode.MARKUP_PERCENT,
                markupValue = markupBasisPoints.toLong(),
                roundTo = roundTo
            )
    }

    val currentStock = selectedWarehouse?.let { product.stockQuantityByWarehouse[it.id] ?: 0 } ?: 0
    val isQtyValid = qty > 0
    val isUnitCostValid = unitCost > 0L
    val isSalePriceValid = salePrice > 0L
    val canSubmit = isQtyValid && isUnitCostValid && isSalePriceValid && selectedWarehouse != null && !isSaving

    RestoBottomSheet(
        onDismissRequest = onDismiss,
        title = "ثبت کالا",
        subtitle = "ورود به موجودی با قیمت خرید و قیمت فروش"
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {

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
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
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
                        text = "موجودی ${PersianFormatter.toPersianDigits(currentStock)} ${product.unit}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RestoTheme.colors.onSuccessContainer
                    )
                }
            }

            ExposedDropdownMenuBox(
                expanded = warehouseExpanded,
                onExpandedChange = { warehouseExpanded = it }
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

            // تعداد و قیمت خرید
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RestoTextField(
                    value = qtyText,
                    onValueChange = { qtyText = PersianFormatter.toPersianDigits(it.onlyDigits()) },
                    label = "تعداد",
                    helperText = product.unit,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = !isQtyValid,
                    errorText = if (!isQtyValid) "تعداد لازم است" else null,
                    modifier = Modifier.weight(1f)
                )
                RestoTextField(
                    value = unitCostText,
                    onValueChange = {
                        unitCostText = PersianFormatter.formatPriceInput(it.onlyDigits(), true)
                    },
                    label = "قیمت خرید هر واحد",
                    helperText = currencyUnit,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = !isUnitCostValid,
                    errorText = if (!isUnitCostValid) "بدون قیمت خرید ثبت نمی‌شود" else null,
                    modifier = Modifier.weight(1f)
                )
            }

            // قیمت خرید واقعی هر واحد
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(RestoTheme.colors.successContainer, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Column {
                    Text(
                        text = "قیمت خرید واقعی هر واحد",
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
                        text = "${PersianFormatter.toPersianDigits(qty)} × ${PersianFormatter.formatTomans(unitCost.toDouble())} $currencyUnit",
                        fontSize = 11.sp,
                        color = RestoTheme.colors.onSuccessContainer.copy(alpha = 0.75f)
                    )
                }
            }

            // قیمت فروش و پیشنهاد
            RestoTextField(
                value = salePriceText,
                onValueChange = {
                    salePriceText = PersianFormatter.formatPriceInput(it.onlyDigits(), true)
                },
                label = "قیمت فروش هر واحد",
                helperText = currencyUnit,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                isError = !isSalePriceValid,
                errorText = if (!isSalePriceValid) "قیمت فروش لازم است" else null
            )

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
                            text = "قیمت پیشنهادی برای فروش",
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
                text = "ثبت و افزودن به موجودی",
                fullWidth = true,
                enabled = canSubmit,
                isLoading = isSaving,
                onClick = {
                    val warehouse = selectedWarehouse ?: return@RestoButton
                    onSubmit(
                        StockInInput(
                            warehouseId = warehouse.id,
                            qty = qty,
                            unitCostToman = unitCost,
                            salePriceToman = salePrice,
                            updateProductSalePrice = updateSalePrice
                        )
                    )
                }
            )

            RestoButton(
                text = "انصراف",
                fullWidth = true,
                variant = RestoButtonVariant.Secondary,
                onClick = onDismiss
            )

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
