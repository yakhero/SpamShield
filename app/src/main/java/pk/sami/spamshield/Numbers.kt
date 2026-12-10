package pk.sami.spamshield

/** Pure Kotlin (no Android imports) so it can be unit-tested on the JVM. */
object Numbers {
    fun digits(s: String): String = s.filter { it.isDigit() }

    /**
     * Pakistani numbers in one canonical form. Two independent steps:
     * 1. drop the country code (0092 / +92 / 92),
     * 2. drop the national trunk 0.
     * So +923001234567, 00923001234567, 03001234567 and even the
     * malformed "+92 03001234567" all become 3001234567.
     * Short codes (e.g. 4444) are left alone.
     */
    fun normalize(raw: String): String {
        var d = digits(raw)
        if (d.startsWith("0092") && d.length >= 13) d = d.substring(4)
        else if (d.startsWith("92") && d.length >= 11) d = d.substring(2)
        if (d.startsWith("0") && d.length >= 10) d = d.substring(1)
        return d
    }

    /** Same two steps for a series prefix such as 0300123*, 92300123* or +92 0300123*. */
    fun normalizePrefix(raw: String): String {
        var d = digits(raw)
        if (d.startsWith("0092")) d = d.substring(4)
        else if (d.startsWith("92")) d = d.substring(2)
        if (d.startsWith("0")) d = d.substring(1)
        return d
    }

    fun display(raw: String): String {
        val n = normalize(raw)
        return if (n.length == 10 && n.startsWith("3")) "0$n" else raw
    }

    /** Accepts 7+ digits, or a series with at least 4 digits before a single trailing *. */
    fun isValidEntry(entry: String): Boolean {
        val e = entry.trim()
        if (e.isEmpty() || e.length > 20) return false
        if (!e.all { it.isDigit() || it == '+' || it == '*' || it == ' ' || it == '-' }) return false
        val stars = e.count { it == '*' }
        if (stars > 1 || (stars == 1 && !e.endsWith("*"))) return false
        val d = digits(e)
        return if (stars == 1) d.length >= 4 else d.length in 3..15
    }

    /** An entry matches either exactly or, if it ends with *, as a series. */
    fun matches(entry: String, normalizedNumber: String): Boolean {
        val e = entry.trim()
        if (e.endsWith("*")) {
            val p = normalizePrefix(e.dropLast(1))
            return p.isNotEmpty() && normalizedNumber.startsWith(p)
        }
        val n = normalize(e)
        return n.isNotEmpty() && n == normalizedNumber
    }
}
