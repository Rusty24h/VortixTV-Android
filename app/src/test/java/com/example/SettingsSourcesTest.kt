package com.example

import android.content.Context
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.ProviderEntity
import com.example.data.model.ProviderType
import com.example.data.model.UserProfileEntity
import com.example.i18n.LocalVortixI18n
import com.example.i18n.VortixI18n
import com.example.ui.screens.sourcesSection
import com.example.ui.theme.VortixTVTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h720dp-xhdpi")
class SettingsSourcesTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun compactRtlPlaylistHidesDeviceDetailsAndRequiresConfirmation() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        VortixI18n.init(context, "ar")
        val language = VortixI18n.state.value
        val playlist = ProviderEntity(
            id = 27, name = "Morning news and international channels", type = ProviderType.STALKER,
            url = "https://example.invalid", macAddress = "device-test-marker",
            accountStatus = "Active", channelCount = 12345, expiryDate = "2030-12-31"
        )
        var removed = 0
        compose.setContent {
            VortixTVTheme(uiFontScale = 1.25f) {
                CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    LocalVortixI18n provides language
                ) {
                    LazyColumn {
                        sourcesSection(
                            activeProfile = UserProfileEntity(id = 1, name = "Main", avatarColorHex = 0L),
                            providers = listOf(playlist),
                            onOpenProfileSwitcher = {}, onAddSource = {}, onOpenQrSetup = {},
                            onEditProvider = {}, onResyncProvider = {}, onDeleteProvider = { removed++ }
                        )
                    }
                }
            }
        }
        compose.onNodeWithTag("settings_add_source").assertIsDisplayed()
        compose.onNodeWithText(playlist.macAddress, substring = true).assertDoesNotExist()
        compose.onNodeWithTag("delete_provider_27").performScrollTo().performClick()
        compose.onNodeWithTag("cancel_remove_playlist").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(0, removed) }
        compose.onNodeWithTag("delete_provider_27").performClick()
        compose.onNodeWithTag("confirm_remove_playlist").performClick()
        compose.runOnIdle { assertEquals(1, removed) }
    }
}
