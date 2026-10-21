package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.PersonEntity
import com.example.data.model.PersonSummary
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object PdfReportGenerator {

    fun generateAndShareReport(
        context: Context,
        person: PersonEntity,
        summary: PersonSummary,
        currency: CurrencyOption
    ) {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 size in points
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val paint = Paint().apply { isAntiAlias = true }
        val titlePaint = Paint().apply {
            isAntiAlias = true
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = Color.rgb(26, 86, 179)
        }
        val headerPaint = Paint().apply {
            isAntiAlias = true
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = Color.DKGRAY
        }
        val bodyPaint = Paint().apply {
            isAntiAlias = true
            textSize = 10f
            color = Color.BLACK
        }
        val greenPaint = Paint().apply {
            isAntiAlias = true
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = Color.rgb(22, 163, 74)
        }
        val redPaint = Paint().apply {
            isAntiAlias = true
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = Color.rgb(220, 38, 38)
        }
        val linePaint = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 1f
        }

        var y = 50f

        // Document Title
        canvas.drawText("IOU Account Statement", 40f, y, titlePaint)
        y += 24f

        val dateFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
        val generatedDate = dateFormat.format(Date())
        bodyPaint.color = Color.GRAY
        canvas.drawText("Generated on: $generatedDate", 40f, y, bodyPaint)
        y += 20f

        canvas.drawLine(40f, y, 555f, y, linePaint)
        y += 25f

        // Contact info box
        bodyPaint.color = Color.BLACK
        bodyPaint.textSize = 12f
        bodyPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("Contact: ${person.name}", 40f, y, bodyPaint)
        if (!person.phone.isNullOrBlank()) {
            bodyPaint.textSize = 10f
            bodyPaint.typeface = Typeface.DEFAULT
            bodyPaint.color = Color.DKGRAY
            canvas.drawText("Phone: ${person.phone}", 320f, y, bodyPaint)
        }
        y += 22f

        // Summary Net Balance Box
        paint.color = Color.rgb(241, 245, 249)
        canvas.drawRoundRect(40f, y, 555f, y + 45f, 8f, 8f, paint)

        val net = summary.netBalance
        val netStr = when {
            net > 0 -> "They Owe You: +${CurrencyHelper.formatAmount(net, currency)}"
            net < 0 -> "You Owe Them: -${CurrencyHelper.formatAmount(abs(net), currency)}"
            else -> "Net Balance: All Settled (0.00)"
        }
        val netPaint = when {
            net > 0 -> greenPaint
            net < 0 -> redPaint
            else -> bodyPaint
        }
        netPaint.textSize = 13f
        canvas.drawText(netStr, 56f, y + 28f, netPaint)
        y += 65f

        // Table Header
        paint.color = Color.rgb(226, 232, 240)
        canvas.drawRect(40f, y, 555f, y + 24f, paint)
        canvas.drawText("Date", 50f, y + 16f, headerPaint)
        canvas.drawText("Description", 150f, y + 16f, headerPaint)
        canvas.drawText("Type", 360f, y + 16f, headerPaint)
        canvas.drawText("Amount", 460f, y + 16f, headerPaint)
        y += 32f

        // Items
        val itemDateFmt = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        bodyPaint.textSize = 10f
        bodyPaint.typeface = Typeface.DEFAULT
        bodyPaint.color = Color.BLACK

        val items = summary.items.sortedBy { it.date }
        for (item in items) {
            if (y > 780f) {
                // simple break if too long
                canvas.drawText("... and more transactions", 50f, y, bodyPaint)
                break
            }

            val dStr = itemDateFmt.format(Date(item.date))
            val isDebt = item.isDebt == 1
            val isPositive = item.amount > 0
            val isSettlement = item.note?.contains("Settlement", ignoreCase = true) == true

            val typeStr = when {
                isSettlement -> "Settlement"
                !isDebt -> "Payment"
                isPositive -> "They Owe"
                else -> "I Owe"
            }

            val amtStr = CurrencyHelper.formatAmount(abs(item.amount), currency)
            val amtPaint = if (isPositive) greenPaint else redPaint
            amtPaint.textSize = 10f

            canvas.drawText(dStr, 50f, y, bodyPaint)
            val noteDisplay = (item.note ?: "No note").take(32)
            canvas.drawText(noteDisplay, 150f, y, bodyPaint)
            canvas.drawText(typeStr, 360f, y, bodyPaint)
            canvas.drawText(amtStr, 460f, y, amtPaint)

            y += 18f
            canvas.drawLine(40f, y - 4f, 555f, y - 4f, linePaint)
        }

        document.finishPage(page)

        // Write to file and share
        try {
            val cleanName = person.name.replace("\\s+".toRegex(), "_")
            val pdfFile = File(context.cacheDir, "IOU_Statement_${cleanName}.pdf")
            val fos = FileOutputStream(pdfFile)
            document.writeTo(fos)
            document.close()
            fos.close()

            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, "IOU Statement - ${person.name}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share Statement PDF"))
        } catch (e: Exception) {
            e.printStackTrace()
            document.close()
        }
    }
}
