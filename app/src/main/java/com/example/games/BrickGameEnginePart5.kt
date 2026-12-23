package com.example.games

import kotlin.math.abs
import kotlin.random.Random

// -------------------------------------------------------------------------
// 25. MAZE RUNNER (Pac-Brick) — 300 Levels
// Chomp all dots in the maze while dodging chasing enemy blocks!
// -------------------------------------------------------------------------
class MazeRunnerGame : BrickGameEngine {
    override val type = BrickGameType.MAZE_RUNNER
    private val walls = mutableSetOf<Pair<Int, Int>>()
    private val dots = mutableSetOf<Pair<Int, Int>>()
    private val ghosts = mutableListOf<Pair<Int, Int>>()
    private var px = 1
    private var py = 1
    private var dx = 1
    private var dy = 0
    private var score = 0L
    private var eaten = 0
    private var startLevel = 1
    private var level = 1
    private var lives = 3
    private var tickCount = 0
    private var gameOver = false
    private val rng = Random(System.currentTimeMillis() + 263)

    init { reset() }

    override fun setStartLevel(level: Int) { startLevel = clampLevel(level); reset() }

    override fun reset() {
        score = 0L; eaten = 0; level = startLevel; lives = 3; tickCount = 0; gameOver = false
        setupMaze()
    }

    private fun setupMaze() {
        walls.clear(); dots.clear(); ghosts.clear()
        val pattern = listOf(
            "##########",
            "#        #",
            "# ##  ## #",
            "#        #",
            "# # ## # #",
            "#        #",
            "# ##  ## #",
            "#        #",
            "#  ####  #",
            "#        #",
            "# ##  ## #",
            "#        #",
            "# # ## # #",
            "#        #",
            "# ##  ## #",
            "#        #",
            "#        #",
            "##########"
        )
        pattern.forEachIndexed { r, line ->
            val y = r + 1
            line.forEachIndexed { c, ch ->
                if (ch == '#') walls.add(c to y)
                else dots.add(c to y)
            }
        }
        px = 1; py = 2; dx = 1; dy = 0
        dots.remove(px to py)
        ghosts.add(8 to 16)
        if (level >= 3) ghosts.add(8 to 2)
        if (level >= 60) ghosts.add(1 to 16)
    }

    override fun input(cmd: BrickInput): BrickSoundEffect? {
        if (gameOver) return null
        when (cmd) {
            BrickInput.UP -> { dx = 0; dy = -1 }
            BrickInput.DOWN -> { dx = 0; dy = 1 }
            BrickInput.LEFT -> { dx = -1; dy = 0 }
            BrickInput.RIGHT -> { dx = 1; dy = 0 }
            BrickInput.ACTION -> return null
        }
        return BrickSoundEffect.MOVE
    }

    override fun tick(): BrickSoundEffect? {
        if (gameOver) return null
        tickCount++
        var sound: BrickSoundEffect? = null
        val nx = px + dx; val ny = py + dy
        if ((nx to ny) !in walls && nx in 0 until BRICK_COLS && ny in 1..18) {
            px = nx; py = ny
            if (dots.remove(px to py)) {
                eaten++; score += 15L * (1 + level / 15)
                sound = BrickSoundEffect.SCORE
            }
        }
        val ghostEvery = if (level >= 150) 2 else 3
        if (tickCount % ghostEvery == 0) {
            val nextGhosts = ghosts.map { (gx, gy) ->
                val dirs = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
                    .filter { (ox, oy) -> (gx + ox to gy + oy) !in walls && gx + ox in 0..9 && gy + oy in 1..18 }
                if (dirs.isEmpty()) gx to gy
                else if (rng.nextFloat() < (0.65f + level / 900f).coerceAtMost(0.92f)) {
                    val best = dirs.minBy { (ox, oy) -> abs(px - (gx + ox)) + abs(py - (gy + oy)) }
                    (gx + best.first) to (gy + best.second)
                } else {
                    val pick = dirs.random(rng)
                    (gx + pick.first) to (gy + pick.second)
                }
            }
            ghosts.clear(); ghosts.addAll(nextGhosts)
        }
        if (ghosts.any { it.first == px && it.second == py }) {
            lives--
            if (lives <= 0) { gameOver = true; return BrickSoundEffect.GAME_OVER }
            px = 1; py = 2; dx = 1; dy = 0
            return BrickSoundEffect.HIT
        }
        if (dots.isEmpty()) {
            level = clampLevel(level + 1); score += 200L; setupMaze(); return BrickSoundEffect.LEVEL_UP
        }
        return sound
    }

