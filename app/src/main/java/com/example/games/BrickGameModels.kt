package com.example.games

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val BRICK_COLS = 10
const val BRICK_ROWS = 20
const val MAX_BRICK_LEVEL = 300

enum class BrickGameType(
    val number: Int,
    val title: String,
    val shortTitle: String,
    val emoji: String,
    val description: String,
    val actionLabel: String,
    val category: String,
    val bestForVs: Boolean = false
) {
    // Original 10 Classics
    BLOCK_DROP(1, "Block Drop (Tetris)", "Block Drop", "🧱", "Falling blocks puzzle — clear lines & master 300 levels!", "ROTATE", "Puzzle"),
    ROAD_RACER(2, "Road Racer", "Road Racer", "🏎️", "Dodge oncoming cars as the highway speeds up to Lv 300!", "BOOST", "Arcade"),
    TANK_BATTLE(3, "Tank Battle", "Tank Battle", "🛡️", "Top-down grid combat vs enemy tanks & destructible walls!", "FIRE", "Action"),
    SNAKE(4, "Snake", "Snake", "🐍", "Eat dots, grow longer, survive tight high-speed levels!", "TURN", "Arcade"),
    BRICK_BREAKER(5, "Brick Breaker", "Breaker", "🏓", "Paddle-and-ball brick smashing across 300 stages!", "LAUNCH", "Arcade"),
    SKY_BOMBER(6, "Sky Bomber", "Sky Bomber", "✈️", "Drop bombs with sharp timing to flatten towers!", "DROP", "Action"),
    FROG_PATH(7, "Frog Path", "Frog Path", "🐸", "Cross busy lanes safely without getting squished!", "HOP", "Arcade"),
    ALIEN_ATTACK(8, "Alien Attack", "Alien Attack", "👾", "Wave-based retro space arcade shooting!", "FIRE", "Action"),
    WALL_SHOOTER(9, "Wall Shooter", "Wall Shooter", "🔫", "Blast advancing brick walls before they reach you!", "SHOOT", "Action"),
    BOX_PUSHER(10, "Box Pusher", "Box Pusher", "📦", "300 solvable Sokoban block-pushing brainteasers!", "UNDO", "Puzzle"),

    // 20 New Brick Game 9999 Classics (Total: 30)
    BRICK_MATCH(11, "Brick Match (Columns)", "Brick Match", "💎", "Drop & rotate 3-block stacks to match 3 in any line!", "CYCLE", "Puzzle"),
    PINBALL(12, "Pinball", "Pinball", "🎯", "Classic LCD table with twin flippers & bumper points!", "FLIP", "Arcade"),
    SUBMARINE_ATTACK(13, "Submarine Attack", "Sub Attack", "🚢", "Drop depth charges from your ship onto passing subs!", "BOMB", "Action"),
    FLAPPY_BRICK(14, "Flappy Brick", "Flappy Brick", "🐤", "Tap to flap your pixel bird through narrow wall gaps!", "FLAP", "Arcade"),
    SIMON_SAYS(15, "Simon Says (Memory)", "Simon Says", "🧠", "Memorize flashing blocks & repeat the exact sequence!", "CHECK", "Puzzle"),
    WHACK_A_BRICK(16, "Whack-a-Brick", "Whack Brick", "🔨", "Whack pop-up blocks fast before they vanish!", "WHACK", "Arcade"),
    PING_PONG(17, "Ping Pong (Pong)", "Ping Pong", "🏓", "Top & bottom paddles volley the ball — top VS game!", "SMASH", "Sports", true),
    SPACE_DODGE(18, "Space Dodge (Meteor)", "Space Dodge", "☄️", "Pilot your ship through accelerating meteor showers!", "DASH", "Action"),
    BRIDGE_BUILDER(19, "Bridge Builder", "Bridge Build", "🌉", "Hold or tap to extend bridges across cliff gaps!", "BUILD", "Arcade"),
    COLOR_FLOOD(20, "Color/Pattern Fill", "Flood Fill", "🎨", "Swap patterns to flood the entire LCD in limited moves!", "FILL", "Puzzle"),
    LASER_DEFLECTOR(21, "Laser Deflector", "Laser Mirror", "🔦", "Place angled mirrors (/ \\) to bounce the laser to target!", "MIRROR", "Puzzle"),
    ELEVATOR_JUMP(22, "Elevator Jump (Doodle)", "Doodle Jump", "🦘", "Bounce higher across moving platforms without falling!", "BOOST", "Arcade"),
    PENALTY_SHOOTOUT(23, "Penalty Shootout", "Soccer PK", "⚽", "Time your kick past the moving goalkeeper block!", "KICK", "Sports"),
    BASKETBALL_HOOP(24, "Basketball Hoop", "Hoop Shot", "🏀", "Aim the moving hoop at the top & shoot for swishes!", "SHOOT", "Sports"),
    MAZE_RUNNER(25, "Maze Runner (Pac-Brick)", "Maze Runner", "🟡", "Chomp every dot in the maze while dodging enemy blocks!", "DASH", "Arcade"),
    TOWER_STACKER(26, "Tower Stacker", "Tower Stack", "🏗️", "Drop moving bars cleanly — overhangs get sliced off!", "STACK", "Arcade"),
    MINE_SWEEPER(27, "Mine Sweeper", "Minesweeper", "💣", "Reveal safe tiles using clues & avoid hidden bombs!", "OPEN", "Puzzle"),
    RIVER_RAID(28, "River Raid", "River Raid", "🛩️", "Fly through narrow rivers, refuel, blast bridges & boats!", "FIRE", "Action"),
    DUCK_HUNT(29, "Duck Hunt (Target)", "Duck Hunt", "🦆", "Track & shoot fast flying targets before they escape!", "SHOOT", "Action"),
    CONNECT_FOUR(30, "Connect Four (4-Row)", "Connect 4", "🔴", "Drop pieces to connect 4 in a row vs Bot or 1v1!", "DROP", "Puzzle", true);

    companion object {
        fun fromRaw(raw: String): BrickGameType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BLOCK_DROP

        fun findByTitleOrRaw(text: String): BrickGameType? {
            if (text.isBlank()) return null
            entries.firstOrNull { it.name.equals(text, ignoreCase = true) }?.let { return it }
            return entries.firstOrNull {
                text.contains(it.shortTitle, ignoreCase = true) || text.contains(it.title, ignoreCase = true)
            }
        }
    }
}

