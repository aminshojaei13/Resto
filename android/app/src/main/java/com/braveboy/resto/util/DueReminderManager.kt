package com.braveboy.resto.util

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.braveboy.resto.MainActivity
import com.braveboy.resto.R
import com.braveboy.resto.data.local.datastore.TenantPreferences
import com.braveboy.resto.data.local.db.AppDatabase
import com.braveboy.resto.domain.treasury.ChequeDirection
import com.braveboy.resto.domain.treasury.DebtDirection
import com.braveboy.resto.domain.treasury.DueUrgency
import com.braveboy.resto.domain.treasury.TreasuryMath
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

object DueReminderNotifier {
    const val CHANNEL_ID = "resto_due_reminders"
    private const val NOTIFICATION_ID = 41001

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "یادآور سررسید چک و نسیه",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "اعلان یادآوری سررسید چک‌های دریافتی/پرداختی و اقساط نسیه"
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    suspend fun checkAndNotify(
        context: Context,
        forceNotifyEvenIfEmpty: Boolean = false
    ): Int {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return 0

        val prefs = TenantPreferences(context)
        val enabled = prefs.dueRemindersEnabled.first()
        if (!enabled && !forceNotifyEvenIfEmpty) return 0

        val leadDays = prefs.dueReminderLeadDays.first()
        val now = System.currentTimeMillis()
        val untilMillis = TreasuryMath.endOfLocalDay(now) + leadDays.coerceAtLeast(0).toLong() * TreasuryMath.DAY_MILLIS

        val db = AppDatabase.getInstance(context)
        val dueCheques = db.chequeDao().getActiveDueChequesUntil(untilMillis)
        val dueDebts = db.creditDebtDao().getOpenDueDebtsUntil(untilMillis)
            .filter { (it.totalAmount - it.paidAmount) > 0L }

        val totalItems = dueCheques.size + dueDebts.size
        if (totalItems == 0) {
            if (forceNotifyEvenIfEmpty) {
                postNotification(
                    context = context,
                    title = "یادآور سررسید چک و نسیه فعال است",
                    body = "در بازه انتخاب‌شده هیچ چک یا قسط سررسیدداری ثبت نشده است.",
                    lines = emptyList()
                )
            }
            return 0
        }

        val lines = mutableListOf<String>()
        dueCheques.sortedBy { it.dueDate }.take(4).forEach { c ->
            val dir = if (c.direction == ChequeDirection.PAYABLE.code) "چک پرداختی" else "چک دریافتی"
            val urgency = TreasuryMath.classifyDueUrgency(c.dueDate, now, leadDays)
            val amt = PersianFormatter.formatTomans(c.amount.toDouble())
            lines += "• $dir (${urgency.titleFa}): $amt تومان · ${c.partyName.ifBlank { c.chequeNumber }}"
        }
        dueDebts.sortedBy { it.dueDate }.take(4).forEach { d ->
            val dir = if (d.direction == DebtDirection.PAYABLE.code) "بدهی نسیه" else "طلب نسیه"
            val urgency = TreasuryMath.classifyDueUrgency(d.dueDate, now, leadDays)
            val rem = (d.totalAmount - d.paidAmount).coerceAtLeast(0L)
            val amt = PersianFormatter.formatTomans(rem.toDouble())
            lines += "• $dir (${urgency.titleFa}): $amt تومان · ${d.partyName}"
        }

        val overdueCount = dueCheques.count { TreasuryMath.classifyDueUrgency(it.dueDate, now, leadDays) == DueUrgency.OVERDUE } +
            dueDebts.count { TreasuryMath.classifyDueUrgency(it.dueDate, now, leadDays) == DueUrgency.OVERDUE }

        val title = if (overdueCount > 0) {
            "هشدار سررسید: ${PersianFormatter.toPersianDigits(totalItems)} مورد (${PersianFormatter.toPersianDigits(overdueCount)} معوق)"
        } else {
            "یادآور سررسید: ${PersianFormatter.toPersianDigits(totalItems)} چک و نسیه نزدیک"
        }

        val summaryLine = buildString {
            if (dueCheques.isNotEmpty()) append("${PersianFormatter.toPersianDigits(dueCheques.size)} چک")
            if (dueCheques.isNotEmpty() && dueDebts.isNotEmpty()) append(" و ")
            if (dueDebts.isNotEmpty()) append("${PersianFormatter.toPersianDigits(dueDebts.size)} نسیه/قسط")
            append(" نیاز به بررسی دارند.")
        }

        postNotification(context, title, summaryLine, lines)
        return totalItems
    }

    private fun postNotification(
        context: Context,
        title: String,
        body: String,
        lines: List<String>
    ) {
        if (!hasNotificationPermission(context)) return

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            41002,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_resto)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)

        if (lines.isNotEmpty()) {
            val inbox = NotificationCompat.InboxStyle().setSummaryText(body)
            lines.take(5).forEach { inbox.addLine(it) }
            builder.setStyle(inbox)
        }

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build())
        } catch (_: SecurityException) {
            // Ignored if permission was revoked at runtime
        }
    }
}

object DueReminderScheduler {
    private const val REQUEST_CODE = 41009

    fun scheduleDaily(context: Context, hourOfDay: Int = 9) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, DueReminderReceiver::class.java).apply {
            action = DueReminderReceiver.ACTION_CHECK_DUE
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hourOfDay.coerceIn(0, 23))
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_MONTH, 1)
            }
        }

        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent
        )
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, DueReminderReceiver::class.java).apply {
            action = DueReminderReceiver.ACTION_CHECK_DUE
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }
}

class DueReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action
        if (action == Intent.ACTION_BOOT_COMPLETED) {
            CoroutineScope(Dispatchers.IO).launch {
                val prefs = TenantPreferences(context)
                if (prefs.dueRemindersEnabled.first()) {
                    DueReminderScheduler.scheduleDaily(context, prefs.dueReminderHour.first())
                }
            }
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                DueReminderNotifier.checkAndNotify(context)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_CHECK_DUE = "com.braveboy.resto.ACTION_CHECK_DUE_REMINDERS"
    }
}
