package com.example.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

val LocalAppLanguage = staticCompositionLocalOf { "en" }

/**
 * Convenience composable to return translated string based on current composition language.
 * Default supports: English (en), Arabic (ar), French (fr), Spanish (es), German (de).
 */
@Composable
fun str(
    en: String,
    ar: String,
    fr: String = en,
    es: String = en,
    de: String = en
): String {
    return when (LocalAppLanguage.current) {
        "ar" -> ar
        "fr" -> fr
        "es" -> es
        "de" -> de
        else -> en
    }
}

data class SupportedLanguage(
    val code: String,
    val displayName: String,
    val nativeName: String,
    val isRtl: Boolean = false
)

object IouStrings {
    val SUPPORTED_LANGUAGES = listOf(
        SupportedLanguage("en", "English", "English", isRtl = false),
        SupportedLanguage("ar", "Arabic (Egyptian)", "العربية (مصر)", isRtl = true),
        SupportedLanguage("fr", "French", "Français", isRtl = false),
        SupportedLanguage("es", "Spanish", "Español", isRtl = false),
        SupportedLanguage("de", "German", "Deutsch", isRtl = false)
    )

    fun get(
        lang: String,
        en: String,
        ar: String,
        fr: String = en,
        es: String = en,
        de: String = en
    ): String {
        return when (lang) {
            "ar" -> ar
            "fr" -> fr
            "es" -> es
            "de" -> de
            else -> en
        }
    }

    fun isRtl(lang: String): Boolean = lang == "ar"

    // --- Header & App Bar ---
    @Composable fun appTitle() = str("IOU Ledger", "دفتر الحسابات IOU", "Grand livre IOU", "Libro de deudas IOU", "IOU Schuldenbuch")
    @Composable fun peopleTab() = str("People", "الناس", "Personnes", "Personas", "Personen")
    @Composable fun favoritesTab() = str("Favorites", "المفضلة", "Favoris", "Favoritos", "Favoriten")
    @Composable fun debtsTab() = str("Debts", "المعاملات", "Dettes", "Deudas", "Schulden")
    @Composable fun backupLabel() = str("Backup", "نسخ احتياطي", "Sauvegarde", "Copia", "Sicherung")
    @Composable fun cloudLabel() = str("Cloud", "سحابي", "Cloud", "Nube", "Cloud")
    @Composable fun searchPlaceholder() = str("Search by name, note, or amount...", "بحث بالاسم أو المبلغ أو البيان...", "Rechercher par nom, note ou montant...", "Buscar por nombre, nota o importe...", "Nach Name, Notiz oder Betrag suchen...")

    // --- Actions & Buttons ---
    @Composable fun addPerson() = str("Add Person", "إضافة شخص", "Ajouter une personne", "Añadir persona", "Person hinzufügen")
    @Composable fun addDebt() = str("Add Debt", "إضافة معاملة", "Ajouter une dette", "Añadir deuda", "Schuld hinzufügen")
    @Composable fun recordPayment() = str("Record Payment", "تسجيل سداد / دفعة", "Enregistrer un paiement", "Registrar pago", "Zahlung erfassen")
    @Composable fun settings() = str("Settings & Preferences", "الإعدادات والتفضيلات", "Paramètres", "Ajustes", "Einstellungen")
    @Composable fun cancel() = str("Cancel", "إلغاء", "Annuler", "Cancelar", "Abbrechen")
    @Composable fun save() = str("Save", "حفظ", "Enregistrer", "Guardar", "Speichern")
    @Composable fun delete() = str("Delete", "حذف", "Supprimer", "Eliminar", "Löschen")
    @Composable fun deleteSelected() = str("Delete Selected", "حذف المحدد", "Supprimer la sélection", "Eliminar seleccionados", "Ausgewählte löschen")
    @Composable fun edit() = str("Edit", "تعديل", "Modifier", "Editar", "Bearbeiten")
    @Composable fun done() = str("Done", "تم", "Terminé", "Hecho", "Fertig")
    @Composable fun change() = str("Change", "تغيير", "Modifier", "Cambiar", "Ändern")
    @Composable fun undo() = str("Undo", "تراجع", "Annuler", "Deshacer", "Rückgängig")
    @Composable fun redo() = str("Redo", "إعادة", "Rétablir", "Rehacer", "Wiederholen")
    @Composable fun filterAndSort() = str("Filter & Sort Records", "تصفية وترتيب السجلات", "Filtrer & Trier", "Filtrar y Ordenar", "Filtern & Sortieren")
    @Composable fun addFolder() = str("Add Folder", "إضافة مجلد", "Ajouter un dossier", "Añadir carpeta", "Ordner hinzufügen")
    @Composable fun selectAll() = str("Select all / Deselect all", "تحديد الكل / إلغاء التحديد", "Tout sélectionner", "Seleccionar todo", "Alle auswählen")
    @Composable fun syncNow() = str("Sync now (Local Backup & Cloud)", "مزامنة الآن (محلي وسحابي)", "Synchroniser maintenant", "Sincronizar ahora", "Jetzt synchronisieren")

