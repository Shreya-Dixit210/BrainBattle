package client.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.HierarchyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class ConfettiOverlay extends JComponent {

    private static final Color[] PALETTE = {
        GameTheme.GOLD,
        GameTheme.CYAN,
        GameTheme.ORANGE,
        GameTheme.PURPLE,
        GameTheme.EMERALD,
        Color.WHITE
    };

    private static class Particle {
        float x, y;
        float vx, vy;
        float size;
        float angle;
        float vAngle;
        float twinklePhase;
        Color color;
        boolean sparkle;
    }

    private final List<Particle> particles = new ArrayList<>();
    private final Random rng = new Random();
    private Timer animTimer;
    private boolean active = false;

    public ConfettiOverlay() {
        setOpaque(false);
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) {
                syncTimer();
            }
        });
    }

    public void startCelebration() {
        active = true;
        spawnBurst();
        syncTimer();
        repaint();
    }

    public void stopCelebration() {
        active = false;
        if (animTimer != null && animTimer.isRunning()) {
            animTimer.stop();
        }
        particles.clear();
        repaint();
    }

    private void spawnBurst() {
        particles.clear();
        int w = Math.max(800, getWidth());
        for (int i = 0; i < 65; i++) {
            Particle p = new Particle();
            resetParticle(p, w, true);
            particles.add(p);
        }
    }

    private void resetParticle(Particle p, int width, boolean initial) {
        p.x = rng.nextFloat() * Math.max(400, width);
        p.y = initial ? (-rng.nextFloat() * 260f) : (-10f - rng.nextFloat() * 40f);
        p.vx = (rng.nextFloat() - 0.5f) * 1.8f;
        p.vy = 1.6f + rng.nextFloat() * 2.4f;
        p.sparkle = rng.nextFloat() < 0.38f;
        p.size = p.sparkle ? (4f + rng.nextFloat() * 5f) : (6f + rng.nextFloat() * 6f);
        p.angle = rng.nextFloat() * (float) (Math.PI * 2);
        p.vAngle = (rng.nextFloat() - 0.5f) * 0.14f;
        p.twinklePhase = rng.nextFloat() * (float) (Math.PI * 2);
        p.color = PALETTE[rng.nextInt(PALETTE.length)];
    }

    public void syncTimer() {
        boolean shouldRun = active && isShowing() && GameTheme.isAnimationsEnabled();
        if (shouldRun) {
            if (animTimer == null) {
                animTimer = new Timer(33, e -> {
                    if (!active || !isShowing() || !GameTheme.isAnimationsEnabled()) {
                        animTimer.stop();
                        repaint();
                        return;
                    }
                    int w = Math.max(400, getWidth());
                    int h = Math.max(400, getHeight());
                    for (Particle p : particles) {
                        p.x += p.vx + (float) Math.sin(p.twinklePhase) * 0.35f;
                        p.y += p.vy;
                        p.angle += p.vAngle;
                        p.twinklePhase += 0.12f;
                        if (p.y > h + 20) {
                            resetParticle(p, w, false);
                        }
                    }
                    repaint();
                });
            }
            if (!animTimer.isRunning()) {
                animTimer.start();
            }
        } else if (animTimer != null && animTimer.isRunning()) {
            animTimer.stop();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (!active || !GameTheme.isAnimationsEnabled() || particles.isEmpty()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        for (Particle p : particles) {
            Graphics2D pg = (Graphics2D) g2.create();
            pg.translate(p.x, p.y);
            pg.rotate(p.angle);
            if (p.sparkle) {
                int alpha = Math.round(130 + 115 * (float) (0.5 + 0.5 * Math.sin(p.twinklePhase)));
                pg.setColor(GameTheme.withAlpha(p.color, alpha));
                int s = Math.round(p.size);
                pg.fillRect(-s, -1, s * 2, 2);
                pg.fillRect(-1, -s, 2, s * 2);
            } else {
                pg.setColor(GameTheme.withAlpha(p.color, 210));
                int w = Math.round(p.size);
                int h = Math.max(3, Math.round(p.size * 0.52f));
                pg.fillRoundRect(-w / 2, -h / 2, w, h, 2, 2);
            }
            pg.dispose();
        }
        g2.dispose();
    }
}
