# Relatório de Referência: Scroll de Chat de IA e Renderização de Markdown

**Alvo:** app Android nativo em Kotlin/Compose (`com.taboia872.androidassist`)
**Escopo:** pesquisa e regras implementáveis. Nenhum código foi alterado.
**Data da verificação:** todas as URLs abaixo foram testadas com HTTP HEAD e retornaram **200**.

---

## (a) Resposta direta: onde as regras de Markdown são definidas

Sim, existem lugares canônicos e normativos na internet. São **dois níveis**, e é importante não confundi-los:

| Nível | Documento | O que define | URL |
|---|---|---|---|
| **Base normativa** | **CommonMark Spec** (versão 0.31.2, 2024-01-28, de John MacFarlane) | A sintaxe do Markdown: blocos, inlines, fenced code blocks, info string, tabelas **não existem** aqui | [10] |
| **Dialeto de aplicação** | **GitHub Flavored Markdown (GFM) Spec** (0.29-gfm) | Estende o CommonMark com **tabelas**, task lists, strikethrough, autolinks. É um **superset estrito** do CommonMark | [11] |
| **Referência de renderização** | GitHub Docs — "Organizing information with tables" e "Creating and highlighting code blocks" | Como o GitHub (produto) renderiza e documenta essas Features | [11] |

Ponto central da especificação GFM: *"GFM is a strict superset of CommonMark. All the features which are supported in GitHub user content and that are not specified on the original CommonMark Spec are hence known as extensions, and highlighted as such."*[11]

A própria especificação CommonMark explica por que uma spec é necessária: *"Gruber's canonical description of Markdown's syntax does not specify the syntax unambiguously"*,列举 dozens de casos ambíguos que separavam implementações (espaçamento em sub-listas, linha em branco antes de block quote, etc.).[10]

**Resposta prática para o app:** o alvo correto é **GFM**, não CommonMark puro, porque:
1. O modelo de IA (LLM) produz GFM — tabelas com `|`, delimiter row, code fences com linguagem.[11]
2. A lib já usada (`com.mikepenz:multiplatform-markdown-renderer`) declara *"Full GFM — Tables, task lists, strikethrough, autolinks and GitHub alerts, out of the box"* e usa o **JetBrains Markdown** como parser.[12]
3. O parser usado pelo app é `GFMFlavourDescriptor` + `MarkdownParser` do JetBrains — ou seja, já é GFM de fato.[12]

> **Nota importante sobre "padrão de renderização":** as specs definem **sintaxe**, não **aparência visual**. A sintaxe da tabela e do alinhamento é normada; o *design* da tabela (borda, cor de fundo, fonte) é decisão do produto. Por isso o "padrão" de renderização de chat vem de três lugares complementares: CommonMark/GFM (sintaxe), as specs dos highlighter (tokenização/cores) e as specs de UX dos SDKs de chat (scroll).

### Onde a lib atual erra (verificado no código-fonte da v0.41.0)

O `MarkdownTable.kt` da v0.41.0 (versão usada pelo app) **não implementa alinhamento**: o arquivo não contém nenhuma menção a `ALIGN`, `align`, nem ao token `GFMTokenTypes.ALIGN`. Ele renderiza todas as células com `MarkdownTableBasicText` e `TextStyle` sem `TextAlign`, e apenas aplica `FontWeight.Bold` no header.[13]

O `TABLE_SEPARATOR` (a delimiter row do GFM, que é justamente onde o alinhamento é codificado) é tratado com `TABLE_SEPARATOR -> MarkdownDivider()` — ou seja, **é renderizado como um divider visual e a informação de alinhamento é descartada**.[13]

Isso explica exatamente os dois sintomas relatados pelo usuário:
- **alinhamento centro/direita não respeitado** → porque o `:---:` / `---:` nunca chega ao renderer, já que o `MarkdownTable.kt` da v0.41.0 não contém nenhuma menção a `ALIGN` ou `align`;[13]
- **tabelas sem linhas/bordas visíveis** → porque o `MarkdownDivider()` usa `LocalMarkdownColors.current.dividerColor`, que no app está definido com `outline.copy(alpha = 0.4f)` — contraste insuficiente sobre o fundo da tabela.[12][13]

---

## (b) Regras de scroll de chat de IA (implementáveis em Compose)

### O padrão de referência

O padrão se chama **"stick to bottom"** e é o comportamento de ChatGPT, Claude, Perplexity. A biblioteca de referência open-source é a **`use-stick-to-bottom`** (StackBlitz Labs), descrita no próprio README como *"A lightweight React Hook intended mainly for AI chat applications, for smoothly sticking to bottom of messages"*.[6]

Os SDKs de chat de produção convergem para o mesmo conjunto de regras:[7][8][9]

