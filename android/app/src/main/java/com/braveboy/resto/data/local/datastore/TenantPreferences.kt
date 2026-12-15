package com.braveboy.resto.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.braveboy.resto.data.model.TenantState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.tenantDataStore: DataStore<Preferences> by preferencesDataStore(name = "tenant_preferences")

/**
 * Which business, store and warehouse the person is currently working in.
 */
class TenantPreferences(private val context: Context) {

    private object PreferenceKeys {
        val ACTIVE_ORG_ID = stringPreferencesKey("active_org_id")
        val ACTIVE_STORE_ID = stringPreferencesKey("active_store_id")
        val ACTIVE_WAREHOUSE_ID = stringPreferencesKey("active_warehouse_id")
        val USER_ID = stringPreferencesKey("user_id")
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_ROLE = stringPreferencesKey("user_role")
        val USER_AVATAR_URL = stringPreferencesKey("user_avatar_url")
        val LANGUAGE = stringPreferencesKey("language")
        val ONBOARDING_DISMISSED = booleanPreferencesKey("onboarding_dismissed")
        val ONBOARDING_STEP_SUPPLIERS_SKIPPED = booleanPreferencesKey("onboarding_step_suppliers_skipped")
        val HAS_SEEN_ONBOARDING_DIALOG = booleanPreferencesKey("has_seen_onboarding_dialog")
        val DEFAULT_TAX_RATE = stringPreferencesKey("default_tax_rate")
        val CUSTOM_MESSAGE_TEMPLATES = stringPreferencesKey("custom_message_templates")
        val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
        val FINANCIAL_INFLOW_CATEGORIES = stringSetPreferencesKey("financial_inflow_categories")
        val FINANCIAL_OUTFLOW_CATEGORIES = stringSetPreferencesKey("financial_outflow_categories")
        val CURRENCY_UNIT = stringPreferencesKey("currency_unit")
        val CURRENCY_RATE = stringPreferencesKey("currency_rate")
        val STORE_NAME = stringPreferencesKey("store_name")
        val DUE_REMINDERS_ENABLED = booleanPreferencesKey("due_reminders_enabled")
        val DUE_REMINDER_LEAD_DAYS = intPreferencesKey("due_reminder_lead_days")
        val DUE_REMINDER_HOUR = intPreferencesKey("due_reminder_hour")
        val IMAGE_STORAGE_TREE_URI = stringPreferencesKey("image_storage_tree_uri")
        val IMAGE_STORAGE_DISPLAY_PATH = stringPreferencesKey("image_storage_display_path")
        val BANK_SMS_AUTO_CAPTURE_ENABLED = booleanPreferencesKey("bank_sms_auto_capture_enabled")
        val HAS_DISMISSED_STORAGE_BACKUP_NOTICE = booleanPreferencesKey("has_dismissed_storage_backup_notice")
        val LAST_BACKUP_TIMESTAMP = longPreferencesKey("last_backup_timestamp")
    }

    val currencyUnit: Flow<String> = context.tenantDataStore.data.map { prefs ->
        prefs[PreferenceKeys.CURRENCY_UNIT] ?: "تومان"
    }

    val currencyRate: Flow<Double> = context.tenantDataStore.data.map { prefs ->
        prefs[PreferenceKeys.CURRENCY_RATE]?.toDoubleOrNull() ?: 1.0
    }

    suspend fun setCurrencyUnit(unit: String) {
        context.tenantDataStore.edit { prefs ->
            prefs[PreferenceKeys.CURRENCY_UNIT] = unit.trim().ifBlank { "تومان" }
        }
    }

    suspend fun setCurrencyRate(rate: Double) {
        context.tenantDataStore.edit { prefs ->
            prefs[PreferenceKeys.CURRENCY_RATE] = if (rate > 0.0) rate.toString() else "1.0"
        }
    }

    val isDarkMode: Flow<Boolean> = context.tenantDataStore.data.map { prefs ->
        prefs[PreferenceKeys.IS_DARK_MODE] ?: true
    }

    suspend fun setDarkMode(isDark: Boolean) {
        context.tenantDataStore.edit { prefs ->
            prefs[PreferenceKeys.IS_DARK_MODE] = isDark
        }
    }

    val defaultTaxRate: Flow<Double> = context.tenantDataStore.data.map { prefs ->
        prefs[PreferenceKeys.DEFAULT_TAX_RATE]?.toDoubleOrNull() ?: 0.0
    }

    suspend fun setDefaultTaxRate(rate: Double) {
        context.tenantDataStore.edit { prefs ->
            prefs[PreferenceKeys.DEFAULT_TAX_RATE] = rate.toString()
        }
    }

