package app.ilhadinamica

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * A place to see and change the island. The preview at the top runs the island's own code with demo
 * content; every change applies to the real island at once and is saved on the phone.
 */
@Composable
fun CustomizeScreen(dark: Boolean, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    LaunchedEffect(Unit) { IslandState.loadStyle(context) }
    val style by IslandState.style.collectAsState()
    fun change(next: IslandStyle, persist: Boolean = true) = IslandState.setStyle(context, next, persist)

    val cover = remember { demoCover() }
    var flash by remember { mutableStateOf<IslandContent?>(null) }
    var music by remember { mutableStateOf(false) }
    var powerSave by remember { mutableStateOf(false) }
    var alsoReal by remember { mutableStateOf(false) }
    var lightWallpaper by remember { mutableStateOf(false) }
    val expanded = remember { mutableStateOf(false) }
    val demoMedia = if (music) IslandContent.Media("Devagarinho", "Rey Vaqueiro", cover, playing = true, open = null) else null

    // Demo messages close by themselves, like the real ones.
    LaunchedEffect(flash) {
        val shown = flash ?: return@LaunchedEffect
        delay(if (shown is IslandContent.Claude) 9000 else if (shown is IslandContent.Alert || shown is IslandContent.LowBattery) 4500 else 3000)
        if (flash === shown) flash = null
    }
    fun show(content: IslandContent, millis: Long) {
        flash = content
        if (alsoReal) IslandState.show(content, millis)
    }

    val ground = if (dark) Color.Black else Color(0xFFF6F6F6)
    val card = if (dark) Color(0xFF1C1C1E) else Color.White
    val screenWidth = LocalConfiguration.current.screenWidthDp
    val g = Geometry(
        compactHeight = 26.dp,
        cameraGap = 27.dp,
        maxWidth = minOf(screenWidth - 48, 384).dp,
        windowHeight = 266.dp,
    )

    Column(Modifier.fillMaxSize().background(ground).systemBarsPadding()) {
        // The preview stays fixed while the settings scroll under it.
        Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Voltar", fontSize = 16.sp) }
            Spacer(Modifier.weight(1f))
            Text("Personalizar", fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurface)
        }
        Box(
            Modifier
                .padding(horizontal = 12.dp)
                .fillMaxWidth()
                .height(290.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(
                    if (lightWallpaper) {
                        Brush.linearGradient(listOf(Color(0xFFF3E7D8), Color(0xFFBFD8F2), Color(0xFFF7C6D9)))
                    } else {
                        Brush.radialGradient(listOf(Color(0xFF3A5AA8), Color(0xFF1D2A55), Color(0xFF0B0F22)))
                    },
                ),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val ink = if (lightWallpaper) Color.Black else Color.White
                Text("23:05", color = ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text("5G · 78%", color = ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            Box(Modifier.align(Alignment.TopCenter).padding(top = 2.dp)) {
                IslandStage(g, demoMedia, flash, powerSave, style, expanded, onPullDown = {}, onBounds = {}, onDismiss = { flash = null })
            }
            // The camera hole sits on top, as on the phone.
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 9.5.dp)
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF070707)),
            )
            Text(
                "Prévia: o mesmo código da ilha, com conteúdo de exemplo",
                Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp),
                color = (if (lightWallpaper) Color.Black else Color.White).copy(alpha = 0.6f),
                fontSize = 12.sp,
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Chip("Claude", false) {
                    show(
                        IslandContent.Claude(
                            "O Claude precisa da sua aprovação",
                            "Rodar um comando na pasta do projeto",
                            null,
                            listOf(IslandAction("Aprovar", null), IslandAction("Negar", null)),
                        ),
                        9000,
                    )
                }
            }
            item { Chip("Aviso", false) { show(IslandContent.Alert("WhatsApp", "Contato", "Mensagem de exemplo na ilha", null, null), 4500) } }
            item {
                Chip(if (music) "Parar música" else "Música", music) {
                    music = !music
                    expanded.value = false
                }
            }
            item { Chip("Abrir player", expanded.value, enabled = music) { expanded.value = !expanded.value } }
            item { Chip("Carregando", false) { show(IslandContent.Charging(78), 3000) } }
            item { Chip("Bateria fraca", false) { show(IslandContent.LowBattery(15), 4500) } }
            item { Chip("Fechar", false) { flash = null; music = false; expanded.value = false } }
        }

        LazyColumn(contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 32.dp)) {
            item { Label("Estilo") }
            item {
                Group(card) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IslandLook.entries.forEach { look ->
                                Chip(look.label, style.look == look, Modifier.weight(1f)) { change(style.withLook(look)) }
                            }
                        }
                    }
                    Divider()
                    SliderRow(
                        "Opacidade do fundo",
                        "${(style.opacity * 100).roundToInt()}%  ·  0% deixa só o conteúdo",
                        style.opacity, 0f..1f,
                        onChange = { change(style.copy(opacity = it), persist = false) },
                        onDone = { style.save(context) },
                    )
                    Divider()
                    SwitchRow("Contorno fino", "Uma linha clara e fixa em volta da ilha", style.outline) { change(style.copy(outline = it)) }
                    Divider()
                    SwitchRow("Luz na borda", "A luz que corre em volta quando chega um aviso", style.glow) { change(style.copy(glow = it)) }
                }
            }

            item { Label("Música") }
            item {
                Group(card) {
                    SwitchRow(
                        "Glass Pic na música",
                        "A capa do que está tocando (música, vídeo) no fundo da pílula, com qualquer estilo",
                        style.coverBackground,
                    ) { change(style.copy(coverBackground = it)) }
                }
            }

            item { Label("Forma") }
            item {
                Group(card) {
                    SliderRow(
                        "Tamanho das notificações", "${(style.cardScale * 100).roundToInt()}%  ·  avisos e Claude",
                        style.cardScale, 0.8f..1.15f,
                        onChange = { change(style.copy(cardScale = it), persist = false) },
                        onDone = { style.save(context) },
                    )
                    Divider()
                    SliderRow(
                        "Arredondamento do cartão", "${style.corner.roundToInt()} dp",
                        style.corner, 12f..40f,
                        onChange = { change(style.copy(corner = it), persist = false) },
                        onDone = { style.save(context) },
                    )
                    Divider()
                    SliderRow(
                        "Largura da pílula", "${style.side.roundToInt()} dp de cada lado da câmera",
                        style.side, 30f..60f,
                        onChange = { change(style.copy(side = it), persist = false) },
                        onDone = { style.save(context) },
                    )
                }
            }

            item { Label("Movimento") }
            item {
                Group(card) {
                    SwitchRow("Bounce", "O balanço ao terminar de abrir", style.bounce) { change(style.copy(bounce = it)) }
                    Divider()
                    SliderRow(
                        "Velocidade", "${"%.1f".format(style.speed).replace('.', ',')}x",
                        style.speed, 0.5f..1.6f,
                        onChange = { change(style.copy(speed = it), persist = false) },
                        onDone = { style.save(context) },
                    )
                }
            }

            item { Label("Cor de destaque") }
            item {
                Group(card) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        IslandStyle.accents.forEach { accent ->
                            val selected = style.accent == accent
                            Box(
                                Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (accent == null) {
                                            Brush.sweepGradient(listOf(Color(0xFFA8C7FA), Color(0xFFF6C9AE), Color(0xFFB8E6C2), Color(0xFFA8C7FA)))
                                        } else {
                                            Brush.linearGradient(listOf(Color(accent), Color(accent)))
                                        },
                                    )
                                    .border(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.onSurface else Color.Black.copy(alpha = 0.15f), CircleShape)
                                    .clickable { change(style.copy(accent = accent)) },
                            )
                        }
                    }
                    Text(
                        if (style.accent == null) "Seguindo o papel de parede" else "Cor fixa",
                        Modifier.padding(start = 20.dp, bottom = 14.dp),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item { Label("Teste") }
            item {
                Group(card) {
                    SwitchRow("Economia de energia", "Mostra como a ilha fica sem animações extras", powerSave) { powerSave = it }
                    Divider()
                    SwitchRow("Fundo claro na prévia", "Para ver a transparência sobre um papel de parede claro", lightWallpaper) { lightWallpaper = it }
                    Divider()
                    SwitchRow("Testar também na ilha de verdade", "Claude, Aviso e Carregando aparecem em cima da câmera", alsoReal) { alsoReal = it }
                }
            }
            item {
                TextButton(onClick = { change(IslandStyle()) }, Modifier.fillMaxWidth().padding(top = 12.dp)) {
                    Text("Restaurar o padrão", fontSize = 15.sp)
                }
            }
        }
    }
}

