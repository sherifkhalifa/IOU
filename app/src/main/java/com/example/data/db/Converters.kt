package com.example.data.db

import androidx.room.TypeConverter
import com.example.data.model.DebtType

class Converters {
    @TypeConverter
    fun fromDebtType(value: DebtType?): String? {
        return value?.name
    }

    @TypeConverter
    fun toDebtType(value: String?): DebtType? {
        return value?.let {
            try {
                DebtType.valueOf(it)
            } catch (e: Exception) {
                DebtType.THEY_OWE_ME
            }
        }
    }
}
