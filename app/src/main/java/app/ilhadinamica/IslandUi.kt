package app.ilhadinamica

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.composed
import androidx.compose.ui.layout.layout
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Job
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Shadow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.detectDragGestures
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sign
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

data class Geometry(
    val visible: Boolean = true,
    val compactHeight: Dp = 32.dp,
    val cameraGap: Dp = 28.dp,
    /** The drawing window's fixed size; the island is drawn inside it, centred on the camera. */
    val maxWidth: Dp = 380.dp,
    val windowHeight: Dp = 182.dp,
)

private val Charge = Color(0xFF4CD964)
private val ClaudeOrange = Color(0xFFD97757)
private val ClaudeLight = Color(0xFFF6C9AE)
private val Soft = Color.White.copy(alpha = 0.62f)

/** Each side of the camera in the small pill: just the cover art or an icon, so the status bar stays visible. */
private val Side: Dp
    @Composable get() = LocalIslandStyle.current.side.dp

/** How long a new song's name shows before the island shrinks back to cover and equaliser. */
private const val INTRO_MS = 3500L

/** A song's name drops down only after the island has stretched out to the sides. */
private const val INTRO_DELAY_MS = 450L

/** The stretch: a bounce where there's battery to spare, a short plain move in Battery Saver. */
private fun stretchSpec(style: IslandStyle, powerSave: Boolean): FiniteAnimationSpec<Float> =
    if (powerSave) {
        tween((180 / style.speed).roundToInt())
    } else {
        spring(dampingRatio = if (style.bounce) 0.62f else 1f, stiffness = 420f * style.speed * style.speed)
    }

/** The drawer dropping or rising. */
private fun dropSpec(style: IslandStyle, powerSave: Boolean): FiniteAnimationSpec<Float> =
    if (powerSave) {
        tween((180 / style.speed).roundToInt())
    } else {
        spring(dampingRatio = if (style.bounce) 0.78f else 1f, stiffness = 380f * style.speed * style.speed)
    }

/**
 * The island, drawn in a window of fixed size. [onBounds] reports where the island is, in the window's
 * pixels, so the service can put its touch window there; null when nothing can be tapped.
 */
@Composable
fun IslandRoot(
    g: Geometry,
    expanded: MutableState<Boolean>,
    onPullDown: () -> Unit,
    onBounds: (android.graphics.Rect?) -> Unit,
) {
    val media by IslandState.media.collectAsState()
    val flash by IslandState.flash.collectAsState()
    val powerSave by IslandState.powerSave.collectAsState()
    val style by IslandState.style.collectAsState()
    IslandStage(g, media, flash, powerSave, style, expanded, onPullDown, onBounds)
}

/**
 * Everything the island shows, given what is playing and what just arrived. The service feeds it the real
 * state; the Personalizar screen feeds it demo content for its preview.
 */
