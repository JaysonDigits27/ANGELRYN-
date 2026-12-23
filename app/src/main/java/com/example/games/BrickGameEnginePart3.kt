package com.example.games

import kotlin.random.Random

// -------------------------------------------------------------------------
// 11. BRICK MATCH (Columns) — 300 Levels
// Drop 3-cell vertical stack, cycle patterns, match 3+ H/V/Diagonal!
// -------------------------------------------------------------------------
class BrickMatchGame : BrickGameEngine {
    override val type = BrickGameType.BRICK_MATCH
    private val board = IntArray(BRICK_COLS * BRICK_ROWS) // 0 empty, 1/3/4/5 patterns
    private val patterns = listOf(1, 3, 4, 5, 6)
    private var col = 4
    private var topY = 0
    private var stack = intArrayOf(1, 3, 4)
    private var nextStack = intArrayOf(3, 4, 5)
    private var score = 0L
    private var matched = 0
    private var startLevel = 1
    private var level = 1
    private var gameOver = false
    private val rng = Random(System.currentTimeMillis() + 101)

    init { reset() }

    override fun setStartLevel(level: Int) { startLevel = clampLevel(level); reset() }

    override fun reset() {
        board.fill(0)
        score = 0L; matched = 0; level = startLevel; gameOver = false
        val seedRows = if (level >= 3) (1 + level / 90).coerceAtMost(4) else 0
        val count = if (level >= 25) 5 else 4
        if (seedRows > 0) {
            val minSeedY = BRICK_ROWS - seedRows
            for (x in 0 until BRICK_COLS) {
                val colHeight = rng.nextInt(seedRows + 1)
                for (h in 0 until colHeight) {
                    val y = BRICK_ROWS - 1 - h
                    if (y < minSeedY) break
                    val pool = patterns.take(count).filter { candidate ->
                        val sameLeft = x >= 2 && board.getCell(x - 1, y) == candidate && board.getCell(x - 2, y) == candidate
                        val sameDown = y + 2 < BRICK_ROWS && board.getCell(x, y + 1) == candidate && board.getCell(x, y + 2) == candidate
                        val sameDownLeft = x >= 2 && y + 2 < BRICK_ROWS && board.getCell(x - 1, y + 1) == candidate && board.getCell(x - 2, y + 2) == candidate
                        val sameUpLeft = x >= 2 && y >= 2 && board.getCell(x - 1, y - 1) == candidate && board.getCell(x - 2, y - 2) == candidate
                        !sameLeft && !sameDown && !sameDownLeft && !sameUpLeft
                    }
                    if (pool.isNotEmpty()) board.setCell(x, y, pool[rng.nextInt(pool.size)])
                }
            }
        }
        nextStack = randomStack()
        spawnStack()
    }

    override fun onGridTap(colTap: Int, rowTap: Int): BrickSoundEffect? {
        if (gameOver) return null
        return when {
            colTap < col -> input(BrickInput.LEFT)
            colTap > col -> input(BrickInput.RIGHT)
            rowTap >= BRICK_ROWS - 4 -> {
                var dropped = 0
                while (canOccupy(col, topY + 1)) { topY++; dropped++ }
                if (dropped > 0) score += dropped * 2L
                lockAndResolve()
            }
            else -> input(BrickInput.ACTION)
        }
    }

    private fun randomStack(): IntArray {
        val count = if (level >= 25) 5 else 4
        return intArrayOf(patterns[rng.nextInt(count)], patterns[rng.nextInt(count)], patterns[rng.nextInt(count)])
    }

    private fun spawnStack() {
        col = 4; topY = 0
        stack = nextStack
        nextStack = randomStack()
        if (board.getCell(col, 0) != 0 || board.getCell(col, 1) != 0 || board.getCell(col, 2) != 0) {
            gameOver = true
        }
    }

    override fun input(cmd: BrickInput): BrickSoundEffect? {
        if (gameOver) return null
        return when (cmd) {
            BrickInput.LEFT -> if (col > 0 && canOccupy(col - 1, topY)) { col--; BrickSoundEffect.MOVE } else null
            BrickInput.RIGHT -> if (col < BRICK_COLS - 1 && canOccupy(col + 1, topY)) { col++; BrickSoundEffect.MOVE } else null
            BrickInput.UP, BrickInput.ACTION -> {
                val last = stack[2]
                stack = intArrayOf(last, stack[0], stack[1])
                BrickSoundEffect.ROTATE
            }
            BrickInput.DOWN -> {
                if (canOccupy(col, topY + 1)) { topY++; score += 1L; BrickSoundEffect.MOVE }
                else lockAndResolve()
            }
        }
    }

