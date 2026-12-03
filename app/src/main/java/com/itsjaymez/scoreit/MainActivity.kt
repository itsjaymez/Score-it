package com.itsjaymez.scoreit

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.webkit.WebViewAssetLoader
import java.io.File
import java.io.FileInputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread
import kotlin.math.abs
import kotlin.math.sqrt

/** The newest page on GitHub. The app downloads it in the background so updates arrive without a reinstall. */
private const val LIVE_PAGE_URL =
    "https://raw.githubusercontent.com/itsjaymez/Score-it/main/app/src/main/assets/index.html"

/**
 * Score It is one web page (assets/index.html) running in a WebView.
 * This activity adds what a web page can't do well on Android:
 * crisp haptics, the accelerometer for shake-to-roll, the back button,
 * keeping the screen awake during a game, and system bar colours.
 */
class MainActivity : ComponentActivity(), SensorEventListener {

    private lateinit var root: FrameLayout
    private lateinit var web: WebView
    private var sensors: SensorManager? = null
    private var accel: Sensor? = null
    private var lastMagnitude = -1f
    private var lastShakeSent = 0L
    private var lastHaptic = 0L
    private val livePage: File by lazy { File(filesDir, "live/index.html") }
    @Volatile private var updateReady = false
    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= 31) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Phones stay upright; tablets can turn to suit the table.
        if (resources.configuration.smallestScreenWidthDp < 600) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }

        root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        web = WebView(this).apply {
            setBackgroundColor(Color.BLACK)
            overScrollMode = View.OVER_SCROLL_NEVER
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false
            isHapticFeedbackEnabled = true
        }
        root.addView(web, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        setContentView(root)

        // Keep the page clear of the status bar, navigation bar and camera cutout.
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val b = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            v.setPadding(b.left, b.top, b.right, b.bottom)
            WindowInsetsCompat.CONSUMED
        }

        dropStalePageAfterReinstall()

        // Serve the page from a fixed https origin so its saved games (localStorage) stay put.
        // If a newer page was downloaded from GitHub, serve that instead of the one bundled in the APK.
        val assets = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()
        web.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                if (request.url.host == "appassets.androidplatform.net" && request.url.path == "/assets/index.html" && livePage.exists()) {
                    return runCatching { WebResourceResponse("text/html", "utf-8", FileInputStream(livePage)) }.getOrNull()
                        ?: assets.shouldInterceptRequest(request.url)
                }
                return assets.shouldInterceptRequest(request.url)
            }
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                request.url.host != "appassets.androidplatform.net"
        }
        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            allowFileAccess = false
            setSupportZoom(false)
            textZoom = 100
        }
        web.addJavascriptInterface(Bridge(), "ScoreNative")
        if (savedInstanceState == null) web.loadUrl("https://appassets.androidplatform.net/assets/index.html")
        else web.restoreState(savedInstanceState)

        // Back closes the open sheet, tray or game first; on the home screen it leaves the app.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                web.evaluateJavascript("(window.__nativeBack && window.__nativeBack()) ? 'yes' : 'no'") { handled ->
                    if (handled?.contains("yes") != true) finish()
                }
            }
        })

        sensors = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        accel = sensors?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        checkForUpdate()
    }

    // ---------- live updates ----------
    /** A freshly installed APK carries its own page, so forget any page downloaded for the old one. */
    private fun dropStalePageAfterReinstall() {
        val prefs = getSharedPreferences("live", MODE_PRIVATE)
        val installed = runCatching { packageManager.getPackageInfo(packageName, 0).lastUpdateTime }.getOrDefault(0L)
        if (prefs.getLong("apkInstalledAt", -1L) != installed) {
            livePage.delete()
            prefs.edit().putLong("apkInstalledAt", installed).apply()
        }
    }

    private fun currentPage(): String = runCatching {
        if (livePage.exists()) livePage.readText() else assets.open("index.html").bufferedReader().use { it.readText() }
    }.getOrDefault("")

    /** Downloads the newest page in the background; the page reloads into it when nothing is open. */
    private fun checkForUpdate(fromUser: Boolean = false) {
        thread(name = "page-update") {
            val fresh = runCatching {
                val conn = URL(LIVE_PAGE_URL + "?t=" + System.currentTimeMillis()).openConnection() as HttpURLConnection
                conn.connectTimeout = 8000
                conn.readTimeout = 15000
                conn.setRequestProperty("Cache-Control", "no-cache")
                try {
                    if (conn.responseCode == 200) conn.inputStream.bufferedReader().use { it.readText() } else null
                } finally { conn.disconnect() }
            }.getOrNull()
            // Only accept a complete Score It page.
            val valid = fresh != null && fresh.length > 20000 && fresh.contains("ScoreNative") && fresh.trimEnd().endsWith("</html>")
            val result = when {
                !valid -> "offline"
                fresh == currentPage() -> "current"
                else -> {
                    livePage.parentFile?.mkdirs()
                    val tmp = File(livePage.parentFile, "index.tmp")
                    tmp.writeText(fresh!!)
                    if (tmp.renameTo(livePage)) { updateReady = true; "ready" } else "offline"
                }
            }
            runOnUiThread {
                if (result == "ready") web.evaluateJavascript("window.__updateReady && window.__updateReady()", null)
                if (fromUser) web.evaluateJavascript("window.__updateChecked && window.__updateChecked('$result')", null)
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        web.saveState(outState)
    }

    override fun onResume() {
        super.onResume()
        web.onResume()
        accel?.let { sensors?.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
    }

    override fun onPause() {
        sensors?.unregisterListener(this)
        web.onPause()
        super.onPause()
    }

    // ---------- shake ----------
    override fun onSensorChanged(event: SensorEvent) {
        val (x, y, z) = Triple(event.values[0], event.values[1], event.values[2])
        val magnitude = sqrt(x * x + y * y + z * z)
        if (lastMagnitude >= 0f) {
            val delta = abs(magnitude - lastMagnitude)
            val now = SystemClock.uptimeMillis()
            // The page applies the sensitivity setting; only pass on real jolts.
            if (delta > 8f && now - lastShakeSent > 150) {
                lastShakeSent = now
                web.evaluateJavascript("window.__nativeShake && window.__nativeShake($delta)", null)
            }
        }
        lastMagnitude = magnitude
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    // ---------- haptics ----------
    private fun haptic(kind: String, strength: Float) {
        val now = SystemClock.uptimeMillis()
        val isTick = kind == "tick" || kind == "clack" || kind == "light"
        if (isTick && now - lastHaptic < 12) return // keep fast spins crisp instead of a buzz
        lastHaptic = now

        val v = vibrator
        if (Build.VERSION.SDK_INT >= 30 && v != null) {
            val (primitive, scale) = when (kind) {
                "tick" -> VibrationEffect.Composition.PRIMITIVE_LOW_TICK to 0.7f
                "tickStrong" -> VibrationEffect.Composition.PRIMITIVE_TICK to 1f
                "grab" -> VibrationEffect.Composition.PRIMITIVE_TICK to 0.55f
                "light" -> VibrationEffect.Composition.PRIMITIVE_LOW_TICK to 0.5f
                "clack" -> VibrationEffect.Composition.PRIMITIVE_TICK to (0.25f + 0.6f * strength)
                "undo" -> VibrationEffect.Composition.PRIMITIVE_TICK to 0.6f
                "round" -> VibrationEffect.Composition.PRIMITIVE_CLICK to 1f
                else -> VibrationEffect.Composition.PRIMITIVE_CLICK to 0.8f // commit
            }
            if (v.areAllPrimitivesSupported(primitive)) {
                v.vibrate(VibrationEffect.startComposition().addPrimitive(primitive, scale.coerceIn(0f, 1f)).compose())
                return
            }
        }
        val constant = when (kind) {
            "tick", "light", "clack" -> HapticFeedbackConstants.CLOCK_TICK
            "tickStrong", "grab", "undo" -> HapticFeedbackConstants.CONTEXT_CLICK
            "round" -> HapticFeedbackConstants.LONG_PRESS
            else -> if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY
        }
        web.performHapticFeedback(constant)
    }

    /** Methods the page calls as window.ScoreNative.*  (runs on a WebView thread). */
    inner class Bridge {
        @JavascriptInterface
        fun haptic(kind: String, strength: Double) {
            runOnUiThread { haptic(kind, strength.toFloat()) }
        }

        @JavascriptInterface
        fun hasMotion(): Boolean = accel != null

        @JavascriptInterface
        fun checkUpdate() = checkForUpdate(fromUser = true)

        @JavascriptInterface
        fun appVersion(): String = runCatching { packageManager.getPackageInfo(packageName, 0).versionName ?: "" }.getOrDefault("")

        @JavascriptInterface
        fun pageUpdated(): Boolean = livePage.exists()

        @JavascriptInterface
        fun keepAwake(on: Boolean) {
            runOnUiThread {
                if (on) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }

        @JavascriptInterface
        fun setBars(hex: String, light: Boolean) {
            runOnUiThread {
                val c = runCatching { Color.parseColor(hex) }.getOrDefault(Color.BLACK)
                root.setBackgroundColor(c)
                window.decorView.setBackgroundColor(c)
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = light
                    isAppearanceLightNavigationBars = light
                }
            }
        }
    }
}
