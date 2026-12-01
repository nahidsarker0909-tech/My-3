package com.example.util

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object DateFormats {
    private val ymFormat = SimpleDateFormat("yyyy-MM", Locale.US)
    private val isoDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val dateTimeFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)

    fun currentYearMonth(): String = ymFormat.format(Date())

    fun todayIso(): String = isoDateFormat.format(Date())

    fun defaultDueDate(yearMonth: String): String = "${yearMonth.take(7)}-10"

    fun nowReadable(): String = dateTimeFormat.format(Date())

    fun shiftYearMonth(yearMonth: String, deltaMonths: Int): String {
        val parsed = try {
            ymFormat.parse(yearMonth)
        } catch (_: Exception) {
            null
        } ?: Date()
        val cal = Calendar.getInstance().apply {
            time = parsed
            add(Calendar.MONTH, deltaMonths)
        }
        return ymFormat.format(cal.time)
    }

    fun formatMonthLabel(yearMonth: String): String {
        val parts = yearMonth.split("-")
        if (parts.size != 2) return yearMonth
        val year = parts[0]
        val monthIdx = parts[1].toIntOrNull() ?: return yearMonth
        val monthNamesBn = listOf(
            "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
            "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
        )
        val name = monthNamesBn.getOrNull(monthIdx - 1) ?: parts[1]
        return "$name $year"
    }

    fun daysUntil(targetDateIso: String): Int? {
        if (targetDateIso.isBlank()) return null
        return try {
            val target = isoDateFormat.parse(targetDateIso.trim()) ?: return null
            val today = isoDateFormat.parse(todayIso()) ?: return null
            val diffMs = target.time - today.time
            (diffMs / (1000L * 60L * 60L * 24L)).toInt()
        } catch (_: Exception) {
            null
        }
    }
}

object MoneyFormat {
    private val intFormat = DecimalFormat("#,##0")
    private val decFormat = DecimalFormat("#,##0.##")

    fun taka(amount: Double): String {
        val safe = if (amount.isNaN() || amount.isInfinite()) 0.0 else amount
        val sign = if (safe < 0) "-" else ""
        val absVal = abs(safe)
        val formatted = if (absVal % 1.0 == 0.0) intFormat.format(absVal) else decFormat.format(absVal)
        return "${sign}৳$formatted"
    }

    fun plainNumber(amount: Double): String {
        val safe = if (amount.isNaN() || amount.isInfinite()) 0.0 else amount
        return if (safe % 1.0 == 0.0) safe.toLong().toString() else decFormat.format(safe)
    }
}
