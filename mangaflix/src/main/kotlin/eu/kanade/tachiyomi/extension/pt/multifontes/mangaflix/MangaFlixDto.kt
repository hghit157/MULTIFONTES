// MangaFlix — DTOs da API oficial do site (https://api.mangaflix.net/v1).
// Campos observados ao vivo em 13/12/2026 nas respostas reais da API
// (browse, latest-releases, search, mangas/{id}, chapters/{id}, genres).
// `ignoreUnknownKeys = true` no Json da fonte: a API devolve campos extra
// (ex.: "chapters" dentro de latest-releases, "__v", "created_at") que
// não interessam aqui. Adaptado do DTO da extensão oficial Keiyoushi
// (mesma API, mesmos nomes de campo).
// (13/12/2026, v1.6.5) Extensão de UMA SÓ fonte — modelo das extensões
// oficiais: a classe da fonte é o ponto de entrada (ver AndroidManifest.xml),
// sem factory. Antes fazia parte do MultiFontes (3 fontes numa APK só);
// o código da fonte não mudou, só o package e este cabeçalho.
package eu.kanade.tachiyomi.extension.pt.multifontes.mangaflix

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
class BrowseResponseDto(
    val data: List<BrowseSectionDto> = emptyList(),
)

@Serializable
class BrowseSectionDto(
    val key: String,
    val items: JsonElement? = null,
)

@Serializable
class LatestResponseDto(
    val data: List<MangaDto> = emptyList(),
)

@Serializable
class SearchResponseDto(
    val data: SearchDataDto,
)

@Serializable
class SearchDataDto(
    val works: List<SearchMangaDto> = emptyList(),
)

@Serializable
class GenreResponseDto(
    val data: List<MangaDto> = emptyList(),
    val metadata: MetadataDto? = null,
)

@Serializable
class GenreListResponseDto(
    val data: List<GenreItemDto> = emptyList(),
)

@Serializable
class GenreItemDto(
    val _id: String,
    val name: String,
)

@Serializable
class MetadataDto(
    val total: Int = 0,
    val items: Int = 0,
)

@Serializable
class MangaDto(
    val _id: String,
    val name: String,
    val description: String? = null,
    val poster: PosterDto? = null,
    val genres: List<GenreDto> = emptyList(),
)

@Serializable
class SearchMangaDto(
    val _id: String,
    val name: String,
    val description: String? = null,
    val poster: PosterDto? = null,
    val genres: List<String> = emptyList(),
)

@Serializable
class MangaDetailsResponseDto(
    val data: MangaDetailsDto,
)

@Serializable
class MangaDetailsDto(
    val _id: String,
    val name: String,
    val description: String? = null,
    val poster: PosterDto? = null,
    val genres: List<GenreDto> = emptyList(),
    val chapters: List<ChapterDto> = emptyList(),
)

@Serializable
class ChapterDto(
    val _id: String,
    val name: String? = "",
    val number: String = "",
    val iso_date: String? = null,
    val owners: List<OwnerDto> = emptyList(),
)

@Serializable
class ChapterDetailsResponseDto(
    val data: ChapterDetailsDto,
)

@Serializable
class ChapterDetailsDto(
    val images: List<ImageDto> = emptyList(),
)

@Serializable
class ImageDto(
    val default_url: String,
    val order: Int = 0,
)

@Serializable
class OwnerDto(
    val name: String,
)

@Serializable
class PosterDto(
    val default_url: String? = null,
)

@Serializable
class GenreDto(
    val name: String,
)
