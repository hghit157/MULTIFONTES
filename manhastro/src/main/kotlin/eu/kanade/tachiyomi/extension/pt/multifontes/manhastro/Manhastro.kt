// Manhastro — https://manhastro.net
// Lendo no backup: 17 obras, 2.277 capítulos (10,3%); 15 títulos só nela.
// "O Gamer" (The Gamer) é daqui: 515 capítulos.
//
// API PRÓPRIA DO SITE (SPA React), VERIFICADA AO VIVO em 13/12/2026
// (sem login, sem bloqueio de bot — curl recebe 200 direto; o site tem
// Cloudflare + Turnstile no HTML, mas a API não desafiou os fetches):
//   Base: https://api.manhastro.net
//   (lida no bundle JS do site: /assets/main-*.js + index-*.js;
//    cliente em index: base "https://api.manhastro.net/")
//
//   Popular:  GET /rank/mensal/all
//             -> {success, data[]} (20 obras, com views/views_mes).
//             O 1º parâmetro é o período ("mensal"/"diario"), o 2º a
//             categoria ("all"); /rank/manga/semana dá 404.
//   Últimos:  GET /lancamentos/all
//             -> {success, data[]} obras com capítulo recente
//             (capitulo_id, capitulo_nome, numero, capitulo_data, scan).
//             /lancamentos/manga, /agora/all e /new/all também existem.
//   Catálogo/busca:
//             GET /dados?page={p}&limit=50&nome={q}
//             -> {success, data[], meta:{current_page,last_page,has_more,
//                total}}; sem `nome` lista o catálogo. Filtros observados
//                no builder do JS: manga_id, categoria, status, genero,
//                capitulos_min/max, data_de/ate, sort, order.
//   Detalhe:  GET /dados?manga_id={id}&page=1&limit=1
//             -> data[0] com sinopse, géneros, status, qnt_capitulo.
//             (O Gamer/The Gamer: id 13257, 515 caps, status "end".)
//   Capítulos: GET /dados/{mangaId}
//             -> {success, data:[{capitulo_id, capitulo_nome,
//                capitulo_data}]} — lista COMPLETA (515/515 no The Gamer),
//                mas NÃO ordenada (cap. 467 e 86.5 no fim): ordenar aqui.
//                Data "2025-12-28 13:21:24" (sem fuso — lida como UTC).
//   Páginas:  GET /paginas/{capituloId}
//             -> {success, data:{text:false, chapter:{baseUrl, hash,
//                data:[ficheiros], cid_schema_version, cids}}}
//                Imagem = {baseUrl}/{hash}/{ficheiro}.
//                Ex. verificado: cap. 563736, 13 ficheiros .webp em
//                albums.manhastro.net (HEAD 200, image/webp).
//                Se data.text == true, o capítulo é NOVEL (texto) e não
//                tem imagens — a fonte lança erro nesse caso.
//   Capas:    campo `imagem`/`capa` sem esquema ("temp2.manhastro.com/..."
//             ou "capa.manhastro.net/...") — prefixar https:// e trocar
//             host .manhastro.com -> .manhastro.net (igual ao JS do site).
//
// O site já foi WordPress/Madara (a extensão antiga usava seletores
// Madara); hoje é SPA e o Madara morreu — os seletores antigos em
// disabled-sources/Manhastro.kt NÃO servem. A lista de capítulos do
// Madara só mostrava os ~6 mais recentes; a API devolve a lista toda.
//
// Limites conhecidos:
// - Sem filtro por género (API 1.6 não permite busca assíncrona de
//   géneros). Busca sem texto cai para os últimos lançamentos.
// - A URL da página de capítulo NO SITE não foi observada no bundle JS
//   (rotas do leitor não aparecem como strings literais) — getChapterUrl
//   usa /capitulo/{id} como melhor esforço; corrigir se o site mostrar
//   outro padrão.
// - O catálogo por omissão exclui conteúdo adulto (meta.filters mostra
//   adulta:false); a fonte não envia o parâmetro e segue o padrão do site.
// - Se a Cloudflare passar a desafiar a API (Turnstile), a leitura quebra.
// (13/12/2026, v1.6.5) Extensão de UMA SÓ fonte — modelo das extensões
// oficiais: a classe da fonte é o ponto de entrada (ver AndroidManifest.xml),
// sem factory. Antes fazia parte do MultiFontes (3 fontes numa APK só);
// o código da fonte não mudou, só o package e este cabeçalho.
package eu.kanade.tachiyomi.extension.pt.multifontes.manhastro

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
import okhttp3.Headers
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

class Manhastro : HttpSource() {
    // Id igual ao da extensão oficial do Keiyoushi (5123733616022476906),
    // pelo mesmo motivo do MangaFlix: sem isto as obras já guardadas com
    // a fonte oficial dão "Fonte não instalada".
    override val id = 5123733616022476906L
    override val name = "Manhastro"
    override val baseUrl = "https://manhastro.net"
    override val lang = "pt-BR"
    override val supportsLatest = true
    override val versionId = 1

    private val apiUrl = "https://api.manhastro.net"

    private val json = Json { ignoreUnknownKeys = true }

    override fun headersBuilder(): Headers.Builder = super.headersBuilder()
        .add("User-Agent", "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36")
        .add("Accept", "application/json")

    private suspend fun getJson(url: String): String {
        val response = client.newCall(GET(url, headers)).awaitSuccess()
        return response.use { it.body?.string().orEmpty() }
    }

    // ---- Popular: ranking mensal (20 obras, sem paginação na API) ----
    override suspend fun getPopularManga(page: Int): MangasPage {
        val result = json.decodeFromString<ManhastroCatalogResponseDto>(
            getJson("$apiUrl/rank/mensal/all"),
        )
        return MangasPage(result.data.map { it.toSManga() }, false)
    }

