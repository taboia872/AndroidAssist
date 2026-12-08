# Roadmap AndroidAssist

Estratégia e backlog de funcionalidades. **Este arquivo é a fonte da verdade do
que está planejado** — se um chat encher, retome lendo este arquivo + a skill
`androidassist-app` (regras, armadilhas, fluxo de build).

Última atualização: 2026-12-02 (bugs de chat corrigidos: streaming de token, tabela, piscar, scroll, fala, idioma da tarefa).

---

## Estado atual (v0.5.0, 2026-11-29)

Já existe e funciona:

- Chat multi-provider com streaming, blocos (pensamento/resposta/tool), markdown,
  visão (imagem), PDFs. Provedores: OpenRouter, Groq, Ollama Cloud/PC, NVIDIA NIM,
  Local (llama.cpp), DuckProxy, Obscurify (proxy local grátis + API oficial) e
  endpoints custom.
- Botão "+" no chat: anexar foto, anexar documento, busca web por conversa e as
  ferramentas do celular — o que você desmarca **continua desmarcado nos
  próximos chats** (a escolha fica salva em `AppSettings.disabledAbilities`).
- Inspetor de prompt (Configurações › Sistema, no topo): o system prompt, o
  JSON das tools, o ponto onde entra a mensagem e o tamanho exato.
- Tarefas agendadas (Configurações › Sistema, no topo): uma vez/diário/semanal
  **ou a cada N minutos dentro do dia**, com janela de horário (fora dela a
  tarefa não dispara), persona, pre-prompt, ferramentas liberadas e fala.
- Modo "prompt enxuto" (descrições de uma linha) e memórias em dois
  interruptores (ler x guardar).
- Preset "Local (llama.cpp)" e a entrada do DuckProxy no seletor de provider.
- Histórico: apagar um chat ou todos de uma vez.
- Voz: STT (sistema ou Groq Whisper) e TTS (sistema ou FishAudio), com VAD adaptativo.
- Tools independentes com **toggle por habilidade**: busca web, habilidades
  Android (alarme, timer, agenda, **abrir link**, arquivos, localização) e
  3 tools de memória. Cada grupo tem seu switch. As habilidades desmarcadas
  no "+" do chat ficam desmarcadas nos próximos chats (a escolha é salva).
- O prompt lista **apenas as tools disponíveis** (nunca as desligadas) — o modelo
  só pode chamar o que foi declarado no request.
- Personas completas (prompt + modelo + voz + busca).
- Backup fracionado (personas / memórias / chaves / chats / endpoints).
- Overlay do gesto do assistente.

O que **NÃO** existe ainda (verificado no código em 2026-11-16):

| Capacidade | Status |
|---|---|
| Pasta apontada + tools de arquivo | ✅ feito (`493e508` + `359a4dd`) — inclusive subpastas |
| Pasta de backup dentro da pasta apontada | ✅ feito (`96a8c57`) |
| Agendamento de tarefa (executor em background) | ✅ **FEITO** (`4061671` + `bdfe4b8`, 2026-11-21) — agenda, FGS, `.md` na pasta, notificação; **em teste pelo usuario** |
| **O modelo agenda as próprias tarefas** | ✅ **FEITO** (`977cc83` + `c97fa05`) — `schedule_task`, `list_tasks`, `cancel_task` (ability com toggle próprio) |
| Página HTML gerada + link no chat | ❌ não existe (nenhum `WebView` no app) |
| Modelo por tarefa / pipeline imagem→principal | ❌ não existe (`AppConfig` tem UM `model`) |
| Tarefa agendada em forma de LISTA de tarefas | ❌ não existe (ideia do usuario em 2026-12-02 — ver "Próximos passos") |
| **Orquestrador**: o modelo principal usa modelos auxiliares para o que ele não faz | ❌ não existe (ideia do usuario em 2026-12-05 — ver "(k)") |
| Tools de imagem executadas em PARALELO (várias de uma vez) | ❌ não existe (o loop de tools roda em SÉRIE — o `streamRound` chama uma tool por vez) |
| Endpoint HTTP do app para servir as capacidades a OUTROS consumidores | ❌ não existe (a interface interna `ImageProvider` é o ponto de extensão; o endpoint é o degrau seguinte) |
| Leitura de tela do dispositivo | ❌ não existe (pesquisa em `docs/PROACTIVITY.md`: notificação + usage-stats são o caminho barato; AccessibilityService é proibido pela Play para assistentes) |
| Tocar mídia (música/arquivo/YouTube) | ❌ **REMOVIDO** (2026-11-19, por decisão do usuario: o assistente não reproduz música) |
| Enviar mensagem a contato específico | ❌ **REMOVIDO** (2026-12-02, junto com `share_text`, `open_app`, clipboard e mapas) |