    override fun tickIntervalMs(): Long = scaledLevelInterval(220L, 78L, level)

    override fun snapshot(): BrickSnapshot {
        val g = IntArray(BRICK_COLS * BRICK_ROWS)
        walls.forEach { (x, y) -> g.setCell(x, y, 1) }
        dots.forEach { (x, y) -> g.setCell(x, y, 5) }
        ghosts.forEach { (x, y) -> g.setCell(x, y, 4) }
        g.setCell(px, py, 2)
        return BrickSnapshot(
            grid = g, score = score, lines = dots.size, level = level,
            lives = lives, gameOver = gameOver,
            statusText = if (gameOver) "CAUGHT!" else "DOT ${dots.size} • L$level"
        )
    }
}

// -------------------------------------------------------------------------
// 26. TOWER STACKER — 300 Levels
// Stack moving horizontal bars; overhangs get sliced off cleanly!
// -------------------------------------------------------------------------
class TowerStackerGame : BrickGameEngine {
    override val type = BrickGameType.TOWER_STACKER
    private val stacked = mutableListOf<Triple<Int, Int, Int>>() // y, x, width
    private var curX = 2
    private var curW = 5
    private var curY = 19
    private var dir = 1
    private var score = 0L
    private var height = 0
    private var startLevel = 1
    private var level = 1
    private var gameOver = false

    init { reset() }

    override fun setStartLevel(level: Int) { startLevel = clampLevel(level); reset() }

    override fun reset() {
        stacked.clear()
        level = startLevel
        curW = if (level >= 150) 4 else 5
        curX = 2; curY = 19; dir = 1
        score = 0L; height = 0; gameOver = false
    }

    override fun input(cmd: BrickInput): BrickSoundEffect? {
        if (gameOver) return null
        if (cmd != BrickInput.ACTION && cmd != BrickInput.DOWN && cmd != BrickInput.UP) return null
        if (stacked.isEmpty()) {
            stacked.add(Triple(curY, curX, curW))
            score += 30L
        } else {
            val prev = stacked.last()
            val overlapStart = maxOf(curX, prev.second)
            val overlapEnd = minOf(curX + curW, prev.second + prev.third)
            val newW = overlapEnd - overlapStart
            if (newW <= 0) {
                gameOver = true; return BrickSoundEffect.GAME_OVER
            }
            val perfect = newW == prev.third
            curW = newW; curX = overlapStart
            stacked.add(Triple(curY, curX, curW))
            score += (if (perfect) 100L else 40L) * (1 + level / 10)
        }
        height++
        level = clampLevel(startLevel + height / 2)
        curY--
        if (curY < 2) {
            // Scroll tower down so stacking continues infinitely up to Lv 300!
            val keep = stacked.takeLast(8).mapIndexed { idx, (_, x, w) -> Triple(19 - idx, x, w) }
            stacked.clear(); stacked.addAll(keep)
            curY = 19 - keep.size
        }
        return BrickSoundEffect.SCORE
    }

    override fun tick(): BrickSoundEffect? {
        if (gameOver) return null
        curX += dir
        if (curX <= 0 || curX + curW >= BRICK_COLS) {
            dir = -dir; curX = curX.coerceIn(0, BRICK_COLS - curW)
        }
        return null
    }

    override fun tickIntervalMs(): Long = scaledLevelInterval(220L, 60L, level)

    override fun snapshot(): BrickSnapshot {
        val g = IntArray(BRICK_COLS * BRICK_ROWS)
        stacked.forEach { (y, x, w) -> for (i in 0 until w) g.setCell(x + i, y, 1) }
        for (i in 0 until curW) g.setCell(curX + i, curY.coerceIn(0, 19), 2)
        return BrickSnapshot(
            grid = g, score = score, lines = height, level = level,
            lives = if (gameOver) 0 else 1, gameOver = gameOver,
            statusText = if (gameOver) "TOPPLED!" else "HT $height • L$level"
        )
    }
}

