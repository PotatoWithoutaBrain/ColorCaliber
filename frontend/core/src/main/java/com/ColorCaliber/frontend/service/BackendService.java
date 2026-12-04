package com.ColorCaliber.frontend.service;

import com.ColorCaliber.frontend.weapon.ShotgunWeapon;
import com.ColorCaliber.frontend.weapon.SmgWeapon;
import com.ColorCaliber.frontend.weapon.Weapon;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Net;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Asynchronous HTTP client connecting the LibGDX frontend to the Spring Boot backend.
 * Uses only built-in LibGDX networking and JSON utilities (Java 8 compatible).
 */
public class BackendService {

    public static final String DEFAULT_BASE_URL = "http://localhost:8081";

    private final String baseUrl;

    public static class PlayerInfo {
        public final String id;
        public final String username;
        public final int highScore;
        public final Double bestCompletionTime;
        public final int totalGames;
        public final int totalVictories;

        public PlayerInfo(String id, String username, int highScore,
                          Double bestCompletionTime, int totalGames, int totalVictories) {
            this.id = id;
            this.username = username;
            this.highScore = highScore;
            this.bestCompletionTime = bestCompletionTime;
            this.totalGames = totalGames;
            this.totalVictories = totalVictories;
        }
    }

    public static class LeaderboardEntry {
        public final String username;
        public final String weaponName;
        public final String weaponCode;
        public final int score;
        public final double completionTime;
        public final int roundsCleared;
        public final boolean victory;

        public LeaderboardEntry(String username, String weaponName, String weaponCode,
                                int score, double completionTime, int roundsCleared, boolean victory) {
            this.username = username;
            this.weaponName = weaponName;
            this.weaponCode = weaponCode;
            this.score = score;
            this.completionTime = completionTime;
            this.roundsCleared = roundsCleared;
            this.victory = victory;
        }
    }

    public interface PlayerCallback {
        void onSuccess(PlayerInfo player);
        void onError(String message);
    }

    public interface ScoreCallback {
        void onSuccess();
        void onError(String message);
    }

    public interface LeaderboardCallback {
        void onSuccess(List<LeaderboardEntry> entries);
        void onError(String message);
    }

    public BackendService() {
        this(DEFAULT_BASE_URL);
    }

