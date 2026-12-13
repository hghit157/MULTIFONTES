// MultiFontes — extensão para Komikku / Mihon / Tachiyomi.
// MangaFlix, Manhastro e Animes Online (só listagem), migrados para
// a API de fontes 1.6 (suspend, sem RxJava — ver BUILD.md).
//
// As outras 7 fontes (Manga Livre, Vegitoons, Roxinha, Verdinha,
// Império da Britânia, Nexus Toons, MangaFire) ainda estão no modelo antigo
// (ParsedHttpSource + request/parse), que NÃO existe na lib 1.6. Os ficheiros
// delas estão intactos em disabled-sources/ na raiz do projeto, à espera
// de migração para a API 1.6 — não foram apagados.
// Para voltar a incluí-las: migrar cada classe para HttpSource com os
// métodos suspend (getPopularManga, getLatestUpdates, getSearchManga,
// getMangaUpdate, getPageList) e registá-la aqui.
package eu.kanade.tachiyomi.extension.pt.multifontes

import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.SourceFactory

class MultiFontesFactory : SourceFactory {
    override fun createSources(): List<Source> = listOf(
        MangaFlix(),
        Manhastro(),
        AnimesOnline(),
    )
}
