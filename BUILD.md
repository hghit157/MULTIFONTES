# Relatório de build — MultiFontes / MangaFlix (13/12/2026)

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

- **APK: NÃO GERADA.** Não afirmar que existe uma APK.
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
| Manga Livre / ToonLivre | ⚠️ parcial (só comentários; Cloudflare) | Não testado. Conteúdo em JS; ToonLivre dado como morto no Keiyoushi (out/2026, captcha). |
| Manhastro | ❌ bloqueado (HTTP 403) | Não testado. Cloudflare 403 no fetch; seletores Madara não observados aqui. |
| Vegitoons | ⚠️ SPA, API viva ("Hello World!") | Não testado. Endpoints reais desconhecidos. |
| Roxinha | ⚠️ só casca do PWA | Não testado. Rotas/endpoints desconhecidos. |
| Verdinha | ⚠️ landing VIP, API 404 em /obra/{id} | Não testado. Endpoints desconhecidos; pode exigir login VIP. |
| Império da Britânia | ⚠️ parcial (detalhe, crawl ago/2025) | Não testado. Seletores Madara não observados aqui. |
| Nexus Toons | ❌ fetch vazio (JS/login) | Bloqueado por login (HTTP 401). |
| MangaFire | ⚠️ parcial (home+detalhe OK; imagens ausentes) | Não testado. Endpoints /api/* de terceiros; imagens exigem token VRF anti-bot. |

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
5. Só depois migrar a próxima fonte (Manga Livre ou Manhastro, por
   ordem do ranking). Atalho: instalar já a extensão oficial MangaFlix
   v1.4.3 do repositório Keiyoushi para ler enquanto esta não está pronta.
