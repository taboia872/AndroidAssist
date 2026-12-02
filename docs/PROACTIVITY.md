# AndroidAssist — Leitura de tela, menus de contexto e autonomia

> Pesquisa de referência para o app nativo Kotlin em `/root/androidassist`.
> Fontes verificadas em 2026-12-02; os números entre colchetes apontam para a
> lista `## Sources` no fim do documento.

---

## 0. Resumo executivo (a conclusão, não a Montevideo)

**Ler a tela do aparelho é tecnicamente possível, mas a via que a Play Store
aceita sem dor de cabeça é a mais limitada.** As quatro técnicas se dividem em
dois grupos:

| Técnica | Dá o quê | Custo | Risco de Play Store |
|---|---|---|---|
| **NotificationListenerService** | o texto das notificações | baixo | baixo (consentimento explícito nas Settings) |
| **MediaProjection + OCR** | o pixel da tela | alto | médio (consentimento por captura) |
| **AccessibilityService** | a árvore de nós da tela | médio | **alto** — proibido para assistente |
| **AMS / usage-stats** | qual app está em primeiro plano | baixo | baixo |

**Recomendação:** o caminho barato e seguro é **notificações + app em primeiro
plano** (dá contexto de "o que está acontecendo agora" sem consentimento de
captura). A captura de tela via MediaProjection deve entrar como **opt-in
explícito, sessão a sessão**, porque o Android 14+ exige consentimento do
usuário para *cada* captura.[4][5] E o AccessibilityService deve ser
**descartado** para fins de automação — a Play é explícita: assistant é citado
como exemplo de app que *não* se qualifica como ferramenta de acessibilidade, e
uso da API para iniciar, planejar e executar ações de forma autônoma é
"estritamente proibido".[14]

**Nos menus de contexto, a entrada mais barata em linhas de manifesto é
`ACTION_PROCESS_TEXT`** — o usuário seleciona um texto em qualquer app e o
AndroidAssist aparece no menu. O app **já tem** `ACTION_ASSIST` e
`VOICE_COMMAND` no manifesto.[24]

---

## A. Ler a tela do dispositivo

### A.1 `AccessibilityService` — a mais potente e a mais arriscada

Permite inspecionar a árvore de nós de qualquer janela (`AccessibilityNodeInfo`),
ler textos, detectar mudança de tela e executar gestos.[1][2][3]

O problema não é técnico, é de política. A Play Store restringe o uso da API e
do atributo `isAccessibilityTool`:

- Só se qualificam serviços que ajudam pessoas **com deficiências**.[14]
- Apps que usam Accessibility **para automação** precisam garantir que as
  ações tenham um objetivo específico e compreensível.[14]
- "É estritamente proibido qualquer uso da API Accessibility que permita a um
  app iniciar, planejar e executar ações ou decisões de forma
  autônoma."[14]
- A lista de apps que **não** são ferramentas de acessibilidade inclui
  explicitamente **"assistentes"**, ferramentas de automação e apps de
  monitoramento.[14]
- Apps que não se qualificam precisam de **declaração em destaque dentro do
  app**, com consentimento destacado.[14]
- Todo app usando a API e mirando Android 12+ precisa preencher o **formulário
  de declaração de permissões** e receber aprovação do Google Play.[14]

**Para o AndroidAssist isso significa:** um AccessibilityService que lê a tela
para *entender* o contexto seria defendável apenas com declaração em destaque
e uso não-autônomo. Qualquer "o assistente viu isso e age sozinho" é
explicitamente proibido. Recomendo **não** implementar essa via.

### A.2 `MediaProjection` + OCR — visão real, com consentimento por captura

Permite capturar o conteúdo do display (ou de uma janela) em tempo real.[5][6]

O Android 14 mudou o jogo: para apps mirando API 34+, `createVirtualDisplay()`
lança `SecurityException` se o app cachear o `Intent` de
`createScreenCaptureIntent()` e usá-lo mais de uma vez, ou se invocar
`createVirtualDisplay()` mais de uma vez na mesma instância de
`MediaProjection`.[4]

