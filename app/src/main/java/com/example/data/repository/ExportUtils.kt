package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.model.*
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

object ExportUtils {

    // Function to generate and trigger sharing of a CSV file for any typed list
    fun exportToCsv(context: Context, filename: String, headers: String, rows: List<String>) {
        try {
            val file = File(context.cacheDir, filename)
            val fos = FileOutputStream(file)
            fos.write(("\uFEFF" + headers + "\n").toByteArray(Charsets.UTF_8)) // BOM for Excel UTF-8 compliance
            for (row in rows) {
                fos.write((row + "\n").toByteArray(Charsets.UTF_8))
            }
            fos.close()
            shareFile(context, file, "text/csv")
        } catch (e: Exception) {
            Toast.makeText(context, "Erro ao exportar CSV: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    // Function to generate a beautiful styled PDF report
    fun exportReportToPdf(
        context: Context,
        filename: String,
        title: String,
        subTitle: String,
        headers: List<String>,
        columnWidths: List<Float>,
        rows: List<List<String>>
    ) {
        val pdfDocument = PdfDocument()
        val pageWidth = 595 // A4 standard width in px
        val pageHeight = 842 // A4 standard height in px
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas
        val paint = Paint()

        // Draw header
        paint.color = Color.rgb(0, 80, 158) // Deep Blue primary theme
        paint.textSize = 22f
        paint.isFakeBoldText = true
        canvas.drawText(title, 35f, 55f, paint)

        paint.textSize = 11f
        paint.color = Color.GRAY
        paint.isFakeBoldText = false
        canvas.drawText("$subTitle • Emitido em ${SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Date())}", 35f, 75f, paint)

        // Golden Accent Line (Amarelo)
        paint.color = Color.rgb(245, 176, 39) // Golden Yellow
        paint.strokeWidth = 3f
        canvas.drawLine(35f, 85f, (pageWidth - 35).toFloat(), 85f, paint)

        // Draw Table Header
        var y = 120f
        paint.color = Color.rgb(0, 80, 158)
        paint.isFakeBoldText = true
        paint.textSize = 10f

        var x = 35f
        for (i in headers.indices) {
            canvas.drawText(headers[i], x, y, paint)
            x += columnWidths[i]
        }

        // Draw thin division line
        paint.color = Color.rgb(220, 220, 220)
        paint.strokeWidth = 1f
        canvas.drawLine(35f, y + 8, (pageWidth - 35).toFloat(), y + 8, paint)
        y += 25f

        // Draw Records
        paint.color = Color.BLACK
        paint.isFakeBoldText = false
        paint.textSize = 9f

        for (row in rows) {
            if (y > pageHeight - 50) {
                // simple break if exceeds page limit
                canvas.drawText("... (Excedeu o limite da página, consulte o Excel completo) ...", 35f, y, paint)
                break
            }
            x = 35f
            for (i in row.indices) {
                val text = if (row[i].length > 25) row[i].substring(0, 22) + "..." else row[i]
                canvas.drawText(text, x, y, paint)
                x += columnWidths[i]
            }

            // small divider lane
            paint.color = Color.rgb(240, 240, 240)
            canvas.drawLine(35f, y + 5, (pageWidth - 35).toFloat(), y + 5, paint)
            y += 20f
            paint.color = Color.BLACK
        }

        pdfDocument.finishPage(page)

        try {
            val file = File(context.cacheDir, filename)
            val fos = FileOutputStream(file)
            pdfDocument.writeTo(fos)
            fos.close()
            shareFile(context, file, "application/pdf")
        } catch (e: Exception) {
            Toast.makeText(context, "Erro ao expor PDF: ${e.message}", Toast.LENGTH_LONG).show()
        } finally {
            pdfDocument.close()
        }
    }

    private fun shareFile(context: Context, file: File, mimeType: String) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Relatório BIGPÃO - Exportação")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Compartilhar Relatório"))
    }
}
