// Utilitários partilhados pelas 9 fontes.
// Nada aqui baixa conteúdo: tudo só é buscado em tempo de execução,
// quando o leitor abre a obra/capítulo no Komikku.
package eu.kanade.tachiyomi.extension.pt.multifontes

import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.network.asObservableSuccess
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.online.HttpSource
import okhttp3.Headers
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.text.SimpleDateFormat
import java.util.Locale

/** Base comum: headers de navegador + helpers de parse. */
abstract class BaseSource : HttpSource() {
    override val lang = "pt-BR"
    override val supportsLatest = true

    override fun headersBuilder(): Headers.Builder = Headers.Builder()
        .add("User-Agent", "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36")
        .add("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
        .add("Accept-Language", "pt-BR,pt;q=0.9,en;q=0.8")

    protected fun mangaFromElement(el: Element, urlAttr: String = "href", titleSel: String = ""): SManga {
        val manga = SManga.create()
        val link = if (titleSel.isNotEmpty()) el.selectFirst(titleSel) ?: el else el
        val a = link.selectFirst("a") ?: link
        manga.setUrlWithoutDomain(a.attr(urlAttr))
        manga.title = a.attr("title").ifBlank { a.text().trim() }
        manga.thumbnail_url = el.selectFirst("img")?.let {
            it.attr("abs:data-src").ifBlank { it.attr("abs:src") }
        }
        return manga
    }

    protected fun parseDate(text: String, vararg patterns: String): Long {
        val clean = text.trim()
        for (p in patterns) {
            try {
                return SimpleDateFormat(p, Locale.ENGLISH).parse(clean)?.time ?: 0L
            } catch (_: Exception) { /* tenta o próximo formato */ }
        }
        return 0L
    }

    /** Extrai o número do capítulo de um texto tipo "Capitulo 3862" / "Ch. 42.5". */
    protected fun chapterNumberFrom(text: String): Float {
        val m = Regex("""(?i)(?:cap[ií]tulo|chapter|ch\.?)\s*([0-9]+(?:[.,][0-9]+)?)""").find(text)
        return m?.groupValues?.get(1)?.replace(',', '.')?.toFloatOrNull() ?: 0f
    }
}

/** Site que usa a API JSON própria em vez de HTML (ex.: MangaFire). */
abstract class ApiSource : BaseSource() {
    protected fun jsonGet(url: String): Request =
        GET(url, headersBuilder().add("Accept", "application/json").build())
}
