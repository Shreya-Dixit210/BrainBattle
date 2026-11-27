package client.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

public class MatchHistoryPanel extends SpaceBackdropPanel {

    private final JPanel cardsContainer = new JPanel();
    private final JLabel summaryLabel = new JLabel("Saved match records");

    public MatchHistoryPanel(Runnable onRefresh, Runnable onBack) {
        super(new BorderLayout(16, 14));
        setBorder(new EmptyBorder(22, 32, 24, 32));

        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);

        NeonButton backBtn = new NeonButton("BACK", new Color(75, 86, 136), new Color(48, 56, 94));
        backBtn.setIcon(VectorIcons.backArrowIcon(16, Color.WHITE));
        backBtn.setPreferredSize(new Dimension(122, 44));
        backBtn.addActionListener(e -> onBack.run());

        JPanel titleCenter = new JPanel();
        titleCenter.setOpaque(false);
        titleCenter.setLayout(new BoxLayout(titleCenter, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("MATCH HISTORY", SwingConstants.CENTER);
        title.setIcon(VectorIcons.historyIcon(28, GameTheme.CYAN));
        title.setIconTextGap(12);
        title.setFont(GameTheme.fontBold(32));
        title.setForeground(GameTheme.CYAN);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        summaryLabel.setFont(GameTheme.fontPlain(14));
        summaryLabel.setForeground(GameTheme.TEXT_SECONDARY);
        summaryLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        titleCenter.add(title);
        titleCenter.add(Box.createVerticalStrut(3));
        titleCenter.add(summaryLabel);

        NeonButton refreshBtn = new NeonButton("REFRESH", GameTheme.BLUE_ACCENT, new Color(29, 78, 216));
        refreshBtn.setPreferredSize(new Dimension(132, 44));
        refreshBtn.addActionListener(e -> onRefresh.run());

        JPanel leftWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 6));
        leftWrap.setOpaque(false);
        leftWrap.add(backBtn);

