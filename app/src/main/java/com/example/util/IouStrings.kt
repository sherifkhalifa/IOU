package com.example.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

val LocalAppLanguage = staticCompositionLocalOf { "en" }

@Composable
fun str(en: String, ar: String): String {
    return if (LocalAppLanguage.current == "ar") ar else en
}

object IouStrings {
    fun get(isArabic: Boolean, en: String, ar: String): String {
        return if (isArabic) ar else en
    }

    // Common labels
    fun people(isArabic: Boolean) = if (isArabic) "الناس" else "People"
    fun favorites(isArabic: Boolean) = if (isArabic) "المفضلة" else "Favorites"
    fun debts(isArabic: Boolean) = if (isArabic) "كل المعاملات" else "Debts"
    fun addPerson(isArabic: Boolean) = if (isArabic) "إضافة شخص" else "Add Person"
    fun addDebt(isArabic: Boolean) = if (isArabic) "إضافة معاملة" else "Add Debt"
    fun settings(isArabic: Boolean) = if (isArabic) "الإعدادات والتفضيلات" else "Settings & Preferences"
    fun search(isArabic: Boolean) = if (isArabic) "بحث بالاسم أو المبلغ أو البيان..." else "Search by name, note, or amount..."
    fun cancel(isArabic: Boolean) = if (isArabic) "إلغاء" else "Cancel"
    fun save(isArabic: Boolean) = if (isArabic) "حفظ" else "Save"
    fun delete(isArabic: Boolean) = if (isArabic) "حذف" else "Delete"
    fun edit(isArabic: Boolean) = if (isArabic) "تعديل" else "Edit"
    fun done(isArabic: Boolean) = if (isArabic) "تم" else "Done"

    // Debt ledger terms
    fun theyOwe(isArabic: Boolean) = if (isArabic) "ليا (+)" else "They Owe (+)"
    fun iOwe(isArabic: Boolean) = if (isArabic) "عليا (-)" else "I Owe (-)"
    fun amount(isArabic: Boolean) = if (isArabic) "المبلغ" else "Amount"
    fun date(isArabic: Boolean) = if (isArabic) "التاريخ" else "Date"
    fun change(isArabic: Boolean) = if (isArabic) "تغيير" else "Change"
    fun description(isArabic: Boolean) = if (isArabic) "البيان / السبب (اختياري)" else "Description / Reason (Optional)"
    fun recurringPayment(isArabic: Boolean) = if (isArabic) "معاملة دورية متكررة" else "Recurring Payment"
    fun repeatEvery(isArabic: Boolean) = if (isArabic) "تكرار كل:" else "Repeat Every:"
    fun stopCondition(isArabic: Boolean) = if (isArabic) "شرط الإيقاف" else "Stop Condition"
    fun indefinitely(isArabic: Boolean) = if (isArabic) "مستمر بدون توقف" else "Indefinitely"
    fun untilDate(isArabic: Boolean) = if (isArabic) "حتى تاريخ معين" else "Until Date"
    fun occurrences(isArabic: Boolean) = if (isArabic) "عدد مرات محدد" else "Number of Times"
    fun stopRecurring(isArabic: Boolean) = if (isArabic) "إيقاف التكرار" else "Stop Recurrence"
    fun resumeRecurring(isArabic: Boolean) = if (isArabic) "استئناف التكرار" else "Resume Recurrence"
    fun payment(isArabic: Boolean) = if (isArabic) "سداد / دفعة" else "Payment"

    // Balance summary
    fun totalTheyOwe(isArabic: Boolean) = if (isArabic) "إجمالي اللي ليا" else "Total You Receive"
    fun totalIOwe(isArabic: Boolean) = if (isArabic) "إجمالي اللي عليا" else "Total You Pay"
    fun netBalance(isArabic: Boolean) = if (isArabic) "صافي الحساب" else "Net Balance"
    fun settled(isArabic: Boolean) = if (isArabic) "الحساب خالص ومسدد (0.00)" else "Settled (0.00)"

    // Backup & Storage
    fun backupNow(isArabic: Boolean) = if (isArabic) "نسخ احتياطي الآن" else "Backup Now"
    fun restoreFile(isArabic: Boolean) = if (isArabic) "استرجاع ملف" else "Restore File"
    fun changeFolder(isArabic: Boolean) = if (isArabic) "تغيير المجلد" else "Change Folder"
    fun openFolder(isArabic: Boolean) = if (isArabic) "فتح المجلد" else "Open Folder"
    fun syncWebDav(isArabic: Boolean) = if (isArabic) "مزامنة WebDAV" else "Sync to WebDAV"
    fun testConnection(isArabic: Boolean) = if (isArabic) "اختبار الاتصال" else "Test Connection"
}