@Composable
fun IslandStage(
    g: Geometry,
    media: IslandContent.Media?,
    flash: IslandContent?,
    powerSave: Boolean,
    style: IslandStyle,
    expanded: MutableState<Boolean>,
    onPullDown: () -> Unit,
    onBounds: (android.graphics.Rect?) -> Unit,
    /** Removes the notification on screen; the preview passes its own. */
    onDismiss: () -> Unit = IslandState::dismiss,
) {
    val wallpaper = dynamicDarkColorScheme(LocalContext.current)
    val scheme = style.accent?.let { wallpaper.copy(primary = Color(it), tertiary = Color(it)) } ?: wallpaper
    MaterialTheme(colorScheme = scheme) {
      CompositionLocalProvider(LocalIslandStyle provides style) {
        val playing = media
        val current: IslandContent? = when {
            !g.visible -> null
            flash != null -> flash
            playing != null && (playing.playing || expanded.value) -> playing
            else -> null
        }

        // Keeps the last content on screen while the island shrinks away.
        var last by remember { mutableStateOf(current) }
        if (current != null) SideEffect { last = current }
        val shown = current ?: last

        val claudeOpen = remember(shown) { mutableStateOf(false) }
        LaunchedEffect(current == null) {
            if (current == null) {
                expanded.value = false
                // A repeated Claude message equals the last one, so reset here or it would skip the mascot.
                claudeOpen.value = false
            }
        }

        // A new song shows its name for a few seconds, then the island shrinks to cover and equaliser.
        val track = playing?.takeIf { it.playing }?.let { it.title + "\n" + it.artist }
        var intro by remember { mutableStateOf(false) }
        LaunchedEffect(track) {
            intro = false
            if (track != null) {
                delay(INTRO_DELAY_MS)
                intro = true
                delay(INTRO_MS)
                intro = false
            }
        }
        val introNow = intro && shown is IslandContent.Media && !expanded.value

        val big = shown is IslandContent.Alert ||
            (shown is IslandContent.Media && (expanded.value || introNow)) ||
            (shown is IslandContent.Claude && claudeOpen.value)

        val visibility = remember { MutableTransitionState(false) }
        visibility.targetState = current != null

        // A notification arriving over another one opens as a new island from the dot, quicker, on top of
        // the old card, which stays underneath for a moment and then fades.
        val stack = remember { IslandStack() }
        val scope = rememberCoroutineScope()
        val topId = remember(current) {
            val old = stack.top
            if (current != null && old != null && current.isCard && old.isCard && current != old) {
                val underId = stack.topId
                stack.under.add(underId to old)
                stack.topId++
                stack.quick.add(stack.topId)
                scope.launch {
                    delay(UNDER_MS)
                    stack.under.removeAll { it.first == underId }
                }
            }
            // Cleared when the island closes, so the next notification opens normally.
            stack.top = current
            stack.topId
        }

        Box(Modifier.size(g.maxWidth, g.windowHeight), contentAlignment = Alignment.TopCenter) {
            // The pill does its own growing and shrinking; this only fades the last dot into the camera.
            AnimatedVisibility(
                visibleState = visibility,
                enter = fadeIn(tween(60)),
                // Waits for the drawer to fold back into the dot before the dot fades into the camera.
                exit = fadeOut(tween(120, delayMillis = if (powerSave) 480 else 560)),
            ) {
                Box(contentAlignment = Alignment.TopCenter) {
                    // One loop with stable keys, so the old card keeps its state when it moves underneath.
                    val layers = stack.under.toList() + listOfNotNull(shown?.let { topId to it })
                    layers.forEach { (id, layer) ->
                        key(id) {
                            val top = id == topId
                            val stayOpen = remember { mutableStateOf(true) }
                            Pill(
                                layer, g, g.maxWidth,
                                big = if (top) big else true,
                                intro = top && introNow,
                                powerSave = powerSave,
                                closing = top && !visibility.targetState,
                                expanded = expanded,
                                claudeOpen = if (top) claudeOpen else stayOpen,
                                onPullDown = onPullDown,
                                onBounds = onBounds,
                                onDismiss = onDismiss,
                                quick = id in stack.quick,
                                under = !top,
                            )
                        }
                    }
                }
            }
        }
      }
    }
}

/** How long an old card stays under a new one before it is dropped. */
private const val UNDER_MS = 700L

/** A new notification over a card opens this much faster than the first one. */
private const val QUICK = 1.7f

private val IslandContent.isCard: Boolean
    get() = this is IslandContent.Alert || this is IslandContent.Claude

/** The cards on screen: the live one on top and, briefly, the ones it just covered. Not state on purpose. */
private class IslandStack {
    var top: IslandContent? = null
    var topId = 0
    val under = mutableStateListOf<Pair<Int, IslandContent>>()
    val quick = mutableSetOf<Int>()
}

private fun Modifier.pullDown(onPullDown: () -> Unit) = pointerInput(onPullDown) {
    var pulled = 0f
    detectVerticalDragGestures(onDragStart = { pulled = 0f }) { change, amount ->
        pulled += amount
        if (pulled > 24.dp.toPx()) {
            change.consume()
            pulled = Float.NEGATIVE_INFINITY
            onPullDown()
        }
    }
}

/**
 * A normal notification follows the finger: a swipe sideways or up throws it away, a short one springs it
 * back, and a swipe down still opens the notification shade.
 */
private fun Modifier.swipeAway(
    dx: Animatable<Float, AnimationVector1D>,
    dy: Animatable<Float, AnimationVector1D>,
    onPullDown: () -> Unit,
    onDismiss: () -> Unit,
): Modifier = composed {
    val scope = rememberCoroutineScope()
    pointerInput(Unit) {
        var down = 0f
        fun back() = scope.launch {
            launch { dx.animateTo(0f, spring(dampingRatio = 0.7f)) }
            dy.animateTo(0f, spring(dampingRatio = 0.7f))
        }
        detectDragGestures(
            onDragStart = { down = 0f },
            onDragCancel = { back() },
            onDragEnd = {
                val far = 64.dp.toPx()
                when {
                    down > 24.dp.toPx() && abs(dx.value) < far -> {
                        back()
                        onPullDown()
                    }
                    abs(dx.value) > far || dy.value < -24.dp.toPx() -> scope.launch {
                        val sideways = abs(dx.value) > abs(dy.value)
                        launch { if (sideways) dx.animateTo(sign(dx.value) * size.width, tween(180)) }
                        if (!sideways) dy.animateTo(-size.height.toFloat(), tween(180)) else delay(180)
                        onDismiss()
                    }
                    else -> back()
                }
            },
        ) { change, drag ->
            change.consume()
            down += drag.y
            scope.launch {
                dx.snapTo(dx.value + drag.x)
                dy.snapTo((dy.value + drag.y).coerceAtMost(0f))
            }
        }
    }
}

