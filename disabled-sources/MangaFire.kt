// MangaFire — https://mangafire.to
// Lendo no backup: 5 obras, 458 capítulos (reserva do ranking).
// VERIFICADO por fetch de texto em 13/12/2026:
//  - Homepage funciona ("Read Manga Online Free", trending, "Latest Updates"
//    com tipo + cap. + tempo + título).
//  - Detalhe /manga/isekai-maou-to-shoukan-shoujo-no-dorei-majutsuu.7wm31:
//    título, "Manga 2015 Releasing Suggestive", nota 8.8, 7.5K follows,
//    rank #1509, sinopse em inglês. Capa confirmada em s.mfcdn.nl
//    (https://s.mfcdn.nl/images/poster/3/18/318606a5adac026fa72f971126396fe6.webp).
//    A lista de capítulos NÃO apareceu no texto extraído.
//  - Leitura (de resultado de busca, não de fetch próprio):
//    /read/<slug>.<id>/<lang>/chapter-<n> — ex.: /read/kobatoo.928/en/chapter-36
//  - Página de capítulo traz sinopse + lista de capítulos, mas NENHUMA URL
//    de imagem das páginas no HTML estático.
//  - API JSON documentada em código de terceiros (GitLab AniWorld-Downloader,
//    NÃO testada por nós):
//    GET /api/titles?keyword={}&limit=2 (busca)
//    GET /api/titles/{id}/chapters?language=en&sort=number&order=asc&page=1&limit=200
//    GET /api/chapters/{id}
//    Há menção a token VRF (geração via browser) e download de imagens com
//    HTTP/2 + TLS fingerprint — acesso às imagens é protegido/anti-bot.
//  - Template custom (não WordPress/Madara). Sem bloqueio Cloudflare visível.
// ESTADO: o mais próximo de funcional via API de terceiros, mas o VRF e as
// imagens precisam de verificação no celular. Os endpoints /api/* abaixo
// são de código de terceiros, marcados como NÃO VERIFICADOS por nós.
// Nota: o site é em inglês; os capítulos em PT-BR do backup podem vir de
// outra fonte com o mesmo nome — verificar.
package eu.kanade.tachiyomi.extension.pt.multifontes

import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import okhttp3.Request
import okhttp3.Response

class MangaFire : HttpSource() {
    override val name = "MangaFire"
    override val baseUrl = "https://mangafire.to"
    override val lang = "pt-BR" // TODO: o site é em inglês; confirmar idioma dos capítulos
    override val supportsLatest = true

    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    data class TitleResult(val data: List<Title>? = null, val result: List<Title>? = null)
    @Serializable
    data class Title(val id: String? = null, val slug: String? = null, val name: String? = null, val title: String? = null, val poster: String? = null, val image: String? = null)
    @Serializable
    data class ChapterResult(val data: List<Chapter>? = null, val result: List<Chapter>? = null)
    @Serializable
    data class Chapter(val id: String? = null, val number: Float? = null, val title: String? = null, val name: String? = null)
    @Serializable
    data class ChapterDetail(val data: ChapterPages? = null)
    @Serializable
    data class ChapterPages(val images: List<String>? = null, val pages: List<String>? = null)

    // Endpoints /api/* documentados por terceiros (AniWorld-Downloader) —
    // NÃO testados por nós. O VRF anti-bot pode exigir geração via browser.
    override fun popularMangaRequest(page: Int): Request =
        GET("$baseUrl/api/titles?keyword=&limit=20&page=$page", headers)
    override fun popularMangaParse(response: Response): eu.kanade.tachiyomi.source.model.MangasPage {
        val titles = runCatching { json.decodeFromString<TitleResult>(response.body.string()) }
            .getOrNull()?.let { it.data ?: it.result } ?: emptyList()
        return eu.kanade.tachiyomi.source.model.MangasPage(titles.map { it.toSManga() }, false)
    }

    override fun latestUpdatesRequest(page: Int): Request = popularMangaRequest(page)
    override fun latestUpdatesParse(response: Response) = popularMangaParse(response)

    override fun searchMangaRequest(page: Int, query: String, filters: eu.kanade.tachiyomi.source.model.FilterList): Request =
        GET("$baseUrl/api/titles?keyword=$query&limit=20", headers)
    override fun searchMangaParse(response: Response) = popularMangaParse(response)

    override fun mangaDetailsRequest(manga: SManga): Request = GET("$baseUrl/manga/${manga.url.substringAfterLast("/")}", headers)
    override fun mangaDetailsParse(response: Response): SManga {
        // Detalhe via HTML: título + sinopse (a lista de capítulos não veio no texto).
        val doc = response.asJsoup()
        return SManga.create().apply {
            title = doc.selectFirst("h1")?.text()?.trim() ?: ""
            description = doc.select("p").firstOrNull { it.text().length > 80 }?.text()
            thumbnail_url = doc.selectFirst("img[src*=\"mfcdn\"]")?.attr("abs:src")
        }
    }

    override fun chapterListRequest(manga: SManga): Request {
        val id = manga.url.substringAfterLast(".")
        return GET("$baseUrl/api/titles/$id/chapters?language=en&sort=number&order=asc&page=1&limit=200", headers)
    }
    override fun chapterListParse(response: Response): List<SChapter> {
        val chapters = runCatching { json.decodeFromString<ChapterResult>(response.body.string()) }
            .getOrNull()?.let { it.data ?: it.result } ?: emptyList()
        return chapters.map { c ->
            SChapter.create().apply {
                url = "/api/chapters/${c.id}"
                name = "Ch. ${c.number ?: 0f}" + (c.title?.let { " - $it" } ?: "")
                chapter_number = c.number ?: 0f
            }
        }
    }

    override fun pageListRequest(chapter: SChapter): Request =
        GET("$baseUrl/api/chapters/${chapter.url.substringAfterLast("/")}", headers)
    override fun pageListParse(response: Response): List<Page> {
        val detail = runCatching { json.decodeFromString<ChapterDetail>(response.body.string()) }.getOrNull()
        val images = detail?.data?.let { it.images ?: it.pages } ?: emptyList()
        return images.mapIndexed { i, url -> Page(i, imageUrl = url) }
    }

    override fun imageUrlParse(response: Response): String = ""
}
