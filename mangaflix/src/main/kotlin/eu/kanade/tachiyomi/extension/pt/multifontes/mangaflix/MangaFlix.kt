// MangaFlix — https://mangaflix.net
// Lendo no backup: 58 obras, 6.794 capítulos (35,2% da lista lendo) — a maior fonte.
//
// API OFICIAL, VERIFICADA AO VIVO em 13/12/2026 (sem login, sem Cloudflare,
// sem bloqueio de bot — as respostas JSON chegam diretas):
//   Base: https://api.mangaflix.net/v1
//   Popular:  GET /browse
//             -> data[] é uma lista de secções; a secção "most-read"
//                ("Mais Lidos", 30 itens) é a lista de populares.
//   Últimos:  GET /latest-releases?selected_language=pt-br
//             -> data[] de obras; cada uma já traz os capítulos recentes.
//   Busca:    GET /search/mangas?query={q}&selected_language=pt-br
//             -> data.works[]; os géneros aqui vêm como lista de IDs.
//   Detalhe:  GET /mangas/{id24hex}
//             -> data com sinopse, poster, géneros e a lista COMPLETA de
//                capítulos (ex.: Martial Peak: chapters_count 3863).
//                Cada capítulo: {_id, name, number, iso_date, owners[],
//                number_of_pages}. Capítulos decimais existem (13.5, 0.2).
//   Páginas:  GET /chapters/{chapterId}?selected_language=pt-br
//             -> data.images[] com {default_url, order}.
//             Ex. verificado: cap. 3862 de Martial Peak, 6 páginas.
//   Géneros:  GET /genres?include_adult=true&selected_language=pt-br
//             -> data[] {_id, name} (ex.: Ação = 6511e95bae08773cd411c21c)
//             e GET /genres/{id}/mangas/?offset={n}&limit=20&include_adult=true
//             (metadata.total; Ação tem 9407 obras).
//   Imagens:  posters e páginas em https://static.mangaflix.net
//             (posters: .../posters/{uuid}.jpg ou /up/{uuid}/optimized.jpg;
//              páginas: /up/chap/{uuid}/full.webp).
//   Site:     detalhe /br/manga/{id24hex} (ex.: Martial Peak
//             /br/manga/6513a5c4d0e2acdd1e1ab741). Espelho observado:
//             i8wowsgo4ww0wgsg4wcoc8c4.mangaflix.net (mesmas páginas).
//
// NÃO há filtro por género nesta classe: a API de fontes 1.6 só permite
// getFilterList() síncrono (sem busca assíncrona de géneros), e a extensão
// oficial Keiyoushi resolve isso com o seu KeiSource — aqui não há KeiSource.
// Busca sem texto cai para os últimos lançamentos (mesmo comportamento da
// oficial). A URL da página de capítulo no SITE (para getChapterUrl /
// abrir no WebView) não foi observada — usa-se /br/manga/{chapterId} como
// melhor esforço; corrigir se o site mostrar outro padrão.
//
// Sem login: a extensão oficial Keiyoushi (issue #9825) chegou a dizer que
// ler exigia conta, mas a API responde sem autenticação (verificado hoje) e
// a extensão oficial publicada (v1.4.3) também não envia credenciais.
// Se o site passar a exigir login, a leitura quebra — ver BUILD.md.
// (13/12/2026, v1.6.5) Extensão de UMA SÓ fonte — modelo das extensões
// oficiais: a classe da fonte é o ponto de entrada (ver AndroidManifest.xml),
// sem factory. Antes fazia parte do MultiFontes (3 fontes numa APK só);
// o código da fonte não mudou, só o package e este cabeçalho.
package eu.kanade.tachiyomi.extension.pt.multifontes.mangaflix

import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.network.awaitSuccess
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.model.SMangaUpdate
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import okhttp3.Headers
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

class MangaFlix : HttpSource() {
    // Id igual ao da extensão oficial do Keiyoushi (6813136769153267900):
    // sem isto o Komikku calcula outro id (generateId) e as obras já na
    // biblioteca/histórico com a fonte oficial dão "Fonte não instalada".
    // Verificado no index.pb oficial em 13/12/2026.
    override val id = 6813136769153267900L
    override val name = "MangaFlix"
    override val baseUrl = "https://mangaflix.net"
    override val lang = "pt-BR"
    override val supportsLatest = true
    override val versionId = 1

    private val apiUrl = "https://api.mangaflix.net/v1"

    private val json = Json { ignoreUnknownKeys = true }

    // A extensão oficial usa XHR (Fetch.XHR) nestas chamadas; o cabeçalho
    // reproduz isso. Sem limite de taxa próprio — a oficial limita a 2 req/s;
    // se a API passar a dar 429, é aqui que entra um interceptor.
    override fun headersBuilder(): Headers.Builder = super.headersBuilder()
        .add("User-Agent", "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36")
        .add("Accept", "application/json")
        .add("X-Requested-With", "XMLHttpRequest")

