package client.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

public class NeonButton extends JButton {

    private Color primaryColor;
    private Color secondaryColor;
    private int cornerRadius = 18;
    private float hoverProgress = 0.0f;
    private boolean pressed = false;
    private boolean hovered = false;
    private SoundManager.SoundEffect clickSound = SoundManager.SoundEffect.BUTTON_CLICK;
    private boolean playHoverSound = true;
    private Timer animTimer;

    public NeonButton(String text, Color primaryColor) {
        this(text, primaryColor, primaryColor.darker());
    }

    public NeonButton(String text, Color primaryColor, Color secondaryColor) {
        super(text);
        this.primaryColor = primaryColor;
        this.secondaryColor = secondaryColor;

        setFont(GameTheme.fontBold(14));
        setForeground(Color.WHITE);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setIconTextGap(9);
        setBorder(new EmptyBorder(11, 22, 11, 22));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (!isEnabled()) return;
                hovered = true;
                if (playHoverSound) {
                    SoundManager.getInstance().play(SoundManager.SoundEffect.BUTTON_HOVER);
                }
                animateHover(1.0f);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovered = false;
                pressed = false;
                animateHover(0.0f);
            }

            @Override
            public void mousePressed(MouseEvent e) {
                if (!isEnabled() || !SwingUtilities.isLeftMouseButton(e)) return;
                pressed = true;
                repaint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (!isEnabled()) return;
                boolean inside = contains(e.getPoint());
                pressed = false;
                if (inside && SwingUtilities.isLeftMouseButton(e) && clickSound != null) {
                    SoundManager.getInstance().play(clickSound);
                }
                repaint();
            }
        });
    }

    public void setColors(Color primary, Color secondary) {
        this.primaryColor = primary;
        this.secondaryColor = secondary;
        repaint();
    }

    public void setCornerRadius(int radius) {
        this.cornerRadius = radius;
        repaint();
    }

    public void setClickSound(SoundManager.SoundEffect sound) {
        this.clickSound = sound;
    }

    public void setPlayHoverSound(boolean playHoverSound) {
        this.playHoverSound = playHoverSound;
    }

    private void animateHover(float target) {
        if (!GameTheme.isAnimationsEnabled()) {
            hoverProgress = target;
            repaint();
            return;
        }
        if (animTimer != null && animTimer.isRunning()) {
            animTimer.stop();
        }
        animTimer = new Timer(16, e -> {
            float diff = target - hoverProgress;
            if (Math.abs(diff) < 0.08f) {
                hoverProgress = target;
                animTimer.stop();
            } else {
                hoverProgress += diff * 0.30f;
            }
            repaint();
        });
        animTimer.start();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        int pad = 4;
        float liftY = pressed ? 1.5f : (-2.0f * hoverProgress);

        Color baseA = isEnabled() ? primaryColor : new Color(65, 72, 102);
        Color baseB = isEnabled() ? secondaryColor : new Color(48, 54, 80);

        if (isEnabled() && hoverProgress > 0.01f) {
            baseA = GameTheme.blend(baseA, baseA.brighter(), 0.35f * hoverProgress);
            baseB = GameTheme.blend(baseB, baseB.brighter(), 0.25f * hoverProgress);
        }
        if (pressed && isEnabled()) {
            baseA = baseA.darker();
            baseB = baseB.darker();
        }

        // Outer neon glow on hover
        if (isEnabled()) {
            int glowAlpha = Math.round(40 + 85 * hoverProgress);
            for (int i = 3; i >= 1; i--) {
                g2.setColor(GameTheme.withAlpha(primaryColor, glowAlpha / (i + 1)));
                g2.fill(new RoundRectangle2D.Float(
                        pad - i, pad + liftY - i,
                        w - 2 * pad + 2 * i, h - 2 * pad + 2 * i,
                        cornerRadius + i * 2, cornerRadius + i * 2));
            }
        }

        // Drop shadow
        g2.setColor(new Color(4, 6, 20, 140));
        g2.fill(new RoundRectangle2D.Float(pad, pad + 3, w - 2 * pad, h - 2 * pad, cornerRadius, cornerRadius));

        // Main gradient body
        RoundRectangle2D body = new RoundRectangle2D.Float(
                pad, pad + liftY, w - 2 * pad, h - 2 * pad, cornerRadius, cornerRadius);
        g2.setPaint(new GradientPaint(0, pad + liftY, baseA, 0, h - pad + liftY, baseB));
        g2.fill(body);

        // Top gloss highlight
        g2.setColor(new Color(255, 255, 255, isEnabled() ? Math.round(52 + 35 * hoverProgress) : 20));
        g2.setStroke(new BasicStroke(1.3f));
        g2.draw(new RoundRectangle2D.Float(
                pad + 0.7f, pad + liftY + 0.7f,
                w - 2 * pad - 1.4f, h - 2 * pad - 1.4f,
                cornerRadius, cornerRadius));

        // Translate graphics slightly for lift/press and paint label + icon
        g2.translate(0, liftY);
        super.paintComponent(g2);
        g2.dispose();
    }
}
