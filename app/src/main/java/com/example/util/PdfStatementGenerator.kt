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
    private val dateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
    private val shortDateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    private fun createPaints(): Map<String, Paint> {
        val titlePaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subPaint = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 10f
            isAntiAlias = true
        }
        val boldPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val greenPaint = Paint().apply {
            color = Color.rgb(22, 163, 74)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val redPaint = Paint().apply {
            color = Color.rgb(220, 38, 38)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val boldRightPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        val subRightPaint = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        val greenRightPaint = Paint().apply {
            color = Color.rgb(22, 163, 74)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        val redRightPaint = Paint().apply {
            color = Color.rgb(220, 38, 38)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        val borderPaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            strokeWidth = 1f
            style = Paint.Style.STROKE
        }
        val boxPaint = Paint().apply {
            color = Color.rgb(241, 245, 249)
            style = Paint.Style.FILL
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
            "box" to boxPaint
        )
    }

    fun generateContactStatementPdf(
        context: Context,
        person: PersonEntity,
        items: List<DebtPaybackEntity>,
        currency: CurrencyOption,
        isDetailed: Boolean = true
    ): File {
        val pdfDir = File(context.cacheDir, "pdfs")
        if (!pdfDir.exists()) pdfDir.mkdirs()

        val safeContactName = person.name.replace("[^a-zA-Z0-9]".toRegex(), "_")
        val modeStr = if (isDetailed) "Detailed" else "Brief"
        val fileName = "IOU_${modeStr}_${safeContactName}_${System.currentTimeMillis()}.pdf"
        val pdfFile = File(pdfDir, fileName)

        val pageWidth = 595
        val pageHeight = 842
        val document = PdfDocument()
        val paints = createPaints()

        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = document.startPage(pageInfo)
        var canvas = page.canvas

        // Header on page 1
        canvas.drawText("IOU Personal Ledger Statement", 40f, 45f, paints["title"]!!)
        canvas.drawText("Statement Type: ${if (isDetailed) "Detailed Transaction Ledger" else "Brief Summary"}", 40f, 60f, paints["sub"]!!)
        canvas.drawText("Generated on: ${dateFormat.format(Date())}", 40f, 72f, paints["sub"]!!)

        // Contact info box
        val boxRect = RectF(40f, 85f, (pageWidth - 40).toFloat(), 145f)
        canvas.drawRoundRect(boxRect, 8f, 8f, paints["box"]!!)
        canvas.drawRoundRect(boxRect, 8f, 8f, paints["border"]!!)

        canvas.drawText("Contact: ${person.name}", 56f, 108f, paints["bold"]!!)
        canvas.drawText("Phone: ${person.phone ?: "None"}", 56f, 126f, paints["sub"]!!)

        val summary = PersonSummary(person = person, items = items)
        val net = summary.netBalance
        val balanceText = if (net > 0) {
            "They Owe You: +${CurrencyHelper.formatAmount(net, currency)}"
        } else if (net < 0) {
            "You Owe Them: -${CurrencyHelper.formatAmount(abs(net), currency)}"
        } else {
            "Settled (0.00 ${currency.symbol})"
        }
        val balancePaint = if (net > 0) paints["green"]!! else if (net < 0) paints["red"]!! else paints["bold"]!!
        canvas.drawText(balanceText, 320f, 108f, balancePaint)
        canvas.drawText("Total Transactions: ${items.size}", 320f, 126f, paints["sub"]!!)

        var currentY = 170f

        if (!isDetailed) {
            // Brief Summary
            canvas.drawText("BALANCE BREAKDOWN", 40f, currentY, paints["bold"]!!)
            currentY += 14f
            canvas.drawLine(40f, currentY, (pageWidth - 40).toFloat(), currentY, paints["border"]!!)
            currentY += 22f

            canvas.drawText("Total Amount Owed To You:", 40f, currentY, paints["body"]!!)
            canvas.drawText("+${CurrencyHelper.formatAmount(summary.theyOweMe, currency)}", (pageWidth - 40).toFloat(), currentY, paints["greenRight"]!!)
            currentY += 20f

            canvas.drawText("Total Amount You Owe:", 40f, currentY, paints["body"]!!)
            canvas.drawText("-${CurrencyHelper.formatAmount(summary.iOweThem, currency)}", (pageWidth - 40).toFloat(), currentY, paints["redRight"]!!)
            currentY += 20f

            canvas.drawText("Current Net Balance:", 40f, currentY, paints["bold"]!!)
            val balanceRightPaint = if (net > 0) paints["greenRight"]!! else if (net < 0) paints["redRight"]!! else paints["boldRight"]!!
            canvas.drawText(balanceText, (pageWidth - 40).toFloat(), currentY, balanceRightPaint)
            currentY += 26f

            canvas.drawText("Status: ${if (net == 0.0) "Fully Settled" else "Pending Clear"}", 40f, currentY, paints["sub"]!!)
        } else {
            // Detailed itemized table across pages
            canvas.drawText("DATE & TIME", 40f, currentY, paints["bold"]!!)
            canvas.drawText("TYPE", 175f, currentY, paints["bold"]!!)
            canvas.drawText("DESCRIPTION / NOTE", 230f, currentY, paints["bold"]!!)
            canvas.drawText("AMOUNT", (pageWidth - 40).toFloat(), currentY, paints["boldRight"]!!)

            currentY += 8f
            canvas.drawLine(40f, currentY, (pageWidth - 40).toFloat(), currentY, paints["border"]!!)
            currentY += 18f

            if (items.isEmpty()) {
                canvas.drawText("No transactions recorded for this contact.", 40f, currentY, paints["sub"]!!)
            } else {
                items.forEach { item ->
                    if (currentY > pageHeight - 50f) {
                        // Finish current page and start next page
                        canvas.drawText("Page $pageNumber", (pageWidth - 40).toFloat(), (pageHeight - 20).toFloat(), paints["subRight"]!!)
                        document.finishPage(page)

                        pageNumber++
                        pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                        page = document.startPage(pageInfo)
                        canvas = page.canvas

                        currentY = 45f
                        canvas.drawText("IOU Statement • ${person.name} (Cont.)", 40f, currentY, paints["bold"]!!)
                        currentY += 20f
                        canvas.drawText("DATE & TIME", 40f, currentY, paints["bold"]!!)
                        canvas.drawText("TYPE", 175f, currentY, paints["bold"]!!)
                        canvas.drawText("DESCRIPTION / NOTE", 230f, currentY, paints["bold"]!!)
                        canvas.drawText("AMOUNT", (pageWidth - 40).toFloat(), currentY, paints["boldRight"]!!)
                        currentY += 8f
                        canvas.drawLine(40f, currentY, (pageWidth - 40).toFloat(), currentY, paints["border"]!!)
                        currentY += 18f
                    }

                    val dateStr = dateFormat.format(Date(item.date))
                    val isDebt = item.isDebt == 1
                    val typeStr = if (isDebt) "Debt" else "Payment"
                    val typePaint = if (isDebt) paints["red"]!! else paints["green"]!!
                    val desc = if (!item.note.isNullOrBlank()) {
                        if (item.note.length > 32) item.note.take(29) + "..." else item.note
                    } else "-"

                    val itemCurrency = item.currencyCode?.let { CurrencyHelper.getOptionByCode(it) } ?: currency

                    canvas.drawText(dateStr, 40f, currentY, paints["body"]!!)
                    canvas.drawText(typeStr, 175f, currentY, typePaint)
                    canvas.drawText(desc, 230f, currentY, paints["body"]!!)
                    val sign = if (isDebt) (if (item.amount < 0) "-" else "+") else "-"
                    canvas.drawText("$sign${CurrencyHelper.formatAmount(abs(item.amount), itemCurrency)}", (pageWidth - 40).toFloat(), currentY, paints["boldRight"]!!)

                    currentY += 14f
                    canvas.drawLine(40f, currentY, (pageWidth - 40).toFloat(), currentY, paints["border"]!!)
                    currentY += 14f
                }
            }
        }

        // Footer on last page
        canvas.drawText("Page $pageNumber • Generated by IOU Ledger", 40f, (pageHeight - 20).toFloat(), paints["sub"]!!)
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
        isDetailed: Boolean = true
    ): File {
        val pdfDir = File(context.cacheDir, "pdfs")
        if (!pdfDir.exists()) pdfDir.mkdirs()

        val modeStr = if (isDetailed) "Detailed" else "Brief"
        val fileName = "IOU_All_Contacts_${modeStr}_${System.currentTimeMillis()}.pdf"
        val pdfFile = File(pdfDir, fileName)

        val pageWidth = 595
        val pageHeight = 842
        val document = PdfDocument()
        val paints = createPaints()

        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = document.startPage(pageInfo)
        var canvas = page.canvas

        // Header
        canvas.drawText("IOU Master Debt Ledger Report", 40f, 45f, paints["title"]!!)
        canvas.drawText("Report Type: ${if (isDetailed) "Detailed Full Transaction Ledger" else "Brief Contact Summary"}", 40f, 60f, paints["sub"]!!)
        canvas.drawText("Generated on: ${dateFormat.format(Date())}", 40f, 72f, paints["sub"]!!)

        // Grand Totals Box
        var totalTheyOwe = 0.0
        var totalIOwe = 0.0
        summaries.forEach { s ->
            totalTheyOwe += s.theyOweMe
            totalIOwe += s.iOweThem
        }
        val netOverall = totalTheyOwe - totalIOwe

        val boxRect = RectF(40f, 85f, (pageWidth - 40).toFloat(), 145f)
        canvas.drawRoundRect(boxRect, 8f, 8f, paints["box"]!!)
        canvas.drawRoundRect(boxRect, 8f, 8f, paints["border"]!!)

        canvas.drawText("Total Contacts: ${summaries.size}", 56f, 108f, paints["bold"]!!)
        canvas.drawText("They Owe Total: +${CurrencyHelper.formatAmount(totalTheyOwe, currency)}", 56f, 126f, paints["green"]!!)
        canvas.drawText("You Owe Total: -${CurrencyHelper.formatAmount(totalIOwe, currency)}", 300f, 108f, paints["red"]!!)

        val netSign = if (netOverall > 0) "+" else if (netOverall < 0) "-" else ""
        val netPaint = if (netOverall > 0) paints["green"]!! else if (netOverall < 0) paints["red"]!! else paints["bold"]!!
        canvas.drawText("Net Balance: $netSign${CurrencyHelper.formatAmount(abs(netOverall), currency)}", 300f, 126f, netPaint)

        var currentY = 170f

        if (!isDetailed) {
            // Brief mode: Table of contacts with net balances
            canvas.drawText("CONTACT NAME", 40f, currentY, paints["bold"]!!)
            canvas.drawText("PHONE", 175f, currentY, paints["bold"]!!)
            canvas.drawText("TX COUNT", 295f, currentY, paints["bold"]!!)
            canvas.drawText("NET BALANCE", (pageWidth - 40).toFloat(), currentY, paints["boldRight"]!!)

            currentY += 8f
            canvas.drawLine(40f, currentY, (pageWidth - 40).toFloat(), currentY, paints["border"]!!)
            currentY += 18f

            summaries.forEach { summary ->
                if (currentY > pageHeight - 50f) {
                    canvas.drawText("Page $pageNumber", (pageWidth - 40).toFloat(), (pageHeight - 20).toFloat(), paints["subRight"]!!)
                    document.finishPage(page)

                    pageNumber++
                    pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                    page = document.startPage(pageInfo)
                    canvas = page.canvas

                    currentY = 45f
                    canvas.drawText("IOU Master Debt Report (Cont.)", 40f, currentY, paints["bold"]!!)
                    currentY += 20f
                    canvas.drawText("CONTACT NAME", 40f, currentY, paints["bold"]!!)
                    canvas.drawText("PHONE", 175f, currentY, paints["bold"]!!)
                    canvas.drawText("TX COUNT", 295f, currentY, paints["bold"]!!)
                    canvas.drawText("NET BALANCE", (pageWidth - 40).toFloat(), currentY, paints["boldRight"]!!)
                    currentY += 8f
                    canvas.drawLine(40f, currentY, (pageWidth - 40).toFloat(), currentY, paints["border"]!!)
                    currentY += 18f
                }

                val name = if (summary.person.name.length > 20) summary.person.name.take(18) + ".." else summary.person.name
                val phone = summary.person.phone ?: "-"
                val txCount = "${summary.activeItems.size}"
                val netVal = summary.netBalance
                val pSign = if (netVal > 0) "+" else if (netVal < 0) "-" else ""
                val pPaint = if (netVal > 0) paints["greenRight"]!! else if (netVal < 0) paints["redRight"]!! else paints["boldRight"]!!

                canvas.drawText(name, 40f, currentY, paints["bold"]!!)
                canvas.drawText(phone, 175f, currentY, paints["sub"]!!)
                canvas.drawText(txCount, 295f, currentY, paints["body"]!!)
                canvas.drawText("$pSign${CurrencyHelper.formatAmount(abs(netVal), currency)}", (pageWidth - 40).toFloat(), currentY, pPaint)

                currentY += 14f
                canvas.drawLine(40f, currentY, (pageWidth - 40).toFloat(), currentY, paints["border"]!!)
                currentY += 14f
            }
        } else {
            // Detailed Mode: Itemize each contact with their debts & partial payments
            summaries.forEach { summary ->
                if (currentY > pageHeight - 90f) {
                    canvas.drawText("Page $pageNumber", (pageWidth - 40).toFloat(), (pageHeight - 20).toFloat(), paints["subRight"]!!)
                    document.finishPage(page)

                    pageNumber++
                    pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                    page = document.startPage(pageInfo)
                    canvas = page.canvas
                    currentY = 45f
                }

                // Contact Section Header
                val contactNet = summary.netBalance
                val netStr = if (contactNet > 0) "+${CurrencyHelper.formatAmount(contactNet, currency)}" else if (contactNet < 0) "-${CurrencyHelper.formatAmount(abs(contactNet), currency)}" else "Settled"
                val netColor = if (contactNet > 0) paints["greenRight"]!! else if (contactNet < 0) paints["redRight"]!! else paints["boldRight"]!!

                val contactBoxRect = RectF(40f, currentY, (pageWidth - 40).toFloat(), currentY + 28f)
                canvas.drawRoundRect(contactBoxRect, 4f, 4f, paints["box"]!!)
                canvas.drawRoundRect(contactBoxRect, 4f, 4f, paints["border"]!!)

                canvas.drawText("Contact: ${summary.person.name} (${summary.person.phone ?: "No phone"})", 48f, currentY + 18f, paints["bold"]!!)
                canvas.drawText("Net: $netStr", (pageWidth - 48).toFloat(), currentY + 18f, netColor)
                currentY += 36f

                // Table sub-header
                canvas.drawText("DATE & TIME", 40f, currentY, paints["sub"]!!)
                canvas.drawText("TYPE", 175f, currentY, paints["sub"]!!)
                canvas.drawText("NOTE / DESCRIPTION", 230f, currentY, paints["sub"]!!)
                canvas.drawText("AMOUNT", (pageWidth - 40).toFloat(), currentY, paints["subRight"]!!)
                currentY += 6f
                canvas.drawLine(40f, currentY, (pageWidth - 40).toFloat(), currentY, paints["border"]!!)
                currentY += 14f

                if (summary.activeItems.isEmpty()) {
                    canvas.drawText("No transactions recorded.", 40f, currentY, paints["sub"]!!)
                    currentY += 16f
                } else {
                    summary.activeItems.forEach { item ->
                        if (currentY > pageHeight - 50f) {
                            canvas.drawText("Page $pageNumber", (pageWidth - 40).toFloat(), (pageHeight - 20).toFloat(), paints["subRight"]!!)
                            document.finishPage(page)

                            pageNumber++
                            pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                            page = document.startPage(pageInfo)
                            canvas = page.canvas
                            currentY = 45f

                            canvas.drawText("Contact: ${summary.person.name} (Cont.)", 40f, currentY, paints["bold"]!!)
                            currentY += 16f
                            canvas.drawText("DATE & TIME", 40f, currentY, paints["sub"]!!)
                            canvas.drawText("TYPE", 175f, currentY, paints["sub"]!!)
                            canvas.drawText("NOTE / DESCRIPTION", 230f, currentY, paints["sub"]!!)
                            canvas.drawText("AMOUNT", (pageWidth - 40).toFloat(), currentY, paints["subRight"]!!)
                            currentY += 6f
                            canvas.drawLine(40f, currentY, (pageWidth - 40).toFloat(), currentY, paints["border"]!!)
                            currentY += 14f
                        }

                        val dateStr = dateFormat.format(Date(item.date))
                        val isDebt = item.isDebt == 1
                        val typeStr = if (isDebt) "Debt" else "Payment"
                        val typePaint = if (isDebt) paints["red"]!! else paints["green"]!!
                        val desc = if (!item.note.isNullOrBlank()) {
                            if (item.note.length > 32) item.note.take(29) + "..." else item.note
                        } else "-"
                        val itemCurrency = item.currencyCode?.let { CurrencyHelper.getOptionByCode(it) } ?: currency

                        canvas.drawText(dateStr, 40f, currentY, paints["body"]!!)
                        canvas.drawText(typeStr, 175f, currentY, typePaint)
                        canvas.drawText(desc, 230f, currentY, paints["body"]!!)
                        val sign = if (isDebt) (if (item.amount < 0) "-" else "+") else "-"
                        canvas.drawText("$sign${CurrencyHelper.formatAmount(abs(item.amount), itemCurrency)}", (pageWidth - 40).toFloat(), currentY, paints["boldRight"]!!)

                        currentY += 14f
                        canvas.drawLine(40f, currentY, (pageWidth - 40).toFloat(), currentY, paints["border"]!!)
                        currentY += 14f
                    }
                }
                currentY += 12f
            }
        }

        // Footer on last page
        canvas.drawText("Page $pageNumber • Generated by IOU Master Ledger", 40f, (pageHeight - 20).toFloat(), paints["sub"]!!)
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