> "Your app must ask the user to give consent before each capture session. A
> single capture session is a single invocation on MediaProjection#createVirtualDisplay,
> and each MediaProjection token may be used only once."[4]

Ou seja: **não existe captura silenciosa contínua**. Cada sessão exige o
diálogo do sistema. Isso corta a autonomia por construção — o usuário precisa
aprovar cada vez.

Quando a captura é permitida, o texto da tela pode ser extraído com OCR on-device
via ML Kit Text Recognition (a versão *bundled* roda sem Play Services, sem
mandar pixels para a nuvem).[40]

**Custo:** bateria e calor (o app segura um foreground service durante a
sessão), mais a dependência de ML Kit.

### A.3 `NotificationListenerService` — o melhor custo-benefício

Permite receber as notificações do sistema (título, texto, app de origem)
depois que o usuário concede **acesso a notificações** nas Settings.[10]

Limites práticos: o serviço só pode ser vinculado depois do consentimento; o
sistema ignora listeners em dispositivos low-RAM rodando Android Q ou
anterior, e ignora listeners em perfil de trabalho.[10] Do Android N em diante
todos os callbacks acontecem na main thread.[10]

**É a via recomendada para proatividade:** saber que "a CNB avisou que o PIX
chegou" ou "o e-mail do trabalho diz X" é 90% do contexto que um assistente
autônomo precisa, sem custo de bateria e sem consentimento de captura.

### A.4 `ActivityManager` / `UsageStatsManager` — contexto de "o que está aberto"

`ActivityManager.getRunningAppProcesses()` **não serve** para isso num app
normal. No código do AOSP, `getRunningAppProcessesLOSP()` descarta qualquer
processo cujo `uid` seja diferente do chamador:

```java
if ((!allUsers && app.userId != userId) || (!allUids && app.uid != callingUid)) {
    continue;
}
```

e `allUids` só é verdadeiro se `isGetTasksAllowed()` passar — isto é,
permissão `GET_TASKS` ou equivalente de sistema.[42][13] Um app comum vê
**apenas o próprio processo**.

A alternativa real é `UsageStatsManager` (`PACKAGE_USAGE_STATS`, permissão
especial que exige o usuário ir nas Settings), que dá eventos de foreground,
mudança de app e tempo de uso.[12][48]

**Nota:** `AssistStructure` — a árvore de contexto que o Android entrega ao
assistente — **não** está disponível para apps de terceiros lerem de fora. O
AOSP só o repassa via `EXTRA_ASSIST_CONTEXT` para o app que *está* na
foreground e implementa `onProvideAssistData()`.[45][24]

---

## B. Entrar nos menus de contexto do Android

### B.1 `ACTION_PROCESS_TEXT` — menu de seleção de texto (recomendado primeiro)

Quando o usuário seleciona texto em qualquer app, o sistema mostra as ações de
processamento de texto registered por outros apps. O app recebe o texto
selecionado em `EXTRA_PROCESS_TEXT` e pode responder com uma ação
substituindo o texto (`EXTRA_PROCESS_TEXT_READONLY` quando a resposta não deve
substituir a seleção).[50][18]

**Custo:** algumas linhas no manifesto. **Limite:** só recebe texto — sem
imagem, sem contexto do app de origem.

### B.2 `ACTION_SEND` — menu de compartilhar

O app aparece no share sheet como alvo para receber texto, imagens e arquivos
compartilhados de outros apps.[28][29][31]

**Limite:** o app não controla o que o usuário escolhe compartilhar; precisa
lidar com `content://` URIs e permissões de leitura.

### B.3 `TextClassifierService` — "smart selection"

O Android 13+ oferece serviços de classificação de texto que o sistema pode
consultar na seleção. A API existe no AOSP (`TextClassifierService.java`),
mas exige a permissão `BIND_TEXTCLASSIFIER_SERVICE`, que é de nível
**signature** — ou seja, **só apps de sistema** podem implementar.[39][46]

