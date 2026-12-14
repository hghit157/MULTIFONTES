# Relatório de build — MultiFontes / MangaFlix + Manhastro + Animes Online (13/12/2026)

## Animes Online — implementado (13/12/2026, versão 1.6.3)

- `AnimesOnline.kt` + `AnimesOnlineDto.kt` (novos, em `app/src/main/...`):
  fonte de anime **só de listagem** (sem vídeo) na **API REST do
  WordPress do site** (`https://animesonline.io/wp-json/wp/v2`) — o
  site é WordPress com post type próprio `anime` e episódios como
  posts normais ligados ao anime por categoria. Endpoints lidos na
  API pública (`/wp-json/wp/v2/types`, `/anime/{id}`, `/posts/{id}`,
  `/categories`) e confirmados com respostas reais, sem login.
- `MultiFontesFactory` regista agora MangaFlix + Manhastro + Animes Online.
- `versionCode` 2 → 3, `versionName` "1.6.2" → "1.6.3".
- **Verificação feita aqui (13/12/2026), sem Android SDK:**
  1. `kotlinc 2.4.21` compilou os 7 ficheiros Kotlin contra a
     extensions-lib 1.6 real (AAR do JitPack), android.jar de stubs,
     OkHttp 4.12.0 e kotlinx-serialization-json 1.11.0 — **zero erros**.
     (Saída em `~/workspace/.compile-check/out-ao/`.)
  2. Teste de parse em JVM
     (`~/workspace/.compile-check/TestParseAO.kt`, payloads reais
     transcritos das respostas ao vivo — o curl direto deste ambiente
     leva HTTP 403 do Cloudflare, mas o fetch de texto devolveu o JSON
     completo): busca "frieren" (4 itens, Frieren id 45475, capa
     MyAnimeList, Completed, 28 eps), detalhe (nota 9.27, TV, géneros
     Adventure/Drama/Fantasy/Shounen), categoria (id 5389, count 28) e
     episódios (01/02/28, links `/45477/`–`/45504/`, `ero_seri`
     45475) — **todos passaram**.
- **Falta:** gerar a APK 1.6.3 (GitHub Actions, como as anteriores) e
  testar no celular: Animes Online aparece em Navegar → Extensões,
  buscar "Frieren", abrir o anime (capa, sinopse, 28 episódios) e,
  com toque longo num episódio, **"Abrir no WebView"** para assistir
  no site (ainda não confirmado no aparelho).

## Animes Online — endpoints verificados ao vivo (13/12/2026)

Sem login. A REST respondeu ao fetch de texto; o curl direto deste
ambiente levou HTTP 403 do Cloudflare (ver risco abaixo).

| Função | Endpoint | Prova observada |
|---|---|---|
| Populares | `GET /anime?per_page=20&orderby=date&order=desc` | séries mais recentes (sem métrica real; `orderby=comment_count` dá HTTP 400 neste post type) |
| Últimos | `GET /anime?per_page=20&orderby=modified&order=desc` | 1º Dragon Ball Super: Beerus, depois Kanata kara, Hotel Inhumans 2 (todos Ongoing) |
| Busca | `GET /anime?search=frieren&per_page=5` | 4 itens: Frieren 2 Dublado (45467), Frieren 2 (39495), Frieren Dublado (12996), Frieren (45475) |
| Detalhes | `GET /anime?slug=sousou-no-frieren` (ou `/anime/45475`) | Frieren: `ero_image` cdn.myanimelist.net/.../138006l.jpg, `ero_status` Completed, `ero_type` TV, `ero_skor` 9.27, `ero_tayang` 2023, `ero_episode` 28, `ero_japanese` com títulos alternativos; `class_list` com `genres-adventure/drama/fantasy/shounen`, `studio-madhouse`, `season-fall-2023`; sinopse em `content.rendered` |
| Episódios | `GET /categories?slug=sousou-no-frieren` → id 5389 (count 28); `GET /posts?categories=5389&per_page=100&orderby=date&order=asc` | 28/28 episódios (01–28, ids 45477–45504, links `/45477/`–`/45504/`), cada um com `meta_box.ero_episodebaru`, `ero_episodetitle`, `ero_seri` 45475 |
| Episódio (assistir) | `GET /45504/` (página HTML) | "Sousou no Frieren Episódio 28", com player ("embed", "Expandir", "Desligar Luz") — o vídeo roda no WebView |

Notas: `getPageList` devolve lista **vazia** de propósito — a fonte é
só listagem, sem vídeo nem páginas; a sinopse da obra avisa o fluxo
(toque longo no episódio → "Abrir no WebView"). Dublado e legendado
são entradas separadas no site (a fonte não as junta). Animes com mais
de 100 episódios usam paginação (o código percorre páginas até vir
menos de 100 itens, máx. 20). Risco Cloudflare: o curl direto levou
403, mas a REST respondeu ao fetch de texto — no celular o OkHttp
deve passar, mas se a Cloudflare passar a desafiar, a fonte quebra.
Sem secção +18 observada nas páginas lidas.

## Manhastro — migrado para a lib 1.6 (13/12/2026, versão 1.6.2)

