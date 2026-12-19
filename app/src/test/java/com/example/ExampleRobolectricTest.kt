package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("ANGELRYN", appName)
  }

  @Test
  fun `saved accounts codec stores multiple accounts without secrets`() {
    val saved = listOf(
      com.example.auth.SavedAccountEntry(
        userId = "u1",
        displayName = "Alice Rivera",
        username = "alice_ink",
        email = "a@example.com",
        securityMethod = "PIN",
        savedAtMs = 100L
      ),
      com.example.auth.SavedAccountEntry(
        userId = "u2",
        displayName = "Bob Cruz",
        username = "bob_verse",
        email = "b@example.com",
        securityMethod = "PASSWORD",
        savedAtMs = 200L,
        requireLockOnLogin = true
      )
    )
    val encoded = com.example.auth.SavedAccountsCodec.encode(saved)
    org.junit.Assert.assertFalse(encoded.contains("pinHash"))
    org.junit.Assert.assertFalse(encoded.contains("passwordHash"))
    org.junit.Assert.assertFalse(encoded.contains("pinSalt"))
    org.junit.Assert.assertFalse(encoded.contains("passwordSalt"))
    val decoded = com.example.auth.SavedAccountsCodec.decode(encoded)
    assertEquals(2, decoded.size)
    assertEquals("u2", decoded[0].userId)
    assertEquals(true, decoded[0].requireLockOnLogin)
    assertEquals("alice_ink", decoded[1].username)
    assertEquals(false, decoded[1].requireLockOnLogin)
  }
}
