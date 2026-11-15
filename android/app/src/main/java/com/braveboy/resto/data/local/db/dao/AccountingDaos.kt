package com.braveboy.resto.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.braveboy.resto.data.local.db.entity.AppSettingsEntity
import com.braveboy.resto.data.local.db.entity.ExpenseCategoryEntity
import com.braveboy.resto.data.local.db.entity.PriceChangeEntity
import com.braveboy.resto.data.local.db.entity.PurchaseItemEntity
import com.braveboy.resto.data.local.db.entity.SalesInvoiceEntity
import com.braveboy.resto.data.local.db.entity.SalesLineEntity
import com.braveboy.resto.data.local.db.entity.StockLayerEntity
import com.braveboy.resto.data.local.db.entity.StockMoveEntity
import kotlinx.coroutines.flow.Flow

data class StockRow(
    val productId: String,
    val qty: Int,
    val value: Long
)

/** تجمیع فروش یک بازه؛ برای گزارش سود. */
data class SalesRangeTotals(
    val grossSales: Long,
    val lineDiscounts: Long,
    val cogs: Long
)

/** تجمیع فروش یک کالا در بازه؛ برای گزارش سود هر کالا. */
data class ProductSalesRow(
    val productId: String,
    val qty: Int,
    val netRevenue: Long,
    val discountTotal: Long,
    val taxTotal: Long,
    val cogs: Long
)

/** تجمیع خرید یک کالا در بازه. */
data class ProductPurchaseRow(
    val productId: String,
    val qty: Int,
    val minCost: Long,
    val maxCost: Long,
    val avgCost: Long
)

/** موجودی و فروش یک کالا؛ برای گزارش سفارش. */
data class StockAggRow(
    val productId: String,
    val stock: Int,
    val stockValue: Long,
    val qtySold30: Int,
    val qtySold60: Int
)