- `Manhastro.kt` + `ManhastroDto.kt` (novos, em `app/src/main/...`):
  reescritos do zero para a **API própria do site**
  (`https://api.manhastro.net`) — o site deixou de ser WordPress/Madara
  (os seletores antigos em `disabled-sources/Manhastro.kt` não servem) e
  hoje é uma SPA React; os endpoints foram lidos no bundle JS do site
  (`/assets/main-*.js`, `/assets/index-*.js`) e confirmados com respostas
  reais, sem login e sem bloqueio (curl recebe 200 direto).
- `MultiFontesFactory` regista agora MangaFlix + Manhastro.
- `versionCode` 1 → 2, `versionName` "1.6.1" → "1.6.2".
- **Verificação feita aqui (13/12/2026), sem Android SDK:**
  1. `kotlinc 2.4.21` compilou `MangaFlix.kt` + `MangaFlixDto.kt` +
     `Manhastro.kt` + `ManhastroDto.kt` + `MultiFontesFactory.kt`
     contra a extensions-lib 1.6 real (AAR do JitPack), android.jar de
     stubs, OkHttp 4.12.0 e kotlinx-serialization-json 1.11.0 — **zero
     erros**. (Ferramentas em `~/workspace/.compile-check/`: kotlinc
     2.4.21 + JDK 17 Temurin; /tmp é pequeno demais para o JDK, por
     isso ficou no workspace.)
  2. Teste de parse em JVM
     (`~/workspace/.compile-check/TestParse.kt`, payloads reais
     re-buscados da API): ranking mensal (20 obras), lançamentos
     (100 itens / 100 obras), busca "O Gamer" (The Gamer id 13257,
     515 caps), detalhe por manga_id, capítulos (515/515, ordenação
     por número verificada, decimal 86.5 presente) e páginas
     (cap. 563736, 13 ficheiros .webp, URL montada
     `albums.manhastro.net/.../1.webp`) — **todos passaram**.
- **Falta:** gerar a nova APK (GitHub Actions, como a 1.6.1) e testar no
  celular: Manhastro aparece em Navegar → Extensões, buscar "The Gamer",
  abrir a obra (515 capítulos) e um capítulo (páginas).

## Manhastro — endpoints verificados ao vivo (13/12/2026)

Sem login, sem bloqueio de bot — as respostas JSON chegam diretas.
O site tem Cloudflare + Turnstile no HTML, mas a API não desafiou os
fetches; se passar a desafiar, a leitura quebra.

| Função | Endpoint | Prova observada |
|---|---|---|
| Populares | `GET /rank/mensal/all` | 20 obras; 1ª Damn Reincarnation (11.684 views). 1º parâmetro é o período ("mensal"/"diario"), 2º a categoria ("all"); `/rank/manga/semana` dá 404 |
| Últimos | `GET /lancamentos/all` | 100 itens / 100 obras distintas; 1º "Heavenly Demon Apocalypse". `/agora/all` (41) e `/new/all` (100) também existem |
| Busca | `GET /dados?page=1&limit=50&nome=O%20Gamer` | 15 resultados, meta total 15; The Gamer id 13257, 515 caps, status "end", 13 géneros |
| Detalhes | `GET /dados?manga_id=13257&page=1&limit=1` | The Gamer, capa `capa.manhastro.net/.../external_cover-13257.jpg`, sinopse PT-BR |
| Capítulos | `GET /dados/13257` | 515/515 capítulos (`{capitulo_id, capitulo_nome, capitulo_data}`), fora de ordem no fim (467 e 86.5 no fim; 86.5 duplicado no site) |
| Páginas | `GET /paginas/563736` | cap. 2, 13 ficheiros `1.webp`–`13.webp`; URL `{baseUrl}/{hash}/{ficheiro}` em `albums.manhastro.net`; HEAD na 1ª imagem: 200, image/webp |
| Capas | campo `imagem`/`capa` sem esquema | prefixar `https://` + trocar host `.manhastro.com` → `.manhastro.net` (igual ao JS do site) |

Notas: a lista de capítulos da API vem fora de ordem — o código ordena
por número extraído do nome ("Capitulo 86.5" → 86.5). Capítulos de novel
(`data.text == true`) não têm imagens e a fonte lança erro. A rota do
leitor no site não foi observada no bundle JS — `getChapterUrl` usa
`/capitulo/{id}` como melhor esforço. O catálogo por omissão exclui
conteúdo adulto (meta.filters `adulta: false`); a fonte não envia o
parâmetro e segue o padrão do site.

## O que mudou hoje (foco só no MangaFlix)

- `MangaFlix.kt` **reescrito do zero**: deixou de ser raspador de HTML (os
  seletores de capítulos/busca eram adivinhados) e passou a usar a **API
  oficial do site** (`https://api.mangaflix.net/v1`), igual à extensão
  oficial Keiyoushi. Todos os 7 endpoints foram verificados ao vivo com
  respostas reais (ver tabela abaixo).
- `MangaFlixDto.kt` (novo): DTOs `@Serializable` da API.
- Migração para a **API de fontes 1.6** (suspend, sem RxJava):
  `getPopularManga`, `getLatestUpdates`, `getSearchManga`,
  `getMangaUpdate`, `getPageList`, `getMangaUrl`, `getChapterUrl`.
- As outras 8 fontes foram **desativadas, não apagadas**: os ficheiros
  estão intactos em `disabled-sources/` (ver o README lá dentro).
- `MultiFontesFactory` só regista o MangaFlix.
- Manifest: `tachiyomi.extension` = `1.6` (+ `tachiyomix.extensionLib`
  = `1.6`).

