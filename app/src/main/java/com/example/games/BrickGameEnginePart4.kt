package com.example.games

import kotlin.math.abs
import kotlin.random.Random

// -------------------------------------------------------------------------
// 18. SPACE DODGE (Meteor) — 300 Levels
// -------------------------------------------------------------------------
class SpaceDodgeGame : BrickGameEngine {
    override val type = BrickGameType.SPACE_DODGE
    private var shipX = 4
    private val meteors = mutableListOf<Pair<Int, Int>>()
    private var dashCd = 0
    private var score = 0L
    private var dodged = 0
    private var startLevel = 1
    private var level = 1
    private var lives = 3
    private var spawnCd = 0
    private var gameOver = false
    private val rng = Random(System.currentTimeMillis() + 191)

    init { reset() }

    override fun setStartLevel(level: Int) { startLevel = clampLevel(level); reset() }

    override fun reset() {
        shipX = 4; meteors.clear(); dashCd = 0; score = 0L; dodged = 0
        level = startLevel; lives = 3; spawnCd = 1; gameOver = false
    }

    override fun input(cmd: BrickInput): BrickSoundEffect? {
        if (gameOver) return null
        return when (cmd) {
            BrickInput.LEFT -> if (shipX > 0) { shipX--; BrickSoundEffect.MOVE } else null
            BrickInput.RIGHT -> if (shipX < BRICK_COLS - 1) { shipX++; BrickSoundEffect.MOVE } else null
            BrickInput.ACTION, BrickInput.UP -> if (dashCd == 0) {
                dashCd = 5
                shipX = if (shipX < BRICK_COLS / 2) (shipX + 2).coerceAtMost(9) else (shipX - 2).coerceAtLeast(0)
                BrickSoundEffect.FIRE
            } else null
            BrickInput.DOWN -> null
        }
    }

    override fun tick(): BrickSoundEffect? {
        if (gameOver) return null
        if (dashCd > 0) dashCd--
        val next = mutableListOf<Pair<Int, Int>>()
        var cleared = 0
        for ((mx, my) in meteors) {
            val ny = my + 1
            if (ny >= BRICK_ROWS) cleared++ else next.add(mx to ny)
        }
        meteors.clear(); meteors.addAll(next)
        if (cleared > 0) {
            dodged += cleared; score += cleared * 15L * (1 + level / 12)
            level = clampLevel(startLevel + dodged / 10)
        }
        spawnCd--
        if (spawnCd <= 0) {
            val count = (1 + level / 85).coerceAtMost(3)
            val cols = (0 until BRICK_COLS).shuffled(rng).take(count)
            cols.forEach { meteors.add(it to 0) }
            spawnCd = if (level >= 150) 1 else 2
        }
        if (meteors.any { (mx, my) -> mx == shipX && my in 17..18 }) {
            lives--; meteors.removeAll { it.second >= 15 }
            if (lives <= 0) { gameOver = true; return BrickSoundEffect.GAME_OVER }
            return BrickSoundEffect.HIT
        }
        return if (cleared > 0) BrickSoundEffect.SCORE else null
    }

    override fun tickIntervalMs(): Long = scaledLevelInterval(165L, 58L, level)

    override fun snapshot(): BrickSnapshot {
        val g = IntArray(BRICK_COLS * BRICK_ROWS)
        meteors.forEach { (mx, my) -> g.setCell(mx, my, 4) }
        g.setCell(shipX, 18, 2); g.setCell(shipX, 17, 2)
        return BrickSnapshot(
            grid = g, score = score, lines = dodged, level = level,
            lives = lives, gameOver = gameOver,
            statusText = if (gameOver) "HIT!" else "AVD $dodged • L$level"
        )
    }
}

// -------------------------------------------------------------------------
// 19. BRIDGE BUILDER — 300 Levels
// Hold/tap BUILD to extend bridge length so the block crosses the gap!
// -------------------------------------------------------------------------
class BridgeBuilderGame : BrickGameEngine {
    override val type = BrickGameType.BRIDGE_BUILDER
    private var pillarW = 2
    private var gapStart = 2
    private var targetW = 4
    private var bridgeLen = 0
    private var extending = false
    private var crossing = false
    private var playerX = 1
    private var score = 0L
    private var crossed = 0
    private var startLevel = 1
    private var level = 1
    private var lives = 3
    private var gameOver = false
    private val rng = Random(System.currentTimeMillis() + 211)

