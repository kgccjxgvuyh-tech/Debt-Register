package com.example.util

import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ArabicFormatters {

    private val numberFormat = NumberFormat.getNumberInstance(Locale.US).apply {
        isGroupingUsed = true
        maximumFractionDigits = 0
    }

    fun normalizeArabicName(input: String): String {
        val collapsed = input.trim().replace(Regex("\\s+"), " ")
        val sb = StringBuilder(collapsed.length)
        for (ch in collapsed) {
            when (ch) {
                'أ', 'إ', 'آ' -> sb.append('ا')
                'ى' -> sb.append('ي')
                'ة' -> sb.append('ه')
                '\u064B', '\u064C', '\u064D', '\u064E', '\u064F', '\u0650', '\u0651', '\u0652' -> Unit
                else -> sb.append(ch.lowercaseChar())
            }
        }
        return sb.toString()
    }

    fun extractInitials(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        return when {
            parts.isEmpty() -> "؟"
            parts.size == 1 -> parts[0].take(1)
            else -> "${parts[0].take(1)} ${parts[1].take(1)}"
        }
    }

    fun formatIqd(amount: Long): String = "${numberFormat.format(amount)} د.ع"

    fun formatPlainNumber(amount: Long): String = numberFormat.format(amount)

    fun formatReceiptNumber(number: Long): String =
        number.coerceAtLeast(1L).toString().padStart(5, '0')

    fun formatDate(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: Date()
        return SimpleDateFormat("yyyy/MM/dd", Locale.US).format(date)
    }

    fun formatTime(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: Date()
        val timeText = SimpleDateFormat("h:mm", Locale.US).format(date)
        val amPm = SimpleDateFormat("a", Locale.US).format(date)
        val suffix = if (amPm.equals("AM", ignoreCase = true)) "صباحاً" else "مساءً"
        return "$timeText $suffix"
    }

    fun formatDateTime(timestamp: Timestamp?): String =
        "${formatDate(timestamp)} • ${formatTime(timestamp)}"

    /**
     * Parses user-typed digits (supporting both Arabic-Indic ٠-٩ and Western 0-9, stripping commas/spaces).
     */
    fun parseAmount(input: String): Long? {
        val cleaned = buildString {
            for (ch in input) {
                when (ch) {
                    in '0'..'9' -> append(ch)
                    in '٠'..'٩' -> append(('0' + (ch - '٠')))
                }
            }
        }
        if (cleaned.isEmpty()) return null
        return cleaned.toLongOrNull()?.takeIf { it > 0L }
    }

    /**
     * Converts an Iraqi Dinar integer amount into full Arabic words ending with "دينار عراقي فقط لا غير".
     */
    fun arabicNumberToWordsIqd(amount: Long): String {
        if (amount <= 0L) return "صفر دينار عراقي فقط لا غير"
        val words = convertNumberToArabicWords(amount)
        return "$words دينار عراقي فقط لا غير"
    }

    private val ones = arrayOf(
        "", "واحد", "اثنان", "ثلاثة", "أربعة", "خمسة", "ستة", "سبعة", "ثمانية", "تسعة",
        "عشرة", "أحد عشر", "اثنا عشر", "ثلاثة عشر", "أربعة عشر", "خمسة عشر",
        "ستة عشر", "سبعة عشر", "ثمانية عشر", "تسعة عشر"
    )

    private val tens = arrayOf(
        "", "", "عشرون", "ثلاثون", "أربعون", "خمسون", "ستون", "سبعون", "ثمانون", "تسعون"
    )

    private val hundreds = arrayOf(
        "", "مئة", "مئتان", "ثلاثمئة", "أربعمئة", "خمسمئة", "ستمئة", "سبعمئة", "ثمانمئة", "تسعمئة"
    )

    private fun convertBelowThousand(n: Int): String {
        if (n == 0) return ""
        val parts = mutableListOf<String>()
        val h = n / 100
        val rem = n % 100
        if (h > 0) parts.add(hundreds[h])
        if (rem > 0) {
            if (rem < 20) {
                parts.add(ones[rem])
            } else {
                val u = rem % 10
                val t = rem / 10
                if (u > 0) {
                    parts.add("${ones[u]} و${tens[t]}")
                } else {
                    parts.add(tens[t])
                }
            }
        }
        return parts.joinToString(" و")
    }

    private fun convertScaleGroup(
        groupValue: Int,
        singular: String,
        dual: String,
        plural: String,
    ): String {
        return when {
            groupValue == 0 -> ""
            groupValue == 1 -> singular
            groupValue == 2 -> dual
            groupValue in 3..10 -> "${convertBelowThousand(groupValue)} $plural"
            else -> "${convertBelowThousand(groupValue)} $singular"
        }
    }

    private fun convertNumberToArabicWords(number: Long): String {
        if (number == 0L) return "صفر"
        val billions = (number / 1_000_000_000L).toInt()
        val millions = ((number % 1_000_000_000L) / 1_000_000L).toInt()
        val thousands = ((number % 1_000_000L) / 1_000L).toInt()
        val rest = (number % 1_000L).toInt()

        val parts = mutableListOf<String>()
        if (billions > 0) {
            parts.add(convertScaleGroup(billions, "مليار", "ملياران", "مليارات"))
        }
        if (millions > 0) {
            parts.add(convertScaleGroup(millions, "مليون", "مليونان", "ملايين"))
        }
        if (thousands > 0) {
            parts.add(convertScaleGroup(thousands, "ألف", "ألفان", "آلاف"))
        }
        if (rest > 0) {
            parts.add(convertBelowThousand(rest))
        }
        return parts.joinToString(" و")
    }
}
