# Ilha dinâmica

Uma ilha dinâmica para o Galaxy S23 Ultra, no estilo One UI: uma pílula preta ao redor da câmera frontal que cresce quando há algo para mostrar.

**[Baixar o APK mais recente](https://github.com/kaykeeditor/ilha-dinamica/releases/latest)** · Android 12 ou mais novo · código aberto (MIT)

> Projeto independente. Não é feito, mantido nem aprovado pela Samsung ou pela Anthropic; "One UI", "Galaxy" e "Claude" pertencem aos seus donos.

## O que ela mostra

- **Música e vídeos**: capa do álbum à esquerda da câmera. Um toque abre os controles (anterior, tocar/pausar, próxima); tocar na capa abre o app.
- **Notificações**: o app, o título e o texto por 4,5 segundos. Um toque abre a notificação. Com a tela bloqueada, mostra só o nome do app.
- **Carregamento**: o nível da bateria ao conectar o carregador.
- **Claude**: quando o app do Claude avisa que uma sessão terminou ou precisa de você, o mascote espia pela borda da ilha, dá dois toquinhos nela e mostra a mensagem. Um toque abre a sessão. Funciona com as notificações do app do Claude ligadas.

Cada um pode ser desligado no app. As cores seguem o papel de parede (Material You) e o texto usa a fonte do sistema, que no Galaxy é a da Samsung.

## Bateria

- Nenhum serviço em primeiro plano e nenhuma notificação fixa: os dois serviços são mantidos pelo próprio Android.
- Nada é atualizado em intervalos. A ilha só redesenha quando chega música, aviso ou carregador, e fica vazia (tamanho zero) no resto do tempo.
- Some na horizontal, em jogos e vídeos.

## Instalar no celular

1. No celular, abra [Releases](https://github.com/kaykeeditor/ilha-dinamica/releases/latest) e baixe `IlhaDinamica.apk`.
2. Se o Samsung bloquear a instalação: Configurações › Segurança e privacidade › **Bloqueador automático**, desligue enquanto instala.
3. Abra o app e ative **Serviço da ilha** (Acessibilidade) e **Acesso às notificações**.
4. Se aparecer "Configuração restrita": Configurações › Apps › Ilha dinâmica › ⋮ › **Permitir configurações restritas**, e tente de novo.
5. Toque em **Testar a ilha**.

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
