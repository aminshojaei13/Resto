package com.braveboy.resto.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.braveboy.resto.ui.theme.RestoTheme
import com.braveboy.resto.util.PersianFormatter
import com.braveboy.resto.util.PersianFormatter.toPersianDigits
import kotlin.math.abs
import kotlin.math.min

private val WEEKDAY_LABELS = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")

private enum class DatePickerMode {
    DAY, MONTH, YEAR
}

/**
 * Jalali (Persian) date picker with scrollable year/month selection and swipe gestures.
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

    var pickerMode by remember { mutableStateOf(DatePickerMode.DAY) }

    val monthLength = PersianFormatter.jalaliMonthLength(year, month)
    val safeDay = min(day, monthLength)

    RestoDialog(
        title = "انتخاب تاریخ (شمسی)",
        onDismissRequest = onDismiss,
        confirmText = "تأیید",
        dismissText = "لغو",
        onConfirm = { onConfirm(PersianFormatter.jalaliToMillis(year, month, safeDay)) },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header Bar: Prev/Next Buttons + Month/Year Clickable Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // دکمه ماه بعد (سمت راست - آیکون به سمت راست)
                IconButton(
                    onClick = {
                        if (month == 12) {
                            month = 1
                            year++
                        } else {
                            month++
                        }
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "ماه بعد",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // دکمه انتخاب سریع ماه
                    Surface(
                        onClick = {
                            pickerMode =
                                if (pickerMode == DatePickerMode.MONTH) DatePickerMode.DAY else DatePickerMode.MONTH
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = if (pickerMode == DatePickerMode.MONTH) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Text(
                            text = PersianFormatter.JALALI_MONTH_NAMES[month - 1],
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (pickerMode == DatePickerMode.MONTH) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }

                    // دکمه انتخاب سریع سال
                    Surface(
                        onClick = {
                            pickerMode =
                                if (pickerMode == DatePickerMode.YEAR) DatePickerMode.DAY else DatePickerMode.YEAR
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = if (pickerMode == DatePickerMode.YEAR) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Text(
                            text = toPersianDigits(year.toString()),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (pickerMode == DatePickerMode.YEAR) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                // دکمه ماه قبل (سمت چپ - آیکون به سمت چپ)
                IconButton(
                    onClick = {
                        if (month == 1) {
                            month = 12
                            year--
                        } else {
                            month--
                        }
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "ماه قبل",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Animated Mode Switching (Days vs Month Grid vs Year Grid)
            AnimatedContent(
                targetState = pickerMode,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "DatePickerModeTransition"
            ) { mode ->
                when (mode) {
                    DatePickerMode.DAY -> {
                        AnimatedContent(
                            targetState = year to month,
                            transitionSpec = {
                                val isNext = (targetState.first > initialState.first) ||
                                        (targetState.first == initialState.first && targetState.second > initialState.second)
                                if (isNext) {
                                    (slideInHorizontally(animationSpec = tween(280)) { it } + fadeIn(tween(280))) togetherWith
                                            (slideOutHorizontally(animationSpec = tween(280)) { -it } + fadeOut(tween(280)))
                                } else {
                                    (slideInHorizontally(animationSpec = tween(280)) { -it } + fadeIn(tween(280))) togetherWith
                                            (slideOutHorizontally(animationSpec = tween(280)) { it } + fadeOut(tween(280)))
                                }
                            },
                            label = "MonthSlideAnimation"
                        ) { (curYear, curMonth) ->
                            DayGridPicker(
                                year = curYear,
                                month = curMonth,
                                safeDay = safeDay,
                                onDaySelected = { selectedDay ->
                                    day = selectedDay
                                },
                                onSwipeNextMonth = {
                                    if (month == 12) {
                                        month = 1
                                        year++
                                    } else {
                                        month++
                                    }
                                },
                                onSwipePrevMonth = {
                                    if (month == 1) {
                                        month = 12
                                        year--
                                    } else {
                                        month--
                                    }
                                }
                            )
                        }
                    }

                    DatePickerMode.MONTH -> {
                        MonthGridPicker(
                            selectedMonth = month,
                            onMonthSelected = { selected ->
                                month = selected
                                pickerMode = DatePickerMode.DAY
                            }
                        )
                    }

                    DatePickerMode.YEAR -> {
                        YearGridPicker(
                            selectedYear = year,
                            onYearSelected = { selected ->
                                year = selected
                                pickerMode = DatePickerMode.DAY
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DayGridPicker(
    year: Int,
    month: Int,
    safeDay: Int,
    onDaySelected: (Int) -> Unit,
    onSwipeNextMonth: () -> Unit,
    onSwipePrevMonth: () -> Unit
) {
    val monthLength = remember(year, month) { PersianFormatter.jalaliMonthLength(year, month) }

    // Weekday offset of the 1st day, with Saturday as the first column.
    val firstWeekday = remember(year, month) {
        val millis = PersianFormatter.jalaliToMillis(year, month, 1)
        val dow = java.util.Calendar.getInstance().apply { timeInMillis = millis }
            .get(java.util.Calendar.DAY_OF_WEEK)
        (dow - java.util.Calendar.SATURDAY + 7) % 7
    }

    var totalDragOffset by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(year, month) {
                detectHorizontalDragGestures(
                    onDragStart = { totalDragOffset = 0f },
                    onDragEnd = {
                        if (abs(totalDragOffset) > 60f) {
                            if (totalDragOffset > 0) {
                                // Drag Right -> Next Month
                                onSwipeNextMonth()
                            } else {
                                // Drag Left -> Prev Month
                                onSwipePrevMonth()
                            }
                        }
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        totalDragOffset += dragAmount
                    }
                )
            }
    ) {
        // Weekday Headers
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            WEEKDAY_LABELS.forEach { label ->
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Days Grid
        val weeks = remember(firstWeekday, monthLength) {
            val cells: List<Int?> = List(firstWeekday) { null } + (1..monthLength).map { it }
            cells.chunked(7)
        }
        weeks.forEach { week ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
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
                                    .clickable { onDaySelected(d) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = toPersianDigits(d.toString()),
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthGridPicker(
    selectedMonth: Int,
    onMonthSelected: (Int) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.height(200.dp)
    ) {
        items(12) { index ->
            val monthNum = index + 1
            val isSelected = monthNum == selectedMonth
            val monthName = PersianFormatter.JALALI_MONTH_NAMES[index]

            Surface(
                onClick = { onMonthSelected(monthNum) },
                shape = RoundedCornerShape(10.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(
                        alpha = 0.4f
                    )
                )
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = monthName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun YearGridPicker(
    selectedYear: Int,
    onYearSelected: (Int) -> Unit
) {
    val years = remember { (1370..1430).toList() }
    val initialIndex = remember(selectedYear) {
        years.indexOf(selectedYear).coerceAtLeast(0)
    }
    val gridState =
        rememberLazyGridState(initialFirstVisibleItemIndex = (initialIndex - 3).coerceAtLeast(0))

    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.height(220.dp)
    ) {
        items(years) { y ->
            val isSelected = y == selectedYear
            Surface(
                onClick = { onYearSelected(y) },
                shape = RoundedCornerShape(10.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(
                        alpha = 0.4f
                    )
                )
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = toPersianDigits(y.toString()),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PersianDatePickerPreview() {
    RestoTheme {
        PersianDatePickerDialog(
            initialMillis = System.currentTimeMillis(),
            onDismiss = {},
            onConfirm = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun PersianDatePickerDialogPreview() {
    RestoTheme {
        PersianDatePickerDialog(
            initialMillis = System.currentTimeMillis(),
            onDismiss = {},
            onConfirm = {}
        )
    }
}
