package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.LedgerNotification
import com.example.model.NotificationType
import com.example.model.StaffAccount
import com.example.model.UiState
import com.example.ui.theme.DebtRed
import com.example.ui.theme.DebtRedSoft
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldMintBg
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.InfoBlueSoft
import com.example.ui.theme.NeutralGray
import com.example.ui.theme.NeutralGraySoft
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PaidGreenSoft
import com.example.ui.theme.ReversalAmber
import com.example.ui.theme.ReversalAmberSoft
import com.example.ui.theme.SurfaceDivider
import com.example.ui.theme.SurfacePure
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.ArabicFormatters

data class NotificationVisualStyle(
    val icon: ImageVector,
    val tint: Color,
    val container: Color,
    val typeLabel: String,
)

fun notificationStyleFor(type: NotificationType): NotificationVisualStyle = when (type) {
    NotificationType.DEBT -> NotificationVisualStyle(
        icon = Icons.AutoMirrored.Filled.TrendingUp,
        tint = DebtRed,
        container = DebtRedSoft,
        typeLabel = "إضافة دين",
    )
    NotificationType.PAYMENT -> NotificationVisualStyle(
        icon = Icons.Default.CheckCircle,
        tint = PaidGreen,
        container = PaidGreenSoft,
        typeLabel = "تسديد",
    )
    NotificationType.NEW_PERSON -> NotificationVisualStyle(
        icon = Icons.Default.PersonAdd,
        tint = InfoBlue,
        container = InfoBlueSoft,
        typeLabel = "شخص جديد",
    )
    NotificationType.DELETE -> NotificationVisualStyle(
        icon = Icons.Default.DeleteOutline,
        tint = NeutralGray,
        container = NeutralGraySoft,
        typeLabel = "حذف عملية",
    )
    NotificationType.EDIT -> NotificationVisualStyle(
        icon = Icons.Default.Edit,
        tint = ReversalAmber,
        container = ReversalAmberSoft,
        typeLabel = "تعديل عملية",
    )
}

@Composable
fun NotificationsScreen(
    currentUser: StaffAccount,
    notificationsState: UiState<List<LedgerNotification>>,
    onBack: () -> Unit,
    onNotificationClick: (LedgerNotification) -> Unit,
    onMarkAllRead: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val items = (notificationsState as? UiState.Success)?.data ?: emptyList()
    val unreadCount = remember(items, currentUser.id) {
        items.count { !it.isReadBy(currentUser.id) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header bar with Back button + Title + Mark All Read
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = SurfacePure,
                shadowElevation = 2.dp,
                modifier = Modifier.border(1.dp, SurfaceDivider, CircleShape),
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("notifications_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "رجوع",
                        tint = EmeraldDeep,
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "الإشعارات",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = EmeraldDeep,
                )
                Text(
                    text = if (unreadCount > 0) "$unreadCount إشعار غير مقروء" else "جميع الإشعارات مقروءة",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (unreadCount > 0) DebtRed else TextSecondary,
                )
            }

            OutlinedButton(
                onClick = onMarkAllRead,
                enabled = unreadCount > 0,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    1.dp,
                    if (unreadCount > 0) EmeraldPrimary else SurfaceDivider,
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (unreadCount > 0) EmeraldSoft else SurfacePure,
                    contentColor = EmeraldDeep,
                    disabledContentColor = TextMuted,
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("mark_all_read_button"),
            ) {
                Icon(
                    imageVector = Icons.Default.DoneAll,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "تحديد الكل كمقروء",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
            }
        }

        when (notificationsState) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = EmeraldPrimary)
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = DebtRedSoft,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = notificationsState.message,
                            color = DebtRed,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }

            is UiState.Success -> {
                if (items.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = SurfacePure),
                            border = BorderStroke(1.dp, SurfaceDivider),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldSoft),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.NotificationsNone,
                                        contentDescription = null,
                                        tint = EmeraldDeep,
                                        modifier = Modifier.size(34.dp),
                                    )
                                }
                                Text(
                                    text = "لا توجد إشعارات بعد",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = EmeraldDeep,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = "عند تسجيل أي دين أو تسديد أو إضافة شخص جديد سيظهر الإشعار هنا فوراً للجميع.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(items, key = { it.id }) { notif ->
                            NotificationItemCard(
                                notification = notif,
                                isRead = notif.isReadBy(currentUser.id),
                                onClick = { onNotificationClick(notif) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationItemCard(
    notification: LedgerNotification,
    isRead: Boolean,
    onClick: () -> Unit,
) {
    val style = notificationStyleFor(notification.resolvedType())

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isRead) SurfacePure else EmeraldMintBg,
        ),
        border = BorderStroke(
            width = if (isRead) 1.dp else 1.4.dp,
            color = if (isRead) SurfaceDivider else EmeraldPrimary.copy(alpha = 0.45f),
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isRead) 1.dp else 2.5.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("notification_card_${notification.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(style.container),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = style.icon,
                    contentDescription = style.typeLabel,
                    tint = style.tint,
                    modifier = Modifier.size(23.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = style.container,
                    ) {
                        Text(
                            text = style.typeLabel,
                            color = style.tint,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (!isRead) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(DebtRed)
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "فتح صفحة الشخص",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Text(
                    text = notification.message,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (isRead) FontWeight.Normal else FontWeight.SemiBold,
                        lineHeight = 22.sp,
                    ),
                    color = TextPrimary,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.AccessTime,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = ArabicFormatters.formatDateTime(notification.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }
        }
    }
}
