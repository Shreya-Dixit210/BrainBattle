package model;

import java.io.Serializable;

public class MatchRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int roundNumber;
    private final String dateTime;
    private final String winnerName;
    private final String winnerId;
    private final int correctNumber;
    private final int winningAttempts;
    private final boolean timedOut;

    // Added for local Solo history. Older serialized multiplayer records remain compatible.
    private final String gameMode;

    public MatchRecord(int roundNumber, String dateTime, String winnerName,
                       String winnerId, int correctNumber,
                       int winningAttempts, boolean timedOut) {
        this(roundNumber, dateTime, winnerName, winnerId, correctNumber,
                winningAttempts, timedOut, "MULTIPLAYER");
    }

    public MatchRecord(int roundNumber, String dateTime, String winnerName,
                       String winnerId, int correctNumber,
                       int winningAttempts, boolean timedOut, String gameMode) {
        this.roundNumber = roundNumber;
        this.dateTime = dateTime;
        this.winnerName = winnerName;
        this.winnerId = winnerId;
        this.correctNumber = correctNumber;
        this.winningAttempts = winningAttempts;
        this.timedOut = timedOut;
        this.gameMode = gameMode == null ? "MULTIPLAYER" : gameMode;
    }

    public int getRoundNumber() { return roundNumber; }

    public String toDisplayString() {
        boolean solo = "SOLO".equalsIgnoreCase(gameMode);
        String roundLabel = (solo ? "Solo Round " : "Round ") + roundNumber;

        if (timedOut) {
            return roundLabel + " | " + dateTime
                    + "\nNo winner | Number: " + correctNumber;
        }

        return roundLabel + " | " + dateTime
                + "\nWinner: " + winnerName + " [" + winnerId + "]"
                + " | Number: " + correctNumber
                + " | Winning Guesses: " + winningAttempts;
    }

    public String toProtocolLine() {
        return roundNumber + "~" + ClientSafe.encode(dateTime)
                + "~" + ClientSafe.encode(winnerName)
                + "~" + ClientSafe.encode(winnerId)
                + "~" + correctNumber + "~" + winningAttempts
                + "~" + (timedOut ? "1" : "0");
    }

    // Kept local to this model so it does not depend on a network class.
    private static class ClientSafe {
        private static String encode(String value) {
            return java.util.Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }
    }
}