- **Stream Chat (Android Compose)** expõe callbacks separados para cada evento de scroll: `onScrollToBottom` (*"Handler used when the user reaches the newest message. Used to remove the 'New message' or 'Scroll to bottom' actions from the UI"*) e `onScrollToBottomClicked` (*"Handler used when the user clicks on the scroll to bottom button"*).[7]
- **CometChat** implementa a auto-scroll como **flag desligada por padrão**: `scrollToBottomOnNewMessages: boolean` com default `false` — *"When true, automatically scrolls to the bottom when new messages arrive."* O padrão do SDK é, portanto, **mostrar o botão** em vez de puxar o scroll.[8]
- **Sendbird** trata o caso especial da mensagem alta demais: `autoscrollMessageOverflowToTop` — *"When a new message arrives that is taller than the viewport... the message list will scroll to show the top of the new message instead of the bottom"*.[9]
- **Jetchat (amostra oficial do Google)** usa `reverseLayout = true` + botão "Jump to bottom" que só aparece após um threshold.[5]

### R1 — Nunca roubar o scroll do usuário

> **Regra:** se o usuário não está no fim da conversa, nenhuma nova mensagem (nem token de streaming) pode alterar a posição do scroll.[6][7]

**Padrão de referência:** `use-stick-to-bottom` — *"Allows the user to cancel the stickiness at any time by scrolling up."*[6] O Jetchat oficial implementa isso via `reverseLayout = true`, onde a posição do scroll fica ancorada no `key` do item e a lista cresce para cima em vez de empurrar o conteúdo.[5] O `use-stick-to-bottom` reforça que *"Correctly handles Scroll Anchoring. This is where when content above the viewport resizes, it doesn't cause the content currently displayed in viewport to jump up or down."*[6]

**Implementação Compose:** a detecção de "usuário rolou para cima" **não pode** ser feita só por `firstVisibleItemIndex`, porque o `LazyListState` oferece um sinal dedicado: `interactionSource`, documentado como *"InteractionSource that will be used to dispatch drag events when this list is being dragged."*[2] E o `collectIsDraggedAsState` é exatamente a ponte para o estado de Compose: *"Subscribes to this MutableInteractionSource and returns a State representing whether this component is dragged or not. DragInteraction is typically set by interactions such as draggable and scrollable, and higher level components such as LazyRow, available through LazyListState.interactionSource."*[4]

> ⚠️ **Correção de API:** no Compose atual, `collectIsDraggedAsState` está no pacote **`androidx.compose.foundation.interaction`**, não em `androidx.compose.foundation.gestures`. A referência oficial é `androidx.compose.foundation.interaction/collectIsDraggedAsState.composable`.[4] O import `androidx.compose.foundation.gestures.collectIsDraggedAsState` usado hoje em `ChatScrollState.kt:3` aponta para o pacote errado (funciona por compatibilidade/depciação, mas é a API antiga). **Este é um ponto de atenção, não uma correção aplicada.**

### R2 — Detectar "está no fim" de forma confiável

Três APIs oficiais, em ordem de preferência:[2][3]

| API | Semântica documentada | Quando usar |
|---|---|---|
| `LazyListState.canScrollForward` | *"Whether this ScrollableState can scroll forward (consume a positive delta). This is typically false if the scroll position is equal to its maximum value, and true otherwise."*[2] | **Preferida.** Semântica exata de "não há mais para rolar". Basta `!canScrollForward` |
| `layoutInfo.totalItemsCount` | *"The total count of items passed to LazyColumn or LazyRow."*[3] | Contagem total de itens |
| `layoutInfo.visibleItemsInfo` / `viewportEndOffset` | *"The list of LazyListItemInfo representing all the currently visible items."[3] / *"The end offset of the layout's viewport in pixels... You can use it to understand what items from visibleItemsInfo are fully visible."[3] | Cálculo manual quando `canScrollForward` não basta |

**Regra concreta de detecção (falso-negativo zero no fim):** — `canScrollForward` é a API que expressa exatamente "a posição de scroll está no máximo".[2]
```
atBottom = !listState.canScrollForward
```
Complemento opcional quando houver `contentPadding` grande (bubble de input, header fixo), que invalida a conta simples, já que `viewportEndOffset` é definido como "the size of the lazy list layout minus beforeContentPadding":[3]
```
atBottom = !canScrollForward && lastVisibleItem.offset + lastVisibleItem.size <= viewportEndOffset
```
`viewportEndOffset` está documentado como *"the size of the lazy list layout minus beforeContentPadding"*, e `viewportStartOffset` como *"the minimum offset which would be visible. Usually it is 0"*, o que exige atenção quando `beforeContentPadding > 0`.[3]

