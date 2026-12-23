package com.example.games

import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random

interface BrickGameEngine {
    val type: BrickGameType
    fun reset()
    fun setStartLevel(level: Int) {}
    fun input(cmd: BrickInput): BrickSoundEffect?
    fun onGridTap(col: Int, row: Int): BrickSoundEffect? = input(BrickInput.ACTION)
    fun tick(): BrickSoundEffect?
    fun tickIntervalMs(): Long
    fun snapshot(): BrickSnapshot
}

fun createBrickGameEngine(type: BrickGameType): BrickGameEngine = when (type) {
    // Original 10 Classics
    BrickGameType.BLOCK_DROP -> BlockDropGame()
    BrickGameType.ROAD_RACER -> RoadRacerGame()
    BrickGameType.TANK_BATTLE -> TankBattleGame()
    BrickGameType.SNAKE -> SnakeGame()
    BrickGameType.BRICK_BREAKER -> BrickBreakerGame()
    BrickGameType.SKY_BOMBER -> SkyBomberGame()
    BrickGameType.FROG_PATH -> FrogPathGame()
    BrickGameType.ALIEN_ATTACK -> AlienAttackGame()
    BrickGameType.WALL_SHOOTER -> WallShooterGame()
    BrickGameType.BOX_PUSHER -> BoxPusherGame()
    // New 20 Classics (Total 30)
    BrickGameType.BRICK_MATCH -> BrickMatchGame()
    BrickGameType.PINBALL -> PinballGame()
    BrickGameType.SUBMARINE_ATTACK -> SubmarineAttackGame()
    BrickGameType.FLAPPY_BRICK -> FlappyBrickGame()
    BrickGameType.SIMON_SAYS -> SimonSaysGame()
    BrickGameType.WHACK_A_BRICK -> WhackABrickGame()
    BrickGameType.PING_PONG -> PingPongGame()
    BrickGameType.SPACE_DODGE -> SpaceDodgeGame()
    BrickGameType.BRIDGE_BUILDER -> BridgeBuilderGame()
    BrickGameType.COLOR_FLOOD -> ColorFloodGame()
    BrickGameType.LASER_DEFLECTOR -> LaserDeflectorGame()
    BrickGameType.ELEVATOR_JUMP -> ElevatorJumpGame()
    BrickGameType.PENALTY_SHOOTOUT -> PenaltyShootoutGame()
    BrickGameType.BASKETBALL_HOOP -> BasketballHoopGame()
    BrickGameType.MAZE_RUNNER -> MazeRunnerGame()
    BrickGameType.TOWER_STACKER -> TowerStackerGame()
    BrickGameType.MINE_SWEEPER -> MineSweeperGame()
    BrickGameType.RIVER_RAID -> RiverRaidGame()
    BrickGameType.DUCK_HUNT -> DuckHuntGame()
    BrickGameType.CONNECT_FOUR -> ConnectFourGame()
}

internal fun IntArray.setCell(x: Int, y: Int, v: Int) {
    if (x in 0 until BRICK_COLS && y in 0 until BRICK_ROWS) {
        this[y * BRICK_COLS + x] = v
    }
}

internal fun IntArray.getCell(x: Int, y: Int): Int {
    if (x !in 0 until BRICK_COLS || y !in 0 until BRICK_ROWS) return 0
    return this[y * BRICK_COLS + x]
}

/**
 * Smooth Level 1..300 tick-speed curve:
 * - Level 1: baseMs (friendly)
 * - Level 3: noticeable crisp arcade bump
 * - Level 300: minMs (intense master challenge, still humanly playable!)
 */
internal fun scaledLevelInterval(baseMs: Long, minMs: Long, level: Int): Long {
    val clamped = level.coerceIn(1, MAX_BRICK_LEVEL)
    val t = sqrt((clamped - 1).toDouble() / (MAX_BRICK_LEVEL - 1).toDouble())
    // Give Level 3 a clear arcade step-up
    val lv3Boost = if (clamped >= 3) 0.08 else 0.0
    val ratio = (t + lv3Boost).coerceIn(0.0, 1.0)
    return (baseMs - ((baseMs - minMs) * ratio)).toLong().coerceAtLeast(minMs)
}

internal fun clampLevel(level: Int): Int = level.coerceIn(1, MAX_BRICK_LEVEL)