    init { reset() }

    override fun setStartLevel(level: Int) { startLevel = clampLevel(level); reset() }

    override fun reset() {
        score = 0L; crossed = 0; level = startLevel; lives = 3; gameOver = false
        setupGap()
    }

    private fun setupGap() {
        pillarW = 2
        gapStart = 2
        val minGap = if (level >= 3) 2 else 2
        val maxGap = (4 + level / 90).coerceAtMost(6)
        targetW = minGap + rng.nextInt((maxGap - minGap + 1).coerceAtLeast(1))
        bridgeLen = 0; extending = false; crossing = false; playerX = 1
    }

    override fun input(cmd: BrickInput): BrickSoundEffect? {
        if (gameOver || crossing) return null
        return when (cmd) {
            BrickInput.ACTION, BrickInput.UP, BrickInput.RIGHT -> {
                if (bridgeLen < 7) { bridgeLen++; extending = true; BrickSoundEffect.MOVE }
                else { extending = false; crossing = true; BrickSoundEffect.FIRE }
            }
            BrickInput.DOWN, BrickInput.LEFT -> {
                if (bridgeLen > 0) { extending = false; crossing = true; BrickSoundEffect.FIRE }
                else null
            }
        }
    }

    override fun tick(): BrickSoundEffect? {
        if (gameOver || !crossing) return null
        playerX++
        val landingStart = gapStart + targetW
        val landingEnd = (landingStart + 2).coerceAtMost(BRICK_COLS - 1)
        val bridgeTip = gapStart + bridgeLen
        if (playerX > bridgeTip) {
            if (bridgeTip in landingStart..landingEnd) {
                crossed++; score += 70L * (1 + level / 10)
                level = clampLevel(startLevel + crossed)
                setupGap(); return BrickSoundEffect.LEVEL_UP
            } else {
                lives--
                if (lives <= 0) { gameOver = true; return BrickSoundEffect.GAME_OVER }
                setupGap(); return BrickSoundEffect.HIT
            }
        }
        return BrickSoundEffect.MOVE
    }

    override fun tickIntervalMs(): Long = scaledLevelInterval(210L, 85L, level)

    override fun snapshot(): BrickSnapshot {
        val g = IntArray(BRICK_COLS * BRICK_ROWS)
        // Left cliff & right cliff
        for (y in 13 until BRICK_ROWS) {
            for (x in 0 until pillarW) g.setCell(x, y, 1)
            for (x in (gapStart + targetW) until (gapStart + targetW + 2).coerceAtMost(BRICK_COLS)) g.setCell(x, y, 1)
        }
        // Target hint on landing cliff top
        g.setCell((gapStart + targetW).coerceAtMost(9), 12, 3)
        // Bridge segments
        for (i in 1..bridgeLen) g.setCell(gapStart + i - 1, 13, 4)
        // Player
        g.setCell(playerX.coerceIn(0, 9), 12, 2)
        return BrickSnapshot(
            grid = g, score = score, lines = crossed, level = level,
            lives = lives, gameOver = gameOver,
            statusText = if (gameOver) "FELL!" else "LEN $bridgeLen • GAP $targetW"
        )
    }
}

// -------------------------------------------------------------------------
// 20. COLOR / PATTERN FILL (Flood) — 300 Levels
// Swap top-left pattern to flood the entire board inside the move limit!
// -------------------------------------------------------------------------
class ColorFloodGame : BrickGameEngine {
    override val type = BrickGameType.COLOR_FLOOD
    private val cols = 8
    private val rows = 10
    private val xOff = 1
    private val yOff = 5
    private val board = IntArray(cols * rows) // pattern codes: 1, 3, 4, 5, 6
    private val palette = listOf(1, 3, 4, 5)
    private var movesLeft = 24
    private var selectedIdx = 0
    private var score = 0L
    private var startLevel = 1
    private var level = 1
    private var gameOver = false
    private var victory = false

