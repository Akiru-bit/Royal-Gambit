import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

/**
 * CoachPanel - the right-hand "Play Coach" side panel.
 * Only one coach: Wise Chess Master.
 *
 * SETUP screen : coach bubble, level dropdown + IQ, "Play As" picker, green Play button.
 * GAME screen  : coach bubble, opening name, Resign / Hint buttons.
 *
 * Wire it to your board through CoachPanel.Listener. Text comes from CoachTalk.
 */
public final class CoachPanel extends JPanel {

    // ------------------------------------------------------------ model
    public enum Side { WHITE, RANDOM, BLACK }

    public static final class Level {
        public final String name, desc;
        public final int iq;
        public Level(String name, String desc, int iq) { this.name = name; this.desc = desc; this.iq = iq; }
        @Override public String toString() { return Lang.tr(name); }
        /** Description in the current language. */
        public String desc() { return Lang.tr(desc); }
    }

    public interface Listener {
        void onPlay(Level level, Side side);
        void onResign();
        void onHint();
    }

    public static final String COACH_NAME = "Wise Chess Master";

    public static final Level[] LEVELS = {
        new Level("Casual",      "An easier game so you can focus on learning.",       400),
        new Level("Balanced",    "An even match to play while you learn.",             800),
        new Level("Challenging", "A hard game that pushes you to compete and learn.", 1200),
        new Level("Advanced",    "A strong opponent. Expect real pressure.",           1600),
        new Level("Expert",      "Very few mistakes. Bring your best.",                2000),
        new Level("Master",      "The full strength of the Wise Chess Master.",        2400),
    };

    // ------------------------------------------------------------ colors
    private static final Color BG      = new Color(0x26, 0x25, 0x22);
    private static final Color CARD    = new Color(0x31, 0x2F, 0x2C);
    private static final Color GREEN   = new Color(0x81, 0xB6, 0x4C);
    private static final Color GREEN_D = new Color(0x5E, 0x8F, 0x3A);
    private static final Color BTN     = new Color(0x3C, 0x3A, 0x37);
    private static final Color TEXT    = new Color(0xF2, 0xF2, 0xF2);
    private static final Color MUTED   = new Color(0xB5, 0xB3, 0xAF);

    // ------------------------------------------------------------ widgets
    private final JLabel bubbleText = new JLabel();
    private final JLabel openingLabel = new JLabel();
    private final JComboBox<Level> levelBox = new JComboBox<>(LEVELS);
    private final JLabel iqLabel = new JLabel();
    private final JLabel levelDesc = new JLabel();
    private final JToggleButton white = sideButton("\u2654");
    private final JToggleButton random = sideButton("?");
    private final JToggleButton black = sideButton("\u265A");
    private final CardLayout cards = new CardLayout();
    private final JPanel cardHost = new JPanel(cards);
    private final JButton resign = flat("\u2691  " + Lang.tr("Resign"), BTN);
    private final JButton hint   = flat("\uD83D\uDCA1  " + Lang.tr("Hint"), GREEN);
    private final JLabel title = new JLabel("", SwingConstants.CENTER);
    private final JLabel coachName = new JLabel();
    private JLabel lvlCaption, sideCaption;
    private JButton play;
    /** What the bubble / opening label currently say, as suppliers so they can be re-translated on a language change. */
    private java.util.function.Supplier<String> bubbleSrc = () -> "";
    private java.util.function.Supplier<String> openingSrc = () -> Lang.tr("Starting Position");
    private Listener listener;

