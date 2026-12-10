package pk.sami.spamshield

import android.content.Context

data class Verdict(val block: Boolean, val reason: String = "")

/**
 * Settings needed for a decision, separated from Android so the logic is testable.
 * Note: Android never passes calls from saved contacts (the app has no
 * READ_CONTACTS) or hidden/private numbers to a screening app.
 */
data class RuleSettings(
    val blockList: List<String>,
    val allowList: List<String>,
    val blockShortCodes: Boolean,
    val shortMaxDigits: Int,
    val strictMode: Boolean,
)

object Rules {

    fun decide(ctx: Context, raw: String?): Verdict {
        val p = Prefs(ctx)
        return decide(
            RuleSettings(p.list(Prefs.BLOCK), p.list(Prefs.ALLOW), p.blockShortCodes, p.shortMaxDigits, p.strictMode),
            raw
        )
    }

    fun decide(s: RuleSettings, raw: String?): Verdict {
        // Fail open: if there is no usable number, never block.
        if (raw.isNullOrBlank() || Numbers.digits(raw).isEmpty()) return Verdict(false)

        val n = Numbers.normalize(raw)

        if (s.allowList.any { Numbers.matches(it, n) }) return Verdict(false)

        s.blockList.firstOrNull { Numbers.matches(it, n) }?.let {
            return Verdict(true, if (it.endsWith("*")) "Blocked series $it" else "On your block list")
        }

        if (s.blockShortCodes && n.length <= s.shortMaxDigits.coerceIn(3, Prefs.SHORT_MAX_CAP)) {
            return Verdict(true, "Short code (${n.length} digits)")
        }

        if (s.strictMode) return Verdict(true, "Not in contacts (strict mode)")

        return Verdict(false)
    }
}