> **Armadilha (precisão):** `!canScrollForward` significa "não há mais rolagem possível", o que **não** é sinônimo de "o último item está totalmente visível". Com um `contentPadding` inferior grande, `canScrollForward` continua `true` enquanto ainda há padding abaixo para rolar (mesmo com a última mensagem já à vista); e o inverso também vale — `canScrollForward == false` com o último item ainda **cortado** pela borda do viewport, se o padding empurrar o limite. Por isso a regra robusta para "fim visual da conversa" é `canScrollForward == false` **e** a checagem de `viewportEndOffset`, que a doc define como "the size of the lazy list layout minus beforeContentPadding" e que serve justamente para "understand what items from visibleItemsInfo are fully visible".[2][3]

### R3 — "Seguir" só quando o usuário está no fim (auto-scroll condicional)

> **Regra:** o follow automático só atua se `atBottom` for verdadeiro **no momento do trigger**. Uma vez que o usuário sai do fim, o follow é **desligado** e só volta quando ele retorna ao fim ou clica no botão.[6][8]

**Padrão de referência:** `use-stick-to-bottom` expõe três estados distintos — `isAtBottom`, `isNearBottom` (dentro de 70px do fim) e `escapedFromLock` (*"True when the user has scrolled away from the bottom"*). O `use-stick-to-bottom` usa `ResizeObserver` para detectar quando o conteúdo muda de tamanho, em vez de範 relying em scroll events.[6]

**Implementação Compose:** manter um `mutableStateOf<Boolean>` de "following" (a intenção do usuário), atualizado apenas em transições de estado do scroll — nunca a cada frame, conforme a recomendação oficial de `derivedStateOf` + `snapshotFlow`.[1]

```kotlin
// derivação do estado de scroll (evita recomposição a cada pixel)
val atBottom by remember { derivedStateOf { !listState.canScrollForward } }

// intenção do usuário: muda só na transição
LaunchedEffect(listState) {
    snapshotFlow { atBottom }.distinctUntilChanged().collect { isAtBottom ->
        following = isAtBottom
    }
}
```
O guia oficial do Compose é explícito: *"Note: The example above uses derivedStateOf() to minimize unnecessary compositions"*, e para efeitos colaterais recommends `snapshotFlow()` com `distinctUntilChanged()`.[1]

### R4 — Botão "ir para o fim" / indicador de mensagem nova

> **Regra:** mostrar o botão **somente** quando (a) a conversa não cabe na tela **e** (b) o usuário não está no fim. Ao clicar: rolar até o fim e **reativar** o follow.[7][8]

**Padrão de referência:** Stream Chat usa a mesma ação para os dois casos — o handler `onScrollToBottom` *"removes the 'New message' or 'Scroll to bottom' actions from the UI"*, mostrando que os dois rótulos são o **mesmo controle** em contextos diferentes.[7] O Jetchat usa `JumpToBottom` com threshold:[5]

**Referência de implementação (Jetchat, código oficial do Google):**[5]
```kotlin
// Show the button if the first visible item is not the first one or if the offset is
// greater than the threshold.
val jumpToBottomButtonEnabled by remember {
    derivedStateOf {
        scrollState.firstVisibleItemIndex != 0 ||
            scrollState.firstVisibleItemScrollOffset > jumpThreshold
    }
}
JumpToBottom(
    enabled = jumpToBottomButtonEnabled,
    onClicked = { scope.launch { scrollState.animateScrollToItem(0) } },
    ...
)
```
(Note que o Jetchat usa `reverseLayout = true`, então o índice `0` é o **mais recente**.)[5]

**Sobre o rótulo:** o Stream Chat distingue "New message" (contador) de "Scroll to bottom" (botão genérico) — a distinção útil é: se há mensagens **novas** desde que o usuário saiu do fim, o rótulo pode ser "↓ N novas mensagens"; caso contrário, é só a seta.[7]

### R5 — Streaming: evitar jitter e re-scroll

> **Regra:** durante o streaming, **nunca** chamar `scrollToItem` a cada token. A posição do scroll deve ser mantida pela **âncora do próprio layout**, não por um comando de scroll.[6]

**Por que:** o `use-stick-to-bottom` é explícito sobre isso: *"Uses a custom implemented smooth scrolling algorithm, featuring velocity-based spring animations (with configurable parameters). Other libraries use easing functions with durations instead, but these doesn't work well when you want to stream in new content with variable sizing - which is common for AI chatbot use cases."*[6]