// -------------------------------------------------------------------------
// 1. BLOCK DROP (Tetris) — 300 Levels
// -------------------------------------------------------------------------
class BlockDropGame : BrickGameEngine {
    override val type = BrickGameType.BLOCK_DROP
    private val board = IntArray(BRICK_COLS * BRICK_ROWS)
    private var curType = 0
    private var nextType = 0
    private var curRot = 0
    private var curX = 3
    private var curY = 0
    private var score = 0L
    private var lines = 0
    private var startLevel = 1
    private var level = 1
    private var gameOver = false
    private var lockTicks = 0
    private val rng = Random(System.currentTimeMillis())

    private val shapes: List<List<List<Pair<Int, Int>>>> = listOf(
        listOf(listOf(0 to 1, 1 to 1, 2 to 1, 3 to 1), listOf(2 to 0, 2 to 1, 2 to 2, 2 to 3)),
        listOf(listOf(1 to 0, 2 to 0, 1 to 1, 2 to 1)),
        listOf(
            listOf(1 to 0, 0 to 1, 1 to 1, 2 to 1), listOf(1 to 0, 1 to 1, 2 to 1, 1 to 2),
            listOf(0 to 1, 1 to 1, 2 to 1, 1 to 2), listOf(1 to 0, 0 to 1, 1 to 1, 1 to 2)
        ),
        listOf(
            listOf(2 to 0, 0 to 1, 1 to 1, 2 to 1), listOf(1 to 0, 1 to 1, 1 to 2, 2 to 2),
            listOf(0 to 1, 1 to 1, 2 to 1, 0 to 2), listOf(0 to 0, 1 to 0, 1 to 1, 1 to 2)
        ),
        listOf(
            listOf(0 to 0, 0 to 1, 1 to 1, 2 to 1), listOf(1 to 0, 2 to 0, 1 to 1, 1 to 2),
            listOf(0 to 1, 1 to 1, 2 to 1, 2 to 2), listOf(1 to 0, 1 to 1, 0 to 2, 1 to 2)
        ),
        listOf(listOf(1 to 0, 2 to 0, 0 to 1, 1 to 1), listOf(1 to 0, 1 to 1, 2 to 1, 2 to 2)),
        listOf(listOf(0 to 0, 1 to 0, 1 to 1, 2 to 1), listOf(2 to 0, 1 to 1, 2 to 1, 1 to 2))
    )

    init { reset() }

    override fun setStartLevel(level: Int) {
        startLevel = clampLevel(level)
        reset()
    }

    override fun reset() {
        board.fill(0)
        score = 0L
        lines = 0
        level = startLevel
        gameOver = false
        lockTicks = 0
        // Seed subtle challenge garbage rows on Level 3+ (capped safely so top is always open)
        if (level >= 3) {
            val seedRows = ((level / 35) + 1).coerceAtMost(6)
            val srng = Random(level * 131L)
            for (y in BRICK_ROWS - 1 downTo BRICK_ROWS - seedRows) {
                val gap = srng.nextInt(BRICK_COLS)
                for (x in 0 until BRICK_COLS) {
                    if (x != gap && srng.nextFloat() < 0.72f) board.setCell(x, y, 1)
                }
            }
        }
        nextType = rng.nextInt(shapes.size)
        spawnPiece()
    }

    private fun spawnPiece() {
        curType = nextType
        nextType = rng.nextInt(shapes.size)
        curRot = 0
        curX = 3
        curY = 0
        lockTicks = 0
        if (!canPlace(curType, curRot, curX, curY)) gameOver = true
    }

    private fun cells(t: Int, r: Int): List<Pair<Int, Int>> = shapes[t][r % shapes[t].size]

    private fun canPlace(t: Int, r: Int, ox: Int, oy: Int): Boolean =
        cells(t, r).all { (dx, dy) ->
            val x = ox + dx
            val y = oy + dy
            x in 0 until BRICK_COLS && y in 0 until BRICK_ROWS && board.getCell(x, y) == 0
        }

    fun hardDrop(): BrickSoundEffect? {
        if (gameOver) return null
        var dropped = 0
        while (canPlace(curType, curRot, curX, curY + 1)) { curY++; dropped++ }
        if (dropped > 0) score += dropped * 2L
        return lockAndClear()
    }

