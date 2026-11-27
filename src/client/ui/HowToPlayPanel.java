package client.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class HowToPlayPanel extends SpaceBackdropPanel {

    public HowToPlayPanel(Runnable onBack) {
        super(new BorderLayout(16, 14));
        setBorder(new EmptyBorder(22, 32, 24, 32));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        NeonButton backBtn = new NeonButton("BACK", new Color(75, 86, 136), new Color(48, 56, 94));
        backBtn.setIcon(VectorIcons.backArrowIcon(16, Color.WHITE));
        backBtn.setPreferredSize(new Dimension(122, 44));
        backBtn.addActionListener(e -> onBack.run());

        JPanel leftWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 4));
        leftWrap.setOpaque(false);
        leftWrap.add(backBtn);

        JLabel title = new JLabel("HOW TO PLAY", SwingConstants.CENTER);
        title.setIcon(VectorIcons.openBookIcon(28, GameTheme.ORANGE));
        title.setIconTextGap(12);
        title.setFont(GameTheme.fontBold(32));
        title.setForeground(GameTheme.ORANGE);

        JPanel spacer = new JPanel();
        spacer.setOpaque(false);
        spacer.setPreferredSize(new Dimension(122, 44));

        header.add(leftWrap, BorderLayout.WEST);
        header.add(title, BorderLayout.CENTER);
        header.add(spacer, BorderLayout.EAST);

        JPanel grid = new JPanel(new GridLayout(3, 2, 16, 16));
        grid.setOpaque(false);

        grid.add(createRuleCard(
                "1. GAME MODES (SOLO, HOST & JOIN)",
                "• Solo Play: Practice alone against the 60-second timer.\n"
                        + "• Host Game: Launch a LAN multiplayer room and press Start Round.\n"
                        + "• Join Game: Enter the host computer's IPv4 address (Port 5000) to compete live.",
                GameTheme.ELECTRIC_BLUE, GameTheme.CYAN));

        grid.add(createRuleCard(
                "2. GUESS THE NUMBER (1 - 100)",
                "Each round hides a secret whole number between 1 and 100.\n"
                        + "Type your guess and click Submit Guess (or press Enter) to test your instinct.",
                GameTheme.PURPLE, GameTheme.VIOLET));

        grid.add(createRuleCard(
                "3. TOO HIGH & TOO LOW HINTS",
                "• Too Low: Your guess is smaller than the secret number — aim higher!\n"
                        + "• Too High: Your guess is larger than the secret number — aim lower!\n"
                        + "Use each hint to narrow down the range rapidly.",
                GameTheme.CYAN, GameTheme.ELECTRIC_BLUE));

        grid.add(createRuleCard(
                "4. 60-SECOND COUNTDOWN",
                "Every round lasts 60 seconds. Watch the circular timer ring shift from Cyan to Orange to Red.\n"
                        + "If time runs out before anyone guesses right, the round ends with no winner.",
                GameTheme.ORANGE, GameTheme.CRIMSON));

        grid.add(createRuleCard(
                "5. SCORING & WINNER DETERMINATION",
                "The first player to guess the exact secret number wins the round immediately and earns +100 points!\n"
                        + "In Solo Play, each solved round awards +100 points to your session score.",
                GameTheme.GOLD, GameTheme.ORANGE));

        grid.add(createRuleCard(
                "6. LEADERBOARD & MATCH HISTORY",
                "• Live Leaderboard ranks players by Score (highest), then Total Guesses (fewest), then Player ID.\n"
                        + "• Match History saves completed multiplayer rounds permanently across server restarts.",
                GameTheme.EMERALD, GameTheme.CYAN));

        add(header, BorderLayout.NORTH);
        add(grid, BorderLayout.CENTER);
    }

    private JPanel createRuleCard(String heading, String body, Color accentA, Color accentB) {
        GlowingCardPanel card = new GlowingCardPanel(accentA, accentB);
        card.setLayout(new BorderLayout(0, 8));
        card.setBorder(new EmptyBorder(16, 20, 16, 20));

        JLabel titleLbl = new JLabel(heading);
        titleLbl.setFont(GameTheme.fontBold(15));
        titleLbl.setForeground(accentA);

        JLabel bodyLbl = new JLabel("<html><div style='line-height:1.45;'>"
                + body.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>")
                + "</div></html>");
        bodyLbl.setFont(GameTheme.fontPlain(13));
        bodyLbl.setForeground(GameTheme.TEXT_SECONDARY);
        bodyLbl.setVerticalAlignment(SwingConstants.TOP);

        card.add(titleLbl, BorderLayout.NORTH);
        card.add(bodyLbl, BorderLayout.CENTER);
        return card;
    }
}