/**
 * Opens as a dot the size of the camera ring, stretches out to both sides as a rounded pill, and only then
 * shows its content. Closing runs the other way: the content fades, the pill pulls back into the dot.
 */
@Composable
private fun Pill(
    c: IslandContent,
    g: Geometry,
    width: Dp,
    big: Boolean,
    intro: Boolean,
    powerSave: Boolean,
    closing: Boolean,
    expanded: MutableState<Boolean>,
    claudeOpen: MutableState<Boolean>,
    onPullDown: () -> Unit,
    onBounds: (android.graphics.Rect?) -> Unit,
    onDismiss: () -> Unit,
    /** Opened over another card: the same animation, faster. */
    quick: Boolean = false,
    /** Covered by a newer card: no touch, and it fades away. */
    under: Boolean = false,
) {
    val isUnder by rememberUpdatedState(under)
    val underFade = remember { Animatable(1f) }
    LaunchedEffect(under) {
        if (under) {
            // Stays whole until the new card has dropped over it.
            // Short, so on a see-through island its text doesn't show through the new card.
            delay(140)
            underFade.animateTo(0f, tween(140))
        }
    }
    val swipeX = remember(c) { Animatable(0f) }
    val swipeY = remember(c) { Animatable(0f) }
    var grown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        grown = true
    }
    val dot = !grown || closing
    val contentAlpha = remember { Animatable(0f) }
    // Set by the drawer once the pill has stretched to its width, just as it starts to drop.
    var stretched by remember { mutableStateOf(false) }
    LaunchedEffect(dot, stretched) {
        if (dot) {
            contentAlpha.animateTo(0f, tween(90))
        } else {
            // Text waits for the stretch, so it never shows inside the thin bar; the delay is only a fallback.
            if (!stretched) delay(700)
            contentAlpha.animateTo(1f, tween(160))
        }
    }
    LaunchedEffect(closing) { if (closing) onBounds(null) }
    DisposableEffect(Unit) { onDispose { if (!isUnder) onBounds(null) } }

    val style = LocalIslandStyle.current.let { if (quick) it.copy(speed = it.speed * QUICK) else it }
    // The song's name under the narrow music pill keeps a modest corner, or the pill would round into a blob.
    val bigCorner = if (c is IslandContent.Media && !expanded.value) minOf(style.corner, 18f).dp else style.corner.dp
    val corner by animateDpAsState(if (big && !dot) bigCorner else g.compactHeight / 2, label = "corner")

    // Edge lighting: a light runs round the island's border when a notification arrives.
    val glow = remember(c) {
        Animatable(if (style.glow && !powerSave && (c is IslandContent.Alert || c is IslandContent.Claude)) 1f else 0f)
    }
    val turn = remember(c) { Animatable(0f) }
    LaunchedEffect(c) {
        if (glow.value > 0f) {
            launch { turn.animateTo(4f, tween(2400, easing = LinearEasing)) }
            delay(1900)
            glow.animateTo(0f, tween(500))
        }
    }
    val (glowBase, glowBright) = if (c is IslandContent.Claude) {
        ClaudeOrange to ClaudeLight
    } else {
        MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.tertiary
    }

    Box(
        Modifier
            .graphicsLayer {
                translationX = swipeX.value
                translationY = swipeY.value
                val gone = maxOf(abs(swipeX.value) / size.width.coerceAtLeast(1f), -swipeY.value / size.height.coerceAtLeast(1f))
                alpha = (1f - gone).coerceIn(0f, 1f) * underFade.value
            }
            .onGloballyPositioned { if (!closing && !under) onBounds(it.boundsInRoot().toAndroidRect()) }
            // Clip, background and touch sit outside the drawer, so they follow its animated size; inside it
            // they would take the content's full size and the island would pop in at once.
            .clip(RoundedCornerShape(corner))
            .background(style.background)
            .drawWithContent {
                drawContent()
                // No rim on the dot: it would linger as a ring round the camera while it fades.
                if (style.outline && !dot) {
                    val line = 1.dp.toPx()
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.16f),
                        topLeft = Offset(line / 2, line / 2),
                        size = Size(size.width - line, size.height - line),
                        cornerRadius = CornerRadius(min(corner.toPx(), size.height / 2) - line / 2),
                        style = Stroke(line),
                    )
                }
                val alpha = glow.value
                if (alpha > 0f) {
                    val stroke = 2.5.dp.toPx()
                    val radius = CornerRadius(min(corner.toPx(), size.height / 2) - stroke / 2)
                    val topLeft = Offset(stroke / 2, stroke / 2)
                    val inner = Size(size.width - stroke, size.height - stroke)
                    // A dim ring in the accent colour, and a bright band of light sweeping round it.
                    drawRoundRect(glowBase, topLeft, inner, radius, Stroke(stroke), alpha = 0.45f * alpha)
                    val angle = turn.value * Math.PI.toFloat()
                    val reach = size.maxDimension / 2
                    val mid = Offset(size.width / 2, size.height / 2)
                    val tip = Offset(cos(angle) * reach, sin(angle) * reach)
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            0f to Color.Transparent, 0.42f to Color.Transparent, 0.5f to glowBright,
                            0.58f to Color.Transparent, 1f to Color.Transparent,
                            start = mid - tip, end = mid + tip,
                        ),
                        topLeft = topLeft,
                        size = inner,
                        cornerRadius = radius,
                        style = Stroke(stroke * 1.4f),
                        alpha = alpha,
                    )
                }
            }
            .then(
                if (c is IslandContent.Alert) Modifier.swipeAway(swipeX, swipeY, onPullDown, onDismiss) else Modifier.pullDown(onPullDown),
            )
            .clickable(interactionSource = null, indication = null) {
                when (c) {
                    is IslandContent.Media -> expanded.value = intro || !expanded.value
                    is IslandContent.Alert -> {
                        onDismiss()
                        c.open?.launch()
                    }
                    is IslandContent.Charging, is IslandContent.LowBattery -> onDismiss()
                    is IslandContent.Claude -> {
                        onDismiss()
                        c.open?.launch()
                    }
                }
            }
            .drawerSize(style, powerSave, onStretched = { stretched = true }),
    ) {
        // The cover sits behind the whole island, not just the music content, so while the island shrinks
        // from a notification into the music pill the picture follows its size on every frame.
        var lastArt by remember { mutableStateOf<Bitmap?>(null) }
        if (c is IslandContent.Media) SideEffect { lastArt = c.art }
        val showCover = style.coverBackground && c is IslandContent.Media && !expanded.value && !dot
        val coverAlpha by animateFloatAsState(if (showCover) 1f else 0f, tween(if (powerSave) 120 else 260), label = "cover")
        if (coverAlpha > 0f) {
            Box(Modifier.matchParentSize().graphicsLayer { alpha = coverAlpha }) {
                CoverBackdrop((c as? IslandContent.Media)?.art ?: lastArt, powerSave, cameraY = g.compactHeight / 2)
            }
        }
        if (dot) {
            Spacer(Modifier.size(g.compactHeight))
        } else {
            // On a see-through island the wallpaper shows behind the text, so it gets a soft shadow.
            val textStyle = LocalTextStyle.current.let {
                if (style.seeThrough) it.copy(shadow = Shadow(Color.Black.copy(alpha = 0.75f), blurRadius = 8f)) else it
            }
            Box(Modifier.graphicsLayer { alpha = contentAlpha.value }) {
              ProvideTextStyle(textStyle) {
                // A new notification replaces the one on screen: the old one shrinks and fades while the new
                // one comes in over it. The player keeps one key, so its own updates don't trigger this.
                AnimatedContent(
                    targetState = c,
                    contentKey = { if (it is IslandContent.Media) "media" else it },
                    transitionSpec = {
                        val swap = if (powerSave) {
                            fadeIn(tween(120)) togetherWith fadeOut(tween(90))
                        } else {
                            (fadeIn(tween(180, delayMillis = 60)) + slideInVertically(tween(260)) { -it / 5 }) togetherWith
                                (fadeOut(tween(120)) + scaleOut(tween(200), targetScale = 0.92f))
                        }
                        swap.using(null) // the drawer animates the island's size, not this
                    },
                    contentAlignment = Alignment.TopCenter,
                    label = "notification",
                ) { shownContent ->
                    // A Claude card on its way out stays open instead of folding back to the mascot.
                    val leavingOpen = remember { mutableStateOf(true) }
                    val open = if (shownContent == c) claudeOpen else leavingOpen
                    when (shownContent) {
                        is IslandContent.Media -> when {
                            expanded.value -> MediaExpanded(shownContent, g, width, expanded, powerSave)
                            else -> MediaIntro(shownContent, g, powerSave, showName = intro)
                        }
                        is IslandContent.Alert -> AlertCard(shownContent, g, width)
                        is IslandContent.Charging -> ChargingCompact(shownContent, g)
                        is IslandContent.LowBattery -> TiredRobot(shownContent, g, powerSave)
                        is IslandContent.Claude -> ClaudeCall(shownContent, g, width, open, powerSave)
                    }
                }
              }
            }
        }
    }
}