    public BackendService(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public static String resolveWeaponCode(Weapon weapon) {
        if (weapon instanceof ShotgunWeapon) {
            return "SHOTGUN";
        }
        if (weapon instanceof SmgWeapon) {
            return "SMG";
        }
        return "SIMPLE";
    }

    public void loginOrRegister(String username, final PlayerCallback callback) {
        String safeUser = escapeJson(username == null ? "" : username.trim());
        String payload = "{\"username\":\"" + safeUser + "\"}";

        Net.HttpRequest request = new Net.HttpRequest(Net.HttpMethods.POST);
        request.setUrl(baseUrl + "/api/players");
        request.setHeader("Content-Type", "application/json");
        request.setContent(payload);
        request.setTimeOut(5000);

        Gdx.net.sendHttpRequest(request, new Net.HttpResponseListener() {
            @Override
            public void handleHttpResponse(Net.HttpResponse httpResponse) {
                final int status = httpResponse.getStatus().getStatusCode();
                final String body = httpResponse.getResultAsString();
                Gdx.app.postRunnable(new Runnable() {
                    @Override
                    public void run() {
                        if (status >= 200 && status < 300) {
                            try {
                                JsonValue json = new JsonReader().parse(body);
                                Double bestTime = (json.has("bestCompletionTime") && !json.get("bestCompletionTime").isNull())
                                    ? json.getDouble("bestCompletionTime")
                                    : null;
                                PlayerInfo info = new PlayerInfo(
                                    json.getString("id", ""),
                                    json.getString("username", username),
                                    json.getInt("highScore", 0),
                                    bestTime,
                                    json.getInt("totalGames", 0),
                                    json.getInt("totalVictories", 0)
                                );
                                if (callback != null) callback.onSuccess(info);
                            } catch (Exception e) {
                                if (callback != null) callback.onError("Invalid server response");
                            }
                        } else {
                            if (callback != null) callback.onError("HTTP " + status);
                        }
                    }
                });
            }

            @Override
            public void failed(final Throwable t) {
                Gdx.app.postRunnable(new Runnable() {
                    @Override
                    public void run() {
                        if (callback != null) callback.onError("Backend offline");
                    }
                });
            }

            @Override
            public void cancelled() {
                Gdx.app.postRunnable(new Runnable() {
                    @Override
                    public void run() {
                        if (callback != null) callback.onError("Request cancelled");
                    }
                });
            }
        });
    }

    public void submitScore(String playerId, String weaponCode, int weaponLevel,
                            int score, double completionTime, int roundsCleared,
                            int diamondsCollected, int blueGridPoints, boolean victory,
                            final ScoreCallback callback) {
        if (playerId == null || playerId.trim().isEmpty()) {
            if (callback != null) callback.onError("Offline player (no ID)");
            return;
        }

        String payload = String.format(Locale.US,
            "{\"playerId\":\"%s\",\"weaponCode\":\"%s\",\"weaponLevel\":%d," +
            "\"score\":%d,\"completionTime\":%.3f,\"roundsCleared\":%d," +
            "\"diamondsCollected\":%d,\"blueGridPoints\":%d,\"victory\":%s}",
            escapeJson(playerId),
            escapeJson(weaponCode == null ? "SIMPLE" : weaponCode),
            Math.max(1, weaponLevel),
            Math.max(0, score),
            Math.max(0.0, completionTime),
            Math.max(0, roundsCleared),
            Math.max(0, diamondsCollected),
            Math.max(0, blueGridPoints),
            victory ? "true" : "false"
        );

        Net.HttpRequest request = new Net.HttpRequest(Net.HttpMethods.POST);
        request.setUrl(baseUrl + "/api/scores");
        request.setHeader("Content-Type", "application/json");
        request.setContent(payload);
        request.setTimeOut(5000);

        Gdx.net.sendHttpRequest(request, new Net.HttpResponseListener() {
            @Override
            public void handleHttpResponse(Net.HttpResponse httpResponse) {
                final int status = httpResponse.getStatus().getStatusCode();
                Gdx.app.postRunnable(new Runnable() {
                    @Override
                    public void run() {
                        if (status >= 200 && status < 300) {
                            if (callback != null) callback.onSuccess();
                        } else {
                            if (callback != null) callback.onError("Save failed (HTTP " + status + ")");
                        }
                    }
                });
            }

            @Override
            public void failed(Throwable t) {
                Gdx.app.postRunnable(new Runnable() {
                    @Override
                    public void run() {
                        if (callback != null) callback.onError("Backend offline");
                    }
                });
            }

            @Override
            public void cancelled() {
                Gdx.app.postRunnable(new Runnable() {
                    @Override
                    public void run() {
                        if (callback != null) callback.onError("Cancelled");
                    }
                });
            }
        });
    }

    public void fetchLeaderboard(boolean fastestMode, final LeaderboardCallback callback) {
        String endpoint = fastestMode
            ? "/api/scores/leaderboard/fastest"
            : "/api/scores/leaderboard/top";

        Net.HttpRequest request = new Net.HttpRequest(Net.HttpMethods.GET);
        request.setUrl(baseUrl + endpoint);
        request.setTimeOut(5000);

        Gdx.net.sendHttpRequest(request, new Net.HttpResponseListener() {
            @Override
            public void handleHttpResponse(Net.HttpResponse httpResponse) {
                final int status = httpResponse.getStatus().getStatusCode();
                final String body = httpResponse.getResultAsString();
                Gdx.app.postRunnable(new Runnable() {
                    @Override
                    public void run() {
                        if (status >= 200 && status < 300) {
                            try {
                                List<LeaderboardEntry> list = new ArrayList<LeaderboardEntry>();
                                JsonValue root = new JsonReader().parse(body);
                                if (root != null) {
                                    for (JsonValue item = root.child; item != null; item = item.next) {
                                        JsonValue playerObj = item.get("player");
                                        JsonValue weaponObj = item.get("weapon");
                                        String uname = (playerObj != null) ? playerObj.getString("username", "Unknown") : "Unknown";
                                        String wName = (weaponObj != null) ? weaponObj.getString("name", "Blaster") : "Blaster";
                                        String wCode = (weaponObj != null) ? weaponObj.getString("code", "SIMPLE") : "SIMPLE";
                                        list.add(new LeaderboardEntry(
                                            uname,
                                            wName,
                                            wCode,
                                            item.getInt("score", 0),
                                            item.getDouble("completionTime", 0.0),
                                            item.getInt("roundsCleared", 0),
                                            item.getBoolean("victory", false)
                                        ));
                                    }
                                }
                                if (callback != null) callback.onSuccess(list);
                            } catch (Exception e) {
                                if (callback != null) callback.onError("Failed to parse leaderboard");
                            }
                        } else {
                            if (callback != null) callback.onError("HTTP " + status);
                        }
                    }
                });
            }

            @Override
            public void failed(Throwable t) {
                Gdx.app.postRunnable(new Runnable() {
                    @Override
                    public void run() {
                        if (callback != null) callback.onError("Offline");
                    }
                });
            }

            @Override
            public void cancelled() {
                Gdx.app.postRunnable(new Runnable() {
                    @Override
                    public void run() {
                        if (callback != null) callback.onError("Cancelled");
                    }
                });
            }
        });
    }

    private static String escapeJson(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