**Padrão de referência em Compose:**
1. **`reverseLayout = true`** (estilo Jetchat): a lista cresce **para cima**, e o item mais novo fica ancorado no fim sem nenhum comando de scroll durante o streaming.[5] Este é o caminho mais robusto contra jitter — é a solução que a própria amostra oficial do Google escolhe.
2. **Item sentinela no fim + `scrollBy(delta)`**: quando o último bubble cresce em altura, rola-se exatamente o **delta de pixels** do crescimento — preservando a posição do usuário dentro da mensagem que ele está lendo. É a técnica usada pelo `ChatScrollState.kt` atual do app (`FollowInfo` com `lastContentSize` e `scrollBy(delta)`). O tamanho do item vem de `layoutInfo.visibleItemsInfo`, documentado como "The list of LazyListItemInfo representing all the currently visible items".[3]
3. **Medir antes de rolar:** o `snapshotFlow` já emite só quando o `layoutInfo` muda — mas `layoutInfo.visibleItemsInfo.last().size` só reflete o tamanho **já medido**. Um `scrollBy` disparado antes do layout novo pode usar o tamanho antigo e "perder" um frame. A correção é ler o tamanho já medido pelo layout e aplicar o delta:[3]
   ```kotlin
   snapshotFlow { layoutInfo.visibleItemsInfo.lastOrNull()?.size }
       .collect { newSize ->
           val delta = newSize - previousSize
           if (delta > 0 && following) listState.scrollBy(delta.toFloat())
           previousSize = newSize
       }
   ```
   O `scrollBy` é *suspend* e consome o delta já aplicado pelo layout, evitando o salto — a mesma族的 suspensão que a doc oficial exige para `scrollToItem`/`animateScrollToItem`.[1]

**Nota sobre `scrollToItem` vs `animateScrollToItem`:** a doc oficial distingue: `scrollToItem()` *"immediately snaps the scroll position"* e `animateScrollToItem()` *"scrolls using an animation (also known as a smooth scroll)"*; ambas são `suspend` e precisam ser invocadas em coroutine.[1] **Regra:** scroll **imediato** (`scrollToItem`) para correções de layout durante streaming; scroll **animado** (`animateScrollToItem`) apenas para o clique do botão "ir para o fim" e para o envio da mensagem do usuário.

### R6 — Mensagem mais alta que a viewport

> **Regra:** se a nova mensagem for mais alta que a tela, mostrar o **início** da mensagem, não o fim.[9]

**Padrão de referência:** Sendbird, opção `autoscrollMessageOverflowToTop` — *"When a new message arrives that is taller than the viewport, you can configure the scroll behavior... the message list will scroll to show the top of the new message instead of the bottom. This is useful when messages contain long content like images or text blocks, ensuring users see the beginning of new messages."*[9]

**Implementação:** `listState.scrollToItem(index = lastIndex, scrollOffset = 0)` posiciona o item no topo do viewport (a doc da API: *"Instantly brings the item at index to the top of the viewport, offset by scrollOffset pixels"*).[2]

### R7 — chave estável nos itens

> **Regra:** cada mensagem deve ter `key` estável e única (ex.: `message.id`) — é o que a amostra oficial do Google faz com `item(key = content.id, contentType = "message")`.[5]

**Por que:** o Jetchat usa `item(key = content.id, contentType = "message")`.[5] Sem chave estável, o Compose reutiliza slots e o scroll "salta" quando a lista cresce — a causa mais comum de scroll irregular.

### R8 — Estado do scroll fora da composição

> **Regra:** leituras de `layoutInfo`/`firstVisibleItemIndex` para *efeitos colaterais* devem ir por `snapshotFlow`; apenas leituras para *atualizar UI* vão em `derivedStateOf`.[1]

**Padrão de referência:** doc oficial — *"Note that this property is observable and if you use it in the composable function it will be recomposed on every change causing potential performance issues. If you want to run some side effects like sending an analytics event or updating a state based on this value consider using snapshotFlow"*, e o exemplo oficial usa `snapshotFlow { ... }.map { ... }.distinctUntilChanged().filter { it }.collect { ... }`.[1]

### Resumo das regras de scroll

| # | Regra | Padrão de referência | API Compose |
|---|---|---|---|
| R1 | Nunca roubar o scroll do usuário | `use-stick-to-bottom`[6], Jetchat[5], Stream[7] | `collectIsDraggedAsState` (pacote `foundation.interaction`)[4] |
| R2 | Detectar o fim com confiabilidade | Doc oficial `LazyListState`[2], `LazyListLayoutInfo`[3] | `!canScrollForward` + `viewportEndOffset` |
| R3 | Seguir só se o usuário está no fim | `use-stick-to-bottom` (`isAtBottom`, `escapedFromLock`)[6] | `derivedStateOf` + `snapshotFlow`[1] |
| R4 | Botão "ir para o fim" quando não está no fim | Stream[7], CometChat[8], Jetchat[5] | `derivedStateOf` + `animateScrollToItem` |
| R5 | Streaming sem jitter | `use-stick-to-bottom` (spring vs easing)[6] | `reverseLayout=true` ou `scrollBy(delta)` |
| R6 | Mensagem maior que a viewport | Sendbird `autoscrollMessageOverflowToTop`[9] | `scrollToItem(index, scrollOffset=0)`[2] |
| R7 | `key` estável por mensagem | Jetchat[5] | `item(key = content.id)` |
| R8 | Efeitos colaterais via `snapshotFlow` | Doc oficial[1] | `snapshotFlow { }.distinctUntilChanged()` |

---

## (c) Regras de renderização de Markdown em chat

