package client.ui;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

public final class GameDialogs {

    public static class MultiplayerConfig {
        public final String playerName;
        public final String hostIp;
        public final boolean startLocalServer;

        public MultiplayerConfig(String playerName, String hostIp, boolean startLocalServer) {
            this.playerName = playerName;
            this.hostIp = hostIp;
            this.startLocalServer = startLocalServer;
        }
    }

    private GameDialogs() {}

    public static void showMessage(Frame owner, String title, String message, Color accent) {
        JDialog dialog = createBaseDialog(owner, title, accent, 460);
        JPanel content = (JPanel) ((BorderLayout) dialog.getContentPane().getLayout()).getLayoutComponent(BorderLayout.CENTER);
        JPanel body = extractBodyPanel(content);

        JLabel msgLabel = new JLabel("<html><div style='width:380px;line-height:1.45;'>"
                + escapeHtml(message).replace("\n", "<br>") + "</div></html>");
        msgLabel.setFont(GameTheme.fontPlain(14));
        msgLabel.setForeground(GameTheme.TEXT_SECONDARY);
        body.add(msgLabel);

        JPanel footer = extractFooterPanel(content);
        NeonButton okBtn = new NeonButton("OK", accent, accent.darker());
        okBtn.setPreferredSize(new Dimension(130, 44));
        okBtn.addActionListener(e -> dialog.dispose());
        footer.add(okBtn);

        dialog.getRootPane().setDefaultButton(okBtn);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }

    public static boolean showConfirm(Frame owner, String title, String message,
                                      String confirmText, String cancelText, Color accent) {
        final boolean[] result = {false};
        JDialog dialog = createBaseDialog(owner, title, accent, 450);
        JPanel content = (JPanel) ((BorderLayout) dialog.getContentPane().getLayout()).getLayoutComponent(BorderLayout.CENTER);
        JPanel body = extractBodyPanel(content);

        JLabel msgLabel = new JLabel("<html><div style='width:370px;line-height:1.45;'>"
                + escapeHtml(message).replace("\n", "<br>") + "</div></html>");
        msgLabel.setFont(GameTheme.fontPlain(14));
        msgLabel.setForeground(GameTheme.TEXT_SECONDARY);
        body.add(msgLabel);

        JPanel footer = extractFooterPanel(content);
        NeonButton cancelBtn = new NeonButton(cancelText, new Color(75, 86, 130), new Color(52, 60, 96));
        cancelBtn.setPreferredSize(new Dimension(135, 44));
        cancelBtn.addActionListener(e -> {
            result[0] = false;
            dialog.dispose();
        });

        NeonButton confirmBtn = new NeonButton(confirmText, accent, accent.darker());
        confirmBtn.setPreferredSize(new Dimension(145, 44));
        confirmBtn.addActionListener(e -> {
            result[0] = true;
            dialog.dispose();
        });

        footer.add(cancelBtn);
        footer.add(confirmBtn);

        dialog.getRootPane().setDefaultButton(confirmBtn);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
        return result[0];
    }

