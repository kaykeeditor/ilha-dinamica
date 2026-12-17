package app.ilhadinamica

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Draws the island in two accessibility overlays, which sit above the status bar where the camera is.
 * It reads no screen content.
 *
 * The drawing window has a fixed size and never takes touches: resizing a window while it animates
 * made the island slide in from the side. A second, invisible window covers only the island and hands
 * its touches to the drawing, so everywhere else the screen works as usual.
 */
class IslandService : AccessibilityService() {

    private var windowManager: WindowManager? = null
    private var view: ComposeView? = null
    private var touch: View? = null
    private var owner = OverlayOwner()
    private val expanded = mutableStateOf(false)
    private val geometry = mutableStateOf(Geometry())
    private var receiving = false

    private val main = Handler(Looper.getMainLooper())
    private var pendingBounds: Rect? = null
    private var touchBounds: Rect? = null

    private val drawParams = overlayParams(
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
    )
    private val touchParams = overlayParams(
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
    ).apply {
        width = 1
        height = 1
    }

    private val power = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (!Prefs.on(context, Prefs.CHARGING)) return
            val level = getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            IslandState.show(IslandContent.Charging(level), millis = 3000)
        }
    }

    /** Sent once by the system when the battery gets low (15% on Samsung), so nothing polls the battery. */
    private val batteryLow = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (!Prefs.on(context, Prefs.LOW_BATTERY)) return
            // The level the system just announced (the last battery broadcast), the same number it warns about.
            val status = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val raw = status?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = status?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val level = if (raw >= 0 && scale > 0) raw * 100 / scale
            else getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            IslandState.show(IslandContent.LowBattery(level), millis = 4500)
        }
    }

    private val powerSave = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            IslandState.powerSave.value = getSystemService(PowerManager::class.java).isPowerSaveMode
        }
    }

    /** Moves the touch window onto the island. Waits for the island to stop moving, so it isn't resized every frame. */
    private val applyBounds = Runnable {
        val wm = windowManager ?: return@Runnable
        val t = touch ?: return@Runnable
        val b = pendingBounds
        touchBounds = b
        if (b == null || b.isEmpty) {
            touchParams.flags = touchParams.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            touchParams.width = 1
            touchParams.height = 1
        } else {
            touchParams.flags = touchParams.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
            touchParams.x = drawParams.x + b.left
            touchParams.y = drawParams.y + b.top
            touchParams.width = b.width()
            touchParams.height = b.height()
        }
        runCatching { wm.updateViewLayout(t, touchParams) }
    }

    private fun onIslandBounds(bounds: Rect?) {
        if (bounds == pendingBounds) return
        pendingBounds = bounds
        main.removeCallbacks(applyBounds)
        main.postDelayed(applyBounds, if (bounds == null) 0 else 60)
    }

    override fun onServiceConnected() {
        // A lifecycle cannot restart once destroyed, so each connection gets a fresh one.
        tearDown()
        owner = OverlayOwner()
        IslandState.loadStyle(this)
        val wm = getSystemService(WindowManager::class.java)
        windowManager = wm
        owner.start()
        val compose = ComposeView(this).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setContent {
                IslandRoot(
                    g = geometry.value,
                    expanded = expanded,
                    onPullDown = { performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS) },
                    onBounds = ::onIslandBounds,
                )
            }
        }
        val catcher = View(this).apply {
            setOnTouchListener { _, event ->
                if (event.action == MotionEvent.ACTION_OUTSIDE) {
                    // A tap anywhere else on the screen folds the island back.
                    expanded.value = false
                    return@setOnTouchListener true
                }
                val b = touchBounds ?: return@setOnTouchListener false
                val copy = MotionEvent.obtain(event)
                copy.offsetLocation(b.left.toFloat(), b.top.toFloat())
                compose.dispatchTouchEvent(copy)
                copy.recycle()
                true
            }
        }
        view = compose
        touch = catcher
        place()
        wm.addView(compose, drawParams)
        wm.addView(catcher, touchParams)
        ContextCompat.registerReceiver(this, power, IntentFilter(Intent.ACTION_POWER_CONNECTED), ContextCompat.RECEIVER_NOT_EXPORTED)
        ContextCompat.registerReceiver(this, batteryLow, IntentFilter(Intent.ACTION_BATTERY_LOW), ContextCompat.RECEIVER_NOT_EXPORTED)
        IslandState.powerSave.value = getSystemService(PowerManager::class.java).isPowerSaveMode
        ContextCompat.registerReceiver(
            this, powerSave, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        receiving = true
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        place()
        view?.let { windowManager?.updateViewLayout(it, drawParams) }
        main.post(applyBounds)
    }

    /** Centres the drawing window on the front camera's cutout. */
    private fun place() {
        val wm = windowManager ?: return
        val metrics = wm.currentWindowMetrics
        val bounds = metrics.bounds
        val density = resources.displayMetrics.density
        val camera: Rect? = metrics.windowInsets.displayCutout?.boundingRects
            ?.filter { it.top <= bounds.height() / 8 }
            ?.minByOrNull { abs(it.centerX() - bounds.width() / 2) }

        val centerX = camera?.exactCenterX() ?: (bounds.width() / 2f)
        val centerY = camera?.exactCenterY() ?: (20 * density)
        val compact = (2 * centerY / density - 4).coerceIn(26f, 36f)
        val windowWidth = min(bounds.width() / density - 24, 384f)
        val windowHeight = compact + ISLAND_ROOM_BELOW

        drawParams.width = (windowWidth * density).roundToInt()
        drawParams.height = (windowHeight * density).roundToInt()
        drawParams.x = (centerX - drawParams.width / 2f).roundToInt()
        drawParams.y = (centerY - compact * density / 2).roundToInt().coerceAtLeast(0)
        geometry.value = Geometry(
            // In landscape the camera is at the side and the space belongs to games and video.
            visible = bounds.height() > bounds.width(),
            compactHeight = compact.dp,
            cameraGap = ((camera?.width() ?: 0) / density + 16).dp,
            maxWidth = windowWidth.dp,
            windowHeight = windowHeight.dp,
        )
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        tearDown()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        tearDown()
        super.onDestroy()
    }

    private fun tearDown() {
        main.removeCallbacks(applyBounds)
        view?.let { runCatching { windowManager?.removeViewImmediate(it) } }
        touch?.let { runCatching { windowManager?.removeViewImmediate(it) } }
        view = null
        touch = null
        touchBounds = null
        pendingBounds = null
        if (receiving) {
            unregisterReceiver(power)
            unregisterReceiver(batteryLow)
            unregisterReceiver(powerSave)
            receiving = false
        }
        owner.stop()
    }

    private companion object {
        /** Room below the camera for the largest card (a Claude request at 115%: 2-line title, 3-line text, buttons), in dp. */
        const val ISLAND_ROOM_BELOW = 235f

        fun overlayParams(flags: Int) = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            flags or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
    }
}

/** Compose needs a lifecycle and saved state to live in a window that no activity owns. */
private class OverlayOwner : SavedStateRegistryOwner {
    private val registry = LifecycleRegistry(this)
    private val saved = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry: SavedStateRegistry get() = saved.savedStateRegistry

    fun start() {
        if (registry.currentState != Lifecycle.State.INITIALIZED) return
        saved.performRestore(null)
        registry.currentState = Lifecycle.State.RESUMED
    }

    fun stop() {
        if (registry.currentState.isAtLeast(Lifecycle.State.CREATED)) {
            registry.currentState = Lifecycle.State.DESTROYED
        }
    }
}
