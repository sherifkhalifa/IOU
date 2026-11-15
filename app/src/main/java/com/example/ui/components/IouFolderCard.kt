package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.VerticalAlignBottom
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.model.FolderEntity
import com.example.util.CurrencyHelper
import com.example.util.CurrencyOption
import com.example.util.FolderIcons
import com.example.util.ThemeHelper
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun IouFolderCard(
    folder: FolderEntity,
    contactsCount: Int,
    netBalance: Double,
    currency: CurrencyOption,
    showBalance: Boolean = false,
    isSelected: Boolean = false,
    viewMode: String = ThemeHelper.VIEW_MODE_DIALER,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onOptionsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val folderColor = FolderIcons.getColor(folder.colorIndex)
    val folderIcon = FolderIcons.getIcon(folder.iconIndex)
    val isListMode = viewMode == ThemeHelper.VIEW_MODE_LIST
    val isSquareMode = viewMode == ThemeHelper.VIEW_MODE_SQUARE
    val primaryColor = MaterialTheme.colorScheme.primary
    val focusManager = LocalFocusManager.current

    // 1. Square Mode (2-column grid layout)
    if (isSquareMode) {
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
                folder.isPinnedBottom -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.06f)
                else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.045f)
            },
            border = null,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                // Top-right icons: Checkmark (if selected) or Pin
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
                    } else if (folder.isPinned) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = "Pinned to Top",
                            tint = folderColor,
                            modifier = Modifier.size(15.dp)
                        )
                    } else if (folder.isPinnedBottom) {
                        Icon(
                            imageVector = Icons.Default.VerticalAlignBottom,
                            contentDescription = "Pinned to Bottom",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Larger, richer folder icon for Grid mode as requested
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = folderColor.copy(alpha = 0.15f),
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = folderIcon,
                                contentDescription = null,
                                tint = folderColor,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = folder.name,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = Int.MAX_VALUE,
                        lineHeight = 19.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "$contactsCount contact(s)",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (showBalance && netBalance != 0.0) {
                        Spacer(modifier = Modifier.height(10.dp))
                        val isTheyOwe = netBalance > 0
                        val netSign = if (isTheyOwe) "+" else "-"
                        val badgeColor = if (isTheyOwe) Color(0xFF16A34A) else Color(0xFFDC2626)
                        val badgeBg = if (isTheyOwe) Color(0xFFDCFCE7) else Color(0xFFFFE4E6)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = badgeBg
                        ) {
                            Text(
                                text = "$netSign${CurrencyHelper.formatAmount(abs(netBalance), currency)}",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                color = badgeColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
        return
    }

    // List and Dialer layout
    Surface(
        modifier = modifier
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
            folder.isPinnedBottom -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.06f)
            else -> folderColor.copy(alpha = 0.055f)
        },
        border = null,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = if (isListMode) 8.dp else 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Folder Icon Badge (turns into checkmark on selection)
                val iconBoxSize = if (isListMode) 38.dp else 46.dp
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) primaryColor else folderColor.copy(alpha = 0.15f),
                    modifier = Modifier.size(iconBoxSize)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = Color.White,
                                modifier = Modifier.size(if (isListMode) 20.dp else 24.dp)
                            )
                        } else {
                            Icon(
                                imageVector = folderIcon,
                                contentDescription = null,
                                tint = folderColor,
                                modifier = Modifier.size(if (isListMode) 20.dp else 24.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = folder.name,
                            fontSize = if (isListMode) 15.sp else 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = if (isListMode) 19.sp else 20.sp,
                            maxLines = Int.MAX_VALUE,
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        if (folder.isPinned) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.PushPin,
                                contentDescription = "Pinned to Top",
                                tint = folderColor,
                                modifier = Modifier.size(13.dp)
                            )
                        } else if (folder.isPinnedBottom) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.VerticalAlignBottom,
                                contentDescription = "Pinned to Bottom",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "📁 $contactsCount contact(s)",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Right side: Balance badge and options button / navigation arrow
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (showBalance && netBalance != 0.0) {
                    val isTheyOwe = netBalance > 0
                    val netSign = if (isTheyOwe) "+" else "-"
                    val badgeColor = if (isTheyOwe) Color(0xFF16A34A) else Color(0xFFDC2626)
                    val badgeBg = if (isTheyOwe) Color(0xFFDCFCE7) else Color(0xFFFFE4E6)

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = badgeBg
                    ) {
                        Text(
                            text = "$netSign${CurrencyHelper.formatAmount(abs(netBalance), currency)}",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            color = badgeColor,
                            fontSize = if (isListMode) 11.sp else 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }

                IconButton(
                    onClick = onOptionsClick,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Folder options",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                    contentDescription = "Open folder",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