    private fun canOccupy(c: Int, ty: Int): Boolean {
        if (c !in 0 until BRICK_COLS || ty < 0 || ty + 2 >= BRICK_ROWS) return false
        return board.getCell(c, ty) == 0 && board.getCell(c, ty + 1) == 0 && board.getCell(c, ty + 2) == 0
    }

    override fun tick(): BrickSoundEffect? {
        if (gameOver) return null
        return if (canOccupy(col, topY + 1)) { topY++; null } else lockAndResolve()
    }

    private fun lockAndResolve(): BrickSoundEffect {
        for (i in 0..2) {
            if (topY + i in 0 until BRICK_ROWS) board.setCell(col, topY + i, stack[i])
        }
        var totalCleared = 0
        var chain = 1
        while (true) {
            val toClear = mutableSetOf<Pair<Int, Int>>()
            val dirs = listOf(1 to 0, 0 to 1, 1 to 1, 1 to -1)
            for (y in 0 until BRICK_ROWS) for (x in 0 until BRICK_COLS) {
                val p = board.getCell(x, y)
                if (p == 0) continue
                for ((dx, dy) in dirs) {
                    val run = mutableListOf(x to y)
                    var nx = x + dx; var ny = y + dy
                    while (nx in 0 until BRICK_COLS && ny in 0 until BRICK_ROWS && board.getCell(nx, ny) == p) {
                        run.add(nx to ny); nx += dx; ny += dy
                    }
                    if (run.size >= 3) toClear.addAll(run)
                }
            }
            if (toClear.isEmpty()) break
            toClear.forEach { (cx, cy) -> board.setCell(cx, cy, 0) }
            totalCleared += toClear.size
            score += toClear.size * 35L * chain * (1 + level / 10)
            chain++
            // Apply gravity per column
            for (x in 0 until BRICK_COLS) {
                var writeY = BRICK_ROWS - 1
                for (y in BRICK_ROWS - 1 downTo 0) {
                    val v = board.getCell(x, y)
                    if (v != 0) {
                        board.setCell(x, y, 0)
                        board.setCell(x, writeY, v)
                        writeY--
                    }
                }
            }
        }
        if (totalCleared > 0) {
            matched += totalCleared
            level = clampLevel(startLevel + matched / 6)
            spawnStack()
            return if (gameOver) BrickSoundEffect.GAME_OVER else BrickSoundEffect.LINE_CLEAR
        }
        spawnStack()
        return if (gameOver) BrickSoundEffect.GAME_OVER else BrickSoundEffect.MOVE
    }

    private fun gemLabel(code: Int): String? = when (code) {
        1 -> "A"
        3 -> "B"
        4 -> "C"
        5 -> "D"
        6 -> "E"
        else -> null
    }

    override fun tickIntervalMs(): Long = scaledLevelInterval(480L, 95L, level)

    override fun snapshot(): BrickSnapshot {
        val g = board.copyOf()
        val labels = mutableMapOf<Int, String>()
        for (i in g.indices) {
            gemLabel(g[i])?.let { labels[i] = it }
        }
        if (!gameOver) {
            for (i in 0..2) {
                if (topY + i in 0 until BRICK_ROWS) {
                    g.setCell(col, topY + i, stack[i])
                    gemLabel(stack[i])?.let { labels[(topY + i) * BRICK_COLS + col] = it }
                }
            }
        }
        return BrickSnapshot(
            grid = g, score = score, lines = matched, level = level,
            lives = if (gameOver) 0 else 1, gameOver = gameOver,
            statusText = if (gameOver) "STACKED!" else "M$matched • L$level",
            nextPreview = listOf(1 to 0, 1 to 1, 1 to 2),
            cellLabels = labels
        )
    }
}

// -------------------------------------------------------------------------
// 12. PINBALL — 300 Levels
// Classic LCD pinball table with twin flippers & bumper blocks!
// -------------------------------------------------------------------------
class PinballGame : BrickGameEngine {
    override val type = BrickGameType.PINBALL
    private var bx = 4
    private var by = 5
    private var vx = 1
    private var vy = 1
    private var leftFlipUp = 0
    private var rightFlipUp = 0
    private val bumpers = listOf(2 to 5, 7 to 5, 4 to 8, 5 to 8, 2 to 11, 7 to 11)
    private var hits = 0
    private var score = 0L
    private var startLevel = 1
    private var level = 1
    private var lives = 3
    private var gameOver = false
    private val rng = Random(System.currentTimeMillis() + 113)

