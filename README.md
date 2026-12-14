# MultiFontes — extensões de mangá e anime (pt-BR) — MangaFlix + Manhastro + Animes Online

Extensões para **Komikku** (também compatível com Mihon / Tachiyomi) com
as fontes que cobrem o que você mais lê, segundo o seu backup do Komikku de
27/09/2026 (165 obras na lista “lendo”, 22.772 capítulos): **MangaFlix —
58 obras, 6.794 capítulos (35,2% da lista lendo), 43 títulos só nela** e
**Manhastro — 17 obras, 2.277 capítulos (10,3%), 15 títulos só nela**.
Além disso, **Animes Online** — fonte de anime só de listagem (sem
reprodução de vídeo): mostra a capa e os episódios, e o vídeo assiste-se
no WebView do Komikku, na página do episódio no site.

> **Um app por fonte (13/12/2026, v1.6.5):** cada fonte é uma extensão
> sozinha — `mangaflix`, `manhastro` e `animesonline` — no modelo das
> extensões oficiais (a classe da fonte é o ponto de entrada, sem
> factory). Antes as 3 fontes vinham numa APK só (`:app`, com
> `MultiFontesFactory`); essa APK atualizava no Komikku mas as fontes
> não funcionavam, e o usuário pediu para desistir dela. O código das
> fontes **não mudou** — só o package e o manifesto de cada uma. Ver
> [BUILD.md](BUILD.md) ("Um app por fonte" e "Comparação com a oficial").

## MangaFlix — o que funciona (verificado ao vivo, 13/12/2026)

A fonte usa a **API oficial do site** (`https://api.mangaflix.net/v1`),
sem login e sem bloqueio de bot. Endpoints verificados com respostas reais:

| Função | Endpoint | Estado |
|---|---|---|
| Populares | `GET /browse` → secção `"most-read"` (30 obras) | ✅ verificado |
| Últimos | `GET /latest-releases?selected_language=pt-br` | ✅ verificado (lançamentos do próprio dia 13/12) |
| Busca | `GET /search/mangas?query={q}&selected_language=pt-br` | ✅ verificado (`Martial Peak` devolve a obra certa) |
| Detalhes | `GET /mangas/{id}` | ✅ verificado (Martial Peak: 3.863 capítulos) |
| Capítulos | incluídos no detalhe (`_id`, `number`, `iso_date`, `owners`) | ✅ verificado (caps. 3862 e 3861) |
| Páginas | `GET /chapters/{id}?selected_language=pt-br` → `images[].default_url` | ✅ verificado (cap. 3862: 6 páginas `.webp`) |
| Imagens | `https://static.mangaflix.net/...` | ✅ verificado |

Detalhes em `MangaFlix.kt` (comentário no topo do ficheiro) e [BUILD.md](BUILD.md).

**Limites conhecidos do MangaFlix:**
- Sem filtro por género (a API 1.6 não permite buscar géneros de forma
  assíncrona; a extensão oficial resolve isto com o KeiSource dela).
  Busca sem texto mostra os últimos lançamentos.
- A URL da página de capítulo **no site** não foi observada (para abrir no
  WebView); usa-se `/br/manga/{chapterId}` como melhor esforço.
- Sem limite de taxa próprio; a oficial limita a 2 req/s. Se a API der
  429, é preciso um interceptor.
- Se o site passar a exigir login, a leitura quebra (a API hoje responde
  sem autenticação).

## Manhastro — o que funciona (verificado ao vivo, 13/12/2026)

A fonte usa a **API própria do site** (`https://api.manhastro.net`),
sem login e sem bloqueio de bot (o site é SPA React; os endpoints foram
lidos no bundle JS e confirmados com respostas reais). Endpoints:

| Função | Endpoint | Estado |
|---|---|---|
| Populares | `GET /rank/mensal/all` (20 obras) | ✅ verificado |
| Últimos | `GET /lancamentos/all` | ✅ verificado |
| Busca | `GET /dados?page={p}&limit=50&nome={q}` (meta com `has_more`) | ✅ verificado (`O Gamer` acha The Gamer, id 13257) |
| Detalhes | `GET /dados?manga_id={id}&page=1&limit=1` | ✅ verificado (The Gamer: 515 caps, status "end") |
| Capítulos | `GET /dados/{mangaId}` (lista completa, 515/515) | ✅ verificado |
| Páginas | `GET /paginas/{capituloId}` → `{baseUrl}/{hash}/{ficheiro}` | ✅ verificado (cap. 563736: 13 `.webp`, imagem abre) |