// -------------------------------------------------------------------------
// 27. MINE SWEEPER — 300 Levels
// Move cursor with D-pad + OPEN (or tap directly on LCD tiles)!
// -------------------------------------------------------------------------
class MineSweeperGame : BrickGameEngine {
    override val type = BrickGameType.MINE_SWEEPER
    private val cols = 8
    private val rows = 10
    private val xOff = 1
    private val yOff = 5
    private val mines = mutableSetOf<Pair<Int, Int>>()
    private val revealed = mutableSetOf<Pair<Int, Int>>()
    private val flags = mutableSetOf<Pair<Int, Int>>()
    private var cursorX = 3
    private var cursorY = 4
    private var score = 0L
    private var startLevel = 1
    private var level = 1
    private var gameOver = false
    private var victory = false

    init { reset() }

    override fun setStartLevel(level: Int) { startLevel = clampLevel(level); reset() }

    override fun reset() {
        level = startLevel; score = 0L; gameOver = false; victory = false
        setupBoard(level)
    }

    fun restartLevel() { if (!victory) setupBoard(level) }

    fun toggleFlag(): BrickSoundEffect? {
        if (gameOver) return null
        val p = cursorX to cursorY
        if (p in revealed) return null
        if (!flags.add(p)) flags.remove(p)
        return BrickSoundEffect.ROTATE
    }

    private fun setupBoard(lvl: Int) {
        mines.clear(); revealed.clear(); flags.clear()
        val srng = Random(lvl * 733L + 5)
        val mineCount = (8 + lvl / 15).coerceAtMost(24)
        while (mines.size < mineCount) {
            val mx = srng.nextInt(cols); val my = srng.nextInt(rows)
            if (!(mx == 3 && my == 4)) mines.add(mx to my)
        }
        cursorX = 3; cursorY = 4
    }

    private fun adjMines(x: Int, y: Int): Int {
        var count = 0
        for (dy in -1..1) for (dx in -1..1) {
            if (dx == 0 && dy == 0) continue
            if ((x + dx to y + dy) in mines) count++
        }
        return count
    }

    override fun onGridTap(col: Int, row: Int): BrickSoundEffect? {
        if (gameOver) return null
        val bx = col - xOff; val by = row - yOff
        if (bx in 0 until cols && by in 0 until rows) {
            cursorX = bx; cursorY = by
            return revealCell(bx, by)
        }
        return null
    }

    override fun input(cmd: BrickInput): BrickSoundEffect? {
        if (gameOver) return null
        return when (cmd) {
            BrickInput.UP -> { if (cursorY > 0) cursorY--; BrickSoundEffect.MOVE }
            BrickInput.DOWN -> { if (cursorY < rows - 1) cursorY++; BrickSoundEffect.MOVE }
            BrickInput.LEFT -> { if (cursorX > 0) cursorX--; BrickSoundEffect.MOVE }
            BrickInput.RIGHT -> { if (cursorX < cols - 1) cursorX++; BrickSoundEffect.MOVE }
            BrickInput.ACTION -> revealCell(cursorX, cursorY)
        }
    }

    private fun revealCell(sx: Int, sy: Int): BrickSoundEffect {
        val start = sx to sy
        if (start in revealed || start in flags) return BrickSoundEffect.MOVE
        if (start in mines) {
            revealed.addAll(mines); gameOver = true; return BrickSoundEffect.GAME_OVER
        }
        val q = ArrayDeque<Pair<Int, Int>>()
        q.addLast(start); revealed.add(start)
        while (q.isNotEmpty()) {
            val (x, y) = q.removeFirst()
            score += 10L
            if (adjMines(x, y) == 0) {
                for (dy in -1..1) for (dx in -1..1) {
                    val nx = x + dx; val ny = y + dy
                    val np = nx to ny
                    if (nx in 0 until cols && ny in 0 until rows && np !in revealed && np !in mines) {
                        revealed.add(np); q.addLast(np)
                    }
                }
            }
        }
        val safeTotal = cols * rows - mines.size
        if (revealed.size >= safeTotal) {
            score += 250L * (1 + level / 10)
            if (level < MAX_BRICK_LEVEL) { level++; setupBoard(level); return BrickSoundEffect.LEVEL_UP }
            victory = true; gameOver = true; return BrickSoundEffect.WIN
        }
        return BrickSoundEffect.SCORE
    }

