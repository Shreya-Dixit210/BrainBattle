package client.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;

public final class VectorIcons {

    private VectorIcons() {}

    public static Icon userIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            g2.setStroke(new BasicStroke(Math.max(2f, s * 0.08f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            float headR = s * 0.20f;
            g2.draw(new Ellipse2D.Float(s * 0.5f - headR, s * 0.14f, headR * 2, headR * 2));
            Arc2D body = new Arc2D.Float(s * 0.18f, s * 0.54f, s * 0.64f, s * 0.56f, 0, 180, Arc2D.OPEN);
            g2.draw(body);
        });
    }

    public static Icon networkComputerIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            g2.setStroke(new BasicStroke(Math.max(2f, s * 0.075f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new RoundRectangle2D.Float(s * 0.14f, s * 0.16f, s * 0.72f, s * 0.46f, s * 0.12f, s * 0.12f));
            g2.draw(new Line2D.Float(s * 0.50f, s * 0.62f, s * 0.50f, s * 0.78f));
            g2.draw(new Line2D.Float(s * 0.28f, s * 0.80f, s * 0.72f, s * 0.80f));
            // Signal waves inside monitor
            g2.draw(new Arc2D.Float(s * 0.34f, s * 0.28f, s * 0.32f, s * 0.22f, 25, 130, Arc2D.OPEN));
            g2.fill(new Ellipse2D.Float(s * 0.46f, s * 0.42f, s * 0.08f, s * 0.08f));
        });
    }

    public static Icon multiplayerIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            g2.setStroke(new BasicStroke(Math.max(2f, s * 0.075f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            // Primary front player
            g2.draw(new Ellipse2D.Float(s * 0.24f, s * 0.18f, s * 0.28f, s * 0.28f));
            g2.draw(new Arc2D.Float(s * 0.10f, s * 0.54f, s * 0.56f, s * 0.48f, 0, 180, Arc2D.OPEN));
            // Secondary player
            g2.draw(new Ellipse2D.Float(s * 0.56f, s * 0.24f, s * 0.22f, s * 0.22f));
            g2.draw(new Arc2D.Float(s * 0.54f, s * 0.54f, s * 0.36f, s * 0.40f, 0, 120, Arc2D.OPEN));
        });
    }

    public static Icon openBookIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            g2.setStroke(new BasicStroke(Math.max(2f, s * 0.075f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D left = new Path2D.Float();
            left.moveTo(s * 0.50f, s * 0.26f);
            left.quadTo(s * 0.30f, s * 0.18f, s * 0.12f, s * 0.24f);
            left.lineTo(s * 0.12f, s * 0.76f);
            left.quadTo(s * 0.30f, s * 0.70f, s * 0.50f, s * 0.80f);
            left.closePath();
            g2.draw(left);

            Path2D right = new Path2D.Float();
            right.moveTo(s * 0.50f, s * 0.26f);
            right.quadTo(s * 0.70f, s * 0.18f, s * 0.88f, s * 0.24f);
            right.lineTo(s * 0.88f, s * 0.76f);
            right.quadTo(s * 0.70f, s * 0.70f, s * 0.50f, s * 0.80f);
            right.closePath();
            g2.draw(right);
        });
    }

    public static Icon helpIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            g2.setStroke(new BasicStroke(Math.max(1.8f, s * 0.085f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Ellipse2D.Float(s * 0.10f, s * 0.10f, s * 0.80f, s * 0.80f));
            g2.setFont(GameTheme.fontBold(Math.round(s * 0.55f)));
            FontMetrics fm = g2.getFontMetrics();
            String q = "?";
            int tx = (s - fm.stringWidth(q)) / 2;
            int ty = (s - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(q, tx, ty);
        });
    }

    public static Icon settingsIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            g2.setStroke(new BasicStroke(Math.max(1.8f, s * 0.09f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            float cx = s / 2f;
            float cy = s / 2f;
            float innerR = s * 0.17f;
            float outerR = s * 0.32f;
            g2.draw(new Ellipse2D.Float(cx - innerR, cy - innerR, innerR * 2, innerR * 2));
            g2.draw(new Ellipse2D.Float(cx - outerR, cy - outerR, outerR * 2, outerR * 2));
            for (int i = 0; i < 8; i++) {
                double angle = i * Math.PI / 4.0;
                float x1 = (float) (cx + Math.cos(angle) * (outerR - s * 0.02f));
                float y1 = (float) (cy + Math.sin(angle) * (outerR - s * 0.02f));
                float x2 = (float) (cx + Math.cos(angle) * (outerR + s * 0.11f));
                float y2 = (float) (cy + Math.sin(angle) * (outerR + s * 0.11f));
                g2.draw(new Line2D.Float(x1, y1, x2, y2));
            }
        });
    }

    public static Icon crownIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            Path2D crown = new Path2D.Float();
            crown.moveTo(s * 0.12f, s * 0.78f);
            crown.lineTo(s * 0.12f, s * 0.34f);
            crown.lineTo(s * 0.33f, s * 0.54f);
            crown.lineTo(s * 0.50f, s * 0.22f);
            crown.lineTo(s * 0.67f, s * 0.54f);
            crown.lineTo(s * 0.88f, s * 0.34f);
            crown.lineTo(s * 0.88f, s * 0.78f);
            crown.closePath();
            g2.fill(crown);
            g2.fill(new RoundRectangle2D.Float(s * 0.12f, s * 0.80f, s * 0.76f, s * 0.10f, 3, 3));
        });
    }

    public static Icon backArrowIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            g2.setStroke(new BasicStroke(Math.max(2f, s * 0.12f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Line2D.Float(s * 0.80f, s * 0.50f, s * 0.20f, s * 0.50f));
            g2.draw(new Line2D.Float(s * 0.44f, s * 0.24f, s * 0.20f, s * 0.50f));
            g2.draw(new Line2D.Float(s * 0.44f, s * 0.76f, s * 0.20f, s * 0.50f));
        });
    }

    public static Icon sendTargetIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            g2.setStroke(new BasicStroke(Math.max(2f, s * 0.10f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D bolt = new Path2D.Float();
            bolt.moveTo(s * 0.15f, s * 0.20f);
            bolt.lineTo(s * 0.88f, s * 0.50f);
            bolt.lineTo(s * 0.15f, s * 0.80f);
            bolt.lineTo(s * 0.32f, s * 0.50f);
            bolt.closePath();
            g2.fill(bolt);
        });
    }

    public static Icon trophyIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            g2.setStroke(new BasicStroke(Math.max(1.8f, s * 0.09f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D cup = new Path2D.Float();
            cup.moveTo(s * 0.28f, s * 0.18f);
            cup.lineTo(s * 0.72f, s * 0.18f);
            cup.lineTo(s * 0.66f, s * 0.56f);
            cup.quadTo(s * 0.50f, s * 0.68f, s * 0.34f, s * 0.56f);
            cup.closePath();
            g2.fill(cup);
            g2.draw(new Arc2D.Float(s * 0.14f, s * 0.22f, s * 0.20f, s * 0.26f, 90, 180, Arc2D.OPEN));
            g2.draw(new Arc2D.Float(s * 0.66f, s * 0.22f, s * 0.20f, s * 0.26f, -90, 180, Arc2D.OPEN));
            g2.draw(new Line2D.Float(s * 0.50f, s * 0.62f, s * 0.50f, s * 0.82f));
            g2.fill(new RoundRectangle2D.Float(s * 0.30f, s * 0.80f, s * 0.40f, s * 0.10f, 3, 3));
        });
    }

    public static Icon historyIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            g2.setStroke(new BasicStroke(Math.max(1.8f, s * 0.095f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Arc2D.Float(s * 0.16f, s * 0.16f, s * 0.68f, s * 0.68f, 35, 290, Arc2D.OPEN));
            g2.draw(new Line2D.Float(s * 0.50f, s * 0.30f, s * 0.50f, s * 0.52f));
            g2.draw(new Line2D.Float(s * 0.50f, s * 0.52f, s * 0.66f, s * 0.60f));
        });
    }

    @FunctionalInterface
    private interface IconPainter {
        void paint(Graphics2D g2, int size);
    }

    private static Icon createIcon(int size, IconPainter painter) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
                g2.translate(x, y);
                painter.paint(g2, size);
                g2.dispose();
            }

            @Override
            public int getIconWidth() {
                return size;
            }

            @Override
            public int getIconHeight() {
                return size;
            }
        };
    }
}
