package com.colorcaliber.backend.controller;

import com.colorcaliber.backend.dto.PlayerRequest;
import com.colorcaliber.backend.model.Player;
import com.colorcaliber.backend.service.PlayerService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/players")
@CrossOrigin(origins = "*")
public class PlayerController {

    private final PlayerService playerService;

    public PlayerController(PlayerService playerService) {
        this.playerService = playerService;
    }

    @PostMapping
    public ResponseEntity<Player> createOrGetPlayer(@RequestBody PlayerRequest request) {
        Player player = playerService.createOrGetPlayer(request.username());
        return ResponseEntity.status(HttpStatus.CREATED).body(player);
    }

    @GetMapping
    public List<Player> getAllPlayers() {
        return playerService.getAllPlayers();
    }

    @GetMapping("/{id}")
    public Player getPlayerById(@PathVariable UUID id) {
        return playerService.getPlayerById(id);
    }

    @GetMapping("/username/{username}")
    public Player getPlayerByUsername(@PathVariable String username) {
        return playerService.getPlayerByUsername(username);
    }

    @GetMapping("/leaderboard/high-score")
    public List<Player> getHighScoreLeaderboard() {
        return playerService.getLeaderboardByHighScore();
    }

    @GetMapping("/leaderboard/fastest")
    public List<Player> getFastestLeaderboard() {
        return playerService.getLeaderboardByFastestTime();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePlayer(@PathVariable UUID id) {
        playerService.deletePlayer(id);
        return ResponseEntity.noContent().build();
    }
}
