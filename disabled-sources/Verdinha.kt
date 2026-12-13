// Verdinha — https://verdinha.wtf (API: https://api.verdinha.wtf)
// Lendo no backup: 11 obras, 1.268 capítulos (6,7%); 5 títulos só nela.
// VERIFICADO por fetch de texto em 13/12/2026:
//  - Frontend é SPA Vite (assets com hash, ex.: /assets/icepea-DbLb-ORc.webp).
//  - /obra/4213 no frontend devolveu só a landing/paywall VIP ("A Festa
//    começou!", "+3K Obras · +100K Capítulos", planos R$ 6,50 / R$ 10,00 /
//    R$ 28,00) — nenhum título, capa, sinopse ou capítulo da obra.
//  - api.verdinha.wtf/ responde "Hello World!" (backend Express); a rota
//    /obra/4213 na API deu HTTP 404.
//  - Cloudflare + Node.js Express (StackScan).
//  - Padrão de URL da obra /obra/<id numérico> confirmado como rota.
// ESTADO: esqueleto, mesmo caso da Vegitoons/Roxinha — endpoints reais
// da API não descobertos; conteúdo pode exigir JS e/ou login VIP.
// Os endpoints abaixo são palpites marcados como TODO.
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

class Verdinha : HttpSource() {
    override val name = "Verdinha"
    override val baseUrl = "https://verdinha.wtf"
    override val lang = "pt-BR"
    override val supportsLatest = true

    private val apiUrl = "https://api.verdinha.wtf"
    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    data class Obra(val id: Int? = null, val titulo: String? = null, val title: String? = null, val capa: String? = null, val cover: String? = null, val sinopse: String? = null, val description: String? = null)
    @Serializable
    data class Capitulo(val id: Int? = null, val numero: Float? = null, val number: Float? = null, val titulo: String? = null)
    @Serializable
    data class Pagina(val url: String? = null, val image: String? = null)

    // TODO (não verificado): endpoints reais desconhecidos; /obra/{id} na
    // API deu 404. Descobrir inspecionando o tráfego da SPA no navegador.
    // O site tem paywall VIP — parte do conteúdo pode exigir login.
    override fun popularMangaRequest(page: Int): Request = GET("$apiUrl/obras?page=$page", headers)
    override fun popularMangaParse(response: Response): eu.kanade.tachiyomi.source.model.MangasPage {
        val obras = runCatching { json.decodeFromString<List<Obra>>(response.body.string()) }.getOrDefault(emptyList())
        return eu.kanade.tachiyomi.source.model.MangasPage(obras.map { it.toSManga() }, false)
    }

    override fun latestUpdatesRequest(page: Int): Request = GET("$apiUrl/obras?ordem=recentes&page=$page", headers)
    override fun latestUpdatesParse(response: Response) = popularMangaParse(response)

    override fun searchMangaRequest(page: Int, query: String, filters: eu.kanade.tachiyomi.source.model.FilterList): Request =
        GET("$apiUrl/obras?busca=$query&page=$page", headers)
    override fun searchMangaParse(response: Response) = popularMangaParse(response)

    override fun mangaDetailsRequest(manga: SManga): Request = GET("$apiUrl/obra/${manga.url.substringAfterLast("/")}", headers)
    override fun mangaDetailsParse(response: Response): SManga {
        val obra = json.decodeFromString<Obra>(response.body.string())
        return obra.toSManga()
    }

    override fun chapterListRequest(manga: SManga): Request =
        GET("$apiUrl/obra/${manga.url.substringAfterLast("/")}/capitulos", headers)
    override fun chapterListParse(response: Response): List<SChapter> {
        val caps = runCatching { json.decodeFromString<List<Capitulo>>(response.body.string()) }.getOrDefault(emptyList())
        return caps.map { c ->
            SChapter.create().apply {
                url = "/capitulo/${c.id}"
                name = "Capitulo ${c.numero ?: c.number ?: 0f}"
                chapter_number = c.numero ?: c.number ?: 0f
            }
        }.reversed()
    }

    override fun pageListRequest(chapter: SChapter): Request =
        GET("$apiUrl/capitulo/${chapter.url.substringAfterLast("/")}/paginas", headers)
    override fun pageListParse(response: Response): List<Page> {
        val pages = runCatching { json.decodeFromString<List<Pagina>>(response.body.string()) }.getOrDefault(emptyList())
        return pages.mapIndexedNotNull { i, p -> (p.url ?: p.image)?.let { Page(i, imageUrl = it) } }
    }

    override fun imageUrlParse(response: Response): String = ""

    private fun Obra.toSManga() = SManga.create().apply {
        url = "/obra/${id ?: 0}"
        title = titulo ?: title ?: ""
        thumbnail_url = capa ?: cover
        description = sinopse ?: description
    }
}
