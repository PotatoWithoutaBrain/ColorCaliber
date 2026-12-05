package com.ColorCaliber.frontend.state.pacing;

import com.ColorCaliber.frontend.entity.Enemy;
import com.ColorCaliber.frontend.entity.Player;
import com.ColorCaliber.frontend.manager.BeatListener;
import com.ColorCaliber.frontend.manager.GameManager;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Queue;

/**
 * Coordinates each level's beat-synchronized intro sequence via the State pattern
 * ({@link LevelIntroState}), Observer pattern ({@link BeatListener}), and Command
 * pattern ({@link IntroCueCommand} queue).
 */
public class LevelPacingController implements BeatListener {

    private static final float ENEMY_DROP_START_HEIGHT = 540f;

    private final GameManager gameManager;
    private final Queue<IntroCueCommand> commandQueue;
    private final List<EnemyDropEffect> activeDropEffects;
    private final List<PendingWaveTaunt> pendingWaveTaunts;

    private LevelIntroState currentState;
    private int roundNumber;
    private boolean shouldActivateWallShips;
    private boolean beatListenerRegistered;
    private float bossWarningIntensity;

    private static class PendingWaveTaunt {
        final Enemy enemy;
        float tauntTimer;

        PendingWaveTaunt(Enemy enemy, float tauntDuration) {
            this.enemy = enemy;
            this.tauntTimer = tauntDuration;
        }
    }

    public LevelPacingController(GameManager gameManager) {
        this.gameManager = gameManager;
        this.commandQueue = new ArrayDeque<IntroCueCommand>();
        this.activeDropEffects = new ArrayList<EnemyDropEffect>();
        this.pendingWaveTaunts = new ArrayList<PendingWaveTaunt>();
        this.currentState = null;
        this.roundNumber = 1;
        this.shouldActivateWallShips = false;
        this.beatListenerRegistered = false;
        this.bossWarningIntensity = 0f;
    }

    /**
     * Begins a fresh 4-stage level intro sequence:
     * WallIndicatorIntroState -> GridRevealIntroState -> EnemyDropIntroState -> CombatActiveState.
     */
    public void startLevelIntro(int roundNumber, boolean shouldActivateWallShips) {
        reset();
        this.roundNumber = Math.max(1, roundNumber);
        this.shouldActivateWallShips = shouldActivateWallShips;

        Player player = gameManager.getPlayer();
        gameManager.getGridArena().preparePatternForIntro(
            this.roundNumber,
            player.getCenterX(),
            player.getY() + 4f
        );

        subscribeToBeats();
        setState(new WallIndicatorIntroState());
    }

    public void setState(LevelIntroState nextState) {
        if (currentState != null) {
            currentState.exit(this);
        }
        this.currentState = nextState;
        if (currentState != null) {
            currentState.enter(this);
        }
    }

    public void update(float delta) {
        if (currentState != null) {
            currentState.update(this, delta);
        }

        Iterator<EnemyDropEffect> it = activeDropEffects.iterator();
        while (it.hasNext()) {
            EnemyDropEffect effect = it.next();
            effect.update(delta);
            if (effect.isFinished()) {
                it.remove();
            }
        }

        // Release mid-round wave enemies from their post-drop taunt after their taunt window
        Iterator<PendingWaveTaunt> tauntIt = pendingWaveTaunts.iterator();
        while (tauntIt.hasNext()) {
            PendingWaveTaunt pending = tauntIt.next();
            if (!pending.enemy.isActive() || pending.enemy.isDying()) {
                tauntIt.remove();
                continue;
            }
            if (pending.enemy.isEntranceTaunting()) {
                pending.tauntTimer -= delta;
                if (pending.tauntTimer <= 0f) {
                    pending.enemy.exitEntranceState();
                    tauntIt.remove();
                }
            } else if (!pending.enemy.isDropping()) {
                tauntIt.remove();
            }
        }
    }

    @Override
    public void onBeat(int beatIndex) {
        float bpm = gameManager.getBeatTracker() != null
            ? gameManager.getBeatTracker().getBpm()
            : GameManager.LEVEL_1_BPM;
        onBeat(beatIndex, bpm);
    }

    @Override
    public void onBeat(int beatIndex, float bpm) {
        if (currentState != null) {
            currentState.onBeat(this, beatIndex, bpm);
        }
    }

    public void enqueueCommand(IntroCueCommand command) {
        if (command != null) {
            commandQueue.add(command);
        }
    }

