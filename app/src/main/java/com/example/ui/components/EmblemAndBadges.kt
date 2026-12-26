package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Person
import com.example.model.StaffAccount
import com.example.ui.theme.AvatarPalette
import com.example.ui.theme.DebtRed
import com.example.ui.theme.DebtRedSoft
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldRoyal
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PaidGreenSoft
import com.example.ui.theme.SurfaceDivider
import com.example.ui.theme.SurfacePure
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.ArabicFormatters
import kotlin.math.abs

@Composable
fun LedgerBookEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 76.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Subtle emerald leaves at top
        val leafPath1 = Path().apply {
            moveTo(w * 0.50f, h * 0.24f)
            quadraticTo(w * 0.34f, h * 0.08f, w * 0.42f, h * 0.04f)
            quadraticTo(w * 0.52f, h * 0.08f, w * 0.50f, h * 0.24f)
        }
        val leafPath2 = Path().apply {
            moveTo(w * 0.50f, h * 0.24f)
            quadraticTo(w * 0.66f, h * 0.08f, w * 0.58f, h * 0.04f)
            quadraticTo(w * 0.48f, h * 0.08f, w * 0.50f, h * 0.24f)
        }
        drawPath(leafPath1, color = EmeraldBright)
        drawPath(leafPath2, color = EmeraldPrimary)

        // Outer green book cover
        drawRoundRect(
            brush = Brush.linearGradient(listOf(EmeraldDeep, EmeraldBright)),
            topLeft = Offset(w * 0.14f, h * 0.24f),
            size = Size(w * 0.72f, h * 0.62f),
            cornerRadius = CornerRadius(w * 0.09f, w * 0.09f),
        )

        // Left cream page
        drawRoundRect(
            color = Color(0xFFFAF8F0),
            topLeft = Offset(w * 0.19f, h * 0.29f),
            size = Size(w * 0.29f, h * 0.52f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
        )
        // Right mint-white page
        drawRoundRect(
            color = Color(0xFFEAF7F0),
            topLeft = Offset(w * 0.52f, h * 0.29f),
            size = Size(w * 0.29f, h * 0.52f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
        )

        // Ledger lines on left page
        for (i in 0..3) {
            val y = h * (0.37f + i * 0.09f)
            drawLine(
                color = EmeraldPrimary.copy(alpha = 0.35f),
                start = Offset(w * 0.23f, y),
                end = Offset(w * 0.44f, y),
                strokeWidth = w * 0.022f,
                cap = StrokeCap.Round,
            )
        }

        // Gold fountain pen diagonal across book
        drawLine(
            brush = Brush.linearGradient(listOf(GoldRoyal, GoldBright, GoldRoyal)),
            start = Offset(w * 0.79f, h * 0.25f),
            end = Offset(w * 0.43f, h * 0.72f),
            strokeWidth = w * 0.075f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = EmeraldDeep,
            start = Offset(w * 0.66f, h * 0.42f),
            end = Offset(w * 0.60f, h * 0.50f),
            strokeWidth = w * 0.025f,
        )

        // Gold coin badge on corner
        drawCircle(
            color = GoldRoyal,
            radius = w * 0.13f,
            center = Offset(w * 0.78f, h * 0.74f),
        )
        drawCircle(
            color = SurfacePure,
            radius = w * 0.105f,
            center = Offset(w * 0.78f, h * 0.74f),
            style = Stroke(width = w * 0.018f),
        )
    }
}

@Composable
fun PersonInitialsAvatar(
    name: String,
    seed: String,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
) {
    val bgColor = AvatarPalette[abs(seed.hashCode()) % AvatarPalette.size]
    val initials = ArabicFormatters.extractInitials(name)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials,
            color = SurfacePure,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = if (size >= 48.dp) 15.sp else 13.sp,
            ),
            maxLines = 1,
        )
    }
}

@Composable
fun UserTopHeaderBar(
    operator: StaffAccount,
    onLogoutClick: () -> Unit,
    onAccountManagementClick: (() -> Unit)? = null,
    unreadNotificationsCount: Int = 0,
    onNotificationsClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(EmeraldDeep, EmeraldBright))
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = operator.displayName,
                    tint = SurfacePure,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column {
                Text(
                    text = "${operator.roleLabel}:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = operator.displayName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = EmeraldDeep,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (onNotificationsClick != null) {
                Box(contentAlignment = Alignment.TopEnd) {
                    Surface(
                        shape = CircleShape,
                        color = SurfacePure,
                        shadowElevation = 2.dp,
                        modifier = Modifier.border(1.dp, SurfaceDivider, CircleShape),
                    ) {
                        IconButton(
                            onClick = onNotificationsClick,
                            modifier = Modifier.testTag("notifications_bell_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "الإشعارات",
                                tint = EmeraldDeep,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    if (unreadNotificationsCount > 0) {
                        val badgeText = if (unreadNotificationsCount > 99) "99+" else unreadNotificationsCount.toString()
                        Box(
                            modifier = Modifier
                                .offset(x = (-2).dp, y = 2.dp)
                                .defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
                                .clip(CircleShape)
                                .background(DebtRed)
                                .border(1.5.dp, SurfacePure, CircleShape)
                                .padding(horizontal = 4.dp)
                                .testTag("notifications_unread_badge"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = badgeText,
                                color = SurfacePure,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    lineHeight = 12.sp,
                                ),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            if (operator.canManageAccounts() && onAccountManagementClick != null) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = EmeraldSoft,
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .border(1.dp, GoldRoyal.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(onClick = onAccountManagementClick)
                        .testTag("top_account_management_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = "إدارة الحسابات",
                            tint = EmeraldDeep,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "إدارة الحسابات",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = EmeraldDeep,
                            maxLines = 1,
                        )
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = SurfacePure,
                shadowElevation = 2.dp,
                modifier = Modifier.border(1.dp, SurfaceDivider, CircleShape),
            ) {
                IconButton(
                    onClick = onLogoutClick,
                    modifier = Modifier.testTag("logout_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "تسجيل الخروج",
                        tint = EmeraldDeep,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun PersonListItemCard(
    person: Person,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isSettled = person.remaining <= 0L
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("person_card_${person.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfacePure),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, SurfaceDivider, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PersonInitialsAvatar(name = person.name, seed = person.id.ifBlank { person.name })

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = person.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = "آخر تحديث: ${ArabicFormatters.formatDate(person.lastActivityAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isSettled) PaidGreenSoft else DebtRedSoft,
            ) {
                if (isSettled) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "سدد بالكامل",
                            style = MaterialTheme.typography.labelMedium,
                            color = PaidGreen,
                        )
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "سدد بالكامل",
                            tint = PaidGreen,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "الباقي",
                            style = MaterialTheme.typography.labelSmall,
                            color = DebtRed,
                        )
                        Text(
                            text = ArabicFormatters.formatIqd(person.remaining),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = DebtRed,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "فتح صفحة الشخص",
                tint = TextSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
