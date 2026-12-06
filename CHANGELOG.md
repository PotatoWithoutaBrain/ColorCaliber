# Changelog

A log of updates, features, and fixes made to ColorCaliber
Please track your progress here so that your contributions are clear
Add an entry when you changed something ya, don't forget the date
Lock in

## \[06-12-2026\] - Joses - Intro Cutscene Playback & Gameplay Sound Effects

### Added

* Added `gdx-video` (`1.3.4`) dependencies (`com.badlogicgames.gdx-video:gdx-video` and `gdx-video-lwjgl3`) in `frontend/gradle.properties`, `frontend/core/build.gradle`, and `frontend/lwjgl3/build.gradle` for native WebM video playback with audio.
* Implemented 1280x720 intro cutscene playback in `IntroCutsceneState` (`frontend/core/src/main/java/com/ColorCaliber/frontend/state/IntroCutsceneState.java`) loading `frontend/assets/cutscene.webm` via `VideoPlayerCreator`, with a `0.3s` skip-input guard, `[SPACE]` / `[ESC]` / `[ENTER]` / click-to-skip support, graceful fallback to gameplay if the file is missing or fails, and native resource disposal in `exit()`.
* Added gameplay WAV sound effects under `frontend/assets/sounds/` (`shoot.wav`, `dodge_roll.wav`, `enemy_death.wav`, `pickup.wav`, `player_hurt.wav`, `upgrade.wav`).
* Added pitch-shifted playback (`playSound(..., pitch)`) and automatic fallback helpers (`playSoundWithFallback`) in `AudioManager` (`frontend/core/src/main/java/com/ColorCaliber/frontend/manager/AudioManager.java`) for all 4 enemy types and the Boss (using dedicated `.wav` files if present, or pitch-shifted existing SFX otherwise):
  * Enemy 1 (`SHOOTER`): `playEnemy1ShootSound()`
  * Enemy 2 (`ENEMY_TYPE_2`): `playEnemy2CircleSound()`, `playEnemy2BurstSound()`
  * Enemy 3 (`ENEMY_TYPE_3`): `playEnemy3ChargeSound()`, `playEnemy3LaserSound()`
  * Enemy 4 (`OMNIDROID`): `playEnemy4ShootSound()`, `playEnemy4Phase2Sound()`
  * Boss (`TUNG_TUNG_SAHUR`): `playBossShootSound()`, `playBossRippleSound()`, `playBossEnrageSound()`
  * Player death fallback in `playPlayerDeathSound()` using pitch-shifted `player_hurt.wav`.

### Changed

* Wired weapon firing SFX (`playShootSound()`) into `SimpleWeapon`, `ShotgunWeapon`, and `SmgWeapon` (`frontend/core/src/main/java/com/ColorCaliber/frontend/weapon/`).
* Wired dodge roll (`playDodgeRollSound()`) and hurt (`playPlayerHurtSound()`) SFX into `Player` (`frontend/core/src/main/java/com/ColorCaliber/frontend/entity/Player.java`).
* Wired enemy hit, death, attack, laser charge/fire, and Omnidroid Phase 2 SFX into `Enemy` (`frontend/core/src/main/java/com/ColorCaliber/frontend/entity/Enemy.java`).
* Wired Boss volley, floor ripple, and Phase 2 enrage SFX into `BossPhaseOneState` and `BossPhaseTwoEnragedState` (`frontend/core/src/main/java/com/ColorCaliber/frontend/state/boss/`).
* Updated `GameManager` (`frontend/core/src/main/java/com/ColorCaliber/frontend/manager/GameManager.java`) so blue-grid and diamond pickups play `playBluePointCollectSound()` (`pickup.wav`) while keeping `playUpgradeSound()` for upgrades/purchases, round clears, and victory.
* Updated `Main.dispose()` (`frontend/core/src/main/java/com/ColorCaliber/frontend/Main.java`) to call `stateManager.setState(null)` so closing the game mid-cutscene cleanly disposes the active `VideoPlayer`.

### Fixed

