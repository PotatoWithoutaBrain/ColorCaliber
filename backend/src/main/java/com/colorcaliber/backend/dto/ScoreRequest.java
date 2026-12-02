package com.colorcaliber.backend.dto;

import java.util.UUID;

public record ScoreRequest(
        UUID playerId,
        String weaponCode,
        int weaponLevel,
        int score,
        double completionTime,
        int roundsCleared,
        int diamondsCollected,
        int blueGridPoints,
        boolean victory
) {
}
