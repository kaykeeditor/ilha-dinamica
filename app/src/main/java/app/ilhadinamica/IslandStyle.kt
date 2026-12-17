package app.ilhadinamica

import android.content.Context
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

enum class IslandLook(val label: String) {
    CLASSIC("Clássico"),
    GLASS("Transparente"),
    ONE_UI("One UI"),
    /** Glass with the cover of what's playing as the music pill's background. */
    GLASS_PIC("Glass Pic"),
}

/** How the island looks and moves. Saved on the phone and applied live to the island and the preview. */
data class IslandStyle(
    val look: IslandLook = IslandLook.CLASSIC,
    /** 0 is a fully see-through island (only its content shows), 1 is solid. */
    val opacity: Float = 1f,
    /** A thin fixed line round the island. */
    val outline: Boolean = false,
    /** The light that runs round the border when a notification arrives. */
    val glow: Boolean = false,
    /** Size of the alert and Claude cards: 0.8 to 1.15, 1 is normal. */
    val cardScale: Float = 1f,
    /** Corner radius of the open cards, in dp. */
    val corner: Float = 28f,
    /** Room on each side of the camera in the small pill, in dp. */
    val side: Float = 40f,
    val bounce: Boolean = true,
    /** The small music pill shows the cover of what's playing behind the art and equaliser. */
    val coverBackground: Boolean = false,
    /** 1 is normal; higher is faster. */
    val speed: Float = 1f,
    /** ARGB colour for the equaliser and other highlights; null follows the wallpaper. */
    val accent: Long? = null,
) {
    val base: Color
        get() = when (look) {
            IslandLook.CLASSIC -> Color.Black
            IslandLook.GLASS, IslandLook.GLASS_PIC -> Color(0xFF101014)
            IslandLook.ONE_UI -> Color(0xFF2A2A2D)
        }

    val background: Color get() = base.copy(alpha = opacity.coerceIn(0f, 1f))

    /** Text needs a shadow to stay readable once the wallpaper shows through. */
    val seeThrough: Boolean get() = opacity < 0.6f

    /**
     * Picks a look and its matching background, outline, corners and cover setting, keeping the other
     * choices. The cover switch can still be changed afterwards, for example to add the cover to One UI.
     */
    fun withLook(next: IslandLook): IslandStyle = when (next) {
        IslandLook.CLASSIC -> copy(look = next, opacity = 1f, outline = false, corner = 28f, coverBackground = false)
        IslandLook.GLASS -> copy(look = next, opacity = 0.45f, outline = true, corner = 28f, coverBackground = false)
        IslandLook.ONE_UI -> copy(look = next, opacity = 0.92f, outline = true, corner = 32f, coverBackground = false)
        IslandLook.GLASS_PIC -> copy(look = next, opacity = 0.55f, outline = true, corner = 28f, coverBackground = true)
    }

    fun save(context: Context) {
        prefs(context).edit()
            .putString("look", look.name)
            .putFloat("opacity", opacity)
            .putBoolean("outline", outline)
            .putBoolean("glow", glow)
            .putFloat("corner", corner)
            .putFloat("cardScale", cardScale)
            .putFloat("side", side)
            .putBoolean("bounce", bounce)
            .putBoolean("cover", coverBackground)
            .putFloat("speed", speed)
            .putLong("accent", accent ?: NO_ACCENT)
            .apply()
    }

    companion object {
        private const val NO_ACCENT = 0L

        /** Highlight colours offered in the settings; null is the wallpaper's own. */
        val accents: List<Long?> = listOf(null, 0xFFD97757, 0xFF3E91FF, 0xFF4CD964, 0xFFFF6FAE, 0xFFFFFFFF)

        private fun prefs(context: Context) = context.getSharedPreferences("ilha_estilo", Context.MODE_PRIVATE)

        fun load(context: Context): IslandStyle {
            val p = prefs(context)
            val d = IslandStyle()
            return IslandStyle(
                look = runCatching { IslandLook.valueOf(p.getString("look", d.look.name)!!) }.getOrDefault(d.look),
                opacity = p.getFloat("opacity", d.opacity),
                outline = p.getBoolean("outline", d.outline),
                glow = p.getBoolean("glow", d.glow),
                corner = p.getFloat("corner", d.corner),
                cardScale = p.getFloat("cardScale", d.cardScale).coerceIn(0.8f, 1.15f),
                side = p.getFloat("side", d.side),
                bounce = p.getBoolean("bounce", d.bounce),
                coverBackground = p.getBoolean("cover", d.coverBackground),
                speed = p.getFloat("speed", d.speed),
                accent = p.getLong("accent", NO_ACCENT).takeIf { it != NO_ACCENT },
            )
        }
    }
}

val LocalIslandStyle = compositionLocalOf { IslandStyle() }
