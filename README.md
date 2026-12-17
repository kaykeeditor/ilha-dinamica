# Ilha dinâmica

Uma ilha dinâmica para o Galaxy S23 Ultra, no estilo One UI: uma pílula preta ao redor da câmera frontal que cresce quando há algo para mostrar.

**[Baixar o APK mais recente](https://github.com/kaykeeditor/ilha-dinamica/releases/latest)** · Android 12 ou mais novo · código aberto (MIT)

> Projeto independente. Não é feito, mantido nem aprovado pela Samsung ou pela Anthropic; "One UI", "Galaxy" e "Claude" pertencem aos seus donos.

## O que ela mostra

- **Música e vídeos**: a ilha nasce da câmera para os dois lados com a capa e um equalizador. Nos primeiros segundos de cada música o nome aparece rolando; depois ela encolhe. Um toque abre os controles (anterior, tocar/pausar, próxima); tocar na capa abre o app.
- **Notificações**: o app, o título e o texto por 4,5 segundos, com uma luz correndo pela borda da ilha. Um toque abre a notificação. Com a tela bloqueada, mostra só o nome do app.
- **Carregamento**: o nível da bateria ao conectar o carregador.
- **Claude**: quando o app do Claude avisa que uma sessão terminou ou pede aprovação, o mascote sai de dentro da borda da ilha, dá dois toquinhos nela e a mensagem se abre. Pedidos de aprovação trazem os botões (por exemplo Aprovar e Negar) na própria ilha, exceto com o celular bloqueado. Funciona com as notificações do app do Claude ligadas.

### Personalizar

Em **Aparência › Personalizar a ilha** há uma prévia ao vivo e botões de teste (Claude, Aviso, Música, Abrir player, Carregando). Dá para escolher o estilo (Clássico, Transparente ou One UI), a opacidade do fundo até ficar totalmente transparente, o contorno fino, a luz na borda, o arredondamento, a largura da pílula, o bounce, a velocidade e a cor de destaque. Cada mudança vale na hora para a ilha de verdade e fica salva no celular.

Com a música aberta, a capa do álbum vira o fundo do cartão, desfocada, com uma vinheta leve e uma borda de vidro, como o player do S23 Ultra.

Para a ilha substituir o pop-up da Samsung, desligue os pop-ups do sistema: Configurações › Notificações › Estilo de pop-up de notificação (ou, por app, em Configurações › Notificações › Notificações de apps › o app › desligue "Pop-up"). As notificações continuam na barra e na ilha.

Cada um pode ser desligado no app. As cores seguem o papel de parede (Material You) e o texto usa a fonte do sistema, que no Galaxy é a da Samsung.

## Bateria

- Nenhum serviço em primeiro plano e nenhuma notificação fixa: os dois serviços são mantidos pelo próprio Android.
- Nada é atualizado em intervalos. A ilha só redesenha quando chega música, aviso ou carregador, e fica vazia (tamanho zero) no resto do tempo.
- Some na horizontal, em jogos e vídeos.
- O equalizador anda em passos de cerca de 7 quadros por segundo, em vez de animar a 120 Hz.
- Com a **Economia de energia** ligada, o equalizador fica parado, o nome da música não rola, a luz da borda e o bounce somem e as transições ficam curtas.

## Instalar no celular

1. No celular, abra [Releases](https://github.com/kaykeeditor/ilha-dinamica/releases/latest) e baixe `IlhaDinamica.apk`.
2. Se o Samsung bloquear a instalação: Configurações › Segurança e privacidade › **Bloqueador automático**, desligue enquanto instala.
3. Abra o app e ative **Serviço da ilha** (Acessibilidade) e **Acesso às notificações**.
4. Se aparecer "Configuração restrita": Configurações › Apps › Ilha dinâmica › ⋮ › **Permitir configurações restritas**, e tente de novo.
5. Toque em **Testar a ilha**.

### "App bloqueado para proteger seu dispositivo"

No Brasil (e em outros países), o Google Play Protect bloqueia apps baixados fora da Play Store que pedem **acessibilidade** ou **leitura de notificações**. A ilha precisa das duas: sem elas não consegue ficar sobre a câmera nem ver músicas e avisos. Não é vírus, e pagar não muda o bloqueio, porque ele olha as permissões e não quem fez o app. Escolha um caminho:

**Pelo computador (recomendado, a proteção do celular continua ligada)**

1. No celular: Configurações › Sobre o telefone › Informações do software › toque 7 vezes em **Número de compilação**.
2. Em Configurações › **Opções do desenvolvedor**, ligue **Depuração USB**.
3. No computador, baixe as [Android Platform Tools](https://developer.android.com/tools/releases/platform-tools) e o `IlhaDinamica.apk`.
4. Conecte o cabo, aceite o aviso no celular e rode na pasta das Platform Tools:
   ```
   adb install caminho/para/IlhaDinamica.apk
   ```

**Desligando o Play Protect só durante a instalação**

Play Store › sua foto › Play Protect › ⚙️ › desligue **Verificar apps com o Play Protect**, instale o APK e **ligue de novo** em seguida. Enquanto estiver desligado, o celular fica sem essa proteção.

Nos dois casos, siga depois a partir do passo 3 da lista acima.

## Gerar uma versão nova

Cada envio para `main` compila o APK (aba Actions, em Artifacts). Uma tag `v1.0.1` publica a Release com o APK.

Para que uma versão nova instale por cima da anterior, todas precisam da mesma chave de assinatura. Guarde a chave nos segredos do repositório:

- `KEYSTORE_BASE64`: o arquivo `.p12` em base64
- `KEYSTORE_PASSWORD`: a senha dele

Sem esses segredos o APK sai assinado com uma chave de teste que muda a cada compilação, e para atualizar é preciso desinstalar a versão anterior.

## Como funciona

| Arquivo | Papel |
|---|---|
| `IslandService.kt` | Serviço de acessibilidade que desenha a ilha centrada no recorte da câmera. Não lê a tela. |
| `IslandListener.kt` | Leitor de notificações: player ativo e avisos novos. |
| `IslandUi.kt` | A ilha em Jetpack Compose. |
| `MainActivity.kt` | Tela de configuração no estilo One UI. |
| `IslandState.kt` | Estado compartilhado e preferências. |

Requer Android 12 ou mais novo.

## Licença

MIT: use, copie, modifique e distribua à vontade. Veja [LICENSE](LICENSE).
