package client.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.HierarchyEvent;
import java.awt.image.BufferedImage;
import java.util.Random;

public class SpaceBackdropPanel extends JPanel {

    private final BufferedImage background;
    private final float[] starX = new float[28];
    private final float[] starY = new float[28];
    private final float[] starPhase = new float[28];
    private final float[] starSize = new float[28];
    private Timer twinkleTimer;

    public SpaceBackdropPanel(LayoutManager layout) {
        super(layout);
        this.background = GameTheme.loadImage("space-background.jpg");
        Random rng = new Random(42L);
        for (int i = 0; i < starX.length; i++) {
            starX[i] = rng.nextFloat();
            starY[i] = rng.nextFloat();
            starPhase[i] = rng.nextFloat() * (float) (Math.PI * 2.0);
            starSize[i] = 1.6f + rng.nextFloat() * 2.2f;
        }

        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) {
                syncTimer();
            }
        });
    }

    public void syncTimer() {
        boolean shouldRun = isShowing() && GameTheme.isAnimationsEnabled();
        if (shouldRun) {
            if (twinkleTimer == null) {
                twinkleTimer = new Timer(65, e -> {
                    if (!isShowing() || !GameTheme.isAnimationsEnabled()) {
                        twinkleTimer.stop();
                        return;
                    }
                    for (int i = 0; i < starPhase.length; i++) {
                        starPhase[i] += 0.06f;
                    }
                    repaint();
                });
            }
            if (!twinkleTimer.isRunning()) {
                twinkleTimer.start();
            }
        } else if (twinkleTimer != null && twinkleTimer.isRunning()) {
            twinkleTimer.stop();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        if (background != null) {
            // Cover-fit scaling preserves aspect ratio without stretching
            double scale = Math.max((double) w / background.getWidth(), (double) h / background.getHeight());
            int drawW = (int) Math.ceil(background.getWidth() * scale);
            int drawH = (int) Math.ceil(background.getHeight() * scale);
            int dx = (w - drawW) / 2;
            int dy = (h - drawH) / 2;
            g2.drawImage(background, dx, dy, drawW, drawH, this);

            // Deep navy atmospheric vignette for sharp UI legibility
            g2.setPaint(new GradientPaint(
                    0, 0, new Color(7, 10, 34, 128),
                    0, h, new Color(11, 14, 44, 158)));
            g2.fillRect(0, 0, w, h);
        } else {
            g2.setPaint(new GradientPaint(0, 0, GameTheme.BG_DEEP, w, h, GameTheme.BG_DARK));
            g2.fillRect(0, 0, w, h);
        }

        // Subtle ambient star twinkles
        if (GameTheme.isAnimationsEnabled()) {
            for (int i = 0; i < starX.length; i++) {
                float alpha = (float) (0.20 + 0.55 * (0.5 + 0.5 * Math.sin(starPhase[i])));
                int sx = Math.round(starX[i] * w);
                int sy = Math.round(starY[i] * h);
                float sz = starSize[i];
                g2.setColor(new Color(180, 225, 255, Math.round(alpha * 165)));
                g2.fillOval(sx, sy, Math.round(sz), Math.round(sz));
            }
        }

        g2.dispose();
    }
}
