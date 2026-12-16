package com.drencrypto.freellmhost

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.net.Inet4Address
import java.net.HttpURLConnection
import java.net.NetworkInterface
import java.net.URL

class MainActivity : Activity() {

    private val port = 3001
    private val termuxPerm = "com.termux.permission.RUN_COMMAND"
    private val handler = Handler(Looper.getMainLooper())

    private lateinit var scroll: ScrollView
    private lateinit var statusDot: View
    private lateinit var statusText: TextView
    private lateinit var endpointText: TextView
    private lateinit var shareSwitch: Switch
    private var web: WebView? = null
    private var showingWeb = false

    private val poll = object : Runnable {
        override fun run() {
            Thread {
                val ok = ping()
                runOnUiThread { renderStatus(ok) }
            }.start()
            handler.postDelayed(this, 3000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.parseColor("#0F172A")
        window.navigationBarColor = Color.parseColor("#0F172A")
        buildUi()
    }

    override fun onResume() {
        super.onResume()
        handler.post(poll)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(poll)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (showingWeb) closeDashboard() else super.onBackPressed()
    }

    // ---------------------------------------------------------------- UI

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun roundBg(color: String, radius: Int): GradientDrawable =
        GradientDrawable().apply {
            setColor(Color.parseColor(color))
            cornerRadius = dp(radius).toFloat()
        }

    private fun text(s: String, size: Float, color: String, bold: Boolean = false): TextView =
        TextView(this).apply {
            this.text = s
            textSize = size
            setTextColor(Color.parseColor(color))
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
        }

    private fun button(label: String, color: String, onClick: () -> Unit): Button =
        Button(this).apply {
            text = label
            isAllCaps = false
            setTextColor(Color.WHITE)
            textSize = 15f
            background = roundBg(color, 12)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52)
            ).apply { topMargin = dp(10) }
            setOnClickListener { onClick() }
        }

