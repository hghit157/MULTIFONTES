// Nexus Toons — https://nx-toons.xyz (imagens: img.nx-toons.xyz)
// Lendo no backup: 5 obras, 673 capítulos (3,0%); 3 títulos só nela.
// VERIFICADO por fetch de texto em 13/12/2026:
//  - Homepage e detalhe /manga/o-avancado-jogador-da-torre-tutorial:
//    fetch sem texto extraível — página responde mas sem conteúdo:
//    JS-renderizado e/ou atrás de login.
//  - Evidência externa: issues do keiyoushi/extensions-source (abr/2026)
//    dizem que o domínio novo é nx-toons.xyz (ex-Nexus Scan) e que "agora
//    é obrigatório o login para acessar o site"; a extensão passou a dar
//    HTTP 401.
// ESTADO: BLOQUEADO POR LOGIN. Esta fonte só funciona com sessão
// autenticada (cookies de login no Komikku via WebView) — o código abaixo
// é um esqueleto com os padrões de URL do backup; sem login, vai dar 401.
// Não tentar contornar login com credenciais em código.
package eu.kanade.tachiyomi.extension.pt.multifontes

import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.online.ParsedHttpSource
import okhttp3.Request
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

class NexusToons : ParsedHttpSource() {
    override val name = "Nexus Toons"
    override val baseUrl = "https://nx-toons.xyz"
    override val lang = "pt-BR"
    override val supportsLatest = true

    // LOGIN OBRIGATÓRIO (HTTP 401 sem autenticação, segundo os issues do
    // Keiyoushi). No Komikku: abrir o site em WebView, entrar, e a extensão
    // passa a usar os cookies da sessão. Sem isso, tudo abaixo falha.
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
        manga.thumbnail_url = document.selectFirst("img[src*=\"nx-toons\"]")?.attr("abs:src")
        return manga
    }

    override fun chapterListSelector() = "a[href*=\"capitulo\"], a[href*=\"/manga/\"][href*=\"cap\"]" // TODO
    override fun chapterFromElement(element: Element): SChapter {
        val chapter = SChapter.create()
        chapter.setUrlWithoutDomain(element.attr("href"))
        chapter.name = element.text().trim()
        chapter.chapter_number = SourceHelpers.chapterNumberFrom(element.text())
        return chapter
    }

    override fun pageListParse(document: Document): List<Page> {
        val images = document.select("img[data-src], .reading-content img, img[src*=\"img.nx-toons\"]")
            .mapNotNull { it.attr("abs:data-src").ifBlank { it.attr("abs:src") }.ifBlank { null } }
            .distinct()
        return images.mapIndexed { i, url -> Page(i, imageUrl = url) }
    }

    override fun imageUrlParse(document: Document): String =
        document.selectFirst("img")?.attr("abs:src") ?: ""
}
