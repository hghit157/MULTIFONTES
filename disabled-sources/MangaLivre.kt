// Manga Livre / ToonLivre — https://mangalivre.tv
// Lendo no backup: 18 obras, 3.419 capítulos (10,9%). No backup os dois
// lados partilham o mesmo id de fonte: 11 obras /manga/<slug>/ (MangaLivre,
// ex.: /manga/omniscient-reader/) e 7 obras obra-<id> (ToonLivre).
// VERIFICADO por fetch de texto em 13/12/2026:
//  - Homepage lista obras com sinopse + "N Capitulos".
//  - Detalhe /manga/omniscient-reader/ devolveu só a secção de comentários:
//    título, capa, sinopse e lista de capítulos NÃO aparecem no texto —
//    conteúdo principal renderizado por JS.
//  - Cloudflare confirmado por fonte externa; crawl do extrator muito
//    desatualizado (mar/2026 e nov/2025).
//  - ToonLivre: issue keiyoushi #20333 (23/out/2026) diz que o site passou
//    a redirecionar tudo para captcha/verificação, "The API still answers,
//    but the chapter page needed for the captcha is gone"; a fonte foi
//    marcada como fechada/morta e removida da extensão Keiyoushi.
// ESTADO: esqueleto com os padrões de URL observados; a leitura de
// capítulos depende de descobrir a API (ainda responde, segundo o issue)
// ou de contornar o Cloudflare — NÃO TESTADO, pode não funcionar.
// Não inventar endpoints: nenhum endpoint JSON foi observado por nós.
package eu.kanade.tachiyomi.extension.pt.multifontes

import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.online.ParsedHttpSource
import okhttp3.Request
import okhttp3.Response
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

class MangaLivre : ParsedHttpSource() {
    override val name = "Manga Livre"
    override val baseUrl = "https://mangalivre.tv"
    override val lang = "pt-BR"
    override val supportsLatest = true

    // TODO: Cloudflare + JS — estes pedidos podem ser bloqueados (403/captcha).
    // Se o Cloudflare barrar, a fonte precisa de WebView/login ou da API.
    override fun popularMangaRequest(page: Int): Request = GET(baseUrl, headers)
    override fun popularMangaSelector() = "a[href*=\"/manga/\"]"
    override fun popularMangaFromElement(element: Element): SManga {
        val manga = SManga.create()
        manga.setUrlWithoutDomain(element.attr("href"))
        manga.title = element.attr("title").ifBlank { element.text().trim() }
        manga.thumbnail_url = element.selectFirst("img")?.attr("abs:src")
        return manga
    }
    override fun popularMangaNextPageSelector() = null

    override fun latestUpdatesRequest(page: Int): Request = popularMangaRequest(page)
    override fun latestUpdatesSelector() = popularMangaSelector()
    override fun latestUpdatesFromElement(element: Element) = popularMangaFromElement(element)
    override fun latestUpdatesNextPageSelector() = null

    override fun searchMangaRequest(page: Int, query: String, filters: eu.kanade.tachiyomi.source.model.FilterList): Request =
        GET("$baseUrl/?s=$query", headers) // TODO: padrão de busca não observado
    override fun searchMangaSelector() = popularMangaSelector()
    override fun searchMangaFromElement(element: Element) = popularMangaFromElement(element)
    override fun searchMangaNextPageSelector() = null

    override fun mangaDetailsParse(document: Document): SManga {
        val manga = SManga.create()
        manga.title = document.selectFirst("h1")?.text()?.trim() ?: ""
        manga.description = document.select("p").firstOrNull { it.text().length > 80 }?.text()
        manga.thumbnail_url = document.selectFirst("img[src*=\"poster\"], img[src*=\"capa\"]")?.attr("abs:src")
        return manga
    }

    // TODO: lista de capítulos não observada (detalhe devolveu só comentários).
    override fun chapterListSelector() = "a[href*=\"capitulo\"], a[href*=\"/manga/\"][href*=\"cap\"]"
    override fun chapterFromElement(element: Element): SChapter {
        val chapter = SChapter.create()
        chapter.setUrlWithoutDomain(element.attr("href"))
        chapter.name = element.text().trim()
        chapter.chapter_number = SourceHelpers.chapterNumberFrom(element.text())
        return chapter
    }

    override fun pageListParse(document: Document): List<Page> {
        val images = document.select("img[data-src], .reading-content img, img[src*=\"cdn\"]")
            .mapNotNull { it.attr("abs:data-src").ifBlank { it.attr("abs:src") }.ifBlank { null } }
            .distinct()
        return images.mapIndexed { i, url -> Page(i, imageUrl = url) }
    }

    override fun imageUrlParse(document: Document): String =
        document.selectFirst("img")?.attr("abs:src") ?: ""
}