    init { reset() }

    override fun setStartLevel(level: Int) { startLevel = clampLevel(level); reset() }

    override fun reset() {
        score = 0L; hits = 0; level = startLevel; lives = 3; gameOver = false
        leftFlipUp = 0; rightFlipUp = 0
        serveBall()
    }

    private fun serveBall() {
        bx = if (rng.nextBoolean()) 3 else 6
        by = 3
        vx = if (rng.nextBoolean()) 1 else -1
        vy = 1
    }

    override fun input(cmd: BrickInput): BrickSoundEffect? {
        if (gameOver) return null
        return when (cmd) {
            BrickInput.LEFT -> { leftFlipUp = 3; BrickSoundEffect.ROTATE }
            BrickInput.RIGHT -> { rightFlipUp = 3; BrickSoundEffect.ROTATE }
            BrickInput.ACTION, BrickInput.UP -> { leftFlipUp = 3; rightFlipUp = 3; BrickSoundEffect.ROTATE }
            BrickInput.DOWN -> { serveBall(); BrickSoundEffect.FIRE }
        }
    }

    override fun tick(): BrickSoundEffect? {
        if (gameOver) return null
        if (leftFlipUp > 0) leftFlipUp--
        if (rightFlipUp > 0) rightFlipUp--
        var sound: BrickSoundEffect? = null
        var nx = bx + vx
        var ny = by + vy

        // Walls & top arch
        if (nx <= 0 || nx >= BRICK_COLS - 1) { vx = -vx; nx = (bx + vx).coerceIn(1, BRICK_COLS - 2); sound = BrickSoundEffect.MOVE }
        if (ny <= 1) { vy = 1; ny = 2; sound = BrickSoundEffect.MOVE }

        // Bumpers bounce & score!
        if ((nx to ny) in bumpers) {
            hits++
            score += 45L * (1 + level / 8)
            level = clampLevel(startLevel + hits / 4)
            vy = if (by < ny) -1 else 1
            vx = if (bx < nx) -1 else if (bx > nx) 1 else if (rng.nextBoolean()) 1 else -1
            nx = (bx + vx).coerceIn(1, BRICK_COLS - 2)
            ny = (by + vy).coerceIn(2, BRICK_ROWS - 1)
            sound = BrickSoundEffect.SCORE
        }

        // Slingshot / Twin Flippers at rows 16-17
        val leftZone = nx in 1..4
        val rightZone = nx in 5..8
        if (ny >= 17 && by <= 17) {
            if (leftZone && leftFlipUp > 0) {
                vy = -1; vx = 1; ny = 16; score += 15L; sound = BrickSoundEffect.FIRE
            } else if (rightZone && rightFlipUp > 0) {
                vy = -1; vx = -1; ny = 16; score += 15L; sound = BrickSoundEffect.FIRE
            } else if (nx == 1 || nx == 8) {
                vy = -1; vx = if (nx == 1) 1 else -1; ny = 16; sound = BrickSoundEffect.MOVE
            }
        }

        if (ny >= BRICK_ROWS) {
            lives--
            if (lives <= 0) { gameOver = true; return BrickSoundEffect.GAME_OVER }
            serveBall(); return BrickSoundEffect.HIT
        }

        bx = nx.coerceIn(1, BRICK_COLS - 2)
        by = ny.coerceIn(2, BRICK_ROWS - 1)
        return sound
    }

    override fun tickIntervalMs(): Long = scaledLevelInterval(165L, 58L, level)

    override fun snapshot(): BrickSnapshot {
        val g = IntArray(BRICK_COLS * BRICK_ROWS)
        // Table walls
        for (y in 0 until BRICK_ROWS) { g.setCell(0, y, 1); g.setCell(9, y, 1) }
        for (x in 0 until BRICK_COLS) g.setCell(x, 0, 1)
        // Bumpers
        bumpers.forEach { (x, y) -> g.setCell(x, y, 6) }
        // Left & Right flippers
        val ly = if (leftFlipUp > 0) 16 else 17
        val ry = if (rightFlipUp > 0) 16 else 17
        g.setCell(2, 17, 2); g.setCell(3, ly, 2); g.setCell(4, ly, 2)
        g.setCell(7, 17, 2); g.setCell(6, ry, 2); g.setCell(5, ry, 2)
        // Ball
        g.setCell(bx, by, 5)
        return BrickSnapshot(
            grid = g, score = score, lines = hits, level = level,
            lives = lives, gameOver = gameOver,
            statusText = if (gameOver) "DRAINED!" else "HIT $hits • L$level"
        )
    }
}