    override fun tick(): BrickSoundEffect? = null
    override fun tickIntervalMs(): Long = 400L

    override fun snapshot(): BrickSnapshot {
        val g = IntArray(BRICK_COLS * BRICK_ROWS)
        val labels = mutableMapOf<Int, String>()
        for (y in 0 until rows) for (x in 0 until cols) {
            val p = x to y
            val gx = x + xOff; val gy = y + yOff
            when {
                p in revealed && p in mines -> { g.setCell(gx, gy, 6); labels[gy * BRICK_COLS + gx] = "*" }
                p in revealed -> {
                    val adj = adjMines(x, y)
                    g.setCell(gx, gy, 0)
                    if (adj > 0) labels[gy * BRICK_COLS + gx] = "$adj"
                }
                p in flags -> { g.setCell(gx, gy, 4); labels[gy * BRICK_COLS + gx] = "F" }
                else -> g.setCell(gx, gy, 1)
            }
        }
        g.setCell(cursorX + xOff, cursorY + yOff, 2)
        return BrickSnapshot(
            grid = g, score = score, lines = mines.size, level = level,
            lives = if (gameOver) 0 else 1, gameOver = gameOver, victory = victory,
            statusText = if (gameOver && !victory) "BOOM!" else "M${mines.size} • L$level",
            cellLabels = labels
        )
    }
}

// -------------------------------------------------------------------------
// 28. RIVER RAID — 300 Levels
// Fly jet down narrow river, refuel at fuel blocks, shoot bridges & boats!
// -------------------------------------------------------------------------
class RiverRaidGame : BrickGameEngine {
    override val type = BrickGameType.RIVER_RAID
    private data class Bank(var left: Int, var right: Int)

    private var jetX = 4
    private var fuel = 100
    private val banks = MutableList(BRICK_ROWS) { Bank(1, 8) }
    private val shots = mutableListOf<Pair<Int, Int>>()
    private val fuelPods = mutableListOf<Pair<Int, Int>>()
    private val enemies = mutableListOf<Pair<Int, Int>>()
    private var score = 0L
    private var distance = 0
    private var startLevel = 1
    private var level = 1
    private var gameOver = false
    private val rng = Random(System.currentTimeMillis() + 281)

    init { reset() }

    override fun setStartLevel(level: Int) { startLevel = clampLevel(level); reset() }

    override fun reset() {
        jetX = 4; fuel = 100; score = 0L; distance = 0; level = startLevel; gameOver = false
        shots.clear(); fuelPods.clear(); enemies.clear()
        for (y in 0 until BRICK_ROWS) { banks[y] = Bank(1, 8) }
    }

    override fun input(cmd: BrickInput): BrickSoundEffect? {
        if (gameOver) return null
        return when (cmd) {
            BrickInput.LEFT -> if (jetX > 0) { jetX--; BrickSoundEffect.MOVE } else null
            BrickInput.RIGHT -> if (jetX < BRICK_COLS - 1) { jetX++; BrickSoundEffect.MOVE } else null
            BrickInput.ACTION, BrickInput.UP -> if (shots.size < 4) { shots.add(jetX to 16); BrickSoundEffect.FIRE } else null
            BrickInput.DOWN -> null
        }
    }

