package app.ilhadinamica

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Como usar: setting up, the gestures, how to keep Samsung's own pop-ups from doubling the island, and how
 * to put everything back. The Samsung menu names were read from One UI 9 on a Galaxy S23 Ultra.
 */
@Composable
fun GuideScreen(dark: Boolean, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val ground = if (dark) Color.Black else Color(0xFFF6F6F6)
    val card = if (dark) Color(0xFF1C1C1E) else Color.White

    Column(Modifier.fillMaxSize().background(ground).systemBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Voltar", fontSize = 16.sp) }
            Spacer(Modifier.weight(1f))
            Text("Como usar", fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurface)
        }

        LazyColumn(contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 32.dp)) {
            item { Label("1. Primeiros passos") }
            item {
                Group(card) {
                    Steps(
                        "Na tela inicial do app, toque em Serviço da ilha. Em Acessibilidade, entre em Aplicativos instalados › Ilha dinâmica e ative.",
                        "Volte e toque em Acesso às notificações. Ative a Ilha dinâmica. É assim que ela vê a música e os avisos.",
                        "Apareceu “Configuração restrita”? Abra as informações do app, toque em ⋮ no canto de cima e em “Permitir configurações restritas”. Depois repita os passos acima.",
                        "Toque em Testar a ilha. Um aviso de exemplo sai da câmera.",
                    )
                }
            }

            item { Label("2. Usando a ilha") }
            item {
                Group(card) {
                    Tips(
                        "Tocar num aviso" to "Abre o app que mandou.",
                        "Arrastar para o lado ou para cima" to "Dispensa o aviso.",
                        "Puxar a ilha para baixo" to "Abre a barra de notificações.",
                        "Tocar na música" to "Abre o player com a capa. Toque fora para fechar.",
                        "Responder" to "Em mensagens (WhatsApp e outros) aparece o botão Responder.",
                        "Claude" to "O mascote dá dois toques na ilha. Toque em Aprovar ou Negar.",
                        "Bateria fraca" to "O robozinho avisa que está cansado.",
                    )
                }
            }

            item { Label("3. Para não aparecer aviso duplicado") }
            item {
                Group(card) {
                    Paragraph(
                        "A Samsung também mostra o próprio pop-up no topo da tela. Para ver só a ilha, desligue o pop-up de cada app que manda muitos avisos (WhatsApp, Instagram…):",
                    )
                    Steps(
                        "Abra Configurações › Notificações › Notificações do aplicativo.",
                        "Toque no app.",
                        "Desmarque “Pop-up de notificação”.",
                    )
                    Paragraph(
                        "Deixe “Permitir notificações” ligado. Se desligar, a ilha também não recebe o aviso. A notificação continua na barra e na tela de bloqueio.",
                    )
                    TextButton(onClick = { openAppNotifications(context) }, Modifier.padding(start = 12.dp, bottom = 8.dp)) {
                        Text("Abrir Notificações do aplicativo", fontSize = 15.sp)
                    }
                }
            }

            item { Label("4. Desativar ou desinstalar") }
            item {
                Group(card) {
                    Paragraph(
                        "A Ilha dinâmica não muda nenhuma configuração da Samsung sozinha. Ao desinstalar, o Android remove o serviço da ilha e o acesso às notificações. Para deixar tudo como era:",
                    )
                    Steps(
                        "Se desmarcou “Pop-up de notificação” em algum app, marque de novo no mesmo lugar (Notificações do aplicativo › app).",
                        "Para só pausar a ilha, desative o Serviço da ilha em Acessibilidade. Para tirar de vez, desinstale o app.",
                    )
                    Paragraph(
                        "O Android não deixa um app mudar as notificações de outros apps, então esse passo dos pop-ups precisa ser feito por você.",
                    )
                    TextButton(onClick = { openAppNotifications(context) }, Modifier.padding(start = 12.dp, bottom = 8.dp)) {
                        Text("Reativar pop-ups", fontSize = 15.sp)
                    }
                }
            }
        }
    }
}

private fun openAppNotifications(context: Context) {
    runCatching { context.startActivity(Intent("android.settings.ALL_APPS_NOTIFICATION_SETTINGS")) }
        .onFailure {
            runCatching { context.startActivity(Intent("android.settings.NOTIFICATION_SETTINGS")) }
                .onFailure { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
        }
}

@Composable
private fun Paragraph(text: String) {
    Text(
        text,
        Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 4.dp),
        fontSize = 15.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun Steps(vararg steps: String) {
    Column(Modifier.padding(start = 20.dp, end = 24.dp, top = 12.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        steps.forEachIndexed { i, step ->
            Row {
                Box(
                    Modifier.size(24.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("${i + 1}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimary)
                }
                Spacer(Modifier.width(12.dp))
                Text(step, Modifier.weight(1f), fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun Tips(vararg tips: Pair<String, String>) {
    Column(Modifier.padding(vertical = 6.dp)) {
        tips.forEachIndexed { i, (title, text) ->
            if (i > 0) Divider()
            Column(Modifier.padding(horizontal = 24.dp, vertical = 12.dp)) {
                Text(title, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(2.dp))
                Text(text, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