    public boolean hasPendingCommands() {
        return !commandQueue.isEmpty();
    }

    public void executeNextBeatCommand() {
        IntroCueCommand next = commandQueue.poll();
        if (next != null) {
            next.execute(this);
        }
    }

    public void clearCommands() {
        commandQueue.clear();
    }

    /**
     * Spawns a mid-round wave (Wave 2, Wave 3, etc.) using the full synthwave
     * light-beam drop + taunt animation before releasing enemies into active combat.
     */
    public void spawnWaveWithDropAndTaunt(List<EnemySpawnSpec> specs) {
        if (specs == null || specs.isEmpty()) {
            return;
        }
        float secondsPerBeat = Math.max(0.25f, gameManager.getBeatTracker().getSecondsPerBeat());
        float dropDuration = Math.min(0.60f, secondsPerBeat * 1.0f);
        float tauntDuration = Math.min(1.25f, secondsPerBeat * 1.8f);

        for (int i = 0; i < specs.size(); i++) {
            Enemy enemy = spawnEnemyWithSynthwaveDrop(specs.get(i), dropDuration);
            if (enemy != null) {
                pendingWaveTaunts.add(new PendingWaveTaunt(enemy, tauntDuration));
            }
        }
    }

    /**
     * Spawns an enemy from the pool at its clamped isometric target tile and launches
     * its aerial drop-in animation paired with synthwave light beam and touchdown ring VFX.
     */
    public Enemy spawnEnemyWithSynthwaveDrop(EnemySpawnSpec spec, float dropDurationSeconds) {
        if (spec == null) {
            return null;
        }
        Enemy enemy = gameManager.getEnemyPool().spawnEnemy(
            spec.getType(),
            spec.getTargetX(),
            spec.getTargetY(),
            roundNumber,
            GameManager.ARENA_WIDTH,
            GameManager.ARENA_HEIGHT
        );
        if (enemy == null) {
            return null;
        }
        gameManager.getGridArena().clampToIsometricStage(enemy);

        final EnemyDropEffect effect = new EnemyDropEffect(
            enemy.getCenterX(),
            enemy.getY() + 4f,
            enemy.getWidth(),
            dropDurationSeconds
        );
        activeDropEffects.add(effect);

        enemy.startDropEntrance(ENEMY_DROP_START_HEIGHT, dropDurationSeconds, new Runnable() {
            @Override
            public void run() {
                effect.onTouchdown();
            }
        });
        return enemy;
    }

    /**
     * Renders ground target reticles and expanding isometric touchdown rings (under entities).
     */
    public void renderGroundEffects(ShapeRenderer shapeRenderer) {
        for (int i = 0; i < activeDropEffects.size(); i++) {
            activeDropEffects.get(i).renderGroundEffect(shapeRenderer);
        }
    }

    /**
     * Renders vertical synthwave neon light columns/pillars for dropping enemies.
     */
    public void renderLightBeams(ShapeRenderer shapeRenderer) {
        for (int i = 0; i < activeDropEffects.size(); i++) {
            activeDropEffects.get(i).renderBeamEffect(shapeRenderer);
        }
    }

    public void subscribeToBeats() {
        if (!beatListenerRegistered && gameManager.getBeatTracker() != null) {
            gameManager.getBeatTracker().addListener(this);
            beatListenerRegistered = true;
        }
    }

    public void unsubscribeFromBeats() {
        if (beatListenerRegistered && gameManager.getBeatTracker() != null) {
            gameManager.getBeatTracker().removeListener(this);
            beatListenerRegistered = false;
        }
    }

    public void reset() {
        unsubscribeFromBeats();
        if (currentState != null) {
            currentState.exit(this);
            currentState = null;
        }
        commandQueue.clear();
        activeDropEffects.clear();
        pendingWaveTaunts.clear();
        bossWarningIntensity = 0f;
    }

    public float getBossWarningIntensity() {
        return bossWarningIntensity;
    }

    public void setBossWarningIntensity(float bossWarningIntensity) {
        this.bossWarningIntensity = Math.max(0f, Math.min(1f, bossWarningIntensity));
    }

    public void dispose() {
        reset();
    }

    public boolean isCombatActive() {
        return currentState == null || currentState.isCombatActive();
    }

    public LevelIntroState getCurrentState() {
        return currentState;
    }

    public GameManager getGameManager() {
        return gameManager;
    }

    public int getRoundNumber() {
        return roundNumber;
    }

    public boolean shouldActivateWallShips() {
        return shouldActivateWallShips;
    }
}
