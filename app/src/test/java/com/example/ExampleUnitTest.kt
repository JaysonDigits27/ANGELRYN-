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
import com.example.data.isActivelyLiveForFeed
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

  @Test
  fun socialUpgrade_paymentsLocked_feedRanking_storyPrivacy_andAnalyticsAreAccurate() {
    // 1. Payments locked with exact required copy
    assertTrue(com.example.data.PAYMENTS_TEMPORARILY_LOCKED)
    assertEquals(
      "Payments are temporarily unavailable. ANGELRYN is preparing its official payment system. Please check again later.",
      com.example.data.PAYMENTS_LOCKED_MESSAGE
    )

    // 2. Modern feed reaction picker includes all 6 requested reactions
    assertEquals(
      listOf("LIKE", "HEART", "CARE", "HAHA", "WOW", "SAD"),
      com.example.data.ReactionType.feedPickerReactions.map { it.name }
    )

    // 3. Feed ranking deduplicates, excludes blocked, and orders accurately
    val p1 = com.example.data.Post(
      id = "p1", authorId = "a1", likesCount = 2L, commentsCount = 1L,
      createdAt = com.google.firebase.Timestamp(1000L, 0)
    )
    val p1Dup = p1.copy(likesCount = 99L)
    val p2 = com.example.data.Post(
      id = "p2", authorId = "a2", likesCount = 20L, commentsCount = 5L, viewsCount = 40L,
      createdAt = com.google.firebase.Timestamp(2000L, 0)
    )
    val pBlocked = com.example.data.Post(
      id = "p3", authorId = "blocked_u", likesCount = 500L,
      createdAt = com.google.firebase.Timestamp(3000L, 0)
    )
    val trending = com.example.ui.screens.rankFeedPosts(
      posts = listOf(p1, p1Dup, p2, pBlocked),
      tab = com.example.ui.screens.FeedDiscoveryTab.TRENDING,
      followingIds = setOf("a1"),
      currentUserId = "me",
      blockedUserIds = listOf("blocked_u"),
      contentFilter = "All",
      refreshSeed = 0
    )
    assertEquals(listOf("p2", "p1"), trending.map { it.id })

    val followingOnly = com.example.ui.screens.rankFeedPosts(
      posts = listOf(p1, p2),
      tab = com.example.ui.screens.FeedDiscoveryTab.FOLLOWING,
      followingIds = setOf("a1"),
      currentUserId = "me",
      blockedUserIds = emptyList(),
      contentFilter = "All",
      refreshSeed = 0
    )
    assertEquals(listOf("p1"), followingOnly.map { it.id })

    // 4. Story Hide-From privacy works by UID and @username while owner still sees it
    val story = com.example.data.StoryItem(
      id = "st1",
      authorId = "owner",
      visibility = "PUBLIC",
      hiddenFromUserIds = listOf("u_hidden", "@secret_handle")
    )
    assertTrue(story.canUserView("owner", emptySet()))
    assertFalse(story.canUserView("u_hidden", emptySet()))
    assertFalse(story.canUserView("u_other", emptySet(), viewerUsername = "secret_handle"))
    assertTrue(story.canUserView("u_friend", emptySet(), viewerUsername = "friendly_poet"))

    // 5. Accurate analytics counts real deduplicated metrics
    val reel = com.example.data.Post(
      id = "r1", authorId = "owner", postType = PostType.VIDEO.name, mediaType = "VIDEO",
      likesCount = 10L, commentsCount = 4L, sharesCount = 2L, viewsCount = 100L
    )
    val poem = com.example.data.Post(
      id = "m1", authorId = "owner", postType = PostType.POEM.name,
      likesCount = 5L, commentsCount = 1L, sharesCount = 0L, viewsCount = 50L
    )
    val st = com.example.data.StoryItem(
      id = "st_a", authorId = "owner", viewerIds = listOf("v1", "v2", "v2")
    )
    val analytics = com.example.data.computeCreatorAnalytics(
      profile = UserProfile(userId = "owner", followersCount = 12L, profileViewsCount = 88L),
      myPosts = listOf(reel, reel, poem),
      myBooks = emptyList(),
      myStories = listOf(st),
      myBookmarksCount = 7L,
      actualFollowingCount = 9L
    )
    assertEquals(2L, analytics.postsCount)
    assertEquals(15L, analytics.totalLikes)
    assertEquals(5L, analytics.totalComments)
    assertEquals(2L, analytics.totalShares)
    assertEquals(150L, analytics.totalPostReach)
    assertEquals(100L, analytics.reelViewsCount)
    assertEquals(2L, analytics.storyViewsCount)
    assertEquals(7L, analytics.bookmarksCount)
    assertEquals(9L, analytics.followingCount)
    assertEquals(12L, analytics.followersCount)
    assertEquals(88L, analytics.profileViews)

    // 6. Newly created post with null server timestamp sorts at top of LATEST
    val pendingFreshPost = com.example.data.Post(
      id = "p_fresh", authorId = "me", createdAt = null
    )
    val latestOrder = com.example.ui.screens.rankFeedPosts(
      posts = listOf(p1, p2, pendingFreshPost),
      tab = com.example.ui.screens.FeedDiscoveryTab.LATEST,
      followingIds = emptySet(),
      currentUserId = "me",
      blockedUserIds = emptyList(),
      contentFilter = "All",
      refreshSeed = 0
    )
    assertEquals("p_fresh", latestOrder.first().id)

    // 7. groupStoriesByAuthor deduplicates duplicate story IDs from snapshots
    val dupStoryA = com.example.data.StoryItem(
      id = "dup_1", authorId = "author1", createdAt = com.google.firebase.Timestamp(100L, 0)
    )
    val grouped = com.example.data.groupStoriesByAuthor(
      listOf(dupStoryA, dupStoryA),
      currentUserId = "author1"
    )
    assertEquals(1, grouped.size)
    assertEquals(1, grouped.first().stories.size)
  }

  @Test
  fun pyramidAndGroupMentions_areValid() {
    // @Angel AI detection & stripping
    assertTrue(com.example.data.mentionsAngelAi("@Angel AI help us write a poem"))
    assertTrue(com.example.data.mentionsAngelAi("Hey @angelai can you summarize?"))
    assertTrue(com.example.data.mentionsAngelAi("@angel_ai tips please"))
    assertFalse(com.example.data.mentionsAngelAi("hello angel"))
    assertFalse(com.example.data.mentionsAngelAi("contact email@angel.ai for info"))
    assertEquals(
      "help us write a poem",
      com.example.data.stripAngelAiMention("@Angel AI help us write a poem")
    )

    // 12-seat Tatsulok Pyramid layout sums to 12 unique seats (1..12)
    val allSeats = com.example.data.PYRAMID_ROW_SEAT_NUMBERS.flatten()
    assertEquals(12, allSeats.size)
    assertEquals((1..12).toList(), allSeats)

    val s1 = com.example.data.PyramidSeat(seatNumber = 1L, userId = "u1", displayName = "Ana", score = 15L)
    val s5 = com.example.data.PyramidSeat(seatNumber = 5L, userId = "u5", displayName = "Ben", score = 40L)
    val s8 = com.example.data.PyramidSeat(seatNumber = 8L, userId = "u8", displayName = "Cara", score = 40L)
    val ranked = com.example.data.rankPyramidSeats(listOf(s1, s8, s5))
    assertEquals(listOf(5L, 8L, 1L), ranked.map { it.seatNumber })
    assertEquals("u5", com.example.data.computePyramidWinner(listOf(s1, s8, s5))?.userId)
    assertNull(com.example.data.computePyramidWinner(emptyList()))
  }

  @Test
  fun postMeta_languageAndDate_andAllTenBrickGames_workCleanly() {
    // Language detection
    assertEquals("tl", com.example.data.detectPostLanguage("Mahal ko ang gabi at ang mga bituin sa puso ko").code)
    assertEquals("en", com.example.data.detectPostLanguage("The quiet night brings peace and light into my heart").code)
    assertEquals("tl-en", com.example.data.detectPostLanguage("Grabe talaga this night is so beautiful at hindi ko makakalimutan").code)
    assertEquals("ilo", com.example.data.detectPostLanguage("Naimbag a rabii ken dagiti pusok nga agnanayon iti biag").code)
    assertEquals("ceb", com.example.data.detectPostLanguage("Maayong gabii kanimo ug dili gyud nako malimtan ang gugma").code)
    assertEquals("ja", com.example.data.detectPostLanguage("こんばんは、静かな夜ですね").code)
    assertEquals("ko", com.example.data.detectPostLanguage("안녕하세요 오늘 밤은 참 조용하네요").code)
    assertEquals("es", com.example.data.detectPostLanguage("La vida y el amor siempre viven en mi corazón").code)

    // Exact calendar date label includes year
    val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Manila")).apply {
      set(2025, java.util.Calendar.DECEMBER, 20, 14, 30, 0)
    }
    val dateLabel = com.example.data.formatPostDateLabel(
      com.google.firebase.Timestamp(cal.time),
      nowMillis = cal.timeInMillis + 10L * 86_400_000L
    )
    assertTrue("Expected year in date label: $dateLabel", dateLabel.contains("2025"))

    // All 30 Brick Game classics instantiate, reset, scale Levels 1..300, handle inputs/taps, and snapshot cleanly
    assertEquals(30, com.example.games.BrickGameType.entries.size)
    assertEquals(300, com.example.games.MAX_BRICK_LEVEL)
    com.example.games.BrickGameType.entries.forEach { type ->
      val engine = com.example.games.createBrickGameEngine(type)
      val intervals = mutableMapOf<Int, Long>()
      listOf(1, 3, 300).forEach { lvl ->
        engine.setStartLevel(lvl)
        val initial = engine.snapshot()
        assertEquals("Level mismatch for $type at Lv $lvl", lvl, initial.level)
        assertEquals(10, initial.cols)
        assertEquals(20, initial.rows)
        assertEquals(200, initial.grid.size)
        val interval = engine.tickIntervalMs()
        assertTrue("Unplayable interval $interval ms for $type at Lv $lvl", interval >= 50L)
        intervals[lvl] = interval
        repeat(5) {
          engine.input(com.example.games.BrickInput.RIGHT)
          engine.input(com.example.games.BrickInput.ACTION)
          engine.onGridTap(4, 10)
          engine.tick()
        }
        val after = engine.snapshot()
        assertEquals(200, after.grid.size)
      }
      // Speed-scaling games must be faster at Level 3 and Level 300 than Level 1
      val isTurnBased = type in setOf(
        com.example.games.BrickGameType.BOX_PUSHER,
        com.example.games.BrickGameType.COLOR_FLOOD,
        com.example.games.BrickGameType.LASER_DEFLECTOR,
        com.example.games.BrickGameType.MINE_SWEEPER,
        com.example.games.BrickGameType.CONNECT_FOUR
      )
      if (!isTurnBased) {
        assertTrue(
          "$type Lv3 (${intervals[3]}) should be faster than Lv1 (${intervals[1]})",
          intervals[3]!! < intervals[1]!!
        )
        assertTrue(
          "$type Lv300 (${intervals[300]}) should be faster than Lv3 (${intervals[3]})",
          intervals[300]!! < intervals[3]!!
        )
      }
    }

    // Frame recorder captures replay frames & builds replay object
    val recorder = com.example.games.BrickFrameRecorder()
    recorder.start()
    val sampleSnap = com.example.games.createBrickGameEngine(com.example.games.BrickGameType.SNAKE).snapshot()
    recorder.capture(sampleSnap)
    recorder.capture(sampleSnap.copy(gameOver = true))
    val replay = recorder.buildReplay(
      type = com.example.games.BrickGameType.SNAKE,
      mode = com.example.games.BrickGameMode.SOLO,
      finalScore = 120L
    )
    assertNotNull(replay)
    assertTrue(replay!!.frames.isNotEmpty())
    assertEquals(120L, replay.finalScore)

    val postBody = com.example.games.buildBrickScorePostBody(
      game = com.example.games.BrickGameType.BLOCK_DROP,
      score = 450L,
      bestScore = 600L,
      level = 3,
      mode = com.example.games.BrickGameMode.VS_BOT,
      opponentName = "Bot",
      opponentScore = 300L,
      recordedFrames = replay.frames.size
    )
    assertTrue(postBody.contains("450"))
    assertTrue(postBody.contains("Block Drop"))
  }

  @Test
  fun pyramidLifecycle_hostActiveAndUnlimitedDuration_workCorrectly() {
    val nowMs = 1_766_100_000_000L
    val freshTs = com.google.firebase.Timestamp(nowMs / 1000L, 0)
    val oldTs = com.google.firebase.Timestamp((nowMs - 7L * 3_600_000L) / 1000L, 0)

    // Unlimited stream (roundEndsAtMs = 0L) with hostActive = true shows in feed
    val unlimitedLive = com.example.data.PyramidRoom(
      id = "p1",
      status = com.example.data.PyramidStatus.LIVE.name,
      hostActive = true,
      roundDurationSec = 0L,
      roundEndsAtMs = 0L,
      updatedAt = freshTs
    )
    assertTrue(unlimitedLive.isActivelyLiveForFeed(nowMs))

    // Hidden when host stepped out
    assertFalse(unlimitedLive.copy(hostActive = false).isActivelyLiveForFeed(nowMs))

    // Hidden when room ended
    assertFalse(unlimitedLive.copy(status = com.example.data.PyramidStatus.ENDED.name).isActivelyLiveForFeed(nowMs))

    // Hidden when timed room expired
    assertFalse(
      unlimitedLive.copy(roundDurationSec = 300L, roundEndsAtMs = nowMs - 1_000L)
        .isActivelyLiveForFeed(nowMs)
    )

    // Visible while timed room (e.g. 5h) is still running
    assertTrue(
      unlimitedLive.copy(roundDurationSec = 18_000L, roundEndsAtMs = nowMs + 10_000_000L)
        .isActivelyLiveForFeed(nowMs)
    )

    // Hidden when stale (> 6h without update)
    assertFalse(unlimitedLive.copy(updatedAt = oldTs).isActivelyLiveForFeed(nowMs))

    // Duration labels
    assertEquals("No Limit", com.example.data.formatPyramidDurationLabel(0L))
    assertEquals("5m", com.example.data.formatPyramidDurationLabel(300L))
    assertEquals("1h", com.example.data.formatPyramidDurationLabel(3600L))
    assertEquals("5h", com.example.data.formatPyramidDurationLabel(18000L))
  }

  @Test
  fun brickGames_tetrisGravityHardDrop_snakeDoubleInput_boxPusherUndo_work() {
    // 1. BlockDrop moves down steadily over ticks & hard-drop locks and scores
    val tetris = com.example.games.BlockDropGame()
    fun activeMinRow(snap: com.example.games.BrickSnapshot): Int {
      var minY = Int.MAX_VALUE
      for (y in 0 until snap.rows) for (x in 0 until snap.cols) {
        if (snap.cellAt(x, y) == 2 && y < minY) minY = y
      }
      return minY
    }
    val startMinY = activeMinRow(tetris.snapshot())
    repeat(5) { tetris.tick() }
    val afterFallMinY = activeMinRow(tetris.snapshot())
    assertTrue("Piece should fall downward ($startMinY -> $afterFallMinY)", afterFallMinY > startMinY)
    tetris.hardDrop()
    assertTrue("Hard drop should increase score", tetris.snapshot().score > 0L)

    // 2. Snake rapid UP + LEFT before tick must NOT reverse into its neck & die
    val snake = com.example.games.SnakeGame()
    snake.input(com.example.games.BrickInput.UP)
    snake.input(com.example.games.BrickInput.LEFT) // Opposite of lastMovedDx=1, must be ignored
    snake.tick()
    assertFalse("Snake must survive rapid UP+LEFT before tick", snake.snapshot().gameOver)

    // 3. BoxPusher undo restores previous move count
    val pusher = com.example.games.BoxPusherGame()
    val beforeSnap = pusher.snapshot()
    pusher.input(com.example.games.BrickInput.UP)
    val movedSnap = pusher.snapshot()
    assertEquals(beforeSnap.lines + 1, movedSnap.lines)
    pusher.input(com.example.games.BrickInput.ACTION) // UNDO
    assertEquals(beforeSnap.lines, pusher.snapshot().lines)

    // 4. BoxPusher Level 300 loads with valid goals (3) and unplaced boxes (4)
    pusher.setStartLevel(300)
    val p300 = pusher.snapshot()
    assertEquals(300, p300.level)
    val goalOrPlacedCount = p300.grid.count { it == 3 || it == 6 }
    val boxCount = p300.grid.count { it == 4 || it == 6 }
    assertTrue("Expected 4 goals at Lv300, got $goalOrPlacedCount", goalOrPlacedCount == 4)
    assertTrue("Expected 4 boxes at Lv300, got $boxCount", boxCount == 4)
    assertTrue("At least one box should start off its goal at Lv300", p300.grid.any { it == 4 })

    // 5. ConnectFour column drop places player piece (2) and bot responds (4)
    val c4 = com.example.games.ConnectFourGame()
    c4.input(com.example.games.BrickInput.ACTION)
    val c4Snap = c4.snapshot()
    assertTrue("Player piece (2) missing", c4Snap.grid.any { it == 2 })
    assertTrue("Bot response (4) missing", c4Snap.grid.any { it == 4 })

    // 6. MineSweeper reveal & flag toggle work cleanly
    val mines = com.example.games.MineSweeperGame()
    mines.toggleFlag()
    val flaggedSnap = mines.snapshot()
    assertTrue("Flag label 'F' missing after toggleFlag", flaggedSnap.cellLabels.values.contains("F"))
    mines.toggleFlag() // unflag safe starting cell (3, 4)
    mines.input(com.example.games.BrickInput.ACTION)
    val revealedSnap = mines.snapshot()
    assertTrue("Expected positive score after revealing safe cell", revealedSnap.score > 0L)

    // 7. LaserDeflector mirror rotation changes label safely
    val laser = com.example.games.LaserDeflectorGame()
    val beforeLabels = laser.snapshot().cellLabels
    laser.input(com.example.games.BrickInput.ACTION)
    val afterLabels = laser.snapshot().cellLabels
    assertTrue("Laser mirror should rotate on ACTION", beforeLabels != afterLabels)

    // 8. TowerStacker starts narrower (width 4) at Level 300
    val stacker = com.example.games.TowerStackerGame()
    stacker.setStartLevel(300)
    val stackSnap = stacker.snapshot()
    assertEquals(300, stackSnap.level)
    assertEquals(4, stackSnap.grid.count { it == 2 })

    // 9. SimonSays ignores onGridTap while showing sequence
    val simon = com.example.games.SimonSaysGame()
    val simonTapResult = simon.onGridTap(5, 2)
    assertNull("SimonSays must ignore taps while showing", simonTapResult)
    assertFalse("SimonSays must not gameOver on tap during showing", simon.snapshot().gameOver)
  }

  @Test
  fun brickGameFeedCards_previewGridCodec_andVoiceReplayFields_work() {
    // Preview grid encode/decode round-trip (200 cells clamped to 0..6)
    val rawGrid = IntArray(200) { idx ->
      when {
        idx == 0 -> -2 // should clamp to 0
        idx == 1 -> 99 // should clamp to 6
        else -> idx % 7
      }
    }
    val encoded = com.example.games.encodeBrickPreviewGrid(rawGrid)
    assertEquals(200, encoded.length)
    val decoded = com.example.games.decodeBrickPreviewGrid(encoded)
    assertEquals(200, decoded.size)
    assertEquals(0, decoded[0])
    assertEquals(6, decoded[1])
    for (i in 2 until 200) {
      assertEquals(rawGrid[i], decoded[i])
    }

    // Legacy title matching & structured gameType resolution
    assertEquals(
      com.example.games.BrickGameType.FLAPPY_BRICK,
      com.example.games.BrickGameType.findByTitleOrRaw("New High Score in Flappy Brick!")
    )
    val structuredPost = com.example.data.Post(
      id = "gp_1",
      title = "Played a retro match",
      gameType = com.example.games.BrickGameType.SUBMARINE_ATTACK.name,
      gameScore = 500L
    )
    assertEquals(
      com.example.games.BrickGameType.SUBMARINE_ATTACK,
      com.example.ui.screens.resolvePostBrickGame(structuredPost)
    )
    val legacyPost = com.example.data.Post(
      id = "gp_2",
      category = "Brick Games",
      title = "Brick Game 9999 • Road Racer",
      body = "Final score: 340"
    )
    assertEquals(
      com.example.games.BrickGameType.ROAD_RACER,
      com.example.ui.screens.resolvePostBrickGame(legacyPost)
    )
    val normalPoem = com.example.data.Post(
      id = "poem_1",
      category = "Poetry",
      title = "Midnight Verse",
      body = "Stars above the bay."
    )
    assertNull(com.example.ui.screens.resolvePostBrickGame(normalPoem))

    // Replay preserves optional voice commentary fields
    val recorder = com.example.games.BrickFrameRecorder()
    recorder.start()
    recorder.capture(com.example.games.createBrickGameEngine(com.example.games.BrickGameType.BLOCK_DROP).snapshot())
    val replay = recorder.buildReplay(
      type = com.example.games.BrickGameType.BLOCK_DROP,
      mode = com.example.games.BrickGameMode.VS_PLAYER,
      finalScore = 880L,
      voiceAudioBase64 = "ZmFrZV9hYWM=",
      voiceDurationSec = 12
    )
    assertNotNull(replay)
    assertEquals("ZmFrZV9hYWM=", replay!!.voiceAudioBase64)
    assertEquals(12, replay.voiceDurationSec)

    // Score post body mentions voice commentary duration when provided
    val voiceBody = com.example.games.buildBrickScorePostBody(
      game = com.example.games.BrickGameType.BLOCK_DROP,
      score = 880L,
      bestScore = 880L,
      level = 5,
      mode = com.example.games.BrickGameMode.VS_PLAYER,
      opponentName = "Angel",
      opponentScore = 620L,
      recordedFrames = 24,
      voiceDurationSec = 12
    )
    assertTrue("Expected voice duration mention in: $voiceBody", voiceBody.contains("12s"))
  }

  @Test
  fun brickMatchAndInviteMirrorMatch_areValid() {
    // 1. Seeded rows at Level 3 & Level 300 have no floating gems and no pre-existing 3-in-a-row matches
    listOf(3, 120, 300).forEach { lvl ->
      val gem = com.example.games.BrickMatchGame()
      gem.setStartLevel(lvl)
      val snap = gem.snapshot()
      assertEquals(lvl, snap.level)
      // Distinct gem labels (A..E) exist for every non-empty cell
      for (i in snap.grid.indices) {
        if (snap.grid[i] != 0) {
          val lbl = snap.cellLabels[i]
          assertNotNull("Missing gem label at index $i (Lv $lvl)", lbl)
          assertTrue("Unexpected gem label '$lbl'", lbl in setOf("A", "B", "C", "D", "E"))
        }
      }
      // Check board rows 4..19 (skip top spawning stack at cols=4, rows=0..2)
      val dirs = listOf(1 to 0, 0 to 1, 1 to 1, 1 to -1)
      for (x in 0 until snap.cols) {
        var seenEmptyBelow = false
        for (y in snap.rows - 1 downTo 4) {
          val cell = snap.cellAt(x, y)
          if (cell == 0) {
            seenEmptyBelow = true
          } else {
            assertFalse("Floating gem at ($x,$y) Lv $lvl", seenEmptyBelow)
            for ((dx, dy) in dirs) {
              var run = 1
              var nx = x + dx
              var ny = y + dy
              while (nx in 0 until snap.cols && ny in 4 until snap.rows && snap.cellAt(nx, ny) == cell) {
                run++
                nx += dx
                ny += dy
              }
              assertTrue("Pre-existing $run-in-a-row at ($x,$y) dir ($dx,$dy) Lv $lvl", run < 3)
            }
          }
        }
      }
    }

    // 2. Smart tap moves left, moves right, cycles stack, and hard-drops near bottom
    val tapGame = com.example.games.BrickMatchGame()
    tapGame.setStartLevel(1)
    assertEquals(com.example.games.BrickSoundEffect.MOVE, tapGame.onGridTap(1, 5)) // left of col 4 -> col 3
    assertEquals(com.example.games.BrickSoundEffect.MOVE, tapGame.onGridTap(8, 5)) // right of col 3 -> col 4
    assertEquals(com.example.games.BrickSoundEffect.ROTATE, tapGame.onGridTap(4, 5)) // same col, mid row -> cycle
    val dropEffect = tapGame.onGridTap(4, 18) // same col, bottom 4 rows -> hard drop
    assertNotNull(dropEffect)
    assertTrue("Expected hard-drop score bonus > 0", tapGame.snapshot().score > 0L)

    // 3. BrickMatchRoom invite-first & live mirror fields work cleanly
    val gridStr = "1".repeat(200)
    val room = com.example.games.BrickMatchRoom(
      id = "match_1",
      gameType = com.example.games.BrickGameType.BRICK_MATCH.name,
      status = "WAITING",
      invitedFriendId = "friend_42",
      invitedFriendName = "Angel",
      hostId = "host_1",
      hostName = "Jayson",
      hostGrid = gridStr,
      hostLevel = 3L,
      guestId = "friend_42",
      guestName = "Angel",
      guestGrid = "0".repeat(200),
      guestLevel = 2L
    )
    assertEquals("friend_42", room.invitedFriendId)
    assertEquals("Angel", room.invitedFriendName)
    assertEquals(200, room.hostGrid.length)
    assertEquals(200, room.guestGrid.length)
    assertEquals(3L, room.hostLevel)
    assertEquals(2L, room.guestLevel)
    val declined = room.copy(status = "DECLINED")
    assertEquals("DECLINED", declined.status)
  }

  @Test
  fun profilePyramidAndShadowCyber_workCleanly() {
    // 1. Profile Pyramid layout builds exact triangle rows, deduplicates, and excludes owner
    val users = (1..8).map { idx ->
      UserProfile(userId = "u$idx", username = "user$idx", displayName = "Poet $idx", online = idx % 2 == 0)
    }
    val writersMap = users.associateBy { it.userId }
    val cfg = com.example.data.ProfilePyramidConfig(
      ownerId = "u1",
      title = "Circle of Poets",
      layout = com.example.data.ProfilePyramidLayout.ROYAL_1234.name,
      theme = com.example.data.ProfilePyramidTheme.CYBER_NEON.name,
      pinnedFriendIds = listOf("u1", "u5", "u5", "u3") // owner u1 excluded, duplicate u5 deduped
    )
    val rows = com.example.data.buildProfilePyramidRows(
      ownerUserId = "u1",
      config = cfg,
      writersById = writersMap,
      fallbackFriendIds = setOf("u2", "u4", "u6", "u7")
    )
    assertEquals(3, rows.size) // 1 + 2 + 3 = 6 friends shown
    assertEquals(listOf(1, 2, 3), rows.map { it.size })
    assertEquals("u5", rows[0][0].userId) // pinned #1 at apex
    assertEquals("u3", rows[1][0].userId) // pinned #2 in row 2
    assertFalse("Owner must never appear in own pyramid", rows.flatten().any { it.userId == "u1" })

    // 2. Shadow Cyber Account Health Scanner detects duplicate usernames safely
    val healthUsers = listOf(
      UserProfile(userId = "a1", username = "makata", displayName = "Ana", bio = "Poet", verifiedBadgeTier = "BLUE"),
      UserProfile(userId = "a2", username = "MAKATA", displayName = "Anna", bio = ""),
      UserProfile(userId = "a3", username = "writer3", displayName = "Ben", bio = "Hello", suspended = true)
    )
    val health = com.example.data.buildCyberAccountHealthReport(healthUsers)
    assertEquals(3, health.totalAccounts)
    assertEquals(1, health.missingBioCount)
    assertEquals(1, health.verifiedCount)
    assertEquals(1, health.suspendedCount)
    assertEquals(listOf("makata" to 2), health.duplicateUsernameGroups)

    // 3. Digital Ghost Detector flags duplicate handles & 403/Auth error spikes
    val ghostFlags = com.example.data.runDigitalGhostDetector(
      users = healthUsers,
      posts = emptyList(),
      reports = emptyList(),
      angelAiErrors = listOf(
        com.example.data.AngelAiErrorLog(errorType = "APP_CHECK_403"),
        com.example.data.AngelAiErrorLog(errorType = "AUTH_403")
      )
    )
    assertTrue(ghostFlags.any { it.category == "Duplicate Indicator" })
    assertTrue(ghostFlags.any { it.category == "Auth Failures" })

    // 4. Recent-auth re-check strictly enforces 5-minute window
    val now = 1_766_100_000_000L
    assertTrue(com.example.data.isRecentAuthValid(now - 60_000L, nowMs = now))
    assertFalse(com.example.data.isRecentAuthValid(now - 600_000L, nowMs = now))
    assertFalse(com.example.data.isRecentAuthValid(null, nowMs = now))
  }

  @Test
  fun unlimitedPyramid_merlitaImpostor_postDateTime_andStaffEscalation_workCorrectly() {
    // 1. Unlimited pyramid grows row by row with zero cap (1->[1], 3->[1,2], 6->[1,2,3], 25->[1,2,3,4,5,6,4])
    val manyUsers = (0..25).map { idx ->
      UserProfile(userId = "f$idx", username = "friend$idx", displayName = "Friend $idx", online = idx % 2 == 0)
    }
    val map = manyUsers.associateBy { it.userId }
    val unlimitedCfg = com.example.data.ProfilePyramidConfig(
      ownerId = "f0",
      layout = com.example.data.ProfilePyramidLayout.UNLIMITED.name
    )
    listOf(
      1 to listOf(1),
      3 to listOf(1, 2),
      6 to listOf(1, 2, 3),
      25 to listOf(1, 2, 3, 4, 5, 6, 4)
    ).forEach { (count, expectedRows) ->
      val ids = (1..count).map { "f$it" }.toSet()
      val rows = com.example.data.buildProfilePyramidRows("f0", unlimitedCfg, map, ids)
      assertEquals("Row sizes mismatch for $count friends", expectedRows, rows.map { it.size })
      assertEquals(count, com.example.data.countTotalPyramidFriends("f0", unlimitedCfg, map, ids))
    }

    // Pagination & search query work cleanly
    val all25 = (1..25).map { "f$it" }.toSet()
    val paged = com.example.data.buildProfilePyramidRows("f0", unlimitedCfg, map, all25, visibleLimit = 10)
    assertEquals(listOf(1, 2, 3, 4), paged.map { it.size })
    val filtered = com.example.data.buildProfilePyramidRows("f0", unlimitedCfg, map, all25, searchQuery = "Friend 25")
    assertEquals(1, filtered.flatten().size)
    assertEquals("f25", filtered.flatten().first().userId)

    // 2. Merlita AI Impostor vote evaluation: tie, wrong elimination -> Watcher, crewmates win, impostor win
    val baseGame = com.example.data.ImpostorGameRoom(
      id = "g1",
      playerIds = listOf("p1", "p2", "p3", "p4"),
      playerNames = mapOf("p1" to "Ana", "p2" to "Ben", "p3" to "Cara", "p4" to "Dan"),
      impostorId = "p4"
    )
    // Tie vote -> game continues with nobody eliminated
    val tie = com.example.data.evaluateImpostorVotes(
      baseGame.copy(votes = mapOf("p1" to "p2", "p2" to "p1", "p3" to "p2", "p4" to "p1"))
    )
    assertTrue(tie.tallyReady)
    assertNull(tie.eliminatedUserId)
    assertEquals("PLAYING", tie.nextStatus)

    // Wrong elimination -> p1 eliminated as Watcher, 2 crewmates remain so game continues
    val wrong = com.example.data.evaluateImpostorVotes(
      baseGame.copy(votes = mapOf("p1" to "p2", "p2" to "p1", "p3" to "p1", "p4" to "p1"))
    )
    assertTrue(wrong.tallyReady)
    assertEquals("p1", wrong.eliminatedUserId)
    assertEquals("PLAYING", wrong.nextStatus)

    // Majority votes impostor -> CREWMATES win
    val crewWin = com.example.data.evaluateImpostorVotes(
      baseGame.copy(
        eliminatedIds = listOf("p1"),
        votes = mapOf("p2" to "p4", "p3" to "p4", "p4" to "p2")
      )
    )
    assertEquals("FINISHED", crewWin.nextStatus)
    assertEquals("CREWMATES", crewWin.winner)

    // Wrong elimination leaving only 1 crewmate -> IMPOSTOR win
    val impWin = com.example.data.evaluateImpostorVotes(
      baseGame.copy(
        eliminatedIds = listOf("p1"),
        votes = mapOf("p2" to "p3", "p3" to "p2", "p4" to "p2")
      )
    )
    assertEquals("FINISHED", impWin.nextStatus)
    assertEquals("IMPOSTOR", impWin.winner)

    // 3. Post date label always includes BOTH date and exact clock time (AM/PM)
    val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Manila")).apply {
      set(2026, java.util.Calendar.DECEMBER, 22, 15, 45, 0)
    }
    val freshLabel = com.example.data.formatPostDateLabel(
      com.google.firebase.Timestamp(cal.time),
      nowMillis = cal.timeInMillis + 15_000L
    )
    assertTrue("Expected time AM/PM in fresh post label: $freshLabel", freshLabel.contains("PM") || freshLabel.contains("AM"))
    assertTrue("Expected date year in fresh post label: $freshLabel", freshLabel.contains("2026"))

    val oldLabel = com.example.data.formatPostDateLabel(
      com.google.firebase.Timestamp(cal.time),
      nowMillis = cal.timeInMillis + 5L * 86_400_000L
    )
    assertTrue("Expected time AM/PM in older post label: $oldLabel", oldLabel.contains("PM") || oldLabel.contains("AM"))
    assertTrue("Expected date year in older post label: $oldLabel", oldLabel.contains("2026"))

    // 4. Staff recovery escalation helper
    assertTrue(com.example.data.isInquiryEscalatedToFounder(com.example.data.AccountRecoveryInquiry(status = "VERIFIED_FOR_FOUNDER")))
    assertTrue(com.example.data.isInquiryEscalatedToFounder(com.example.data.AccountRecoveryInquiry(inquiryType = "REACTIVATE_REQUEST")))
    assertTrue(com.example.data.isInquiryEscalatedToFounder(com.example.data.AccountRecoveryInquiry(inquiryType = "DELETE_REQUEST")))
    assertFalse(com.example.data.isInquiryEscalatedToFounder(com.example.data.AccountRecoveryInquiry(inquiryType = "LOGIN_PROBLEM", status = "OPEN")))
  }

  @Test
  fun merlitaPyramidTriangleScoringAndWilmaSearchMentions_workCorrectly() {
    // 1. Impostor Pyramid Triangle row layout
    assertEquals(listOf(listOf("p1"), listOf("p2", "p3")), com.example.data.buildImpostorPyramidRows(listOf("p1", "p2", "p3")))
    assertEquals(
      listOf(listOf("p1"), listOf("p2", "p3"), listOf("p4")),
      com.example.data.buildImpostorPyramidRows(listOf("p1", "p2", "p3", "p4"))
    )
    assertEquals(
      listOf(1, 2, 3),
      com.example.data.buildImpostorPyramidRows(listOf("a", "b", "c", "d", "e", "f")).map { it.size }
    )

    // 2. Strict 3-player minimum & Lobby acceptance
    val lobby = com.example.data.ImpostorGameRoom(
      id = "g3",
      hostId = "u1",
      status = "LOBBY",
      playerIds = listOf("u1", "u2", "u3"),
      acceptedIds = listOf("u1", "u2"),
      playerNames = mapOf("u1" to "Ana", "u2" to "Ben", "u3" to "Cara"),
      impostorId = "u3"
    )
    assertFalse("Need 3 accepted players before starting", lobby.canStartRound())
    val readyLobby = lobby.copy(acceptedIds = listOf("u1", "u2", "u3"), status = "PLAYING")
    assertTrue(readyLobby.canStartRound())

    // 3. 3-player Scoreboard Machine: Both crewmates right -> CREWMATES (+10 each)
    val bothRight = com.example.data.evaluateImpostorVotes(
      readyLobby.copy(votes = mapOf("u1" to "u3", "u2" to "u3", "u3" to "u1"))
    )
    assertEquals("FINISHED", bothRight.nextStatus)
    assertEquals("CREWMATES", bothRight.winner)
    assertEquals(10L, bothRight.scoreDeltas["u1"])
    assertEquals(10L, bothRight.scoreDeltas["u2"])
    assertNull(bothRight.scoreDeltas["u3"])

    // 4. 3-player Scoreboard Machine: Split (1 right, 1 wrong) -> SPLIT (+5 right crewmate, +5 impostor)
    val splitRound = com.example.data.evaluateImpostorVotes(
      readyLobby.copy(votes = mapOf("u1" to "u3", "u2" to "u1", "u3" to "u2"))
    )
    assertEquals("FINISHED", splitRound.nextStatus)
    assertEquals("SPLIT", splitRound.winner)
    assertEquals(5L, splitRound.scoreDeltas["u1"])
    assertEquals(5L, splitRound.scoreDeltas["u3"])
    assertNull(splitRound.scoreDeltas["u2"])

    // 5. 3-player Scoreboard Machine: Both crewmates wrong -> IMPOSTOR (+15)
    val bothWrong = com.example.data.evaluateImpostorVotes(
      readyLobby.copy(votes = mapOf("u1" to "u2", "u2" to "u1", "u3" to "u1"))
    )
    assertEquals("FINISHED", bothWrong.nextStatus)
    assertEquals("IMPOSTOR", bothWrong.winner)
    assertEquals(15L, bothWrong.scoreDeltas["u3"])
    assertEquals(1, bothWrong.scoreDeltas.size)

    // 6. 4-player majority catch awards +10 to accurate voters & +5 team bonus to other crewmates
    val game4 = com.example.data.ImpostorGameRoom(
      id = "g4",
      hostId = "u1",
      status = "PLAYING",
      playerIds = listOf("u1", "u2", "u3", "u4"),
      acceptedIds = listOf("u1", "u2", "u3", "u4"),
      playerNames = mapOf("u1" to "A", "u2" to "B", "u3" to "C", "u4" to "D"),
      impostorId = "u4",
      votes = mapOf("u1" to "u4", "u2" to "u4", "u3" to "u2", "u4" to "u1")
    )
    val fourCatch = com.example.data.evaluateImpostorVotes(game4)
    assertEquals("CREWMATES", fourCatch.winner)
    assertEquals(10L, fourCatch.scoreDeltas["u1"])
    assertEquals(10L, fourCatch.scoreDeltas["u2"])
    assertEquals(5L, fourCatch.scoreDeltas["u3"])

    // 7. Wilma AI @ mention detection & stripping
    assertTrue(com.example.data.detectAtMentionTrigger("@"))
    assertTrue(com.example.data.detectAtMentionTrigger("poems @"))
    assertTrue(com.example.data.detectAtMentionTrigger("@wil"))
    assertFalse(com.example.data.detectAtMentionTrigger("user@example.com"))
    assertFalse(com.example.data.detectAtMentionTrigger("love poetry"))
    assertTrue(com.example.data.hasWilmaMention("@wilma love poems"))
    assertTrue(com.example.data.hasWilmaMention("find books @Wilma"))
    assertFalse(com.example.data.hasWilmaMention("find wilma books"))
    assertEquals("love poems", com.example.data.stripWilmaMention("@wilma love poems"))
    assertEquals("find books", com.example.data.stripWilmaMention("find books @Wilma"))
  }

  @Test
  fun poemAndAiHelpers_parseCleanly() {
    // Suggested titles strip numbering, bullets, quotes, and preamble lines
    val rawTitles = """
      Here are some suggested titles:
      1. "Gabi ng mga Bituin"
      2) Sa Gitna ng Ulan
      - Quiet Dawn
      * Paper Lanterns
      • Midnight Ink
      6. Extra Title That Should Be Capped
    """.trimIndent()
    assertEquals(
      listOf(
        "Gabi ng mga Bituin",
        "Sa Gitna ng Ulan",
        "Quiet Dawn",
        "Paper Lanterns",
        "Midnight Ink"
      ),
      com.example.ui.components.parseSuggestedTitles(rawTitles)
    )

    // Hashtags parse both #prefixed and plain comma-separated outputs cleanly
    assertEquals(
      listOf("#TagalogPoetry", "#Tula", "#Angelryn"),
      com.example.ui.components.parseSuggestedHashtags("#TagalogPoetry #Tula #TagalogPoetry #Angelryn")
    )
    assertEquals(
      listOf("#Night", "#Stars", "#Love"),
      com.example.ui.components.parseSuggestedHashtags("Night, Stars!, Love")
    )

    // Stanza cleaner collapses extra blank lines & trailing spaces
    val messy = "\n  Line one   \r\nLine two\t \n\n\n\nLine three\n\n"
    assertEquals(
      "  Line one\nLine two\n\nLine three",
      com.example.ui.components.formatPoemStanzas(messy)
    )

    // New AI poem tasks exist and expose valid labels
    assertEquals("Draft a Poem", com.example.data.AiTaskKind.GENERATE_POEM.label)
    assertEquals("Hashtags", com.example.data.AiTaskKind.SUGGEST_HASHTAGS.label)
  }

  @Test
  fun avatarCatalogAndLiveFollowersAnalytics_workCleanly() {
    // Color-only encoding & parsing
    val redKey = com.example.data.encodeAvatarKey("red", null)
    assertEquals("color:red", redKey)
    assertEquals("red", com.example.data.parseAvatarColorKey(redKey))
    assertNull(com.example.data.parseAvatarAnimalKey(redKey))

    // Animal + color encoding & resolution
    val catGreenKey = com.example.data.encodeAvatarKey("green", "cat")
    assertEquals("animal:cat:green", catGreenKey)
    assertEquals("green", com.example.data.parseAvatarColorKey(catGreenKey))
    assertEquals("cat", com.example.data.parseAvatarAnimalKey(catGreenKey))
    val resolved = com.example.data.resolveAvatarStyle(catGreenKey, "Ana")
    assertEquals("cat", resolved.animalKey)
    assertEquals("🐱", resolved.emoji)
    assertEquals("green", resolved.colorKey)

    // Legacy presets remain compatible
    val legacy = com.example.data.resolveAvatarStyle("sampaguita_gold", "Jayson")
    assertEquals("gold", legacy.colorKey)
    assertNull(legacy.animalKey)

    // Users with default quill_navy get varied deterministic colors
    val distinctColors = listOf("Alice", "Ben", "Cara", "Dan", "Elena", "Frank", "Grace", "Hugo")
      .map { com.example.data.resolveAvatarStyle("quill_navy", it).colorKey }
      .toSet()
    assertTrue("Expected varied default avatar colors, got $distinctColors", distinctColors.size >= 3)

    // Catalog includes red, green, yellow, blue and diverse animals
    val colorKeys = com.example.data.AVATAR_COLOR_OPTIONS.map { it.key }.toSet()
    assertTrue(colorKeys.containsAll(listOf("red", "green", "yellow", "blue", "purple", "pink", "orange", "teal")))
    assertTrue(com.example.data.AVATAR_ANIMAL_OPTIONS.size >= 15)

    // Live followerIds overrides stale 0 profile.followersCount & exposes friendsCount
    val summary = com.example.data.computeCreatorAnalytics(
      profile = UserProfile(userId = "u1", followersCount = 0L, followingCount = 0L),
      myPosts = emptyList(),
      myBooks = emptyList(),
      actualFollowingCount = 4L,
      actualFollowersCount = 7L,
      friendsCount = 3L
    )
    assertEquals(7L, summary.followersCount)
    assertEquals(4L, summary.followingCount)
    assertEquals(3L, summary.friendsCount)
  }

  @Test
  fun liveAvatarSync_postVisibilityFiltering_andReportReasons_workCleanly() {
    // 1. Live profile avatarKey overrides stale snapshot stored on old posts/comments
    assertEquals(
      "animal:fox:orange",
      com.example.data.resolveLiveAvatarKey(
        liveAvatarKey = "animal:fox:orange",
        snapshotAvatarKey = "quill_navy"
      )
    )
    // Falls back to snapshot if live profile is missing or blank
    assertEquals(
      "color:blue",
      com.example.data.resolveLiveAvatarKey(
        liveAvatarKey = null,
        snapshotAvatarKey = "color:blue"
      )
    )

    // 2. Switching from photo back to color/animal clears avatarData when live profile exists
    assertNull(
      com.example.data.resolveLiveAvatarData(
        hasLiveProfile = true,
        liveAvatarData = "",
        snapshotAvatarData = "old_base64_photo"
      )
    )
    // Uses live photo when updated
    assertEquals(
      "new_base64_photo",
      com.example.data.resolveLiveAvatarData(
        hasLiveProfile = true,
        liveAvatarData = "new_base64_photo",
        snapshotAvatarData = "old_base64_photo"
      )
    )
    // Falls back to snapshot photo only when no live profile is loaded
    assertEquals(
      "old_base64_photo",
      com.example.data.resolveLiveAvatarData(
        hasLiveProfile = false,
        liveAvatarData = null,
        snapshotAvatarData = "old_base64_photo"
      )
    )

    // 3. Home feed hides PRIVATE posts and restricts FOLLOWERS posts to author or allowed friends
    val publicPost = com.example.data.Post(id = "pub", authorId = "stranger", visibility = "PUBLIC")
    val privatePost = com.example.data.Post(id = "priv", authorId = "me", visibility = "PRIVATE")
    val friendsAllowed = com.example.data.Post(
      id = "fr_ok",
      authorId = "alice",
      visibility = "FOLLOWERS",
      closeFriendAllowedIds = listOf("me")
    )
    val friendsBlocked = com.example.data.Post(
      id = "fr_no",
      authorId = "bob",
      visibility = "FOLLOWERS",
      closeFriendAllowedIds = listOf("charlie")
    )
    val ranked = com.example.ui.screens.rankFeedPosts(
      posts = listOf(publicPost, privatePost, friendsAllowed, friendsBlocked),
      tab = com.example.ui.screens.FeedDiscoveryTab.LATEST,
      followingIds = emptySet(),
      currentUserId = "me",
      blockedUserIds = emptyList(),
      contentFilter = "All",
      refreshSeed = 0
    )
    val rankedIds = ranked.map { it.id }.toSet()
    assertTrue("pub" in rankedIds)
    assertTrue("fr_ok" in rankedIds)
    assertFalse("priv" in rankedIds)
    assertFalse("fr_no" in rankedIds)

    // 4. Expanded report options include Violence and Scam/Fraud
    val reportJoined = com.example.ui.components.REPORT_REASON_OPTIONS.joinToString(" | ").lowercase()
    assertTrue(reportJoined.contains("violence"))
    assertTrue(reportJoined.contains("scam"))
    assertTrue(reportJoined.contains("harassment"))
    assertTrue(reportJoined.contains("spam"))
    assertTrue(com.example.ui.components.REPORT_REASON_OPTIONS.size >= 8)
  }

  @Test
  fun messengerAndMerlitaImpostorUpgrade_workCleanly() {
    // 1. @Angel AI mention matcher catches @angel, @angelai, @Angel AI, @angel_ai, rejects unrelated words & emails
    assertTrue(com.example.data.mentionsAngelAi("@angel tulong please"))
    assertTrue(com.example.data.mentionsAngelAi("@angelai paano mag poem?"))
    assertTrue(com.example.data.mentionsAngelAi("Hey @Angel AI explain this"))
    assertTrue(com.example.data.mentionsAngelAi("@angel_ai summarize"))
    assertFalse(com.example.data.mentionsAngelAi("angelina is my friend"))
    assertFalse(com.example.data.mentionsAngelAi("email test@angel.com"))

    // 2. Impostor timer clamps strictly to 1..5 minutes
    assertEquals(1, com.example.data.clampImpostorDurationMinutes(0))
    assertEquals(1, com.example.data.clampImpostorDurationMinutes(-5))
    assertEquals(3, com.example.data.clampImpostorDurationMinutes(3))
    assertEquals(5, com.example.data.clampImpostorDurationMinutes(5))
    assertEquals(5, com.example.data.clampImpostorDurationMinutes(10))

    // 3. Literal secret word leak detection catches "aso"/"Aso", allows clever clues like "Aww aww"
    assertTrue(com.example.data.detectLiteralWordLeak("aso", "Aso"))
    assertTrue(com.example.data.detectLiteralWordLeak("Parang ASO ito!", "Aso"))
    assertFalse(com.example.data.detectLiteralWordLeak("Aww aww", "Aso"))
    assertFalse(com.example.data.detectLiteralWordLeak("Kasoy", "Aso"))
    assertTrue(com.example.data.detectLiteralWordLeak("sa kubeta siya", "Kubeta"))
    assertFalse(com.example.data.detectLiteralWordLeak("May tubig sa banyo", "Kubeta"))

    // 4. Countdown timer formatting MM:SS
    assertEquals("00:00", com.example.data.formatImpostorTimerMmSs(0L))
    assertEquals("00:01", com.example.data.formatImpostorTimerMmSs(500L))
    assertEquals("01:00", com.example.data.formatImpostorTimerMmSs(60_000L))
    assertEquals("04:59", com.example.data.formatImpostorTimerMmSs(299_000L))
    assertEquals("05:00", com.example.data.formatImpostorTimerMmSs(300_000L))
  }

  @Test
  fun pyramidChatLiveAvatarAndSeenBy_workCleanly() {
    val oldMsg = com.example.data.ProfilePyramidMessage(
      id = "pm_1",
      ownerId = "owner_1",
      senderId = "u_1",
      senderName = "Old Name",
      senderAvatarKey = "quill_navy",
      senderAvatarData = "old_photo_base64",
      text = "Hello pyramid!",
      seenBy = listOf("u_1", "u_2", "u_3")
    )
    assertEquals(listOf("u_1", "u_2", "u_3"), oldMsg.seenBy)
    // Live profile switched to animal avatar with no photo -> overrides old snapshot photo!
    val liveKey = com.example.data.resolveLiveAvatarKey("animal_fox", oldMsg.senderAvatarKey)
    val liveData = com.example.data.resolveLiveAvatarData(
      hasLiveProfile = true,
      liveAvatarData = "",
      snapshotAvatarData = oldMsg.senderAvatarData
    )
    assertEquals("animal_fox", liveKey)
    assertNull(liveData)

    // Connected Pyramid owner list prioritizes primary owner, then pinned, then sorted friends without duplicates
    val targetOwners = com.example.data.buildConnectedPyramidOwnerIds(
      primaryOwnerId = "me",
      pinnedFriendIds = listOf("me", "f2", "f2", " ", "f1"),
      friendIds = setOf("f3", "f1", "me", "f4"),
      maxCount = 4
    )
    assertEquals(listOf("me", "f2", "f1", "f3"), targetOwners)

    // Cross-pyramid message merge deduplicates by (ownerId, id) and preserves chronological order across friends
    val msgFromMe = oldMsg.copy(
      id = "m_me",
      ownerId = "me",
      senderId = "me",
      text = "Kumusta pyramid!",
      createdAt = com.google.firebase.Timestamp(200L, 0)
    )
    val msgFromFriend = com.example.data.ProfilePyramidMessage(
      id = "m_f1",
      ownerId = "f1",
      senderId = "f1",
      senderName = "Maria",
      text = "Okay naman dito sa pyramid!",
      createdAt = com.google.firebase.Timestamp(100L, 0)
    )
    val msgFromFriendDupBetter = msgFromFriend.copy(seenBy = listOf("f1", "me"))
    val msgPending = com.example.data.ProfilePyramidMessage(
      id = "m_pending",
      ownerId = "f2",
      senderId = "f2",
      senderName = "Jose",
      text = "Just sent!",
      createdAt = null
    )
    val merged = com.example.data.mergePyramidConnectionMessages(
      listOf(
        listOf(msgFromMe, msgFromFriend),
        listOf(msgFromFriendDupBetter, msgPending)
      )
    )
    assertEquals(listOf("m_f1", "m_me", "m_pending"), merged.map { it.id })
    assertEquals(listOf("f1", "me"), merged.first().seenBy)
  }

  @Test
  fun pyramidQuizRaceEngineAndBulkImport_workCleanly() {
    // 1. AI cap strictly 1..50; Custom Admin allows 100+ up to 250
    assertEquals(1, com.example.data.clampAiQuizQuestionCount(0))
    assertEquals(50, com.example.data.clampAiQuizQuestionCount(50))
    assertEquals(50, com.example.data.clampAiQuizQuestionCount(120))
    assertEquals(1, com.example.data.clampCustomQuizQuestionCount(0))
    assertEquals(100, com.example.data.clampCustomQuizQuestionCount(100))
    assertEquals(150, com.example.data.clampCustomQuizQuestionCount(150))
    assertEquals(250, com.example.data.clampCustomQuizQuestionCount(400))

    // 2. Multiple choice A/B/C/D and Identification matching (case, spaces, punctuation, synonyms)
    val mcQuestion = com.example.data.PyramidQuizQuestion(
      id = "q1",
      prompt = "Capital of the Philippines?",
      type = com.example.data.QuizQuestionType.MULTIPLE_CHOICE.name,
      options = listOf("Cebu", "Manila", "Davao", "Baguio"),
      correctIndex = 1
    )
    assertTrue(com.example.data.isQuizAnswerCorrect(mcQuestion, chosenOptionIndex = 1))
    assertFalse(com.example.data.isQuizAnswerCorrect(mcQuestion, chosenOptionIndex = 0))
    assertFalse(com.example.data.isQuizAnswerCorrect(mcQuestion, chosenOptionIndex = 99))

    val idQuestion = com.example.data.PyramidQuizQuestion(
      id = "q2",
      prompt = "Who wrote Noli Me Tangere?",
      type = com.example.data.QuizQuestionType.IDENTIFICATION.name,
      acceptedAnswer = "Jose Rizal | Dr. Jose Rizal"
    )
    assertTrue(com.example.data.isQuizAnswerCorrect(idQuestion, typedAnswer = "  jose   rizal! "))
    assertTrue(com.example.data.isQuizAnswerCorrect(idQuestion, typedAnswer = "dr. jose rizal"))
    assertFalse(com.example.data.isQuizAnswerCorrect(idQuestion, typedAnswer = "Andres Bonifacio"))

    // 3. Kahoot points: 0 when wrong; faster + streak gives higher points
    assertEquals(0L, com.example.data.computeKahootPoints(false, 15_000L, 20_000L, 3L))
    val fastPoints = com.example.data.computeKahootPoints(true, 18_000L, 20_000L, 2L)
    val slowPoints = com.example.data.computeKahootPoints(true, 2_000L, 20_000L, 0L)
    assertTrue(fastPoints > slowPoints)
    assertTrue(fastPoints >= 1000L)

    // 4. Elimination preserves player's earned score on the ranking dashboard and orders accurately
    val eliminatedHighScorer = com.example.data.PyramidQuizPlayer(
      userId = "u1",
      nickname = "QuickFox",
      animalKey = com.example.data.QuizAnimal.FOX.key,
      score = 2400L,
      correctCount = 2L,
      wrongCount = 1L,
      eliminated = true,
      answeredQuestionIndices = listOf(0L, 1L, 2L)
    )
    val activeLeader = com.example.data.PyramidQuizPlayer(
      userId = "u2",
      nickname = "CleverOwl",
      animalKey = com.example.data.QuizAnimal.OWL.key,
      score = 3100L,
      correctCount = 3L,
      wrongCount = 0L,
      eliminated = false,
      answeredQuestionIndices = listOf(0L, 1L, 2L)
    )
    val ranked = com.example.data.rankQuizPlayers(listOf(eliminatedHighScorer, activeLeader))
    assertEquals(listOf("u2", "u1"), ranked.map { it.userId })
    assertEquals(2400L, ranked[1].score)
    assertTrue(ranked[1].eliminated)
    val leaderProgress = com.example.data.computeRacerTrackProgress(activeLeader, questionCount = 5, topScore = 3100L)
    val eliminatedProgress = com.example.data.computeRacerTrackProgress(eliminatedHighScorer, questionCount = 5, topScore = 3100L)
    assertTrue(leaderProgress > eliminatedProgress)
    assertTrue(eliminatedProgress in 0.06f..0.94f)

    // 5. Group chat invite formatting and angelryn://pyramid-quiz/{id} deep-link parsing
    val formattedMsg = com.example.data.formatQuizShareMessage(
      roomId = "qrm_abc123",
      title = "Science Battle",
      topic = "Biology",
      questionCount = 25
    )
    val parsedFromMarker = com.example.data.parseQuizShareMessage(formattedMsg)
    assertNotNull(parsedFromMarker)
    assertEquals("qrm_abc123", parsedFromMarker!!.roomId)
    assertTrue(parsedFromMarker.titleLine.contains("Science Battle"))

    val parsedFromRawLink = com.example.data.parseQuizShareMessage("Join now: angelryn://pyramid-quiz/room_987654")
    assertNotNull(parsedFromRawLink)
    assertEquals("room_987654", parsedFromRawLink!!.roomId)
    assertNull(com.example.data.parseQuizShareMessage("Just a normal group message"))

    // 6. Bulk Custom Admin parser supports importing 110 mixed A/B/C/D and Identification lines
    val bulkText = buildString {
      for (i in 1..60) {
        appendLine("MC Question $i | OptA | OptB | OptC | OptD | B")
      }
      for (i in 61..110) {
        appendLine("ID: Identification Question $i | Answer$i")
      }
    }
    val imported = com.example.data.parseBulkCustomQuizLines(bulkText)
    assertEquals(110, imported.size)
    assertEquals(com.example.data.QuizQuestionType.MULTIPLE_CHOICE, imported[0].typeEnum())
    assertEquals(1, imported[0].correctIndex)
    assertEquals(com.example.data.QuizQuestionType.IDENTIFICATION, imported[60].typeEnum())
    assertEquals("Answer61", imported[60].acceptedAnswer)

    // 7. Public Feed summary podium formatting
    val room = com.example.data.PyramidQuizRoom(
      id = "qrm_abc123",
      title = "Midterm Review Race",
      topic = "World History",
      questionCount = 5L,
      eliminateOnWrong = true,
      hostName = "Teacher Ana"
    )
    val (postTitle, postBody) = com.example.data.buildQuizFeedSummaryPost(room, ranked)
    assertTrue(postTitle.contains("Midterm Review Race"))
    assertTrue(postBody.contains("CleverOwl"))
    assertTrue(postBody.contains("QuickFox"))
    assertTrue(postBody.contains("(Eliminated)"))
    assertTrue(postBody.contains("#PyramidQuiz"))
  }

  @Test
  fun mediaPostFallbackAndVideoUriValidation_workCleanly() {
    assertEquals(
      "Sunset Spoken Word",
      com.example.data.resolvePostBodyWithMediaFallback("", title = "Sunset Spoken Word", mediaType = "VIDEO")
    )
    assertEquals(
      "Shared a spoken-word video reel on ANGELRYN.",
      com.example.data.resolvePostBodyWithMediaFallback("   ", title = "", mediaType = "VIDEO")
    )
    assertEquals(
      "Shared a photo reel on ANGELRYN.",
      com.example.data.resolvePostBodyWithMediaFallback("", title = "", mediaType = "IMAGE")
    )
    assertEquals(
      "Explicit verse body",
      com.example.data.resolvePostBodyWithMediaFallback("  Explicit verse body ", title = "Title", mediaType = "VIDEO")
    )
    assertEquals("", com.example.data.resolvePostBodyWithMediaFallback("  ", title = "", mediaType = "NONE"))

    assertEquals(1L, com.example.data.clampVideoDurationSec(0L, mediaType = "VIDEO", postTypeName = PostType.VIDEO.name))
    assertEquals(125L, com.example.data.clampVideoDurationSec(125L, mediaType = "VIDEO", postTypeName = PostType.VIDEO.name))
    assertEquals(86400L, com.example.data.clampVideoDurationSec(999999L, mediaType = "VIDEO", postTypeName = PostType.VIDEO.name))
    assertEquals(45L, com.example.data.clampVideoDurationSec(0L, mediaType = "NONE", postTypeName = PostType.VIDEO.name))
    assertEquals(0L, com.example.data.clampVideoDurationSec(0L, mediaType = "NONE", postTypeName = PostType.POEM.name))

    assertTrue(com.example.data.isPlayableVideoUriFormat("https://cdn.angelryn.app/clip.mp4"))
    assertTrue(com.example.data.isPlayableVideoUriFormat("file:///data/user/0/app/files/reels/reel_1.mp4"))
    assertTrue(com.example.data.isPlayableVideoUriFormat("content://media/picker/0/123"))
    assertFalse(com.example.data.isPlayableVideoUriFormat(null))
    assertFalse(com.example.data.isPlayableVideoUriFormat("   "))
    assertFalse(com.example.data.isPlayableVideoUriFormat("invalid://scheme"))
  }

  @Test
  fun quizRoomIdExtraction_tenSecondRanking_andNotesResultBuilders_workCleanly() {
    // 1. Room ID extraction from deep link, Room ID text, or bare ID
    assertEquals("pquiz_abc123", com.example.data.extractQuizRoomIdFromInput("angelryn://pyramid-quiz/pquiz_abc123"))
    assertEquals("pquiz_xyz789", com.example.data.extractQuizRoomIdFromInput("Join my quiz! Room ID: pquiz_xyz789"))
    assertEquals("pquiz_9988", com.example.data.extractQuizRoomIdFromInput("  pquiz_9988  "))
    assertNull(com.example.data.extractQuizRoomIdFromInput("   "))

    // 2. 10-second ranking phase & per-second countdown
    val rankRoom = com.example.data.PyramidQuizRoom(
      id = "pquiz_rank1",
      title = "Literary Finals",
      topic = "Poetry",
      questionCount = 10L,
      status = "PLAYING",
      phase = "RANKING",
      rankingEndsAtMs = 20_000L,
      hostName = "Teacher Ana"
    )
    assertTrue(rankRoom.isRankingPhase())
    assertFalse(rankRoom.copy(phase = "QUESTION").isRankingPhase())
    assertEquals(10, com.example.data.computeQuizCountdownSeconds(20_000L, 10_000L, com.example.data.PYRAMID_QUIZ_RANK_SECONDS))
    assertEquals(7, com.example.data.computeQuizCountdownSeconds(20_000L, 13_500L, com.example.data.PYRAMID_QUIZ_RANK_SECONDS))
    assertEquals(1, com.example.data.computeQuizCountdownSeconds(20_000L, 19_900L, com.example.data.PYRAMID_QUIZ_RANK_SECONDS))
    assertEquals(0, com.example.data.computeQuizCountdownSeconds(20_000L, 20_500L, com.example.data.PYRAMID_QUIZ_RANK_SECONDS))

    // 3. Invite Feed Post includes Room ID & clickable invite link
    val (inviteTitle, inviteBody, inviteTags) = com.example.data.buildQuizInviteFeedPost(rankRoom)
    assertTrue(inviteTitle.contains("Literary Finals"))
    assertTrue(inviteBody.contains("pquiz_rank1"))
    assertTrue(inviteBody.contains("angelryn://pyramid-quiz/pquiz_rank1"))
    assertNotNull(com.example.data.parseQuizShareMessage(inviteBody))
    assertTrue("#PyramidQuiz" in inviteTags)

    // 4. Private Note & Group Scoreboard formatters preserve rankings & scores
    val players = listOf(
      com.example.data.PyramidQuizPlayer(userId = "u1", nickname = "FoxRacer", animalKey = "FOX", score = 2500L, correctCount = 3L, wrongCount = 0L),
      com.example.data.PyramidQuizPlayer(userId = "u2", nickname = "OwlRacer", animalKey = "OWL", score = 1200L, correctCount = 1L, wrongCount = 2L, eliminated = true)
    )
    val (noteTitle, noteBody) = com.example.data.buildQuizPrivateNoteTitleAndBody(rankRoom, players)
    assertTrue(noteTitle.contains("Literary Finals"))
    assertTrue(noteBody.contains("pquiz_rank1"))
    assertTrue(noteBody.contains("FoxRacer"))
    assertTrue(noteBody.contains("2500 pts"))
    assertTrue(noteBody.contains("OwlRacer"))
    assertTrue(noteBody.contains("[Eliminated]"))

    val groupScoreMsg = com.example.data.buildQuizGroupScoreShareMessage(rankRoom, players)
    assertTrue(groupScoreMsg.contains("pquiz_rank1"))
    assertTrue(groupScoreMsg.contains("FoxRacer"))
    assertTrue(groupScoreMsg.contains("2500 pts"))
  }

  @Test
  fun youtubeMusicShareGoogleAndUrlParsing_workCleanly() {
    val svc = com.example.ui.components.YouTubeMusicService

    // 1. Extract URL even from copied share text like "Source: YouTube Music https://share.google/..."
    assertEquals(
      "https://share.google/X4xYAbippaGzxnKV2",
      svc.extractUrlCandidate("Source: YouTube Music https://share.google/X4xYAbippaGzxnKV2")
    )
    assertEquals(
      "https://music.youtube.com/watch?v=dQw4w9WgXcQ&si=abc123",
      svc.extractUrlCandidate("Listen here (https://music.youtube.com/watch?v=dQw4w9WgXcQ&si=abc123).")
    )

    // 2. Direct & nested YouTube ID extraction across music.youtube.com, shorts, embed, and google.com/url?q=
    assertEquals("dQw4w9WgXcQ", svc.extractVideoIdFromUrl("https://music.youtube.com/watch?v=dQw4w9WgXcQ&si=xyz"))
    assertEquals("dQw4w9WgXcQ", svc.extractVideoIdFromUrl("https://youtube.com/shorts/dQw4w9WgXcQ?feature=share"))
    assertEquals("dQw4w9WgXcQ", svc.extractVideoIdFromUrl("https://youtu.be/dQw4w9WgXcQ?t=42"))
    assertEquals(
      "dQw4w9WgXcQ",
      svc.extractVideoIdFromUrl("https://www.google.com/url?q=https%3A%2F%2Fmusic.youtube.com%2Fwatch%3Fv%3DdQw4w9WgXcQ")
    )

    // 3. Parse share.google / redirect HTML pages via og:url, canonical, refresh, or clean og:title fallback
    val ogUrlHtml = """
      <html><head>
        <meta property="og:url" content="https://music.youtube.com/watch?v=kJQP7kiw5Fk&feature=share">
        <title>Despacito - YouTube Music</title>
      </head></html>
    """.trimIndent()
    val parsedOg = svc.parseShareHtmlForYouTubeOrTitle(ogUrlHtml)
    assertEquals("kJQP7kiw5Fk", parsedOg.videoId)

    val titleOnlyHtml = """
      <html><head>
        <meta property="og:title" content="Ikaw Lamang - Silent Sanctuary - YouTube Music">
      </head><body></body></html>
    """.trimIndent()
    val parsedTitle = svc.parseShareHtmlForYouTubeOrTitle(titleOnlyHtml)
    assertNull(parsedTitle.videoId)
    assertEquals("Ikaw Lamang - Silent Sanctuary", parsedTitle.extractedQuery)

    // Generic boilerplate titles must be ignored so we don't search "Google" or "Share"
    val genericHtml = "<html><head><title>Google</title></head></html>"
    val parsedGeneric = svc.parseShareHtmlForYouTubeOrTitle(genericHtml)
    assertNull(parsedGeneric.videoId)
    assertNull(parsedGeneric.extractedQuery)

    // Playable music ID validation accepts both 11-char YT IDs and fallback preview IDs
    assertTrue(svc.isPlayableMusicId("dQw4w9WgXcQ"))
    assertTrue(svc.isPlayableMusicId("it_1440857781"))
    assertFalse(svc.isPlayableMusicId("bad"))
  }

  @Test
  fun feedRankingWithFriendsAndVisibility_worksCorrectly() {
    val friendFollowersPost = com.example.data.Post(
      id = "fp1",
      authorId = "friend_1",
      visibility = "FOLLOWERS",
      createdAt = com.google.firebase.Timestamp(2000L, 0)
    )
    val strangerFollowersPost = com.example.data.Post(
      id = "sp1",
      authorId = "stranger_1",
      visibility = "FOLLOWERS",
      createdAt = com.google.firebase.Timestamp(3000L, 0)
    )
    val publicOtherPost = com.example.data.Post(
      id = "pp1",
      authorId = "stranger_2",
      visibility = "PUBLIC",
      createdAt = com.google.firebase.Timestamp(1000L, 0)
    )

    // Friends' FOLLOWERS posts are visible to friends in BOTH For You and Following tabs,
    // while strangers' FOLLOWERS posts remain hidden.
    val followingRanked = com.example.ui.screens.rankFeedPosts(
      posts = listOf(friendFollowersPost, strangerFollowersPost, publicOtherPost),
      tab = com.example.ui.screens.FeedDiscoveryTab.FOLLOWING,
      followingIds = emptySet(),
      currentUserId = "me",
      blockedUserIds = emptyList(),
      contentFilter = "All",
      refreshSeed = 0,
      friendIds = setOf("friend_1")
    )
    assertEquals(listOf("fp1"), followingRanked.map { it.id })

    val latestRanked = com.example.ui.screens.rankFeedPosts(
      posts = listOf(friendFollowersPost, strangerFollowersPost, publicOtherPost),
      tab = com.example.ui.screens.FeedDiscoveryTab.LATEST,
      followingIds = emptySet(),
      currentUserId = "me",
      blockedUserIds = emptyList(),
      contentFilter = "All",
      refreshSeed = 0,
      friendIds = setOf("friend_1")
    )
    assertEquals(listOf("fp1", "pp1"), latestRanked.map { it.id })

    // Refresh seed rotates For You ordering when multiple posts exist
    val manyPublic = (1..6).map { i ->
      com.example.data.Post(
        id = "pub_$i",
        authorId = "u_$i",
        visibility = "PUBLIC",
        createdAt = com.google.firebase.Timestamp(1000L + i, 0)
      )
    }
    val initialForYou = com.example.ui.screens.rankFeedPosts(
      posts = manyPublic,
      tab = com.example.ui.screens.FeedDiscoveryTab.FOR_YOU,
      followingIds = emptySet(),
      currentUserId = "me",
      blockedUserIds = emptyList(),
      contentFilter = "All",
      refreshSeed = 0,
      friendIds = setOf("friend_1")
    )
    val refreshedForYou = com.example.ui.screens.rankFeedPosts(
      posts = manyPublic,
      tab = com.example.ui.screens.FeedDiscoveryTab.FOR_YOU,
      followingIds = emptySet(),
      currentUserId = "me",
      blockedUserIds = emptyList(),
      contentFilter = "All",
      refreshSeed = 1,
      friendIds = setOf("friend_1")
    )
    assertEquals(initialForYou.size, refreshedForYou.size)
    assertNotEquals(initialForYou.map { it.id }, refreshedForYou.map { it.id })
  }
}