enum class BrickGameMode(val label: String, val badge: String) {
    SOLO("1 Player", "1P"),
    VS_BOT("1P vs Bot", "VS BOT"),
    VS_PLAYER("1P vs 1P", "1V1");

    companion object {
        fun fromRaw(raw: String): BrickGameMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SOLO
    }
}

enum class BrickInput {
    UP, DOWN, LEFT, RIGHT, ACTION
}

data class BrickSnapshot(
    val cols: Int = BRICK_COLS,
    val rows: Int = BRICK_ROWS,
    // 0 empty, 1 solid, 2 active/bright, 3 hollow/outline, 4 slash/alt-A, 5 diamond/dot, 6 cross/alt-B
    val grid: IntArray = IntArray(BRICK_COLS * BRICK_ROWS),
    val score: Long = 0L,
    val lines: Int = 0,
    val level: Int = 1,
    val lives: Int = 3,
    val gameOver: Boolean = false,
    val victory: Boolean = false,
    val statusText: String = "",
    val nextPreview: List<Pair<Int, Int>> = emptyList(),
    // Optional compact text overlays drawn inside cells (used by Mine Sweeper clues & Simon labels)
    val cellLabels: Map<Int, String> = emptyMap()
) {
    fun cellAt(x: Int, y: Int): Int {
        if (x !in 0 until cols || y !in 0 until rows) return 0
        return grid[y * cols + x]
    }
}

data class BrickReplayFrame(
    val elapsedMs: Long,
    val score: Long,
    val level: Int,
    val grid: ByteArray
)

