package com.braveboy.resto.ui.pos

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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCartCheckout
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.braveboy.resto.R
import com.braveboy.resto.data.model.CartItem
import com.braveboy.resto.data.model.Customer
import com.braveboy.resto.data.model.Product
import com.braveboy.resto.data.model.ProductUnit
import com.braveboy.resto.data.model.SalesChannel
import com.braveboy.resto.domain.inventory.Allocation
import com.braveboy.resto.domain.quantity.Quantity
import com.braveboy.resto.domain.unit.UnitCatalog
import com.braveboy.resto.ui.components.RestoDialog
import com.braveboy.resto.ui.components.RestoTextField
import com.braveboy.resto.ui.components.scrollOnFocus
import com.braveboy.resto.ui.theme.RestoTheme
import com.braveboy.resto.util.PersianFormatter
import com.braveboy.resto.util.PersianFormatter.toPersianDigits

@Composable
fun CartPanel(
    modifier: Modifier = Modifier,
    cartItems: List<CartItem>,
    productsById: Map<String, Product> = emptyMap(),
    activeWarehouseId: String = "",
    selectedChannel: SalesChannel = SalesChannel.WALK_IN,
    onSelectChannel: (SalesChannel) -> Unit = {},
    customerPhone: String = "",
    onCustomerPhoneChange: (String) -> Unit = {},
    customerName: String = "",
    onCustomerNameChange: (String) -> Unit = {},
    matchedCustomer: Customer? = null,
    invoiceNumber: String = "",
    onInvoiceNumberChange: (String) -> Unit = {},
    onUpdateQuantity: (CartItem, Double) -> Unit,
    onSetQuantity: (CartItem, Double) -> Unit = { item, qty ->
        onUpdateQuantity(
            item,
            Quantity.subtract(qty, item.quantity)
        )
    },
    onChangeUnit: (CartItem, ProductUnit) -> Unit = { _, _ -> },
    onRemoveItem: (String) -> Unit,
    onCheckoutClick: () -> Unit,
    onOpenCustomerPicker: () -> Unit = {},
    onClearCustomer: () -> Unit = {},
    onEditItemPricing: (CartItem, Double, Double, Double) -> Unit = { _, _, _, _ -> },
    layerSplits: Map<String, List<Allocation>> = emptyMap(),
    currencyUnit: String = stringResource(R.string.currency_unit)
) {
    val subtotal = cartItems.sumOf { it.subtotal }
    val discountTotal = cartItems.sumOf { it.discountAmount }
    val taxTotal = cartItems.sumOf { it.taxAmount }
    val grandTotal = cartItems.sumOf { it.total }
    val totalLineCount = cartItems.size

    var editingCartItem by remember { mutableStateOf<CartItem?>(null) }
    var quantityEditingCartItem by remember { mutableStateOf<CartItem?>(null) }

    Surface(
        modifier = modifier.fillMaxHeight(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .imePadding(),
            contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ShoppingBag,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.cart_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .background(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = CircleShape
                                )
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${toPersianDigits(totalLineCount)} قلم",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    OutlinedTextField(
                        value = invoiceNumber,
                        onValueChange = onInvoiceNumberChange,
                        label = {
                            Text(
                                "شماره فاکتور",
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .width(140.dp)
                            .scrollOnFocus()
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider()
            }

            // Cart Items List
            if (cartItems.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.ShoppingBag,
                                contentDescription = null,
                                modifier = Modifier.size(56.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.cart_empty),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(R.string.cart_empty_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            } else {
                items(cartItems, key = { it.id }) { item ->
                    val product = productsById[item.productId]
                    CartItemRow(
                        item = item,
                        product = product,
                        layerSplits = layerSplits[item.productId].orEmpty(),
                        currencyUnit = currencyUnit,
                        onQuantityChange = { delta -> onUpdateQuantity(item, delta) },
                        onOpenQuantityEditor = { quantityEditingCartItem = item },
                        onChangeUnit = { newUnit -> onChangeUnit(item, newUnit) },
                        onRemove = { onRemoveItem(item.id) },
                        onEditClick = { editingCartItem = item }
                    )
                }
            }

            // Customer Phone & Name Section (Above Summary Totals)
            item {
                HorizontalDivider()
                Spacer(modifier = Modifier.height(4.dp))
                CartPanelCustomerSection(
                    selectedChannel = selectedChannel,
                    onSelectChannel = onSelectChannel,
                    customerPhone = customerPhone,
                    onCustomerPhoneChange = onCustomerPhoneChange,
                    customerName = customerName,
                    onCustomerNameChange = onCustomerNameChange,
                    matchedCustomer = matchedCustomer,
                    onOpenCustomerPicker = onOpenCustomerPicker,
                    onClearCustomer = onClearCustomer
                )
            }

            // Summary Totals
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = MaterialTheme.shapes.large
                        )
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.subtotal_items),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "${com.braveboy.resto.util.PersianFormatter.formatTomans(subtotal)} $currencyUnit",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    if (discountTotal > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.discount),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = "-${
                                    com.braveboy.resto.util.PersianFormatter.formatTomans(
                                        discountTotal
                                    )
                                } $currencyUnit",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }

                    if (taxTotal > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.tax_plain),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "${
                                    com.braveboy.resto.util.PersianFormatter.formatTomans(
                                        taxTotal
                                    )
                                } $currencyUnit",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.grand_total),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${
                                com.braveboy.resto.util.PersianFormatter.formatTomans(
                                    grandTotal
                                )
                            } $currencyUnit",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Checkout Button
            item {
                Button(
                    onClick = onCheckoutClick,
                    enabled = cartItems.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ShoppingCartCheckout,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            R.string.checkout_and_invoice,
                            com.braveboy.resto.util.PersianFormatter.formatTomans(grandTotal),
                            currencyUnit
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    editingCartItem?.let { item ->
        EditCartItemDialog(
            item = item,
            currencyUnit = currencyUnit,
            onDismiss = { editingCartItem = null },
            onSubmit = { newPrice, discountPercent, taxRate ->
                onEditItemPricing(item, newPrice, discountPercent, taxRate)
                editingCartItem = null
            }
        )
    }

    quantityEditingCartItem?.let { item ->
        val product = productsById[item.productId]
        val availableBaseStock = product?.getStockForWarehouse(activeWarehouseId)
        val otherBaseInCart = cartItems
            .filter { it.productId == item.productId && it.variantId == item.variantId && it.id != item.id }
            .sumOf { it.baseQuantity }
        val maxBaseForLine =
            availableBaseStock?.let { Quantity.subtract(it, otherBaseInCart).coerceAtLeast(0.0) }

        QuantityEditorDialog(
            item = item,
            product = product,
            maxBaseForLine = maxBaseForLine,
            currencyUnit = currencyUnit,
            onDismiss = { quantityEditingCartItem = null },
            onChangeUnit = { newUnit ->
                onChangeUnit(item, newUnit)
                quantityEditingCartItem = null
            },
            onConfirm = { newQty ->
                onSetQuantity(item, newQty)
                quantityEditingCartItem = null
            }
        )
    }
}

@Composable
fun CartItemRow(
    item: CartItem,
    product: Product? = null,
    onQuantityChange: (Double) -> Unit,
    onOpenQuantityEditor: () -> Unit = {},
    onChangeUnit: (ProductUnit) -> Unit = {},
    onRemove: () -> Unit,
    onEditClick: () -> Unit = {},
    layerSplits: List<Allocation> = emptyList(),
    currencyUnit: String = stringResource(R.string.currency_unit)
) {
    val availableUnits = remember(product, item.unit) {
        product?.effectiveTradeUnits() ?: listOf(
            ProductUnit(
                unitName = item.unit.ifBlank { "عدد" },
                conversionToBase = item.conversionToBase.takeIf { it > 0.0 } ?: 1.0,
                salePrice = item.price,
                step = UnitCatalog.defaultStepFor(item.unit.ifBlank { "عدد" })
            )
        )
    }
    val activeUnitName = item.unit.ifBlank { product?.unit ?: "عدد" }
    val step = remember(product, activeUnitName) {
        product?.stepForUnit(activeUnitName) ?: UnitCatalog.defaultStepFor(activeUnitName)
    }
    var isUnitMenuExpanded by remember { mutableStateOf(false) }

    Card(
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
        ),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.productName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.variantName != null) {
                        Text(
                            text = item.variantName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onEditClick() }
                                .padding(vertical = 2.dp, horizontal = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "ویرایش قیمت و تخفیف",
                                tint = if (item.price <= 0.0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (item.price <= 0.0) {
                                    "تعیین قیمت ($activeUnitName)"
                                } else {
                                    "${PersianFormatter.formatTomans(item.price)} $currencyUnit / $activeUnitName"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (item.price <= 0.0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }

                        if (availableUnits.size > 1) {
                            Box {
                                Surface(
                                    onClick = { isUnitMenuExpanded = true },
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    tonalElevation = 1.dp
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(
                                            horizontal = 7.dp,
                                            vertical = 2.dp
                                        )
                                    ) {
                                        Text(
                                            text = activeUnitName,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowDropDown,
                                            contentDescription = "تغییر واحد",
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = isUnitMenuExpanded,
                                    onDismissRequest = { isUnitMenuExpanded = false }
                                ) {
                                    availableUnits.forEach { u ->
                                        val uPrice =
                                            product?.priceForUnit(u.unitName) ?: (u.salePrice
                                                ?: item.price)
                                        DropdownMenuItem(
                                            text = {
                                                Column {
                                                    Text(
                                                        text = u.unitName,
                                                        fontWeight = if (u.unitName == activeUnitName) FontWeight.Bold else FontWeight.Medium
                                                    )
                                                    Text(
                                                        text = "${
                                                            PersianFormatter.formatTomans(
                                                                uPrice
                                                            )
                                                        } $currencyUnit",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            },
                                            onClick = {
                                                isUnitMenuExpanded = false
                                                onChangeUnit(u)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        if (item.discountPercent > 0) {
                            Text(
                                text = "(${toPersianDigits(item.discountPercent.toInt())}٪ تخفیف)",
                                style = MaterialTheme.typography.labelSmall,
                                color = RestoTheme.colors.success
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.remove_item),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (layerSplits.size > 1) {
                val baseUnitLabel = product?.unit?.ifBlank { activeUnitName } ?: activeUnitName
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    layerSplits.forEach { split ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${PersianFormatter.formatQuantity(split.qty)} $baseUnitLabel",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "خرید ${PersianFormatter.formatTomans(split.unitCost.toDouble())}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // کنترل استاندارد کم و زیاد کردن + ورود مستقیم عددی/اعشاری
                RestoQuantityControl(
                    quantity = item.quantity,
                    unitLabel = activeUnitName,
                    step = step,
                    onDecrease = { onQuantityChange(-step) },
                    onIncrease = { onQuantityChange(step) },
                    onTapValue = onOpenQuantityEditor
                )

                Text(
                    text = "${PersianFormatter.formatTomans(item.total)} $currencyUnit",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * کنترل استاندارد کم/زیاد کردن مقدار در سبد خرید:
 * - دکمه‌های ۳۶dp با سطح لمسی مناسب
 * - گام هوشمند بر اساس واحد (مثلاً ۰٫۵ برای مثقال/کیلوگرم و ۱ برای عدد)
 * - وسطِ قابل لمس برای باز کردن کیپد عددی و انتخابگر سریع مقادیر زیاد یا اعشاری
 */
@Composable
private fun RestoQuantityControl(
    quantity: Double,
    unitLabel: String,
    step: Double,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    onTapValue: () -> Unit
) {
    val isAtMinimum = Quantity.toMicros(quantity) <= Quantity.toMicros(step)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(3.dp)
    ) {
        Surface(
            onClick = onDecrease,
            shape = RoundedCornerShape(9.dp),
            color = if (isAtMinimum) {
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
            } else {
                MaterialTheme.colorScheme.surface
            },
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isAtMinimum) Icons.Rounded.DeleteOutline else Icons.Rounded.Remove,
                    contentDescription = stringResource(R.string.decrease),
                    tint = if (isAtMinimum) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Surface(
            onClick = onTapValue,
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .defaultMinSize(minWidth = 74.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "${PersianFormatter.formatQuantity(quantity)} $unitLabel",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
        }

        Surface(
            onClick = onIncrease,
            shape = RoundedCornerShape(9.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.increase),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * ویرایشگر سریع مقدار کالا (کیپد عددی اعشاری + کلیدهای آماده + تعویض واحد).
 * مناسب برای مقادیر بزرگ (مثل ۱۵۰ عدد یا ۵۰۰ گرم) و مقادیر اعشاری دقیق (مثل ۱٫۵ مثقال یا ۰٫۷۵ کیلوگرم).
 */
@Composable
private fun QuantityEditorDialog(
    item: CartItem,
    product: Product?,
    maxBaseForLine: Double?,
    currencyUnit: String,
    onDismiss: () -> Unit,
    onChangeUnit: (ProductUnit) -> Unit,
    onConfirm: (Double) -> Unit
) {
    val availableUnits = remember(product, item.unit) {
        product?.effectiveTradeUnits() ?: listOf(
            ProductUnit(
                unitName = item.unit.ifBlank { "عدد" },
                conversionToBase = item.conversionToBase.takeIf { it > 0.0 } ?: 1.0,
                salePrice = item.price
            )
        )
    }
    val activeUnitName = item.unit.ifBlank { product?.unit ?: "عدد" }
    val conversion = item.conversionToBase.takeIf { it > 0.0 } ?: 1.0
    val allowDecimal =
        UnitCatalog.supportsDecimal(activeUnitName) || conversion != 1.0 || availableUnits.size > 1
    val maxInUnit = maxBaseForLine?.let { Quantity.divide(it, conversion) }

    var inputText by remember(item.id) {
        mutableStateOf(
            if (Quantity.isWholeNumber(item.quantity)) {
                item.quantity.toLong().toString()
            } else {
                java.math.BigDecimal.valueOf(item.quantity).stripTrailingZeros().toPlainString()
            }
        )
    }
    var hasEdited by remember(item.id) { mutableStateOf(false) }

    val parsedQty = Quantity.parseDecimal(inputText) ?: 0.0
    val isOverStock =
        maxInUnit != null && Quantity.toMicros(parsedQty) > Quantity.toMicros(maxInUnit)
    val isPositive = Quantity.toMicros(parsedQty) > 0L
    val liveLineTotal = item.copy(quantity = parsedQty).total
    val baseEquivalent = Quantity.multiply(parsedQty, conversion)
    val baseUnitName = product?.unit?.ifBlank { activeUnitName } ?: activeUnitName

    val presets = remember(activeUnitName) { UnitCatalog.quickPresetsFor(activeUnitName) }
    val addDeltas = remember(activeUnitName, allowDecimal) {
        if (allowDecimal && activeUnitName in listOf("مثقال", "کیلوگرم", "تن", "لیتر", "متر")) {
            listOf(0.5, 1.0, 5.0, 10.0)
        } else {
            listOf(1.0, 5.0, 10.0, 50.0)
        }
    }

    fun appendKey(key: String) {
        val base = if (!hasEdited) "" else inputText
        hasEdited = true
        when (key) {
            "." -> {
                if (!allowDecimal) return
                val cur = if (base.isEmpty()) "0" else base
                if (!cur.contains('.')) inputText = "$cur."
            }

            "00" -> {
                if (base.isNotEmpty() && base != "0") {
                    inputText = Quantity.normalizeDecimalInput("${base}00")
                }
            }

            else -> {
                val next = if (base == "0") key else "$base$key"
                inputText = Quantity.normalizeDecimalInput(next)
            }
        }
    }

    fun setExactValue(value: Double) {
        hasEdited = true
        inputText = if (Quantity.isWholeNumber(value)) {
            value.toLong().toString()
        } else {
            java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.productName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (maxInUnit != null) {
                            Text(
                                text = "موجودی قابل‌فروش: ${
                                    PersianFormatter.formatQuantity(
                                        maxInUnit
                                    )
                                } $activeUnitName",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.close)
                        )
                    }
                }

                // Unit switcher inside dialog when multiple units exist
                if (availableUnits.size > 1) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(availableUnits) { unit ->
                            val selected = unit.unitName.equals(activeUnitName, ignoreCase = true)
                            FilterChip(
                                selected = selected,
                                onClick = { if (!selected) onChangeUnit(unit) },
                                label = {
                                    Text(
                                        text = unit.unitName,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            )
                        }
                    }
                }

                // Numeric Readout
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isOverStock) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(
                        1.dp,
                        if (isOverStock) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary.copy(
                            alpha = 0.35f
                        )
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${toPersianDigits(inputText.ifBlank { "0" })} $activeUnitName",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isOverStock) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        val meta = buildList {
                            if (conversion != 1.0 && !activeUnitName.equals(
                                    baseUnitName,
                                    ignoreCase = true
                                )
                            ) {
                                add("معادل ${PersianFormatter.formatQuantity(baseEquivalent)} $baseUnitName")
                            }
                            add("${PersianFormatter.formatTomans(liveLineTotal)} $currencyUnit")
                        }.joinToString("  •  ")
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (isOverStock) {
                    val safeMax = maxInUnit ?: 0.0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "بیش از موجودی انبار است",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                        FilledTonalButton(
                            modifier = Modifier.height(28.dp),
                            onClick = { setExactValue(safeMax) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "حداکثر (${PersianFormatter.formatQuantity(safeMax)})",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }

                // Quick Preset Values
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(presets) { preset ->
                        Surface(
                            onClick = { setExactValue(preset) },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        ) {
                            Text(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                text = PersianFormatter.formatQuantity(preset),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Quick Add Deltas
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(addDeltas) { delta ->
                        Surface(
                            modifier = Modifier.weight(1F),
                            onClick = {
                                val next = Quantity.add(parsedQty, delta)
                                setExactValue(next)
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                        ) {
                            Text(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                text = "+ ${PersianFormatter.formatQuantity(delta)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Keypad Grid (LTR order for standard 1-2-3 / 4-5-6 / 7-8-9)
                val keypadRows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf(if (allowDecimal) "." else "00", "0", "BACK")
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    keypadRows.forEach { rowKeys ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowKeys.forEach { key ->
                                Surface(
                                    onClick = {
                                        when (key) {
                                            "BACK" -> {
                                                hasEdited = true
                                                inputText =
                                                    if (inputText.length <= 1) "" else inputText.dropLast(
                                                        1
                                                    )
                                            }

                                            else -> appendKey(key)
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (key == "BACK") MaterialTheme.colorScheme.surfaceContainerHighest
                                    else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (key == "BACK") {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                                contentDescription = "پاک کردن",
                                                modifier = Modifier.size(20.dp)
                                            )
                                        } else {
                                            Text(
                                                text = toPersianDigits(key),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Action Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            hasEdited = true
                            inputText = ""
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(44.dp)
                    ) {
                        Text("پاک", fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = { onConfirm(parsedQty) },
                        enabled = isPositive && !isOverStock,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Text(
                            text = "تایید مقدار",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun CartItemRowPreview() {
    RestoTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            CartItemRow(
                item = CartItem(
                    id = "cart-item-1",
                    orgId = "org1",
                    storeId = "store1",
                    productId = "p1",
                    productName = "قهوه اسپرسو دوبل",
                    variantName = "۱۰۰٪ عربیکا",
                    sku = "ESP-101",
                    barcode = "123456789",
                    price = 120000.0,
                    quantity = 2
                ),
                onQuantityChange = {},
                onRemove = {}
            )
        }
    }
}

@Preview(name = "Cart Panel Preview", showBackground = true, widthDp = 380, heightDp = 720)
@Composable
fun CartPanelPreview() {
    RestoTheme {
        CartPanel(
            cartItems = listOf(
                CartItem(
                    id = "1",
                    orgId = "org1",
                    storeId = "store1",
                    productId = "p1",
                    productName = "پیتزا سیر و استیک",
                    variantName = "دونفره",
                    sku = "PIZ-001",
                    barcode = "123456",
                    price = 320000.0,
                    quantity = 2,
                    discountPercent = 10.0,
                    taxRate = 0.09
                ),
                CartItem(
                    id = "2",
                    orgId = "org1",
                    storeId = "store1",
                    productId = "p2",
                    productName = "نوشابه قوطی کوکاکولا",
                    sku = "DRK-001",
                    barcode = "654321",
                    price = 25000.0,
                    quantity = 3,
                    taxRate = 0.09
                )
            ),
            customerPhone = "09123456789",
            customerName = "",
            matchedCustomer = Customer(
                id = "cust1",
                orgId = "org1",
                name = "علی محمدی",
                phone = "09123456789",
                loyaltyPoints = 150
            ),
            invoiceNumber = "1025",
            onUpdateQuantity = { _, _ -> },
            onRemoveItem = {},
            onCheckoutClick = {}
        )
    }
}

@Composable
fun CartPanelCustomerSection(
    selectedChannel: SalesChannel = SalesChannel.WALK_IN,
    onSelectChannel: (SalesChannel) -> Unit = {},
    customerPhone: String,
    onCustomerPhoneChange: (String) -> Unit,
    customerName: String,
    onCustomerNameChange: (String) -> Unit,
    matchedCustomer: Customer?,
    onOpenCustomerPicker: () -> Unit = {},
    onClearCustomer: () -> Unit = {}
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Sales Channel Chip Selection
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Storefront,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "کانال سفارش",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(SalesChannel.entries.size) { idx ->
                    val ch = SalesChannel.entries[idx]
                    FilterChip(
                        selected = selectedChannel == ch,
                        onClick = { onSelectChannel(ch) },
                        label = {
                            Text(
                                text = ch.titleFa,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (selectedChannel == ch) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "اطلاعات مشتری",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                FilledTonalButton(
                    onClick = onOpenCustomerPicker,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PersonSearch,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (matchedCustomer != null) "تغییر مشتری" else "+ انتخاب مشتری",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (matchedCustomer != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(RestoTheme.colors.successContainer)
                        .border(
                            width = 1.dp,
                            color = RestoTheme.colors.success.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = RestoTheme.colors.success,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = matchedCustomer.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = RestoTheme.colors.onSuccessContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "امتیاز باشگاه: ${toPersianDigits(matchedCustomer.loyaltyPoints)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = RestoTheme.colors.onSuccessContainer.copy(alpha = 0.8f)
                            )
                        }
                    }

                    IconButton(
                        onClick = onClearCustomer,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "حذف انتخاب مشتری",
                            tint = RestoTheme.colors.onSuccessContainer,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                modifier = Modifier
                    .fillMaxWidth()
                    .scrollOnFocus(),
                value = customerPhone,
                onValueChange = onCustomerPhoneChange,
                label = { Text("شماره تماس مشتری") },
                placeholder = if (matchedCustomer != null && customerPhone.isBlank()) {
                    { Text("بدون شماره ثبت‌شده — می‌توانید وارد کنید") }
                } else {
                    { Text("مثلاً: ۰۹۱۲۱۲۳۴۵۶۷") }
                },
                leadingIcon = {
                    Icon(imageVector = Icons.Rounded.Phone, contentDescription = null)
                },
                trailingIcon = {
                    if (customerPhone.isNotEmpty()) {
                        IconButton(onClick = { onCustomerPhoneChange("") }) {
                            Icon(imageVector = Icons.Rounded.Clear, contentDescription = null)
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true
            )

            if (matchedCustomer == null) {
                OutlinedTextField(
                    value = customerName,
                    onValueChange = onCustomerNameChange,
                    label = { Text("نام مشتری (اختیاری)") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Rounded.Badge, contentDescription = null)
                    },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .scrollOnFocus()
                )
            }
        }
    }
}

@Preview(name = "Customer Section Matched Preview", showBackground = true, widthDp = 360)
@Composable
fun CartPanelCustomerMatchedPreview() {
    RestoTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            CartPanelCustomerSection(
                customerPhone = "09123456789",
                onCustomerPhoneChange = {},
                customerName = "",
                onCustomerNameChange = {},
                matchedCustomer = Customer(
                    id = "cust1",
                    orgId = "org1",
                    name = "علی محمدی",
                    phone = "09123456789"
                )
            )
        }
    }
}

@Preview(name = "Customer Section New Preview", showBackground = true, widthDp = 360)
@Composable
fun CartPanelCustomerNewPreview() {
    RestoTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            CartPanelCustomerSection(
                customerPhone = "09998887766",
                onCustomerPhoneChange = {},
                customerName = "رضا رضایی",
                onCustomerNameChange = {},
                matchedCustomer = null
            )
        }
    }
}

@Preview(name = "Option 1 - Header Placement Preview", showBackground = true, widthDp = 360)
@Composable
fun InvoiceOption1HeaderPreview() {
    RestoTheme {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.ShoppingBag,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "سبد خرید",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedTextField(
                    value = "1025",
                    onValueChange = {},
                    label = {
                        Text(
                            "شماره فاکتور (پیش‌فرض: ۱۰۲۵)",
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.width(180.dp)
                )
            }
        }
    }
}

@Preview(name = "Option 2 - Dedicated Card Preview", showBackground = true, widthDp = 360)
@Composable
fun InvoiceOption2CardPreview() {
    RestoTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tag,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    OutlinedTextField(
                        value = "1025",
                        onValueChange = {},
                        label = { Text("شماره فاکتور (پیش‌فرض: ۱۰۲۵)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Preview(name = "Option 3 - Inside Summary Card Preview", showBackground = true, widthDp = 360)
@Composable
fun InvoiceOption3SummaryPreview() {
    RestoTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "شماره فاکتور:",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedTextField(
                            value = "1025",
                            onValueChange = {},
                            label = {
                                Text(
                                    "پیش‌فرض: ۱۰۲۵",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            singleLine = true,
                            modifier = Modifier.width(170.dp)
                        )
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "مبلغ کل:",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "۷۰۹,۵۹۰ تومان",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

private fun String.onlyDigits(): String = buildString {
    for (ch in this@onlyDigits) {
        when (ch) {
            in '0'..'9' -> append(ch)
            in '۰'..'۹' -> append('0' + (ch - '۰'))
        }
    }
}

@Composable
fun EditCartItemDialog(
    item: CartItem,
    listPrice: Double = item.price,
    currencyUnit: String = "تومان",
    onDismiss: () -> Unit,
    onSubmit: (newPrice: Double, discountPercent: Double, taxRate: Double) -> Unit
) {
    var priceText by remember {
        mutableStateOf(
            com.braveboy.resto.util.PersianFormatter.formatPriceInput(
                item.price.toLong().toString(),
                true
            )
        )
    }
    var discountText by remember {
        mutableStateOf(
            if (item.discountPercent > 0) item.discountPercent.toInt().toString() else "0"
        )
    }
    var taxRateText by remember {
        mutableStateOf(
            if (item.taxRate > 0) (item.taxRate * 100).toInt().toString() else "0"
        )
    }

    val newPrice = priceText.onlyDigits().toDoubleOrNull() ?: item.price
    val discountPercent = discountText.onlyDigits().toDoubleOrNull() ?: 0.0
    val taxRatePercent = taxRateText.onlyDigits().toDoubleOrNull() ?: 0.0
    val taxRateFraction = taxRatePercent / 100.0

    RestoDialog(
        title = "ویرایش قلم فاکتور",
        confirmText = "ثبت و اعمال تغییرات",
        onConfirm = {
            onSubmit(newPrice, discountPercent, taxRateFraction)
        },
        onDismissRequest = onDismiss
    ) {
        EditCartItemDialogContent(
            item = item,
            listPrice = listPrice,
            currencyUnit = currencyUnit,
            priceText = priceText,
            onPriceTextChange = { priceText = it },
            discountText = discountText,
            onDiscountTextChange = { discountText = it },
            taxRateText = taxRateText,
            onTaxRateTextChange = { taxRateText = it }
        )
    }
}

@Composable
fun EditCartItemDialogContent(
    modifier: Modifier = Modifier,
    item: CartItem,
    listPrice: Double = item.price,
    currencyUnit: String = "تومان",
    priceText: String,
    onPriceTextChange: (String) -> Unit,
    discountText: String,
    onDiscountTextChange: (String) -> Unit,
    taxRateText: String,
    onTaxRateTextChange: (String) -> Unit
) {
    val newPrice = priceText.onlyDigits().toDoubleOrNull() ?: item.price
    val discountPercent = discountText.onlyDigits().toDoubleOrNull() ?: 0.0
    val taxRatePercent = taxRateText.onlyDigits().toDoubleOrNull() ?: 0.0
    val taxRateFraction = taxRatePercent / 100.0

    val subtotal = newPrice * item.quantity
    val discountAmount = subtotal * (discountPercent / 100.0)
    val taxableAmount = (subtotal - discountAmount).coerceAtLeast(0.0)
    val taxAmount = taxableAmount * taxRateFraction
    val finalTotal = taxableAmount + taxAmount

    val priceDiff = newPrice - listPrice

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {

        // Product Title
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    MaterialTheme.colorScheme.surfaceContainerHigh,
                    RoundedCornerShape(12.dp)
                )
                .padding(12.dp)
        ) {
            Column {
                Text(
                    text = item.productName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (item.variantName != null) {
                    Text(
                        text = item.variantName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Price Field
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            RestoTextField(
                value = priceText,
                onValueChange = {
                    onPriceTextChange(
                        com.braveboy.resto.util.PersianFormatter.formatPriceInput(
                            it.onlyDigits(),
                            true
                        )
                    )
                },
                label = "قیمت فروش هر واحد",
                helperText = currencyUnit,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )

            if (priceDiff != 0.0) {
                val isDiscounted = priceDiff < 0
                Text(
                    text = if (isDiscounted)
                        "تفاوت: ${com.braveboy.resto.util.PersianFormatter.formatTomans(-priceDiff)} $currencyUnit تخفیف نسبت به لیست (${
                            com.braveboy.resto.util.PersianFormatter.formatTomans(
                                listPrice
                            )
                        })"
                    else
                        "تفاوت: ${com.braveboy.resto.util.PersianFormatter.formatTomans(priceDiff)} $currencyUnit افزایش نسبت به لیست (${
                            com.braveboy.resto.util.PersianFormatter.formatTomans(
                                listPrice
                            )
                        })",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDiscounted) RestoTheme.colors.success else MaterialTheme.colorScheme.primary
                )
            }
        }

        // Discount Chips & Input
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "تخفیف این ردیف (درصد)",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val presetDiscounts = listOf(0, 5, 10, 15, 20)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                presetDiscounts.forEach { pct ->
                    val isSelected = discountText.onlyDigits().toIntOrNull() == pct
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
                            .clickable { onDiscountTextChange(pct.toString()) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${toPersianDigits(pct)}٪",
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            RestoTextField(
                value = discountText,
                onValueChange = { onDiscountTextChange(it.onlyDigits()) },
                label = "درصد تخفیف دلخواه",
                helperText = "٪",
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
        }

        // Tax Rate Chips & Input
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "نرخ مالیات بر ارزش افزوده",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val isExempt = taxRatePercent == 0.0
                val isStandardTax = taxRatePercent == 10.0

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isExempt) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(
                            1.dp,
                            if (isExempt) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { onTaxRateTextChange("0") }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "معاف از مالیات (۰٪)",
                        fontSize = 12.sp,
                        fontWeight = if (isExempt) FontWeight.Bold else FontWeight.Medium,
                        color = if (isExempt) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isStandardTax) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(
                            1.dp,
                            if (isStandardTax) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { onTaxRateTextChange("10") }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "ارزش افزوده (۱۰٪)",
                        fontSize = 12.sp,
                        fontWeight = if (isStandardTax) FontWeight.Bold else FontWeight.Medium,
                        color = if (isStandardTax) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Calculation Summary Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    MaterialTheme.colorScheme.surfaceContainerLow,
                    RoundedCornerShape(12.dp)
                )
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                .padding(12.dp)
        ) {
            val unitLabel = item.unit.ifBlank { "عدد" }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "محاسبه نهایی ردیف (مقدار: ${PersianFormatter.formatQuantity(item.quantity)} $unitLabel)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "مبلغ خام ردیف:",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "${com.braveboy.resto.util.PersianFormatter.formatTomans(subtotal)} $currencyUnit",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (discountAmount > 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "− تخفیف (${toPersianDigits(discountPercent.toInt())}٪):",
                            fontSize = 11.sp,
                            color = RestoTheme.colors.success
                        )
                        Text(
                            "${com.braveboy.resto.util.PersianFormatter.formatTomans(discountAmount)} $currencyUnit-",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = RestoTheme.colors.success
                        )
                    }
                }
                if (taxAmount > 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "+ مالیات (${toPersianDigits(taxRatePercent.toInt())}٪):",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "${com.braveboy.resto.util.PersianFormatter.formatTomans(taxAmount)} $currencyUnit+",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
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
                            "🎯 مبلغ نهایی این ردیف:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            "${com.braveboy.resto.util.PersianFormatter.formatTomans(finalTotal)} $currencyUnit",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "Edit Cart Item Dialog Content Preview", showBackground = true, widthDp = 380)
@Composable
fun EditCartItemDialogContentPreview() {
    RestoTheme {
        Surface(
            modifier = Modifier.padding(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "ویرایش قلم فاکتور",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))
                EditCartItemDialogContent(
                    item = CartItem(
                        id = "1",
                        orgId = "org",
                        storeId = "st",
                        productId = "p1",
                        productName = "کیک شکلاتی مخصوص",
                        variantName = "اسلایس دونفره",
                        sku = "CAK-001",
                        barcode = "123",
                        price = 135000.0,
                        quantity = 2,
                        discountPercent = 10.0,
                        taxRate = 0.10
                    ),
                    listPrice = 150000.0,
                    currencyUnit = "تومان",
                    priceText = "۱۳۵,۰۰۰",
                    onPriceTextChange = {},
                    discountText = "10",
                    onDiscountTextChange = {},
                    taxRateText = "10",
                    onTaxRateTextChange = {}
                )
            }
        }
    }
}

@Preview(name = "Quantity Editor Dialog Preview", showBackground = true, widthDp = 400)
@Composable
fun QuantityEditorDialogPreview() {
    RestoTheme {
        QuantityEditorDialog(
            item = CartItem(
                id = "1",
                orgId = "org1",
                storeId = "store1",
                productId = "p1",
                productName = "کیک شکلاتی مخصوص",
                variantName = "اسلایس دونفره",
                sku = "CAK-001",
                barcode = "123456",
                price = 150000.0,
                quantity = 2.5,
                unit = "عدد",
                conversionToBase = 1.0,
                discountPercent = 10.0,
                taxRate = 0.09
            ),
            product = Product(
                id = "p1",
                orgId = "org1",
                sku = "CAK-001",
                barcode = "123456",
                name = "کیک شکلاتی مخصوص",
                price = 150000.0,
                costPrice = 100000.0,
                category = "دسر",
                unit = "عدد"
            ),
            maxBaseForLine = 50.0,
            currencyUnit = "تومان",
            onDismiss = {},
            onChangeUnit = {},
            onConfirm = {}
        )
    }
}



