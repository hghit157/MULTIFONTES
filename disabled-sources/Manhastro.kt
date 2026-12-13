// Manhastro — https://manhastro.net
// ⚠️ MIGRADO em 13/12/2026: a versão em lib 1.6 (API própria do site)
// está em app/src/main/kotlin/.../multifontes/Manhastro.kt (+ ManhastroDto.kt).
// Este ficheiro (modelo antigo ParsedHttpSource + seletores Madara) fica só
// como registo — o site deixou de ser WordPress/Madara e hoje é uma SPA
// React com API em api.manhastro.net; NADA daqui serve na lib 1.6.
// Lendo no backup: 17 obras, 2.277 capítulos (10,3%); 15 títulos só nela.
// VERIFICADO por fetch de texto em 13/12/2026:
//  - Homepage e detalhe BLOQUEADOS com HTTP 403 (Cloudflare). Nenhum
//    HTML/seletor observável por fetch de texto.
//  - Padrões de URL só de fontes externas (issue keiyoushi #9910, ago/2025):
//    detalhe /manga/{id numérico} (ex.: /manga/13385) e /lermanga/{slug}/;
//    capítulo /manga/{id}/chapter/{id-num} e /lermanga/{slug}/capitulo-{n}/;
//    imagens em array JS `var imageLinks = [...]` (Base64) que decodifica
//    para https://albums.manhastro.net/manga/[MangaCode]/Chapter-[N]/[PageNum].jpg
//  - Template WordPress/Madara (afirmado no issue #9910); redesign em
//    ago/2025 quebrou a extensão (HTTP 405); só ~6 capítulos mais recentes
//    visíveis na lista.
//  - manhastro.com redireciona para manhastro.net/login.
// ESTADO: implementação com os seletores padrão do tema Madara
// (div.page-item-detail, .post-title, .summary__content, .wp-manga-chapter,
// .reading-content img) — padrão do tema, NÃO observado neste site.
// Provável bloqueio Cloudflare no Komikku também; pode precisar de
// WebView/cookies ou de esperar a proteção baixar. NÃO TESTADO.
package eu.kanade.tachiyomi.extension.pt.multifontes

import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.online.ParsedHttpSource
import okhttp3.Request
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.util.Base64

class Manhastro : ParsedHttpSource() {
    override val name = "Manhastro"
    override val baseUrl = "https://manhastro.net"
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
        GET("$baseUrl/?s=$query&post_type=wp-manga", headers)
    override fun searchMangaSelector() = popularMangaSelector()
    override fun searchMangaFromElement(element: Element) = popularMangaFromElement(element)
    override fun searchMangaNextPageSelector() = "a.next"

    override fun mangaDetailsParse(document: Document): SManga {
        val manga = SManga.create()
        manga.title = document.selectFirst("div.post-title h1, h1")?.text()?.trim() ?: ""
        manga.description = document.selectFirst("div.summary__content, div.description-summary div.summary__content")?.text()?.trim()
        manga.thumbnail_url = document.selectFirst("div.summary_image img")?.attr("abs:data-src")
            ?.ifBlank { document.selectFirst("div.summary_image img")?.attr("abs:src") }
        manga.genre = document.select("div.genres-content a").joinToString(", ") { it.text() }
        manga.status = when (document.selectFirst("div.post-status div.summary-heading:contains(Status) + div.summary-content")?.text()?.trim()) {
            "Em andamento", "Ongoing" -> SManga.ONGOING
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
            "MMMM d, yyyy", "d 'de' MMMM 'de' yyyy",
        )
        return chapter
    }

    // As imagens vêm num array JS `var imageLinks = [...]` em Base64.
    override fun pageListParse(document: Document): List<Page> {
        val script = document.select("script").firstOrNull { it.data().contains("imageLinks") }?.data()
        if (script != null) {
            val encoded = Regex("""imageLinks\s*=\s*\[([^\]]+)\]""").find(script)?.groupValues?.get(1)
            if (encoded != null) {
                val urls = Regex("""["']([^"']+)["']""").findAll(encoded).map { it.groupValues[1] }.toList()
                val decoded = urls.mapNotNull {
                    try { String(Base64.getDecoder().decode(it)) } catch (_: Exception) { it }
                }.filter { it.startsWith("http") }
                if (decoded.isNotEmpty()) return decoded.mapIndexed { i, url -> Page(i, imageUrl = url) }
            }
        }
        // Fallback: imagens normais do tema Madara.
        val images = document.select("div.reading-content img, div.page-break img")
            .mapNotNull { it.attr("abs:data-src").ifBlank { it.attr("abs:src") }.ifBlank { null } }
            .distinct()
        return images.mapIndexed { i, url -> Page(i, imageUrl = url) }
    }

    override fun imageUrlParse(document: Document): String =
        document.selectFirst("div.reading-content img")?.attr("abs:src") ?: ""
}
