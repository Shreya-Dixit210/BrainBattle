package client.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

public class LeaderboardPanel extends SpaceBackdropPanel {

    public static class RowData {
        public final int rank;
        public final String playerId;
        public final String username;
        public final int score;
        public final int totalAttempts;
        public final int roundAttempts;
        public final boolean connected;
        public final boolean isHost;
        public final boolean isSelf;

        public RowData(int rank, String playerId, String username, int score,
                       int totalAttempts, int roundAttempts, boolean connected,
                       boolean isHost, boolean isSelf) {
            this.rank = rank;
            this.playerId = playerId;
            this.username = username;
            this.score = score;
            this.totalAttempts = totalAttempts;
            this.roundAttempts = roundAttempts;
            this.connected = connected;
            this.isHost = isHost;
            this.isSelf = isSelf;
        }
    }

    private final JPanel rowsContainer = new JPanel();
    private final JLabel subtitleLabel = new JLabel("Live player rankings updated in real time");
    private final BufferedImage angledTrophy;

    public LeaderboardPanel(Runnable onBack) {
        super(new BorderLayout(16, 14));
        setBorder(new EmptyBorder(22, 32, 24, 32));

        BufferedImage rawTrophy = GameTheme.loadImage("trophy.jpg");
        this.angledTrophy = GameTheme.createFeatheredArtwork(rawTrophy, 140, 100);

        // Top Header with Back button, Golden Heading, and Angled Trophy
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);

        NeonButton backBtn = new NeonButton("BACK", new Color(75, 86, 136), new Color(48, 56, 94));
        backBtn.setIcon(VectorIcons.backArrowIcon(16, Color.WHITE));
        backBtn.setPreferredSize(new Dimension(122, 44));
        backBtn.addActionListener(e -> onBack.run());

