package com.example.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

object FolderIcons {
    val ICONS = listOf(
        Pair("Folder", Icons.Default.Folder),
        Pair("Work", Icons.Default.Work),
        Pair("Home", Icons.Default.Home),
        Pair("Shopping", Icons.Default.ShoppingCart),
        Pair("Friends", Icons.Default.Group),
        Pair("Important", Icons.Default.Star),
        Pair("Travel", Icons.Default.Flight),
        Pair("Wallet", Icons.Default.AccountBalanceWallet)
    )

    val COLORS = listOf(
        Color(0xFF2563EB), // Blue 0
        Color(0xFF0D9488), // Teal 1
        Color(0xFF7C3AED), // Violet 2
        Color(0xFFDB2777), // Pink 3
        Color(0xFFEA580C), // Orange 4
        Color(0xFF059669), // Emerald 5
        Color(0xFFD97706), // Amber 6
        Color(0xFF475569)  // Slate 7
    )

    fun getIcon(index: Int): ImageVector {
        val safeIndex = if (index in ICONS.indices) index else 0
        return ICONS[safeIndex].second
    }

    fun getColor(index: Int): Color {
        val safeIndex = if (index in COLORS.indices) index else 0
        return COLORS[safeIndex]
    }
}