## MangaFlix — endpoints verificados ao vivo (13/12/2026)

Sem login, sem Cloudflare, sem bloqueio de bot — as respostas JSON chegam
diretas, no navegador e no fetch de texto.

| Função | Endpoint | Prova observada |
|---|---|---|
| Populares | `GET /browse` | secção `key: "most-read"`, título "Mais Lidos", 30 itens; 1º é Martial Peak |
| Últimos | `GET /latest-releases?selected_language=pt-br` | obras com capítulos de 13/12/2026 16:51 UTC (ex.: "Your Kiss is the Only Medicine" cap. 8) |
| Busca | `GET /search/mangas?query=Martial%20Peak&selected_language=pt-br` | `data.works[0]` = Martial Peak, géneros como lista de IDs |
| Detalhes | `GET /mangas/6513a5c4d0e2acdd1e1ab741` | Martial Peak, `chapters_count: 3863`, capítulos com `_id`, `number`, `iso_date`, `owners: [ArinVale]` |
| Páginas | `GET /chapters/694b5bf53259d7d2871b5650?selected_language=pt-br` | cap. 3862, 6 imagens `static.mangaflix.net/up/chap/.../full.webp`, `order` 1–6 |
| Géneros | `GET /genres?include_adult=true&selected_language=pt-br` | lista `{_id, name}`; `GET /genres/6511e95b.../mangas/?offset=0&limit=20&include_adult=true` → 20 obras, `metadata.total: 9407` (Ação) |
| Imagens | `static.mangaflix.net` | posters `.../posters/{uuid}.jpg` ou `/up/{uuid}/optimized.jpg`; páginas `/up/chap/{uuid}/full.webp` |

