/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.tv

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.accenture.test.androidtv.core.domain.model.Title
import com.accenture.test.androidtv.tv.ui.components.MessageState
import com.accenture.test.androidtv.tv.ui.components.TitleCard
import com.accenture.test.androidtv.tv.ui.theme.AccentureTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TitleCardTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun cardExposesNameAndYearToAccessibilityAndHandlesClick() {
        var clicked = false
        composeRule.setContent {
            AccentureTheme {
                TitleCard(Title("one", "Night Walk", 1944), onClick = { clicked = true })
            }
        }
        composeRule.onNodeWithContentDescription("Night Walk, 1944").assertIsDisplayed().performClick()
        assertTrue(clicked)
    }

    @Test
    fun errorStateFocusesTheRetryAction() {
        composeRule.setContent {
            AccentureTheme {
                MessageState("Sin conexión", actionLabel = "Reintentar", onAction = {})
            }
        }
        composeRule.onNodeWithText("Reintentar").assertIsFocused()
    }
}