/**
 * Sizes the island like a drawer. Growing, it stretches to its full width first and then drops down;
 * shrinking, it rises first and then pulls in from both sides. The content stays centred, so the island
 * always opens evenly to both sides of the camera.
 */
private fun Modifier.drawerSize(style: IslandStyle, powerSave: Boolean, onStretched: () -> Unit): Modifier = composed {
    val scope = rememberCoroutineScope()
    val width = remember { Animatable(0f) }
    val height = remember { Animatable(0f) }
    // Plain fields, not state: they are written while measuring and must not trigger another layout.
    val run = remember { DrawerRun() }

    layout { measurable, constraints ->
        val content = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
        val next = IntSize(content.width, content.height)
        val previous = run.target
        // Content that animates its own size (the song name folding away) changes a few pixels per frame:
        // follow it directly instead of starting a new spring every frame.
        val follow = previous != null && run.job?.isActive != true &&
            abs(next.width - width.value) <= 8f && abs(next.height - height.value) <= 8f
        if (next != previous && follow) {
            run.target = next
            run.job = scope.launch {
                width.snapTo(next.width.toFloat())
                height.snapTo(next.height.toFloat())
            }
        } else if (next != previous) {
            run.target = next
            run.job?.cancel()
            run.job = scope.launch {
                if (previous == null) {
                    width.snapTo(next.width.toFloat())
                    height.snapTo(next.height.toFloat())
                    return@launch
                }
                val stretch = stretchSpec(style, powerSave)
                val drop = dropSpec(style, powerSave)
                // The second move starts once the first is nearly there, not after its spring fully settles,
                // so a bouncy stretch doesn't leave the island hanging as a thin bar.
                suspend fun nearly(a: Animatable<Float, AnimationVector1D>, job: Job, to: Float) {
                    val from = a.value
                    while (job.isActive && abs(a.value - to) > maxOf(abs(to - from) * 0.06f, 2f)) withFrameNanos { }
                }
                if (next.height < height.value) {
                    val rise = launch { height.animateTo(next.height.toFloat(), drop) }
                    nearly(height, rise, next.height.toFloat())
                    width.animateTo(next.width.toFloat(), stretch)
                    onStretched()
                } else {
                    val spread = launch { width.animateTo(next.width.toFloat(), stretch) }
                    nearly(width, spread, next.width.toFloat())
                    onStretched()
                    height.animateTo(next.height.toFloat(), drop)
                }
            }
        }
        val w = (if (width.value > 0f) width.value else next.width.toFloat()).roundToInt().coerceAtLeast(0)
        val h = (if (height.value > 0f) height.value else next.height.toFloat()).roundToInt().coerceAtLeast(0)
        layout(w, h) { content.placeRelative((w - content.width) / 2, 0) }
    }
}

