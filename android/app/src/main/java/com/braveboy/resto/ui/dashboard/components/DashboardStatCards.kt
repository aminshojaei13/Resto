package com.braveboy.resto.ui.dashboard.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.braveboy.resto.R
import com.braveboy.resto.ui.theme.RestoTheme

@Composable
fun DashboardStatCard(
    title: String,
    value: String,
    trendText: String,
    isPositiveTrend: Boolean,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val trendColor = if (isPositiveTrend) RestoTheme.colors.success else MaterialTheme.colorScheme.error
    val trendBg = if (isPositiveTrend) RestoTheme.colors.successContainer else MaterialTheme.colorScheme.errorContainer
    val trendArrow = if (isPositiveTrend) "↑" else "↓"

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Top Row: Icon + Title + Trend Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    Text(
                        text = title,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Inline Trend Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(trendBg)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "$trendArrow $trendText",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = trendColor
                    )
                }
            }

            // Value Text
            Text(
                text = value,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DashboardStatCardsRow(
    modifier: Modifier = Modifier,
    netProfitValue: String = "۰ تومان",
    netProfitTrend: String = "۰٪",
    isNetProfitPositive: Boolean = true,
    totalOrdersValue: String = "۰",
    totalOrdersTrend: String = "۰٪",
    isTotalOrdersPositive: Boolean = true
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        DashboardStatCard(
            title = stringResource(R.string.net_profit_title),
            value = netProfitValue,
            trendText = netProfitTrend,
            isPositiveTrend = isNetProfitPositive,
            icon = Icons.Rounded.Payments,
            modifier = Modifier.weight(1f)
        )

        DashboardStatCard(
            title = stringResource(R.string.total_orders_title),
            value = totalOrdersValue,
            trendText = totalOrdersTrend,
            isPositiveTrend = isTotalOrdersPositive,
            icon = Icons.AutoMirrored.Rounded.ReceiptLong,
            modifier = Modifier.weight(1f)
        )
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
fun DashboardStatCardsRowPreview() {
    RestoTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(modifier = Modifier.padding(12.dp)) {
                DashboardStatCardsRow(
                    netProfitValue = "۴٬۵۰۰٬۰۰۰ تومان",
                    netProfitTrend = "۱۲٪+",
                    isNetProfitPositive = true,
                    totalOrdersValue = "۱۴۲",
                    totalOrdersTrend = "۸٪+",
                    isTotalOrdersPositive = true
                )
            }
        }
    }
}
