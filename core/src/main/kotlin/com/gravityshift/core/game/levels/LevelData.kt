package com.gravityshift.core.game.levels

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.utils.JsonReader
import com.badlogic.gdx.utils.JsonValue
import com.gravityshift.core.game.gravity.GravityDirection

data class LevelData(
    val id: String,
    val name: String,
    val world: Int,
    val parTimeSec: Int,
    val parSwipeCount: Int,
    val gridWidth: Int,
    val gridHeight: Int,
    val startGravity: GravityDirection
)

data class GridPoint(val x: Float, val y: Float)

data class GoalData(val x: Float, val y: Float, val width: Float, val height: Float)

data class ObstacleData(
    val type: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val endX: Float = x,
    val endY: Float = y,
    val speed: Float = 2f,
    val radius: Float = 1.5f,
    val angularSpeed: Float = 3f,
    val direction: String = "DOWN",
    val pairId: String = ""
)

data class PlayableLevel(
    val meta: LevelData,
    val ballSpawn: GridPoint,
    val goal: GoalData,
    val obstacles: List<ObstacleData>
)

object LevelRepository {
    private val cache = mutableMapOf<String, PlayableLevel>()

    fun loadLevel(levelId: String): PlayableLevel {
        cache[levelId]?.let { return it }
        val file = Gdx.files.internal("levels/$levelId.json")
        val root = JsonReader().parse(file)
        return parseLevel(root).also { cache[levelId] = it }
    }

    fun loadFirstLevel(): PlayableLevel = loadLevel("level_001")

    fun availableLevelIds(): List<String> {
        return (1..60).map { "level_%03d".format(it) }
            .filter { Gdx.files.internal("levels/$it.json").exists() }
    }

    private fun parseLevel(root: JsonValue): PlayableLevel {
        val meta = LevelData(
            id = root.getString("id"),
            name = root.getString("name"),
            world = root.getInt("world"),
            parTimeSec = root.getInt("par_time_sec"),
            parSwipeCount = root.getInt("par_swipe_count"),
            gridWidth = root.getInt("grid_width"),
            gridHeight = root.getInt("grid_height"),
            startGravity = GravityDirection.valueOf(root.getString("start_gravity"))
        )

        val spawnNode = root.get("ball_spawn")
        val ballSpawn = GridPoint(spawnNode.getFloat("x"), spawnNode.getFloat("y"))

        val goalNode = root.get("goal")
        val goal = GoalData(
            goalNode.getFloat("x"), goalNode.getFloat("y"),
            goalNode.getFloat("width"), goalNode.getFloat("height")
        )

        val obstacles = mutableListOf<ObstacleData>()
        root.get("obstacles")?.let { arr ->
            var node = arr.child
            while (node != null) {
                obstacles += ObstacleData(
                    type = node.getString("type"),
                    x = node.getFloat("x"),
                    y = node.getFloat("y"),
                    width = node.getFloat("width", 2f),
                    height = node.getFloat("height", 2f),
                    endX = node.getFloat("end_x", node.getFloat("x")),
                    endY = node.getFloat("end_y", node.getFloat("y")),
                    speed = node.getFloat("speed", 2f),
                    radius = node.getFloat("radius", 1.5f),
                    angularSpeed = node.getFloat("angular_speed", 3f),
                    direction = node.getString("direction", "DOWN"),
                    pairId = node.getString("pair_id", "")
                )
                node = node.next
            }
        }

        return PlayableLevel(meta, ballSpawn, goal, obstacles)
    }
}

object FallbackLevelRepository {
    fun fallbackLevel(): PlayableLevel {
        val meta = LevelData(
            id = "level_001", name = "First Fall", world = 1,
            parTimeSec = 15, parSwipeCount = 2,
            gridWidth = 36, gridHeight = 64,
            startGravity = GravityDirection.DOWN
        )
        return PlayableLevel(
            meta = meta,
            ballSpawn = GridPoint(4f, 56f),
            goal = GoalData(31f, 4f, 2f, 2f),
            obstacles = listOf(
                ObstacleData("SOLID_BLOCK", 10f, 26f, 4f, 2f),
                ObstacleData("SPIKE", 18f, 32f, 2f, 2f)
            )
        )
    }
}
