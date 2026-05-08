# GravityShift - Game Design Document

## Overview

GravityShift is a physics-based puzzle game where the player guides a ball to a goal by changing the direction of gravity via swipe gestures. The game is built with libGDX (Kotlin) using Box2D for physics simulation. It currently contains **51 levels** across **8 worlds** with progressively increasing difficulty.

---

## Core Mechanics

### Gravity Control (Swipe Input)

The player swipes in one of four cardinal directions (UP, DOWN, LEFT, RIGHT) to change the direction of gravity for the entire level. The ball then falls toward the new gravity direction.

| Parameter | Value |
|-----------|-------|
| Min swipe distance | 40 dp |
| Min swipe velocity | 150 dp/s |
| Direction cone | 30 degrees |
| Cooldown between swipes | 150 ms |

### Physics

The game runs a fixed-timestep Box2D simulation:

| Parameter | Value |
|-----------|-------|
| Timestep | 1/60 s (60 Hz) |
| Gravity magnitude | 9.8 m/s² |
| Max ball velocity | 20 m/s |
| Velocity iterations | 8 |
| Position iterations | 3 |
| Ball friction | 0.1 |
| Ball restitution | 0.3 |

### Ball Properties

- Radius: 0.8 world units
- Dynamic body with `bullet = true` (continuous collision detection)
- Visual trail effect (12 previous positions rendered with fading alpha)
- Velocity is clamped to `MAX_VELOCITY` each frame

---

## Game States

| State | Description |
|-------|-------------|
| `MAIN_MENU` | Title screen |
| `LEVEL_SELECT` | Grid of unlocked/locked levels |
| `PRE_LEVEL` | Brief setup before gameplay starts |
| `PLAYING` | Active gameplay — physics, input, and timer are running |
| `PAUSED` | Overlay with Resume / Back to Menu buttons |
| `GAME_OVER` | Ball hit a hazard — Retry / Back to Menu |
| `LEVEL_COMPLETE` | Goal reached — shows time, swipes, and Next Level / Menu buttons |
| `SETTINGS` | Volume and haptics controls |

---

## Scoring & Progression

### Star System (1-3 stars per level)

Stars are awarded based on performance relative to par values:

| Condition | Stars |
|-----------|-------|
| Level completed | 1 star (guaranteed) |
| Completed within `par_time_sec` | +1 star |
| Completed within `par_swipe_count` | +1 star |

### Save Data (persisted via libGDX Preferences)

- Highest unlocked level
- Best time per level
- Best swipe count per level
- Star count per level
- SFX volume, music volume, haptics toggle

### Level Unlock

Completing a level automatically unlocks the next one.

---

## Obstacles & Entities

### 1. Solid Block (`SOLID_BLOCK`)

Static rectangular platforms that the ball bounces off of. Used to create the level's terrain structure — floors, walls, corridors, and barriers.

| Property | Type | Description |
|----------|------|-------------|
| `x` | Float | Left edge position on the grid |
| `y` | Float | Bottom edge position on the grid |
| `width` | Float | Width in grid units |
| `height` | Float | Height in grid units |

**Physics**: Static body, solid fixture (not a sensor). Friction 0.1, restitution 0.3.

**Visual**: Dark gray rectangle with a lighter border.

---

### 2. Spike (`SPIKE`)

Stationary hazard that kills the ball on contact. Rendered as a row of red triangles with a pulsing glow effect.

| Property | Type | Description |
|----------|------|-------------|
| `x` | Float | Left edge position |
| `y` | Float | Bottom edge position |
| `width` | Float | Width |
| `height` | Float | Height |

**Physics**: Static sensor body (no physical collision — triggers on overlap).

**Behavior**: Triggers `BallDeath` event immediately on contact. The ball respawns (level restarts or game over screen).

**Visual**: 3 red triangles drawn across the width. Color pulses between dark and bright red.

---

### 3. Blade (`BLADE`)

Rotating hazard that spins in place. A 4-armed shuriken shape that kills the ball on contact.

