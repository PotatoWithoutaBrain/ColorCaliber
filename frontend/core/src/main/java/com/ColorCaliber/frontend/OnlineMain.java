package com.ColorCaliber.frontend;

import com.ColorCaliber.frontend.manager.GameManager;
import com.ColorCaliber.frontend.service.BackendService;
import com.ColorCaliber.frontend.state.GameOverState;
import com.ColorCaliber.frontend.state.GameState;
import com.ColorCaliber.frontend.state.MenuState;
import com.ColorCaliber.frontend.state.OnlineResultState;
import com.ColorCaliber.frontend.state.VictoryState;

/**
 * Online-enabled extension of Main that integrates BackendService, MenuState,
 * and automatic score submission/leaderboard overlays without modifying Main.java or GameManager.java.
 */
public class OnlineMain extends Main {

    private BackendService backendService;
    private String currentPlayerId;
    private String currentUsername;
    private int cloudHighScore;
    private Double cloudBestCompletionTime;

    @Override
    public void create() {
        super.create();
        this.backendService = new BackendService();
        openMenu();
    }

    public void openMenu() {
        GameManager gm = GameManager.getInstance();
        gm.getStateManager().setState(new MenuState(gm, this, backendService));
    }

    public void setActivePlayer(String playerId, String username, int highScore, Double bestCompletionTime) {
        this.currentPlayerId = playerId;
        this.currentUsername = username;
        this.cloudHighScore = highScore;
        this.cloudBestCompletionTime = bestCompletionTime;
    }

    public String getCurrentPlayerId() {
        return currentPlayerId;
    }

    public String getCurrentUsername() {
        return currentUsername;
    }

    public int getCloudHighScore() {
        return cloudHighScore;
    }

    public Double getCloudBestCompletionTime() {
        return cloudBestCompletionTime;
    }

    @Override
    public void render() {
        super.render();

        GameManager gm = GameManager.getInstance();
        GameState current = gm.getStateManager().getCurrentState();

        if (current instanceof VictoryState) {
            gm.getStateManager().setState(new OnlineResultState(gm, this, backendService, current, true));
        } else if (current instanceof GameOverState) {
            gm.getStateManager().setState(new OnlineResultState(gm, this, backendService, current, false));
        }
    }
}
