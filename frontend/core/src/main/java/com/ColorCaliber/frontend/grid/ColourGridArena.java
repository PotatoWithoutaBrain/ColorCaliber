package com.ColorCaliber.frontend.grid;

import com.ColorCaliber.frontend.entity.Entity;
import com.ColorCaliber.frontend.entity.Player;
import com.ColorCaliber.frontend.manager.BeatListener;
import com.ColorCaliber.frontend.manager.GameManager;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class ColourGridArena implements BeatListener {
    public static final float TILE_WIDTH = 64f;
    public static final float TILE_HEIGHT = 32f;
    public static final float PLATFORM_DEPTH = 22f;
    public static final int DEFAULT_COLS = 19;
    public static final int DEFAULT_ROWS = 19;
    public static final int TOTAL_DIAMONDS_PER_ROUND = 20;
    public static final int SIMULTANEOUS_DIAMONDS = 3;

    private static final int FALLING_ATTACK_TRAIL_LENGTH = 3;

    // Level 1: Sweeps & X Strike (40 frames)
    private static final int LEVEL1_TOTAL_FRAMES = 40;

    // Level 2: Spiral thump (20 frames, hits on 0, 5, 10, 15)
    private static final int LEVEL2_FRAMES_PER_THUMP = 4;
    private static final int LEVEL2_TOTAL_FRAMES = 20;
    private static final float LEVEL2_SPIRAL_TWIST = 0.26f;
    private static final float[] LEVEL2_ARM_HALF_WIDTHS = new float[] { 1.45f, 1.05f, 0.72f, 0.50f, 0.45f };

    // Level 3: Circle into rings (32 frames, 4 rings spawning on 0, 8, 16, 24)
    static final int LEVEL3_TOTAL_FRAMES = 32;
    static final int LEVEL3_RING_INTERVAL = 8;
    static final float LEVEL3_RING_BASE_RADIUS = 0.115f;
    static final float LEVEL3_RING_RADIUS_STEP = 0.112f;

    // Level 4: Predictable clockwise ripple drops (40 frames, 5 drops every 8 frames)
    private static final int LEVEL4_TOTAL_FRAMES = 40;
    private static final int[] LEVEL4_STONE_FRAMES = new int[] { 0, 8, 16, 24, 32 };
    private static final int[][] LEVEL4_STONE_POSITIONS = new int[][] {
        { 9, 9 },    // 1. Center
        { 18, 18 },  // 2. Top corner
        { 18, 0 },   // 3. Right corner
        { 0, 0 },    // 4. Bottom corner
        { 0, 18 }    // 5. Left corner
    };
    private static final int[] LEVEL4_MAX_DISTS = new int[] { 9, 18, 18, 18, 18 };
    private static final int[][] LEVEL4_LILY_PADS = new int[][] {
        { 13, 13 },
        { 13, 5 },
        { 5, 5 },
        { 5, 13 }
    };

    private final int cols;
    private final int rows;
    private final float halfW;
    private final float halfH;
    private final float originX;
    private final float originY;
    private final float arenaWidth;
    private final float arenaHeight;
    private final GridCell[][] cells;
    private final DotMatrixWalls dotMatrixWalls;
    private final TealLifeTileSpawner tealLifeTileSpawner;
    private final SafeZoneUpdateSystem safeZoneUpdateSystem;
    private final List<FallingRedAttack> fallingRedAttacks;
    private final List<BossWaterRipple> bossWaterRipples;

    private static class BossWaterRipple {
        final int originCol;
        final int originRow;
        int ageFrames;

        BossWaterRipple(int originCol, int originRow) {
            this.originCol = originCol;
            this.originRow = originRow;
            this.ageFrames = -1; // -1 = light pink telegraph before ring expands
        }
    }

    private int currentRound;
    private String currentPatternName;

    private boolean verticalSweepTurn;
    private int sweepStep;
    private int currentPatternFrame;
    private float patternFrameElapsed;

    private int diamondsCollected;
    private final List<GridCell> activeDiamondCells;

    private boolean deathSequenceActive;
    private float deathSequenceTimer;
    private int deathOriginCol;
    private int deathOriginRow;

    private boolean hazardsEnabled;
    private boolean patternSteppingEnabled;
    private float stageFlashTimer;
    private float stageFlashDuration;

    public interface BlueGridListener {
        void onBlueGridCollected();
        void onDiamondCollected(int collectedCount, int totalCount);
    }

    private static class FallingRedAttack {
        final boolean fromLeftWall;
        final int laneIndex;
        float headPos;
        final int trailLength;

        FallingRedAttack(boolean fromLeftWall, int laneIndex, float startPos, int trailLength) {
            this.fromLeftWall = fromLeftWall;
            this.laneIndex = laneIndex;
            this.headPos = startPos;
            this.trailLength = trailLength;
        }
    }

    private final DotMatrixWalls.AttackListener wallAttackListener = new DotMatrixWalls.AttackListener() {
        @Override
        public void onWallShipAttackLanded(boolean fromLeftWall, int laneIndex) {
            int maxLane = fromLeftWall ? (cols - 1) : (rows - 1);
            int clampedLane = MathUtils.clamp(laneIndex, 0, maxLane);
            float startPos = fromLeftWall ? (rows - 1f) : (cols - 1f);
            fallingRedAttacks.add(new FallingRedAttack(fromLeftWall, clampedLane, startPos, FALLING_ATTACK_TRAIL_LENGTH));
            applyActiveRedSweep();
        }
    };

    public ColourGridArena(float arenaWidth, float arenaHeight) {
        this.arenaWidth = arenaWidth;
        this.arenaHeight = arenaHeight;
        this.cols = DEFAULT_COLS;
        this.rows = DEFAULT_ROWS;
        this.halfW = TILE_WIDTH * 0.5f;
        this.halfH = TILE_HEIGHT * 0.5f;

        this.originX = arenaWidth * 0.5f;
        this.originY = arenaHeight * 0.5f - ((cols - 1) + (rows - 1)) * 0.5f * halfH;

        this.cells = new GridCell[cols][rows];
        for (int c = 0; c < cols; c++) {
            for (int r = 0; r < rows; r++) {
                float isoX = originX + (c - r) * halfW;
                float isoY = originY + (c + r) * halfH;
                cells[c][r] = new GridCell(c, r, isoX, isoY, TILE_WIDTH, TILE_HEIGHT);
            }
        }

        this.dotMatrixWalls = new DotMatrixWalls(cols, rows, originX, originY, TILE_WIDTH, TILE_HEIGHT);
        this.tealLifeTileSpawner = new TealLifeTileSpawner();
        this.safeZoneUpdateSystem = new SafeZoneUpdateSystem();
        this.fallingRedAttacks = new ArrayList<FallingRedAttack>();
        this.bossWaterRipples = new ArrayList<BossWaterRipple>();
        this.activeDiamondCells = new ArrayList<GridCell>();

        this.currentRound = 1;
        this.currentPatternName = "Isometric Stage: Alternating Red Sweeps";
        this.deathSequenceActive = false;
        this.deathSequenceTimer = 0f;
        this.hazardsEnabled = true;
        this.patternSteppingEnabled = true;
        this.stageFlashTimer = 0f;
        this.stageFlashDuration = 0.35f;
        resetSweepState();
    }

    private void resetSweepState() {
        this.verticalSweepTurn = true;
        this.sweepStep = -(rows - 1);
        this.currentPatternFrame = 0;
        this.patternFrameElapsed = 0f;
    }

    private boolean isSafeZone(GridType type) {
        return type == GridType.GREEN;
    }

    private boolean isProtectedFloorTile(GridType type) {
        return type == GridType.GREEN || type == GridType.TEAL_HUB || type == GridType.DIAMOND;
    }

    public void generatePatternForRound(int round, float playerCenterX, float playerCenterY) {
        setupBaseRoundPattern(round);
        revealAllImmediately();
        this.hazardsEnabled = true;
        this.patternSteppingEnabled = true;
        this.diamondsCollected = 0;
        this.activeDiamondCells.clear();
        spawnMissingDiamonds(playerCenterX, playerCenterY);
        applyActiveRedSweep();
    }

    /**
     * Prepares the level's floor pattern hidden and non-lethal so the Level Pacing
     * state machine can reveal tiles progressively in sync with the soundtrack BPM.
     */
    public void preparePatternForIntro(int round, float playerCenterX, float playerCenterY) {
        setupBaseRoundPattern(round);
        this.tealLifeTileSpawner.reset(false);
        this.safeZoneUpdateSystem.reset();
        this.hazardsEnabled = false;
        this.patternSteppingEnabled = false;
        this.diamondsCollected = 0;
        this.activeDiamondCells.clear();
        this.stageFlashTimer = 0f;

        // Apply frame 0 pattern visually (safe/non-lethal until combat activates)
        applyActiveRedSweep();

        for (int c = 0; c < cols; c++) {
            for (int r = 0; r < rows; r++) {
                cells[c][r].hideForIntro();
            }
        }
    }

    /**
     * Activates lethal floor hazards, resumes beat-driven pattern stepping, and spawns
     * round diamonds once the level intro sequence finishes.
     */
    public void activateCombatAfterIntro(float playerCenterX, float playerCenterY) {
        revealAllImmediately();
        this.hazardsEnabled = true;
        this.patternSteppingEnabled = true;
        resetSweepState();
        this.diamondsCollected = 0;
        this.activeDiamondCells.clear();
        this.tealLifeTileSpawner.reset(true);
        this.safeZoneUpdateSystem.configureForRound(this, this.currentRound);
        spawnMissingDiamonds(playerCenterX, playerCenterY);
        applyActiveRedSweep();
    }

    public TealLifeTileSpawner getTealLifeTileSpawner() {
        return tealLifeTileSpawner;
    }

    public SafeZoneUpdateSystem getSafeZoneUpdateSystem() {
        return safeZoneUpdateSystem;
    }

    public void revealTiles(List<GridCoord> batch) {
        if (batch == null) {
            return;
        }
        for (int i = 0; i < batch.size(); i++) {
            GridCoord coord = batch.get(i);
            int c = coord.getCol();
            int r = coord.getRow();
            if (c >= 0 && c < cols && r >= 0 && r < rows) {
                cells[c][r].triggerReveal();
            }
        }
    }

    public void revealAllImmediately() {
        for (int c = 0; c < cols; c++) {
            for (int r = 0; r < rows; r++) {
                cells[c][r].revealImmediately();
            }
        }
    }

    public void triggerStageSynthwaveFlash(float duration) {
        float clamped = Math.max(0.08f, duration);
        this.stageFlashDuration = clamped;
        this.stageFlashTimer = Math.max(this.stageFlashTimer, clamped);
    }

    /**
     * Pulses both the outer stage perimeter and every floor tile with a multi-color
     * synthwave pattern flash (used during dramatic level transitions such as Level 1 start).
     */
    public void triggerColorfulWaveFlash(float duration) {
        float clamped = Math.max(0.18f, duration);
        triggerStageSynthwaveFlash(clamped);
        float centerC = (cols - 1) * 0.5f;
        float centerR = (rows - 1) * 0.5f;
        float maxDist = Math.max(1f, centerC + centerR);
        for (int c = 0; c < cols; c++) {
            for (int r = 0; r < rows; r++) {
                float dist = (Math.abs(c - centerC) + Math.abs(r - centerR)) / maxDist;
                float cellDur = clamped * (0.65f + 0.35f * (1f - dist));
                cells[c][r].triggerSynthwavePulse(cellDur);
            }
        }
    }

    public LevelGridPattern createGridPatternSnapshot() {
        return new LevelGridPattern(currentRound, this);
    }

    public GridCell getCell(int col, int row) {
        if (col < 0 || col >= cols || row < 0 || row >= rows) {
            return null;
        }
        return cells[col][row];
    }

    public boolean areHazardsEnabled() {
        return hazardsEnabled;
    }

    public void triggerBossWaterDropletRipple(int originCol, int originRow) {
        int clampedC = MathUtils.clamp(originCol, 0, cols - 1);
        int clampedR = MathUtils.clamp(originRow, 0, rows - 1);
        bossWaterRipples.add(new BossWaterRipple(clampedC, clampedR));
        applyActiveRedSweep();
    }

    public void updateBossWarningRipple(float elapsed) {
        float centerC = (cols - 1) * 0.5f;
        float centerR = (rows - 1) * 0.5f;
        float waveRadius = (elapsed * 9.5f) % 14f;
        for (int c = 0; c < cols; c++) {
            for (int r = 0; r < rows; r++) {
                GridCell cell = cells[c][r];
                if (isSafeZone(cell.getBaseType())) {
                    cell.revertToBaseType();
                    continue;
                }
                float dc = c - centerC;
                float dr = r - centerR;
                float dist = (float) Math.sqrt(dc * dc + dr * dr);
                if (Math.abs(dist - waveRadius) <= 1.1f) {
                    cell.setCurrentType(GridType.PINK);
                } else if (Math.abs(dist - waveRadius) <= 2.0f) {
                    cell.setCurrentType(GridType.LIGHT_PINK);
                } else {
                    cell.revertToBaseType();
                }
            }
        }
    }

    public void clearBossWarningRipple() {
        for (int c = 0; c < cols; c++) {
            for (int r = 0; r < rows; r++) {
                cells[c][r].revertToBaseType();
            }
        }
    }

    private void setupBaseRoundPattern(int round) {
        this.currentRound = Math.max(1, round);
        this.fallingRedAttacks.clear();
        this.bossWaterRipples.clear();
        this.deathSequenceActive = false;
        this.deathSequenceTimer = 0f;

        if (this.currentRound == 2) {
            this.currentPatternName = "Level 2: Spiral Thump";
        } else if (this.currentRound == 3) {
            this.currentPatternName = "Level 3: Circle into Rings";
        } else if (this.currentRound == 4) {
            this.currentPatternName = "Level 4: Ripple Drops";
        } else if (this.currentRound >= 5) {
            this.currentPatternName = "Level 5: Space Invader Boss Arena";
        } else {
            this.currentPatternName = "Level 1: Alternating Red Sweeps";
        }

        for (int c = 0; c < cols; c++) {
            for (int r = 0; r < rows; r++) {
                cells[c][r].setPatternType(GridType.NORMAL);
            }
        }

        if (this.currentRound == 2) {
            // 3x3 Green safe zone in the exact middle of the spiral
            setRegion(cols / 2 - 1, rows / 2 - 1, 3, 3, GridType.GREEN);
        } else if (this.currentRound == 4) {
            // 4 single-tile green lily pads in a symmetric diamond
            for (int[] pad : LEVEL4_LILY_PADS) {
                setRegion(pad[0], pad[1], 1, 1, GridType.GREEN);
            }
        } else {
            setRegion(1, 1, 2, 2, GridType.GREEN);
            setRegion(cols - 3, 1, 2, 2, GridType.GREEN);
            setRegion(1, rows - 3, 2, 2, GridType.GREEN);
            setRegion(cols - 3, rows - 3, 2, 2, GridType.GREEN);
        }

        resetSweepState();
    }

    private void spawnMissingDiamonds(float avoidWorldX, float avoidWorldY) {
        while (activeDiamondCells.size() < SIMULTANEOUS_DIAMONDS) {
            if (!spawnSingleDiamond(avoidWorldX, avoidWorldY)) {
                break;
            }
        }
    }

    private boolean spawnSingleDiamond(float avoidWorldX, float avoidWorldY) {
        GridCell avoidCell = getCellAt(avoidWorldX, avoidWorldY);

        for (int attempt = 0; attempt < 120; attempt++) {
            int c = MathUtils.random(0, cols - 1);
            int r = MathUtils.random(0, rows - 1);
            GridCell candidate = cells[c][r];
            if (isSafeZone(candidate.getBaseType()) || candidate.getBaseType() == GridType.DIAMOND) {
                continue;
            }
            if (avoidCell != null && candidate == avoidCell) {
                continue;
            }
            // Prefer spacing diamonds apart for the first 80 attempts so they scatter nicely
            if (attempt < 80 && isNearActiveDiamond(c, r, 4)) {
                continue;
            }
            candidate.setPatternType(GridType.DIAMOND);
            activeDiamondCells.add(candidate);
            return true;
        }

        for (int c = 0; c < cols; c++) {
            for (int r = 0; r < rows; r++) {
                GridCell candidate = cells[c][r];
                if (!isSafeZone(candidate.getBaseType())
                        && candidate.getBaseType() != GridType.DIAMOND
                        && candidate != avoidCell) {
                    candidate.setPatternType(GridType.DIAMOND);
                    activeDiamondCells.add(candidate);
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isNearActiveDiamond(int col, int row, int minManhattanDist) {
        for (int i = 0; i < activeDiamondCells.size(); i++) {
            GridCell existing = activeDiamondCells.get(i);
            int dist = Math.abs(col - existing.getCol()) + Math.abs(row - existing.getRow());
            if (dist < minManhattanDist) {
                return true;
            }
        }
        return false;
    }

    private void setRegion(int startCol, int startRow, int widthCols, int heightRows, GridType type) {
        for (int c = startCol; c < startCol + widthCols && c < cols; c++) {
            for (int r = startRow; r < startRow + heightRows && r < rows; r++) {
                if (c >= 0 && r >= 0) {
                    cells[c][r].setPatternType(type);
                }
            }
        }
    }

    public void update(float delta, Player player, BlueGridListener listener) {
        clampToIsometricStage(player);

        GridCell feetCell = getCellAt(player.getCenterX(), player.getY() + 4f);
        int playerCol = (feetCell != null) ? feetCell.getCol() : -1;
        int playerRow = (feetCell != null) ? feetCell.getRow() : -1;

        if (stageFlashTimer > 0f) {
            stageFlashTimer = Math.max(0f, stageFlashTimer - delta);
        }

        patternFrameElapsed += delta;
        dotMatrixWalls.setLevel1Active(hazardsEnabled && currentRound == 1);
        dotMatrixWalls.setLevel1Frame(currentPatternFrame);
        dotMatrixWalls.setRippleActive(hazardsEnabled && currentRound == 3);
        if (hazardsEnabled && currentRound == 3) {
            dotMatrixWalls.setRipplePhase(computeContinuousPatternFrame());
        }
        dotMatrixWalls.setLevel4Active(hazardsEnabled && currentRound == 4);
        dotMatrixWalls.setLevel4Frame(currentPatternFrame);
        dotMatrixWalls.update(delta, playerCol, playerRow, hazardsEnabled ? wallAttackListener : null);

        for (int c = 0; c < cols; c++) {
            for (int r = 0; r < rows; r++) {
                cells[c][r].update(delta);
            }
        }

        if (hazardsEnabled) {
            tealLifeTileSpawner.update(delta, this, player);
            safeZoneUpdateSystem.update(delta, this);
        }

        if (hazardsEnabled && feetCell != null && activeDiamondCells.remove(feetCell)) {
            feetCell.setPatternType(GridType.NORMAL);
            diamondsCollected++;
            int roundBeforeNotify = this.currentRound;
            if (listener != null) {
                listener.onDiamondCollected(diamondsCollected, TOTAL_DIAMONDS_PER_ROUND);
            }
            // Replenish diamonds as long as we are still in the same round
            if (this.currentRound == roundBeforeNotify) {
                spawnMissingDiamonds(player.getCenterX(), player.getY() + 4f);
            }
            applyActiveRedSweep();
        }

        if (!player.isDodgeRolling() && !player.isAirborne()) {
            if (feetCell != null) {
                GridType type = feetCell.getCurrentType();
                if (hazardsEnabled && type == GridType.RED) {
                    player.applyRedGridDamage(1f);
                } else if (isSafeZone(type)) {
                    player.heal(0.35f * delta);
                }
            }
        }
    }

    public void updateWallsOnly(float delta) {
        dotMatrixWalls.update(delta, -1, -1, null);
    }

    public void triggerPlayerDeath(float playerCenterX, float playerFeetY) {
        this.deathSequenceActive = true;
        this.deathSequenceTimer = 0f;
        this.fallingRedAttacks.clear();
        GridCell cell = getCellAt(playerCenterX, playerFeetY);
        if (cell != null) {
            this.deathOriginCol = cell.getCol();
            this.deathOriginRow = cell.getRow();
        } else {
            this.deathOriginCol = cols / 2;
            this.deathOriginRow = rows / 2;
        }
    }

    public void updateDeathSequence(float delta) {
        dotMatrixWalls.update(delta, -1, -1, null);
        for (int c = 0; c < cols; c++) {
            for (int r = 0; r < rows; r++) {
                cells[c][r].update(delta);
            }
        }
        if (!deathSequenceActive) {
            return;
        }

        deathSequenceTimer += delta;
        float waveRadius = deathSequenceTimer * 11.0f;
        float pulseRadius = (deathSequenceTimer * 7.5f) % 10f;

        for (int c = 0; c < cols; c++) {
            for (int r = 0; r < rows; r++) {
                float dc = c - deathOriginCol;
                float dr = r - deathOriginRow;
                float dist = (float) Math.sqrt(dc * dc + dr * dr);

                if (dist <= waveRadius - 2.2f) {
                    float ringDelta = Math.abs((dist % 10f) - pulseRadius);
                    if (ringDelta < 0.9f) {
                        cells[c][r].setCurrentType(GridType.PINK);
                    } else {
                        cells[c][r].setCurrentType(GridType.RED);
                    }
                } else if (dist <= waveRadius - 1.0f) {
                    cells[c][r].setCurrentType(GridType.PINK);
                } else if (dist <= waveRadius) {
                    cells[c][r].setCurrentType(GridType.LIGHT_PINK);
                }
            }
        }
    }

    @Override
    public void onBeat(int beatIndex) {
        if (!patternSteppingEnabled) {
            return;
        }
        currentPatternFrame = (currentPatternFrame + 1) % getTotalFramesForCurrentRound();
        patternFrameElapsed = 0f;
        stepFallingRedAttacksOnBeat();
        applyActiveRedSweep();
    }

    private float computeContinuousPatternFrame() {
        float secondsPerStep = GameManager.getInstance().getBeatTracker().getSecondsPerStep();
        float subProgress = secondsPerStep > 0f
            ? MathUtils.clamp(patternFrameElapsed / secondsPerStep, 0f, 0.999f)
            : 0f;
        return currentPatternFrame + subProgress;
    }

    private int getTotalFramesForCurrentRound() {
        if (currentRound == 1) {
            return LEVEL1_TOTAL_FRAMES;
        } else if (currentRound == 2) {
            return LEVEL2_TOTAL_FRAMES;
        } else if (currentRound == 3) {
            return LEVEL3_TOTAL_FRAMES;
        }
        return LEVEL4_TOTAL_FRAMES;
    }

    private void stepFallingRedAttacksOnBeat() {
        Iterator<FallingRedAttack> it = fallingRedAttacks.iterator();
        while (it.hasNext()) {
            FallingRedAttack attack = it.next();
            attack.headPos -= 1f;
            if (attack.headPos + attack.trailLength < 0f) {
                it.remove();
            }
        }

        Iterator<BossWaterRipple> rippleIt = bossWaterRipples.iterator();
        while (rippleIt.hasNext()) {
            BossWaterRipple ripple = rippleIt.next();
            ripple.ageFrames++;
            if (ripple.ageFrames > 14) {
                rippleIt.remove();
            }
        }
    }

    private void stepRedSweepOnBeat() {
        if (verticalSweepTurn) {
            sweepStep++;
            if (sweepStep > cols - 1) {
                verticalSweepTurn = false;
                sweepStep = (cols - 1) + (rows - 1);
            }
        } else {
            sweepStep--;
            if (sweepStep < 0) {
                verticalSweepTurn = true;
                sweepStep = -(rows - 1);
            }
        }
    }

    private void applyActiveRedSweep() {
        for (int c = 0; c < cols; c++) {
            for (int r = 0; r < rows; r++) {
                GridCell cell = cells[c][r];
                if (isProtectedFloorTile(cell.getBaseType())) {
                    cell.revertToBaseType();
                    continue;
                }

                GridType hazardType = evaluatePatternCell(c, r);
                if (hazardType != null) {
                    cell.setCurrentType(hazardType);
                } else {
                    cell.revertToBaseType();
                }
            }
        }

        for (int i = 0; i < fallingRedAttacks.size(); i++) {
            FallingRedAttack attack = fallingRedAttacks.get(i);
            int minTile = (int) Math.floor(attack.headPos);
            int maxTile = minTile + attack.trailLength - 1;

            for (int pos = minTile; pos <= maxTile; pos++) {
                int c = attack.fromLeftWall ? attack.laneIndex : pos;
                int r = attack.fromLeftWall ? pos : attack.laneIndex;
                if (c < 0 || c >= cols || r < 0 || r >= rows) continue;

                GridCell cell = cells[c][r];
                if (isSafeZone(cell.getBaseType()) || cell.getBaseType() == GridType.DIAMOND) {
                    continue;
                }
                cell.setCurrentType(GridType.RED);
            }
        }
    }

    private GridType evaluatePatternCell(int c, int r) {
        if (currentRound == 1) {
            return evaluateLevel1SweepsAndX(c, r, currentPatternFrame);
        }
        if (currentRound == 2) {
            return evaluateLevel2SpiralThump(c, r, currentPatternFrame);
        }
        if (currentRound == 3) {
            return evaluateLevel3CircleIntoRings(c, r, currentPatternFrame);
        }
        if (currentRound == 4) {
            return evaluateLevel4RippleDrops(c, r, currentPatternFrame);
        }
        // Level 5 (Boss): combine wall ship attacks with Boss-triggered Level 3 water droplet ripples
        return evaluateBossWaterRipples(c, r);
    }

    private GridType evaluateBossWaterRipples(int c, int r) {
        if (bossWaterRipples.isEmpty()) {
            return null;
        }
        float halfExtent = Math.max((cols - 1) * 0.5f, (rows - 1) * 0.5f);
        GridType result = null;
        for (int i = 0; i < bossWaterRipples.size(); i++) {
            BossWaterRipple ripple = bossWaterRipples.get(i);
            float dc = c - ripple.originCol;
            float dr = r - ripple.originRow;
            float dn = (float) Math.sqrt(dc * dc + dr * dr) / halfExtent;
            int age = ripple.ageFrames;

            if (age < 0) {
                if (dn <= 0.165f && result == null) {
                    result = GridType.LIGHT_PINK;
                }
            } else if (age == 0) {
                if (dn <= 0.165f) {
                    return GridType.RED;
                }
            } else if (age == 1) {
                if (dn <= 0.30f) {
                    return GridType.RED;
                }
            } else if (age <= 12) {
                float centerRadius = LEVEL3_RING_BASE_RADIUS + LEVEL3_RING_RADIUS_STEP * age;
                if (Math.abs(dn - centerRadius) <= 0.085f) {
                    return GridType.RED;
                }
            }
        }
        return result;
    }

    /**
     * Level 1: 40 frames (100 ms each, 120 BPM, 5 frames/beat), matching the 8x5 sheet:
     * - Frames 0..1: light pink -> deeper pink dot at right corner (cols - 1, 0)
     * - Frames 2..13: 1-tile-wide red line sweeps right-to-left (c - r from +(cols-1) to -(rows-1))
     * - Frame 14: rest
     * - Frames 15..16: light pink -> deeper pink dot at top corner (cols - 1, rows - 1)
     * - Frames 17..28: 1-tile-wide red line sweeps top-to-bottom (c + r from (cols+rows-2) to 0)
     * - Frame 29: rest
     * - Frames 30..31: light pink X flash
     * - Frame 32: off
     * - Frames 33..34: deeper pink X flash
     * - Frames 35..37: solid red X lands on beat frame 35 for 3 frames
     * - Frames 38..39: rest before looping
     */
    private GridType evaluateLevel1SweepsAndX(int c, int r, int frame) {
        // Right-to-left sweep telegraph & sweep (frames 0..14)
        if (frame == 0) {
            return (c == cols - 1 && r == 0) ? GridType.LIGHT_PINK : null;
        }
        if (frame == 1) {
            return (c == cols - 1 && r == 0) ? GridType.PINK : null;
        }
        if (frame >= 2 && frame <= 13) {
            float progress = (frame - 2) / 11f;
            float maxDiag = cols - 1;
            float minDiag = -(rows - 1);
            int targetDiag = Math.round(maxDiag + (minDiag - maxDiag) * progress);
            return ((c - r) == targetDiag) ? GridType.RED : null;
        }
        if (frame == 14) {
            return null;
        }

        // Top-to-bottom sweep telegraph & sweep (frames 15..29)
        if (frame == 15) {
            return (c == cols - 1 && r == rows - 1) ? GridType.LIGHT_PINK : null;
        }
        if (frame == 16) {
            return (c == cols - 1 && r == rows - 1) ? GridType.PINK : null;
        }
        if (frame >= 17 && frame <= 28) {
            float progress = (frame - 17) / 11f;
            float maxSum = (cols - 1) + (rows - 1);
            int targetSum = Math.round(maxSum * (1f - progress));
            return ((c + r) == targetSum) ? GridType.RED : null;
        }
        if (frame == 29) {
            return null;
        }

        // X warning & strike (frames 30..39)
        int centerC = cols / 2;
        int centerR = rows / 2;
        boolean onX = (Math.abs(c - centerC) <= 1 || Math.abs(r - centerR) <= 1);
        if (!onX) {
            return null;
        }

        if (frame == 30 || frame == 31) {
            return GridType.LIGHT_PINK;
        }
        if (frame == 32) {
            return null;
        }
        if (frame == 33 || frame == 34) {
            return GridType.PINK;
        }
        if (frame >= 35 && frame <= 37) {
            return GridType.RED;
        }
        return null;
    }

    /**
     * Level 2: Spiral thump (20 frames, 120 BPM, 5 frames/beat).
     * Two spiral arms rotate around the central teal 2x2 hub, thumping thick on
     * frames 0, 5, 10, 15 and thinning before the next beat. Pink marks cells
     * about to thicken on the upcoming beat frame.
     */
    private GridType evaluateLevel2SpiralThump(int c, int r, int frame) {
        int beatPhase = frame % LEVEL2_FRAMES_PER_THUMP;
        float currentWidth = LEVEL2_ARM_HALF_WIDTHS[beatPhase];

        if (isSpiralArmCell(c, r, frame, currentWidth)) {
            return GridType.RED;
        }

        // Frame right before a beat hit (4, 9, 14, 19): mark upcoming thick cells pink
        if (beatPhase == LEVEL2_FRAMES_PER_THUMP - 1) {
            int nextFrame = (frame + 1) % LEVEL2_TOTAL_FRAMES;
            if (isSpiralArmCell(c, r, nextFrame, LEVEL2_ARM_HALF_WIDTHS[0])) {
                return GridType.PINK;
            }
        }
        return null;
    }

    private boolean isSpiralArmCell(int c, int r, int frame, float armHalfWidth) {
        // Center of the 3x3 green safe zone at (cols/2 - 1 .. cols/2 + 1, rows/2 - 1 .. rows/2 + 1)
        float hubCenterC = (cols - 1) * 0.5f;
        float hubCenterR = (rows - 1) * 0.5f;
        float dc = c - hubCenterC;
        float dr = r - hubCenterR;
        float dist = (float) Math.sqrt(dc * dc + dr * dr);
        if (dist < 1.6f) {
            return false;
        }

        float baseAngle = (frame / (float) LEVEL2_TOTAL_FRAMES) * MathUtils.PI;
        float cellAngle = MathUtils.atan2(dr, dc);
        float targetAngle = baseAngle + LEVEL2_SPIRAL_TWIST * dist;

        float diff = (cellAngle - targetAngle) % MathUtils.PI;
        if (diff < 0f) {
            diff += MathUtils.PI;
        }
        float armAngleDiff = Math.min(diff, MathUtils.PI - diff);
        return (dist * armAngleDiff) <= armHalfWidth;
    }

    /**
     * Level 3: Circle into rings (32 frames, 120 BPM).
     * Four concentric rings spawn in the center on frames 0, 8, 16, 24:
     * - Age 0: solid center diamond
     * - Age 1: expanded solid center circle
     * - Ages 2..12: hollow ring expanding outward until clearing the corners
     * The first ring (spawned on frame 0) is thicker than the following three rings.
     * The center flickers light pink one frame before each new ring (frames 7, 15, 23, 31).
     */
    private GridType evaluateLevel3CircleIntoRings(int c, int r, int frame) {
        float centerC = (cols - 1) * 0.5f;
        float centerR = (rows - 1) * 0.5f;
        float halfExtent = Math.max(centerC, centerR);
        float dc = c - centerC;
        float dr = r - centerR;
        float dn = (float) Math.sqrt(dc * dc + dr * dr) / halfExtent;

        // Check all 4 rings in the 32-frame loop (spawned at 0, 8, 16, 24)
        for (int ringIdx = 0; ringIdx < 4; ringIdx++) {
            int spawnFrame = ringIdx * LEVEL3_RING_INTERVAL;
            int age = (frame - spawnFrame + LEVEL3_TOTAL_FRAMES) % LEVEL3_TOTAL_FRAMES;
            boolean isFirstRing = (ringIdx == 0);

            if (age == 0) {
                if (dn <= 0.165f) {
                    return GridType.RED;
                }
            } else if (age == 1) {
                if (dn <= 0.30f) {
                    return GridType.RED;
                }
            } else if (age <= 12) {
                float centerRadius = LEVEL3_RING_BASE_RADIUS + LEVEL3_RING_RADIUS_STEP * age;
                float halfThickness = isFirstRing ? 0.095f : 0.052f;
                if (Math.abs(dn - centerRadius) <= halfThickness) {
                    return GridType.RED;
                }
            }
        }

        // Center flickers light pink on the frame right before each new circle (7, 15, 23, 31)
        if (frame % LEVEL3_RING_INTERVAL == LEVEL3_RING_INTERVAL - 1) {
            if (dn <= 0.165f) {
                return GridType.LIGHT_PINK;
            }
        }

        return null;
    }

    /**
     * Level 4: Predictable clockwise ripple drops (40 frames, 5 drops every 8 frames):
     * Center -> Top -> Right -> Bottom -> Left.
     * Next drop is marked early (6..3 frames ahead: light pink, 2..1 frames ahead: pink).
     */
    private GridType evaluateLevel4RippleDrops(int c, int r, int frame) {
        for (int i = 0; i < LEVEL4_STONE_FRAMES.length; i++) {
            int landingFrame = LEVEL4_STONE_FRAMES[i];
            int sx = LEVEL4_STONE_POSITIONS[i][0];
            int sy = LEVEL4_STONE_POSITIONS[i][1];
            int dist = Math.max(Math.abs(c - sx), Math.abs(r - sy));
            int age = (frame - landingFrame + LEVEL4_TOTAL_FRAMES) % LEVEL4_TOTAL_FRAMES;

            if (age == 0) {
                if (dist <= (i == 0 ? 0 : 1)) {
                    return GridType.RED;
                }
            } else if (age <= 12) {
                int targetDist = Math.round(age * 1.5f);
                if (targetDist <= LEVEL4_MAX_DISTS[i] && dist == targetDist) {
                    return GridType.RED;
                }
            }
        }

        for (int i = 0; i < LEVEL4_STONE_FRAMES.length; i++) {
            int landingFrame = LEVEL4_STONE_FRAMES[i];
            int sx = LEVEL4_STONE_POSITIONS[i][0];
            int sy = LEVEL4_STONE_POSITIONS[i][1];
            if (c == sx && r == sy) {
                int framesUntilDrop = (landingFrame - frame + LEVEL4_TOTAL_FRAMES) % LEVEL4_TOTAL_FRAMES;
                if (framesUntilDrop == 1 || framesUntilDrop == 2) {
                    return GridType.PINK;
                }
                if (framesUntilDrop >= 3 && framesUntilDrop <= 6) {
                    return GridType.LIGHT_PINK;
                }
            }
        }

        return null;
    }

    public void clampToIsometricStage(Entity entity) {
        float relX = entity.getCenterX() - originX;
        float relY = (entity.getY() + 4f) - originY;

        float colF = (relY / halfH + relX / halfW) * 0.5f;
        float rowF = (relY / halfH - relX / halfW) * 0.5f;

        float margin = Math.max(0.35f, (entity.getWidth() / TILE_WIDTH) * 0.48f);
        float clampedCol = MathUtils.clamp(colF, margin, cols - 1f - margin);
        float clampedRow = MathUtils.clamp(rowF, margin, rows - 1f - margin);

        if (clampedCol != colF || clampedRow != rowF) {
            float newRelX = (clampedCol - clampedRow) * halfW;
            float newRelY = (clampedCol + clampedRow) * halfH;
            float newCenterX = originX + newRelX;
            float newFeetY = originY + newRelY;
            entity.setPosition(newCenterX - entity.getWidth() * 0.5f, newFeetY - 4f);
        }
    }

    public GridCell getCellAt(float worldX, float worldY) {
        float relX = worldX - originX;
        float relY = worldY - originY;
        float colF = (relY / halfH + relX / halfW) * 0.5f;
        float rowF = (relY / halfH - relX / halfW) * 0.5f;
        int c = (int) Math.floor(colF + 0.5f);
        int r = (int) Math.floor(rowF + 0.5f);
        if (c < 0 || c >= cols || r < 0 || r >= rows) {
            return null;
        }
        return cells[c][r];
    }

    public void render(ShapeRenderer shapeRenderer) {
        dotMatrixWalls.render(shapeRenderer);

        shapeRenderer.setColor(0.085f, 0.095f, 0.145f, 1f);
        {
            float wbx = originX + (0 - rows) * halfW;
            float wby = originY + (0 + rows) * halfH;
            shapeRenderer.triangle(wbx - halfW, wby, wbx, wby - halfH, wbx, wby - halfH - PLATFORM_DEPTH);
            shapeRenderer.triangle(wbx - halfW, wby, wbx, wby - halfH - PLATFORM_DEPTH, wbx - halfW, wby - PLATFORM_DEPTH);
        }
        for (int r = 0; r < rows; r++) {
            GridCell cell = cells[0][r];
            float cx = cell.getIsoX();
            float cy = cell.getIsoY();
            shapeRenderer.triangle(cx - halfW, cy, cx, cy - halfH, cx, cy - halfH - PLATFORM_DEPTH);
            shapeRenderer.triangle(cx - halfW, cy, cx, cy - halfH - PLATFORM_DEPTH, cx - halfW, cy - PLATFORM_DEPTH);
        }

        shapeRenderer.setColor(0.115f, 0.125f, 0.185f, 1f);
        {
            float wbx = originX + (cols - 0) * halfW;
            float wby = originY + (cols + 0) * halfH;
            shapeRenderer.triangle(wbx, wby - halfH, wbx + halfW, wby, wbx + halfW, wby - PLATFORM_DEPTH);
            shapeRenderer.triangle(wbx, wby - halfH, wbx + halfW, wby - PLATFORM_DEPTH, wbx, wby - halfH - PLATFORM_DEPTH);
        }
        for (int c = 0; c < cols; c++) {
            GridCell cell = cells[c][0];
            float cx = cell.getIsoX();
            float cy = cell.getIsoY();
            shapeRenderer.triangle(cx, cy - halfH, cx + halfW, cy, cx + halfW, cy - PLATFORM_DEPTH);
            shapeRenderer.triangle(cx, cy - halfH, cx + halfW, cy - PLATFORM_DEPTH, cx, cy - halfH - PLATFORM_DEPTH);
        }

        // Solid dark base diamond underneath all cells so the background never bleeds through tile gaps
        float floorBottomX = originX;
        float floorBottomY = originY - halfH;
        float floorRightX = originX + cols * halfW;
        float floorRightY = originY + (cols - 1) * halfH;
        float floorTopX = originX + (cols - rows) * halfW;
        float floorTopY = originY + (cols + rows - 1) * halfH;
        float floorLeftX = originX - rows * halfW;
        float floorLeftY = originY + (rows - 1) * halfH;
        shapeRenderer.setColor(0.06f, 0.07f, 0.11f, 1f);
        shapeRenderer.triangle(floorBottomX, floorBottomY, floorRightX, floorRightY, floorTopX, floorTopY);
        shapeRenderer.triangle(floorBottomX, floorBottomY, floorTopX, floorTopY, floorLeftX, floorLeftY);

        for (int sum = (cols - 1) + (rows - 1); sum >= 0; sum--) {
            for (int c = 0; c < cols; c++) {
                int r = sum - c;
                if (r >= 0 && r < rows) {
                    cells[c][r].render(shapeRenderer);
                }
            }
        }

        if (currentRound == 1 && cells[1][1].isRevealed()) {
            renderCornerPadWhiteOutline(shapeRenderer, 1, 1);
            renderCornerPadWhiteOutline(shapeRenderer, cols - 3, 1);
            renderCornerPadWhiteOutline(shapeRenderer, 1, rows - 3);
            renderCornerPadWhiteOutline(shapeRenderer, cols - 3, rows - 3);
        }

        if (stageFlashTimer > 0f) {
            float alpha = MathUtils.clamp(stageFlashTimer / Math.max(0.05f, stageFlashDuration), 0f, 1f);
            float thick = 3.2f + alpha * 4.8f;
            int borderPhase = (int) (stageFlashTimer * 14f) % 4;
            float r1 = (borderPhase == 0) ? 0.08f : (borderPhase == 1 ? 1.0f : (borderPhase == 2 ? 0.64f : 1.0f));
            float g1 = (borderPhase == 0) ? 0.96f : (borderPhase == 1 ? 0.16f : (borderPhase == 2 ? 0.20f : 0.86f));
            float b1 = (borderPhase == 0) ? 1.0f  : (borderPhase == 1 ? 0.82f : (borderPhase == 2 ? 1.0f  : 0.24f));

            shapeRenderer.setColor(r1, g1, b1, alpha * 0.90f);
            shapeRenderer.rectLine(floorBottomX, floorBottomY, floorRightX, floorRightY, thick);
            shapeRenderer.rectLine(floorRightX, floorRightY, floorTopX, floorTopY, thick);
            shapeRenderer.rectLine(floorTopX, floorTopY, floorLeftX, floorLeftY, thick);
            shapeRenderer.rectLine(floorLeftX, floorLeftY, floorBottomX, floorBottomY, thick);

            shapeRenderer.setColor(1.0f - r1 * 0.5f, 0.22f, 0.92f, alpha * 0.48f);
            shapeRenderer.rectLine(floorBottomX, floorBottomY, floorRightX, floorRightY, thick * 2.1f);
            shapeRenderer.rectLine(floorRightX, floorRightY, floorTopX, floorTopY, thick * 2.1f);
            shapeRenderer.rectLine(floorTopX, floorTopY, floorLeftX, floorLeftY, thick * 2.1f);
            shapeRenderer.rectLine(floorLeftX, floorLeftY, floorBottomX, floorBottomY, thick * 2.1f);
        }

        for (int i = 0; i < fallingRedAttacks.size(); i++) {
            FallingRedAttack attack = fallingRedAttacks.get(i);
            int headIdx = (int) Math.floor(attack.headPos);
            int c = attack.fromLeftWall ? attack.laneIndex : headIdx;
            int r = attack.fromLeftWall ? headIdx : attack.laneIndex;
            if (c < 0 || c >= cols || r < 0 || r >= rows) continue;

            GridCell cell = cells[c][r];
            if (isSafeZone(cell.getBaseType()) || cell.getBaseType() == GridType.DIAMOND) continue;

            float cx = cell.getIsoX();
            float cy = cell.getIsoY();
            float fhW = halfW * 0.72f;
            float fhH = halfH * 0.72f;

            shapeRenderer.setColor(1.0f, 0.25f, 0.12f, 0.55f);
            shapeRenderer.triangle(cx, cy + fhH, cx - fhW, cy, cx + fhW, cy);
            shapeRenderer.triangle(cx, cy - fhH, cx - fhW, cy, cx + fhW, cy);

            float coreW = halfW * 0.36f;
            float coreH = halfH * 0.36f;
            shapeRenderer.setColor(1.0f, 0.85f, 0.55f, 0.92f);
            shapeRenderer.triangle(cx, cy + coreH, cx - coreW, cy, cx + coreW, cy);
            shapeRenderer.triangle(cx, cy - coreH, cx - coreW, cy, cx + coreW, cy);
        }
        tealLifeTileSpawner.renderParticles(shapeRenderer);
    }

    private void renderCornerPadWhiteOutline(ShapeRenderer sr, int startCol, int startRow) {
        if (startCol < 0 || startCol + 1 >= cols || startRow < 0 || startRow + 1 >= rows) {
            return;
        }
        float bottomX = cells[startCol][startRow].getIsoX();
        float bottomY = cells[startCol][startRow].getIsoY() - halfH;
        float rightX = cells[startCol + 1][startRow].getIsoX() + halfW;
        float rightY = cells[startCol + 1][startRow].getIsoY();
        float topX = cells[startCol + 1][startRow + 1].getIsoX();
        float topY = cells[startCol + 1][startRow + 1].getIsoY() + halfH;
        float leftX = cells[startCol][startRow + 1].getIsoX() - halfW;
        float leftY = cells[startCol][startRow + 1].getIsoY();

        sr.setColor(1f, 1f, 1f, 0.95f);
        sr.rectLine(bottomX, bottomY, rightX, rightY, 2.0f);
        sr.rectLine(rightX, rightY, topX, topY, 2.0f);
        sr.rectLine(topX, topY, leftX, leftY, 2.0f);
        sr.rectLine(leftX, leftY, bottomX, bottomY, 2.0f);
    }

    public DotMatrixWalls getDotMatrixWalls() {
        return dotMatrixWalls;
    }

    public int getCols() {
        return cols;
    }

    public int getRows() {
        return rows;
    }

    public float getOriginX() {
        return originX;
    }

    public float getOriginY() {
        return originY;
    }

    public int getCurrentRound() {
        return currentRound;
    }

    public String getCurrentPatternName() {
        return currentPatternName;
    }

    public float getArenaWidth() {
        return arenaWidth;
    }

    public float getArenaHeight() {
        return arenaHeight;
    }
}
