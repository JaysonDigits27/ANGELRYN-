package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val PYRAMID_SEAT_COUNT = 12

/**
 * 12-Seat Pyramid ("Tatsulok") tier layout:
 * Row 1 (Apex / Crown): Seat 1 (1 seat)
 * Row 2 (Royal Tier): Seats 2, 3 (2 seats)
 * Row 3 (Challengers): Seats 4, 5, 6, 7 (4 seats)
 * Row 4 (Open Stage): Seats 8, 9, 10, 11, 12 (5 seats)
 * Total = 1 + 2 + 4 + 5 = 12 seats.
 */
val PYRAMID_ROW_SEAT_NUMBERS: List<List<Int>> = listOf(
    listOf(1),
    listOf(2, 3),
    listOf(4, 5, 6, 7),
    listOf(8, 9, 10, 11, 12)
)

enum class PyramidStatus {
    LIVE, ENDED;

    companion object {
        fun fromRaw(raw: String): PyramidStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: LIVE
    }
}

enum class PyramidCheerGift(
    val label: String,
    val emoji: String,
    val points: Long
) {
    CLAP("Clap", "👏", 5L),
    FIRE("Fire", "🔥", 10L),
    STAR("Star", "⭐", 20L),
    CROWN("Crown", "👑", 50L);

    companion object {
        fun fromRaw(raw: String): PyramidCheerGift =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CLAP
    }
}

@Keep
@IgnoreExtraProperties
data class PyramidSeat(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val seatNumber: Long = 1L,
    val userId: String = "",
    val displayName: String = "",
    val username: String = "",
    val avatarKey: String = "quill_navy",
    val avatarData: String? = null,
    val score: Long = 0L,
    val muted: Boolean = false,
    val speaking: Boolean = false,
    val latestAudioData: String? = null,
    val latestAudioSec: Long = 0L,
    val latestAudioAtMs: Long = 0L,
    val joinedAtMs: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PyramidRoom(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = "Voice Battle",
    val hostId: String = "",
    val hostName: String = "",
    val hostUsername: String = "",
    val hostAvatarKey: String = "quill_navy",
    val hostAvatarData: String? = null,
    val status: String = PyramidStatus.LIVE.name,
    val roundNumber: Long = 1L,
    val roundDurationSec: Long = 180L,
    val roundEndsAtMs: Long = 0L,
    val winnerUserId: String = "",
    val winnerName: String = "",
    val viewerCount: Long = 1L,
    val likesCount: Long = 0L,
    val hostActive: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun PyramidRoom.isActivelyLiveForFeed(nowMs: Long = System.currentTimeMillis()): Boolean {
    if (status != PyramidStatus.LIVE.name) return false
    if (!hostActive) return false
    if (roundEndsAtMs > 0L && roundEndsAtMs <= nowMs) return false
    val lastTouchMs = updatedAt?.toDate()?.time
    if (lastTouchMs != null && (nowMs - lastTouchMs) > 6L * 3_600_000L) return false
    return true
}

fun formatPyramidDurationLabel(durationSec: Long): String = when {
    durationSec <= 0L -> "No Limit"
    durationSec >= 3600L && durationSec % 3600L == 0L -> "${durationSec / 3600L}h"
    durationSec >= 60L -> "${durationSec / 60L}m"
    else -> "${durationSec}s"
}

@Keep
@IgnoreExtraProperties
data class PyramidChatMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderAvatarKey: String = "quill_navy",
    val messageType: String = "CHAT", // CHAT | CHEER | SYSTEM | VOICE
    val targetSeatNumber: Long = 0L,
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PyramidJoinRequest(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val username: String = "",
    val avatarKey: String = "quill_navy",
    val avatarData: String? = null,
    val preferredSeatNumber: Long = 0L,
    val status: String = "PENDING", // PENDING | APPROVED | DECLINED
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun rankPyramidSeats(seats: List<PyramidSeat>): List<PyramidSeat> =
    seats
        .filter { it.userId.isNotBlank() && it.seatNumber in 1L..PYRAMID_SEAT_COUNT.toLong() }
        .distinctBy { it.seatNumber }
        .sortedWith(
            compareByDescending<PyramidSeat> { it.score }
                .thenBy { it.joinedAtMs }
                .thenBy { it.seatNumber }
        )

fun computePyramidWinner(seats: List<PyramidSeat>): PyramidSeat? =
    rankPyramidSeats(seats).firstOrNull { it.score > 0L } ?: rankPyramidSeats(seats).firstOrNull()

fun pyramidTierLabel(seatNumber: Int): String = when (seatNumber) {
    1 -> "Apex Champion"
    2, 3 -> "Royal Tier"
    4, 5, 6, 7 -> "Challengers"
    else -> "Open Stage"
}
