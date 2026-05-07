package com.gravityshift.core.game.physics

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.physics.box2d.Body
import com.badlogic.gdx.physics.box2d.BodyDef
import com.badlogic.gdx.physics.box2d.CircleShape
import com.badlogic.gdx.physics.box2d.PolygonShape
import com.badlogic.gdx.physics.box2d.World
import com.gravityshift.core.game.entities.*
import com.gravityshift.core.game.gravity.GravityDirection
import com.gravityshift.core.game.levels.GoalData
import com.gravityshift.core.game.levels.ObstacleData
import com.gravityshift.core.game.levels.PlayableLevel

data class SpawnedLevel(
    val ball: BallEntity,
    val entities: List<GameEntity>
)

object WorldFactory {

    fun spawnFromLevel(world: World, level: PlayableLevel): SpawnedLevel {
        val entities = mutableListOf<GameEntity>()

        val walls = createArenaBounds(world, level.meta.gridWidth.toFloat(), level.meta.gridHeight.toFloat())
        entities.addAll(walls)

        entities.add(createGoalEntity(world, level.goal))

        val portalObstacles = level.obstacles.filter { it.type == "PORTAL" }
        val nonPortalObstacles = level.obstacles.filter { it.type != "PORTAL" }

        nonPortalObstacles.forEachIndexed { i, obs ->
            entities.add(createObstacleEntity(world, obs, i))
        }

        val portalPairColorIndex = mutableMapOf<String, Int>()
        portalObstacles.forEachIndexed { i, obs ->
            val colorIdx = portalPairColorIndex.getOrPut(obs.pairId) { portalPairColorIndex.size }
            entities.add(createPortalEntity(world, obs, i, colorIdx))
        }

        val ball = createBallEntity(world, level.ballSpawn.x, level.ballSpawn.y)
        return SpawnedLevel(ball, entities)
    }

    private fun createBallEntity(world: World, x: Float, y: Float): BallEntity {
        val bodyDef = BodyDef().apply {
            type = BodyDef.BodyType.DynamicBody
            position.set(x, y)
            bullet = true
        }
        val body = world.createBody(bodyDef)
        val shape = CircleShape().apply { radius = 0.8f }
        body.createFixture(shape, 1f).apply {
            friction = 0.1f
            restitution = 0.3f
            val f = filterData
            f.categoryBits = CollisionBits.BALL
            f.maskBits = CollisionBits.BALL_COLLIDES_WITH
            filterData = f
        }
        shape.dispose()
        body.isSleepingAllowed = false
        body.userData = BodyTag.Ball
        return BallEntity(body)
    }

    private fun createGoalEntity(world: World, goal: GoalData): GoalEntity {
        val body = createSensorBox(
            world,
            Vector2(goal.x + goal.width / 2f, goal.y + goal.height / 2f),
            Vector2(goal.width, goal.height),
            BodyTag.Goal,
            CollisionBits.GOAL
        )
        return GoalEntity(body, goal.x, goal.y, goal.width, goal.height)
    }

    private fun createObstacleEntity(world: World, obs: ObstacleData, index: Int): GameEntity {
        return when (obs.type) {
            "SPIKE" -> createSpikeEntity(world, obs, index)
            "MOVING_PLATFORM" -> createMovingPlatformEntity(world, obs, index)
            "BLADE" -> createBladeEntity(world, obs, index)
            "BOUNCE_PAD" -> createBouncePadEntity(world, obs, index)
            "GRAVITY_CHANGER" -> createGravityChangerEntity(world, obs, index)
            else -> createPlatformEntity(world, obs, index)
        }
    }

    private fun createPlatformEntity(world: World, obs: ObstacleData, index: Int): PlatformEntity {
        val body = createSolidBox(
            world, obs.x + obs.width / 2f, obs.y + obs.height / 2f,
            obs.width / 2f, obs.height / 2f
        )
        return PlatformEntity("platform_$index", body, obs.x, obs.y, obs.width, obs.height)
    }

    private fun createSpikeEntity(world: World, obs: ObstacleData, index: Int): SpikeEntity {
        val body = createSensorBox(
            world,
            Vector2(obs.x + obs.width / 2f, obs.y + obs.height / 2f),
            Vector2(obs.width, obs.height),
            BodyTag.Hazard,
            CollisionBits.HAZARD
        )
        return SpikeEntity("spike_$index", body, obs.x, obs.y, obs.width, obs.height)
    }

    private fun createMovingPlatformEntity(world: World, obs: ObstacleData, index: Int): MovingPlatformEntity {
        val bodyDef = BodyDef().apply {
            type = BodyDef.BodyType.KinematicBody
            position.set(obs.x + obs.width / 2f, obs.y + obs.height / 2f)
        }
        val body = world.createBody(bodyDef)
        val shape = PolygonShape().apply { setAsBox(obs.width / 2f, obs.height / 2f) }
        body.createFixture(shape, 0f).apply {
            friction = 0.5f
            val f = filterData
            f.categoryBits = CollisionBits.SOLID
            f.maskBits = CollisionBits.BALL
            filterData = f
        }
        shape.dispose()
        body.userData = BodyTag.Solid
        return MovingPlatformEntity(
            "moving_$index", body, obs.width, obs.height,
            Vector2(obs.x + obs.width / 2f, obs.y + obs.height / 2f),
            Vector2(obs.endX + obs.width / 2f, obs.endY + obs.height / 2f),
            obs.speed
        )
    }