// -------------------------------------------------------------------------
// 13. SUBMARINE ATTACK — 300 Levels
// Surface ship drops depth charges onto passing submarines below!
// -------------------------------------------------------------------------
class SubmarineAttackGame : BrickGameEngine {
    override val type = BrickGameType.SUBMARINE_ATTACK
    private data class Sub(var x: Int, val y: Int, val dir: Int, val len: Int)

    private var shipX = 4
    private val charges = mutableListOf<Pair<Int, Int>>()
    private val subs = mutableListOf<Sub>()
    private val torpedoes = mutableListOf<Pair<Int, Int>>()
    private var score = 0L
    private var sunk = 0
    private var startLevel = 1
    private var level = 1
    private var lives = 3
    private var tickCount = 0
    private var gameOver = false
    private val rng = Random(System.currentTimeMillis() + 127)

    init { reset() }

    override fun setStartLevel(level: Int) { startLevel = clampLevel(level); reset() }

    override fun reset() {
        shipX = 4; charges.clear(); subs.clear(); torpedoes.clear()
        score = 0L; sunk = 0; level = startLevel; lives = 3; tickCount = 0; gameOver = false
        repeat(2) { spawnSub() }
    }

    private fun spawnSub() {
        val dir = if (rng.nextBoolean()) 1 else -1
        val y = listOf(7, 10, 13, 16).random(rng)
        val x = if (dir == 1) 0 else BRICK_COLS - 2
        subs.add(Sub(x, y, dir, if (level >= 50) 2 else 3))
    }

    override fun input(cmd: BrickInput): BrickSoundEffect? {
        if (gameOver) return null
        return when (cmd) {
            BrickInput.LEFT -> if (shipX > 0) { shipX--; BrickSoundEffect.MOVE } else null
            BrickInput.RIGHT -> if (shipX < BRICK_COLS - 2) { shipX++; BrickSoundEffect.MOVE } else null
            BrickInput.DOWN, BrickInput.ACTION, BrickInput.UP -> if (charges.size < 3) {
                charges.add((shipX + 1).coerceIn(0, BRICK_COLS - 1) to 4); BrickSoundEffect.FIRE
            } else null
        }
    }

    override fun tick(): BrickSoundEffect? {
        if (gameOver) return null
        tickCount++
        var sound: BrickSoundEffect? = null

        val nextCharges = mutableListOf<Pair<Int, Int>>()
        for ((cx, cy) in charges) {
            val ny = cy + 1
            if (ny >= BRICK_ROWS) continue
            val hit = subs.firstOrNull { s -> s.y == ny && cx in s.x until (s.x + s.len) }
            if (hit != null) {
                subs.remove(hit); sunk++
                score += 60L * (1 + level / 10)
                level = clampLevel(startLevel + sunk / 3)
                sound = BrickSoundEffect.LINE_CLEAR
            } else nextCharges.add(cx to ny)
        }
        charges.clear(); charges.addAll(nextCharges)

        val nextTorp = mutableListOf<Pair<Int, Int>>()
        for ((tx, ty) in torpedoes) {
            val ny = ty - 1
            if (ny <= 3 && tx in shipX..(shipX + 1)) {
                lives--
                if (lives <= 0) { gameOver = true; return BrickSoundEffect.GAME_OVER }
                torpedoes.clear(); return BrickSoundEffect.HIT
            } else if (ny > 3) nextTorp.add(tx to ny)
        }
        torpedoes.clear(); torpedoes.addAll(nextTorp)

        val moveEvery = if (level >= 100) 2 else 3
        if (tickCount % moveEvery == 0) {
            val iter = subs.iterator()
            while (iter.hasNext()) {
                val s = iter.next()
                s.x += s.dir
                if (s.x > BRICK_COLS || s.x + s.len < 0) iter.remove()
                else if (rng.nextFloat() < (0.08f + level / 1500f).coerceAtMost(0.28f)) {
                    torpedoes.add((s.x + s.len / 2).coerceIn(0, BRICK_COLS - 1) to (s.y - 1))
                }
            }
        }
        val maxSubs = (2 + level / 60).coerceAtMost(5)
        if (subs.size < maxSubs && tickCount % 6 == 0) spawnSub()
        return sound
    }

