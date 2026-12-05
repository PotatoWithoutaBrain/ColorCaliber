package com.ColorCaliber.frontend.state.pacing;

import java.util.List;

/**
 * Concrete {@link IntroCueCommand} that spawns one or more enemies via
 * aerial synthwave drop-in onto their target isometric tiles.
 */
public class SpawnEnemyDropCommand implements IntroCueCommand {

    private final List<EnemySpawnSpec> specs;
    private final float dropDurationSeconds;

    public SpawnEnemyDropCommand(List<EnemySpawnSpec> specs, float dropDurationSeconds) {
        this.specs = specs;
        this.dropDurationSeconds = dropDurationSeconds;
    }

    @Override
    public void execute(LevelPacingController context) {
        if (specs == null || specs.isEmpty()) {
            return;
        }
        for (int i = 0; i < specs.size(); i++) {
            context.spawnEnemyWithSynthwaveDrop(specs.get(i), dropDurationSeconds);
        }
    }
}
