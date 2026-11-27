package client.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.HierarchyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

public class GlowingCardPanel extends JPanel {

    private Color glowPrimary;
    private Color glowSecondary;
    private int cornerRadius = 22;
    private boolean animateBorder = true;
    private boolean interactiveHover = false;
    private float phase = (float) (Math.random() * Math.PI * 2.0);
    private float hoverAmount = 0.0f;
    private boolean hovered = false;
    private Timer animTimer;
    private Runnable onCardClick;

    public GlowingCardPanel(Color glowPrimary, Color glowSecondary) {
        this.glowPrimary = glowPrimary;
        this.glowSecondary = glowSecondary;
        setOpaque(false);
        setBorder(new EmptyBorder(18, 20, 18, 20));

        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & (HierarchyEvent.SHOWING_CHANGED | HierarchyEvent.DISPLAYABILITY_CHANGED)) != 0) {
                syncAnimationTimer();
            }
        });

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (!interactiveHover) return;
                hovered = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (!interactiveHover) return;
                Point pt = SwingUtilities.convertPoint(e.getComponent(), e.getPoint(), GlowingCardPanel.this);
                if (!contains(pt)) {
                    hovered = false;
                    repaint();
                }
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (onCardClick != null && SwingUtilities.isLeftMouseButton(e)) {
                    SoundManager.getInstance().play(SoundManager.SoundEffect.BUTTON_CLICK);
                    onCardClick.run();
                }
            }
        });
    }

    public void setGlowColors(Color primary, Color secondary) {
        this.glowPrimary = primary;
        this.glowSecondary = secondary;
        repaint();
    }

    public void setCornerRadius(int radius) {
        this.cornerRadius = radius;
        repaint();
    }

    public void setAnimateBorder(boolean animateBorder) {
        this.animateBorder = animateBorder;
        syncAnimationTimer();
    }

    public void setInteractiveHover(boolean interactiveHover, Runnable onCardClick) {
        this.interactiveHover = interactiveHover;
        this.onCardClick = onCardClick;
        if (interactiveHover) {
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }
        syncAnimationTimer();
    }

    private void syncAnimationTimer() {
        boolean shouldRun = isShowing() && GameTheme.isAnimationsEnabled() && (animateBorder || interactiveHover);
        if (shouldRun) {
            if (animTimer == null) {
                animTimer = new Timer(45, e -> {
                    if (!isShowing() || !GameTheme.isAnimationsEnabled()) {
                        animTimer.stop();
                        hoverAmount = hovered ? 1.0f : 0.0f;
                        repaint();
                        return;
                    }
                    phase += 0.055f;
                    if (phase > Math.PI * 2.0) {
                        phase -= (float) (Math.PI * 2.0);
                    }
                    float targetHover = hovered ? 1.0f : 0.0f;
                    hoverAmount += (targetHover - hoverAmount) * 0.25f;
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

    public void refreshAnimationState() {
        syncAnimationTimer();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        int pad = 6;
        float lift = interactiveHover ? (-3.0f * hoverAmount) : 0.0f;

        float pulse = GameTheme.isAnimationsEnabled()
                ? (float) (0.5 + 0.5 * Math.sin(phase))
                : 0.55f;

        // Soft outer ambient glow
        int baseGlowAlpha = Math.round(32 + 28 * pulse + 55 * hoverAmount);
        for (int i = 3; i >= 1; i--) {
            g2.setColor(GameTheme.withAlpha(glowPrimary, baseGlowAlpha / (i + 1)));
            g2.setStroke(new BasicStroke(2.2f * i));
            g2.draw(new RoundRectangle2D.Float(
                    pad - i * 0.5f, pad + lift - i * 0.5f,
                    w - 2 * pad + i, h - 2 * pad + i,
                    cornerRadius + i * 2, cornerRadius + i * 2));
        }

        // Translucent dark navy panel body
        RoundRectangle2D cardShape = new RoundRectangle2D.Float(
                pad, pad + lift, w - 2 * pad, h - 2 * pad, cornerRadius, cornerRadius);
        Color topFill = GameTheme.blend(GameTheme.CARD_BG, GameTheme.CARD_BG_HOVER, hoverAmount * 0.85f);
        Color bottomFill = GameTheme.withAlpha(GameTheme.BG_DEEP, 238);
        g2.setPaint(new GradientPaint(0, pad + lift, topFill, 0, h - pad + lift, bottomFill));
        g2.fill(cardShape);

        // Animated sweeping gradient neon border
        double cos = Math.cos(phase);
        double sin = Math.sin(phase);
        float cx = w / 2f;
        float cy = h / 2f;
        float span = Math.max(w, h) * 0.52f;
        float x1 = (float) (cx - cos * span);
        float y1 = (float) (cy - sin * span);
        float x2 = (float) (cx + cos * span);
        float y2 = (float) (cy + sin * span);

        Color borderA = GameTheme.withAlpha(glowPrimary, Math.round(180 + 75 * hoverAmount));
        Color borderB = GameTheme.withAlpha(glowSecondary, Math.round(135 + 90 * pulse));
        g2.setPaint(new GradientPaint(x1, y1, borderA, x2, y2, borderB));
        g2.setStroke(new BasicStroke(1.9f + 0.8f * hoverAmount));
        g2.draw(cardShape);

        // Subtle inner top sheen
        g2.setColor(new Color(255, 255, 255, Math.round(22 + 24 * hoverAmount)));
        g2.setStroke(new BasicStroke(1.0f));
        g2.draw(new RoundRectangle2D.Float(
                pad + 1.5f, pad + lift + 1.5f,
                w - 2 * pad - 3f, h - 2 * pad - 3f,
                cornerRadius - 2, cornerRadius - 2));

        g2.dispose();
        super.paintComponent(g);
    }
}