Detalhes em `Manhastro.kt` (comentário no topo do ficheiro) e [BUILD.md](BUILD.md).

**Limites conhecidos do Manhastro:**
- A lista de capítulos da API vem **fora de ordem** (cap. 467 e 86.5 no fim) — o código ordena por número; há um 86.5 duplicado no site (515 itens para caps. 1–510).
- Capítulos de novel (`text: true` na API) não têm imagens e a fonte lança erro — a API 1.6 só devolve páginas de imagem.
- A URL da página de capítulo **no site** não foi observada (rotas do leitor não aparecem no bundle JS); usa-se `/capitulo/{id}` como melhor esforço.
- O site tem Cloudflare + Turnstile no HTML; a API não desafiou os fetches em 13/12/2026, mas se passar a desafiar, a leitura quebra.
- O catálogo por omissão exclui conteúdo adulto; a fonte segue o padrão do site.

## Animes Online — só listagem, sem vídeo (verificado ao vivo, 13/12/2026)

A fonte usa a **API REST do WordPress do site**
(`https://animesonline.io/wp-json/wp/v2`), sem login. O site é
WordPress com post type próprio `anime` e episódios como posts normais
ligados ao anime por categoria. Endpoints:

| Função | Endpoint | Estado |
|---|---|---|
| Populares | `GET /anime?per_page=20&orderby=date&order=desc` (séries mais recentes — sem métrica real; `comment_count` dá 400) | ✅ verificado |
| Últimos | `GET /anime?per_page=20&orderby=modified&order=desc` | ✅ verificado |
| Busca | `GET /anime?search={q}&per_page=20` | ✅ verificado (`frieren` devolve 4 entradas: Frieren, dublado, 2ª temp.) |
| Detalhes | `GET /anime?slug={slug}` | ✅ verificado (Frieren id 45475, 28 eps, nota 9.27, Completed) |
| Episódios | `GET /categories?slug={slug}` → id; `GET /posts?categories={id}&per_page=100&orderby=date&order=asc` | ✅ verificado (28/28 eps, 01–28, links `/45504/` etc.) |
| Capa | `meta_box.ero_image` (CDN MyAnimeList) | ✅ verificado |
| Episódio (assistir) | página do episódio, ex. `https://animesonline.io/45504/` — tem player ("embed") | ✅ verificado (a página existe e tem player; o vídeo roda no WebView) |

Detalhes em `AnimesOnline.kt` (comentário no topo do ficheiro) e [BUILD.md](BUILD.md).

**Modelo "só listagem":** "obra" = anime, "capítulos" = episódios.
`getPageList` devolve lista **vazia** de propósito — não há páginas nem
vídeo na extensão. Para assistir: toque longo no episódio → **"Abrir no
WebView"** (confirmar no aparelho) — o vídeo roda na página do episódio,
no site. A sinopse da obra avisa isto.

**Limites conhecidos do Animes Online:**
- Sem filtro por género (a API 1.6 não permite busca assíncrona de
  géneros). Busca sem texto cai para os últimos.
- Dublado e legendado são entradas separadas no site; a fonte não as junta.
- Animes com mais de 100 episódios precisam de paginação (o código
  percorre páginas até vir menos de 100 itens, máx. 20).
- O curl direto deste ambiente levou HTTP 403 do Cloudflare; a REST
  respondeu ao fetch de texto. No celular o OkHttp deve passar, mas se a
  Cloudflare passar a desafiar, a fonte quebra.
- Sem secção +18 observada nas páginas lidas; títulos ecchi podem
  existir como género.

## Alternativa sem compilar (recomendada para testar já)

Já existe uma **extensão oficial do MangaFlix** no repositório Keiyoushi
(v1.4.3, mesma API, sem login): no Komikku, em **Navegar → Extensões**,
instale a extensão “MangaFlix” do repositório Keiyoushi. É o caminho mais
rápido para ler — esta extensão própria só faz sentido se você quiser o
MangaFlix dentro do pacote MultiFontes (para juntar mais fontes depois).

## As outras 7 fontes — desativadas por enquanto

