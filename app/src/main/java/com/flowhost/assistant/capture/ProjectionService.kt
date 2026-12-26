package com.flowhost.assistant.capture

import android.annotation.SuppressLint
import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.*
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.*
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.flowhost.assistant.MainActivity
import com.flowhost.assistant.data.ScreenshotStore
import kotlin.math.abs

class ProjectionService : Service() {
    private val main = Handler(Looper.getMainLooper())
    private val thread = HandlerThread("capture")
    private lateinit var worker: Handler
    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null
    private var reader: ImageReader? = null   // worker thread only
    private var frame: Image? = null          // worker thread only
    private var button: TextView? = null
    private var busy = false
    @Volatile private var contentVisible = true
    private val watcher = ResultWatcher()

    // Watches for the result list; the user scrolls, the app saves each new position.
    private val tick = object : Runnable {
        override fun run() {
            var wait = 600L
            runCatching {
                val image = frame ?: return@runCatching
                val signature = watcher.check(image) ?: return@runCatching
                if (!contentVisible || !PubgForegroundDetector(this@ProjectionService).isPubgForeground()) return@runCatching
                val bitmap = image.toBitmap()
                try { ScreenshotStore(this@ProjectionService).save(bitmap) } finally { bitmap.recycle() }
                watcher.markSaved(signature)
                val n = watcher.count
                val width = image.width
                val height = image.height
                val scroller = ScrollService.instance
                if (scroller != null) wait = 2500L   // let the gesture finish and the list settle
                main.post {
                    if (!busy) button?.text = "✅$n"
                    scroller?.scroll(width * 0.69f, height * 0.86f, height * 0.86f - height * (3 * watcher.groupHeightFraction))
                }
            }
            worker.postDelayed(this, wait)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        thread.start()
        worker = Handler(thread.looper)
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "FLOW HOST monitoring", NotificationManager.IMPORTANCE_LOW))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> if (projection == null) try { start(intent) } catch (e: Exception) {
                toast("Ekran olishni boshlab bo'lmadi: ${e.message}")
                stopSelf()
            }
            else -> stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun screen() = DisplayMetrics().also {
        @Suppress("DEPRECATION")
        (getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealMetrics(it)
    }

    private fun start(intent: Intent) {
        ServiceCompat.startForeground(this, 1201, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        @Suppress("DEPRECATION")
        val data = intent.getParcelableExtra<Intent>(EXTRA_DATA) ?: error("ruxsat ma'lumoti yo'q")
        val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val p = manager.getMediaProjection(intent.getIntExtra(EXTRA_RESULT_CODE, 0), data) ?: error("ruxsat yo'q")
        projection = p
        p.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() {
                if (running) toast("Ekran olish to'xtadi. Qayta Boshlash bosing.")
                stopSelf()
            }
            override fun onCapturedContentResize(width: Int, height: Int) { resize(width, height) }
            override fun onCapturedContentVisibilityChanged(isVisible: Boolean) { contentVisible = isVisible }
        }, main)
        val m = screen()
        val r = newReader(m.widthPixels, m.heightPixels)
        worker.post { reader = r }
        display = p.createVirtualDisplay("FlowHostCapture", m.widthPixels, m.heightPixels, m.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, r.surface, null, null)
        showButton()
        running = true
        worker.post(tick)
    }

