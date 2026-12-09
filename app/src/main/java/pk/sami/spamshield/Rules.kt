package pk.sami.spamshield

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract

data class Verdict(val block: Boolean, val reason: String = "")

object Numbers {
    fun digits(s: String): String = s.filter { it.isDigit() }

    /**
     * Pakistani numbers in one canonical form so that +923001234567,
     * 00923001234567 and 03001234567 all become 3001234567.
     * Short codes (e.g. 4444) are left alone.
     */
    fun normalize(raw: String): String {
        var d = digits(raw)
        if (d.startsWith("0092")) d = d.substring(4)
        else if (d.startsWith("92") && d.length >= 11) d = d.substring(2)
        else if (d.startsWith("0") && d.length >= 10) d = d.substring(1)
        return d
    }

    /** Same idea for a series prefix such as 0300123* or +92300123*. */
    fun normalizePrefix(raw: String): String {
        var d = digits(raw)
        if (raw.trim().startsWith("+92") || d.startsWith("0092")) d = d.removePrefix("00").removePrefix("92")
        else if (d.startsWith("0")) d = d.substring(1)
        return d
    }

    fun display(raw: String): String {
        val n = normalize(raw)
        return if (n.length == 10 && n.startsWith("3")) "0$n" else raw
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

object Rules {

    fun decide(ctx: Context, raw: String?): Verdict {
        val p = Prefs(ctx)

        if (raw.isNullOrBlank() || Numbers.digits(raw).isEmpty()) {
            return if (p.blockHidden) Verdict(true, "Hidden / private number") else Verdict(false)
        }

        val n = Numbers.normalize(raw)

        // Allow list and contacts always win.
        if (p.list(Prefs.ALLOW).any { Numbers.matches(it, n) }) return Verdict(false)
        if (isContact(ctx, raw)) return Verdict(false)

        p.list(Prefs.BLOCK).firstOrNull { Numbers.matches(it, n) }?.let {
            return Verdict(true, if (it.endsWith("*")) "Blocked series $it" else "On your block list")
        }

        if (p.blockShortCodes && n.length <= p.shortMaxDigits) {
            return Verdict(true, "Short code (${n.length} digits)")
        }

        if (p.strictMode) return Verdict(true, "Not in contacts (strict mode)")

        return Verdict(false)
    }

    private fun isContact(ctx: Context, raw: String): Boolean {
        if (ctx.checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return false
        return try {
            val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(raw))
            ctx.contentResolver.query(uri, arrayOf(ContactsContract.PhoneLookup._ID), null, null, null)
                ?.use { it.count > 0 } ?: false
        } catch (e: Exception) {
            false
        }
    }
}