        JPanel leftWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 8));
        leftWrap.setOpaque(false);
        leftWrap.add(backBtn);

        JPanel titleCenter = new JPanel();
        titleCenter.setOpaque(false);
        titleCenter.setLayout(new BoxLayout(titleCenter, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("LEADERBOARD", SwingConstants.CENTER);
        title.setFont(GameTheme.fontBold(36));
        title.setForeground(GameTheme.GOLD);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        subtitleLabel.setFont(GameTheme.fontPlain(14));
        subtitleLabel.setForeground(GameTheme.TEXT_SECONDARY);
        subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        titleCenter.add(title);
        titleCenter.add(Box.createVerticalStrut(3));
        titleCenter.add(subtitleLabel);

        JComponent trophyDeco = new JComponent() {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(132, 92);
            }

            @Override
            protected void paintComponent(Graphics g) {
                if (angledTrophy == null) return;
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                int cx = getWidth() / 2;
                int cy = getHeight() / 2;
                g2.setPaint(new RadialGradientPaint(
                        cx, cy, 52,
                        new float[]{0f, 1f},
                        new Color[]{GameTheme.withAlpha(GameTheme.GOLD, 70), new Color(0, 0, 0, 0)}));
                g2.fillOval(cx - 52, cy - 45, 104, 90);
                g2.rotate(Math.toRadians(11.0), cx, cy);
                g2.drawImage(angledTrophy, cx - angledTrophy.getWidth() / 2, cy - angledTrophy.getHeight() / 2, null);
                g2.dispose();
            }
        };

        header.add(leftWrap, BorderLayout.WEST);
        header.add(titleCenter, BorderLayout.CENTER);
        header.add(trophyDeco, BorderLayout.EAST);

        // Glowing Table Frame
        GlowingCardPanel tableCard = new GlowingCardPanel(GameTheme.GOLD, GameTheme.PURPLE);
        tableCard.setLayout(new BorderLayout(0, 10));
        tableCard.setBorder(new EmptyBorder(18, 20, 18, 20));

        JPanel tableHeader = createColumnHeaderRow();
        rowsContainer.setOpaque(false);
        rowsContainer.setLayout(new BoxLayout(rowsContainer, BoxLayout.Y_AXIS));

        JScrollPane scrollPane = new JScrollPane(rowsContainer);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.setBorder(null);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        tableCard.add(tableHeader, BorderLayout.NORTH);
        tableCard.add(scrollPane, BorderLayout.CENTER);

        add(header, BorderLayout.NORTH);
        add(tableCard, BorderLayout.CENTER);
        setRows(new ArrayList<>(), false);
    }

    private JPanel createColumnHeaderRow() {
        JPanel row = new JPanel(new GridBagLayout());
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(4, 14, 8, 14));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        addHeaderCell(row, gbc, 0, 0.09, "RANK", SwingConstants.CENTER);
        addHeaderCell(row, gbc, 1, 0.34, "PLAYER", SwingConstants.LEFT);
        addHeaderCell(row, gbc, 2, 0.15, "TOTAL GUESSES", SwingConstants.CENTER);
        addHeaderCell(row, gbc, 3, 0.16, "THIS ROUND", SwingConstants.CENTER);
        addHeaderCell(row, gbc, 4, 0.13, "SCORE", SwingConstants.CENTER);
        addHeaderCell(row, gbc, 5, 0.13, "STATUS", SwingConstants.CENTER);
        return row;
    }

    private void addHeaderCell(JPanel row, GridBagConstraints gbc, int col, double weight, String text, int align) {
        gbc.gridx = col;
        gbc.weightx = weight;
        JLabel label = new JLabel(text, align);
        label.setFont(GameTheme.fontBold(12));
        label.setForeground(GameTheme.CYAN);
        row.add(label, gbc);
    }

    public void setRows(List<RowData> rows, boolean soloMode) {
        rowsContainer.removeAll();

        if (soloMode) {
            subtitleLabel.setText("Solo Play session standings");
        } else {
            long online = rows.stream().filter(r -> r.connected).count();
            subtitleLabel.setText(rows.isEmpty()
                    ? "Waiting for players to join the arena"
                    : "Live Multiplayer Rankings  •  " + online + " Online / " + rows.size() + " Total");
        }

        if (rows.isEmpty()) {
            JLabel empty = new JLabel("No players ranked yet. Join or start a round to appear here!", SwingConstants.CENTER);
            empty.setFont(GameTheme.fontPlain(15));
            empty.setForeground(GameTheme.TEXT_MUTED);
            empty.setBorder(new EmptyBorder(48, 20, 48, 20));
            empty.setAlignmentX(Component.CENTER_ALIGNMENT);
            rowsContainer.add(empty);
        } else {
            for (RowData r : rows) {
                rowsContainer.add(createRowPanel(r));
                rowsContainer.add(Box.createVerticalStrut(8));
            }
        }

        rowsContainer.revalidate();
        rowsContainer.repaint();
    }

    private JPanel createRowPanel(RowData r) {
        boolean topRank = r.rank == 1;
        JPanel row = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                RoundRectangle2D shape = new RoundRectangle2D.Float(1, 1, w - 2, h - 2, 16, 16);
                if (topRank) {
                    g2.setPaint(new GradientPaint(0, 0, new Color(82, 62, 24, 210), w, 0, new Color(46, 36, 22, 200)));
                    g2.fill(shape);
                    g2.setColor(GameTheme.withAlpha(GameTheme.GOLD, 215));
                    g2.setStroke(new BasicStroke(1.8f));
                    g2.draw(shape);
                } else {
                    g2.setColor(r.isSelf ? new Color(36, 46, 98, 220) : new Color(22, 28, 68, 200));
                    g2.fill(shape);
                    g2.setColor(r.isSelf ? GameTheme.withAlpha(GameTheme.CYAN, 175) : GameTheme.BORDER_SUBTLE);
                    g2.setStroke(new BasicStroke(1.2f));
                    g2.draw(shape);
                }
                g2.dispose();
            }
        };
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(10, 14, 10, 14));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
        row.setPreferredSize(new Dimension(760, 58));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Col 0: Rank + Crown for #1
        gbc.gridx = 0;
        gbc.weightx = 0.09;
        JLabel rankLabel = new JLabel("#" + r.rank, SwingConstants.CENTER);
        rankLabel.setFont(GameTheme.fontBold(16));
        rankLabel.setForeground(topRank ? GameTheme.GOLD : GameTheme.TEXT_PRIMARY);
        if (topRank) {
            rankLabel.setIcon(VectorIcons.crownIcon(18, GameTheme.GOLD));
            rankLabel.setIconTextGap(5);
        }
        row.add(rankLabel, gbc);

        // Col 1: Player Name + ID + HOST / YOU tag
        gbc.gridx = 1;
        gbc.weightx = 0.34;
        StringBuilder nameHtml = new StringBuilder("<html><span style='font-weight:bold;'>");
        nameHtml.append(escapeHtml(r.username)).append("</span>");
        nameHtml.append(" <span style='color:#9fb0e0;font-size:11px;'>[").append(escapeHtml(r.playerId)).append("]</span>");
        if (r.isHost) {
            nameHtml.append(" <span style='color:#fb923c;font-size:11px;font-weight:bold;'>• HOST</span>");
        }
        if (r.isSelf) {
            nameHtml.append(" <span style='color:#22d3ee;font-size:11px;font-weight:bold;'>• YOU</span>");
        }
        nameHtml.append("</html>");
        JLabel playerLabel = new JLabel(nameHtml.toString());
        playerLabel.setFont(GameTheme.fontBold(15));
        playerLabel.setForeground(topRank ? new Color(255, 240, 185) : GameTheme.TEXT_PRIMARY);
        row.add(playerLabel, gbc);

        // Col 2: Total Guesses
        gbc.gridx = 2;
        gbc.weightx = 0.15;
        JLabel totalLabel = new JLabel(String.valueOf(r.totalAttempts), SwingConstants.CENTER);
        totalLabel.setFont(GameTheme.fontBold(15));
        totalLabel.setForeground(GameTheme.TEXT_SECONDARY);
        row.add(totalLabel, gbc);

        // Col 3: Guesses This Round
        gbc.gridx = 3;
        gbc.weightx = 0.16;
        JLabel roundLabel = new JLabel(String.valueOf(r.roundAttempts), SwingConstants.CENTER);
        roundLabel.setFont(GameTheme.fontBold(15));
        roundLabel.setForeground(GameTheme.TEXT_SECONDARY);
        row.add(roundLabel, gbc);

        // Col 4: Score
        gbc.gridx = 4;
        gbc.weightx = 0.13;
        JLabel scoreLabel = new JLabel(r.score + " pts", SwingConstants.CENTER);
        scoreLabel.setFont(GameTheme.fontBold(16));
        scoreLabel.setForeground(topRank ? GameTheme.GOLD : GameTheme.CYAN);
        row.add(scoreLabel, gbc);

        // Col 5: Status
        gbc.gridx = 5;
        gbc.weightx = 0.13;
        JLabel statusLabel = new JLabel(r.connected ? "ONLINE" : "OFFLINE", SwingConstants.CENTER);
        statusLabel.setFont(GameTheme.fontBold(12));
        statusLabel.setForeground(r.connected ? GameTheme.EMERALD : GameTheme.CRIMSON);
        row.add(statusLabel, gbc);

        return row;
    }

    private String escapeHtml(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