    override fun input(cmd: BrickInput): BrickSoundEffect? {
        if (gameOver) return null
        return when (cmd) {
            BrickInput.LEFT -> if (canPlace(curType, curRot, curX - 1, curY)) {
                curX--; lockTicks = 0; BrickSoundEffect.MOVE
            } else null
            BrickInput.RIGHT -> if (canPlace(curType, curRot, curX + 1, curY)) {
                curX++; lockTicks = 0; BrickSoundEffect.MOVE
            } else null
            BrickInput.DOWN -> if (canPlace(curType, curRot, curX, curY + 1)) {
                curY++; lockTicks = 0; score += 1L; BrickSoundEffect.MOVE
            } else lockAndClear()
            BrickInput.UP, BrickInput.ACTION -> {
                val nr = (curRot + 1) % shapes[curType].size
                val kick = listOf(0, -1, 1, -2, 2).firstOrNull { canPlace(curType, nr, curX + it, curY) }
                if (kick != null) {
                    curRot = nr; curX += kick; lockTicks = 0; BrickSoundEffect.ROTATE
                } else null
            }
        }
    }

    override fun tick(): BrickSoundEffect? {
        if (gameOver) return null
        return if (canPlace(curType, curRot, curX, curY + 1)) {
            curY++; lockTicks = 0; null
        } else {
            lockTicks++
            if (lockTicks >= 2) lockAndClear() else null
        }
    }

    private fun lockAndClear(): BrickSoundEffect {
        lockTicks = 0
        cells(curType, curRot).forEach { (dx, dy) -> board.setCell(curX + dx, curY + dy, 1) }
        var cleared = 0
        var y = BRICK_ROWS - 1
        while (y >= 0) {
            if ((0 until BRICK_COLS).all { board.getCell(it, y) != 0 }) {
                cleared++
                for (yy in y downTo 1) for (x in 0 until BRICK_COLS) board.setCell(x, yy, board.getCell(x, yy - 1))
                for (x in 0 until BRICK_COLS) board.setCell(x, 0, 0)
            } else y--
        }
        if (cleared > 0) {
            lines += cleared
            score += when (cleared) { 1 -> 100L; 2 -> 300L; 3 -> 500L; else -> 800L } * (1 + level / 5)
            val newLevel = clampLevel(startLevel + lines / 4)
            val leveled = newLevel > level
            level = newLevel
            spawnPiece()
            return if (gameOver) BrickSoundEffect.GAME_OVER else if (leveled) BrickSoundEffect.LEVEL_UP else BrickSoundEffect.LINE_CLEAR
        }
        score += 10L
        spawnPiece()
        return if (gameOver) BrickSoundEffect.GAME_OVER else BrickSoundEffect.MOVE
    }

    override fun tickIntervalMs(): Long = scaledLevelInterval(520L, 95L, level)

    override fun snapshot(): BrickSnapshot {
        val g = board.copyOf()
        if (!gameOver) {
            var gy = curY
            while (canPlace(curType, curRot, curX, gy + 1)) gy++
            if (gy > curY) {
                cells(curType, curRot).forEach { (dx, dy) ->
                    if (g.getCell(curX + dx, gy + dy) == 0) g.setCell(curX + dx, gy + dy, 3)
                }
            }
            cells(curType, curRot).forEach { (dx, dy) -> g.setCell(curX + dx, curY + dy, 2) }
        }
        return BrickSnapshot(
            grid = g, score = score, lines = lines, level = level,
            lives = if (gameOver) 0 else 1, gameOver = gameOver,
            statusText = if (gameOver) "GAME OVER" else "LVL $level/$MAX_BRICK_LEVEL",
            nextPreview = cells(nextType, 0)
        )
    }
}

// -------------------------------------------------------------------------
// 2. ROAD RACER — 300 Levels
// -------------------------------------------------------------------------
class RoadRacerGame : BrickGameEngine {
    override val type = BrickGameType.ROAD_RACER
    private val lanes = listOf(1, 4, 7)
    private var playerLane = 1
    private var enemies = mutableListOf<Pair<Int, Int>>()
    private var score = 0L
    private var startLevel = 1
    private var level = 1
    private var lives = 3
    private var roadOffset = 0
    private var spawnCooldown = 0
    private var passedCars = 0
    private var gameOver = false
    private val rng = Random(System.currentTimeMillis() + 11)

    init { reset() }

    override fun setStartLevel(level: Int) {
        startLevel = clampLevel(level)
        reset()
    }

