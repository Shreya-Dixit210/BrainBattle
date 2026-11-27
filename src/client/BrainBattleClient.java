package client;

import client.ui.*;
import server.BrainBattleServer;
import model.BrainBattleStorage;
import model.MatchRecord;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.Timer;

public class BrainBattleClient extends JFrame {

    // Core networking & game state 
    private Socket socket;
    private BufferedReader input;
    private PrintWriter output;
    private volatile boolean connected;
    private boolean host;
    private boolean soloMode;
    private boolean multiplayerRoundActive;
    private boolean roundCompleted;
    private String playerId;
    private String hostPlayerId = "-";
    private String lastRoundStatus = "";
    private int currentRoundNumber;

    // Navigation & screen management
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel mainPanel = new JPanel(cardLayout);
    private JPanel fadeOverlay;
    private Timer fadeTimer;
    private int fadeAlpha;
    private String currentScreen = "HOME";
    private String returnScreen = "HOME";

    // Stored player preferences for Host/Join dialogs
    private String savedPlayerName = "";
    private String savedHostIp = "127.0.0.1";
    private String savedJoinIp = "";
    private volatile boolean embeddedServerStarted = false;

    // Shared data models
    private final DefaultListModel<String> leaderboardModel = new DefaultListModel<>();
    private final List<LeaderboardPanel.RowData> currentLeaderboardRows = new ArrayList<>();
    private int previousConnectedCount = -1;
    private boolean previousRoundActiveState = false;

    // Solo mode state
    private int secretNumber;
    private int soloScore;
    private int soloAttempts;
    private int soloTotalAttempts;
    private int soloSeconds = 60;
    private Timer soloTimer;
    private final Random random = new Random();

    // Home screen components
    private JLabel homeStatusLabel;
    private final List<GlowingCardPanel> trackedAnimatedCards = new ArrayList<>();

    // Arena (Gameplay) screen components
    private TimerRingPanel timerRingPanel;
    private JLabel arenaModeBadge;
    private JLabel arenaPlayersBadge;
    private JLabel arenaSelfStatsLabel;
    private JTextField guessField;
    private NeonButton guessButton;
    private NeonButton startButton;
    private NeonButton gameHistoryButton;
    private JLabel hintBadgeLabel;
    private JLabel messageLabel;
    private JPanel miniLeaderboardPanel;

    // Result screen components
    private ConfettiOverlay confettiOverlay;
    private JLabel resultTitle;
    private JLabel resultDetails;
    private JLabel resultWaitingLabel;
    private JLabel statCorrectNumberValue;
    private JLabel statWinnerValue;
    private JLabel statScoreValue;
    private JLabel statGuessesValue;
    private JLabel resultTrophyLabel;
    private JPanel resultLeaderboardMiniPanel;
    private NeonButton playAgainButton;
    private NeonButton resultHistoryButton;

    // Dedicated sub-screens
    private LeaderboardPanel leaderboardScreen;
    private MatchHistoryPanel matchHistoryScreen;
    private HowToPlayPanel howToPlayScreen;
    private SettingsPanel settingsScreen;

    public BrainBattleClient() {
        setTitle("BrainBattle");
        setSize(1160, 760);
        setMinimumSize(new Dimension(960, 660));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);

        BufferedImage appIcon = GameTheme.loadImage("brainbattle-logo.jpg");
        if (appIcon != null) {
            setIconImage(appIcon);
        }

        mainPanel.setBackground(GameTheme.BG_DEEP);

        leaderboardScreen = new LeaderboardPanel(() -> showScreen(returnScreen));
        matchHistoryScreen = new MatchHistoryPanel(this::requestMatchHistory, () -> showScreen(returnScreen));
        howToPlayScreen = new HowToPlayPanel(() -> showScreen("HOME"));
        settingsScreen = new SettingsPanel(() -> showScreen(returnScreen), this::refreshAnimationStates);

        mainPanel.add(createHomePanel(), "HOME");
        mainPanel.add(createGamePanel(), "GAME");
        mainPanel.add(createResultPanel(), "RESULT");
        mainPanel.add(leaderboardScreen, "LEADERBOARD");
        mainPanel.add(matchHistoryScreen, "HISTORY");
        mainPanel.add(howToPlayScreen, "HOW_TO_PLAY");
        mainPanel.add(settingsScreen, "SETTINGS");