    override fun tickIntervalMs(): Long = scaledLevelInterval(185L, 68L, level)

    override fun snapshot(): BrickSnapshot {
        val g = IntArray(BRICK_COLS * BRICK_ROWS)
        // Waterline
        for (x in 0 until BRICK_COLS) g.setCell(x, 3, 3)
        // Ship
        g.setCell(shipX, 2, 2); g.setCell((shipX + 1).coerceAtMost(9), 2, 2)
        // Subs
        subs.forEach { s -> for (i in 0 until s.len) g.setCell(s.x + i, s.y, 1) }
        // Charges & torpedoes
        charges.forEach { (cx, cy) -> g.setCell(cx, cy, 4) }
        torpedoes.forEach { (tx, ty) -> g.setCell(tx, ty, 5) }
        return BrickSnapshot(
            grid = g, score = score, lines = sunk, level = level,
            lives = lives, gameOver = gameOver,
            statusText = if (gameOver) "SUNK!" else "KO $sunk • L$level"
        )
    }
}

// -------------------------------------------------------------------------
// 14. FLAPPY BRICK (Bird) — 300 Levels
// -------------------------------------------------------------------------
class FlappyBrickGame : BrickGameEngine {
    override val type = BrickGameType.FLAPPY_BRICK
    private data class Pipe(var x: Int, val gapY: Int, val gapSize: Int, var passed: Boolean = false)

    private var birdY = 9
    private var vy = 0
    private val pipes = mutableListOf<Pipe>()
    private var score = 0L
    private var passed = 0
    private var startLevel = 1
    private var level = 1
    private var tickCount = 0
    private var gameOver = false
    private val rng = Random(System.currentTimeMillis() + 139)

    init { reset() }

    override fun setStartLevel(level: Int) { startLevel = clampLevel(level); reset() }

    override fun reset() {
        birdY = 9; vy = 0; pipes.clear()
        score = 0L; passed = 0; level = startLevel; tickCount = 0; gameOver = false
        spawnPipe(9)
    }

    private fun spawnPipe(x: Int) {
        val gap = when {
            level >= 150 -> 4
            level >= 3 -> 5
            else -> 6
        }
        val gapY = 2 + rng.nextInt((BRICK_ROWS - gap - 4).coerceAtLeast(1))
        pipes.add(Pipe(x, gapY, gap))
    }

    override fun input(cmd: BrickInput): BrickSoundEffect? {
        if (gameOver) return null
        return if (cmd == BrickInput.ACTION || cmd == BrickInput.UP) {
            vy = -2
            birdY = (birdY - 2).coerceAtLeast(0)
            BrickSoundEffect.MOVE
        } else null
    }

    override fun tick(): BrickSoundEffect? {
        if (gameOver) return null
        tickCount++
        var sound: BrickSoundEffect? = null
        // Smooth gravity
        if (vy < 0) vy++ else birdY++
        if (birdY >= BRICK_ROWS || birdY < 0) {
            gameOver = true; return BrickSoundEffect.GAME_OVER
        }
        if (tickCount % 2 == 0) {
            pipes.forEach { p ->
                p.x--
                if (!p.passed && p.x < 2) {
                    p.passed = true; passed++
                    score += 50L * (1 + level / 10)
                    level = clampLevel(startLevel + passed / 2)
                    sound = BrickSoundEffect.SCORE
                }
            }
            pipes.removeAll { it.x < -1 }
            if (pipes.isEmpty() || pipes.last().x <= 4) spawnPipe(BRICK_COLS - 1)
        }
        // Collision check at bird x = 2
        val hit = pipes.any { p ->
            p.x == 2 && (birdY < p.gapY || birdY >= p.gapY + p.gapSize)
        }
        if (hit) { gameOver = true; return BrickSoundEffect.GAME_OVER }
        return sound
    }

    override fun tickIntervalMs(): Long = scaledLevelInterval(225L, 78L, level)

