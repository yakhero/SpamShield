package pk.sami.spamshield

import android.telecom.Call
import android.telecom.CallScreeningService

/**
 * Android hands every incoming call to this service before the phone rings
 * (only after the user picks SpamShield as the "Caller ID & spam app").
 * No background service, no battery drain: the system starts it per call.
 */
class SpamScreeningService : CallScreeningService() {

    override fun onScreenCall(details: Call.Details) {
        if (details.callDirection != Call.Details.DIRECTION_INCOMING) {
            respondToCall(details, CallResponse.Builder().build())
            return
        }

        val raw = details.handle?.schemeSpecificPart
        val verdict = try { Rules.decide(this, raw) } catch (e: Exception) { Verdict(false) }
        val response = CallResponse.Builder()

        val prefs = Prefs(this)
        val silence = prefs.silenceOnly
        if (verdict.block) {
            if (silence) {
                response.setSilenceCall(true)
            } else {
                response.setDisallowCall(true)
                    .setRejectCall(true)
                    .setSkipNotification(true)
                    .setSkipCallLog(false)   // still visible in your call log
            }
        }

        // Answer Android first; history is best-effort and must never delay the call.
        respondToCall(details, response.build())

        if (verdict.block) {
            try {
                prefs.addLog(LogEntry(raw ?: "", verdict.reason, System.currentTimeMillis(), silence))
            } catch (e: Exception) { /* ignore: a missing history line is harmless */ }
        }
    }
}
