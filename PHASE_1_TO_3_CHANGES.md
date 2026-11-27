# BrainBattle – Phase 1 to 3 Changes

## Preserved
- Existing Swing UI, theme, animations, assets and sound effects.
- Existing solo scoring rules (100 points for a correct guess).
- Existing LAN protocol, player IDs, leaderboard ranking and host-transfer logic.
- Existing multiplayer MatchRecord display and server-authoritative scoring.

## Phase 1 – Functional checks and corrections
- Solo Match History controls are now available during Solo Play and on the result screen.
- A completed Solo round is recorded once only, whether won or timed out.
- Join Game no longer defaults to `127.0.0.1`; the user must enter the host's IPv4 address or a previously used Join IP.
- Launch scripts compile current source files before running, avoiding stale `.class` files.

## Phase 2 – Host and LAN startup
- Host Game now starts the embedded server when the automatic-server option is selected, regardless of whether the host connects through `127.0.0.1` or the detected LAN IPv4 address.
- The client waits for the server to bind port 5000 and reports a startup error if it cannot be reached.
- The Host dialog continues to display the detected LAN IPv4 address for other players.
- The server's countdown scheduler uses a daemon thread so it does not keep the desktop JVM alive after the embedded application closes.

## Phase 3 – Persistence
- Solo round history is saved separately from multiplayer history.
- Multiplayer history remains server-side and is still saved after each completed round.
- Both history files are stored under `%APPDATA%\BrainBattle` on Windows, rather than beside the installed application.
- An existing project-folder `brainbattle_history.dat` is copied to the new location on first server startup if no new-location file exists.
- `MatchRecord` retains `serialVersionUID = 1L` and the old constructor, preserving compatibility with existing serialized multiplayer records.

## Verification performed
- All Java source files compile successfully with `javac`.
- A server socket smoke test connected a client, registered a player and received the server state.
- A Solo MatchRecord serialization smoke test saved and reloaded both a winning round and a timed-out round.

## Still requires manual Windows testing
- Complete Solo Play through a win and timeout, then close and reopen BrainBattle and verify history.
- Host from one PC and join from a second PC using the host's LAN IPv4 address.
- Verify Windows Firewall allows TCP port 5000 on Private networks.
- Test duplicate names, host disconnect/transfer, and multiplayer history after restarting the server.
