package com.colorcaliber.backend.controller;

import com.colorcaliber.backend.dto.ScoreRequest;
import com.colorcaliber.backend.model.Score;
import com.colorcaliber.backend.service.ScoreService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/scores")
@CrossOrigin(origins = "*")
public class ScoreController {

    private final ScoreService scoreService;

    public ScoreController(ScoreService scoreService) {
        this.scoreService = scoreService;
    }

    @PostMapping
    public ResponseEntity<Score> submitScore(@RequestBody ScoreRequest request) {
        Score saved = scoreService.submitScore(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @GetMapping
    public List<Score> getAllScores() {
        return scoreService.getAllScores();
    }

    @GetMapping("/player/{playerId}")
    public List<Score> getScoresByPlayer(@PathVariable UUID playerId) {
        return scoreService.getScoresByPlayer(playerId);
    }

    @GetMapping("/leaderboard/top")
    public List<Score> getTopScores() {
        return scoreService.getTopScores();
    }

    @GetMapping("/leaderboard/fastest")
    public List<Score> getFastestVictories() {
        return scoreService.getFastestVictories();
    }

    @GetMapping("/weapon/{weaponCode}")
    public List<Score> getScoresByWeapon(@PathVariable String weaponCode) {
        return scoreService.getScoresByWeapon(weaponCode);
    }
}
