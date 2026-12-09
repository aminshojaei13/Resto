package com.braveboy.resto.ui.inventory

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.braveboy.resto.ui.components.RestoDialog
import com.braveboy.resto.util.PersianFormatter

/**
 * پرسش «قیمت فروش موجودی قبلی هم بالا برود؟»
 * دکمه‌ها تعداد و قیمت را صریح می‌گویند (بند ۸٫۳ سند، AC15):
 * «بله، هر ۲۰ عدد ۱۵۳٬۰۰۰» / «نه، ۲۰ عدد با ۱۲۰٬۰۰۰ بماند».
 */
@Composable
fun OldPriceDialog(
    productName: String,
    oldStockQty: Double,
    oldSalePrice: Long,
    newSalePrice: Long,
    currencyUnit: String,
    onApplyToAll: () -> Unit,
    onKeepOldPrice: () -> Unit
) {
    val qty = PersianFormatter.formatQuantity(oldStockQty)
    val newPrice = PersianFormatter.formatTomans(newSalePrice.toDouble())
    val oldPrice = PersianFormatter.formatTomans(oldSalePrice.toDouble())

    RestoDialog(
        title = "قیمت فروش موجودی قبلی",
        confirmText = "بله، هر $qty عدد $newPrice",
        dismissText = "نه، $qty عدد با $oldPrice بماند",
        onConfirm = onApplyToAll,
        onDismissRequest = onKeepOldPrice
    ) {
        Text(
            text = "از «$productName» هنوز $qty عدد با قیمت فروش $oldPrice $currencyUnit در انبار است.\n" +
                "قیمت فروش آن موجودی هم به $newPrice $currencyUnit برسد؟",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