    override fun reset() {
        playerLane = 1
        enemies.clear()
        score = 0L; level = startLevel; lives = 3; roadOffset = 0; spawnCooldown = 2; passedCars = 0; gameOver = false
    }

    override fun input(cmd: BrickInput): BrickSoundEffect? {
        if (gameOver) return null
        return when (cmd) {
            BrickInput.LEFT -> if (playerLane > 0) { playerLane--; BrickSoundEffect.MOVE } else null
            BrickInput.RIGHT -> if (playerLane < 2) { playerLane++; BrickSoundEffect.MOVE } else null
            BrickInput.UP, BrickInput.ACTION -> tick()
            BrickInput.DOWN -> null
        }
    }

    override fun tick(): BrickSoundEffect? {
        if (gameOver) return null
        roadOffset = (roadOffset + 1) % 4
        var sound: BrickSoundEffect? = null
        val next = mutableListOf<Pair<Int, Int>>()
        var passed = 0
        for ((lane, y) in enemies) {
            val ny = y + 1
            if (ny > BRICK_ROWS + 1) passed++ else next.add(lane to ny)
        }
        enemies = next
        if (passed > 0) {
            passedCars += passed
            score += passed * 20L * (1 + level / 8)
            level = clampLevel(startLevel + passedCars / 4)
            sound = BrickSoundEffect.SCORE
        }

        spawnCooldown--
        if (spawnCooldown <= 0) {
            val occupiedNearTop = enemies.filter { it.second <= 4 }.map { it.first }.toSet()
            val openLanes = (0..2).filter { it !in occupiedNearTop }
            if (openLanes.isNotEmpty()) {
                val laneA = openLanes.random(rng)
                enemies.add(laneA to -3)
                val doubleChance = if (level >= 3) (0.35f + (level / 600f)).coerceAtMost(0.75f) else 0f
                if (rng.nextFloat() < doubleChance) {
                    val remaining = openLanes.filter { it != laneA }
                    if (remaining.size >= 2) enemies.add(remaining.first() to -3)
                }
            }
            spawnCooldown = (8 - level / 50).coerceAtLeast(4)
        }

        val hit = enemies.any { (lane, ey) -> lane == playerLane && (ey + 3) >= 15 && ey <= 18 }
        if (hit) {
            lives--
            enemies.removeAll { it.first == playerLane && it.second >= 11 }
            if (lives <= 0) { gameOver = true; return BrickSoundEffect.GAME_OVER }
            return BrickSoundEffect.HIT
        }
        score += 2L
        return sound
    }

    override fun tickIntervalMs(): Long = scaledLevelInterval(195L, 62L, level)

    private fun drawCar(g: IntArray, x: Int, y: Int, v: Int) {
        g.setCell(x, y + 1, v); g.setCell(x + 1, y + 1, v)
        g.setCell(x, y + 2, v); g.setCell(x + 1, y + 2, v)
        g.setCell(x, y, v); g.setCell(x + 1, y + 3, v)
        g.setCell(x + 1, y, v); g.setCell(x, y + 3, v)
    }

    override fun snapshot(): BrickSnapshot {
        val g = IntArray(BRICK_COLS * BRICK_ROWS)
        for (y in 0 until BRICK_ROWS) {
            if ((y + roadOffset) % 4 != 3) { g.setCell(0, y, 3); g.setCell(9, y, 3) }
        }
        enemies.forEach { (lane, ey) -> drawCar(g, lanes[lane], ey, 1) }
        drawCar(g, lanes[playerLane], 15, 2)
        return BrickSnapshot(
            grid = g, score = score, lines = passedCars, level = level,
            lives = lives, gameOver = gameOver,
            statusText = if (gameOver) "CRASH!" else "SPD $level"
        )
    }
}

// -------------------------------------------------------------------------
// 3. TANK BATTLE — 300 Levels
// -------------------------------------------------------------------------
class TankBattleGame : BrickGameEngine {
    override val type = BrickGameType.TANK_BATTLE
    private data class Bullet(var x: Int, var y: Int, val dx: Int, val dy: Int, val fromPlayer: Boolean)
    private data class EnemyTank(var x: Int, var y: Int, var dx: Int, var dy: Int, var fireCd: Int)