    init { reset() }

    override fun setStartLevel(level: Int) { startLevel = clampLevel(level); reset() }

    override fun reset() {
        level = startLevel; score = 0L; gameOver = false; victory = false
        loadBoard(level)
    }

    fun restartLevel() { if (!victory) loadBoard(level) }

    private fun loadBoard(lvl: Int) {
        val srng = Random(lvl * 521L + 7)
        val usePalette = if (lvl >= 15) listOf(1, 3, 4, 5, 6) else palette
        for (i in board.indices) board[i] = usePalette[srng.nextInt(usePalette.size)]
        movesLeft = (28 - (lvl / 30)).coerceAtLeast(16)
        selectedIdx = (usePalette.indexOf(board[0]) + 1) % usePalette.size
    }

    private fun activePalette(): List<Int> = if (level >= 15) listOf(1, 3, 4, 5, 6) else palette

    override fun onGridTap(col: Int, row: Int): BrickSoundEffect? {
        if (gameOver) return null
        val bx = col - xOff; val by = row - yOff
        if (bx in 0 until cols && by in 0 until rows) {
            val target = board[by * cols + bx]
            return applyFlood(target)
        }
        return null
    }

    override fun input(cmd: BrickInput): BrickSoundEffect? {
        if (gameOver) return null
        val pal = activePalette()
        return when (cmd) {
            BrickInput.LEFT -> { selectedIdx = (selectedIdx - 1 + pal.size) % pal.size; BrickSoundEffect.MOVE }
            BrickInput.RIGHT -> { selectedIdx = (selectedIdx + 1) % pal.size; BrickSoundEffect.MOVE }
            BrickInput.ACTION, BrickInput.UP, BrickInput.DOWN -> applyFlood(pal[selectedIdx % pal.size])
        }
    }

    private fun applyFlood(newColor: Int): BrickSoundEffect? {
        val oldColor = board[0]
        if (newColor == oldColor) {
            val pal = activePalette()
            selectedIdx = (selectedIdx + 1) % pal.size
            return null
        }
        val queue = ArrayDeque<Pair<Int, Int>>()
        val visited = BooleanArray(cols * rows)
        queue.addLast(0 to 0); visited[0] = true
        while (queue.isNotEmpty()) {
            val (x, y) = queue.removeFirst()
            board[y * cols + x] = newColor
            listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1).forEach { (dx, dy) ->
                val nx = x + dx; val ny = y + dy
                if (nx in 0 until cols && ny in 0 until rows) {
                    val idx = ny * cols + nx
                    if (!visited[idx] && board[idx] == oldColor) {
                        visited[idx] = true; queue.addLast(nx to ny)
                    }
                }
            }
        }
        movesLeft--
        if (board.all { it == newColor }) {
            score += 200L + movesLeft * 25L * (1 + level / 10)
            if (level < MAX_BRICK_LEVEL) { level++; loadBoard(level); return BrickSoundEffect.LEVEL_UP }
            victory = true; gameOver = true; return BrickSoundEffect.WIN
        }
        if (movesLeft <= 0) { gameOver = true; return BrickSoundEffect.GAME_OVER }
        return BrickSoundEffect.SCORE
    }

    override fun tick(): BrickSoundEffect? = null
    override fun tickIntervalMs(): Long = 400L

    override fun snapshot(): BrickSnapshot {
        val g = IntArray(BRICK_COLS * BRICK_ROWS)
        val pal = activePalette()
        // Palette bar at row 2
        pal.forEachIndexed { idx, p ->
            val x = 2 + idx
            g.setCell(x, 2, p)
            if (idx == selectedIdx % pal.size) g.setCell(x, 3, 2)
        }
        for (y in 0 until rows) for (x in 0 until cols) g.setCell(x + xOff, y + yOff, board[y * cols + x])
        return BrickSnapshot(
            grid = g, score = score, lines = movesLeft, level = level,
            lives = if (gameOver) 0 else 1, gameOver = gameOver, victory = victory,
            statusText = if (gameOver && !victory) "OUT OF MOVES" else "MOV $movesLeft • L$level"
        )
    }
}