    public static MultiplayerConfig showMultiplayerSetup(
            Frame owner, boolean isHostMode, String defaultName,
            String defaultIp, String detectedLanIp) {

        final MultiplayerConfig[] result = {null};
        Color accent = isHostMode ? GameTheme.EMERALD : GameTheme.PURPLE;
        String title = isHostMode ? "HOST MULTIPLAYER MATCH" : "JOIN MULTIPLAYER MATCH";

        JDialog dialog = createBaseDialog(owner, title, accent, 500);
        JPanel content = (JPanel) ((BorderLayout) dialog.getContentPane().getLayout()).getLayoutComponent(BorderLayout.CENTER);
        JPanel body = extractBodyPanel(content);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        JLabel subtitle = new JLabel(isHostMode
                ? "Enter your player name and server address to host a LAN match."
                : "Enter your player name and the host computer's IPv4 address.");
        subtitle.setFont(GameTheme.fontPlain(13));
        subtitle.setForeground(GameTheme.TEXT_SECONDARY);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel nameLabel = new JLabel("PLAYER NAME (MAX 16 CHARS)");
        nameLabel.setFont(GameTheme.fontBold(11));
        nameLabel.setForeground(accent);
        nameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField nameField = createDarkTextField(defaultName != null ? defaultName : "");
        nameField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel ipLabel = new JLabel(isHostMode ? "SERVER IP ADDRESS (127.0.0.1 FOR THIS PC)" : "HOST IPv4 ADDRESS");
        ipLabel.setFont(GameTheme.fontBold(11));
        ipLabel.setForeground(accent);
        ipLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        String initialIp;
        if (isHostMode) {
            initialIp = (defaultIp == null || defaultIp.trim().isEmpty())
                    ? "127.0.0.1" : defaultIp.trim();
        } else {
            // Do not default Join to 127.0.0.1: that would point back to the joining PC.
            initialIp = defaultIp == null ? "" : defaultIp.trim();
        }
        JTextField ipField = createDarkTextField(initialIp);
        ipField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JCheckBox autoServerCheck = new JCheckBox("Start BrainBattle Server automatically on port 5000 if not running");
        autoServerCheck.setSelected(true);
        autoServerCheck.setOpaque(false);
        autoServerCheck.setForeground(GameTheme.TEXT_SECONDARY);
        autoServerCheck.setFont(GameTheme.fontPlain(12));
        autoServerCheck.setFocusPainted(false);
        autoServerCheck.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lanTip = new JLabel(isHostMode && detectedLanIp != null && !detectedLanIp.isEmpty()
                ? "Your LAN IPv4 for friends to join: " + detectedLanIp + " (Port 5000)"
                : "Ask the host for their IPv4 address (Port 5000).");
        lanTip.setFont(GameTheme.fontBold(12));
        lanTip.setForeground(GameTheme.CYAN);
        lanTip.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel errorLabel = new JLabel(" ");
        errorLabel.setFont(GameTheme.fontBold(12));
        errorLabel.setForeground(GameTheme.CRIMSON);
        errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        body.add(subtitle);
        body.add(Box.createVerticalStrut(14));
        body.add(nameLabel);
        body.add(Box.createVerticalStrut(6));
        body.add(nameField);
        body.add(Box.createVerticalStrut(12));
        body.add(ipLabel);
        body.add(Box.createVerticalStrut(6));
        body.add(ipField);
        body.add(Box.createVerticalStrut(10));
        if (isHostMode) {
            body.add(autoServerCheck);
            body.add(Box.createVerticalStrut(6));
        }
        body.add(lanTip);
        body.add(Box.createVerticalStrut(6));
        body.add(errorLabel);

        JPanel footer = extractFooterPanel(content);
        NeonButton cancelBtn = new NeonButton("CANCEL", new Color(75, 86, 130), new Color(52, 60, 96));
        cancelBtn.setPreferredSize(new Dimension(130, 44));
        cancelBtn.addActionListener(e -> dialog.dispose());

        NeonButton actionBtn = new NeonButton(isHostMode ? "LAUNCH MATCH" : "CONNECT", accent, accent.darker());
        actionBtn.setPreferredSize(new Dimension(165, 44));
        Runnable submit = () -> {
            String name = nameField.getText().trim();
            String ip = ipField.getText().trim();
            if (isHostMode && ip.isEmpty()) {
                ip = "127.0.0.1";
            }
            if (name.isEmpty()) {
                errorLabel.setText("Please enter your player name.");
                SoundManager.getInstance().play(SoundManager.SoundEffect.WRONG_GUESS);
                nameField.requestFocusInWindow();
                return;
            }
            if (name.length() > 16) {
                errorLabel.setText("Player name must be 16 characters or fewer.");
                SoundManager.getInstance().play(SoundManager.SoundEffect.WRONG_GUESS);
                nameField.requestFocusInWindow();
                nameField.selectAll();
                return;
            }
            if (ip.isEmpty()) {
                errorLabel.setText("Please enter the host computer's IPv4 address.");
                SoundManager.getInstance().play(SoundManager.SoundEffect.WRONG_GUESS);
                ipField.requestFocusInWindow();
                return;
            }
            if (!isValidIPv4Address(ip)) {
                errorLabel.setText("Enter a valid IPv4 address, e.g. 192.168.1.5.");
                SoundManager.getInstance().play(SoundManager.SoundEffect.WRONG_GUESS);
                ipField.requestFocusInWindow();
                ipField.selectAll();
                return;
            }
            result[0] = new MultiplayerConfig(name, ip, isHostMode && autoServerCheck.isSelected());
            dialog.dispose();
        };
        actionBtn.addActionListener(e -> submit.run());
        nameField.addActionListener(e -> submit.run());
        ipField.addActionListener(e -> submit.run());

        footer.add(cancelBtn);
        footer.add(actionBtn);

        dialog.getRootPane().setDefaultButton(actionBtn);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
        SwingUtilities.invokeLater(nameField::requestFocusInWindow);
        dialog.setVisible(true);
        return result[0];
    }