* Fixed `NoSuchMethodError` (`RawMusic.setup(int, int)`) on libGDX `1.14.2` by upgrading `gdx-video` from `1.3.3` to `1.3.4` and broadening the cutscene fallback catch block to `Throwable`.
* Fixed silent SFX playback by converting all `frontend/assets/sounds/*.wav` files from 24-bit 96 kHz PCM (unsupported by libGDX) to 16-bit 44.1 kHz PCM.
* Normalized `cutscene.webm` audio loudness with `ffmpeg` (`loudnorm`) so cutscene volume matches gameplay.

### Removed

* -

## \[04-12-2026\] - Sheva - Frontend Online Integration & Synthwave Backend Dashboard

### Added

* Added `BackendService` (`frontend/core/src/main/java/com/ColorCaliber/frontend/service/BackendService.java`) using LibGDX async HTTP (`Gdx.net`) and JSON parsing for player login/registration, score submission, weapon code mapping (`SIMPLE`, `SHOTGUN`, `SMG`), and live leaderboard fetching with offline fallback.
* Added `MenuState` (`frontend/core/src/main/java/com/ColorCaliber/frontend/state/MenuState.java`) featuring a ColorCaliber Synthwave title/login screen and live online leaderboard (`[TAB]` Fastest Clear / High Score, `[ENTER]` Play).
* Added `OnlineResultState` (`frontend/core/src/main/java/com/ColorCaliber/frontend/state/OnlineResultState.java`) wrapping `VictoryState` and `GameOverState` to automatically submit run scores and render the live Top 5 leaderboard (`[R]` Play Again, `[M]` Main Menu).
* Added `OnlineMain` (`frontend/core/src/main/java/com/ColorCaliber/frontend/OnlineMain.java`) and `OnlineLauncher` (`frontend/lwjgl3/src/main/java/com/ColorCaliber/frontend/lwjgl3/OnlineLauncher.java`) to run the online-integrated game without modifying existing frontend classes.
* Added minimalist Synthwave backend web dashboard at `backend/src/main/resources/static/dashboard.html` (accessible at `/dashboard.html`) displaying live API status, leaderboard, armory weapon stats, and quick test run submission.

### Changed

* -

### Fixed

* -

### Removed

* -

## \[02-12-2026\] - Sheva - Backend DTOs, Services & REST API Controllers

### Added

* Added request DTOs (`PlayerRequest`, `ScoreRequest`) in `backend/src/main/java/com/colorcaliber/backend/dto/`.
* Added service layer (`PlayerService`, `WeaponService`, `ScoreService`) with automatic player high score, fastest completion time, and victory stats updates.
* Added REST API controllers (`HealthController`, `PlayerController`, `WeaponController`, `ScoreController`) and `GlobalExceptionHandler` for `/`, `/api/players`, `/api/weapons`, and `/api/scores`.

### Changed

* -

### Fixed

* -

### Removed

* -

## \[02-12-2026\] - Joses - Stage-Specific Background Music (Levels 1–4)
  
### Added
  
* Added `getMusicPath()` to `RoundState` and implemented it across `RoundOneState`, `RoundTwoState`, `RoundThreeState`, and `RoundFourState` (`frontend/core/src/main/java/com/ColorCaliber/frontend/state/round/`), mapping each stage to `music/BGM_Level_1.mp3` through `music/BGM_Level_4.mp3`.
* Added `playLevelMusic(int level)` to `AudioManager`
(`frontend/core/src/main/java/com/ColorCaliber/frontend/manager/AudioManager.java`) to load and loop level-specific BGM tracks with a fallback path check. 
  
### Changed 
 
* Updated `AbstractRoundState.enter()` (`frontend/core/src/main/java/com/ColorCaliber/frontend/state/round/AbstractRoundState.java`) to switch background music to the entering stage's track on round progression, game restarts, and `F1`–`F4` level jumps.
* Updated `AudioManager.playLevelMusic()` to delegate to `playLevelMusic(1)` for backwards compatibility.
* Updated `PlayingState.enter()` (`frontend/core/src/main/java/com/ColorCaliber/frontend/state/PlayingState.java`) to play the active round's BGM instead of always defaulting to Level 1.

## \[30-11-2026\] - Joses - Beat-Synced Red Tile Movement (Observer Pattern)
    
