package com.example.kingdom

import android.content.Context
import androidx.test.core.app.ApplicationProvider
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
    fun generatedGoogleWebClientIdIsResolvedWhenConfigured() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val clientId = resolveGoogleWebClientId(context)
        assertTrue(
            "Expected Google Services plugin to generate default_web_client_id from app/google-services.json",
            !clientId.isNullOrBlank(),
        )
        assertFalse(clientId!!.contains("YOUR_"))
        assertTrue(clientId.endsWith(".apps.googleusercontent.com"))
    }
}