---

## Ordem de execução (acordada com o usuario)

| # | Item | Esforço | Impacto | Status |
|---|---|---|---|---|
| 1 | **(a) Pasta apontada + tools de arquivo** | médio | alto | ✅ **FEITO** (commit `493e508`) |
| 2 | **(e) Contato + WhatsApp** | médio | alto | ❌ **REMOVIDO** (2026-12-02, junto com `open_app`/clipboard/share/mapas) |
| 3 | (d) `play_media` — tocar música | baixo | alto | ❌ **CANCELADO** (removido em 2026-11-19) |
| 4 | (c) `modelVision` — pipeline de imagem | médio | médio | pendente |
| 5 | (b) Agendamento de tarefas | alto | alto | ✅ **FEITO** (`4061671` + `bdfe4b8`) |
| 6 | **(f) O modelo agenda as próprias tarefas** | médio | alto | ✅ **FEITO** (`977cc83` + `c97fa05`) |
| 7 | **(g) Tarefa agendada em forma de LISTA** | médio | alto | ⬜ **IDEIA DO USUÁRIO** (2026-12-02) — a implementar |
| 8 | (h) `modelVision` por tarefa | — | — | ⬜ pendente (depende de (c)) |
| 9 | **(k) Orquestrador + geração de imagem** | alto | alto | 🟡 **PARCIAL** — a geração de imagem existe (tool `generate_image` + `ImageProvider`); o orquestrador em si é o degrau seguinte |

### Por que (a) e (e) juntas

(a) cria a infraestrutura de "pasta apontada" (SAF `ACTION_OPEN_DOCUMENT_TREE` +
persistência de URI). (e) precisa de um lugar para gravar a fila de mensagens e
de um padrão de permissão (`READ_CONTACTS`). As duas são **tools novas no mesmo
mecanismo**: `ToolAbility` + `DeviceTools` + `AppSettings` + a aba Ferramentas.
Fazê-las no mesmo ciclo evita dois passes pelo mesmo código.

### O que foi feito em (a)+(e) — commits `493e508` + `326c71a`

1. ✅ `AppSettings`: `workspaceFolderUri` + `contactsPermissionGranted`.
2. ✅ SAF: `SettingsScreen` → botão "escolher pasta" (`OpenDocumentTree`)
   + `takePersistableUriPermission` (o grant persiste após restart).
3. ✅ Tools de arquivo: `write_file`, `read_file`, `list_files`, `delete_file`
   (`tools/Workspace.kt`, via `DocumentsContract`).
4. ✅ Tool de contato: `send_message` — resolve nome→telefone via
   `ContactsContract` (`tools/Contacts.kt`, busca sem acento) e abre o
   WhatsApp/Telegram/SMS com o texto **pré-preenchido**.
5. ✅ **FEITO** (commit `96a8c57`): o backup grava direto na pasta do app
   dentro da pasta apontada — `<pasta>/AndroidAssist/backups/`. O botão de
   exportar não abre mais o seletor do sistema e o de importar restaura o
   backup mais recente da pasta.
