package pk.sami.spamshield

import android.app.Activity
import android.app.AlertDialog
import android.app.role.RoleManager
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.WindowInsets
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {

    private lateinit var root: LinearLayout
    private lateinit var prefs: Prefs
    private val green = Color.parseColor("#1B5E20")
    private val red = Color.parseColor("#B71C1C")
    private val grey = Color.parseColor("#616161")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        val scroll = ScrollView(this)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(40))
        }
        scroll.addView(root)
        scroll.setBackgroundColor(Color.WHITE)
        setContentView(scroll)

        // Android 15+ draws apps edge-to-edge; keep content clear of the
        // status bar, navigation bar and camera cutout.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            scroll.setOnApplyWindowInsetsListener { v, insets ->
                val b = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                v.setPadding(b.left, b.top, b.right, b.bottom)
                insets
            }
        }
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        render()
    }

    // ---------------------------------------------------------------- UI

    private fun render() {
        root.removeAllViews()

        text("SpamShield", size = 26f, bold = true, color = green)

        // 1. Status
        val active = isScreeningActive()
        text(
            if (active) "Spam blocking is ON" else "Spam blocking is OFF",
            size = 22f, bold = true, color = if (active) green else red
        )
        if (!active) {
            note("Tap below and choose SpamShield as your \"Caller ID & spam app\". Your normal phone app stays as it is.")
            button("Turn on spam blocking") { requestScreeningRole() }
        }
        note("Saved contacts are never checked or blocked: Android does not send their calls to SpamShield at all.")

        val log = prefs.log()
        val today = startOfToday()
        note("Blocked today: ${log.count { it.time >= today }}   ·   Total: ${log.size}")

        // 2. Rules
        heading("What to block")
        switch("Short codes (${prefs.shortMaxDigits} digits or fewer) — e.g. promo lines like 4444, 7001. Emergency numbers (911, 15, 16, 115, 1122, 130, 1915) are never blocked", prefs.blockShortCodes) { on ->
            if (on) {
                AlertDialog.Builder(this)
                    .setTitle("Block short codes?")
                    .setMessage("Every caller with ${prefs.shortMaxDigits} digits or fewer will be rejected, not only spam. Some banks, helplines and services also call from short numbers. Add any you need to the allow list. Turn it on?")
                    .setPositiveButton("Turn on") { _, _ -> prefs.blockShortCodes = true; render() }
                    .setNegativeButton("Cancel") { _, _ -> render() }
                    .setOnCancelListener { render() }
                    .show()
            } else prefs.blockShortCodes = false
        }
        row {
            it.addView(small("Short-code length:"))
            it.addView(miniButton("−") { prefs.shortMaxDigits = prefs.shortMaxDigits - 1; render() })
            it.addView(small(" ${prefs.shortMaxDigits} "))
            it.addView(miniButton("+") { prefs.shortMaxDigits = prefs.shortMaxDigits + 1; render() })
        }
        switch("Strict mode — block everyone not in contacts or the allow list", prefs.strictMode) { on ->
            if (on) {
                AlertDialog.Builder(this)
                    .setTitle("Strict mode")
                    .setMessage("Every number not saved in your contacts will be rejected: delivery riders, banks, a new client, a hospital. Use the allow list for numbers you expect. Turn it on?")
                    .setPositiveButton("Turn on") { _, _ -> prefs.strictMode = true; render() }
                    .setNegativeButton("Cancel") { _, _ -> render() }
                    .setOnCancelListener { render() }
                    .show()
            } else prefs.strictMode = false
        }
        switch("Silence instead of reject (the call rings silently and stays in your call log)", prefs.silenceOnly) {
            prefs.silenceOnly = it
        }

        // 3. Block list
        heading("Block list")
        note("Add a single number (03001234567) or a whole series with * at the end (0300123*). Useful when the same company keeps rotating numbers.")
        addField("Number or series*") { prefs.add(Prefs.BLOCK, it) }
        prefs.list(Prefs.BLOCK).forEach { entry ->
            listRow(entry, null, "Remove" to { prefs.remove(Prefs.BLOCK, entry) })
        }

        // 4. Allow list
        heading("Always allow")
        note("These numbers are never blocked, even by your block list, short-code or strict mode.")
        addField("Number or series*") { prefs.add(Prefs.ALLOW, it) }
        prefs.list(Prefs.ALLOW).forEach { entry ->
            listRow(entry, null, "Remove" to { prefs.remove(Prefs.ALLOW, entry) })
        }

        // 5. History
        heading("Recently blocked")
        if (log.isEmpty()) note("Nothing blocked yet.")
        val fmt = SimpleDateFormat("d MMM, h:mm a", Locale.getDefault())
        log.take(50).forEach { e ->
            val shown = Numbers.display(e.number)
            val sub = "${fmt.format(Date(e.time))} · ${e.reason}${if (e.silenced) " · silenced" else ""}"
            listRow(
                shown, sub,
                "Allow" to {
                    prefs.add(Prefs.ALLOW, shown)
                    toast("$shown will not be blocked again")
                }
            )
        }
        if (log.isNotEmpty()) button("Clear history") {
            AlertDialog.Builder(this)
                .setMessage("Delete the blocked-call history? Your block and allow lists stay.")
                .setPositiveButton("Delete") { _, _ -> prefs.clearLog(); render() }
                .setNegativeButton("Cancel", null)
                .show()
        }

        // 6. Network-side tools (these also cover SMS)
        heading("Stop it at the source (also stops promo SMS)")
        note("Do Not Call Register: free. Jazz asks for SUB (or ON) to 3627; PTA's general instruction for all networks is REG to 3627. This opens your SMS app with the text filled in; you press Send.")
        row {
            it.addView(inlineButton("Jazz: SUB → 3627") { openSms("3627", "SUB") })
            it.addView(inlineButton("Other: REG → 3627") { openSms("3627", "REG") })
        }
        note("Got a spam SMS? PTA's 9000 code is for SMS only: send the sender's number, a space, then the message you received. A small SMS charge applies.")
        button("Report a spam SMS to PTA (9000)") { openSms("9000", "") }
        note("Jazz's *420# blocker is a paid subscription. Charges can repeat until you unsubscribe, so read the menu before confirming anything.")
        button("Open Jazz blocker menu (*420#)") {
            startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode("*420#"))))
        }

        heading("What this app can't do")
        note("Hidden / private numbers: Android does not send these calls to spam apps. Your Phone app's own settings are the only place to filter them.")
        note("Text messages: only your default SMS app can block messages. Use the register above, plus Block/Report spam in your Messages app.")
        note("Call recording: Android does not let normal apps record both sides of a call.")
        heading("About")
        note("SpamShield ${BuildConfig.VERSION_NAME} · open source · no permissions · no internet · lists and history are excluded from backups and stay on this phone.")
        row {
            it.addView(inlineButton("Privacy policy") { openUrl("https://github.com/yakhero/SpamShield/blob/main/PRIVACY.md") })
            it.addView(inlineButton("Source code") { openUrl("https://github.com/yakhero/SpamShield") })
        }
    }

    private fun openUrl(url: String) {
        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } catch (e: Exception) { toast(url) }
    }

    // ---------------------------------------------------------------- actions

    private fun isScreeningActive(): Boolean {
        val rm = getSystemService(RoleManager::class.java) ?: return false
        return rm.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
    }

    private fun requestScreeningRole() {
        val rm = getSystemService(RoleManager::class.java)
        if (rm == null || !rm.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) {
            toast("This phone does not offer call screening. Check Settings → Apps → Default apps → Caller ID & spam app.")
            return
        }
        try {
            startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING), REQ_ROLE)
        } catch (e: Exception) {
            toast("Open Settings → Apps → Default apps → Caller ID & spam app and choose SpamShield.")
        }
    }

    private fun openSms(to: String, body: String) {
        val i = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$to")).putExtra("sms_body", body)
        try { startActivity(i) } catch (e: Exception) { toast("No SMS app found") }
    }

    private fun startOfToday(): Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()

    // ---------------------------------------------------------------- view helpers

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun text(s: String, size: Float = 15f, bold: Boolean = false, color: Int = Color.BLACK): TextView =
        TextView(this).apply {
            text = s
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(4), 0, dp(4))
        }.also { root.addView(it) }

    private fun heading(s: String) = text(s, 18f, true, Color.BLACK).apply { setPadding(0, dp(22), 0, dp(4)) }

    private fun note(s: String) = text(s, 13f, false, grey)

    private fun small(s: String) = TextView(this).apply { text = s; textSize = 14f; setTextColor(Color.BLACK) }

    private fun button(label: String, onClick: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        setOnClickListener { onClick() }
    }.also { root.addView(it) }

    private fun inlineButton(label: String, onClick: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        setOnClickListener { onClick() }
    }

    private fun miniButton(label: String, onClick: () -> Unit) = Button(this).apply {
        text = label
        minWidth = dp(48)
        setOnClickListener { onClick() }
    }

    private fun switch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
        val s = Switch(this).apply {
            text = label
            textSize = 15f
            isChecked = checked
            setPadding(0, dp(8), 0, dp(8))
        }
        s.setOnCheckedChangeListener { _, v -> onChange(v); if (!(v && (label.startsWith("Strict") || label.startsWith("Short")))) render() }
        root.addView(s)
    }

    private fun row(build: (LinearLayout) -> Unit) {
        val r = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        build(r)
        root.addView(r)
    }

    private fun addField(hint: String, onAdd: (String) -> Unit) = row { r ->
        val et = EditText(this).apply {
            this.hint = hint
            inputType = InputType.TYPE_CLASS_PHONE
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        r.addView(et)
        r.addView(Button(this).apply {
            text = "Add"
            setOnClickListener {
                val v = et.text.toString().trim()
                if (!Numbers.isValidEntry(v)) toast("Enter a number like 03001234567, or a series like 0300123* (at least 4 digits before *)")
                else { onAdd(v); render() }
            }
        })
    }

    private fun listRow(title: String, subtitle: String?, vararg actions: Pair<String, () -> Unit>) = row { r ->
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setPadding(0, dp(6), 0, dp(6))
        }
        col.addView(TextView(this).apply { text = title; textSize = 15f; setTextColor(Color.BLACK) })
        if (subtitle != null) col.addView(TextView(this).apply { text = subtitle; textSize = 12f; setTextColor(grey) })
        r.addView(col)
        actions.forEach { (label, act) ->
            r.addView(Button(this).apply {
                text = label
                isAllCaps = false
                textSize = 13f
                setOnClickListener { act(); render() }
            })
        }
    }

    companion object {
        private const val REQ_ROLE = 1
    }
}
