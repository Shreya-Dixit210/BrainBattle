package server;

import model.Player;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class ClientHandler implements Runnable {

    private final Socket socket;
    private final BrainBattleServer server;

    private BufferedReader input;
    private PrintWriter output;
    private Player player;

    public ClientHandler(Socket socket, BrainBattleServer server) {
        this.socket = socket;
        this.server = server;
    }

    public void setPlayer(Player player) {
        this.player = player;
    }

    @Override
    public void run() {
        try {
            input = new BufferedReader(new InputStreamReader(
                    socket.getInputStream(), StandardCharsets.UTF_8));
            output = new PrintWriter(new OutputStreamWriter(
                    socket.getOutputStream(), StandardCharsets.UTF_8), true);

            String firstMessage = input.readLine();
            if (firstMessage == null || !firstMessage.startsWith("JOIN|")) {
                send("ERROR|Invalid registration request.");
                return;
            }

            String username = decode(firstMessage.substring(5)).trim();
            if (username.isEmpty()) username = "Player";
            if (username.length() > 16) username = username.substring(0, 16);

            player = server.registerPlayer(username, this);
            if (player == null) {
                send("ERROR|Could not register player.");
                return;
            }

            send("WELCOME|" + player.getPlayerId() + "|" + encode(player.getUsername()));
            server.sendCurrentStateToPlayer(player.getPlayerId());

            String message;
            while ((message = input.readLine()) != null) {
                if ("QUIT".equals(message)) break;
                server.handleCommand(player, message);
            }

        } catch (IOException e) {
            System.out.println("Player connection closed.");
        } finally {
            if (player != null) server.removePlayer(player);
            closeConnection();
        }
    }

    public synchronized void send(String message) {
        if (output != null && !socket.isClosed()) {
            output.println(message);
            if (output.checkError()) closeConnection();
        }
    }

    public void closeConnection() {
        try {
            socket.close();
        } catch (IOException e) {
            System.out.println("Error closing client connection.");
        }
    }

    public static String encode(String text) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }

    public static String decode(String text) {
        try {
            return new String(Base64.getUrlDecoder().decode(text), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return "";
        }
    }
}
