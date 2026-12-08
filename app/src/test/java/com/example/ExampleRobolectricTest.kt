package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.ui.MainUiState
import com.example.ui.theme.SPenRadialTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `app name matches S Pen Radial`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("S Pen Radial", appName)
    }

    @Test
    fun `companion UI renders preview button and invokes callback`() {
        var previewTriggered = false
        composeRule.setContent {
            SPenRadialTheme {
                SPenRadialCompanionApp(
                    uiState = MainUiState(isLoadingApps = false),
                    onEnableAccessibility = {},
                    onEnableBrightness = {},
                    onRequestBatteryExemption = {},
                    onCopyAdbCommand = {},
                    onVerifyLogcatReader = {},
                    onPreviewRadial = { previewTriggered = true },
                    onDismissInAppPreview = {},
                    onInAppPreviewSector = {},
                    onTripleWindowChange = {},
                    onSearchQueryChange = {},
                    onToggleFavoriteApp = {},
                    onSplitDefaultChange = {},
                    onRestartLogcat = {},
                    onCopyDebugEvents = {},
                    onClearDebugEvents = {},
                    onRadiusChange = {},
                    onOpacityChange = {},
                    onHapticChange = {},
                )
            }
        }

        composeRule.onNodeWithTag("hero_preview_radial_button").assertIsDisplayed().performClick()
        assertEquals(true, previewTriggered)
    }
}
