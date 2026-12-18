/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.mobile

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.accenture.test.androidtv.core.domain.model.Title
import com.accenture.test.androidtv.core.presentation.search.SearchUiState
import com.accenture.test.androidtv.mobile.ui.search.SearchContent
import com.accenture.test.androidtv.mobile.ui.theme.AccentureTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SearchContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun resultCardExposesNameAndYearAndOpensDetail() {
        var opened: String? = null
        composeRule.setContent {
            AccentureTheme {
                SearchContent(
                    query = "night",
                    state = SearchUiState.Results(listOf(Title("one", "Night Walk", 1944))),
                    onQueryChange = {},
                    onRetry = {},
                    onOpenDetail = { opened = it },
                )
            }
        }
        composeRule.onNodeWithContentDescription("Night Walk, 1944").assertIsDisplayed().performClick()
        assertEquals("one", opened)
    }

    @Test
    fun errorStateOffersRetry() {
        var retried = false
        composeRule.setContent {
            AccentureTheme {
                SearchContent("x", SearchUiState.Error, onQueryChange = {}, onRetry = { retried = true }, onOpenDetail = {})
            }
        }
        composeRule.onNodeWithText("Reintentar").performClick()
        assertEquals(true, retried)
    }
}
