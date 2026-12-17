package app.ilhadinamica

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class Geometry(
    val visible: Boolean = true,
    val compactHeight: Dp = 32.dp,
    val cameraGap: Dp = 28.dp,
    val maxWidth: Dp = 380.dp,
)

private val Charge = Color(0xFF4CD964)
private val ClaudeOrange = Color(0xFFD97757)
private val Soft = Color.White.copy(alpha = 0.62f)

@Composable
fun IslandRoot(g: Geometry, expanded: MutableState<Boolean>) {
    MaterialTheme(colorScheme = dynamicDarkColorScheme(LocalContext.current)) {
        val media by IslandState.media.collectAsState()
        val flash by IslandState.flash.collectAsState()
        val playing = media
        val current: IslandContent? = when {
            !g.visible -> null
            flash != null -> flash
            playing != null && (playing.playing || expanded.value) -> playing
            else -> null
        }
        LaunchedEffect(current == null) { if (current == null) expanded.value = false }

        // Keeps the last content on screen while the island shrinks away.
        var last by remember { mutableStateOf(current) }
        if (current != null) SideEffect { last = current }

        Box {
            AnimatedVisibility(
                visible = current != null,
                enter = scaleIn(initialScale = 0.4f, transformOrigin = TransformOrigin(0.5f, 0f)) + fadeIn(),
                exit = scaleOut(targetScale = 0.4f, transformOrigin = TransformOrigin(0.5f, 0f)) + fadeOut(),
            ) {
                (current ?: last)?.let { Pill(it, g, expanded) }
            }
        }
    }
}

@Composable
private fun Pill(c: IslandContent, g: Geometry, expanded: MutableState<Boolean>) {
    val claudeOpen = remember(c) { mutableStateOf(false) }
    val big = c is IslandContent.Alert ||
        (c is IslandContent.Media && expanded.value) ||
        (c is IslandContent.Claude && claudeOpen.value)
    val corner by animateDpAsState(if (big) 32.dp else g.compactHeight / 2, label = "corner")
    val width = minOf(g.maxWidth, 384.dp)

    Box(
        Modifier
            .animateContentSize(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow))
            .clip(RoundedCornerShape(corner))
            .background(Color.Black)
            .clickable(interactionSource = null, indication = null) {
                when (c) {
                    is IslandContent.Media -> expanded.value = !expanded.value
                    is IslandContent.Alert -> {
                        IslandState.dismiss()
                        c.open?.launch()
                    }
                    is IslandContent.Charging -> IslandState.dismiss()
                    is IslandContent.Claude -> {
                        IslandState.dismiss()
                        c.open?.launch()
                    }
                }
            },
    ) {
        when (c) {
            is IslandContent.Media ->
                if (expanded.value) MediaExpanded(c, g, width, expanded) else MediaCompact(c, g)
            is IslandContent.Alert -> AlertCard(c, g, width)
            is IslandContent.Charging -> ChargingCompact(c, g)
            is IslandContent.Claude -> ClaudeCall(c, g, width, claudeOpen)
        }
    }
}

/**
 * The mascot peeks in from the island's left edge, taps the island twice, then the message opens.
 * The animation runs once, about 1.5 s, and only redraws during that time.
 */
