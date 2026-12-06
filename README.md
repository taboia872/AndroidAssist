# AndroidAssist

Assistente Android nativo em Kotlin/Compose — chat multi-provider com voz, busca web, tarefas agendadas e integração como assistente do sistema.

Versão atual: **0.5.0**

## Recursos

- **Chat multi-provider** — qualquer endpoint OpenAI-compatible: OpenRouter, Groq, Ollama Cloud/PC, NVIDIA NIM, **Local (llama.cpp)**, **DuckProxy**, **Obscurify** (proxy local grátis ou API oficial), endpoints customizados salvos
- **Streaming completo** — tokens ao vivo, blocos de pensamento colapsáveis, blocos de ferramenta com resultados da busca, respostas agênticas em múltiplas rodadas
- **Markdown real** — tabelas GFM, code blocks com botão de copiar, listas, headers (lib [multiplatform-markdown-renderer](https://github.com/mikepenz/multiplatform-markdown-renderer))
- **Busca web** (function calling) — DuckDuckGo (sem chave), Parallel MCP (sem chave), Brave, Exa, LangSearch, Jina Reader; parâmetros: nº de resultados, região, recenticidade
- **Ferramentas do celular** (function calling local) — alarme, timer, evento no calendário (salvamento direto com escolha de calendário ou confirmação no app), **abrir links** (página, site, playlist do YouTube), localização aproximada (fix fresco + reverse geocode via OpenStreetMap, sem Google)
- **Geração de imagens** — o modelo do chat chama a tool `generate_image` com um prompt já destilado (o usuário pode pedir para melhorar o prompt ou tirar dado pessoal) e o provedor escolhido nas Configurações (Duck.ai pelo DuckProxy, ou Gemini/Nano Banana) gera a imagem, que aparece na conversa
- **Arquivos e documentos** — pasta apontada pelo usuário (SAF, permissão persistente): criar, ler, listar e apagar arquivos e subpastas; anexos de imagem e PDF no chat; backup fracionado (personas, memórias, chaves, chats, endpoints) gravado direto na pasta
- **Voz** — STT: reconhecedor do sistema ou Groq Whisper; TTS: motor do sistema ou FishAudio; idiomas de captura e síntese independentes
- **Tarefas agendadas** — agenda uma vez/diário/semanal **ou a cada N minutos dentro do dia** (com janela de horário, para nunca disparar de madrugada); executa em background com o app fechado e entrega o resultado no histórico do chat (notificação com o conteúdo opcional); cada tarefa tem persona, pre-prompt, ferramentas liberadas e pode **falar** a resposta
- **O modelo agenda as próprias tarefas** — tools `schedule_task`, `list_tasks` e `cancel_task` (habilidade com toggle próprio)
- **Inspetor de prompt** — mostra em texto puro o que o app enviaria agora: system prompt, JSON das tools, onde entra a mensagem e o tamanho exato (caracteres + tokens estimados), com botão de copiar
- **Botão "+" no chat** — anexar foto, anexar documento, ligar/desligar a busca web e ajustar as ferramentas; o que você desmarca **continua desmarcado nos próximos chats** (a escolha fica salva)
- **Modo "prompt enxuto"** — cada tool com uma linha de descrição e o bloco de tools fora do prompt (as descrições dos *parâmetros* não são encurtadas); ligado por padrão
- **Memórias em dois interruptores** — *ler* (core e preferências entram no prompt) e *guardar* (o modelo pode salvar e consultar); fatos ficam recuperáveis via `search_memories`
- **Assistente do sistema** — responde ao gesto do assistente com overlay "bloquinho", auto-start de escuta
- **Temas** — sistema (teal), dinâmico (Material You), claro, escuro + cor de destaque
- **Personas** — perfis completos (prompt, servidor, modelo, busca, voz); listas sempre em ordem alfabética
- **Histórico** — apagar um chat ou **todos** de uma vez
- **Notificações** — aviso quando o modelo responde com o app em background
- **Modo sem pensamento** — `reasoning_effort` nos provedores OpenAI-style e `chat_template_kwargs {enable_thinking:false}` nos modelos locais

## Build

```bash
# Requer Android SDK; CI (GitHub Actions) builda o APK a cada push em main
./gradlew assembleDebug
```

APKs debug e release são assinados com a mesma chave (secrets `AA_KEYSTORE_BASE64`, `AA_KEY_ALIAS`, `AA_KEY_PASSWORD`, `AA_STORE_PASSWORD`) — **instala por cima da versão anterior sem desinstalar** (dados de API keys e históricos preservados).

## Releases

Tags `v*` disparam o workflow `.github/workflows/release.yml`: builda debug+release assinados e publica um GitHub Release com os dois APKs.

## Instalação

1. Baixe o APK do [GitHub Releases](../../releases)
2. Instale permitindo "fontes desconhecidas"
3. Atualizações futuras instalam direto por cima (mesma assinatura)

## Obscurify sem gasto (proxy local)

O provedor **"Obscurify (proxy local)"** (`http://127.0.0.1:8898/v1`) usa o endpoint
convidado do [Obscurify.ai](https://obscurify.ai) — **sem chave, sem saldo, sem conta**.
O proxy (`github.com/taboia872/ObscurifyProxy`) faz a tradução para OpenAI-compatible e
também traduz o toggle de pensamento (`chat_template_kwargs` ↔ `reasoning_effort`).

Detalhes, limites (~30 mensagens/hora por IP, 2048 tokens) e instalação:
[ObscurifyProxy](https://github.com/taboia872/ObscurifyProxy).