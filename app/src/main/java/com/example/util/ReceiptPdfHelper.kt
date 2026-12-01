package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.model.HouseProfile
import com.example.model.PaymentRecord
import java.io.File
import java.io.FileOutputStream

object ReceiptPdfHelper {

    fun generateReceiptPdf(
        context: Context,
        houseProfile: HouseProfile,
        payment: PaymentRecord
    ): File? {
        return try {
            val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
            val safeNum = payment.receiptNumber.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val file = File(dir, "Receipt_$safeNum.pdf")

            val document = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = document.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            val headerBg = Paint().apply { color = Color.rgb(15, 76, 92) }
            val accentPaint = Paint().apply { color = Color.rgb(217, 119, 6) }
            val titlePaint = Paint().apply {
                color = Color.WHITE
                textSize = 24f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val subHeaderPaint = Paint().apply {
                color = Color.rgb(226, 232, 240)
                textSize = 12f
                isAntiAlias = true
            }
            val labelPaint = Paint().apply {
                color = Color.rgb(100, 116, 139)
                textSize = 13f
                isAntiAlias = true
            }
            val valuePaint = Paint().apply {
                color = Color.rgb(15, 23, 42)
                textSize = 14f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val amountBoxPaint = Paint().apply { color = Color.rgb(240, 253, 250) }
            val dividerPaint = Paint().apply {
                color = Color.rgb(203, 213, 225)
                strokeWidth = 1.5f
            }

            // Header Banner
            canvas.drawRect(0f, 0f, 595f, 130f, headerBg)
            canvas.drawRect(0f, 130f, 595f, 136f, accentPaint)
            canvas.drawText(houseProfile.houseName.ifBlank { "Nahid Ar Bari" }, 40f, 54f, titlePaint)
            if (houseProfile.address.isNotBlank()) {
                canvas.drawText(houseProfile.address, 40f, 78f, subHeaderPaint)
            }
            canvas.drawText("PAYMENT RECEIPT / ভাড়া ও বিল রসিদ", 40f, 106f, subHeaderPaint)

            // Receipt Badge
            var y = 180f
            canvas.drawText("Receipt No:", 40f, y, labelPaint)
            canvas.drawText(payment.receiptNumber, 180f, y, valuePaint)

            y += 28f
            canvas.drawText("Date & Time:", 40f, y, labelPaint)
            canvas.drawText(payment.paidDateTime, 180f, y, valuePaint)

            y += 22f
            canvas.drawLine(40f, y, 555f, y, dividerPaint)

            val rows = listOf(
                "Tenant Name:" to payment.tenantName,
                "Unit Number:" to payment.unitNumber,
                "Billing Month:" to "${payment.billingMonth} (${DateFormats.formatMonthLabel(payment.billingMonth)})",
                "Category:" to "${payment.category} (${payment.categoryEnum.labelBn})",
                "Payment Method:" to "${payment.paymentMethod} (${payment.methodEnum.labelBn})",
                "Transaction ID:" to payment.transactionId.ifBlank { "N/A" },
                "Payment Status:" to payment.paymentStatus
            )

            y += 32f
            rows.forEach { (k, v) ->
                canvas.drawText(k, 40f, y, labelPaint)
                canvas.drawText(v, 180f, y, valuePaint)
                y += 30f
            }

            y += 12f
            canvas.drawRect(40f, y, 555f, y + 76f, amountBoxPaint)
            val bigAmountPaint = Paint().apply {
                color = Color.rgb(15, 76, 92)
                textSize = 26f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            canvas.drawText("Total Amount Received", 60f, y + 28f, labelPaint)
            canvas.drawText("BDT ${MoneyFormat.plainNumber(payment.amount)} (${MoneyFormat.taka(payment.amount)})", 60f, y + 58f, bigAmountPaint)

            y += 110f
            if (payment.notes.isNotBlank()) {
                canvas.drawText("Notes: ${payment.notes}", 40f, y, labelPaint)
                y += 30f
            }

            canvas.drawLine(40f, y + 40f, 230f, y + 40f, dividerPaint)
            val issuer = houseProfile.ownerName.ifBlank { houseProfile.managerName.ifBlank { "Owner / Manager" } }
            canvas.drawText("Authorized by: $issuer", 40f, y + 60f, labelPaint)

            document.finishPage(page)
            FileOutputStream(file).use { out -> document.writeTo(out) }
            document.close()
            file
        } catch (e: Exception) {
            Toast.makeText(context, "PDF তৈরি করা যায়নি: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            null
        }
    }

    fun shareReceiptPdf(context: Context, houseProfile: HouseProfile, payment: PaymentRecord) {
        val file = generateReceiptPdf(context, houseProfile, payment) ?: return
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_SUBJECT,
                "${houseProfile.houseName} Receipt ${payment.receiptNumber}"
            )
            putExtra(
                Intent.EXTRA_TEXT,
                buildPlainReceiptText(houseProfile, payment)
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "রসিদ PDF শেয়ার করুন"))
    }

    fun openReceiptPdf(context: Context, houseProfile: HouseProfile, payment: PaymentRecord) {
        val file = generateReceiptPdf(context, houseProfile, payment) ?: return
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            shareReceiptPdf(context, houseProfile, payment)
        }
    }

    fun shareReceiptText(context: Context, houseProfile: HouseProfile, payment: PaymentRecord) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, buildPlainReceiptText(houseProfile, payment))
        }
        context.startActivity(Intent.createChooser(intent, "রসিদ শেয়ার করুন"))
    }

    fun buildPlainReceiptText(houseProfile: HouseProfile, payment: PaymentRecord): String {
        return buildString {
            appendLine("=== ${houseProfile.houseName.ifBlank { "Nahid Ar Bari" }} ===")
            appendLine("রসিদ নং: ${payment.receiptNumber}")
            appendLine("তারিখ ও সময়: ${payment.paidDateTime}")
            appendLine("ভাড়াটিয়া: ${payment.tenantName} (ইউনিট: ${payment.unitNumber})")
            appendLine("মাস: ${DateFormats.formatMonthLabel(payment.billingMonth)}")
            appendLine("বিভাগ: ${payment.categoryEnum.labelBn}")
            appendLine("মাধ্যম: ${payment.methodEnum.labelBn}")
            if (payment.transactionId.isNotBlank()) {
                appendLine("Transaction ID: ${payment.transactionId}")
            }
            appendLine("পরিমাণ: ${MoneyFormat.taka(payment.amount)} (${payment.statusEnum.labelBn})")
            appendLine("ধন্যবাদ!")
        }
    }

    fun shareBackupJsonFile(context: Context, jsonContent: String): Boolean {
        return try {
            val dir = File(context.cacheDir, "backups").apply { mkdirs() }
            val file = File(dir, "NahidArBari_Backup_${DateFormats.todayIso()}.json")
            file.writeText(jsonContent)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Nahid Ar Bari Backup ${DateFormats.todayIso()}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "ব্যাকআপ ফাইল সংরক্ষণ/শেয়ার করুন"))
            true
        } catch (e: Exception) {
            Toast.makeText(context, "ব্যাকআপ শেয়ার করা যায়নি: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            false
        }
    }
}