6. ✅ **FEITO** (commit `359a4dd`): subpastas. `list_files` devolve arquivos
   **e** pastas, todas as tools de arquivo aceitam `folder` (caminho
   relativo à raiz) e há a tool `create_folder`.

### Por que (b) fica por último

É o único que muda a natureza do app (de "assistente que você chama" para
"assistente que age"). Traz custo de bateria, a política de background do
Android (janela de doze horas) e um consumidor de cota que precisa de limite.
Faz por último, com (a) já no lugar (é onde o resultado da tarefa é gravado) e
com o **modelo local** como padrão do agendamento — buscar e resumir notícias
todo dia às 7h gasta cota da API.

---

## Detalhes de cada item planejado

### (a) Pasta apontada + tools de arquivo

O caminho técnico já existe: `BackupStore` usa SAF (`CreateDocument` /
`OpenDocument`). Falta o **modo pasta**: `ACTION_OPEN_DOCUMENT_TREE` devolve uma
pasta e `takePersistableUriPermission` mantém o acesso depois do restart.

Tools a criar (nomes candidatos, aligning com o estilo existente):
`write_file`, `read_file`, `list_dir`, `delete_file`.

Ganho duplo: backup incremental (só o que mudou) + é o "workspace" do app.

### (e) Contato + WhatsApp — ❌ REMOVIDO (2026-12-02)

Removido junto com `share_text`, `open_app`, clipboard e mapas, por decisão do
usuario. O `tools/Contacts.kt`, o `tools/TextNormalize.kt`, a permissão
`READ_CONTACTS` e a whitelist `allowedApps` saíram do app. **Não reintroduzir
sem pedido explícito.**

### (d) play_media — ❌ CANCELADO (removido em 2026-11-19)

**Cancelado**: as tools `play_media` e `list_media` foram removidas do app
(inclusive a permissão de mídia, o `MediaLibrary` inteiro e o item de
permissão nas Configurações). O assistente não reproduz música — o
escopo ficou em imagens, PDFs, documentos, arquivos da pasta apontada,
agenda, contatos, apps, localização e busca web.

O catálogo é o **MediaStore** (`MediaStore.Audio.Media`), que é o índice do
próprio sistema — a música do usuário já está lá, em /Music, /Downloads, no
cartão SD. **Não se copia nada para a pasta do assistente**: a pasta é do
assistente, a música é do usuário. A leitura é só de consulta.

Permissão: `READ_MEDIA_AUDIO` (Android 13+) ou `READ_EXTERNAL_STORAGE`
(Android 12 e anteriores), no mesmo padrão já usado para os contatos
(Configurações › Ferramentas › Permissão de mídia).

O playback é `Intent.ACTION_VIEW` com o `content://` da faixa, mime
`audio/*` e `FLAG_GRANT_READ_URI_PERMISSION` (sem a flag o player não
consegue ler o arquivo). O parâmetro `player` aceita o **nome** do app
("Spotify") e é resolvido para o package name antes do intent.

Para YouTube não existe API pública que toque uma faixa a partir de outro
app — o honesto é abrir a busca no YouTube no dispositivo, onde o usuário
escolhe a faixa. O parâmetro `source` decide entre "device" e "youtube".

Habilidade `MEDIA` com switch próprio.

### (c) modelVision

`AppConfig` tem um `model`. Desenho: config por slot — `model` (principal) +
`modelVision` (análise de imagem). O `LlmClient` já monta o formato OpenAI
vision; falta rotear: se a mensagem tem imagem e existe `modelVision`, a 1ª
chamada vai para ele e o texto gerado entra como contexto do modelo principal.
Resolve o caso de o modelo atual não ter visão.

### (b) Agendamento de tarefas — ✅ FEITO (2026-11-21)

`tasks/` tem o modelo (`ScheduledTask`), a persistência (`TaskStore`), o
agendamento (`TaskScheduler`, `AlarmManager.setExactAndAllowWhileIdle`), o
receiver (`TaskReceiver`, com `BOOT_COMPLETED`) e a execução
(`TaskRunnerService`, foreground service `dataSync`). O resultado fica **só
no histórico do chat** (o `.md` foi removido a pedido do usuario).

