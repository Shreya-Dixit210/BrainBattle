package client.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.HierarchyEvent;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;

public class TimerRingPanel extends JPanel {

    private int maxSeconds = 60;
    private int seconds = 60;
    private float visualSeconds = 60.0f;
    private float pulsePhase = 0.0f;
    private boolean roundActive = false;
    private Timer smoothTimer;

    public TimerRingPanel() {
        setOpaque(false);
        setPreferredSize(new Dimension(132, 132));
        setMinimumSize(new Dimension(118, 118));

        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) {
                syncTimer();
            }
        });
    }

    public void setTime(int seconds, int maxSeconds, boolean active) {
        this.maxSeconds = Math.max(1, maxSeconds);
        int clamped = Math.max(0, seconds);
        if (Math.abs(clamped - this.visualSeconds) > 2.2f || !GameTheme.isAnimationsEnabled()) {
            this.visualSeconds = clamped;
        }
        this.seconds = clamped;
        this.roundActive = active;
        syncTimer();
        repaint();
    }

    public void syncTimer() {
        boolean shouldRun = isShowing() && GameTheme.isAnimationsEnabled() && roundActive;
        if (shouldRun) {
            if (smoothTimer == null) {
                smoothTimer = new Timer(33, e -> {
                    if (!isShowing() || !GameTheme.isAnimationsEnabled() || !roundActive) {
                        smoothTimer.stop();
                        visualSeconds = seconds;
                        repaint();
                        return;
                    }
                    visualSeconds += (seconds - visualSeconds) * 0.20f;
                    pulsePhase += (seconds <= 10 ? 0.22f : 0.09f);
                    repaint();
                });
            }
            if (!smoothTimer.isRunning()) {
                smoothTimer.start();
            }
        } else if (smoothTimer != null && smoothTimer.isRunning()) {
            smoothTimer.stop();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        int size = Math.min(getWidth(), getHeight());
        int margin = 12;
        int diameter = size - margin * 2;
        int x = (getWidth() - diameter) / 2;
        int y = (getHeight() - diameter) / 2;

        float ratio = Math.max(0f, Math.min(1f, visualSeconds / (float) maxSeconds));
        float pulse = GameTheme.isAnimationsEnabled()
                ? (float) (0.5 + 0.5 * Math.sin(pulsePhase))
                : 0.5f;

        Color ringStart;
        Color ringEnd;
        Color numberColor;
        if (!roundActive && seconds == 0) {
            ringStart = GameTheme.PURPLE;
            ringEnd = GameTheme.CYAN;
            numberColor = GameTheme.TEXT_SECONDARY;
        } else if (seconds <= 10) {
            ringStart = GameTheme.CRIMSON;
            ringEnd = GameTheme.ORANGE;
            numberColor = GameTheme.blend(GameTheme.ORANGE, GameTheme.CRIMSON, 0.5f + 0.4f * pulse);
        } else if (seconds <= 20) {
            ringStart = GameTheme.ORANGE;
            ringEnd = GameTheme.GOLD;
            numberColor = GameTheme.ORANGE;
        } else {
            ringStart = GameTheme.CYAN;
            ringEnd = GameTheme.ELECTRIC_BLUE;
            numberColor = GameTheme.CYAN;
        }

        // Outer subtle glow halo
        int haloAlpha = Math.round((seconds <= 10 && roundActive ? 55 + 45 * pulse : 38));
        for (int i = 3; i >= 1; i--) {
            g2.setColor(GameTheme.withAlpha(ringStart, haloAlpha / (i + 1)));
            g2.setStroke(new BasicStroke(7.5f + i * 3.0f));
            g2.draw(new Ellipse2D.Float(x, y, diameter, diameter));
        }

        // Inner dark dial face
        g2.setPaint(new RadialGradientPaint(
                getWidth() / 2f, getHeight() / 2f, diameter / 2f,
                new float[]{0f, 1f},
                new Color[]{new Color(22, 28, 72, 235), new Color(11, 14, 42, 245)}));
        g2.fill(new Ellipse2D.Float(x + 4, y + 4, diameter - 8, diameter - 8));

        // Background track ring
        g2.setColor(new Color(45, 56, 108, 150));
        g2.setStroke(new BasicStroke(7.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(new Ellipse2D.Float(x, y, diameter, diameter));

        // Progress arc
        float sweep = -360.0f * ratio;
        if (Math.abs(sweep) > 0.5f) {
            g2.setPaint(new GradientPaint(x, y, ringStart, x + diameter, y + diameter, ringEnd));
            g2.setStroke(new BasicStroke(8.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Arc2D.Float(x, y, diameter, diameter, 90, sweep, Arc2D.OPEN));
        }

        // Countdown number
        String secText = String.valueOf(seconds);
        g2.setFont(GameTheme.fontBold(seconds <= 10 && roundActive ? 36 : 34));
        FontMetrics fm = g2.getFontMetrics();
        int tx = (getWidth() - fm.stringWidth(secText)) / 2;
        int ty = (getHeight() / 2) + (fm.getAscent() / 2) - 4;
        g2.setColor(numberColor);
        g2.drawString(secText, tx, ty);

        // Sub-label
        String sub = roundActive ? "SECONDS" : "READY";
        g2.setFont(GameTheme.fontBold(10));
        FontMetrics sfm = g2.getFontMetrics();
        g2.setColor(GameTheme.TEXT_MUTED);
        g2.drawString(sub, (getWidth() - sfm.stringWidth(sub)) / 2, ty + 16);

        g2.dispose();
    }
}
