/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.core.data.local

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import com.accenture.test.androidtv.core.domain.model.WatchProgress
import com.accenture.test.androidtv.core.domain.repository.WatchProgressStore
import com.accenture.test.androidtv.core.qoe.QoeReport
import com.accenture.test.androidtv.core.qoe.QoeReporter

/** Guarda `posición|duración|fecha` por título en SharedPreferences. */
class SharedPrefsWatchProgressStore(context: Context) : WatchProgressStore {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    override fun get(titleId: String): WatchProgress? = parseWatchProgress(titleId, prefs.getString(KEY_PREFIX + titleId, null))

    override fun save(progress: WatchProgress) {
        val value = "${progress.positionMs}|${progress.durationMs}|${progress.updatedAtMs}"
        prefs.edit { putString(KEY_PREFIX + progress.titleId, value) }
    }

    override fun recent(limit: Int): List<WatchProgress> =
        prefs.all.mapNotNull { (key, value) ->
            if (key.startsWith(KEY_PREFIX)) parseWatchProgress(key.removePrefix(KEY_PREFIX), value as? String) else null
        }.sortedByDescending { it.updatedAtMs }.take(limit)

    private companion object {
        const val PREFS = "watch_progress"
        const val KEY_PREFIX = "p_"
    }
}

/** Formato `posición|duración|fecha`; devuelve null si falta o está dañado. */
internal fun parseWatchProgress(id: String, raw: String?): WatchProgress? {
    val parts = raw?.split('|') ?: return null
    if (parts.size != 3) return null
    val values = parts.map { it.toLongOrNull() ?: return null }
    return WatchProgress(id, values[0], values[1], values[2])
}

class LogQoeReporter : QoeReporter {
    override fun report(report: QoeReport) {
        Log.i("QoE", report.toString())
    }
}
