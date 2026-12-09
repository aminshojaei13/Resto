package com.braveboy.resto.ui.inventory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import com.braveboy.resto.R
import com.braveboy.resto.data.model.Product
import com.braveboy.resto.data.model.Warehouse
import com.braveboy.resto.domain.quantity.Quantity
import com.braveboy.resto.ui.components.RestoBadge
import com.braveboy.resto.ui.components.RestoBadgeVariant
import com.braveboy.resto.ui.components.RestoDialog
import com.braveboy.resto.ui.components.RestoTextField
import com.braveboy.resto.ui.theme.RestoShapes
import com.braveboy.resto.ui.theme.RestoSpacing
import com.braveboy.resto.util.PersianFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockAdjustmentDialog(
    product: Product,
    warehouses: List<Warehouse>,
    activeWarehouseId: String,
    onSubmitAdjustment: (
        productId: String,
        warehouseId: String,
        delta: Double,
        reason: String,
        unit: String,
        conversionToBase: Double
    ) -> Unit,
    onDismiss: () -> Unit,
    confirmLoading: Boolean = false
) {
    var selectedWarehouse by remember {
        mutableStateOf(
            warehouses.find { it.id == activeWarehouseId }
                ?: warehouses.firstOrNull()
        )
    }
    var warehouseDropdownExpanded by remember { mutableStateOf(false) }

    val availableUnits = remember(product) { product.effectiveTradeUnits() }
    var selectedUnit by remember(product) { mutableStateOf(availableUnits.first()) }
    var unitDropdownExpanded by remember { mutableStateOf(false) }

    var quantityText by remember { mutableStateOf("1") }

    val reasons = listOf(
        "ضایعات، شکستگی و آسیب‌دیدگی",
        "کسری شمارش انبار",
        "مصرف داخلی",
        "گم شدن",
        "اصلاح خطا"
    )

    var selectedReason by remember { mutableStateOf(reasons.first()) }
    var reasonDropdownExpanded by remember { mutableStateOf(false) }

    val qtyValue = Quantity.parseDecimal(quantityText) ?: 0.0
    val delta = -qtyValue

    RestoDialog(
        title = stringResource(R.string.adjust_stock_title),
        confirmText = stringResource(R.string.save_stock_adjustment),
        confirmLoading = confirmLoading,
        onConfirm = {
            val whId = selectedWarehouse?.id ?: return@RestoDialog
            if (qtyValue > 0.0) {
                onSubmitAdjustment(
                    product.id,
                    whId,
                    delta,
                    selectedReason,
                    selectedUnit.unitName,
                    selectedUnit.conversionToBase
                )
            }
        },
        confirmEnabled = selectedWarehouse != null && qtyValue > 0.0,
        onDismissRequest = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(RestoSpacing.md)) {
            Column {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(RestoSpacing.xxs))
                Row {
                    Text(
                        text = "${stringResource(R.string.stock_code)} ${product.sku}  •  ",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val stockText = "موجودی کل: ${PersianFormatter.formatQuantity(product.getTotalStock())} ${product.unit}"
                    Text(
                        text = stockText,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (warehouses.isEmpty()) {
                RestoBadge(
                    text = stringResource(R.string.no_warehouses_registered),
                    variant = RestoBadgeVariant.Warning
                )
            } else {
                ExposedDropdownMenuBox(
                    expanded = warehouseDropdownExpanded,
                    onExpandedChange = { warehouseDropdownExpanded = it }
                ) {
                    val warehouseLabel = selectedWarehouse?.let {
                        val whStock = product.getStockForWarehouse(it.id)
                        "${it.name} (موجودی فعلی: ${PersianFormatter.formatQuantity(whStock)} ${product.unit})"
                    } ?: stringResource(R.string.select_warehouse_prompt)

                    OutlinedTextField(
                        value = warehouseLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.target_warehouse)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = warehouseDropdownExpanded) },
                        shape = RestoShapes.medium,
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )

                    ExposedDropdownMenu(
                        expanded = warehouseDropdownExpanded,
                        onDismissRequest = { warehouseDropdownExpanded = false }
                    ) {
                        warehouses.forEach { wh ->
                            val currentStock = product.getStockForWarehouse(wh.id)
                            val itemLabel = "${wh.name} (موجودی فعلی: ${PersianFormatter.formatQuantity(currentStock)} ${product.unit})"

                            DropdownMenuItem(
                                text = { Text(itemLabel) },
                                onClick = {
                                    selectedWarehouse = wh
                                    warehouseDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            Text(
                text = "برای افزایش موجودی از «ثبت کالا» با ثبت قیمت خرید و فروش استفاده کنید.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(RestoSpacing.xs)) {
                RestoTextField(
                    value = quantityText,
                    onValueChange = { input -> quantityText = Quantity.normalizeDecimalInput(input) },
                    label = stringResource(R.string.quantity_delta),
                    helperText = selectedUnit.unitName,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )

                if (availableUnits.size > 1) {
                    ExposedDropdownMenuBox(
                        expanded = unitDropdownExpanded,
                        onExpandedChange = { unitDropdownExpanded = it },
                        modifier = Modifier.weight(0.9f)
                    ) {
                        OutlinedTextField(
                            value = selectedUnit.unitName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("واحد") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitDropdownExpanded) },
                            shape = RestoShapes.medium,
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = unitDropdownExpanded,
                            onDismissRequest = { unitDropdownExpanded = false }
                        ) {
                            availableUnits.forEach { u ->
                                DropdownMenuItem(
                                    text = { Text(u.unitName) },
                                    onClick = {
                                        selectedUnit = u
                                        unitDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (selectedUnit.conversionToBase != 1.0 && qtyValue > 0.0) {
                val baseEq = Quantity.multiply(qtyValue, selectedUnit.conversionToBase)
                Text(
                    text = "معادل ${PersianFormatter.formatQuantity(baseEq)} ${product.unit} از انبار کسر می‌شود",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            ExposedDropdownMenuBox(
                expanded = reasonDropdownExpanded,
                onExpandedChange = { reasonDropdownExpanded = it }
            ) {
                OutlinedTextField(
                    value = selectedReason,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.adjustment_reason)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = reasonDropdownExpanded) },
                    shape = RestoShapes.medium,
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth()
                )

                ExposedDropdownMenu(
                    expanded = reasonDropdownExpanded,
                    onDismissRequest = { reasonDropdownExpanded = false }
                ) {
                    reasons.forEach { reason ->
                        DropdownMenuItem(
                            text = { Text(reason) },
                            onClick = {
                                selectedReason = reason
                                reasonDropdownExpanded = false
                            }
                        )
                    }
                }
            }
        }
    }
}