    private suspend fun getJson(url: String): String {
        val response = client.newCall(GET(url, headers)).awaitSuccess()
        return response.use { it.body?.string().orEmpty() }
    }

    // ---- Popular: secção "most-read" de /browse ----
    override suspend fun getPopularManga(page: Int): MangasPage {
        val result = json.decodeFromString<BrowseResponseDto>(getJson("$apiUrl/browse"))
        val section = result.data.firstOrNull { it.key == "most-read" }
            ?: result.data.firstOrNull()
        val mangas = section?.items
            ?.let { json.decodeFromJsonElement<List<MangaDto>>(it) }
            .orEmpty()
            .map { it.toSManga() }
        return MangasPage(mangas, false)
    }

    // ---- Últimos lançamentos ----
    override suspend fun getLatestUpdates(page: Int): MangasPage {
        val result = json.decodeFromString<LatestResponseDto>(
            getJson("$apiUrl/latest-releases?selected_language=pt-br"),
        )
        return MangasPage(result.data.map { it.toSManga() }, false)
    }

    // ---- Busca por texto (sem texto: últimos lançamentos) ----
    override suspend fun getSearchManga(page: Int, query: String, filters: FilterList): MangasPage {
        if (query.isBlank()) return getLatestUpdates(page)
        val encoded = URLEncoder.encode(query, "UTF-8")
        val result = json.decodeFromString<SearchResponseDto>(
            getJson("$apiUrl/search/mangas?query=$encoded&selected_language=pt-br"),
        )
        val mangas = result.data.works.map { item ->
            SManga.create().apply {
                title = item.name
                thumbnail_url = item.poster?.default_url
                description = item.description
                url = "/br/manga/${item._id}"
            }
        }
        return MangasPage(mangas, false)
    }

    // ---- Detalhes + lista de capítulos (uma só chamada) ----
    override suspend fun getMangaUpdate(
        manga: SManga,
        chapters: List<SChapter>,
        fetchDetails: Boolean,
        fetchChapters: Boolean,
    ): SMangaUpdate {
        val id = manga.url.substringAfterLast("/")
        val details = json.decodeFromString<MangaDetailsResponseDto>(
            getJson("$apiUrl/mangas/$id"),
        ).data

        val updatedManga = SManga.create().apply {
            url = manga.url
            title = details.name
            thumbnail_url = details.poster?.default_url
            description = details.description
            genre = details.genres.joinToString(", ") { it.name }
            author = details.chapters.firstOrNull()?.owners?.firstOrNull()?.name
            status = SManga.UNKNOWN
        }

        val chapterList = details.chapters.map { chapter ->
            SChapter.create().apply {
                chapter_number = chapter.number.toFloatOrNull() ?: 0f
                name = chapter.name?.ifBlank { null } ?: "Capítulo ${chapter.number}"
                url = "/br/manga/${chapter._id}"
                date_upload = parseIsoDate(chapter.iso_date)
                scanlator = chapter.owners.joinToString(", ") { it.name }
            }
        }

        return SMangaUpdate(updatedManga, chapterList)
    }

    // ---- Páginas do capítulo ----
    override suspend fun getPageList(chapter: SChapter): List<Page> {
        val id = chapter.url.substringAfterLast("/")
        val result = json.decodeFromString<ChapterDetailsResponseDto>(
            getJson("$apiUrl/chapters/$id?selected_language=pt-br"),
        )
        return result.data.images
            .sortedBy { it.order }
            .mapIndexed { index, image -> Page(index, imageUrl = image.default_url) }
    }

    // URLs do site (abrir no WebView / partilhar). A do capítulo é melhor
    // esforço — o padrão real da página de capítulo no site não foi observado.
    override fun getMangaUrl(manga: SManga): String = baseUrl + manga.url
    override fun getChapterUrl(chapter: SChapter): String = baseUrl + chapter.url

    private fun MangaDto.toSManga() = SManga.create().apply {
        title = this@toSManga.name
        thumbnail_url = this@toSManga.poster?.default_url
        description = this@toSManga.description
        genre = this@toSManga.genres.joinToString(", ") { it.name }
        url = "/br/manga/${this@toSManga._id}"
    }

    /** "2025-12-24T00:00:00.000Z" -> millis (UTC); 0 se vazio/inválido. */
    private fun parseIsoDate(iso: String?): Long {
        if (iso.isNullOrBlank()) return 0L
        return try {
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.ENGLISH).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.parse(iso)?.time ?: 0L
        } catch (_: Exception) {
            0L
        }
    }
}
