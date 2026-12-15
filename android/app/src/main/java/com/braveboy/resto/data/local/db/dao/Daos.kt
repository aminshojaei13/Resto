package com.braveboy.resto.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.braveboy.resto.data.local.db.entity.CartItemEntity
import com.braveboy.resto.data.local.db.entity.CustomerEntity
import com.braveboy.resto.data.local.db.entity.ExpenseEntity
import com.braveboy.resto.data.local.db.entity.LedgerEntryEntity
import com.braveboy.resto.data.local.db.entity.OrganizationEntity
import com.braveboy.resto.data.local.db.entity.ProductEntity
import com.braveboy.resto.data.local.db.entity.PurchaseEntity
import com.braveboy.resto.data.local.db.entity.SalesOrderEntity
import com.braveboy.resto.data.local.db.entity.StoreEntity
import com.braveboy.resto.data.local.db.entity.SupplierEntity
import com.braveboy.resto.data.local.db.entity.WarehouseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TenantDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrganizations(organizations: List<OrganizationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStores(stores: List<StoreEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWarehouses(warehouses: List<WarehouseEntity>)

    @Query("SELECT * FROM organizations")
    fun getAllOrganizations(): Flow<List<OrganizationEntity>>

    @Query("SELECT * FROM stores WHERE orgId = :orgId")
    fun getStoresForOrg(orgId: String): Flow<List<StoreEntity>>

    @Query("SELECT * FROM warehouses WHERE storeId = :storeId")
    fun getWarehousesForStore(storeId: String): Flow<List<WarehouseEntity>>

    @Query("SELECT COUNT(*) FROM organizations")
    suspend fun getOrganizationCount(): Int

    @Query("SELECT * FROM organizations")
    suspend fun getAllOrganizationsDirect(): List<OrganizationEntity>

    @Query("SELECT * FROM stores")
    suspend fun getAllStoresDirect(): List<StoreEntity>

    @Query("SELECT * FROM warehouses")
    suspend fun getAllWarehousesDirect(): List<WarehouseEntity>
}

@Dao
interface ProductDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<ProductEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity)

    @Query("SELECT * FROM products WHERE orgId = :orgId ORDER BY name ASC")
    fun getProductsByOrg(orgId: String): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE orgId = :orgId AND (name LIKE '%' || :query || '%' OR sku LIKE '%' || :query || '%' OR barcode LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%')")
    fun searchProducts(orgId: String, query: String): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE id = :id")
    fun getProductById(id: String): Flow<ProductEntity?>

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun getProductByIdDirect(id: String): ProductEntity?

    @Query("SELECT * FROM products WHERE orgId = :orgId AND barcode = :barcode LIMIT 1")
    fun getProductByBarcode(orgId: String, barcode: String): Flow<ProductEntity?>

    @Query("SELECT * FROM products WHERE orgId = :orgId AND barcode = :barcode LIMIT 1")
    suspend fun getProductByBarcodeDirect(orgId: String, barcode: String): ProductEntity?

    @Query("SELECT * FROM products WHERE isSynced = 0")
    suspend fun getUnsyncedProducts(): List<ProductEntity>

    @Query("SELECT * FROM products")
    suspend fun getAllProductsDirect(): List<ProductEntity>

    @Query("UPDATE products SET isSynced = 1 WHERE id = :id")
    suspend fun markProductSynced(id: String)

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteProductById(id: String)
}

@Dao
interface CustomerDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomers(customers: List<CustomerEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: CustomerEntity)

    @Query("SELECT * FROM customers WHERE orgId = :orgId ORDER BY name ASC")
    fun getCustomersByOrg(orgId: String): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers WHERE orgId = :orgId AND (name LIKE '%' || :query || '%' OR phone LIKE '%' || :query || '%' OR email LIKE '%' || :query || '%')")
    fun searchCustomers(orgId: String, query: String): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers WHERE id = :id")
    fun getCustomerById(id: String): Flow<CustomerEntity?>

    @Query("SELECT * FROM customers WHERE orgId = :orgId AND phone = :phone LIMIT 1")
    suspend fun getCustomerByPhone(orgId: String, phone: String): CustomerEntity?

    @Query("SELECT * FROM customers WHERE isSynced = 0")
    suspend fun getUnsyncedCustomers(): List<CustomerEntity>

    @Query("SELECT * FROM customers")
    suspend fun getAllCustomersDirect(): List<CustomerEntity>

    @Query("UPDATE customers SET isSynced = 1 WHERE id = :id")
    suspend fun markCustomerSynced(id: String)
}

