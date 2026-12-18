/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.core.data

import com.accenture.test.androidtv.core.data.remote.ArchiveApi
import com.accenture.test.androidtv.core.data.remote.DocDto
import com.accenture.test.androidtv.core.data.remote.FileDto
import com.accenture.test.androidtv.core.data.remote.firstString
import com.accenture.test.androidtv.core.data.remote.strings
import com.accenture.test.androidtv.core.domain.model.StreamSource
import com.accenture.test.androidtv.core.domain.model.StreamType
import com.accenture.test.androidtv.core.domain.model.Title
import kotlinx.serialization.json.JsonElement

private val HTML_TAG = Regex("<[^>]*>")
private const val MAX_SYNOPSIS = 600
private const val MAX_GENRES = 4
private const val MAX_PROGRESSIVE_BYTES = 1_200_000_000L
private val VIDEO_FORMATS = listOf("h.264", "mpeg4")

internal fun DocDto.toTitle() = buildTitle(identifier, title, year, description, subject)

internal fun buildTitle(
    id: String,
    title: JsonElement?,
    year: JsonElement?,
    description: JsonElement?,
    subject: JsonElement?,
) = Title(
    id = id,
    name = title.firstString() ?: id,
    year = year.firstString()?.take(4)?.toIntOrNull(),
    synopsis = cleanText(description.strings().joinToString(" ")),
    genres = subject.strings()
        .flatMap { it.split(';', ',') }
        .map { it.trim().lowercase() }
        .filter { it.isNotEmpty() }
        .distinct()
        .take(MAX_GENRES),
    posterUrl = ArchiveApi.thumbnailUrl(id),
)

internal fun cleanText(raw: String): String =
    raw.replace(HTML_TAG, " ").replace(Regex("\\s+"), " ").trim().take(MAX_SYNOPSIS)

/** Elige el mp4 reproducible: `<id>.mp4` si existe, si no el más grande por debajo de 1,2 GB. */
internal fun pickPlayableFile(id: String, files: List<FileDto>): String? {
    val videos = files.filter { file ->
        file.name.endsWith(".mp4", ignoreCase = true) &&
            VIDEO_FORMATS.any { file.format.orEmpty().contains(it, ignoreCase = true) }
    }
    videos.firstOrNull { it.name.equals("$id.mp4", ignoreCase = true) }?.let { return it.name }
    return videos
        .map { it to (it.size?.toLongOrNull() ?: 0L) }
        .filter { it.second in 1..MAX_PROGRESSIVE_BYTES }
        .maxByOrNull { it.second }
        ?.first?.name
}

internal fun progressiveSource(id: String, fileName: String) =
    StreamSource(ArchiveApi.downloadUrl(id, fileName), StreamType.PROGRESSIVE)
