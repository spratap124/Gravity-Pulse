# GravityShift

A gravity-switching puzzle game for Android built with Kotlin, libGDX, and Box2D.

## Architecture

Modular layered architecture following the GravityShift TDD v1.0:

```
core/                          # Platform-independent game logic
  game/
    config/                    # GameConstants
    entities/                  # GameEntity hierarchy (Ball, Goal, Spike, Platform, MovingPlatform, Blade, BouncePad, GravityChanger, Wall)
    events/                    # EventBus + GameEvent sealed class
    gravity/                   # GravityDirection enum + GravityManager
    haptics/                   # HapticsProvider interface
    input/                     # SwipeManager with cooldown & diagonal rejection
    levels/                    # LevelData, LevelRepository, JSON-driven level loading
    persistence/               # SaveManager (Preferences-backed)
    physics/                   # WorldFactory, CollisionBits, BodyTag, GameplayContactListener
    rendering/                 # GameRenderer (ShapeRenderer-based) + HudRenderer
    audio/                     # AudioManager + SfxType
    screens/                   # SplashScreen, MainMenuScreen, LevelSelectScreen, SettingsScreen, GameplayScreen
    state/                     # GameState enum + GameSession
  GravityShiftGame.kt          # Main Game class with screen navigation

android/                       # Android launcher + platform services
  AndroidLauncher.kt
  AndroidHapticsProvider.kt

assets/levels/                 # JSON level definitions (level_001 through level_005)
```

## Key Systems

- **Deterministic Physics**: Fixed timestep (1/60s), Box2D with bullet mode, velocity clamping
- **Swipe Input**: 4-direction swipe with configurable thresholds, cooldown, diagonal rejection
- **Event Bus**: Lightweight pub/sub for decoupled system communication
- **Entity System**: Polymorphic entities with shape-based rendering and Box2D body management
- **Screen Flow**: Splash -> Main Menu -> Level Select -> Gameplay (with Settings)
- **Persistence**: Best times, swipe counts, star ratings, audio/haptics preferences
- **Haptics**: Platform-abstracted vibration feedback (light/strong/double/triple pulse)

## Build

```bash
./gradlew :android:assembleDebug
```

## Tech Stack

| Layer          | Technology          |
|----------------|---------------------|
| Language       | Kotlin              |
| Game Framework | libGDX 1.12.1       |
| Physics        | Box2D               |
| Build System   | Gradle Kotlin DSL   |
| Min SDK        | 26                  |
| Target SDK     | 34                  |
