package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.TjkDemoFixtures
import com.example.ui.screens.LobbyScreen
import com.example.ui.theme.DerbiArenaTheme
import com.example.viewmodel.DerbiUiState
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
    fun `app name matches Derbi Arena`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Derbi Arena", appName)
    }

    @Test
    fun `lobby screen renders profile card and enters racing in demo mode`() {
        val demoHips = TjkDemoFixtures.buildDemoProgram("2026-12-02")
        var entered = false

        composeRule.setContent {
            DerbiArenaTheme {
                LobbyScreen(
                    state = DerbiUiState(
                        programDateIso = "2026-12-02",
                        hippodromes = demoHips,
                        programProvenance = demoHips.first().provenance
                    ),
                    isMuted = false,
                    onToggleMute = {},
                    onVolumeChange = {},
                    onSetLobbyPreview = { _, _, _ -> },
                    onShowcaseHop = {},
                    onShiftDate = {},
                    onRefreshProgram = {},
                    onActivateDemo = {},
                    onEnterRacing = { entered = true },
                    onOpenCareer = {},
                    onOpenSettings = {},
                    onSelectHippodromeDirect = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_card").assertIsDisplayed()
        composeRule.onNodeWithTag("enter_race_button").assertIsDisplayed().performClick()
        assertEquals(true, entered)
    }
}
