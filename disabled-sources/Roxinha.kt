// Roxinha — https://roxinha.online
// Lendo no backup: 12 obras, 2.877 capítulos (7,3%); média 240 — a maior
// média do top; Mago Versatil tem 1.181 capítulos.
// VERIFICADO por fetch de texto em 13/12/2026:
//  - Homepage devolve só a casca offline do PWA: "Você está sem internet.
//    Só é possível abrir capítulos que já foram baixados neste dispositivo."
//    + "Nada baixado ainda / Quando estiver online, assinantes VIP podem
//    baixar capítulos na página do mangá."
//  - Nenhuma página interna indexada/encontrada; padrão de caminho dos
//    IDs numéricos do backup (147, 211) NÃO descoberto.
//  - Projeto solo de scan; VIP R$ 5/mês anunciado (set/2026).
//  - Sem evidência de bloqueio — o conteúdo é todo JS/offline-first (PWA/SPA).
// ESTADO: esqueleto. Igual à Vegitoons: só funciona depois de inspecionar
// a SPA no navegador e descobrir rotas/endpoints reais. Os caminhos
// abaixo são palpites marcados como TODO.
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

class Roxinha : HttpSource() {
    override val name = "Roxinha"
    override val baseUrl = "https://roxinha.online"
    override val lang = "pt-BR"
    override val supportsLatest = true

    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    data class Obra(val id: Int? = null, val titulo: String? = null, val title: String? = null, val capa: String? = null, val cover: String? = null, val sinopse: String? = null)
    @Serializable
    data class Capitulo(val id: Int? = null, val numero: Float? = null, val number: Float? = null)
    @Serializable
    data class Pagina(val url: String? = null, val image: String? = null)

    // TODO (não verificado): rotas/endpoints reais desconhecidos — a SPA
    // só devolve a casca do PWA por fetch de texto. Corrigir após inspeção
    // no navegador.
    override fun popularMangaRequest(page: Int): Request = GET("$baseUrl/api/obras?page=$page", headers)
    override fun popularMangaParse(response: Response): eu.kanade.tachiyomi.source.model.MangasPage {
        val obras = runCatching { json.decodeFromString<List<Obra>>(response.body.string()) }.getOrDefault(emptyList())
        return eu.kanade.tachiyomi.source.model.MangasPage(obras.map { it.toSManga() }, false)
    }

    override fun latestUpdatesRequest(page: Int): Request = GET("$baseUrl/api/obras?ordem=recentes&page=$page", headers)
    override fun latestUpdatesParse(response: Response) = popularMangaParse(response)

    override fun searchMangaRequest(page: Int, query: String, filters: eu.kanade.tachiyomi.source.model.FilterList): Request =
        GET("$baseUrl/api/obras?busca=$query&page=$page", headers)
    override fun searchMangaParse(response: Response) = popularMangaParse(response)

    override fun mangaDetailsRequest(manga: SManga): Request = GET("$baseUrl/api/obra/${manga.url.substringAfterLast("/")}", headers)
    override fun mangaDetailsParse(response: Response): SManga {
        val obra = json.decodeFromString<Obra>(response.body.string())
        return obra.toSManga()
    }

    override fun chapterListRequest(manga: SManga): Request =
        GET("$baseUrl/api/obra/${manga.url.substringAfterLast("/")}/capitulos", headers)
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
        GET("$baseUrl/api/capitulo/${chapter.url.substringAfterLast("/")}/paginas", headers)
    override fun pageListParse(response: Response): List<Page> {
        val pages = runCatching { json.decodeFromString<List<Pagina>>(response.body.string()) }.getOrDefault(emptyList())
        return pages.mapIndexedNotNull { i, p -> (p.url ?: p.image)?.let { Page(i, imageUrl = it) } }
    }

    override fun imageUrlParse(response: Response): String = ""

    private fun Obra.toSManga() = SManga.create().apply {
        url = "/obra/${id ?: 0}"
        title = titulo ?: title ?: ""
        thumbnail_url = capa ?: cover
        description = sinopse
    }
}
