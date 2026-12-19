package com.example

import com.example.data.APP_SHARE_URL
import com.example.data.Conversation
import com.example.data.DirectMessage
import com.example.data.FriendRequest
import com.example.data.FriendStatus
import com.example.data.LiveChatMessage
import com.example.data.LiveGiftType
import com.example.data.LiveRoom
import com.example.data.LiveRoomStatus
import com.example.data.LiveRoomType
import com.example.data.NotificationType
import com.example.data.PostType
import com.example.data.UserProfile
import com.example.data.birthdayDisplayLabel
import com.example.data.displayTitle
import com.example.data.effectiveDurationSec
import com.example.data.formatMmSs
import com.example.data.canUserView
import com.example.data.category
import com.example.data.isActiveNow
import com.example.data.isBirthdayToday
import com.example.data.isCurrentlyOnline
import com.example.data.isMemoryFromPastYear
import com.example.data.memberDisplayName
import com.example.data.memoryYearsAgo
import com.example.data.shortChatDisplayName
import org.junit.Assert.*
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun friendsMessengerAndShareConfiguration_areValid() {
    assertTrue(APP_SHARE_URL.startsWith("https://"))
    assertEquals(4, FriendStatus.entries.size)
    assertEquals(NotificationType.FRIEND_REQUEST, NotificationType.fromRaw("FRIEND_REQUEST"))
    assertEquals(NotificationType.FRIEND_ACCEPT, NotificationType.fromRaw("FRIEND_ACCEPT"))
    assertEquals(NotificationType.MESSAGE, NotificationType.fromRaw("MESSAGE"))

    val conv = Conversation(
      id = "c1",
      participantIds = listOf("u1", "u2"),
      unreadBy = listOf("u2"),
      typingBy = listOf("u1")
    )
    assertTrue("u2" in conv.unreadBy)
    assertTrue("u1" in conv.typingBy)

    val msg = DirectMessage(
      id = "m1",
      conversationId = "c1",
      senderId = "u1",
      text = "Check out this poem",
      sharedPostId = "p1",
      sharedPostTitle = "Tahanan"
    )
    assertEquals("Tahanan", msg.sharedPostTitle)

    val req = FriendRequest(id = "u1_to_u2", fromUserId = "u1", toUserId = "u2", status = "PENDING")
    assertEquals("PENDING", req.status)

    val onlineWriter = UserProfile(userId = "u1", online = true)
    assertTrue(onlineWriter.isCurrentlyOnline())
  }

  @Test
  fun reelsDurationAndLivePkBattleModels_areValid() {
    assertEquals("00:00", 0L.formatMmSs())
    assertEquals("00:45", 45L.formatMmSs())
    assertEquals("01:05", 65L.formatMmSs())
    assertEquals("05:00", 300L.formatMmSs())
    assertEquals(PostType.VIDEO, PostType.fromRaw("VIDEO"))

    assertEquals(LiveRoomType.PK_BATTLE, LiveRoomType.fromRaw("PK_BATTLE"))
    assertEquals(LiveRoomStatus.WAITING_OPPONENT, LiveRoomStatus.fromRaw("WAITING_OPPONENT"))
    assertEquals(100L, LiveGiftType.MAKATA_CROWN.points)

    val room = LiveRoom(
      id = "live_1",
      title = "Balagtasan Live",
      roomType = LiveRoomType.PK_BATTLE.name,
      status = LiveRoomStatus.LIVE.name,
      hostId = "h1",
      hostScore = 55L,
      opponentId = "o1",
      opponentScore = 40L,
      roundDurationSec = 120L
    )
    assertEquals(120L, room.roundDurationSec)
    assertEquals("02:00", room.roundDurationSec.formatMmSs())

    val chat = LiveChatMessage(
      id = "lm1",
      roomId = "live_1",
      senderId = "u3",
      messageType = "GIFT",
      targetSide = "HOST",
      text = "Sent Golden Quill"
    )
    assertEquals("HOST", chat.targetSide)
  }

  @Test
  fun chatNicknamesShortNames_andHelloPoetryResources_areValid() {
    assertEquals("Jayson Angeles", "Jayson Angeles • Founder".shortChatDisplayName())
    assertEquals("Jayson Angeles", "Jayson Angeles Extra Long Name".shortChatDisplayName())
    val conv = Conversation(
      id = "c_nick",
      participantIds = listOf("u1", "u2"),
      participantNames = mapOf("u1" to "Jayson Angeles Official", "u2" to "Maria Clara Santos"),
      memberNicknames = mapOf("u2" to "Claring")
    )
    assertEquals("Jayson Angeles", conv.memberDisplayName("u1"))
    assertEquals("Claring", conv.memberDisplayName("u2"))
    assertEquals("Claring", conv.displayTitle("u1"))

    assertTrue(com.example.data.POETRY_WEB_RESOURCES.isNotEmpty())
    assertTrue(
      com.example.data.POETRY_WEB_RESOURCES.all {
        it.websiteName == "Hello Poetry" && it.sourceUrl.startsWith("https://hellopoetry.com/")
      }
    )
  }

  @Test
  fun philippineCalendarSeasonalThemes_andBirthdayPrivacy_areValid() {
    val manilaTz = com.example.data.MANILA_TIME_ZONE
    fun manilaMillis(year: Int, month: Int, day: Int): Long {
      val cal = java.util.Calendar.getInstance(manilaTz)
      cal.set(year, month - 1, day, 12, 0, 0)
      cal.set(java.util.Calendar.MILLISECOND, 0)
      return cal.timeInMillis
    }

    // Easter Sunday 2026 is April 5, 2026
    val easter2026 = com.example.data.computeEasterSunday(2026)
    assertEquals(2026, easter2026.year)
    assertEquals(4, easter2026.month)
    assertEquals(5, easter2026.day)

    // National Heroes Day 2026 (last Monday of August) is August 31, 2026
    val heroes2026 = com.example.data.computeLastMondayOfAugust(2026)
    assertEquals(8, heroes2026.month)
    assertEquals(31, heroes2026.day)

    // Automatic seasonal resolution by date (Asia/Manila)
    assertEquals(
      com.example.data.SeasonalThemeKey.NEW_YEAR,
      com.example.data.resolveActiveSeasonalCelebration(manilaMillis(2026, 1, 1))?.themeKey
    )
    assertEquals(
      com.example.data.SeasonalThemeKey.VALENTINE,
      com.example.data.resolveActiveSeasonalCelebration(manilaMillis(2026, 2, 14))?.themeKey
    )
    assertEquals(
      com.example.data.SeasonalThemeKey.LABOR,
      com.example.data.resolveActiveSeasonalCelebration(manilaMillis(2026, 5, 1))?.themeKey
    )
    assertEquals(
      com.example.data.SeasonalThemeKey.INDEPENDENCE,
      com.example.data.resolveActiveSeasonalCelebration(manilaMillis(2026, 6, 12))?.themeKey
    )
    assertEquals(
      com.example.data.SeasonalThemeKey.HALLOWEEN,
      com.example.data.resolveActiveSeasonalCelebration(manilaMillis(2026, 10, 31))?.themeKey
    )
    assertEquals(
      com.example.data.SeasonalThemeKey.BONIFACIO,
      com.example.data.resolveActiveSeasonalCelebration(manilaMillis(2026, 11, 30))?.themeKey
    )
    // December defaults to Christmas lights & snow
    assertEquals(
      com.example.data.SeasonalThemeKey.CHRISTMAS,
      com.example.data.resolveActiveSeasonalCelebration(manilaMillis(2026, 12, 18))?.themeKey
    )
    // Rizal Day overrides whole-month Christmas theme on Dec 30
    assertEquals(
      com.example.data.SeasonalThemeKey.RIZAL,
      com.example.data.resolveActiveSeasonalCelebration(manilaMillis(2026, 12, 30))?.themeKey
    )

    // Normal non-holiday day has null celebration
    assertNull(com.example.data.resolveActiveSeasonalCelebration(manilaMillis(2026, 3, 15)))

    // Founder custom event overrides normal day
    val customEvent = com.example.data.SeasonalEvent(
      id = "ev_poets_day",
      title = "ANGELRYN Poets Day",
      eventType = "CELEBRATION",
      animationKey = com.example.data.SeasonalThemeKey.FESTIVE.name,
      dateMonth = 3L,
      dateDay = 15L,
      dateYear = 0L,
      greetingMessage = "Celebrate poetry!",
      active = true,
      showBanner = true
    )
    val customResolved = com.example.data.resolveActiveSeasonalCelebration(
      nowMillis = manilaMillis(2026, 3, 15),
      founderEvents = listOf(customEvent)
    )
    assertEquals("ANGELRYN Poets Day", customResolved?.title)
    assertEquals(com.example.data.SeasonalThemeKey.FESTIVE, customResolved?.themeKey)

    // Founder disable override turns off a holiday animation
    val disableXmas = com.example.data.SeasonalEvent(
      id = "ov_xmas",
      title = "Pause Christmas",
      eventType = "OVERRIDE",
      animationKey = "NONE",
      dateMonth = 12L,
      dateDay = 18L,
      dateYear = 2026L,
      active = false,
      showBanner = false
    )
    assertNull(
      com.example.data.resolveActiveSeasonalCelebration(
        nowMillis = manilaMillis(2026, 12, 18),
        founderEvents = listOf(disableXmas)
      )
    )

    // Birthday checks & privacy default (birth year hidden unless showBirthYear = true)
    val writer = UserProfile(
      userId = "u_bday",
      displayName = "Elena",
      birthMonth = 7L,
      birthDay = 20L,
      showBirthYear = false,
      publicBirthYear = 0L
    )
    assertTrue(writer.isBirthdayToday(manilaMillis(2026, 7, 20)))
    assertFalse(writer.isBirthdayToday(manilaMillis(2026, 7, 21)))
    assertEquals("July 20", writer.birthdayDisplayLabel())
    assertEquals(
      com.example.data.SeasonalThemeKey.BIRTHDAY,
      com.example.data.resolveActiveSeasonalCelebration(manilaMillis(2026, 7, 20), currentUser = writer)?.themeKey
    )
    assertEquals(NotificationType.BIRTHDAY, NotificationType.fromRaw("BIRTHDAY"))
  }

  @Test
  fun socialPlusModels_storiesAnalyticsMemoriesCollabAndCategories_areValid() {
    val now = 1_766_100_000_000L
    val activeStory = com.example.data.StoryItem(
      id = "st1",
      authorId = "author",
      visibility = "CLOSE_FRIENDS",
      allowedViewerIds = listOf("friend_a"),
      expiresAtMs = now + 3_600_000L
    )
    assertTrue(activeStory.isActiveNow(now))
    assertTrue(activeStory.canUserView("author", emptySet()))
    assertTrue(activeStory.canUserView("friend_a", emptySet()))
    assertFalse(activeStory.canUserView("stranger", setOf("author")))

    val expiredStory = activeStory.copy(expiresAtMs = now - 1000L)
    assertFalse(expiredStory.isActiveNow(now))

    assertEquals(com.example.data.NotificationCategory.EVENTS, NotificationType.EVENT.category())
    assertEquals(com.example.data.NotificationCategory.CHALLENGES, NotificationType.WEEKLY_AWARD.category())
    assertEquals(com.example.data.NotificationCategory.COMMUNITIES, NotificationType.COMMUNITY.category())
    assertEquals(com.example.data.NotificationCategory.SOCIAL, NotificationType.VOICE.category())
    assertEquals(com.example.data.NotificationCategory.SOCIAL, NotificationType.COLLAB.category())
    assertEquals(com.example.data.NotificationCategory.SOCIAL, NotificationType.STORY.category())

    val encoded = com.example.data.encodeContribution("u1", "Jayson", "Mga salitang hindi malilimutan")
    val decoded = com.example.data.decodeContribution(encoded)
    assertEquals("u1", decoded.userId)
    assertEquals("Jayson", decoded.authorName)
    assertEquals("Mga salitang hindi malilimutan", decoded.text)

    val manilaTz = com.example.data.MANILA_TIME_ZONE
    val cal2024 = java.util.Calendar.getInstance(manilaTz).apply {
      set(2024, 11, 18, 10, 0, 0)
      set(java.util.Calendar.MILLISECOND, 0)
    }
    val cal2026 = java.util.Calendar.getInstance(manilaTz).apply {
      set(2026, 11, 18, 10, 0, 0)
      set(java.util.Calendar.MILLISECOND, 0)
    }
    val oldPost = com.example.data.Post(
      id = "p_mem",
      createdAt = com.google.firebase.Timestamp(cal2024.time)
    )
    assertTrue(oldPost.isMemoryFromPastYear(cal2026.timeInMillis))
    assertEquals(2, oldPost.memoryYearsAgo(cal2026.timeInMillis))

    val profile = UserProfile(userId = "u1", profileViewsCount = 25L, followersCount = 10L)
    val analytics = com.example.data.computeCreatorAnalytics(
      profile = profile,
      myPosts = listOf(
        com.example.data.Post(id = "p1", likesCount = 6L, commentsCount = 2L, sharesCount = 2L, viewsCount = 40L),
        com.example.data.Post(id = "p2", likesCount = 1L, commentsCount = 0L, sharesCount = 0L, viewsCount = 10L)
      ),
      myBooks = emptyList()
    )
    assertEquals(25L, analytics.profileViews)
    assertEquals(50L, analytics.totalPostReach)
    assertEquals(7L, analytics.totalLikes)
    assertEquals(2L, analytics.totalComments)
    assertEquals(2L, analytics.totalShares)
    assertEquals("p1", analytics.topPosts.first().id)
    assertTrue(analytics.engagementRatePercent > 20.0)
  }

  @Test
  fun storyTrimReactionsAndYouTubeIdParsing_areValid() {
    // 50-second max clip trim clamping
    val (s1, e1) = com.example.data.clampStoryTrim(startSec = 10L, endSec = 95L, mediaMaxSec = 120L)
    assertEquals(10L, s1)
    assertEquals(60L, e1)
    assertEquals(50L, e1 - s1)

    val (s2, e2) = com.example.data.clampStoryTrim(startSec = 0L, endSec = 30L, mediaMaxSec = 30L)
    assertEquals(0L, s2)
    assertEquals(30L, e2)

    // Cumulative multi-reactions (e.g., ❤️x3 + 👏x1)
    val encoded = com.example.data.encodeReactionSummary(linkedMapOf("❤️" to 3L, "👏" to 1L))
    assertEquals("❤️x3,👏x1", encoded)
    val parsed = com.example.data.parseReactionSummary(encoded)
    assertEquals(3L, parsed["❤️"])
    assertEquals(1L, parsed["👏"])
    assertEquals("❤️×3 👏", com.example.data.formatReactionSummaryReadable(encoded))

    // YouTube video ID extraction
    assertEquals("dQw4w9WgXcQ", com.example.ui.components.YouTubeMusicService.extractVideoIdFromUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
    assertEquals("dQw4w9WgXcQ", com.example.ui.components.YouTubeMusicService.extractVideoIdFromUrl("https://youtu.be/dQw4w9WgXcQ"))
    assertEquals("dQw4w9WgXcQ", com.example.ui.components.YouTubeMusicService.extractVideoIdFromUrl("dQw4w9WgXcQ"))

    // Grouping 5 stories from user A + 1 story from user B -> only 2 cards!
    val userAStories = (1..5).map { idx ->
      com.example.data.StoryItem(
        id = "a_$idx",
        authorId = "userA",
        authorName = "Alice",
        createdAt = com.google.firebase.Timestamp(1000L + idx * 10L, 0)
      )
    }
    val userBStory = com.example.data.StoryItem(
      id = "b_1",
      authorId = "userB",
      authorName = "Bob",
      createdAt = com.google.firebase.Timestamp(2000L, 0)
    )
    val groups = com.example.data.groupStoriesByAuthor(userAStories + userBStory, currentUserId = "userA")
    assertEquals(2, groups.size)
    assertEquals("userA", groups[0].authorId)
    assertEquals(5, groups[0].stories.size)
    assertEquals("a_1", groups[0].stories.first().id)
    assertEquals("a_5", groups[0].stories.last().id)
    assertEquals("userB", groups[1].authorId)
    assertEquals(12L, com.example.data.StoryItem(mediaType = "IMAGE", musicVideoId = "dQw4w9WgXcQ").effectiveDurationSec())
  }

  @Test
  fun authSecuritySavedAccountsAndLoginHolidays_areValid() {
    // PBKDF2 hashing & constant-time verification
    val pinHash = com.example.auth.SecurityCrypto.hashSecret("2580")
    assertNotEquals("2580", pinHash.hashHex)
    assertTrue(com.example.auth.SecurityCrypto.verifySecret("2580", pinHash.hashHex, pinHash.saltHex))
    assertFalse(com.example.auth.SecurityCrypto.verifySecret("9999", pinHash.hashHex, pinHash.saltHex))

    val pwdHash = com.example.auth.SecurityCrypto.hashSecret("Angelryn#2026")
    assertNotEquals("Angelryn#2026", pwdHash.hashHex)
    assertTrue(com.example.auth.SecurityCrypto.verifySecret("Angelryn#2026", pwdHash.hashHex, pwdHash.saltHex))
    assertFalse(com.example.auth.SecurityCrypto.verifySecret("wrongPassword!", pwdHash.hashHex, pwdHash.saltHex))

    // PIN validation (no short, repeated, or sequential PINs)
    assertNotNull(com.example.auth.SecurityCrypto.validatePin("12"))
    assertNotNull(com.example.auth.SecurityCrypto.validatePin("1111"))
    assertNotNull(com.example.auth.SecurityCrypto.validatePin("1234"))
    assertNotNull(com.example.auth.SecurityCrypto.validatePin("4321"))
    assertNotNull(com.example.auth.SecurityCrypto.validatePin("12a4"))
    assertNull(com.example.auth.SecurityCrypto.validatePin("2580"))
    assertNull(com.example.auth.SecurityCrypto.validatePin("739154"))

    // Password strength validation
    assertFalse(com.example.auth.SecurityCrypto.evaluatePasswordStrength("abc").isAcceptable)
    assertFalse(com.example.auth.SecurityCrypto.evaluatePasswordStrength("abcdefgh").isAcceptable)
    assertTrue(com.example.auth.SecurityCrypto.evaluatePasswordStrength("Angelryn2026").isAcceptable)
    assertEquals(
      com.example.auth.PasswordStrengthLevel.STRONG,
      com.example.auth.SecurityCrypto.evaluatePasswordStrength("Angelryn#2026!").level
    )

    // Lockout after 5 failed attempts
    val attempt4 = com.example.auth.SecurityCrypto.computeFailureState(3, nowMs = 1000L)
    assertFalse(attempt4.lockedOutNow)
    assertEquals(1, attempt4.remainingAttempts)
    val attempt5 = com.example.auth.SecurityCrypto.computeFailureState(4, nowMs = 1000L)
    assertTrue(attempt5.lockedOutNow)
    assertTrue(attempt5.lockoutUntilMs > 1000L)

    // Username normalization & validation
    assertEquals("maria_poet_1", com.example.auth.SecurityCrypto.normalizeUsername(" Maria Poet 1 "))
    assertNotNull(com.example.auth.SecurityCrypto.validateUsername("a"))
    assertNull(com.example.auth.SecurityCrypto.validateUsername("angelryn_poet"))

    // Login holiday greetings in Asia/Manila timezone
    val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Manila"))
    cal.set(2026, java.util.Calendar.DECEMBER, 25, 10, 0, 0)
    val xmas = com.example.data.resolveActiveSeasonalCelebration(cal.timeInMillis)
    assertNotNull(xmas)
    assertEquals("Merry Christmas!", com.example.ui.components.loginHolidayGreeting(xmas!!))

    cal.set(2027, java.util.Calendar.JANUARY, 1, 10, 0, 0)
    val ny = com.example.data.resolveActiveSeasonalCelebration(cal.timeInMillis)
    assertNotNull(ny)
    assertEquals("Happy New Year!", com.example.ui.components.loginHolidayGreeting(ny!!))

    cal.set(2026, java.util.Calendar.JUNE, 12, 10, 0, 0)
    val ind = com.example.data.resolveActiveSeasonalCelebration(cal.timeInMillis)
    assertNotNull(ind)
    assertEquals(com.example.data.SeasonalThemeKey.INDEPENDENCE, ind!!.themeKey)

    cal.set(2026, java.util.Calendar.NOVEMBER, 30, 10, 0, 0)
    val boni = com.example.data.resolveActiveSeasonalCelebration(cal.timeInMillis)
    assertNotNull(boni)
    assertEquals(com.example.data.SeasonalThemeKey.BONIFACIO, boni!!.themeKey)

    cal.set(2026, java.util.Calendar.DECEMBER, 30, 10, 0, 0)
    val rizal = com.example.data.resolveActiveSeasonalCelebration(cal.timeInMillis)
    assertNotNull(rizal)
    assertEquals(com.example.data.SeasonalThemeKey.RIZAL, rizal!!.themeKey)
  }

  @Test
  fun angelAiNativeChatModels_areValid() {
    assertEquals("angel_ai_user_123", com.example.data.angelAiConversationId("user_123"))

    assertEquals("Chat with ANGEL AI", com.example.data.buildThreadTitleFromMessage("   "))
    assertEquals("Kumusta Angel?", com.example.data.buildThreadTitleFromMessage("  Kumusta   Angel?  "))
    val longTitle = com.example.data.buildThreadTitleFromMessage(
      "Can you help me write a heartfelt Tagalog poem about rain and quiet mornings?"
    )
    assertTrue(longTitle.endsWith("…"))
    assertTrue(longTitle.length <= 42)

    val (type403, msg403) = com.example.data.sanitizeAiErrorForTelemetry(
      RuntimeException("HTTP 403 app check rejected for secret@email.com")
    )
    assertEquals("APP_CHECK_403", type403)
    assertFalse(msg403.contains("secret@email.com"))
    assertTrue(
      com.example.data.friendlyAngelAiErrorMessage(RuntimeException("deadline timeout")).contains("too long")
    )
    assertEquals("QUOTA_429", com.example.data.sanitizeAiErrorForTelemetry(RuntimeException("429 resource_exhausted")).first)
    assertEquals("OVERLOADED_503", com.example.data.sanitizeAiErrorForTelemetry(RuntimeException("503 unavailable")).first)
    assertEquals("NETWORK", com.example.data.sanitizeAiErrorForTelemetry(RuntimeException("Unable to resolve host")).first)

    val defaultConfig = com.example.data.AngelAiConfig()
    assertTrue(defaultConfig.isAvailableForChat())
    assertEquals("Online • AI Companion", defaultConfig.statusLabel())

    val pausedConfig = defaultConfig.copy(enabled = false)
    assertFalse(pausedConfig.isAvailableForChat())
    assertEquals("Currently paused", pausedConfig.statusLabel())

    val maintenanceConfig = defaultConfig.copy(enabled = true, availabilityStatus = "MAINTENANCE")
    assertFalse(maintenanceConfig.isAvailableForChat())
    assertEquals("Under maintenance", maintenanceConfig.statusLabel())

    val busyConfig = defaultConfig.copy(enabled = true, availabilityStatus = "BUSY")
    assertTrue(busyConfig.isAvailableForChat())
    assertEquals("Busy • AI Companion", busyConfig.statusLabel())

    assertEquals(
      com.example.data.AngelAiPersonalityPreset.CREATIVE_MUSE,
      com.example.data.AngelAiPersonalityPreset.fromKey("creative")
    )
    assertEquals(
      com.example.data.AngelAiPersonalityPreset.FRIENDLY_COMPANION,
      com.example.data.AngelAiPersonalityPreset.fromKey("unknown_preset")
    )
    assertTrue(defaultConfig.copy(systemInstruction = "  ").effectiveSystemInstruction().isNotBlank())
  }
}