**Estendido em 2026-12-02:** repetição **intra-dia** (`REPEAT_INTERVAL`, a
cada N minutos) com **janela de horário** (fora dela a tarefa nunca dispara),
criada tanto pela tela quanto pelo modelo (`repeat=interval` +
`every_minutes` + `window_start`/`window_end`).

**Correção de 2026-12-02:** a tarefa automatica respondia em **inglês** mesmo
com as instruções em português — a execução não tem mensagem de usuário, e o
modelo seguia o idioma do system prompt. O app agora acrescenta ao pre-prompt
a regra de idioma, no idioma do app (`Strings.taskAnswerLanguage`).

---

### (f) O modelo agenda as próprias tarefas — FEITO (2026-11-21)

**Pedido do usuario (2026-11-21):** depois que as tarefas agendadas
funcionarem, o próximo passo e o modelo poder criar as proprias
tarefas pelo chat. O exemplo dele:

> "quero que voce faca um relatorio de noticias das principais noticias
> do dia anterior e as 17:00 faca um das noticias do dia atual"

O que ja existe (base pronta): o modelo (`tasks/ScheduledTask.kt`), a
persistencia (`TaskStore`), o agendamento (`TaskScheduler`), o executor
em foreground (`TaskRunnerService`) e a tela de criacao/edicao
(`ui/TasksScreen.kt`). **Implementado** (`977cc83`): as tools `schedule_task`, `list_tasks` e `cancel_task`,
com a ability `ToolAbility.SCHEDULE` e o seu toggle em Configuracoes > Ferramentas
> Tarefas agendadas. O filtro de seguranca tambem foi implementado (as ferramentas
da tarefa criada pelo modelo passam pelos interruptores do usuario).

Desenho sugerido:

- **Tool `schedule_task`**: `title`, `prompt`, `time` ("17:00" ou
  "amanha as 8"), `repeat` ("once" | "daily" | "weekly" + `days`),
  e `tools` (as habilidades que a tarefa podera usar).
- **Tools companheiras**: `list_tasks` (o que esta agendado) e
  `cancel_task` (desmarcar).
- **A data/hora ja chegam no prompt** (`Current date:` + `Current
  time:` no system prompt) — o modelo consegue calcular "dia anterior"
  e "as 17:00" sem ajuda ✓.
- **Limite de seguranca (importante)**: a tarefa criada PELO MODELO nao
  pode se auto-conceder ferramentas. Padrao: so `web_search`; as outras
  abilities so entram se o usuario liberar o toggle da tool
  `schedule_task` (ou abrir a tarefa criada no app e editar a lista de
  ferramentas la).
- **Habilidade nova** (`ToolAbility.SCHEDULE`) com o proprio toggle,
  ao lado das outras em Configuracoes > Ferramentas.
- A tarefa criada pelo modelo aparece **na mesma tela** das outras
  (a lista), para o usuario revisar/editar/apagar antes que ela rode.

## (g) Tarefa agendada em forma de LISTA de tarefas — ⬜ IDEIA DO USUÁRIO (2026-12-02)

**Pedido do usuario:** "criar tarefa agendada em forma de lista de tarefa".

Hoje `ScheduledTask` é UMA instrução (`prompt`) + horário + recorrência. A
ideia é a tarefa virar uma **lista de itens** (um checklist), em vez de um
texto corrido.

O que isso muda:

- **No modelo de dados**: `ScheduledTask` ganha uma lista `items` (cada item
  com texto + opcionalmente "feito"), no lugar (ou além) do `prompt` único.
  A tarefa executa os itens em sequência e o resultado mostra **o que foi
  feito e o que ficou** — um relatório estruturado, não um parágrafo.
- **Na tool `schedule_task`**: um parâmetro novo (`items: ["…", "…"]`) além
  do `prompt`; os dois podem coexistir (itens viram o corpo do prompt).