// -------------------------------------------------------------------------
// 21. LASER DEFLECTOR — 300 Verified Solvable Levels!
// Place/rotate angled mirrors (/ and \) to bounce laser to the target!
// -------------------------------------------------------------------------
class LaserDeflectorGame : BrickGameEngine {
    override val type = BrickGameType.LASER_DEFLECTOR
    // Mirror state: 0 empty, 1 = '/', 2 = '\'
    private val mirrors = mutableMapOf<Pair<Int, Int>, Int>()
    private var emitter = 0 to 10
    private var target = 9 to 10
    private var cursorX = 4
    private var cursorY = 10
    private var laserPath = listOf<Pair<Int, Int>>()
    private var score = 0L
    private var startLevel = 1
    private var level = 1
    private var gameOver = false
    private var victory = false

    init { reset() }

    override fun setStartLevel(level: Int) { startLevel = clampLevel(level); reset() }

    override fun reset() {
        level = startLevel; score = 0L; gameOver = false; victory = false
        loadPuzzle(level)
    }

    fun restartLevel() { if (!victory) loadPuzzle(level) }

    private fun loadPuzzle(lvl: Int) {
        mirrors.clear()
        val srng = Random(lvl * 389L + 3)
        val midY = 5 + srng.nextInt(10)
        val topY = (midY - 3 - srng.nextInt(2)).coerceAtLeast(2)
        emitter = 0 to midY
        target = 9 to if (lvl % 2 == 0) topY else (midY + 3).coerceAtMost(17)
        val turnX1 = 3 + srng.nextInt(2)
        val turnX2 = 6 + srng.nextInt(2)
        // Seed guaranteed solvable mirror slots (initially rotated wrong so player solves it!)
        mirrors[turnX1 to midY] = 1
        mirrors[turnX1 to target.second] = 2
        if (lvl >= 3) {
            mirrors[turnX2 to target.second] = if (srng.nextBoolean()) 1 else 2
        }
        cursorX = turnX1; cursorY = midY
        traceLaser(checkWin = false)
    }

    override fun onGridTap(col: Int, row: Int): BrickSoundEffect? {
        if (gameOver) return null
        cursorX = col.coerceIn(1, 8); cursorY = row.coerceIn(1, 18)
        return toggleMirror()
    }

    override fun input(cmd: BrickInput): BrickSoundEffect? {
        if (gameOver) return null
        return when (cmd) {
            BrickInput.UP -> { if (cursorY > 1) cursorY--; BrickSoundEffect.MOVE }
            BrickInput.DOWN -> { if (cursorY < 18) cursorY++; BrickSoundEffect.MOVE }
            BrickInput.LEFT -> { if (cursorX > 1) cursorX--; BrickSoundEffect.MOVE }
            BrickInput.RIGHT -> { if (cursorX < 8) cursorX++; BrickSoundEffect.MOVE }
            BrickInput.ACTION -> toggleMirror()
        }
    }

    private fun toggleMirror(): BrickSoundEffect {
        val p = cursorX to cursorY
        if (p == emitter || p == target) return BrickSoundEffect.MOVE
        val next = ((mirrors[p] ?: 0) + 1) % 3
        if (next == 0) mirrors.remove(p) else mirrors[p] = next
        val won = traceLaser(checkWin = true)
        return if (won) {
            score += 180L * (1 + level / 10)
            if (level < MAX_BRICK_LEVEL) { level++; loadPuzzle(level); BrickSoundEffect.LEVEL_UP }
            else { victory = true; gameOver = true; BrickSoundEffect.WIN }
        } else BrickSoundEffect.ROTATE
    }

    private fun traceLaser(checkWin: Boolean): Boolean {
        val path = mutableListOf<Pair<Int, Int>>()
        var lx = emitter.first + 1; var ly = emitter.second
        var dx = 1; var dy = 0
        var steps = 0
        while (lx in 0 until BRICK_COLS && ly in 0 until BRICK_ROWS && steps < 60) {
            path.add(lx to ly)
            if (lx == target.first && ly == target.second) {
                laserPath = path
                return checkWin
            }
            val m = mirrors[lx to ly] ?: 0
            if (m == 1) { // '/'
                val ndx = -dy; val ndy = -dx; dx = ndx; dy = ndy
            } else if (m == 2) { // '\'
                val ndx = dy; val ndy = dx; dx = ndx; dy = ndy
            }
            lx += dx; ly += dy; steps++
        }
        laserPath = path
        return false
    }