        add(mainPanel);
        installFadeTransition();

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                disconnect();
                if (fadeTimer != null) fadeTimer.stop();
                if (confettiOverlay != null) confettiOverlay.stopCelebration();
                SoundManager.getInstance().shutdown();
                dispose();
                System.exit(0);
            }
        });
    }

    // =========================================================================
    // 1. HOME SCREEN
    // =========================================================================

    private JPanel createHomePanel() {
        SpaceBackdropPanel panel = new SpaceBackdropPanel(new BorderLayout(0, 12));
        panel.setBorder(new EmptyBorder(18, 34, 22, 34));

        // Top bar: Help & Settings icons on top-right
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);

        JLabel editionTag = new JLabel("NUMBER GUESSING ARENA  •  SOLO & LAN MULTIPLAYER");
        editionTag.setFont(GameTheme.fontBold(12));
        editionTag.setForeground(GameTheme.CYAN);

        JPanel topRightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        topRightActions.setOpaque(false);

        NeonButton helpIconBtn = new NeonButton("HELP", GameTheme.ORANGE, new Color(194, 65, 12));
        helpIconBtn.setIcon(VectorIcons.helpIcon(18, Color.WHITE));
        helpIconBtn.setPreferredSize(new Dimension(108, 40));
        helpIconBtn.setToolTipText("How to Play BrainBattle");
        helpIconBtn.addActionListener(e -> showHowToPlay());

        NeonButton settingsIconBtn = new NeonButton("SETTINGS", GameTheme.BLUE_ACCENT, new Color(30, 64, 175));
        settingsIconBtn.setIcon(VectorIcons.settingsIcon(18, Color.WHITE));
        settingsIconBtn.setPreferredSize(new Dimension(132, 40));
        settingsIconBtn.setToolTipText("Sound and animation settings");
        settingsIconBtn.addActionListener(e -> openSettings("HOME"));

        topRightActions.add(helpIconBtn);
        topRightActions.add(settingsIconBtn);

        topBar.add(editionTag, BorderLayout.WEST);
        topBar.add(topRightActions, BorderLayout.EAST);

        // Center content: Prominent Logo + Title + Tagline + 4 Glowing Cards
        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));

        // Brand hero section
        JPanel brandSection = new JPanel();
        brandSection.setOpaque(false);
        brandSection.setLayout(new BoxLayout(brandSection, BoxLayout.Y_AXIS));
        brandSection.setAlignmentX(Component.CENTER_ALIGNMENT);

        BufferedImage rawLogo = GameTheme.loadImage("brainbattle-logo.jpg");
        BufferedImage roundedLogo = GameTheme.createRoundedImage(rawLogo, 142, 152, 28);
        JLabel logoLabel = new JLabel();
        if (roundedLogo != null) {
            logoLabel.setIcon(new ImageIcon(roundedLogo));
        }
        logoLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        logoLabel.setBorder(new EmptyBorder(4, 4, 4, 4));

        JLabel titleLabel = new JLabel("BRAINBATTLE");
        titleLabel.setFont(GameTheme.fontBold(42));
        titleLabel.setForeground(Color.WHITE);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel taglineLabel = new JLabel("Guess  •  Think  •  Win");
        taglineLabel.setFont(GameTheme.fontBold(17));
        taglineLabel.setForeground(GameTheme.CYAN);
        taglineLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        brandSection.add(logoLabel);
        brandSection.add(Box.createVerticalStrut(6));
        brandSection.add(titleLabel);
        brandSection.add(Box.createVerticalStrut(2));
        brandSection.add(taglineLabel);

        // 4 Interactive Mode Cards
        JPanel cardsGrid = new JPanel(new GridLayout(1, 4, 18, 0));
        cardsGrid.setOpaque(false);
        cardsGrid.setMaximumSize(new Dimension(1100, 290));
        cardsGrid.setPreferredSize(new Dimension(1040, 278));

        cardsGrid.add(createHomeModeCard(
                "Solo Play",
                "Test your skills alone!",
                "PLAY",
                GameTheme.ELECTRIC_BLUE,
                GameTheme.CYAN,
                VectorIcons.userIcon(42, GameTheme.ELECTRIC_BLUE),
                this::startSoloGame));

        cardsGrid.add(createHomeModeCard(
                "Host Game",
                "Start a multiplayer match!",
                "PLAY",
                GameTheme.EMERALD,
                GameTheme.GREEN_GLOW,
                VectorIcons.networkComputerIcon(42, GameTheme.EMERALD),
                this::hostGame));

        cardsGrid.add(createHomeModeCard(
                "Join Game",
                "Connect to a host and play!",
                "PLAY",
                GameTheme.PURPLE,
                GameTheme.VIOLET,
                VectorIcons.multiplayerIcon(42, GameTheme.PURPLE),
                this::joinGame));

        cardsGrid.add(createHomeModeCard(
                "How to Play",
                "Learn the rules quickly!",
                "VIEW",
                GameTheme.ORANGE,
                GameTheme.GOLD,
                VectorIcons.openBookIcon(42, GameTheme.ORANGE),
                this::showHowToPlay));

        homeStatusLabel = new JLabel("Choose a game mode to enter the arena.", SwingConstants.CENTER);
        homeStatusLabel.setFont(GameTheme.fontPlain(14));
        homeStatusLabel.setForeground(GameTheme.TEXT_SECONDARY);
        homeStatusLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        center.add(Box.createVerticalGlue());
        center.add(brandSection);
        center.add(Box.createVerticalStrut(22));
        center.add(cardsGrid);
        center.add(Box.createVerticalStrut(18));
        center.add(homeStatusLabel);
        center.add(Box.createVerticalGlue());

        panel.add(topBar, BorderLayout.NORTH);
        panel.add(center, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createHomeModeCard(
            String heading, String description, String buttonText,
            Color glowA, Color glowB, Icon icon, Runnable action) {

        GlowingCardPanel card = new GlowingCardPanel(glowA, glowB);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(24, 18, 22, 18));
        card.setInteractiveHover(true, action);
        trackedAnimatedCards.add(card);

        // Glowing circular icon badge
        JPanel iconBadge = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int s = Math.min(getWidth(), getHeight());
                int x = (getWidth() - s) / 2;
                int y = (getHeight() - s) / 2;
                g2.setPaint(new RadialGradientPaint(
                        getWidth() / 2f, getHeight() / 2f, s / 2f,
                        new float[]{0f, 1f},
                        new Color[]{GameTheme.withAlpha(glowA, 68), GameTheme.withAlpha(glowA, 15)}));
                g2.fillOval(x, y, s, s);
                g2.setColor(GameTheme.withAlpha(glowA, 175));
                g2.setStroke(new BasicStroke(1.8f));
                g2.drawOval(x + 1, y + 1, s - 2, s - 2);
                g2.dispose();
            }
        };
        iconBadge.setOpaque(false);
        iconBadge.setPreferredSize(new Dimension(76, 76));
        iconBadge.setMaximumSize(new Dimension(76, 76));
        iconBadge.setAlignmentX(Component.CENTER_ALIGNMENT);
        iconBadge.add(new JLabel(icon));

        JLabel title = new JLabel(heading, SwingConstants.CENTER);
        title.setFont(GameTheme.fontBold(21));
        title.setForeground(Color.WHITE);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel desc = new JLabel("<html><div style='text-align:center;width:170px;'>"
                + escapeHtml(description) + "</div></html>", SwingConstants.CENTER);
        desc.setFont(GameTheme.fontPlain(13));
        desc.setForeground(GameTheme.TEXT_SECONDARY);
        desc.setAlignmentX(Component.CENTER_ALIGNMENT);

        NeonButton btn = new NeonButton(buttonText, glowA, glowA.darker());
        btn.setAlignmentX(Component.CENTER_ALIGNMENT);
        btn.setMaximumSize(new Dimension(170, 46));
        btn.setPreferredSize(new Dimension(164, 46));
        btn.addActionListener(e -> action.run());

        card.add(iconBadge);
        card.add(Box.createVerticalStrut(16));
        card.add(title);
        card.add(Box.createVerticalStrut(8));
        card.add(desc);
        card.add(Box.createVerticalGlue());
        card.add(btn);
        return card;
    }

    // =========================================================================
    // 2. GAMEPLAY SCREEN (SOLO & MULTIPLAYER)
    // =========================================================================

    private JPanel createGamePanel() {
        SpaceBackdropPanel panel = new SpaceBackdropPanel(new BorderLayout(16, 16));
        panel.setBorder(new EmptyBorder(18, 28, 22, 28));

        // TOP HEADER: Left status + Center circular countdown ring + Right nav buttons
        JPanel topBar = new JPanel(new BorderLayout(14, 0));
        topBar.setOpaque(false);

        JPanel topLeft = new JPanel();
        topLeft.setOpaque(false);
        topLeft.setLayout(new BoxLayout(topLeft, BoxLayout.Y_AXIS));

        JPanel leaveRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        leaveRow.setOpaque(false);
        NeonButton leaveBtn = new NeonButton("LEAVE", new Color(86, 94, 138), new Color(56, 62, 98));
        leaveBtn.setIcon(VectorIcons.backArrowIcon(16, Color.WHITE));
        leaveBtn.setPreferredSize(new Dimension(120, 40));
        leaveBtn.addActionListener(e -> leaveGame());
        leaveRow.add(leaveBtn);

        arenaModeBadge = new JLabel("SOLO PLAY");
        arenaModeBadge.setFont(GameTheme.fontBold(16));
        arenaModeBadge.setForeground(GameTheme.CYAN);

        arenaPlayersBadge = new JLabel("Ready to guess");
        arenaPlayersBadge.setFont(GameTheme.fontPlain(13));
        arenaPlayersBadge.setForeground(GameTheme.TEXT_SECONDARY);

        topLeft.add(leaveRow);
        topLeft.add(Box.createVerticalStrut(10));
        topLeft.add(arenaModeBadge);
        topLeft.add(Box.createVerticalStrut(3));
        topLeft.add(arenaPlayersBadge);

        timerRingPanel = new TimerRingPanel();
        JPanel timerCenterWrap = new JPanel(new GridBagLayout());
        timerCenterWrap.setOpaque(false);
        timerCenterWrap.add(timerRingPanel);

        JPanel topRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 6));
        topRight.setOpaque(false);

        NeonButton leaderboardBtn = new NeonButton("LEADERBOARD", GameTheme.GOLD_DARK, new Color(161, 98, 7));
        leaderboardBtn.setIcon(VectorIcons.trophyIcon(17, Color.WHITE));
        leaderboardBtn.setPreferredSize(new Dimension(164, 42));
        leaderboardBtn.addActionListener(e -> openLeaderboard("GAME"));

        gameHistoryButton = new NeonButton("HISTORY", GameTheme.PURPLE, new Color(109, 40, 217));
        gameHistoryButton.setIcon(VectorIcons.historyIcon(17, Color.WHITE));
        gameHistoryButton.setPreferredSize(new Dimension(130, 42));
        gameHistoryButton.addActionListener(e -> requestMatchHistory());

        NeonButton arenaSettingsBtn = new NeonButton("", GameTheme.BLUE_ACCENT, new Color(30, 64, 175));
        arenaSettingsBtn.setIcon(VectorIcons.settingsIcon(18, Color.WHITE));
        arenaSettingsBtn.setPreferredSize(new Dimension(48, 42));
        arenaSettingsBtn.setToolTipText("Settings");
        arenaSettingsBtn.addActionListener(e -> openSettings("GAME"));

        topRight.add(leaderboardBtn);
        topRight.add(gameHistoryButton);
        topRight.add(arenaSettingsBtn);

        topBar.add(topLeft, BorderLayout.WEST);
        topBar.add(timerCenterWrap, BorderLayout.CENTER);
        topBar.add(topRight, BorderLayout.EAST);

        // MAIN ARENA: Left (Mascot) | Center (Guess Card) | Right (Hint & Live Standings)
        JPanel arenaGrid = new JPanel(new GridBagLayout());
        arenaGrid.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1.0;

        // LEFT COLUMN: Brain Mascot + Player Info
        GlowingCardPanel mascotCard = new GlowingCardPanel(GameTheme.ELECTRIC_BLUE, GameTheme.PURPLE);
        mascotCard.setLayout(new BorderLayout(0, 10));
        mascotCard.setBorder(new EmptyBorder(16, 16, 16, 16));
        trackedAnimatedCards.add(mascotCard);

        BufferedImage rawMascot = GameTheme.loadImage("brain-mascot.jpg");
        BufferedImage featheredMascot = GameTheme.createFeatheredArtwork(rawMascot, 215, 290);
        JLabel mascotImg = new JLabel("", SwingConstants.CENTER);
        if (featheredMascot != null) {
            mascotImg.setIcon(new ImageIcon(featheredMascot));
        }

        arenaSelfStatsLabel = new JLabel("<html><div style='text-align:center;'>Score: 0<br>Guesses: 0</div></html>", SwingConstants.CENTER);
        arenaSelfStatsLabel.setFont(GameTheme.fontBold(14));
        arenaSelfStatsLabel.setForeground(GameTheme.CYAN);

        JLabel mascotTag = new JLabel("BRAIN ARENA", SwingConstants.CENTER);
        mascotTag.setFont(GameTheme.fontBold(13));
        mascotTag.setForeground(GameTheme.TEXT_MUTED);

        mascotCard.add(mascotTag, BorderLayout.NORTH);
        mascotCard.add(mascotImg, BorderLayout.CENTER);
        mascotCard.add(arenaSelfStatsLabel, BorderLayout.SOUTH);

        gbc.gridx = 0;
        gbc.weightx = 0.27;
        gbc.insets = new Insets(0, 0, 0, 14);
        arenaGrid.add(mascotCard, gbc);

        // CENTER COLUMN: Guess Input Card
        GlowingCardPanel guessCard = new GlowingCardPanel(GameTheme.CYAN, GameTheme.ORANGE);
        guessCard.setLayout(new BoxLayout(guessCard, BoxLayout.Y_AXIS));
        guessCard.setBorder(new EmptyBorder(26, 28, 26, 28));
        trackedAnimatedCards.add(guessCard);

        JLabel guessEyebrow = new JLabel("CHALLENGE ACTIVE");
        guessEyebrow.setFont(GameTheme.fontBold(12));
        guessEyebrow.setForeground(GameTheme.ORANGE);
        guessEyebrow.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel guessHeading = new JLabel("Enter your guess (1-100):");
        guessHeading.setFont(GameTheme.fontBold(23));
        guessHeading.setForeground(Color.WHITE);
        guessHeading.setAlignmentX(Component.CENTER_ALIGNMENT);

        guessField = new JTextField(8);
        guessField.setFont(GameTheme.fontBold(36));
        guessField.setForeground(GameTheme.CYAN);
        guessField.setCaretColor(GameTheme.ORANGE);
        guessField.setBackground(GameTheme.INPUT_BG);
        guessField.setHorizontalAlignment(JTextField.CENTER);
        guessField.setMaximumSize(new Dimension(240, 74));
        guessField.setPreferredSize(new Dimension(240, 74));
        guessField.setAlignmentX(Component.CENTER_ALIGNMENT);
        guessField.setBorder(new CompoundBorder(
                new LineBorder(GameTheme.ELECTRIC_BLUE, 2, true),
                new EmptyBorder(8, 16, 8, 16)));
        guessField.addActionListener(e -> submitGuess());

        guessButton = new NeonButton("SUBMIT GUESS", GameTheme.BLUE_ACCENT, new Color(37, 99, 235));
        guessButton.setIcon(VectorIcons.sendTargetIcon(18, Color.WHITE));
        guessButton.setClickSound(null); // submitGuess plays exact SUBMIT_GUESS / WRONG_GUESS sound
        guessButton.setFont(GameTheme.fontBold(16));
        guessButton.setMaximumSize(new Dimension(250, 54));
        guessButton.setPreferredSize(new Dimension(250, 54));
        guessButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        guessButton.addActionListener(e -> submitGuess());

        startButton = new NeonButton("START ROUND", GameTheme.ORANGE, new Color(217, 119, 6));
        startButton.setFont(GameTheme.fontBold(15));
        startButton.setMaximumSize(new Dimension(250, 48));
        startButton.setPreferredSize(new Dimension(250, 48));
        startButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        startButton.setVisible(false);
        startButton.addActionListener(e -> requestStartRound());

        JLabel rangeTip = new JLabel("Whole numbers from 1 to 100  •  Press Enter to submit", SwingConstants.CENTER);
        rangeTip.setFont(GameTheme.fontPlain(12));
        rangeTip.setForeground(GameTheme.TEXT_MUTED);
        rangeTip.setAlignmentX(Component.CENTER_ALIGNMENT);

        guessCard.add(Box.createVerticalGlue());
        guessCard.add(guessEyebrow);
        guessCard.add(Box.createVerticalStrut(6));
        guessCard.add(guessHeading);
        guessCard.add(Box.createVerticalStrut(22));
        guessCard.add(guessField);
        guessCard.add(Box.createVerticalStrut(20));
        guessCard.add(guessButton);
        guessCard.add(Box.createVerticalStrut(12));
        guessCard.add(startButton);
        guessCard.add(Box.createVerticalStrut(16));
        guessCard.add(rangeTip);
        guessCard.add(Box.createVerticalGlue());

        gbc.gridx = 1;
        gbc.weightx = 0.42;
        gbc.insets = new Insets(0, 0, 0, 14);
        arenaGrid.add(guessCard, gbc);

        // RIGHT COLUMN: Hint Panel + Mini Live Leaderboard
        GlowingCardPanel rightCard = new GlowingCardPanel(GameTheme.PURPLE, GameTheme.CYAN);
        rightCard.setLayout(new BorderLayout(0, 14));
        rightCard.setBorder(new EmptyBorder(20, 20, 18, 20));
        trackedAnimatedCards.add(rightCard);

        JPanel hintSection = new JPanel();
        hintSection.setOpaque(false);
        hintSection.setLayout(new BoxLayout(hintSection, BoxLayout.Y_AXIS));

        JLabel hintTitle = new JLabel("HINT & STATUS");
        hintTitle.setFont(GameTheme.fontBold(12));
        hintTitle.setForeground(GameTheme.TEXT_MUTED);
        hintTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        hintBadgeLabel = new JLabel("READY TO PLAY", SwingConstants.CENTER);
        hintBadgeLabel.setFont(GameTheme.fontBold(26));
        hintBadgeLabel.setForeground(GameTheme.CYAN);
        hintBadgeLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        messageLabel = new JLabel("<html><div style='text-align:center;width:230px;'>Find the hidden number!</div></html>", SwingConstants.CENTER);
        messageLabel.setFont(GameTheme.fontPlain(14));
        messageLabel.setForeground(GameTheme.TEXT_PRIMARY);
        messageLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        hintSection.add(hintTitle);
        hintSection.add(Box.createVerticalStrut(8));
        hintSection.add(hintBadgeLabel);
        hintSection.add(Box.createVerticalStrut(8));
        hintSection.add(messageLabel);

        // Mini Standings Preview inside right column
        JPanel miniBoardWrap = new JPanel(new BorderLayout(0, 8));
        miniBoardWrap.setOpaque(false);
        miniBoardWrap.setBorder(new CompoundBorder(
                new LineBorder(GameTheme.BORDER_SUBTLE, 1, true),
                new EmptyBorder(10, 12, 10, 12)));

        JLabel miniTitle = new JLabel("LIVE STANDINGS");
        miniTitle.setFont(GameTheme.fontBold(12));
        miniTitle.setForeground(GameTheme.GOLD);

        miniLeaderboardPanel = new JPanel();
        miniLeaderboardPanel.setOpaque(false);
        miniLeaderboardPanel.setLayout(new BoxLayout(miniLeaderboardPanel, BoxLayout.Y_AXIS));

        miniBoardWrap.add(miniTitle, BorderLayout.NORTH);
        miniBoardWrap.add(miniLeaderboardPanel, BorderLayout.CENTER);

        rightCard.add(hintSection, BorderLayout.NORTH);
        rightCard.add(miniBoardWrap, BorderLayout.CENTER);

        gbc.gridx = 2;
        gbc.weightx = 0.31;
        gbc.insets = new Insets(0, 0, 0, 0);
        arenaGrid.add(rightCard, gbc);

        panel.add(topBar, BorderLayout.NORTH);
        panel.add(arenaGrid, BorderLayout.CENTER);
        return panel;
    }

    // =========================================================================
    // 3. WINNER / ROUND RESULTS SCREEN
    // =========================================================================

    private JPanel createResultPanel() {
        SpaceBackdropPanel backdrop = new SpaceBackdropPanel(new BorderLayout());

        JLayeredPane layered = new JLayeredPane() {
            @Override
            public void doLayout() {
                for (Component c : getComponents()) {
                    c.setBounds(0, 0, getWidth(), getHeight());
                }
            }
        };

        JPanel contentLayer = new JPanel(new BorderLayout(16, 14));
        contentLayer.setOpaque(false);
        contentLayer.setBorder(new EmptyBorder(22, 34, 24, 34));

        // Top celebration hero: Trophy + Result Title + Subtitle
        JPanel hero = new JPanel();
        hero.setOpaque(false);
        hero.setLayout(new BoxLayout(hero, BoxLayout.Y_AXIS));

        BufferedImage rawTrophy = GameTheme.loadImage("trophy.jpg");
        BufferedImage featheredTrophy = GameTheme.createFeatheredArtwork(rawTrophy, 210, 140);
        resultTrophyLabel = new JLabel("", SwingConstants.CENTER);
        if (featheredTrophy != null) {
            resultTrophyLabel.setIcon(new ImageIcon(featheredTrophy));
        }
        resultTrophyLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        resultTitle = new JLabel("YOU WIN!", SwingConstants.CENTER);
        resultTitle.setFont(GameTheme.fontBold(42));
        resultTitle.setForeground(GameTheme.GOLD);
        resultTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        resultDetails = new JLabel("Round completed.", SwingConstants.CENTER);
        resultDetails.setFont(GameTheme.fontPlain(15));
        resultDetails.setForeground(GameTheme.TEXT_SECONDARY);
        resultDetails.setAlignmentX(Component.CENTER_ALIGNMENT);

        hero.add(resultTrophyLabel);
        hero.add(Box.createVerticalStrut(4));
        hero.add(resultTitle);
        hero.add(Box.createVerticalStrut(4));
        hero.add(resultDetails);

        // Middle: 4 Stat Cards + Mini Final Leaderboard
        JPanel middle = new JPanel(new BorderLayout(0, 14));
        middle.setOpaque(false);

        JPanel statsGrid = new JPanel(new GridLayout(1, 4, 14, 0));
        statsGrid.setOpaque(false);
        statsGrid.setMaximumSize(new Dimension(1020, 108));
        statsGrid.setPreferredSize(new Dimension(980, 102));

        statCorrectNumberValue = new JLabel("-", SwingConstants.CENTER);
        statWinnerValue = new JLabel("-", SwingConstants.CENTER);
        statScoreValue = new JLabel("-", SwingConstants.CENTER);
        statGuessesValue = new JLabel("-", SwingConstants.CENTER);

        statsGrid.add(createResultStatCard("CORRECT NUMBER", statCorrectNumberValue, GameTheme.CYAN));
        statsGrid.add(createResultStatCard("WINNER", statWinnerValue, GameTheme.GOLD));
        statsGrid.add(createResultStatCard("SCORE EARNED", statScoreValue, GameTheme.EMERALD));
        statsGrid.add(createResultStatCard("WINNING GUESSES", statGuessesValue, GameTheme.ORANGE));

        GlowingCardPanel standingsCard = new GlowingCardPanel(GameTheme.GOLD, GameTheme.PURPLE);
        standingsCard.setLayout(new BorderLayout(0, 8));
        standingsCard.setBorder(new EmptyBorder(14, 18, 14, 18));
        trackedAnimatedCards.add(standingsCard);

        JLabel boardHeading = new JLabel("FINAL ROUND STANDINGS");
        boardHeading.setFont(GameTheme.fontBold(14));
        boardHeading.setForeground(GameTheme.GOLD);

        resultLeaderboardMiniPanel = new JPanel();
        resultLeaderboardMiniPanel.setOpaque(false);
        resultLeaderboardMiniPanel.setLayout(new BoxLayout(resultLeaderboardMiniPanel, BoxLayout.Y_AXIS));

        JScrollPane miniScroll = new JScrollPane(resultLeaderboardMiniPanel);
        miniScroll.setOpaque(false);
        miniScroll.getViewport().setOpaque(false);
        miniScroll.setBorder(null);

        standingsCard.add(boardHeading, BorderLayout.NORTH);
        standingsCard.add(miniScroll, BorderLayout.CENTER);

        middle.add(statsGrid, BorderLayout.NORTH);
        middle.add(standingsCard, BorderLayout.CENTER);

        // Bottom: 4 Action Buttons + Host waiting text
        JPanel bottom = new JPanel(new BorderLayout(0, 8));
        bottom.setOpaque(false);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 2));
        actions.setOpaque(false);

        playAgainButton = new NeonButton("PLAY AGAIN", GameTheme.ORANGE, new Color(217, 119, 6));
        playAgainButton.setPreferredSize(new Dimension(170, 48));
        playAgainButton.addActionListener(e -> {
            if (soloMode) {
                startSoloRound();
                showScreen("GAME");
            } else {
                requestStartRound();
            }
        });

        NeonButton viewLeaderboardBtn = new NeonButton("VIEW LEADERBOARD", GameTheme.GOLD_DARK, new Color(161, 98, 7));
        viewLeaderboardBtn.setIcon(VectorIcons.trophyIcon(17, Color.WHITE));
        viewLeaderboardBtn.setPreferredSize(new Dimension(205, 48));
        viewLeaderboardBtn.addActionListener(e -> openLeaderboard("RESULT"));

        resultHistoryButton = new NeonButton("MATCH HISTORY", GameTheme.PURPLE, new Color(109, 40, 217));
        resultHistoryButton.setIcon(VectorIcons.historyIcon(17, Color.WHITE));
        resultHistoryButton.setPreferredSize(new Dimension(180, 48));
        resultHistoryButton.addActionListener(e -> requestMatchHistory());

        NeonButton homeButton = new NeonButton("BACK TO HOME", new Color(75, 86, 136), new Color(48, 56, 94));
        homeButton.setIcon(VectorIcons.backArrowIcon(16, Color.WHITE));
        homeButton.setPreferredSize(new Dimension(175, 48));
        homeButton.addActionListener(e -> leaveGame());

        actions.add(playAgainButton);
        actions.add(viewLeaderboardBtn);
        actions.add(resultHistoryButton);
        actions.add(homeButton);

        resultWaitingLabel = new JLabel("Waiting for the host to start the next round.", SwingConstants.CENTER);
        resultWaitingLabel.setFont(GameTheme.fontPlain(13));
        resultWaitingLabel.setForeground(GameTheme.TEXT_SECONDARY);

        bottom.add(actions, BorderLayout.CENTER);
        bottom.add(resultWaitingLabel, BorderLayout.SOUTH);

        contentLayer.add(hero, BorderLayout.NORTH);
        contentLayer.add(middle, BorderLayout.CENTER);
        contentLayer.add(bottom, BorderLayout.SOUTH);

        confettiOverlay = new ConfettiOverlay();

        layered.add(contentLayer, JLayeredPane.DEFAULT_LAYER);
        layered.add(confettiOverlay, JLayeredPane.PALETTE_LAYER);

        backdrop.add(layered, BorderLayout.CENTER);
        return backdrop;
    }

    private JPanel createResultStatCard(String label, JLabel valueLabel, Color accent) {
        GlowingCardPanel card = new GlowingCardPanel(accent, GameTheme.PURPLE);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(14, 12, 14, 12));
        trackedAnimatedCards.add(card);

        JLabel title = new JLabel(label, SwingConstants.CENTER);
        title.setFont(GameTheme.fontBold(11));
        title.setForeground(GameTheme.TEXT_MUTED);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        valueLabel.setFont(GameTheme.fontBold(22));
        valueLabel.setForeground(accent);
        valueLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        card.add(Box.createVerticalGlue());
        card.add(title);
        card.add(Box.createVerticalStrut(6));
        card.add(valueLabel);
        card.add(Box.createVerticalGlue());
        return card;
    }

    // =========================================================================
    // SCREEN NAVIGATION & TRANSITIONS
    // =========================================================================

    private void installFadeTransition() {
        fadeOverlay = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (fadeAlpha > 0) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setComposite(AlphaComposite.SrcOver.derive(fadeAlpha / 255f));
                    g2.setColor(GameTheme.BG_DEEP);
                    g2.fillRect(0, 0, getWidth(), getHeight());
                    g2.dispose();
                }
            }
        };
        fadeOverlay.setOpaque(false);
        setGlassPane(fadeOverlay);
        fadeOverlay.setVisible(false);
    }

    private void showScreen(String cardName) {
        // Server broadcasts STATE every second. Do not replay transition if already on this screen.
        if (cardName.equals(currentScreen)) {
            return;
        }

        if (!"RESULT".equals(cardName) && confettiOverlay != null) {
            confettiOverlay.stopCelebration();
        }

        currentScreen = cardName;
        cardLayout.show(mainPanel, cardName);

        if (fadeTimer != null && fadeTimer.isRunning()) {
            fadeTimer.stop();
        }

        if (!GameTheme.isAnimationsEnabled()) {
            fadeOverlay.setVisible(false);
            return;
        }

        fadeAlpha = 42;
        fadeOverlay.setVisible(true);
        fadeOverlay.repaint();

        fadeTimer = new Timer(16, e -> {
            fadeAlpha -= 8;
            if (fadeAlpha <= 0) {
                fadeAlpha = 0;
                fadeTimer.stop();
                fadeOverlay.setVisible(false);
            } else {
                fadeOverlay.repaint();
            }
        });
        fadeTimer.start();
    }

    private void showHowToPlay() {
        showScreen("HOW_TO_PLAY");
    }

    private void openLeaderboard(String backTo) {
        returnScreen = backTo;
        SoundManager.getInstance().play(SoundManager.SoundEffect.LEADERBOARD_OPEN);
        showScreen("LEADERBOARD");
    }

    private void openSettings(String backTo) {
        returnScreen = backTo;
        settingsScreen.refreshControls();
        showScreen("SETTINGS");
    }

    private void refreshAnimationStates() {
        for (GlowingCardPanel card : trackedAnimatedCards) {
            card.refreshAnimationState();
        }
        if (timerRingPanel != null) timerRingPanel.syncTimer();
        if (confettiOverlay != null) confettiOverlay.syncTimer();
    }

    // =========================================================================
    // TIMER & HINT HELPERS
    // =========================================================================

    private void updateTimerDisplay(int seconds, boolean active) {
        timerRingPanel.setTime(seconds, 60, active);
    }

    private void setHintMessage(String text) {
        if (text == null) text = "";
        String lower = text.toLowerCase(Locale.ROOT);

        if (lower.contains("too low")) {
            hintBadgeLabel.setText("TOO LOW!");
            hintBadgeLabel.setForeground(GameTheme.CYAN);
            SoundManager.getInstance().play(SoundManager.SoundEffect.WRONG_GUESS);
        } else if (lower.contains("too high")) {
            hintBadgeLabel.setText("TOO HIGH!");
            hintBadgeLabel.setForeground(GameTheme.ORANGE);
            SoundManager.getInstance().play(SoundManager.SoundEffect.WRONG_GUESS);
        } else if (lower.contains("valid number") || lower.contains("between 1 and 100")) {
            hintBadgeLabel.setText("INVALID INPUT");
            hintBadgeLabel.setForeground(GameTheme.CRIMSON);
            SoundManager.getInstance().play(SoundManager.SoundEffect.WRONG_GUESS);
        } else if (lower.contains("guessed correctly")) {
            hintBadgeLabel.setText("WINNER FOUND!");
            hintBadgeLabel.setForeground(GameTheme.GOLD);
        } else if (lower.contains("started")) {
            hintBadgeLabel.setText("ROUND LIVE!");
            hintBadgeLabel.setForeground(GameTheme.EMERALD);
        } else if (lower.contains("disconnected") || lower.contains("lost")) {
            hintBadgeLabel.setText("DISCONNECTED");
            hintBadgeLabel.setForeground(GameTheme.CRIMSON);
        } else if (lower.contains("waiting")) {
            hintBadgeLabel.setText("WAITING");
            hintBadgeLabel.setForeground(GameTheme.PURPLE);
        } else {
            hintBadgeLabel.setText("ARENA LOG");
            hintBadgeLabel.setForeground(GameTheme.ELECTRIC_BLUE);
        }

        messageLabel.setText("<html><div style='text-align:center;width:240px;'>"
                + escapeHtml(text) + "</div></html>");
    }

    // =========================================================================
    // SOLO PLAY (PRESERVES ORIGINAL LOGIC)
    // =========================================================================

    private void startSoloGame() {
        disconnect();
        host = false;
        soloMode = true;
        gameHistoryButton.setVisible(true);
        resultHistoryButton.setVisible(true);
        playAgainButton.setVisible(true);
        playAgainButton.setText("PLAY AGAIN");

        soloScore = 0;
        soloAttempts = 0;
        soloTotalAttempts = 0;
        roundCompleted = false;

        arenaModeBadge.setText("SOLO PLAY ARENA");
        arenaModeBadge.setForeground(GameTheme.ELECTRIC_BLUE);
        arenaPlayersBadge.setText("Practice Mode  •  1 Player");

        updateSoloStandings();
        showScreen("GAME");
        startSoloRound();
    }

    private void startSoloRound() {
        roundCompleted = false;
        secretNumber = random.nextInt(100) + 1;
        soloSeconds = 60;
        soloAttempts = 0;
        updateTimerDisplay(60, true);
        guessField.setText("");
        guessField.setEnabled(true);
        guessButton.setEnabled(true);
        startButton.setVisible(false);
        hintBadgeLabel.setText("GOOD LUCK!");
        hintBadgeLabel.setForeground(GameTheme.CYAN);
        messageLabel.setText("<html><div style='text-align:center;width:240px;'>Find the hidden number between 1 and 100!</div></html>");
        updateSoloStandings();
        SoundManager.getInstance().play(SoundManager.SoundEffect.ROUND_START);
        SwingUtilities.invokeLater(() -> guessField.requestFocusInWindow());

        if (soloTimer != null) soloTimer.stop();

        soloTimer = new Timer(1000, e -> {
            soloSeconds--;
            updateTimerDisplay(soloSeconds, soloSeconds > 0);

            if (soloSeconds <= 0) {
                soloTimer.stop();
                guessField.setEnabled(false);
                guessButton.setEnabled(false);
                SoundManager.getInstance().play(SoundManager.SoundEffect.TIMEOUT);
                showSoloResult(false);
            }
        });
        soloTimer.start();
    }

    private void checkSoloGuess(int guess) {
        if (soloTimer == null || !soloTimer.isRunning()) {
            setHintMessage("Start a new Solo Play round first.");
            return;
        }

        soloAttempts++;
        soloTotalAttempts++;
        updateSoloStandings();

        if (guess == secretNumber) {
            soloScore += 100;
            soloTimer.stop();
            guessField.setEnabled(false);
            guessButton.setEnabled(false);
            updateSoloStandings();
            SoundManager.getInstance().play(SoundManager.SoundEffect.CORRECT_GUESS);
            SoundManager.getInstance().play(SoundManager.SoundEffect.VICTORY_WIN);
            showSoloResult(true);
        } else if (guess < secretNumber) {
            setHintMessage("Too low! Try a higher number.");
        } else {
            setHintMessage("Too high! Try a lower number.");
        }
    }

    private void updateSoloStandings() {
        leaderboardModel.clear();
        leaderboardModel.addElement("Your score: " + soloScore);

        currentLeaderboardRows.clear();
        String name = (savedPlayerName == null || savedPlayerName.isEmpty()) ? "Solo Player" : savedPlayerName;
        currentLeaderboardRows.add(new LeaderboardPanel.RowData(
                1, "SOLO", name, soloScore, soloTotalAttempts, soloAttempts, true, false, true));

        arenaSelfStatsLabel.setText("<html><div style='text-align:center;'>Score: " + soloScore
                + " pts<br>Guesses This Round: " + soloAttempts + "</div></html>");

        leaderboardScreen.setRows(currentLeaderboardRows, true);
        refreshMiniStandings();
    }

    private void showSoloResult(boolean won) {
        // A round can finish only once; this also prevents duplicate history entries.
        if (roundCompleted) return;
        roundCompleted = true;
        saveSoloMatchRecord(won);

        if (won) {
            String details = "Correct number: " + secretNumber
                    + "  •  +100 points  •  Guesses: " + soloAttempts;
            populateResultScreen(
                    "YOU WIN!", details, true, true,
                    String.valueOf(secretNumber),
                    savedPlayerName.isEmpty() ? "You (Solo)" : savedPlayerName,
                    "+100 pts (Total: " + soloScore + ")",
                    String.valueOf(soloAttempts),
                    "Ready for another round whenever you are!");
        } else {
            String details = "The correct number was " + secretNumber
                    + ". Your score: " + soloScore + " | Guesses: " + soloAttempts;
            populateResultScreen(
                    "TIME'S UP!", details, false, false,
                    String.valueOf(secretNumber),
                    "No Winner",
                    "0 pts (Total: " + soloScore + ")",
                    String.valueOf(soloAttempts),
                    "Better luck next round! Click Play Again to retry.");
        }
    }

    // =========================================================================
    // HOST / JOIN MULTIPLAYER FLOW (PRESERVES EXISTING PROTOCOL)
    // =========================================================================

    private void hostGame() {
        String lanIp = detectLocalLanIp();
        GameDialogs.MultiplayerConfig config = GameDialogs.showMultiplayerSetup(
                this, true, savedPlayerName, savedHostIp, lanIp);
        if (config == null) return;

        savedPlayerName = config.playerName;
        savedHostIp = config.hostIp;

        if (config.startLocalServer && !ensureLocalServerRunning()) {
            GameDialogs.showMessage(this,
                    "SERVER START ERROR",
                    "BrainBattle could not start or reach the local server on port 5000.\n"
                            + "Check whether another application is using this port, then try again.",
                    GameTheme.CRIMSON);
            return;
        }

        host = true;
        soloMode = false;
        connectToServer(config.hostIp, config.playerName);
    }

    private void joinGame() {
        GameDialogs.MultiplayerConfig config = GameDialogs.showMultiplayerSetup(
                this, false, savedPlayerName, savedJoinIp, null);
        if (config == null) return;

        savedPlayerName = config.playerName;
        savedJoinIp = config.hostIp;
        host = false;
        soloMode = false;
        connectToServer(config.hostIp, config.playerName);
    }

    private boolean ensureLocalServerRunning() {
        if (isPortInUse("127.0.0.1", 5000)) {
            embeddedServerStarted = true;
            return true;
        }

        if (!embeddedServerStarted) {
            embeddedServerStarted = true;
            Thread serverThread = new Thread(() -> {
                new BrainBattleServer().startServer();
            }, "BrainBattle-EmbeddedServer");
            serverThread.setDaemon(true);
            serverThread.start();
        }

        // Give the embedded server time to bind port 5000 before connecting.
        long deadline = System.currentTimeMillis() + 3000L;
        while (System.currentTimeMillis() < deadline) {
            if (isPortInUse("127.0.0.1", 5000)) return true;
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
        boolean available = isPortInUse("127.0.0.1", 5000);
        if (!available) embeddedServerStarted = false;
        return available;
    }

    private boolean isPortInUse(String hostAddr, int port) {
        try (Socket test = new Socket()) {
            test.connect(new InetSocketAddress(hostAddr, port), 180);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private String detectLocalLanIp() {
        try {
            Enumeration<NetworkInterface> ifaces = NetworkInterface.getNetworkInterfaces();
            while (ifaces.hasMoreElements()) {
                NetworkInterface ni = ifaces.nextElement();
                if (!ni.isUp() || ni.isLoopback() || ni.isVirtual()) continue;
                Enumeration<InetAddress> addrs = ni.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress addr = addrs.nextElement();
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                        return addr.getHostAddress();
                    }
                }
            }
        } catch (SocketException ignored) {}
        return "127.0.0.1";
    }

    private void connectToServer(String ip, String name) {
        boolean requestedHost = host;
        disconnect();
        host = requestedHost;
        gameHistoryButton.setVisible(true);
        resultHistoryButton.setVisible(true);
        lastRoundStatus = "";
        roundCompleted = false;
        playerId = null;
        previousConnectedCount = -1;
        previousRoundActiveState = false;

        try {
            socket = new Socket();
            socket.connect(new InetSocketAddress(ip, 5000), 5000);

            input = new BufferedReader(new InputStreamReader(
                    socket.getInputStream(), StandardCharsets.UTF_8));
            output = new PrintWriter(new OutputStreamWriter(
                    socket.getOutputStream(), StandardCharsets.UTF_8), true);

            connected = true;
            output.println("JOIN|" + encode(name));

            arenaModeBadge.setText("MULTIPLAYER ARENA  •  " + ip);
            arenaModeBadge.setForeground(GameTheme.EMERALD);
            arenaPlayersBadge.setText("Connecting as " + name + "...");
            arenaSelfStatsLabel.setText("<html><div style='text-align:center;'>Player: "
                    + escapeHtml(name) + "<br>Connecting...</div></html>");

            updateTimerDisplay(60, false);
            startButton.setVisible(false);
            guessField.setEnabled(false);
            guessButton.setEnabled(false);
            setHintMessage("Connecting to BrainBattle server...");
            showScreen("GAME");

            Socket currentSocket = socket;
            BufferedReader currentInput = input;
            Thread listener = new Thread(
                    () -> listenForServer(currentSocket, currentInput),
                    "BrainBattle-ServerListener");
            listener.setDaemon(true);
            listener.start();

        } catch (IOException e) {
            disconnect();
            host = false;
            GameDialogs.showMessage(this,
                    "CONNECTION ERROR",
                    "Connection failed! Check the server IP and ensure BrainBattleServer is running on port 5000.\n\n"
                            + e.getMessage(),
                    GameTheme.CRIMSON);
        }
    }

    private void listenForServer(Socket currentSocket, BufferedReader currentInput) {
        try {
            String message;
            while (connected && (message = currentInput.readLine()) != null) {
                final String received = message;
                SwingUtilities.invokeLater(() -> {
                    if (socket == currentSocket) processServerMessage(received);
                });
            }
        } catch (IOException ignored) {
            // Normal close
        }

        SwingUtilities.invokeLater(() -> {
            if (socket == currentSocket && connected) {
                connected = false;
                multiplayerRoundActive = false;
                guessField.setEnabled(false);
                guessButton.setEnabled(false);
                startButton.setVisible(false);
                playAgainButton.setVisible(false);
                setHintMessage("Disconnected from server.");
                arenaPlayersBadge.setText("Connection lost");
                resultWaitingLabel.setText("Connection to the server was lost.");
                SoundManager.getInstance().play(SoundManager.SoundEffect.PLAYER_LEAVE);
            }
        });
    }

    // =========================================================================
    // SERVER PROTOCOL HANDLER (100% PRESERVED)
    // =========================================================================

    private void processServerMessage(String message) {
        String[] parts = message.split("\\|", 7);
        if (parts.length == 0) return;

        switch (parts[0]) {
            case "WELCOME":
                if (parts.length >= 2) {
                    playerId = parts[1];
                    setHintMessage("Welcome! Your ID: " + playerId);
                }
                break;

            case "MESSAGE":
                if (parts.length >= 2) {
                    String decoded = decode(parts[1]);
                    if (decoded.contains("joined BrainBattle!")) {
                        SoundManager.getInstance().play(SoundManager.SoundEffect.PLAYER_JOIN);
                    } else if (decoded.contains("left the game.") || decoded.contains("Host disconnected.")) {
                        SoundManager.getInstance().play(SoundManager.SoundEffect.PLAYER_LEAVE);
                    }
                    setHintMessage(decoded);
                }
                break;

            case "STATE":
                if (parts.length >= 7) updateGameState(parts);
                break;

            case "HISTORY":
                if (parts.length >= 2) {
                    showMatchHistory(decode(parts[1]));
                }
                break;

            case "ERROR":
                if (parts.length >= 2) setHintMessage(parts[1]);
                break;

            default:
                break;
        }
    }

    private void updateGameState(String[] parts) {
        int seconds;
        try {
            seconds = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            return;
        }

        boolean active = "1".equals(parts[2]);
        updateTimerDisplay(seconds, active);

        String roundStatus = decode(parts[3]);
        String data = parts[4];

        hostPlayerId = parts[5];
        try {
            currentRoundNumber = Integer.parseInt(parts[6]);
        } catch (NumberFormatException ignored) {
            currentRoundNumber = 0;
        }

        host = playerId != null && playerId.equals(hostPlayerId);
        multiplayerRoundActive = active;

        updateLeaderboard(data);

        // Detect round start sound transition
        if (active && !previousRoundActiveState) {
            SoundManager.getInstance().play(SoundManager.SoundEffect.ROUND_START);
            guessField.setText("");
            SwingUtilities.invokeLater(() -> guessField.requestFocusInWindow());
        }
        previousRoundActiveState = active;

        if (active) {
            roundCompleted = false;
            guessField.setEnabled(true);
            guessButton.setEnabled(true);
            startButton.setVisible(false);
            playAgainButton.setVisible(false);
            resultWaitingLabel.setText("Round " + currentRoundNumber + " is in progress.");
            if (!roundStatus.equals(lastRoundStatus)) {
                setHintMessage(roundStatus);
                lastRoundStatus = roundStatus;
            }
            if (!"LEADERBOARD".equals(currentScreen)
                    && !"HISTORY".equals(currentScreen)
                    && !"SETTINGS".equals(currentScreen)) {
                showScreen("GAME");
            }
            return;
        }

        guessField.setEnabled(false);
        guessButton.setEnabled(false);
        startButton.setVisible(host);

        boolean completed = roundStatus.startsWith("Time is up!")
                || roundStatus.contains("guessed correctly and earned 100 points!");

        if (completed) {
            boolean newlyCompleted = !roundCompleted || !roundStatus.equals(lastRoundStatus);
            roundCompleted = true;
            if (newlyCompleted) {
                lastRoundStatus = roundStatus;
                showMultiplayerResult(roundStatus);
            } else {
                // Keep Play Again host permission & waiting text synced dynamically if host transferred!
                playAgainButton.setVisible(host);
                resultWaitingLabel.setText(host
                        ? "You are the host. Start the next round whenever everyone is ready."
                        : "Waiting for the host (" + hostPlayerId + ") to start the next round.");
            }
        } else {
            roundCompleted = false;
            startButton.setText("START ROUND");
            if (!roundStatus.equals(lastRoundStatus)) {
                setHintMessage(roundStatus);
                lastRoundStatus = roundStatus;
            }
            if (!"LEADERBOARD".equals(currentScreen)
                    && !"HISTORY".equals(currentScreen)
                    && !"SETTINGS".equals(currentScreen)) {
                showScreen("GAME");
            }
        }
    }

    private void updateLeaderboard(String data) {
        leaderboardModel.clear();
        currentLeaderboardRows.clear();

        if (data == null || data.isEmpty()) {
            leaderboardModel.addElement("Waiting for players...");
            leaderboardScreen.setRows(currentLeaderboardRows, false);
            refreshMiniStandings();
            return;
        }

        int onlineCount = 0;
        LeaderboardPanel.RowData selfRow = null;

        String[] rows = data.split(";");
        for (String row : rows) {
            String[] details = row.split(",", 7);
            if (details.length != 7) continue;

            int rank = parseIntSafe(details[0], 0);
            String id = details[1];
            int score = parseIntSafe(details[2], 0);
            int totalAttempts = parseIntSafe(details[3], 0);
            int roundAttempts = parseIntSafe(details[4], 0);
            boolean isConnected = "1".equals(details[5]);
            String username = decode(details[6]);

            if (isConnected) onlineCount++;

            boolean isHostRow = id.equals(hostPlayerId);
            boolean isSelfRow = id.equals(playerId);

            LeaderboardPanel.RowData rowData = new LeaderboardPanel.RowData(
                    rank, id, username, score, totalAttempts, roundAttempts,
                    isConnected, isHostRow, isSelfRow);
            currentLeaderboardRows.add(rowData);
            if (isSelfRow) selfRow = rowData;

            String role = isHostRow ? "  • HOST" : "";
            String connection = isConnected ? "" : "  • OFFLINE";
            String display = rank + ". " + username + " [" + id + "]"
                    + role + connection + "  |  " + score + " pts"
                    + "  |  Total Guesses: " + totalAttempts
                    + "  |  Guesses This Round: " + roundAttempts;
            leaderboardModel.addElement(display);
        }

        // Update Arena header & left card stats dynamically
        String roundTag = currentRoundNumber > 0 ? ("Round #" + currentRoundNumber) : "Lobby";
        arenaPlayersBadge.setText(roundTag + "  •  Connected Players: " + onlineCount
                + (host ? "  •  YOU ARE HOST" : "  •  Host: " + hostPlayerId));

        if (selfRow != null) {
            arenaSelfStatsLabel.setText("<html><div style='text-align:center;'>"
                    + escapeHtml(selfRow.username) + " [" + escapeHtml(selfRow.playerId) + "]"
                    + (selfRow.isHost ? " • HOST" : "")
                    + "<br>Score: " + selfRow.score + " pts  |  Round Guesses: " + selfRow.roundAttempts
                    + "</div></html>");
        }

        previousConnectedCount = onlineCount;
        leaderboardScreen.setRows(currentLeaderboardRows, false);
        refreshMiniStandings();
    }

    private void refreshMiniStandings() {
        miniLeaderboardPanel.removeAll();
        if (currentLeaderboardRows.isEmpty()) {
            JLabel waitLbl = new JLabel("Waiting for players...");
            waitLbl.setFont(GameTheme.fontPlain(13));
            waitLbl.setForeground(GameTheme.TEXT_MUTED);
            miniLeaderboardPanel.add(waitLbl);
        } else {
            int limit = Math.min(6, currentLeaderboardRows.size());
            for (int i = 0; i < limit; i++) {
                LeaderboardPanel.RowData r = currentLeaderboardRows.get(i);
                JPanel row = new JPanel(new BorderLayout(8, 0));
                row.setOpaque(false);
                row.setBorder(new EmptyBorder(5, 4, 5, 4));
                row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));

                String tag = r.isHost ? " [HOST]" : "";
                String off = r.connected ? "" : " (OFFLINE)";
                JLabel left = new JLabel("#" + r.rank + " " + r.username + " [" + r.playerId + "]" + tag + off);
                left.setFont(GameTheme.fontBold(12));
                left.setForeground(r.rank == 1 ? GameTheme.GOLD
                        : (!r.connected ? GameTheme.TEXT_MUTED
                        : (r.isSelf ? GameTheme.CYAN : GameTheme.TEXT_PRIMARY)));
                if (r.rank == 1) {
                    left.setIcon(VectorIcons.crownIcon(14, GameTheme.GOLD));
                    left.setIconTextGap(5);
                }

                JLabel right = new JLabel(r.score + " pts");
                right.setFont(GameTheme.fontBold(12));
                right.setForeground(r.rank == 1 ? GameTheme.GOLD : GameTheme.CYAN);

                row.add(left, BorderLayout.CENTER);
                row.add(right, BorderLayout.EAST);
                miniLeaderboardPanel.add(row);
            }
        }
        miniLeaderboardPanel.revalidate();
        miniLeaderboardPanel.repaint();

        // Also update Result screen mini leaderboard
        // if (resultLeaderboardMiniPanel != null) {
        //     resultLeaderboardMiniPanel.removeAll();
        //     for (LeaderboardPanel.RowData r : currentLeaderboardRows) {
        //         JPanel row = new JPanel(new BorderLayout(10, 0));
        //         row.setOpaque(false);
        //         row.setBorder(new EmptyBorder(5, 6, 5, 6));
        //         row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));

        //         String badges = (r.isHost ? " • HOST" : "")
        //                 + (r.isSelf ? " • YOU" : "")
        //                 + (!r.connected ? " • OFFLINE" : "");
        //         JLabel left = new JLabel("#" + r.rank + "  " + r.username + " [" + r.playerId + "]" + badges);
        //         left.setFont(GameTheme.fontBold(13));
        //         left.setForeground(r.rank == 1 ? GameTheme.GOLD
        //                 : (r.isSelf ? GameTheme.CYAN : GameTheme.TEXT_PRIMARY));
        //         if (r.rank == 1) {
        //             left.setIcon(VectorIcons.crownIcon(15, GameTheme.GOLD));
        //             left.setIconTextGap(6);
        //         }

        //         JLabel right = new JLabel("Round: " + r.roundAttempts + "  |  Total: " + r.totalAttempts + "  |  " + r.score + " pts");
        //         right.setFont(GameTheme.fontBold(13));
        //         right.setForeground(r.rank == 1 ? GameTheme.GOLD : GameTheme.TEXT_SECONDARY);

        //         row.add(left, BorderLayout.CENTER);
        //         row.add(right, BorderLayout.EAST);
        //         resultLeaderboardMiniPanel.add(row);
        //     }
        //     resultLeaderboardMiniPanel.revalidate();
        //     resultLeaderboardMiniPanel.repaint();
        // }

    }

    private void showMultiplayerResult(String status) {
        boolean timedOut = status.startsWith("Time is up!");
        if (timedOut) {
            SoundManager.getInstance().play(SoundManager.SoundEffect.TIMEOUT);
            String correctNum = extractMatch(status, "The correct number was (\\d+)", "-");
            populateResultScreen(
                    "TIME'S UP!",
                    status,
                    false,
                    false,
                    correctNum,
                    "No Winner",
                    "0 pts",
                    "—",
                    host ? "You are the host. Start the next round whenever everyone is ready."
                            : "Waiting for the host to start the next round.");
        } else {
            // Format: "<username> (<playerId>) guessed correctly and earned 100 points! Correct number: <num>. Winning guesses this round: <attempts>."
            String winnerNameAndId = extractMatch(status, "^(.*?\\([^)]+\\)) guessed correctly", "Winner");
            String winnerId = extractMatch(status, "\\((P\\d+)\\) guessed correctly", "");
            String correctNum = extractMatch(status, "Correct number:\\s*(\\d+)", "-");
            String winGuesses = extractMatch(status, "Winning guesses this round:\\s*(\\d+)", "-");

            boolean iWon = playerId != null && playerId.equals(winnerId);
            if (iWon) {
                SoundManager.getInstance().play(SoundManager.SoundEffect.CORRECT_GUESS);
            }
            SoundManager.getInstance().play(SoundManager.SoundEffect.VICTORY_WIN);

            populateResultScreen(
                    iWon ? "YOU WIN!" : "ROUND WINNER!",
                    status,
                    true,
                    true,
                    correctNum,
                    winnerNameAndId,
                    "+100 pts",
                    winGuesses,
                    host ? "You are the host. Start the next round whenever everyone is ready."
                            : "Waiting for the host to start the next round.");
        }

        playAgainButton.setVisible(host);
        playAgainButton.setText("PLAY AGAIN");
    }

    private void populateResultScreen(
            String title, String details, boolean hasWinner, boolean celebrate,
            String correctNum, String winnerText, String scoreText,
            String guessesText, String waitingText) {

        resultTitle.setText(title);
        resultTitle.setForeground(hasWinner ? GameTheme.GOLD : GameTheme.ORANGE);
        resultDetails.setText("<html><div style='text-align:center;width:720px;'>"
                + escapeHtml(details) + "</div></html>");

        statCorrectNumberValue.setText(correctNum);
        statWinnerValue.setText(winnerText);
        statScoreValue.setText(scoreText);
        statGuessesValue.setText(guessesText);
        // Show congratulations instead of Final Round Standings table
if (resultLeaderboardMiniPanel != null) {
    resultLeaderboardMiniPanel.removeAll();
    resultLeaderboardMiniPanel.setLayout(
            new BoxLayout(resultLeaderboardMiniPanel, BoxLayout.Y_AXIS));

    JLabel congratulationsLabel = new JLabel("CONGRATULATIONS!");
    congratulationsLabel.setFont(GameTheme.fontBold(28));
    congratulationsLabel.setForeground(GameTheme.GOLD);
    congratulationsLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

    JLabel winnerNameLabel = new JLabel(winnerText);
    winnerNameLabel.setFont(GameTheme.fontBold(32));
    winnerNameLabel.setForeground(GameTheme.CYAN);
    winnerNameLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

    resultLeaderboardMiniPanel.add(Box.createVerticalGlue());
    resultLeaderboardMiniPanel.add(congratulationsLabel);
    resultLeaderboardMiniPanel.add(Box.createVerticalStrut(12));
    resultLeaderboardMiniPanel.add(winnerNameLabel);
    resultLeaderboardMiniPanel.add(Box.createVerticalGlue());

    resultLeaderboardMiniPanel.revalidate();
    resultLeaderboardMiniPanel.repaint();
}
    // ..new
        resultWaitingLabel.setText(waitingText);
        resultTrophyLabel.setVisible(hasWinner);

        showScreen("RESULT");
        if (celebrate && confettiOverlay != null) {
            confettiOverlay.startCelebration();
        } else if (confettiOverlay != null) {
            confettiOverlay.stopCelebration();
        }
    }

    // =========================================================================
    // USER ACTIONS
    // =========================================================================

    private void requestStartRound() {
        if (soloMode) {
            startSoloRound();
            showScreen("GAME");
            return;
        }

        if (output != null && connected && host) {
            output.println("START");
        }
    }

    private void submitGuess() {
        String value = guessField.getText().trim();
        int guess;

        try {
            guess = Integer.parseInt(value);
        } catch (NumberFormatException e) {
            setHintMessage("Please enter a valid number.");
            guessField.requestFocusInWindow();
            guessField.selectAll();
            return;
        }

        if (guess < 1 || guess > 100) {
            setHintMessage("Enter a number between 1 and 100.");
            guessField.requestFocusInWindow();
            guessField.selectAll();
            return;
        }

        if (connected && output != null) {
            if (!multiplayerRoundActive) {
                setHintMessage("Wait for the host to start a round.");
                return;
            }
            SoundManager.getInstance().play(SoundManager.SoundEffect.SUBMIT_GUESS);
            output.println("GUESS|" + guess);
        } else if (soloMode) {
            SoundManager.getInstance().play(SoundManager.SoundEffect.SUBMIT_GUESS);
            checkSoloGuess(guess);
        } else {
            setHintMessage("You are not connected to a game.");
        }

        guessField.setText("");
        guessField.requestFocusInWindow();
    }

    private void requestMatchHistory() {
        if (soloMode) {
            List<MatchRecord> records = loadSoloMatchHistory();
            StringBuilder historyText = new StringBuilder();

            for (int i = records.size() - 1; i >= 0; i--) {
                if (historyText.length() > 0) historyText.append("\n\n");
                historyText.append(records.get(i).toDisplayString());
            }

            if (historyText.length() == 0) {
                historyText.append("No completed rounds have been saved yet.");
            }
            showMatchHistory(historyText.toString());
            return;
        }

        if (connected && output != null) {
            output.println("HISTORY");
        } else {
            GameDialogs.showMessage(this,
                    "MATCH HISTORY",
                    "Connect to a multiplayer game to view Match History.",
                    GameTheme.CYAN);
        }
    }

    @SuppressWarnings("unchecked")
    private List<MatchRecord> loadSoloMatchHistory() {
        Path historyFile = BrainBattleStorage.getSoloHistoryFile();
        if (!Files.exists(historyFile)) return new ArrayList<>();

        try (ObjectInputStream inputStream = new ObjectInputStream(Files.newInputStream(historyFile))) {
            Object saved = inputStream.readObject();
            if (saved instanceof ArrayList<?>) {
                List<MatchRecord> records = new ArrayList<>();
                for (Object item : (ArrayList<?>) saved) {
                    if (item instanceof MatchRecord) records.add((MatchRecord) item);
                }
                return records;
            }
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("Could not load Solo Match History: " + e.getMessage());
        }
        return new ArrayList<>();
    }

    private void saveSoloMatchRecord(boolean won) {
        List<MatchRecord> records = loadSoloMatchHistory();
        int nextRound = records.size() + 1;
        String playerName = (savedPlayerName == null || savedPlayerName.isBlank())
                ? "Solo Player" : savedPlayerName;

        records.add(new MatchRecord(
                nextRound,
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a")),
                won ? playerName : "",
                won ? "SOLO" : "",
                secretNumber,
                won ? soloAttempts : 0,
                !won,
                "SOLO"));

        Path historyFile = BrainBattleStorage.getSoloHistoryFile();
        Path temporaryFile = historyFile.resolveSibling(historyFile.getFileName() + ".tmp");

        try (ObjectOutputStream outputStream = new ObjectOutputStream(Files.newOutputStream(temporaryFile))) {
            outputStream.writeObject(new ArrayList<>(records));
        } catch (IOException e) {
            System.err.println("Could not save Solo Match History: " + e.getMessage());
            try {
                Files.deleteIfExists(temporaryFile);
            } catch (IOException ignored) {}
            return;
        }

        try {
            Files.move(temporaryFile, historyFile,
                    StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            try {
                Files.move(temporaryFile, historyFile, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException moveError) {
                System.err.println("Could not finish saving Solo Match History: " + moveError.getMessage());
            }
        } catch (IOException e) {
            System.err.println("Could not finish saving Solo Match History: " + e.getMessage());
        }
    }

    private void showMatchHistory(String history) {
        if (!"HISTORY".equals(currentScreen)) {
            returnScreen = currentScreen;
        }
        matchHistoryScreen.setHistoryText(history);
        SoundManager.getInstance().play(SoundManager.SoundEffect.MATCH_HISTORY_OPEN);
        showScreen("HISTORY");
    }

    private void leaveGame() {
        boolean confirmed = GameDialogs.showConfirm(
                this,
                "LEAVE BRAINBATTLE",
                "Are you sure you want to leave this game and return to the Home screen?",
                "LEAVE GAME",
                "STAY",
                GameTheme.ORANGE);

        if (!confirmed) return;

        disconnect();
        host = false;
        soloMode = false;
        multiplayerRoundActive = false;
        roundCompleted = false;
        if (confettiOverlay != null) confettiOverlay.stopCelebration();
        homeStatusLabel.setText("You left the game. Choose a mode to play again.");
        showScreen("HOME");
    }

    // =========================================================================
    // ENCODE / DISCONNECT / UTILS
    // =========================================================================

    private String encode(String text) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }

    private String decode(String text) {
        try {
            return new String(Base64.getUrlDecoder().decode(text), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return text;
        }
    }

    private void disconnect() {
        if (soloTimer != null) soloTimer.stop();

        connected = false;
        multiplayerRoundActive = false;

        try {
            if (output != null) output.println("QUIT");
            if (socket != null) socket.close();
        } catch (IOException e) {
            System.out.println("Connection closed.");
        }

        socket = null;
        input = null;
        output = null;
        playerId = null;
    }

    private String extractMatch(String source, String regex, String fallback) {
        Matcher m = Pattern.compile(regex).matcher(source);
        return m.find() ? m.group(1).trim() : fallback;
    }

    private int parseIntSafe(String raw, int fallback) {
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private String escapeHtml(String value) {
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }

    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        SwingUtilities.invokeLater(() -> {
            BrainBattleClient app = new BrainBattleClient();
            app.setVisible(true);
        });
    }
}