    private var px = 4
    private var py = 16
    private var pdx = 0
    private var pdy = -1
    private val walls = mutableSetOf<Pair<Int, Int>>()
    private val enemies = mutableListOf<EnemyTank>()
    private val bullets = mutableListOf<Bullet>()
    private var score = 0L
    private var kills = 0
    private var startLevel = 1
    private var level = 1
    private var lives = 3
    private var tickCount = 0
    private var gameOver = false
    private val rng = Random(System.currentTimeMillis() + 23)

    init { reset() }

    override fun setStartLevel(level: Int) {
        startLevel = clampLevel(level)
        reset()
    }

    override fun reset() {
        px = 4; py = 16; pdx = 0; pdy = -1
        walls.clear(); enemies.clear(); bullets.clear()
        score = 0L; kills = 0; level = startLevel; lives = 3; tickCount = 0; gameOver = false
        val pattern = level % 4
        val wallCoords = when (pattern) {
            0 -> listOf(2 to 5, 3 to 5, 6 to 5, 7 to 5, 1 to 9, 4 to 9, 5 to 9, 8 to 9, 3 to 13, 6 to 13)
            1 -> listOf(2 to 6, 3 to 6, 6 to 6, 7 to 6, 2 to 10, 3 to 10, 6 to 10, 7 to 10, 4 to 13, 5 to 13, 1 to 14, 8 to 14)
            2 -> listOf(1 to 5, 2 to 5, 7 to 5, 8 to 5, 4 to 8, 5 to 8, 2 to 12, 3 to 12, 6 to 12, 7 to 12)
            else -> listOf(3 to 4, 6 to 4, 1 to 8, 2 to 8, 7 to 8, 8 to 8, 4 to 11, 5 to 11, 1 to 14, 8 to 14)
        }
        walls.addAll(wallCoords)
        repeat((2 + level / 60).coerceAtMost(4)) { spawnEnemy() }
    }

    private fun spawnEnemy() {
        val candidates = listOf(1, 4, 8, 2, 7).filter { sx ->
            enemies.none { it.x == sx && it.y <= 2 } && (sx to 1) !in walls && !(sx == px && py == 1)
        }
        val sx = (candidates.ifEmpty { listOf(1, 4, 8) }).random(rng)
        if (enemies.none { it.x == sx && it.y == 1 }) {
            val cd = (9 - level / 50).coerceAtLeast(3)
            enemies.add(EnemyTank(sx, 1, 0, 1, cd + rng.nextInt(4)))
        }
    }

    private fun tryMove(x: Int, y: Int): Boolean =
        x in 0 until BRICK_COLS && y in 0 until BRICK_ROWS && (x to y) !in walls

    private fun isOccupiedByEnemy(x: Int, y: Int, exclude: EnemyTank? = null): Boolean =
        enemies.any { it !== exclude && it.x == x && it.y == y }

    override fun input(cmd: BrickInput): BrickSoundEffect? {
        if (gameOver) return null
        return when (cmd) {
            BrickInput.UP -> { pdx = 0; pdy = -1; if (tryMove(px, py - 1) && !isOccupiedByEnemy(px, py - 1)) py--; BrickSoundEffect.MOVE }
            BrickInput.DOWN -> { pdx = 0; pdy = 1; if (tryMove(px, py + 1) && !isOccupiedByEnemy(px, py + 1)) py++; BrickSoundEffect.MOVE }
            BrickInput.LEFT -> { pdx = -1; pdy = 0; if (tryMove(px - 1, py) && !isOccupiedByEnemy(px - 1, py)) px--; BrickSoundEffect.MOVE }
            BrickInput.RIGHT -> { pdx = 1; pdy = 0; if (tryMove(px + 1, py) && !isOccupiedByEnemy(px + 1, py)) px++; BrickSoundEffect.MOVE }
            BrickInput.ACTION -> {
                if (bullets.count { it.fromPlayer } < 3) {
                    val bx = px + pdx
                    val by = py + pdy
                    if (bx in 0 until BRICK_COLS && by in 0 until BRICK_ROWS) {
                        if ((bx to by) in walls) { walls.remove(bx to by); return BrickSoundEffect.SCORE }
                        val adjEnemy = enemies.firstOrNull { it.x == bx && it.y == by }
                        if (adjEnemy != null) {
                            enemies.remove(adjEnemy); registerKill()
                            return BrickSoundEffect.LINE_CLEAR
                        }
                        bullets.add(Bullet(bx, by, pdx, pdy, true))
                        BrickSoundEffect.FIRE
                    } else null
                } else null
            }
        }
    }