    val inflowCategories: Flow<List<String>> = context.tenantDataStore.data.map { prefs ->
        val set = prefs[PreferenceKeys.FINANCIAL_INFLOW_CATEGORIES]
        val list = set?.toList() ?: listOf("ورود نقدینگی", "شارژ حساب", "تزریق سرمایه", "دریافت وام")
        list.filter { it.isNotBlank() }.distinct()
    }

    val outflowCategories: Flow<List<String>> = context.tenantDataStore.data.map { prefs ->
        val set = prefs[PreferenceKeys.FINANCIAL_OUTFLOW_CATEGORIES]
        val list = set?.toList() ?: listOf("خروج نقدینگی", "قبوض و شارژ", "اجاره دفتر/مغازه", "حقوق و دستمزد", "خرید ملزومات")
        list.filter { it.isNotBlank() }.distinct()
    }

    suspend fun saveInflowCategory(category: String) {
        if (category.isBlank()) return
        context.tenantDataStore.edit { prefs ->
            val current = prefs[PreferenceKeys.FINANCIAL_INFLOW_CATEGORIES] ?: setOf("ورود نقدینگی", "شارژ حساب", "تزریق سرمایه", "دریافت وام")
            prefs[PreferenceKeys.FINANCIAL_INFLOW_CATEGORIES] = current + category.trim()
        }
    }

    suspend fun deleteInflowCategory(category: String) {
        context.tenantDataStore.edit { prefs ->
            val current = prefs[PreferenceKeys.FINANCIAL_INFLOW_CATEGORIES] ?: setOf("ورود نقدینگی", "شارژ حساب", "تزریق سرمایه", "دریافت وام")
            prefs[PreferenceKeys.FINANCIAL_INFLOW_CATEGORIES] = current - category.trim()
        }
    }

    suspend fun saveOutflowCategory(category: String) {
        if (category.isBlank()) return
        context.tenantDataStore.edit { prefs ->
            val current = prefs[PreferenceKeys.FINANCIAL_OUTFLOW_CATEGORIES] ?: setOf("خروج نقدینگی", "قبوض و شارژ", "اجاره دفتر/مغازه", "حقوق و دستمزد", "خرید ملزومات")
            prefs[PreferenceKeys.FINANCIAL_OUTFLOW_CATEGORIES] = current + category.trim()
        }
    }

    suspend fun deleteOutflowCategory(category: String) {
        context.tenantDataStore.edit { prefs ->
            val current = prefs[PreferenceKeys.FINANCIAL_OUTFLOW_CATEGORIES] ?: setOf("خروج نقدینگی", "قبوض و شارژ", "اجاره دفتر/مغازه", "حقوق و دستمزد", "خرید ملزومات")
            prefs[PreferenceKeys.FINANCIAL_OUTFLOW_CATEGORIES] = current - category.trim()
        }
    }

    val customMessageTemplates: Flow<List<com.braveboy.resto.data.model.MessageTemplate>> = context.tenantDataStore.data.map { prefs ->
        val rawJson = prefs[PreferenceKeys.CUSTOM_MESSAGE_TEMPLATES] ?: ""
        if (rawJson.isBlank()) {
            emptyList()
        } else {
            try {
                val moshi = com.squareup.moshi.Moshi.Builder().build()
                val type = com.squareup.moshi.Types.newParameterizedType(List::class.java, com.braveboy.resto.data.model.MessageTemplate::class.java)
                val adapter = moshi.adapter<List<com.braveboy.resto.data.model.MessageTemplate>>(type)
                adapter.fromJson(rawJson) ?: emptyList()
            } catch (_: Exception) {
                emptyList()
            }
        }
    }

    suspend fun saveCustomMessageTemplate(template: com.braveboy.resto.data.model.MessageTemplate) {
        context.tenantDataStore.edit { prefs ->
            val existingJson = prefs[PreferenceKeys.CUSTOM_MESSAGE_TEMPLATES] ?: ""
            val moshi = com.squareup.moshi.Moshi.Builder().build()
            val type = com.squareup.moshi.Types.newParameterizedType(List::class.java, com.braveboy.resto.data.model.MessageTemplate::class.java)
            val adapter = moshi.adapter<List<com.braveboy.resto.data.model.MessageTemplate>>(type)
            val currentList = try { adapter.fromJson(existingJson) ?: emptyList() } catch (_: Exception) { emptyList() }
            val updatedList = currentList.filter { it.id != template.id } + template
            prefs[PreferenceKeys.CUSTOM_MESSAGE_TEMPLATES] = adapter.toJson(updatedList)
        }
    }

