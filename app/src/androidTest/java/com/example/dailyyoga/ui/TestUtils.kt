package com.example.dailyyoga.ui

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithContentDescription

fun ComposeContentTestRule.onNodeWithContentDescriptionCompat(label: String): SemanticsNodeInteraction =
    onNodeWithContentDescription(label, useUnmergedTree = true)