| Property | Type | Default | Description |
|----------|------|---------|-------------|
| `x` | Float | — | Left edge of bounding box |
| `y` | Float | — | Bottom edge of bounding box |
| `width` | Float | — | Bounding box width |
| `height` | Float | — | Bounding box height |
| `radius` | Float | 1.5 | Blade arm length from center |
| `angular_speed` | Float | 3.0 | Rotation speed (radians/sec). Negative = counter-clockwise |

**Physics**: Static sensor body sized to the radius.

**Behavior**: Rotates continuously. Kills ball on contact. Higher `angular_speed` values (5-7 seen in later levels) make timing windows tighter.

**Visual**: 4 triangular blades rotating around a dark hub.

---

### 4. Portal (`PORTAL`)

Teleportation device. Portals come in linked pairs identified by `pair_id`. When the ball enters one portal, it is instantly teleported to the other portal in the same pair.

| Property | Type | Default | Description |
|----------|------|---------|-------------|
| `x` | Float | — | Left edge of bounding box |
| `y` | Float | — | Bottom edge of bounding box |
| `width` | Float | — | Bounding box width |
| `height` | Float | — | Bounding box height |
| `radius` | Float | 1.5 | Portal circle radius |
| `pair_id` | String | "" | Identifier linking two portals (e.g. "A", "B", "P1") |

**Physics**: Static sensor body (circular shape).

**Behavior**:
- Ball enters portal → teleported to linked portal's center
- 0.5 second cooldown after teleportation to prevent infinite loops
- Velocity is preserved through teleportation
- Flash animation plays on both entry and exit portals

**Visual**: Animated concentric rings with a pulsing glow. Each pair has a unique color scheme (purple, orange, or green). Black "void" at center.

---

### 5. Gravity Changer (`GRAVITY_CHANGER`)

A pickup that forcibly changes gravity to a specified direction when the ball touches it (regardless of player swipe). Does not count toward the player's swipe count.

| Property | Type | Default | Description |
|----------|------|---------|-------------|
| `x` | Float | — | Left edge |
| `y` | Float | — | Bottom edge |
| `width` | Float | — | Width |
| `height` | Float | — | Height |
| `direction` | String | "DOWN" | Target gravity direction: `UP`, `DOWN`, `LEFT`, `RIGHT` |

**Physics**: Static sensor body.

**Behavior**: When ball overlaps, gravity is forced to the specified direction. Triggers haptic feedback and a sound effect.

**Visual**: Purple rectangle with a white directional arrow indicating the target gravity direction. Pulsing glow effect.

---

### 6. Moving Platform (`MOVING_PLATFORM`)

A kinematic platform that moves back and forth between a start and end position.

| Property | Type | Default | Description |
|----------|------|---------|-------------|
| `x` | Float | — | Start position X |
| `y` | Float | — | Start position Y |
| `width` | Float | — | Platform width |
| `height` | Float | — | Platform height |
| `end_x` | Float | same as `x` | End position X |
| `end_y` | Float | same as `y` | End position Y |
| `speed` | Float | 2.0 | Movement speed (units/sec) |

**Physics**: Kinematic body (moves programmatically, collides with ball but unaffected by forces).

**Behavior**: Linearly interpolates between `(x, y)` and `(end_x, end_y)`. Reverses direction upon reaching either endpoint. The ball can ride on or be pushed by the platform.

**Visual**: Blue-gray rectangle with lighter striped pattern.

---

### 7. Bounce Pad (`BOUNCE_PAD`)

A springy surface that reverses and amplifies the ball's velocity on contact.

| Property | Type | Description |
|----------|------|-------------|
| `x` | Float | Left edge |
| `y` | Float | Bottom edge |
| `width` | Float | Width |
| `height` | Float | Height |

**Physics**: Static sensor body.

**Behavior**: On contact, the ball's velocity is multiplied by -1.5 (reversed and amplified by 50%). Triggers a spring compression animation and bounce sound.

**Visual**: Yellow/gold rectangle with a lighter spring band at the top. Visually compresses briefly on activation.

---

### 8. Goal