- **Na tela**: um editor de checklist em vez de um campo de texto único, com
  a opção de marcar item a item depois da execução.
- **O ganho real**: é o passo natural de "assistente que faz UMA coisa" para
  "assistente que conduz uma ROTINA" — e abre a porta para o modelo retomar
  uma tarefa meio-feita ("faltou o item 3, retoma").

**Não implementado** — só a ideia está registrada aqui.

---

## (k) Orquestrador + geração de imagem — 🟡 PARCIAL (2026-12-05)

**A IDEA (do usuario, 2026-12-05):** o app como uma inteligência que
**entende o próprio aplicativo e o que tem em volta**, e usa **modelos
auxiliares** para o que ela não consegue fazer sozinha — gerar um áudio que
não sabe gerar, enxergar uma imagem que talvez não veja, criar um documento.
"Uma inteligência artificial que utiliza outras inteligências artificiais
para chegar num objetivo final pedido pelo usuário": é o **orquestrador**.

E o orquestrador precisa poder **controlar os modelos auxiliares para fazer
a tarefa em PARALELO**.

### O que JÁ EXISTE (a primeira fatia)

**Geração de imagem**, do jeito que o usuário pediu:

- **Configurações › Ferramentas**: o **provedor de imagens** (Duck.ai pelo
  DuckProxy, ou Gemini/Nano Banana), o **modelo** do provedor (quando ele
  tem mais de um) e a **chave** do Gemini. A habilidade tem o seu interruptor
  no chat (o "+"), como as outras.
- **No chat**: o usuário pede ("cria uma imagem de…, formato tal"). O
  **modelo do chat** é quem entende o pedido e **chama a tool
  `generate_image`** com um prompt **já destilado** — só o que a imagem
  precisa, sem a conversa, e sem dado pessoal que o usuário não pediu.
  O usuário pode pedir "melhora esse prompt" ou "tira meu nome dele" e o
  modelo do chat faz isso antes de chamar.
- O **modelo da imagem pode ser escolhido pelo chat** (parâmetro opcional
  `model` da tool); quando o chat não escolhe, vale o das Configurações.
