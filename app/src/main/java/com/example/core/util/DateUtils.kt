package com.example.core.util

import com.example.core.model.AppLanguage
import com.example.core.model.UrgencyLevel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

object DateUtils {

    private const val MILLIS_PER_DAY = 86_400_000L

    private val banglaDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    private val enMonthsShort = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    private val bnMonthsShort = arrayOf(
        "জানু", "ফেব্রু", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টে", "অক্টো", "নভে", "ডিসে"
    )

    private val enMonthsFull = arrayOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    private val bnMonthsFull = arrayOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
    )

    fun todayIso(): String {
        val cal = Calendar.getInstance()
        return formatYmd(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun nowTime24(): String {
        val cal = Calendar.getInstance()
        return String.format(
            Locale.US,
            "%02d:%02d",
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE)
        )
    }

    fun formatYmd(year: Int, month1to12: Int, day: Int): String =
        String.format(Locale.US, "%04d-%02d-%02d", year, month1to12, day)

    fun parseYmd(iso: String?): Triple<Int, Int, Int>? {
        if (iso.isNullOrBlank()) return null
        val parts = iso.trim().split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        if (y < 1970 || y > 2100 || m !in 1..12) return null
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            isLenient = false
            set(y, m - 1, d, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return try {
            cal.timeInMillis
            Triple(y, m, d)
        } catch (_: Exception) {
            null
        }
    }

    fun isValidIsoDate(iso: String?): Boolean = parseYmd(iso) != null

    fun parseTime24(time24: String?): Pair<Int, Int>? {
        if (time24.isNullOrBlank()) return null
        val parts = time24.trim().split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h to m
    }

    fun toUtcMidnightMillis(iso: String?): Long? {
        val (y, m, d) = parseYmd(iso) ?: return null
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(y, m - 1, d, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun utcPickerMillisToIso(millis: Long): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = millis
        }
        return formatYmd(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun daysUntil(targetIso: String?, fromIso: String = todayIso()): Long? {
        val targetMillis = toUtcMidnightMillis(targetIso) ?: return null
        val fromMillis = toUtcMidnightMillis(fromIso) ?: return null
        return (targetMillis - fromMillis) / MILLIS_PER_DAY
    }

    fun addDays(iso: String, deltaDays: Int): String? {
        val millis = toUtcMidnightMillis(iso) ?: return null
        return utcPickerMillisToIso(millis + deltaDays * MILLIS_PER_DAY)
    }

    fun classifyUrgency(
        targetIso: String?,
        isCompleted: Boolean,
        todayIso: String = todayIso()
    ): UrgencyLevel {
        if (isCompleted) return UrgencyLevel.COMPLETED
        val diff = daysUntil(targetIso, todayIso) ?: return UrgencyLevel.UPCOMING
        return when {
            diff < 0 -> UrgencyLevel.OVERDUE
            diff <= 3 -> UrgencyLevel.DUE_SOON
            else -> UrgencyLevel.UPCOMING
        }
    }

    fun toBanglaDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(banglaDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatNumber(value: Int, language: AppLanguage): String =
        if (language == AppLanguage.BN) toBanglaDigits(value.toString()) else value.toString()

    fun formatDisplayDate(iso: String?, language: AppLanguage): String {
        val (y, m, d) = parseYmd(iso) ?: return if (iso.isNullOrBlank()) "-" else iso
        val monthLabel = if (language == AppLanguage.BN) bnMonthsShort[m - 1] else enMonthsShort[m - 1]
        val dayStr = String.format(Locale.US, "%02d", d)
        val raw = "$dayStr $monthLabel $y"
        return if (language == AppLanguage.BN) toBanglaDigits(raw) else raw
    }

    fun formatMonthYear(year: Int, month1to12: Int, language: AppLanguage): String {
        val mName = if (language == AppLanguage.BN) bnMonthsFull[month1to12 - 1] else enMonthsFull[month1to12 - 1]
        val yStr = if (language == AppLanguage.BN) toBanglaDigits(year.toString()) else year.toString()
        return "$mName $yStr"
    }

    fun formatDisplayTime(time24: String?, language: AppLanguage): String {
        val (h, m) = parseTime24(time24) ?: return if (time24.isNullOrBlank()) "-" else time24
        val amPm = if (language == AppLanguage.BN) {
            when {
                h < 5 -> "রাত"
                h < 12 -> "সকাল"
                h < 16 -> "দুপুর"
                h < 18 -> "বিকাল"
                h < 20 -> "সন্ধ্যা"
                else -> "রাত"
            }
        } else {
            if (h < 12) "AM" else "PM"
        }
        val hour12 = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        val formatted = String.format(Locale.US, "%d:%02d", hour12, m)
        return if (language == AppLanguage.BN) {
            "$amPm ${toBanglaDigits(formatted)}"
        } else {
            "$formatted $amPm"
        }
    }

    fun formatTimestamp(epochMillis: Long, language: AppLanguage): String {
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)
        val raw = sdf.format(epochMillis)
        return if (language == AppLanguage.BN) toBanglaDigits(raw) else raw
    }

    fun computeTriggerMillis(
        eventIso: String,
        daysBefore: Int,
        reminderHour: Int,
        reminderMinute: Int
    ): Long? {
        val triggerIso = addDays(eventIso, -daysBefore) ?: return null
        val (y, m, d) = parseYmd(triggerIso) ?: return null
        val cal = Calendar.getInstance().apply {
            set(y, m - 1, d, reminderHour.coerceIn(0, 23), reminderMinute.coerceIn(0, 59), 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun daysInMonth(year: Int, month1to12: Int): Int {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(year, month1to12 - 1, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /** Returns 0 = Sunday .. 6 = Saturday for the 1st day of the given month. */
    fun firstDayOfWeekOffsetSundayStart(year: Int, month1to12: Int): Int {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(year, month1to12 - 1, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
    }

    fun validateDateOrder(earlierIso: String?, laterIso: String?): Boolean {
        if (earlierIso.isNullOrBlank() || laterIso.isNullOrBlank()) return true
        val e = toUtcMidnightMillis(earlierIso) ?: return false
        val l = toUtcMidnightMillis(laterIso) ?: return false
        return e <= l
    }

    fun validateTimeOrder(startTime24: String?, endTime24: String?): Boolean {
        if (startTime24.isNullOrBlank() || endTime24.isNullOrBlank()) return true
        val (sh, sm) = parseTime24(startTime24) ?: return false
        val (eh, em) = parseTime24(endTime24) ?: return false
        return (sh * 60 + sm) < (eh * 60 + em)
    }
}