    private fun registerKill() {
        kills++
        score += 50L * (1 + level / 8)
        level = clampLevel(startLevel + kills / 3)
    }

    private fun resolveBulletHit(b: Bullet): Int {
        if (b.x !in 0 until BRICK_COLS || b.y !in 0 until BRICK_ROWS) return 1
        if ((b.x to b.y) in walls) { walls.remove(b.x to b.y); return 1 }
        if (b.fromPlayer) {
            val hitEnemy = enemies.firstOrNull { it.x == b.x && it.y == b.y }
            if (hitEnemy != null) { enemies.remove(hitEnemy); registerKill(); return 2 }
        } else if (b.x == px && b.y == py) return 3
        return 0
    }

    override fun tick(): BrickSoundEffect? {
        if (gameOver) return null
        tickCount++
        var sound: BrickSoundEffect? = null
        val iter = bullets.iterator()
        while (iter.hasNext()) {
            val b = iter.next()
            var status = resolveBulletHit(b)
            if (status == 0) { b.x += b.dx; b.y += b.dy; status = resolveBulletHit(b) }
            when (status) {
                1 -> iter.remove()
                2 -> { iter.remove(); sound = BrickSoundEffect.LINE_CLEAR }
                3 -> {
                    iter.remove(); lives--
                    if (lives <= 0) { gameOver = true; return BrickSoundEffect.GAME_OVER }
                    bullets.removeAll { !it.fromPlayer }
                    val safe = listOf(4 to 17, 4 to 16, 2 to 18, 7 to 18, 0 to 18)
                        .firstOrNull { (sx, sy) -> (sx to sy) !in walls && !isOccupiedByEnemy(sx, sy) }
                    px = safe?.first ?: 4; py = safe?.second ?: 17
                    return BrickSoundEffect.HIT
                }
            }
        }
        val moveEvery = if (level >= 150) 2 else 3
        if (tickCount % moveEvery == 0) {
            enemies.forEach { e ->
                if (rng.nextFloat() < 0.35f) {
                    val d = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1).random(rng)
                    e.dx = d.first; e.dy = d.second
                }
                val nx = e.x + e.dx; val ny = e.y + e.dy
                if (tryMove(nx, ny) && !(nx == px && ny == py) && !isOccupiedByEnemy(nx, ny, e)) {
                    e.x = nx; e.y = ny
                }
                e.fireCd--
                if (e.fireCd <= 0) {
                    e.fireCd = (9 - level / 50).coerceAtLeast(3)
                    val fdx = if (abs(px - e.x) > abs(py - e.y)) (if (px > e.x) 1 else -1) else 0
                    val fdy = if (fdx == 0) (if (py >= e.y) 1 else -1) else 0
                    val bx = e.x + fdx; val by = e.y + fdy
                    if (bx in 0 until BRICK_COLS && by in 0 until BRICK_ROWS) {
                        bullets.add(Bullet(bx, by, fdx, fdy, false))
                    }
                }
            }
        }
        val maxEnemies = (2 + level / 60).coerceAtMost(6)
        if (enemies.size < maxEnemies && tickCount % 8 == 0) spawnEnemy()
        return sound
    }

    override fun tickIntervalMs(): Long = scaledLevelInterval(165L, 72L, level)

    override fun snapshot(): BrickSnapshot {
        val g = IntArray(BRICK_COLS * BRICK_ROWS)
        walls.forEach { (x, y) -> g.setCell(x, y, 3) }
        enemies.forEach { e -> g.setCell(e.x, e.y, 1) }
        bullets.forEach { b -> g.setCell(b.x, b.y, 5) }
        g.setCell(px, py, 2)
        val bx = px + pdx; val by = py + pdy
        if (bx in 0 until BRICK_COLS && by in 0 until BRICK_ROWS && g.getCell(bx, by) == 0) g.setCell(bx, by, 3)
        return BrickSnapshot(
            grid = g, score = score, lines = kills, level = level,
            lives = lives, gameOver = gameOver,
            statusText = if (gameOver) "DESTROYED" else "KO $kills • L$level"
        )
    }
}