        JPanel rightWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 6));
        rightWrap.setOpaque(false);
        rightWrap.add(refreshBtn);

        header.add(leftWrap, BorderLayout.WEST);
        header.add(titleCenter, BorderLayout.CENTER);
        header.add(rightWrap, BorderLayout.EAST);

        GlowingCardPanel containerCard = new GlowingCardPanel(GameTheme.CYAN, GameTheme.PURPLE);
        containerCard.setLayout(new BorderLayout());
        containerCard.setBorder(new EmptyBorder(18, 20, 18, 20));

        cardsContainer.setOpaque(false);
        cardsContainer.setLayout(new BoxLayout(cardsContainer, BoxLayout.Y_AXIS));

        JScrollPane scrollPane = new JScrollPane(cardsContainer);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.setBorder(null);
        scrollPane.getVerticalScrollBar().setUnitIncrement(18);

        containerCard.add(scrollPane, BorderLayout.CENTER);

        add(header, BorderLayout.NORTH);
        add(containerCard, BorderLayout.CENTER);
    }

    public void setHistoryText(String rawHistory) {
        cardsContainer.removeAll();

        if (rawHistory == null || rawHistory.trim().isEmpty()
                || rawHistory.trim().equals("No completed rounds have been saved yet.")) {
            summaryLabel.setText("No completed rounds recorded yet");
            JLabel empty = new JLabel("No completed rounds have been saved yet. Finish a round to record it!", SwingConstants.CENTER);
            empty.setFont(GameTheme.fontPlain(15));
            empty.setForeground(GameTheme.TEXT_MUTED);
            empty.setBorder(new EmptyBorder(48, 20, 48, 20));
            empty.setAlignmentX(Component.CENTER_ALIGNMENT);
            cardsContainer.add(empty);
        } else {
            String[] entries = rawHistory.split("\\R\\R+");
            summaryLabel.setText("Showing " + entries.length + " saved round" + (entries.length == 1 ? "" : "s"));
            for (String entry : entries) {
                cardsContainer.add(buildHistoryCard(entry.trim()));
                cardsContainer.add(Box.createVerticalStrut(10));
            }
        }

        cardsContainer.revalidate();
        cardsContainer.repaint();
    }

    private JPanel buildHistoryCard(String entry) {
        // Parse MatchRecord.toDisplayString() for both Solo and multiplayer:
        // Line 1: Round X | dateTime
        // Line 2: Winner: Name [Id] | Number: N | Winning Guesses: G  OR  No winner | Number: N
        String[] lines = entry.split("\\R", 2);
        String headerLine = lines.length > 0 ? lines[0] : "";
        String detailLine = lines.length > 1 ? lines[1] : "";

        boolean noWinner = detailLine.startsWith("No winner");
        Color accent = noWinner ? GameTheme.ORANGE : GameTheme.GOLD;

        String roundBadge = headerLine;
        String dateText = "";
        int pipeIdx = headerLine.indexOf('|');
        if (pipeIdx >= 0) {
            roundBadge = headerLine.substring(0, pipeIdx).trim();
            dateText = headerLine.substring(pipeIdx + 1).trim();
        }

        String winnerText = noWinner ? "No Winner (Time Expired)" : detailLine;
        String numberText = "-";
        String guessesText = "-";

        String[] detailParts = detailLine.split("\\|");
        for (String part : detailParts) {
            String p = part.trim();
            if (p.startsWith("Winner:")) {
                winnerText = p.substring("Winner:".length()).trim();
            } else if (p.startsWith("No winner")) {
                winnerText = "No Winner (Time Expired)";
            } else if (p.startsWith("Number:")) {
                numberText = p.substring("Number:".length()).trim();
            } else if (p.startsWith("Winning Guesses:")) {
                guessesText = p.substring("Winning Guesses:".length()).trim();
            }
        }

        JPanel card = new JPanel(new BorderLayout(16, 6)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                RoundRectangle2D shape = new RoundRectangle2D.Float(1, 1, getWidth() - 2, getHeight() - 2, 16, 16);
                g2.setColor(new Color(20, 26, 64, 215));
                g2.fill(shape);
                g2.setColor(GameTheme.withAlpha(accent, 145));
                g2.setStroke(new BasicStroke(1.5f));
                g2.draw(shape);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(14, 18, 14, 18));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 84));

        // Left: Round badge + date
        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        JLabel roundLbl = new JLabel(roundBadge.toUpperCase());
        roundLbl.setFont(GameTheme.fontBold(15));
        roundLbl.setForeground(accent);
        JLabel dateLbl = new JLabel(dateText.isEmpty() ? "Saved Record" : dateText);
        dateLbl.setFont(GameTheme.fontPlain(12));
        dateLbl.setForeground(GameTheme.TEXT_MUTED);
        left.add(roundLbl);
        left.add(Box.createVerticalStrut(4));
        left.add(dateLbl);

        // Center: Winner
        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        JLabel winTitle = new JLabel(noWinner ? "ROUND RESULT" : "ROUND WINNER");
        winTitle.setFont(GameTheme.fontBold(11));
        winTitle.setForeground(GameTheme.TEXT_MUTED);
        JLabel winValue = new JLabel(winnerText);
        winValue.setFont(GameTheme.fontBold(16));
        winValue.setForeground(noWinner ? GameTheme.ORANGE : GameTheme.TEXT_PRIMARY);
        if (!noWinner) {
            winValue.setIcon(VectorIcons.trophyIcon(17, GameTheme.GOLD));
            winValue.setIconTextGap(7);
        }
        center.add(winTitle);
        center.add(Box.createVerticalStrut(4));
        center.add(winValue);

        // Right: Secret Number + Winning Guesses
        JPanel right = new JPanel(new GridLayout(1, 2, 18, 0));
        right.setOpaque(false);
        right.add(createStatMini("NUMBER", numberText, GameTheme.CYAN));
        right.add(createStatMini("GUESSES", noWinner ? "—" : guessesText, GameTheme.PURPLE));

        card.add(left, BorderLayout.WEST);
        card.add(center, BorderLayout.CENTER);
        card.add(right, BorderLayout.EAST);
        return card;
    }

    private JPanel createStatMini(String label, String value, Color accent) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        JLabel l = new JLabel(label, SwingConstants.CENTER);
        l.setFont(GameTheme.fontBold(10));
        l.setForeground(GameTheme.TEXT_MUTED);
        l.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel v = new JLabel(value, SwingConstants.CENTER);
        v.setFont(GameTheme.fontBold(18));
        v.setForeground(accent);
        v.setAlignmentX(Component.CENTER_ALIGNMENT);
        p.add(l);
        p.add(Box.createVerticalStrut(2));
        p.add(v);
        return p;
    }
}