private class DrawerRun {
    var target: IntSize? = null
    var job: Job? = null
}

/**
 * A black vignette that deepens inward, toward the camera: darkest around the lens, so the cover melts
 * into the camera ring, and lighter toward the ends of the island.
 */
private fun Modifier.cameraVignette(cameraY: Dp, edge: Float): Modifier = drawBehind {
    drawRect(Color.Black.copy(alpha = edge))
    drawRect(
        Brush.radialGradient(
            0f to Color.Black.copy(alpha = 0.9f),
            0.45f to Color.Black.copy(alpha = 0.55f),
            1f to Color.Transparent,
            center = Offset(size.width / 2, cameraY.toPx()),
            radius = size.width * 0.55f,
        ),
    )
}

private fun androidx.compose.ui.geometry.Rect.toAndroidRect() =
    android.graphics.Rect(left.roundToInt(), top.roundToInt(), right.roundToInt(), bottom.roundToInt())

/** Left and right of the camera, with equal sides so the camera stays in the middle. */
@Composable
private fun AroundCamera(
    g: Geometry,
    side: Dp,
    /** Hugs the camera ring: both items sit right beside it, with the same thin margin all round. */
    tight: Boolean = false,
    start: @Composable () -> Unit,
    end: @Composable () -> Unit,
) {
    val pad = if (tight) TIGHT_PAD else 8.dp
    Row(Modifier.height(g.compactHeight).padding(horizontal = pad), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(side), contentAlignment = if (tight) Alignment.CenterEnd else Alignment.CenterStart) { start() }
        Spacer(Modifier.width(if (tight) tightGap(g) else g.cameraGap))
        Box(Modifier.width(side), contentAlignment = if (tight) Alignment.CenterStart else Alignment.CenterEnd) { end() }
    }
}

private val TIGHT_PAD = 6.dp

/** The camera hole and a little room on each side, so the cover doesn't look squeezed. */
private fun tightGap(g: Geometry): Dp = (g.cameraGap - 6.dp).coerceAtLeast(16.dp)

/** The music pill's width: cover, camera, equaliser, nothing more. */
private fun mediaWidth(g: Geometry): Dp = (g.compactHeight - 8.dp) * 2 + tightGap(g) + TIGHT_PAD * 2

@Composable
private fun MediaCompact(c: IslandContent.Media, g: Geometry, powerSave: Boolean, backdrop: Boolean = true) {
    Box {
        AroundCamera(
            g, side = g.compactHeight - 8.dp, tight = true,
            start = { Art(c.art, g.compactHeight - 8.dp, 6.dp) },
            end = { Equalizer(MaterialTheme.colorScheme.primary, animate = c.playing && !powerSave) },
        )
    }
}

