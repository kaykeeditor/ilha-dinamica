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
import android.os.PowerManager
import android.view.Gravity
import android.view.MotionEvent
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
import kotlin.math.roundToInt

/**
 * Draws the island. An accessibility overlay sits above the status bar, where the camera is,
 * and still takes taps there. It reads no screen content.
 */
class IslandService : AccessibilityService() {

    private var windowManager: WindowManager? = null
    private var view: ComposeView? = null
    private var owner = OverlayOwner()
    private val expanded = mutableStateOf(false)
    private val geometry = mutableStateOf(Geometry())
    private var receiving = false

    private val params = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
    }

    private val power = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (!Prefs.on(context, Prefs.CHARGING)) return
            val level = getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            IslandState.show(IslandContent.Charging(level), millis = 3000)
        }
    }

    private val powerSave = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            IslandState.powerSave.value = getSystemService(PowerManager::class.java).isPowerSaveMode
        }
    }

    override fun onServiceConnected() {
        // A lifecycle cannot restart once destroyed, so each connection gets a fresh one.
        tearDown()
        owner = OverlayOwner()
        val wm = getSystemService(WindowManager::class.java)
        windowManager = wm
        owner.start()
        val compose = ComposeView(this).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setContent {
                IslandRoot(geometry.value, expanded) { performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS) }
            }
            // A tap anywhere else on the screen folds the island back.
            setOnTouchListener { _, event ->
                if (event.action == MotionEvent.ACTION_OUTSIDE) {
                    expanded.value = false
                    true
                } else {
                    false
                }
            }
        }
        view = compose
        place()
        wm.addView(compose, params)
        ContextCompat.registerReceiver(this, power, IntentFilter(Intent.ACTION_POWER_CONNECTED), ContextCompat.RECEIVER_NOT_EXPORTED)
        IslandState.powerSave.value = getSystemService(PowerManager::class.java).isPowerSaveMode
        ContextCompat.registerReceiver(
            this, powerSave, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        receiving = true
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        place()
        view?.let { windowManager?.updateViewLayout(it, params) }
    }

    /** Centres the island on the front camera's cutout. */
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
        val height = (2 * centerY / density - 4).coerceIn(26f, 36f)

        params.x = (centerX - bounds.width() / 2f).roundToInt()
        params.y = (centerY - height * density / 2).roundToInt().coerceAtLeast(0)
        geometry.value = Geometry(
            // In landscape the camera is at the side and the space belongs to games and video.
            visible = bounds.height() > bounds.width(),
            compactHeight = height.dp,
            cameraGap = ((camera?.width() ?: 0) / density + 16).dp,
            maxWidth = (bounds.width() / density - 24).dp,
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
        view?.let { runCatching { windowManager?.removeViewImmediate(it) } }
        view = null
        if (receiving) {
            unregisterReceiver(power)
            unregisterReceiver(powerSave)
            receiving = false
        }
        owner.stop()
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