// -------------------------------------------------------------------------
// 4. SNAKE — 300 Levels
// -------------------------------------------------------------------------
class SnakeGame : BrickGameEngine {
    override val type = BrickGameType.SNAKE
    private val body = ArrayDeque<Pair<Int, Int>>()
    private val obstacles = mutableSetOf<Pair<Int, Int>>()
    private var dx = 1
    private var dy = 0
    private var lastMovedDx = 1
    private var lastMovedDy = 0
    private var food = 5 to 5
    private var score = 0L
    private var startLevel = 1
    private var level = 1
    private var eaten = 0
    private var gameOver = false
    private val rng = Random(System.currentTimeMillis() + 37)

    init { reset() }

    override fun setStartLevel(level: Int) {
        startLevel = clampLevel(level)
        reset()
    }

    override fun reset() {
        body.clear(); obstacles.clear()
        body.addLast(5 to 10); body.addLast(4 to 10); body.addLast(3 to 10)
        dx = 1; dy = 0; lastMovedDx = 1; lastMovedDy = 0
        score = 0L; level = startLevel; eaten = 0; gameOver = false
        if (level >= 3) {
            val obsCount = ((level / 30) + 2).coerceAtMost(10)
            val srng = Random(level * 73L)
            repeat(obsCount) {
                val ox = srng.nextInt(BRICK_COLS)
                val oy = srng.nextInt(BRICK_ROWS)
                if ((ox to oy) !in body && !(oy == 10 && ox in 2..8)) obstacles.add(ox to oy)
            }
        }
        spawnFood()
    }

    private fun spawnFood() {
        val empty = buildList {
            for (y in 0 until BRICK_ROWS) for (x in 0 until BRICK_COLS) {
                val p = x to y
                if (p !in body && p !in obstacles) add(p)
            }
        }
        if (empty.isNotEmpty()) food = empty.random(rng)
    }

    override fun input(cmd: BrickInput): BrickSoundEffect? {
        if (gameOver) return null
        return when (cmd) {
            BrickInput.UP -> if (lastMovedDy != 1) { dx = 0; dy = -1; BrickSoundEffect.MOVE } else null
            BrickInput.DOWN -> if (lastMovedDy != -1) { dx = 0; dy = 1; BrickSoundEffect.MOVE } else null
            BrickInput.LEFT -> if (lastMovedDx != 1) { dx = -1; dy = 0; BrickSoundEffect.MOVE } else null
            BrickInput.RIGHT -> if (lastMovedDx != -1) { dx = 1; dy = 0; BrickSoundEffect.MOVE } else null
            BrickInput.ACTION -> { dx = -lastMovedDy; dy = lastMovedDx; BrickSoundEffect.ROTATE }
        }
    }

    override fun tick(): BrickSoundEffect? {
        if (gameOver) return null
        val head = body.first()
        val nx = head.first + dx; val ny = head.second + dy
        val willEat = (nx == food.first && ny == food.second)
        val selfHit = if (willEat) (nx to ny) in body else body.dropLast(1).any { it.first == nx && it.second == ny }
        if (nx !in 0 until BRICK_COLS || ny !in 0 until BRICK_ROWS || (nx to ny) in obstacles || selfHit) {
            gameOver = true; return BrickSoundEffect.GAME_OVER
        }
        lastMovedDx = dx; lastMovedDy = dy
        body.addFirst(nx to ny)
        if (willEat) {
            eaten++
            score += 25L * (1 + level / 8)
            level = clampLevel(startLevel + eaten / 3)
            spawnFood()
            return BrickSoundEffect.SCORE
        } else {
            body.removeLast(); return null
        }
    }

    override fun tickIntervalMs(): Long = scaledLevelInterval(240L, 68L, level)

    override fun snapshot(): BrickSnapshot {
        val g = IntArray(BRICK_COLS * BRICK_ROWS)
        obstacles.forEach { (x, y) -> g.setCell(x, y, 4) }
        body.forEachIndexed { idx, (x, y) -> g.setCell(x, y, if (idx == 0) 2 else 1) }
        g.setCell(food.first, food.second, 3)
        return BrickSnapshot(
            grid = g, score = score, lines = eaten, level = level,
            lives = if (gameOver) 0 else 1, gameOver = gameOver,
            statusText = if (gameOver) "GAME OVER" else "LEN ${body.size} • L$level"
        )
    }
}