### Added
             
* Added `BeatListener` observer interface and `BeatTracker` publisher in `frontend/core/src/main/java/com/ColorCaliber/frontend/manager/` to track song beats from live music playback with loop detection, BPM re-anchoring, and beat subdivisions.                                                                                            
* Added `isMusicPlaying()` and `getMusicPosition()` helpers to `AudioManager` to expose the live music clock.
    
### Changed
              
* Updated `ColourGridArena` to implement `BeatListener`, replacing continuous red sweep and falling red attack movement with discrete per-beat tile stepping synced to the music.
* Wired `BeatTracker` into `GameManager` with `LEVEL_1_BPM = 100f`, `BPM_INCREMENT_PER_LEVEL = 10f` (100 / 110 / 120 BPM across Levels 1–3), and `BEAT_SUBDIVISIONS = 2` (half-beat / 2× update speed).
  
## \[30-11-2026\] - Dash Cooldown, HUD Bar & Diamond Spawning

### Added

* Added a dash cooldown bar and status label (`DASHING...`, remaining seconds, or `DASH: READY`) to the top-left HUD in `PlayingState`.

### Changed

* Increased dash (dodge roll) cooldown (`ROLL_COOLDOWN`) from `0.10f` to `1.25f` seconds in `Player` and `WalkingAnimationTest`.
* Updated diamond spawning to keep up to 5 diamonds (`SIMULTANEOUS_DIAMONDS`) scattered across the arena at once in `ColourGridArena`.

### Fixed

* Fixed a round-transition bug where an orphaned diamond from the previous round remained on the grid and could not be picked up in `ColourGridArena`.

## \[25-11-2026\] - Sheva - Backend Database & Entity Models

### Added

* Connected Spring Boot backend to Supabase PostgreSQL via Session Pooler.
* Added JPA entity models (Player, Weapon, Score) to generate players, weapons, and scores tables with relational mappings.
* Added PlayerRepository, WeaponRepository, and ScoreRepository
* Added Weapon Seeder
  
### Changed

* Updated backend/src/main/resources/application.properties to configure Supabase datasource and import application-local.properties.

## \[25-11-2026\] - Joses - CHANGELOG.md 

### Added

* Added CHANGELOG.md to track progress and contributions.
* Added backend/ with the dependencies based on the Module 5 video

### Changed

* Restructured the repository to have two separate directories, frontend/ and backend/

### Fixed

* -

### Removed

* -

## \[01-12-2026\] - Kenneth- State Pattern (Rounds & Waves), New Enemy Types, Level 1–4 Audio-Synced Grids, Weapon Shop & Smooth Movement

### Added

* **Wave State Pattern** (`frontend/core/src/main/java/com/ColorCaliber/frontend/state/wave/`):
  * `WaveState` interface and `WaveManager` context (added fields: `gameManager`, `currentState`, `roundNumber`).
  * `WaveOneState` (added constants: `SPAWN_Y`, `SPAWN_XS` — spawns 3 `SHOOTER` enemies).
  * `WaveTwoState` (added constants: `SPAWN_Y`, `SPAWN_XS` — spawns 5 `SHOOTER` enemies).
  * `WaveThreeState` (added constants: `SPAWN_Y`, `TYPE_2_SPAWN_XS`, `TYPE_3_SPAWN_XS` — spawns 2 `ENEMY_TYPE_2` and 2 `ENEMY_TYPE_3` enemies).
  * `WaveClearedState` (added constant `ROUND_END_DELAY = 5.0f` and fields `countdownTimer`, `roundAdvanced` — gives a 5-second grace period to collect diamonds after the final wave before advancing the round).
* **Round State Pattern** (`frontend/core/src/main/java/com/ColorCaliber/frontend/state/round/`):
  * `RoundState` interface, `AbstractRoundState` base class, and `RoundManager` context (added fields: `gameManager`, `waveManager`, `currentState`).
  * `RoundOneState`, `RoundTwoState`, `RoundThreeState`, and new `RoundFourState` (4 rounds total at 100 / 110 / 120 / 130 BPM).
