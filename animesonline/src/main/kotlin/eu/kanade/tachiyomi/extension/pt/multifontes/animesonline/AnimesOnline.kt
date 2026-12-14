// Animes Online — https://animesonline.io
// Fonte de ANIME (só listagem, SEM reprodução de vídeo), pedida em
// 13/12/2026: o usuário quer ver a capa e a lista de episódios no
// Komikku e assistir no WebView do próprio app — o vídeo roda na
// página do episódio, no site. Algumas extensões já fazem isto, mas
// são +18; esta usa um site sem secção +18 observada.
//
// API REST do WordPress do site, VERIFICADA AO VIVO em 13/12/2026
// (sem login; as respostas JSON chegam diretas no fetch de texto):
//   Base: https://animesonline.io/wp-json/wp/v2
//   Tipo "anime" (post type próprio, rest_base "anime"):
//     - slug, link, title.rendered, content.rendered (sinopse em HTML),
//       featured_media (0 nos itens novos — a capa vem de meta_box),
//       class_list (géneros: "genres-adventure", estúdio, temporada),
//       meta_box.ero_image (capa, CDN MyAnimeList), ero_status
//       ("Completed"/"Ongoing"), ero_type ("TV"), ero_skor ("9.27"),
//       ero_tayang ("2023"), ero_episode ("28" — nº de episódios),
//       ero_japanese (títulos alternativos), ero_sub ("Sub"),
//       ero_durasi ("24 min.").
//   Popular:  GET /anime?per_page=20&orderby=date&order=desc&page={p}
//             (não há métrica de popularidade na API — orderby
//              comment_count dá HTTP 400 neste post type; séries
//              mais recentes primeiro, como aproximação documentada).
//   Últimos:  GET /anime?per_page=20&orderby=modified&order=desc&page={p}
//             (séries atualizadas recentemente = episódio novo).
//   Busca:    GET /anime?search={q}&per_page=20&page={p}
//             (ex. verificado: "frieren" devolve Sousou no Frieren,
//              a versão dublada e a 2ª temporada como entradas
//              separadas — o site separa dublado/legendado).
//   Detalhe:  GET /anime?slug={slug}
//             -> lista com 1 item (o objeto completo, ex.: Frieren
//                id 45475, 28 episódios, status Completed, nota 9.27).
//   Episódios (posts normais, ligados ao anime por categoria):
//             GET /categories?slug={slug} -> id (ex.: 5389, count 28)
//             GET /posts?categories={id}&per_page=100&orderby=date
//                 &order=asc&page={p}
//             -> cada episódio: {id, date, link (ex.: /45504/),
//                title.rendered ("Sousou no Frieren 28"),
//                meta_box.ero_episodebaru ("28"), ero_episodetitle,
//                ero_seri ("45475" — id do anime), ero_subepisode}.
//             A página do episódio (/45504/) tem o player ("embed",
//             "Expandir", "Desligar Luz") — o vídeo roda no WebView.
//   Capas:    meta_box.ero_image (ex.: cdn.myanimelist.net/.../138006l.jpg).
//             Na página HTML a capa aparece via i0.wp.com (Jetpack),
//             mas a REST devolve a original — usar a da REST.
//
// MODELO "só listagem": "obra" = anime, "capítulos" = episódios.
// getPageList devolve lista VAZIA de propósito — não há páginas nem
// vídeo na extensão. Para assistir: toque longo no episódio ->
// "Abrir no WebView" (confirmar no aparelho) ou abrir o capítulo
// pela URL (getChapterUrl = página do episódio no site). A sinopse
// da obra avisa isto.
//
// Limites conhecidos:
// - Sem filtro por género (API 1.6 não permite busca assíncrona de
//   géneros). Busca sem texto cai para os últimos.
// - Episódios com mais de 100 por anime precisam de paginação
//   (o código percorre páginas até vir < 100 itens, máx. 20).
// - O curl direto deste ambiente levou HTTP 403 do Cloudflare; a
//   REST respondeu ao fetch de texto. No celular (IP residencial/móvel)
//   o OkHttp deve passar, mas se a Cloudflare passar a desafiar,
//   a fonte quebra — ver BUILD.md.
// - Dublado e legendado são entradas separadas no site; a fonte não
//   as junta.
// (13/12/2026, v1.6.5) Extensão de UMA SÓ fonte — modelo das extensões
// oficiais: a classe da fonte é o ponto de entrada (ver AndroidManifest.xml),
// sem factory. Antes fazia parte do MultiFontes (3 fontes numa APK só);
// o código da fonte não mudou, só o package e este cabeçalho.
package eu.kanade.tachiyomi.extension.pt.multifontes.animesonline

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

