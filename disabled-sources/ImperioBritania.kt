// Império da Britânia — https://imperiodabritannia.com
// Lendo no backup: 6 obras, 1.340 capítulos (3,6%); média 223; 4 títulos
// só nela. Maior obra: Imperador Demoníaco, 801 capítulos.
// VERIFICADO por fetch de texto em 13/12/2026 (crawl de ago/2025, pode
// estar desatualizado):
//  - Detalhe /manga/imperador-demoniaco/ carregou: título, "Pontuação",
//    "Média 4.7 / 5 sobre 757", "Ranking — 1st, possui 9.8M visualizações",
//    "Alternative: Magic Emperor, Demonic Emperor…", campos "Autore(s) /
//    Artista(s) / Gênero(s) / Tipo / Tag(s) / Release / Status: Ativo",
//    "1.5K Users bookmarked This", "Resumo" com sinopse em PT-BR,
//    "Latest Release", "COMENTÁRIOS".
//  - Vocabulário idêntico ao tema Madara / WP Manga (WordPress) — palpite
//    forte, não confirmação via HTML.
//  - /obra/1491 falhou no fetch (caminho pode não existir; o padrão
//    /manga/<slug>/ é o que funcionou). Homepage não verificada.
//  - Nenhuma proteção observada no fetch do detalhe.
// ESTADO: implementação com seletores padrão do tema Madara (iguais aos
// do Manhastro) — padrão do tema, NÃO observado neste site. TESTAR.
package eu.kanade.tachiyomi.extension.pt.multifontes

import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.online.ParsedHttpSource
import okhttp3.Request
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

class ImperioBritania : ParsedHttpSource() {
    override val name = "Império da Britânia"
    override val baseUrl = "https://imperiodabritannia.com"
    override val lang = "pt-BR"
    override val supportsLatest = true

    override fun popularMangaRequest(page: Int): Request =
        GET("$baseUrl/manga/?m_orderby=views&page=$page", headers)
    override fun popularMangaSelector() = "div.page-item-detail"
    override fun popularMangaFromElement(element: Element): SManga {
        val manga = SManga.create()
        val a = element.selectFirst("div.post-title a, h3 a")!!
        manga.setUrlWithoutDomain(a.attr("href"))
        manga.title = a.text().trim()
        manga.thumbnail_url = element.selectFirst("img")?.attr("abs:data-src")
            ?.ifBlank { element.selectFirst("img")?.attr("abs:src") }
        return manga
    }
    override fun popularMangaNextPageSelector() = "a.next"

    override fun latestUpdatesRequest(page: Int): Request =
        GET("$baseUrl/manga/?m_orderby=latest&page=$page", headers)
    override fun latestUpdatesSelector() = popularMangaSelector()
    override fun latestUpdatesFromElement(element: Element) = popularMangaFromElement(element)
    override fun latestUpdatesNextPageSelector() = "a.next"

    override fun searchMangaRequest(page: Int, query: String, filters: eu.kanade.tachiyomi.source.model.FilterList): Request =
        GET("$baseUrl/?s=$query&post_type=wp-manga", headers) // TODO: padrão de busca não verificado
    override fun searchMangaSelector() = popularMangaSelector()
    override fun searchMangaFromElement(element: Element) = popularMangaFromElement(element)
    override fun searchMangaNextPageSelector() = "a.next"

    override fun mangaDetailsParse(document: Document): SManga {
        val manga = SManga.create()
        manga.title = document.selectFirst("div.post-title h1, h1")?.text()?.trim() ?: ""
        manga.description = document.selectFirst("div.summary__content")?.text()?.trim()
        manga.thumbnail_url = document.selectFirst("div.summary_image img")?.attr("abs:data-src")
            ?.ifBlank { document.selectFirst("div.summary_image img")?.attr("abs:src") }
        manga.genre = document.select("div.genres-content a").joinToString(", ") { it.text() }
        manga.author = document.selectFirst("div.author-content a")?.text()
        manga.artist = document.selectFirst("div.artist-content a")?.text()
        manga.status = when (document.selectFirst("div.post-status div.summary-content")?.text()?.trim()) {
            "Ativo", "Em andamento", "Ongoing" -> SManga.ONGOING
            "Completo", "Completed" -> SManga.COMPLETED
            else -> SManga.UNKNOWN
        }
        return manga
    }

    override fun chapterListSelector() = "li.wp-manga-chapter > a"
    override fun chapterFromElement(element: Element): SChapter {
        val chapter = SChapter.create()
        chapter.setUrlWithoutDomain(element.attr("href"))
        chapter.name = element.selectFirst("span")?.text()?.trim() ?: element.text().trim()
        chapter.chapter_number = SourceHelpers.chapterNumberFrom(chapter.name)
        chapter.date_upload = SourceHelpers.parseDate(
            element.selectFirst("span.chapter-release-date i, time")?.text() ?: "",
            "MMMM d, yyyy",
        )
        return chapter
    }

    override fun pageListParse(document: Document): List<Page> {
        val images = document.select("div.reading-content img, div.page-break img")
            .mapNotNull { it.attr("abs:data-src").ifBlank { it.attr("abs:src") }.ifBlank { null } }
            .distinct()
        return images.mapIndexed { i, url -> Page(i, imageUrl = url) }
    }

    override fun imageUrlParse(document: Document): String =
        document.selectFirst("div.reading-content img")?.attr("abs:src") ?: ""
}
