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
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val titleRightPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        val subPaint = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            isAntiAlias = true
        }
        val subRightPaint = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 12f
            isAntiAlias = true
        }
        val bodyRightPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 12f
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        val boldPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 12.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val boldRightPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 12.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        val greenPaint = Paint().apply {
            color = Color.rgb(22, 163, 74)
            textSize = 12.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val greenRightPaint = Paint().apply {
            color = Color.rgb(22, 163, 74)
            textSize = 12.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        val redPaint = Paint().apply {
            color = Color.rgb(220, 38, 38)
            textSize = 12.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val redRightPaint = Paint().apply {
            color = Color.rgb(220, 38, 38)
            textSize = 12.5f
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
            strokeWidth = 3.5f
            style = Paint.Style.STROKE
        }

        return mapOf(
            "title" to titlePaint,
            "titleRight" to titleRightPaint,
            "sub" to subPaint,
            "subRight" to subRightPaint,
            "body" to bodyPaint,
            "bodyRight" to bodyRightPaint,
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
        canvas.drawLine(36f, 26f, (pageWidth - 36).toFloat(), 26f, paints["accentLine"]!!)

        // Header on page 1
        val titleText = if (isArabic) "كشف حساب المعاملات والديون" else "IOU Personal Ledger Statement"
        val subtitleText = if (isArabic) {
            "نوع الكشف: ${if (isDetailed) "تفصيلي شامل لجميع المعاملات والتواريخ" else "ملخص إجمالي الحساب"}"
        } else {
            "Statement Type: ${if (isDetailed) "Detailed Transaction Ledger" else "Brief Account Summary"}"
        }
        val genText = if (isArabic) "تاريخ الإصدار: ${fullDateFormat.format(Date())}" else "Generated on: ${fullDateFormat.format(Date())}"

        if (isArabic) {
            canvas.drawText(titleText, (pageWidth - 36).toFloat(), 50f, paints["titleRight"]!!)
            canvas.drawText(subtitleText, (pageWidth - 36).toFloat(), 66f, paints["subRight"]!!)
            canvas.drawText(genText, (pageWidth - 36).toFloat(), 80f, paints["subRight"]!!)
        } else {
            canvas.drawText(titleText, 36f, 50f, paints["title"]!!)
            canvas.drawText(subtitleText, 36f, 66f, paints["sub"]!!)
            canvas.drawText(genText, 36f, 80f, paints["sub"]!!)
        }

        // Account / Person Info Card
        val boxRect = RectF(36f, 94f, (pageWidth - 36).toFloat(), 162f)
        canvas.drawRoundRect(boxRect, 8f, 8f, paints["box"]!!)
        canvas.drawRoundRect(boxRect, 8f, 8f, paints["border"]!!)

        val summary = PersonSummary(person = person, items = items)
        val net = summary.netBalance
        val balanceText = if (net > 0) {
            if (isArabic) "إجمالي اللي ليك: +${CurrencyHelper.formatAmount(net, currency)}" else "They Owe You: +${CurrencyHelper.formatAmount(net, currency)}"
        } else if (net < 0) {
            if (isArabic) "إجمالي اللي عليك: -${CurrencyHelper.formatAmount(abs(net), currency)}" else "You Owe Them: -${CurrencyHelper.formatAmount(abs(net), currency)}"
        } else {
            if (isArabic) "الحساب خالص ومسدد (0.00)" else "Settled (0.00 ${currency.symbol})"
        }
        val balancePaint = if (net > 0) paints["green"]!! else if (net < 0) paints["red"]!! else paints["bold"]!!
        val balanceRightPaint = if (net > 0) paints["greenRight"]!! else if (net < 0) paints["redRight"]!! else paints["boldRight"]!!

        val personNameLabel = if (isArabic) "الاسم: ${person.name}" else "Name: ${person.name}"
        val phoneLabel = if (isArabic) "رقم التليفون: ${person.phone ?: "غير مسجل"}" else "Phone: ${person.phone ?: "Not specified"}"
        val txCountLabel = if (isArabic) "عدد المعاملات: ${items.size}" else "Total Transactions: ${items.size}"

        if (isArabic) {
            canvas.drawText(personNameLabel, (pageWidth - 52).toFloat(), 120f, paints["boldRight"]!!)
            canvas.drawText(phoneLabel, (pageWidth - 52).toFloat(), 142f, paints["subRight"]!!)
            canvas.drawText(balanceText, 52f, 120f, balancePaint)
            canvas.drawText(txCountLabel, 52f, 142f, paints["sub"]!!)
        } else {
            canvas.drawText(personNameLabel, 52f, 120f, paints["bold"]!!)
            canvas.drawText(phoneLabel, 52f, 142f, paints["sub"]!!)
            canvas.drawText(balanceText, (pageWidth - 52).toFloat(), 120f, balanceRightPaint)
            canvas.drawText(txCountLabel, (pageWidth - 52).toFloat(), 142f, paints["subRight"]!!)
        }

        var currentY = 186f

        if (!isDetailed) {
            // Brief Summary Mode
            val breakdownTitle = if (isArabic) "تفاصيل الحساب والرصيد" else "ACCOUNT BALANCE BREAKDOWN"
            if (isArabic) {
                canvas.drawText(breakdownTitle, (pageWidth - 36).toFloat(), currentY, paints["boldRight"]!!)
            } else {
                canvas.drawText(breakdownTitle, 36f, currentY, paints["bold"]!!)
            }
            currentY += 16f
            canvas.drawLine(36f, currentY, (pageWidth - 36).toFloat(), currentY, paints["border"]!!)
            currentY += 26f

            val labelTheyOwe = if (isArabic) "إجمالي المبالغ المستحقة لك:" else "Total Amount Owed To You:"
            val labelIOwe = if (isArabic) "إجمالي المبالغ المستحقة عليك:" else "Total Amount You Owe:"
            val labelNet = if (isArabic) "صافي الحساب الحالي:" else "Current Net Balance:"
            val labelStatus = if (isArabic) "حالة الحساب:" else "Account Status:"
            val statusVal = if (net == 0.0) (if (isArabic) "خالص ومسدد بالكامل" else "Fully Settled") else (if (isArabic) "حساب نشط / معلق" else "Active / Pending")

            if (isArabic) {
                canvas.drawText(labelTheyOwe, (pageWidth - 36).toFloat(), currentY, paints["bodyRight"]!!)
                canvas.drawText("+${CurrencyHelper.formatAmount(summary.theyOweMe, currency)}", 36f, currentY, paints["green"]!!)
                currentY += 24f

                canvas.drawText(labelIOwe, (pageWidth - 36).toFloat(), currentY, paints["bodyRight"]!!)
                canvas.drawText("-${CurrencyHelper.formatAmount(summary.iOweThem, currency)}", 36f, currentY, paints["red"]!!)
                currentY += 24f

                canvas.drawText(labelNet, (pageWidth - 36).toFloat(), currentY, paints["boldRight"]!!)
                canvas.drawText(balanceText, 36f, currentY, balancePaint)
                currentY += 28f

                canvas.drawText("$labelStatus $statusVal", (pageWidth - 36).toFloat(), currentY, paints["subRight"]!!)
            } else {
                canvas.drawText(labelTheyOwe, 36f, currentY, paints["body"]!!)
                canvas.drawText("+${CurrencyHelper.formatAmount(summary.theyOweMe, currency)}", (pageWidth - 36).toFloat(), currentY, paints["greenRight"]!!)
                currentY += 24f

                canvas.drawText(labelIOwe, 36f, currentY, paints["body"]!!)
                canvas.drawText("-${CurrencyHelper.formatAmount(summary.iOweThem, currency)}", (pageWidth - 36).toFloat(), currentY, paints["redRight"]!!)
                currentY += 24f

                canvas.drawText(labelNet, 36f, currentY, paints["bold"]!!)
                canvas.drawText(balanceText, (pageWidth - 36).toFloat(), currentY, balanceRightPaint)
                currentY += 28f

                canvas.drawText("$labelStatus $statusVal", 36f, currentY, paints["sub"]!!)
            }
        } else {
            // Detailed Itemized Table with ample line-height and cell breathing room
            val colDate = if (isArabic) "التاريخ والوقت" else "DATE & TIME"
            val colType = if (isArabic) "نوع المعاملة" else "TYPE"
            val colDesc = if (isArabic) "البيان والملاحظات" else "DESCRIPTION / NOTE"
            val colAmt = if (isArabic) "المبلغ" else "AMOUNT"

            fun drawTableHeader(y: Float) {
                val headerRect = RectF(36f, y - 16f, (pageWidth - 36).toFloat(), y + 18f)
                canvas.drawRoundRect(headerRect, 5f, 5f, paints["tableHeader"]!!)
                canvas.drawRoundRect(headerRect, 5f, 5f, paints["border"]!!)

                if (isArabic) {
                    // RTL columns: Date at right edge, then Type, then Desc, Amount at left edge
                    canvas.drawText(colDate, (pageWidth - 48).toFloat(), y + 5f, paints["boldRight"]!!)
                    canvas.drawText(colType, (pageWidth - 190).toFloat(), y + 5f, paints["boldRight"]!!)
                    canvas.drawText(colDesc, (pageWidth - 290).toFloat(), y + 5f, paints["boldRight"]!!)
                    canvas.drawText(colAmt, 48f, y + 5f, paints["bold"]!!)
                } else {
                    // LTR columns: Date at left edge, then Type, then Desc, Amount at right edge
                    canvas.drawText(colDate, 48f, y + 5f, paints["bold"]!!)
                    canvas.drawText(colType, 190f, y + 5f, paints["bold"]!!)
                    canvas.drawText(colDesc, 280f, y + 5f, paints["bold"]!!)
                    canvas.drawText(colAmt, (pageWidth - 48).toFloat(), y + 5f, paints["boldRight"]!!)
                }
            }

            drawTableHeader(currentY)
            currentY += 34f

            if (items.isEmpty()) {
                val emptyMsg = if (isArabic) "لا توجد معاملات مسجلة لهذا الحساب." else "No transactions recorded for this account."
                if (isArabic) {
                    canvas.drawText(emptyMsg, (pageWidth - 48).toFloat(), currentY, paints["subRight"]!!)
                } else {
                    canvas.drawText(emptyMsg, 48f, currentY, paints["sub"]!!)
                }
            } else {
                items.forEachIndexed { index, item ->
                    if (currentY > pageHeight - 75f) {
                        canvas.drawText(
                            if (isArabic) "صفحة $pageNumber • كشف حساب IOU" else "Page $pageNumber • IOU Ledger Statement",
                            if (isArabic) (pageWidth - 36).toFloat() else (pageWidth - 36).toFloat(),
                            (pageHeight - 20).toFloat(),
                            paints["subRight"]!!
                        )
                        document.finishPage(page)

                        pageNumber++
                        pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                        page = document.startPage(pageInfo)
                        canvas = page.canvas

                        currentY = 40f
                        canvas.drawLine(36f, 26f, (pageWidth - 36).toFloat(), 26f, paints["accentLine"]!!)
                        val contTitle = if (isArabic) "كشف حساب • ${person.name} (تابع)" else "IOU Statement • ${person.name} (Cont.)"
                        if (isArabic) {
                            canvas.drawText(contTitle, (pageWidth - 36).toFloat(), currentY, paints["boldRight"]!!)
                        } else {
                            canvas.drawText(contTitle, 36f, currentY, paints["bold"]!!)
                        }
                        currentY += 28f
                        drawTableHeader(currentY)
                        currentY += 34f
                    }

                    // Soft alternating zebra row
                    if (index % 2 == 1) {
                        val rowRect = RectF(36f, currentY - 14f, (pageWidth - 36).toFloat(), currentY + 18f)
                        canvas.drawRect(rowRect, paints["zebra"]!!)
                    }

                    val dateStr = fullDateFormat.format(Date(item.date))
                    val isDebt = item.isDebt == 1
                    val typeStr = if (isDebt) {
                        if (isArabic) "دين" else "Debt"
                    } else {
                        if (isArabic) "سداد / دفعة" else "Payment"
                    } + if (item.isRecurring) (if (isArabic) " (دوري)" else " (Recur)") else ""

                    val desc = if (!item.note.isNullOrBlank()) {
                        if (item.note.length > 36) item.note.take(33) + "..." else item.note
                    } else "-"

                    val itemCurrency = item.currencyCode?.let { CurrencyHelper.getOptionByCode(it) } ?: currency
                    val sign = if (isDebt) (if (item.amount < 0) "-" else "+") else "-"
                    val amountStr = "$sign${CurrencyHelper.formatAmount(abs(item.amount), itemCurrency)}"

                    if (isArabic) {
                        // RTL drawing
                        val typePaint = if (isDebt) paints["redRight"]!! else paints["greenRight"]!!
                        val amtPaint = if (isDebt) paints["red"]!! else paints["green"]!!

                        canvas.drawText(dateStr, (pageWidth - 48).toFloat(), currentY, paints["bodyRight"]!!)
                        canvas.drawText(typeStr, (pageWidth - 190).toFloat(), currentY, typePaint)
                        canvas.drawText(desc, (pageWidth - 290).toFloat(), currentY, paints["bodyRight"]!!)
                        canvas.drawText(amountStr, 48f, currentY, amtPaint)
                    } else {
                        // LTR drawing
                        val typePaint = if (isDebt) paints["red"]!! else paints["green"]!!
                        val amtPaint = if (isDebt) paints["redRight"]!! else paints["greenRight"]!!

                        canvas.drawText(dateStr, 48f, currentY, paints["body"]!!)
                        canvas.drawText(typeStr, 190f, currentY, typePaint)
                        canvas.drawText(desc, 280f, currentY, paints["body"]!!)
                        canvas.drawText(amountStr, (pageWidth - 48).toFloat(), currentY, amtPaint)
                    }

                    currentY += 18f
                    canvas.drawLine(36f, currentY, (pageWidth - 36).toFloat(), currentY, paints["border"]!!)
                    currentY += 18f
                }
            }
        }

        // Footer on last page
        val footerText = if (isArabic) "صفحة $pageNumber • تم الإصدار بواسطة تطبيق دفتر الحسابات IOU" else "Page $pageNumber • Generated by IOU Ledger"
        if (isArabic) {
            canvas.drawText(footerText, (pageWidth - 36).toFloat(), (pageHeight - 20).toFloat(), paints["subRight"]!!)
        } else {
            canvas.drawText(footerText, 36f, (pageHeight - 20).toFloat(), paints["sub"]!!)
        }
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
        val fileName = "IOU_Master_${modeStr}_${System.currentTimeMillis()}.pdf"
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
        canvas.drawLine(36f, 26f, (pageWidth - 36).toFloat(), 26f, paints["accentLine"]!!)

        val titleText = if (isArabic) "سجل الحسابات والمعاملات الشامل" else "IOU Master Debt Ledger Report"
        val subtitleText = if (isArabic) {
            "نوع التقرير: ${if (isDetailed) "تقرير تفصيلي شامل لجميع المعاملات" else "ملخص عام لجميع الحسابات والأرصدة"}"
        } else {
            "Report Type: ${if (isDetailed) "Detailed Full Transaction Ledger" else "Brief Accounts Summary"}"
        }
        val genText = if (isArabic) "تاريخ الإصدار: ${fullDateFormat.format(Date())}" else "Generated on: ${fullDateFormat.format(Date())}"

        if (isArabic) {
            canvas.drawText(titleText, (pageWidth - 36).toFloat(), 50f, paints["titleRight"]!!)
            canvas.drawText(subtitleText, (pageWidth - 36).toFloat(), 66f, paints["subRight"]!!)
            canvas.drawText(genText, (pageWidth - 36).toFloat(), 80f, paints["subRight"]!!)
        } else {
            canvas.drawText(titleText, 36f, 50f, paints["title"]!!)
            canvas.drawText(subtitleText, 36f, 66f, paints["sub"]!!)
            canvas.drawText(genText, 36f, 80f, paints["sub"]!!)
        }

        // Grand Totals Box
        var totalTheyOwe = 0.0
        var totalIOwe = 0.0
        summaries.forEach { s ->
            totalTheyOwe += s.theyOweMe
            totalIOwe += s.iOweThem
        }
        val netOverall = totalTheyOwe - totalIOwe

        val boxRect = RectF(36f, 94f, (pageWidth - 36).toFloat(), 162f)
        canvas.drawRoundRect(boxRect, 8f, 8f, paints["box"]!!)
        canvas.drawRoundRect(boxRect, 8f, 8f, paints["border"]!!)

        val accountsCountLabel = if (isArabic) "عدد الحسابات: ${summaries.size}" else "Total Accounts: ${summaries.size}"
        val theyOweLabel = if (isArabic) "إجمالي اللي ليك: +${CurrencyHelper.formatAmount(totalTheyOwe, currency)}" else "They Owe Total: +${CurrencyHelper.formatAmount(totalTheyOwe, currency)}"
        val youOweLabel = if (isArabic) "إجمالي اللي عليك: -${CurrencyHelper.formatAmount(totalIOwe, currency)}" else "You Owe Total: -${CurrencyHelper.formatAmount(totalIOwe, currency)}"
        val netSign = if (netOverall > 0) "+" else if (netOverall < 0) "-" else ""
        val netPaint = if (netOverall > 0) paints["green"]!! else if (netOverall < 0) paints["red"]!! else paints["bold"]!!
        val netRightPaint = if (netOverall > 0) paints["greenRight"]!! else if (netOverall < 0) paints["redRight"]!! else paints["boldRight"]!!
        val netBalanceLabel = if (isArabic) "صافي الرصيد العام: $netSign${CurrencyHelper.formatAmount(abs(netOverall), currency)}" else "Net Balance: $netSign${CurrencyHelper.formatAmount(abs(netOverall), currency)}"

        if (isArabic) {
            canvas.drawText(accountsCountLabel, (pageWidth - 52).toFloat(), 120f, paints["boldRight"]!!)
            canvas.drawText(theyOweLabel, (pageWidth - 52).toFloat(), 142f, paints["greenRight"]!!)
            canvas.drawText(youOweLabel, 52f, 120f, paints["red"]!!)
            canvas.drawText(netBalanceLabel, 52f, 142f, netPaint)
        } else {
            canvas.drawText(accountsCountLabel, 52f, 120f, paints["bold"]!!)
            canvas.drawText(theyOweLabel, 52f, 142f, paints["green"]!!)
            canvas.drawText(youOweLabel, (pageWidth - 52).toFloat(), 120f, paints["redRight"]!!)
            canvas.drawText(netBalanceLabel, (pageWidth - 52).toFloat(), 142f, netRightPaint)
        }

        var currentY = 186f

        val colName = if (isArabic) "الاسم" else "NAME / ACCOUNT"
        val colPhone = if (isArabic) "رقم التليفون" else "PHONE"
        val colTx = if (isArabic) "عدد المعاملات" else "TX COUNT"
        val colNet = if (isArabic) "صافي الحساب" else "NET BALANCE"

        if (!isDetailed) {
            fun drawBriefHeader(y: Float) {
                val headerRect = RectF(36f, y - 14f, (pageWidth - 36).toFloat(), y + 16f)
                canvas.drawRoundRect(headerRect, 5f, 5f, paints["tableHeader"]!!)
                canvas.drawRoundRect(headerRect, 5f, 5f, paints["border"]!!)

                if (isArabic) {
                    canvas.drawText(colName, (pageWidth - 48).toFloat(), y + 5f, paints["boldRight"]!!)
                    canvas.drawText(colPhone, (pageWidth - 190).toFloat(), y + 5f, paints["boldRight"]!!)
                    canvas.drawText(colTx, (pageWidth - 300).toFloat(), y + 5f, paints["boldRight"]!!)
                    canvas.drawText(colNet, 48f, y + 5f, paints["bold"]!!)
                } else {
                    canvas.drawText(colName, 48f, y + 5f, paints["bold"]!!)
                    canvas.drawText(colPhone, 190f, y + 5f, paints["bold"]!!)
                    canvas.drawText(colTx, 300f, y + 5f, paints["bold"]!!)
                    canvas.drawText(colNet, (pageWidth - 48).toFloat(), y + 5f, paints["boldRight"]!!)
                }
            }

            drawBriefHeader(currentY)
            currentY += 34f

            summaries.forEachIndexed { index, summary ->
                if (currentY > pageHeight - 75f) {
                    canvas.drawText(
                        if (isArabic) "صفحة $pageNumber • تقرير الحسابات IOU" else "Page $pageNumber • IOU Master Report",
                        (pageWidth - 36).toFloat(),
                        (pageHeight - 20).toFloat(),
                        paints["subRight"]!!
                    )
                    document.finishPage(page)

                    pageNumber++
                    pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                    page = document.startPage(pageInfo)
                    canvas = page.canvas

                    currentY = 40f
                    canvas.drawLine(36f, 26f, (pageWidth - 36).toFloat(), 26f, paints["accentLine"]!!)
                    val contTitle = if (isArabic) "سجل الحسابات الشامل (تابع)" else "IOU Master Debt Report (Cont.)"
                    if (isArabic) {
                        canvas.drawText(contTitle, (pageWidth - 36).toFloat(), currentY, paints["boldRight"]!!)
                    } else {
                        canvas.drawText(contTitle, 36f, currentY, paints["bold"]!!)
                    }
                    currentY += 28f
                    drawBriefHeader(currentY)
                    currentY += 34f
                }

                if (index % 2 == 1) {
                    val rowRect = RectF(36f, currentY - 14f, (pageWidth - 36).toFloat(), currentY + 18f)
                    canvas.drawRect(rowRect, paints["zebra"]!!)
                }

                val name = if (summary.person.name.length > 24) summary.person.name.take(22) + ".." else summary.person.name
                val phone = summary.person.phone ?: "-"
                val txCount = "${summary.activeItems.size}"
                val netVal = summary.netBalance
                val pSign = if (netVal > 0) "+" else if (netVal < 0) "-" else ""
                val formattedBalance = "$pSign${CurrencyHelper.formatAmount(abs(netVal), currency)}"

                if (isArabic) {
                    val pPaint = if (netVal > 0) paints["green"]!! else if (netVal < 0) paints["red"]!! else paints["bold"]!!
                    canvas.drawText(name, (pageWidth - 48).toFloat(), currentY, paints["boldRight"]!!)
                    canvas.drawText(phone, (pageWidth - 190).toFloat(), currentY, paints["subRight"]!!)
                    canvas.drawText(txCount, (pageWidth - 300).toFloat(), currentY, paints["bodyRight"]!!)
                    canvas.drawText(formattedBalance, 48f, currentY, pPaint)
                } else {
                    val pPaint = if (netVal > 0) paints["greenRight"]!! else if (netVal < 0) paints["redRight"]!! else paints["boldRight"]!!
                    canvas.drawText(name, 48f, currentY, paints["bold"]!!)
                    canvas.drawText(phone, 190f, currentY, paints["sub"]!!)
                    canvas.drawText(txCount, 300f, currentY, paints["body"]!!)
                    canvas.drawText(formattedBalance, (pageWidth - 48).toFloat(), currentY, pPaint)
                }

                currentY += 18f
                canvas.drawLine(36f, currentY, (pageWidth - 36).toFloat(), currentY, paints["border"]!!)
                currentY += 18f
            }
        } else {
            // Detailed Master Mode: Each person with individual transactions
            summaries.forEach { summary ->
                if (currentY > pageHeight - 95f) {
                    canvas.drawText(
                        if (isArabic) "صفحة $pageNumber • تقرير الحسابات IOU" else "Page $pageNumber • IOU Master Report",
                        (pageWidth - 36).toFloat(),
                        (pageHeight - 20).toFloat(),
                        paints["subRight"]!!
                    )
                    document.finishPage(page)

                    pageNumber++
                    pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                    page = document.startPage(pageInfo)
                    canvas = page.canvas
                    currentY = 40f
                    canvas.drawLine(36f, 26f, (pageWidth - 36).toFloat(), 26f, paints["accentLine"]!!)
                }

                val contactNet = summary.netBalance
                val netStr = if (contactNet > 0) "+${CurrencyHelper.formatAmount(contactNet, currency)}" else if (contactNet < 0) "-${CurrencyHelper.formatAmount(abs(contactNet), currency)}" else (if (isArabic) "خالص ومسدد" else "Settled")
                val netColor = if (contactNet > 0) paints["greenRight"]!! else if (contactNet < 0) paints["redRight"]!! else paints["boldRight"]!!
                val netLeftColor = if (contactNet > 0) paints["green"]!! else if (contactNet < 0) paints["red"]!! else paints["bold"]!!

                val contactBoxRect = RectF(36f, currentY, (pageWidth - 36).toFloat(), currentY + 30f)
                canvas.drawRoundRect(contactBoxRect, 5f, 5f, paints["box"]!!)
                canvas.drawRoundRect(contactBoxRect, 5f, 5f, paints["border"]!!)

                val cLabel = if (isArabic) "الاسم: ${summary.person.name} (${summary.person.phone ?: "بدون هاتف"})" else "Account: ${summary.person.name} (${summary.person.phone ?: "No phone"})"
                val nLabel = if (isArabic) "الرصيد: $netStr" else "Net: $netStr"

                if (isArabic) {
                    canvas.drawText(cLabel, (pageWidth - 48).toFloat(), currentY + 19f, paints["boldRight"]!!)
                    canvas.drawText(nLabel, 48f, currentY + 19f, netLeftColor)
                } else {
                    canvas.drawText(cLabel, 48f, currentY + 19f, paints["bold"]!!)
                    canvas.drawText(nLabel, (pageWidth - 48).toFloat(), currentY + 19f, netColor)
                }
                currentY += 40f

                val colDate = if (isArabic) "التاريخ والوقت" else "DATE & TIME"
                val colType = if (isArabic) "نوع المعاملة" else "TYPE"
                val colDesc = if (isArabic) "البيان والملاحظات" else "NOTE / DESCRIPTION"
                val colAmt = if (isArabic) "المبلغ" else "AMOUNT"

                if (isArabic) {
                    canvas.drawText(colDate, (pageWidth - 48).toFloat(), currentY, paints["subRight"]!!)
                    canvas.drawText(colType, (pageWidth - 180).toFloat(), currentY, paints["subRight"]!!)
                    canvas.drawText(colDesc, (pageWidth - 280).toFloat(), currentY, paints["subRight"]!!)
                    canvas.drawText(colAmt, 48f, currentY, paints["sub"]!!)
                } else {
                    canvas.drawText(colDate, 48f, currentY, paints["sub"]!!)
                    canvas.drawText(colType, 180f, currentY, paints["sub"]!!)
                    canvas.drawText(colDesc, 265f, currentY, paints["sub"]!!)
                    canvas.drawText(colAmt, (pageWidth - 48).toFloat(), currentY, paints["subRight"]!!)
                }
                currentY += 8f
                canvas.drawLine(36f, currentY, (pageWidth - 36).toFloat(), currentY, paints["border"]!!)
                currentY += 16f

                if (summary.activeItems.isEmpty()) {
                    val noTx = if (isArabic) "لا توجد معاملات مسجلة." else "No transactions recorded."
                    if (isArabic) {
                        canvas.drawText(noTx, (pageWidth - 48).toFloat(), currentY, paints["subRight"]!!)
                    } else {
                        canvas.drawText(noTx, 48f, currentY, paints["sub"]!!)
                    }
                    currentY += 18f
                } else {
                    summary.activeItems.forEachIndexed { itemIdx, item ->
                        if (currentY > pageHeight - 65f) {
                            canvas.drawText(
                                if (isArabic) "صفحة $pageNumber • تقرير الحسابات IOU" else "Page $pageNumber • IOU Master Report",
                                (pageWidth - 36).toFloat(),
                                (pageHeight - 20).toFloat(),
                                paints["subRight"]!!
                            )
                            document.finishPage(page)

                            pageNumber++
                            pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                            page = document.startPage(pageInfo)
                            canvas = page.canvas
                            currentY = 40f
                            canvas.drawLine(36f, 26f, (pageWidth - 36).toFloat(), 26f, paints["accentLine"]!!)

                            val contTitle = if (isArabic) "الاسم: ${summary.person.name} (تابع)" else "Account: ${summary.person.name} (Cont.)"
                            if (isArabic) {
                                canvas.drawText(contTitle, (pageWidth - 48).toFloat(), currentY, paints["boldRight"]!!)
                                currentY += 18f
                                canvas.drawText(colDate, (pageWidth - 48).toFloat(), currentY, paints["subRight"]!!)
                                canvas.drawText(colType, (pageWidth - 180).toFloat(), currentY, paints["subRight"]!!)
                                canvas.drawText(colDesc, (pageWidth - 280).toFloat(), currentY, paints["subRight"]!!)
                                canvas.drawText(colAmt, 48f, currentY, paints["sub"]!!)
                            } else {
                                canvas.drawText(contTitle, 48f, currentY, paints["bold"]!!)
                                currentY += 18f
                                canvas.drawText(colDate, 48f, currentY, paints["sub"]!!)
                                canvas.drawText(colType, 180f, currentY, paints["sub"]!!)
                                canvas.drawText(colDesc, 265f, currentY, paints["sub"]!!)
                                canvas.drawText(colAmt, (pageWidth - 48).toFloat(), currentY, paints["subRight"]!!)
                            }
                            currentY += 8f
                            canvas.drawLine(36f, currentY, (pageWidth - 36).toFloat(), currentY, paints["border"]!!)
                            currentY += 16f
                        }

                        if (itemIdx % 2 == 1) {
                            val rowRect = RectF(36f, currentY - 14f, (pageWidth - 36).toFloat(), currentY + 17f)
                            canvas.drawRect(rowRect, paints["zebra"]!!)
                        }

                        val dateStr = fullDateFormat.format(Date(item.date))
                        val isDebt = item.isDebt == 1
                        val typeStr = if (isDebt) {
                            if (isArabic) "دين" else "Debt"
                        } else {
                            if (isArabic) "سداد / دفعة" else "Payment"
                        } + if (item.isRecurring) (if (isArabic) " (دوري)" else " (Recur)") else ""

                        val desc = if (!item.note.isNullOrBlank()) {
                            if (item.note.length > 36) item.note.take(33) + "..." else item.note
                        } else "-"
                        val itemCurrency = item.currencyCode?.let { CurrencyHelper.getOptionByCode(it) } ?: currency
                        val sign = if (isDebt) (if (item.amount < 0) "-" else "+") else "-"
                        val amountStr = "$sign${CurrencyHelper.formatAmount(abs(item.amount), itemCurrency)}"

                        if (isArabic) {
                            val typePaint = if (isDebt) paints["redRight"]!! else paints["greenRight"]!!
                            val amtPaint = if (isDebt) paints["red"]!! else paints["green"]!!

                            canvas.drawText(dateStr, (pageWidth - 48).toFloat(), currentY, paints["bodyRight"]!!)
                            canvas.drawText(typeStr, (pageWidth - 180).toFloat(), currentY, typePaint)
                            canvas.drawText(desc, (pageWidth - 280).toFloat(), currentY, paints["bodyRight"]!!)
                            canvas.drawText(amountStr, 48f, currentY, amtPaint)
                        } else {
                            val typePaint = if (isDebt) paints["red"]!! else paints["green"]!!
                            val amtPaint = if (isDebt) paints["redRight"]!! else paints["greenRight"]!!

                            canvas.drawText(dateStr, 48f, currentY, paints["body"]!!)
                            canvas.drawText(typeStr, 180f, currentY, typePaint)
                            canvas.drawText(desc, 265f, currentY, paints["body"]!!)
                            canvas.drawText(amountStr, (pageWidth - 48).toFloat(), currentY, amtPaint)
                        }

                        currentY += 17f
                        canvas.drawLine(36f, currentY, (pageWidth - 36).toFloat(), currentY, paints["border"]!!)
                        currentY += 17f
                    }
                }
                currentY += 20f
            }
        }

        val footerText = if (isArabic) "صفحة $pageNumber • تم الإصدار بواسطة تطبيق دفتر الحسابات IOU" else "Page $pageNumber • Generated by IOU Master Ledger"
        if (isArabic) {
            canvas.drawText(footerText, (pageWidth - 36).toFloat(), (pageHeight - 20).toFloat(), paints["subRight"]!!)
        } else {
            canvas.drawText(footerText, 36f, (pageHeight - 20).toFloat(), paints["sub"]!!)
        }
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