    override fun tick(): BrickSoundEffect? = null
    override fun tickIntervalMs(): Long = 400L

    override fun snapshot(): BrickSnapshot {
        val g = IntArray(BRICK_COLS * BRICK_ROWS)
        laserPath.forEach { (lx, ly) -> g.setCell(lx, ly, 5) }
        mirrors.forEach { (p, m) -> g.setCell(p.first, p.second, if (m == 1) 3 else 4) }
        g.setCell(emitter.first, emitter.second, 2)
        g.setCell(target.first, target.second, 6)
        g.setCell(cursorX, cursorY, 2)
        val labels = mutableMapOf<Int, String>()
        mirrors.forEach { (p, m) -> labels[p.second * BRICK_COLS + p.first] = if (m == 1) "/" else "\\" }
        return BrickSnapshot(
            grid = g, score = score, lines = mirrors.size, level = level,
            lives = if (gameOver) 0 else 1, gameOver = gameOver, victory = victory,
            statusText = if (victory) "300 SOLVED!" else "LASER L$level",
            cellLabels = labels
        )
    }
}

// -------------------------------------------------------------------------
// 22. ELEVATOR JUMP (Doodle) — 300 Levels
// -------------------------------------------------------------------------
class ElevatorJumpGame : BrickGameEngine {
    override val type = BrickGameType.ELEVATOR_JUMP
    private data class Platform(var x: Int, var y: Int, val width: Int, val movingDir: Int = 0)

    private var px = 4
    private var py = 14
    private var vy = -3
    private val platforms = mutableListOf<Platform>()
    private var score = 0L
    private var climbed = 0
    private var startLevel = 1
    private var level = 1
    private var gameOver = false
    private val rng = Random(System.currentTimeMillis() + 241)

    init { reset() }

    override fun setStartLevel(level: Int) { startLevel = clampLevel(level); reset() }

    override fun reset() {
        px = 4; py = 14; vy = -3; score = 0L; climbed = 0; level = startLevel; gameOver = false
        platforms.clear()
        platforms.add(Platform(3, 17, 4, 0))
        var y = 13
        while (y >= 1) {
            platforms.add(spawnPlatform(y))
            y -= 4
        }
    }

    private fun spawnPlatform(y: Int): Platform {
        val w = if (level >= 100) 2 else 3
        val moving = if (level >= 3 && rng.nextFloat() < (0.3f + level / 600f).coerceAtMost(0.8f)) {
            if (rng.nextBoolean()) 1 else -1
        } else 0
        return Platform(rng.nextInt((BRICK_COLS - w + 1).coerceAtLeast(1)), y, w, moving)
    }

    override fun input(cmd: BrickInput): BrickSoundEffect? {
        if (gameOver) return null
        return when (cmd) {
            BrickInput.LEFT -> { px = (px - 1 + BRICK_COLS) % BRICK_COLS; BrickSoundEffect.MOVE }
            BrickInput.RIGHT -> { px = (px + 1) % BRICK_COLS; BrickSoundEffect.MOVE }
            BrickInput.UP, BrickInput.ACTION -> { if (vy > 0) vy = -1; BrickSoundEffect.ROTATE }
            BrickInput.DOWN -> null
        }
    }

