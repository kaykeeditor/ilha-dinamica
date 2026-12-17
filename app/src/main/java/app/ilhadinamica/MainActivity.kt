package app.ilhadinamica

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.runtime.saveable.rememberSaveable

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val dark = isSystemInDarkTheme()
            var screen by rememberSaveable { mutableStateOf("home") }
            MaterialTheme(colorScheme = if (dark) dynamicDarkColorScheme(this) else dynamicLightColorScheme(this)) {
                when (screen) {
                    "customize" -> CustomizeScreen(dark) { screen = "home" }
                    "guide" -> GuideScreen(dark) { screen = "home" }
                    else -> SetupScreen(dark, onCustomize = { screen = "customize" }, onGuide = { screen = "guide" })
                }
            }
        }
    }
}

private object Access {
    fun islandEnabled(context: Context): Boolean =
        context.getSystemService(AccessibilityManager::class.java)
            .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { it.resolveInfo.serviceInfo.packageName == context.packageName }

    fun listenerEnabled(context: Context): Boolean =
        context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)

    fun openAccessibility(context: Context) =
        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))

    fun openListener(context: Context) {
        val detail = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).putExtra(
            Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
            ComponentName(context, IslandListener::class.java).flattenToString(),
        )
        runCatching { context.startActivity(detail) }
            .onFailure { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
    }

    fun openAppInfo(context: Context) = context.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
    )
}

@Composable
private fun SetupScreen(dark: Boolean, onCustomize: () -> Unit, onGuide: () -> Unit) {
    val context = LocalContext.current
    var islandOn by remember { mutableStateOf(false) }
    var listenerOn by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        islandOn = Access.islandEnabled(context)
        listenerOn = Access.listenerEnabled(context)
        onPauseOrDispose { }
    }
    val ready = islandOn && listenerOn
    val ground = if (dark) Color.Black else Color(0xFFF6F6F6)
    val card = if (dark) Color(0xFF1C1C1E) else Color.White

    LazyColumn(
        Modifier.fillMaxSize().background(ground).systemBarsPadding(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 32.dp),
    ) {
        item {
            // One UI's large title: centred, with room above the content.
            Column(
                Modifier.fillMaxWidth().height((LocalConfiguration.current.screenHeightDp * 0.3f).dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Ilha dinâmica", fontSize = 32.sp, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(6.dp))
                Text(
                    if (ready) "Ativa" else "Falta ativar as permissões",
                    fontSize = 15.sp,
                    color = if (ready) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            Group(card) {
                LinkRow("Como usar", "Passo a passo, gestos e como evitar aviso duplicado da Samsung", true, onClick = onGuide)
            }
        }

        item { Label("Permissões") }
        item {
            Group(card) {
                LinkRow("Serviço da ilha", if (islandOn) "Ativado" else "Toque para ativar em Acessibilidade", islandOn) {
                    Access.openAccessibility(context)
                }
                Divider()
                LinkRow("Acesso às notificações", if (listenerOn) "Ativado" else "Para música e avisos na ilha", listenerOn) {
                    Access.openListener(context)
                }
            }
        }

        if (!ready) {
            item {
                Spacer(Modifier.height(12.dp))
                Group(card) {
                    Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 8.dp)) {
                        Text("Apareceu “Configuração restrita”?", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "O Android trava essas permissões em apps instalados fora da Galaxy Store. Abra as informações do app, toque em ⋮ no canto de cima e em “Permitir configurações restritas”. Depois volte aqui.",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(onClick = { Access.openAppInfo(context) }) { Text("Abrir informações do app", fontSize = 15.sp) }
                    }
                }
            }
        }

        item { Label("Aparência") }
        item {
            Group(card) {
                LinkRow("Personalizar a ilha", "Estilo, transparência, contorno e animações, com prévia ao vivo", false, onClick = onCustomize)
            }
        }

        item { Label("Mostrar na ilha") }
        item {
            Group(card) {
                PrefRow(Prefs.MEDIA, "Música e vídeos", "Capa, controles e o que está tocando")
                Divider()
                PrefRow(Prefs.ALERTS, "Notificações", "Avisos novos por alguns segundos")
                Divider()
                PrefRow(Prefs.CHARGING, "Carregamento", "Nível da bateria ao conectar o carregador")
                Divider()
                PrefRow(Prefs.LOW_BATTERY, "Bateria fraca", "O robozinho toca na ilha e avisa que está cansado")
                Divider()
                PrefRow(Prefs.CLAUDE, "Claude", "O mascote toca na ilha quando uma sessão termina ou pede aprovação")
            }
        }

        item {
            Spacer(Modifier.height(24.dp))
            Group(card) {
                LinkRow("Testar a ilha", if (islandOn) "Mostra um aviso de exemplo" else "Ative o serviço da ilha primeiro", false, enabled = islandOn) {
                    IslandState.show(
                        IslandContent.Alert("Ilha dinâmica", "Tudo pronto", "É assim que seus avisos vão aparecer.", null, null),
                        millis = 4500,
                    )
                }
                Divider()
                LinkRow("Testar o Claude", if (islandOn) "O mascote chama sua atenção na ilha" else "Ative o serviço da ilha primeiro", false, enabled = islandOn) {
                    IslandState.show(
                        IslandContent.Claude(
                            "O Claude precisa da sua aprovação",
                            "Rodar um comando na pasta do projeto",
                            null,
                            listOf(IslandAction("Aprovar", null), IslandAction("Negar", null)),
                        ),
                        millis = 10000,
                    )
                }
            }
        }

        item {
            Text(
                "A ilha só aparece quando há algo para mostrar e some com o celular na horizontal. Ela não lê o conteúdo da tela.",
                Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp),
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun Label(text: String) {
    Text(
        text,
        Modifier.padding(start = 24.dp, top = 24.dp, bottom = 8.dp),
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
internal fun Group(color: Color, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(color), content = content)
}

@Composable
internal fun Divider() {
    HorizontalDivider(Modifier.padding(horizontal = 24.dp), thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
internal fun LinkRow(title: String, summary: String, accent: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    val alpha = if (enabled) 1f else 0.4f
    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick).padding(horizontal = 24.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha))
            Text(
                summary,
                fontSize = 14.sp,
                color = (if (accent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant).copy(alpha = alpha),
            )
        }
        Spacer(Modifier.width(12.dp))
        Icon(painterResource(R.drawable.ic_chevron), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha))
    }
}

@Composable
private fun PrefRow(key: String, title: String, summary: String) {
    val context = LocalContext.current
    var checked by remember { mutableStateOf(Prefs.on(context, key)) }
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch) {
                checked = it
                Prefs.set(context, key, it)
            }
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