    private fun createBladeEntity(world: World, obs: ObstacleData, index: Int): BladeEntity {
        val cx = obs.x + obs.width / 2f
        val cy = obs.y + obs.height / 2f
        val body = createSensorBox(
            world,
            Vector2(cx, cy),
            Vector2(obs.radius * 2f, obs.radius * 2f),
            BodyTag.Hazard,
            CollisionBits.HAZARD
        )
        return BladeEntity("blade_$index", body, cx, cy, obs.radius, obs.angularSpeed)
    }

    private fun createBouncePadEntity(world: World, obs: ObstacleData, index: Int): BouncePadEntity {
        val body = createSensorBox(
            world,
            Vector2(obs.x + obs.width / 2f, obs.y + obs.height / 2f),
            Vector2(obs.width, obs.height),
            BodyTag.BouncePad,
            CollisionBits.BOUNCE_PAD
        )
        return BouncePadEntity("bouncepad_$index", body, obs.x, obs.y, obs.width, obs.height)
    }

    private fun createGravityChangerEntity(world: World, obs: ObstacleData, index: Int): GravityChangerEntity {
        val dir = runCatching { GravityDirection.valueOf(obs.direction) }.getOrDefault(GravityDirection.DOWN)
        val body = createSensorBox(
            world,
            Vector2(obs.x + obs.width / 2f, obs.y + obs.height / 2f),
            Vector2(obs.width, obs.height),
            BodyTag.GravityChanger(dir),
            CollisionBits.GRAVITY_CHANGER
        )
        return GravityChangerEntity("changer_$index", body, obs.x, obs.y, obs.width, obs.height, dir)
    }

    private fun createPortalEntity(world: World, obs: ObstacleData, index: Int, colorIndex: Int): PortalEntity {
        val portalRadius = obs.radius.coerceAtLeast(1.2f)
        val cx = obs.x + obs.width / 2f
        val cy = obs.y + obs.height / 2f
        val bodyDef = BodyDef().apply {
            type = BodyDef.BodyType.StaticBody
            position.set(cx, cy)
        }
        val body = world.createBody(bodyDef)
        val shape = CircleShape().apply { radius = portalRadius }
        body.createFixture(shape, 0f).apply {
            isSensor = true
            val f = filterData
            f.categoryBits = CollisionBits.PORTAL
            f.maskBits = CollisionBits.BALL
            filterData = f
        }
        shape.dispose()
        body.userData = BodyTag.Portal(obs.pairId)
        return PortalEntity("portal_$index", body, cx, cy, portalRadius, obs.pairId, colorIndex)
    }

    private fun createArenaBounds(world: World, w: Float, h: Float): List<WallEntity> {
        val thickness = 0.5f
        val half = thickness / 2f
        return listOf(
            WallEntity("wall_bottom", createSolidBox(world, w / 2f, half, w / 2f, half), 0f, 0f, w, thickness),
            WallEntity("wall_top", createSolidBox(world, w / 2f, h - half, w / 2f, half), 0f, h - thickness, w, thickness),
            WallEntity("wall_left", createSolidBox(world, half, h / 2f, half, h / 2f), 0f, 0f, thickness, h),
            WallEntity("wall_right", createSolidBox(world, w - half, h / 2f, half, h / 2f), w - thickness, 0f, thickness, h)
        )
    }

    private fun createSolidBox(world: World, x: Float, y: Float, halfW: Float, halfH: Float): Body {
        val bodyDef = BodyDef().apply {
            type = BodyDef.BodyType.StaticBody
            position.set(x, y)
        }
        val body = world.createBody(bodyDef)
        val shape = PolygonShape().apply { setAsBox(halfW, halfH) }
        body.createFixture(shape, 0f).apply {
            friction = 0.1f
            restitution = 0.3f
            val f = filterData
            f.categoryBits = CollisionBits.SOLID
            f.maskBits = CollisionBits.BALL
            filterData = f
        }
        shape.dispose()
        body.userData = BodyTag.Solid
        return body
    }

    private fun createSensorBox(world: World, center: Vector2, size: Vector2, tag: BodyTag, category: Short): Body {
        val bodyDef = BodyDef().apply {
            type = BodyDef.BodyType.StaticBody
            position.set(center)
        }
        val body = world.createBody(bodyDef)
        val shape = PolygonShape().apply { setAsBox(size.x / 2f, size.y / 2f) }
        body.createFixture(shape, 0f).apply {
            isSensor = true
            val f = filterData
            f.categoryBits = category
            f.maskBits = CollisionBits.BALL
            filterData = f
        }
        shape.dispose()
        body.userData = tag
        return body
    }
}