@Dao
interface SupplierDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSuppliers(suppliers: List<SupplierEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSupplier(supplier: SupplierEntity)

    @Query("SELECT * FROM suppliers WHERE orgId = :orgId ORDER BY name ASC")
    fun getSuppliersByOrg(orgId: String): Flow<List<SupplierEntity>>

    @Query("SELECT * FROM suppliers WHERE orgId = :orgId AND (name LIKE '%' || :query || '%' OR phone LIKE '%' || :query || '%' OR email LIKE '%' || :query || '%')")
    fun searchSuppliers(orgId: String, query: String): Flow<List<SupplierEntity>>

    @Query("SELECT * FROM suppliers WHERE id = :id")
    fun getSupplierById(id: String): Flow<SupplierEntity?>

    @Query("SELECT * FROM suppliers WHERE orgId = :orgId AND phone = :phone LIMIT 1")
    suspend fun getSupplierByPhone(orgId: String, phone: String): SupplierEntity?

    @Query("DELETE FROM suppliers WHERE id = :id")
    suspend fun deleteSupplier(id: String)

    @Query("SELECT * FROM suppliers WHERE isSynced = 0")
    suspend fun getUnsyncedSuppliers(): List<SupplierEntity>

    @Query("SELECT * FROM suppliers")
    suspend fun getAllSuppliersDirect(): List<SupplierEntity>

    @Query("UPDATE suppliers SET isSynced = 1 WHERE id = :id")
    suspend fun markSupplierSynced(id: String)
}

@Dao
interface PurchaseDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPurchases(purchases: List<PurchaseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPurchase(purchase: PurchaseEntity)

    @Query("SELECT * FROM purchases WHERE orgId = :orgId AND isDeleted = 0 ORDER BY createdAt DESC")
    fun getPurchasesByOrg(orgId: String): Flow<List<PurchaseEntity>>

    @Query("SELECT * FROM purchases WHERE id = :id AND isDeleted = 0")
    fun getPurchaseById(id: String): Flow<PurchaseEntity?>

    @Query("SELECT * FROM purchases WHERE id = :id AND isDeleted = 0")
    suspend fun getPurchaseByIdDirect(id: String): PurchaseEntity?

    @Query("SELECT * FROM purchases WHERE isSynced = 0 AND isDeleted = 0")
    suspend fun getUnsyncedPurchases(): List<PurchaseEntity>

    @Query("SELECT * FROM purchases WHERE isDeleted = 0")
    suspend fun getAllPurchasesDirect(): List<PurchaseEntity>

    @Query("SELECT * FROM purchases")
    suspend fun getAllPurchasesIncludingDeletedDirect(): List<PurchaseEntity>

    @Query("UPDATE purchases SET isSynced = 1 WHERE id = :id")
    suspend fun markPurchaseSynced(id: String)

    @Query("UPDATE purchases SET isDeleted = 1, isSynced = 0 WHERE id = :id")
    suspend fun softDeletePurchaseById(id: String)

    @Query("DELETE FROM purchases WHERE id = :id")
    suspend fun deletePurchaseById(id: String)

    /** جمع خریدهای دریافت‌شدهٔ یک بازه (برای دید نقدی گزارش). */
    @Query("SELECT COALESCE(SUM(totalAmount),0) FROM purchases WHERE status = 'RECEIVED' AND isDeleted = 0 AND createdAt BETWEEN :from AND :to")
    suspend fun totalBetween(from: Long, to: Long): Double
}

