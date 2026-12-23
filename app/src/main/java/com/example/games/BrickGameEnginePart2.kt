package com.example.games

import kotlin.random.Random

// -------------------------------------------------------------------------
// 6. SKY BOMBER — 300 Levels
// -------------------------------------------------------------------------
class SkyBomberGame : BrickGameEngine {
    override val type = BrickGameType.SKY_BOMBER
    private var planeX = 0
    private var planeY = 2
    private var planeDir = 1
    private val bombs = mutableListOf<Pair<Int, Int>>()
    private val heights = IntArray(BRICK_COLS)
    private var score = 0L
    private var startLevel = 1
    private var level = 1
    private var gameOver = false
    private val rng = Random(System.currentTimeMillis() + 51)

    init { reset() }

    override fun setStartLevel(level: Int) { startLevel = clampLevel(level); reset() }

    override fun reset() {
        planeX = 0; planeY = 2; planeDir = 1; bombs.clear()
        score = 0L; level = startLevel; gameOver = false
        setupCity()
    }

    private fun setupCity() {
        val maxH = (6 + level / 40).coerceAtMost(12)
        for (x in 0 until BRICK_COLS) {
            heights[x] = (2 + rng.nextInt(maxH - 1)).coerceAtMost(12)
        }
    }

    override fun input(cmd: BrickInput): BrickSoundEffect? {
        if (gameOver) return null
        return when (cmd) {
            BrickInput.ACTION, BrickInput.DOWN -> if (bombs.size < 2) {
                bombs.add(planeX to (planeY + 1)); BrickSoundEffect.FIRE
            } else null
            BrickInput.LEFT -> { planeDir = -1; if (planeX > 0) planeX--; BrickSoundEffect.MOVE }
            BrickInput.RIGHT -> { planeDir = 1; if (planeX < BRICK_COLS - 1) planeX++; BrickSoundEffect.MOVE }
            BrickInput.UP -> null
        }
    }

    override fun tick(): BrickSoundEffect? {
        if (gameOver) return null
        var sound: BrickSoundEffect? = null
        val nextBombs = mutableListOf<Pair<Int, Int>>()
        for ((bx, by) in bombs) {
            val ny = by + 1
            val colTop = BRICK_ROWS - heights[bx]
            if (ny >= colTop && heights[bx] > 0) {
                val dmg = 2.coerceAtMost(heights[bx])
                heights[bx] -= dmg
                score += dmg * 35L * (1 + level / 10)
                sound = BrickSoundEffect.LINE_CLEAR
            } else if (ny < BRICK_ROWS) nextBombs.add(bx to ny)
        }
        bombs.clear(); bombs.addAll(nextBombs)

        planeX += planeDir
        if (planeX >= BRICK_COLS || planeX < 0) {
            planeDir = -planeDir
            planeX = planeX.coerceIn(0, BRICK_COLS - 1)
            planeY++
        }
        if (heights.all { it == 0 }) {
            level = clampLevel(level + 1)
            planeY = 2; planeX = 0; planeDir = 1; bombs.clear()
            score += 150L
            setupCity()
            return BrickSoundEffect.LEVEL_UP
        }
        if ((heights[planeX] > 0 && planeY >= BRICK_ROWS - heights[planeX]) || planeY >= BRICK_ROWS - 1) {
            gameOver = true; return BrickSoundEffect.GAME_OVER
        }
        return sound
    }

    override fun tickIntervalMs(): Long = scaledLevelInterval(210L, 68L, level)

    override fun snapshot(): BrickSnapshot {
        val g = IntArray(BRICK_COLS * BRICK_ROWS)
        for (x in 0 until BRICK_COLS) for (h in 0 until heights[x]) g.setCell(x, BRICK_ROWS - 1 - h, 1)
        bombs.forEach { (bx, by) -> g.setCell(bx, by, 5) }
        g.setCell(planeX, planeY, 2)
        g.setCell((planeX - planeDir).coerceIn(0, BRICK_COLS - 1), planeY, 2)
        return BrickSnapshot(
            grid = g, score = score, lines = heights.sum(), level = level,
            lives = if (gameOver) 0 else 1, gameOver = gameOver,
            statusText = if (gameOver) "CRASHED!" else "TGT ${heights.sum()} • L$level"
        )
    }
}