Site: detalhe em `/br/manga/{id de 24 hex}` (ex.: Martial Peak
`/br/manga/6513a5c4d0e2acdd1e1ab741`). Espelho observado:
`i8wowsgo4ww0wgsg4wcoc8c4.mangaflix.net`. A URL da página de capítulo
**no site** não foi observada — `getChapterUrl` usa `/br/manga/{chapterId}`
como melhor esforço. Capítulos decimais existem (13.5, 0.2). A extensão
oficial Keiyoushi (issue #9825) chegou a dizer que ler exigia conta, mas
a API responde sem autenticação e a extensão oficial publicada (v1.4.3)
também não envia credenciais.

## Dependência source-api — RESOLVIDA

- A coordenada `eu.kanade.tachiyomi:source-api:1.6` **não existe**.
- A lib real é o fork Keiyoushi de `extensions-lib`, no JitPack, no commit
  `42255ee5fa` (pin `tachiyomi-lib-v16` do Keiyoushi). Coordenada:
  `com.github.keiyoushi:extensions-lib:42255ee5fa` (repositório
  `https://jitpack.io`). Verificado em 13/12/2026: o POM existe (HTTP 200)
  e o AAR contém `HttpSource`, `Source`, `SManga`/`SChapter`/`Page`/
  `MangasPage`/`SMangaUpdate` da API 1.6 — confirmado com `javap` nas
  classes. Não há `ParsedHttpSource` na 1.6.
- A lib 1.6 é suspend-only: `Source` expõe `getPopularManga`,
  `getLatestUpdates`, `getSearchManga`, `getMangaUpdate`, `getPageList`;
  os métodos `*Request`/`*Parse` e os helpers RxJava desapareceram.
  Exige Mihon 0.20.1+ (ou Komikku equivalente).
- **Kotlin 2.4.21 é obrigatório**: a extensions-lib 1.6 foi compilada
  com metadados Kotlin 2.4.0. Com kotlinc 2.0.21 o build falha
  ("module was compiled with an incompatible version of Kotlin");
  com kotlinc 2.4.21 compila. Por isso `build.gradle.kts` usa Kotlin
  2.4.21, AGP 8.9.2 e Gradle 8.14 (o plugin Kotlin 2.4 exige Gradle
  8.11+). Se o AGP reclamar da versão do Kotlin, alinhar com o
  Keiyoushi (AGP 9.4.1 + Gradle 9.9.0 + Kotlin 2.4.20).

## Build (compilação)

- **APK: GERADA E TESTADA (13/12/2026).** O build Gradle completo correu
  no GitHub Actions (execução #6, commit 44f04ee) após 4 correções no
  workflow/build: (1) `setup-android@v3` tentava instalar o pacote
  obsoleto `tools` — substituído por instalação manual do SDK;
  (2) `versionCode`/`versionName`/`targetSdk` não existem no
  `defaultConfig` de módulo library (AGP 8.9) e `kotlinOptions` virou
  erro no Kotlin 2.4 — migrado para `compilerOptions`; (3) módulo
  library só gera AAR e o upload não achava APK — mudado para
  `com.android.application` com `applicationId`; (4) conflito de plugin
  entre o build raiz (library) e o app (application) — raiz passou a
  declarar `com.android.application` e o app usa o plugin sem versão.
  A APK `multifontes-debug-apk` (934.992 bytes) foi baixada, e o seu
  conteúdo foi verificado localmente: `classes3.dex` contém o código
  MangaFlix e o manifest binário traz `tachiyomi.extension`,
  `MultiFontesFactory` e `pt-BR`. Instalada no celular (Komikku 1.14.2)
  e **confirmada a funcionar** — MangaFlix aparece em Navegar →
  Extensões (foi preciso forçar paragem do Komikku na primeira vez).
  Arquivo em `~/workspace/multifontes-debug.apk`.
- **Verificação feita aqui (13/12/2026), sem Android SDK:**
  1. `kotlinc 2.4.21` compilou `MangaFlix.kt` + `MangaFlixDto.kt` +
     `MultiFontesFactory.kt` contra a extensions-lib 1.6 real (AAR do
     JitPack), android.jar de stubs, OkHttp 4.12.0 e
     kotlinx-serialization-json 1.11.0 — **zero erros**.
  2. Teste de parse em JVM (`/tmp/compile-check/TestParse.kt`, fora do
     projeto): os DTOs descodificaram payloads reais da API — capítulo
     3862 (6 imagens, ordem 1–6), detalhes de Martial Peak (caps. 3862
     e 3861, scanlator ArinVale), secção most-read, últimos lançamentos
     e busca — **todos passaram**.
- **O que falta para a APK:** correr o build Gradle completo com Android
  SDK (platform-34, build-tools) — `./gradlew :app:assembleDebug` via
  `scripts/build.sh`. Não correu aqui: o download do Android SDK falhou
  numa verificação de segurança de execução neste ambiente, por isso não
  extraí nem instalei o SDK. A compilação tem de ser feita numa máquina
  própria (PC ou Android Studio).
- Atenção: o build Gradle ainda não foi corrido de ponta a ponta em lado
  nenhum — podem aparecer erros de AGP/Gradle (versões) ou do manifest
  (o meta `tachiyomix.extensionLib` vem das notas de migração para a
  1.6; se o Komikku/Mihon rejeitar a extensão, comparar o manifest com
  o de uma APK oficial Keiyoushi).

## Estado das outras fontes (desativadas, em disabled-sources/)

| Fonte | Inspecionada | Estado |
|---|---|---|
| Manga Livre / ToonLivre | ✅ ao vivo, 13/12/2026 (2ª verificação) | **MORTO — inviável.** mangalivre.net/.com é só uma página de despedida ("Obrigado por 10+ anos"); /manga/* e a API real do Keiyoushi (/api/mangas/search, /api/manga-by-slug) dão 404. ToonLivre removido do Keiyoushi. Ver secção abaixo. |
| Manhastro | ✅ ao vivo, 13/12/2026 (API própria) | **MIGRADO para lib 1.6 (v1.6.2).** API `api.manhastro.net` verificada: ranking, lançamentos, busca, detalhe, capítulos (515/515) e páginas; compila e parse testado. Falta gerar a APK e testar no celular. |
| Vegitoons | ⚠️ SPA, API viva ("Hello World!") | Não testado. Endpoints reais desconhecidos. |
| Roxinha | ⚠️ só casca do PWA | Não testado. Rotas/endpoints desconhecidos. |
| Verdinha | ⚠️ landing VIP, API 404 em /obra/{id} | Não testado. Endpoints desconhecidos; pode exigir login VIP. |
| Império da Britânia | ⚠️ parcial (detalhe, crawl ago/2025) | Não testado. Seletores Madara não observados aqui. |
| Nexus Toons | ❌ fetch vazio (JS/login) | Bloqueado por login (HTTP 401). |
| MangaFire | ⚠️ parcial (home+detalhe OK; imagens ausentes) | Não testado. Endpoints /api/* de terceiros; imagens exigem token VRF anti-bot. |

## Manga Livre / ToonLivre — verificação de inviabilidade (13/12/2026)

Segunda fonte do ranking (18 obras lendo, 3.419 capítulos, 10,9%), mas o
site morreu. Provas, todas ao vivo em 13/12/2026:

- `mangalivre.net` e `mangalivre.com`: HTTP 200, mas o corpo é só uma
  página de despedida — título "Mangas, Manhwas e Webtoons - Apoie as
  fontes oficiais!", texto "Obrigado por 10+ anos", links apenas para
  MangaPlus, Comikey, JBC e Toomics. Nenhum link `/manga/`, nenhum
  script, nenhuma API.
- `/manga/omniscient-reader/` → HTTP 404 ("not found", 9 bytes).
  `/api` e `/api/search?q=omniscient` → 404.
- A API real, lida na extensão oficial Keiyoushi
  (`src/pt/mangalivre/MangaLivre.kt`, `baseUrl/api`): `GET
  /api/mangas/search?page=1&limit=24` → 404; `GET
  /api/manga-by-slug/omniscient-reader` → 404 (em .net e .com).
  `api.mangalivre.net` e `api.toonlivre.net` não resolvem DNS.
- `mangalivre.tv` → 302 `toonlivre.net` → 302 `www.mangalivre.net`
  (inalcançável daqui); `toonlivre.tv` e `toonlivre.com` não resolvem
  DNS. O ToonLivre já foi **removido** do Keiyoushi (`src/pt/toonlivre`
  dá 404 na API do GitHub). A extensão MangaLivre ainda existe no
  Keiyoushi, mas o site por trás dela morreu.
- `mangalivre.org` → 403 e redireciona para `noxmangas.org` (outro
  site). `mangalivre.blog` existe, mas é outro site (o antigo SlimeRead,
  18+, com extensão Keiyoushi própria `mangalivreblog`) e não usa esta
  API (`/api/mangas/search` lá também dá 404).
- Agravante histórico: mesmo quando o site vivia, ler capítulos exigia
  token Cloudflare Turnstile (captcha via WebView — `getTurnstileToken`
  do núcleo Keiyoushi, `TURNSTILE_ACTION = "reader-chapter"`), que este
  projeto (extensions-lib 1.6 pura, sem núcleo Keiyoushi) nem consegue
  resolver. Hoje é irrelevante: não há API nenhuma para chamar.

**Decisão: NÃO implementar.** Nenhum endpoint, seletor ou espelho
funciona; inventar qualquer um seria fingir que a fonte existe. O
`MangaLivre.kt` em `disabled-sources/` fica só como registo, com o
cabeçalho atualizado com estas provas. **Próxima fonte do ranking a
tentar: Manhastro** (17 obras lendo, 2.277 capítulos) — mas estava
bloqueado por Cloudflare 403 em 13/12/2026, por isso também pode estar
inviável; verificar ao vivo antes de escrever código.

## O que foi verificado vs. assumido

- **Verificado:** API oficial do MangaFlix (7 endpoints, payloads reais);
  DTOs contra payloads reais; compilação Kotlin do MangaFlix contra a
  lib 1.6 real; coordenada JitPack da extensions-lib 1.6 (POM + AAR +
  `javap`); Kotlin 2.4.21 obrigatório (2.0.21 falha nos metadados).
- **Assumido / não verificado:** URL da página de capítulo no site;
  comportamento no Komikku (instalação, leitura, atualização da
  biblioteca); meta `tachiyomix.extensionLib` no manifest; compatibilidade
  AGP 8.9.2 + Gradle 8.14 + Kotlin 2.4.21 no build completo; todos os
  seletores/endpoints das outras 8 fontes.

## Próximos passos (no celular)

1. Compilar a APK (`scripts/build.sh`) e instalar no celular.
2. No Komikku: **Navegar → Extensões → MultiFontes → MangaFlix**.
3. Testar: buscar `Martial Peak` → abrir a obra (sinopse, géneros, lista
   de capítulos) → abrir um capítulo (páginas) → adicionar à biblioteca
   e atualizar.
4. Se algo falhar, dizer o quê (lista vazia? capítulos sem páginas?
   erro de rede?) e corrigir o endpoint/DTO.
5. Manhastro já foi migrado (13/12/2026, v1.6.2) e Animes Online já
   foi implementado (13/12/2026, v1.6.3) — falta gerar a APK 1.6.3 e
   testar no celular (Manhastro + Animes Online). Só depois migrar a
   próxima fonte (Vegitoons, por ordem do ranking). Atalho: instalar já a extensão oficial MangaFlix
   v1.4.3 do repositório Keiyoushi para ler enquanto esta não está pronta.

## Repositório de extensões do Komikku (13/12/2026)

Motivo: o Komikku 1.14 lista extensões a partir de repositórios e confia
automaticamente numa extensão instalada a partir de um repositório cuja
assinatura bate com a `signingKeyFingerprint` do `repo.json`. APKs
instaladas à mão com assinatura trocada ficam "não confiáveis" e as
fontes não aparecem — foi o que aconteceu nas 1.6.2/1.6.3 (cada build do
GitHub Actions gerava uma chave debug nova; corrigido com a keystore
fixa, cert SHA-256 85ea1cafe66cc26e8b10b5224b5386a93d47b82cf35c5a97f56e5b153b85e93d).

Formato decodificado do repositório Keiyoushi oficial (repo.json +
index.pb, 13/12/2026):
- `repo.json`: {"index_v2": "<base>/index.pb", "meta": {"name",
  "website", "signingKeyFingerprint": "<sha256 hex, sem ':'>"}}.
- `index.pb`: protobuf com gzip. Topo: 1 name, 2 short_name,
  3 fingerprint, 4 contact {1 website, 2 discord}, 5 icon URL,
  101 wrapper {repeated 1 RepoExtension}. RepoExtension: 1 name,
  2 pkgName, 3 artifacts {1 apk URL, 2 icon URL, 501 jar URL (opcional)},
  4 libVersion, 5 versionCode, 6 versionName, 7 rating (1/2/3; 2 como o
  MangaFlix, 3 = +18), 8 repeated source {1 id, 2 name, 3 lang,
  4 baseUrl}. Campo 7 = 1 aparece em extensões com lang "all".
- Os ids das fontes no índice são FNV-1a 64 de "Nome-lang" (provisório):
  a fórmula exata do Komikku não foi recuperada (a lib publicada é stub
  e nenhum hash testado — MD5/SHA/FNV/Java hashCode — bateu com o id do
  MangaFlix oficial, 6813136769153267900); o Komikku carrega os ids
  reais do APK em tempo de execução, os do índice servem à listagem.
- Geração: `python3 scripts/build-repo.py [--base-url URL] [--apk PATH]`,
  saída em `repo/` (repo.json, index.pb, icon.png, APK). Verificado por
  redes codificação do index.pb gerado.
- O repositório tem de ser PÚBLICO no GitHub para o Komikku ler
  repo.json/index.pb/APK. Se o MULTIFONTES for tornado público, o
  `debug.keystore.b64` fica público — preferir um repositório público
  separado só com `repo/`.

## Ids das fontes (13/12/2026, v1.6.4) — a causa do "Fonte não instalada"

Sintoma no celular: com a 1.6.3 instalada pelo repositório, as 3 fontes
apareciam na lista mas só uma "instalava", e abrir obras do histórico
dava "Fonte não instalada: MangaFlix (PT-BR)" (e Vegitoons, que nem está
na extensão). Causa: ids errados.
- O Komikku calcula o id de uma fonte em `HttpSource.generateId`:
  MD5 de `nome.minúsculo + "/" + lang + versionId` (UTF-8), primeiros 8
  bytes big-endian, sem o bit de sinal (confirmado por desmontagem do
  dex do Komikku 1.14.2 com androguard, 13/12/2026).
- Mas as extensões do Keiyoushi NÃO usam esse valor: o id é uma
  constante gerada e embutida na classe (a constante 6813136769153267900
  está no dex da extensão oficial MangaFlix 1.6.2). Os ids oficiais,
  lidos do index.pb do Keiyoushi: MangaFlix 6813136769153267900,
  Manhastro 5123733616022476906.
- A 1.6.3 punha no index.pb ids FNV-1a inventados, que não batiam nem
  com o generateId nem com os oficiais — por isso a loja marcava as
  fontes como não instaladas mesmo com a APK instalada, e o histórico
  (guardado com os ids oficiais) não achava a fonte.
- Correção na 1.6.4: cada fonte fixa o id em código (`override val id`,
  que compila — o `getId()` da lib não é final) e o index.pb usa os
  mesmos valores:
  - MangaFlix = 6813136769153267900 (oficial Keiyoushi)
  - Manhastro = 5123733616022476906 (oficial Keiyoushi)
  - Animes Online = 4343762178819753830 (= generateId de
    "animes online/pt-BR1"; não há id oficial, não existe no Keiyoushi)
- `scripts/build-repo.py` usa estes ids; nunca voltar a inventar ids.

## A extensão não carrega no Komikku (13/12/2026, v1.6.5) — falta o uses-feature

Sintoma: a APK 1.6.4 instalava no celular mas o Komikku não a usava
("instala no Cell mas não é possível utilizar ele no app"); as fontes
só apareciam na listagem do repositório, nunca como instaladas.
Causa (desmontagem do dex do Komikku 1.14.2 com androguard):
`ExtensionLoader.isPackageAnExtension` só aceita pacotes cujo
`PackageInfo.reqFeatures` contenha "tachiyomi.extension" — e isso só
vem de `<uses-feature android:name="tachiyomi.extension" />` no
manifesto. A extensão oficial do MangaFlix tem essa linha; a nossa
não tinha (nem na 1.6.1: o MangaFlix que o Malavia viu a funcionar
na altura era quase de certeza a extensão oficial, que ainda estava
instalada). Correção na 1.6.5: a linha foi adicionada ao
`AndroidManifest.xml`. Não é preciso um app por fonte — um só app
com a factory chega, desde que o manifesto declare o uses-feature.

## Comparação com a extensão oficial (13/12/2026, v1.6.5) — o que impede o carregamento

Comparação byte a byte da nossa APK 1.6.5 (`multifontes-165.apk`) com a
extensão oficial do MangaFlix 1.6.2 (`Tachiyomi__Manga_Flix_1.6.2_7_2s5k.apk`),
mais desmontagem do `ExtensionLoader` do Komikku 1.14.2 (androguard).
Tudo observado, nada inventado.

### Manifesto — diferenças (nossa 1.6.5 vs. oficial 1.6.2)

| Item | Nossa 1.6.5 | Oficial 1.6.2 | Bloqueia o carregamento? |
|---|---|---|---|
| package | `...pt.multifontes` | `...pt.mangaflix` | Não (só tem de ser único) |
| versionCode / versionName | 5 / 1.6.5 | 106002 / 1.6.2 | Não (só serve para update) |
| compileSdk / targetSdk | 34 / 34 | 37 / 37 | Não (o loader não lê) |
| `<uses-feature android:name="tachiyomi.extension" />` | presente | presente | **Sim, se faltar** (corrigido na 1.6.5) |
| `android:debuggable` | true | ausente (false) | Não (o loader não lê) |
| `android:allowBackup` | ausente | false | Não |
| `android:icon` | ausente | presente | Não (cosmético) |
| `android:label` | "MultiFontes" | "Tachiyomi: Manga Flix" | Não |
| meta `tachiyomi.extension` = 1.6 | presente | **ausente** | Não (nenhum caminho do loader lê esta chave) |
| meta `tachiyomi.extension.lang` = pt-BR | presente | **ausente** | Não (a lang vem da fonte em runtime) |
| meta `tachiyomix.name` | ausente | "Manga Flix" | Não (cosmético; o nome da loja vem do index.pb) |
| meta `tachiyomi.extension.class` | `...multifontes.MultiFontesFactory` | `keiyoushi.source.Generated` | Não — ver abaixo |
| meta `tachiyomi.extension.nsfw` | 0 | 1 | Não (só filtro de conteúdo) |
| meta `tachiyomix.contentWarning` | ausente | 1 | Não |
| meta `tachiyomix.extensionLib` | 1.6 | 1.6 | Igual |
| Assinatura | só v2 | só v2 | Não (mesmo esquema) |
| Ficheiros dex | 3 (classes, classes2, classes3) | 1 | Não (PathClassLoader lê multi-dex) |
| Recursos (res/) | nenhuns | ícones PNG | Não |

### Modelo factory vs. fonte — o loader aceita os dois

Desmontagem de `ExtensionLoader.loadExtension` (Komikku 1.14.2):
1. Verifica a confiança ANTES de carregar (ver abaixo).
2. Cria um `ChildFirstPathClassLoader` com o caminho da APK.
3. Lê o meta `tachiyomi.extension.class` e faz
   `Class.forName(nome, true, classLoader)` + `getDeclaredConstructor()` +
   `newInstance()`.
4. `instance-of Source` → usa a instância diretamente como fonte única.
5. `instance-of SourceFactory` → `check-cast` + `createSources()`.
6. Erro em qualquer passo → log "Extension load error: " e
   `LoadResult$Error` (a extensão some sem mensagem visível).

A oficial usa o modelo 4: `Generated` estende `HttpSource` e NÃO
implementa `SourceFactory` — a classe é a própria fonte. A nossa 1.6.5
usa o modelo 5: `MultiFontesFactory` (estende `Object`, implementa
`SourceFactory`) devolve `listOf(MangaFlix(), Manhastro(), AnimesOnline())`.
Os dois são suportados pelo loader — a factory, por si só, NÃO é a causa.

Outros caminhos verificados: `isPackageAnExtension` só olha
`reqFeatures` (uses-feature); `getExtensionInfoFromPkgName` só verifica
o ficheiro `.ext` privado ou o pacote instalado, sempre via
`isPackageAnExtension`; o construtor de `ExtensionInfo` só guarda
`packageInfo` + `isShared` (não lê meta-dados).

### Causa provável mais barata que separar os apps: a CONFIANÇA

`TrustExtension.isTrusted` (Komikku 1.14.2) devolve confiável só se:
(a) a assinatura da APK instalada (SHA-256 do certificado, hex
minúsculo) estiver na lista de fingerprints de um repositório conhecido,
OU (b) o package estiver no conjunto `trusted_extensions` das
preferências do usuário (o diálogo "confiar nesta extensão", aceite
uma vez). Se não for confiável, `loadExtension` devolve
`LoadResult$Untrusted` SEM carregar as fontes — a extensão aparece na
lista, atualiza na loja, mas as fontes nunca registam. É exatamente o
sintoma da 1.6.5 ("atualiza mas não funciona").

O nosso `repo.json` tem o fingerprint certo (85ea…, igual ao da APK),
por isso a confiança automática devia funcionar — MAS o package
`...multifontes` passou por 3 assinaturas diferentes (1.6.1–1.6.3,
chaves efémeras) antes da chave fixa, e o usuário nunca aceitou
explicitamente o diálogo de confiança. Um estado "não confiável"
guardado pode persistir. Isto NÃO se corrige com código: no celular,
desinstalar a extensão por completo, remover e voltar a adicionar o
repositório, instalar de novo a partir da loja, aceitar o aviso de
confiança se aparecer, forçar a paragem do Komikku e reabrir.

A separação por app ajuda aqui por outra via: cada fonte ganha um
package NOVO, sem histórico de assinaturas nem estado de confiança
antigo — a avaliação de confiança começa do zero para cada uma.

### O que NÃO explica a falha (descartado pela desmontagem)

- A factory: o loader tem o ramo `SourceFactory` explícito.
- `targetSdk` 34 vs 37, `debuggable=true`, falta de ícone, `allowBackup`,
  meta-dados extra (`tachiyomi.extension`, `tachiyomi.extension.lang`),
  `versionCode` 5 vs 106002, 3 ficheiros dex vs 1: nenhum destes é lido
  por nenhum caminho do loader.
- Os ids das fontes: já estavam certos na 1.6.5 (verificados no dex e
  no index.pb ao vivo).

## Um app por fonte (13/12/2026, v1.6.5)

Plano B pedido pelo Malavia às 22:00 ("será que teria que criar um app
só pra ele?"): 3 módulos separados, cada um com uma fonte, no modelo
das extensões oficiais — a classe da fonte é o ponto de entrada, sem
factory. O teste da 1.6.5 multi-fonte falhou às 22:21 ("atualiza mas
não funciona") e ele pediu para desistir por agora; a separação foi
feita sem ele precisar testar nada.

### Módulos e packages (novos — NÃO são os das oficiais)

| Módulo | Package | Fonte (classe) | APK |
|---|---|---|---|
| `:mangaflix` | `eu.kanade.tachiyomi.extension.pt.multifontes.mangaflix` | `MangaFlix` | `mangaflix-v1.6.5.apk` |
| `:manhastro` | `eu.kanade.tachiyomi.extension.pt.multifontes.manhastro` | `Manhastro` | `manhastro-v1.6.5.apk` |
| `:animesonline` | `eu.kanade.tachiyomi.extension.pt.multifontes.animesonline` | `AnimesOnline` | `animesonline-v1.6.5.apk` |

Os packages NÃO reutilizam os das extensões oficiais (ex.:
`eu.kanade.tachiyomi.extension.pt.mangaflix`) para não conflitar com
elas se estiverem instaladas no mesmo celular. O módulo `:app` antigo
(3 fontes numa APK só, `MultiFontesFactory`) foi REMOVIDO — está no
histórico do git (último estado na 1.6.5, commit 06a4e60).

### O que mudou em cada ficheiro

- `settings.gradle.kts`: `include(":app")` → `include(":mangaflix",
  ":manhastro", ":animesonline")`.
- `build.gradle.kts` (raiz): só o comentário (módulos novos).
- `mangaflix/`, `manhastro/`, `animesonline/` (novos): cada um com
  `build.gradle.kts` (namespace/applicationId próprios, versionCode 5,
  versionName "1.6.5", mesma assinatura fixa via `getByName("debug")`
  com `../debug.keystore`, mesmas dependências compileOnly),
  `src/main/AndroidManifest.xml` (uses-feature + meta-dados no modelo
  oficial: `tachiyomix.name`, `tachiyomi.extension.class` = a classe da
  fonte, `tachiyomi.extension.nsfw` = 0, `tachiyomix.extensionLib` = 1.6;
  sem `tachiyomi.extension` nem `tachiyomi.extension.lang`, como a
  oficial) e `src/main/kotlin/.../<fonte>/` com a fonte + DTO (código
  igual ao da 1.6.5, só o `package` mudou + nota no cabeçalho).
- `app/` (removido): `AndroidManifest.xml`, `build.gradle.kts`,
  `MultiFontesFactory.kt` e as 6 fontes/DTOs (movidos para os módulos).
- `.github/workflows/build-apk.yml`: compila os 3 módulos
  (`gradle :mangaflix:assembleDebug :manhastro:assembleDebug
  :animesonline:assembleDebug`) e sobe 3 artefactos
  (`mangaflix-debug-apk`, `manhastro-debug-apk`,
  `animesonline-debug-apk`). Inclui o passo "Restore fixed debug
  keystore" (`base64 -d debug.keystore.b64 > debug.keystore`) — a cópia
  local do workflow NÃO o tinha (o passo só existia no GitHub, commit
  eaf0302, editado pela web); sem ele as APKs sairiam com chave nova.
- `scripts/build-repo.py`: gera o `index.pb` com 3 extensões (uma por
  APK), cada uma com o seu package, APK, versionCode 5 / versionName
  1.6.5 e a sua fonte (id fixo, verificado). Uso novo:
  `python3 scripts/build-repo.py --apk-dir <pasta com as 3 APKs>`.
  O `repo.json` não mudou (mesmo nome MultiFontes, mesmo fingerprint —
  as 3 APKs usam a mesma chave fixa).
- `scripts/build.sh`: compila os 3 módulos.
- `README.md`: estrutura, build e repositório atualizados para os 3
  módulos; secção de confiança adicionada.

### Versionamento

Cada módulo tem versionCode 5 / versionName "1.6.5" (lib 1.6 + revisão
5 — continuação da 1.6.5 multi-fonte). Daqui em diante cada módulo
sobe sozinho. O id da fonte em tempo de execução NÃO depende disto:
está fixo em código (MangaFlix 6813136769153267900, Manhastro
5123733616022476906, Animes Online 4343762178819753830).

### Verificação feita aqui (13/12/2026), sem Android SDK

1. `kotlinc 2.4.21` compilou cada módulo separadamente contra a
   extensions-lib 1.6 real (AAR do JitPack), android-stub, OkHttp 4.12.0
   e kotlinx-serialization-json 1.11.0, com o plugin de serialização —
   **zero erros nos 3 módulos** (saídas em
   `~/workspace/.compile-check/out-mangaflix/`, `out-manhastro/`,
   `out-animesonline/`). `javap` confirma: cada classe de entrada é
   `public final class ... extends HttpSource` com construtor público
   sem argumentos e `getId()`/`getName()`/`getBaseUrl()`/`getLang()` —
   exatamente o que o loader do Komikku instancia.
2. `scripts/build-repo.py` gera um `index.pb` válido com as 3 extensões
   (verificado por descodificação: nomes, packages, URLs das APKs,
   versionCode 5 / versionName 1.6.5, lib 1.6, rating 2, ids fixos
   certos). O ficheiro gerado foi para `/tmp/index-3ext.pb` — o
   `repo/index.pb` publicado (1.6.5 multi-fonte) NÃO foi tocado.
3. Workflow YAML válido (PyYAML); os 3 manifestos são XML válido com
   uses-feature e a classe certa.
4. **O build Gradle completo NÃO correu aqui** (sem Android SDK — o
   download continua bloqueado neste ambiente, como antes). O primeiro
   build real é no GitHub Actions, depois do push.

### Falta (depois do push)

1. Subir os ficheiros (módulos novos + `settings.gradle.kts` +
   `build.gradle.kts` + workflow + `build-repo.py` + `build.sh` +
   README.md + BUILD.md) e apagar o módulo `:app` no GitHub.
2. Esperar o Actions gerar os 3 artefactos e baixar as 3 APKs.
3. Verificar cada APK (manifesto com uses-feature, assinatura da chave
   fixa, id da fonte no dex) e gerar o `repo/` novo com
   `python3 scripts/build-repo.py --apk-dir <pasta>`; subir as 3 APKs +
   o `index.pb` novo para `repo/` (a APK antiga `multifontes-v1.6.5.apk`
   pode ficar ou ser apagada — o índice novo já não aponta para ela).
4. No celular: **desinstalar o MultiFontes antigo** (package
   `...pt.multifontes`) e instalar as 3 extensões novas a partir da
   loja do repositório; aceitar o aviso de confiança se aparecer;
   forçar a paragem do Komikku. Testar cada fonte: MangaFlix (buscar
   Martial Peak), Manhastro (buscar The Gamer, 515 caps), Animes Online
   (buscar Frieren, 28 eps; toque longo → "Abrir no WebView").
