package com.braveboy.resto

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.braveboy.resto.data.model.Product
import com.braveboy.resto.data.model.Warehouse
import com.braveboy.resto.ui.inventory.StockInSheetContent
import com.braveboy.resto.ui.theme.RestoTheme
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * P3-12: خطای «قیمت فروش لازم است» فقط بعد از تعامل کاربر نمایش داده می‌شود.
 */
@RunWith(AndroidJUnit4::class)
class StockInSheetInstrumentedTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val product = Product(
        id = "p1",
        orgId = "org",
        sku = "SKU-1",
        barcode = "",
        name = "قهوه",
        price = 0.0,
        costPrice = 0.0,
        category = "نوشیدنی"
    )
    private val warehouse = Warehouse(
        id = "w1",
        storeId = "s1",
        orgId = "org",
        name = "انبار اصلی",
        code = "W1",
        address = ""
    )

    private fun setSheet() {
        composeRule.setContent {
            RestoTheme {
                StockInSheetContent(
                    product = product,
                    warehouses = listOf(warehouse),
                    activeWarehouseId = "w1",
                    currencyUnit = "ریال",
                    isSaving = false,
                    onDismiss = {},
                    onSubmit = {}
                )
            }
        }
    }

    @Test
    fun salePriceErrorIsHiddenBeforeInteraction() {
        setSheet()
        val errorShown = runCatching {
            composeRule.onNodeWithText("قیمت فروش لازم است").assertExists()
        }.isSuccess
        assertFalse("خطای قیمت فروش نباید قبل از تعامل کاربر دیده شود", errorShown)
    }

    @Test
    fun salePriceErrorAppearsAfterUserClearsField() {
        setSheet()
        // فیلد قیمت فروش در ابتدا خالی است؛ با تایپ و پاک کردن، خطا باید ظاهر شود.
        val salePriceField = composeRule.onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag("sale_price_field")))
        salePriceField.performTextInput("۱")
        salePriceField.performTextClearance()
        composeRule.onNodeWithText("قیمت فروش لازم است").assertIsDisplayed()
    }
}
