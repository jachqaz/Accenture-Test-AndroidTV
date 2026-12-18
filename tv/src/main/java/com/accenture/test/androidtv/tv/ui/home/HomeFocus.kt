/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.tv.ui.home

import com.accenture.test.androidtv.core.domain.model.Rail

/** Posición de la tarjeta a enfocar: fila (`railId`) y título (`titleId`). */
data class FocusTarget(val railId: String, val titleId: String) {
    val key: String get() = "$railId$SEPARATOR$titleId"

    companion object {
        private const val SEPARATOR = ':'

        fun parse(key: String?): FocusTarget? {
            val index = key?.indexOf(SEPARATOR) ?: return null
            if (index <= 0 || index == key.lastIndex) return null
            return FocusTarget(key.substring(0, index), key.substring(index + 1))
        }
    }
}

/** Dónde está el objetivo en la lista: índice del item de la columna y del título en su fila. */
data class FocusLocation(val target: FocusTarget, val listIndex: Int, val titleIndex: Int)

/**
 * Busca [target] en [rails]. Si la fila ya no existe (o ya no tiene el título), usa la primera fila
 * que lo contenga; si ningún riel lo tiene devuelve null. [leadingItems] cuenta los items previos a los rieles.
 */
fun resolveFocusLocation(target: FocusTarget?, rails: List<Rail>, leadingItems: Int): FocusLocation? {
    if (target == null) return null
    val exact = rails.indexOfFirst { it.id == target.railId && it.titles.any { title -> title.id == target.titleId } }
    val railIndex = if (exact >= 0) exact else rails.indexOfFirst { rail -> rail.titles.any { it.id == target.titleId } }
    if (railIndex < 0) return null
    val rail = rails[railIndex]
    return FocusLocation(
        target = FocusTarget(rail.id, target.titleId),
        listIndex = leadingItems + railIndex,
        titleIndex = rail.titles.indexOfFirst { it.id == target.titleId },
    )
}