The level's objective. Reaching this completes the level.

| Property | Type | Description |
|----------|------|-------------|
| `x` | Float | Left edge |
| `y` | Float | Bottom edge |
| `width` | Float | Width (typically 2) |
| `height` | Float | Height (typically 2) |

**Physics**: Static sensor body.

**Behavior**: Triggers `LevelCompleted` event. Shows completion overlay with time and swipe count.

**Visual**: Green pulsing rectangle with outer glow.

---

### 9. Arena Walls (automatic)

Four boundary walls are automatically generated around the level perimeter. Thickness is 0.5 units. These prevent the ball from leaving the playable area.

---

## Audio System

| Sound Effect | Trigger |
|-------------|---------|
| `swipe.wav` | Player swipes to change gravity |
| `gravity_change.wav` | Gravity changer or portal teleport |
| `bounce.wav` | Ball hits a bounce pad |
| `death.wav` | Ball hits a hazard |
| `level_complete.wav` | Ball reaches the goal |
| `button_click.wav` | Any UI button pressed |

Background music plays on loop with configurable volume.

---

## Haptic Feedback

| Action | Haptic Pattern |
|--------|---------------|
| Swipe registered | Light pulse |
| Bounce pad hit | Light pulse |
| Gravity changer hit | Double pulse |
| Portal teleport | Double pulse |
| Ball death | Strong pulse |
| Level complete | Triple pulse |

---

## Level Design

### Level JSON Format

Each level is a JSON file stored at `android/src/main/assets/levels/level_NNN.json`:

```json
{
  "id": "level_001",
  "name": "First Fall",
  "world": 1,
  "par_time_sec": 15,
  "par_swipe_count": 2,
  "grid_width": 36,
  "grid_height": 64,
  "start_gravity": "DOWN",
  "ball_spawn": { "x": 4, "y": 56 },
  "goal": { "x": 31, "y": 4, "width": 2, "height": 2 },
  "obstacles": [
    { "type": "SOLID_BLOCK", "x": 10, "y": 26, "width": 4, "height": 2 },
    { "type": "SPIKE", "x": 18, "y": 32, "width": 2, "height": 2 },
    { "type": "BLADE", "x": 20, "y": 47, "width": 4, "height": 4, "radius": 2, "angular_speed": 5 },
    { "type": "PORTAL", "x": 2, "y": 54, "width": 3, "height": 3, "radius": 1.5, "pair_id": "A" },
    { "type": "GRAVITY_CHANGER", "x": 32, "y": 48, "width": 2, "height": 2, "direction": "LEFT" },
    { "type": "MOVING_PLATFORM", "x": 10, "y": 48, "width": 6, "height": 1.5, "end_x": 22, "end_y": 48, "speed": 3 },
    { "type": "BOUNCE_PAD", "x": 5, "y": 20, "width": 3, "height": 1 }
  ]
}
```

### Field Reference

| Field | Type | Required | Description |
|-------|------|----------|-------------|
| `id` | String | Yes | Unique level identifier (format: `level_NNN`) |
| `name` | String | Yes | Display name shown in HUD and level select |
| `world` | Int | Yes | World/chapter number (1-8). Used for theming |
| `par_time_sec` | Int | Yes | Target completion time for 3-star rating |
| `par_swipe_count` | Int | Yes | Target swipe count for 3-star rating |
| `grid_width` | Int | Yes | Level width in world units (standard: 36) |
| `grid_height` | Int | Yes | Level height in world units (standard: 64) |
| `start_gravity` | String | Yes | Initial gravity direction: `UP`, `DOWN`, `LEFT`, `RIGHT` |
| `ball_spawn` | Object | Yes | `{x, y}` — Starting position of the ball |
| `goal` | Object | Yes | `{x, y, width, height}` — Goal zone |
| `obstacles` | Array | Yes | Array of obstacle objects |

### Obstacle Type Reference

