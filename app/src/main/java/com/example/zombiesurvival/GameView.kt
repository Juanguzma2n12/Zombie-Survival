package com.example.zombiesurvival

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import kotlin.math.sqrt
import kotlin.random.Random

class GameView(context: Context) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    // ==================================================
    // GAME
    // ==================================================

    private var gameRunning = true
    private var score = 0

    private var lastTime = System.nanoTime()

    // ==================================================
    // PLAYER
    // ==================================================

    private var playerX = 0f
    private var playerY = 0f

    private val playerRadius = 35f
    private var playerHealth = 100

    // ==================================================
    // MOVEMENT
    // ==================================================

    private var moving = false

    private var moveTouchX = 0f
    private var moveTouchY = 0f

    private val joystickRadius = 90f
    private val joystickKnobRadius = 40f

    // ==================================================
    // SHOOTING
    // ==================================================

    private var shooting = false

    private var aimX = 0f
    private var aimY = 0f

    private var shootTimer = 0f

    private val shootDelay = 0.20f

    // ==================================================
    // BULLETS
    // ==================================================

    private val bullets = mutableListOf<Bullet>()

    // ==================================================
    // ZOMBIES
    // ==================================================

    private val zombies = mutableListOf<Zombie>()

    private var spawnTimer = 0f

    private val spawnDelay = 1.2f

    // ==================================================
    // START GAME
    // ==================================================

    init {

        post {
            resetGame()
        }

        post(gameLoop)
    }

    // ==================================================
    // GAME LOOP
    // ==================================================

    private val gameLoop = object : Runnable {

        override fun run() {

            val currentTime = System.nanoTime()

            var deltaTime =
                (currentTime - lastTime) / 1_000_000_000f

            lastTime = currentTime

            deltaTime = deltaTime.coerceAtMost(0.05f)

            if (gameRunning) {
                update(deltaTime)
            }

            invalidate()

            postDelayed(this, 16)
        }
    }

    // ==================================================
    // RESET
    // ==================================================

    private fun resetGame() {

        playerX = width / 2f
        playerY = height / 2f

        playerHealth = 100
        score = 0

        bullets.clear()
        zombies.clear()

        gameRunning = true

        spawnTimer = 0f
        shootTimer = 0f

        moving = false
        shooting = false

        aimX = playerX + 100f
        aimY = playerY

        repeat(3) {
            spawnZombie()
        }
    }

    // ==================================================
    // UPDATE
    // ==================================================

    private fun update(deltaTime: Float) {

        updatePlayer(deltaTime)

        updateShooting(deltaTime)

        updateBullets(deltaTime)

        updateZombies(deltaTime)

        updateSpawning(deltaTime)

        checkGameOver()
    }

    // ==================================================
    // PLAYER MOVEMENT
    // ==================================================

    private fun updatePlayer(deltaTime: Float) {

        if (!moving) {
            return
        }

        val joystickX = width * 0.15f
        val joystickY = height * 0.82f

        val dx = moveTouchX - joystickX
        val dy = moveTouchY - joystickY

        val distance = sqrt(
            dx * dx + dy * dy
        )

        if (distance > 10f) {

            val directionX = dx / distance
            val directionY = dy / distance

            val speed = 350f

            playerX +=
                directionX * speed * deltaTime

            playerY +=
                directionY * speed * deltaTime
        }

        playerX = playerX.coerceIn(
            playerRadius,
            width - playerRadius
        )

        playerY = playerY.coerceIn(
            playerRadius,
            height - playerRadius
        )
    }

    // ==================================================
    // SHOOTING
    // ==================================================

    private fun updateShooting(deltaTime: Float) {

        shootTimer -= deltaTime

        if (shooting && shootTimer <= 0f) {

            fireBullet()

            shootTimer = shootDelay
        }
    }

    private fun fireBullet() {

        val dx = aimX - playerX
        val dy = aimY - playerY

        val distance = sqrt(
            dx * dx + dy * dy
        )

        if (distance < 1f) {
            return
        }

        val directionX = dx / distance
        val directionY = dy / distance

        bullets.add(
            Bullet(
                x = playerX,
                y = playerY,
                directionX = directionX,
                directionY = directionY
            )
        )
    }

    // ==================================================
    // BULLETS
    // ==================================================

    private fun updateBullets(deltaTime: Float) {

        val bulletIterator = bullets.iterator()

        while (bulletIterator.hasNext()) {

            val bullet = bulletIterator.next()

            bullet.x +=
                bullet.directionX *
                        bullet.speed *
                        deltaTime

            bullet.y +=
                bullet.directionY *
                        bullet.speed *
                        deltaTime

            if (
                bullet.x < -50 ||
                bullet.x > width + 50 ||
                bullet.y < -50 ||
                bullet.y > height + 50
            ) {

                bulletIterator.remove()

                continue
            }

            val zombieIterator = zombies.iterator()

            while (zombieIterator.hasNext()) {

                val zombie = zombieIterator.next()

                val dx = bullet.x - zombie.x
                val dy = bullet.y - zombie.y

                val distance =
                    sqrt(dx * dx + dy * dy)

                if (
                    distance <
                    bullet.radius + zombie.radius
                ) {

                    zombie.health -= 25

                    bulletIterator.remove()

                    if (zombie.health <= 0) {

                        zombieIterator.remove()

                        score += 10
                    }

                    break
                }
            }
        }
    }

    // ==================================================
    // SPAWN ZOMBIE
    // ==================================================

    private fun spawnZombie() {

        if (width <= 0 || height <= 0) {
            return
        }

        val edge = Random.nextInt(4)

        val margin = 50f

        var x = 0f
        var y = 0f

        when (edge) {

            0 -> {
                x = Random.nextFloat() * width
                y = -margin
            }

            1 -> {
                x = width + margin
                y = Random.nextFloat() * height
            }

            2 -> {
                x = Random.nextFloat() * width
                y = height + margin
            }

            3 -> {
                x = -margin
                y = Random.nextFloat() * height
            }
        }

        zombies.add(
            Zombie(
                x = x,
                y = y
            )
        )
    }

    // ==================================================
    // ZOMBIES
    // ==================================================

    private fun updateZombies(deltaTime: Float) {

        for (zombie in zombies) {

            val dx = playerX - zombie.x
            val dy = playerY - zombie.y

            val distance =
                sqrt(dx * dx + dy * dy)

            if (distance > 1f) {

                val directionX = dx / distance
                val directionY = dy / distance

                zombie.x +=
                    directionX *
                            zombie.speed *
                            deltaTime

                zombie.y +=
                    directionY *
                            zombie.speed *
                            deltaTime
            }

            if (
                distance <
                playerRadius + zombie.radius
            ) {

                zombie.attackTimer -= deltaTime

                if (zombie.attackTimer <= 0f) {

                    playerHealth -= 10

                    zombie.attackTimer = 0.75f
                }
            }
        }
    }

    // ==================================================
    // SPAWNING
    // ==================================================

    private fun updateSpawning(deltaTime: Float) {

        spawnTimer += deltaTime

        if (spawnTimer >= spawnDelay) {

            spawnTimer = 0f

            spawnZombie()
        }
    }

    // ==================================================
    // GAME OVER
    // ==================================================

    private fun checkGameOver() {

        if (playerHealth <= 0) {

            playerHealth = 0

            gameRunning = false

            moving = false
            shooting = false
        }
    }

    // ==================================================
    // DRAW EVERYTHING
    // ==================================================

    override fun onDraw(canvas: Canvas) {

        super.onDraw(canvas)

        drawBackground(canvas)

        drawBullets(canvas)

        drawZombies(canvas)

        drawPlayer(canvas)

        drawHud(canvas)

        drawJoystick(canvas)

        drawShootButton(canvas)

        if (!gameRunning) {
            drawGameOver(canvas)
        }
    }

    // ==================================================
    // BACKGROUND
    // ==================================================

    private fun drawBackground(canvas: Canvas) {

        canvas.drawColor(
            Color.rgb(25, 30, 25)
        )

        paint.color =
            Color.rgb(40, 45, 40)

        paint.strokeWidth = 2f

        val gridSize = 80

        var x = 0

        while (x < width) {

            canvas.drawLine(
                x.toFloat(),
                0f,
                x.toFloat(),
                height.toFloat(),
                paint
            )

            x += gridSize
        }

        var y = 0

        while (y < height) {

            canvas.drawLine(
                0f,
                y.toFloat(),
                width.toFloat(),
                y.toFloat(),
                paint
            )

            y += gridSize
        }
    }

    // ==================================================
    // PLAYER
    // ==================================================

    private fun drawPlayer(canvas: Canvas) {

        paint.color = Color.BLUE

        canvas.drawCircle(
            playerX,
            playerY,
            playerRadius,
            paint
        )

        val dx = aimX - playerX
        val dy = aimY - playerY

        val distance =
            sqrt(dx * dx + dy * dy)

        if (distance > 1f) {

            val directionX = dx / distance
            val directionY = dy / distance

            paint.color = Color.DKGRAY
            paint.strokeWidth = 18f

            canvas.drawLine(
                playerX,
                playerY,
                playerX + directionX * 65f,
                playerY + directionY * 65f,
                paint
            )
        }
    }

    // ==================================================
    // ZOMBIES
    // ==================================================

    private fun drawZombies(canvas: Canvas) {

        for (zombie in zombies) {

            paint.color =
                Color.rgb(60, 180, 70)

            canvas.drawCircle(
                zombie.x,
                zombie.y,
                zombie.radius,
                paint
            )

            paint.color = Color.BLACK

            canvas.drawCircle(
                zombie.x - 11,
                zombie.y - 8,
                6f,
                paint
            )

            canvas.drawCircle(
                zombie.x + 11,
                zombie.y - 8,
                6f,
                paint
            )

            paint.strokeWidth = 5f

            canvas.drawLine(
                zombie.x - 12,
                zombie.y + 12,
                zombie.x + 12,
                zombie.y + 12,
                paint
            )

            // Health bar

            paint.color = Color.RED

            canvas.drawRect(
                zombie.x - 30,
                zombie.y - 50,
                zombie.x + 30,
                zombie.y - 42,
                paint
            )

            paint.color = Color.GREEN

            val healthPercentage =
                zombie.health / 100f

            canvas.drawRect(
                zombie.x - 30,
                zombie.y - 50,
                zombie.x - 30 +
                        60 * healthPercentage,
                zombie.y - 42,
                paint
            )
        }
    }

    // ==================================================
    // BULLETS
    // ==================================================

    private fun drawBullets(canvas: Canvas) {

        paint.color = Color.YELLOW

        for (bullet in bullets) {

            canvas.drawCircle(
                bullet.x,
                bullet.y,
                bullet.radius,
                paint
            )
        }
    }

    // ==================================================
    // HUD
    // ==================================================

    private fun drawHud(canvas: Canvas) {

        paint.color = Color.WHITE

        paint.textSize = 40f

        paint.typeface =
            Typeface.DEFAULT_BOLD

        canvas.drawText(
            "HP: $playerHealth",
            30f,
            50f,
            paint
        )

        canvas.drawText(
            "Score: $score",
            30f,
            95f,
            paint
        )

        paint.typeface =
            Typeface.DEFAULT
    }

    // ==================================================
    // JOYSTICK
    // ==================================================

    private fun drawJoystick(canvas: Canvas) {

        val baseX = width * 0.15f
        val baseY = height * 0.82f

        paint.color =
            Color.argb(
                100,
                255,
                255,
                255
            )

        canvas.drawCircle(
            baseX,
            baseY,
            joystickRadius,
            paint
        )

        val knobX =
            if (moving) {
                moveTouchX.coerceIn(
                    baseX - joystickRadius,
                    baseX + joystickRadius
                )
            } else {
                baseX
            }

        val knobY =
            if (moving) {
                moveTouchY.coerceIn(
                    baseY - joystickRadius,
                    baseY + joystickRadius
                )
            } else {
                baseY
            }

        paint.color =
            Color.argb(
                190,
                210,
                210,
                210
            )

        canvas.drawCircle(
            knobX,
            knobY,
            joystickKnobRadius,
            paint
        )
    }

    // ==================================================
    // FIRE BUTTON
    // ==================================================

    private fun drawShootButton(canvas: Canvas) {

        val buttonX = width * 0.85f
        val buttonY = height * 0.82f

        paint.color =
            if (shooting) {

                Color.argb(
                    220,
                    255,
                    80,
                    80
                )

            } else {

                Color.argb(
                    150,
                    255,
                    100,
                    100
                )
            }

        canvas.drawCircle(
            buttonX,
            buttonY,
            75f,
            paint
        )

        paint.color = Color.WHITE

        paint.textSize = 28f

        paint.textAlign =
            Paint.Align.CENTER

        canvas.drawText(
            "FIRE",
            buttonX,
            buttonY + 10f,
            paint
        )

        paint.textAlign =
            Paint.Align.LEFT
    }

    // ==================================================
    // GAME OVER
    // ==================================================

    private fun drawGameOver(canvas: Canvas) {

        paint.color =
            Color.argb(
                200,
                0,
                0,
                0
            )

        canvas.drawRect(
            0f,
            0f,
            width.toFloat(),
            height.toFloat(),
            paint
        )

        paint.color = Color.WHITE

        paint.textAlign =
            Paint.Align.CENTER

        paint.typeface =
            Typeface.DEFAULT_BOLD

        paint.textSize = 70f

        canvas.drawText(
            "GAME OVER",
            width / 2f,
            height / 2f - 30f,
            paint
        )

        paint.textSize = 40f

        canvas.drawText(
            "Score: $score",
            width / 2f,
            height / 2f + 40f,
            paint
        )

        paint.textSize = 30f

        canvas.drawText(
            "Tap to restart",
            width / 2f,
            height / 2f + 100f,
            paint
        )

        paint.textAlign =
            Paint.Align.LEFT

        paint.typeface =
            Typeface.DEFAULT
    }

    // ==================================================
    // TOUCH CONTROLS
    // ==================================================

    override fun onTouchEvent(
        event: MotionEvent
    ): Boolean {

        if (!gameRunning) {

            if (
                event.actionMasked ==
                MotionEvent.ACTION_DOWN
            ) {

                resetGame()
            }

            return true
        }

        when (event.actionMasked) {

            MotionEvent.ACTION_DOWN -> {

                handleTouch(
                    event.x,
                    event.y
                )

                return true
            }

            MotionEvent.ACTION_POINTER_DOWN -> {

                val index =
                    event.actionIndex

                handleTouch(
                    event.getX(index),
                    event.getY(index)
                )

                return true
            }

            MotionEvent.ACTION_MOVE -> {

                for (
                i in 0 until
                        event.pointerCount
                ) {

                    val x =
                        event.getX(i)

                    val y =
                        event.getY(i)

                    if (x < width / 2f) {

                        moveTouchX = x
                        moveTouchY = y

                    } else {

                        aimX = x
                        aimY = y
                    }
                }

                return true
            }

            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL -> {

                moving = false
                shooting = false

                return true
            }

            MotionEvent.ACTION_POINTER_UP -> {

                return true
            }
        }

        return true
    }

    // ==================================================
    // HANDLE TOUCH
    // ==================================================

    private fun handleTouch(
        x: Float,
        y: Float
    ) {

        if (x < width / 2f) {

            moving = true

            moveTouchX = x
            moveTouchY = y

        } else {

            shooting = true

            aimX = x
            aimY = y
        }
    }

    // ==================================================
    // BULLET
    // ==================================================

    data class Bullet(

        var x: Float,

        var y: Float,

        val directionX: Float,

        val directionY: Float,

        val speed: Float = 900f,

        val radius: Float = 8f
    )

    // ==================================================
    // ZOMBIE
    // ==================================================

    data class Zombie(

        var x: Float,

        var y: Float,

        var health: Int = 100,

        val radius: Float = 35f,

        val speed: Float = 100f,

        var attackTimer: Float = 0f
    )
}