    override fun snapshot(): BrickSnapshot {
        val g = IntArray(BRICK_COLS * BRICK_ROWS)
        pipes.forEach { p ->
            for (y in 0 until BRICK_ROWS) {
                if (y < p.gapY || y >= p.gapY + p.gapSize) g.setCell(p.x, y, 1)
            }
        }
        g.setCell(2, birdY.coerceIn(0, BRICK_ROWS - 1), 2)
        return BrickSnapshot(
            grid = g, score = score, lines = passed, level = level,
            lives = if (gameOver) 0 else 1, gameOver = gameOver,
            statusText = if (gameOver) "BONK!" else "P$passed • L$level"
        )
    }
}

// -------------------------------------------------------------------------
// 15. SIMON SAYS (Memory) — 300 Levels
// Watch flashing quadrant blocks, then repeat with D-Pad (U/R/D/L) or Tap!
// -------------------------------------------------------------------------
class SimonSaysGame : BrickGameEngine {
    override val type = BrickGameType.SIMON_SAYS
    // 0 = UP (Top), 1 = RIGHT, 2 = DOWN (Bottom), 3 = LEFT
    private val sequence = mutableListOf<Int>()
    private var showIdx = 0
    private var showing = true
    private var flashOn = false
    private var inputIdx = 0
    private var activeQuad = -1
    private var score = 0L
    private var startLevel = 1
    private var level = 1
    private var gameOver = false
    private val rng = Random(System.currentTimeMillis() + 149)

    init { reset() }

    override fun setStartLevel(level: Int) { startLevel = clampLevel(level); reset() }

    override fun reset() {
        sequence.clear()
        score = 0L; level = startLevel; gameOver = false
        val initLen = (2 + (level - 1) / 35).coerceAtMost(7)
        repeat(initLen) { sequence.add(rng.nextInt(4)) }
        startShow()
    }

    private fun startShow() {
        showing = true; showIdx = 0; flashOn = true; activeQuad = sequence.firstOrNull() ?: -1; inputIdx = 0
    }

    override fun onGridTap(col: Int, row: Int): BrickSoundEffect? {
        if (gameOver || showing) return null
        val quad = when {
            row < 7 -> 0
            row > 12 -> 2
            col < 5 -> 3
            else -> 1
        }
        return submitQuad(quad)
    }

    override fun input(cmd: BrickInput): BrickSoundEffect? {
        if (gameOver || showing) return null
        val quad = when (cmd) {
            BrickInput.UP -> 0
            BrickInput.RIGHT -> 1
            BrickInput.DOWN -> 2
            BrickInput.LEFT -> 3
            BrickInput.ACTION -> return if (sequence.isNotEmpty()) { startShow(); BrickSoundEffect.ROTATE } else null
        }
        return submitQuad(quad)
    }

    private fun submitQuad(quad: Int): BrickSoundEffect {
        activeQuad = quad
        if (sequence.getOrNull(inputIdx) == quad) {
            inputIdx++
            score += 25L * (1 + level / 10)
            if (inputIdx >= sequence.size) {
                level = clampLevel(level + 1)
                score += 100L
                if (sequence.size < 18) sequence.add(rng.nextInt(4)) else sequence[rng.nextInt(sequence.size)] = rng.nextInt(4)
                startShow()
                return BrickSoundEffect.LEVEL_UP
            }
            return BrickSoundEffect.SCORE
        } else {
            gameOver = true
            return BrickSoundEffect.GAME_OVER
        }
    }

    override fun tick(): BrickSoundEffect? {
        if (gameOver || !showing) return null
        if (flashOn) {
            flashOn = false
            activeQuad = -1
            return null
        } else {
            showIdx++
            if (showIdx >= sequence.size) {
                showing = false
                activeQuad = -1
                return BrickSoundEffect.MOVE
            }
            flashOn = true
            activeQuad = sequence[showIdx]
            return BrickSoundEffect.ROTATE
        }
    }

    override fun tickIntervalMs(): Long = scaledLevelInterval(420L, 145L, level)

    private fun fillQuad(g: IntArray, q: Int, v: Int) {
        val (x0, y0) = when (q) {
            0 -> 3 to 3
            1 -> 6 to 8
            2 -> 3 to 13
            else -> 0 to 8
        }
        for (y in y0 until y0 + 4) for (x in x0 until x0 + 4) g.setCell(x, y, v)
    }