* **New Enemy Types** (`frontend/core/src/main/java/com/ColorCaliber/frontend/entity/Enemy.java`):
  * Added `EnemyType.ENEMY_TYPE_2` (shoots a 12-bullet 360° circular ring burst) and `EnemyType.ENEMY_TYPE_3` (aims a straight telegraph line for 1.0s while still moving, then fires a laser beam).
  * Added `LaserPhase` enum (`IDLE`, `AIMING`, `FIRING`), constants `ENEMY_BULLET_PURPLE`, `CIRCLE_BULLET_COUNT`, `LASER_AIM_DURATION`, `LASER_FIRE_DURATION`, `LASER_LENGTH`, `LASER_HALF_WIDTH`, `LASER_DAMAGE`, and fields `laserPhase`, `laserTimer`, `laserAngleRad`, `laserDealtDamage`.
* **New Telegraph & Hub Tile Types** (`frontend/core/src/main/java/com/ColorCaliber/frontend/grid/GridType.java`, `GridCell.java`):
  * Added `GridType.LIGHT_PINK`, `GridType.PINK` (non-damaging warning tiles), and `GridType.TEAL_HUB` (always-safe teal hub tile) with corresponding isometric rendering.
* **Global Diamond Counter & Round 3+ Gun Shop** (`frontend/core/src/main/java/com/ColorCaliber/frontend/manager/GameManager.java`):
  * Added constants `WEAPON_SHOP_UNLOCK_ROUND = 3`, `SHOTGUN_COST = 30`, `SMG_COST = 30`, and field `globalDiamonds` to track persistent diamond currency across rounds.

### Changed

* **Audio-Clock Grid Patterns for Levels 1–4** (`frontend/core/src/main/java/com/ColorCaliber/frontend/grid/ColourGridArena.java`):
  * Added fields `currentPatternFrame`, `fallbackAudioClock` and constants `AUDIO_FRAMES_PER_BEAT = 2`, `LEVEL1_BPM`, `LEVEL1_TOTAL_FRAMES = 40`, `LEVEL2_BPM`, `LEVEL2_FRAMES_PER_THUMP = 5`, `LEVEL2_TOTAL_FRAMES = 20`, `LEVEL2_SPIRAL_TWIST`, `LEVEL2_ARM_HALF_WIDTHS`, `LEVEL3_BPM`, `LEVEL3_TOTAL_FRAMES = 20`, `LEVEL3_RING_INTERVAL = 5`, `LEVEL4_BPM`, `LEVEL4_TOTAL_FRAMES = 24`, `LEVEL4_STONE_FRAMES`, `LEVEL4_STONE_POSITIONS`.
  * Implemented audio-clock-driven patterns: Level 1 (40-frame right-to-left & top-to-bottom sweeps + 2-stage pink X telegraph + 3-frame red X strike), Level 2 (20-frame rotating Spiral Thump around a safe 2×2 `TEAL_HUB`), Level 3 (20-frame Circle into Rings with thickest first ring & pink center flicker), and Level 4 (24-frame Ripple Drops with 4 staggered stone drops & pink landing flickers).
  * Reduced `SIMULTANEOUS_DIAMONDS` from `5` to `3` and changed diamond spawning to replenish continuously instead of ending the round early.
* **GameManager Refactor** (`frontend/core/src/main/java/com/ColorCaliber/frontend/manager/GameManager.java`):
  * Increased `MAX_ROUNDS` from `3` to `4` and replaced manual round/wave counters (`currentRound`, `enemiesRemainingToSpawn`, `spawnPhase`, `enemySpawnTimer`) with `roundManager` (`RoundManager`).
* **Weapon Equipping & Smooth Movement** (`frontend/core/src/main/java/com/ColorCaliber/frontend/entity/Player.java`):
  * Wired `chooseShotgun()` (`ShotgunWeapon`), `chooseSmg()` (`SmgWeapon`), and `upgradeCurrentWeaponLevel()`.
  * Added `MOVE_ACCEL = 22f`, `MOVE_DECEL = 18f`, `velX`, `velY` for smooth velocity acceleration/deceleration and dodge-roll exit momentum.
