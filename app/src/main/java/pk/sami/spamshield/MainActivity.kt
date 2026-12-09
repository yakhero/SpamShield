package pk.sami.spamshield

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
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
        setContentView(scroll)

        if (checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.READ_CONTACTS), REQ_CONTACTS)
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

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        render()
    }

    // ---------------------------------------------------------------- UI

    private fun render() {
        root.removeAllViews()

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
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            note("Contacts permission is off, so SpamShield cannot double-check that a caller is a saved contact. Strict mode is risky without it.")
            button("Allow contacts access") { requestPermissions(arrayOf(Manifest.permission.READ_CONTACTS), REQ_CONTACTS) }
        }

        val log = prefs.log()
        val today = startOfToday()
        note("Blocked today: ${log.count { it.time >= today }}   ·   Total: ${log.size}")

        // 2. Rules
        heading("What to block")
        switch("Short codes (${prefs.shortMaxDigits} digits or fewer) — e.g. Jazz promo lines like 4444, 7001", prefs.blockShortCodes) {
            prefs.blockShortCodes = it
        }
        row {
            it.addView(small("Short-code length:"))
            it.addView(miniButton("−") { prefs.shortMaxDigits = prefs.shortMaxDigits - 1; render() })
            it.addView(small(" ${prefs.shortMaxDigits} "))
            it.addView(miniButton("+") { prefs.shortMaxDigits = prefs.shortMaxDigits + 1; render() })
        }
        switch("Hidden / private numbers", prefs.blockHidden) { prefs.blockHidden = it }
        switch("Strict mode — block everyone not in contacts or the allow list", prefs.strictMode) { on ->
            if (on) {
                AlertDialog.Builder(this)
                    .setTitle("Strict mode")
                    .setMessage("Every unsaved number will be rejected: delivery riders, banks, a new client, a hospital. Use the allow list for numbers you expect. Turn it on?")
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
        note("These numbers are never blocked, even by short-code or strict mode. Saved contacts are always allowed.")
        addField("Number or series*") { prefs.add(Prefs.ALLOW, it) }
        prefs.list(Prefs.ALLOW).forEach { entry ->
            listRow(entry, null, "Remove" to { prefs.remove(Prefs.ALLOW, entry) })
        }

        // 5. History
        heading("Recently blocked")
        if (log.isEmpty()) note("Nothing blocked yet.")
        val fmt = SimpleDateFormat("d MMM, h:mm a", Locale.getDefault())
        log.take(50).forEach { e ->
            val shown = if (e.number.isBlank()) "Hidden number" else Numbers.display(e.number)
            val sub = "${fmt.format(Date(e.time))} · ${e.reason}${if (e.silenced) " · silenced" else ""}"
            if (e.number.isBlank()) {
                listRow(shown, sub)
            } else {
                listRow(
                    shown, sub,
                    "Allow" to {
                        prefs.add(Prefs.ALLOW, Numbers.display(e.number))
                        toast("$shown will not be blocked again")
                    },
                    "Report" to { reportToPta(Numbers.display(e.number)) }
                )
            }
        }
        if (log.isNotEmpty()) button("Clear history") { prefs.clearLog(); render() }

        // 6. Network-side tools (these also cover SMS)
        heading("Stop it at the source (also stops promo SMS)")
        note("PTA's Do Not Call Register is free and covers telemarketing calls and SMS from operators. This opens your SMS app with REG to 3627 typed in; you press Send.")
        button("Register on PTA Do Not Call list (REG → 3627)") { openSms("3627", "REG") }
        note("Jazz's own call/SMS blocker. Charges may apply; read the menu before confirming anything.")
        button("Open Jazz blocker menu (*420#)") {
            startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode("*420#"))))
        }

        heading("What this app can't do")
        note("Text messages: Android only lets your default SMS app block messages, so for SMS use the PTA register above, plus the block/spam option in your Messages app (long-press a message → Block).")
        note("Call recording: Android does not let normal apps record both sides of a call. That has to come from the phone app on your phone.")
        note("Open source · everything stays on your phone · no internet permission.")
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

    private fun reportToPta(number: String) {
        AlertDialog.Builder(this)
            .setTitle("Report to PTA (9000)")
            .setMessage("Opens your SMS app with \"$number promotional call\" addressed to 9000, PTA's spam reporting code. A normal SMS charge applies (about 10 paisa). You press Send.")
            .setPositiveButton("Open SMS") { _, _ -> openSms("9000", "$number promotional call") }
            .setNegativeButton("Cancel", null)
            .show()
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
        s.setOnCheckedChangeListener { _, v -> onChange(v); if (!(v && label.startsWith("Strict"))) render() }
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
                if (Numbers.digits(v).isEmpty()) toast("Enter a number") else { onAdd(v); render() }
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
        private const val REQ_CONTACTS = 2
    }
}