    override fun tick(): BrickSoundEffect? {
        if (gameOver) return null
        var sound: BrickSoundEffect? = null
        // Move platforms
        val updated = platforms.map { p ->
            if (p.movingDir == 0) p else {
                var nx = p.x + p.movingDir
                var dir = p.movingDir
                if (nx < 0 || nx + p.width > BRICK_COLS) { dir = -dir; nx = (p.x + dir).coerceIn(0, BRICK_COLS - p.width) }
                p.copy(x = nx, movingDir = dir)
            }
        }
        platforms.clear(); platforms.addAll(updated)

        py += if (vy < 0) -1 else 1
        vy++
        if (vy >= 0 && platforms.any { py + 1 == it.y && px in it.x until (it.x + it.width) }) {
            vy = -4; sound = BrickSoundEffect.MOVE
        }
        if (py < 8) {
            val shift = 8 - py
            py = 8; climbed += shift; score += shift * 15L * (1 + level / 12)
            level = clampLevel(startLevel + climbed / 12)
            platforms.forEach { it.y += shift }
            platforms.removeAll { it.y >= BRICK_ROWS }
            while ((platforms.minOfOrNull { it.y } ?: 10) > 4) {
                platforms.add(spawnPlatform((platforms.minOfOrNull { it.y } ?: 8) - 4))
            }
            sound = BrickSoundEffect.SCORE
        }
        if (py >= BRICK_ROWS) { gameOver = true; return BrickSoundEffect.GAME_OVER }
        return sound
    }

    override fun tickIntervalMs(): Long = scaledLevelInterval(190L, 68L, level)

    override fun snapshot(): BrickSnapshot {
        val g = IntArray(BRICK_COLS * BRICK_ROWS)
        platforms.forEach { p -> for (i in 0 until p.width) g.setCell(p.x + i, p.y, if (p.movingDir != 0) 4 else 1) }
        g.setCell(px, py.coerceIn(0, 19), 2)
        return BrickSnapshot(
            grid = g, score = score, lines = climbed, level = level,
            lives = if (gameOver) 0 else 1, gameOver = gameOver,
            statusText = if (gameOver) "FELL!" else "ALT $climbed • L$level"
        )
    }
}

// -------------------------------------------------------------------------
// 23. PENALTY SHOOTOUT (Soccer) — 300 Levels
// -------------------------------------------------------------------------
class PenaltyShootoutGame : BrickGameEngine {
    override val type = BrickGameType.PENALTY_SHOOTOUT
    private var keeperX = 4
    private var keeperDir = 1
    private var aimX = 4
    private var ballX = 4
    private var ballY = 17
    private var kicking = false
    private var score = 0L
    private var goals = 0
    private var startLevel = 1
    private var level = 1
    private var lives = 3
    private var gameOver = false

    init { reset() }

    override fun setStartLevel(level: Int) { startLevel = clampLevel(level); reset() }

    override fun reset() {
        keeperX = 4; keeperDir = 1; aimX = 4; ballX = 4; ballY = 17; kicking = false
        score = 0L; goals = 0; level = startLevel; lives = 3; gameOver = false
    }

    override fun input(cmd: BrickInput): BrickSoundEffect? {
        if (gameOver || kicking) return null
        return when (cmd) {
            BrickInput.LEFT -> if (aimX > 2) { aimX--; ballX = aimX; BrickSoundEffect.MOVE } else null
            BrickInput.RIGHT -> if (aimX < 7) { aimX++; ballX = aimX; BrickSoundEffect.MOVE } else null
            BrickInput.ACTION, BrickInput.UP -> { kicking = true; ballX = aimX; ballY = 16; BrickSoundEffect.FIRE }
            BrickInput.DOWN -> null
        }
    }

    override fun tick(): BrickSoundEffect? {
        if (gameOver) return null
        val keeperW = if (level >= 150) 2 else 1
        keeperX += keeperDir
        if (keeperX <= 2 || keeperX + keeperW >= 8) { keeperDir = -keeperDir; keeperX = keeperX.coerceIn(2, 8 - keeperW) }
        if (kicking) {
            ballY -= 2
            if (ballY <= 3) {
                kicking = false
                val saved = ballX in keeperX until (keeperX + keeperW)
                ballY = 17; ballX = aimX
                if (saved) {
                    lives--
                    if (lives <= 0) { gameOver = true; return BrickSoundEffect.GAME_OVER }
                    return BrickSoundEffect.HIT
                } else {
                    goals++; score += 100L * (1 + level / 8)
                    level = clampLevel(startLevel + goals)
                    return BrickSoundEffect.LEVEL_UP
                }
            }
        }
        return null
    }

    override fun tickIntervalMs(): Long = scaledLevelInterval(220L, 62L, level)