**Para o AndroidAssist isso não é viável.** O caminho análogo e público é
usar `TextClassifier`/`TextClassificationManager` como *cliente*, para
enriquecer a seleção com ações propias.[20][21]

### B.4 `ACTION_ASSIST` + `ROLE_ASSISTANT` — o botão do assistente (já implementado)

O app **já declara** `android.intent.action.ASSIST` e `VOICE_COMMAND` no
manifesto.[24] O papel `ROLE_ASSISTANT` é o que faz o sistema oferecer o app
como assistente padrão (geral ou de voz).[22][23]

Quando o usuário ativa o assistente, `onProvideAssistData()` monta um
`ACTION_ASSIST` completo com o contexto da activity atual, represented as an
`AssistStructure`, e o app pode colocar o que quiser no `EXTRA_ASSIST_CONTEXT`;
`onProvideAssistContent()` descreve o conteúdo em JSON-LD (Schema.org) para
melhorar a experiência.[24]

**Limite importante:** o `AssistStructure` é entregue **ao app que está em
foreground e o implementa** — um app de terceiro não consegue ler o contexto
de outros apps por esse caminho.[45]

### B.5 `ACTION_IMAGE_CAPTURE` / `ImageProcessingService` — não é o caminho

`ACTION_IMAGE_CAPTURE` é o intent de **câmera** (`android.media.action.IMAGE_CAPTURE`),
não um ponto de integração de menu de contexto. O `ImageProcessingService`
**não existe** no AOSP atual — os caminhos testados no source tree
(`core/java/android/service/imageprocessing/ImageProcessingService.java`,
`core/java/android/app/ImageProcessingService.java`) retornam 404, e não há
`package android.service.imageprocessing` no `current.txt`.[38][47]

### B.6 `ChooserTargetService` / Direct Share targets — o app como alvo no share sheet

Permite que o AndroidAssist apareça como alvo direto (não genérico) no share
sheet, com um ícone e conteúdo próprios. Usa
`android.service.chooser.chooser_target_service` no manifesto.[27][43]

A permissão `BIND_CHOOSER_TARGET_SERVICE` é deprecated e de nível signature;
a via pública é a biblioteca AndroidX `sharetarget`, que registra o
`ChooserTargetServiceCompat`.[27]

### B.7 Ordem de implementação recomendada

1. **`ACTION_PROCESS_TEXT`** — melhor custo-benefício: algumas linhas de manifesto, entrega texto selecionado, funciona em qualquer app.
2. **`ACTION_ASSIST` / `ROLE_ASSISTANT`** — já implementado; falta polir o `onProvideAssistContent` e tornar o app o *default* do papel.
3. **`ACTION_SEND`** — receber texto/imagem compartilhados.
4. **`ChooserTargetService` (AndroidX)** — presença no share sheet como alvo direto.

---

## C. Melhorias proativas e autônomas (ordenadas por autonomia real ÷ risco)

O app já tem: tarefas agendadas rodando em background, memória persistente,
busca web, tools de agenda/arquivos/alarme e overlay de assistente.

### 1. `NotificationListenerService` → "reage ao que chega"  ⭐ maior ganho

Transforma o assistente de quem *dispara por hora* em quem *reage a evento*.
Uma notificação do banco, do app de transporte ou do e-mail pode disparar uma reação. Custo de bateria quase nulo, consentimento explícito nas Settings,
risco de Play baixo.[10]

**Implementação:** `NotificationListenerService` + `BroadcastReceiver` +
regras (app de origem → reação) + janela de silêncio.

### 2. Fila de "pendências" com estado próprio  ⭐ maior ganho estrutural

