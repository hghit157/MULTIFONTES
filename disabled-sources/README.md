# Fontes desativadas (modelo antigo, lib 1.5)

Estes ficheiros estão intactos, tal como estavam — só saíram de
`app/src/main/...` para aqui, para não serem compilados.

Motivo (13/12/2026): foram escritos para a API antiga de fontes
(`ParsedHttpSource`, métodos `*Request`/`*Parse`, RxJava). A dependência
real da API de fontes 1.6 (`com.github.keiyoushi:extensions-lib:42255ee5fa`,
JitPack) NÃO tem essas classes: a API 1.6 é só suspend
(`getPopularManga`, `getLatestUpdates`, `getSearchManga`, `getMangaUpdate`,
`getPageList`). Compilar o módulo com estes ficheiros dentro falha.

Para reativar uma fonte: migrar a classe para `HttpSource` com os métodos
suspend (ver `MangaFlix.kt` como exemplo), movê-la de volta para
`app/src/main/kotlin/eu/kanade/tachiyomi/extension/pt/multifontes/` e
registá-la em `MultiFontesFactory.createSources()`.

- `BaseSource.kt` e `SourceHelpers.kt`: helpers do modelo antigo; o
  MangaFlix novo não usa nenhum dos dois.
- `MangaLivre.kt`, `Manhastro.kt`, `Vegitoons.kt`, `Roxinha.kt`,
  `Verdinha.kt`, `ImperioBritania.kt`, `NexusToons.kt`, `MangaFire.kt`:
  as outras 8 fontes do projeto original (estado de cada uma em BUILD.md).