/**
 * The cover of what's playing as a background: blurred and darkened so the art, the equaliser and the
 * name stay readable. In Battery Saver it is only darkened, with no blur to compute.
 */
@Composable
private fun BoxScope.CoverBackdrop(art: Bitmap?, powerSave: Boolean, cameraY: Dp) {
    val cover = remember(art) { art?.asImageBitmap() } ?: return
    Image(
        cover,
        null,
        Modifier
            .matchParentSize()
            .then(if (powerSave) Modifier else Modifier.blur(24.dp, BlurredEdgeTreatment.Rectangle)),
        contentScale = ContentScale.Crop,
    )
    Box(Modifier.matchParentSize().cameraVignette(cameraY, edge = if (powerSave) 0.5f else 0.35f))
}

/**
 * The music pill: cover and equaliser by the camera. For the first seconds of a song ([showName]) it grows
 * downward, same width and spacing, with the name scrolling below. When the name goes, it fades while the
 * island rises over it, instead of vanishing first and leaving the island to rise empty.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MediaIntro(c: IslandContent.Media, g: Geometry, powerSave: Boolean, showName: Boolean) {
  Box {
    Column {
        MediaCompact(c, g, powerSave, backdrop = false)
        val name = if (c.artist.isEmpty()) c.title else c.title + "  ·  " + c.artist
        AnimatedVisibility(
            visible = showName,
            enter = EnterTransition.None,
            exit = shrinkVertically(tween(if (powerSave) 160 else 300), shrinkTowards = Alignment.Top) + fadeOut(tween(160)),
        ) {
        Text(
            name,
            Modifier
                .width(mediaWidth(g))
                .padding(start = 6.dp, end = 6.dp, bottom = 6.dp)
                .then(if (powerSave) Modifier else Modifier.basicMarquee(initialDelayMillis = 400)),
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = if (powerSave) TextOverflow.Ellipsis else TextOverflow.Clip,
            textAlign = TextAlign.Center,
        )
        }
    }
  }
}

@Composable
private fun MediaExpanded(c: IslandContent.Media, g: Geometry, width: Dp, expanded: MutableState<Boolean>, powerSave: Boolean) {
  Box(Modifier.width(width)) {
    // Like the S23 Ultra's player: the cover fills the card, blurred, under a light vignette.
    val cover = remember(c.art) { c.art?.asImageBitmap() }
    if (cover != null) {
        Image(
            cover,
            null,
            Modifier
                .matchParentSize()
                .then(if (powerSave) Modifier else Modifier.blur(22.dp, BlurredEdgeTreatment.Rectangle)),
            contentScale = ContentScale.Crop,
            alpha = if (powerSave) 0.55f else 0.9f,
        )
    }
    Box(
        Modifier
            .matchParentSize()
            .cameraVignette(g.compactHeight / 2, edge = 0.3f)
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f)))),
    )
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
}

/** "Tamanho das notificações" in Personalizar: scales the alert and Claude cards. */
private val K: Float
    @Composable get() = LocalIslandStyle.current.cardScale

/**
 * Alert and Claude cards are narrower than the screen so the clock and the status icons stay visible on
 * both sides (on the S23 Ultra the battery and 5G sit from about 330 dp): 250 dp at 100%, scaled by
 * "Tamanho das notificações".
 */
private val CardWidth = 250.dp

@Composable
private fun cardWidth(width: Dp): Dp = minOf(width, CardWidth * K)

