/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.core.player

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource
import com.accenture.test.androidtv.core.qoe.StreamingErrorKind

// Rangos de PlaybackException.ERROR_CODE_*: 2xxx E/S, 3xxx contenedor, 4xxx decodificador, 6xxx DRM.
// [httpStatus] solo aplica al 2004 (respuesta HTTP no exitosa): un 4xx no se arregla reintentando.
fun classifyError(errorCode: Int, httpStatus: Int? = null): StreamingErrorKind = when (errorCode) {
    1003 -> StreamingErrorKind.NETWORK
    2004 -> if (httpStatus != null && httpStatus in 400..499) StreamingErrorKind.UNAVAILABLE else StreamingErrorKind.NETWORK
    2005, 2007 -> StreamingErrorKind.UNAVAILABLE
    in 2000..2999 -> StreamingErrorKind.NETWORK
    1002, in 3000..3999 -> StreamingErrorKind.SOURCE
    in 4000..4999 -> StreamingErrorKind.DECODER
    6001 -> StreamingErrorKind.DRM_UNSUPPORTED
    6004 -> StreamingErrorKind.DRM_NETWORK
    6007 -> StreamingErrorKind.DRM_REVOKED
    in 6000..6999 -> StreamingErrorKind.DRM
    else -> StreamingErrorKind.UNKNOWN
}

/** Código HTTP de la causa del error, si la hay. */
@OptIn(UnstableApi::class)
fun httpStatusOf(error: PlaybackException): Int? =
    generateSequence(error.cause) { it.cause }.filterIsInstance<HttpDataSource.InvalidResponseCodeException>().firstOrNull()?.responseCode

/** Una pista seleccionable de audio o texto; [groupIndex] apunta al grupo dentro de `Tracks.groups`. [label] es null si la pista no trae nombre ni idioma. */
data class TrackOption(
    val type: Int,
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String?,
    val ordinal: Int,
    val selected: Boolean,
)

/** Pistas de [type] (`C.TRACK_TYPE_AUDIO` o `C.TRACK_TYPE_TEXT`) que el reproductor puede reproducir. */
fun trackOptions(tracks: Tracks, type: Int): List<TrackOption> {
    val options = mutableListOf<TrackOption>()
    tracks.groups.forEachIndexed { groupIndex, group ->
        if (group.type != type) return@forEachIndexed
        for (trackIndex in 0 until group.length) {
            if (!group.isTrackSupported(trackIndex)) continue
            val format = group.getTrackFormat(trackIndex)
            val label = format.label ?: format.language?.takeIf { it != C.LANGUAGE_UNDETERMINED }
            options += TrackOption(type, groupIndex, trackIndex, label, options.size + 1, group.isTrackSelected(trackIndex))
        }
    }
    return options
}