// -------------------------------------------------------------------------
// 5. BRICK BREAKER — 300 Levels
// -------------------------------------------------------------------------
class BrickBreakerGame : BrickGameEngine {
    override val type = BrickGameType.BRICK_BREAKER
    private var paddleX = 3
    private val paddleW = 3
    private var bx = 4
    private var by = 17
    private var vx = 1
    private var vy = -1
    private var launched = false
    private val bricks = mutableSetOf<Pair<Int, Int>>()
    private var score = 0L
    private var startLevel = 1
    private var level = 1
    private var lives = 3
    private var gameOver = false

    init { reset() }

    override fun setStartLevel(level: Int) {
        startLevel = clampLevel(level)
        reset()
    }

    override fun reset() {
        paddleX = 3; score = 0L; level = startLevel; lives = 3; gameOver = false
        setupBricks()
        resetBall()
    }

    private fun setupBricks() {
        bricks.clear()
        val rows = (3 + (level / 25)).coerceAtMost(8)
        for (y in 1 until 1 + rows) {
            for (x in 0 until BRICK_COLS) {
                val pattern = (x + y + level) % 4 != 0 || level >= 3
                if (pattern) bricks.add(x to y)
            }
        }
    }

    private fun resetBall() {
        bx = paddleX + 1; by = 17
        vx = if (level % 2 == 0) -1 else 1; vy = -1
        launched = false
    }

    override fun input(cmd: BrickInput): BrickSoundEffect? {
        if (gameOver) return null
        return when (cmd) {
            BrickInput.LEFT -> if (paddleX > 0) { paddleX--; if (!launched) bx = paddleX + 1; BrickSoundEffect.MOVE } else null
            BrickInput.RIGHT -> if (paddleX + paddleW < BRICK_COLS) { paddleX++; if (!launched) bx = paddleX + 1; BrickSoundEffect.MOVE } else null
            BrickInput.UP, BrickInput.ACTION -> if (!launched) { launched = true; BrickSoundEffect.FIRE } else null
            BrickInput.DOWN -> null
        }
    }

    override fun tick(): BrickSoundEffect? {
        if (gameOver || !launched) return null
        var sound: BrickSoundEffect? = null
        var nx = bx + vx; var ny = by + vy
        if (nx < 0 || nx >= BRICK_COLS) { vx = -vx; nx = (bx + vx).coerceIn(0, BRICK_COLS - 1); sound = BrickSoundEffect.MOVE }
        if (ny < 0) { vy = -vy; ny = (by + vy).coerceAtLeast(0); sound = BrickSoundEffect.MOVE }
        if ((nx to ny) in bricks) {
            bricks.remove(nx to ny)
            val hitSide = (nx to by) in bricks
            val hitVert = (bx to ny) in bricks
            if (hitSide && !hitVert) { vx = -vx; nx = (bx + vx).coerceIn(0, BRICK_COLS - 1) }
            else { vy = -vy; ny = (by + vy).coerceIn(0, BRICK_ROWS - 1) }
            score += 30L * (1 + level / 8)
            sound = BrickSoundEffect.SCORE
            if (bricks.isEmpty()) {
                level = clampLevel(level + 1)
                setupBricks(); resetBall()
                return BrickSoundEffect.LEVEL_UP
            }
        }
        if (by <= 17 && ny >= 18 && nx in paddleX until (paddleX + paddleW)) {
            vy = -1
            vx = when (nx - paddleX) { 0 -> -1; paddleW - 1 -> 1; else -> vx }
            ny = 17
            sound = BrickSoundEffect.ROTATE
        } else if (ny >= BRICK_ROWS) {
            lives--
            if (lives <= 0) { gameOver = true; return BrickSoundEffect.GAME_OVER }
            resetBall(); return BrickSoundEffect.HIT
        }
        bx = nx.coerceIn(0, BRICK_COLS - 1); by = ny.coerceIn(0, BRICK_ROWS - 1)
        return sound
    }

    override fun tickIntervalMs(): Long = scaledLevelInterval(165L, 58L, level)

    override fun snapshot(): BrickSnapshot {
        val g = IntArray(BRICK_COLS * BRICK_ROWS)
        bricks.forEach { (x, y) -> g.setCell(x, y, 1) }
        for (i in 0 until paddleW) g.setCell(paddleX + i, 18, 2)
        g.setCell(bx, by, 5)
        return BrickSnapshot(
            grid = g, score = score, lines = bricks.size, level = level,
            lives = lives, gameOver = gameOver,
            statusText = if (gameOver) "GAME OVER" else if (!launched) "TAP LAUNCH" else "BRK ${bricks.size}"
        )
    }
}