@Composable
private fun AlertCard(c: IslandContent.Alert, g: Geometry, width: Dp) {
    Column(Modifier.width(cardWidth(width)).padding(bottom = (10 * K).dp)) {
        TopLine(g, c.app, Soft)
        Row(Modifier.padding(start = (18 * K).dp, end = (18 * K).dp, top = (4 * K).dp), verticalAlignment = Alignment.CenterVertically) {
            AppIcon(c.icon)
            Spacer(Modifier.width((12 * K).dp))
            Message(c.title, c.text, Modifier.weight(1f))
        }
        if (c.reply != null) {
            val context = LocalContext.current
            Box(
                Modifier
                    .padding(start = (16 * K).dp, end = (16 * K).dp, top = (8 * K).dp)
                    .fillMaxWidth()
                    .height((30 * K).coerceAtLeast(28f).dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable { IslandState.startReply(context, c) },
                contentAlignment = Alignment.Center,
            ) {
                Text("Responder", color = MaterialTheme.colorScheme.onPrimary, fontSize = (13 * K).sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** The row level with the camera on a card: who it's from on the left, "agora" on the right. */
@Composable
private fun TopLine(g: Geometry, from: String, color: Color) {
    Row(Modifier.fillMaxWidth().height(g.compactHeight).padding(horizontal = (22 * K).dp), verticalAlignment = Alignment.CenterVertically) {
        Text(from, Modifier.weight(1f), color = color, fontSize = (13 * K).sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.width(g.cameraGap))
        Text("agora", Modifier.weight(1f), color = Soft, fontSize = (13 * K).sp, textAlign = TextAlign.End, maxLines = 1)
    }
}

@Composable
private fun Message(title: String, text: String, modifier: Modifier) {
    Column(modifier) {
        // As short as possible: one line each. A tap on the card opens the whole message in its app.
        Text(title, color = Color.White, fontSize = (14 * K).sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (text.isNotEmpty()) {
            Text(text, color = Color.White.copy(alpha = 0.8f), fontSize = (13 * K).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ChargingCompact(c: IslandContent.Charging, g: Geometry) {
    AroundCamera(
        g, side = Side,
        start = { Icon(painterResource(R.drawable.ic_bolt), "Carregando", Modifier.size(16.dp), tint = Charge) },
        end = { Text("${c.level}%", color = Charge, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) },
    )
}

/**
 * The mascot slides out from under the island's left edge, taps the island twice, and the message
 * opens on the second tap. The animation runs once, about 1 s, and only redraws during that time.
 */
@Composable
private fun ClaudeCall(c: IslandContent.Claude, g: Geometry, width: Dp, open: MutableState<Boolean>, powerSave: Boolean) {
    val peek = remember(c) { Animatable(0f) }
    val tap = remember(c) { Animatable(0f) }
    LaunchedEffect(c) {
        peek.animateTo(1f, if (powerSave) tween(180) else spring(dampingRatio = 0.75f, stiffness = 320f))
        delay(100)
        tap.animateTo(1f, tween(90))
        tap.animateTo(0f, tween(150))
        delay(90)
        tap.animateTo(1f, tween(90))
        open.value = true
        tap.snapTo(0f)
    }

    if (!open.value) {
        AroundCamera(
            g, side = Side,
            start = {
                Mascot(
                    Modifier
                        .size(26.dp, 16.dp)
                        // Whole pixels only: a fractional shift resamples the pixel art and makes it shimmer.
                        .graphicsLayer { translationX = (-40.dp.toPx() * (1 - peek.value)).roundToInt().toFloat() },
                ) { tap.value }
            },
            end = {},
        )
    } else {
        Column(Modifier.width(cardWidth(width)).padding(bottom = (10 * K).dp)) {
            TopLine(g, "Claude", ClaudeOrange)
            Row(Modifier.padding(start = (18 * K).dp, end = (18 * K).dp, top = (4 * K).dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size((32 * K).dp).clip(CircleShape).background(Color(0xFF2B1B15)), contentAlignment = Alignment.Center) {
                    Mascot(Modifier.size(22.dp, 14.dp)) { 0f }
                }
                Spacer(Modifier.width((12 * K).dp))
                Message(c.title, c.text, Modifier.weight(1f))
            }
            // First the message, then the buttons: a moment later the drawer drops one more step to show them.
            var showActions by remember(c) { mutableStateOf(false) }
            LaunchedEffect(c) {
                delay(if (powerSave) 250 else 650)
                showActions = true
            }
            if (c.actions.isNotEmpty() && showActions) {
                Row(
                    Modifier.padding(start = (16 * K).dp, end = (16 * K).dp, top = (8 * K).dp),
                    horizontalArrangement = Arrangement.spacedBy((8 * K).dp),
                ) {
                    c.actions.forEachIndexed { i, action ->
                        ActionButton(action.label, first = i == 0, Modifier.weight(1f)) {
                            IslandState.dismiss()
                            action.intent?.launch()
                        }
                    }
                }
            }
        }
    }
}

private val RobotGreen = Color(0xFF3DDC84)
private val LowRed = Color(0xFFFF6B5B)

/**
 * Low battery, the same way the Claude mascot calls: the little robot slides out from under the island's
 * edge, taps it twice, and on the second tap the island stretches just enough to say it's tired.
 */
@Composable
private fun TiredRobot(c: IslandContent.LowBattery, g: Geometry, powerSave: Boolean) {
    val peek = remember(c) { Animatable(0f) }
    val tap = remember(c) { Animatable(0f) }
    var said by remember(c) { mutableStateOf(false) }
    LaunchedEffect(c) {
        peek.animateTo(1f, if (powerSave) tween(180) else spring(dampingRatio = 0.75f, stiffness = 320f))
        delay(100)
        tap.animateTo(1f, tween(90))
        tap.animateTo(0f, tween(150))
        delay(90)
        tap.animateTo(1f, tween(90))
        said = true
        tap.snapTo(0f)
    }
    AroundCamera(
        g, side = if (said) 100.dp else Side,
        start = {
            Robot(
                Modifier
                    .size(26.dp, 16.dp)
                    .graphicsLayer { translationX = (-40.dp.toPx() * (1 - peek.value)).roundToInt().toFloat() },
            ) { tap.value }
        },
        end = {
            if (said) {
                Text(
                    buildAnnotatedString {
                        append("Tô cansado ")
                        withStyle(SpanStyle(color = LowRed)) { append("${c.level}%") }
                    },
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        },
    )
}

/** The Android robot as pixel art on the same 13 x 8 grid as the Claude mascot, with sleepy eyes. */
@Composable
private fun Robot(modifier: Modifier, tap: () -> Float) {
    Canvas(modifier) {
        val u = floor(size.width / 13f).coerceAtLeast(1f)
        val ox = floor((size.width - 13 * u) / 2)
        val oy = floor((size.height - 8 * u) / 2)
        fun cell(x: Int, y: Int, w: Int, h: Int, color: Color = RobotGreen) =
            drawRect(color, Offset(ox + x * u, oy + y * u), Size(w * u, h * u))
        val t = tap()
        cell(3, 0, 1, 1)
        cell(9, 0, 1, 1)
        cell(4, 1, 5, 1)
        cell(3, 2, 7, 2)
        cell(5, 3, 1, 1, Color.Black)
        cell(7, 3, 1, 1, Color.Black)
        cell(3, 5, 7, 3)
        cell(1, 5, 1, 2)
        if (t >= 0.5f) cell(11, 3, 2, 1) else cell(11, 5, 1, 2)
        if (t > 0f) {
            drawCircle(
                color = Color.White.copy(alpha = 0.55f * t),
                radius = u * (1f + 2.2f * t),
                center = Offset(ox + 13.5f * u, oy + 2.5f * u),
                style = Stroke(width = u * 0.5f),
            )
        }
    }
}

@Composable
private fun ActionButton(label: String, first: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .height((30 * K).coerceAtLeast(28f).dp)
            .clip(CircleShape)
            .background(if (first) ClaudeOrange else Color.White.copy(alpha = 0.14f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (first) Color(0xFF1F1410) else Color.White,
            fontSize = (13 * K).sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * A small pixel critter on a 13 x 8 grid. Every cell is a whole number of screen pixels, so no seams
 * show between cells. The right arm jumps between two poses, like pixel art, as [tap] passes 0.5.
 */
@Composable
private fun Mascot(modifier: Modifier, tap: () -> Float) {
    Canvas(modifier) {
        val u = floor(size.width / 13f).coerceAtLeast(1f)
        val ox = floor((size.width - 13 * u) / 2)
        val oy = floor((size.height - 8 * u) / 2)
        fun cell(x: Int, y: Int, w: Int, h: Int, color: Color = ClaudeOrange) =
            drawRect(color, Offset(ox + x * u, oy + y * u), Size(w * u, h * u))
        val t = tap()
        cell(2, 0, 8, 6)
        cell(4, 1, 1, 2, Color.Black)
        cell(7, 1, 1, 2, Color.Black)
        cell(0, 3, 2, 1)
        if (t >= 0.5f) cell(10, 2, 3, 1) else cell(10, 3, 2, 1)
        for (x in intArrayOf(3, 5, 6, 8)) cell(x, 6, 1, 2)
        if (t > 0f) {
            drawCircle(
                color = Color.White.copy(alpha = 0.55f * t),
                radius = u * (1f + 2.2f * t),
                center = Offset(ox + 13.5f * u, oy + 2.5f * u),
                style = Stroke(width = u * 0.5f),
            )
        }
    }
}

private val StillBars = floatArrayOf(0.45f, 1f, 0.7f, 0.85f)
private val Levels = floatArrayOf(0.35f, 0.8f, 0.55f, 1f, 0.4f, 0.7f, 0.9f, 0.5f, 0.65f, 0.3f, 0.95f, 0.6f)

/**
 * Four bars. When [animate] is on they step about 7 times a second, which looks alive at a fraction of the
 * cost of a smooth 120 Hz animation, and only the bars are redrawn. Off, they stand still.
 */
@Composable
private fun Equalizer(color: Color, animate: Boolean) {
    var frame by remember { mutableIntStateOf(0) }
    if (animate) {
        LaunchedEffect(Unit) {
            while (true) {
                delay(140)
                frame++
            }
        }
    }
    Canvas(Modifier.size(18.dp, 14.dp)) {
        val bar = size.width / 7
        for (i in 0 until 4) {
            val h = if (animate) Levels[(frame * 3 + i * 5) % Levels.size] else StillBars[i]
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
        Image(image, null, Modifier.size((32 * K).dp))
    } else {
        Box(Modifier.size((32 * K).dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ic_bell), null, Modifier.size((18 * K).dp), tint = MaterialTheme.colorScheme.onPrimary)
        }
    }
}

@Composable
private fun Control(icon: Int, label: String, iconSize: Dp, onClick: () -> Unit) {
    Box(Modifier.size(52.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), label, Modifier.size(iconSize), tint = Color.White)
    }
}
