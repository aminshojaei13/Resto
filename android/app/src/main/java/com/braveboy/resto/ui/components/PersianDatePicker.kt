package com.braveboy.resto.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.min
import com.braveboy.resto.util.PersianFormatter
import com.braveboy.resto.util.PersianFormatter.toPersianDigits

private val WEEKDAY_LABELS = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")

/**
 * Jalali (Persian) date picker. Returns local-midnight epoch millis of the chosen day.
 */
@Composable
fun PersianDatePickerDialog(
    initialMillis: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
) {
    val initial = remember(initialMillis) { PersianFormatter.toJalaliParts(initialMillis) }
    var year by remember { mutableIntStateOf(initial.first) }
    var month by remember { mutableIntStateOf(initial.second) }
    var day by remember { mutableIntStateOf(initial.third) }

    val monthLength = PersianFormatter.jalaliMonthLength(year, month)
    val safeDay = min(day, monthLength)

    // Weekday offset of the 1st day, with Saturday as the first column.
    val firstWeekday = remember(year, month) {
        val millis = PersianFormatter.jalaliToMillis(year, month, 1)
        val dow = java.util.Calendar.getInstance().apply { timeInMillis = millis }
            .get(java.util.Calendar.DAY_OF_WEEK) // Sunday=1 ... Saturday=7
        (dow - java.util.Calendar.SATURDAY + 7) % 7
    }

    RestoDialog(
        title = "انتخاب تاریخ",
        onDismissRequest = onDismiss,
        confirmText = "تأیید",
        dismissText = "لغو",
        onConfirm = { onConfirm(PersianFormatter.jalaliToMillis(year, month, safeDay)) },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = {
                if (month == 1) { month = 12; year-- } else month--
            }) { Text("‹") }
            Text(
                text = toPersianDigits("${PersianFormatter.JALALI_MONTH_NAMES[month - 1]} $year"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            TextButton(onClick = {
                if (month == 12) { month = 1; year++ } else month++
            }) { Text("›") }
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            WEEKDAY_LABELS.forEach { label ->
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        val cells: List<Int?> = List(firstWeekday) { null } + (1..monthLength).map { it }
        cells.chunked(7).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                for (i in 0 until 7) {
                    val d = week.getOrNull(i)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (d != null) {
                            val selected = d == safeDay
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                                    )
                                    .clickable { day = d },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = toPersianDigits(d.toString()),
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