### C1 — Tabelas: alinhamento vem da delimiter row do GFM

**Regra (normativa, GFM):** a delimiter row contém células cujo único conteúdo são hífens (`-`) e, opcionalmente, um **dois-pontos** à esquerda, à direita, ou ambos:[11]

> *"The delimiter row consists of cells whose only content are hyphens (-), and optionally, a leading or trailing colon (:), or both, to indicate left, right, or center alignment respectively."*[11]

Mapeamento exato (do exemplo 199 da spec, que renderiza `align="center"` e `align="right"`):[11]

| Delimiter | Alinhamento | HTML de saída da spec |
|---|---|---|
| `---` | left (padrão) | *(sem atributo)* |
| `:---` | left | `align="left"` |
| `:---:` | **center** | `align="center"` |
| `---:` | **right** | `align="right"` |

Exemplo literal da spec GFM:
```
| abc | defghi |
:-: | -----------:
bar | baz
```
→
```html
<th align="center">abc</th>
<th align="right">defghi</th>
```
[11]

**Outras regras normativas da tabela GFM** (todas da spec):[11]
- A tabela é composta por *"a single header row, a delimiter row separating the header from the data, and zero or more data rows"*.[11]
- *"Each row consists of cells containing arbitrary text, in which inlines are parsed, separated by pipes (|). A leading and trailing pipe is also recommended for clarity"*.[11]
- *"Spaces between pipes and cell content are trimmed."*[11]
- *"The header row must match the delimiter row in the number of cells. If not, a table will not be recognized."*[11]
- *"The table is broken at the first empty line, or beginning of another block-level structure."*[11]
- *"Block-level elements cannot be inserted in a table."*[11]
- Para incluir um pipe no conteúdo: *"Include a pipe in a cell's content by escaping it"* (`\|`).[11]

**Regra de implementação (o gap atual do app):**
1. Ler a **delimiter row** (a 2ª linha da tabela) e extrair o alinhamento de cada coluna a partir dos `:`, exatamente como a spec define.[11]
2. **Não descartar** a delimiter row como se fosse só um separador visual — nela está codificado o alinhamento, e é isso que a implementação atual da lib faz ao mapear `TABLE_SEPARATOR -> MarkdownDivider()`.[13]
3. Aplicar `TextAlign.Start` / `TextAlign.Center` / `TextAlign.End` na `TextStyle` de cada célula, porque o `MarkdownTableBasicText` da lib não aplica nenhum `TextAlign` por padrão.[13]
4. O header deve ser **bold** — o padrão visual da spec (renderização GFM usa `<th>`) e o que o renderer já faz (`FontWeight.Bold` no header)[13].

> **Onde a lib可用:**
> - O `MarkdownTable.kt` da v0.41.0 **descarta** a delimiter row (`TABLE_SEPARATOR -> MarkdownDivider()`) e **não** lê alinhamento (zero menções a `ALIGN` no arquivo).[13]
> - A via correta é **override do componente `table`** via `markdownComponents(table = { ... })` — a API já é usada no app (`MarkdownText.kt:104`)[12], então é um override surgical: ler o nó, extrair o separador, aplicar `TextAlign`.
> - O `node.getTextInNode(content)` dá o markdown bruto da tabela; a delimiter row é a linha que casa com `^\s*\|?\s*:?-{3,}:?\s*(\|\s*:?-{3,}:?\s*)*\|?\s*$`.
> - Atenção: o `MarkdownTableBasicText` da lib usa `buildMarkdownAnnotatedString` para o conteúdo inline da célula — o `TextAlign` deve ser aplicado no **nível do `Text`**, não no `AnnotatedString` (que não tem alinhamento). A lib aceita `style` como parâmetro, o que permite passar `style.copy(textAlign = ...)` por célula se a API de override expuser isso.[13]

### C2 — Tabelas: linhas e bordas visíveis

**Regra:** a tabela renderizada deve ter **grade legível**: header em negrito, uma linha divisória após o header, e linhas de separação entre as linhas do corpo — espelhando a estrutura `<thead>`/`<tbody>` que a spec GFM produz.[11]

**Padrão de referência:** a spec GFM produz `<thead>` + `<tbody>` com `<th>`/`<td>` — a **separação visual** é responsabilidad do renderizador, não da spec.[11] O padrão visual do GitHub (produto que dá nome ao GFM) é justamente cabeçalho bold + linhas horizontais.

**Problema atual identificado (verificado no código do app):**
- O `MarkdownText.kt` usa `markdownColor(dividerColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))` para o `MarkdownDivider()` interno da lib.[12][13]
- Sobre o fundo da tabela (`tableBackground = onSurface.copy(alpha = 0.08f)`), um `outline` a 40% em tema claro **desaparece** — é literalmente o sintoma "tabelas sem linhas visíveis". A cor de divisor é configurável via `markdownColor(dividerColor = ...)`.[12]

