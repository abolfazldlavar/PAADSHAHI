package com.example.kingdom

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.kingdom.online.isFirebaseOnlineConfigured
import com.example.kingdom.online.resolveGoogleWebClientId
import com.example.kingdom.online.resolveStringResourceByName
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OnlineAuthConfigTest {

    @Test
    fun missingStringResourceReturnsNullWithoutThrowing() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertNull(resolveStringResourceByName(context, "non_existent_oauth_client_id"))
    }

    @Test
    fun googleWebClientConfigurationSupportsConfiguredAndOfflineBuilds() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val clientId = resolveGoogleWebClientId(context)

        if (clientId.isNullOrBlank()) {
            // A missing google-services.json is an explicitly supported build configuration.
            // In that case online sign-in must remain unavailable without affecting offline play.
            assertFalse(
                "Firebase online authentication must be disabled when no Web Client ID is generated",
                isFirebaseOnlineConfigured(context),
            )
            return
        }

        // When google-services.json is supplied, the Google Services plugin must generate
        // a real Web OAuth client ID rather than a placeholder.
        assertFalse("Generated Web Client ID must not be a placeholder", clientId.contains("YOUR_"))
        assertTrue(
            "Generated Web Client ID must use the Google OAuth client ID suffix",
            clientId.endsWith(".apps.googleusercontent.com"),
        )
    }
}