    override fun tick(): BrickSoundEffect? {
        if (gameOver) return null
        var sound: BrickSoundEffect? = null
        distance++
        if (distance % 3 == 0) fuel--
        if (fuel <= 0) { gameOver = true; return BrickSoundEffect.GAME_OVER }

        // Scroll river banks
        for (y in BRICK_ROWS - 1 downTo 1) banks[y] = banks[y - 1].copy()
        val prev = banks[1]
        val minW = if (level >= 120) 4 else 5
        val delta = listOf(-1, 0, 1).random(rng)
        val nl = (prev.left + delta).coerceIn(0, BRICK_COLS - minW - 1)
        val nr = (prev.right + delta).coerceIn(nl + minW, BRICK_COLS - 1)
        banks[0] = Bank(nl, nr)

        if (distance % 14 == 0) fuelPods.add((nl + 1 + rng.nextInt((nr - nl - 1).coerceAtLeast(1))) to 0)
        if (distance % (9 - level / 80).coerceAtLeast(4) == 0) {
            enemies.add((nl + 1 + rng.nextInt((nr - nl - 1).coerceAtLeast(1))) to 0)
        }

        // Scroll pods & enemies
        val nextPods = fuelPods.map { it.first to (it.second + 1) }.filter { it.second < BRICK_ROWS }.toMutableList()
        val nextEnemies = enemies.map { it.first to (it.second + 1) }.filter { it.second < BRICK_ROWS }.toMutableList()

        // Advance shots
        val nextShots = mutableListOf<Pair<Int, Int>>()
        for ((sx, sy) in shots) {
            val ny = sy - 1
            if (ny < 0) continue
            val hitEnemy = nextEnemies.firstOrNull { it.first == sx && (it.second == ny || it.second == sy) }
            if (hitEnemy != null) {
                nextEnemies.remove(hitEnemy); score += 50L * (1 + level / 10); sound = BrickSoundEffect.SCORE
            } else nextShots.add(sx to ny)
        }
        shots.clear(); shots.addAll(nextShots)

        // Collect fuel
        val gotFuel = nextPods.firstOrNull { it.first == jetX && it.second in 16..18 }
        if (gotFuel != null) {
            nextPods.remove(gotFuel); fuel = (fuel + 40).coerceAtMost(100); score += 30L; sound = BrickSoundEffect.LEVEL_UP
        }
        fuelPods.clear(); fuelPods.addAll(nextPods)
        enemies.clear(); enemies.addAll(nextEnemies)

        if (distance % 25 == 0) level = clampLevel(startLevel + distance / 25)
        score += 2L

        val curBank = banks[17]
        if (jetX <= curBank.left || jetX >= curBank.right || enemies.any { it.first == jetX && it.second in 17..18 }) {
            gameOver = true; return BrickSoundEffect.GAME_OVER
        }
        return sound
    }

    override fun tickIntervalMs(): Long = scaledLevelInterval(195L, 70L, level)

    override fun snapshot(): BrickSnapshot {
        val g = IntArray(BRICK_COLS * BRICK_ROWS)
        for (y in 0 until BRICK_ROWS) {
            val b = banks[y]
            for (x in 0..b.left) g.setCell(x, y, 1)
            for (x in b.right until BRICK_COLS) g.setCell(x, y, 1)
        }
        fuelPods.forEach { (fx, fy) -> g.setCell(fx, fy, 6) }
        enemies.forEach { (ex, ey) -> g.setCell(ex, ey, 4) }
        shots.forEach { (sx, sy) -> g.setCell(sx, sy, 5) }
        g.setCell(jetX, 17, 2); g.setCell(jetX, 18, 2)
        return BrickSnapshot(
            grid = g, score = score, lines = fuel, level = level,
            lives = if (gameOver) 0 else 1, gameOver = gameOver,
            statusText = if (gameOver) "CRASH!" else "F$fuel% • L$level"
        )
    }
}

// -------------------------------------------------------------------------
// 29. DUCK HUNT / TARGET RANGE — 300 Levels
// Move crosshair with D-pad + SHOOT (or tap targets directly on LCD)!
// -------------------------------------------------------------------------
class DuckHuntGame : BrickGameEngine {
    override val type = BrickGameType.DUCK_HUNT
    private data class Target(var x: Int, val y: Int, val dir: Int, var ttl: Int)

    private var aimX = 4
    private var aimY = 6
    private val targets = mutableListOf<Target>()
    private var score = 0L
    private var hits = 0
    private var startLevel = 1
    private var level = 1
    private var lives = 3
    private var tickCount = 0
    private var gameOver = false
    private val rng = Random(System.currentTimeMillis() + 293)

    init { reset() }

    override fun setStartLevel(level: Int) { startLevel = clampLevel(level); reset() }

    override fun reset() {
        aimX = 4; aimY = 6; targets.clear(); score = 0L; hits = 0; level = startLevel; lives = 3; tickCount = 0; gameOver = false
        spawnTarget()
    }

    private fun spawnTarget() {
        val dir = if (rng.nextBoolean()) 1 else -1
        val y = 2 + rng.nextInt(10)
        targets.add(Target(if (dir == 1) 0 else 9, y, dir, 14))
    }