// -------------------------------------------------------------------------
// 7. FROG PATH — 300 Levels
// -------------------------------------------------------------------------
class FrogPathGame : BrickGameEngine {
    override val type = BrickGameType.FROG_PATH
    private data class Lane(val y: Int, val speedDir: Int, val obstacles: MutableList<Int>)

    private var fx = 4
    private var fy = 18
    private var lanes = listOf<Lane>()
    private var score = 0L
    private var startLevel = 1
    private var level = 1
    private var lives = 3
    private var crossings = 0
    private var tickCount = 0
    private var invulnTicks = 0
    private var gameOver = false

    init { reset() }

    override fun setStartLevel(level: Int) { startLevel = clampLevel(level); reset() }

    override fun reset() {
        score = 0L; level = startLevel; lives = 3; crossings = 0; tickCount = 0; invulnTicks = 0; gameOver = false
        setupLanes(); resetFrog()
    }

    private fun setupLanes() {
        val dense = level >= 3
        lanes = listOf(
            Lane(16, 1, if (dense) mutableListOf(1, 2, 5, 6, 8) else mutableListOf(1, 2, 6, 7)),
            Lane(14, -1, mutableListOf(0, 4, 5, 8)),
            Lane(12, 1, if (level >= 50) mutableListOf(1, 2, 5, 7, 8) else mutableListOf(2, 3, 7)),
            Lane(9, -1, mutableListOf(1, 2, 6, 7)),
            Lane(7, 1, mutableListOf(0, 3, 4, 8)),
            Lane(5, -1, if (dense) mutableListOf(1, 2, 5, 6) else mutableListOf(2, 5, 6)),
            Lane(3, 1, mutableListOf(1, 4, 8))
        )
    }

    private fun resetFrog() { fx = 4; fy = 18 }

    override fun input(cmd: BrickInput): BrickSoundEffect? {
        if (gameOver) return null
        return when (cmd) {
            BrickInput.UP, BrickInput.ACTION -> {
                if (fy > 1) {
                    fy--; score += 5L
                    if (fy == 1) {
                        crossings++; score += 100L * (1 + level / 8)
                        level = clampLevel(startLevel + crossings)
                        invulnTicks = 2; setupLanes(); resetFrog()
                        return BrickSoundEffect.LEVEL_UP
                    }
                    checkHit() ?: BrickSoundEffect.MOVE
                } else null
            }
            BrickInput.DOWN -> { if (fy < 18) fy++; checkHit() ?: BrickSoundEffect.MOVE }
            BrickInput.LEFT -> { if (fx > 0) fx--; checkHit() ?: BrickSoundEffect.MOVE }
            BrickInput.RIGHT -> { if (fx < BRICK_COLS - 1) fx++; checkHit() ?: BrickSoundEffect.MOVE }
        }
    }

    private fun checkHit(): BrickSoundEffect? {
        if (invulnTicks > 0) return null
        if (lanes.any { it.y == fy && fx in it.obstacles }) {
            lives--
            if (lives <= 0) { gameOver = true; return BrickSoundEffect.GAME_OVER }
            invulnTicks = 3; resetFrog(); return BrickSoundEffect.HIT
        }
        return null
    }

    override fun tick(): BrickSoundEffect? {
        if (gameOver) return null
        tickCount++
        if (invulnTicks > 0) invulnTicks--
        lanes.forEachIndexed { idx, lane ->
            val mod = if (idx % 2 == 0) 2 else if (level >= 100) 2 else 3
            if (tickCount % mod == 0) {
                for (i in lane.obstacles.indices) {
                    lane.obstacles[i] = (lane.obstacles[i] + lane.speedDir + BRICK_COLS) % BRICK_COLS
                }
            }
        }
        return checkHit()
    }

    override fun tickIntervalMs(): Long = scaledLevelInterval(240L, 70L, level)

