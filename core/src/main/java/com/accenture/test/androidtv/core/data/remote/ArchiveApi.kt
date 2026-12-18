/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.core.data.remote

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrl
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface ArchiveApi {
    @GET("advancedsearch.php")
    suspend fun search(
        @Query("q") query: String,
        @Query("fl[]") fields: List<String> = SEARCH_FIELDS,
        @Query("sort[]") sort: String? = null,
        @Query("rows") rows: Int = 20,
        @Query("output") output: String = "json",
    ): SearchResponseDto

    @GET("metadata/{id}")
    suspend fun metadata(@Path("id") id: String): MetadataResponseDto

    companion object {
        const val BASE_URL = "https://archive.org/"
        val SEARCH_FIELDS = listOf("identifier", "title", "year", "description", "subject")

        fun thumbnailUrl(id: String) =
            base().addPathSegment("services").addPathSegment("img").addPathSegment(id).build().toString()

        /** [file] puede traer carpetas (`dir/film.mp4`); cada segmento se codifica por separado. */
        fun downloadUrl(id: String, file: String) =
            base().addPathSegment("download").addPathSegment(id).addPathSegments(file).build().toString()

        private fun base() = BASE_URL.toHttpUrl().newBuilder()
    }
}

/** Internet Archive devuelve a veces un valor y a veces una lista; se normaliza con [JsonElement]. */
@Serializable
data class SearchResponseDto(val response: SearchBodyDto = SearchBodyDto())

@Serializable
data class SearchBodyDto(val docs: List<DocDto> = emptyList())

@Serializable
data class DocDto(
    val identifier: String,
    val title: JsonElement? = null,
    val year: JsonElement? = null,
    val description: JsonElement? = null,
    val subject: JsonElement? = null,
)

@Serializable
data class MetadataResponseDto(
    val files: List<FileDto> = emptyList(),
    val metadata: DocMetadataDto? = null,
)

@Serializable
data class DocMetadataDto(
    val title: JsonElement? = null,
    val year: JsonElement? = null,
    val description: JsonElement? = null,
    val subject: JsonElement? = null,
)

@Serializable
data class FileDto(
    val name: String,
    val format: String? = null,
    val size: String? = null,
)

internal fun JsonElement?.strings(): List<String> = when (this) {
    null, is JsonNull -> emptyList()
    is JsonPrimitive -> listOf(content)
    is JsonArray -> flatMap { it.strings() }
    else -> emptyList()
}

internal fun JsonElement?.firstString(): String? = strings().firstOrNull()?.takeIf { it.isNotBlank() }