    override fun snapshot(): BrickSnapshot {
        val g = IntArray(BRICK_COLS * BRICK_ROWS)
        for (q in 0..3) fillQuad(g, q, if (q == activeQuad) 2 else 3)
        val labels = mapOf(
            (4 + 4 * BRICK_COLS) to "U",
            (7 + 9 * BRICK_COLS) to "R",
            (4 + 14 * BRICK_COLS) to "D",
            (1 + 9 * BRICK_COLS) to "L"
        )
        return BrickSnapshot(
            grid = g, score = score, lines = sequence.size, level = level,
            lives = if (gameOver) 0 else 1, gameOver = gameOver,
            statusText = when {
                gameOver -> "WRONG SEQ!"
                showing -> "WATCH ${showIdx + 1}/${sequence.size}"
                else -> "YOUR TURN $inputIdx/${sequence.size}"
            },
            cellLabels = labels
        )
    }
}

// -------------------------------------------------------------------------
// 16. WHACK-A-BRICK — 300 Levels
// Move cursor with D-Pad + WHACK, OR tap directly on popping bricks!
// -------------------------------------------------------------------------
class WhackABrickGame : BrickGameEngine {
    override val type = BrickGameType.WHACK_A_BRICK
    private val slotCoords = listOf(
        1 to 5, 4 to 5, 7 to 5,
        1 to 9, 4 to 9, 7 to 9,
        1 to 13, 4 to 13, 7 to 13
    )
    private var cursor = 4
    private var activeSlot = -1
    private var slotTtl = 0
    private var score = 0L
    private var whacked = 0
    private var startLevel = 1
    private var level = 1
    private var lives = 3
    private var gameOver = false
    private val rng = Random(System.currentTimeMillis() + 163)

    init { reset() }

    override fun setStartLevel(level: Int) { startLevel = clampLevel(level); reset() }

    override fun reset() {
        cursor = 4; score = 0L; whacked = 0; level = startLevel; lives = 3; gameOver = false
        spawnMole()
    }

    private fun spawnMole() {
        activeSlot = rng.nextInt(9)
        slotTtl = (8 - level / 60).coerceAtLeast(3)
    }

    override fun onGridTap(col: Int, row: Int): BrickSoundEffect? {
        if (gameOver) return null
        val tappedSlot = slotCoords.indexOfFirst { (sx, sy) -> col in sx..(sx + 1) && row in sy..(sy + 1) }
        if (tappedSlot >= 0) {
            cursor = tappedSlot
            return whackCurrent()
        }
        return null
    }

    override fun input(cmd: BrickInput): BrickSoundEffect? {
        if (gameOver) return null
        val r = cursor / 3; val c = cursor % 3
        return when (cmd) {
            BrickInput.UP -> { if (r > 0) cursor -= 3; BrickSoundEffect.MOVE }
            BrickInput.DOWN -> { if (r < 2) cursor += 3; BrickSoundEffect.MOVE }
            BrickInput.LEFT -> { if (c > 0) cursor -= 1; BrickSoundEffect.MOVE }
            BrickInput.RIGHT -> { if (c < 2) cursor += 1; BrickSoundEffect.MOVE }
            BrickInput.ACTION -> whackCurrent()
        }
    }

    private fun whackCurrent(): BrickSoundEffect {
        return if (cursor == activeSlot) {
            whacked++
            score += 40L * (1 + level / 10)
            level = clampLevel(startLevel + whacked / 3)
            spawnMole()
            BrickSoundEffect.SCORE
        } else {
            lives--
            if (lives <= 0) { gameOver = true; BrickSoundEffect.GAME_OVER }
            else BrickSoundEffect.HIT
        }
    }

    override fun tick(): BrickSoundEffect? {
        if (gameOver) return null
        slotTtl--
        if (slotTtl <= 0) {
            lives--
            if (lives <= 0) { gameOver = true; return BrickSoundEffect.GAME_OVER }
            spawnMole()
            return BrickSoundEffect.HIT
        }
        return null
    }

    override fun tickIntervalMs(): Long = scaledLevelInterval(360L, 115L, level)

    override fun snapshot(): BrickSnapshot {
        val g = IntArray(BRICK_COLS * BRICK_ROWS)
        slotCoords.forEachIndexed { idx, (sx, sy) ->
            val v = when {
                idx == activeSlot && idx == cursor -> 6
                idx == activeSlot -> 1
                idx == cursor -> 2
                else -> 3
            }
            for (dy in 0..1) for (dx in 0..1) g.setCell(sx + dx, sy + dy, v)
        }
        return BrickSnapshot(
            grid = g, score = score, lines = whacked, level = level,
            lives = lives, gameOver = gameOver,
            statusText = if (gameOver) "MISSED!" else "HIT $whacked • L$level"
        )
    }
}