- A imagem aparece **na timeline** (bloco do tipo "image", clicável para
  ampliar). O **modelo recebe só um texto curto** ("imagem gerada
  (image/jpeg)"), porque os ~300 kB de base64 estourariam o histórico que o
  app reenvia a cada turno.

**A abstração que abre o caminho** — `images/ImageProvider.kt`: a interface
que TODO provedor de imagem implementa. É o ponto de extensão do
orquestrador: uma capacidade nova (áudio, visão, documentos) é uma
interface nova no mesmo pacote, com a mesma forma.

**O contrato é do APP, não do proxy**: o DuckProxy expõe o padrão OpenAI
Images (`POST /v1/images/generations`) e o Gemini fala o padrão da
compatibilidade OpenAI dele — o app não sabe qual dos dois respondeu.

### O que FALTA (o orquestrador de verdade)

| Degrau | O que é | Estado |
|---|---|---|
| 1 | A tool `generate_image` + a interface `ImageProvider` + os dois provedores | ✅ feito |
| 2 | As tools independentes rodarem **em paralelo** (hoje o `streamRound` roda uma por vez) | ⬜ |
| 3 | As outras capacidades (áudio, visão, documentos) como interfaces no mesmo pacote | ⬜ |
| 4 | O endpoint HTTP do app, para outros consumidores (o Hermes, scripts) | ⬜ |

**Por que o endpoint HTTP fica para o fim:** o app não tem servidor HTTP
hoje (o `LocalServer.kt` é só um health check do llama.cpp). Criar bind de
porta, lifecycle e superfície de segurança serve a um consumidor que ainda
não existe. A **interface interna é o que o orquestrador precisa**, e ela já
está no lugar.

**O aviso do Gemini:** a compatibilidade OpenAI do Gemini **NÃO** serve o
endpoint de imagens (404 "not supported for predict"), e o **plano grátis
tem cota ZERO para os modelos de imagem** (o erro diz "limit: 0" e "retry
in 17h52m"). A key funciona para texto; para imagem é preciso um plano
pago. O caminho técnico do Gemini é o **chat/completions com
`modalities: ["text","image"]**, e a imagem vem em
`message.images[].image_url.url` como data URL.

---

## Melhorias de arquitetura (baratas, pré-requisitos das grandes)

| # | Item | Nota |
|---|---|---|
| (g) | `ToolExecutor` em vez do `when` gigante | `DeviceTools.execute` hoje é um `when` de ~7 braços; ao chegar em ~20 tools vira problema de manutenção. Separar por arquivo (um tool por arquivo, com `spec()` + `run()`) faz catálogo, prompt e execução derivarem da **mesma** lista — é o padrão que o `ToolCatalog` já usa. |
| (h) | Pasta de tools = backup nativo | Com (a), cada arquivo que o modelo cria passa a ter versionamento, diff, histórico e rollback. É o que separa um assistente de um chat com botões. |
| (i) | Personas por especialidade | O app já tem personas completas (prompt + modelo + voz). Falta o eixo de **pipeline**: uma persona "analista de imagem" e outra "redator", com encadeamento via (c). |
| (j) | Custo e latência visíveis | Mostrar "rebuscando…", tokens acumulados e o tempo de cada tool no bloco da timeline (o `detail` do bloco `tool` já existe — só falta preencher com métricas). |

---

## Bugs corrigidos em 2026-12-02 (para não reintroduzir)

| Bug | Causa raiz | Onde mora agora |
|---|---|---|
| O último token do pensamento atropelava o primeiro da resposta (e o primeiro token ficava sozinho) | O `LlmClient` emitia `Content` **antes** de `Reasoning` no mesmo frame; o backend manda o último token de thinking junto com o primeiro da resposta | `llm/LlmClient.kt` — reasoning vem primeiro; reasoning em branco é descartado |
| A tabela aparecia como um quadrado cinza sem texto | Dentro de `horizontalScroll` o `maxWidth` é `Infinity`, e o `Row` com `Modifier.weight()` colapsa cada coluna para **largura 0** | `ui/MarkdownText.kt` — `columnWidthsDp` (largura fixa em dp) em vez de peso |
| As mensagens piscavam ao tocar no botão de fala | O `Markdown(...)` da lib cria `MarkdownParser(flavour)` como **parâmetro padrão** — nova instância a cada recomposição → o `remember` da lib invalidava → re-parse assíncrono | `ui/MarkdownText.kt` — `flavour`/`parser`/`components` com `remember` + `retainState = true` |
| Rolar até o fim parava a cada arrasto | O `enterAlwaysScrollBehavior` do Material3 **consome** o delta Y do primeiro arrasto na direção em que a barra recolhe | `ui/ChatScreen.kt` — `exitUntilCollapsedScrollBehavior` + a barra volta sozinha no topo |
| A fala reproduzia só a última resposta | O fim do turno falava só o **último** bloco `answer` (num turno com tool há dois) | `ui/ChatSession.kt` — fala todos os blocos `answer` do turno |
| A tarefa agendada respondia em inglês | A execução não tem mensagem de usuário; o modelo seguia o idioma do system prompt | `tasks/TaskRunnerService.kt` — regra de idioma no pre-prompt |

---

## Como retomar este roadmap

1. Ler este arquivo.
2. Carregar a skill `androidassist-app` (regras + armadilhas + fluxo de build).
3. Conferir o estado real do repo:
   `cd /root/androidassist && git log --oneline -5 && git status --short && git fetch origin`
4. Continuar o item **EM ANDAMENTO** na tabela acima.
5. Build só no CI (sem SDK local): commit → push → monitorar → baixar o APK
   para `/root/androidassist-debug-<sha8>.apk`.