    // --- Multi-select Toolbar ---
    @Composable fun selectedCount(count: Int) = str("$count selected", "$count محدد", "$count sélectionné(s)", "$count seleccionado(s)", "$count ausgewählt")
    @Composable fun moveToFolder() = str("Move to folder (Cut)", "نقل إلى مجلد (قص)", "Déplacer vers un dossier", "Mover a carpeta", "In Ordner verschieben")
    @Composable fun copyToFolder() = str("Copy to folder", "نسخ إلى مجلد", "Copier dans le dossier", "Copiar a carpeta", "In Ordner kopieren")
    @Composable fun pinToTop() = str("Pin Selected to Top", "تثبيت في الأعلى", "Épingler en haut", "Fijar arriba", "Oben anheften")
    @Composable fun unpin() = str("Unpin Selected", "إلغاء التثبيت", "Désépingler", "Desfijar", "Entheften")
    @Composable fun addToFavorites() = str("Add Selected to Favorites", "إضافة إلى المفضلة", "Ajouter aux favoris", "Añadir a favoritos", "Zu Favoriten hinzufügen")
    @Composable fun removeFromFavorites() = str("Remove from Favorites", "إزالة من المفضلة", "Retirer des favoris", "Quitar de favoritos", "Aus Favoriten entfernen")
    @Composable fun archiveSelected() = str("Archive Selected", "أرشفة المحدد", "Archiver la sélection", "Archivar seleccionados", "Ausgewählte archivieren")
    @Composable fun stopRecurringBatch() = str("Stop future recurring payments", "إيقاف التكرار المستقبلي", "Arrêter les récurrences", "Detener pagos periódicos", "Wiederkehrende Zahlungen stoppen")
    @Composable fun resumeRecurringBatch() = str("Resume recurring payments", "استئناف المعاملات المتكررة", "Reprendre les récurrences", "Reanudar pagos periódicos", "Wiederkehrende Zahlungen fortsetzen")

    // --- Debt Ledger Terms ---
    @Composable fun theyOwe() = str("They Owe (+)", "ليا (+)", "On me doit (+)", "Me deben (+)", "Sie schulden mir (+)")
    @Composable fun iOwe() = str("I Owe (-)", "عليا (-)", "Je dois (-)", "Debo (-)", "Ich schulde (-)")
    @Composable fun amount() = str("Amount", "المبلغ", "Montant", "Importe", "Betrag")
    @Composable fun date() = str("Date", "التاريخ", "Date", "Fecha", "Datum")
    @Composable fun description() = str("Description / Reason (Optional)", "البيان / السبب (اختياري)", "Description / Motif (Facultatif)", "Descripción / Motivo (Opcional)", "Beschreibung / Grund (Optional)")
    @Composable fun recurringPayment() = str("Recurring Payment", "معاملة دورية متكررة", "Paiement récurrent", "Pago periódico", "Wiederkehrende Zahlung")
    @Composable fun repeatEvery() = str("Repeat Every:", "تكرار كل:", "Répéter tous les :", "Repetir cada:", "Wiederholen alle:")
    @Composable fun stopCondition() = str("Stop Condition", "شرط الإيقاف", "Condition d'arrêt", "Condición de fin", "Stoppbedingung")
    @Composable fun indefinitely() = str("Indefinitely", "مستمر بدون توقف", "Indéfiniment", "Indefinidamente", "Unbefristet")
    @Composable fun untilDate() = str("Until Date", "حتى تاريخ معين", "Jusqu'à une date", "Hasta una fecha", "Bis Datum")
    @Composable fun occurrences() = str("Number of Times", "عدد مرات محدد", "Nombre de fois", "Número de veces", "Anzahl der Wiederholungen")
    @Composable fun stopRecurring() = str("Stop Recurrence", "إيقاف التكرار", "Arrêter la récurrence", "Detener periodicidad", "Wiederholung stoppen")
    @Composable fun resumeRecurring() = str("Resume Recurrence", "استئناف التكرار", "Reprendre la récurrence", "Reanudar periodicidad", "Wiederholung fortsetzen")
    @Composable fun payment() = str("Payment", "سداد / دفعة", "Paiement", "Pago", "Zahlung")
    @Composable fun debt() = str("Debt", "دين / معاملة", "Dette", "Deuda", "Schuld")