**Regras de correção:**
1. Usar uma cor de divisor **derivada do texto** (`baseStyle.color.copy(alpha = 0.35f)` para o header e `0.18f` para as linhas do corpo) em vez do `outline` do tema — o texto sempre contrasta com o fundo.[12][13]
2. Alternativa: usar `HorizontalDivider` explícito no override do componente `table` (o app já faz isso no `TableBlock` do renderer de streaming, linhas 344-358 do `MarkdownText.kt`).
3. Garantir contraste mínimo percebido: a cor da linha deve ter Δ de luminância perceptível contra o fundo da tabela — regra prática: **≥ 20% de opacidade do texto** sobre o fundo da tabela.

### C3 — Code blocks: linguagem declarada + syntax highlighting

**Regra (normativa, CommonMark):**
> *"An info string can be provided after the opening code fence. Although this spec doesn't mandate any particular treatment of the info string, the first word is typically used to specify the language of the code block. In HTML output, the language is normally indicated by adding a class to the code element consisting of language- followed by the language name."*[10]

Exemplo literal da spec (bloco indentado, para não aninhar fences):

    ```ruby
    def foo(x)
      return 3
    end
    ```

    →

    <pre><code class="language-ruby">...</code></pre>

[10]

Portanto: **a primeira palavra da info string é a linguagem**. Regras derivadas:[10]
- O nome da linguagem deve ser extraído da info string (não de adivinhação pelo conteúdo), como a spec descreve.[10]
- A spec **não** obriga auto-detecção: *"this spec doesn't mandate any particular treatment of the info string"*. Logo, código sem linguagem declarada **não tem highlighting garantido** — é comportamento esperado, não bug.[10]
- A spec permite info strings adicionais (`~~~~ ruby startline=3 $%@#$`) — o parser deve tomar apenas a **primeira palavra**.[10]

**Padrão de taxonomia de tokens (o vocabulário de cores):** o `Pygments` documenta a hierarquia canônica de tipos de token usada como taxonomia de referência por quase todos os highlighters: `Token.Text`, `Token.Keyword`, `Token.Name`, `Token.Literal` (→ `.String`, `.Number`), `Token.Operator`, `Token.Punctuation`, `Token.Comment`, `Token.Generic`.[20]

**Padrão de implementação (highlighter):**
- **highlight.js**: *"The Internet's favorite JavaScript syntax highlighter... 193 languages and 516 themes"*, com *"Automatic language detection"* e funcionando com *"any HTML markup"*.[15][16]
  Quando a detecção automática não serve: *"you can specify the language manually by using the class attribute: `<pre><code class="language-html">`"*.[16] Para bloco sem highlight: `class="language-plaintext"`; para pular o highlight: `class="nohighlight"`.[16]
- **rehype-highlight** (o plugin usado com `react-markdown`): usa `highlight.js` via `lowlight`; *"bundles 37 common languages by default"*; *"You can specify the code language (such as Python) with a `language-*` or `lang-*` class"*; e *"By default, code without such a language class is not highlighted"* — com `detect: true` para auto-detectar.[19]
- **Prism**: *"All styling is done through CSS, with sensible class names like `.comment`, `.string`, `.property` etc."*, com *"Language classes are inherited so you can only define the language once"*, e a marcação via `code.language-xxxx`.[17]
- **Shiki**: *"A beautiful yet powerful syntax highlighter"* — *"Accurate & Beautiful TextMate grammar powered, same engine as your VS Code"*, *"Zero Runtime — Runs ahead of time"*, com suporte a **temas duplos** (light/dark) via `Dual Themes`.[18]
- **markdown-it**: parser que *"Follows the CommonMark spec + adds syntax extensions & sugar"* e é *"Configurable syntax! You can add new rules and even replace existing ones"* — ou seja, o **parsing é separado** da **renderização**, e é via plugin `highlight` que o tokenizador entra.[21]