@Dao
interface StockLayerDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertLayers(layers: List<StockLayerEntity>)

    @Query(
        "SELECT * FROM stock_layers WHERE productId = :productId AND qtyRemaining > 0 " +
            "ORDER BY receivedAt ASC, createdAt ASC, id ASC"
    )
    suspend fun openLayers(productId: String): List<StockLayerEntity>

    @Query("SELECT * FROM stock_layers WHERE productId = :productId ORDER BY receivedAt DESC")
    fun layersForProduct(productId: String): Flow<List<StockLayerEntity>>

    @Query("SELECT * FROM stock_layers WHERE qtyRemaining > 0 ORDER BY receivedAt ASC, id ASC")
    fun allOpenLayers(): Flow<List<StockLayerEntity>>

    @Query(
        "SELECT productId AS productId, SUM(qtyRemaining) AS qty, SUM(qtyRemaining * unitCost) AS value " +
            "FROM stock_layers WHERE qtyRemaining > 0 GROUP BY productId"
    )
    fun stockByProduct(): Flow<List<StockRow>>

    /** اگر ۰ برگشت یعنی موجودی کافی نیست؛ باید همان تراکنش برگردد. */
    @Query("UPDATE stock_layers SET qtyRemaining = qtyRemaining - :qty WHERE id = :layerId AND qtyRemaining >= :qty")
    suspend fun consume(layerId: String, qty: Int): Int

    @Query("UPDATE stock_layers SET listSalePrice = :price WHERE productId = :productId AND qtyRemaining > 0 AND listSalePrice <> :price")
    suspend fun relabelOpenLayers(productId: String, price: Long): Int

    @Query("SELECT COUNT(*) FROM stock_layers WHERE productId = :productId")
    suspend fun countForProduct(productId: String): Int

    @Update
    suspend fun updateLayer(layer: StockLayerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMoves(moves: List<StockMoveEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPriceChanges(changes: List<PriceChangeEntity>)

    @Query("SELECT * FROM stock_moves WHERE productId = :productId ORDER BY occurredAt DESC")
    fun movesForProduct(productId: String): Flow<List<StockMoveEntity>>

    /** زیان ضایعات/کسری یک بازه: ارزش بهای لایه‌های کسرشده. */
    @Query("SELECT COALESCE(SUM(unitCost * qty),0) FROM stock_moves " +
        "WHERE type = 'OUT' AND refType = 'ADJUST' AND occurredAt BETWEEN :from AND :to")
    suspend fun lossBetween(from: Long, to: Long): Long

    @Query(
        "SELECT p.id AS productId, " +
            "COALESCE(SUM(sl.qtyRemaining),0) AS stock, " +
            "COALESCE(SUM(sl.qtyRemaining * sl.unitCost),0) AS stockValue, " +
            "COALESCE((SELECT SUM(l.qty) FROM sales_lines l INNER JOIN sales_invoices i ON i.id=l.invoiceId " +
            "WHERE l.productId=p.id AND i.status='ISSUED' AND i.occurredAt >= :since30),0) AS qtySold30, " +
            "COALESCE((SELECT SUM(l.qty) FROM sales_lines l INNER JOIN sales_invoices i ON i.id=l.invoiceId " +
            "WHERE l.productId=p.id AND i.status='ISSUED' AND i.occurredAt >= :since60),0) AS qtySold60 " +
            "FROM products p LEFT JOIN stock_layers sl ON sl.productId=p.id AND sl.qtyRemaining>0 " +
            "GROUP BY p.id"
    )
    suspend fun stockReportRows(since30: Long, since60: Long): List<StockAggRow>
}

@Dao
interface SalesInvoiceDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertInvoice(invoice: SalesInvoiceEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertLines(lines: List<SalesLineEntity>)

    @Query("SELECT * FROM sales_invoices WHERE occurredAt BETWEEN :from AND :to ORDER BY occurredAt DESC")
    fun invoicesBetween(from: Long, to: Long): Flow<List<SalesInvoiceEntity>>

    @Query("SELECT * FROM sales_lines WHERE invoiceId = :invoiceId ORDER BY lineNo ASC")
    suspend fun linesOf(invoiceId: String): List<SalesLineEntity>

    @Query("SELECT COALESCE(MAX(number), 0) FROM sales_invoices")
    suspend fun lastNumber(): Long

    @Query(
        "SELECT COALESCE(SUM(l.qty * l.unitPrice),0) AS grossSales, " +
            "COALESCE(SUM(l.discountAmount),0) AS lineDiscounts, " +
            "COALESCE(SUM(l.cogsAmount),0) AS cogs " +
            "FROM sales_lines l INNER JOIN sales_invoices i ON i.id = l.invoiceId " +
            "WHERE i.status = 'ISSUED' AND i.occurredAt BETWEEN :from AND :to"
    )
    suspend fun rangeTotals(from: Long, to: Long): SalesRangeTotals

    @Query(
        "SELECT COALESCE(SUM(docDiscountAmount),0) FROM sales_invoices " +
            "WHERE status = 'ISSUED' AND occurredAt BETWEEN :from AND :to"
    )
    suspend fun docDiscountTotal(from: Long, to: Long): Long

    @Query(
        "SELECT l.productId AS productId, SUM(l.qty) AS qty, SUM(l.netAmount) AS netRevenue, " +
            "SUM(l.discountAmount) AS discountTotal, SUM(l.taxAmount) AS taxTotal, SUM(l.cogsAmount) AS cogs " +
            "FROM sales_lines l INNER JOIN sales_invoices i ON i.id = l.invoiceId " +
            "WHERE i.status = 'ISSUED' AND i.occurredAt BETWEEN :from AND :to " +
            "GROUP BY l.productId"
    )
    suspend fun productSalesTotals(from: Long, to: Long): List<ProductSalesRow>

    @Query(
        "SELECT COUNT(*) FROM sales_invoices WHERE status = 'ISSUED' AND occurredAt BETWEEN :from AND :to"
    )
    suspend fun issuedInvoiceCount(from: Long, to: Long): Int
}

@Dao
interface PurchaseItemDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertItems(items: List<PurchaseItemEntity>)

    @Query("SELECT * FROM purchase_items WHERE purchaseId = :purchaseId ORDER BY lineNo ASC")
    suspend fun itemsOf(purchaseId: String): List<PurchaseItemEntity>

    @Query(
        "SELECT pi.productId AS productId, SUM(pi.qty) AS qty, " +
            "MIN(pi.landedUnitCost) AS minCost, MAX(pi.landedUnitCost) AS maxCost, " +
            "SUM(pi.qty * pi.landedUnitCost) / SUM(pi.qty) AS avgCost " +
            "FROM purchase_items pi INNER JOIN purchases p ON p.id = pi.purchaseId " +
            "WHERE p.status = 'RECEIVED' AND p.createdAt BETWEEN :from AND :to " +
            "GROUP BY pi.productId"
    )
    suspend fun productPurchaseTotals(from: Long, to: Long): List<ProductPurchaseRow>
}

@Dao
interface ExpenseCategoryDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategories(categories: List<ExpenseCategoryEntity>)

    @Query("SELECT * FROM expense_categories WHERE isActive = 1 ORDER BY sortOrder ASC")
    fun getActiveCategories(): Flow<List<ExpenseCategoryEntity>>
}

@Dao
interface AppSettingsDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfMissing(settings: AppSettingsEntity)

    @Update
    suspend fun update(settings: AppSettingsEntity)

    @Query("SELECT * FROM app_settings WHERE id = 1")
    fun getSettings(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = 1")
    suspend fun getSettingsDirect(): AppSettingsEntity?
}
