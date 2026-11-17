package com.braveboy.resto.ui.pos

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCartCheckout
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.braveboy.resto.ui.components.scrollOnFocus
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.braveboy.resto.R
import com.braveboy.resto.data.model.CartItem
import com.braveboy.resto.data.model.Customer
import com.braveboy.resto.data.model.SalesChannel
import com.braveboy.resto.domain.inventory.Allocation
import com.braveboy.resto.ui.theme.RestoTheme
import com.braveboy.resto.util.PersianFormatter.toPersianDigits

@Composable
fun CartPanel(
    modifier: Modifier = Modifier,
    cartItems: List<CartItem>,
    selectedChannel: SalesChannel = SalesChannel.WALK_IN,
    onSelectChannel: (SalesChannel) -> Unit = {},
    customerPhone: String = "",
    onCustomerPhoneChange: (String) -> Unit = {},
    customerName: String = "",
    onCustomerNameChange: (String) -> Unit = {},
    matchedCustomer: Customer? = null,
    invoiceNumber: String = "",
    onInvoiceNumberChange: (String) -> Unit = {},
    onUpdateQuantity: (CartItem, Int) -> Unit,
    onApplyDiscount: (String, Double) -> Unit,
    onRemoveItem: (String) -> Unit,
    onClearCart: () -> Unit,
    onCheckoutClick: () -> Unit,
    layerSplits: Map<String, List<Allocation>> = emptyMap(),
    currencyUnit: String = stringResource(R.string.currency_unit)
) {
    val subtotal = cartItems.sumOf { it.subtotal }
    val discountTotal = cartItems.sumOf { it.discountAmount }
    val taxTotal = cartItems.sumOf { it.taxAmount }
    val grandTotal = cartItems.sumOf { it.total }
    val totalItemCount = cartItems.sumOf { it.quantity }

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
                                text = toPersianDigits(totalItemCount),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    OutlinedTextField(
                        value = invoiceNumber,
                        onValueChange = onInvoiceNumberChange,
                        label = { Text("شماره فاکتور", style = MaterialTheme.typography.labelSmall) },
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
                    CartItemRow(
                        item = item,
                        layerSplits = layerSplits[item.productId].orEmpty(),
                        currencyUnit = currencyUnit,
                        onQuantityChange = { delta -> onUpdateQuantity(item, delta) },
                        onRemove = { onRemoveItem(item.id) },
                        onApplyDiscount = { percent -> onApplyDiscount(item.id, percent) }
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
                    matchedCustomer = matchedCustomer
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
                                text = "-${com.braveboy.resto.util.PersianFormatter.formatTomans(discountTotal)} $currencyUnit",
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
                                text = "${com.braveboy.resto.util.PersianFormatter.formatTomans(taxTotal)} $currencyUnit",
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
                            text = "${com.braveboy.resto.util.PersianFormatter.formatTomans(grandTotal)} $currencyUnit",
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
                    Icon(imageVector = Icons.Rounded.ShoppingCartCheckout, contentDescription = null)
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
}

@Composable
fun CartItemRow(
    item: CartItem,
    onQuantityChange: (Int) -> Unit,
    onRemove: () -> Unit,
    onApplyDiscount: (Double) -> Unit,
    layerSplits: List<Allocation> = emptyList(),
    currencyUnit: String = stringResource(R.string.currency_unit)
) {
    Card(
        border = BorderStroke(width = 1.dp, color = MaterialTheme.colorScheme.primary),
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
                    Text(
                        text = "${com.braveboy.resto.util.PersianFormatter.formatTomans(item.price)} $currencyUnit",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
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
                                text = "${toPersianDigits(split.qty)} × ${com.braveboy.resto.util.PersianFormatter.formatTomans(item.price)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "خرید ${com.braveboy.resto.util.PersianFormatter.formatTomans(split.unitCost.toDouble())}",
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
                // Quantity buttons
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = CircleShape
                        )
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    OutlinedIconButton(
                        onClick = { onQuantityChange(-1) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = stringResource(R.string.decrease),
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Text(
                        text = toPersianDigits(item.quantity),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )

                    OutlinedIconButton(
                        onClick = { onQuantityChange(1) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.increase),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Text(
                    text = "${com.braveboy.resto.util.PersianFormatter.formatTomans(item.total)} $currencyUnit",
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
                onRemove = {},
                onApplyDiscount = {}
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
            onApplyDiscount = { _, _ -> },
            onRemoveItem = {},
            onClearCart = {},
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
    matchedCustomer: Customer?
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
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

            OutlinedTextField(
                modifier = Modifier
                    .fillMaxWidth()
                    .scrollOnFocus(),
                value = customerPhone,
                onValueChange = onCustomerPhoneChange,
                label = { Text("شماره همراه مشتری") },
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
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true
            )

            if (matchedCustomer != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(RestoTheme.colors.successContainer)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = RestoTheme.colors.success,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "مشتری شناخته‌شده: ${matchedCustomer.name}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = RestoTheme.colors.onSuccessContainer
                    )
                }
            } else if (customerPhone.isNotBlank()) {
                OutlinedTextField(
                    value = customerName,
                    onValueChange = onCustomerNameChange,
                    label = { Text("نام مشتری (اختیاری - پیش‌فرض: بی نام)") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Rounded.Badge, contentDescription = null)
                    },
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
                    label = { Text("شماره فاکتور (پیش‌فرض: ۱۰۲۵)", style = MaterialTheme.typography.labelSmall) },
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
                            label = { Text("پیش‌فرض: ۱۰۲۵", style = MaterialTheme.typography.labelSmall) },
                            singleLine = true,
                            modifier = Modifier.width(170.dp)
                        )
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("مبلغ کل:", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("۷۰۹,۵۹۰ تومان", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}