**O que isso significa para o app (regras concretas):**
1. **A linguagem vem da info string** (`\u0060\u0060\u0060kotlin`), não de adivinhação. O `MarkdownCodeFence` da lib já entrega a linguagem ao callback `block = { code, language, textStyle -> ... }`.[14]
2. **Normalizar aliases**: o modelo escreve ` ```js `, ` ```kt `, ` ```sh `. O highlighter precisa de um mapa de aliases → identificador canônico. O `CodeHighlighter.ALIASES` do app já faz exatamente isso (35 aliases → `SyntaxLanguage`).[14]
3. **Fallback explícito**: linguagem desconhecida → `SyntaxLanguage.DEFAULT` (código sem cores de keyword, mas legível), que é o fallback do próprio `MarkdownHighlightedCode` da lib.[14]
4. **Cor themed, não hardcoded**: o tema do highlighter deve seguir o tema do app (claro/escuro). A lib oficial expõe `SyntaxThemes.atom(darkMode = isDarkTheme)` e `Highlights.Builder().theme(...)`.[12][14]
5. **Contraste garantido**: as cores do tema de highlight devem ter contraste alto contra o `codeBackground`. Regra prática: escolher o `codeBackground` a partir de `surfaceVariant`/`onSurface.copy(alpha)` e o tema de highlight correspondente (claro↔claro, escuro↔escuro), usando o `Highlights.Builder().theme(SyntaxThemes...)` que a lib expõe.[12][14]

**Problema atual identificado no app:** o `MarkdownText.kt` **ja** faz o highlighting correto no `CopyableCodeFence` via `CodeHighlighter.highlight(...)` com `fenceLanguage` vindo do `MarkdownCodeFence`.[14][12] O que **não** está coberto é o caminho `MarkdownTextStreaming` → `CodeBlockSurface`, que renderiza o código **sem** highlighting (linhas 402-418 do `MarkdownText.kt`) — durante o streaming, os blocos de código aparecem sem cor. Este é o gap real de "code blocks sem cores" enquanto a mensagem ainda está chegando.

### C4 — Boas práticas de code block em chat mobile

| Regra | Fundamento |
|---|---|
| Linguagem declarada visível (badge "kotlin") no header do bloco | A info string é a fonte da linguagem[10]; o `showHeader = true` da lib mostra *"header with code language + copy button"*[12] |
| Botão de copiar | `MarkdownHighlightedCodeFence(showHeader = true)` já entrega *"header with code language + copy button"*[12][14] |
| Scroll horizontal do código, nunca wrap | Código longo quebrando linha é ilegível; o app já usa `horizontalScroll` |
| Fonte monoespaçada | `FontFamily.Monospace` |
| Contraste tema claro/escuro | `SyntaxThemes.default(darkMode = ...)` / `SyntaxThemes.atom(darkMode = ...)`[12][14] |
| Sem auto-detecção custosa por token | A spec não exige; e highlight.js só oferece detecção automática como opção[16]; `rehype-highlight` mantém o **default sem detecção** (*"By default, code without such a language class is not highlighted"*)[19] |

### C5 — O que NÃO é padronizado

A spec GFM **não** define cor, borda, fonte, tamanho, nem padding de tabela/código — só sintaxe.[11] O `Markdown Guide` reforça que *"Not all Markdown applications support extended syntax elements. You'll need to check whether or not the lightweight markup language your application is using supports the extended syntax elements you want to use."*[22] Portanto, tabelas sem borda e code blocks sem cor **não são violação de spec** — são decisões de design que o app escolhe. O que a spec garante é que a **sintaxe** de alinhamento (`:-:` / `-:`) **tem de ser respeitada** quando presente.

---

## (d) Resumo das fontes (todas verificadas com HTTP 200)

### Scroll de chat
| ID | Fonte | URL |
|---|---|---|
| [1] | Android Developers — Compose Lists (control scroll position, derivedStateOf, snapshotFlow) | https://developer.android.com/develop/ui/compose/lists |
| [2] | AndroidX — `LazyListState` (`canScrollForward`, `firstVisibleItemIndex`, `scrollToItem`, `animateScrollToItem`, `interactionSource`) | https://developer.android.com/reference/kotlin/androidx/compose/foundation/lazy/LazyListState |
| [3] | AndroidX — `LazyListLayoutInfo` (`visibleItemsInfo`, `totalItemsCount`, `viewportEndOffset`, `viewportStartOffset`) | https://developer.android.com/reference/kotlin/androidx/compose/foundation/lazy/LazyListLayoutInfo |
| [4] | AndroidX — `collectIsDraggedAsState` (pacote `foundation.interaction`) | https://developer.android.com/reference/kotlin/androidx/compose/foundation/interaction/collectIsDraggedAsState.composable |
| [5] | Google — Jetchat (compose-samples): `reverseLayout`, `JumpToBottom`, `key` | https://github.com/android/compose-samples/blob/main/Jetchat/app/src/main/java/com/example/compose/jetchat/conversation/Conversation.kt |
| [6] | StackBlitz Labs — `use-stick-to-bottom` (padrão de referência do stick-to-bottom) | https://github.com/stackblitz-labs/use-stick-to-bottom |
| [7] | Stream Chat — Android Compose `MessageList` (onScrollToBottom, "New message") | https://getstream.io/chat/docs/sdk/android/compose/message-components/message-list/ |
| [8] | CometChat — `MessageList` (`scrollToBottomOnNewMessages`, default `false`) | https://www.cometchat.com/docs/ui-kit/angular/components/cometchat-message-list |
| [9] | Sendbird — `autoscrollMessageOverflowToTop` | https://sendbird.com/docs/chat/uikit/v3/react/modules/group-channel |

### Markdown
| ID | Fonte | URL |
|---|---|---|
| [10] | CommonMark Spec 0.31.2 (fenced code blocks, info string) | https://spec.commonmark.org/0.31.2/ |
| [11] | GitHub Flavored Markdown Spec (tabelas, alinhamento, delimiter row) | https://github.github.com/gfm/ |
| [12] | mikepenz — `multiplatform-markdown-renderer` (GFM, `-code` module, `markdownComponents`) | https://github.com/mikepenz/multiplatform-markdown-renderer |
| [13] | mikepenz v0.41.0 — `MarkdownTable.kt` (sem suporte a alinhamento; `TABLE_SEPARATOR -> MarkdownDivider()`) | https://raw.githubusercontent.com/mikepenz/multiplatform-markdown-renderer/v0.41.0/multiplatform-markdown-renderer/src/commonMain/kotlin/com/mikepenz/markdown/compose/elements/MarkdownTable.kt |
| [14] | mikepenz v0.41.0 — `MarkdownHighlightedCode.kt` (highlighter, `showHeader`, `SyntaxThemes`) | https://raw.githubusercontent.com/mikepenz/multiplatform-markdown-renderer/v0.41.0/multiplatform-markdown-renderer-code/src/commonMain/kotlin/com/mikepenz/markdown/compose/elements/MarkdownHighlightedCode.kt |
| [15] | highlight.js (193 linguagens, 516 temas, auto-detect) | https://highlightjs.org/ |
| [16] | highlight.js — README (classes `language-*`, `plaintext`, `nohighlight`) | https://github.com/highlightjs/highlight.js |
| [17] | Prism (classes CSS de token, `code.language-xxxx`) | https://prismjs.com/ |
| [18] | Shiki (TextMate/VS Code, dual themes, zero runtime) | https://shiki.style/ |
| [19] | rehype-highlight (`react-markdown` + highlight.js/lowlight, 37 linguagens) | https://github.com/rehypejs/rehype-highlight |
| [20] | Pygments — Builtin Tokens (taxonomia canônica de tipos de token) | https://pygments.org/docs/tokens/ |
| [21] | markdown-it (CommonMark + extensões, parsing separado de renderização) | https://github.com/markdown-it/markdown-it |
| [22] | Markdown Guide — Extended Syntax (tabelas, code blocks, syntax highlighting como extensão) | https://www.markdownguide.org/extended-syntax/ |

### Fontes descartadas (verificadas e **não** incluídas)
- `https://m3.material.io/components/chat/guidelines` → **HTTP 404**. O Material Design 3 **não possui** um componente "Chat"; a lista oficial de componentes (`/components`) não contém chat. **Não usei guideline de M3 para chat porque ela não existe.**
- `https://developer.android.com/reference/kotlin/androidx/compose/foundation/gestures/collectIsDraggedAsState` → **HTTP 404** (a API real está em `foundation.interaction`)[4].
- `https://highlightjs.org/docs` → **HTTP 404** (a doc real está no README do repo)[16].
- `https://github.github.com/linguist/linguist/blob/master/docs/adding-languages.md` → **HTTP 404** (branch `master` não existe mais).

