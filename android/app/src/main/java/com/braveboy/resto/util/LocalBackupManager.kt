package com.braveboy.resto.util

import android.content.Context
import android.net.Uri
import com.braveboy.resto.data.local.datastore.TenantPreferences
import com.braveboy.resto.data.local.db.AppDatabase
import com.braveboy.resto.data.local.db.entity.AccountTransactionEntity
import com.braveboy.resto.data.local.db.entity.BankSmsRecordEntity
import com.braveboy.resto.data.local.db.entity.ChequeEntity
import com.braveboy.resto.data.local.db.entity.CreditDebtEntity
import com.braveboy.resto.data.local.db.entity.CustomerEntity
import com.braveboy.resto.data.local.db.entity.ExpenseEntity
import com.braveboy.resto.data.local.db.entity.FinancialAccountEntity
import com.braveboy.resto.data.local.db.entity.LedgerEntryEntity
import com.braveboy.resto.data.local.db.entity.OrganizationEntity
import com.braveboy.resto.data.local.db.entity.ProductEntity
import com.braveboy.resto.data.local.db.entity.PurchaseEntity
import com.braveboy.resto.data.local.db.entity.SalesOrderEntity
import com.braveboy.resto.data.local.db.entity.StoreEntity
import com.braveboy.resto.data.local.db.entity.SupplierEntity
import com.braveboy.resto.data.local.db.entity.WarehouseEntity
import com.braveboy.resto.data.model.FulfillmentStatus
import com.braveboy.resto.data.model.LedgerCategory
import com.braveboy.resto.data.model.LedgerType
import com.braveboy.resto.data.model.OrderItem
import com.braveboy.resto.data.model.PaymentMethod
import com.braveboy.resto.data.model.PaymentStatus
import com.braveboy.resto.data.model.PurchaseItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.Deflater
import java.util.zip.GZIPInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class BackupRestoreSummary(
    val productsCount: Int = 0,
    val salesOrdersCount: Int = 0,
    val customersCount: Int = 0,
    val suppliersCount: Int = 0,
    val purchasesCount: Int = 0,
    val expensesCount: Int = 0,
    val ledgerEntriesCount: Int = 0,
    val financialAccountsCount: Int = 0,
    val chequesCount: Int = 0,
    val creditDebtsCount: Int = 0,
    val imagesCount: Int = 0,
    val bankSmsCount: Int = 0
)

data class BackupExportOutcome(
    val success: Boolean,
    val fileSizeBytes: Long = 0L,
    val imagesCount: Int = 0,
    val shareFile: File? = null
)

object LocalBackupManager {

    private const val HEADER_MAGIC = "RESTO_BACKUP_V1\n"
    private const val ZIP_JSON_ENTRY = "backup_data.json"
    private const val ZIP_IMAGES_PREFIX = "images/"

    suspend fun writeBackupToUri(
        context: Context,
        uri: Uri,
        database: AppDatabase,
        tenantPreferences: TenantPreferences?
    ): Boolean = withContext(Dispatchers.IO) {
        exportBackupToUriDetailed(context, uri, database, tenantPreferences).success
    }

    suspend fun exportBackupToUriDetailed(
        context: Context,
        uri: Uri,
        database: AppDatabase,
        tenantPreferences: TenantPreferences?
    ): BackupExportOutcome = withContext(Dispatchers.IO) {
        try {
            val outBytes = buildBackupZipBytes(context, database, tenantPreferences)
            val outputStream: OutputStream? = context.contentResolver.openOutputStream(uri, "w")
            if (outputStream == null) return@withContext BackupExportOutcome(false)
            outputStream.use { out ->
                out.write(outBytes.zipBytes)
                out.flush()
            }
            tenantPreferences?.setLastBackupTimestamp(System.currentTimeMillis())
            BackupExportOutcome(
                success = true,
                fileSizeBytes = outBytes.zipBytes.size.toLong(),
                imagesCount = outBytes.imagesCount
            )
        } catch (e: Exception) {
            e.printStackTrace()
            BackupExportOutcome(false)
        }
    }

    suspend fun createShareableBackupFile(
        context: Context,
        database: AppDatabase,
        tenantPreferences: TenantPreferences?
    ): BackupExportOutcome = withContext(Dispatchers.IO) {
        try {
            val outBytes = buildBackupZipBytes(context, database, tenantPreferences)
            val backupsDir = File(context.cacheDir, "backups").apply { if (!exists()) mkdirs() }
            // پاک‌سازی فایل‌های اشتراک‌گذاری قبلی کش
            backupsDir.listFiles()?.forEach { old -> if (old.isFile) old.delete() }
            val dateStr = SimpleDateFormat("yyyy_MM_dd_HHmm", Locale.US).format(Date())
            val outFile = File(backupsDir, "Resto_Backup_$dateStr.resto")
            FileOutputStream(outFile).use { it.write(outBytes.zipBytes) }
            tenantPreferences?.setLastBackupTimestamp(System.currentTimeMillis())
            BackupExportOutcome(
                success = true,
                fileSizeBytes = outFile.length(),
                imagesCount = outBytes.imagesCount,
                shareFile = outFile
            )
        } catch (e: Exception) {
            e.printStackTrace()
            BackupExportOutcome(false)
        }
    }

    private data class ZipBuildPayload(
        val zipBytes: ByteArray,
        val imagesCount: Int
    )