    public CoachPanel() {
        setLayout(new BorderLayout());
        setBackground(BG);
        setPreferredSize(new Dimension(620, 780));

        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        title.setForeground(TEXT);
        title.setBorder(new EmptyBorder(16, 0, 16, 0));
        add(title, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout());
        center.setOpaque(false);
        center.add(buildCoachRow(), BorderLayout.NORTH);
        cardHost.setOpaque(false);
        cardHost.add(buildSetup(), "setup");
        cardHost.add(buildGame(), "game");
        center.add(cardHost, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        levelBox.addActionListener(e -> refreshLevel());
        refreshLevel();

        resign.addActionListener(e -> { if (listener != null) listener.onResign(); });
        hint.addActionListener(e -> { if (listener != null) listener.onHint(); });

        sayL(() -> Lang.tr("Welcome back. Nothing like a friendly game to learn new tactics!"));
        showSetup();
        applyLanguage();
    }

    public void setListener(Listener l) { this.listener = l; }

    // ------------------------------------------------------------ public API
    public void showSetup() { openingSrc = () -> Lang.tr("Starting Position"); openingLabel.setText(openingSrc.get()); cards.show(cardHost, "setup"); }
    public void showGame()  { cards.show(cardHost, "game"); sayL(() -> Lang.tr("Welcome! Let\u2019s play, and we can review our game later.")); }

    /** Shows already-translated text. It stays as is if the language changes later; prefer sayL for fixed phrases. */
    public void say(String text) { sayL(() -> text); }

    /** Shows text built by the supplier (which should use Lang.tr / CoachTalk); it is rebuilt when the language changes. */
    private void sayL(java.util.function.Supplier<String> src) {
        bubbleSrc = src;
        renderBubble(src.get());
    }

    private void renderBubble(String text) {
        bubbleText.setText("<html><div style='width:290px'>" + text.replace("<", "&lt;") + "</div></html>");
    }

    /** Call this after Lang.set(...) (e.g. from Page.applyLanguage()) to re-translate everything in the panel. */
    public void applyLanguage() {
        title.setText(Lang.tr("Play Coach"));
        coachName.setText(Lang.tr(COACH_NAME));
        lvlCaption.setText(Lang.tr("Level"));
        sideCaption.setText(Lang.tr("Play As:"));
        play.setText(Lang.tr("Play"));
        resign.setText("\u2691  " + Lang.tr("Resign"));
        hint.setText("\uD83D\uDCA1  " + Lang.tr("Hint"));
        title.setFont(Lang.font("SansSerif", Font.BOLD, 20));
        coachName.setFont(Lang.font("SansSerif", Font.PLAIN, 12));
        lvlCaption.setFont(Lang.font("SansSerif", Font.PLAIN, 14));
        sideCaption.setFont(Lang.font("SansSerif", Font.PLAIN, 14));
        levelBox.setFont(Lang.font("SansSerif", Font.BOLD, 16));
        levelDesc.setFont(Lang.font("SansSerif", Font.PLAIN, 13));
        openingLabel.setFont(Lang.font("SansSerif", Font.PLAIN, 14));
        bubbleText.setFont(Lang.font("SansSerif", Font.PLAIN, 16));
        play.setFont(Lang.font("SansSerif", Font.BOLD, 24));
        for (JButton b : new JButton[]{resign, hint}) b.setFont(Lang.font("SansSerif", Font.BOLD, 16));
        refreshLevel();
        levelBox.repaint();
        openingLabel.setText(openingSrc.get());
        renderBubble(bubbleSrc.get());
        revalidate();
        repaint();
    }

    public Level selectedLevel() { return (Level) levelBox.getSelectedItem(); }

    public Side selectedSide() { return white.isSelected() ? Side.WHITE : black.isSelected() ? Side.BLACK : Side.RANDOM; }

    /** Resolve RANDOM into a real color. */
    public boolean humanIsWhite() {
        Side s = selectedSide();
        return s == Side.WHITE || (s == Side.RANDOM && Math.random() < 0.5);
    }

    /** Call after the player moves. ply: 1 = White's first move, 2 = Black's first move, ... */
    public void humanMoved(List<String> sans, boolean check) {
        final List<String> snap = new java.util.ArrayList<>(sans);
        final int ply = snap.size();
        sayL(() -> CoachTalk.forHuman(snap.get(ply - 1), ply, check));
        updateOpening(snap);
    }

    /** Call after the coach moves. */
    public void coachMoved(List<String> sans, boolean check) {
        final List<String> snap = new java.util.ArrayList<>(sans);
        final int ply = snap.size();
        sayL(() -> CoachTalk.forCoach(snap.get(ply - 1), ply, check));
        updateOpening(snap);
    }

    /** Call with the engine's suggested move when the player presses Hint. */
    public void showHint(String san) { sayL(() -> Lang.trf("Try %s.", san) + " " + CoachTalk.why(san)); }

    public void updateOpening(List<String> sans) {
        final List<String> snap = new java.util.ArrayList<>(sans);
        if (CoachTalk.opening(snap) != null) openingSrc = () -> CoachTalk.opening(snap);
        else if (snap.isEmpty()) openingSrc = () -> Lang.tr("Starting Position");
        // otherwise keep showing the last known opening
        openingLabel.setText(openingSrc.get());
    }

    public void setGameButtonsEnabled(boolean on) { resign.setEnabled(on); hint.setEnabled(on); }

    // ------------------------------------------------------------ building blocks
    private JPanel buildCoachRow() {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(0, 20, 20, 20));

        JPanel avatar = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0x4A, 0x6B, 0x35));
                g2.fillOval(8, 8, 100, 100);
                g2.setColor(TEXT);
                g2.setFont(getFont().deriveFont(Font.PLAIN, 64f));
                FontMetrics fm = g2.getFontMetrics();
                String s = "\u265E"; // knight
                g2.drawString(s, 8 + (100 - fm.stringWidth(s)) / 2, 8 + (100 + fm.getAscent() - fm.getDescent()) / 2);
                g2.dispose();
            }
        };
        avatar.setOpaque(false);
        avatar.setPreferredSize(new Dimension(116, 116));

        JLabel name = coachName;
        name.setText(Lang.tr(COACH_NAME));
        name.setForeground(MUTED);
        name.setFont(name.getFont().deriveFont(Font.PLAIN, 12f));

        JPanel bubble = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 24, 24);
                g2.dispose();
            }
        };
        bubble.setOpaque(false);
        bubble.setBorder(new EmptyBorder(16, 20, 16, 20));
        bubbleText.setForeground(new Color(0x26, 0x25, 0x22));
        bubbleText.setFont(bubbleText.getFont().deriveFont(Font.PLAIN, 16f));
        bubble.add(bubbleText, BorderLayout.CENTER);

        JPanel bubbleCol = new JPanel(new BorderLayout(0, 4));
        bubbleCol.setOpaque(false);
        bubbleCol.add(name, BorderLayout.NORTH);
        bubbleCol.add(bubble, BorderLayout.CENTER);

        row.add(avatar, BorderLayout.WEST);
        row.add(bubbleCol, BorderLayout.CENTER);
        return row;
    }

    private JPanel buildSetup() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(CARD);
        p.setBorder(new EmptyBorder(24, 24, 24, 24));

        // Level dropdown + IQ
        JPanel levelRow = new JPanel(new BorderLayout(12, 0));
        levelRow.setOpaque(false);
        JLabel lvlCaption = this.lvlCaption = caption(Lang.tr("Level"));
        levelBox.setFont(levelBox.getFont().deriveFont(Font.BOLD, 16f));
        levelBox.setPreferredSize(new Dimension(220, 40));
        iqLabel.setForeground(GREEN);
        iqLabel.setFont(iqLabel.getFont().deriveFont(Font.BOLD, 16f));
        JPanel left = new JPanel(new BorderLayout(10, 0));
        left.setOpaque(false);
        left.add(lvlCaption, BorderLayout.WEST);
        left.add(levelBox, BorderLayout.CENTER);
        levelRow.add(left, BorderLayout.CENTER);
        levelRow.add(iqLabel, BorderLayout.EAST);
        levelRow.setAlignmentX(LEFT_ALIGNMENT);
        levelRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

        levelDesc.setForeground(MUTED);
        levelDesc.setBorder(new EmptyBorder(10, 0, 20, 0));
        levelDesc.setAlignmentX(LEFT_ALIGNMENT);

        // Play As
        JPanel sideRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        sideRow.setOpaque(false);
        sideRow.add(sideCaption = caption(Lang.tr("Play As:")));
        ButtonGroup bg = new ButtonGroup();
        for (JToggleButton b : new JToggleButton[]{white, random, black}) { bg.add(b); sideRow.add(b); }
        white.setSelected(true);
        sideRow.setAlignmentX(LEFT_ALIGNMENT);
        sideRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

        // Play
        play = flat(Lang.tr("Play"), GREEN);
        play.setFont(play.getFont().deriveFont(Font.BOLD, 24f));
        play.setPreferredSize(new Dimension(100, 64));
        play.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        play.setAlignmentX(LEFT_ALIGNMENT);
        play.addActionListener(e -> {
            showGame();
            if (listener != null) listener.onPlay(selectedLevel(), selectedSide());
        });

        p.add(levelRow);
        p.add(levelDesc);
        p.add(sideRow);
        p.add(Box.createVerticalGlue());
        p.add(Box.createVerticalStrut(24));
        p.add(play);
        return p;
    }

    private JPanel buildGame() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(CARD);

        openingLabel.setForeground(TEXT);
        openingLabel.setBorder(new EmptyBorder(14, 20, 14, 20));
        p.add(openingLabel, BorderLayout.NORTH);

        JPanel buttons = new JPanel(new GridLayout(1, 2, 12, 0));
        buttons.setOpaque(false);
        buttons.setBorder(new EmptyBorder(16, 16, 20, 16));
        buttons.setPreferredSize(new Dimension(100, 90));
        buttons.add(resign);
        buttons.add(hint);
        p.add(buttons, BorderLayout.SOUTH);
        return p;
    }

    private void refreshLevel() {
        Level l = selectedLevel();
        iqLabel.setText("IQ " + l.iq);
        levelDesc.setText(l.desc());
    }

    // ------------------------------------------------------------ styling helpers
    private static JLabel caption(String s) {
        JLabel l = new JLabel(s);
        l.setForeground(TEXT);
        l.setFont(l.getFont().deriveFont(Font.PLAIN, 14f));
        return l;
    }

    private static JToggleButton sideButton(String s) {
        JToggleButton b = new JToggleButton(s);
        b.setFont(b.getFont().deriveFont(Font.PLAIN, 22f));
        b.setPreferredSize(new Dimension(42, 38));
        b.setFocusPainted(false);
        return b;
    }

    private static JButton flat(String text, Color bg) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color c = !isEnabled() ? bg.darker() : getModel().isPressed() ? bg.darker() : bg;
                g2.setColor(c);
                g2.fillRoundRect(0, 0, getWidth(), getHeight() - 3, 12, 12);
                g2.setColor(bg == GREEN ? GREEN_D : bg.darker());
                g2.fillRoundRect(0, getHeight() - 8, getWidth(), 8, 12, 12);
                g2.setColor(c);
                g2.fillRoundRect(0, 0, getWidth(), getHeight() - 3, 12, 12);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setForeground(TEXT);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setOpaque(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setFont(b.getFont().deriveFont(Font.BOLD, 16f));
        return b;
    }

    // ------------------------------------------------------------ quick demo
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            CoachPanel panel = new CoachPanel();
            panel.setListener(new Listener() {
                public void onPlay(Level l, Side s) { System.out.println("Play vs " + COACH_NAME + " @ " + l + " (IQ " + l.iq + ") as " + s); }
                public void onResign() { System.out.println("Resign"); panel.showSetup(); }
                public void onHint()   { panel.showHint("Nf3"); }
            });
            JFrame f = new JFrame("Play Coach");
            f.add(panel);
            f.pack();
            f.setLocationRelativeTo(null);
            f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            f.setVisible(true);
        });
    }
}