package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

/**
 * Generates real Android PDF documents (Volunteer Certificates & Admin Audit Reports)
 * and CSV exports saved in app cache and shared cleanly via Intent.
 */
object PdfAndCsvExporter {

    fun generateVolunteerCertificatePdf(
        context: Context,
        volunteerName: String,
        volunteerCode: String,
        hoursLogged: Long,
        badgeTier: String,
        orgName: String = "NGO Connect India"
    ): Result<File> = runCatching {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val borderPaint = Paint().apply {
            color = Color.rgb(27, 122, 67)
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        canvas.drawRect(32f, 32f, 563f, 810f, borderPaint)

        val titlePaint = Paint().apply {
            color = Color.rgb(27, 122, 67)
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val bodyPaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 15f
            textAlign = Paint.Align.CENTER
        }
        val namePaint = Paint().apply {
            color = Color.BLACK
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        canvas.drawText("NGO CONNECT INDIA", 297f, 120f, titlePaint)
        canvas.drawText("CERTIFICATE OF SOCIAL SERVICE", 297f, 165f, titlePaint)
        canvas.drawText("This proudly certifies that", 297f, 240f, bodyPaint)
        canvas.drawText(volunteerName.ifBlank { "Verified Volunteer" }, 297f, 290f, namePaint)
        canvas.drawText("Volunteer ID: $volunteerCode", 297f, 330f, bodyPaint)
        canvas.drawText("has dedicated $hoursLogged verified service hours", 297f, 385f, bodyPaint)
        canvas.drawText("achieving $badgeTier Volunteer Recognition Tier", 297f, 415f, bodyPaint)
        canvas.drawText("with $orgName", 297f, 455f, bodyPaint)
        canvas.drawText("Verification Code: QR-$volunteerCode-$hoursLogged", 297f, 560f, bodyPaint)
        canvas.drawText("Issued digitally by NGO Connect India Platform", 297f, 720f, bodyPaint)

        doc.finishPage(page)

        val outFile = File(context.cacheDir, "Volunteer_Certificate_${volunteerCode.replace(" ", "_")}.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        outFile
    }

    fun generateAdminSummaryPdf(
        context: Context,
        title: String,
        lines: List<String>
    ): Result<File> = runCatching {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val headerPaint = Paint().apply {
            color = Color.rgb(27, 122, 67)
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val linePaint = Paint().apply {
            color = Color.BLACK
            textSize = 12f
        }

        canvas.drawText(title, 40f, 64f, headerPaint)
        var y = 100f
        lines.take(36).forEach { line ->
            canvas.drawText(line.take(86), 40f, y, linePaint)
            y += 19f
        }
        doc.finishPage(page)

        val outFile = File(context.cacheDir, "NGO_Connect_Admin_Report_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        outFile
    }

    fun shareTextReport(context: Context, subject: String, textBody: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, textBody)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, subject))
    }
}