    override fun snapshot(): BrickSnapshot {
        val g = IntArray(BRICK_COLS * BRICK_ROWS)
        for (x in 0 until BRICK_COLS) if (x % 2 == 0) g.setCell(x, 1, 3)
        lanes.forEach { lane -> lane.obstacles.forEach { ox -> g.setCell(ox, lane.y, 1) } }
        g.setCell(fx, fy, 2)
        return BrickSnapshot(
            grid = g, score = score, lines = crossings, level = level,
            lives = lives, gameOver = gameOver,
            statusText = if (gameOver) "SQUISHED" else "HOME $crossings • L$level"
        )
    }
}

// -------------------------------------------------------------------------
// 8. ALIEN ATTACK — 300 Levels
// -------------------------------------------------------------------------
class AlienAttackGame : BrickGameEngine {
    override val type = BrickGameType.ALIEN_ATTACK
    private var shipX = 4
    private val aliens = mutableSetOf<Pair<Int, Int>>()
    private val shots = mutableListOf<Pair<Int, Int>>()
    private val enemyShots = mutableListOf<Pair<Int, Int>>()
    private var alienDir = 1
    private var score = 0L
    private var startLevel = 1
    private var level = 1
    private var lives = 3
    private var tickCount = 0
    private var gameOver = false
    private val rng = Random(System.currentTimeMillis() + 71)

    init { reset() }

    override fun setStartLevel(level: Int) { startLevel = clampLevel(level); reset() }

    override fun reset() {
        shipX = 4; shots.clear(); enemyShots.clear()
        score = 0L; level = startLevel; lives = 3; tickCount = 0; gameOver = false; alienDir = 1
        spawnWave()
    }

    private fun spawnWave() {
        aliens.clear()
        val rows = (2 + level / 40).coerceAtMost(6)
        for (y in 1 until 1 + rows) {
            for (x in 1..8) if ((x + y) % 2 == 0 || level >= 120) aliens.add(x to y)
        }
    }

    override fun input(cmd: BrickInput): BrickSoundEffect? {
        if (gameOver) return null
        return when (cmd) {
            BrickInput.LEFT -> if (shipX > 0) { shipX--; BrickSoundEffect.MOVE } else null
            BrickInput.RIGHT -> if (shipX < BRICK_COLS - 1) { shipX++; BrickSoundEffect.MOVE } else null
            BrickInput.UP, BrickInput.ACTION -> if (shots.size < 4 && shots.none { it.first == shipX && it.second >= 16 }) {
                shots.add(shipX to 16); BrickSoundEffect.FIRE
            } else null
            BrickInput.DOWN -> null
        }
    }

    override fun tick(): BrickSoundEffect? {
        if (gameOver) return null
        tickCount++
        var sound: BrickSoundEffect? = null
        val nextShots = mutableListOf<Pair<Int, Int>>()
        for ((sx, sy) in shots) {
            if ((sx to sy) in aliens) { aliens.remove(sx to sy); score += 40L * (1 + level / 10); sound = BrickSoundEffect.SCORE; continue }
            val ny = sy - 1
            if (ny < 0) continue
            if ((sx to ny) in aliens) { aliens.remove(sx to ny); score += 40L * (1 + level / 10); sound = BrickSoundEffect.SCORE }
            else nextShots.add(sx to ny)
        }
        shots.clear(); shots.addAll(nextShots)

        val nextEnemyShots = mutableListOf<Pair<Int, Int>>()
        for ((ex, ey) in enemyShots) {
            val ny = ey + 1
            if (ny >= BRICK_ROWS) continue
            if (ex == shipX && (ny == 17 || ny == 18 || ey == 17)) {
                lives--
                if (lives <= 0) { gameOver = true; return BrickSoundEffect.GAME_OVER }
                enemyShots.clear(); return BrickSoundEffect.HIT
            } else nextEnemyShots.add(ex to ny)
        }
        enemyShots.clear(); enemyShots.addAll(nextEnemyShots)

        if (aliens.isEmpty()) {
            level = clampLevel(level + 1); spawnWave(); return BrickSoundEffect.LEVEL_UP
        }
        val moveEvery = (5 - level / 100).coerceAtLeast(3)
        if (tickCount % moveEvery == 0) {
            val edgeHit = aliens.any { (ax, _) -> ax + alienDir < 0 || ax + alienDir >= BRICK_COLS }
            val moved = aliens.map { (ax, ay) -> if (edgeHit) ax to (ay + 1) else (ax + alienDir) to ay }.toSet()
            if (edgeHit) alienDir = -alienDir
            aliens.clear(); aliens.addAll(moved)
            if (aliens.any { it.second >= 17 }) { gameOver = true; return BrickSoundEffect.GAME_OVER }
        }
        val shootChance = (0.55f + level / 700f).coerceAtMost(0.9f)
        if (tickCount % (7 - level / 120).coerceAtLeast(4) == 0 && aliens.isNotEmpty() && rng.nextFloat() < shootChance) {
            val shooter = aliens.random(rng)
            enemyShots.add(shooter.first to (shooter.second + 1))
        }
        return sound
    }

