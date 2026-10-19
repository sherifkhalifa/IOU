package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PersonSummary
import com.example.util.AvatarColors
import com.example.util.CurrencyHelper
import com.example.util.CurrencyOption

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun IouContactCard(
    summary: PersonSummary,
    currency: CurrencyOption,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val net = summary.netBalance
    val isTheyOwe = net > 0
    val isIOwe = net < 0
    val isSettled = net == 0.0

    val avatarColor = AvatarColors.getColor(summary.person.profileImgColorIndex)
    val initials = AvatarColors.getInitials(summary.person.name, summary.person.address)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top Half: Soft colored background with Circular avatar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(95.dp)
                    .background(avatarColor.copy(alpha = 0.28f)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(avatarColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Bottom Half: Charcoal/Slate banner matching classic IOU screenshot
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF3E4653))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = summary.person.name,
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        if (!summary.person.phone.isNullOrBlank()) {
                            Text(
                                text = summary.person.phone,
                                color = Color(0xFFBAC2CD),
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        }
                    }

                    // Balance Display
                    val amountColor = when {
                        isTheyOwe -> Color(0xFF4ADE80) // Light green
                        isIOwe -> Color(0xFFF87171)   // Light red
                        else -> Color(0xFFE2E8F0)     // Slate white
                    }

                    val sign = if (isTheyOwe) "+" else if (isIOwe) "-" else ""
                    val absNet = if (net < 0) -net else net
                    val textVal = if (isSettled) "0.00 ${currency.symbol}" else "$sign${CurrencyHelper.formatAmount(absNet, currency)}"

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = textVal,
                            color = amountColor,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when {
                                isTheyOwe -> "they owe"
                                isIOwe -> "i owe"
                                else -> "all paid"
                            },
                            color = Color(0xFFBAC2CD),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