    private static JDialog createBaseDialog(Frame owner, String title, Color accent, int minWidth) {
        JDialog dialog = new JDialog(owner, title, true);
        dialog.setUndecorated(true);
        dialog.setBackground(new Color(0, 0, 0, 0));

        JPanel wrapper = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                RoundRectangle2D shape = new RoundRectangle2D.Float(3, 3, w - 6, h - 6, 22, 22);
                g2.setColor(GameTheme.withAlpha(accent, 45));
                g2.setStroke(new BasicStroke(6f));
                g2.draw(shape);

                g2.setPaint(new GradientPaint(0, 0, new Color(20, 25, 62), 0, h, new Color(11, 14, 38)));
                g2.fill(shape);

                g2.setColor(GameTheme.withAlpha(accent, 210));
                g2.setStroke(new BasicStroke(2f));
                g2.draw(shape);
                g2.dispose();
            }
        };
        wrapper.setOpaque(false);
        wrapper.setBorder(new EmptyBorder(20, 24, 18, 24));
        wrapper.setMinimumSize(new Dimension(minWidth, 160));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(0, 0, 12, 0));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(GameTheme.fontBold(17));
        titleLabel.setForeground(accent);
        header.add(titleLabel, BorderLayout.WEST);

        // Allow dragging undecorated dialog by header
        final Point[] dragOffset = {null};
        header.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                dragOffset[0] = e.getPoint();
            }
        });
        header.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                if (dragOffset[0] != null) {
                    Point loc = dialog.getLocation();
                    dialog.setLocation(loc.x + e.getX() - dragOffset[0].x, loc.y + e.getY() - dragOffset[0].y);
                }
            }
        });

        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        body.setName("BODY");

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setOpaque(false);
        footer.setBorder(new EmptyBorder(16, 0, 0, 0));
        footer.setName("FOOTER");

        JPanel centerContainer = new JPanel(new BorderLayout());
        centerContainer.setOpaque(false);
        centerContainer.add(header, BorderLayout.NORTH);
        centerContainer.add(body, BorderLayout.CENTER);
        centerContainer.add(footer, BorderLayout.SOUTH);

        wrapper.add(centerContainer, BorderLayout.CENTER);

        dialog.getContentPane().setLayout(new BorderLayout());
        dialog.getContentPane().add(wrapper, BorderLayout.CENTER);

        dialog.getRootPane().registerKeyboardAction(
                e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        return dialog;
    }

    private static JPanel extractBodyPanel(JPanel wrapper) {
        JPanel container = (JPanel) wrapper.getComponent(0);
        return (JPanel) ((BorderLayout) container.getLayout()).getLayoutComponent(BorderLayout.CENTER);
    }

    private static JPanel extractFooterPanel(JPanel wrapper) {
        JPanel container = (JPanel) wrapper.getComponent(0);
        return (JPanel) ((BorderLayout) container.getLayout()).getLayoutComponent(BorderLayout.SOUTH);
    }

    private static JTextField createDarkTextField(String initialText) {
        JTextField field = new JTextField(initialText, 24);
        field.setFont(GameTheme.fontBold(14));
        field.setForeground(GameTheme.TEXT_PRIMARY);
        field.setCaretColor(GameTheme.CYAN);
        field.setBackground(GameTheme.INPUT_BG);
        field.setMaximumSize(new Dimension(450, 42));
        field.setPreferredSize(new Dimension(420, 42));
        field.setBorder(new CompoundBorder(
                new LineBorder(new Color(82, 104, 175), 1, true),
                new EmptyBorder(8, 12, 8, 12)));
        return field;
    }

    public static boolean isValidIPv4Address(String address) {
        String[] parts = address.split("\\.", -1);
        if (parts.length != 4) return false;
        for (String part : parts) {
            if (part.isEmpty() || !part.matches("\\d{1,3}")) return false;
            try {
                int octet = Integer.parseInt(part);
                if (octet < 0 || octet > 255) return false;
            } catch (NumberFormatException e) {
                return false;
            }
        }
        return true;
    }

    private static String escapeHtml(String value) {
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }
}
