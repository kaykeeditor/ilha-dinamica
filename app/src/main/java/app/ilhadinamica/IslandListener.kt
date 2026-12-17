package app.ilhadinamica

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.graphics.drawable.toBitmap

/** Reads the active player and new notifications. The system keeps it bound, so no foreground service is needed. */
class IslandListener : NotificationListenerService() {

    private var sessions: MediaSessionManager? = null
    private var controller: MediaController? = null
    private val component by lazy { ComponentName(this, IslandListener::class.java) }
    private val appCache = HashMap<String, Pair<String, Bitmap?>>()
    private val alerted = HashSet<String>()
    private val claudeSeen = HashMap<String, String>()

    private val callback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = publish()
        override fun onMetadataChanged(metadata: MediaMetadata?) = publish()
        override fun onSessionDestroyed() = pick(sessions?.getActiveSessions(component))
    }

    private val sessionsChanged = MediaSessionManager.OnActiveSessionsChangedListener { pick(it) }

    override fun onListenerConnected() {
        val manager = getSystemService(MediaSessionManager::class.java)
        sessions = manager
        manager.addOnActiveSessionsChangedListener(sessionsChanged, component)
        pick(manager.getActiveSessions(component))
    }

    override fun onListenerDisconnected() {
        sessions?.removeOnActiveSessionsChangedListener(sessionsChanged)
        controller?.unregisterCallback(callback)
        controller = null
        IslandState.setMedia(null, null)
    }

    private fun pick(list: List<MediaController>?) {
        val next = list?.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: list?.firstOrNull()
        if (next?.sessionToken != controller?.sessionToken) {
            controller?.unregisterCallback(callback)
            controller = next
            next?.registerCallback(callback)
        }
        publish()
    }

    private fun publish() {
        val c = controller
        val meta = c?.metadata
        val state = c?.playbackState?.state
        val alive = state == PlaybackState.STATE_PLAYING ||
            state == PlaybackState.STATE_BUFFERING ||
            state == PlaybackState.STATE_PAUSED
        if (c == null || meta == null || !alive || !Prefs.on(this, Prefs.MEDIA)) {
            IslandState.setMedia(null, null)
            return
        }
        // Music has album art; video and other players often send only a display icon.
        val art = meta.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: meta.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        IslandState.setMedia(
            IslandContent.Media(
                title = meta.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty(),
                artist = (meta.getString(MediaMetadata.METADATA_KEY_ARTIST)
                    ?: meta.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)).orEmpty(),
                art = art?.let(::small),
                playing = state != PlaybackState.STATE_PAUSED,
                open = c.sessionActivity,
            ),
            c.transportControls,
        )
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val n = sbn.notification
        val (app, icon) = appInfo(sbn.packageName)
        val claude = sbn.packageName == CLAUDE_PACKAGE || app == "Claude"
        if (sbn.packageName == packageName) return
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        if (claude) {
            postClaude(sbn)
            return
        }
        if (!Prefs.on(this, Prefs.ALERTS)) return
        // The system's own low battery warning: the robot on the island already says it.
        val lowBattery = sbn.packageName == "com.android.systemui" &&
            (sbn.tag == "low_battery" || n.channelId == "LOWBAT" || n.channelId == "BAT")
        if (lowBattery && Prefs.on(this, Prefs.LOW_BATTERY)) return
        if (sbn.isOngoing) return
        if (n.category in quietCategories) return
        if (n.flags and Notification.FLAG_ONLY_ALERT_ONCE != 0 && sbn.key in alerted) return

        val ranking = Ranking()
        if (currentRanking.getRanking(sbn.key, ranking) && ranking.importance < NotificationManager.IMPORTANCE_DEFAULT) return

        val title = n.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: return
        val text = n.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val locked = getSystemService(KeyguardManager::class.java).isKeyguardLocked
        alerted += sbn.key
        // The same quick-reply action the notification shade offers (WhatsApp, Telegram…). Never on a locked
        // phone: a reply would be sent in the owner's name by anyone holding it.
        val replyAction = if (locked) null else n.actions.orEmpty().firstOrNull { action ->
            action.actionIntent != null && action.remoteInputs.orEmpty().any { it.allowFreeFormInput }
        }

        IslandState.show(
            IslandContent.Alert(
                app = app,
                // On the lock screen, keep what the message says private.
                title = if (locked) app else title,
                text = if (locked) "Nova notificação" else text,
                icon = icon,
                open = n.contentIntent,
                reply = replyAction,
            ),
            // A message you can answer stays a little longer, to give time to tap Responder.
            millis = if (replyAction != null) 8000 else 4500,
        )
    }

    /**
     * Claude's notifications skip the filters for ordinary apps: a request for approval can be ongoing
     * or come in a category those filters drop. Only a repeat of the same text is skipped.
     */
    private fun postClaude(sbn: StatusBarNotification) {
        if (!Prefs.on(this, Prefs.CLAUDE)) return
        val n = sbn.notification
        val title = n.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: "Claude"
        val text = n.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val seen = "$title\n$text"
        if (claudeSeen[sbn.key] == seen) return
        claudeSeen[sbn.key] = seen

        val locked = getSystemService(KeyguardManager::class.java).isKeyguardLocked
        // Buttons such as Approve and Deny act on the computer, so they never show on a locked phone.
        val actions = if (locked) emptyList() else n.actions.orEmpty()
            .filter { it.remoteInputs.isNullOrEmpty() && it.actionIntent != null && !it.title.isNullOrBlank() }
            .take(2)
            .map { IslandAction(it.title.toString(), it.actionIntent) }

        IslandState.show(
            IslandContent.Claude(
                title = if (locked) "Claude" else title,
                text = if (locked) "Tem novidade para você" else text,
                open = n.contentIntent,
                actions = actions,
            ),
            // Long enough to read and answer a request; a plain message goes sooner.
            millis = if (actions.isEmpty()) 8000 else 25000,
        )
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        alerted -= sbn.key
        claudeSeen -= sbn.key
        // An answered request disappears from the island too.
        val shown = IslandState.flash.value
        if (shown is IslandContent.Claude && shown.open != null && shown.open == sbn.notification.contentIntent) {
            IslandState.dismiss()
        }
    }

    private fun appInfo(pkg: String): Pair<String, Bitmap?> = appCache.getOrPut(pkg) {
        runCatching {
            val info = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(info).toString() to
                packageManager.getApplicationIcon(info).toBitmap(96, 96)
        }.getOrDefault(pkg to null)
    }

    private fun small(bitmap: Bitmap): Bitmap = runCatching {
        if (bitmap.width <= 160) bitmap else Bitmap.createScaledBitmap(bitmap, 160, 160 * bitmap.height / bitmap.width, true)
    }.getOrDefault(bitmap)

    private companion object {
        const val CLAUDE_PACKAGE = "com.anthropic.claude"

        val quietCategories = setOf(
            Notification.CATEGORY_TRANSPORT,
            Notification.CATEGORY_PROGRESS,
            Notification.CATEGORY_SERVICE,
            Notification.CATEGORY_STATUS,
            Notification.CATEGORY_SYSTEM,
        )
    }
}