* **HUD & Debug Controls** (`frontend/core/src/main/java/com/ColorCaliber/frontend/state/PlayingState.java`):
  * Updated HUD to display global diamonds, wave status / 5-second post-wave countdown, equipped weapon name, and the Round 3+ Gun Shop prompt (`[1]` Shotgun / `[2]` SMG).
  * Updated debug shortcuts to `F1–F4` (jump to Levels 1–4), `F5` (player death), and `F6` (victory).

### Fixed

* **Movement Choppiness & Frame Pacing**:
  * Clamped the player to the isometric stage immediately after `player.update(delta)` in `GameManager` to prevent 1-frame edge snapping.
  * Reordered `Main.render()` (`frontend/core/src/main/java/com/ColorCaliber/frontend/Main.java`) so `updateCameraParallax(delta)` runs after `update(delta)` with frame-rate-independent exponential smoothing.
  * Set `configuration.setForegroundFPS(0)` alongside `useVsync(true)` in `Lwjgl3Launcher` (`frontend/lwjgl3/src/main/java/com/ColorCaliber/frontend/lwjgl3/Lwjgl3Launcher.java`) to eliminate VSync vs. software FPS cap micro-stutter.


## [03-12-2026] - Jovan- adding Enemy & Boss Sprites, Omnidroid Mini-Boss, Level 5 Boss placeholder & Death Sequence

### Added

* **Multi-Animation Enemy Sprite System** (`frontend/core/src/main/java/com/ColorCaliber/frontend/animation/EnemySpriteAnimation.java`):
  * Added `EnemySpriteAnimation` with `AnimState` (`RUNNING`, `SHOOTING`, `DEATH`, `TAUNTING`, `SECOND_PHASE`), 8-way `Direction`, and `SpriteProfile` (`ZIPLOCK`, `XTAL`, `ENEMY_3`, `OMNIDROID`, `TUNG_TUNG_SAHUR`), using shared GPU resource caching and adaptive texture filtering (`Linear` for `>= 2048px`, `Nearest` below).
* **Sprite Assets** (`frontend/assets/`):
  * Added `enemy_1_ziplock.png`, `enemy_2_xtal.png`, `enemy_4_omnidroid.png`, `boss_tung_tung_sahur.png`, and wired `enemy_3_sprite.png` and `crosshair_white.png`.
* **Level 5 Boss Round & Wave** (`RoundFiveState.java`, `BossWaveState.java`):
  * Added `RoundFiveState` (140 BPM, wall invaders enabled) and `BossWaveState` spawning `EnemyType.BOSS` (Tung Tung Sahur placeholder) as the final level before victory.
* **Omnidroid Mini-Boss** (`frontend/core/src/main/java/com/ColorCaliber/frontend/entity/Enemy.java`):
  * Added `EnemyType.OMNIDROID` (`128×128` 4× hitbox, `OMNIDROID_SPRITE_SIZE = 196f`) with 2 lives (`lives`, `maxLives`, life pips above the HP bar) and `SECOND_PHASE` recovery animation boosting Phase 2 speed and attack rate.

### Changed

* **Enemy Sprites, Sizing & Taunts** (`Enemy.java`):
  * Wired `SHOOTER` (Ziplock, `BASE_SPRITE_SIZE = 82f`), `ENEMY_TYPE_2` (Xtal, alternating 3-volley burst & 12-bullet ring), `ENEMY_TYPE_3` (`64×64` 2× hitbox, `ENEMY_3_SPRITE_SIZE = 90f` synced with laser aiming/firing), and `BOSS` (`96×96` hitbox, 3 bullet-hell patterns via `fireBossPattern(...)`).
  * Added `onPlayerDied()` and `updatePostPlayerDeath(float delta)` so surviving enemies play their taunt/celebration animations on player death.
* **Level & Wave Progression** (`WaveThreeState.java`, `WaveManager.java`, `RoundFourState.java`, `RoundManager.java`, `GameManager.java`, `PlayingState.java`):
  * Updated `WaveThreeState` to spawn only 2 `OMNIDROID` mini-bosses in Level 4's final wave; `WaveManager` starts `BossWaveState` on Level 5.
  * Moved wall invaders from `RoundFourState` to `RoundFiveState`, increased `GameManager.MAX_ROUNDS` to `5`, added `F7` Level 5 debug jump in `PlayingState`, and added `BGM_Level_4.mp3` fallback in `AudioManager`.