@Composable
private fun Chip(label: String, selected: Boolean, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier
            .height(38.dp)
            .clip(CircleShape)
            .background(if (selected) scheme.primary else scheme.surfaceVariant)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = (if (selected) scheme.onPrimary else scheme.onSurfaceVariant).copy(alpha = if (enabled) 1f else 0.4f),
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SwitchRow(title: String, summary: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurface)
            Text(summary, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun SliderRow(
    title: String,
    value: String,
    current: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
    onDone: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 14.dp, bottom = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurface)
            Text(value, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = current, onValueChange = onChange, valueRange = range, onValueChangeFinished = onDone)
    }
}

/** A made-up album cover, so the preview shows the blurred-cover player without a real song. */
private fun demoCover(): Bitmap {
    val size = 160
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.shader = LinearGradient(0f, 0f, size.toFloat(), size.toFloat(), intArrayOf(0xFFF7A35C.toInt(), 0xFFC2185B.toInt(), 0xFF4A148C.toInt()), null, Shader.TileMode.CLAMP)
    canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
    paint.shader = null
    paint.color = 0x66FFE082
    canvas.drawCircle(size * 0.7f, size * 0.3f, size * 0.22f, paint)
    paint.color = 0x5500E5FF
    canvas.drawCircle(size * 0.25f, size * 0.75f, size * 0.3f, paint)
    return bitmap
}
