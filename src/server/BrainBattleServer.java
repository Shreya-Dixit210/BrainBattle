package server;

import model.MatchRecord;
import model.Player;
import model.BrainBattleStorage;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class BrainBattleServer {

    private static final int PORT = 5000;
    private static final int ROUND_DURATION = 60;
    private static final Path HISTORY_FILE = BrainBattleStorage.getMultiplayerHistoryFile();

    private final Map<String, Player> players = new ConcurrentHashMap<>();
    private final Map<String, ClientHandler> clients = new ConcurrentHashMap<>();
    private final AtomicInteger playerCounter = new AtomicInteger(100);

    private final ScheduledExecutorService scheduler =
            Executors.newSingleThreadScheduledExecutor(task -> {
                Thread thread = new Thread(task, "BrainBattle-RoundTimer");
                // The embedded server runs in a daemon thread; its timer must not
                // keep the desktop application alive after the window is closed.
                thread.setDaemon(true);
                return thread;
            });

    private final List<MatchRecord> matchHistory = new ArrayList<>();

    private volatile boolean roundActive = false;
    private volatile int secondsLeft = 0;
    private volatile int secretNumber;
    private volatile String roundMessage = "Waiting for the host to start the game.";
    private volatile String hostPlayerId;
    private volatile int roundNumber;

    private ScheduledFuture<?> countdownTask;

    public BrainBattleServer() {
        loadMatchHistory();
        roundNumber = matchHistory.size();
    }

    public void startServer() {
        try (ServerSocket server = new ServerSocket(PORT)) {
            System.out.println("================================");
            System.out.println("       BRAINBATTLE SERVER");
            System.out.println("================================");
            System.out.println("Server started successfully!");
            System.out.println("Port: " + PORT);
            System.out.println("Previous rounds loaded: " + matchHistory.size());
            System.out.println("Waiting for players...");

            while (!server.isClosed()) {
                Socket clientSocket = server.accept();
                ClientHandler handler = new ClientHandler(clientSocket, this);
                new Thread(handler, "BrainBattle-Client").start();
            }
        } catch (IOException e) {
            System.out.println("Server stopped: " + e.getMessage());
        } finally {
            scheduler.shutdownNow();
            saveMatchHistory();
        }
    }

    public static void main(String[] args) {
        new BrainBattleServer().startServer();
    }

    public synchronized Player registerPlayer(String username, ClientHandler handler) {
        String playerId = "P" + playerCounter.getAndIncrement();
        Player player = new Player(playerId, username);

        players.put(playerId, player);
        clients.put(playerId, handler);

        if (hostPlayerId == null || !isPlayerConnected(hostPlayerId)) {
            hostPlayerId = playerId;
        }

        System.out.println(username + " joined with ID: " + playerId);
        broadcastMessage(username + " joined BrainBattle!");
        broadcastState();
        return player;
    }

    public synchronized void removePlayer(Player player) {
        if (player == null || !player.isConnected()) return;

        String id = player.getPlayerId();
        player.setConnected(false);
        clients.remove(id);

        System.out.println(player.getUsername() + " disconnected.");

        if (id.equals(hostPlayerId)) {
            hostPlayerId = players.values().stream()
                    .filter(Player::isConnected)
                    .map(Player::getPlayerId)
                    .sorted()
                    .findFirst()
                    .orElse(null);

            if (hostPlayerId != null) {
                broadcastMessage("Host disconnected. New host: " + hostPlayerId);
            } else if (roundActive) {
                finishRound(true, null);
            }
        }

        broadcastMessage(player.getUsername() + " left the game.");
        broadcastState();
    }

    private boolean isPlayerConnected(String id) {
        Player player = players.get(id);
        return player != null && player.isConnected();
    }

    public synchronized void handleCommand(Player player, String message) {
        if (player == null || !player.isConnected()) return;

        String[] parts = message.split("\\|", 2);
        String command = parts[0];

        switch (command) {
            case "START":
                startRound(player);
                break;

            case "GUESS":
                if (parts.length == 2) {
                    try {
                        submitGuess(player, Integer.parseInt(parts[1]));
                    } catch (NumberFormatException e) {
                        sendToPlayer(player.getPlayerId(), "MESSAGE|"
                                + ClientHandler.encode("Please enter a valid number."));
                    }
                }
                break;

            case "HISTORY":
                sendHistory(player.getPlayerId());
                break;

            case "QUIT":
                // ClientHandler removes the player in its finally block.
                break;

            default:
                sendToPlayer(player.getPlayerId(), "MESSAGE|"
                        + ClientHandler.encode("Unknown command."));
        }
    }

    private synchronized void startRound(Player player) {
        if (!player.getPlayerId().equals(hostPlayerId)) {
            sendMessageToPlayer(player.getPlayerId(), "Only the host can start a round.");
            return;
        }

        if (roundActive) {
            broadcastMessage("A round is already running!");
            return;
        }

        roundNumber++;
        for (Player p : players.values()) {
            p.resetRoundAttempts();
        }

        secretNumber = (int) (Math.random() * 100) + 1;
        secondsLeft = ROUND_DURATION;
        roundActive = true;
        roundMessage = "Round " + roundNumber
                + " started! Guess a number between 1 and 100.";

        broadcastMessage(roundMessage);
        broadcastState();

        if (countdownTask != null) countdownTask.cancel(false);

        countdownTask = scheduler.scheduleAtFixedRate(() -> {
            synchronized (BrainBattleServer.this) {
                if (!roundActive) return;

                secondsLeft--;
                if (secondsLeft <= 0) {
                    secondsLeft = 0;
                    finishRound(true, null);
                } else {
                    broadcastState();
                }
            }
        }, 1, 1, TimeUnit.SECONDS);
    }

    private synchronized void submitGuess(Player player, int guess) {
        if (!roundActive) {
            sendMessageToPlayer(player.getPlayerId(), "There is no active round.");
            return;
        }

        if (guess < 1 || guess > 100) {
            sendMessageToPlayer(player.getPlayerId(),
                    "Enter a number between 1 and 100.");
            return;
        }

        player.incrementAttempts();

        if (guess == secretNumber) {
            player.addScore(100);
            finishRound(false, player);
        } else {
            sendMessageToPlayer(player.getPlayerId(),
                    guess < secretNumber
                            ? "Too low! Try a higher number."
                            : "Too high! Try a lower number.");
            broadcastState();
        }
    }

    private synchronized void finishRound(boolean timedOut, Player winner) {
        if (!roundActive) return;

        roundActive = false;
        secondsLeft = 0;

        if (countdownTask != null) {
            countdownTask.cancel(false);
            countdownTask = null;
        }

        if (timedOut) {
            roundMessage = "Time is up! The correct number was " + secretNumber + ".";
            matchHistory.add(new MatchRecord(
                    roundNumber, currentDateTime(), "", "", secretNumber, 0, true));
        } else {
            roundMessage = winner.getUsername() + " (" + winner.getPlayerId()
                    + ") guessed correctly and earned 100 points! Correct number: "
                    + secretNumber + ". Winning guesses this round: "
                    + winner.getRoundAttempts() + ".";
            matchHistory.add(new MatchRecord(
                    roundNumber, currentDateTime(), winner.getUsername(),
                    winner.getPlayerId(), secretNumber, winner.getRoundAttempts(), false));
        }

        saveMatchHistory();
        broadcastMessage(roundMessage);
        broadcastState();
    }

    private String currentDateTime() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a"));
    }

    private void sendMessageToPlayer(String id, String message) {
        sendToPlayer(id, "MESSAGE|" + ClientHandler.encode(message));
    }

    private void sendToPlayer(String id, String message) {
        ClientHandler handler = clients.get(id);
        if (handler != null) handler.send(message);
    }

    private void broadcastMessage(String message) {
        String protocolMessage = "MESSAGE|" + ClientHandler.encode(message);
        for (ClientHandler handler : clients.values()) handler.send(protocolMessage);
    }

    public synchronized void sendCurrentStateToPlayer(String id) {
        ClientHandler handler = clients.get(id);
        if (handler != null) handler.send(buildStateMessage());
    }

    private synchronized void broadcastState() {
        String state = buildStateMessage();
        for (ClientHandler handler : clients.values()) handler.send(state);
    }

    private String buildStateMessage() {
        List<Player> ranking = new ArrayList<>(players.values());
        ranking.sort(Comparator.comparingInt(Player::getScore).reversed()
                .thenComparingInt(Player::getAttempts)
                .thenComparing(Player::getPlayerId));

        StringBuilder leaderboard = new StringBuilder();
        int rank = 1;

        for (Player player : ranking) {
            if (leaderboard.length() > 0) leaderboard.append(";");

            leaderboard.append(rank++).append(",")
                    .append(player.getPlayerId()).append(",")
                    .append(player.getScore()).append(",")
                    .append(player.getAttempts()).append(",")
                    .append(player.getRoundAttempts()).append(",")
                    .append(player.isConnected() ? "1" : "0").append(",")
                    .append(ClientHandler.encode(player.getUsername()));
        }

        return "STATE|" + secondsLeft + "|"
                + (roundActive ? "1" : "0") + "|"
                + ClientHandler.encode(roundMessage) + "|"
                + leaderboard + "|"
                + (hostPlayerId == null ? "-" : hostPlayerId) + "|"
                + roundNumber;
    }

    private synchronized void sendHistory(String playerId) {
        StringBuilder historyText = new StringBuilder();

        if (matchHistory.isEmpty()) {
            historyText.append("No completed rounds have been saved yet.");
        } else {
            for (int i = matchHistory.size() - 1; i >= 0; i--) {
                if (historyText.length() > 0) historyText.append("\n\n");
                historyText.append(matchHistory.get(i).toDisplayString());
            }
        }

        sendToPlayer(playerId, "HISTORY|" + ClientHandler.encode(historyText.toString()));
    }

    @SuppressWarnings("unchecked")
    private synchronized void loadMatchHistory() {
        if (!Files.exists(HISTORY_FILE)) return;

        try (ObjectInputStream input = new ObjectInputStream(Files.newInputStream(HISTORY_FILE))) {
            Object saved = input.readObject();
            if (saved instanceof ArrayList<?>) {
                matchHistory.clear();
                for (Object item : (ArrayList<?>) saved) {
                    if (item instanceof MatchRecord) matchHistory.add((MatchRecord) item);
                }
            }
        } catch (IOException | ClassNotFoundException e) {
            System.out.println("Could not load match history: " + e.getMessage());
        }
    }

    private synchronized void saveMatchHistory() {
        try (ObjectOutputStream output = new ObjectOutputStream(Files.newOutputStream(HISTORY_FILE))) {
            output.writeObject(new ArrayList<>(matchHistory));
        } catch (IOException e) {
            System.out.println("Could not save match history: " + e.getMessage());
        }
    }
}
