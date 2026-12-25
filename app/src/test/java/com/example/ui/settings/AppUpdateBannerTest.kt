package com.example.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import com.example.ui.components.UpdateBannerLayout
import org.junit.Assert.assertTrue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.ui.components.AppUpdateBanner
import com.example.ui.localization.ProvideLocalizedStrings
import com.example.ui.theme.IkhfaTheme
import com.example.update.AppUpdateUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class AppUpdateBannerTest {

    @get:Rule
    val rule = createComposeRule()

    private var state by mutableStateOf<AppUpdateUiState>(AppUpdateUiState.Idle)
    private var dismissed by mutableStateOf(false)
    private val calls = mutableListOf<String>()

    private fun show() = rule.setContent {
        IkhfaTheme {
            ProvideLocalizedStrings(AppLanguage.ENGLISH) {
                AppUpdateBanner(
                    state = state,
                    dismissed = dismissed,
                    onStartUpdate = { calls += "start" },
                    onCompleteUpdate = { calls += "complete" },
                    onDismiss = { calls += "dismiss" }
                )
            }
        }
    }

    private fun set(next: AppUpdateUiState) {
        state = next
        rule.waitForIdle()
    }

    @Test
    fun theBarIsSlimAtNormalText() {
        show()
        listOf(
            AppUpdateUiState.UpdateAvailable(9, true, null, availableVersionName = "2.0"),
            AppUpdateUiState.Downloading(5L, 10L),
            AppUpdateUiState.DownloadedReadyToInstall,
            AppUpdateUiState.Installing
        ).forEach {
            set(it)
            val box = rule.onNodeWithTag("in_app_update_banner").getUnclippedBoundsInRoot()
            assertTrue("$it is ${box.bottom - box.top} tall", box.bottom - box.top <= 56.dp)
        }
    }

    @Test
    fun theScreenEndsAboveTheBar() {
        rule.setContent {
            IkhfaTheme {
                ProvideLocalizedStrings(AppLanguage.ENGLISH) {
                    UpdateBannerLayout(
                        modifier = Modifier.fillMaxSize(),
                        banner = { AppUpdateBanner(state, dismissed, {}, {}, {}) }
                    ) { Box(Modifier.fillMaxSize().testTag("screen")) }
                }
            }
        }
        fun bottom() = rule.onNodeWithTag("screen").getUnclippedBoundsInRoot().bottom
        val full = bottom()

        set(AppUpdateUiState.DownloadedReadyToInstall)
        val banner = rule.onNodeWithTag("in_app_update_banner").getUnclippedBoundsInRoot()
        assertTrue("screen ends at ${bottom()}, bar starts at ${banner.top}", bottom() <= banner.top)

        dismissed = true
        rule.waitForIdle()
        assertEquals(full, bottom())
    }

    @Test
    fun fourStatesShowWithTheirActions() {
        show()
        listOf(AppUpdateUiState.Idle, AppUpdateUiState.Checking, AppUpdateUiState.Error("x")).forEach {
            set(it)
            rule.onNodeWithTag("in_app_update_banner").assertDoesNotExist()
        }

        set(AppUpdateUiState.UpdateAvailable(9, true, null, availableVersionName = "2.0"))
        rule.onNodeWithText("Update available (v2.0)").assertIsDisplayed()
        rule.onNodeWithTag("update_banner_dismiss_btn").assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)
        rule.onNodeWithTag("update_banner_start_btn").performClick()
        rule.onNodeWithTag("update_banner_dismiss_btn").performClick()
        assertEquals(listOf("start", "dismiss"), calls)

        set(AppUpdateUiState.Downloading(5L, 10L))
        rule.onNodeWithText("Downloading update… 50%").assertIsDisplayed()
        rule.onNodeWithTag("update_banner_start_btn").assertDoesNotExist()

        calls.clear()
        set(AppUpdateUiState.DownloadedReadyToInstall)
        rule.onNodeWithText("Update ready to install").assertIsDisplayed()
        rule.onNodeWithTag("update_banner_install_btn").performClick()
        assertEquals(listOf("complete"), calls)

        set(AppUpdateUiState.Installing)
        rule.onNodeWithText("Installing update…").assertIsDisplayed()
        rule.onNodeWithTag("update_banner_install_btn").assertDoesNotExist()

        dismissed = true
        rule.waitForIdle()
        rule.onNodeWithTag("in_app_update_banner").assertDoesNotExist()
    }
}
