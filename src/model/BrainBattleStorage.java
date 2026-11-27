package model;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Central location for BrainBattle's persistent user data.
 * On Windows this uses %APPDATA%\BrainBattle, so records remain writable
 * after the application is installed under Program Files.
 */
public final class BrainBattleStorage {

    private BrainBattleStorage() {}

    public static Path getDataDirectory() {
        String appData = System.getenv("APPDATA");
        Path base;

        if (appData != null && !appData.isBlank()) {
            base = Path.of(appData);
        } else {
            base = Path.of(System.getProperty("user.home"), ".brainbattle");
        }

        Path directory = base.resolve("BrainBattle");
        try {
            Files.createDirectories(directory);
        } catch (IOException e) {
            throw new IllegalStateException("Could not create BrainBattle data directory: " + directory, e);
        }
        return directory;
    }

    public static Path getMultiplayerHistoryFile() {
        Path target = getDataDirectory().resolve("brainbattle_history.dat");
        migrateLegacyFile(Path.of("brainbattle_history.dat"), target);
        return target;
    }

    public static Path getSoloHistoryFile() {
        return getDataDirectory().resolve("brainbattle_solo_history.dat");
    }

    private static void migrateLegacyFile(Path legacy, Path target) {
        try {
            Path oldPath = legacy.toAbsolutePath().normalize();
            Path newPath = target.toAbsolutePath().normalize();

            if (!oldPath.equals(newPath) && Files.exists(oldPath) && !Files.exists(newPath)) {
                Files.copy(oldPath, newPath, StandardCopyOption.COPY_ATTRIBUTES);
                System.out.println("Migrated existing match history to: " + newPath);
            }
        } catch (IOException e) {
            System.out.println("Could not migrate existing match history: " + e.getMessage());
        }
    }
}