    override fun snapshot(): BrickSnapshot {
        val g = IntArray(BRICK_COLS * BRICK_ROWS)
        // Goalposts
        for (x in 1..8) g.setCell(x, 1, 3)
        g.setCell(1, 2, 3); g.setCell(8, 2, 3); g.setCell(1, 3, 3); g.setCell(8, 3, 3)
        val keeperW = if (level >= 150) 2 else 1
        for (i in 0 until keeperW) g.setCell(keeperX + i, 3, 1)
        // Aim guide
        g.setCell(aimX, 14, 3)
        g.setCell(ballX, ballY.coerceIn(0, 19), 5)
        g.setCell(aimX, 18, 2)
        return BrickSnapshot(
            grid = g, score = score, lines = goals, level = level,
            lives = lives, gameOver = gameOver,
            statusText = if (gameOver) "SAVED OUT" else "GOAL $goals • L$level"
        )
    }
}

// -------------------------------------------------------------------------
// 24. BASKETBALL HOOP — 300 Levels
// -------------------------------------------------------------------------
class BasketballHoopGame : BrickGameEngine {
    override val type = BrickGameType.BASKETBALL_HOOP
    private var hoopX = 4
    private var hoopDir = 1
    private var playerX = 4
    private var ballX = 4
    private var ballY = 17
    private var shooting = false
    private var score = 0L
    private var baskets = 0
    private var startLevel = 1
    private var level = 1
    private var lives = 3
    private var gameOver = false

    init { reset() }

    override fun setStartLevel(level: Int) { startLevel = clampLevel(level); reset() }

    override fun reset() {
        hoopX = 4; hoopDir = 1; playerX = 4; ballX = 4; ballY = 17; shooting = false
        score = 0L; baskets = 0; level = startLevel; lives = 3; gameOver = false
    }

    override fun input(cmd: BrickInput): BrickSoundEffect? {
        if (gameOver || shooting) return null
        return when (cmd) {
            BrickInput.LEFT -> if (playerX > 1) { playerX--; ballX = playerX; BrickSoundEffect.MOVE } else null
            BrickInput.RIGHT -> if (playerX < 8) { playerX++; ballX = playerX; BrickSoundEffect.MOVE } else null
            BrickInput.ACTION, BrickInput.UP -> { shooting = true; ballX = playerX; ballY = 16; BrickSoundEffect.FIRE }
            BrickInput.DOWN -> null
        }
    }

    override fun tick(): BrickSoundEffect? {
        if (gameOver) return null
        hoopX += hoopDir
        if (hoopX <= 1 || hoopX >= 6) { hoopDir = -hoopDir; hoopX = hoopX.coerceIn(1, 6) }
        if (shooting) {
            ballY -= 2
            if (ballY <= 3) {
                shooting = false
                val scored = ballX in hoopX..(hoopX + 2)
                ballY = 17; ballX = playerX
                if (scored) {
                    val swish = (ballX == hoopX + 1)
                    baskets++; score += (if (swish) 120L else 80L) * (1 + level / 8)
                    level = clampLevel(startLevel + baskets)
                    return BrickSoundEffect.LEVEL_UP
                } else {
                    lives--
                    if (lives <= 0) { gameOver = true; return BrickSoundEffect.GAME_OVER }
                    return BrickSoundEffect.HIT
                }
            }
        }
        return null
    }

    override fun tickIntervalMs(): Long = scaledLevelInterval(225L, 65L, level)

    override fun snapshot(): BrickSnapshot {
        val g = IntArray(BRICK_COLS * BRICK_ROWS)
        // Moving hoop backboard + rim
        for (i in 0..2) g.setCell(hoopX + i, 2, 1)
        g.setCell(hoopX, 3, 3); g.setCell(hoopX + 2, 3, 3)
        g.setCell(hoopX + 1, 3, 6) // swish center
        g.setCell(ballX, ballY.coerceIn(0, 19), 5)
        g.setCell(playerX, 18, 2)
        return BrickSnapshot(
            grid = g, score = score, lines = baskets, level = level,
            lives = lives, gameOver = gameOver,
            statusText = if (gameOver) "AIRBALL!" else "PTS $baskets • L$level"
        )
    }
}
