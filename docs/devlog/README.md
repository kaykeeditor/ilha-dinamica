# Devlog da Ilha dinâmica

Este é o diário de como a Ilha dinâmica foi feita: o que mudou em cada etapa, como cada parte funciona por dentro e o que deu errado no caminho. Ele cobre do primeiro commit até a versão 1.6.0.

O app foi construído conversando com o [Claude Code](https://claude.com/claude-code). O dono do projeto testou no próprio Galaxy S23 Ultra e mandou vídeos e pedidos; o Claude escreveu o código, publicou pelo GitHub e, na reta final, testou direto no celular por cabo USB.

## Sumário

1. [A ideia](#a-ideia)
2. [Como a ilha fica por cima de tudo](#como-a-ilha-fica-por-cima-de-tudo)
3. [Linha do tempo](#linha-do-tempo)
4. [Testando no celular de verdade](#testando-no-celular-de-verdade)
5. [O bug que só aparecia no celular](#o-bug-que-só-aparecia-no-celular)
6. [Versão 1.6.0](#versão-160)
7. [Bateria](#bateria)
8. [O que não dá para fazer](#o-que-não-dá-para-fazer)

## A ideia

Um vídeo do Instagram comparava ilhas dinâmicas no Samsung, no iPhone e no Xiaomi. O pedido foi fazer uma para o S23 Ultra que:

- fique em volta da câmera frontal;
- gaste pouca bateria (o celular fica quase sempre na economia de energia);
- pareça feita pela própria Samsung, no estilo One UI;
- seja distribuída pelo GitHub, em código aberto.

Depois vieram a integração com o Claude, a música com capa e equalizador, notificações que substituem o pop-up da Samsung e uma tela para personalizar tudo.

## Como a ilha fica por cima de tudo

| Peça | Para que serve |
|---|---|
| `IslandService` (serviço de acessibilidade) | Desenha a ilha numa janela `TYPE_ACCESSIBILITY_OVERLAY`, que fica acima da barra de status. Não lê o conteúdo da tela (`canRetrieveWindowContent = false`). |
| `IslandListener` (leitor de notificações) | Vê a música tocando (MediaSession) e os avisos novos. |
| Duas janelas | Uma grande, fixa e que não recebe toques, onde a ilha é desenhada; e uma pequena, só do tamanho da ilha, que recebe os toques e repassa para a primeira. Assim o resto da tela continua tocável. |
| `drawerSize` | Um modificador do Jetpack Compose que anima o tamanho da ilha como uma gaveta: primeiro a largura, depois a altura (ao abrir) e o contrário ao fechar. |
| `IslandStage` | O palco da ilha. O serviço usa com o conteúdo real; a tela Personalizar usa o mesmo código com conteúdo de exemplo, para a prévia ser fiel. |

Tudo em Kotlin com Jetpack Compose, sem serviço em primeiro plano e sem notificação fixa. O APK é compilado e assinado no GitHub Actions a cada push; uma tag `v*` publica a versão em Releases.

## Linha do tempo

**16/12 — primeira versão.** A ilha no estilo One UI, o mascote do Claude, a licença MIT e o guia para instalar quando o Play Protect bloqueia.

- O primeiro rascunho não compilava e foi reescrito do zero.
- O mascote do Claude sai de dentro da borda da ilha, mascarado pela parte preta, dá dois toquinhos e a mensagem abre no segundo toque.
- Corrigimos a ilha tremendo e o mascote "falhado". A arte em pixel agora só se move em pixels inteiros.

**17/12 — a abertura.** Pelos vídeos de teste, a ilha entrava pela lateral, cortada num retângulo. Ela passou a nascer de uma bolinha na câmera, esticar para os dois lados e descer como uma gaveta. A janela deixou de mudar de tamanho a cada quadro: agora tem tamanho fixo, e só a janela de toque acompanha a ilha.

**17/12 — Personalizar.** Uma tela com prévia ao vivo e botões de teste. Dá para escolher o estilo (Clássico, Transparente ou One UI), a opacidade, o contorno, a luz na borda, o tamanho das notificações, o arredondamento, a largura, o bounce, a velocidade e a cor de destaque. O player aberto ganhou a capa desfocada com uma vinheta que escurece em direção à câmera, como o do S23 Ultra.

**17/12 — notificações.**

- Ficaram menores, para não cobrir o relógio, o 5G e a bateria.
- Uma notificação nova substitui a anterior.
- Dá para tirar um aviso arrastando para o lado.
- No Claude, primeiro aparece a mensagem e depois os botões Aprovar e Negar.
- Mensagens com resposta rápida (WhatsApp e outros) ganharam o botão **Responder**.

**17/12 — testes no celular.** Os detalhes estão nas seções abaixo.

## Testando no celular de verdade

O dono do projeto disse que no celular a animação estava "estranha" e "tudo diferente da prévia". Em vez de depender de vídeos gravados à mão, o celular foi conectado ao computador com a depuração USB ligada.

Por ali o Claude:

- instalou cada versão nova direto, sem passar pelo bloqueio do Play Protect;
- disparou notificações de teste pelo próprio sistema (`cmd notification post`);
- simulou a bateria caindo para 14% (`dumpsys battery set level`), sem mexer na bateria real;
- gravou a tela (`screenrecord`) e montou quadro a quadro com o `ffmpeg`, para comparar com a prévia.

Cada correção abaixo passou por esse ciclo: compilar no GitHub, instalar, gravar, olhar os quadros.

## O bug que só aparecia no celular

Os quadros da gravação mostraram o problema. Na abertura, um quadradinho escuro aparecia e, no quadro seguinte, o aviso inteiro surgia em fade, já no tamanho final, sem ponto, sem esticar e sem descer. Ao fechar, o aviso sumia de uma vez e deixava um anel em volta da câmera.

![Antes: o aviso aparece inteiro de uma vez](img/01-antes-entrada.png)

![Antes: ao fechar, sobra um anel na câmera](img/02-antes-saida.png)

**A causa:** no Compose, a ordem dos modificadores importa. O recorte arredondado e o fundo preto estavam *depois* do `drawerSize` na corrente. Por isso eles mediam o conteúdo inteiro, e não o tamanho animado da gaveta. A gaveta animava certinho, mas o desenho ignorava. A prévia em HTML simulava a gaveta do jeito certo, por isso as duas eram diferentes.

**A correção:** o recorte, o fundo, o contorno e os gestos passaram a ficar *por fora* da gaveta.

Além disso:

- o contorno não é mais desenhado quando a ilha volta a ser o ponto, o que tirou o anel;
- o fade final espera a gaveta terminar de fechar;
- o texto só aparece depois que a pílula termina de esticar;
- a descida começa quando a esticada está quase no fim, em vez de esperar a mola parar totalmente, porque a mola com bounce deixava a ilha parada como uma barrinha fina.

![Depois: ponto, esticada e descida](img/03-depois-entrada.png)

![Depois: sobe e volta para o ponto](img/04-depois-saida.png)

## Versão 1.6.0

### Várias notificações seguidas

Cada notificação nova refaz a abertura inteira (ponto, esticada, descida) por cima da anterior, 1,7× mais rápida. A de baixo some logo, para o texto dela não aparecer através de um estilo translúcido.

Por dentro, as camadas ficam num único laço do Compose com chaves estáveis (`key(id)`). Assim o cartão antigo mantém o estado quando passa para baixo.

![Uma notificação abrindo por cima da outra](img/05-varias-notificacoes.png)

### Música colada na câmera

A pílula de música ficou só do tamanho da capa, da câmera e do equalizador, com um pequeno respiro dos dois lados. **Glass Pic** (a capa no fundo da pílula) deixou de ser um estilo e virou só um interruptor em Música, que funciona com qualquer estilo.

![Pílula de música com Glass Pic](img/06-musica.png)

### Bateria fraca

Quando o sistema avisa bateria baixa (15% no Samsung), um robozinho em pixel sai da borda da ilha, dá dois toquinhos, com a mesma animação do mascote do Claude, e diz "Tô cansado" com a porcentagem.

- A ilha usa o aviso `ACTION_BATTERY_LOW`, que o sistema manda uma vez só, então nada fica consultando a bateria.
- O aviso de bateria fraca do próprio sistema (etiqueta `low_battery`, canal `LOWBAT`) é ignorado pela ilha, para não cobrir o robô.

![Robozinho da bateria fraca](img/07-bateria-fraca.png)

### Tela Como usar

Um passo a passo dentro do app: primeiros passos, gestos, como evitar o aviso duplicado da Samsung, e como desativar ou desinstalar deixando tudo como era. Os nomes dos menus foram lidos direto do One UI 9 no S23 Ultra.

Também foi conferido que desmarcar "Pop-up de notificação" num app não abaixa a prioridade da notificação. A ilha continua recebendo o aviso.

![Tela Como usar](img/08-tutorial.png)

## Bateria

- Nenhum serviço em primeiro plano. Os dois serviços são mantidos pelo próprio Android.
- Nada roda em intervalos. A ilha só redesenha quando chega música, aviso, carregador ou bateria fraca.
- O equalizador anda a cerca de 7 passos por segundo, não a 120 Hz.
- Na economia de energia: o equalizador fica parado, o nome da música não rola, as molas viram transições curtas e a capa não é desfocada.

## O que não dá para fazer

- **Esconder o pop-up da Samsung pelo app.** Nenhum app pode mudar as notificações de outros apps. Cada pessoa desmarca o pop-up dos apps que quiser, e o tutorial ensina.
- **Voltar os pop-ups sozinho ao desinstalar**, pelo mesmo motivo. O serviço e o acesso às notificações o Android remove sozinho. Os pop-ups desmarcados precisam ser marcados de novo à mão.
- **Esconder o pop-up "A bateria está fraca"** do sistema, que é da própria Samsung.