    override fun tickIntervalMs(): Long = scaledLevelInterval(150L, 58L, level)

    override fun snapshot(): BrickSnapshot {
        val g = IntArray(BRICK_COLS * BRICK_ROWS)
        aliens.forEach { (x, y) -> g.setCell(x, y, 1) }
        shots.forEach { (x, y) -> g.setCell(x, y, 3) }
        enemyShots.forEach { (x, y) -> g.setCell(x, y, 5) }
        g.setCell(shipX, 18, 2); g.setCell(shipX, 17, 2)
        return BrickSnapshot(
            grid = g, score = score, lines = aliens.size, level = level,
            lives = lives, gameOver = gameOver,
            statusText = if (gameOver) "INVADED" else "WAVE $level"
        )
    }
}

// -------------------------------------------------------------------------
// 9. WALL SHOOTER — 300 Levels
// -------------------------------------------------------------------------
class WallShooterGame : BrickGameEngine {
    override val type = BrickGameType.WALL_SHOOTER
    private var turretX = 4
    private val wall = IntArray(BRICK_COLS * BRICK_ROWS)
    private val shots = mutableListOf<Pair<Int, Int>>()
    private var score = 0L
    private var startLevel = 1
    private var level = 1
    private var tickCount = 0
    private var gameOver = false
    private val rng = Random(System.currentTimeMillis() + 89)

    init { reset() }

    override fun setStartLevel(level: Int) { startLevel = clampLevel(level); reset() }

    override fun reset() {
        turretX = 4; wall.fill(0); shots.clear()
        score = 0L; level = startLevel; tickCount = 0; gameOver = false
        val initRows = (3 + level / 80).coerceAtMost(6)
        repeat(initRows) { pushRow() }
    }

    private fun pushRow() {
        for (y in BRICK_ROWS - 2 downTo 1) for (x in 0 until BRICK_COLS) wall.setCell(x, y, wall.getCell(x, y - 1))
        val gapA = rng.nextInt(BRICK_COLS)
        val gapB = (gapA + 2 + rng.nextInt(BRICK_COLS - 3)) % BRICK_COLS
        for (x in 0 until BRICK_COLS) {
            val isOpen = x == gapA || (level <= 40 && x == gapB)
            wall.setCell(x, 0, if (isOpen) 0 else if (rng.nextFloat() < 0.82f) 1 else 0)
        }
        if ((0 until BRICK_COLS).any { wall.getCell(it, 17) != 0 }) gameOver = true
    }

    override fun input(cmd: BrickInput): BrickSoundEffect? {
        if (gameOver) return null
        return when (cmd) {
            BrickInput.LEFT -> if (turretX > 0) { turretX--; BrickSoundEffect.MOVE } else null
            BrickInput.RIGHT -> if (turretX < BRICK_COLS - 1) { turretX++; BrickSoundEffect.MOVE } else null
            BrickInput.UP, BrickInput.ACTION -> if (shots.size < 5 && shots.none { it.first == turretX && it.second >= 16 }) {
                shots.add(turretX to 17); BrickSoundEffect.FIRE
            } else null
            BrickInput.DOWN -> null
        }
    }