**Manga Livre / ToonLivre — MORTO (verificado ao vivo em 13/12/2026).**
O site virou uma página de despedida ("Obrigado por 10+ anos") e a API
real (`/api/mangas/search`, `/api/manga-by-slug`) dá 404 em tudo; o
ToonLivre já foi removido do Keiyoushi. Não há o que implementar — ver
provas em [BUILD.md](BUILD.md). Manhastro, a próxima da fila, **já foi
migrada** (ver acima); a próxima a tentar é Vegitoons.

As restantes (Vegitoons, Roxinha, Verdinha, Império da Britânia, Nexus
Toons e MangaFire) estavam escritas para a API antiga
(`ParsedHttpSource` + RxJava), que **não existe** na lib 1.6. Os ficheiros
estão intactos em `disabled-sources/`, à espera de migração. Estado de
cada uma (inspecção de 13/12/2026) em [BUILD.md](BUILD.md). Para reativar
uma: migrar a classe para `HttpSource` com os métodos suspend (ver
`mangaflix/src/main/kotlin/.../MangaFlix.kt` como exemplo) e criar um
módulo próprio para ela (mesmo modelo dos 3 atuais).

## Como compilar e instalar (quando estiver pronta)

1. Instale o **JDK 17** e o **Android SDK** (ver `scripts/build.sh`).
2. Na pasta do projeto: `./gradlew :mangaflix:assembleDebug :manhastro:assembleDebug :animesonline:assembleDebug`
3. As APKs ficam em `mangaflix/build/outputs/apk/debug/`,
   `manhastro/build/outputs/apk/debug/` e
   `animesonline/build/outputs/apk/debug/`.
4. No celular, abra cada APK para instalar (permita “instalar apps
   desconhecidos” quando o Android pedir).
5. No Komikku: **Navegar → Extensões** — as fontes aparecem como
   “MangaFlix”, “Manhastro” e “Animes Online” (cada uma é um app
   separado agora).
6. Toque na fonte, procure a obra (ex.: `Martial Peak` no MangaFlix,
   `The Gamer` no Manhastro, `Frieren` no Animes Online) e adicione à biblioteca. Teste: abrir a obra
   (detalhes + lista de capítulos), abrir um capítulo (páginas), e
   atualizar a biblioteca. No Animes Online o teste é outro: abrir o anime (capa, sinopse, 28 episódios no Frieren) e, com toque longo num episódio, **"Abrir no WebView"** para assistir no site — `getPageList` devolve lista vazia de propósito, não há vídeo na extensão.

**Se uma fonte não aparecer / disser "fonte não instalada":** a causa
mais provável é a **confiança** — o Komikku só carrega a extensão se a
assinatura da APK bater com a `signingKeyFingerprint` do repositório
de onde ela veio, ou se o usuário a marcou como confiável. As APKs
1.6.1–1.6.3 foram assinadas com chaves diferentes a cada build, e o
pacote antigo pode ter ficado marcado como não confiável. Nessa altura:
desinstale a extensão por completo, remova e volte a adicionar o
repositório, instale de novo a partir da loja e aceite o aviso de
confiança se aparecer; force a paragem do Komikku e volte a abrir.
Detalhes em [BUILD.md](BUILD.md) ("Comparação com a oficial").

## Repositório de extensões (para o Komikku reconhecer a extensão)

O Komikku 1.14 é centrado em repositórios: a aba Extensões lista as
extensões dos repositórios adicionados, e uma extensão instalada a partir
de um repositório é confiável automaticamente quando a assinatura da APK
bate com a `signingKeyFingerprint` do repositório. Uma APK instalada à
mão pode ficar como "não confiável" e as fontes não aparecem.

Os ficheiros estão em `repo/` e são gerados por `scripts/build-repo.py`:
`repo.json` (aponta para o `index.pb` e traz a impressão digital da
chave fixa), `index.pb` (índice protobuf com gzip, mesmo formato do
Keiyoushi, decodificado do `index.pb` oficial em 13/12/2026),
`icon.png` e as 3 APKs (`mangaflix-v1.6.5.apk`,
`manhastro-v1.6.5.apk`, `animesonline-v1.6.5.apk`).

Para usar, o repositório tem de estar **público** no GitHub (o Komikku
não consegue ler ficheiros de um repositório privado). Depois, no
Komikku: **Mais → Configurações → Navegar → Repositórios de extensões →
Adicionar** e colar a URL do `index.pb`:

`https://raw.githubusercontent.com/hghit157/MULTIFONTES/main/repo/index.pb`