class AnimesOnline : HttpSource() {
    // Id fixo = o que o Komikku calcula (generateId: MD5 de
    // "animes online/pt-BR1", primeiros 8 bytes big-endian, sem o bit de
    // sinal). Fixo aqui para o index.pb do repositório bater sempre com
    // o id em tempo de execução — ids errados no índice fazem a loja
    // mostrar a fonte como não instalada mesmo com a APK instalada.
    override val id = 4343762178819753830L
    override val name = "Animes Online"
    override val baseUrl = "https://animesonline.io"
    override val lang = "pt-BR"
    override val supportsLatest = true
    override val versionId = 1

    private val apiUrl = "$baseUrl/wp-json/wp/v2"

    private val json = Json { ignoreUnknownKeys = true }

    // Campos pedidos à REST (a lista completa é pesada: yoast_head,
    // cast-group, _links). O detalhe usa o objeto completo.
    private val listFields = "id,slug,link,title,featured_media,class_list," +
        "meta_box.ero_image,meta_box.ero_status,meta_box.ero_episode," +
        "meta_box.ero_skor,meta_box.ero_type,meta_box.ero_tayang," +
        "meta_box.ero_japanese,meta_box.ero_sub,meta_box.ero_durasi"

    override fun headersBuilder(): Headers.Builder = super.headersBuilder()
        .add("User-Agent", "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36")
        .add("Accept", "application/json")

    private suspend fun getJson(url: String): String {
        val response = client.newCall(GET(url, headers)).awaitSuccess()
        return response.use { it.body?.string().orEmpty() }
    }

    // ---- Popular: séries mais recentes (sem métrica real — ver topo) ----
    override suspend fun getPopularManga(page: Int): MangasPage {
        val result = json.decodeFromString<List<WpAnimeDto>>(
            getJson("$apiUrl/anime?per_page=20&orderby=date&order=desc&page=$page&_fields=$listFields"),
        )
        return MangasPage(result.map { it.toSManga() }, result.size == 20)
    }

    // ---- Últimos: séries atualizadas recentemente ----
    override suspend fun getLatestUpdates(page: Int): MangasPage {
        val result = json.decodeFromString<List<WpAnimeDto>>(
            getJson("$apiUrl/anime?per_page=20&orderby=modified&order=desc&page=$page&_fields=$listFields"),
        )
        return MangasPage(result.map { it.toSManga() }, result.size == 20)
    }

    // ---- Busca por texto (sem texto: últimos) ----
    override suspend fun getSearchManga(page: Int, query: String, filters: FilterList): MangasPage {
        if (query.isBlank()) return getLatestUpdates(page)
        val encoded = URLEncoder.encode(query, "UTF-8")
        val result = json.decodeFromString<List<WpAnimeDto>>(
            getJson("$apiUrl/anime?search=$encoded&per_page=20&page=$page&_fields=$listFields"),
        )
        return MangasPage(result.map { it.toSManga() }, result.size == 20)
    }

    // ---- Detalhes + lista de episódios ----
    override suspend fun getMangaUpdate(
        manga: SManga,
        chapters: List<SChapter>,
        fetchDetails: Boolean,
        fetchChapters: Boolean,
    ): SMangaUpdate {
        val slug = manga.url.substringAfter("/anime/").trim('/')

        val details = json.decodeFromString<List<WpAnimeDto>>(
            getJson("$apiUrl/anime?slug=${URLEncoder.encode(slug, "UTF-8")}"),
        ).firstOrNull()

        val meta = details?.meta_box
        val synopsis = stripHtml(details?.content?.rendered)
        val updatedManga = SManga.create().apply {
            url = manga.url
            if (details != null) {
                title = stripHtml(details.title.rendered)
                thumbnail_url = meta?.ero_image
                description = listOfNotNull(
                    synopsis.ifBlank { null },
                    altTitles(meta?.ero_japanese),
                    "Tipo: ${meta?.ero_type ?: "-"} · Áudio: ${meta?.ero_sub ?: "-"} · " +
                        "Duração: ${meta?.ero_durasi ?: "-"} · Ano: ${meta?.ero_tayang ?: "-"} · " +
                        "Nota: ${meta?.ero_skor ?: "-"}",
                    "—",
                    "Fonte só de listagem: toque longo no episódio → " +
                        "\"Abrir no WebView\" para assistir no site.",
                ).joinToString("\n\n")
                genre = details.class_list
                    .filter { it.startsWith("genres-") }
                    .map { it.removePrefix("genres-").split("-").joinToString(" ") { word -> word.replaceFirstChar { c -> c.uppercaseChar() } } }
                    .joinToString(", ")
                status = when (meta?.ero_status?.lowercase(Locale.ENGLISH)) {
                    "completed", "completo", "finalizado" -> SManga.COMPLETED
                    "ongoing", "em andamento" -> SManga.ONGOING
                    else -> SManga.UNKNOWN
                }
            }
        }

        val chapterList = fetchEpisodes(slug)

        return SMangaUpdate(updatedManga, chapterList)
    }

