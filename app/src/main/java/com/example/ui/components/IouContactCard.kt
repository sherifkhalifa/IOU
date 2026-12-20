package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoDelete
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerticalAlignBottom
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.example.util.str
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PersonSummary
import com.example.util.AvatarColors
import com.example.util.CurrencyOption
import com.example.util.ThemeHelper
import com.example.util.IouStrings
import com.example.util.str

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun IouContactCard(
    summary: PersonSummary,
    currency: CurrencyOption,
    viewMode: String = ThemeHelper.VIEW_MODE_DIALER,
    isSelected: Boolean = false,
    swipeEnabled: Boolean = false,
    onClick: () -> Unit,
    onAvatarClick: () -> Unit,
    onLongClick: () -> Unit,
    onSwipeEdit: () -> Unit = {},
    onSwipeDelete: () -> Unit = {},
    onAddDebtClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val avatarColor = AvatarColors.getColor(summary.person.profileImgColorIndex)
    val initials = AvatarColors.getInitials(summary.person.name, summary.person.address)

    val net = summary.netBalance
    val isTheyOwe = net > 0
    val isIOwe = net < 0

    val balanceText = summary.formatBalancesSummary(currency)

    val badgeColor = when {
        isTheyOwe -> Color(0xFF16A34A)
        isIOwe -> Color(0xFFDC2626)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val badgeBg = when {
        isTheyOwe -> Color(0xFFDCFCE7)
        isIOwe -> Color(0xFFFFE4E6)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val focusManager = LocalFocusManager.current

    // 1. Square Mode (2-column grid layout)
    if (viewMode == ThemeHelper.VIEW_MODE_SQUARE) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .focusProperties { canFocus = false }
                .combinedClickable(
                    onClick = {
                        focusManager.clearFocus()
                        onClick()
                    },
                    onLongClick = {
                        focusManager.clearFocus()
                        onLongClick()
                    }
                ),
            shape = RoundedCornerShape(18.dp),
            color = when {
                isSelected -> primaryColor.copy(alpha = 0.13f)
                summary.person.isPinnedBottom -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.06f)
                else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)
            },
            border = null,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                // Top-left: Quick Add Debt Button (Square mode)
                if (onAddDebtClick != null && !isSelected) {
                    Box(
                        modifier = Modifier
                            .padding(8.dp)
                            .align(Alignment.TopStart)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(primaryColor.copy(alpha = 0.12f))
                            .clickable {
                                focusManager.clearFocus()
                                onAddDebtClick()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add Debt",
                            tint = primaryColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Top-right icons: Circular Checkmark Badge (if selected) or Pin/Star
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(primaryColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    } else {
                        if (summary.person.isPinned) {
                            Icon(
                                imageVector = Icons.Default.PushPin,
                                contentDescription = "Pinned to Top",
                                tint = primaryColor,
                                modifier = Modifier.size(15.dp)
                            )
                        } else if (summary.person.isPinnedBottom) {
                            Icon(
                                imageVector = Icons.Default.VerticalAlignBottom,
                                contentDescription = "Pinned to Bottom",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        if (summary.person.isFavorite) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Favorite",
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // Larger, richer avatar icon for Grid mode as requested
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(avatarColor)
                            .focusProperties { canFocus = false }
                            .then(
                                if (!isSelected) Modifier.clickable(onClick = onAvatarClick) else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials.ifBlank { "•" },
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = summary.person.name,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = Int.MAX_VALUE,
                        lineHeight = 19.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    val txLabel = str("transaction(s)", "معاملة", "transaction(s)", "transacción(es)", "Transaktion(en)")
                    Text(
                        text = if (!summary.person.phone.isNullOrBlank()) summary.person.phone else "${summary.logicalDebtCount} $txLabel",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = badgeBg
                    ) {
                        Text(
                            text = balanceText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            color = badgeColor,
                            fontSize = if (balanceText.length > 15) 11.sp else 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            lineHeight = 14.sp,
                            textAlign = TextAlign.Center
                        )
                    }

                    val activeRec = summary.activeRecurringCount
                    val pausedRec = summary.pausedRecurringCount
                    if (activeRec > 0 || pausedRec > 0) {
                        Spacer(modifier = Modifier.height(4.dp))
                        val isPausedOnly = activeRec == 0 && pausedRec > 0
                        val badgeColor = if (isPausedOnly) Color(0xFFD97706) else Color(0xFF2563EB)
                        val badgeIcon = if (isPausedOnly) Icons.Default.EventBusy else Icons.Default.Repeat
                        val recurringText = when {
                            activeRec > 0 && pausedRec > 0 ->
                                str("$activeRec active, $pausedRec paused", "$activeRec نشطة، $pausedRec متوقفة", "$activeRec active(s), $pausedRec en pause", "$activeRec activa(s), $pausedRec pausada(s)", "$activeRec aktiv, $pausedRec pausiert")
                            activeRec > 0 ->
                                if (activeRec == 1) str("1 recurring debt", "1 معاملة متكررة", "1 dette récurrente", "1 deuda periódica", "1 wiederkehrende Schuld")
                                else str("$activeRec recurring debts", "$activeRec معاملات متكررة", "$activeRec dettes récurrentes", "$activeRec deudas periódicas", "$activeRec wiederkehrende Schulden")
                            else ->
                                if (pausedRec == 1) str("1 paused recurring debt", "1 معاملة متكررة متوقفة", "1 dette en pause", "1 deuda pausada", "1 pausierte Schuld")
                                else str("$pausedRec paused recurring debts", "$pausedRec معاملات متكررة متوقفة", "$pausedRec dettes en pause", "$pausedRec deudas pausadas", "$pausedRec pausierte Schulden")
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = badgeIcon,
                                contentDescription = null,
                                tint = badgeColor,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = recurringText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = badgeColor,
                                maxLines = 1,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    if (summary.person.autoDeleteDays > 0) {
                        Spacer(modifier = Modifier.height(3.dp))
                        val autoDeleteColor = Color(0xFFB45309)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoDelete,
                                contentDescription = str("Auto-delete enabled", "الحذف التلقائي مفعل", "Suppression auto", "Eliminación automática", "Auto-Löschen aktiv"),
                                tint = autoDeleteColor,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = str(
                                    "Auto-del ${summary.person.autoDeleteDays}d",
                                    "حذف تلقائي ${summary.person.autoDeleteDays}ي",
                                    "Auto-suppr ${summary.person.autoDeleteDays}j",
                                    "Auto-elim ${summary.person.autoDeleteDays}d",
                                    "Auto-Lösch ${summary.person.autoDeleteDays}T"
                                ),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = autoDeleteColor,
                                maxLines = 1,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
        return
    }

    // 2. List or Dialer Mode (Clean surface without swipe-to-dismiss)
    val isListMode = viewMode == ThemeHelper.VIEW_MODE_LIST

    Column(modifier = modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .focusProperties { canFocus = false }
                .combinedClickable(
                    onClick = {
                        focusManager.clearFocus()
                        onClick()
                    },
                    onLongClick = {
                        focusManager.clearFocus()
                        onLongClick()
                    }
                ),
            shape = RoundedCornerShape(14.dp),
            color = when {
                isSelected -> primaryColor.copy(alpha = 0.13f)
                summary.person.isPinnedBottom -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.06f)
                else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.038f)
            },
            border = null,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = if (isListMode) 8.dp else 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Avatar (transforms into checkmark when selected)
            val avatarSize = if (isListMode) 38.dp else 46.dp
            Box(
                modifier = Modifier
                    .size(avatarSize)
                    .clip(CircleShape)
                    .background(if (isSelected) primaryColor else avatarColor)
                    .focusProperties { canFocus = false }
                    .then(
                        if (!isSelected) Modifier.clickable(onClick = onAvatarClick) else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = Color.White,
                        modifier = Modifier.size(if (isListMode) 20.dp else 24.dp)
                    )
                } else {
                    Text(
                        text = initials.ifBlank { "•" },
                        color = Color.White,
                        fontSize = if (isListMode) 14.sp else 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Right of Avatar: 2-row layout so contact name always gets full horizontal room
            Column(modifier = Modifier.weight(1f)) {
                // Row 1: Full-width Name + Pin/Star + Quick Add Debt button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = summary.person.name,
                            fontSize = if (isListMode) 15.sp else 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = if (isListMode) 19.sp else 20.sp,
                            maxLines = Int.MAX_VALUE,
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        if (summary.person.isPinned) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.PushPin,
                                contentDescription = "Pinned to Top",
                                tint = primaryColor,
                                modifier = Modifier.size(13.dp)
                            )
                        } else if (summary.person.isPinnedBottom) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.VerticalAlignBottom,
                                contentDescription = "Pinned to Bottom",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                        }

                        if (summary.person.isFavorite) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Favorite",
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    if (onAddDebtClick != null && !isSelected) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(if (isListMode) 30.dp else 34.dp)
                                .clip(CircleShape)
                                .background(primaryColor.copy(alpha = 0.12f))
                                .clickable {
                                    focusManager.clearFocus()
                                    onAddDebtClick()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add Debt",
                                tint = primaryColor,
                                modifier = Modifier.size(if (isListMode) 16.dp else 18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(if (isListMode) 3.dp else 4.dp))

                // Row 2: Subtitle & Recurring on Left, Balance Badge & Status on Right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        val txLabel = str("transaction(s)", "معاملة", "transaction(s)", "transacción(es)", "Transaktion(en)")
                        if (!isListMode) {
                            if (!summary.person.phone.isNullOrBlank()) {
                                Text(
                                    text = summary.person.phone,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Text(
                                    text = "${summary.logicalDebtCount} $txLabel",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Text(
                                text = when {
                                    isTheyOwe -> "they owe you"
                                    isIOwe -> "you owe them"
                                    else -> "settled"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        val activeRec = summary.activeRecurringCount
                        val pausedRec = summary.pausedRecurringCount
                        if (activeRec > 0 || pausedRec > 0) {
                            Spacer(modifier = Modifier.height(3.dp))
                            val isPausedOnly = activeRec == 0 && pausedRec > 0
                            val recColor = if (isPausedOnly) Color(0xFFD97706) else Color(0xFF2563EB)
                            val recIcon = if (isPausedOnly) Icons.Default.EventBusy else Icons.Default.Repeat
                            val recurringText = when {
                                activeRec > 0 && pausedRec > 0 ->
                                    str("$activeRec active, $pausedRec paused", "$activeRec نشطة، $pausedRec متوقفة", "$activeRec active(s), $pausedRec en pause", "$activeRec activa(s), $pausedRec pausada(s)", "$activeRec aktiv, $pausedRec pausiert")
                                activeRec > 0 ->
                                    if (activeRec == 1) str("1 recurring debt", "1 معاملة متكررة", "1 dette récurrente", "1 deuda periódica", "1 wiederkehrende Schuld")
                                    else str("$activeRec recurring debts", "$activeRec معاملات متكررة", "$activeRec dettes récurrentes", "$activeRec deudas periódicas", "$activeRec wiederkehrende Schulden")
                                else ->
                                    if (pausedRec == 1) str("1 paused recurring debt", "1 معاملة متكررة متوقفة", "1 dette en pause", "1 deuda pausada", "1 pausierte Schuld")
                                    else str("$pausedRec paused recurring debts", "$pausedRec معاملات متكررة متوقفة", "$pausedRec dettes en pause", "$pausedRec deudas pausadas", "$pausedRec pausierte Schulden")
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = recIcon,
                                    contentDescription = null,
                                    tint = recColor,
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = recurringText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = recColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (summary.person.autoDeleteDays > 0) {
                            Spacer(modifier = Modifier.height(2.dp))
                            val autoDeleteColor = Color(0xFFB45309)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.AutoDelete,
                                    contentDescription = str("Auto-delete enabled", "الحذف التلقائي مفعل", "Suppression auto", "Eliminación automática", "Auto-Löschen aktiv"),
                                    tint = autoDeleteColor,
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = str(
                                        "Auto-del ${summary.person.autoDeleteDays}d",
                                        "حذف تلقائي ${summary.person.autoDeleteDays}ي",
                                        "Auto-suppr ${summary.person.autoDeleteDays}j",
                                        "Auto-elim ${summary.person.autoDeleteDays}d",
                                        "Auto-Lösch ${summary.person.autoDeleteDays}T"
                                    ),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = autoDeleteColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Column(horizontalAlignment = Alignment.End) {
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = badgeBg
                        ) {
                            Text(
                                text = balanceText,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                color = badgeColor,
                                fontSize = if (balanceText.length > 16) 11.5.sp else if (isListMode) 12.5.sp else 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 2,
                                lineHeight = 16.sp,
                                textAlign = TextAlign.End
                            )
                        }

                        if (!isListMode) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = when {
                                    isTheyOwe -> "they owe you"
                                    isIOwe -> "you owe them"
                                    else -> "settled"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

