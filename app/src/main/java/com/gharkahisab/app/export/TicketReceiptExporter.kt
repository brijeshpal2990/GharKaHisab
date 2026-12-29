package com.gharkahisab.app.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.gharkahisab.app.data.db.ServiceEntity
import com.gharkahisab.app.data.db.SettledCycleEntity
import com.gharkahisab.app.domain.calc.BillingEngine
import com.gharkahisab.app.domain.model.CycleCalculation
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates crisp On-Demand perforated-ticket PDF & PNG statements clearly separating
 * Settled locked cycles (e.g. 1–23 Dec · SETTLED) and current Running cycle (e.g. 24–26 Dec · IN PROGRESS).
 * Zero smsto:, zero online APIs.
 */
object TicketReceiptExporter {
    fun generateQr(summary: String, size: Int = 260): Bitmap? = runCatching {
        val hints = mapOf(EncodeHintType.CHARACTER_SET to "UTF-8", EncodeHintType.MARGIN to 1)
        val matrix = QRCodeWriter().encode(summary, BarcodeFormat.QR_CODE, size, size, hints)
        Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            val dark = Color.parseColor("#151412")
            val light = Color.WHITE
            for (y in 0 until size) {
                for (x in 0 until size) {
                    setPixel(x, y, if (matrix.get(x, y)) dark else light)
                }
            }
        }
    }.getOrNull()

    private fun drawTicket(
        canvas: Canvas,
        width: Int,
        householdName: String,
        service: ServiceEntity,
        settledCycles: List<SettledCycleEntity>,
        runningCalc: CycleCalculation?
    ): Int {
        val pad = 42f
        var y = 48f
        canvas.drawColor(Color.parseColor("#FFFFFF"))

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#151412")
            textSize = 34f
            isFakeBoldText = true
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6C665D")
            textSize = 19f
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#151412")
            textSize = 20f
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#151412")
            textSize = 21f
            isFakeBoldText = true
        }
        val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.parseColor("#CFC9BE")
            pathEffect = DashPathEffect(floatArrayOf(10f, 8f), 0f)
        }

        // Header
        canvas.drawText("GharKaHisab", pad, y + 26f, titlePaint)
        val todayStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
        val tw = subPaint.measureText(todayStr)
        canvas.drawText(todayStr, width - pad - tw, y + 24f, subPaint)
        y += 50f
        canvas.drawText("$householdName  ·  ${service.name}${if (service.subtitle.isNotBlank()) " (${service.subtitle})" else ""}", pad, y + 18f, subPaint)
        y += 42f
        canvas.drawLine(pad, y, width - pad, y, dashPaint)
        y += 28f

        // Settled Locked Cycles (most recent up to 5)
        for (c in settledCycles.take(5)) {
            val boxH = if (c.rateSplitSummary.isNotBlank()) 120f else 94f
            val box = RectF(pad, y, width - pad, y + boxH)
            canvas.drawRoundRect(box, 18f, 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E6F3EC") })
            canvas.drawRoundRect(box, 18f, 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE; strokeWidth = 1.5f; color = Color.parseColor("#B6DEC4")
            })

            val okBold = Paint(boldPaint).apply { color = Color.parseColor("#1E784B") }
            val okSub = Paint(subPaint).apply { color = Color.parseColor("#285B40"); textSize = 17f }
            canvas.drawText("${c.startDate} → ${c.endDate}  ·  SETTLED", pad + 20f, y + 36f, okBold)
            val amtText = "₹${BillingEngine.fmtNum(c.amountPaid)}"
            canvas.drawText(amtText, width - pad - 20f - okBold.measureText(amtText), y + 36f, okBold)

            val modeText = if (c.paymentMode == "OTHERS" && c.customPaymentMode.isNotBlank()) c.customPaymentMode else c.paymentMode
            val proofBadge = if (!c.proofPhotoPath.isNullOrBlank()) "  ·  Proof attached" else ""
            canvas.drawText("Paid via $modeText$proofBadge  ·  Delivered: ${c.dayCountDelivered}  ·  Missed: ${c.dayCountMissed}", pad + 20f, y + 66f, okSub)
            if (c.rateSplitSummary.isNotBlank()) {
                canvas.drawText(c.rateSplitSummary.take(78), pad + 20f, y + 96f, okSub)
            }
            y += boxH + 18f
        }

        // Current Running Unpaid Cycle
        if (runningCalc != null) {
            val boxH = 122f
            val box = RectF(pad, y, width - pad, y + boxH)
            canvas.drawRoundRect(box, 18f, 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FBF0DF") })
            canvas.drawRoundRect(box, 18f, 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE; strokeWidth = 1.5f; color = Color.parseColor("#ECD0A0")
            })
            val warnBold = Paint(boldPaint).apply { color = Color.parseColor("#B2660D") }
            val warnSub = Paint(subPaint).apply { color = Color.parseColor("#7D4A10"); textSize = 17f }
            canvas.drawText("${runningCalc.startDate} → ${runningCalc.endDate}  ·  IN PROGRESS", pad + 20f, y + 36f, warnBold)
            val amtText = "₹${BillingEngine.fmtNum(runningCalc.totalDue)}"
            canvas.drawText(amtText, width - pad - 20f - warnBold.measureText(amtText), y + 36f, warnBold)
            val split = BillingEngine.formatSplitSummary(runningCalc, service.unitLabel)
            canvas.drawText(split.take(78), pad + 20f, y + 68f, warnSub)
            val carry = if (runningCalc.carryForwardIn != 0.0) "Carry-forward: ₹${BillingEngine.fmtNum(runningCalc.carryForwardIn)}  ·  " else ""
            canvas.drawText("${carry}Delivered: ${runningCalc.deliveredCount}  ·  Missed: ${runningCalc.missedCount}", pad + 20f, y + 96f, warnSub)
            y += boxH + 22f
        }

        canvas.drawLine(pad, y, width - pad, y, dashPaint)
        y += 34f
        val due = runningCalc?.totalDue ?: 0.0
        canvas.drawText("Current Balance Due", pad, y + 10f, boldPaint)
        val duePaint = Paint(titlePaint).apply { textSize = 36f }
        val dueStr = "₹${BillingEngine.fmtNum(due)}"
        canvas.drawText(dueStr, width - pad - duePaint.measureText(dueStr), y + 12f, duePaint)
        y += 42f
        canvas.drawText("Generated offline by GharKaHisab — zero cloud sync.", pad, y + 16f, subPaint)
        return (y + 54f).toInt()
    }

    suspend fun exportAndSharePdf(
        context: Context,
        householdName: String,
        service: ServiceEntity,
        settledCycles: List<SettledCycleEntity>,
        runningCalc: CycleCalculation?
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val width = 820
            val estimatedH = (320 + settledCycles.take(5).size * 145 + (if (runningCalc != null) 150 else 0)).coerceAtLeast(620)
            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(width, estimatedH, 1).create()
            val page = doc.startPage(pageInfo)
            drawTicket(page.canvas, width, householdName, service, settledCycles, runningCalc)
            doc.finishPage(page)

            val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
            val file = File(dir, "GharKaHisab_${service.name.replace(" ", "_")}_${System.currentTimeMillis()}.pdf")
            FileOutputStream(file).use { doc.writeTo(it) }
            doc.close()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Share PDF Statement").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            true
        }.getOrDefault(false)
    }

    suspend fun saveReceiptPngToGallery(
        context: Context,
        householdName: String,
        service: ServiceEntity,
        settledCycles: List<SettledCycleEntity>,
        runningCalc: CycleCalculation?
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val width = 820
            val height = (340 + settledCycles.take(5).size * 145 + (if (runningCalc != null) 150 else 0)).coerceAtLeast(620)
            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            drawTicket(Canvas(bmp), width, householdName, service, settledCycles, runningCalc)

            val name = "GharKaHisab_${service.name.replace(" ", "_")}_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/GharKaHisab")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: run {
                bmp.recycle(); return@runCatching false
            }
            context.contentResolver.openOutputStream(uri)?.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear(); values.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
            }
            bmp.recycle()
            true
        }.getOrDefault(false)
    }

    fun shareBackupJson(context: Context, json: String) {
        val dir = File(context.cacheDir, "backups").apply { mkdirs() }
        val file = File(dir, "gharkahisab_backup_${System.currentTimeMillis()}.json")
        file.writeText(json)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Export GharKaHisab Backup").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }
}