Hoje toda autonomia é uma *tarefa agendada* — ou seja, pré-definida. Falta a
ideia de **fila**: o assistente anota uma intenção ("lembrar de ligar para o
dentista"), e um passo de "revisão" a executa ou a expira. Isso dá a sensação
de agência: o usuário registra uma intenção uma vez e o app lembra.

### 3. Gatilho por evento de sistema (alarme, chamada, agenda)

Já existem tools de alarme e agenda; falta o **gatilho**: quando o alarme
dispara, ou quando um evento da agenda começa, o assistente pode já ter
preparado o contexto. Vira "o app sabe o que vem a seguir".

### 4. Resumo proativo de manhã

Ao abrir o app pela primeira vez no dia, gerar: agenda das próximas horas,
tarefas pendentes, o que ficou por fazer ontem. Sem ninguém pedir nada.

### 5. Ações em lote

Hoje o modelo dispara uma tool por vez. Permitir "agende essas 3 coisas" vira
3 chamadas encadeadas sem intervenção — o que já é meio caminho para "faça
isso por mim".

### 6. Janela de silêncio global (não só por tarefa)

Um único switch "não me打扰 entre 22h e 8h", com exceções. Hoje cada tarefa
tem sua janela (implementada agora), mas o usuário tem que repetir a
configuração em cada uma.

### 7. `UsageStatsManager` → contexto de app em uso

Saber que o usuário está no app de banco permite reactions específicas
("você está no app do banco, tem alguma transferência pendente?"). Exige
permissão especial, então é opt-in.

### 8. Widget de atalho no home screen

`AppWidgetProvider` dá acesso rápido às ações mais usadas sem abrir o
app.[43]—— barato e aumenta a frequência de uso, que é o que sustenta a
percepção de "proatividade".

---

## D. O que **não** fazer

- **AccessibilityService para automação autônoma** — proibido pela Play,
  explicitamente.[14]
- **Captura de tela silenciosa** — impossível no Android 14+: consentimento
  por captura.[4][5]
- **`TextClassifierService` próprio** — exige permissão signature.[39]
- **Contar com `getRunningAppProcesses()`** — devolve só o próprio processo
  para apps comuns.[42][13]

---

## Sources

[1] https://developer.android.com/reference/android/accessibilityservice/AccessibilityService
[2] https://developer.android.com/guide/topics/ui/accessibility/service
[3] https://developer.android.com/guide/topics/ui/accessibility/views/service
[4] https://developer.android.com/about/versions/14/behavior-changes-14
[5] https://developer.android.com/media/grow/media-projection
[6] https://developer.android.com/reference/android/media/projection/MediaProjectionManager
[10] https://developer.android.com/reference/android/service/notification/NotificationListenerService
[12] https://developer.android.com/reference/android/app/usage/UsageStatsManager
[13] https://developer.android.com/reference/android/app/ActivityManager
[14] https://support.google.com/googleplay/android-developer/answer/10964491?hl=pt-BR
[18] https://developer.android.com/reference/android/content/Intent
[20] https://developer.android.com/reference/android/view/textclassifier/TextClassifier
[21] https://developer.android.com/reference/android/view/textclassifier/TextClassificationManager
[22] https://developer.android.com/reference/android/app/role/RoleManager
[23] https://developer.android.com/reference/androidx/core/role/RoleManagerCompat
[24] https://developer.android.com/training/articles/assistant
[27] https://developer.android.com/reference/android/service/chooser/ChooserTargetService
[28] https://developer.android.com/develop/ui/compose/sharing/direct-share-targets
[29] https://developer.android.com/develop/ui/compose/sharing/send
[31] https://developer.android.com/guide/components/intents-common
[38] https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/core/api/current.txt
[39] https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/core/java/android/service/textclassifier/TextClassifierService.java
[40] https://developers.google.com/ml-kit/vision/text-recognition/v2/android
[42] https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/services/core/java/com/android/server/am/ProcessList.java
[43] https://developer.android.com/reference/android/service/chooser/ChooserSession
[45] https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/services/core/java/com/android/server/wm/ActivityTaskManagerService.java
[46] https://developer.android.com/reference/android/service/textservice/package-summary
[47] https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/core/java/android/service
[48] https://developer.android.com/reference/android/app/usage/UsageEvents.Event
[50] https://developer.android.com/guide/topics/ui/assist/process-text
