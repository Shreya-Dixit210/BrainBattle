package client.ui;

import javax.sound.sampled.*;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public final class SoundManager {

    public enum SoundEffect {
        BUTTON_CLICK("01_button_click.wav"),
        BUTTON_HOVER("02_button_hover.wav"),
        SUBMIT_GUESS("03_submit_guess.wav"),
        CORRECT_GUESS("04_correct_guess.wav"),
        WRONG_GUESS("05_wrong_guess.wav"),
        ROUND_START("06_round_start.wav"),
        PLAYER_JOIN("07_player_join.wav"),
        PLAYER_LEAVE("08_player_leave.wav"),
        VICTORY_WIN("09_victory_win.wav"),
        TIMEOUT("10_timeout.wav"),
        LEADERBOARD_OPEN("11_leaderboard_open.wav"),
        MATCH_HISTORY_OPEN("12_match_history_open.wav");

        private final String fileName;

        SoundEffect(String fileName) {
            this.fileName = fileName;
        }

        public String getFileName() {
            return fileName;
        }
    }

    private static final int MAX_CONCURRENT_CLIPS = 6;

    private final Map<SoundEffect, byte[]> audioCache = new EnumMap<>(SoundEffect.class);
    private final AtomicInteger activeClips = new AtomicInteger(0);
    private final ExecutorService audioExecutor = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "BrainBattle-Audio");
        t.setDaemon(true);
        return t;
    });

    private volatile boolean soundEnabled = true;
    private volatile float volume = 0.85f;
    private volatile long lastHoverTimestamp = 0L;

    private static final SoundManager INSTANCE = new SoundManager();

    private SoundManager() {
        preloadAll();
    }

    public static SoundManager getInstance() {
        return INSTANCE;
    }

    private void preloadAll() {
        for (SoundEffect effect : SoundEffect.values()) {
            byte[] data = loadSoundBytes(effect.getFileName());
            if (data != null) {
                audioCache.put(effect, data);
            }
        }
    }

    private byte[] loadSoundBytes(String fileName) {
        String[] candidatePaths = {
            "assets/sounds/" + fileName,
            "assets/" + fileName,
            "../assets/sounds/" + fileName,
            "BrainBattle-Redesigned/assets/sounds/" + fileName
        };
        for (String path : candidatePaths) {
            File file = new File(path);
            if (file.isFile()) {
                try {
                    return Files.readAllBytes(file.toPath());
                } catch (IOException ignored) {}
            }
        }
        try (InputStream stream = SoundManager.class.getResourceAsStream("/assets/sounds/" + fileName)) {
            if (stream != null) {
                return stream.readAllBytes();
            }
        } catch (IOException ignored) {}
        return null;
    }

    public boolean isSoundEnabled() {
        return soundEnabled;
    }

    public void setSoundEnabled(boolean enabled) {
        this.soundEnabled = enabled;
    }

    public float getVolume() {
        return volume;
    }

    public void setVolume(float volume) {
        this.volume = Math.max(0.0f, Math.min(1.0f, volume));
    }

    public void play(SoundEffect effect) {
        if (!soundEnabled || effect == null) return;

        if (effect == SoundEffect.BUTTON_HOVER) {
            long now = System.currentTimeMillis();
            if (now - lastHoverTimestamp < 90L) return;
            lastHoverTimestamp = now;
        }

        if (activeClips.get() >= MAX_CONCURRENT_CLIPS) return;

        byte[] data = audioCache.get(effect);
        if (data == null) return;

        audioExecutor.submit(() -> playBytes(data));
    }

    private void playBytes(byte[] wavBytes) {
        if (!soundEnabled || activeClips.get() >= MAX_CONCURRENT_CLIPS) return;

        activeClips.incrementAndGet();
        try (AudioInputStream ais = AudioSystem.getAudioInputStream(new ByteArrayInputStream(wavBytes))) {
            Clip clip = AudioSystem.getClip();
            clip.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP || event.getType() == LineEvent.Type.CLOSE) {
                    try {
                        clip.close();
                    } catch (Exception ignored) {}
                    activeClips.decrementAndGet();
                }
            });
            clip.open(ais);
            applyVolume(clip);
            clip.start();
        } catch (Exception e) {
            activeClips.decrementAndGet();
        }
    }

    private void applyVolume(Clip clip) {
        try {
            if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                float v = Math.max(0.0001f, volume);
                float dB = (float) (20.0 * Math.log10(v));
                dB = Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), dB));
                gain.setValue(dB);
            }
        } catch (Exception ignored) {}
    }

    public void shutdown() {
        audioExecutor.shutdownNow();
    }
}
