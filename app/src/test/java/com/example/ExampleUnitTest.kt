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
import com.example.data.formatMmSs
import com.example.data.isCurrentlyOnline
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
}