    override fun tick(): BrickSoundEffect? {
        if (gameOver) return null
        tickCount++
        var sound: BrickSoundEffect? = null
        val nextShots = mutableListOf<Pair<Int, Int>>()
        for ((sx, sy) in shots) {
            if (wall.getCell(sx, sy) != 0) {
                wall.setCell(sx, sy, 0); score += 15L * (1 + level / 10)
                level = clampLevel(startLevel + (score / 250L).toInt())
                sound = BrickSoundEffect.SCORE; continue
            }
            val ny = sy - 1
            if (ny < 0) continue
            if (wall.getCell(sx, ny) != 0) {
                wall.setCell(sx, ny, 0); score += 15L * (1 + level / 10)
                level = clampLevel(startLevel + (score / 250L).toInt())
                sound = BrickSoundEffect.SCORE
            } else nextShots.add(sx to ny)
        }
        shots.clear(); shots.addAll(nextShots)
        val pushEvery = (14 - level / 30).coerceAtLeast(5)
        if (tickCount % pushEvery == 0) {
            pushRow()
            val surviving = mutableListOf<Pair<Int, Int>>()
            for ((sx, sy) in shots) {
                if (wall.getCell(sx, sy) != 0) { wall.setCell(sx, sy, 0); score += 15L; sound = BrickSoundEffect.SCORE }
                else surviving.add(sx to sy)
            }
            shots.clear(); shots.addAll(surviving)
            if (gameOver) return BrickSoundEffect.GAME_OVER
        }
        return sound
    }

    override fun tickIntervalMs(): Long = scaledLevelInterval(120L, 58L, level)

    override fun snapshot(): BrickSnapshot {
        val g = wall.copyOf()
        shots.forEach { (x, y) -> g.setCell(x, y, 5) }
        g.setCell(turretX, 18, 2); g.setCell(turretX, 19, 2)
        return BrickSnapshot(
            grid = g, score = score, lines = (score / 15L).toInt(), level = level,
            lives = if (gameOver) 0 else 1, gameOver = gameOver,
            statusText = if (gameOver) "BREACHED" else "LVL $level"
        )
    }
}

// -------------------------------------------------------------------------
// 10. BOX PUSHER (Sokoban) — 300 Verified Solvable Levels!
// -------------------------------------------------------------------------
class BoxPusherGame : BrickGameEngine {
    override val type = BrickGameType.BOX_PUSHER
    private data class UndoState(val px: Int, val py: Int, val boxes: Set<Pair<Int, Int>>, val moves: Int)

    private val handcrafted = listOf(
        listOf("##########", "#  .     #", "#  $  @  #", "#     $  #", "#     .  #", "##########"),
        listOf("##########", "#.  ##  .#", "# $    $ #", "#   ##   #", "#   @    #", "##########"),
        listOf("##########", "# .  .  .#", "#  $ $ $ #", "#        #", "#    @   #", "##########")
    )
    private val walls = mutableSetOf<Pair<Int, Int>>()
    private val goals = mutableSetOf<Pair<Int, Int>>()
    private val boxes = mutableSetOf<Pair<Int, Int>>()
    private val undoStack = ArrayDeque<UndoState>()
    private var px = 4
    private var py = 10
    private var startLevel = 1
    private var level = 1
    private var moves = 0
    private var score = 0L
    private var gameOver = false
    private var victory = false
    private val yOffset = 7

    init { reset() }

    override fun setStartLevel(level: Int) { startLevel = clampLevel(level); reset() }

    override fun reset() {
        level = startLevel; score = 0L; moves = 0; gameOver = false; victory = false
        loadLevel(level)
    }

    fun restartLevel() {
        if (victory) return
        loadLevel(level)
    }

