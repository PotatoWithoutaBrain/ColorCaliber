package com.colorcaliber.backend.service;

import com.colorcaliber.backend.dto.ScoreRequest;
import com.colorcaliber.backend.model.Player;
import com.colorcaliber.backend.model.Score;
import com.colorcaliber.backend.model.Weapon;
import com.colorcaliber.backend.repository.PlayerRepository;
import com.colorcaliber.backend.repository.ScoreRepository;
import com.colorcaliber.backend.repository.WeaponRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class ScoreService {

    private final ScoreRepository scoreRepository;
    private final PlayerRepository playerRepository;
    private final WeaponRepository weaponRepository;

    public ScoreService(ScoreRepository scoreRepository,
                        PlayerRepository playerRepository,
                        WeaponRepository weaponRepository) {
        this.scoreRepository = scoreRepository;
        this.playerRepository = playerRepository;
        this.weaponRepository = weaponRepository;
    }

    @Transactional
    public Score submitScore(ScoreRequest request) {
        if (request.playerId() == null) {
            throw new IllegalArgumentException("playerId is required");
        }

        Player player = playerRepository.findById(request.playerId())
                .orElseThrow(() -> new IllegalArgumentException("Player not found: " + request.playerId()));

        String code = (request.weaponCode() == null || request.weaponCode().isBlank())
                ? "SIMPLE"
                : request.weaponCode().trim();

        Weapon weapon = weaponRepository.findByCodeIgnoreCase(code)
                .orElseThrow(() -> new IllegalArgumentException("Weapon not found: " + code));

        Score score = new Score();
        score.setPlayer(player);
        score.setWeapon(weapon);
        score.setWeaponLevel(Math.max(1, request.weaponLevel()));
        score.setScore(Math.max(0, request.score()));
        score.setCompletionTime(Math.max(0.0, request.completionTime()));
        score.setRoundsCleared(Math.max(0, request.roundsCleared()));
        score.setDiamondsCollected(Math.max(0, request.diamondsCollected()));
        score.setBlueGridPoints(Math.max(0, request.blueGridPoints()));
        score.setVictory(request.victory());

        Score savedScore = scoreRepository.save(score);

        player.setTotalGames(player.getTotalGames() + 1);
        if (score.getScore() > player.getHighScore()) {
            player.setHighScore(score.getScore());
        }
        if (score.isVictory()) {
            player.setTotalVictories(player.getTotalVictories() + 1);
            if (player.getBestCompletionTime() == null || score.getCompletionTime() < player.getBestCompletionTime()) {
                player.setBestCompletionTime(score.getCompletionTime());
            }
        }
        playerRepository.save(player);

        return savedScore;
    }

    public List<Score> getAllScores() {
        return scoreRepository.findAll();
    }

    public List<Score> getScoresByPlayer(UUID playerId) {
        return scoreRepository.findByPlayerIdOrderByPlayedAtDesc(playerId);
    }

    public List<Score> getTopScores() {
        return scoreRepository.findTop10ByOrderByScoreDesc();
    }

    public List<Score> getFastestVictories() {
        return scoreRepository.findTop10ByVictoryTrueOrderByCompletionTimeAsc();
    }

    public List<Score> getScoresByWeapon(String weaponCode) {
        return scoreRepository.findByWeaponCodeIgnoreCaseOrderByScoreDesc(weaponCode);
    }
}
