package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.model.DebtPaybackEntity
import com.example.data.model.PersonEntity
import com.example.data.model.PersonSummary
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object PdfStatementGenerator {

    private fun createPaints(): Map<String, Paint> {
        val titlePaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 17f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subPaint = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 9.5f
            isAntiAlias = true
        }
        val boldPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val greenPaint = Paint().apply {
            color = Color.rgb(22, 163, 74)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val redPaint = Paint().apply {
            color = Color.rgb(220, 38, 38)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val boldRightPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        val subRightPaint = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        val greenRightPaint = Paint().apply {
            color = Color.rgb(22, 163, 74)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        val redRightPaint = Paint().apply {
            color = Color.rgb(220, 38, 38)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        val borderPaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            strokeWidth = 1f
            style = Paint.Style.STROKE
        }
        val tableHeaderPaint = Paint().apply {
            color = Color.rgb(241, 245, 249)
            style = Paint.Style.FILL
        }
        val zebraPaint = Paint().apply {
            color = Color.rgb(248, 250, 252)
            style = Paint.Style.FILL
        }
        val boxPaint = Paint().apply {
            color = Color.rgb(248, 250, 252)
            style = Paint.Style.FILL
        }
        val accentLinePaint = Paint().apply {
            color = Color.rgb(32, 85, 184)
            strokeWidth = 3f
            style = Paint.Style.STROKE
        }

        return mapOf(
            "title" to titlePaint,
            "sub" to subPaint,
            "subRight" to subRightPaint,
            "body" to bodyPaint,
            "bold" to boldPaint,
            "boldRight" to boldRightPaint,
            "green" to greenPaint,
            "greenRight" to greenRightPaint,
            "red" to redPaint,
            "redRight" to redRightPaint,
            "border" to borderPaint,
            "box" to boxPaint,
            "tableHeader" to tableHeaderPaint,
            "zebra" to zebraPaint,
            "accentLine" to accentLinePaint
        )
    }

    fun generateContactStatementPdf(
        context: Context,
        person: PersonEntity,
        items: List<DebtPaybackEntity>,
        currency: CurrencyOption,
        isDetailed: Boolean = true,
        language: String = "en"
    ): File {
        val isArabic = language == "ar"
        val pdfDir = File(context.cacheDir, "pdfs")
        if (!pdfDir.exists()) pdfDir.mkdirs()

        val safeContactName = person.name.replace("[^a-zA-Z0-9]".toRegex(), "_")
        val modeStr = if (isDetailed) "Detailed" else "Brief"
        val fileName = "IOU_${modeStr}_${safeContactName}_${System.currentTimeMillis()}.pdf"
        val pdfFile = File(pdfDir, fileName)

        val locale = if (isArabic) Locale("ar") else Locale.ENGLISH
        val fullDateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", locale)

        val pageWidth = 595
        val pageHeight = 842
        val document = PdfDocument()
        val paints = createPaints()

        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = document.startPage(pageInfo)
        var canvas = page.canvas

        // Accent top line
        canvas.drawLine(40f, 25f, (pageWidth - 40).toFloat(), 25f, paints["accentLine"]!!)

        // Header on page 1
        val titleText = if (isArabic) "كشف حساب المعاملات والديون (IOU Ledger)" else "IOU Personal Ledger Statement"
        val subtitleText = if (isArabic) {
            "نوع الكشف: ${if (isDetailed) "تفصيلي شامل لجميع المعاملات" else "ملخص الحساب الإجمالي"}"
        } else {
            "Statement Type: ${if (isDetailed) "Detailed Transaction Ledger" else "Brief Account Summary"}"
        }
        val genText = if (isArabic) "تاريخ الإصدار: ${fullDateFormat.format(Date())}" else "Generated on: ${fullDateFormat.format(Date())}"

        canvas.drawText(titleText, 40f, 48f, paints["title"]!!)
        canvas.drawText(subtitleText, 40f, 63f, paints["sub"]!!)
        canvas.drawText(genText, 40f, 76f, paints["sub"]!!)

        // Contact info box
        val boxRect = RectF(40f, 88f, (pageWidth - 40).toFloat(), 152f)
        canvas.drawRoundRect(boxRect, 8f, 8f, paints["box"]!!)
        canvas.drawRoundRect(boxRect, 8f, 8f, paints["border"]!!)

        val summary = PersonSummary(person = person, items = items)
        val net = summary.netBalance
        val balanceText = if (net > 0) {
            if (isArabic) "مستحق لك: +${CurrencyHelper.formatAmount(net, currency)}" else "They Owe You: +${CurrencyHelper.formatAmount(net, currency)}"
        } else if (net < 0) {
            if (isArabic) "مستحق عليك: -${CurrencyHelper.formatAmount(abs(net), currency)}" else "You Owe Them: -${CurrencyHelper.formatAmount(abs(net), currency)}"
        } else {
            if (isArabic) "الحساب مسدد بالكامل (0.00)" else "Settled (0.00 ${currency.symbol})"
        }
        val balancePaint = if (net > 0) paints["green"]!! else if (net < 0) paints["red"]!! else paints["bold"]!!

        val contactLabel = if (isArabic) "جهة الاتصال: ${person.name}" else "Contact: ${person.name}"
        val phoneLabel = if (isArabic) "رقم الهاتف: ${person.phone ?: "غير متوفر"}" else "Phone: ${person.phone ?: "Not specified"}"
        val txCountLabel = if (isArabic) "إجمالي العمليات: ${items.size}" else "Total Transactions: ${items.size}"

        canvas.drawText(contactLabel, 54f, 112f, paints["bold"]!!)
        canvas.drawText(phoneLabel, 54f, 130f, paints["sub"]!!)
        canvas.drawText(balanceText, 310f, 112f, balancePaint)
        canvas.drawText(txCountLabel, 310f, 130f, paints["sub"]!!)

        var currentY = 175f

        if (!isDetailed) {
            // Brief Summary Mode
            val breakdownTitle = if (isArabic) "تفصيل الرصيد الإجمالي" else "ACCOUNT BALANCE BREAKDOWN"
            canvas.drawText(breakdownTitle, 40f, currentY, paints["bold"]!!)
            currentY += 14f
            canvas.drawLine(40f, currentY, (pageWidth - 40).toFloat(), currentY, paints["border"]!!)
            currentY += 22f

            val labelTheyOwe = if (isArabic) "إجمالي المبالغ المستحقة لك:" else "Total Amount Owed To You:"
            val labelIOwe = if (isArabic) "إجمالي المبالغ المستحقة عليك:" else "Total Amount You Owe:"
            val labelNet = if (isArabic) "صافي الرصيد الحالي:" else "Current Net Balance:"
            val labelStatus = if (isArabic) "حالة الحساب:" else "Account Status:"
            val statusVal = if (net == 0.0) (if (isArabic) "مسدد بالكامل" else "Fully Settled") else (if (isArabic) "معلق" else "Active / Pending")

            canvas.drawText(labelTheyOwe, 40f, currentY, paints["body"]!!)
            canvas.drawText("+${CurrencyHelper.formatAmount(summary.theyOweMe, currency)}", (pageWidth - 40).toFloat(), currentY, paints["greenRight"]!!)
            currentY += 20f

            canvas.drawText(labelIOwe, 40f, currentY, paints["body"]!!)
            canvas.drawText("-${CurrencyHelper.formatAmount(summary.iOweThem, currency)}", (pageWidth - 40).toFloat(), currentY, paints["redRight"]!!)
            currentY += 20f

            canvas.drawText(labelNet, 40f, currentY, paints["bold"]!!)
            val balanceRightPaint = if (net > 0) paints["greenRight"]!! else if (net < 0) paints["redRight"]!! else paints["boldRight"]!!
            canvas.drawText(balanceText, (pageWidth - 40).toFloat(), currentY, balanceRightPaint)
            currentY += 24f

            canvas.drawText("$labelStatus $statusVal", 40f, currentY, paints["sub"]!!)
        } else {
            // Detailed Itemized Table
            val colDate = if (isArabic) "التاريخ والوقت" else "DATE & TIME"
            val colType = if (isArabic) "النوع" else "TYPE"
            val colDesc = if (isArabic) "البيان / الوصف" else "DESCRIPTION / NOTE"
            val colAmt = if (isArabic) "المبلغ" else "AMOUNT"

            // Table header background
            val headerRect = RectF(40f, currentY - 12f, (pageWidth - 40).toFloat(), currentY + 14f)
            canvas.drawRoundRect(headerRect, 4f, 4f, paints["tableHeader"]!!)
            canvas.drawRoundRect(headerRect, 4f, 4f, paints["border"]!!)

            canvas.drawText(colDate, 48f, currentY + 4f, paints["bold"]!!)
            canvas.drawText(colType, 185f, currentY + 4f, paints["bold"]!!)
            canvas.drawText(colDesc, 260f, currentY + 4f, paints["bold"]!!)
            canvas.drawText(colAmt, (pageWidth - 48).toFloat(), currentY + 4f, paints["boldRight"]!!)
            currentY += 24f

            if (items.isEmpty()) {
                val emptyMsg = if (isArabic) "لا توجد معاملات مسجلة لجهة الاتصال هذه." else "No transactions recorded for this contact."
                canvas.drawText(emptyMsg, 48f, currentY, paints["sub"]!!)
            } else {
                items.forEachIndexed { index, item ->
                    if (currentY > pageHeight - 55f) {
                        canvas.drawText(
                            if (isArabic) "صفحة $pageNumber • كشف حساب IOU" else "Page $pageNumber • IOU Ledger Statement",
                            (pageWidth - 40).toFloat(),
                            (pageHeight - 20).toFloat(),
                            paints["subRight"]!!
                        )
                        document.finishPage(page)

                        pageNumber++
                        pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                        page = document.startPage(pageInfo)
                        canvas = page.canvas

                        currentY = 40f
                        canvas.drawLine(40f, 25f, (pageWidth - 40).toFloat(), 25f, paints["accentLine"]!!)
                        val contTitle = if (isArabic) "كشف حساب • ${person.name} (تابع)" else "IOU Statement • ${person.name} (Cont.)"
                        canvas.drawText(contTitle, 40f, currentY, paints["bold"]!!)
                        currentY += 22f

                        val subHeaderRect = RectF(40f, currentY - 12f, (pageWidth - 40).toFloat(), currentY + 14f)
                        canvas.drawRoundRect(subHeaderRect, 4f, 4f, paints["tableHeader"]!!)
                        canvas.drawRoundRect(subHeaderRect, 4f, 4f, paints["border"]!!)
                        canvas.drawText(colDate, 48f, currentY + 4f, paints["bold"]!!)
                        canvas.drawText(colType, 185f, currentY + 4f, paints["bold"]!!)
                        canvas.drawText(colDesc, 260f, currentY + 4f, paints["bold"]!!)
                        canvas.drawText(colAmt, (pageWidth - 48).toFloat(), currentY + 4f, paints["boldRight"]!!)
                        currentY += 24f
                    }

                    // Zebra striping for enhanced legibility
                    if (index % 2 == 1) {
                        val rowRect = RectF(40f, currentY - 11f, (pageWidth - 40).toFloat(), currentY + 12f)
                        canvas.drawRect(rowRect, paints["zebra"]!!)
                    }

                    val dateStr = fullDateFormat.format(Date(item.date))
                    val isDebt = item.isDebt == 1
                    val typeStr = if (isDebt) {
                        if (isArabic) "دين" else "Debt"
                    } else {
                        if (isArabic) "سداد / دفعة" else "Payment"
                    } + if (item.isRecurring) (if (isArabic) " (دوري)" else " (Recur)") else ""

                    val typePaint = if (isDebt) paints["red"]!! else paints["green"]!!
                    val desc = if (!item.note.isNullOrBlank()) {
                        if (item.note.length > 34) item.note.take(31) + "..." else item.note
                    } else "-"

                    val itemCurrency = item.currencyCode?.let { CurrencyHelper.getOptionByCode(it) } ?: currency

                    canvas.drawText(dateStr, 48f, currentY, paints["body"]!!)
                    canvas.drawText(typeStr, 185f, currentY, typePaint)
                    canvas.drawText(desc, 260f, currentY, paints["body"]!!)
                    val sign = if (isDebt) (if (item.amount < 0) "-" else "+") else "-"
                    canvas.drawText("$sign${CurrencyHelper.formatAmount(abs(item.amount), itemCurrency)}", (pageWidth - 48).toFloat(), currentY, paints["boldRight"]!!)

                    currentY += 12f
                    canvas.drawLine(40f, currentY, (pageWidth - 40).toFloat(), currentY, paints["border"]!!)
                    currentY += 12f
                }
            }
        }

        // Footer on last page
        val footerText = if (isArabic) "صفحة $pageNumber • تم الإصدار بواسطة تطبيق IOU Ledger" else "Page $pageNumber • Generated by IOU Ledger"
        canvas.drawText(footerText, 40f, (pageHeight - 20).toFloat(), paints["sub"]!!)
        document.finishPage(page)

        FileOutputStream(pdfFile).use { out ->
            document.writeTo(out)
        }
        document.close()
        return pdfFile
    }

    fun generateAllPeopleReportPdf(
        context: Context,
        summaries: List<PersonSummary>,
        currency: CurrencyOption,
        isDetailed: Boolean = true,
        language: String = "en"
    ): File {
        val isArabic = language == "ar"
        val pdfDir = File(context.cacheDir, "pdfs")
        if (!pdfDir.exists()) pdfDir.mkdirs()

        val modeStr = if (isDetailed) "Detailed" else "Brief"
        val fileName = "IOU_All_Contacts_${modeStr}_${System.currentTimeMillis()}.pdf"
        val pdfFile = File(pdfDir, fileName)

        val locale = if (isArabic) Locale("ar") else Locale.ENGLISH
        val fullDateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", locale)

        val pageWidth = 595
        val pageHeight = 842
        val document = PdfDocument()
        val paints = createPaints()

        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = document.startPage(pageInfo)
        var canvas = page.canvas

        canvas.drawLine(40f, 25f, (pageWidth - 40).toFloat(), 25f, paints["accentLine"]!!)

        val titleText = if (isArabic) "تقرير الحسابات والديون الشامل (IOU Master Report)" else "IOU Master Debt Ledger Report"
        val subtitleText = if (isArabic) {
            "نوع التقرير: ${if (isDetailed) "تفصيلي شامل لجميع جهات الاتصال" else "ملخص عام لجهات الاتصال"}"
        } else {
            "Report Type: ${if (isDetailed) "Detailed Full Transaction Ledger" else "Brief Contact Summary"}"
        }
        val genText = if (isArabic) "تاريخ الإصدار: ${fullDateFormat.format(Date())}" else "Generated on: ${fullDateFormat.format(Date())}"

        canvas.drawText(titleText, 40f, 48f, paints["title"]!!)
        canvas.drawText(subtitleText, 40f, 63f, paints["sub"]!!)
        canvas.drawText(genText, 40f, 76f, paints["sub"]!!)

        // Grand Totals Box
        var totalTheyOwe = 0.0
        var totalIOwe = 0.0
        summaries.forEach { s ->
            totalTheyOwe += s.theyOweMe
            totalIOwe += s.iOweThem
        }
        val netOverall = totalTheyOwe - totalIOwe

        val boxRect = RectF(40f, 88f, (pageWidth - 40).toFloat(), 152f)
        canvas.drawRoundRect(boxRect, 8f, 8f, paints["box"]!!)
        canvas.drawRoundRect(boxRect, 8f, 8f, paints["border"]!!)

        val contactsCountLabel = if (isArabic) "جهات الاتصال: ${summaries.size}" else "Total Contacts: ${summaries.size}"
        val theyOweLabel = if (isArabic) "مستحق لك: +${CurrencyHelper.formatAmount(totalTheyOwe, currency)}" else "They Owe Total: +${CurrencyHelper.formatAmount(totalTheyOwe, currency)}"
        val youOweLabel = if (isArabic) "مستحق عليك: -${CurrencyHelper.formatAmount(totalIOwe, currency)}" else "You Owe Total: -${CurrencyHelper.formatAmount(totalIOwe, currency)}"
        val netSign = if (netOverall > 0) "+" else if (netOverall < 0) "-" else ""
        val netPaint = if (netOverall > 0) paints["green"]!! else if (netOverall < 0) paints["red"]!! else paints["bold"]!!
        val netBalanceLabel = if (isArabic) "صافي الرصيد: $netSign${CurrencyHelper.formatAmount(abs(netOverall), currency)}" else "Net Balance: $netSign${CurrencyHelper.formatAmount(abs(netOverall), currency)}"

        canvas.drawText(contactsCountLabel, 54f, 112f, paints["bold"]!!)
        canvas.drawText(theyOweLabel, 54f, 130f, paints["green"]!!)
        canvas.drawText(youOweLabel, 300f, 112f, paints["red"]!!)
        canvas.drawText(netBalanceLabel, 300f, 130f, netPaint)

        var currentY = 175f

        val colName = if (isArabic) "جهة الاتصال" else "CONTACT NAME"
        val colPhone = if (isArabic) "الهاتف" else "PHONE"
        val colTx = if (isArabic) "عدد العمليات" else "TX COUNT"
        val colNet = if (isArabic) "صافي الرصيد" else "NET BALANCE"

        if (!isDetailed) {
            val headerRect = RectF(40f, currentY - 12f, (pageWidth - 40).toFloat(), currentY + 14f)
            canvas.drawRoundRect(headerRect, 4f, 4f, paints["tableHeader"]!!)
            canvas.drawRoundRect(headerRect, 4f, 4f, paints["border"]!!)
            canvas.drawText(colName, 48f, currentY + 4f, paints["bold"]!!)
            canvas.drawText(colPhone, 185f, currentY + 4f, paints["bold"]!!)
            canvas.drawText(colTx, 300f, currentY + 4f, paints["bold"]!!)
            canvas.drawText(colNet, (pageWidth - 48).toFloat(), currentY + 4f, paints["boldRight"]!!)
            currentY += 24f

            summaries.forEachIndexed { index, summary ->
                if (currentY > pageHeight - 55f) {
                    canvas.drawText(
                        if (isArabic) "صفحة $pageNumber • تقرير IOU" else "Page $pageNumber • IOU Master Report",
                        (pageWidth - 40).toFloat(),
                        (pageHeight - 20).toFloat(),
                        paints["subRight"]!!
                    )
                    document.finishPage(page)

                    pageNumber++
                    pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                    page = document.startPage(pageInfo)
                    canvas = page.canvas

                    currentY = 40f
                    canvas.drawLine(40f, 25f, (pageWidth - 40).toFloat(), 25f, paints["accentLine"]!!)
                    val contTitle = if (isArabic) "تقرير الحسابات الشامل (تابع)" else "IOU Master Debt Report (Cont.)"
                    canvas.drawText(contTitle, 40f, currentY, paints["bold"]!!)
                    currentY += 22f

                    val subHeaderRect = RectF(40f, currentY - 12f, (pageWidth - 40).toFloat(), currentY + 14f)
                    canvas.drawRoundRect(subHeaderRect, 4f, 4f, paints["tableHeader"]!!)
                    canvas.drawRoundRect(subHeaderRect, 4f, 4f, paints["border"]!!)
                    canvas.drawText(colName, 48f, currentY + 4f, paints["bold"]!!)
                    canvas.drawText(colPhone, 185f, currentY + 4f, paints["bold"]!!)
                    canvas.drawText(colTx, 300f, currentY + 4f, paints["bold"]!!)
                    canvas.drawText(colNet, (pageWidth - 48).toFloat(), currentY + 4f, paints["boldRight"]!!)
                    currentY += 24f
                }

                if (index % 2 == 1) {
                    val rowRect = RectF(40f, currentY - 11f, (pageWidth - 40).toFloat(), currentY + 12f)
                    canvas.drawRect(rowRect, paints["zebra"]!!)
                }

                val name = if (summary.person.name.length > 22) summary.person.name.take(20) + ".." else summary.person.name
                val phone = summary.person.phone ?: "-"
                val txCount = "${summary.activeItems.size}"
                val netVal = summary.netBalance
                val pSign = if (netVal > 0) "+" else if (netVal < 0) "-" else ""
                val pPaint = if (netVal > 0) paints["greenRight"]!! else if (netVal < 0) paints["redRight"]!! else paints["boldRight"]!!

                canvas.drawText(name, 48f, currentY, paints["bold"]!!)
                canvas.drawText(phone, 185f, currentY, paints["sub"]!!)
                canvas.drawText(txCount, 300f, currentY, paints["body"]!!)
                canvas.drawText("$pSign${CurrencyHelper.formatAmount(abs(netVal), currency)}", (pageWidth - 48).toFloat(), currentY, pPaint)

                currentY += 12f
                canvas.drawLine(40f, currentY, (pageWidth - 40).toFloat(), currentY, paints["border"]!!)
                currentY += 12f
            }
        } else {
            // Detailed Mode
            summaries.forEach { summary ->
                if (currentY > pageHeight - 90f) {
                    canvas.drawText(
                        if (isArabic) "صفحة $pageNumber • تقرير IOU" else "Page $pageNumber • IOU Master Report",
                        (pageWidth - 40).toFloat(),
                        (pageHeight - 20).toFloat(),
                        paints["subRight"]!!
                    )
                    document.finishPage(page)

                    pageNumber++
                    pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                    page = document.startPage(pageInfo)
                    canvas = page.canvas
                    currentY = 40f
                    canvas.drawLine(40f, 25f, (pageWidth - 40).toFloat(), 25f, paints["accentLine"]!!)
                }

                val contactNet = summary.netBalance
                val netStr = if (contactNet > 0) "+${CurrencyHelper.formatAmount(contactNet, currency)}" else if (contactNet < 0) "-${CurrencyHelper.formatAmount(abs(contactNet), currency)}" else (if (isArabic) "مسدد" else "Settled")
                val netColor = if (contactNet > 0) paints["greenRight"]!! else if (contactNet < 0) paints["redRight"]!! else paints["boldRight"]!!

                val contactBoxRect = RectF(40f, currentY, (pageWidth - 40).toFloat(), currentY + 28f)
                canvas.drawRoundRect(contactBoxRect, 4f, 4f, paints["box"]!!)
                canvas.drawRoundRect(contactBoxRect, 4f, 4f, paints["border"]!!)

                val cLabel = if (isArabic) "جهة الاتصال: ${summary.person.name} (${summary.person.phone ?: "بدون هاتف"})" else "Contact: ${summary.person.name} (${summary.person.phone ?: "No phone"})"
                val nLabel = if (isArabic) "الرصيد: $netStr" else "Net: $netStr"
                canvas.drawText(cLabel, 48f, currentY + 18f, paints["bold"]!!)
                canvas.drawText(nLabel, (pageWidth - 48).toFloat(), currentY + 18f, netColor)
                currentY += 36f

                val colDate = if (isArabic) "التاريخ والوقت" else "DATE & TIME"
                val colType = if (isArabic) "النوع" else "TYPE"
                val colDesc = if (isArabic) "البيان / الوصف" else "NOTE / DESCRIPTION"
                val colAmt = if (isArabic) "المبلغ" else "AMOUNT"

                canvas.drawText(colDate, 48f, currentY, paints["sub"]!!)
                canvas.drawText(colType, 185f, currentY, paints["sub"]!!)
                canvas.drawText(colDesc, 260f, currentY, paints["sub"]!!)
                canvas.drawText(colAmt, (pageWidth - 48).toFloat(), currentY, paints["subRight"]!!)
                currentY += 6f
                canvas.drawLine(40f, currentY, (pageWidth - 40).toFloat(), currentY, paints["border"]!!)
                currentY += 14f

                if (summary.activeItems.isEmpty()) {
                    val noTx = if (isArabic) "لا توجد معاملات." else "No transactions recorded."
                    canvas.drawText(noTx, 48f, currentY, paints["sub"]!!)
                    currentY += 16f
                } else {
                    summary.activeItems.forEachIndexed { itemIdx, item ->
                        if (currentY > pageHeight - 55f) {
                            canvas.drawText(
                                if (isArabic) "صفحة $pageNumber • تقرير IOU" else "Page $pageNumber • IOU Master Report",
                                (pageWidth - 40).toFloat(),
                                (pageHeight - 20).toFloat(),
                                paints["subRight"]!!
                            )
                            document.finishPage(page)

                            pageNumber++
                            pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                            page = document.startPage(pageInfo)
                            canvas = page.canvas
                            currentY = 40f
                            canvas.drawLine(40f, 25f, (pageWidth - 40).toFloat(), 25f, paints["accentLine"]!!)

                            val contTitle = if (isArabic) "جهة الاتصال: ${summary.person.name} (تابع)" else "Contact: ${summary.person.name} (Cont.)"
                            canvas.drawText(contTitle, 48f, currentY, paints["bold"]!!)
                            currentY += 16f
                            canvas.drawText(colDate, 48f, currentY, paints["sub"]!!)
                            canvas.drawText(colType, 185f, currentY, paints["sub"]!!)
                            canvas.drawText(colDesc, 260f, currentY, paints["sub"]!!)
                            canvas.drawText(colAmt, (pageWidth - 48).toFloat(), currentY, paints["subRight"]!!)
                            currentY += 6f
                            canvas.drawLine(40f, currentY, (pageWidth - 40).toFloat(), currentY, paints["border"]!!)
                            currentY += 14f
                        }

                        if (itemIdx % 2 == 1) {
                            val rowRect = RectF(40f, currentY - 11f, (pageWidth - 40).toFloat(), currentY + 12f)
                            canvas.drawRect(rowRect, paints["zebra"]!!)
                        }

                        val dateStr = fullDateFormat.format(Date(item.date))
                        val isDebt = item.isDebt == 1
                        val typeStr = if (isDebt) {
                            if (isArabic) "دين" else "Debt"
                        } else {
                            if (isArabic) "سداد" else "Payment"
                        } + if (item.isRecurring) (if (isArabic) " (دوري)" else " (Recur)") else ""

                        val typePaint = if (isDebt) paints["red"]!! else paints["green"]!!
                        val desc = if (!item.note.isNullOrBlank()) {
                            if (item.note.length > 34) item.note.take(31) + "..." else item.note
                        } else "-"
                        val itemCurrency = item.currencyCode?.let { CurrencyHelper.getOptionByCode(it) } ?: currency

                        canvas.drawText(dateStr, 48f, currentY, paints["body"]!!)
                        canvas.drawText(typeStr, 185f, currentY, typePaint)
                        canvas.drawText(desc, 260f, currentY, paints["body"]!!)
                        val sign = if (isDebt) (if (item.amount < 0) "-" else "+") else "-"
                        canvas.drawText("$sign${CurrencyHelper.formatAmount(abs(item.amount), itemCurrency)}", (pageWidth - 48).toFloat(), currentY, paints["boldRight"]!!)

                        currentY += 12f
                        canvas.drawLine(40f, currentY, (pageWidth - 40).toFloat(), currentY, paints["border"]!!)
                        currentY += 12f
                    }
                }
                currentY += 12f
            }
        }

        val footerText = if (isArabic) "صفحة $pageNumber • تم الإصدار بواسطة تطبيق IOU Master Ledger" else "Page $pageNumber • Generated by IOU Master Ledger"
        canvas.drawText(footerText, 40f, (pageHeight - 20).toFloat(), paints["sub"]!!)
        document.finishPage(page)

        FileOutputStream(pdfFile).use { out ->
            document.writeTo(out)
        }
        document.close()
        return pdfFile
    }

    fun sharePdfFile(context: Context, pdfFile: File) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooserIntent = Intent.createChooser(shareIntent, "Share Debt Statement").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooserIntent)
    }
}