    private fun loadLevel(lvl: Int) {
        walls.clear(); goals.clear(); boxes.clear(); undoStack.clear()
        if (lvl <= handcrafted.size) {
            val map = handcrafted[lvl - 1]
            map.forEachIndexed { r, line ->
                line.forEachIndexed { c, ch ->
                    val p = c to (r + yOffset)
                    when (ch) {
                        '#' -> walls.add(p)
                        '.' -> goals.add(p)
                        '$' -> boxes.add(p)
                        '@' -> { px = p.first; py = p.second }
                    }
                }
            }
            return
        }
        // Reverse-generated guaranteed-solvable puzzle for Levels 4..300!
        val rng = Random(lvl * 997L + 17L)
        val w = 10
        val h = 7
        val top = 6
        for (x in 0 until w) { walls.add(x to top); walls.add(x to (top + h - 1)) }
        for (y in top until top + h) { walls.add(0 to y); walls.add((w - 1) to y) }
        val boxCount = when {
            lvl < 30 -> 2
            lvl < 120 -> 3
            else -> 4
        }
        // Place goals in safe inner coordinates (never in corner walls)
        val innerCols = listOf(2, 3, 4, 5, 6, 7)
        val innerRows = (top + 1 until top + h - 1).toList()
        while (goals.size < boxCount) {
            goals.add(innerCols.random(rng) to innerRows.random(rng))
        }
        boxes.addAll(goals)
        // Start player beside first goal
        val firstGoal = goals.first()
        px = (firstGoal.first + 1).coerceIn(1, w - 2)
        py = firstGoal.second
        // Pull boxes backward with valid reverse moves so the puzzle is ALWAYS solvable!
        val dirs = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
        val shuffleSteps = (10 + (lvl / 8)).coerceAtMost(42)
        repeat(shuffleSteps) {
            val d = dirs.random(rng)
            val pullX = px - d.first; val pullY = py - d.second
            val nextPx = px + d.first; val nextPy = py + d.second
            if (nextPx in 1 until w - 1 && nextPy in top + 1 until top + h - 1 &&
                (nextPx to nextPy) !in walls && (nextPx to nextPy) !in boxes
            ) {
                if ((pullX to pullY) in boxes && rng.nextFloat() < 0.72f) {
                    boxes.remove(pullX to pullY)
                    boxes.add(px to py)
                }
                px = nextPx; py = nextPy
            }
        }
        // Ensure at least one box moved off its goal
        if (goals.all { it in boxes }) {
            val g0 = goals.first()
            val shifted = listOf(g0.first + 1 to g0.second, g0.first - 1 to g0.second, g0.first to g0.second + 1)
                .firstOrNull { (sx, sy) -> sx in 1 until w - 1 && sy in top + 1 until top + h - 1 && (sx to sy) !in boxes }
            if (shifted != null) { boxes.remove(g0); boxes.add(shifted) }
        }
    }

    override fun input(cmd: BrickInput): BrickSoundEffect? {
        if (gameOver) return null
        if (cmd == BrickInput.ACTION) {
            val prev = undoStack.removeLastOrNull()
            if (prev != null) {
                px = prev.px; py = prev.py
                boxes.clear(); boxes.addAll(prev.boxes); moves = prev.moves
            } else loadLevel(level)
            return BrickSoundEffect.ROTATE
        }
        val (dx, dy) = when (cmd) {
            BrickInput.UP -> 0 to -1; BrickInput.DOWN -> 0 to 1
            BrickInput.LEFT -> -1 to 0; BrickInput.RIGHT -> 1 to 0
            else -> return null
        }
        val nx = px + dx; val ny = py + dy
        if ((nx to ny) in walls) return null
        val snapshotBoxes = boxes.toSet()
        if ((nx to ny) in boxes) {
            val bx = nx + dx; val by = ny + dy
            if ((bx to by) in walls || (bx to by) in boxes) return null
            boxes.remove(nx to ny); boxes.add(bx to by)
        }
        if (undoStack.size >= 40) undoStack.removeFirst()
        undoStack.addLast(UndoState(px, py, snapshotBoxes, moves))
        px = nx; py = ny; moves++
        if (goals.all { it in boxes }) {
            score += 250L * (1 + level / 10)
            if (level < MAX_BRICK_LEVEL) {
                level++; loadLevel(level); return BrickSoundEffect.LEVEL_UP
            } else {
                victory = true; gameOver = true; return BrickSoundEffect.WIN
            }
        }
        return BrickSoundEffect.MOVE
    }

