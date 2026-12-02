package com.colorcaliber.backend.service;

import com.colorcaliber.backend.model.Player;
import com.colorcaliber.backend.repository.PlayerRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class PlayerService {

    private final PlayerRepository playerRepository;

    public PlayerService(PlayerRepository playerRepository) {
        this.playerRepository = playerRepository;
    }

    public Player createOrGetPlayer(String username) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username cannot be empty");
        }
        String trimmed = username.trim();
        return playerRepository.findByUsernameIgnoreCase(trimmed)
                .orElseGet(() -> playerRepository.save(new Player(trimmed)));
    }

    public List<Player> getAllPlayers() {
        return playerRepository.findAll();
    }

    public Player getPlayerById(UUID id) {
        return playerRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Player not found: " + id));
    }

    public Player getPlayerByUsername(String username) {
        return playerRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new IllegalArgumentException("Player not found: " + username));
    }

    public List<Player> getLeaderboardByHighScore() {
        return playerRepository.findTop10ByOrderByHighScoreDesc();
    }

    public List<Player> getLeaderboardByFastestTime() {
        return playerRepository.findTop10ByBestCompletionTimeIsNotNullOrderByBestCompletionTimeAsc();
    }

    public void deletePlayer(UUID id) {
        if (!playerRepository.existsById(id)) {
            throw new IllegalArgumentException("Player not found: " + id);
        }
        playerRepository.deleteById(id);
    }
}
