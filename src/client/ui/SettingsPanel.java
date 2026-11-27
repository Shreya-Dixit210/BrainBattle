package client.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class SettingsPanel extends SpaceBackdropPanel {

    private final NeonButton soundToggleBtn;
    private final NeonButton animToggleBtn;
    private final JSlider volumeSlider;
    private final JLabel volumeValueLabel;
    private final Runnable onAnimationsChanged;

    public SettingsPanel(Runnable onBack, Runnable onAnimationsChanged) {
        super(new BorderLayout(16, 16));
        this.onAnimationsChanged = onAnimationsChanged;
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

        JLabel title = new JLabel("SETTINGS", SwingConstants.CENTER);
        title.setIcon(VectorIcons.settingsIcon(28, GameTheme.CYAN));
        title.setIconTextGap(12);
        title.setFont(GameTheme.fontBold(32));
        title.setForeground(GameTheme.CYAN);

        JPanel spacer = new JPanel();
        spacer.setOpaque(false);
        spacer.setPreferredSize(new Dimension(122, 44));

        header.add(leftWrap, BorderLayout.WEST);
        header.add(title, BorderLayout.CENTER);
        header.add(spacer, BorderLayout.EAST);

        JPanel centerWrap = new JPanel(new GridBagLayout());
        centerWrap.setOpaque(false);

        GlowingCardPanel card = new GlowingCardPanel(GameTheme.CYAN, GameTheme.PURPLE);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setPreferredSize(new Dimension(560, 340));
        card.setBorder(new EmptyBorder(26, 30, 26, 30));

        // Row 1: Sound ON / OFF
        soundToggleBtn = new NeonButton("SOUND: ON", GameTheme.EMERALD, new Color(16, 145, 78));
        soundToggleBtn.setPreferredSize(new Dimension(150, 42));
        soundToggleBtn.addActionListener(e -> {
            SoundManager sm = SoundManager.getInstance();
            sm.setSoundEnabled(!sm.isSoundEnabled());
            refreshControls();
            if (sm.isSoundEnabled()) {
                sm.play(SoundManager.SoundEffect.BUTTON_CLICK);
            }
        });

        card.add(createSettingRow(
                "SOUND EFFECTS",
                "Enable or mute button, guess, lobby, and victory sound effects",
                soundToggleBtn));
        card.add(Box.createVerticalStrut(22));

        // Row 2: Sound Volume Slider
        volumeValueLabel = new JLabel("85%");
        volumeValueLabel.setFont(GameTheme.fontBold(15));
        volumeValueLabel.setForeground(GameTheme.CYAN);
        volumeValueLabel.setPreferredSize(new Dimension(48, 28));

        volumeSlider = new JSlider(0, 100, Math.round(SoundManager.getInstance().getVolume() * 100));
        volumeSlider.setOpaque(false);
        volumeSlider.setFocusable(false);
        volumeSlider.setPreferredSize(new Dimension(190, 30));
        volumeSlider.addChangeListener(e -> {
            int val = volumeSlider.getValue();
            volumeValueLabel.setText(val + "%");
            SoundManager.getInstance().setVolume(val / 100.0f);
            if (!volumeSlider.getValueIsAdjusting() && SoundManager.getInstance().isSoundEnabled()) {
                SoundManager.getInstance().play(SoundManager.SoundEffect.BUTTON_CLICK);
            }
        });

        JPanel sliderPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        sliderPanel.setOpaque(false);
        sliderPanel.add(volumeSlider);
        sliderPanel.add(volumeValueLabel);

        card.add(createSettingRow(
                "EFFECTS VOLUME",
                "Adjust audio playback gain level",
                sliderPanel));
        card.add(Box.createVerticalStrut(22));

        // Row 3: Animations ON / OFF
        animToggleBtn = new NeonButton("ANIMATIONS: ON", GameTheme.PURPLE, new Color(109, 40, 217));
        animToggleBtn.setPreferredSize(new Dimension(150, 42));
        animToggleBtn.addActionListener(e -> {
            GameTheme.setAnimationsEnabled(!GameTheme.isAnimationsEnabled());
            refreshControls();
            if (this.onAnimationsChanged != null) {
                this.onAnimationsChanged.run();
            }
        });

        card.add(createSettingRow(
                "VISUAL ANIMATIONS",
                "Glowing card borders, confetti celebration, and smooth transitions",
                animToggleBtn));

        centerWrap.add(card);
        add(header, BorderLayout.NORTH);
        add(centerWrap, BorderLayout.CENTER);
        refreshControls();
    }

    private JPanel createSettingRow(String title, String subtitle, JComponent control) {
        JPanel row = new JPanel(new BorderLayout(16, 4));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(500, 64));

        JPanel labels = new JPanel();
        labels.setOpaque(false);
        labels.setLayout(new BoxLayout(labels, BoxLayout.Y_AXIS));

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(GameTheme.fontBold(15));
        titleLbl.setForeground(GameTheme.TEXT_PRIMARY);

        JLabel subLbl = new JLabel(subtitle);
        subLbl.setFont(GameTheme.fontPlain(12));
        subLbl.setForeground(GameTheme.TEXT_MUTED);

        labels.add(titleLbl);
        labels.add(Box.createVerticalStrut(3));
        labels.add(subLbl);

        row.add(labels, BorderLayout.CENTER);
        row.add(control, BorderLayout.EAST);
        return row;
    }

    public void refreshControls() {
        boolean soundOn = SoundManager.getInstance().isSoundEnabled();
        soundToggleBtn.setText(soundOn ? "SOUND: ON" : "SOUND: OFF");
        if (soundOn) {
            soundToggleBtn.setColors(GameTheme.EMERALD, new Color(16, 145, 78));
        } else {
            soundToggleBtn.setColors(new Color(95, 102, 132), new Color(64, 70, 96));
        }
        volumeSlider.setEnabled(soundOn);

        boolean animOn = GameTheme.isAnimationsEnabled();
        animToggleBtn.setText(animOn ? "ANIMATIONS: ON" : "ANIMATIONS: OFF");
        if (animOn) {
            animToggleBtn.setColors(GameTheme.PURPLE, new Color(109, 40, 217));
        } else {
            animToggleBtn.setColors(new Color(95, 102, 132), new Color(64, 70, 96));
        }
    }
}
