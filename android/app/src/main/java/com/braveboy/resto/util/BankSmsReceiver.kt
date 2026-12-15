package com.braveboy.resto.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Telephony
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.braveboy.resto.MainActivity
import com.braveboy.resto.R
import com.braveboy.resto.data.local.datastore.TenantPreferences
import com.braveboy.resto.data.repository.BankSmsRepository
import com.braveboy.resto.domain.treasury.TransactionDirection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * دریافت خودکار پیامک‌های بانکی هنگام ورود و ذخیرهٔ ایمن در صندوق پیامک‌های بانکی.
 */
class BankSmsReceiver : BroadcastReceiver(), KoinComponent {

    private val bankSmsRepository: BankSmsRepository by inject()
    private val tenantPreferences: TenantPreferences by inject()

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        // پیامک‌های چندتکه از یک فرستنده را به هم بچسبان
        val grouped = linkedMapOf<String, Pair<StringBuilder, Long>>()
        for (msg in messages) {
            val sender = msg.displayOriginatingAddress ?: msg.originatingAddress ?: ""
            val body = msg.displayMessageBody ?: ""
            val ts = msg.timestampMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
            val entry = grouped.getOrPut(sender) { StringBuilder() to ts }
            entry.first.append(body)
        }

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val enabled = tenantPreferences.bankSmsAutoCaptureEnabled.first()
                if (!enabled) return@launch
                val tenant = tenantPreferences.tenantState.first()
                val orgId = tenant.activeOrgId
                if (orgId.isBlank()) return@launch
                val currencyUnit = tenantPreferences.currencyUnit.first()

                for ((sender, pair) in grouped) {
                    val saved = bankSmsRepository.ingestSmsText(
                        orgId = orgId,
                        sender = sender,
                        rawBody = pair.first.toString(),
                        receivedAt = pair.second,
                        appCurrencyUnit = currencyUnit
                    )
                    if (saved != null) {
                        notifyNewBankSms(context, saved.bankName, saved.direction, saved.amountToman, currencyUnit)
                    }
                }
            } catch (_: Exception) {
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun notifyNewBankSms(
        context: Context,
        bankName: String,
        direction: TransactionDirection,
        amountToman: Long,
        currencyUnit: String
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val channelId = "resto_bank_sms_alerts"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "پیامک‌های بانکی شناسایی‌شده",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            4011,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dirLabel = if (direction == TransactionDirection.IN) "واریز" else "برداشت"
        val title = "پیامک بانکی جدید${if (bankName.isNotBlank()) " ($bankName)" else ""}"
        val body = "$dirLabel ${PersianFormatter.formatTomans(amountToman.toDouble())} $currencyUnit — برای اتصال به حساب/نسیه/چک ضربه بزنید"

        val notif = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify((System.currentTimeMillis() and 0x7FFF).toInt(), notif)
        }
    }
}