| Type String | Required Fields | Optional Fields |
|-------------|----------------|-----------------|
| `SOLID_BLOCK` | `x`, `y`, `width`, `height` | — |
| `SPIKE` | `x`, `y`, `width`, `height` | — |
| `BLADE` | `x`, `y`, `width`, `height` | `radius` (def: 1.5), `angular_speed` (def: 3) |
| `PORTAL` | `x`, `y`, `width`, `height`, `pair_id` | `radius` (def: 1.5) |
| `GRAVITY_CHANGER` | `x`, `y`, `width`, `height`, `direction` | — |
| `MOVING_PLATFORM` | `x`, `y`, `width`, `height` | `end_x`, `end_y` (def: same as x/y), `speed` (def: 2) |
| `BOUNCE_PAD` | `x`, `y`, `width`, `height` | — |

---

### Level Design Guidelines

#### Grid & Coordinate System

- Origin `(0, 0)` is at the **bottom-left** corner
- Standard grid is **36 wide × 64 tall** (portrait mobile aspect ratio)
- The ball spawns at `ball_spawn` and must reach `goal`
- Arena walls are auto-generated at the edges

#### Difficulty Progression

The 51 levels are organized into 8 worlds with escalating complexity:

| World | Levels | Concepts Introduced |
|-------|--------|---------------------|
| 1 | 1-5 | Basic gravity switching (DOWN only → UP/DOWN) |
| 2 | 6-10 | All 4 directions, simple spikes |
| 3 | 11-15 | Blades, tighter corridors |
| 4 | 16-20 | Moving platforms, gravity changers |
| 5 | 21-25 | Portals, combined obstacles |
| 6 | 26-30 | Complex spike arrangements, vertical mazes |
| 7 | 31-40 | Multi-portal chains, fast blades |
| 8 | 41-51 | All elements combined, tight timing, high difficulty |

#### Design Principles

1. **Start position should feel safe** — Ball spawn should not be immediately adjacent to hazards. Give the player a moment to assess.

2. **One new concept per world** — Each world introduces one new obstacle type or mechanic, then the subsequent levels explore combinations.

3. **Multiple paths are encouraged** — Portals and gravity changers can create optional shortcuts for players aiming for par.

4. **Par values should be achievable but tight** — Par time assumes efficient routing. Par swipes assumes the minimum necessary direction changes.

5. **Blade placement requires timing windows** — Blades should have sufficient gaps between arms for the ball to pass through. Higher `angular_speed` = tighter timing.

6. **Portals should have clear pair relationships** — Use alphabetical or sequential `pair_id` values (A, B, C or P1, P2, P3). Place paired portals where the relationship is visually intuitive.

7. **Moving platforms add time pressure** — Players must wait for platform positioning. The `speed` parameter controls difficulty.

8. **Gravity changers should create "aha" moments** — Place them where the forced direction change leads to an unexpected shortcut or reveals a hidden path.

9. **Vertical space matters** — With standard 36×64 grids, levels feel tall. Use horizontal platforms as "floors" to create distinct zones.

10. **Test with worst-case physics** — The ball has restitution (bounces). Account for the ball bouncing off surfaces into hazards.

---

## Technical Architecture

```
com.gravityshift.core.game/
├── audio/          AudioManager, SfxType enum
├── config/         GameConstants, SafeInsets
├── entities/       BallEntity, SpikeEntity, BladeEntity, PortalEntity,
│                   MovingPlatformEntity, BouncePadEntity, GravityChangerEntity,
│                   GoalEntity, PlatformEntity, WallEntity, GameEntity (base)
├── events/         EventBus, GameEvent (sealed class)
├── gravity/        GravityManager, GravityDirection enum
├── haptics/        HapticsProvider interface
├── input/          SwipeManager
├── levels/         LevelData, LevelRepository, FallbackLevelRepository
├── persistence/    SaveManager
├── physics/        WorldFactory, GameplayContactListener, BodyTag, CollisionBits
├── rendering/      GameRenderer, HudRenderer
├── screens/        GameplayScreen, MainMenuScreen, LevelSelectScreen,
│                   SplashScreen, SettingsScreen
└── state/          GameState enum, GameSession
```