@Dao
interface ExpenseDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpenses(expenses: List<ExpenseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity)

    @Query("SELECT * FROM expenses WHERE orgId = :orgId ORDER BY date DESC, createdAt DESC")
    fun getExpensesByOrg(orgId: String): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE id = :id")
    fun getExpenseById(id: String): Flow<ExpenseEntity?>

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteExpense(id: String)

    @Query("SELECT * FROM expenses WHERE isSynced = 0")
    suspend fun getUnsyncedExpenses(): List<ExpenseEntity>

    @Query("SELECT * FROM expenses")
    suspend fun getAllExpensesDirect(): List<ExpenseEntity>

    @Query("UPDATE expenses SET isSynced = 1 WHERE id = :id")
    suspend fun markExpenseSynced(id: String)

    /** جمع هزینه‌های یک بازه بر مبنای تاریخ وقوع (occurredOn) یا createdAt — بدون مالیات. */
    @Query("SELECT COALESCE(SUM(amount),0) FROM expenses WHERE orgId = :orgId AND (occurredOn BETWEEN :from AND :to OR (occurredOn = 0 AND createdAt BETWEEN :from AND :to))")
    suspend fun totalBetween(orgId: String, from: Long, to: Long): Double
}

@Dao
interface SalesOrderDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSalesOrder(order: SalesOrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSalesOrders(orders: List<SalesOrderEntity>)

    @Query("SELECT * FROM sales_orders WHERE orgId = :orgId AND storeId = :storeId ORDER BY createdAt DESC")
    fun getOrdersByStore(orgId: String, storeId: String): Flow<List<SalesOrderEntity>>

    @Query("SELECT * FROM sales_orders WHERE orgId = :orgId ORDER BY createdAt DESC")
    fun getAllOrdersByOrg(orgId: String): Flow<List<SalesOrderEntity>>

    @Query("SELECT * FROM sales_orders WHERE id = :id")
    fun getOrderById(id: String): Flow<SalesOrderEntity?>

    @Query("SELECT * FROM sales_orders WHERE id = :id")
    suspend fun getOrderByIdDirect(id: String): SalesOrderEntity?

    @Query("SELECT COUNT(*) FROM sales_orders WHERE orgId = :orgId")
    suspend fun getOrderCountForOrg(orgId: String): Int

    @Query("SELECT * FROM sales_orders WHERE isSynced = 0")
    suspend fun getUnsyncedSalesOrders(): List<SalesOrderEntity>

    @Query("SELECT * FROM sales_orders")
    suspend fun getAllSalesOrdersDirect(): List<SalesOrderEntity>

    @Query("UPDATE sales_orders SET isSynced = 1 WHERE id = :id")
    suspend fun markSalesOrderSynced(id: String)

    @Query("SELECT COUNT(*) FROM (SELECT id FROM sales_orders WHERE isSynced = 0 UNION ALL SELECT id FROM products WHERE isSynced = 0 UNION ALL SELECT id FROM customers WHERE isSynced = 0 UNION ALL SELECT id FROM expenses WHERE isSynced = 0 UNION ALL SELECT id FROM suppliers WHERE isSynced = 0 UNION ALL SELECT id FROM purchases WHERE isSynced = 0 AND isDeleted = 0)")
    fun getTotalUnsyncedCount(): Flow<Int>
}

@Dao
interface LedgerDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLedgerEntry(entry: LedgerEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLedgerEntries(entries: List<LedgerEntryEntity>)

    @Query("SELECT * FROM ledger_entries WHERE orgId = :orgId AND storeId = :storeId ORDER BY createdAt DESC")
    fun getLedgerEntriesByStore(orgId: String, storeId: String): Flow<List<LedgerEntryEntity>>

    @Query("SELECT * FROM ledger_entries WHERE orgId = :orgId ORDER BY createdAt DESC")
    fun getLedgerEntriesByOrg(orgId: String): Flow<List<LedgerEntryEntity>>

    @Query("SELECT * FROM ledger_entries")
    suspend fun getAllLedgerEntriesDirect(): List<LedgerEntryEntity>
}

@Dao
interface CartDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateCartItem(cartItem: CartItemEntity)

    @Query("SELECT * FROM cart_items WHERE orgId = :orgId AND storeId = :storeId ORDER BY createdAt ASC")
    fun getCartItems(orgId: String, storeId: String): Flow<List<CartItemEntity>>

    @Query("SELECT * FROM cart_items WHERE id = :id")
    suspend fun getCartItemById(id: String): CartItemEntity?

    @Query("DELETE FROM cart_items WHERE id = :id")
    suspend fun deleteCartItem(id: String)

    @Query("DELETE FROM cart_items WHERE orgId = :orgId AND storeId = :storeId")
    suspend fun clearCart(orgId: String, storeId: String)
}