## Sources

[1] https://developer.android.com/develop/ui/compose/lists
[2] https://developer.android.com/reference/kotlin/androidx/compose/foundation/lazy/LazyListState
[3] https://developer.android.com/reference/kotlin/androidx/compose/foundation/lazy/LazyListLayoutInfo
[4] https://developer.android.com/reference/kotlin/androidx/compose/foundation/interaction/collectIsDraggedAsState.composable
[5] https://github.com/android/compose-samples/blob/main/Jetchat/app/src/main/java/com/example/compose/jetchat/conversation/Conversation.kt
[6] https://github.com/stackblitz-labs/use-stick-to-bottom
[7] https://getstream.io/chat/docs/sdk/android/compose/message-components/message-list
[8] https://www.cometchat.com/docs/ui-kit/angular/components/cometchat-message-list
[9] https://sendbird.com/docs/chat/uikit/v3/react/modules/group-channel
[10] https://spec.commonmark.org/0.31.2
[11] https://github.github.com/gfm
[12] https://github.com/mikepenz/multiplatform-markdown-renderer
[13] https://raw.githubusercontent.com/mikepenz/multiplatform-markdown-renderer/v0.41.0/multiplatform-markdown-renderer/src/commonMain/kotlin/com/mikepenz/markdown/compose/elements/MarkdownTable.kt
[14] https://raw.githubusercontent.com/mikepenz/multiplatform-markdown-renderer/v0.41.0/multiplatform-markdown-renderer-code/src/commonMain/kotlin/com/mikepenz/markdown/compose/elements/MarkdownHighlightedCode.kt
[15] https://highlightjs.org
[16] https://github.com/highlightjs/highlight.js
[17] https://prismjs.com
[18] https://shiki.style
[19] https://github.com/rehypejs/rehype-highlight
[20] https://pygments.org/docs/tokens
[21] https://github.com/markdown-it/markdown-it
[22] https://www.markdownguide.org/extended-syntax