    override fun onGridTap(col: Int, row: Int): BrickSoundEffect? {
        if (gameOver) return null
        aimX = col.coerceIn(0, 9); aimY = row.coerceIn(0, 18)
        return fire()
    }

    override fun input(cmd: BrickInput): BrickSoundEffect? {
        if (gameOver) return null
        return when (cmd) {
            BrickInput.UP -> { if (aimY > 1) aimY--; BrickSoundEffect.MOVE }
            BrickInput.DOWN -> { if (aimY < 16) aimY++; BrickSoundEffect.MOVE }
            BrickInput.LEFT -> { if (aimX > 0) aimX--; BrickSoundEffect.MOVE }
            BrickInput.RIGHT -> { if (aimX < 9) aimX++; BrickSoundEffect.MOVE }
            BrickInput.ACTION -> fire()
        }
    }

    private fun fire(): BrickSoundEffect {
        val hit = targets.firstOrNull { abs(it.x - aimX) <= 1 && abs(it.y - aimY) <= 1 }
        return if (hit != null) {
            targets.remove(hit); hits++
            score += 60L * (1 + level / 10)
            level = clampLevel(startLevel + hits / 3)
            spawnTarget()
            BrickSoundEffect.LINE_CLEAR
        } else BrickSoundEffect.FIRE
    }

    override fun tick(): BrickSoundEffect? {
        if (gameOver) return null
        tickCount++
        var sound: BrickSoundEffect? = null
        val moveEvery = if (level >= 120) 1 else 2
        if (tickCount % moveEvery == 0) {
            val iter = targets.iterator()
            while (iter.hasNext()) {
                val t = iter.next()
                t.x += t.dir; t.ttl--
                if (t.x !in 0 until BRICK_COLS || t.ttl <= 0) {
                    iter.remove(); lives--
                    if (lives <= 0) { gameOver = true; return BrickSoundEffect.GAME_OVER }
                    sound = BrickSoundEffect.HIT
                }
            }
        }
        val maxT = if (level >= 3) 2 else 1
        if (targets.size < maxT) spawnTarget()
        return sound
    }

    override fun tickIntervalMs(): Long = scaledLevelInterval(225L, 72L, level)

    override fun snapshot(): BrickSnapshot {
        val g = IntArray(BRICK_COLS * BRICK_ROWS)
        targets.forEach { t -> g.setCell(t.x, t.y, 1) }
        // Crosshair
        g.setCell(aimX, aimY, 2)
        if (aimX > 0) g.setCell(aimX - 1, aimY, 3)
        if (aimX < 9) g.setCell(aimX + 1, aimY, 3)
        if (aimY > 0) g.setCell(aimX, aimY - 1, 3)
        if (aimY < 19) g.setCell(aimX, aimY + 1, 3)
        return BrickSnapshot(
            grid = g, score = score, lines = hits, level = level,
            lives = lives, gameOver = gameOver,
            statusText = if (gameOver) "ESCAPED!" else "HIT $hits • L$level"
        )
    }
}

// -------------------------------------------------------------------------
// 30. CONNECT FOUR (4-in-a-Row) — 300 Levels (Top VS Bot & 1v1 game!)
// Drop pieces into 7 columns to connect 4 horizontally/vertically/diagonally!
// -------------------------------------------------------------------------
class ConnectFourGame : BrickGameEngine {
    override val type = BrickGameType.CONNECT_FOUR
    private val cCols = 7
    private val cRows = 6
    private val xOff = 1
    private val yOff = 7
    private val board = IntArray(cCols * cRows) // 0 empty, 1 = P1, 2 = Bot/P2
    private var cursorCol = 3
    private var score = 0L
    private var wins = 0
    private var startLevel = 1
    private var level = 1
    private var gameOver = false
    private var victory = false
    private val rng = Random(System.currentTimeMillis() + 307)

    init { reset() }

    override fun setStartLevel(level: Int) { startLevel = clampLevel(level); reset() }

    override fun reset() {
        board.fill(0); cursorCol = 3; score = 0L; wins = 0; level = startLevel; gameOver = false; victory = false
    }

    private fun dropPiece(col: Int, player: Int): Pair<Int, Int>? {
        for (r in cRows - 1 downTo 0) {
            if (board[r * cCols + col] == 0) {
                board[r * cCols + col] = player
                return col to r
            }
        }
        return null
    }