    // Keep only the newest frame; convert it to a Bitmap only when the user asks.
    private fun newReader(w: Int, h: Int) = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 3).apply {
        setOnImageAvailableListener({ source ->
            try {
                source.acquireLatestImage()?.let { frame?.close(); frame = it }
            } catch (_: IllegalStateException) { }
        }, worker)
    }

    // Android 14+ allows one createVirtualDisplay per session, so resize the existing one.
    private fun resize(w: Int, h: Int) = worker.post {
        val old = reader
        if (w <= 0 || h <= 0 || (old != null && old.width == w && old.height == h)) return@post
        val next = newReader(w, h)
        frame?.close(); frame = null
        display?.resize(w, h, screen().densityDpi)
        display?.surface = next.surface
        reader = next
        old?.close()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (Build.VERSION.SDK_INT < 34 && projection != null) screen().let { resize(it.widthPixels, it.heightPixels) }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showButton() {
        if (!Settings.canDrawOverlays(this)) return
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val size = (52 * resources.displayMetrics.density).toInt()
        val params = WindowManager.LayoutParams(size, size, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT).apply {
            gravity = Gravity.TOP or Gravity.START
            y = size * 2
        }
        val view = TextView(this).apply {
            text = "📸"; textSize = 24f; gravity = Gravity.CENTER
            setBackgroundColor(Color.argb(150, 16, 27, 44))
        }
        var downX = 0f; var downY = 0f; var startX = 0; var startY = 0; var moved = false
        view.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { downX = e.rawX; downY = e.rawY; startX = params.x; startY = params.y; moved = false }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - downX; val dy = e.rawY - downY
                    if (moved || abs(dx) > 16 || abs(dy) > 16) {
                        moved = true
                        params.x = startX + dx.toInt(); params.y = startY + dy.toInt()
                        wm.updateViewLayout(view, params)
                    }
                }
                MotionEvent.ACTION_UP -> if (!moved) capture()
            }
            true
        }
        wm.addView(view, params)
        button = view
    }

    private fun capture() {
        if (busy) return
        busy = true
        worker.post {
            val detector = PubgForegroundDetector(this)
            val inPubg = contentVisible &&
                runCatching { detector.isPubgForeground() }.getOrDefault(false)
            main.post {
                if (!running) return@post
                if (!inPubg) {
                    busy = false
                    toast("PUBG aniqlanmadi. Oxirgi ilova: ${detector.lastApp}")
                } else shoot()
            }
        }
    }

    private fun shoot() {
        button?.visibility = View.INVISIBLE
        // Wait until a frame without the button has been delivered.
        main.postDelayed({
            worker.post {
                val result = runCatching {
                    val bitmap = (frame ?: error("kadr hali kelmadi, qayta bosing")).toBitmap()
                    try { ScreenshotStore(this).save(bitmap) } finally { bitmap.recycle() }
                }
                main.post {
                    result.exceptionOrNull()?.let { toast("Saqlanmadi: ${it.message}") }
                    button?.visibility = View.VISIBLE
                    button?.text = if (result.isSuccess) "✅" else "❌"
                    main.postDelayed({ button?.text = "📸"; busy = false }, 1000)
                }
            }
        }, 400)
    }

    private fun Image.toBitmap(): Bitmap {
        val plane = planes[0]
        val source = plane.buffer.apply { rewind() }
        val buffer = java.nio.ByteBuffer.allocateDirect(plane.rowStride * height)
        buffer.put(source)
        buffer.rewind()
        val padded = Bitmap.createBitmap(plane.rowStride / plane.pixelStride, height, Bitmap.Config.ARGB_8888)
        padded.copyPixelsFromBuffer(buffer)
        val cropped = Bitmap.createBitmap(padded, 0, 0, width, height)
        if (cropped !== padded) padded.recycle()
        return cropped
    }

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()

    private fun notification(): Notification {
        val open = PendingIntent.getActivity(this, 1, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(this, 2, Intent(this, ProjectionService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, CHANNEL)
            .setContentTitle("FLOW HOST Assistant")
            .setContentText("Monitoring faol. PUBG ustidagi 📸 tugmasini bosing.")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setContentIntent(open)
            .addAction(0, "To'xtatish", stop)
            .setOngoing(true).build()
    }

    override fun onDestroy() {
        running = false
        main.removeCallbacksAndMessages(null)
        button?.let { (getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeView(it) }
        button = null
        display?.release(); display = null
        val p = projection; projection = null
        p?.stop()
        worker.removeCallbacks(tick)
        worker.post { frame?.close(); frame = null; reader?.close(); reader = null }
        thread.quitSafely()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.flowhost.assistant.START"
        const val ACTION_STOP = "com.flowhost.assistant.STOP"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_DATA = "projection_data"
        private const val CHANNEL = "flow_host_monitor"
        @Volatile private var running = false
        fun isRunning(context: Context) = running
    }
}
