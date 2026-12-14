// Manhastro — DTOs da API própria do site (https://api.manhastro.net).
// Campos observados ao vivo em 13/12/2026 nas respostas reais da API
// (rank/mensal/all, lancamentos/all, dados, dados/{id}, paginas/{id}).
// `ignoreUnknownKeys = true` no Json da fonte: a API devolve campos extra
// (ex.: "views", "views_mes", "post_date", "ultimo_capitulo", "cid_schema_version",
// "cids") que não interessam aqui.
// (13/12/2026, v1.6.5) Extensão de UMA SÓ fonte — modelo das extensões
// oficiais: a classe da fonte é o ponto de entrada (ver AndroidManifest.xml),
// sem factory. Antes fazia parte do MultiFontes (3 fontes numa APK só);
// o código da fonte não mudou, só o package e este cabeçalho.
package eu.kanade.tachiyomi.extension.pt.multifontes.manhastro

import kotlinx.serialization.Serializable

@Serializable
class ManhastroCatalogResponseDto(
    val success: Boolean = false,
    val data: List<ManhastroMangaDto> = emptyList(),
    val meta: ManhastroMetaDto? = null,
)

@Serializable
class ManhastroMetaDto(
    val current_page: Int = 1,
    val last_page: Int = 1,
    val has_more: Boolean = false,
    val total: Int = 0,
)

@Serializable
class ManhastroMangaDto(
    val manga_id: Int,
    val titulo: String = "",
    val titulo_brasil: String? = null,
    val descricao: String? = null,
    val descricao_brasil: String? = null,
    val imagem: String? = null,
    val capa: String? = null,
    val generos: List<String> = emptyList(),
    val status: String? = null,
    val qnt_capitulo: Int? = null,
    val scan_atual: String? = null,
    val adulta: Boolean = false,
)

@Serializable
class ManhastroChaptersResponseDto(
    val success: Boolean = false,
    val data: List<ManhastroChapterDto> = emptyList(),
)

@Serializable
class ManhastroChapterDto(
    val capitulo_id: Int,
    val capitulo_nome: String = "",
    val capitulo_data: String? = null,
)

@Serializable
class ManhastroPagesResponseDto(
    val success: Boolean = false,
    val data: ManhastroPagesDataDto? = null,
)

@Serializable
class ManhastroPagesDataDto(
    val text: Boolean = false,
    val chapter: ManhastroChapterPagesDto? = null,
)

@Serializable
class ManhastroChapterPagesDto(
    val baseUrl: String = "",
    val hash: String = "",
    val data: List<String> = emptyList(),
)
