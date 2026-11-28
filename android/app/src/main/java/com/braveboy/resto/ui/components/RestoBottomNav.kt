package com.braveboy.resto.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import com.braveboy.resto.ui.MainDestination
import com.braveboy.resto.ui.theme.RestoTheme
import com.braveboy.resto.util.PersianFormatter.toPersianDigits

@Composable
fun RestoBottomNav(
    currentDestination: MainDestination,
    onDestinationSelected: (MainDestination) -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(width = (0.5).dp, color = MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Tab 1: Dashboard / Home
                RestoNavItem(
                    title = stringResource(R.string.nav_dashboard),
                    icon = Icons.Rounded.Home,
                    isSelected = currentDestination == MainDestination.ACCOUNTING,
                    onClick = { onDestinationSelected(MainDestination.ACCOUNTING) }
                )

                // Tab 2: Orders
                RestoNavItem(
                    title = stringResource(R.string.nav_orders),
                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                    isSelected = currentDestination == MainDestination.ORDERS,
                    onClick = { onDestinationSelected(MainDestination.ORDERS) }
                )

                // Tab 4: Inventory
                RestoNavItem(
                    title = stringResource(R.string.nav_inventory),
                    icon = Icons.Rounded.Inventory,
                    isSelected = currentDestination == MainDestination.INVENTORY,
                    onClick = { onDestinationSelected(MainDestination.INVENTORY) }
                )

                // Tab 5: More
                val isMoreSelected = !listOf(
                    MainDestination.ACCOUNTING,
                    MainDestination.ORDERS,
                    MainDestination.INVENTORY
                ).contains(currentDestination)

                RestoNavItem(
                    title = stringResource(R.string.nav_more),
                    icon = Icons.Rounded.MoreHoriz,
                    isSelected = isMoreSelected,
                    onClick = onMoreClick
                )
            }
        }
    }
}

@Composable
private fun RestoNavItem(
    title: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    badgeCount: Int = 0
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            // حداقل ناحیهٔ لمسی ۴۸dp+ (در عمل ۶۴×۵۶dp) برای هر تب
            .widthIn(min = 64.dp)
            .height(56.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (isSelected) activeColor else inactiveColor,
                modifier = Modifier.size(22.dp)
            )

            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.error),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = toPersianDigits(badgeCount),
                        color = MaterialTheme.colorScheme.onError,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Text(
            text = title,
            fontSize = 10.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) activeColor else inactiveColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.basicMarquee()
        )
    }
}

@Preview(name = "Resto Bottom Nav RTL Preview", showBackground = true, widthDp = 360)
@Composable
fun RestoBottomNavPreview() {
    RestoTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            RestoBottomNav(
                currentDestination = MainDestination.ACCOUNTING,
                onDestinationSelected = {},
                onMoreClick = {}
            )
        }
    }
}
