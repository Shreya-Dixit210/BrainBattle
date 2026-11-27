# BrainBattle – Redesigned Java Swing Edition

BrainBattle is a Java Swing desktop number-guessing game with Solo Play and LAN Multiplayer modes.

## Project Structure

- `src/client/` – Swing client and application screens
- `src/client/ui/` – Reusable UI components, dialogs, sounds and visual effects
- `src/server/` – LAN multiplayer server and client connection handler
- `src/model/` – Player, match record and persistent storage models
- `assets/images/` – Logo, mascot, trophy and background images
- `assets/sounds/` – WAV sound effects
- `out/` – Compiled Java classes

## Compile and Run (Windows)

Open Command Prompt in the project folder.

1. Compile the latest source files:
   - Double-click `compile.bat`, or run:
   ```bat
   javac -encoding UTF-8 -d out src\model\*.java src\server\*.java src\client\ui\*.java src\client\*.java
   ```

2. Launch the desktop application:
   - Double-click `run_client.bat`, or run:
   ```bat
   java -cp out client.BrainBattleClient
   ```

`run_client.bat` compiles the current source files before launching, so it does not accidentally run stale `.class` files.

## Solo Play

- Choose **Solo Play** from the home screen.
- Each round lasts 60 seconds.
- Guess a whole number from 1 to 100.
- A correct guess earns 100 points.
- Completed Solo rounds are saved locally and can be viewed using **History**.
- Solo history remains available after closing and reopening BrainBattle.

## LAN Multiplayer

1. Ensure the host and joining computers are connected to the same Wi-Fi or Ethernet LAN.
2. On the host computer, open BrainBattle and choose **Host Game**.
3. Keep **Start BrainBattle Server automatically** selected. The application starts the server on TCP port `5000` if it is not already running.
4. The host can use `127.0.0.1` in the host's own connection field. Share the LAN IPv4 address shown in the Host dialog with other players.
5. On each joining computer, open BrainBattle, choose **Join Game**, enter a player name and the host's LAN IPv4 address.
6. The host starts the round. All connected players share the 60-second countdown and see the live leaderboard.

If Windows Firewall asks, allow BrainBattle/Java on **Private networks**. The host's TCP port `5000` must be reachable from other computers on the LAN.

Duplicate display names are supported. Players are distinguished by unique IDs such as `P100` and `P101`.

To run the server manually instead of using automatic startup, use `run_server.bat`. Do not start a second server if one is already listening on port `5000`.

## Saved Data

BrainBattle stores persistent data in the current Windows user's application-data directory:

```text
%APPDATA%\BrainBattle\
    brainbattle_history.dat
    brainbattle_solo_history.dat
```

- `brainbattle_history.dat` stores multiplayer round history on the host computer.
- `brainbattle_solo_history.dat` stores Solo round history for that Windows user.
- Existing `brainbattle_history.dat` in the project folder is copied to the new location the first time the server starts, if the new file does not already exist.

These are Java serialized data files, not ordinary text documents. View them from the in-game **History** screen.

## Notes

- The host and joining players must normally be on the same local network.
- `127.0.0.1` means the current computer only. Joining players must enter the host computer's LAN IPv4 address.
- The application is not yet packaged as a Windows installer. Installer creation is the remaining Phase 4 task.