    suspend fun deleteCustomMessageTemplate(id: String) {
        context.tenantDataStore.edit { prefs ->
            val existingJson = prefs[PreferenceKeys.CUSTOM_MESSAGE_TEMPLATES] ?: ""
            val moshi = com.squareup.moshi.Moshi.Builder().build()
            val type = com.squareup.moshi.Types.newParameterizedType(List::class.java, com.braveboy.resto.data.model.MessageTemplate::class.java)
            val adapter = moshi.adapter<List<com.braveboy.resto.data.model.MessageTemplate>>(type)
            val currentList = try { adapter.fromJson(existingJson) ?: emptyList() } catch (_: Exception) { emptyList() }
            val updatedList = currentList.filter { it.id != id }
            prefs[PreferenceKeys.CUSTOM_MESSAGE_TEMPLATES] = adapter.toJson(updatedList)
        }
    }

    val tenantState: Flow<TenantState> = context.tenantDataStore.data.map { prefs ->
        val orgId = prefs[PreferenceKeys.ACTIVE_ORG_ID] ?: ""
        val userId = prefs[PreferenceKeys.USER_ID] ?: ""
        TenantState(
            activeOrgId = orgId,
            activeStoreId = prefs[PreferenceKeys.ACTIVE_STORE_ID] ?: "",
            activeWarehouseId = prefs[PreferenceKeys.ACTIVE_WAREHOUSE_ID] ?: "",
            userId = userId,
            userName = prefs[PreferenceKeys.USER_NAME] ?: "",
            userRole = prefs[PreferenceKeys.USER_ROLE] ?: "",
            userAvatarUrl = prefs[PreferenceKeys.USER_AVATAR_URL] ?: "",
            storeName = prefs[PreferenceKeys.STORE_NAME]?.ifBlank { null } ?: "فروشگاه",
            language = prefs[PreferenceKeys.LANGUAGE] ?: "fa",
            isLoggedIn = userId.isNotBlank() || orgId.isNotBlank()
        )
    }

    suspend fun setStoreName(storeName: String) {
        context.tenantDataStore.edit { prefs ->
            prefs[PreferenceKeys.STORE_NAME] = storeName.trim()
        }
    }

    suspend fun setUserAvatarUrl(avatarUrl: String) {
        context.tenantDataStore.edit { prefs ->
            prefs[PreferenceKeys.USER_AVATAR_URL] = avatarUrl
        }
    }

    suspend fun setUserInfo(userId: String, userName: String, userRole: String) {
        context.tenantDataStore.edit { prefs ->
            prefs[PreferenceKeys.USER_ID] = userId
            prefs[PreferenceKeys.USER_NAME] = userName
            prefs[PreferenceKeys.USER_ROLE] = userRole
        }
    }

    suspend fun setActiveTenant(orgId: String, storeId: String, warehouseId: String) {
        context.tenantDataStore.edit { prefs ->
            prefs[PreferenceKeys.ACTIVE_ORG_ID] = orgId
            prefs[PreferenceKeys.ACTIVE_STORE_ID] = storeId
            prefs[PreferenceKeys.ACTIVE_WAREHOUSE_ID] = warehouseId
        }
    }

    suspend fun setActiveStore(storeId: String, warehouseId: String) {
        context.tenantDataStore.edit { prefs ->
            prefs[PreferenceKeys.ACTIVE_STORE_ID] = storeId
            prefs[PreferenceKeys.ACTIVE_WAREHOUSE_ID] = warehouseId
        }
    }

    suspend fun setActiveWarehouse(warehouseId: String) {
        context.tenantDataStore.edit { prefs ->
            prefs[PreferenceKeys.ACTIVE_WAREHOUSE_ID] = warehouseId
        }
    }

    suspend fun setLanguage(language: String) {
        context.tenantDataStore.edit { prefs ->
            prefs[PreferenceKeys.LANGUAGE] = language
        }
    }

    /** Choosing a different business must not leave the previous person's context behind. */
    suspend fun clearActiveTenant() {
        context.tenantDataStore.edit { prefs ->
            prefs.remove(PreferenceKeys.ACTIVE_ORG_ID)
            prefs.remove(PreferenceKeys.ACTIVE_STORE_ID)
            prefs.remove(PreferenceKeys.ACTIVE_WAREHOUSE_ID)
            prefs.remove(PreferenceKeys.USER_ID)
            prefs.remove(PreferenceKeys.USER_NAME)
            prefs.remove(PreferenceKeys.USER_ROLE)
        }
    }

    val isOnboardingDismissed: Flow<Boolean> = context.tenantDataStore.data.map { prefs ->
        prefs[PreferenceKeys.ONBOARDING_DISMISSED] ?: false
    }

    suspend fun setOnboardingDismissed(dismissed: Boolean) {
        context.tenantDataStore.edit { prefs ->
            prefs[PreferenceKeys.ONBOARDING_DISMISSED] = dismissed
        }
    }

