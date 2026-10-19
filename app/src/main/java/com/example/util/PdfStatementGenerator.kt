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
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfStatementGenerator {
    private val dateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
    private val shortDateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    fun generateContactStatementPdf(
        context: Context,
        person: PersonEntity,
        items: List<DebtPaybackEntity>,
        currency: CurrencyOption
    ): File {
        val pdfDir = File(context.cacheDir, "pdfs")
        if (!pdfDir.exists()) pdfDir.mkdirs()

        val safeContactName = person.name.replace("[^a-zA-Z0-9]".toRegex(), "_")
        val fileName = "Debt_Statement_${safeContactName}_${System.currentTimeMillis()}.pdf"
        val pdfFile = File(pdfDir, fileName)

        val pageWidth = 595 // A4 standard pt width at 72dpi
        val pageHeight = 842 // A4 standard pt height at 72dpi
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.rgb(15, 23, 42) // Slate 900
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val subPaint = Paint().apply {
            color = Color.rgb(100, 116, 139) // Slate 500
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            isAntiAlias = true
        }

        val bodyPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            isAntiAlias = true
        }

        val boldPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val greenPaint = Paint().apply {
            color = Color.rgb(16, 185, 129) // Emerald
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val redPaint = Paint().apply {
            color = Color.rgb(239, 68, 68) // Coral red
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val bgPaint = Paint().apply {
            color = Color.rgb(241, 245, 249)
            style = Paint.Style.FILL
            isAntiAlias = true
        }

        val borderPaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            style = Paint.Style.STROKE
            strokeWidth = 1f
            isAntiAlias = true
        }

        var currentY = 40f

        // Header
        canvas.drawText("IOU STATEMENT & LEDGER", 40f, currentY, titlePaint)
        currentY += 16f
        canvas.drawText("Generated on: ${dateFormat.format(Date())}", 40f, currentY, subPaint)
        currentY += 28f

        // Contact info box
        val contactBox = RectF(40f, currentY, (pageWidth - 40).toFloat(), currentY + 65f)
        canvas.drawRoundRect(contactBox, 8f, 8f, bgPaint)
        canvas.drawRoundRect(contactBox, 8f, 8f, borderPaint)

        canvas.drawText("Contact: ${person.name}", 56f, currentY + 24f, boldPaint)
        val phoneStr = if (!person.phone.isNullOrBlank()) "Phone: ${person.phone}" else "Phone: N/A"
        canvas.drawText(phoneStr, 56f, currentY + 42f, subPaint)

        // Summary Calculations
        var net = 0.0
        items.forEach { item ->
            if (item.isDebt == 1) {
                net += item.amount
            } else {
                net -= item.amount
            }
        }

        val summaryText = if (net > 0) {
            "${person.name} owes: ${CurrencyHelper.formatAmount(net, currency)}"
        } else if (net < 0) {
            "You owe ${person.name}: ${CurrencyHelper.formatAmount(-net, currency)}"
        } else {
            "All debts are fully settled (0.00 ${currency.symbol})"
        }

        val sumPaint = if (net > 0) greenPaint else if (net < 0) redPaint else boldPaint
        canvas.drawText(summaryText, (pageWidth - 260).toFloat(), currentY + 34f, sumPaint)

        currentY += 85f

        // Table Header
        val thBg = RectF(40f, currentY, (pageWidth - 40).toFloat(), currentY + 22f)
        canvas.drawRect(thBg, bgPaint)
        canvas.drawRect(thBg, borderPaint)

        canvas.drawText("Date", 50f, currentY + 15f, boldPaint)
        canvas.drawText("Type", 140f, currentY + 15f, boldPaint)
        canvas.drawText("Note / Description", 230f, currentY + 15f, boldPaint)
        canvas.drawText("Amount", 480f, currentY + 15f, boldPaint)

        currentY += 32f

        if (items.isEmpty()) {
            canvas.drawText("No transactions recorded for this contact.", 50f, currentY, subPaint)
            currentY += 30f
        } else {
            items.forEach { item ->
                if (currentY > pageHeight - 80f) return@forEach

                val dateStr = shortDateFormat.format(Date(item.date))
                val isDebt = item.isDebt == 1
                val typeStr = if (isDebt) "Debt" else "Payment"
                val typePaint = if (isDebt) redPaint else greenPaint
                val desc = if (!item.note.isNullOrBlank()) {
                    if (item.note.length > 30) item.note.take(27) + "..." else item.note
                } else "-"

                canvas.drawText(dateStr, 50f, currentY, bodyPaint)
                canvas.drawText(typeStr, 140f, currentY, typePaint)
                canvas.drawText(desc, 230f, currentY, bodyPaint)
                val sign = if (isDebt) "+" else "-"
                canvas.drawText("$sign${CurrencyHelper.formatAmount(item.amount, currency)}", 480f, currentY, boldPaint)

                currentY += 18f
                canvas.drawLine(40f, currentY, (pageWidth - 40).toFloat(), currentY, borderPaint)
                currentY += 14f
            }
        }

        // Footer
        val footerY = (pageHeight - 35).toFloat()
        canvas.drawLine(40f, footerY - 10f, (pageWidth - 40).toFloat(), footerY - 10f, borderPaint)
        canvas.drawText("Generated by IOU • Confidential Personal Ledger", 40f, footerY, subPaint)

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
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Debt Statement"))
    }
}