    /** Episódios do anime: categoria com o mesmo slug -> posts da categoria. */
    private suspend fun fetchEpisodes(slug: String): List<SChapter> {
        val categories = json.decodeFromString<List<WpCategoryDto>>(
            getJson("$apiUrl/categories?slug=${URLEncoder.encode(slug, "UTF-8")}"),
        )
        val categoryId = categories.firstOrNull()?.id ?: return emptyList()

        val episodes = mutableListOf<WpEpisodeDto>()
        var page = 1
        while (page <= 20) {
            val batch = json.decodeFromString<List<WpEpisodeDto>>(
                getJson(
                    "$apiUrl/posts?categories=$categoryId&per_page=100" +
                        "&orderby=date&order=asc&page=$page" +
                        "&_fields=id,date,link,title,meta_box.ero_episodebaru," +
                        "meta_box.ero_episodetitle,meta_box.ero_seri,meta_box.ero_subepisode",
                ),
            )
            episodes.addAll(batch)
            if (batch.size < 100) break
            page++
        }

        return episodes.map { episode ->
            val number = episode.meta_box?.ero_episodebaru?.toFloatOrNull()
                ?: episodeNumberFrom(episode.title.rendered)
            SChapter.create().apply {
                chapter_number = number
                name = "Episódio ${episode.meta_box?.ero_episodebaru ?: number.toInt()}" +
                    (episode.meta_box?.ero_subepisode?.let { " ($it)" } ?: "")
                // URL absoluta da página do episódio (player no site).
                url = episode.link
                date_upload = parseWpDate(episode.date)
            }
        }.sortedBy { it.chapter_number }
    }

    // ---- Páginas: sem vídeo nem imagens — fonte só de listagem ----
    // O episódio assiste-se no WebView do Komikku (ver topo do ficheiro).
    override suspend fun getPageList(chapter: SChapter): List<Page> = emptyList()

    // URLs do site (abrir no WebView / partilhar).
    override fun getMangaUrl(manga: SManga): String = baseUrl + manga.url
    override fun getChapterUrl(chapter: SChapter): String =
        if (chapter.url.startsWith("http")) chapter.url else baseUrl + chapter.url

    private fun WpAnimeDto.toSManga() = SManga.create().apply {
        title = stripHtml(this@toSManga.title.rendered)
        thumbnail_url = this@toSManga.meta_box?.ero_image
        description = listOfNotNull(
            "Tipo: ${this@toSManga.meta_box?.ero_type ?: "-"} · " +
                "Áudio: ${this@toSManga.meta_box?.ero_sub ?: "-"} · " +
                "Episódios: ${this@toSManga.meta_box?.ero_episode ?: "-"} · " +
                "Nota: ${this@toSManga.meta_box?.ero_skor ?: "-"}",
        ).joinToString("\n")
        genre = this@toSManga.class_list
            .filter { it.startsWith("genres-") }
            .map { it.removePrefix("genres-").split("-").joinToString(" ") { word -> word.replaceFirstChar { c -> c.uppercaseChar() } } }
            .joinToString(", ")
        url = "/anime/${this@toSManga.slug}/"
    }

    private fun altTitles(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        return "Títulos alternativos: $raw"
    }

    /** "Sousou no Frieren 28" -> 28f; sem número -> 0f. */
    private fun episodeNumberFrom(title: String): Float {
        val match = Regex("""\d+(?:[.,]\d+)?""").findAll(stripHtml(title)).lastOrNull()?.value
            ?.replace(',', '.')
            ?: return 0f
        return match.toFloatOrNull() ?: 0f
    }

    /** "2026-02-06T00:00:00" (hora do site, -03:00) -> millis; 0 se vazio/inválido. */
    private fun parseWpDate(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        return try {
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.ENGLISH).apply {
                timeZone = TimeZone.getTimeZone("America/Sao_Paulo")
            }.parse(raw)?.time ?: 0L
        } catch (_: Exception) {
            0L
        }
    }

    /** Tira tags HTML e descodifica entidades (títulos/sinopse do WordPress). */
    private fun stripHtml(html: String?): String {
        if (html.isNullOrBlank()) return ""
        var text = html.replace(Regex("<[^>]+>"), " ")
        text = text.replace(Regex("&#(\\d+);")) { match ->
            val code = match.groupValues[1].toIntOrNull() ?: return@replace match.value
            code.toChar().toString()
        }
        text = text.replace("&amp;", "&")
            .replace("&nbsp;", " ")
            .replace("&quot;", "\"")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
        return text.replace(Regex("\\s+"), " ").trim()
    }
}
