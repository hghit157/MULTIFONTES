# MultiFontes — extensão de mangá (pt-BR) — neste momento só MangaFlix

Extensão para **Komikku** (também compatível com Mihon / Tachiyomi) com a
fonte que cobre o que você mais lê, segundo o seu backup do Komikku de
27/09/2026 (165 obras na lista “lendo”, 22.772 capítulos): **MangaFlix —
58 obras, 6.794 capítulos (35,2% da lista lendo), 43 títulos só nela**.

> ⚠️ **Leia antes de instalar:** isto é um projeto de código, **não uma APK
> pronta e testada**. O código Kotlin do MangaFlix **compila** (verificado
> com kotlinc 2.4.21 em 13/12/2026) e os DTOs descodificam payloads reais
> da API, mas **nenhuma APK foi gerada aqui** — o build Gradle completo
> (Android SDK) não correu neste ambiente (ver [BUILD.md](BUILD.md)).
> Nenhuma fonte foi testada no celular ainda. Os sites mudam com
> frequência — uma fonte pode parar de funcionar do dia para a noite.
> O projeto **não baixa nem distribui nenhum capítulo ou imagem**: o código
> só busca o conteúdo no site, em tempo de execução, quando você abre a
> obra no leitor.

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

## Alternativa sem compilar (recomendada para testar já)

Já existe uma **extensão oficial do MangaFlix** no repositório Keiyoushi
(v1.4.3, mesma API, sem login): no Komikku, em **Navegar → Extensões**,
instale a extensão “MangaFlix” do repositório Keiyoushi. É o caminho mais
rápido para ler — esta extensão própria só faz sentido se você quiser o
MangaFlix dentro do pacote MultiFontes (para juntar mais fontes depois).

## As outras 8 fontes — desativadas por enquanto

Manga Livre/ToonLivre, Manhastro, Vegitoons, Roxinha, Verdinha, Império da
Britânia, Nexus Toons e MangaFire estavam escritas para a API antiga
(`ParsedHttpSource` + RxJava), que **não existe** na lib 1.6. Os ficheiros
estão intactos em `disabled-sources/`, à espera de migração. Estado de
cada uma (inspecção de 13/12/2026) em [BUILD.md](BUILD.md). Para reativar
uma: migrar a classe para `HttpSource` com os métodos suspend (ver
`MangaFlix.kt` como exemplo), movê-la de volta para `app/src/main/...` e
registá-la em `MultiFontesFactory`.

## Como compilar e instalar (quando estiver pronta)

1. Instale o **JDK 17** e o **Android SDK** (ver `scripts/build.sh`).
2. Na pasta do projeto: `./gradlew :app:assembleDebug`
3. A APK fica em `app/build/outputs/apk/debug/`.
4. No celular, abra a APK para instalar (permita “instalar apps
   desconhecidos” quando o Android pedir).
5. No Komikku: **Navegar → Extensões** — a fonte aparece como
   “MultiFontes” (MangaFlix).
6. Toque na fonte, procure a obra (ex.: `Martial Peak`) e adicione à
   biblioteca. Teste: abrir a obra (detalhes + lista de capítulos),
   abrir um capítulo (páginas), e atualizar a biblioteca.

## Estrutura do projeto

```
manga-extensao-komikku/
├── README.md / BUILD.md          — este ficheiro e o relatório de build
├── settings.gradle.kts / build.gradle.kts
├── app/build.gradle.kts          — módulo da extensão (lib 1.6, SDK 34, Kotlin 2.4.21)
├── app/src/main/AndroidManifest.xml
├── app/src/main/kotlin/.../multifontes/
│   ├── MultiFontesFactory.kt     — regista só o MangaFlix
│   ├── MangaFlix.kt              — fonte (API oficial, lib 1.6)
│   └── MangaFlixDto.kt           — DTOs da API
├── disabled-sources/             — as outras 8 fontes + helpers do modelo antigo
└── scripts/build.sh              — instala JDK/SDK e compila
```

## Aviso

Respeite os sites e os scanlators: esta extensão só facilita a leitura
do que já está publicado neles. Se uma fonte pedir login ou assinatura
(VIP), use a sua conta — o projeto não contorna logins nem paywalls, e
não inclui credenciais de ninguém.

## Gerar a APK pelo GitHub Actions (sem PC)

O build local falha neste ambiente porque o download do Android SDK trava. O caminho pronto é o GitHub Actions:

1. Crie um repositório no GitHub (pode ser privado) e suba o conteúdo desta pasta — o arquivo `.github/workflows/build-apk.yml` já está incluído.
2. Ao subir (ou em Actions → Build APK → Run workflow), o GitHub compila com JDK 17 + Android SDK + Gradle 8.14.
3. Quando terminar, baixe a APK em Actions → última execução → Artifacts → `multifontes-debug-apk`.
4. Instale a APK no celular e, no Komikku, vá em Navegar → Extensões → MultiFontes → MangaFlix.
