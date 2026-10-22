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

        val pageWidth = 595 // A4 pt width
        val pageHeight = 842 // A4 pt height
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        drawContactPage(canvas, pageWidth, pageHeight, person, items, currency, isDetailed)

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
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        drawAllPeoplePage(canvas, pageWidth, pageHeight, summaries, currency, isDetailed)

        document.finishPage(page)
        FileOutputStream(pdfFile).use { out ->
            document.writeTo(out)
        }
        document.close()
        return pdfFile
    }

    private fun drawContactPage(
        canvas: Canvas,
        pageWidth: Int,
        pageHeight: Int,
        person: PersonEntity,
        items: List<DebtPaybackEntity>,
        currency: CurrencyOption,
        isDetailed: Boolean
    ) {
        val titlePaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 20f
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
            textSize = 11f
            isAntiAlias = true
        }

        val boldPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val greenPaint = Paint().apply {
            color = Color.rgb(22, 163, 74)
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val redPaint = Paint().apply {
            color = Color.rgb(220, 38, 38)
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val borderPaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            strokeWidth = 1f
            style = Paint.Style.STROKE
        }

        // Header
        canvas.drawText("IOU Personal Ledger Statement", 40f, 50f, titlePaint)
        canvas.drawText("Statement Type: ${if (isDetailed) "Detailed Transaction Ledger" else "Brief Balance Summary"}", 40f, 68f, subPaint)
        canvas.drawText("Generated on: ${dateFormat.format(Date())}", 40f, 82f, subPaint)

        // Contact Info Box
        val boxRect = RectF(40f, 98f, (pageWidth - 40).toFloat(), 158f)
        val boxPaint = Paint().apply {
            color = Color.rgb(241, 245, 249)
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(boxRect, 8f, 8f, boxPaint)
        canvas.drawRoundRect(boxRect, 8f, 8f, borderPaint)

        canvas.drawText("Contact Name: ${person.name}", 56f, 122f, boldPaint)
        canvas.drawText("Phone: ${person.phone ?: "Not specified"}", 56f, 142f, subPaint)

        // Net Balance Calculations
        val summary = PersonSummary(person = person, items = items)
        val net = summary.netBalance
        val balanceText = if (net > 0) {
            "They Owe You: +${CurrencyHelper.formatAmount(net, currency)}"
        } else if (net < 0) {
            "You Owe Them: -${CurrencyHelper.formatAmount(abs(net), currency)}"
        } else {
            "Settled (Balance: 0.00 ${currency.symbol})"
        }
        val balancePaint = if (net > 0) greenPaint else if (net < 0) redPaint else boldPaint
        canvas.drawText(balanceText, 320f, 122f, balancePaint)

        val totalTxCount = items.size
        canvas.drawText("Total Transactions: $totalTxCount", 320f, 142f, subPaint)

        var currentY = 185f

        if (!isDetailed) {
            // Brief Summary Mode
            canvas.drawText("BRIEF BALANCE BREAKDOWN", 40f, currentY, boldPaint)
            currentY += 16f
            canvas.drawLine(40f, currentY, (pageWidth - 40).toFloat(), currentY, borderPaint)
            currentY += 24f

            val totalOwed = summary.theyOweMe
            val totalOwing = summary.iOweThem

            canvas.drawText("Total Amount Owed To You:", 50f, currentY, bodyPaint)
            canvas.drawText(CurrencyHelper.formatAmount(totalOwed, currency), 450f, currentY, greenPaint)
            currentY += 22f

            canvas.drawText("Total Amount You Owe:", 50f, currentY, bodyPaint)
            canvas.drawText(CurrencyHelper.formatAmount(totalOwing, currency), 450f, currentY, redPaint)
            currentY += 22f

            canvas.drawText("Current Net Balance:", 50f, currentY, boldPaint)
            canvas.drawText(balanceText, 450f, currentY, balancePaint)
            currentY += 30f

            canvas.drawText("Status: ${if (net == 0.0) "Fully Settled" else "Pending Clear"}", 50f, currentY, subPaint)
        } else {
            // Detailed Mode: Table Header
            canvas.drawText("DATE", 50f, currentY, boldPaint)
            canvas.drawText("TYPE", 140f, currentY, boldPaint)
            canvas.drawText("DESCRIPTION / NOTE", 230f, currentY, boldPaint)
            canvas.drawText("AMOUNT", 460f, currentY, boldPaint)

            currentY += 8f
            canvas.drawLine(40f, currentY, (pageWidth - 40).toFloat(), currentY, borderPaint)
            currentY += 20f

            if (items.isEmpty()) {
                canvas.drawText("No transactions recorded for this contact.", 50f, currentY, subPaint)
            } else {
                items.forEach { item ->
                    if (currentY > pageHeight - 60f) return@forEach

                    val dateStr = shortDateFormat.format(Date(item.date))
                    val isDebt = item.isDebt == 1
                    val typeStr = if (isDebt) "Debt" else "Payment"
                    val typePaint = if (isDebt) redPaint else greenPaint
                    val desc = if (!item.note.isNullOrBlank()) {
                        if (item.note.length > 32) item.note.take(29) + "..." else item.note
                    } else "-"

                    val itemCurrency = item.currencyCode?.let { CurrencyHelper.getOptionByCode(it) } ?: currency

                    canvas.drawText(dateStr, 50f, currentY, bodyPaint)
                    canvas.drawText(typeStr, 140f, currentY, typePaint)
                    canvas.drawText(desc, 230f, currentY, bodyPaint)
                    val sign = if (isDebt) (if (item.amount < 0) "-" else "+") else "-"
                    canvas.drawText("$sign${CurrencyHelper.formatAmount(abs(item.amount), itemCurrency)}", 460f, currentY, boldPaint)

                    currentY += 16f
                    canvas.drawLine(40f, currentY, (pageWidth - 40).toFloat(), currentY, borderPaint)
                    currentY += 16f
                }
            }
        }

        // Footer
        val footerY = (pageHeight - 35).toFloat()
        canvas.drawLine(40f, footerY - 10f, (pageWidth - 40).toFloat(), footerY - 10f, borderPaint)
        canvas.drawText("Generated by IOU • Simple Personal Debt Ledger", 40f, footerY, subPaint)
    }

    private fun drawAllPeoplePage(
        canvas: Canvas,
        pageWidth: Int,
        pageHeight: Int,
        summaries: List<PersonSummary>,
        currency: CurrencyOption,
        isDetailed: Boolean
    ) {
        val titlePaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 20f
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
            textSize = 11f
            isAntiAlias = true
        }

        val boldPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val greenPaint = Paint().apply {
            color = Color.rgb(22, 163, 74)
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val redPaint = Paint().apply {
            color = Color.rgb(220, 38, 38)
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val borderPaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            strokeWidth = 1f
            style = Paint.Style.STROKE
        }

        canvas.drawText("IOU Master Debt Report", 40f, 50f, titlePaint)
        canvas.drawText("All Contacts • ${if (isDetailed) "Detailed Transaction Ledger" else "Brief Balance Summary"}", 40f, 68f, subPaint)
        canvas.drawText("Generated on: ${dateFormat.format(Date())}", 40f, 82f, subPaint)

        // Grand Totals Box
        var totalTheyOwe = 0.0
        var totalIOwe = 0.0
        summaries.forEach { s ->
            totalTheyOwe += s.theyOweMe
            totalIOwe += s.iOweThem
        }
        val netOverall = totalTheyOwe - totalIOwe

        val boxRect = RectF(40f, 98f, (pageWidth - 40).toFloat(), 158f)
        val boxPaint = Paint().apply {
            color = Color.rgb(241, 245, 249)
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(boxRect, 8f, 8f, boxPaint)
        canvas.drawRoundRect(boxRect, 8f, 8f, borderPaint)

        canvas.drawText("Total Contacts: ${summaries.size}", 56f, 122f, boldPaint)
        canvas.drawText("They Owe Total: +${CurrencyHelper.formatAmount(totalTheyOwe, currency)}", 56f, 142f, greenPaint)
        canvas.drawText("You Owe Total: -${CurrencyHelper.formatAmount(totalIOwe, currency)}", 300f, 122f, redPaint)

        val netSign = if (netOverall > 0) "+" else if (netOverall < 0) "-" else ""
        val netPaint = if (netOverall > 0) greenPaint else if (netOverall < 0) redPaint else boldPaint
        canvas.drawText("Net Balance: $netSign${CurrencyHelper.formatAmount(abs(netOverall), currency)}", 300f, 142f, netPaint)

        var currentY = 185f

        // Table Header
        canvas.drawText("CONTACT NAME", 50f, currentY, boldPaint)
        canvas.drawText("PHONE", 200f, currentY, boldPaint)
        canvas.drawText("TX COUNT", 330f, currentY, boldPaint)
        canvas.drawText("NET BALANCE", 440f, currentY, boldPaint)

        currentY += 8f
        canvas.drawLine(40f, currentY, (pageWidth - 40).toFloat(), currentY, borderPaint)
        currentY += 20f

        summaries.forEach { summary ->
            if (currentY > pageHeight - 60f) return@forEach

            val name = if (summary.person.name.length > 20) summary.person.name.take(18) + ".." else summary.person.name
            val phone = summary.person.phone ?: "-"
            val txCount = "${summary.activeItems.size}"
            val netVal = summary.netBalance
            val pSign = if (netVal > 0) "+" else if (netVal < 0) "-" else ""
            val pPaint = if (netVal > 0) greenPaint else if (netVal < 0) redPaint else bodyPaint

            canvas.drawText(name, 50f, currentY, boldPaint)
            canvas.drawText(phone, 200f, currentY, subPaint)
            canvas.drawText(txCount, 340f, currentY, bodyPaint)
            canvas.drawText("$pSign${CurrencyHelper.formatAmount(abs(netVal), currency)}", 440f, currentY, pPaint)

            currentY += 16f
            canvas.drawLine(40f, currentY, (pageWidth - 40).toFloat(), currentY, borderPaint)
            currentY += 16f
        }

        // Footer
        val footerY = (pageHeight - 35).toFloat()
        canvas.drawLine(40f, footerY - 10f, (pageWidth - 40).toFloat(), footerY - 10f, borderPaint)
        canvas.drawText("Generated by IOU • Master Ledger Summary", 40f, footerY, subPaint)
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