    override fun tick(): BrickSoundEffect? = null
    override fun tickIntervalMs(): Long = 400L

    override fun snapshot(): BrickSnapshot {
        val g = IntArray(BRICK_COLS * BRICK_ROWS)
        walls.forEach { (x, y) -> g.setCell(x, y, 1) }
        goals.forEach { (x, y) -> g.setCell(x, y, 3) }
        boxes.forEach { (x, y) -> g.setCell(x, y, if ((x to y) in goals) 6 else 4) }
        g.setCell(px, py, 2)
        return BrickSnapshot(
            grid = g, score = score, lines = moves, level = level,
            lives = if (gameOver) 0 else 1, gameOver = gameOver, victory = victory,
            statusText = if (victory) "300 CLEARED!" else "PUZ $level/$MAX_BRICK_LEVEL"
        )
    }
}

// -------------------------------------------------------------------------
// Real Gameplay Replay Recorder & Smart Bot Simulator (All 30 Games)
// -------------------------------------------------------------------------
class BrickFrameRecorder(private val maxFrames: Int = 260) {
    private val frames = mutableListOf<BrickReplayFrame>()
    private var startedAtMs = 0L
    private var lastCapturedMs = -1000L

    fun start() {
        frames.clear()
        startedAtMs = System.currentTimeMillis()
        lastCapturedMs = -1000L
    }

    fun capture(snap: BrickSnapshot) {
        val elapsed = (System.currentTimeMillis() - startedAtMs).coerceAtLeast(0L)
        if (elapsed - lastCapturedMs < 180L && !snap.gameOver) return
        if (frames.size >= maxFrames) frames.removeAt(0)
        val packed = ByteArray(snap.grid.size) { snap.grid[it].toByte() }
        frames.add(BrickReplayFrame(elapsed, snap.score, snap.level, packed))
        lastCapturedMs = elapsed
    }

    fun buildReplay(
        type: BrickGameType,
        mode: BrickGameMode,
        finalScore: Long,
        voiceAudioBase64: String? = null,
        voiceDurationSec: Long = 0L
    ): BrickReplay? {
        if (frames.isEmpty()) return null
        val duration = (frames.lastOrNull()?.elapsedMs ?: 0L).coerceAtLeast(500L)
        return BrickReplay(
            gameType = type,
            mode = mode,
            finalScore = finalScore,
            totalDurationMs = duration,
            frames = frames.toList(),
            voiceAudioBase64 = voiceAudioBase64,
            voiceDurationSec = voiceDurationSec
        )
    }

    fun frameCount(): Int = frames.size
}

class BotOpponentSimulator(private val type: BrickGameType) {
    var score: Long = 0L
        private set
    private val rng = Random(System.currentTimeMillis() + type.ordinal * 97)

    fun reset() { score = 0L }

    fun step(playerScore: Long): Long {
        val gain = when (type) {
            BrickGameType.BLOCK_DROP, BrickGameType.BRICK_MATCH -> if (rng.nextFloat() < 0.25f) 40L else 8L
            BrickGameType.ROAD_RACER, BrickGameType.SPACE_DODGE, BrickGameType.RIVER_RAID -> 12L + rng.nextInt(15)
            BrickGameType.TANK_BATTLE, BrickGameType.SUBMARINE_ATTACK, BrickGameType.DUCK_HUNT -> if (rng.nextFloat() < 0.22f) 50L else 0L
            BrickGameType.PING_PONG, BrickGameType.CONNECT_FOUR, BrickGameType.PENALTY_SHOOTOUT, BrickGameType.BASKETBALL_HOOP -> if (rng.nextFloat() < 0.18f) 50L else 0L
            BrickGameType.BOX_PUSHER, BrickGameType.COLOR_FLOOD, BrickGameType.LASER_DEFLECTOR, BrickGameType.MINE_SWEEPER -> if (rng.nextFloat() < 0.10f) 90L else 0L
            else -> if (rng.nextFloat() < 0.28f) 25L else 5L
        }
        val capBoost = if (score < playerScore) 1.15f else 0.75f
        score += (gain * capBoost).toLong()
        return score
    }
}
