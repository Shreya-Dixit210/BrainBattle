package model;

public class Player {

    private final String playerId;
    private final String username;

    private int score;
    private int attempts;
    private int roundAttempts;
    private boolean connected;

    public Player(String playerId, String username) {
        this.playerId = playerId;
        this.username = username;
        this.score = 0;
        this.attempts = 0;
        this.roundAttempts = 0;
        this.connected = true;
    }

    public String getPlayerId() { return playerId; }
    public String getUsername() { return username; }

    public synchronized int getScore() { return score; }
    public synchronized int getAttempts() { return attempts; }
    public synchronized int getRoundAttempts() { return roundAttempts; }
    public synchronized boolean isConnected() { return connected; }

    public synchronized void addScore(int points) {
        if (points > 0) score += points;
    }

    public synchronized void incrementAttempts() {
        attempts++;
        roundAttempts++;
    }

    public synchronized void resetRoundAttempts() {
        roundAttempts = 0;
    }

    public synchronized void setConnected(boolean connected) {
        this.connected = connected;
    }

    public synchronized void resetScore() {
        score = 0;
        attempts = 0;
        roundAttempts = 0;
    }
}
