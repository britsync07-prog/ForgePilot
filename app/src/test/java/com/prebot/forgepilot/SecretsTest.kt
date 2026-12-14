package com.prebot.forgepilot

import android.content.Context
import com.prebot.forgepilot.data.Prefs
import com.prebot.forgepilot.data.SecretBox
import com.prebot.forgepilot.data.Secrets
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class SecretsTest {
    private val ctx: Context = RuntimeEnvironment.getApplication()
    private val fake = object : SecretBox {
        override fun seal(plain: String) = "sealed:${plain.reversed()}"
        override fun open(sealed: String) = sealed.removePrefix("sealed:").reversed()
    }

    @Before fun setUp() {
        ctx.getSharedPreferences("oc", Context.MODE_PRIVATE).edit().clear().commit()
        ctx.getSharedPreferences("oc_secrets", Context.MODE_PRIVATE).edit().clear().commit()
        Secrets.box = fake
    }

    @After fun tearDown() {
        Secrets.box = com.prebot.forgepilot.data.KeystoreBox
    }

    @Test fun roundTripAndRemove() {
        Secrets.put(ctx, "key", "value")
        assertEquals("value", Secrets.get(ctx, "key"))
        Secrets.remove(ctx, "key")
        assertNull(Secrets.get(ctx, "key"))
    }

    @Test fun fakeBoxDoesNotStorePlaintext() {
        Secrets.put(ctx, "key", "sensitive-value")
        ctx.getSharedPreferences("oc_secrets", Context.MODE_PRIVATE).edit().commit()
        val xml = File(ctx.applicationInfo.dataDir, "shared_prefs/oc_secrets.xml").readText()
        assertFalse(xml.contains("sensitive-value"))
    }

    @Test fun plainFallback() {
        Secrets.box = object : SecretBox {
            override fun seal(plain: String): String = error("keystore unavailable")
            override fun open(sealed: String): String? = error("not used")
        }
        Secrets.put(ctx, "key", "value")
        assertEquals("value", Secrets.get(ctx, "key"))
    }

    @Test fun legacyMigration() {
        ctx.getSharedPreferences("oc", Context.MODE_PRIVATE).edit().putString("phone_token", "legacy-token").commit()
        assertEquals("legacy-token", Prefs(ctx).phoneToken)
        ctx.getSharedPreferences("oc_secrets", Context.MODE_PRIVATE).edit().commit()
        assertNull(ctx.getSharedPreferences("oc", Context.MODE_PRIVATE).getString("phone_token", null))
        assertNotNull(ctx.getSharedPreferences("oc_secrets", Context.MODE_PRIVATE).getString("phone_token", null))
        assertEquals("legacy-token", Secrets.get(ctx, "phone_token"))
        assertEquals("legacy-token", Prefs(ctx).phoneToken)
    }
}