Versão 1.6.4: cada fonte fixa o seu id em código, igual ao da extensão
oficial do Keiyoushi (MangaFlix e Manhastro), para as obras já guardadas
na biblioteca/histórico continuarem a abrir e a loja mostrar as três
como instaladas. Detalhes em BUILD.md ("Ids das fontes").

Versão 1.6.5: adicionado `<uses-feature android:name="tachiyomi.extension" />`
ao manifesto — sem ele o Komikku nem reconhece o pacote como extensão
(a APK instalava no celular mas não carregava no app). Detalhes em
BUILD.md ("A extensão não carrega no Komikku").

Versão 1.6.5 (um app por fonte): o módulo único `:app` foi substituído
por 3 módulos (`:mangaflix`, `:manhastro`, `:animesonline`), cada um
com o seu package, manifesto e APK — modelo das extensões oficiais.
O repositório lista as 3 extensões separadas no `index.pb`. Detalhes
em BUILD.md ("Um app por fonte" e "Comparação com a oficial").

Atenção: se o `MULTIFONTES` for tornado público, o ficheiro
`debug.keystore.b64` (a chave de assinatura) fica público também. O
risco é baixo (chave de debug, sem identidade real), mas o ideal é
hospedar só os ficheiros de `repo/` num repositório público separado e
manter a chave no privado. Regenerar depois de trocar a URL base:
`python3 scripts/build-repo.py --base-url <nova URL base>`.

## Estrutura do projeto

```
manga-extensao-komikku/
├── README.md / BUILD.md          — este ficheiro e o relatório de build
├── settings.gradle.kts / build.gradle.kts
├── debug.keystore.b64            — chave fixa de assinatura (base64; pública, só debug)
├── mangaflix/                    — extensão MangaFlix (1 fonte)
│   ├── build.gradle.kts          — lib 1.6, SDK 34, Kotlin 2.4.21, v1.6.5 (code 5)
│   ├── src/main/AndroidManifest.xml
│   └── src/main/kotlin/.../multifontes/mangaflix/
│       └── MangaFlix.kt / MangaFlixDto.kt
├── manhastro/                    — extensão Manhastro (1 fonte)
│   ├── build.gradle.kts          — lib 1.6, SDK 34, Kotlin 2.4.21, v1.6.5 (code 5)
│   ├── src/main/AndroidManifest.xml
│   └── src/main/kotlin/.../multifontes/manhastro/
│       └── Manhastro.kt / ManhastroDto.kt
├── animesonline/                 — extensão Animes Online (1 fonte, só listagem)
│   ├── build.gradle.kts          — lib 1.6, SDK 34, Kotlin 2.4.21, v1.6.5 (code 5)
│   ├── src/main/AndroidManifest.xml
│   └── src/main/kotlin/.../multifontes/animesonline/
│       └── AnimesOnline.kt / AnimesOnlineDto.kt
├── disabled-sources/             — as outras 7 fontes + helpers do modelo antigo
├── repo/                         — ficheiros do repositório do Komikku (gerados)
└── scripts/build.sh / scripts/build-repo.py
```

O módulo `:app` antigo (3 fontes numa APK só, `MultiFontesFactory`)
foi removido na 1.6.5 (um app por fonte); está no histórico do git
(último estado: commit 06a4e60).

## Aviso

Respeite os sites e os scanlators: esta extensão só facilita a leitura
do que já está publicado neles. Se uma fonte pedir login ou assinatura
(VIP), use a sua conta — o projeto não contorna logins nem paywalls, e
não inclui credenciais de ninguém.

## Gerar as APKs pelo GitHub Actions (sem PC)

O build local falha neste ambiente porque o download do Android SDK trava. O caminho pronto é o GitHub Actions:

1. Crie um repositório no GitHub (pode ser privado) e suba o conteúdo desta pasta — o arquivo `.github/workflows/build-apk.yml` já está incluído.
2. Ao subir (ou em Actions → Build APK → Run workflow), o GitHub compila com JDK 17 + Android SDK + Gradle 8.14.
3. Quando terminar, baixe as APKs em Actions → última execução → Artifacts → `mangaflix-debug-apk`, `manhastro-debug-apk` e `animesonline-debug-apk`.
4. Instale as APKs no celular e, no Komikku, vá em Navegar → Extensões → MangaFlix, Manhastro ou Animes Online.
