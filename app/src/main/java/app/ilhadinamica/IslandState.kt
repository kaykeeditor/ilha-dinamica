package app.ilhadinamica

import android.app.ActivityOptions
import android.app.Notification
import android.content.Intent
import android.app.PendingIntent
import android.content.Context
import android.graphics.Bitmap
import android.media.session.MediaController
import android.os.Build
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow

sealed interface IslandContent {
    data class Media(
        val title: String,
        val artist: String,
        val art: Bitmap?,
        val playing: Boolean,
        val open: PendingIntent?,
    ) : IslandContent

    data class Alert(
        val app: String,
        val title: String,
        val text: String,
        val icon: Bitmap?,
        val open: PendingIntent?,
        /** The notification's own reply action (WhatsApp, Telegram…), when it offers one. */
        val reply: Notification.Action? = null,
    ) : IslandContent

    data class Charging(val level: Int) : IslandContent

    /** The battery ran low: the little robot taps the island and says it's tired. */
    data class LowBattery(val level: Int) : IslandContent

    /** A notification from the Claude app, such as a session that finished or needs an answer. */
    data class Claude(
        val title: String,
        val text: String,
        val open: PendingIntent?,
        val actions: List<IslandAction> = emptyList(),
    ) : IslandContent
}

/** A notification button, such as Approve or Deny, shown on the island. */
data class IslandAction(val label: String, val intent: PendingIntent?)

/** Shared between the two services and the settings screen; all of them run in one process. */
object IslandState {
    val media = MutableStateFlow<IslandContent.Media?>(null)
    val flash = MutableStateFlow<IslandContent?>(null)

    /** With Battery Saver on, the island drops its looping and decorative animations. */
    val powerSave = MutableStateFlow(false)

    /** The look chosen in Personalizar; the island and the preview both follow it live. */
    val style = MutableStateFlow(IslandStyle())
    private var styleLoaded = false

    fun loadStyle(context: Context) {
        if (styleLoaded) return
        styleLoaded = true
        style.value = IslandStyle.load(context)
    }

    /** Applies a style at once; [persist] also saves it (skip while a slider is still moving). */
    fun setStyle(context: Context, next: IslandStyle, persist: Boolean = true) {
        style.value = next
        if (persist) next.save(context)
    }

    @Volatile
    var controls: MediaController.TransportControls? = null
        private set

    private val main = Handler(Looper.getMainLooper())
    private val clear = Runnable { flash.value = null }

    fun show(content: IslandContent, millis: Long) {
        flash.value = content
        main.removeCallbacks(clear)
        main.postDelayed(clear, millis)
    }

    fun dismiss() {
        main.removeCallbacks(clear)
        flash.value = null
    }

    /** The message being answered from the island; the reply screen reads it. */
    @Volatile
    var replyTo: IslandContent.Alert? = null

    /** Opens the reply card for [alert]. Bound system services may start activities from the background. */
    fun startReply(context: Context, alert: IslandContent.Alert) {
        replyTo = alert
        dismiss()
        context.startActivity(
            Intent(context, ReplyActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION),
        )
    }

    fun setMedia(content: IslandContent.Media?, transport: MediaController.TransportControls?) {
        media.value = content
        controls = transport
    }
}

object Prefs {
    const val MEDIA = "media"
    const val ALERTS = "alerts"
    const val CHARGING = "charging"
    const val LOW_BATTERY = "low_battery"
    const val CLAUDE = "claude"

    private fun prefs(context: Context) = context.getSharedPreferences("ilha", Context.MODE_PRIVATE)

    fun on(context: Context, key: String) = prefs(context).getBoolean(key, true)

    fun set(context: Context, key: String, value: Boolean) {
        prefs(context).edit().putBoolean(key, value).apply()
        if (key == MEDIA && !value) IslandState.setMedia(null, null)
    }
}

/** Opens what a notification or player points to. Bound system services may start activities from the background. */
fun PendingIntent.launch() {
    val options = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        ActivityOptions.makeBasic()
            .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
            .toBundle()
    } else {
        null
    }
    runCatching { send(null, 0, null, null, null, null, options) }
}