// -------------------------------------------------------------------------
// 17. PING PONG (Pong) — 300 Levels (Top VS Bot & 1v1 game!)
// -------------------------------------------------------------------------
class PingPongGame : BrickGameEngine {
    override val type = BrickGameType.PING_PONG
    private var pX = 3
    private var botX = 3
    private val padW = 3
    private var bx = 4
    private var by = 10
    private var vx = 1
    private var vy = 1
    private var score = 0L
    private var rally = 0
    private var startLevel = 1
    private var level = 1
    private var lives = 3
    private var gameOver = false
    private val rng = Random(System.currentTimeMillis() + 179)

    init { reset() }

    override fun setStartLevel(level: Int) { startLevel = clampLevel(level); reset() }

    override fun reset() {
        pX = 3; botX = 3; score = 0L; rally = 0; level = startLevel; lives = 3; gameOver = false
        resetBall(1)
    }

    private fun resetBall(dirY: Int) {
        bx = 4; by = 10; vx = if (rng.nextBoolean()) 1 else -1; vy = dirY
    }

    override fun input(cmd: BrickInput): BrickSoundEffect? {
        if (gameOver) return null
        return when (cmd) {
            BrickInput.LEFT -> if (pX > 0) { pX--; BrickSoundEffect.MOVE } else null
            BrickInput.RIGHT -> if (pX + padW < BRICK_COLS) { pX++; BrickSoundEffect.MOVE } else null
            BrickInput.ACTION, BrickInput.UP -> {
                if (by in 15..18 && bx in pX until (pX + padW)) {
                    vy = -1; score += 15L; BrickSoundEffect.FIRE
                } else null
            }
            BrickInput.DOWN -> null
        }
    }

    override fun tick(): BrickSoundEffect? {
        if (gameOver) return null
        var sound: BrickSoundEffect? = null
        // Smart Bot paddle at row 1 scales accuracy with level
        val trackChance = (0.58f + level / 750f).coerceAtMost(0.92f)
        if (rng.nextFloat() < trackChance) {
            val botCenter = botX + 1
            if (bx < botCenter && botX > 0) botX--
            else if (bx > botCenter && botX + padW < BRICK_COLS) botX++
        }

        var nx = bx + vx
        var ny = by + vy
        if (nx < 0 || nx >= BRICK_COLS) { vx = -vx; nx = (bx + vx).coerceIn(0, BRICK_COLS - 1); sound = BrickSoundEffect.MOVE }

        if (by >= 2 && ny <= 1 && nx in botX until (botX + padW)) {
            vy = 1; ny = 2; vx = when (nx - botX) { 0 -> -1; padW - 1 -> 1; else -> vx }
            sound = BrickSoundEffect.ROTATE
        } else if (ny <= 0) {
            score += 80L * (1 + level / 10); rally++
            level = clampLevel(startLevel + rally / 2)
            resetBall(1); return BrickSoundEffect.LEVEL_UP
        }

        if (by <= 17 && ny >= 18 && nx in pX until (pX + padW)) {
            vy = -1; ny = 17; vx = when (nx - pX) { 0 -> -1; padW - 1 -> 1; else -> vx }
            rally++; score += 20L
            level = clampLevel(startLevel + rally / 3)
            sound = BrickSoundEffect.SCORE
        } else if (ny >= BRICK_ROWS) {
            lives--
            if (lives <= 0) { gameOver = true; return BrickSoundEffect.GAME_OVER }
            resetBall(-1); return BrickSoundEffect.HIT
        }
        bx = nx.coerceIn(0, BRICK_COLS - 1); by = ny.coerceIn(0, BRICK_ROWS - 1)
        return sound
    }

    override fun tickIntervalMs(): Long = scaledLevelInterval(165L, 58L, level)

    override fun snapshot(): BrickSnapshot {
        val g = IntArray(BRICK_COLS * BRICK_ROWS)
        for (x in 0 until BRICK_COLS step 2) g.setCell(x, 10, 3)
        for (i in 0 until padW) { g.setCell(botX + i, 1, 1); g.setCell(pX + i, 18, 2) }
        g.setCell(bx, by, 5)
        return BrickSnapshot(
            grid = g, score = score, lines = rally, level = level,
            lives = lives, gameOver = gameOver,
            statusText = if (gameOver) "MATCH OVER" else "RAL $rally • L$level"
        )
    }
}