    // ---- Últimos lançamentos (obras com capítulo recente; sem duplicar) ----
    override suspend fun getLatestUpdates(page: Int): MangasPage {
        val result = json.decodeFromString<ManhastroCatalogResponseDto>(
            getJson("$apiUrl/lancamentos/all"),
        )
        val seen = mutableSetOf<Int>()
        val mangas = result.data
            .filter { seen.add(it.manga_id) }
            .map { it.toSManga() }
        return MangasPage(mangas, false)
    }

    // ---- Busca por texto (sem texto: últimos lançamentos) ----
    override suspend fun getSearchManga(page: Int, query: String, filters: FilterList): MangasPage {
        if (query.isBlank()) return getLatestUpdates(page)
        val encoded = URLEncoder.encode(query, "UTF-8")
        val result = json.decodeFromString<ManhastroCatalogResponseDto>(
            getJson("$apiUrl/dados?page=$page&limit=50&nome=$encoded"),
        )
        val hasNext = result.meta?.has_more
            ?: ((result.meta?.last_page ?: 1) > page)
        return MangasPage(result.data.map { it.toSManga() }, hasNext)
    }

    // ---- Detalhes + lista de capítulos (duas chamadas) ----
    override suspend fun getMangaUpdate(
        manga: SManga,
        chapters: List<SChapter>,
        fetchDetails: Boolean,
        fetchChapters: Boolean,
    ): SMangaUpdate {
        val id = manga.url.substringAfterLast("/")

        val details = json.decodeFromString<ManhastroCatalogResponseDto>(
            getJson("$apiUrl/dados?manga_id=$id&page=1&limit=1"),
        ).data.firstOrNull()

        val updatedManga = SManga.create().apply {
            url = manga.url
            if (details != null) {
                title = details.titulo_brasil?.ifBlank { null } ?: details.titulo
                thumbnail_url = coverUrl(details.imagem ?: details.capa)
                description = details.descricao_brasil?.ifBlank { null } ?: details.descricao
                genre = details.generos.joinToString(", ")
                status = when (details.status?.lowercase(Locale.ENGLISH)) {
                    "on-going", "ongoing", "em andamento" -> SManga.ONGOING
                    "end", "completed", "completo", "finalizado" -> SManga.COMPLETED
                    "hiatus", "hiato", "pausado" -> SManga.ON_HIATUS
                    else -> SManga.UNKNOWN
                }
            }
        }

        val chapterList = json.decodeFromString<ManhastroChaptersResponseDto>(
            getJson("$apiUrl/dados/$id"),
        ).data.map { chapter ->
            SChapter.create().apply {
                name = chapter.capitulo_nome.ifBlank { "Capítulo" }
                chapter_number = chapterNumberFrom(chapter.capitulo_nome)
                url = "/capitulo/${chapter.capitulo_id}"
                date_upload = parseDateTime(chapter.capitulo_data)
            }
        }.sortedBy { it.chapter_number }

        return SMangaUpdate(updatedManga, chapterList)
    }

    // ---- Páginas do capítulo ----
    override suspend fun getPageList(chapter: SChapter): List<Page> {
        val id = chapter.url.substringAfterLast("/")
        val result = json.decodeFromString<ManhastroPagesResponseDto>(
            getJson("$apiUrl/paginas/$id"),
        )
        val data = result.data
            ?: throw Exception("Manhastro: resposta de páginas vazia (capítulo $id)")
        if (data.text) {
            // Capítulo de novel (só texto): a API 1.6 só devolve imagens.
            throw Exception("Manhastro: capítulo em texto (novel) não suportado")
        }
        val pages = data.chapter
            ?: throw Exception("Manhastro: capítulo sem imagens (capítulo $id)")
        return pages.data.mapIndexed { index, file ->
            Page(index, imageUrl = "${pages.baseUrl}/${pages.hash}/$file")
        }
    }

    // URLs do site (abrir no WebView / partilhar). A do capítulo é melhor
    // esforço — a rota real do leitor não foi observada no bundle JS.
    override fun getMangaUrl(manga: SManga): String = baseUrl + manga.url
    override fun getChapterUrl(chapter: SChapter): String = baseUrl + chapter.url

    private fun ManhastroMangaDto.toSManga() = SManga.create().apply {
        title = this@toSManga.titulo_brasil?.ifBlank { null } ?: this@toSManga.titulo
        thumbnail_url = coverUrl(this@toSManga.imagem ?: this@toSManga.capa)
        description = this@toSManga.descricao_brasil?.ifBlank { null } ?: this@toSManga.descricao
        genre = this@toSManga.generos.joinToString(", ")
        url = "/manga/${this@toSManga.manga_id}"
    }

    /** "temp2.manhastro.com/..." -> "https://temp2.manhastro.net/..." */
    private fun coverUrl(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        var url = raw.trim()
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "https://$url"
        }
        return url.replace(".manhastro.com/", ".manhastro.net/")
    }

    /** "Capitulo 86.5" -> 86.5f; "Capitulo 2" -> 2f; sem número -> 0f. */
    private fun chapterNumberFrom(name: String): Float {
        val match = Regex("""\d+(?:[.,]\d+)?""").find(name)?.value
            ?.replace(',', '.')
            ?: return 0f
        return match.toFloatOrNull() ?: 0f
    }

    /** "2025-12-28 13:21:24" -> millis (lido como UTC); 0 se vazio/inválido. */
    private fun parseDateTime(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        return try {
            SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ENGLISH).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.parse(raw)?.time ?: 0L
        } catch (_: Exception) {
            0L
        }
    }
}
