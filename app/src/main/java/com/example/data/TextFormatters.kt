package com.example.data

import java.text.Normalizer
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToLong

object TextFormatters {

    private val mxLocale = Locale("es", "MX")
    private val diacriticsRegex = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val isoDateRegex = Regex("^(\\d{4})-(\\d{2})-(\\d{2})")
    private val dmyDateRegex = Regex("^(\\d{1,2})[/-](\\d{1,2})[/-](\\d{4})")
    private val entRegex = Regex("(E-[0-9-]+)", RegexOption.IGNORE_CASE)
    private val plRegex = Regex("(PL-[0-9-]+)", RegexOption.IGNORE_CASE)

    fun norm(s: String?): String {
        if (s.isNullOrBlank()) return ""
        val decomposed = Normalizer.normalize(s.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        return diacriticsRegex.replace(decomposed, "").trim()
    }

    fun money(amount: Double): String {
        val fmt = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        return "$${fmt.format(if (amount.isFinite()) amount else 0.0)}"
    }

    fun normalizeClientCode(raw: String?): String {
        val cleaned = (raw ?: "").trim().uppercase(Locale.ROOT).replace(Regex("[^A-Z0-9]"), "")
        if (cleaned.isEmpty()) return ""
        if (cleaned.matches(Regex("^C\\d+$"))) {
            return "C" + cleaned.substring(1).padStart(6, '0')
        }
        if (cleaned.matches(Regex("^\\d+$"))) {
            return "C" + cleaned.padStart(6, '0')
        }
        return cleaned
    }

    fun numVal(raw: String?): Double {
        if (raw.isNullOrBlank()) return 0.0
        val cleaned = raw.replace(Regex("[^0-9.\\-]"), "")
        val parsed = cleaned.toDoubleOrNull() ?: return 0.0
        return if (parsed.isFinite()) parsed else 0.0
    }

    fun excelDateToISO(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val s = raw.trim()
        // Check if Excel serial number (e.g. 46345 or 46345.5)
        val asNum = s.toDoubleOrNull()
        if (asNum != null && asNum > 20000.0 && asNum < 90000.0) {
            val epochMillis = ((asNum - 25569.0) * 86400.0 * 1000.0).roundToLong()
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            return sdf.format(Date(epochMillis))
        }
        val isoMatch = isoDateRegex.find(s)
        if (isoMatch != null) return isoMatch.value
        val dmyMatch = dmyDateRegex.find(s)
        if (dmyMatch != null) {
            val d = dmyMatch.groupValues[1].padStart(2, '0')
            val m = dmyMatch.groupValues[2].padStart(2, '0')
            val y = dmyMatch.groupValues[3]
            return "$y-$m-$d"
        }
        return s.take(10)
    }

    fun formatDisplayDateDMY(isoOrRaw: String?): String {
        val iso = excelDateToISO(isoOrRaw)
        val m = isoDateRegex.find(iso)
        return if (m != null) "${m.groupValues[3]}/${m.groupValues[2]}/${m.groupValues[1]}" else iso
    }

    fun todayISO(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    fun currentMonthYM(): String = todayISO().take(7)

    fun nowDisplayStamp(): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", mxLocale)
        return sdf.format(Date())
    }

    fun nowShortStamp(): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", mxLocale)
        return sdf.format(Date())
    }

    /**
     * Expands an ISO date range [startISO..endISO] up to max 6 days.
     * Returns null if range exceeds 6 days.
     */
    fun expandDateRangeISO(startISO: String, endISO: String): List<String>? {
        val a = startISO.trim()
        val b = endISO.trim()
        if (a.isEmpty()) return emptyList()
        if (b.isEmpty() || a == b) return listOf(a)
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            isLenient = false
        }
        val d1 = runCatching { sdf.parse(a) }.getOrNull() ?: return listOf(a)
        val d2 = runCatching { sdf.parse(b) }.getOrNull() ?: return listOf(a)
        val from = if (d1 <= d2) d1 else d2
        val to = if (d1 <= d2) d2 else d1
        val diffDays = ((to.time - from.time) / 86_400_000L).toInt() + 1
        if (diffDays > 6) return null
        val cal = Calendar.getInstance().apply { time = from }
        return buildList {
            for (i in 0 until diffDays) {
                add(sdf.format(cal.time))
                cal.add(Calendar.DAY_OF_MONTH, 1)
            }
        }
    }

    fun isWithinLastSemester(fecISO: String, refDateMillis: Long): Boolean {
        val m = isoDateRegex.find(fecISO) ?: return false
        val y = m.groupValues[1].toIntOrNull() ?: return false
        val mo = m.groupValues[2].toIntOrNull() ?: return false
        val d = m.groupValues[3].toIntOrNull() ?: return false
        val rowCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, mo - 1)
            set(Calendar.DAY_OF_MONTH, d)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val cutoff = Calendar.getInstance().apply {
            timeInMillis = refDateMillis
            add(Calendar.MONTH, -6)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return rowCal.timeInMillis >= cutoff.timeInMillis
    }

    data class EnvRefParts(val entrega: String, val pl: String, val raw: String)

    fun parseEnvRefs(rawRef: String?): EnvRefParts {
        val s = (rawRef ?: "").trim()
        if (s.isEmpty()) return EnvRefParts("", "", "")
        val ent = entRegex.find(s)?.groupValues?.get(1)?.uppercase(Locale.ROOT) ?: ""
        val pl = plRegex.find(s)?.groupValues?.get(1)?.uppercase(Locale.ROOT) ?: ""
        return EnvRefParts(ent, pl, s)
    }

    fun sanitizeSheetTabName(name: String): String {
        val cleaned = name.replace(Regex("[\\\\/?*\\[\\]:]"), "-").trim().take(31)
        return cleaned.ifEmpty { "Hoja" }
    }

    /** Prevents Excel/CSV formula injection when exporting untrusted cell values. */
    fun sanitizeFormulaCell(value: String): String {
        val trimmed = value.trimStart()
        return if (trimmed.isNotEmpty() && trimmed[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')) {
            "'$value"
        } else {
            value
        }
    }

    fun encodeExtraCols(map: Map<String, String>): String {
        if (map.isEmpty()) return ""
        return map.entries
            .filter { it.value.isNotBlank() }
            .joinToString("\u001E") { "${it.key.replace("\u001F", " ")}\u001F${it.value.replace("\u001E", " ")}" }
    }

    fun decodeExtraCols(encoded: String): Map<String, String> {
        if (encoded.isBlank()) return emptyMap()
        val result = LinkedHashMap<String, String>()
        encoded.split("\u001E").forEach { pair ->
            val idx = pair.indexOf('\u001F')
            if (idx > 0) {
                val k = pair.substring(0, idx).trim()
                val v = pair.substring(idx + 1).trim()
                if (k.isNotEmpty() && v.isNotEmpty()) result[k] = v
            }
        }
        return result
    }

    fun formatExtraColsBadge(encoded: String): String {
        val map = decodeExtraCols(encoded)
        if (map.isEmpty()) return ""
        return map.entries.joinToString(" · ") { "${it.key}: ${it.value}" }
    }

    fun escapeHtml(raw: String): String {
        return raw.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
    }
}
