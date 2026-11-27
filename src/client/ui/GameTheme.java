package client.ui;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class GameTheme {

    public static final Color BG_DEEP = new Color(10, 13, 38);
    public static final Color BG_DARK = new Color(15, 20, 54);
    public static final Color CARD_BG = new Color(18, 22, 58, 228);
    public static final Color CARD_BG_SOLID = new Color(20, 25, 62);
    public static final Color CARD_BG_HOVER = new Color(26, 33, 78, 238);
    public static final Color INPUT_BG = new Color(12, 16, 44);

    public static final Color ELECTRIC_BLUE = new Color(56, 189, 248);
    public static final Color BLUE_ACCENT = new Color(59, 130, 246);
    public static final Color CYAN = new Color(34, 211, 238);
    public static final Color PURPLE = new Color(168, 85, 247);
    public static final Color VIOLET = new Color(139, 92, 246);
    public static final Color EMERALD = new Color(34, 197, 94);
    public static final Color GREEN_GLOW = new Color(16, 185, 129);
    public static final Color ORANGE = new Color(251, 146, 60);
    public static final Color GOLD = new Color(250, 204, 21);
    public static final Color GOLD_DARK = new Color(217, 119, 6);
    public static final Color CRIMSON = new Color(244, 63, 94);

    public static final Color TEXT_PRIMARY = new Color(248, 250, 252);
    public static final Color TEXT_SECONDARY = new Color(195, 207, 238);
    public static final Color TEXT_MUTED = new Color(138, 152, 192);
    public static final Color BORDER_SUBTLE = new Color(78, 94, 156, 150);

    private static volatile boolean animationsEnabled = true;
    private static final Map<String, BufferedImage> IMAGE_CACHE = new ConcurrentHashMap<>();
    private static final String PREFERRED_FONT = resolvePreferredFont();

    private GameTheme() {}

    public static boolean isAnimationsEnabled() {
        return animationsEnabled;
    }

    public static void setAnimationsEnabled(boolean enabled) {
        animationsEnabled = enabled;
    }

    private static String resolvePreferredFont() {
        String[] candidates = {"Segoe UI", "Montserrat", "Inter", "Dialog", Font.SANS_SERIF};
        String[] available = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        for (String candidate : candidates) {
            for (String font : available) {
                if (font.equalsIgnoreCase(candidate)) {
                    return font;
                }
            }
        }
        return Font.SANS_SERIF;
    }

    public static Font fontBold(int size) {
        return new Font(PREFERRED_FONT, Font.BOLD, size);
    }

    public static Font fontPlain(int size) {
        return new Font(PREFERRED_FONT, Font.PLAIN, size);
    }

    public static Font fontMonoBold(int size) {
        return new Font(Font.MONOSPACED, Font.BOLD, size);
    }

    public static BufferedImage loadImage(String fileName) {
        return IMAGE_CACHE.computeIfAbsent(fileName, key -> {
            String[] candidatePaths = {
                "assets/images/" + key,
                "assets/" + key,
                "../assets/images/" + key,
                "BrainBattle-Redesigned/assets/images/" + key
            };
            for (String path : candidatePaths) {
                File file = new File(path);
                if (file.isFile()) {
                    try {
                        BufferedImage img = ImageIO.read(file);
                        if (img != null) return img;
                    } catch (IOException ignored) {}
                }
            }
            try (InputStream stream = GameTheme.class.getResourceAsStream("/assets/images/" + key)) {
                if (stream != null) {
                    return ImageIO.read(stream);
                }
            } catch (IOException ignored) {}
            return null;
        });
    }

    public static BufferedImage scalePreservingAspect(BufferedImage src, int maxWidth, int maxHeight) {
        if (src == null || maxWidth <= 0 || maxHeight <= 0) return null;
        double ratio = Math.min((double) maxWidth / src.getWidth(), (double) maxHeight / src.getHeight());
        int targetW = Math.max(1, (int) Math.round(src.getWidth() * ratio));
        int targetH = Math.max(1, (int) Math.round(src.getHeight() * ratio));

        BufferedImage current = src;
        int w = src.getWidth();
        int h = src.getHeight();

        // Multi-step progressive downscaling avoids jagged edges.
        while (w / 2 >= targetW && h / 2 >= targetH) {
            w = Math.max(targetW, w / 2);
            h = Math.max(targetH, h / 2);
            BufferedImage step = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = step.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.drawImage(current, 0, 0, w, h, null);
            g2.dispose();
            current = step;
        }

        if (current.getWidth() == targetW && current.getHeight() == targetH) {
            return current;
        }
        BufferedImage result = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = result.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.drawImage(current, 0, 0, targetW, targetH, null);
        g2.dispose();
        return result;
    }

    public static BufferedImage createRoundedImage(BufferedImage src, int maxW, int maxH, int cornerRadius) {
        BufferedImage scaled = scalePreservingAspect(src, maxW, maxH);
        if (scaled == null) return null;
        int w = scaled.getWidth();
        int h = scaled.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = out.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setClip(new RoundRectangle2D.Float(0, 0, w, h, cornerRadius, cornerRadius));
        g2.drawImage(scaled, 0, 0, null);
        g2.dispose();
        return out;
    }

    /**
     * Feathers the dark background corners of artwork JPEGs (mascot, trophy)
     * without cropping or distorting the centered subject.
     */
    public static BufferedImage createFeatheredArtwork(BufferedImage src, int maxW, int maxH) {
        BufferedImage scaled = scalePreservingAspect(src, maxW, maxH);
        if (scaled == null) return null;

        int w = scaled.getWidth();
        int h = scaled.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);

        float cx = w / 2.0f;
        float cy = h / 2.0f;
        float rx = w * 0.49f;
        float ry = h * 0.49f;

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int argb = scaled.getRGB(x, y);
                int r = (argb >> 16) & 0xFF;
                int g = (argb >> 8) & 0xFF;
                int b = argb & 0xFF;

                float nx = (x - cx) / rx;
                float ny = (y - cy) / ry;
                double dist = Math.sqrt(nx * nx + ny * ny);

                // Smoothly fade outer boundary so dark rectangular edges melt into UI
                float edgeAlpha = 1.0f;
                if (dist > 0.78) {
                    edgeAlpha = (float) Math.max(0.0, Math.min(1.0, (1.02 - dist) / 0.24));
                }

                // Also softly suppress uniform deep-navy background pixels near edges
                boolean isDarkBg = r < 24 && g < 30 && b < 78;
                if (isDarkBg && dist > 0.55) {
                    float bgFade = (float) Math.max(0.0, Math.min(1.0, (0.95 - dist) / 0.40));
                    edgeAlpha = Math.min(edgeAlpha, bgFade);
                }

                int alpha = Math.round(edgeAlpha * 255.0f);
                out.setRGB(x, y, (alpha << 24) | (r << 16) | (g << 8) | b);
            }
        }
        return out;
    }

    public static Color blend(Color a, Color b, float t) {
        float clamped = Math.max(0f, Math.min(1f, t));
        int r = (int) (a.getRed() + (b.getRed() - a.getRed()) * clamped);
        int g = (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * clamped);
        int bl = (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * clamped);
        int al = (int) (a.getAlpha() + (b.getAlpha() - a.getAlpha()) * clamped);
        return new Color(r, g, bl, al);
    }

    public static Color withAlpha(Color c, int alpha) {
        int a = Math.max(0, Math.min(255, alpha));
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }
}