    // --- Balance Summary ---
    @Composable fun totalTheyOwe() = str("Total You Receive", "إجمالي اللي ليا", "Total à recevoir", "Total por cobrar", "Gesamt zu erhalten")
    @Composable fun totalIOwe() = str("Total You Pay", "إجمالي اللي عليا", "Total à payer", "Total por pagar", "Gesamt zu zahlen")
    @Composable fun netBalance() = str("Net Balance", "صافي الحساب", "Solde net", "Saldo neto", "Nettosaldo")
    @Composable fun settled() = str("Settled (0.00)", "الحساب خالص ومسدد (0.00)", "Soldé (0,00)", "Saldado (0.00)", "Beglichen (0,00)")

    // --- Empty States ---
    @Composable fun noPeopleFound() = str("No people found", "لا يوجد أحد مسجل", "Aucune personne trouvée", "No se encontraron personas", "Keine Personen gefunden")
    @Composable fun tapPlusToAddPerson() = str("Tap + to add your first contact", "اضغط + لإضافة أول شخص", "Appuyez sur + pour ajouter un contact", "Toca + para añadir tu primer contacto", "Tippen Sie auf +, um den ersten Kontakt hinzuzufügen")
    @Composable fun noDebtsFound() = str("No debts found", "لا توجد معاملات مسجلة", "Aucune dette enregistrée", "No se encontraron deudas", "Keine Schulden gefunden")
    @Composable fun noFavoritesFound() = str("No favorites found", "لا توجد عناصر بالمفضلة", "Aucun favori trouvé", "No se encontraron favoritos", "Keine Favoriten vorhanden")

    // --- Contact Form ---
    @Composable fun contactName() = str("Contact Name *", "اسم الشخص *", "Nom du contact *", "Nombre del contacto *", "Kontaktname *")
    @Composable fun phoneNumber() = str("Phone Number", "رقم التليفون", "Numéro de téléphone", "Número de teléfono", "Telefonnummer")
    @Composable fun notesDetails() = str("Notes / Details (Optional)", "ملاحظات وتفاصيل (اختياري)", "Notes / Détails (Facultatif)", "Notas / Detalles (Opcional)", "Notizen / Details (Optional)")
    @Composable fun importFromPhonebook() = str("Import from Phonebook Contacts", "استيراد من جهات اتصال الهاتف", "Importer depuis les contacts", "Importar desde contactos", "Aus Telefonkontakten importieren")
    @Composable fun saveContact() = str("Save Contact", "حفظ الشخص", "Enregistrer le contact", "Guardar contacto", "Kontakt speichern")
    @Composable fun exportPdfStatement() = str("Export Statement (PDF)", "تصدير كشف حساب (PDF)", "Exporter relevé (PDF)", "Exportar estado (PDF)", "Kontoauszug exportieren (PDF)")

