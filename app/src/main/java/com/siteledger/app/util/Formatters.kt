package com.siteledger.app.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object Formatters {

    private val indianLocale = Locale("en", "IN")

    /**
     * Formats an amount as Indian Rupee, e.g., ₹1,25,000 or -₹45,000
     */
    fun formatCurrency(amount: Double, showSign: Boolean = false): String {
        val formattedNum = formatIndianNumber(amount)
        val signStr = when {
            amount < 0 -> "-"
            showSign && amount > 0 -> "+"
            else -> ""
        }
        return "${signStr}₹$formattedNum"
    }

    /**
     * Custom Indian digit grouping (e.g., 1,25,000 or 15,00,000)
     */
    fun formatIndianNumber(amount: Double): String {
        val absAmount = kotlin.math.abs(amount)
        val longVal = absAmount.toLong()
        val fractionVal = absAmount - longVal

        val str = longVal.toString()
        val formattedInt = if (str.length <= 3) {
            str
        } else {
            val lastThree = str.substring(str.length - 3)
            val rest = str.substring(0, str.length - 3)
            val sb = StringBuilder()
            var count = 0
            for (i in rest.length - 1 downTo 0) {
                if (count > 0 && count % 2 == 0) {
                    sb.append(',')
                }
                sb.append(rest[i])
                count++
            }
            sb.reverse().append(',').append(lastThree).toString()
        }

        return if (fractionVal >= 0.005) {
            val decimalStr = String.format(Locale.US, "%.2f", fractionVal).substring(1)
            "$formattedInt$decimalStr"
        } else {
            formattedInt
        }
    }

    /**
     * Compact currency representation (e.g. ₹15.0L, ₹1.25Cr, ₹45,000)
     */
    fun formatCompactCurrency(amount: Double, showSign: Boolean = false): String {
        val absAmount = kotlin.math.abs(amount)
        val signStr = when {
            amount < 0 -> "-"
            showSign && amount > 0 -> "+"
            else -> ""
        }
        val formatted = when {
            absAmount >= 1_00_00_000 -> { // 1 Crore
                val cr = absAmount / 1_00_00_000.0
                val formattedCr = if (cr % 1.0 == 0.0) String.format(indianLocale, "%.0f", cr) else String.format(indianLocale, "%.1f", cr)
                "₹${formattedCr}Cr"
            }
            absAmount >= 1_00_000 -> { // 1 Lakh
                val lakh = absAmount / 1_00_000.0
                val formattedLakh = if (lakh % 1.0 == 0.0) String.format(indianLocale, "%.0f", lakh) else String.format(indianLocale, "%.1f", lakh)
                "₹${formattedLakh}L"
            }
            else -> {
                val formatter = NumberFormat.getNumberInstance(indianLocale).apply {
                    maximumFractionDigits = 0
                }
                "₹${formatter.format(absAmount)}"
            }
        }
        return "$signStr$formatted"
    }

    /**
     * Formats timestamp into "Today, 10:15 AM", "Yesterday, 3:30 PM", or "Dec 1, 2026"
     */
    fun formatDateOrRelative(epochMillis: Long): String {
        if (epochMillis <= 0) return ""
        val zoneId = ZoneId.systemDefault()
        val date = Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate()
        val today = LocalDate.now(zoneId)
        val yesterday = today.minusDays(1)

        val timeFormatter = DateTimeFormatter.ofPattern("h:mm a", indianLocale)
        val dateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", indianLocale)

        val timeStr = Instant.ofEpochMilli(epochMillis).atZone(zoneId).format(timeFormatter)

        return when (date) {
            today -> "Today, $timeStr"
            yesterday -> "Yesterday, $timeStr"
            else -> date.format(dateFormatter)
        }
    }

    /**
     * Formats date without time (e.g. "Dec 1, 2026" or "Today")
     */
    fun formatDate(epochMillis: Long): String {
        if (epochMillis <= 0) return ""
        val zoneId = ZoneId.systemDefault()
        val date = Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate()
        val today = LocalDate.now(zoneId)
        val yesterday = today.minusDays(1)

        val dateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", indianLocale)
        return when (date) {
            today -> "Today"
            yesterday -> "Yesterday"
            else -> date.format(dateFormatter)
        }
    }

    /**
     * ISO-8601 string in IST (e.g., "2026-12-01T11:30:00+05:30")
     */
    fun formatIso8601Ist(epochMillis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", indianLocale)
        sdf.timeZone = TimeZone.getTimeZone("Asia/Kolkata")
        return sdf.format(Date(epochMillis))
    }
}
