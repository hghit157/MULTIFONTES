// Vegitoons — https://vegitoons.black (API: https://api.vegitoons.black)
// Lendo no backup: 14 obras, 1.540 capítulos (8,5%); 6 títulos só nela.
// VERIFICADO por fetch de texto em 13/12/2026:
//  - Homepage é SPA: o extrator só devolveu a página de erro do app
//    ("Algo deu errado / Ocorreu um erro inesperado...").
//  - Detalhe /obra/871: sem texto extraível.
//  - API na raiz responde texto puro: "Hello World! 07/12/2026 16:33:55 (GMT-3)"
//    — backend vivo, mas NENHUM endpoint (obra/capítulo/busca) foi observado.
//  - Sem evidência de Cloudflare/bloqueio; o problema é renderização JS.
// ESTADO: esqueleto. A fonte só fica funcional depois de descobrir os
// endpoints da API (inspecionar o tráfego da SPA no navegador) — os
// endpoints abaixo são MARCADOS COMO NÃO VERIFICADOS e vão falhar até
// serem corrigidos com os reais. Não inventar endpoints como certos.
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

class Vegitoons : HttpSource() {
    override val name = "Vegitoons"
    override val baseUrl = "https://vegitoons.black"
    override val lang = "pt-BR"
    override val supportsLatest = true

    private val apiUrl = "https://api.vegitoons.black"
    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    data class Obra(val id: Int? = null, val titulo: String? = null, val title: String? = null, val capa: String? = null, val cover: String? = null, val sinopse: String? = null, val description: String? = null)
    @Serializable
    data class Capitulo(val id: Int? = null, val numero: Float? = null, val number: Float? = null, val titulo: String? = null)
    @Serializable
    data class Pagina(val url: String? = null, val image: String? = null)

    // TODO (não verificado): descobrir os endpoints reais da API.
    // A raiz da API responde "Hello World!", mas /obras, /obra/{id} etc.
    // são palpites — corrigir com os endpoints observados no navegador.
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
        return obra.toSManga().apply { url = response.request.url.toString() }
    }

    override fun chapterListRequest(manga: SManga): Request =
        GET("$apiUrl/obra/${manga.url.substringAfterLast("/")}/capitulos", headers)
    override fun chapterListParse(response: Response): List<SChapter> {
        val caps = runCatching { json.decodeFromString<List<Capitulo>>(response.body.string()) }.getOrDefault(emptyList())
        return caps.map { c ->
            SChapter.create().apply {
                url = "/obra/${c.id}"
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