    private suspend fun buildBackupZipBytes(
        context: Context,
        database: AppDatabase,
        tenantPreferences: TenantPreferences?
    ): ZipBuildPayload {
        val imageRefs = linkedMapOf<String, ByteArray>()

        fun registerImage(rawPath: String?, fallbackFolder: String): String {
            if (rawPath.isNullOrBlank()) return ""
            val file = File(rawPath)
            if (!file.exists() || !file.isFile) return rawPath
            val parentFolder = file.parentFile?.name?.takeIf { it.isNotBlank() } ?: fallbackFolder
            val archiveKey = "$ZIP_IMAGES_PREFIX$parentFolder/${file.name}"
            if (!imageRefs.containsKey(archiveKey)) {
                val optimized = ImageStorageManager.loadOptimizedBytesForBackup(file)
                if (optimized != null) {
                    imageRefs[archiveKey] = optimized.second
                }
            }
            return archiveKey
        }

        val rootObj = buildBackupJson(
            context = context,
            database = database,
            tenantPreferences = tenantPreferences,
            registerImage = ::registerImage
        )
        val rawJsonBytes = rootObj.toString().toByteArray(Charsets.UTF_8)

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).apply {
            setLevel(Deflater.BEST_COMPRESSION)
        }.use { zos ->
            zos.putNextEntry(ZipEntry(ZIP_JSON_ENTRY))
            zos.write(rawJsonBytes)
            zos.closeEntry()

            for ((entryPath, imgBytes) in imageRefs) {
                zos.putNextEntry(ZipEntry(entryPath))
                zos.write(imgBytes)
                zos.closeEntry()
            }
            zos.finish()
        }
        return ZipBuildPayload(
            zipBytes = baos.toByteArray(),
            imagesCount = imageRefs.size
        )
    }

    private suspend fun buildBackupJson(
        context: Context,
        database: AppDatabase,
        tenantPreferences: TenantPreferences?,
        registerImage: (String?, String) -> String
    ): JSONObject = JSONObject().apply {
                put("app", "Resto Business OS")
                put("backupVersion", "1.4")
                put("createdTimestamp", System.currentTimeMillis())

                val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                put("createdDate", dateFormat.format(Date()))

                val tenantState = tenantPreferences?.tenantState?.firstOrNull()
                put("tenantInfo", JSONObject().apply {
                    put("orgId", tenantState?.activeOrgId.orEmpty())
                    put("storeId", tenantState?.activeStoreId.orEmpty())
                    put("warehouseId", tenantState?.activeWarehouseId.orEmpty())
                    put("userName", tenantState?.userName.orEmpty())
                    put("userAvatarUrl", registerImage(tenantState?.userAvatarUrl, "avatars"))
                })

                // Organizations
                val orgs = database.tenantDao().getAllOrganizationsDirect()
                put("organizations", JSONArray().apply {
                    orgs.forEach { o ->
                        put(JSONObject().apply {
                            put("id", o.id)
                            put("name", o.name)
                            put("code", o.code)
                            put("logoUrl", o.logoUrl)
                            put("currencySymbol", o.currencySymbol)
                            put("currencyCode", o.currencyCode)
                            put("subscriptionTier", o.subscriptionTier)
                        })
                    }
                })

                // Stores
                val stores = database.tenantDao().getAllStoresDirect()
                put("stores", JSONArray().apply {
                    stores.forEach { s ->
                        put(JSONObject().apply {
                            put("id", s.id)
                            put("orgId", s.orgId)
                            put("name", s.name)
                            put("code", s.code)
                            put("address", s.address)
                            put("phone", s.phone)
                        })
                    }
                })

                // Warehouses
                val warehouses = database.tenantDao().getAllWarehousesDirect()
                put("warehouses", JSONArray().apply {
                    warehouses.forEach { w ->
                        put(JSONObject().apply {
                            put("id", w.id)
                            put("storeId", w.storeId)
                            put("orgId", w.orgId)
                            put("name", w.name)
                            put("code", w.code)
                            put("address", w.address)
                        })
                    }
                })

                // Products
                val products = database.productDao().getAllProductsDirect()
                put("products", JSONArray().apply {
                    products.forEach { p ->
                        put(JSONObject().apply {
                            put("id", p.id)
                            put("orgId", p.orgId)
                            put("sku", p.sku)
                            put("barcode", p.barcode)
                            put("name", p.name)
                            put("description", p.description)
                            put("price", p.price)
                            put("costPrice", p.costPrice)
                            put("category", p.category)
                            put("unit", p.unit)
                            put("imageUrl", registerImage(p.imageUrl, "products"))

                            put("stockMap", JSONObject().apply {
                                p.stockQuantityByWarehouse.forEach { (k, v) -> put(k, v) }
                            })
                            put("isSynced", p.isSynced)
                        })
                    }
                })

                // Sales Orders
                val orders = database.salesOrderDao().getAllSalesOrdersDirect()
                put("salesOrders", JSONArray().apply {
                    orders.forEach { o ->
                        put(JSONObject().apply {
                            put("id", o.id)
                            put("orderNumber", o.orderNumber)
                            put("orgId", o.orgId)
                            put("storeId", o.storeId)
                            put("warehouseId", o.warehouseId)
                            put("customerId", o.customerId.orEmpty())
                            put("customerName", o.customerName)
                            put("source", o.source)
                            put("subtotal", o.subtotal)
                            put("discountAmount", o.discountAmount)
                            put("taxAmount", o.taxAmount)
                            put("totalAmount", o.totalAmount)
                            put("paidAmount", o.paidAmount)
                            put("paymentMethod", o.paymentMethod.name)
                            put("paymentStatus", o.paymentStatus.name)
                            put("fulfillmentStatus", o.fulfillmentStatus.name)
                            put("expectedDeliveryDate", o.expectedDeliveryDate ?: 0L)
                            put("deliveredAt", o.deliveredAt ?: 0L)
                            put("paymentDueDate", o.paymentDueDate ?: 0L)
                            put("notes", o.notes)
                            put("createdAt", o.createdAt)
                            put("isSynced", o.isSynced)

                            put("items", JSONArray().apply {
                                o.items.forEach { item ->
                                    put(JSONObject().apply {
                                        put("productId", item.productId)
                                        put("variantId", item.variantId.orEmpty())
                                        put("productName", item.productName)
                                        put("sku", item.sku)
                                        put("unitPrice", item.unitPrice)
                                        put("quantity", item.quantity)
                                        put("discountPercent", item.discountPercent)
                                        put("taxAmount", item.taxAmount)
                                        put("totalPrice", item.totalPrice)
                                    })
                                }
                            })
                        })
                    }
                })

                // Customers
                val customers = database.customerDao().getAllCustomersDirect()
                put("customers", JSONArray().apply {
                    customers.forEach { c ->
                        put(JSONObject().apply {
                            put("id", c.id)
                            put("orgId", c.orgId)
                            put("name", c.name)
                            put("phone", c.phone)
                            put("email", c.email)
                            put("address", c.address)
                            put("totalPurchases", c.totalPurchases)
                            put("loyaltyPoints", c.loyaltyPoints)
                            put("createdAt", c.createdAt)
                            put("isSynced", c.isSynced)
                        })
                    }
                })

                // Suppliers
                val suppliers = database.supplierDao().getAllSuppliersDirect()
                put("suppliers", JSONArray().apply {
                    suppliers.forEach { s ->
                        put(JSONObject().apply {
                            put("id", s.id)
                            put("orgId", s.orgId)
                            put("name", s.name)
                            put("phone", s.phone)
                            put("email", s.email)
                            put("address", s.address)
                            put("createdAt", s.createdAt)
                            put("isSynced", s.isSynced)
                        })
                    }
                })

                // Purchases
                val purchases = database.purchaseDao().getAllPurchasesDirect()
                put("purchases", JSONArray().apply {
                    purchases.forEach { p ->
                        put(JSONObject().apply {
                            put("id", p.id)
                            put("purchaseNumber", p.purchaseNumber)
                            put("orgId", p.orgId)
                            put("storeId", p.storeId)
                            put("warehouseId", p.warehouseId)
                            put("supplierId", p.supplierId)
                            put("supplierName", p.supplierName)
                            put("totalAmount", p.totalAmount)
                            put("paidAmount", p.paidAmount)
                            put("status", p.status)
                            put("paymentStatus", p.paymentStatus)
                            put("expectedDeliveryDate", p.expectedDeliveryDate ?: 0L)
                            put("deliveredAt", p.deliveredAt ?: 0L)
                            put("paymentDueDate", p.paymentDueDate ?: 0L)
                            put("notes", p.notes)
                            put("createdAt", p.createdAt)
                            put("isSynced", p.isSynced)

                            put("items", JSONArray().apply {
                                p.items.forEach { pi ->
                                    put(JSONObject().apply {
                                        put("id", pi.id)
                                        put("purchaseId", pi.purchaseId)
                                        put("productId", pi.productId)
                                        put("productName", pi.productName)
                                        put("quantity", pi.quantity)
                                        put("unitCost", pi.unitCost)
                                        put("totalCost", pi.totalCost)
                                    })
                                }
                            })
                        })
                    }
                })

                // Expenses
                val expenses = database.expenseDao().getAllExpensesDirect()
                put("expenses", JSONArray().apply {
                    expenses.forEach { e ->
                        put(JSONObject().apply {
                            put("id", e.id)
                            put("orgId", e.orgId)
                            put("storeId", e.storeId)
                            put("category", e.category)
                            put("amount", e.amount)
                            put("paymentMethod", e.paymentMethod)
                            put("accountId", e.accountId.orEmpty())
                            put("receiptRefNumber", e.receiptRefNumber)
                            put("receiptImagePath", registerImage(e.receiptImagePath, "receipts"))
                            put("date", e.date)
                            put("occurredOn", e.occurredOn)
                            put("notes", e.notes)
                            put("userId", e.userId.orEmpty())
                            put("createdAt", e.createdAt)
                            put("isSynced", e.isSynced)
                        })
                    }
                })

                // Ledger Entries
                val ledgerEntries = database.ledgerDao().getAllLedgerEntriesDirect()
                put("ledgerEntries", JSONArray().apply {
                    ledgerEntries.forEach { l ->
                        put(JSONObject().apply {
                            put("id", l.id)
                            put("orgId", l.orgId)
                            put("storeId", l.storeId)
                            put("entryNumber", l.entryNumber)
                            put("description", l.description)
                            put("type", l.type.name)
                            put("amount", l.amount)
                            put("category", l.category.name)
                            put("referenceId", l.referenceId.orEmpty())
                            put("accountId", l.accountId.orEmpty())
                            put("receiptRefNumber", l.receiptRefNumber)
                            put("receiptImagePath", registerImage(l.receiptImagePath, "receipts"))
                            put("createdAt", l.createdAt)
                        })
                    }
                })

                // Financial Accounts
                val financialAccounts = database.financialAccountDao().getAllAccountsDirect()
                put("financialAccounts", JSONArray().apply {
                    financialAccounts.forEach { a ->
                        put(JSONObject().apply {
                            put("id", a.id)
                            put("orgId", a.orgId)
                            put("storeId", a.storeId)
                            put("type", a.type)
                            put("title", a.title)
                            put("bankName", a.bankName)
                            put("ownerName", a.ownerName)
                            put("cardNumber", a.cardNumber)
                            put("iban", a.iban)
                            put("accountNumber", a.accountNumber)
                            put("initialBalance", a.initialBalance)
                            put("initialBalanceDate", a.initialBalanceDate)
                            put("isDefault", a.isDefault)
                            put("isActive", a.isActive)
                            put("note", a.note)
                            put("createdAt", a.createdAt)
                        })
                    }
                })

                // Account Transactions
                val accountTransactions = database.accountTransactionDao().getAllTransactionsDirect()
                put("accountTransactions", JSONArray().apply {
                    accountTransactions.forEach { t ->
                        put(JSONObject().apply {
                            put("id", t.id)
                            put("orgId", t.orgId)
                            put("storeId", t.storeId)
                            put("accountId", t.accountId)
                            put("relatedAccountId", t.relatedAccountId.orEmpty())
                            put("direction", t.direction)
                            put("amount", t.amount)
                            put("method", t.method)
                            put("sourceType", t.sourceType)
                            put("sourceId", t.sourceId.orEmpty())
                            put("partyType", t.partyType.orEmpty())
                            put("partyId", t.partyId.orEmpty())
                            put("partyName", t.partyName)
                            put("receiptRefNumber", t.receiptRefNumber)
                            put("receiptImagePath", registerImage(t.receiptImagePath, "receipts"))
                            put("occurredAt", t.occurredAt)
                            put("note", t.note)
                            put("createdAt", t.createdAt)
                        })
                    }
                })

                // Cheques
                val cheques = database.chequeDao().getAllChequesDirect()
                put("cheques", JSONArray().apply {
                    cheques.forEach { c ->
                        put(JSONObject().apply {
                            put("id", c.id)
                            put("orgId", c.orgId)
                            put("storeId", c.storeId)
                            put("direction", c.direction)
                            put("chequeNumber", c.chequeNumber)
                            put("sayadId", c.sayadId)
                            put("issuerBankName", c.issuerBankName)
                            put("bankAccountId", c.bankAccountId.orEmpty())
                            put("partyType", c.partyType)
                            put("partyId", c.partyId)
                            put("partyName", c.partyName)
                            put("refType", c.refType)
                            put("refId", c.refId.orEmpty())
                            put("refNumber", c.refNumber)
                            put("amount", c.amount)
                            put("settledAmount", c.settledAmount)
                            put("issueDate", c.issueDate)
                            put("dueDate", c.dueDate)
                            put("status", c.status)
                            put("endorsedToPartyId", c.endorsedToPartyId.orEmpty())
                            put("endorsedToPartyName", c.endorsedToPartyName.orEmpty())
                            put("endorsedRefId", c.endorsedRefId.orEmpty())
                            put("imagePath", registerImage(c.imagePath, "cheques"))
                            put("clearedAt", c.clearedAt ?: 0L)
                            put("clearedTransactionId", c.clearedTransactionId.orEmpty())
                            put("note", c.note)
                            put("createdAt", c.createdAt)
                        })
                    }
                })

                // Credit Debts
                val creditDebts = database.creditDebtDao().getAllDebtsDirect()
                put("creditDebts", JSONArray().apply {
                    creditDebts.forEach { d ->
                        put(JSONObject().apply {
                            put("id", d.id)
                            put("orgId", d.orgId)
                            put("storeId", d.storeId)
                            put("direction", d.direction)
                            put("partyType", d.partyType)
                            put("partyId", d.partyId)
                            put("partyName", d.partyName)
                            put("refType", d.refType)
                            put("refId", d.refId)
                            put("refNumber", d.refNumber)
                            put("installmentLabel", d.installmentLabel)
                            put("totalAmount", d.totalAmount)
                            put("paidAmount", d.paidAmount)
                            put("dueDate", d.dueDate)
                            put("status", d.status)
                            put("guaranteeType", d.guaranteeType)
                            put("guaranteeRef", d.guaranteeRef)
                            put("guaranteeImagePath", registerImage(d.guaranteeImagePath, "debts"))
                            put("note", d.note)
                            put("createdAt", d.createdAt)
                            put("settledAt", d.settledAt ?: 0L)
                        })
                    }
                })

                // Bank SMS Records
                val bankSms = database.bankSmsDao().getAllSmsDirect()
                put("bankSmsRecords", JSONArray().apply {
                    bankSms.forEach { s ->
                        put(JSONObject().apply {
                            put("id", s.id)
                            put("orgId", s.orgId)
                            put("sender", s.sender)
                            put("rawBody", s.rawBody)
                            put("messageHash", s.messageHash)
                            put("receivedAt", s.receivedAt)
                            put("bankName", s.bankName)
                            put("direction", s.direction)
                            put("amountToman", s.amountToman)
                            put("originalAmountRaw", s.originalAmountRaw)
                            put("rawUnit", s.rawUnit)
                            put("method", s.method)
                            put("cardLast4", s.cardLast4)
                            put("accountFragment", s.accountFragment)
                            put("refNumber", s.refNumber)
                            put("balanceAfter", s.balanceAfter ?: -1L)
                            put("isChequeHint", s.isChequeHint)
                            put("chequeNumber", s.chequeNumber)
                            put("counterpartyHint", s.counterpartyHint)
                            put("matchedAccountId", s.matchedAccountId.orEmpty())
                            put("status", s.status)
                            put("appliedTargetType", s.appliedTargetType.orEmpty())
                            put("appliedTargetId", s.appliedTargetId.orEmpty())
                            put("note", s.note)
                            put("createdAt", s.createdAt)
                        })
                    }
                })
            }

    suspend fun restoreBackupFromUri(
        context: Context,
        uri: Uri,
        database: AppDatabase,
        tenantPreferences: TenantPreferences? = null
    ): Result<BackupRestoreSummary> = withContext(Dispatchers.IO) {
        try {
            val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
            if (inputStream == null) {
                return@withContext Result.failure(Exception("امکان خواندن فایل انتخاب شده وجود ندارد."))
            }

            val bytes = inputStream.use { it.readBytes() }
            if (bytes.isEmpty()) {
                return@withContext Result.failure(Exception("فایل انتخاب شده خالی است."))
            }

            val restoredImagesMap = mutableMapOf<String, String>()
            val headerMagicBytes = HEADER_MAGIC.toByteArray(Charsets.UTF_8)
            val isZipArchive = bytes.size >= 4 &&
                bytes[0] == 0x50.toByte() &&
                bytes[1] == 0x4B.toByte()

            val jsonText: String = if (isZipArchive) {
                var extractedJson: String? = null
                val filesCanonicalRoot = context.filesDir.canonicalPath
                ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory) {
                            if (entry.name == ZIP_JSON_ENTRY) {
                                extractedJson = zis.readBytes().toString(Charsets.UTF_8)
                            } else if (entry.name.startsWith(ZIP_IMAGES_PREFIX)) {
                                val relPath = entry.name.removePrefix(ZIP_IMAGES_PREFIX)
                                val targetFile = File(context.filesDir, relPath)
                                if (targetFile.canonicalPath.startsWith(filesCanonicalRoot)) {
                                    targetFile.parentFile?.let { if (!it.exists()) it.mkdirs() }
                                    FileOutputStream(targetFile).use { fos ->
                                        fos.write(zis.readBytes())
                                    }
                                    restoredImagesMap[entry.name] = targetFile.absolutePath
                                }
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
                extractedJson ?: return@withContext Result.failure(Exception("ساختار فایل پشتیبان ناقص است."))
            } else if (bytes.size > headerMagicBytes.size &&
                bytes.sliceArray(0 until headerMagicBytes.size).contentEquals(headerMagicBytes)
            ) {
                val compressedPayload = bytes.copyOfRange(headerMagicBytes.size, bytes.size)
                GZIPInputStream(ByteArrayInputStream(compressedPayload)).use { gzip ->
                    gzip.bufferedReader(Charsets.UTF_8).readText()
                }
            } else {
                try {
                    GZIPInputStream(ByteArrayInputStream(bytes)).use { gzip ->
                        gzip.bufferedReader(Charsets.UTF_8).readText()
                    }
                } catch (_: Exception) {
                    String(bytes, Charsets.UTF_8)
                }
            }

            val resolveRestoredImage: (String) -> String? = { raw ->
                if (raw.isBlank()) null
                else restoredImagesMap[raw] ?: raw
            }

            val rootObj = JSONObject(jsonText)

            val isRestoFile = rootObj.has("app") || rootObj.has("backupVersion") || rootObj.has("products") || rootObj.has("salesOrders")
            if (!isRestoFile) {
                return@withContext Result.failure(Exception("فرمت فایل غیرمجاز است. این فایل متعلق به پشتیبان سیستم Resto نیست."))
            }

            val activeTenantState = tenantPreferences?.tenantState?.firstOrNull()
            var targetOrgId = activeTenantState?.activeOrgId.orEmpty()
            var targetStoreId = activeTenantState?.activeStoreId.orEmpty()
            var targetWarehouseId = activeTenantState?.activeWarehouseId.orEmpty()

            if (rootObj.has("tenantInfo")) {
                val info = rootObj.optJSONObject("tenantInfo")
                if (info != null) {
                    val bOrgId = info.optString("orgId")
                    val bStoreId = info.optString("storeId")
                    val bWhId = info.optString("warehouseId")
                    if (bOrgId.isNotBlank()) targetOrgId = bOrgId
                    if (bStoreId.isNotBlank()) targetStoreId = bStoreId
                    if (bWhId.isNotBlank()) targetWarehouseId = bWhId
                }
            }

            // Fallbacks from organizations/stores/warehouses in backup
            if (targetOrgId.isBlank() && rootObj.has("organizations")) {
                val orgsArr = rootObj.optJSONArray("organizations")
                if (orgsArr != null && orgsArr.length() > 0) {
                    targetOrgId = orgsArr.getJSONObject(0).optString("id")
                }
            }
            if (targetStoreId.isBlank() && rootObj.has("stores")) {
                val storesArr = rootObj.optJSONArray("stores")
                if (storesArr != null && storesArr.length() > 0) {
                    targetStoreId = storesArr.getJSONObject(0).optString("id")
                }
            }
            if (targetWarehouseId.isBlank() && rootObj.has("warehouses")) {
                val whsArr = rootObj.optJSONArray("warehouses")
                if (whsArr != null && whsArr.length() > 0) {
                    targetWarehouseId = whsArr.getJSONObject(0).optString("id")
                }
            }

            if (targetOrgId.isBlank()) targetOrgId = activeTenantState?.activeOrgId?.ifBlank { "org_local_default" } ?: "org_local_default"
            if (targetStoreId.isBlank()) targetStoreId = activeTenantState?.activeStoreId?.ifBlank { "store_local_default" } ?: "store_local_default"
            if (targetWarehouseId.isBlank()) targetWarehouseId = activeTenantState?.activeWarehouseId?.ifBlank { "wh_local_default" } ?: "wh_local_default"

            var productsRestored = 0
            var salesOrdersRestored = 0
            var customersRestored = 0
            var suppliersRestored = 0
            var purchasesRestored = 0
            var expensesRestored = 0
            var ledgerEntriesRestored = 0
            var financialAccountsRestored = 0
            var chequesRestored = 0
            var creditDebtsRestored = 0
            var bankSmsRestored = 0

            // Organizations
            if (rootObj.has("organizations")) {
                val arr = rootObj.getJSONArray("organizations")
                val list = mutableListOf<OrganizationEntity>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(
                        OrganizationEntity(
                            id = o.optString("id"),
                            name = o.optString("name"),
                            code = o.optString("code"),
                            logoUrl = o.optString("logoUrl"),
                            currencySymbol = o.optString("currencySymbol", "تومان"),
                            currencyCode = o.optString("currencyCode", "TOMAN"),
                            subscriptionTier = o.optString("subscriptionTier", "ENTERPRISE")
                        )
                    )
                }
                if (list.isNotEmpty()) {
                    database.tenantDao().insertOrganizations(list)
                }
            }

            // Stores
            if (rootObj.has("stores")) {
                val arr = rootObj.getJSONArray("stores")
                val list = mutableListOf<StoreEntity>()
                for (i in 0 until arr.length()) {
                    val s = arr.getJSONObject(i)
                    list.add(
                        StoreEntity(
                            id = s.optString("id"),
                            orgId = s.optString("orgId"),
                            name = s.optString("name"),
                            code = s.optString("code"),
                            address = s.optString("address"),
                            phone = s.optString("phone")
                        )
                    )
                }
                if (list.isNotEmpty()) {
                    database.tenantDao().insertStores(list)
                }
            }

            // Warehouses
            if (rootObj.has("warehouses")) {
                val arr = rootObj.getJSONArray("warehouses")
                val list = mutableListOf<WarehouseEntity>()
                for (i in 0 until arr.length()) {
                    val w = arr.getJSONObject(i)
                    list.add(
                        WarehouseEntity(
                            id = w.optString("id"),
                            storeId = w.optString("storeId"),
                            orgId = w.optString("orgId"),
                            name = w.optString("name"),
                            code = w.optString("code"),
                            address = w.optString("address")
                        )
                    )
                }
                if (list.isNotEmpty()) {
                    database.tenantDao().insertWarehouses(list)
                }
            }

            // Products
            if (rootObj.has("products")) {
                val arr = rootObj.getJSONArray("products")
                val productEntities = mutableListOf<ProductEntity>()
                for (i in 0 until arr.length()) {
                    val p = arr.getJSONObject(i)
                    val stockMap = mutableMapOf<String, Double>()
                    if (p.has("stockMap")) {
                        val stockObj = p.optJSONObject("stockMap")
                        if (stockObj != null) {
                            val keys = stockObj.keys()
                            while (keys.hasNext()) {
                                val key = keys.next()
                                stockMap[key] = stockObj.optDouble(key, 0.0)
                            }
                        }
                    }

                    productEntities.add(
                        ProductEntity(
                            id = p.optString("id"),
                            orgId = p.optString("orgId").ifBlank { targetOrgId },
                            sku = p.optString("sku"),
                            barcode = p.optString("barcode"),
                            name = p.optString("name"),
                            description = p.optString("description"),
                            price = p.optDouble("price", 0.0),
                            costPrice = p.optDouble("costPrice", 0.0),
                            category = p.optString("category", "عمومی"),
                            unit = p.optString("unit", "عدد"),
                            imageUrl = resolveRestoredImage(p.optString("imageUrl")).orEmpty(),
                            variants = emptyList(),
                            stockQuantityByWarehouse = stockMap,
                            isSynced = p.optBoolean("isSynced", false)
                        )
                    )
                }
                if (productEntities.isNotEmpty()) {
                    database.productDao().insertProducts(productEntities)
                    productsRestored = productEntities.size
                }
            }

            // Sales Orders
            if (rootObj.has("salesOrders")) {
                val arr = rootObj.getJSONArray("salesOrders")
                val orderEntities = mutableListOf<SalesOrderEntity>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val itemsArr = o.optJSONArray("items") ?: JSONArray()
                    val orderItems = mutableListOf<OrderItem>()
                    for (j in 0 until itemsArr.length()) {
                        val itemObj = itemsArr.getJSONObject(j)
                        orderItems.add(
                            OrderItem(
                                productId = itemObj.optString("productId"),
                                variantId = itemObj.optString("variantId").ifBlank { null },
                                productName = itemObj.optString("productName"),
                                sku = itemObj.optString("sku"),
                                unitPrice = itemObj.optDouble("unitPrice", 0.0),
                                quantity = itemObj.optDouble("quantity", 1.0),
                                unit = itemObj.optString("unit", ""),
                                baseQuantity = itemObj.optDouble("baseQuantity", itemObj.optDouble("quantity", 1.0)),
                                discountPercent = itemObj.optDouble("discountPercent", 0.0),
                                taxAmount = itemObj.optDouble("taxAmount", 0.0),
                                totalPrice = itemObj.optDouble("totalPrice", 0.0)
                            )
                        )
                    }

                    orderEntities.add(
                        SalesOrderEntity(
                            id = o.optString("id"),
                            orderNumber = o.optString("orderNumber"),
                            orgId = o.optString("orgId").ifBlank { targetOrgId },
                            storeId = o.optString("storeId").ifBlank { targetStoreId },
                            warehouseId = o.optString("warehouseId").ifBlank { targetWarehouseId },
                            customerId = o.optString("customerId").ifBlank { null },
                            customerName = o.optString("customerName", "بدون نام"),
                            source = o.optString("source", "WALK_IN"),
                            items = orderItems,
                            subtotal = o.optDouble("subtotal", 0.0),
                            discountAmount = o.optDouble("discountAmount", 0.0),
                            taxAmount = o.optDouble("taxAmount", 0.0),
                            totalAmount = o.optDouble("totalAmount", 0.0),
                            paidAmount = o.optDouble("paidAmount", 0.0),
                            paymentMethod = try { PaymentMethod.valueOf(o.optString("paymentMethod", "CASH")) } catch (_: Exception) { PaymentMethod.CASH },
                            paymentStatus = try { PaymentStatus.valueOf(o.optString("paymentStatus", "PENDING")) } catch (_: Exception) { PaymentStatus.PENDING },
                            fulfillmentStatus = try { FulfillmentStatus.valueOf(o.optString("fulfillmentStatus", "PENDING")) } catch (_: Exception) { FulfillmentStatus.PENDING },
                            expectedDeliveryDate = o.optLong("expectedDeliveryDate", 0L).takeIf { it > 0L },
                            deliveredAt = o.optLong("deliveredAt", 0L).takeIf { it > 0L },
                            paymentDueDate = o.optLong("paymentDueDate", 0L).takeIf { it > 0L },
                            notes = o.optString("notes"),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                            isSynced = o.optBoolean("isSynced", false)
                        )
                    )
                }
                if (orderEntities.isNotEmpty()) {
                    database.salesOrderDao().insertSalesOrders(orderEntities)
                    salesOrdersRestored = orderEntities.size
                }
            }

            // Customers
            if (rootObj.has("customers")) {
                val arr = rootObj.getJSONArray("customers")
                val customerEntities = mutableListOf<CustomerEntity>()
                for (i in 0 until arr.length()) {
                    val c = arr.getJSONObject(i)
                    customerEntities.add(
                        CustomerEntity(
                            id = c.optString("id"),
                            orgId = c.optString("orgId").ifBlank { targetOrgId },
                            name = c.optString("name"),
                            phone = c.optString("phone"),
                            email = c.optString("email"),
                            address = c.optString("address"),
                            totalPurchases = c.optDouble("totalPurchases", 0.0),
                            loyaltyPoints = c.optInt("loyaltyPoints", 0),
                            createdAt = c.optLong("createdAt", System.currentTimeMillis()),
                            isSynced = c.optBoolean("isSynced", false)
                        )
                    )
                }
                if (customerEntities.isNotEmpty()) {
                    database.customerDao().insertCustomers(customerEntities)
                    customersRestored = customerEntities.size
                }
            }

            // Suppliers
            if (rootObj.has("suppliers")) {
                val arr = rootObj.getJSONArray("suppliers")
                val supplierEntities = mutableListOf<SupplierEntity>()
                for (i in 0 until arr.length()) {
                    val s = arr.getJSONObject(i)
                    supplierEntities.add(
                        SupplierEntity(
                            id = s.optString("id"),
                            orgId = s.optString("orgId").ifBlank { targetOrgId },
                            name = s.optString("name"),
                            phone = s.optString("phone"),
                            email = s.optString("email"),
                            address = s.optString("address"),
                            createdAt = s.optLong("createdAt", System.currentTimeMillis()),
                            isSynced = s.optBoolean("isSynced", false)
                        )
                    )
                }
                if (supplierEntities.isNotEmpty()) {
                    database.supplierDao().insertSuppliers(supplierEntities)
                    suppliersRestored = supplierEntities.size
                }
            }

            // Purchases
            if (rootObj.has("purchases")) {
                val arr = rootObj.getJSONArray("purchases")
                val purchaseEntities = mutableListOf<PurchaseEntity>()
                for (i in 0 until arr.length()) {
                    val p = arr.getJSONObject(i)
                    val purchaseItemsArr = p.optJSONArray("items") ?: JSONArray()
                    val purchaseItemsList = mutableListOf<PurchaseItem>()
                    for (j in 0 until purchaseItemsArr.length()) {
                        val itemObj = purchaseItemsArr.getJSONObject(j)
                        purchaseItemsList.add(
                            PurchaseItem(
                                id = itemObj.optString("id"),
                                purchaseId = itemObj.optString("purchaseId"),
                                productId = itemObj.optString("productId"),
                                productName = itemObj.optString("productName"),
                                quantity = itemObj.optDouble("quantity", 1.0),
                                unit = itemObj.optString("unit", ""),
                                conversionToBase = itemObj.optDouble("conversionToBase", 1.0),
                                unitCost = itemObj.optDouble("unitCost", 0.0),
                                totalCost = itemObj.optDouble("totalCost", 0.0)
                            )
                        )
                    }

                    purchaseEntities.add(
                        PurchaseEntity(
                            id = p.optString("id"),
                            purchaseNumber = p.optString("purchaseNumber"),
                            orgId = p.optString("orgId").ifBlank { targetOrgId },
                            storeId = p.optString("storeId").ifBlank { targetStoreId },
                            warehouseId = p.optString("warehouseId").ifBlank { targetWarehouseId },
                            supplierId = p.optString("supplierId"),
                            supplierName = p.optString("supplierName"),
                            items = purchaseItemsList,
                            totalAmount = p.optDouble("totalAmount", 0.0),
                            paidAmount = p.optDouble("paidAmount", 0.0),
                            status = p.optString("status", "COMPLETED"),
                            paymentStatus = p.optString("paymentStatus", "PAID"),
                            expectedDeliveryDate = p.optLong("expectedDeliveryDate", 0L).takeIf { it > 0L },
                            deliveredAt = p.optLong("deliveredAt", 0L).takeIf { it > 0L },
                            paymentDueDate = p.optLong("paymentDueDate", 0L).takeIf { it > 0L },
                            notes = p.optString("notes"),
                            createdAt = p.optLong("createdAt", System.currentTimeMillis()),
                            isSynced = p.optBoolean("isSynced", false)
                        )
                    )
                }
                if (purchaseEntities.isNotEmpty()) {
                    database.purchaseDao().insertPurchases(purchaseEntities)
                    purchasesRestored = purchaseEntities.size
                }
            }

            // Expenses
            if (rootObj.has("expenses")) {
                val arr = rootObj.getJSONArray("expenses")
                val expenseEntities = mutableListOf<ExpenseEntity>()
                for (i in 0 until arr.length()) {
                    val e = arr.getJSONObject(i)
                    expenseEntities.add(
                        ExpenseEntity(
                            id = e.optString("id"),
                            orgId = e.optString("orgId").ifBlank { targetOrgId },
                            storeId = e.optString("storeId").ifBlank { targetStoreId },
                            category = e.optString("category"),
                            amount = e.optDouble("amount", 0.0),
                            paymentMethod = e.optString("paymentMethod", "CASH"),
                            accountId = e.optString("accountId").ifBlank { null },
                            receiptRefNumber = e.optString("receiptRefNumber"),
                            receiptImagePath = resolveRestoredImage(e.optString("receiptImagePath")),
                            date = e.optString("date"),
                            occurredOn = e.optLong("occurredOn", 0L),
                            notes = e.optString("notes"),
                            userId = e.optString("userId").ifBlank { null },
                            createdAt = e.optLong("createdAt", System.currentTimeMillis()),
                            isSynced = e.optBoolean("isSynced", false)
                        )
                    )
                }
                if (expenseEntities.isNotEmpty()) {
                    database.expenseDao().insertExpenses(expenseEntities)
                    expensesRestored = expenseEntities.size
                }
            }

            // Ledger Entries
            if (rootObj.has("ledgerEntries")) {
                val arr = rootObj.getJSONArray("ledgerEntries")
                val ledgerEntities = mutableListOf<LedgerEntryEntity>()
                for (i in 0 until arr.length()) {
                    val l = arr.getJSONObject(i)
                    ledgerEntities.add(
                        LedgerEntryEntity(
                            id = l.optString("id"),
                            orgId = l.optString("orgId").ifBlank { targetOrgId },
                            storeId = l.optString("storeId").ifBlank { targetStoreId },
                            entryNumber = l.optString("entryNumber"),
                            type = try { LedgerType.valueOf(l.optString("type", "DEBIT")) } catch (_: Exception) { LedgerType.DEBIT },
                            category = try { LedgerCategory.valueOf(l.optString("category", "EXPENSE")) } catch (_: Exception) { LedgerCategory.EXPENSE },
                            amount = l.optDouble("amount", 0.0),
                            description = l.optString("description"),
                            referenceId = l.optString("referenceId").ifBlank { null },
                            accountId = l.optString("accountId").ifBlank { null },
                            receiptRefNumber = l.optString("receiptRefNumber"),
                            receiptImagePath = resolveRestoredImage(l.optString("receiptImagePath")),
                            createdAt = l.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
                if (ledgerEntities.isNotEmpty()) {
                    database.ledgerDao().insertLedgerEntries(ledgerEntities)
                    ledgerEntriesRestored = ledgerEntities.size
                }
            }

            // Financial Accounts
            if (rootObj.has("financialAccounts")) {
                val arr = rootObj.getJSONArray("financialAccounts")
                val list = mutableListOf<FinancialAccountEntity>()
                for (i in 0 until arr.length()) {
                    val a = arr.getJSONObject(i)
                    list.add(
                        FinancialAccountEntity(
                            id = a.optString("id"),
                            orgId = a.optString("orgId").ifBlank { targetOrgId },
                            storeId = a.optString("storeId").ifBlank { targetStoreId },
                            type = a.optString("type", "BANK"),
                            title = a.optString("title"),
                            bankName = a.optString("bankName"),
                            ownerName = a.optString("ownerName"),
                            cardNumber = a.optString("cardNumber"),
                            iban = a.optString("iban"),
                            accountNumber = a.optString("accountNumber"),
                            initialBalance = a.optLong("initialBalance", 0L),
                            initialBalanceDate = a.optLong("initialBalanceDate", 0L),
                            isDefault = a.optBoolean("isDefault", false),
                            isActive = a.optBoolean("isActive", true),
                            note = a.optString("note"),
                            createdAt = a.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
                if (list.isNotEmpty()) {
                    database.financialAccountDao().insertAccounts(list)
                    financialAccountsRestored = list.size
                }
            }

            // Account Transactions
            if (rootObj.has("accountTransactions")) {
                val arr = rootObj.getJSONArray("accountTransactions")
                val list = mutableListOf<AccountTransactionEntity>()
                for (i in 0 until arr.length()) {
                    val t = arr.getJSONObject(i)
                    list.add(
                        AccountTransactionEntity(
                            id = t.optString("id"),
                            orgId = t.optString("orgId").ifBlank { targetOrgId },
                            storeId = t.optString("storeId").ifBlank { targetStoreId },
                            accountId = t.optString("accountId"),
                            relatedAccountId = t.optString("relatedAccountId").ifBlank { null },
                            direction = t.optString("direction", "IN"),
                            amount = t.optLong("amount", 0L),
                            method = t.optString("method", "CARD_TO_CARD"),
                            sourceType = t.optString("sourceType", "MANUAL"),
                            sourceId = t.optString("sourceId").ifBlank { null },
                            partyType = t.optString("partyType").ifBlank { null },
                            partyId = t.optString("partyId").ifBlank { null },
                            partyName = t.optString("partyName"),
                            receiptRefNumber = t.optString("receiptRefNumber"),
                            receiptImagePath = resolveRestoredImage(t.optString("receiptImagePath")),
                            occurredAt = t.optLong("occurredAt", System.currentTimeMillis()),
                            note = t.optString("note"),
                            createdAt = t.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
                if (list.isNotEmpty()) {
                    database.accountTransactionDao().insertTransactions(list)
                }
            }

            // Cheques
            if (rootObj.has("cheques")) {
                val arr = rootObj.getJSONArray("cheques")
                val list = mutableListOf<ChequeEntity>()
                for (i in 0 until arr.length()) {
                    val c = arr.getJSONObject(i)
                    list.add(
                        ChequeEntity(
                            id = c.optString("id"),
                            orgId = c.optString("orgId").ifBlank { targetOrgId },
                            storeId = c.optString("storeId").ifBlank { targetStoreId },
                            direction = c.optString("direction", "RECEIVABLE"),
                            chequeNumber = c.optString("chequeNumber"),
                            sayadId = c.optString("sayadId"),
                            issuerBankName = c.optString("issuerBankName"),
                            bankAccountId = c.optString("bankAccountId").ifBlank { null },
                            partyType = c.optString("partyType", "OTHER"),
                            partyId = c.optString("partyId"),
                            partyName = c.optString("partyName"),
                            refType = c.optString("refType", "MANUAL"),
                            refId = c.optString("refId").ifBlank { null },
                            refNumber = c.optString("refNumber"),
                            amount = c.optLong("amount", 0L),
                            settledAmount = c.optLong("settledAmount", 0L),
                            issueDate = c.optLong("issueDate", System.currentTimeMillis()),
                            dueDate = c.optLong("dueDate", System.currentTimeMillis()),
                            status = c.optString("status", "PENDING"),
                            endorsedToPartyId = c.optString("endorsedToPartyId").ifBlank { null },
                            endorsedToPartyName = c.optString("endorsedToPartyName").ifBlank { null },
                            endorsedRefId = c.optString("endorsedRefId").ifBlank { null },
                            imagePath = resolveRestoredImage(c.optString("imagePath")),
                            clearedAt = c.optLong("clearedAt", 0L).takeIf { it > 0L },
                            clearedTransactionId = c.optString("clearedTransactionId").ifBlank { null },
                            note = c.optString("note"),
                            createdAt = c.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
                if (list.isNotEmpty()) {
                    database.chequeDao().insertCheques(list)
                    chequesRestored = list.size
                }
            }

            // Credit Debts
            if (rootObj.has("creditDebts")) {
                val arr = rootObj.getJSONArray("creditDebts")
                val list = mutableListOf<CreditDebtEntity>()
                for (i in 0 until arr.length()) {
                    val d = arr.getJSONObject(i)
                    list.add(
                        CreditDebtEntity(
                            id = d.optString("id"),
                            orgId = d.optString("orgId").ifBlank { targetOrgId },
                            storeId = d.optString("storeId").ifBlank { targetStoreId },
                            direction = d.optString("direction", "RECEIVABLE"),
                            partyType = d.optString("partyType", "CUSTOMER"),
                            partyId = d.optString("partyId"),
                            partyName = d.optString("partyName"),
                            refType = d.optString("refType", "MANUAL"),
                            refId = d.optString("refId"),
                            refNumber = d.optString("refNumber"),
                            installmentLabel = d.optString("installmentLabel"),
                            totalAmount = d.optLong("totalAmount", 0L),
                            paidAmount = d.optLong("paidAmount", 0L),
                            dueDate = d.optLong("dueDate", System.currentTimeMillis()),
                            status = d.optString("status", "OPEN"),
                            guaranteeType = d.optString("guaranteeType", "NONE"),
                            guaranteeRef = d.optString("guaranteeRef"),
                            guaranteeImagePath = resolveRestoredImage(d.optString("guaranteeImagePath")),
                            note = d.optString("note"),
                            createdAt = d.optLong("createdAt", System.currentTimeMillis()),
                            settledAt = d.optLong("settledAt", 0L).takeIf { it > 0L }
                        )
                    )
                }
                if (list.isNotEmpty()) {
                    database.creditDebtDao().insertDebts(list)
                    creditDebtsRestored = list.size
                }
            }

            // Bank SMS Records
            if (rootObj.has("bankSmsRecords")) {
                val arr = rootObj.getJSONArray("bankSmsRecords")
                val list = mutableListOf<BankSmsRecordEntity>()
                for (i in 0 until arr.length()) {
                    val s = arr.getJSONObject(i)
                    val bal = s.optLong("balanceAfter", -1L)
                    list.add(
                        BankSmsRecordEntity(
                            id = s.optString("id"),
                            orgId = s.optString("orgId").ifBlank { targetOrgId },
                            sender = s.optString("sender"),
                            rawBody = s.optString("rawBody"),
                            messageHash = s.optString("messageHash"),
                            receivedAt = s.optLong("receivedAt", System.currentTimeMillis()),
                            bankName = s.optString("bankName"),
                            direction = s.optString("direction", "IN"),
                            amountToman = s.optLong("amountToman", 0L),
                            originalAmountRaw = s.optLong("originalAmountRaw", 0L),
                            rawUnit = s.optString("rawUnit", "RIAL"),
                            method = s.optString("method", "CARD_TO_CARD"),
                            cardLast4 = s.optString("cardLast4"),
                            accountFragment = s.optString("accountFragment"),
                            refNumber = s.optString("refNumber"),
                            balanceAfter = bal.takeIf { it >= 0L },
                            isChequeHint = s.optBoolean("isChequeHint", false),
                            chequeNumber = s.optString("chequeNumber"),
                            counterpartyHint = s.optString("counterpartyHint"),
                            matchedAccountId = s.optString("matchedAccountId").ifBlank { null },
                            status = s.optString("status", "PENDING"),
                            appliedTargetType = s.optString("appliedTargetType").ifBlank { null },
                            appliedTargetId = s.optString("appliedTargetId").ifBlank { null },
                            note = s.optString("note"),
                            createdAt = s.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
                if (list.isNotEmpty()) {
                    database.bankSmsDao().insertSmsListReplace(list)
                    bankSmsRestored = list.size
                }
            }

            // بازگردانی آواتار کاربر در صورت وجود در بکاپ
            rootObj.optJSONObject("tenantInfo")?.optString("userAvatarUrl")?.takeIf { it.isNotBlank() }?.let { rawAvatar ->
                val resolvedAvatar = resolveRestoredImage(rawAvatar)
                if (!resolvedAvatar.isNullOrBlank()) {
                    tenantPreferences?.setUserAvatarUrl(resolvedAvatar)
                }
            }

            if (tenantPreferences != null && targetOrgId.isNotBlank()) {
                tenantPreferences.setActiveTenant(
                    orgId = targetOrgId,
                    storeId = targetStoreId,
                    warehouseId = targetWarehouseId
                )
            }

            Result.success(
                BackupRestoreSummary(
                    productsCount = productsRestored,
                    salesOrdersCount = salesOrdersRestored,
                    customersCount = customersRestored,
                    suppliersCount = suppliersRestored,
                    purchasesCount = purchasesRestored,
                    expensesCount = expensesRestored,
                    ledgerEntriesCount = ledgerEntriesRestored,
                    financialAccountsCount = financialAccountsRestored,
                    chequesCount = chequesRestored,
                    creditDebtsCount = creditDebtsRestored,
                    imagesCount = restoredImagesMap.size,
                    bankSmsCount = bankSmsRestored
                )
            )
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(Exception("خطا در بازگردانی فایل پشتیبان: ${e.localizedMessage}"))
        }
    }
}