    val isSupplierStepSkipped: Flow<Boolean> = context.tenantDataStore.data.map { prefs ->
        prefs[PreferenceKeys.ONBOARDING_STEP_SUPPLIERS_SKIPPED] ?: false
    }

    suspend fun setSupplierStepSkipped(skipped: Boolean) {
        context.tenantDataStore.edit { prefs ->
            prefs[PreferenceKeys.ONBOARDING_STEP_SUPPLIERS_SKIPPED] = skipped
        }
    }

    val hasSeenOnboardingDialog: Flow<Boolean> = context.tenantDataStore.data.map { prefs ->
        prefs[PreferenceKeys.HAS_SEEN_ONBOARDING_DIALOG] ?: false
    }

    suspend fun setHasSeenOnboardingDialog(seen: Boolean) {
        context.tenantDataStore.edit { prefs ->
            prefs[PreferenceKeys.HAS_SEEN_ONBOARDING_DIALOG] = seen
        }
    }

    val dueRemindersEnabled: Flow<Boolean> = context.tenantDataStore.data.map { prefs ->
        prefs[PreferenceKeys.DUE_REMINDERS_ENABLED] ?: true
    }

    suspend fun setDueRemindersEnabled(enabled: Boolean) {
        context.tenantDataStore.edit { prefs ->
            prefs[PreferenceKeys.DUE_REMINDERS_ENABLED] = enabled
        }
    }

    val dueReminderLeadDays: Flow<Int> = context.tenantDataStore.data.map { prefs ->
        prefs[PreferenceKeys.DUE_REMINDER_LEAD_DAYS] ?: 1
    }

    suspend fun setDueReminderLeadDays(days: Int) {
        context.tenantDataStore.edit { prefs ->
            prefs[PreferenceKeys.DUE_REMINDER_LEAD_DAYS] = days.coerceIn(0, 7)
        }
    }

    val dueReminderHour: Flow<Int> = context.tenantDataStore.data.map { prefs ->
        prefs[PreferenceKeys.DUE_REMINDER_HOUR] ?: 9
    }

    suspend fun setDueReminderHour(hour: Int) {
        context.tenantDataStore.edit { prefs ->
            prefs[PreferenceKeys.DUE_REMINDER_HOUR] = hour.coerceIn(0, 23)
        }
    }

    val imageStorageTreeUri: Flow<String?> = context.tenantDataStore.data.map { prefs ->
        prefs[PreferenceKeys.IMAGE_STORAGE_TREE_URI]?.takeIf { it.isNotBlank() }
    }

    val imageStorageDisplayPath: Flow<String> = context.tenantDataStore.data.map { prefs ->
        prefs[PreferenceKeys.IMAGE_STORAGE_DISPLAY_PATH] ?: ""
    }

    suspend fun setImageStorageLocation(treeUri: String?, displayPath: String) {
        context.tenantDataStore.edit { prefs ->
            if (treeUri.isNullOrBlank()) {
                prefs.remove(PreferenceKeys.IMAGE_STORAGE_TREE_URI)
                prefs.remove(PreferenceKeys.IMAGE_STORAGE_DISPLAY_PATH)
            } else {
                prefs[PreferenceKeys.IMAGE_STORAGE_TREE_URI] = treeUri
                prefs[PreferenceKeys.IMAGE_STORAGE_DISPLAY_PATH] = displayPath
            }
        }
    }

    val bankSmsAutoCaptureEnabled: Flow<Boolean> = context.tenantDataStore.data.map { prefs ->
        prefs[PreferenceKeys.BANK_SMS_AUTO_CAPTURE_ENABLED] ?: false
    }

    suspend fun setBankSmsAutoCaptureEnabled(enabled: Boolean) {
        context.tenantDataStore.edit { prefs ->
            prefs[PreferenceKeys.BANK_SMS_AUTO_CAPTURE_ENABLED] = enabled
        }
    }

    val hasDismissedStorageBackupNotice: Flow<Boolean> = context.tenantDataStore.data.map { prefs ->
        prefs[PreferenceKeys.HAS_DISMISSED_STORAGE_BACKUP_NOTICE] ?: false
    }

    suspend fun setHasDismissedStorageBackupNotice(dismissed: Boolean) {
        context.tenantDataStore.edit { prefs ->
            prefs[PreferenceKeys.HAS_DISMISSED_STORAGE_BACKUP_NOTICE] = dismissed
        }
    }

    val lastBackupTimestamp: Flow<Long> = context.tenantDataStore.data.map { prefs ->
        prefs[PreferenceKeys.LAST_BACKUP_TIMESTAMP] ?: 0L
    }

    suspend fun setLastBackupTimestamp(timestamp: Long) {
        context.tenantDataStore.edit { prefs ->
            prefs[PreferenceKeys.LAST_BACKUP_TIMESTAMP] = timestamp
        }
    }
}