    private fun hasFour(player: Int): Boolean {
        val dirs = listOf(1 to 0, 0 to 1, 1 to 1, 1 to -1)
        for (r in 0 until cRows) for (c in 0 until cCols) {
            if (board[r * cCols + c] != player) continue
            for ((dx, dy) in dirs) {
                var count = 1
                var nc = c + dx; var nr = r + dy
                while (nc in 0 until cCols && nr in 0 until cRows && board[nr * cCols + nc] == player) {
                    count++; nc += dx; nr += dy
                }
                if (count >= 4) return true
            }
        }
        return false
    }

    private fun pickBotColumn(): Int {
        val valid = (0 until cCols).filter { board[it] == 0 }
        if (valid.isEmpty()) return 0
        // 1. Try winning move
        valid.forEach { c ->
            val p = dropPiece(c, 2)
            if (p != null) {
                val win = hasFour(2)
                board[p.second * cCols + p.first] = 0
                if (win) return c
            }
        }
        // 2. Block player win (stronger on higher levels)
        if (level >= 2 || rng.nextFloat() < 0.7f) {
            valid.forEach { c ->
                val p = dropPiece(c, 1)
                if (p != null) {
                    val block = hasFour(1)
                    board[p.second * cCols + p.first] = 0
                    if (block) return c
                }
            }
        }
        // 3. Prefer center columns
        return valid.minByOrNull { abs(it - 3) + if (rng.nextBoolean()) 0 else 1 } ?: valid.random(rng)
    }

    override fun onGridTap(col: Int, row: Int): BrickSoundEffect? {
        if (gameOver) return null
        val bc = (col - xOff).coerceIn(0, cCols - 1)
        cursorCol = bc
        return playColumn(bc)
    }

    override fun input(cmd: BrickInput): BrickSoundEffect? {
        if (gameOver) return null
        return when (cmd) {
            BrickInput.LEFT -> { if (cursorCol > 0) cursorCol--; BrickSoundEffect.MOVE }
            BrickInput.RIGHT -> { if (cursorCol < cCols - 1) cursorCol++; BrickSoundEffect.MOVE }
            BrickInput.ACTION, BrickInput.DOWN, BrickInput.UP -> playColumn(cursorCol)
        }
    }

    private fun playColumn(col: Int): BrickSoundEffect? {
        dropPiece(col, 1) ?: return null
        if (hasFour(1)) {
            wins++; score += 250L * (1 + level / 10)
            if (level < MAX_BRICK_LEVEL) {
                level++; board.fill(0); return BrickSoundEffect.LEVEL_UP
            }
            victory = true; gameOver = true; return BrickSoundEffect.WIN
        }
        if ((0 until cCols).none { board[it] == 0 }) {
            board.fill(0); return BrickSoundEffect.ROTATE
        }
        // Bot responds immediately
        val botCol = pickBotColumn()
        dropPiece(botCol, 2)
        if (hasFour(2)) {
            gameOver = true; return BrickSoundEffect.GAME_OVER
        }
        score += 15L
        return BrickSoundEffect.SCORE
    }

    override fun tick(): BrickSoundEffect? = null
    override fun tickIntervalMs(): Long = 400L

    override fun snapshot(): BrickSnapshot {
        val g = IntArray(BRICK_COLS * BRICK_ROWS)
        // Frame around 7x6 board
        for (c in 0 until cCols) { g.setCell(c + xOff, yOff - 1, 3); g.setCell(c + xOff, yOff + cRows, 1) }
        for (r in 0 until cRows) for (c in 0 until cCols) {
            val v = board[r * cCols + c]
            val cellCode = when (v) { 1 -> 2; 2 -> 4; else -> 3 }
            g.setCell(c + xOff, r + yOff, cellCode)
        }
        // Drop arrow cursor
        g.setCell(cursorCol + xOff, yOff - 2, 5)
        return BrickSnapshot(
            grid = g, score = score, lines = wins, level = level,
            lives = if (gameOver) 0 else 1, gameOver = gameOver, victory = victory,
            statusText = when {
                victory -> "300 CHAMPION!"
                gameOver -> "BOT WON!"
                else -> "W$wins • L$level"
            }
        )
    }
}