    // --- Settings Screen ---
    @Composable fun settingsTitle() = str("Settings & Preferences", "الإعدادات والتفضيلات", "Paramètres & Préférences", "Ajustes y Preferencias", "Einstellungen")
    @Composable fun languageAndDirection() = str("Language & Text Direction", "اللغة واتجاه العرض", "Langue & Sens du texte", "Idioma y Dirección", "Sprache & Textrichtung")
    @Composable fun languageSelectDesc() = str("Select interface display language and text direction", "اختر لغة واجهة التطبيق واتجاه الكتابة", "Choisissez la langue de l'interface et l'orientation", "Seleccione el idioma y la dirección de la interfaz", "Wählen Sie App-Sprache und Schreibrichtung")
    @Composable fun localStorageBackup() = str("Local Storage Backup", "النسخ الاحتياطي المحلي", "Sauvegarde locale", "Copia de seguridad local", "Lokale Sicherung")
    @Composable fun backupNow() = str("Backup Now", "نسخ احتياطي الآن", "Sauvegarder", "Hacer copia", "Jetzt sichern")
    @Composable fun restoreFile() = str("Restore File", "استرجاع ملف", "Restaurer", "Restaurar", "Wiederherstellen")
    @Composable fun changeFolder() = str("Change Folder", "تغيير المجلد", "Changer de dossier", "Cambiar carpeta", "Ordner ändern")
    @Composable fun openFolder() = str("Open Folder", "فتح المجلد", "Ouvrir le dossier", "Abrir carpeta", "Ordner öffnen")
    @Composable fun syncWebDav() = str("Sync to WebDAV", "مزامنة WebDAV", "Synchroniser WebDAV", "Sincronizar WebDAV", "WebDAV-Sync")
    @Composable fun testConnection() = str("Test Connection", "اختبار الاتصال", "Tester connexion", "Probar conexión", "Testen")
    @Composable fun maxRetainedBackups() = str("Maximum Retained Backups", "الحد الأقصى للنسخ المحفوظة", "Nombre maximal de sauvegardes", "Copias de seguridad máximas", "Maximale Backup-Anzahl")
    @Composable fun autoBackupFrequency() = str("Auto Backup Frequency", "تكرار النسخ الاحتياطي التلقائي", "Fréquence de sauvegarde auto", "Frecuencia de copia automática", "Automatische Sicherungshäufigkeit")
    @Composable fun onAppOpen() = str("On App Open", "عند فتح التطبيق", "À l'ouverture", "Al abrir la app", "Beim App-Start")
    @Composable fun everyday() = str("Everyday", "يومياً", "Tous les jours", "Diariamente", "Täglich")
    @Composable fun every12Hours() = str("Every 12 Hours", "كل 12 ساعة", "Toutes les 12 h", "Cada 12 horas", "Alle 12 Stunden")
    @Composable fun appThemeColor() = str("App Theme Color", "لون المظهر", "Couleur du thème", "Color del tema", "Design-Farbe")
    @Composable fun darkMode() = str("Appearance & Dark Mode", "المظهر والوضع الليلي", "Apparence & Mode sombre", "Apariencia y Modo oscuro", "Erscheinungsbild & Dunkelmodus")
    @Composable fun defaultStartTabLabel() = str("Default Start Tab", "التبويب الافتراضي عند البدء", "Onglet par défaut", "Pestaña inicial", "Standard-Startseite")
    @Composable fun defaultDebtTypeLabel() = str("Default Debt Type", "نوع المعاملة الافتراضي", "Type de dette par défaut", "Tipo de deuda inicial", "Standard-Schuldtyp")
    @Composable fun securityLock() = str("App Security & Biometric Lock", "قفل الأمان وبصمة الإصبع", "Sécurité & Verrouillage biométrique", "Seguridad y Bloqueo biométrico", "Sicherheit & Fingerabdruck")
    @Composable fun recycleBinTitle() = str("Recycle Bin", "سلة المهملات", "Corbeille", "Papelera de reciclaje", "Papierkorb")
    @Composable fun archivedTitle() = str("Archived Records", "السجلات المؤرشفة", "Archives", "Registros archivados", "Archiv")
    @Composable fun defaultCurrency() = str("Default Currency", "العملة الافتراضية", "Devise par défaut", "Moneda predeterminada", "Standardwährung")

    // --- Sponsor ---
    const val SPONSOR_URL = "https://github.com/sponsors/sherifkhalifa"
    @Composable fun sponsorLabel() = str("Sponsor on GitHub", "ادعم التطبيق على GitHub", "Soutenir sur GitHub", "Patrocinar en GitHub", "Auf GitHub unterstützen")
    @Composable fun sponsorSubtitle() = str("Support IOU development via GitHub Sponsors", "ادعم تطوير التطبيق عبر GitHub Sponsors", "Soutenir le développement d'IOU via GitHub Sponsors", "Apoya el desarrollo de IOU en GitHub Sponsors", "Unterstütze die Entwicklung über GitHub Sponsors")
}