data class BrickReplay(
    val gameType: BrickGameType,
    val mode: BrickGameMode,
    val finalScore: Long,
    val totalDurationMs: Long,
    val frames: List<BrickReplayFrame>,
    val voiceAudioBase64: String? = null,
    val voiceDurationSec: Long = 0L
)

data class BrickGamePostMeta(
    val gameType: BrickGameType,
    val score: Long,
    val bestScore: Long,
    val level: Int,
    val mode: BrickGameMode,
    val opponentName: String? = null,
    val opponentScore: Long? = null,
    val recordedFrames: Int = 0,
    val previewGrid: String = "",
    val voiceAudioBase64: String? = null,
    val voiceDurationSec: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class BrickMatchRoom(
    @DocumentId val id: String = "",
    val gameType: String = BrickGameType.BLOCK_DROP.name,
    val status: String = "WAITING", // WAITING | DECLINED | PLAYING | FINISHED
    val invitedFriendId: String = "",
    val invitedFriendName: String = "",
    val hostId: String = "",
    val hostName: String = "",
    val hostAvatarKey: String = "quill_navy",
    val hostScore: Long = 0L,
    val hostAlive: Boolean = true,
    val hostGrid: String = "",
    val hostLevel: Long = 1L,
    val hostMuted: Boolean = false,
    val hostAudioData: String? = null,
    val hostAudioSec: Long = 0L,
    val hostAudioAtMs: Long = 0L,
    val guestId: String = "",
    val guestName: String = "",
    val guestAvatarKey: String = "quill_navy",
    val guestScore: Long = 0L,
    val guestAlive: Boolean = true,
    val guestGrid: String = "",
    val guestLevel: Long = 1L,
    val guestMuted: Boolean = false,
    val guestAudioData: String? = null,
    val guestAudioSec: Long = 0L,
    val guestAudioAtMs: Long = 0L,
    val winnerId: String = "",
    val inviteCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun encodeBrickPreviewGrid(grid: IntArray): String {
    val sb = StringBuilder(BRICK_COLS * BRICK_ROWS)
    for (i in 0 until BRICK_COLS * BRICK_ROWS) {
        val v = if (i < grid.size) grid[i].coerceIn(0, 6) else 0
        sb.append(('0'.code + v).toChar())
    }
    return sb.toString()
}

fun decodeBrickPreviewGrid(encoded: String): IntArray {
    val out = IntArray(BRICK_COLS * BRICK_ROWS)
    val len = minOf(encoded.length, out.size)
    for (i in 0 until len) {
        val d = encoded[i] - '0'
        out[i] = if (d in 0..6) d else 0
    }
    return out
}

fun buildBrickScorePostTitle(game: BrickGameType, score: Long, mode: BrickGameMode): String =
    "${game.emoji} ${game.shortTitle}: $score pts (${mode.badge})"

fun buildBrickScorePostBody(
    game: BrickGameType,
    score: Long,
    bestScore: Long,
    level: Int,
    mode: BrickGameMode,
    opponentName: String? = null,
    opponentScore: Long? = null,
    recordedFrames: Int = 0,
    voiceDurationSec: Long = 0L
): String = buildString {
    append("Just scored $score points in ${game.title} [${mode.label}] on ANGELRYN Brick Game 9999! 🎮\n")
    append("• Level Reached: $level / $MAX_BRICK_LEVEL\n")
    append("• Personal Best: $bestScore pts\n")
    if (opponentName != null && opponentScore != null) {
        val result = when {
            score > opponentScore -> "VICTORY 🏆"
            score < opponentScore -> "DEFEAT"
            else -> "DRAW 🤝"
        }
        append("• Match Result vs $opponentName: $score vs $opponentScore ($result)\n")
    }
    if (recordedFrames > 0) {
        append("• Recorded gameplay: $recordedFrames frames captured!\n")
    }
    if (voiceDurationSec > 0L) {
        append("• Voice commentary attached (${voiceDurationSec}s) 🎙️\n")
    }
    append("Tap \"Play Now\" below to challenge my score!")
}