    private fun buildUi() {
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(28), dp(20), dp(28))
        }

        col.addView(text("FreeLLM Host", 28f, "#FFFFFF", true))
        col.addView(text("by Dr encrypto", 13f, "#94A3B8").apply {
            setPadding(0, dp(2), 0, dp(18))
        })

        // status card
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundBg("#1E293B", 16)
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        statusDot = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(12), dp(12)).apply { rightMargin = dp(10) }
            background = roundBg("#EF4444", 6)
        }
        statusText = text("Server offline", 17f, "#FFFFFF", true)
        row.addView(statusDot)
        row.addView(statusText)
        card.addView(row)
        endpointText = text("", 13f, "#CBD5E1").apply { setPadding(0, dp(12), 0, 0) }
        card.addView(endpointText)
        col.addView(card)

        shareSwitch = Switch(this).apply {
            text = "Share on Wi-Fi (other devices can connect)"
            setTextColor(Color.parseColor("#CBD5E1"))
            setPadding(0, dp(16), 0, dp(4))
        }
        col.addView(shareSwitch)

        col.addView(button("Start server", "#16A34A") { startServer() })
        col.addView(button("Stop server", "#DC2626") { runInTermux(readAsset("stop.sh"), false) })
        col.addView(button("Open dashboard", "#7C3AED") { openDashboard() })
        col.addView(button("Copy API base URL", "#2563EB") {
            copy("http://127.0.0.1:$port/v1", "Base URL copied")
        })

        col.addView(text("First-time setup", 16f, "#FFFFFF", true).apply {
            setPadding(0, dp(26), 0, dp(6))
        })
        col.addView(text(
            "1. Install Termux from F-Droid or GitHub (not the Play Store version).\n" +
            "2. Tap \"Copy Termux prep command\", paste it in Termux and press Enter.\n" +
            "3. Come back here and tap \"Run setup\" (takes several minutes).\n" +
            "4. Tap Start server, then Open dashboard and create your account.",
            13f, "#CBD5E1"
        ))
        col.addView(button("Copy Termux prep command", "#475569") {
            copy(
                "mkdir -p ~/.termux && grep -q allow-external-apps ~/.termux/termux.properties 2>/dev/null || " +
                "echo \"allow-external-apps=true\" >> ~/.termux/termux.properties; termux-reload-settings",
                "Paste it into Termux"
            )
        })
        col.addView(button("Run setup", "#475569") { runInTermux(readAsset("setup.sh"), true) })
        col.addView(button("Open Termux", "#475569") {
            packageManager.getLaunchIntentForPackage("com.termux")?.let { startActivity(it) }
                ?: toast("Termux is not installed")
        })

        scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#0F172A"))
            addView(col)
        }
        setContentView(scroll)
    }

    private fun renderStatus(online: Boolean) {
        statusDot.background = roundBg(if (online) "#22C55E" else "#EF4444", 6)
        statusText.text = if (online) "Server running" else "Server offline"
        val lan = lanIp()
        endpointText.text = buildString {
            append("This phone:  http://127.0.0.1:$port/v1")
            if (lan != null) append("\nWi-Fi:  http://$lan:$port/v1  (needs Share on Wi-Fi)")
            append("\nAPI key: create it in the dashboard (freellmapi-…)")
        }
    }

    // ---------------------------------------------------------------- Dashboard

    private fun openDashboard() {
        if (web == null) {
            web = WebView(this).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                webViewClient = WebViewClient()
                setBackgroundColor(Color.parseColor("#0F172A"))
            }
        }
        web!!.loadUrl("http://127.0.0.1:$port/")
        showingWeb = true
        setContentView(web)
    }

    private fun closeDashboard() {
        showingWeb = false
        setContentView(scroll)
    }

    // ---------------------------------------------------------------- Server control

    private fun startServer() {
        val host = if (shareSwitch.isChecked) "0.0.0.0" else "127.0.0.1"
        runInTermux("export APP_HOST=$host\n" + readAsset("start.sh"), false)
        toast("Starting… give it a few seconds")
    }

    private fun runInTermux(script: String, foreground: Boolean) {
        try {
            packageManager.getPackageInfo("com.termux", 0)
        } catch (e: Exception) {
            toast("Termux is not installed")
            return
        }
        if (checkSelfPermission(termuxPerm) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(termuxPerm), 1)
            toast("Allow the Termux permission, then tap again")
            return
        }
        val i = Intent("com.termux.RUN_COMMAND").apply {
            setClassName("com.termux", "com.termux.app.RunCommandService")
            putExtra("com.termux.RUN_COMMAND_PATH", "/data/data/com.termux/files/usr/bin/bash")
            putExtra("com.termux.RUN_COMMAND_ARGUMENTS", arrayOf("-c", script))
            putExtra("com.termux.RUN_COMMAND_WORKDIR", "/data/data/com.termux/files/home")
            putExtra("com.termux.RUN_COMMAND_BACKGROUND", !foreground)
            putExtra("com.termux.RUN_COMMAND_SESSION_ACTION", "0")
        }
        try {
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i)
        } catch (e: Exception) {
            toast("Termux refused. Run the prep command in Termux first.")
        }
    }

    // ---------------------------------------------------------------- Helpers

    private fun ping(): Boolean = try {
        val c = URL("http://127.0.0.1:$port/api/ping").openConnection() as HttpURLConnection
        c.connectTimeout = 800
        c.readTimeout = 800
        val ok = c.responseCode == 200
        c.disconnect()
        ok
    } catch (e: Exception) {
        false
    }

    private fun lanIp(): String? = try {
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback }
            .flatMap { it.inetAddresses.toList() }
            .firstOrNull { it is Inet4Address && !it.isLoopbackAddress }
            ?.hostAddress
    } catch (e: Exception) {
        null
    }

    private fun readAsset(name: String): String =
        assets.open(name).bufferedReader().use { it.readText() }

    private fun copy(value: String, msg: String) {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("freellm", value))
        toast(msg)
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
}