* **Delayed Game Over & Death Color Grid** (`GameOverState.java`, `ColourGridArena.java`, `GameManager.java`):
  * Added `triggerPlayerDeath(...)` and `updateDeathSequence(float delta)` in `ColourGridArena` to ripple a `LIGHT_PINK` / `PINK` / `RED` wave across the floor grid on death.
  * Updated `GameOverState` (`GAME_OVER_CARD_DELAY = 2.8f`) to keep the map, changing color grid, fading player, and taunting enemies visible before fading in the Game Over card.
* **White Crosshair** (`Main.java`, `WalkingAnimationTest.java`):
  * Switched crosshair texture to `crosshair_white.png` and reduced `CROSSHAIR_SIZE` from `32f` to `18f`.

### Fixed

* **Large-Enemy Separation (`GameManager.java`, `ColourGridArena.java`, `Enemy.java`, `Main.java`):
  * Scaled enemy separation (`minDist`) and `clampToIsometricStage(...)` margins by enemy width for 2× and 4× enemies, kept `ENEMY_TYPE_3` laser beams rendering alongside sprites, and disposed all shared sprite textures via `EnemySpriteAnimation.disposeAllSharedResources()`.

## [04-12-2026] - Jovan- Add HUD & Level 1/2/4 Grid Pattern Refinements

### Added

* **UI AssetManager & FreeType Font** (`AssetManager.java`, `core/build.gradle`, `lwjgl3/build.gradle`):
  * Added Singleton/Flyweight `AssetManager` slicing `All.png` (hearts, blue diamond) and `06.png` (5-state slanted dodge bars by caliber color) with `Nearest` filtering, plus `gdx-freetype` loading `PixeloidSans-Bold.otf` with drop shadows.
* **Modular HUD System** (`frontend/core/src/main/java/com/ColorCaliber/frontend/hud/`):
  * Implemented Observer (`HudEventListener`), Composite (`HudWidget`, `HudGroup`), State (`CombatHudState`, `BannerTransitionState`, `RunEndHudState`), and Facade (`HudFacade`).
  * Added `HeartVitalityWidget` (4 hearts / 8 half-heart lives with damage flash & shake), `DodgeCooldownWidget` (5-frame slanted bar with caliber colors and ready flash), `DiamondCounterWidget`, `ScoreAndWeaponWidget`, and `WaveHeaderWidget`.

### Changed

* **HUD Gameplay Wiring** (`Player.java`, `GameManager.java`, `PlayingState.java`, `GameOverState.java`, `VictoryState.java`, `Main.java`):
  * Wired `Player` (`MAX_LIVES = 8`, `getDodgeChargeRatio()`, `getCaliberColorKey()`), diamond pickups, score, and wave transitions to `HudFacade`, and removed raw `ShapeRenderer` HUD bars from `PlayingState`.
* **Level 1, 2 & 4 Arena/Wall Patterns** (`ColourGridArena.java`, `DotMatrixWalls.java`):
  * **Level 1**: Added pink `!` wall warning signs / red X impact columns (`updateLevel1WarningSigns()`) and white outlines around the 4 corner safe pads.
  * **Level 2**: Changed the center spiral safe zone from 2×2 `TEAL_HUB` to a 3×3 `GREEN` grid (`isSpiralArmCell(...)` exclusion `dist < 1.6f`).
  * **Level 4**: Switched to a predictable 40-frame clockwise ripple cycle (Center → Top → Right → Bottom → Left every 8 frames), 4 single-tile green lily pads, and early pink floor/wall telegraphs (`updateLevel4DropColumns()`).

### Fixed

* **HUD Allocation, Overlapping UI & Resource Cleanup** (`PlayingState.java`, `AssetManager.java`, `Main.java`):
  * Removed overlapping placeholder `ShapeRenderer` HP/dash bars, reused pre-allocated `GlyphLayout`s across all HUD widgets/states to prevent per-frame GC allocations, and disposed all HUD textures/fonts in `Main.dispose()` via `AssetManager.dispose()`.
