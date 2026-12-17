# Ilha dinâmica

Uma ilha dinâmica para o Galaxy S23 Ultra, no estilo One UI: uma pílula preta ao redor da câmera frontal que cresce quando há algo para mostrar.

**[Baixar o APK mais recente](https://github.com/kaykeeditor/ilha-dinamica/releases/latest)** · Android 12 ou mais novo · código aberto (MIT)

> Projeto independente. Não é feito, mantido nem aprovado pela Samsung ou pela Anthropic; "One UI", "Galaxy" e "Claude" pertencem aos seus donos.

## O que ela mostra

Tudo abre do mesmo jeito: um ponto na câmera que estica para os lados e desce como uma gaveta. Para fechar, faz o caminho de volta.

- **Música e vídeos**: a capa e um equalizador colados na câmera. Nos primeiros segundos de cada música, o nome aparece rolando embaixo. Um toque abre o player com a capa desfocada no fundo, como o do S23 Ultra.
- **Notificações**: o app, o título e o texto por 4,5 segundos. Se chega outra, ela refaz a abertura por cima, mais rápida. Mensagens que permitem resposta rápida (WhatsApp e outros) ganham o botão **Responder**. Com a tela bloqueada, mostra só o nome do app.
- **Carregamento**: o nível da bateria ao conectar o carregador.
- **Bateria fraca**: quando o sistema avisa bateria baixa (15% no Samsung), um robozinho sai da borda da ilha, dá dois toquinhos e diz "Tô cansado" com a porcentagem.
- **Claude**: quando o app do Claude avisa que uma sessão terminou ou pede aprovação, o mascote sai de dentro da borda da ilha, dá dois toquinhos nela e a mensagem se abre. Pedidos de aprovação trazem os botões (por exemplo Aprovar e Negar) na própria ilha, exceto com o celular bloqueado. Funciona com as notificações do app do Claude ligadas.

Cada item pode ser desligado no app, em **Mostrar na ilha**. As cores seguem o papel de parede (Material You), e o texto usa a fonte do sistema, que no Galaxy é a da Samsung.

O app tem uma tela **Como usar** com tudo o que está abaixo. Para ver como o projeto foi feito, com prints, leia o [devlog](docs/devlog/README.md).

### Gestos

| Na ilha | O que acontece |
|---|---|
| Tocar num aviso | Abre o app que mandou |
| Arrastar o aviso para o lado ou para cima | Dispensa o aviso |
| Puxar a ilha para baixo | Abre a barra de notificações |
| Tocar na música | Abre o player; toque fora para fechar |

### Personalizar

Em **Aparência › Personalizar a ilha** há uma prévia ao vivo e botões de teste (Claude, Aviso, WhatsApp, Música, Abrir player, Carregando, Bateria fraca). Dá para escolher:

- o estilo (Clássico, Transparente ou One UI);
- a opacidade do fundo, até ficar totalmente transparente;
- o contorno fino e a luz na borda;
- o tamanho das notificações, o arredondamento e a largura da pílula;
- o bounce, a velocidade e a cor de destaque.

O interruptor **Glass Pic na música** põe a capa do que está tocando no fundo da pílula, com qualquer estilo. Cada mudança vale na hora para a ilha de verdade e fica salva no celular.

### Para não aparecer aviso duplicado

A Samsung também mostra o próprio pop-up no topo da tela. Para ver só a ilha, desligue o pop-up dos apps que mandam muitos avisos (WhatsApp, Instagram…):

1. Configurações › Notificações › **Notificações do aplicativo**.
2. Toque no app.
3. Desmarque **Pop-up de notificação**.

Deixe **Permitir notificações** ligado. Se desligar, a ilha também não recebe o aviso. A notificação continua na barra e na tela de bloqueio. O aviso de bateria fraca do próprio sistema já é ignorado pela ilha quando o robozinho está ligado, mas o pop-up "A bateria está fraca" da Samsung continua aparecendo.

*Nomes dos menus conferidos no One UI 9 (Galaxy S23 Ultra).*

### Desativar ou desinstalar

A Ilha dinâmica não muda nenhuma configuração da Samsung sozinha. Ao desinstalar, o Android remove o serviço da ilha e o acesso às notificações. Para deixar tudo como era:

1. Se você desmarcou **Pop-up de notificação** em algum app, marque de novo no mesmo lugar (Notificações do aplicativo › o app). O Android não deixa um app mudar as notificações de outros apps, então esse passo precisa ser feito à mão.
2. Para só pausar a ilha, desative o **Serviço da ilha** em Configurações › Acessibilidade › Aplicativos instalados. Para tirar de vez, desinstale o app.

## Bateria

- Nenhum serviço em primeiro plano e nenhuma notificação fixa: os dois serviços são mantidos pelo próprio Android.
- Nada é atualizado em intervalos. A ilha só redesenha quando chega música, aviso ou carregador, e fica vazia (tamanho zero) no resto do tempo.
- Some na horizontal, em jogos e vídeos.
- O equalizador anda em passos de cerca de 7 quadros por segundo, em vez de animar a 120 Hz.
- Com a **Economia de energia** ligada, o equalizador fica parado, o nome da música não rola, a luz da borda e o bounce somem e as transições ficam curtas.

## Instalar no celular

1. No celular, abra [Releases](https://github.com/kaykeeditor/ilha-dinamica/releases/latest) e baixe `IlhaDinamica.apk`.
2. Se o Samsung bloquear a instalação: Configurações › Segurança e privacidade › **Bloqueador automático**, desligue enquanto instala.
3. Abra o app e toque em **Serviço da ilha**. Em Acessibilidade, entre em Aplicativos instalados › Ilha dinâmica e ative.
4. Volte e ative **Acesso às notificações**.
5. Se aparecer "Configuração restrita": Configurações › Apps › Ilha dinâmica › ⋮ › **Permitir configurações restritas**, e tente de novo.
6. Toque em **Testar a ilha**. Depois veja [Para não aparecer aviso duplicado](#para-não-aparecer-aviso-duplicado).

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