@Composable
private fun ClaudeCall(c: IslandContent.Claude, g: Geometry, width: Dp, open: MutableState<Boolean>) {
    val peek = remember(c) { Animatable(0f) }
    val tap = remember(c) { Animatable(0f) }
    LaunchedEffect(c) {
        peek.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 320f))
        delay(120)
        repeat(2) {
            tap.animateTo(1f, tween(90))
            tap.animateTo(0f, tween(150))
            delay(90)
        }
        delay(300)
        open.value = true
    }

    if (!open.value) {
        AroundCamera(
            g, side = 72.dp,
            start = {
                Mascot(
                    Modifier
                        .size(26.dp, 16.dp)
                        .graphicsLayer { translationX = -40.dp.toPx() * (1 - peek.value) },
                ) { tap.value }
            },
            end = { Text("Claude", color = ClaudeOrange, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) },
        )
    } else {
        Column(Modifier.width(width).padding(bottom = 16.dp)) {
            Row(Modifier.fillMaxWidth().height(g.compactHeight).padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Claude", Modifier.weight(1f), color = ClaudeOrange, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Spacer(Modifier.width(g.cameraGap))
                Text("agora", Modifier.weight(1f), color = Soft, fontSize = 13.sp, textAlign = TextAlign.End, maxLines = 1)
            }
            Row(Modifier.padding(start = 18.dp, end = 18.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(Color(0xFF2B1B15)), contentAlignment = Alignment.Center) {
                    Mascot(Modifier.size(26.dp, 16.dp)) { 0f }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(c.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (c.text.isNotEmpty()) {
                        Text(c.text, color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

/** A small pixel critter on a 13 x 8 grid. Its right arm reaches out and back as [tap] goes 0 → 1 → 0. */
@Composable
private fun Mascot(modifier: Modifier, tap: () -> Float) {
    Canvas(modifier) {
        val u = size.width / 13f
        fun cell(x: Float, y: Float, w: Float, h: Float, color: Color = ClaudeOrange) =
            drawRect(color, Offset(x * u, y * u), Size(w * u, h * u))
        val t = tap()
        cell(2f, 0f, 8f, 6f)
        cell(4f, 1.5f, 1f, 2f, Color.Black)
        cell(7f, 1.5f, 1f, 2f, Color.Black)
        cell(0f, 3f, 2f, 1f)
        cell(10f, 3f - t, 2f + t, 1f)
        for (x in floatArrayOf(3f, 5f, 6f, 8f)) cell(x, 6f, 1f, 2f)
        if (t > 0f) {
            drawCircle(
                color = Color.White.copy(alpha = 0.55f * t),
                radius = u * (1f + 2.2f * t),
                center = Offset((12.6f + t) * u, (3.5f - t) * u),
                style = Stroke(width = u * 0.5f),
            )
        }
    }
}

/** Left and right of the camera, with equal sides so the camera stays in the middle. */
@Composable
private fun AroundCamera(g: Geometry, side: Dp, start: @Composable () -> Unit, end: @Composable () -> Unit) {
    Row(Modifier.height(g.compactHeight).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(side), contentAlignment = Alignment.CenterStart) { start() }
        Spacer(Modifier.width(g.cameraGap))
        Box(Modifier.width(side), contentAlignment = Alignment.CenterEnd) { end() }
    }
}

@Composable
private fun MediaCompact(c: IslandContent.Media, g: Geometry) {
    AroundCamera(
        g, side = 72.dp,
        start = { Art(c.art, g.compactHeight - 10.dp, 7.dp) },
        end = { Bars(MaterialTheme.colorScheme.primary) },
    )
}

@Composable
private fun MediaExpanded(c: IslandContent.Media, g: Geometry, width: Dp, expanded: MutableState<Boolean>) {
    Column(Modifier.width(width).padding(start = 20.dp, end = 20.dp, top = g.compactHeight + 6.dp, bottom = 12.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(interactionSource = null, indication = null) {
                    expanded.value = false
                    c.open?.launch()
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Art(c.art, 52.dp, 12.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(c.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(c.artist, color = Soft, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            Control(R.drawable.ic_previous, "Anterior", 28.dp) { IslandState.controls?.skipToPrevious() }
            if (c.playing) {
                Control(R.drawable.ic_pause, "Pausar", 36.dp) { IslandState.controls?.pause() }
            } else {
                Control(R.drawable.ic_play, "Tocar", 36.dp) { IslandState.controls?.play() }
            }
            Control(R.drawable.ic_next, "Próxima", 28.dp) { IslandState.controls?.skipToNext() }
        }
    }
}

@Composable
private fun AlertCard(c: IslandContent.Alert, g: Geometry, width: Dp) {
    Column(Modifier.width(width).padding(bottom = 16.dp)) {
        Row(Modifier.fillMaxWidth().height(g.compactHeight).padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(c.app, Modifier.weight(1f), color = Soft, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.width(g.cameraGap))
            Text("agora", Modifier.weight(1f), color = Soft, fontSize = 13.sp, textAlign = TextAlign.End, maxLines = 1)
        }
        Row(Modifier.padding(start = 18.dp, end = 18.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            AppIcon(c.icon)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(c.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (c.text.isNotEmpty()) {
                    Text(c.text, color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun ChargingCompact(c: IslandContent.Charging, g: Geometry) {
    AroundCamera(
        g, side = 96.dp,
        start = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_bolt), null, Modifier.size(16.dp), tint = Charge)
                Spacer(Modifier.width(4.dp))
                Text("Carregando", color = Color.White, fontSize = 13.sp, maxLines = 1)
            }
        },
        end = { Text("${c.level}%", color = Charge, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) },
    )
}

@Composable
private fun Art(art: Bitmap?, size: Dp, corner: Dp) {
    val image = remember(art) { art?.asImageBitmap() }
    val shape = RoundedCornerShape(corner)
    if (image != null) {
        Image(image, null, Modifier.size(size).clip(shape), contentScale = ContentScale.Crop)
    } else {
        Box(Modifier.size(size).clip(shape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ic_music), null, Modifier.size(size * 0.6f), tint = MaterialTheme.colorScheme.onPrimary)
        }
    }
}

@Composable
private fun AppIcon(icon: Bitmap?) {
    val image = remember(icon) { icon?.asImageBitmap() }
    if (image != null) {
        Image(image, null, Modifier.size(40.dp))
    } else {
        Box(Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ic_bell), null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onPrimary)
        }
    }
}

/** Still bars: a moving equaliser would redraw every frame and cost battery. */
@Composable
private fun Bars(color: Color) {
    Canvas(Modifier.size(18.dp, 14.dp)) {
        val bar = size.width / 7
        floatArrayOf(0.45f, 1f, 0.7f, 0.85f).forEachIndexed { i, h ->
            drawRoundRect(
                color = color,
                topLeft = Offset(i * 2 * bar, size.height * (1 - h)),
                size = Size(bar, size.height * h),
                cornerRadius = CornerRadius(bar / 2),
            )
        }
    }
}

@Composable
private fun Control(icon: Int, label: String, iconSize: Dp, onClick: () -> Unit) {
    Box(Modifier.size(52.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), label, Modifier.size(iconSize), tint = Color.White)
    }
}
