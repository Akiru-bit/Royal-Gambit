import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.imageio.ImageIO;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * ROYAL GAMBIT - the chess board screen, shared by Player vs Bot and Player vs Player.
 * Needs Chess.java, Page.java, RoyalGambit.java and ChessTutorial.java in the same folder (PieceArt.java is no longer used here).
 *
 *   GameBoard.playBot(parent, player, bot, difficulty)   Player vs Bot (tutorial the first time only, then the match)
 *   GameBoard.playLocal(parent, white, black)            two players, same device
 *   GameBoard.playGlobal(parent, player, opponent)       online match (opponent is simulated for now)
 *   GameBoard.playCoach(parent, player, coach)           LEARN > Play a Coach (needs CoachTalk.java too)
 *
 * Click a piece, then click a highlighted square to move. Full rules: castling, en passant,
 * promotion, check, checkmate, stalemate, 50-move rule, threefold repetition, insufficient material.
 *
 * This version has the OpenChess look: a 3D wooden board with turned-wood pieces (Art3D), pieces that glide and tip over when
 * captured, drag & drop, bot chat bubbles + emoji (Player vs Bot), and move browsing (|< < > >| buttons, click a move, arrow keys,
 * MENU > Copy PGN).
 * and has a MENU button (top of the side panel) with: Pause, New Game, Restart, Undo Move, Hide/Show History,
 * Settings, Leave.
 *
 * PLAYER VS BOT uses the OpenChess screen: no side panel - the board fills the window, the blue + gold player bars (name, Elo,
 * clock, captured pieces) sit at the top (bot left, you right), the move list + |< < > >| + Mirror Board float at the
 * lower right, and Menu / Resign (flag) / Emoji are the three buttons in the lower left corner. Coach and Local games keep the side panel.
 *
 * Also merged in from OpenChess.java:
 *   - Undo Move (Ctrl+Z) in Player vs Bot and Local matches, not only in coach games
 *   - play on from an earlier position: browse back with < or |<, then move - the later moves are dropped (branching)
 *   - move list with piece figurines (click a move to jump to it) and a show/hide arrow tab for the history
 *   - click an avatar for the profile card: Elo, colour, bio and your Win / Loss / Draw record against that bot
 *   - personal chat lines for Stockfish / Rookie / Master, and a Wood / Metal pawn move sound (MENU > Settings)
 *   - optional avatar photos (avatar_<name>.png) and background picture (backgroundv1.jpg / .png next to the program)
 *   - keyboard shortcuts: Ctrl+Z undo, Ctrl+N new game, Ctrl+F mirror board, Ctrl+Shift+C copy PGN, Ctrl+H history
 */
@SuppressWarnings("serial")
public class GameBoard {

    enum Mode { BOT, LOCAL, GLOBAL }

    static final Color LIGHT = new Color(0xEBD9B0), DARK = new Color(0x9B7442);
    static final String LETTERS = " PNBRQK";
    static final int[] AV_BG   = { 0x3E7C4F, 0x2F5D8C, 0x7A3F8C, 0x8C5A2F, 0xA03040, 0x3A6B6B, 0xC9692B };
    static final int[] AV_SKIN = { 0xF2C9A0, 0xD9A066, 0xC68642, 0x8D5A3B, 0xFFDFC4 };
    static final int[] AV_HAIR = { 0x2B2B2B, 0x5A3A1E, 0x7B3F1D, 0x111111, 0xE0A030 };

    public static final Color PANEL_BG  = new Color(0x0E1730);
    public static final Color TEXT      = new Color(0xFFF4D6);
    public static final Color TEXT_DIM  = new Color(0xC9BFA6);
    public static final Color BTN_BLUE  = new Color(0x1E3566);
    static final Color BTN_RED   = new Color(0x8E2A22);

    // ----- board settings (kept for the whole session, shared by every game) -----
    static boolean setHints = true, setCoords = true, setLastMove = true, setAutoFlip = false;
    static int setTheme = 0;

    // ----- chess clock (time control chosen in MENU > Settings; saved on this computer) -----
    static final String[] TIME_NAMES = { "No clock", "3 min", "5 min", "10 min", "15 min", "30 min", "1 hour" };
    static final int[][] TIME_CTRL = { {0, 0}, {3, 0}, {5, 0}, {10, 0}, {15, 0}, {30, 0}, {60, 0} };
    static int setTime = Math.max(0, Math.min(TIME_CTRL.length - 1, Page.getI("settings.clock", 3)));   // default: 10 min
    static final String[] THEME_NAMES = { "Classic Wood", "Forest Green", "Ocean Blue", "Royal Purple" };
    static final Color[][] THEMES = {
        { new Color(0xF1E5C8), new Color(0xA77A49) },
        { new Color(0xEEEED2), new Color(0x769656) },
        { new Color(0xDEE3E6), new Color(0x8CA2AD) },
        { new Color(0xE8DDF0), new Color(0x7B5EA7) } };
    public static Color themeLight() { return THEMES[setTheme][0]; }
    public static Color themeDark()  { return THEMES[setTheme][1]; }

    // =====================================================================
    //  Entry points
    // =====================================================================
    public static void playBot(Component parent, String player, Page.Bot bot, String difficulty) {
        int lv = 0;
        for (int i = 0; i < Page.DIFFICULTIES.length; i++) if (Page.DIFFICULTIES[i].equals(difficulty)) lv = i;
        String you = player == null || player.isEmpty() ? "You" : player;
        GameBoard game = new GameBoard(parent, Mode.BOT, Lang.tr("Player vs Bot") + " - " + bot.name + " (" + Lang.tr(difficulty) + ")",
                you, me(), bot.name, bot, lv);
        ChessTutorial.showOnce(parent, game::open);  // tutorial only the first time, then straight to the match
    }

    /** Play a Coach: a bot game at the coach's strength with live comments, opening names, hints and undo. */
    public static void playCoach(Component parent, String player, Page.Coach c) {
        String you = player == null || player.isEmpty() ? "You" : player;
        GameBoard game = new GameBoard(parent, Mode.BOT, "Play Coach - " + c.name,
                you, me(), c.name, c.look, c.level);
        game.coach = c;
        game.open();          // no tutorial first: the coach teaches during the game
    }

    public static void playLocal(Component parent, String white, String black) {
        // Player 1 (White) uses the profile avatar; the second player gets a generated one
        new GameBoard(parent, Mode.LOCAL, "Local match", white, me(), black, human(black), 0).open();
    }

    /** Replace the simulated opponent (a medium-strength bot) with your real online connection. */
    public static void playGlobal(Component parent, String player, String opponent) {
        playGlobal(parent, player, opponent, simulatedElo(opponent));
    }

    /** Online match with a known opponent Elo (pass the rating your server reports; a negative value shows "--"). */
    public static void playGlobal(Component parent, String player, String opponent, int opponentElo) {
        String you = player == null || player.isEmpty() ? "You" : player;
        GameBoard game = new GameBoard(parent, Mode.GLOBAL, "Global match", you, me(), opponent, human(opponent), 1);
        game.p2Elo = opponentElo;
        game.open();
    }

    /** Stand-in rating for a simulated online opponent: always the same for the same name, roughly around the player's level. */
    static int simulatedElo(String name) {
        int h = (name == null ? 0 : name.hashCode()) & 0x7fffffff;
        int pe = playerElo();
        return Math.max(100, pe - 200 + h % 501);        // your Elo - 200 ... your Elo + 300
    }

    /** The avatar the player picked in MENU > Profile (used for "you" in every game mode). */
    static Page.Bot me() { return Page.BOTS[Page.avatarIndex()]; }

    public static Page.Bot human(String name) {
        int h = name.hashCode() & 0x7fffffff;
        int bg = AV_BG[h % AV_BG.length];
        return new Page.Bot(name, "", bg, AV_SKIN[(h / 7) % AV_SKIN.length], AV_HAIR[(h / 13) % AV_HAIR.length],
                (bg >> 1) & 0x7F7F7F, h % 5);
    }

    public static Color alpha(Color c, int a) { return new Color(c.getRed(), c.getGreen(), c.getBlue(), a); }

    // ----- OpenChess profile data: Elo shown next to every name and on the profile card -----
    static final int START_ELO = 473;                                     // rating of a brand new player
    static final int MIN_ELO = 100;                                       // the rating can never drop below this
    static final int ELO_K = 32;                                          // how much one game can move the rating
    static final boolean ELO_IN_GLOBAL = false;                           // Global matches are still "coming soon": set to true once they are real
    static final String ELO_KEY = "player.elo";                           // saved on this computer (shared by every game mode)

    /** Your current Elo (saved between sessions; starts at START_ELO). */
    static int playerElo() { return Math.max(MIN_ELO, Page.getI(ELO_KEY, START_ELO)); }

    /** Standard Elo change for one game. score: 1 = win, 0.5 = draw, 0 = loss.
     *  Beating a stronger player gains more, beating a weaker one gains less; losing to a weaker player costs more. */
    static int eloChange(int mine, int theirs, double score) {
        double expected = 1.0 / (1.0 + Math.pow(10, (theirs - mine) / 400.0));
        return (int) Math.round(ELO_K * (score - expected));
    }
    static final int[] LEVEL_ELO = { 400, 800, 1200, 1600 };               // used for bots that are not listed below
    static final Map<String, Integer> BOT_ELO = new HashMap<>();
    static final Map<String, String> BOT_BIO = new HashMap<>();
    static {
        BOT_ELO.put("Stockfish (Bot)", 800);
        BOT_ELO.put("Rookie (Bot)", 400);
        BOT_ELO.put("Master (Bot)", 1600);
        BOT_BIO.put("Stockfish (Bot)", "Calm, calculating, and a little smug.");
        BOT_BIO.put("Rookie (Bot)", "Just learned how the knight moves. Very friendly.");
        BOT_BIO.put("Master (Bot)", "Plays slow, thinks deep, forgives nothing.");
    }

    // ----- optional pictures: avatar_<name>.png (e.g. avatar_andy.png, avatar_stockfish_bot.png) and backgroundv1.jpg -----
    static final Map<String, BufferedImage> PIC_CACHE = new HashMap<>();

    static BufferedImage avatarImage(String key) {
        if (key == null) return null;
        if (PIC_CACHE.containsKey("av:" + key)) return PIC_CACHE.get("av:" + key);
        BufferedImage img = null;
        try {
            File f = new File("avatar_" + key.toLowerCase().replaceAll("[^a-z0-9]+", "_").replaceAll("^_|_$", "") + ".png");
            if (f.exists()) img = ImageIO.read(f);
        } catch (IOException ignored) { }
        PIC_CACHE.put("av:" + key, img);
        return img;
    }

    /** Background picture for Player vs Bot / Player vs Player / Play a Coach: background.png (or .jpg) in the project root, src or assets folder. */
    static BufferedImage backgroundImage() {
        if (PIC_CACHE.containsKey("bg")) return PIC_CACHE.get("bg");
        BufferedImage img = null;
        String[] dirs = { ".", "src", "assets", "..", "../src" };
        search:
        for (String base : new String[] { "background", "backgroundv1" }) {
            for (String d : dirs) {
                File[] fs = new File(d).listFiles();                 // case-insensitive, so Background.PNG works too
                if (fs == null) continue;
                for (File f : fs) {
                    String n = f.getName().toLowerCase();
                    if (n.equals(base + ".jpg") || n.equals(base + ".jpeg") || n.equals(base + ".png")) {
                        try { img = ImageIO.read(f); } catch (IOException ignored) { }
                        if (img != null) { System.out.println("[GameBoard] background picture: " + f.getAbsolutePath()); break search; }
                    }
                }
            }
        }
        if (img == null) {                                           // last try: on the classpath (src is on it when you run the game)
            for (String r : new String[] { "/background.png", "/background.jpg", "/backgroundv1.png", "/backgroundv1.jpg" }) {
                try (java.io.InputStream in = GameBoard.class.getResourceAsStream(r)) {
                    if (in != null) img = ImageIO.read(in);
                } catch (IOException ignored) { }
                if (img != null) { System.out.println("[GameBoard] background picture from classpath: " + r); break; }
            }
        }
        if (img == null) System.out.println("[GameBoard] no background picture found (looked for background.png in . and src)");
        PIC_CACHE.put("bg", img);
        return img;
    }

    /** Round profile picture: your avatar_<name>.png if it exists, otherwise the generated avatar. */
    static void drawAvatarPic(Graphics2D g, String key, Page.Bot av, int x, int y, int size) {
        BufferedImage img = avatarImage(key);
        if (img == null) { Page.drawAvatar(g, av, x, y, size); return; }
        Shape clip = new Ellipse2D.Float(x, y, size, size);
        Shape old = g.getClip();
        g.clip(clip);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(img, x, y, size, size, null);
        g.setClip(old);
        g.setColor(new Color(255, 255, 255, 230));
        g.setStroke(new BasicStroke(2.4f));
        g.draw(clip);
    }
    public static String code(int v) { return (v > 0 ? "w" : "b") + LETTERS.charAt(Math.abs(v)); }

    /** Text with a soft dark shadow so it stays readable on any background. */
    public static void shadowText(Graphics2D g, String s, int x, int y, Color c) {
        g.setColor(new Color(0, 0, 0, 170));
        g.drawString(s, x + 1, y + 1);
        g.setColor(c);
        g.drawString(s, x, y);
    }

    // =====================================================================
    //  State
    // =====================================================================
    private final Component parent;
    private final Mode mode;
    private boolean oc;                      // every game (coach games too): OpenChess layout, no side panel
    private int p2Elo = -1;                  // opponent's Elo in a Global match (set by playGlobal)
    private final String title, p1Name, p2Name;
    private final Page.Bot p1Av, p2Av;
    private final int level;
    private boolean p1White = true;          // player 1 (you / first player) plays White

    private Chess.Position pos;
    private final List<Chess.Position> past = new ArrayList<>();
    private final List<Chess.Move> played = new ArrayList<>();
    private final List<String> sans = new ArrayList<>();
    private final List<String> keys = new ArrayList<>();
    private Chess.Move hintMove;
    private int sel = -1;
    private final List<Chess.Move> selMoves = new ArrayList<>();
    private boolean gameOver, busy, flipped, closed;
    private int epoch;                       // bumped to cancel a bot move that is still being calculated
    private String statusText = " ", endMessage;

    private JDialog dialog;
    private BoardView view;
    private PlayerCard topCard, bottomCard;
    private StatusBar statusBar;
    private MoveList moveList;
    private JPanel historyPanel;
    private boolean historyShown = true;
    private JMenuItem miUndo, miHistory;
    private boolean clockStarted;            // true once the first move has started the clocks
    private Btn bHint, navBtn;
    private static final int[] HINTS_BY_LEVEL = { 8, 5, 3, 1 };   // Easy, Medium, Hard, Extreme
    private int hintsLeft;
    private ChessClock clock;                // null = playing without a clock

    // ----- coach mode (LEARN > PLAY A COACH); coach == null in normal games -----
    private Page.Coach coach;
    private CoachCard coachCard;
    private String coachOpening = "";
    private Chess.Position coachBefore;      // position before the player's last move
    private Chess.Move coachMv;              // the player's last move (used to check "was that my hint move?")
    private boolean coachPraise, resigned;
    private String eloNote = "";             // e.g. "Elo 473 -> 489 (+16)", added to the end-of-game message
    private JButton ocHint;               // coach games: HINT button in the right sidebar

    /** Hints allowed per game: depends on the bot difficulty; local matches get 5. */
    private int maxHints() {
        if (coach != null) return 99;                 // coach games: hints are not limited
        if (mode != Mode.BOT) return 5;
        return HINTS_BY_LEVEL[Math.max(0, Math.min(level, HINTS_BY_LEVEL.length - 1))];
    }
    private JPopupMenu navMenu;
    private JMenuItem miRestart, miPause;
    private boolean paused;                  // Player vs Bot: game paused from the menu
    private Chess.Move pendingMove;          // bot move that finished while paused; played on resume
    private boolean counting;                // 3-2-1 countdown running after Resume
    private long countStart;
    private javax.swing.Timer countTimer;
    // ----- local match: short pause after a move, so the board does not turn away instantly -----
    private static final int LOCAL_FLIP_DELAY_MS = 1000;   // change this to make the delay longer / shorter
    private javax.swing.Timer flipTimer;
    private boolean flipping;                // true while waiting to turn the board to the next player
    private Rectangle normalBounds;

    // ----- move history browsing (|<  <  >  >|) and PGN -----
    private int viewPly;                     // number of moves shown on the board; == played.size() means the live position
    private Btn bFirst, bPrev, bNext, bLast;

    // ----- bot chat + emoji (Player vs Bot only) -----
    private final ChatFx chatFx = new ChatFx();
    private int chatEpoch, lastChatPly = -10;
    private Btn bChat;

    private GameBoard(Component parent, Mode mode, String title, String n1, Page.Bot a1,
                      String n2, Page.Bot a2, int level) {
        this.parent = parent; this.mode = mode; this.title = title;
        this.p1Name = n1; this.p1Av = a1; this.p2Name = n2; this.p2Av = a2; this.level = level;
    }

    private String whiteName() { return p1White ? p1Name : p2Name; }
    private String blackName() { return p1White ? p2Name : p1Name; }
    private Page.Bot avatar(boolean white) { return white == p1White ? p1Av : p2Av; }
    private String nameOf(boolean white) { return white ? whiteName() : blackName(); }
    private boolean humanTurn() { return mode == Mode.LOCAL || pos.white == p1White; }

    // =====================================================================
    //  Window
    // =====================================================================
    /** Removes the red X (CtlButton kind 2) from the custom title bar; the game is left through MENU > Leave. */
    private static void removeCloseButton(Container c) {
        if (c == null) return;
        for (Component k : c.getComponents()) {
            if (k instanceof Page.CtlButton && ((Page.CtlButton) k).kind == 2) {
                Container host = k.getParent();
                host.remove(k);
                host.revalidate();
                host.repaint();
                return;
            }
            if (k instanceof Container) removeCloseButton((Container) k);
        }
    }

    private void open() {
        dialog = Page.dialog(parent, title, 1020, 820);
        Dimension scr = Toolkit.getDefaultToolkit().getScreenSize();
        dialog.setSize(Math.min(1040, scr.width - 40), Math.min(820, scr.height - 80));
        dialog.setMinimumSize(new Dimension(860, 620));
        dialog.setResizable(true);
        dialog.setLocationRelativeTo(parent);
        // Cover the main window exactly, so its own close X no longer shows next to this window's buttons
        Window owner = parent instanceof Window ? (Window) parent : SwingUtilities.getWindowAncestor(parent);
        if (owner != null) dialog.setBounds(owner.getBounds());
        removeCloseButton(dialog.getRootPane().getJMenuBar());   // title bar keeps only Minimize + Maximize

        oc = true;                                              // Player vs Bot, Local, Global and Play Coach: the OpenChess screen instead of the side panel
        JPanel p = (JPanel) dialog.getContentPane();
        view = new BoardView();
        view.setPreferredSize(new Dimension(640, 640));
        if (oc) {
            p.add(buildOcScreen(), BorderLayout.CENTER);        // board fills the window, bars / history / buttons float over it
        } else {
            p.add(view, BorderLayout.CENTER);
            JPanel east = new JPanel(new BorderLayout());       // side panel + the little arrow tab that hides / shows the move history
            east.setOpaque(false);
            east.add(buildSide(), BorderLayout.CENTER);
            east.add(buildEdgeTab(), BorderLayout.WEST);
            p.add(east, BorderLayout.EAST);
        }
        installBackground(p);                                   // only when backgroundv1.jpg / .png exists next to the program

        dialog.addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent e) { closed = true; epoch++; stopAnim(); cancelCountdown(); cancelFlip(); if (clock != null) clock.stop(); if (coachCard != null) coachCard.stop(); chatEpoch++; chatFx.clear(); view.stopFx(); }
        });
        // F11 also maximizes / restores the window
        dialog.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_F11, 0), "toggleMax");
        dialog.getRootPane().getActionMap().put("toggleMax", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { toggleMaximize(); }
        });
        bindKey(KeyEvent.VK_LEFT, "viewPrev", () -> setView(viewPly - 1));      // browse the move history
        bindKey(KeyEvent.VK_RIGHT, "viewNext", () -> setView(viewPly + 1));
        bindKey(KeyEvent.VK_HOME, "viewFirst", () -> setView(0));
        bindKey(KeyEvent.VK_END, "viewLast", () -> setView(played.size()));
        final int ctrl = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();       // OpenChess shortcuts
        bindKey(KeyEvent.VK_Z, ctrl, "undoMove", this::undo);
        bindKey(KeyEvent.VK_N, ctrl, "newGameKey", () -> { if (mode != Mode.GLOBAL) newGame(); });
        bindKey(KeyEvent.VK_F, ctrl, "mirrorKey", () -> { if (mode != Mode.LOCAL) flip(); });
        bindKey(KeyEvent.VK_H, ctrl, "historyKey", this::toggleHistory);
        new Thread(() -> Art3D.tex(setTheme, themeLight(), themeDark(), frameColor())).start();   // build the wood textures in the background
        SoundFx.volume = Page.getI("settings.volume", 70) / 100f;   // same volume as Menu > Settings
        new Thread(SoundFx::preload).start();          // build the sound effects in the background
        reset();
        dialog.setVisible(true);
    }

    private JPanel buildSide() {
        JPanel side = new JPanel();
        side.setOpaque(false);
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBorder(new EmptyBorder(0, 0, 0, 0));
        side.setPreferredSize(new Dimension(315, 640));

        statusBar = new StatusBar();
        statusBar.setAlignmentX(Component.CENTER_ALIGNMENT);
        topCard = new PlayerCard();
        bottomCard = new PlayerCard();
        topCard.setAlignmentX(Component.CENTER_ALIGNMENT);
        bottomCard.setAlignmentX(Component.CENTER_ALIGNMENT);

        // ----- framed move history (with piece figurines, click a move to jump to it) -----
        moveList = new MoveList();
        JScrollPane scroll = new JScrollPane(moveList, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        scroll.setBorder(null);

        JLabel hdr = new JLabel(Lang.tr("MOVE HISTORY"));
        hdr.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 13));
        hdr.setForeground(Page.GOLD_LIGHT);
        hdr.setBorder(new EmptyBorder(8, 12, 2, 10));

        JPanel history = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                RoyalGambit.aa(g);
                Shape s = new RoundRectangle2D.Float(1, 1, getWidth() - 3, getHeight() - 3, 16, 16);
                g.setColor(alpha(PANEL_BG, 205));
                g.fill(s);
                g.setColor(alpha(Page.GOLD, 150));
                g.setStroke(new BasicStroke(1.5f));
                g.draw(s);
                g.dispose();
            }
        };
        history.setOpaque(false);
        historyPanel = history;
        history.setVisible(historyShown);
        history.add(hdr, BorderLayout.NORTH);
        history.add(scroll, BorderLayout.CENTER);
        bFirst = new Btn("|<", false, () -> setView(0));
        bPrev  = new Btn("<",  false, () -> setView(viewPly - 1));
        bNext  = new Btn(">",  false, () -> setView(viewPly + 1));
        bLast  = new Btn(">|", false, () -> setView(played.size()));
        JPanel browse = new JPanel(new GridLayout(1, 4, 6, 0));
        browse.setOpaque(false);
        browse.setBorder(new EmptyBorder(0, 10, 8, 10));
        for (Btn b : new Btn[] { bFirst, bPrev, bNext, bLast }) { b.setPreferredSize(new Dimension(50, 30)); b.setMinimumSize(new Dimension(40, 30)); browse.add(b); }
        history.add(browse, BorderLayout.SOUTH);
        history.setPreferredSize(new Dimension(300, coach != null ? 126 : 180));
        history.setAlignmentX(Component.CENTER_ALIGNMENT);

        // ----- main navigation: MENU button with a drop-down sub menu -----
        navBtn = new Btn(Lang.tr("MENU"), false, () -> showNav());
        navBtn.burger = true;
        navBtn.setPreferredSize(new Dimension(124, 40));          // just big enough for the icon + "MENU"
        navBtn.setMinimumSize(new Dimension(124, 40));
        JPanel navRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        navRow.setOpaque(false);
        navRow.setAlignmentX(Component.CENTER_ALIGNMENT);
        navRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        navRow.add(navBtn);
        buildNavMenu();

        // ----- in-game buttons (undo / surrender / swap side removed) -----
        bHint      = new Btn(Lang.tr("HINT"), false, this::hint);
        Btn bFlip  = new Btn(Lang.tr("FLIP BOARD"), false, this::flip);

        JPanel btns = new JPanel(new GridLayout(0, mode == Mode.LOCAL ? 1 : 2, 10, 10));   // local: one full-width RESIGN button
        btns.setOpaque(false);
        btns.setAlignmentX(Component.CENTER_ALIGNMENT);
        if (mode != Mode.GLOBAL && mode != Mode.LOCAL) btns.add(bHint);     // no hints in local matches
        if (mode != Mode.LOCAL) btns.add(bFlip);                           // local: the board turns by itself
        if (coach != null) btns.add(new Btn(Lang.tr("RESIGN"), true, this::resign));
        else if (mode == Mode.LOCAL) btns.add(new Btn(Lang.tr("RESIGN"), true, this::resignLocal));
        btns.setMaximumSize(new Dimension(Integer.MAX_VALUE, btns.getPreferredSize().height));

        side.add(navRow);
        side.add(Box.createVerticalStrut(10));
        side.add(statusBar);
        side.add(Box.createVerticalStrut(10));
        side.add(topCard);
        side.add(Box.createVerticalStrut(10));
        side.add(history);
        side.add(Box.createVerticalStrut(10));
        side.add(bottomCard);
        side.add(Box.createVerticalStrut(14));
        side.add(btns);
        if (coach == null && (mode == Mode.BOT || mode == Mode.GLOBAL)) {   // Player vs Bot and Global: full-width RESIGN under the other buttons
            side.add(Box.createVerticalStrut(10));
            Btn bResign = new Btn(Lang.tr("RESIGN"), true, this::resign);
            if (mode == Mode.BOT) {                                       // CHAT (emoji + quick messages) next to RESIGN
                bChat = new Btn(Lang.tr("CHAT"), false, () -> showEmojiPicker(bChat));
                JPanel row = new JPanel(new GridLayout(1, 2, 10, 0));
                row.setOpaque(false);
                row.setAlignmentX(Component.CENTER_ALIGNMENT);
                row.add(bChat);
                row.add(bResign);
                row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
                side.add(row);
            } else {
                bResign.setAlignmentX(Component.CENTER_ALIGNMENT);
                bResign.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
                side.add(bResign);
            }
        }
        return side;
    }

    private void refresh() {
        if (mode == Mode.LOCAL && !gameOver && !flipping && live()) flipped = !pos.white;   // local match: the board turns to the player who is to move (after a short delay)
        if (miRestart != null) miRestart.setEnabled(!played.isEmpty());
        if (miPause != null) miPause.setEnabled(!gameOver);
        if (!oc) {
            topCard.whiteSide = flipped;
            bottomCard.whiteSide = !flipped;
            statusBar.set(statusText, gameOver ? 2 : pos.inCheck(pos.white) ? 1 : 0);
            bHint.setText(coach != null ? Lang.tr("HINT") : Lang.trf("HINT (%s)", hintsLeft));
            bHint.setEnabled(!gameOver && !busy && humanTurn() && hintsLeft > 0 && live());
        }
        if (miUndo != null) miUndo.setEnabled(canUndo());
        if (moveList != null) moveList.sync();
        if (bFirst != null) {
            bFirst.setEnabled(viewPly > 0); bPrev.setEnabled(viewPly > 0);
            bNext.setEnabled(!live());      bLast.setEnabled(!live());
        }
        if (ocFirst != null) {
            ocFirst.setEnabled(viewPly > 0); ocPrev.setEnabled(viewPly > 0);
            ocNext.setEnabled(!live());      ocLast.setEnabled(!live());
        }
        if (ocHint != null) ocHint.setEnabled(!gameOver && !busy && humanTurn() && hintsLeft > 0 && live());
        if (oc) {
            if (ocTop != null) ocTop.update();
            if (ocBottom != null) ocBottom.update();
        } else {
            topCard.repaint();
            bottomCard.repaint();
        }
        view.repaint();
    }

    // =====================================================================
    //  Game flow
    // =====================================================================
    private void reset() {
        stopAnim();
        paused = false; pendingMove = null; cancelCountdown(); cancelFlip();
        if (miPause != null) miPause.setText(Lang.tr("Pause"));
        epoch++;
        busy = false;
        pos = Chess.Position.start();
        past.clear(); played.clear(); sans.clear(); keys.clear();
        keys.add(pos.key());
        viewPly = 0;
        chatEpoch++; chatFx.clear(); lastChatPly = -10;
        if (view != null) view.clearFx();
        hintMove = null; sel = -1; selMoves.clear();
        hintsLeft = maxHints();
        gameOver = false;
        resigned = false;
        coachBefore = null; coachMv = null; coachPraise = false;
        setupClock();                                 // (also clears clockStarted)
        flipped = mode != Mode.LOCAL && !p1White;     // you always start at the bottom
        updateStatus();
        refresh();
        if (coach != null) { coachOpening = ""; coachSay(coach.intro); }
        if (chatOn()) botSay(say(p2Name, "greet"), 700);
        maybeBotMove();
    }

    // =====================================================================
    //  Main navigation: New Game / Restart / Settings / Leave
    // =====================================================================
    private void buildNavMenu() {
        navMenu = new JPopupMenu();
        navMenu.setOpaque(true);
        navMenu.setBackground(PANEL_BG);
        navMenu.setBorder(new LineBorder(Page.GOLD, 2, true));
        if (mode != Mode.GLOBAL) {                                    // Player vs Bot, Play a Coach and Local: pause / resume
            miPause = new NavItem(Lang.tr("Pause"), Color.WHITE, this::togglePause);
            navMenu.add(miPause);
        }
        if (mode != Mode.GLOBAL) navMenu.add(new NavItem(Lang.tr("New Game"), Color.WHITE, this::newGame));   // back to the picker: coach level / match type / bot
        if (mode != Mode.GLOBAL) {
            miRestart = new NavItem(Lang.tr("Restart"), Color.WHITE, this::restart);
            navMenu.add(miRestart);
        }
        if (mode != Mode.GLOBAL) {                                                                    // OpenChess: Moves > Undo Move
            miUndo = new NavItem(Lang.tr("Undo Move"), Color.WHITE, this::undo);
            navMenu.add(miUndo);
        }
        miHistory = new NavItem(Lang.tr(historyShown ? "Hide History" : "Show History"), Color.WHITE, this::toggleHistory);
        navMenu.add(miHistory);
        navMenu.add(new NavItem(Lang.tr("Settings"), Color.WHITE, this::openSettings));
        navMenu.add(new NavItem(Lang.tr("Leave"), new Color(0xFF8A80), this::leave));
    }

    private void showNav() { showNav(navBtn); }

    private void showNav(Component anchor) {
        int w = 0;
        for (Component c : navMenu.getComponents()) w = Math.max(w, c.getPreferredSize().width);
        w = Math.max(w, navBtn != null ? navBtn.getWidth() - 4 : 170);
        for (Component c : navMenu.getComponents())
            if (c instanceof JComponent) ((JComponent) c).setPreferredSize(new Dimension(w, 38));
        if (oc) {                                                                    // OpenChess screen: opens to the right of the menu button, growing upwards
            navMenu.show(anchor, anchor.getWidth() + 8, anchor.getHeight() - navMenu.getPreferredSize().height);
            return;
        }
        navMenu.show(navBtn, navBtn.getWidth() - (w + 4), navBtn.getHeight() + 4);   // right edges line up
    }

    private Rectangle usableBounds() {
        GraphicsConfiguration gc = dialog.getGraphicsConfiguration();
        Rectangle b = gc.getBounds();
        Insets in = Toolkit.getDefaultToolkit().getScreenInsets(gc);
        return new Rectangle(b.x + in.left, b.y + in.top, b.width - in.left - in.right, b.height - in.top - in.bottom);
    }

    /** Maximize fills the usable screen (taskbar stays visible); choosing it again restores the old size. The state is read from the real window size, so F11 and the title-bar button always agree. */
    private void toggleMaximize() {
        Rectangle usable = usableBounds();
        if (!dialog.getBounds().equals(usable)) {
            normalBounds = dialog.getBounds();
            dialog.setBounds(usable);
        } else {
            Rectangle r = normalBounds;
            if (r == null || r.equals(usable)) {                 // opened already full size: restore to a centred window
                int w = Math.min(1040, usable.width - 80), h = Math.min(820, usable.height - 80);
                r = new Rectangle(usable.x + (usable.width - w) / 2, usable.y + (usable.height - h) / 2, w, h);
            }
            dialog.setBounds(r);
        }
        dialog.validate();
        dialog.repaint();
    }

    /** Restart: same players, same colours, board back to the start. */
    private void restart() {
        if (played.isEmpty()) return;
        if (!gameOver) {
            pauseClock();
            int ok = JOptionPane.showConfirmDialog(dialog, Lang.tr("Restart this game with the same colours?"), Lang.tr("Restart"),
                    JOptionPane.YES_NO_OPTION);
            resumeClock();
            if (ok != JOptionPane.YES_OPTION) return;
        }
        reset();
    }

    /** Back to the picker: coach list (coach games), match type (local) or bot list (Player vs Bot). */
    private void newGame() {
        if (!gameOver && !played.isEmpty()) {
            pauseClock();
            int ok = JOptionPane.showConfirmDialog(dialog, Lang.tr("Start a new game? The current game will be lost."), Lang.tr("New Game"),
                    JOptionPane.YES_NO_OPTION);
            resumeClock();
            if (ok != JOptionPane.YES_OPTION) return;
        }
        epoch++;
        stopAnim();
        final Window owner = parent instanceof Window ? (Window) parent : SwingUtilities.getWindowAncestor(parent);
        dialog.dispose();
        final boolean wasCoach = coach != null;
        final Mode wasMode = mode;
        if (owner instanceof Page) SwingUtilities.invokeLater(() -> {
            Page pg = (Page) owner;
            if (wasCoach) {
                pg.showLearnPicker();      // Learn menu first, so BACK on the coach picker works as usual
                pg.showCoachPicker();
            } else if (wasMode == Mode.LOCAL) pg.showMatchPicker();   // local match: back to Local / Global choice
            else pg.showBotPicker();                                  // Player vs Bot: pick a bot and difficulty again
        });
    }

    /** Player vs Bot and Local match: Pause freezes the clock, blocks the board and holds the bot's reply.
     *  Resume (or a click on the board) starts a 3-2-1 countdown, then the game continues. */
    private void togglePause() {
        if (miPause == null || gameOver || counting) return;
        if (!paused) {
            paused = true;
            pauseClock();
            statusText = Lang.tr("Game paused");
            miPause.setText(Lang.tr("Resume"));
            refresh();
            if (view != null) view.repaint();
            return;
        }
        counting = true;                                            // paused -> countdown -> back to the game
        countStart = System.currentTimeMillis();
        statusText = Lang.tr("Get ready...");
        refresh();
        countTimer = new javax.swing.Timer(16, e -> {
            if (!counting) { ((javax.swing.Timer) e.getSource()).stop(); return; }
            if (System.currentTimeMillis() - countStart >= 3000) finishResume();
            else if (view != null) view.repaint();
        });
        countTimer.start();
    }

    /** Local match: after a move the board stays put for a moment, then turns to the next player. */
    private void startFlipDelay() {
        cancelFlip();
        flipping = true;
        flipTimer = new javax.swing.Timer(LOCAL_FLIP_DELAY_MS, e -> {
            flipTimer = null;
            flipping = false;
            if (closed || gameOver) return;
            refresh();                                   // refresh() now turns the board
        });
        flipTimer.setRepeats(false);
        flipTimer.start();
    }

    private void cancelFlip() {
        flipping = false;
        if (flipTimer != null) { flipTimer.stop(); flipTimer = null; }
    }

    private void cancelCountdown() {
        counting = false;
        if (countTimer != null) { countTimer.stop(); countTimer = null; }
    }

    private void finishResume() {
        cancelCountdown();
        paused = false;
        miPause.setText(Lang.tr("Pause"));
        resumeClock();
        if (pendingMove != null) {
            Chess.Move m = pendingMove;
            pendingMove = null;
            busy = false;
            if (view != null) view.repaint();
            play(m);
            return;
        }
        if (busy) statusText = Lang.trf("%s is thinking...", p2Name);
        else updateStatus();
        refresh();
        if (view != null) view.repaint();
    }

    /** Big 3 / 2 / 1 that pops in and fades, with a ring that fills each second. */
    private void paintCountdown(Graphics2D g0, int w, int h) {
        Graphics2D g = (Graphics2D) g0.create();
        RoyalGambit.aa(g);
        long el = Math.max(0, System.currentTimeMillis() - countStart);
        int n = Math.max(1, 3 - (int) (el / 1000));
        float f = (el % 1000) / 1000f;                               // 0..1 inside the current second
        g.setColor(new Color(10, 14, 38, 205));
        g.fillRect(0, 0, w, h);
        int cx = w / 2, cy = h / 2, r = 86;
        g.setColor(alpha(Page.GOLD, 70));
        g.setStroke(new BasicStroke(6f));
        g.draw(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
        g.setColor(Page.GOLD_LIGHT);
        g.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(cx - r, cy - r, r * 2, r * 2, 90, -360 * f, Arc2D.OPEN));
        float pop = f < 0.25f ? 1.5f - 0.5f * (f / 0.25f) : 1f;      // quick pop-in, then settle
        float a = f < 0.7f ? 1f : Math.max(0f, 1f - (f - 0.7f) / 0.3f);
        Graphics2D gn = (Graphics2D) g.create();
        gn.setComposite(AlphaComposite.SrcOver.derive(a));
        gn.translate(cx, cy);
        gn.scale(pop, pop);
        gn.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 110));
        FontMetrics fm = gn.getFontMetrics();
        String s = String.valueOf(n);
        shadowText(gn, s, -fm.stringWidth(s) / 2, fm.getAscent() / 2 - 8, Page.GOLD_LIGHT);
        gn.dispose();
        g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 20));
        String sub = Lang.tr("GET READY");
        FontMetrics sm = g.getFontMetrics();
        shadowText(g, sub, cx - sm.stringWidth(sub) / 2, cy + r + 44, TEXT);
        g.dispose();
    }

    private void paintPaused(Graphics2D g0, int w, int h) {
        Graphics2D g = (Graphics2D) g0.create();
        RoyalGambit.aa(g);
        g.setColor(new Color(10, 14, 38, 228));                    // covers the position so nobody can think during the pause
        g.fillRect(0, 0, w, h);
        int cx = w / 2, cy = h / 2, bw = 22, bh = 74, gap = 18;
        g.setPaint(new GradientPaint(0, cy - bh / 2f, Page.GOLD_LIGHT, 0, cy + bh / 2f, Page.GOLD));
        g.fill(new RoundRectangle2D.Float(cx - gap / 2f - bw, cy - 90, bw, bh, 8, 8));      // pause icon
        g.fill(new RoundRectangle2D.Float(cx + gap / 2f, cy - 90, bw, bh, 8, 8));
        g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 40));
        String s = Lang.tr("PAUSED");
        FontMetrics fm = g.getFontMetrics();
        shadowText(g, s, cx - fm.stringWidth(s) / 2, cy + 18, Page.GOLD_LIGHT);
        g.setFont(Lang.font(RoyalGambit.SANS, Font.PLAIN, 15));
        String sub = Lang.tr("Click the board or choose MENU > Resume to continue");
        fm = g.getFontMetrics();
        shadowText(g, sub, cx - fm.stringWidth(sub) / 2, cy + 48, TEXT_DIM);
        g.dispose();
    }

    private void leave() {
        if (!gameOver && !played.isEmpty()) {
            pauseClock();
            int ok = JOptionPane.showConfirmDialog(dialog, Lang.tr("Leave the game? The current game will be lost."), Lang.tr("Leave"),
                    JOptionPane.YES_NO_OPTION);
            resumeClock();
            if (ok != JOptionPane.YES_OPTION) return;
        }
        epoch++;
        dialog.dispose();
    }

    private void openSettings() {
        JDialog d = new JDialog(dialog, Lang.tr("Settings"), true);
        d.setUndecorated(true);
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(PANEL_BG);
        p.setBorder(new CompoundBorder(new LineBorder(Page.GOLD, 2, true), new EmptyBorder(22, 24, 20, 24)));
        p.add(Box.createRigidArea(new Dimension(440, 0)));

        // ---- header ----
        JLabel t = new JLabel(Lang.tr("SETTINGS"));
        t.setFont(new Font(RoyalGambit.SERIF, Font.BOLD, 26));
        t.setForeground(Page.GOLD_LIGHT);
        t.setAlignmentX(Component.CENTER_ALIGNMENT);
        p.add(t);
        JLabel sub = new JLabel(Lang.tr("Customise your board and sound"));
        sub.setFont(Lang.font(RoyalGambit.SANS, Font.PLAIN, 13));
        sub.setForeground(TEXT_DIM);
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);
        sub.setBorder(new EmptyBorder(2, 0, 4, 0));
        p.add(sub);

        // ---- BOARD ----
        p.add(caption(Lang.tr("BOARD")));
        Page.SettingCard boardCard = card();
        boolean local = mode == Mode.LOCAL;
        boardCard.add(new ToggleRow(Lang.tr("Show legal move hints"), setHints, true,
                v -> { setHints = v; view.repaint(); }));
        boardCard.add(new ToggleRow(Lang.tr("Show board coordinates"), setCoords, true,
                v -> { setCoords = v; view.repaint(); }));
        boardCard.add(new ToggleRow(Lang.tr("Highlight last move"), setLastMove, local,
                v -> { setLastMove = v; view.repaint(); }));
        p.add(boardCard);

        // ---- SOUND ----
        p.add(caption(Lang.tr("SOUND")));
        Page.SettingCard soundCard = card();
        soundCard.add(new ToggleRow(Lang.tr("Sound effects"), SoundFx.enabled, true,
                v -> { SoundFx.enabled = v; if (v) SoundFx.play(SoundFx.Type.MOVE); }));
        soundCard.add(new ToggleRow(Lang.tr("Metal pawn sound"), PawnSfx.metal, true,           // OpenChess: Pawn Sound > Wood / Metal
                v -> { PawnSfx.setMetal(v); PawnSfx.play(); }));

        JLabel vl = new JLabel(Lang.tr("Sound volume"));
        vl.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 14));
        vl.setForeground(TEXT);
        JLabel vv = new JLabel(Math.round(SoundFx.volume * 100) + "%");
        vv.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 14));
        vv.setForeground(Page.GOLD_LIGHT);
        JPanel vrow = new JPanel(new BorderLayout());
        vrow.setOpaque(false);
        vrow.setBorder(new EmptyBorder(10, 4, 0, 4));
        vrow.add(vl, BorderLayout.WEST);
        vrow.add(vv, BorderLayout.EAST);
        vrow.setAlignmentX(Component.CENTER_ALIGNMENT);
        vrow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        soundCard.add(vrow);

        JSlider vol = new JSlider(0, 100, Math.round(SoundFx.volume * 100));
        Page.goldSlider(vol);                                  // gold track + round thumb, click to jump
        vol.setAlignmentX(Component.CENTER_ALIGNMENT);
        vol.addChangeListener(e -> {
            SoundFx.volume = vol.getValue() / 100f;
            vv.setText(vol.getValue() + "%");
            if (!vol.getValueIsAdjusting()) {
                Page.putI("settings.volume", vol.getValue());                // saved, shared with Menu > Settings
                SoundFx.play(SoundFx.Type.MOVE);                              // preview at the new volume
            }
        });
        soundCard.add(vol);
        p.add(soundCard);

        // ---- BOARD COLOURS ----
        p.add(caption(Lang.tr("BOARD COLOURS")));
        Page.SettingCard themeCard = card();
        JComboBox<String> theme = new JComboBox<>(THEME_NAMES);
        theme.setUI(comboUi());
        theme.setSelectedIndex(setTheme);
        theme.setMaximumRowCount(THEME_NAMES.length);
        theme.setBackground(Page.BG_LIGHT);
        theme.setForeground(Page.CREAM);                  // light text for the selected value
        theme.setBorder(new LineBorder(alpha(Page.GOLD, 170), 1));
        theme.setAlignmentX(Component.CENTER_ALIGNMENT);
        theme.setPreferredSize(new Dimension(300, 40));
        theme.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        theme.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                                    boolean sel, boolean focus) {
                super.getListCellRendererComponent(list, value, index, sel, focus);
                int i = java.util.Arrays.asList(THEME_NAMES).indexOf(String.valueOf(value));
                setIcon(i >= 0 ? new SwatchIcon(THEMES[i][0], THEMES[i][1]) : null);
                setIconTextGap(12);
                setText(Lang.tr(String.valueOf(value)));
                setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 14));
                setOpaque(true);
                setBackground(index < 0 ? Page.BG_LIGHT : sel ? Page.GOLD : PANEL_BG);
                setForeground(index >= 0 && sel ? Page.INK : Page.CREAM);
                setBorder(new EmptyBorder(6, 12, 6, 10));
                return this;
            }
        });
        theme.addActionListener(e -> { setTheme = theme.getSelectedIndex(); view.repaint(); });
        themeCard.add(theme);
        p.add(themeCard);

        // ---- TIME CONTROL ----
        p.add(caption(Lang.tr("TIME CONTROL") + (played.isEmpty() ? "" : "  -  " + Lang.tr("from the next game"))));
        Page.SettingCard timeCard = card();
        JComboBox<String> time = new JComboBox<>(TIME_NAMES);
        time.setUI(comboUi());
        time.setSelectedIndex(setTime);
        time.setMaximumRowCount(TIME_NAMES.length);
        time.setBackground(Page.BG_LIGHT);
        time.setForeground(Page.CREAM);                  // light text for the selected value
        time.setBorder(new LineBorder(alpha(Page.GOLD, 170), 1));
        time.setAlignmentX(Component.CENTER_ALIGNMENT);
        time.setPreferredSize(new Dimension(300, 40));
        time.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        time.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                                    boolean sel, boolean focus) {
                super.getListCellRendererComponent(list, value, index, sel, focus);
                setText(Lang.tr(String.valueOf(value)));
                setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 14));
                setOpaque(true);
                setBackground(index < 0 ? Page.BG_LIGHT : sel ? Page.GOLD : PANEL_BG);
                setForeground(index >= 0 && sel ? Page.INK : Page.CREAM);
                setBorder(new EmptyBorder(6, 12, 6, 10));
                return this;
            }
        });
        time.addActionListener(e -> {
            setTime = time.getSelectedIndex();
            Page.putI("settings.clock", setTime);                         // remembered for the next time you play
            if (played.isEmpty()) { setupClock(); refresh(); }            // no move yet: applies right away
        });
        timeCard.add(time);
        p.add(timeCard);

        // ---- footer ----
        JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.CENTER_ALIGNMENT);
        row.setBorder(new EmptyBorder(20, 0, 0, 0));
        row.add(new Btn(Lang.tr("DONE"), false, d::dispose));
        p.add(row);

        d.getRootPane().registerKeyboardAction(e -> d.dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        d.setContentPane(p);
        d.pack();
        d.setLocationRelativeTo(dialog);
        pauseClock();
        d.setVisible(true);
        resumeClock();
    }

    /** Gold drop-down skin whose closed box always has dark text on the light-blue field (the default turned dark-on-dark once the box had keyboard focus). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Page.GoldComboUI comboUi() {
        return new Page.GoldComboUI() {
            @Override public void paintCurrentValue(Graphics g, Rectangle r, boolean hasFocus) {
                ListCellRenderer rd = comboBox.getRenderer();
                Component c = rd.getListCellRendererComponent(listBox, comboBox.getSelectedItem(), -1, false, false);
                c.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 15));
                c.setForeground(Page.CREAM);                // light text on the dark box
                c.setBackground(Page.BG_LIGHT);
                currentValuePane.paintComponent(g, c, comboBox, r.x, r.y, r.width, r.height, c instanceof JPanel);
            }
        };
    }

    /** Small gold section caption with a thin line to its right. */
    private static JComponent caption(String text) {
        JComponent c = new JComponent() {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                RoyalGambit.aa(g);
                g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 12));
                g.setColor(Page.GOLD);
                int y = getHeight() - 8;
                g.drawString(text, 4, y);
                int tx = 4 + g.getFontMetrics().stringWidth(text) + 10;
                g.setColor(alpha(Page.GOLD, 70));
                g.drawLine(tx, y - 4, getWidth() - 4, y - 4);
                g.dispose();
            }
        };
        c.setPreferredSize(new Dimension(300, 34));
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        c.setAlignmentX(Component.CENTER_ALIGNMENT);
        return c;
    }

    /** Rounded translucent card that groups related settings. */
    private static Page.SettingCard card() {
        Page.SettingCard c = new Page.SettingCard();
        c.setBorder(new EmptyBorder(8, 16, 12, 16));
        c.setAlignmentX(Component.CENTER_ALIGNMENT);
        return c;
    }

    /** Two-tone square preview of a board colour theme. */
    private static class SwatchIcon implements Icon {
        final Color light, dark;
        SwatchIcon(Color light, Color dark) { this.light = light; this.dark = dark; }
        public int getIconWidth()  { return 32; }
        public int getIconHeight() { return 18; }
        public void paintIcon(Component c, Graphics g0, int x, int y) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            Shape s = new RoundRectangle2D.Float(x, y, 32, 18, 6, 6);
            Shape old = g.getClip();
            g.clip(s);
            g.setColor(light); g.fillRect(x, y, 16, 18);
            g.setColor(dark);  g.fillRect(x + 16, y, 16, 18);
            g.setClip(old);
            g.setColor(alpha(Page.GOLD, 180));
            g.draw(s);
            g.dispose();
        }
    }

    /** One setting row: label on the left, animated-looking on/off switch on the right. Click anywhere to toggle. */
    private static class ToggleRow extends JComponent {
        final String text;
        final boolean divider;
        boolean on, hover;
        ToggleRow(String text, boolean on, boolean divider, java.util.function.Consumer<Boolean> set) {
            this.text = text; this.on = on; this.divider = divider;
            setPreferredSize(new Dimension(340, 42));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            setAlignmentX(Component.CENTER_ALIGNMENT);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e)  { hover = false; repaint(); }
                @Override public void mouseClicked(MouseEvent e) {
                    ToggleRow.this.on = !ToggleRow.this.on;
                    set.accept(ToggleRow.this.on);
                    repaint();
                }
            });
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), h = getHeight();
            if (hover) {
                g.setColor(alpha(Page.GOLD, 20));
                g.fill(new RoundRectangle2D.Float(0, 2, w, h - 4, 10, 10));
            }
            if (divider) {
                g.setColor(alpha(Page.GOLD, 40));
                g.drawLine(4, h - 1, w - 4, h - 1);
            }
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 15));
            g.setColor(TEXT);
            FontMetrics fm = g.getFontMetrics();
            g.drawString(text, 6, (h - fm.getHeight()) / 2 + fm.getAscent());

            int sw = 46, sh = 24, x = w - sw - 6, y = (h - sh) / 2;
            Shape track = new RoundRectangle2D.Float(x, y, sw, sh, sh, sh);
            if (on) g.setPaint(new GradientPaint(x, 0, Page.GOLD, x + sw, 0, Page.GOLD_LIGHT));
            else    g.setColor(new Color(255, 255, 255, 38));
            g.fill(track);
            g.setColor(on ? Page.GOLD_LIGHT : alpha(TEXT_DIM, 140));
            g.setStroke(new BasicStroke(1.3f));
            g.draw(track);
            int kd = sh - 8, kx = on ? x + sw - kd - 4 : x + 4;
            g.setColor(new Color(0, 0, 0, 60));
            g.fill(new Ellipse2D.Double(kx, y + 5, kd, kd));
            g.setColor(on ? PANEL_BG : TEXT_DIM);
            g.fill(new Ellipse2D.Double(kx, y + 4, kd, kd));
            g.dispose();
        }
    }

    // =====================================================================
    //  Profiles (click an avatar): Elo, colour, bio and your record against this bot (OpenChess)
    // =====================================================================
    /** Elo shown for a side, or -1 for "--" (a local opponent with no rating). */
    private int eloOf(boolean white) {
        boolean me = white == p1White;
        if (mode == Mode.LOCAL) return -1;
        if (me) return playerElo();
        if (coach != null) return coach.rating;
        if (mode == Mode.GLOBAL) return p2Elo;                    // online opponent: rating passed in to playGlobal
        if (mode != Mode.BOT) return -1;
        Integer e = BOT_ELO.get(p2Name);
        return e != null ? e : LEVEL_ELO[Math.max(0, Math.min(level, LEVEL_ELO.length - 1))];
    }

    private String recKey(String wld) { return "rec." + p1Name + "." + p2Name + "." + wld; }

    private static void profileLine(JPanel p, String t, Font f, Color c) {
        JLabel l = new JLabel(t);
        l.setFont(f);
        l.setForeground(c);
        l.setAlignmentX(Component.CENTER_ALIGNMENT);
        p.add(l);
        p.add(Box.createVerticalStrut(4));
    }

    private void showProfile(boolean white) {
        final boolean me = white == p1White;
        final String name = nameOf(white);
        final Page.Bot av = avatar(white);
        final JDialog d = new JDialog(dialog, Lang.tr(me ? "Your profile" : "Opponent profile"), true);
        d.setUndecorated(true);
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(PANEL_BG);
        p.setBorder(new CompoundBorder(new LineBorder(Page.GOLD, 2, true), new EmptyBorder(22, 34, 20, 34)));
        p.add(Box.createRigidArea(new Dimension(300, 0)));

        JComponent pic = new JComponent() {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                RoyalGambit.aa(g);
                int sz = 96;
                drawAvatarPic(g, name, av, (getWidth() - sz) / 2, 0, sz);
                g.dispose();
            }
        };
        pic.setPreferredSize(new Dimension(120, 100));
        pic.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));
        pic.setAlignmentX(Component.CENTER_ALIGNMENT);
        p.add(pic);
        p.add(Box.createVerticalStrut(10));

        profileLine(p, name, new Font(RoyalGambit.SERIF, Font.BOLD, 24), Page.GOLD_LIGHT);
        int elo = eloOf(white);
        profileLine(p, "Elo: " + (elo >= 0 ? String.valueOf(elo) : "--"), Lang.font(RoyalGambit.SANS, Font.PLAIN, 15), TEXT);
        profileLine(p, Lang.tr(white ? "Plays White" : "Plays Black"), Lang.font(RoyalGambit.SANS, Font.PLAIN, 15), TEXT);
        String bio = !me && coach == null && mode == Mode.BOT ? BOT_BIO.get(p2Name) : null;
        if (bio != null) profileLine(p, bio, Lang.font(RoyalGambit.SANS, Font.ITALIC, 13), TEXT_DIM);
        if (mode == Mode.BOT && coach == null) {
            int w = Page.getI(recKey("w"), 0), l = Page.getI(recKey("l"), 0), dr = Page.getI(recKey("d"), 0);
            p.add(Box.createVerticalStrut(6));
            profileLine(p, me ? Lang.trf("Your record vs %s", p2Name) : Lang.trf("%s record vs you", p2Name),
                    Lang.font(RoyalGambit.SANS, Font.BOLD, 13), Page.GOLD);
            profileLine(p, (me ? w : l) + " W    " + (me ? l : w) + " L    " + dr + " D", Lang.font(RoyalGambit.SANS, Font.PLAIN, 15), TEXT);
        }
        JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.CENTER_ALIGNMENT);
        row.setBorder(new EmptyBorder(14, 0, 0, 0));
        row.add(new Btn(Lang.tr("DONE"), false, d::dispose));
        p.add(row);

        d.getRootPane().registerKeyboardAction(e -> d.dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        d.setContentPane(p);
        d.pack();
        d.setLocationRelativeTo(dialog);
        pauseClock();
        d.setVisible(true);
        resumeClock();
    }

    // =====================================================================
    //  Coach mode: comments, undo, resign
    // =====================================================================
    private void coachSay(String t) {
        if (coachCard != null) { coachCard.say(t); coachCard.repaint(); }
    }

    /** The coach reacts to the move that was just played (by you or by the coach). */
    private void coachReact(String san, boolean byHuman) {
        coachOpening = CoachTalk.opening(sans);
        final int ply = sans.size();
        if (gameOver) {
            boolean mate = pos.legal().isEmpty() && pos.inCheck(pos.white);
            boolean humanWon = mate && (!pos.white) == p1White;
            coachSay(!mate ? "A draw. We both fought well! Want to play again?"
                    : humanWon ? "Checkmate! You beat me. Well played!"
                    : "Checkmate. Good game! Use MENU > Undo Move to take a move back and try another idea.");
            return;
        }
        boolean check = pos.inCheck(pos.white);
        if (byHuman) {
            coachSay(CoachTalk.forHuman(san, ply, check));
            coachBefore = past.get(past.size() - 1);      // the bot's worker checks if this was a "hint move"
            coachMv = played.get(played.size() - 1);
        } else {
            coachSay((coachPraise ? "That was the move I'd have suggested! " : "") + CoachTalk.forCoach(san, ply, check));
            coachPraise = false;
        }
    }

    /** Undo is available in coach games, Player vs Bot and Local matches (not in Global). A finished game that was already counted in Stats cannot be undone. */
    private boolean canUndo() {
        if (mode == Mode.GLOBAL || paused || counting || busy || resigned || played.isEmpty()) return false;
        if (coach == null && gameOver) return false;
        if (mode != Mode.LOCAL && !humanTurn() && !gameOver) return false;
        return true;
    }

    /** Take back your last move (and the opponent's reply). In a local match only the last move is taken back. */
    private void undo() {
        if (!canUndo()) return;
        stopAnim();
        cancelFlip();
        int n = Math.min(mode == Mode.LOCAL ? 1 : humanTurn() ? 2 : 1, played.size());
        epoch++;
        busy = false;
        Chess.Position back = pos;
        for (int i = 0; i < n; i++) {
            back = past.remove(past.size() - 1);
            played.remove(played.size() - 1);
            sans.remove(sans.size() - 1);
            keys.remove(keys.size() - 1);
        }
        pos = back;
        viewPly = played.size();
        if (view != null) view.clearFx();
        hintMove = null; sel = -1; selMoves.clear();
        coachBefore = null; coachMv = null; coachPraise = false;
        chatEpoch++; chatFx.clear(); lastChatPly = -10;
        syncClockSide();
        updateStatus();
        if (coach != null) coachOpening = CoachTalk.opening(sans);
        refresh();
        if (coach != null) coachSay("No problem, take that move back and try another idea.");
        maybeBotMove();
    }

    /** After the board went back in time the clock of the side to move must be the one that runs. */
    private void syncClockSide() {
        if (clock == null || !clockStarted) return;
        int want = pos.white ? ChessClock.WHITE : ChessClock.BLACK;
        if (clock.activeSide() != want) clock.switchTurn();
    }

    /** OpenChess: while browsing back you may play on from that position; the later moves are dropped. */
    private boolean canBranch() {
        return !live() && !resigned && !paused && !counting && (coach != null || !gameOver);
    }

    private void branchHere() {
        final int v = viewPly;
        stopAnim();
        cancelFlip();
        epoch++;                                         // cancels a bot move that is still being calculated
        busy = false;
        pendingMove = null;
        Chess.Position keep = past.get(v);               // the position after v moves
        for (int i = played.size() - 1; i >= v; i--) { played.remove(i); sans.remove(i); past.remove(i); }
        while (keys.size() > v + 1) keys.remove(keys.size() - 1);
        pos = keep;
        gameOver = false; endMessage = null;
        hintMove = null; sel = -1; selMoves.clear();
        coachBefore = null; coachMv = null; coachPraise = false;
        if (view != null) view.clearFx();
        chatEpoch++; chatFx.clear(); lastChatPly = -10;
        syncClockSide();
    }

    /** Shows or hides the move history (arrow tab, MENU, Ctrl+H). */
    private void toggleHistory() {
        historyShown = !historyShown;
        JComponent hp = oc ? ocHist : historyPanel;
        if (hp != null) {
            hp.setVisible(historyShown);
            Container c = hp.getParent();
            if (c != null) { c.revalidate(); c.repaint(); }
        }
        if (oc && ocMid != null) { ocMid.revalidate(); ocMid.repaint(); }          // the arrow tab moves with the history
        if (miHistory != null) miHistory.setText(Lang.tr(historyShown ? "Hide History" : "Show History"));
        if (edgeTab != null) edgeTab.repaint();
    }

    private EdgeTab edgeTab;

    private JComponent buildEdgeTab() {
        edgeTab = new EdgeTab();
        JPanel holder = new JPanel(new GridBagLayout());
        holder.setOpaque(false);
        holder.setPreferredSize(new Dimension(20, 100));
        holder.add(edgeTab);
        return holder;
    }

    /** Small arrow tab next to the move history: click to hide it (arrow points right) or bring it back (arrow points left). */
    private final class EdgeTab extends JComponent {
        boolean hover;
        EdgeTab() {
            setPreferredSize(new Dimension(18, 64));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText(Lang.tr("Hide / show move history"));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
                @Override public void mouseClicked(MouseEvent e) { toggleHistory(); }
            });
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), h = getHeight();
            g.setColor(hover ? new Color(70, 76, 100, 235) : new Color(10, 12, 24, 200));
            g.fill(new RoundRectangle2D.Float(0, 0, w, h, 12, 12));
            g.setColor(oc ? new Color(255, 255, 255, 60) : alpha(Page.GOLD, 120));
            g.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, h - 1, 12, 12));
            double cx = w / 2.0, cy = h / 2.0, d = historyShown ? 1 : -1;
            Path2D a = new Path2D.Double();
            a.moveTo(cx - 3.5 * d, cy - 9);
            a.lineTo(cx + 3.5 * d, cy);
            a.lineTo(cx - 3.5 * d, cy + 9);
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(a);
            g.dispose();
        }
    }

    /** Optional background picture behind the whole window (backgroundv1.jpg / .png next to the program). */
    private void installBackground(JPanel content) {
        final BufferedImage src0 = backgroundImage();
        if (src0 == null) return;
        final JComponent bg = new JComponent() {
            BufferedImage scaled;
            int sw = -1, sh = -1;
            @Override protected void paintComponent(Graphics g0) {
                int w = getWidth(), h = getHeight();
                if (w < 2 || h < 2) return;
                if (scaled == null || sw != w || sh != h) {
                    double k = Math.max(w / (double) src0.getWidth(), h / (double) src0.getHeight());
                    int dw = (int) Math.ceil(src0.getWidth() * k), dh = (int) Math.ceil(src0.getHeight() * k);
                    BufferedImage cur = src0;
                    while (cur.getWidth() / 2 >= dw && cur.getHeight() / 2 >= dh) {      // halve step by step so it stays smooth
                        BufferedImage half = new BufferedImage(cur.getWidth() / 2, cur.getHeight() / 2, BufferedImage.TYPE_INT_RGB);
                        Graphics2D hg = half.createGraphics();
                        hg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                        hg.drawImage(cur, 0, 0, half.getWidth(), half.getHeight(), null);
                        hg.dispose();
                        cur = half;
                    }
                    BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
                    Graphics2D og = out.createGraphics();
                    og.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                    og.drawImage(cur, (w - dw) / 2, (h - dh) / 2, dw, dh, null);
                    og.dispose();
                    scaled = out; sw = w; sh = h;
                }
                g0.drawImage(scaled, 0, 0, null);
            }
        };
        final JLayeredPane lp = dialog.getLayeredPane();
        lp.add(bg, Integer.valueOf(JLayeredPane.FRAME_CONTENT_LAYER.intValue() - 1));
        bg.setBounds(0, 0, lp.getWidth(), lp.getHeight());
        lp.addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { bg.setBounds(0, 0, lp.getWidth(), lp.getHeight()); }
        });
        content.setOpaque(false);
    }

    /** Coach games, Player vs Bot and Global match: you resign and the opponent wins. (Local matches use resignLocal.) */
    private void resign() {
        if (gameOver || paused || counting || mode == Mode.LOCAL) return;
        pauseClock();
        int ok = JOptionPane.showConfirmDialog(dialog, Lang.tr("Resign this game?"), Lang.tr("Resign"),
                JOptionPane.YES_NO_OPTION);
        resumeClock();
        if (ok != JOptionPane.YES_OPTION) return;
        epoch++;
        busy = false; resigned = true;
        pendingMove = null;
        sel = -1; selMoves.clear(); hintMove = null;
        gameOver = true;
        if (clock != null) clock.stop();
        endMessage = Lang.trf("%s wins by resignation.", coach != null ? coach.name : p2Name);
        statusText = endMessage;
        chatEnd("loss");
        recordResult("loss");                                     // counted in Stats for Player vs Bot and Global (coach games are practice)
        SoundFx.play(SoundFx.Type.LOSE);
        if (coach != null) coachSay("Good effort! Every game teaches something. Use MENU > Restart to play again.");
        refresh();
        playEndAnim("loss", endMessage);
    }

    /** Local match: either player can resign. Asks who is resigning, then the other player wins. */
    private void resignLocal() {
        if (mode != Mode.LOCAL || gameOver || paused) return;
        pauseClock();
        String[] opts = { Lang.trf("%s resigns", whiteName()), Lang.trf("%s resigns", blackName()), Lang.tr("Cancel") };
        int pick = JOptionPane.showOptionDialog(dialog, Lang.tr("Who is resigning?"), Lang.tr("Resign"),
                JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, opts, opts[pos.white ? 0 : 1]);
        resumeClock();
        if (pick != 0 && pick != 1) return;
        boolean whiteResigns = pick == 0;
        epoch++;
        busy = false; resigned = true;
        sel = -1; selMoves.clear(); hintMove = null;
        gameOver = true;
        if (clock != null) clock.stop();
        String winner = whiteResigns ? blackName() : whiteName();
        endMessage = Lang.trf("%s wins by resignation.", winner);
        statusText = endMessage;
        recordResult(whiteResigns == p1White ? "loss" : "win");   // result from player 1's point of view
        SoundFx.play(SoundFx.Type.WIN);
        refresh();
        playEndAnim("win", endMessage);
    }

    /** Coach avatar + speech bubble (typewriter text) + opening name. */
    private class CoachCard extends JComponent {
        private String full = "";
        private int shown;
        private final javax.swing.Timer typer;

        CoachCard() {
            setPreferredSize(new Dimension(250, 190));
            setMinimumSize(new Dimension(220, 150));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 190));
            typer = new javax.swing.Timer(16, e -> {
                shown = Math.min(full.length(), shown + 2);
                if (shown >= full.length()) ((javax.swing.Timer) e.getSource()).stop();
                repaint();
            });
        }

        void say(String t) { full = t == null ? "" : t; shown = 0; typer.restart(); }
        void stop() { typer.stop(); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), h = getHeight();
            Shape s = new RoundRectangle2D.Float(1, 1, w - 3, h - 3, 16, 16);
            g.setColor(alpha(PANEL_BG, 215));
            g.fill(s);
            g.setColor(alpha(Page.GOLD, 150));
            g.setStroke(new BasicStroke(1.5f));
            g.draw(s);

            // coach avatar, name (two short lines so "Wise Chess Master" fits), Elo
            Page.drawAvatar(g, coach.look, 12, 14, 56);
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 12));
            FontMetrics nf = g.getFontMetrics();
            String cname = coach.name.replace("Coach ", "");
            int sp = cname.lastIndexOf(' ');
            String n1 = sp > 0 ? cname.substring(0, sp) : cname, n2 = sp > 0 ? cname.substring(sp + 1) : "";
            shadowText(g, n1, 40 - nf.stringWidth(n1) / 2, 84, TEXT);
            if (!n2.isEmpty()) shadowText(g, n2, 40 - nf.stringWidth(n2) / 2, 97, TEXT);
            g.setFont(Lang.font(RoyalGambit.SANS, Font.PLAIN, 12));
            nf = g.getFontMetrics();
            String rt = "Elo " + coach.rating;
            shadowText(g, rt, 40 - nf.stringWidth(rt) / 2, 111, TEXT_DIM);

            // speech bubble
            int bx = 82, by = 12, bw = w - bx - 12, bh = h - by - 38;
            g.setColor(Color.WHITE);
            g.fill(new RoundRectangle2D.Float(bx, by, bw, bh, 14, 14));
            Path2D.Float tail = new Path2D.Float();
            tail.moveTo(bx + 1, by + 20); tail.lineTo(bx - 9, by + 29); tail.lineTo(bx + 1, by + 36);
            tail.closePath();
            g.fill(tail);
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 13));
            g.setColor(new Color(0x1E2A44));
            FontMetrics fm = g.getFontMetrics();
            int lineH = fm.getHeight() + 1, maxLines = Math.max(1, (bh - 14) / lineH);
            int y = by + 10 + fm.getAscent(), rem = shown;
            String[] lines = Page.wrap(full, fm, bw - 24);
            for (int i = 0; i < lines.length && i < maxLines && rem > 0; i++) {
                g.drawString(lines[i].substring(0, Math.min(rem, lines[i].length())), bx + 12, y);
                rem -= lines[i].length() + 1;
                y += lineH;
            }

            // opening name
            boolean none = coachOpening == null || coachOpening.isEmpty();
            g.setColor(alpha(Page.GOLD, 90));
            g.drawLine(12, h - 30, w - 12, h - 30);
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 13));
            fm = g.getFontMetrics();
            String op = Lang.tr("Opening") + ": " + (none ? "-" : coachOpening);
            while (op.length() > 4 && fm.stringWidth(op) > w - 28) op = op.substring(0, op.length() - 4) + "...";
            shadowText(g, op, 14, h - 11, none ? TEXT_DIM : Page.GOLD_LIGHT);
            g.dispose();
        }
    }

    // =====================================================================
    //  End-of-game animation: VICTORY (gold rays + confetti), DEFEAT (dim + rain + shake), DRAW (doors close + ring)
    //  Plays over the board for about 3 seconds, then the result dialog opens.
    // =====================================================================
    private EndAnim anim;

    /** result = "win", "loss" or "draw" (from your point of view; in local games either side's win is a "win"). */
    private void playEndAnim(String result, String msg) {
        stopAnim();
        String kind = (mode == Mode.LOCAL && result.equals("loss")) ? "win" : result;
        final String text = (msg == null ? "" : msg) + (eloNote.isEmpty() ? "" : "   |   " + eloNote);
        eloNote = "";
        anim = new EndAnim(kind, text, () -> { if (!closed) Page.info(dialog, text); });
        anim.start();
    }

    private void stopAnim() {
        if (anim == null) return;
        anim.cancel();
        anim = null;
        if (view != null) view.repaint();
    }

    private static final class Spark {
        float x0, speed, amp, freq, phase, size, delay, rot, spin;
        int color;
    }

    private class EndAnim {
        private final int DUR = 3200, FADE = 450;
        private final String kind, msg;
        private final Runnable done;
        private final long t0 = System.currentTimeMillis();
        private final javax.swing.Timer timer;
        private final Spark[] sparks;
        private boolean cancelled;
        private final Color[] CONFETTI = { new Color(0xF5D98F), new Color(0xFFFFFF), new Color(0xE8B93B),
                                           new Color(0x6FA8FF), new Color(0xFF7A8A), new Color(0x7BE0A0) };

        EndAnim(String kind, String msg, Runnable done) {
            this.kind = kind; this.msg = msg; this.done = done;
            Random r = new Random();
            int n = kind.equals("win") ? 140 : kind.equals("loss") ? 90 : 0;
            sparks = new Spark[n];
            for (int i = 0; i < n; i++) {
                Spark s = new Spark();
                s.x0 = r.nextFloat();
                s.speed = kind.equals("win") ? 140 + r.nextFloat() * 220 : 520 + r.nextFloat() * 420;
                s.amp = 10 + r.nextFloat() * 30;
                s.freq = 1.5f + r.nextFloat() * 3f;
                s.phase = r.nextFloat() * 6.28f;
                s.size = kind.equals("win") ? 7 + r.nextFloat() * 8 : 10 + r.nextFloat() * 14;
                s.delay = kind.equals("win") ? r.nextFloat() * 1.4f : r.nextFloat() * 0.6f;
                s.rot = r.nextFloat() * 6.28f;
                s.spin = (r.nextFloat() - 0.5f) * 10f;
                s.color = r.nextInt(CONFETTI.length);
                sparks[i] = s;
            }
            timer = new javax.swing.Timer(16, e -> {
                if (cancelled) { ((javax.swing.Timer) e.getSource()).stop(); return; }
                if (System.currentTimeMillis() - t0 >= DUR) { finish(); return; }
                if (view != null) view.repaint();
            });
        }

        void start() { timer.start(); if (view != null) view.repaint(); }
        void cancel() { cancelled = true; timer.stop(); }
        private void finish() {
            timer.stop();
            if (cancelled) return;
            if (anim == this) anim = null;
            if (view != null) view.repaint();
            SwingUtilities.invokeLater(done);
        }

        private float easeOutBack(float x) { x = Math.max(0f, Math.min(1f, x)); float c = 1.70158f; return 1 + (c + 1) * (float) Math.pow(x - 1, 3) + c * (float) Math.pow(x - 1, 2); }
        private float easeOut(float x) { x = Math.max(0f, Math.min(1f, x)); return 1 - (1 - x) * (1 - x) * (1 - x); }
        private float bounce(float x) {
            x = Math.max(0f, Math.min(1f, x));
            float n1 = 7.5625f, d1 = 2.75f;
            if (x < 1 / d1) return n1 * x * x;
            if (x < 2 / d1) { x -= 1.5f / d1; return n1 * x * x + 0.75f; }
            if (x < 2.5 / d1) { x -= 2.25f / d1; return n1 * x * x + 0.9375f; }
            x -= 2.625f / d1; return n1 * x * x + 0.984375f;
        }

        void paint(Graphics2D g0, int w, int h) {
            long el = System.currentTimeMillis() - t0;
            float fade = el > DUR - FADE ? Math.max(0f, (DUR - el) / (float) FADE) : 1f;
            float t = el / 1000f;
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            g.setComposite(AlphaComposite.SrcOver.derive(fade));
            int cx = w / 2, cy = h / 2;

            if (kind.equals("win")) {
                // soft gold glow + slowly turning rays
                float gp = easeOut(el / 600f);
                g.setPaint(new RadialGradientPaint(cx, cy, Math.max(w, h) * 0.6f, new float[]{0f, 1f},
                        new Color[]{alpha(Page.GOLD_LIGHT, (int) (110 * gp)), alpha(Page.GOLD, 0)}));
                g.fillRect(0, 0, w, h);
                Graphics2D gr = (Graphics2D) g.create();
                gr.translate(cx, cy);
                gr.rotate(t * 0.5);
                gr.setColor(alpha(Page.GOLD_LIGHT, (int) (45 * gp)));
                double rad = Math.max(w, h);
                for (int i = 0; i < 12; i++) {
                    double a = i * Math.PI / 6;
                    Path2D.Double ray = new Path2D.Double();
                    ray.moveTo(0, 0);
                    ray.lineTo(Math.cos(a) * rad, Math.sin(a) * rad);
                    ray.lineTo(Math.cos(a + 0.18) * rad, Math.sin(a + 0.18) * rad);
                    ray.closePath();
                    gr.fill(ray);
                }
                gr.dispose();
                drawConfetti(g, w, h, t);
                banner(g, cx, cy, Lang.tr("VICTORY!"), msg, 0xFFF6E0, 0xF5D98F, 0xFFFFFF, 0x3B2A0A, easeOutBack(el / 650f));
            } else if (kind.equals("loss")) {
                float dp = Math.min(1f, el / 500f);
                g.setColor(new Color(8, 10, 26, (int) (150 * dp)));
                g.fillRect(0, 0, w, h);
                g.setPaint(new RadialGradientPaint(cx, cy, Math.max(w, h) * 0.7f, new float[]{0.4f, 1f},
                        new Color[]{new Color(0, 0, 0, 0), new Color(120, 0, 20, (int) (110 * dp))}));
                g.fillRect(0, 0, w, h);
                drawRain(g, w, h, t);
                float drop = bounce(el / 750f);
                int shake = el < 900 ? (int) (Math.sin(el / 22.0) * 9 * (1 - el / 900f)) : 0;
                banner(g, cx + shake, (int) (cy - (1 - drop) * h * 0.6f), Lang.tr("DEFEAT"), msg,
                        0x5A1F2B, 0x2A0E15, 0xC0485A, 0xFFD9DD, 1f);
            } else {
                g.setColor(new Color(10, 14, 40, (int) (90 * Math.min(1f, el / 400f))));
                g.fillRect(0, 0, w, h);
                float p = easeOut(el / 550f);
                if (p >= 1f) {                                   // pulsing silver ring once the doors have met
                    g.setColor(alpha(new Color(0xE6E8FA), 110));
                    g.setStroke(new BasicStroke(3f));
                    double r = 105 + 9 * Math.sin(t * 4.5);
                    g.draw(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
                    double r2 = r + 22 + 6 * Math.sin(t * 4.5 + 1);
                    g.setColor(alpha(new Color(0xE6E8FA), 55));
                    g.draw(new Ellipse2D.Double(cx - r2, cy - r2, r2 * 2, r2 * 2));
                }
                int off = (int) ((1 - p) * w / 2);
                Graphics2D gl = (Graphics2D) g.create();         // left half slides in from the left ...
                gl.clipRect(0, 0, cx, h);
                gl.translate(-off, 0);
                banner(gl, cx, cy, Lang.tr("DRAW"), msg, 0xE6E8FA, 0xAEB4D8, 0xFFFFFF, 0x0B2545, 1f);
                gl.dispose();
                Graphics2D gt = (Graphics2D) g.create();         // ... right half from the right
                gt.clipRect(cx, 0, w - cx, h);
                gt.translate(off, 0);
                banner(gt, cx, cy, Lang.tr("DRAW"), msg, 0xE6E8FA, 0xAEB4D8, 0xFFFFFF, 0x0B2545, 1f);
                gt.dispose();
            }
            g.dispose();
        }

        private void drawConfetti(Graphics2D g, int w, int h, float t) {
            for (Spark s : sparks) {
                float lt = t - s.delay;
                if (lt < 0) continue;
                float y = (-20 + s.speed * lt) % (h + 40) ;
                float x = s.x0 * w + (float) Math.sin(lt * s.freq + s.phase) * s.amp;
                Graphics2D gc = (Graphics2D) g.create();
                gc.translate(x, y);
                gc.rotate(s.rot + s.spin * lt);
                gc.setColor(CONFETTI[s.color]);
                gc.fill(new Rectangle2D.Float(-s.size / 2, -s.size / 4, s.size, s.size / 2));
                gc.dispose();
            }
        }

        private void drawRain(Graphics2D g, int w, int h, float t) {
            g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(new Color(0x8FA3C8 | 0x78000000, true));
            for (Spark s : sparks) {
                float lt = t - s.delay;
                if (lt < 0) continue;
                float y = (-20 + s.speed * lt) % (h + 40);
                float x = s.x0 * w;
                g.draw(new Line2D.Float(x, y, x - 4, y + s.size));
            }
        }

        /** Rounded plaque with a big title and the result message under it. */
        private void banner(Graphics2D g0, int cx, int cy, String title, String sub, int top, int bot, int edge, int txt, float scale) {
            if (scale <= 0.001f) return;
            Graphics2D g = (Graphics2D) g0.create();
            g.translate(cx, cy);
            g.scale(scale, scale);
            Font tf = Lang.font(RoyalGambit.SANS, Font.BOLD, 56);
            g.setFont(tf);
            FontMetrics fm = g.getFontMetrics();
            int maxW = Math.max(200, (view != null ? view.getWidth() : 640) - 90);
            while (fm.stringWidth(title) + 90 > maxW && tf.getSize() > 20) { tf = tf.deriveFont(tf.getSize2D() - 2f); g.setFont(tf); fm = g.getFontMetrics(); }
            int tw = fm.stringWidth(title);
            Font sf = Lang.font(RoyalGambit.SANS, Font.PLAIN, 15);
            FontMetrics sm = g.getFontMetrics(sf);
            while (sm.stringWidth(sub) + 60 > maxW && sf.getSize() > 9) { sf = sf.deriveFont(sf.getSize2D() - 1f); sm = g.getFontMetrics(sf); }
            int sw = sm.stringWidth(sub);
            int bw = Math.max(tw, sw) + 90, bh = fm.getHeight() + sm.getHeight() + 34;
            RoundRectangle2D.Float r = new RoundRectangle2D.Float(-bw / 2f, -bh / 2f, bw, bh, 30, 30);
            g.setColor(new Color(0, 0, 0, 90));
            g.fill(new RoundRectangle2D.Float(-bw / 2f + 4, -bh / 2f + 8, bw, bh, 30, 30));
            g.setPaint(new GradientPaint(0, -bh / 2f, new Color(top), 0, bh / 2f, new Color(bot)));
            g.fill(r);
            g.setColor(new Color(edge));
            g.setStroke(new BasicStroke(2.6f));
            g.draw(r);
            int ty = -bh / 2 + 14 + fm.getAscent();
            g.setFont(tf);
            g.setColor(new Color(txt));
            g.drawString(title, -tw / 2, ty);
            g.setFont(sf);
            g.setColor(new Color((txt & 0xFFFFFF) | 0xB0000000, true));
            g.drawString(sub, -sw / 2, ty + sm.getHeight() + 6);
            g.dispose();
        }
    }

    private void flip() { flipped = !flipped; refresh(); }

    /** Shows the engine's suggested move for the side to move (blue squares on the board). */
    private void hint() {
        if (mode == Mode.LOCAL || paused || gameOver || busy || !humanTurn() || hintMove != null || !live()) return;
        if (hintsLeft <= 0) {
            statusText = "No hints left (" + maxHints() + " per game)";
            refresh();
            return;
        }
        hintsLeft--;
        final Chess.Position snap = pos;
        final int myEpoch = epoch;
        statusText = "Looking for a good move...";
        refresh();
        new SwingWorker<Chess.Move, Void>() {
            @Override protected Chess.Move doInBackground() { return Chess.Ai.choose(snap, 1, new Random()); }
            @Override protected void done() {
                if (closed || myEpoch != epoch) return;
                if (pos != snap) { hintsLeft++; refresh(); return; }        // you moved first: the hint is not used up
                try {
                    Chess.Move m = get();
                    if (m != null) {
                        hintMove = m;
                        String hs = snap.san(m);
                        statusText = coach != null ? "Hint: " + hs : "Hint: " + hs + "  (" + hintsLeft + " left)";
                        if (coach != null) coachSay("Try " + hs + ". " + CoachTalk.why(hs));
                    } else { hintsLeft++; updateStatus(); }
                } catch (Exception ex) { hintsLeft++; updateStatus(); }
                refresh();
            }
        }.execute();
    }

    /** Report the finished game to Page (Stats + Achievements). Result is from player 1's point of view. */
    private void recordResult(String result) {
        if (coach != null) return;                    // coach games are practice (undo allowed): not counted in Stats
        if (mode == Mode.BOT) {                       // OpenChess: your record against this bot, shown on the profile cards
            String k = recKey(result.equals("win") ? "w" : result.equals("loss") ? "l" : "d");
            Page.putI(k, Page.getI(k, 0) + 1);
        }
        String m = mode == Mode.BOT ? "bot" : mode == Mode.LOCAL ? "local" : "global";
        Page.recordGame(m, result);
        applyElo(result);
    }

    /** Win / loss / draw changes your saved Elo (Player vs Bot; Global only when ELO_IN_GLOBAL is true; local games have no ratings). */
    private void applyElo(String result) {
        eloNote = "";
        if (mode == Mode.LOCAL || (mode == Mode.GLOBAL && !ELO_IN_GLOBAL)) return;
        int theirs = eloOf(!p1White);
        if (theirs < 0) return;                                   // opponent rating unknown
        int before = playerElo();
        double score = result.equals("win") ? 1.0 : result.equals("loss") ? 0.0 : 0.5;
        int after = Math.max(MIN_ELO, before + eloChange(before, theirs, score));
        Page.putI(ELO_KEY, after);
        int d = after - before;
        eloNote = "Elo " + before + " -> " + after + " (" + (d >= 0 ? "+" : "") + d + ")";
    }

    // =====================================================================
    //  Chess clock: TURN SWITCHING stops the clock of the side that just moved and starts the opponent's
    // =====================================================================
    private void setupClock() {
        if (clock != null) clock.stop();
        clock = null;
        clockStarted = false;
        int[] tc = TIME_CTRL[setTime];
        if (tc[0] <= 0) return;                                   // "No clock"
        clock = new ChessClock(tc[0], tc[1], whiteName(), blackName());
        clock.setOnTimeout(this::onFlag);
        clock.setOnTick(() -> { if (topCard != null) topCard.repaint(); if (bottomCard != null) bottomCard.repaint();
                                if (ocTop != null) ocTop.clk.repaint(); if (ocBottom != null) ocBottom.clk.repaint(); });
    }

    /** Freeze the clocks while a window (promotion, settings, confirmations) is open. */
    private void pauseClock()  { if (clock != null) clock.pause(); }
    private void resumeClock() { if (clock != null && !gameOver && !paused) clock.resume(); }

    /** A side ran out of time. */
    private void onFlag(int side) {
        if (gameOver || closed) return;
        boolean whiteFlagged = side == ChessClock.WHITE;
        epoch++;                                                  // cancel a bot move that is still being calculated
        busy = false;
        sel = -1; selMoves.clear(); hintMove = null;
        gameOver = true;
        if (coach != null) resigned = true;                       // coach game: time is up, so no undo or playing on
        boolean draw = pos.insufficient();                        // out of time, but the opponent cannot mate
        endMessage = draw ? Lang.tr("Draw - not enough material to checkmate.")
                          : Lang.trf("Time is up! %s wins.", whiteFlagged ? blackName() : whiteName());
        statusText = endMessage;
        String result = draw ? "draw" : (whiteFlagged == p1White ? "loss" : "win");
        chatEnd(result);
        recordResult(result);
        SoundFx.play(draw ? SoundFx.Type.DRAW
                : (mode == Mode.LOCAL || result.equals("win")) ? SoundFx.Type.WIN : SoundFx.Type.LOSE);
        refresh();
        playEndAnim(result, endMessage);
    }

    private void updateStatus() {
        List<Chess.Move> legal = pos.legal();
        boolean check = pos.inCheck(pos.white);
        String k = pos.key();
        int rep = 0;
        for (String s : keys) if (s.equals(k)) rep++;
        gameOver = true;
        if (legal.isEmpty()) {
            endMessage = check ? Lang.trf("Checkmate! %s wins.", pos.white ? blackName() : whiteName())
                               : Lang.tr("Stalemate - the game is a draw.");
        } else if (pos.insufficient()) endMessage = Lang.tr("Draw - not enough material to checkmate.");
        else if (pos.half >= 100)      endMessage = Lang.tr("Draw by the fifty-move rule.");
        else if (rep >= 3)             endMessage = Lang.tr("Draw by threefold repetition.");
        else { gameOver = false; endMessage = null; }
        statusText = gameOver ? endMessage
                : Lang.trf("%s to move", Lang.tr(pos.white ? "White" : "Black")) + (check ? " - " + Lang.tr("Check!") : "");
    }

    private void play(Chess.Move m) {
        int mover = pos.b[m.from];                      // for the sound effect
        boolean capture = pos.b[m.to] != 0 || (Math.abs(mover) == Chess.P && (m.from & 7) != (m.to & 7));
        boolean castle = Math.abs(mover) == 6 && Math.abs((m.to & 7) - (m.from & 7)) == 2;
        boolean promo = m.promo != 0;
        final boolean moverWhite = pos.white;
        if (capture && view != null) {                  // the captured piece tips over (en passant: the pawn beside the destination)
            int vsq = (Math.abs(mover) == Chess.P && pos.b[m.to] == 0) ? (m.from & ~7) + (m.to & 7) : m.to;
            if (pos.b[vsq] != 0) view.addDeath(Math.abs(pos.b[vsq]), pos.b[vsq] > 0, vsq);
        }
        past.add(pos);
        played.add(m);
        sans.add(pos.san(m));
        pos = pos.make(m);
        keys.add(pos.key());
        viewPly = played.size();
        if (view != null) view.startSlide(m.from, m.to);          // the moved piece glides to its square
        hintMove = null;
        sel = -1; selMoves.clear();
        updateStatus();
        if (clock != null) {
            if (gameOver) clock.stop();
            else if (!clockStarted) { clockStarted = true; clock.start(pos.white ? ChessClock.WHITE : ChessClock.BLACK); }   // clocks start after the first move
            else clock.switchTurn();                              // stop the mover's clock, start the opponent's
        }
        if (mode == Mode.LOCAL && !gameOver) startFlipDelay();   // keep the board as it is for a moment
        refresh();
        playMoveSound(capture, castle, promo, Math.abs(mover) == Chess.P);
        if (coach != null) coachReact(sans.get(sans.size() - 1), moverWhite == p1White);
        if (gameOver) {
            boolean mate = pos.legal().isEmpty() && pos.inCheck(pos.white);
            String res = mate ? ((!pos.white) == p1White ? "win" : "loss") : "draw";
            recordResult(res);
            chatEnd(res);
            playEndAnim(res, endMessage);
        } else {
            if (chatOn()) chatAfterMove(moverWhite != p1White, capture, pos.inCheck(pos.white));
            maybeBotMove();
        }
    }

    /** Picks the sound for the move that was just played (called after the new position is set). */
    private void playMoveSound(boolean capture, boolean castle, boolean promo, boolean pawn) {
        if (gameOver) {
            boolean mate = pos.legal().isEmpty() && pos.inCheck(pos.white);
            if (!mate) SoundFx.play(SoundFx.Type.DRAW);
            else {
                boolean p1Won = (!pos.white) == p1White;
                SoundFx.play(mode == Mode.LOCAL || p1Won ? SoundFx.Type.WIN : SoundFx.Type.LOSE);
            }
        }
        else if (pos.inCheck(pos.white)) SoundFx.play(SoundFx.Type.CHECK);
        else if (promo)   SoundFx.play(SoundFx.Type.PROMOTE);
        else if (castle)  SoundFx.play(SoundFx.Type.CASTLE);
        else if (capture) SoundFx.play(SoundFx.Type.CAPTURE);
        else if (pawn)    PawnSfx.play();                                  // OpenChess: pawn moves have their own wood / metal click
        else              SoundFx.play(SoundFx.Type.MOVE);
    }

    private void maybeBotMove() {
        if (gameOver || mode == Mode.LOCAL || humanTurn()) return;
        busy = true;
        statusText = Lang.trf("%s is thinking...", p2Name);
        refresh();
        final Chess.Position snap = pos;
        final int myEpoch = ++epoch;
        final Chess.Position cb = coachBefore;
        final Chess.Move cm = coachMv;
        coachBefore = null; coachMv = null;
        new SwingWorker<Chess.Move, Void>() {
            @Override protected Chess.Move doInBackground() throws Exception {
                long t0 = System.currentTimeMillis();
                Chess.Move m = Chess.Ai.choose(snap, level, new Random());
                if (coach != null && cb != null && cm != null) {          // was your move the one a HINT would suggest?
                    Chess.Move best = Chess.Ai.choose(cb, 1, new Random());
                    coachPraise = best != null && best.from == cm.from && best.to == cm.to && best.promo == cm.promo;
                }
                long wait = (coach != null ? 1500 : 600) - (System.currentTimeMillis() - t0);      // small pause so it feels natural
                if (wait > 0) Thread.sleep(wait);
                return m;
            }
            @Override protected void done() {
                if (closed || myEpoch != epoch) return;                    // cancelled by undo / new game / resign
                busy = false;
                try {
                    Chess.Move m = get();
                    if (m != null) {
                        if (paused) { pendingMove = m; busy = true; }      // hold the move until the game is resumed
                        else play(m);
                    }
                } catch (Exception ex) {
                    statusText = "The bot could not move.";
                    refresh();
                }
            }
        }.execute();
    }

    // =====================================================================
    //  Input
    // =====================================================================
    private void click(int s) {
        if (paused) return;
        final boolean browsing = !live();
        if (browsing && !canBranch()) { setView(played.size()); return; }   // finished game: a click returns to the live position
        if (!browsing && (gameOver || busy || flipping || !humanTurn())) return;
        final Chess.Position vp = viewPos();                           // the position on the board (an earlier one while browsing)
        if (sel >= 0) {
            List<Chess.Move> cand = new ArrayList<>();
            for (Chess.Move m : selMoves) if (m.to == s) cand.add(m);
            if (!cand.isEmpty()) {
                Chess.Move m = cand.size() > 1 ? askPromotion(cand) : cand.get(0);
                if (m != null) {
                    if (browsing) branchHere();                            // play on from here, the later moves are dropped
                    play(m);
                }
                return;
            }
        }
        int piece = vp.b[s];
        selMoves.clear();
        if (piece != 0 && (piece > 0) == vp.white) {
            sel = s;
            for (Chess.Move m : vp.legal()) if (m.from == s) selMoves.add(m);
        } else sel = -1;
        view.repaint();
    }

    private Chess.Move askPromotion(List<Chess.Move> cand) {
        String[] names = { Lang.tr("Queen"), Lang.tr("Rook"), Lang.tr("Bishop"), Lang.tr("Knight") };
        int[] codes = { Chess.Q, Chess.R, Chess.B, Chess.N };
        pauseClock();
        int pick = JOptionPane.showOptionDialog(dialog, Lang.tr("Promote your pawn to:"), Lang.tr("Promotion"),
                JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, names, names[0]);
        resumeClock();
        if (pick < 0) return null;
        for (Chess.Move m : cand) if (m.promo == codes[pick]) return m;
        return cand.get(0);
    }

    // =====================================================================
    //  3D turned-wood pieces, wood textures and emoji faces (ported from OpenChess)
    // =====================================================================
    static final class Art3D {
        static final int P = 1, N = 2, B = 3, R = 4, Q = 5, K = 6;
        static final double[] HF = { 0, 0.80, 0.92, 0.96, 0.90, 1.0, 1.0 };   // piece height factors (pawn shortest, king tallest)
        static final int TS = 48;                                              // texture pixels per board square

        static Color mix(Color a, Color b, double t) {
            return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * t), (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                    (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
        }

        static Path2D poly(double[]... p) {
            Path2D path = new Path2D.Double();
            path.moveTo(p[0][0], p[0][1]);
            for (int i = 1; i < p.length; i++) path.lineTo(p[i][0], p[i][1]);
            path.closePath();
            return path;
        }

        // ---- procedural wood texture (value noise) ----
        static double hash(int x, int y) {
            int h = x * 374761393 + y * 668265263;
            h = (h ^ (h >>> 13)) * 1274126177;
            h ^= h >>> 16;
            return (h & 0xFFFFFF) / (double) 0x1000000;
        }

        static double vnoise(double x, double y) {
            int xi = (int) Math.floor(x), yi = (int) Math.floor(y);
            double xf = x - xi, yf = y - yi;
            double u = xf * xf * (3 - 2 * xf), v = yf * yf * (3 - 2 * yf);
            double n00 = hash(xi, yi), n10 = hash(xi + 1, yi), n01 = hash(xi, yi + 1), n11 = hash(xi + 1, yi + 1);
            return n00 + (n10 - n00) * u + (n01 - n00) * v + (n00 - n10 - n01 + n11) * u * v;
        }

        static int cl(double v) { return (int) Math.max(0, Math.min(255, v)); }

        /** Wood-grain image: base colour plus streaky vertical grain. */
        static BufferedImage wood(int w, int h, int rgb, double contrast, int seed) {
            BufferedImage img = new BufferedImage(Math.max(1, w), Math.max(1, h), BufferedImage.TYPE_INT_RGB);
            int br = (rgb >> 16) & 255, bg = (rgb >> 8) & 255, bb = rgb & 255;
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    double warp = 6 * vnoise(x * 0.012 + seed * 13, y * 0.02 + seed * 3.1);
                    double ring = Math.sin((x + warp * 8) * 0.16);
                    double fine = vnoise(x * 0.9 + seed * 5, y * 0.05) - 0.5;
                    double streak = vnoise(x * 0.05 + seed * 7, y * 0.004) - 0.5;
                    double f = 1 + contrast * (0.35 * ring + 0.9 * fine + 0.8 * streak);
                    img.setRGB(x, y, (cl(br * f) << 16) | (cl(bg * f) << 8) | cl(bb * f));
                }
            }
            return img;
        }

        /** Board textures for one colour theme: 64 light squares, 64 dark squares and the frame. */
        static final class Tex {
            final BufferedImage[] light = new BufferedImage[64], dark = new BufferedImage[64];
            BufferedImage frame;
        }

        static final Map<Integer, Tex> TEXS = new HashMap<>();

        static synchronized Tex tex(int theme, Color light, Color dark, Color frame) {
            Tex t = TEXS.get(theme);
            if (t != null) return t;
            int n = 8 * TS;
            BufferedImage l = wood(n, n, light.getRGB(), 0.22, 1), d = wood(n, n, dark.getRGB(), 0.24, 2);
            t = new Tex();
            for (int k = 0; k < 64; k++) {
                int c = k % 8, r = k / 8;
                t.light[k] = l.getSubimage(c * TS, r * TS, TS, TS);
                t.dark[k] = d.getSubimage(c * TS, r * TS, TS, TS);
            }
            t.frame = wood(n, n, frame.getRGB(), 0.16, 3);
            TEXS.put(theme, t);
            return t;
        }

        // ---- 3D "turned wood" pieces: shaded lathe-turned parts (curved profiles, rings, beads, details) ----
        static final class Part {
            final Shape s, top;
            final double u0, u1;          // horizontal extent (unit coordinates) used for the cylinder shading
            final int kind;               // 0 = shaded body, 1 = flat dark detail, 2 = soft highlight
            Part(Shape s, double u0, double u1, int kind, Shape top) { this.s = s; this.u0 = u0; this.u1 = u1; this.kind = kind; this.top = top; }
        }

        static final Map<Integer, List<Part>> SHAPES = new HashMap<>();
        static final float[] FR = { 0f, 0.28f, 0.55f, 0.82f, 1f };
        static final Color[] WC = { new Color(0xA8977A), new Color(0xFCF6E6), new Color(0xE8DCC2), new Color(0xBDAC8C), new Color(0x8C7C62) };
        static final Color[] BC = { new Color(0x111113), new Color(0x707074), new Color(0x3A3A3E), new Color(0x1B1B1E), new Color(0x0B0B0C) };

        /** Flat ring / cylinder with an elliptical top face. */
        static Part disc(double yTop, double yBot, double hw) {
            double eh = hw * 0.5;
            Area a = new Area(new Rectangle2D.Double(0.5 - hw, yTop, 2 * hw, yBot - yTop));
            a.add(new Area(new Ellipse2D.Double(0.5 - hw, yBot - eh / 2, 2 * hw, eh)));
            Ellipse2D top = new Ellipse2D.Double(0.5 - hw, yTop - eh / 2, 2 * hw, eh);
            a.add(new Area(top));
            return new Part(a, 0.5 - hw, 0.5 + hw, 0, top);
        }

        /** Turned body with a curved profile. rows = {y, halfWidth} from top to bottom. */
        static Part lathe(double[][] p0) {
            int n = p0.length;
            double[][] p = new double[n][];
            for (int i = 0; i < n; i++) p[i] = new double[] { p0[i][0], Math.min(p0[i][1] * 1.16, 0.285) };   // stockier, like the reference

            Path2D path = new Path2D.Double();
            path.moveTo(0.5 - p[0][1], p[0][0]);
            path.lineTo(0.5 + p[0][1], p[0][0]);
            for (int i = 1; i < n - 1; i++)
                path.quadTo(0.5 + p[i][1], p[i][0], 0.5 + (p[i][1] + p[i + 1][1]) / 2, (p[i][0] + p[i + 1][0]) / 2);
            path.lineTo(0.5 + p[n - 1][1], p[n - 1][0]);
            path.lineTo(0.5 - p[n - 1][1], p[n - 1][0]);
            for (int i = n - 2; i >= 1; i--)
                path.quadTo(0.5 - p[i][1], p[i][0], 0.5 - (p[i][1] + p[i - 1][1]) / 2, (p[i][0] + p[i - 1][0]) / 2);
            path.closePath();
            double hwMax = 0, hwEnd = p[n - 1][1], eh = hwEnd * 0.5;
            for (double[] r : p) hwMax = Math.max(hwMax, r[1]);
            Area a = new Area(path);
            a.add(new Area(new Ellipse2D.Double(0.5 - hwEnd, p[n - 1][0] - eh / 2, 2 * hwEnd, eh)));
            return new Part(a, 0.5 - hwMax, 0.5 + hwMax, 0, null);
        }

        static Part ball(double cx, double cy, double r) {
            return new Part(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r), cx - r, cx + r, 0, null);
        }

        static Part block(double x, double y, double w, double h) {
            return new Part(new Rectangle2D.Double(x, y, w, h), x, x + w, 0, null);
        }

        static Part detail(Shape sh) {
            Rectangle2D bd = sh.getBounds2D();
            return new Part(sh, bd.getX(), bd.getMaxX(), 1, null);
        }

        static Part glow(double x, double y, double w, double h) {
            return new Part(new Ellipse2D.Double(x, y, w, h), x, x + w, 2, null);
        }

        /** Thin curved dark strand (mane, grooves). */
        static Part strand(double x1, double y1, double cx, double cy, double x2, double y2, double t) {
            Path2D p = new Path2D.Double();
            p.moveTo(x1, y1);
            p.quadTo(cx, cy, x2, y2);
            p.lineTo(x2 + t, y2);
            p.quadTo(cx + t, cy, x1 + t, y1);
            p.closePath();
            return detail(p);
        }

        static Shape smooth(double[][] pts) {
            Path2D p = new Path2D.Double();
            int n = pts.length;
            double[] last = pts[n - 1];
            p.moveTo((last[0] + pts[0][0]) / 2, (last[1] + pts[0][1]) / 2);
            for (int i = 0; i < n; i++) {
                double[] c = pts[i], nx = pts[(i + 1) % n];
                p.quadTo(c[0], c[1], (c[0] + nx[0]) / 2, (c[1] + nx[1]) / 2);
            }
            p.closePath();
            return p;
        }

        /** Plinth + decorative ring shared by every piece. */
        static void plinth(List<Part> l) {
            l.add(disc(0.84, 0.92, 0.325));
            l.add(disc(0.80, 0.84, 0.29));
        }

        static synchronized List<Part> shape(int type) {
            List<Part> l = SHAPES.get(type);
            if (l != null) return l;
            l = new ArrayList<>();
            plinth(l);
            switch (type) {
                case P:
                    l.add(lathe(new double[][] { { 0.38, 0.06 }, { 0.47, 0.065 }, { 0.58, 0.085 }, { 0.68, 0.125 }, { 0.75, 0.19 }, { 0.80, 0.25 } }));
                    l.add(disc(0.745, 0.785, 0.24));
                    l.add(disc(0.44, 0.485, 0.19));
                    l.add(disc(0.415, 0.44, 0.145));
                    l.add(detail(new Ellipse2D.Double(0.5 - 0.07, 0.396, 0.14, 0.02)));
                    l.add(ball(0.5, 0.27, 0.158));
                    l.add(glow(0.42, 0.18, 0.07, 0.06));
                    break;
                case R: {
                    l.add(lathe(new double[][] { { 0.34, 0.15 }, { 0.50, 0.145 }, { 0.66, 0.165 }, { 0.75, 0.21 }, { 0.80, 0.25 } }));
                    l.add(disc(0.30, 0.34, 0.20));
                    l.add(disc(0.25, 0.30, 0.225));
                    Area drum = new Area(new Rectangle2D.Double(0.31, 0.09, 0.38, 0.15));
                    drum.add(new Area(new Ellipse2D.Double(0.31, 0.20, 0.38, 0.08)));
                    double tw = 0.07, gap = (0.38 - 4 * tw) / 3;
                    for (int i = 0; i < 3; i++)
                        drum.subtract(new Area(new Rectangle2D.Double(0.31 + tw + i * (tw + gap), 0.04, gap, 0.095)));
                    l.add(new Part(drum, 0.31, 0.69, 0, null));
                    l.add(strand(0.41, 0.15, 0.41, 0.19, 0.41, 0.23, 0.01));
                    l.add(strand(0.59, 0.15, 0.59, 0.19, 0.59, 0.23, 0.01));
                    break;
                }
                case B: {
                    l.add(lathe(new double[][] { { 0.50, 0.07 }, { 0.60, 0.085 }, { 0.70, 0.12 }, { 0.76, 0.17 }, { 0.80, 0.235 } }));
                    l.add(disc(0.46, 0.50, 0.145));
                    l.add(disc(0.43, 0.46, 0.115));
                    l.add(lathe(new double[][] { { 0.07, 0.03 }, { 0.11, 0.075 }, { 0.19, 0.12 }, { 0.30, 0.13 }, { 0.40, 0.11 }, { 0.45, 0.09 } }));
                    l.add(ball(0.5, 0.055, 0.035));
                    Path2D slit = new Path2D.Double();
                    slit.moveTo(0.46, 0.31); slit.quadTo(0.50, 0.22, 0.575, 0.16); slit.lineTo(0.60, 0.19);
                    slit.quadTo(0.53, 0.26, 0.495, 0.33);
                    slit.closePath();
                    l.add(detail(slit));
                    l.add(glow(0.43, 0.17, 0.05, 0.12));
                    break;
                }
                case N: {
                    Path2D ear2 = new Path2D.Double();
                    ear2.moveTo(0.40, 0.20); ear2.quadTo(0.40, 0.10, 0.45, 0.055); ear2.quadTo(0.51, 0.10, 0.52, 0.20); ear2.closePath();
                    l.add(new Part(ear2, 0.40, 0.52, 0, null));
                    Path2D ear1 = new Path2D.Double();
                    ear1.moveTo(0.29, 0.22); ear1.quadTo(0.29, 0.10, 0.34, 0.035); ear1.quadTo(0.42, 0.09, 0.44, 0.20); ear1.closePath();
                    l.add(new Part(ear1, 0.29, 0.44, 0, null));
                    Path2D earIn = new Path2D.Double();
                    earIn.moveTo(0.32, 0.19); earIn.quadTo(0.32, 0.11, 0.345, 0.075); earIn.quadTo(0.39, 0.11, 0.40, 0.19); earIn.closePath();
                    l.add(detail(earIn));

                    l.add(new Part(smooth(new double[][] {
                            { 0.27, 0.80 }, { 0.27, 0.70 }, { 0.32, 0.62 }, { 0.37, 0.55 }, { 0.33, 0.505 }, { 0.25, 0.50 },
                            { 0.17, 0.49 }, { 0.125, 0.45 }, { 0.115, 0.395 }, { 0.14, 0.34 }, { 0.19, 0.285 }, { 0.25, 0.235 },
                            { 0.31, 0.17 }, { 0.40, 0.155 }, { 0.50, 0.17 }, { 0.60, 0.23 }, { 0.67, 0.32 }, { 0.72, 0.43 },
                            { 0.75, 0.55 }, { 0.75, 0.67 }, { 0.76, 0.80 } }), 0.11, 0.78, 0, null));

                    Path2D mane = new Path2D.Double();
                    mane.moveTo(0.42, 0.13);
                    mane.quadTo(0.60, 0.11, 0.60, 0.22);
                    mane.quadTo(0.70, 0.22, 0.68, 0.33);
                    mane.quadTo(0.78, 0.35, 0.74, 0.46);
                    mane.quadTo(0.83, 0.50, 0.77, 0.60);
                    mane.quadTo(0.85, 0.66, 0.78, 0.73);
                    mane.quadTo(0.83, 0.79, 0.76, 0.80);
                    mane.lineTo(0.64, 0.80);
                    mane.quadTo(0.60, 0.58, 0.52, 0.42);
                    mane.quadTo(0.44, 0.28, 0.42, 0.13);
                    mane.closePath();
                    l.add(new Part(mane, 0.42, 0.85, 0, null));
                    l.add(strand(0.52, 0.17, 0.60, 0.25, 0.61, 0.37, 0.012));
                    l.add(strand(0.58, 0.32, 0.68, 0.40, 0.68, 0.52, 0.012));
                    l.add(strand(0.62, 0.48, 0.72, 0.56, 0.71, 0.66, 0.012));
                    l.add(strand(0.62, 0.64, 0.70, 0.70, 0.69, 0.77, 0.012));

                    l.add(strand(0.33, 0.16, 0.31, 0.22, 0.27, 0.28, 0.014));
                    l.add(strand(0.38, 0.17, 0.36, 0.24, 0.33, 0.31, 0.012));

                    l.add(strand(0.17, 0.275, 0.21, 0.245, 0.27, 0.265, 0.009));
                    l.add(detail(new Ellipse2D.Double(0.205, 0.295, 0.055, 0.034)));
                    l.add(glow(0.225, 0.298, 0.014, 0.012));
                    l.add(detail(new Ellipse2D.Double(0.128, 0.385, 0.024, 0.036)));
                    l.add(strand(0.205, 0.33, 0.235, 0.40, 0.205, 0.48, 0.016));
                    Path2D mouth = new Path2D.Double();
                    mouth.moveTo(0.14, 0.455); mouth.quadTo(0.21, 0.485, 0.29, 0.47);
                    mouth.lineTo(0.29, 0.483); mouth.quadTo(0.21, 0.50, 0.135, 0.468);
                    mouth.closePath();
                    l.add(detail(mouth));
                    l.add(strand(0.30, 0.33, 0.37, 0.40, 0.35, 0.50, 0.011));

                    l.add(glow(0.27, 0.22, 0.09, 0.10));
                    l.add(glow(0.40, 0.45, 0.10, 0.18));
                    l.add(glow(0.15, 0.40, 0.07, 0.05));
                    break;
                }
                case Q:
                case K: {
                    l.add(lathe(new double[][] { { 0.44, 0.075 }, { 0.53, 0.085 }, { 0.64, 0.115 }, { 0.74, 0.165 }, { 0.80, 0.235 } }));
                    l.add(disc(0.405, 0.445, 0.145));
                    l.add(disc(0.38, 0.405, 0.115));
                    l.add(lathe(new double[][] { { 0.22, 0.17 }, { 0.26, 0.16 }, { 0.31, 0.13 }, { 0.37, 0.10 } }));
                    l.add(disc(0.18, 0.225, 0.185));
                    if (type == Q) {
                        for (int sgn = -1; sgn <= 1; sgn += 2) {
                            l.add(ball(0.5 + sgn * 0.145, 0.135, 0.03));
                            l.add(ball(0.5 + sgn * 0.075, 0.11, 0.034));
                        }
                        l.add(ball(0.5, 0.075, 0.04));
                    } else {
                        l.add(lathe(new double[][] { { 0.075, 0.04 }, { 0.10, 0.075 }, { 0.14, 0.11 }, { 0.19, 0.13 } }));
                        l.add(block(0.468, 0.005, 0.064, 0.115));
                        l.add(block(0.42, 0.035, 0.16, 0.05));
                    }
                    l.add(strand(0.43, 0.25, 0.43, 0.29, 0.44, 0.33, 0.008));
                    l.add(strand(0.50, 0.25, 0.50, 0.29, 0.50, 0.34, 0.008));
                    l.add(strand(0.57, 0.25, 0.57, 0.29, 0.56, 0.33, 0.008));
                    break;
                }
                default:
            }
            SHAPES.put(type, l);
            return l;
        }

        /** Draws a 3D-style piece (ivory white / glossy black) inside a size x size box. */
        static void drawPiece(Graphics2D g, int type, boolean white, double x, double y, double size, boolean shadow) {
            List<Part> parts = shape(type);
            AffineTransform tr = new AffineTransform(size, 0, 0, size, x, y);
            AffineTransform sh = new AffineTransform(size, 0, 0, size, x + size * 0.04, y + size * 0.03);
            g.setColor(new Color(0, 0, 0, 60));
            if (shadow) for (Part p : parts) if (p.kind == 0) g.fill(sh.createTransformedShape(p.s));
            Stroke outline = new BasicStroke((float) Math.max(0.8, size * 0.018));
            for (Part p : parts) {
                Shape sp = tr.createTransformedShape(p.s);
                if (p.kind == 1) {
                    g.setColor(white ? new Color(0x3A2A15) : new Color(0x9A9A9A));
                    g.fill(sp);
                    continue;
                }
                if (p.kind == 2) {
                    g.setColor(new Color(255, 255, 255, white ? 90 : 70));
                    g.fill(sp);
                    continue;
                }
                float a = (float) (x + p.u0 * size), b = (float) (x + p.u1 * size);
                g.setPaint(new LinearGradientPaint(a, 0, b, 0, FR, white ? WC : BC));
                g.fill(sp);
                if (p.top != null) {
                    g.setColor(new Color(255, 255, 255, white ? 85 : 45));
                    g.fill(tr.createTransformedShape(p.top));
                }
                g.setColor(white ? new Color(0x4A3822) : Color.BLACK);
                g.setStroke(outline);
                g.draw(sp);
            }
        }

        /** Vector emoji face: 0 smile, 1 laugh, 2 cool, 3 angry, 4 cry, 5 wow. */
        static void drawEmoji(Graphics2D g, int type, double cx, double cy, double r) {
            Color face = type == 3 ? new Color(0xF0654A) : new Color(0xFFD23F);
            g.setPaint(new GradientPaint((float) cx, (float) (cy - r), mix(face, Color.WHITE, 0.35), (float) cx, (float) (cy + r), mix(face, Color.BLACK, 0.12)));
            Ellipse2D head = new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r);
            g.fill(head);
            g.setColor(new Color(0x8A5A00));
            g.setStroke(new BasicStroke((float) (r * 0.07)));
            g.draw(head);
            g.setColor(new Color(0x3A2500));
            g.setStroke(new BasicStroke((float) (r * 0.11), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            double ex = r * 0.36, ey = cy - r * 0.18, er = r * 0.12;
            Arc2D smile = new Arc2D.Double(cx - r * 0.5, cy - r * 0.25, r, r * 0.8, 200, 140, Arc2D.OPEN);
            Arc2D frown = new Arc2D.Double(cx - r * 0.4, cy + r * 0.3, r * 0.8, r * 0.6, 20, 140, Arc2D.OPEN);
            switch (type) {
                case 0:
                    g.fill(new Ellipse2D.Double(cx - ex - er, ey - er * 1.3, er * 2, er * 2.6));
                    g.fill(new Ellipse2D.Double(cx + ex - er, ey - er * 1.3, er * 2, er * 2.6));
                    g.draw(smile);
                    break;
                case 1: {
                    g.draw(new Arc2D.Double(cx - ex - er * 1.6, ey - er * 1.2, er * 3.2, er * 2.4, 20, 140, Arc2D.OPEN));
                    g.draw(new Arc2D.Double(cx + ex - er * 1.6, ey - er * 1.2, er * 3.2, er * 2.4, 20, 140, Arc2D.OPEN));
                    Path2D mouth = new Path2D.Double();
                    mouth.moveTo(cx - r * 0.5, cy + r * 0.12);
                    mouth.quadTo(cx, cy + r * 0.2, cx + r * 0.5, cy + r * 0.12);
                    mouth.quadTo(cx + r * 0.4, cy + r * 0.68, cx, cy + r * 0.68);
                    mouth.quadTo(cx - r * 0.4, cy + r * 0.68, cx - r * 0.5, cy + r * 0.12);
                    mouth.closePath();
                    g.fill(mouth);
                    g.setColor(new Color(0xE0556A));
                    g.fill(new Ellipse2D.Double(cx - r * 0.22, cy + r * 0.4, r * 0.44, r * 0.2));
                    break;
                }
                case 2:
                    g.fill(new RoundRectangle2D.Double(cx - r * 0.72, cy - r * 0.4, r * 0.62, r * 0.4, r * 0.2, r * 0.2));
                    g.fill(new RoundRectangle2D.Double(cx + r * 0.10, cy - r * 0.4, r * 0.62, r * 0.4, r * 0.2, r * 0.2));
                    g.fill(new Rectangle2D.Double(cx - r * 0.12, cy - r * 0.34, r * 0.24, r * 0.07));
                    g.draw(smile);
                    break;
                case 3:
                    g.fill(new Ellipse2D.Double(cx - ex - er, ey, er * 2, er * 2.2));
                    g.fill(new Ellipse2D.Double(cx + ex - er, ey, er * 2, er * 2.2));
                    g.draw(new Line2D.Double(cx - ex - er * 1.8, ey - er * 1.6, cx - ex + er * 1.8, ey - er * 0.2));
                    g.draw(new Line2D.Double(cx + ex - er * 1.8, ey - er * 0.2, cx + ex + er * 1.8, ey - er * 1.6));
                    g.draw(frown);
                    break;
                case 4:
                    g.fill(new Ellipse2D.Double(cx - ex - er, ey - er * 1.3, er * 2, er * 2.6));
                    g.fill(new Ellipse2D.Double(cx + ex - er, ey - er * 1.3, er * 2, er * 2.6));
                    g.draw(frown);
                    g.setColor(new Color(0x4FA8FF));
                    g.fill(new Ellipse2D.Double(cx - ex - er * 0.8, ey + er * 1.6, er * 1.6, er * 3.4));
                    g.fill(new Ellipse2D.Double(cx + ex - er * 0.8, ey + er * 1.6, er * 1.6, er * 3.4));
                    break;
                default:
                    g.fill(new Ellipse2D.Double(cx - ex - er * 1.2, ey - er * 1.6, er * 2.4, er * 3.2));
                    g.fill(new Ellipse2D.Double(cx + ex - er * 1.2, ey - er * 1.6, er * 2.4, er * 3.2));
                    g.fill(new Ellipse2D.Double(cx - r * 0.17, cy + r * 0.22, r * 0.34, r * 0.42));
            }
        }
    }

    // =====================================================================
    //  Move history browsing (|<  <  >  >|), PGN and key shortcuts
    // =====================================================================
    private boolean live() { return viewPly >= played.size(); }

    /** The position shown on the board: the live one, or an earlier one while browsing the history. */
    private Chess.Position viewPos() { return live() ? pos : past.get(Math.max(0, viewPly)); }

    private static Color frameColor() { return Art3D.mix(themeDark(), new Color(0xD6B070), 0.45); }

    /** Shows the position after the first v moves (0 = start). Clicking the board returns to the live game. */
    private void setView(int v) {
        if (paused || counting || pos == null) return;
        v = Math.max(0, Math.min(played.size(), v));
        if (v == viewPly) return;
        if (mode == Mode.LOCAL) cancelFlip();                        // local: stop the pending board turn while browsing moves
        viewPly = v;
        if (mode == Mode.LOCAL) flipped = !viewPos().white;          // local: turn the board to the player who moves in the shown position
        sel = -1; selMoves.clear();
        if (view != null) view.clearFx();
        refresh();
    }

    private void bindKey(int vk, String name, Runnable r) { bindKey(vk, 0, name, r); }

    private void bindKey(int vk, int mods, String name, Runnable r) {
        dialog.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(vk, mods), name);
        dialog.getRootPane().getActionMap().put(name, new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { r.run(); }
        });
    }

    // =====================================================================
    //  Bot chat + emoji (Player vs Bot): speech bubbles and reactions over the board
    // =====================================================================
    static final Random CHAT_RND = new Random();
    static final Map<String, String[]> LINES = new HashMap<>();
    static String lastSaid = "";
    static void lines(String key, String... v) { LINES.put(key, v); }

    static {
        // "category" = lines for every bot, "category|<bot name>" = lines for one bot only (e.g. lines("greet|Rookie", "Hi!"))
        lines("greet", "Good luck. Let's play!", "Ready when you are.", "May the best player win.");
        lines("win", "Good game! Better luck next time.", "Checkmate. Shall we go again?");
        lines("lose", "Well played! You got me.", "Impressive. I did not expect that.");
        lines("draw", "A draw. Fair enough.", "Nobody loses today. Rematch?");
        lines("botMove", "Sometimes the right move is not pretty.", "I like where this is going.", "Your move.", "Hmm, interesting position.", "Let's see how you handle this.");
        lines("playerMove", "Interesting choice.", "Hmm, I did not expect that.", "Bold.", "Are you sure about that?", "Smart, how are you so smart?");
        lines("botCapture", "Thank you for the piece.", "I'll take that.", "Was that piece important?", "Sorry, I could not resist.", "Do not try to bribe my rooks, they are loyal to me.");
        lines("playerCapture", "Hey, that was mine!", "Ouch.", "Fine, take it. I have more.", "This is ugly. My mother would be disappointed.", "Okay, that one hurt.");
        lines("checkByBot", "Check! Better move your king.", "Your king looks nervous.", "Knock knock. Check.");
        lines("checkByPlayer", "Check?! Rude.", "Hm, my king is in danger.", "You are getting dangerous.");
        lines("msg|Good luck!", "Thanks, you too!", "Good luck to you as well!", "May the best player win.");
        lines("msg|Have fun!", "I will, thanks!", "Always. Let's play!", "Fun is guaranteed.");
        lines("msg|Nice move!", "Thanks, I try.", "I have more where that came from.", "Wait until you see the next one.");
        lines("msg|Well played!", "Thank you, but it's not over yet.", "You too, good game so far.", "Appreciated. Keep going.");
        lines("msg|Good game!", "Good game! Thanks for playing.", "GG, well fought.", "Thanks, that was fun.");
        lines("msg|Thanks!", "You're welcome!", "Anytime.", "No problem.");
        lines("msg|Oops!", "Everyone makes mistakes.", "Don't worry about it.", "I noticed. Thank you.");
        lines("msg|Hurry up!", "Good moves take time.", "Patience. The clock runs for both of us.", "I'm thinking, I promise.");
        lines("msg|Think carefully", "Always do.", "Hmm, now I'm nervous.", "I will consider every option.");
        lines("msg|Rematch?", "Anytime! Use MENU > Restart.", "Sure, bring it on.", "Gladly. I'll be ready.");

        // ----- personal lines from OpenChess ("category|<bot name>" wins over the shared line) -----
        lines("greet|Stockfish (Bot)", "Good luck. You will need it.", "Let's see what you've got.", "Ready when you are. Don't blunder on move two.");
        lines("win|Stockfish (Bot)", "Better luck next time.", "That was a fine game. For me.", "Checkmate. Shall we go again?");
        lines("lose|Stockfish (Bot)", "Hm. I did not expect that.", "Well played. I will remember this.", "Lucky... or good. I haven't decided.");
        lines("draw|Stockfish (Bot)", "A draw. Neither of us can complain.", "Fair enough. Rematch?");
        lines("greet|Rookie (Bot)", "Hi! I'm still learning, be gentle.", "Is the horse the one that goes in an L?", "Let's play! I love chess!");
        lines("win|Rookie (Bot)", "I won?! I actually won!", "Wow, that was lucky!");
        lines("lose|Rookie (Bot)", "Oh no, I lost again...", "You're so good! Can you teach me?", "Aww, good game!");
        lines("draw|Rookie (Bot)", "A draw! That's like winning, right?", "Nobody lost, yay!");
        lines("greet|Master (Bot)", "Let us begin. Think carefully.", "Every move has a consequence.", "Sit. Breathe. Play.");
        lines("win|Master (Bot)", "Patience wins games.", "A lesson learned. Study and return.");
        lines("lose|Master (Bot)", "Impressive. You have earned my respect.", "I yield. A fine game.");
        lines("draw|Master (Bot)", "Balance. As it should be.", "A draw teaches as much as a win.");
        lines("msg|Good luck!|Stockfish (Bot)", "Luck is for the unprepared.", "Thanks. I won't need it.");
        lines("msg|Good luck!|Rookie (Bot)", "Thank you! I'll need it!", "You too! Please be nice to my pawns.");
        lines("msg|Good luck!|Master (Bot)", "Luck favors the prepared.", "Skill matters more. Begin.");
        lines("msg|Nice move!|Rookie (Bot)", "Really? I just guessed!", "Thank you! I did not know it was good!");
        lines("msg|Hurry up!|Master (Bot)", "Haste is the enemy of good chess.", "A hurried mind loses games.");
        lines("msg|Rematch?|Stockfish (Bot)", "Another loss for you? Gladly.", "Sure. Same result, probably.");
    }

    static final String[] QUICK_MSGS = { "Good luck!", "Have fun!", "Nice move!", "Well played!", "Good game!", "Thanks!",
            "Oops!", "Hurry up!", "Think carefully", "Rematch?" };

    /** Picks a random chat line for this bot and category (personal first, then shared). */
    static String say(String botName, String cat) {
        String[] a = LINES.get(cat + "|" + botName);
        if (a == null) a = LINES.get(cat);
        if (a == null) return null;
        String s = a[CHAT_RND.nextInt(a.length)];
        for (int i = 0; i < 6 && a.length > 1 && s.equals(lastSaid); i++) s = a[CHAT_RND.nextInt(a.length)];   // no immediate repeats
        lastSaid = s;
        return s;
    }

    private boolean chatOn() { return mode == Mode.BOT && coach == null; }

    private void botSay(String text, int delay) {
        if (!chatOn() || text == null || closed) return;
        final int id = chatEpoch;
        lastChatPly = played.size();
        chatFx.showTyping();
        javax.swing.Timer t = new javax.swing.Timer(delay, e -> { if (id == chatEpoch && !closed) chatFx.pop(text); });
        t.setRepeats(false);
        t.start();
    }

    private void chatAfterMove(boolean byBot, boolean cap, boolean chk) {
        String cat;
        double pr;
        if (chk) { cat = byBot ? "checkByBot" : "checkByPlayer"; pr = 0.8; }
        else if (cap) { cat = byBot ? "botCapture" : "playerCapture"; pr = 0.55; }
        else { cat = byBot ? "botMove" : "playerMove"; pr = byBot ? 0.18 : 0.12; }
        if (!chk && played.size() - lastChatPly < 3) return;
        if (CHAT_RND.nextDouble() < pr) botSay(say(p2Name, cat), byBot ? 500 : 900);
    }

    /** res is from player 1's point of view: "win", "loss" or "draw". */
    private void chatEnd(String res) {
        botSay(say(p2Name, res.equals("win") ? "lose" : res.equals("loss") ? "win" : "draw"), 350);
    }

    /** Shows your quick message next to the board; the bot answers with a matching line. */
    private void sendMessage(String text) {
        chatFx.showMine(text);
        botSay(say(p2Name, "msg|" + text), 1100);
    }

    /** Shows your emoji; the bot sometimes answers with one of its own. */
    private void sendEmoji(int type) {
        chatFx.showEmoji(0, type);
        if (CHAT_RND.nextDouble() > 0.75) return;
        final int id = chatEpoch;
        int[] replies = type == 3 ? new int[] { 0, 1, 5 } : type == 4 ? new int[] { 1, 2 } : new int[] { 0, 1, 2, 5, 3 };
        final int reply = replies[CHAT_RND.nextInt(replies.length)];
        javax.swing.Timer t = new javax.swing.Timer(900 + CHAT_RND.nextInt(900), e -> { if (id == chatEpoch && !closed) chatFx.showEmoji(1, reply); });
        t.setRepeats(false);
        t.start();
    }

    private void showEmojiPicker(Component anchor) {
        final JPopupMenu pm = new JPopupMenu();
        pm.setBackground(PANEL_BG);
        pm.setBorder(new LineBorder(Page.GOLD, 2, true));
        JPanel box = new JPanel();
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setBackground(PANEL_BG);
        JPanel grid = new JPanel(new GridLayout(2, 3, 6, 6));
        grid.setBorder(new EmptyBorder(8, 8, 8, 8));
        grid.setBackground(PANEL_BG);
        for (int i = 0; i < 6; i++) {
            final int type = i;
            JComponent cell = new JComponent() {
                boolean hover;
                {
                    setPreferredSize(new Dimension(52, 52));
                    setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                    addMouseListener(new MouseAdapter() {
                        @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                        @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
                        @Override public void mousePressed(MouseEvent e) { pm.setVisible(false); sendEmoji(type); }
                    });
                }
                @Override protected void paintComponent(Graphics g0) {
                    Graphics2D g = (Graphics2D) g0.create();
                    RoyalGambit.aa(g);
                    if (hover) {
                        g.setColor(alpha(Color.WHITE, 40));
                        g.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 14, 14));
                    }
                    Art3D.drawEmoji(g, type, getWidth() / 2.0, getHeight() / 2.0, hover ? 21 : 19);
                    g.dispose();
                }
            };
            grid.add(cell);
        }
        box.add(grid);
        JPanel msgs = new JPanel(new GridLayout(0, 2, 6, 6));
        msgs.setBackground(PANEL_BG);
        msgs.setBorder(new EmptyBorder(0, 8, 8, 8));
        for (String m : QUICK_MSGS) {
            Btn b = new Btn(Lang.tr(m), false, () -> { pm.setVisible(false); sendMessage(m); });
            b.setPreferredSize(new Dimension(128, 34));
            msgs.add(b);
        }
        box.add(msgs);
        pm.add(box);
        Dimension d = pm.getPreferredSize();
        pm.show(anchor, anchor.getWidth() - d.width, -d.height - 6);          // opens above the button, right edges lined up
    }

    /** Speech bubble (typing dots, then the text, then it fades), your own message and emoji reactions, drawn over the board. */
    private final class ChatFx {
        String botText;
        boolean typing;
        long botT0;
        String myText;
        long myT0;
        final int[] emo = { -1, -1 };                 // 0 = you, 1 = the bot
        final long[] emoT0 = new long[2];
        final javax.swing.Timer tick = new javax.swing.Timer(40, e -> {
            if (!active()) ((javax.swing.Timer) e.getSource()).stop();
            if (view != null) view.repaint();
        });

        boolean active() {
            long now = System.currentTimeMillis();
            if (typing) return true;
            if (botText != null && now - botT0 < 4600) return true;
            if (myText != null && now - myT0 < 3600) return true;
            for (int i = 0; i < 2; i++) if (emo[i] >= 0 && now - emoT0[i] < 3100) return true;
            return false;
        }

        void kick() { tick.start(); if (view != null) view.repaint(); }
        void clear() {
            typing = false; botText = null; myText = null; emo[0] = emo[1] = -1;
            tick.stop();
            if (view != null) view.repaint();
        }
        void showTyping() { typing = true; botText = null; kick(); }
        void pop(String t) { typing = false; botText = t; botT0 = System.currentTimeMillis(); kick(); }
        void showMine(String t) { myText = t; myT0 = System.currentTimeMillis(); kick(); }
        void showEmoji(int who, int type) { emo[who] = type; emoT0[who] = System.currentTimeMillis(); kick(); }

        void paint(Graphics2D g0, int w, int h) {
            if (!chatOn()) return;
            long now = System.currentTimeMillis();
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            for (int who = 0; who < 2; who++) {                          // emoji: bot top left, you bottom left
                if (emo[who] < 0) continue;
                long age = now - emoT0[who];
                if (age > 3000) { emo[who] = -1; continue; }
                float a = age < 2500 ? 1f : Math.max(0f, 1f - (age - 2500) / 500f);
                double pop = age < 180 ? 0.4 + 0.6 * (age / 180.0) : 1.0, r = 28 * pop;
                double ex = 46, ey = who == 1 ? 46 : h - 46;
                if (oc && ocTop != null && ocBottom != null) {              // OpenChess: beside the clocks (bot: right of its clock, you: left of yours)
                    Rectangle cb = (who == 1 ? ocTop : ocBottom).clk.getBounds();
                    ex = who == 1 ? cb.x + cb.width + 56 + 28 : cb.x - 56 - 28;
                    ey = cb.y + cb.height / 2.0;
                }
                Graphics2D ge = (Graphics2D) g.create();
                ge.setComposite(AlphaComposite.SrcOver.derive(a));
                ge.setColor(new Color(0, 0, 0, 60));
                ge.fill(new Ellipse2D.Double(ex - r + 2, ey - r + 3, 2 * r, 2 * r));
                Art3D.drawEmoji(ge, emo[who], ex, ey, r);
                ge.dispose();
            }
            final boolean o = oc && ocTop != null && ocBottom != null;
            final int botX = o ? ocTop.clk.getX() + ocTop.clk.getWidth() + 56 : 90;                  // OpenChess: in the free space beside each clock
            final int botY = o ? ocTop.clk.getY() + ocTop.clk.getHeight() / 2 : 18;
            final int myX = o ? ocBottom.clk.getX() - 56 : 90;
            final int myY = o ? ocBottom.clk.getY() + ocBottom.clk.getHeight() / 2 : h - 18;
            final int botA = o ? 2 : 0, myA = o ? 3 : 1;                                             // bubble anchors, see bubble()
            if (typing) bubble(g, null, botX, botY, 1f, botA);
            else if (botText != null) {
                long age = now - botT0;
                if (age > 4600) botText = null;
                else bubble(g, botText, botX, botY, age < 4100 ? 1f : Math.max(0f, 1f - (age - 4100) / 500f), botA);
            }
            if (myText != null) {
                long age = now - myT0;
                if (age > 3600) myText = null;
                else bubble(g, myText, myX, myY, age < 3100 ? 1f : Math.max(0f, 1f - (age - 3100) / 500f), myA);
            }
            g.dispose();
        }


        /** anchor: 0 = hangs below y0, 1 = sits above y0 (both start at x), 2 = centred on y0 starting at x, 3 = centred on y0 ending at x. */
        void bubble(Graphics2D g0, String text, int x0, int y0, float a, int anchor) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setComposite(AlphaComposite.SrcOver.derive(Math.max(0f, Math.min(1f, a))));
            g.setFont(Lang.font(RoyalGambit.SANS, Font.PLAIN, 14));
            FontMetrics fm = g.getFontMetrics();
            String[] ls = text == null ? new String[0] : Page.wrap(text, fm, 276);
            int tw = 0;
            for (String s : ls) tw = Math.max(tw, fm.stringWidth(s));
            int bw = text == null ? 54 : tw + 24, bh = text == null ? 30 : ls.length * fm.getHeight() + 16;
            int x = anchor == 3 ? x0 - bw : x0;
            int y = anchor == 0 ? y0 : anchor == 1 ? y0 - bh : y0 - bh / 2;
            Shape bub = new RoundRectangle2D.Float(x, y, bw, bh, 16, 16);
            g.setColor(new Color(0, 0, 0, 40));
            g.fill(new RoundRectangle2D.Float(x + 1, y + 3, bw, bh, 16, 16));
            g.setColor(Color.WHITE);
            g.fill(bub);
            g.setColor(new Color(0xCCCCCC));
            g.draw(bub);
            if (text == null) {
                long tn = System.currentTimeMillis();
                for (int i = 0; i < 3; i++) {                              // each dot hops up and darkens in turn
                    double up = Math.max(0, Math.sin(tn / 450.0 * 2 * Math.PI - i * 0.9));
                    int shade = (int) (0xB4 - up * 0x58);
                    double sz = 6 + up * 1.4;
                    g.setColor(new Color(shade, shade, shade));
                    g.fill(new Ellipse2D.Double(x + 14 + i * 10 + 3 - sz / 2, y + bh / 2.0 - up * 4 - sz / 2, sz, sz));
                }
            } else {
                g.setColor(new Color(0x222222));
                for (int i = 0; i < ls.length; i++) g.drawString(ls[i], x + 12, y + 8 + fm.getAscent() + i * fm.getHeight());
            }
            g.dispose();
        }
    }

    // =====================================================================
    //  Pawn move sound (generated in code, no files): Wood or Metal click - from OpenChess
    // =====================================================================
    static final class PawnSfx {
        static volatile boolean metal = Page.getI("settings.pawnMetal", 0) == 1;
        static final float RATE = 44100f;
        static final AudioFormat FMT = new AudioFormat(RATE, 16, 1, true, false);
        static byte[] data;
        static final ExecutorService POOL = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "pawn-sfx");
            t.setDaemon(true);
            return t;
        });

        /** Struck-object sound: several inharmonic partials (higher ones fade faster) plus a short click. */
        static double[] hit(int ms, double[] freq, double[] amp, double decay, double click, double vol) {
            int n = (int) (RATE * ms / 1000);
            double[] o = new double[n];
            double sum = 0;
            for (double a : amp) sum += a;
            Random r = new Random(11);
            for (int i = 0; i < n; i++) {
                double t = i / (double) RATE, tone = 0;
                for (int k = 0; k < freq.length; k++)
                    tone += amp[k] * Math.sin(2 * Math.PI * freq[k] * t) * Math.exp(-t * decay * (1 + 0.5 * k));
                tone /= sum;
                double noise = (r.nextDouble() * 2 - 1) * Math.exp(-t * 300);
                o[i] = vol * (Math.min(1.0, i / 25.0) * tone + click * noise);
            }
            return o;
        }

        static double[] woodHit() {
            return hit(130, new double[] { 520, 1040, 1630, 2400 }, new double[] { 1, 0.6, 0.35, 0.15 }, 45, 0.35, 0.9);
        }

        static double[] metalHit() {
            double f = 880;
            return hit(450, new double[] { f, f * 2.76, f * 5.4, f * 8.93 }, new double[] { 1, 0.7, 0.5, 0.3 }, 9, 0.25, 0.7);
        }

        static synchronized void setMetal(boolean m) {
            metal = m;
            data = null;
            Page.putI("settings.pawnMetal", m ? 1 : 0);
        }

        static synchronized byte[] pcm() {
            if (data == null) {
                double[] p = metal ? metalHit() : woodHit();
                byte[] out = new byte[p.length * 2];
                int k = 0;
                for (double v : p) {
                    short s = (short) Math.max(-32767, Math.min(32767, v * 32767));
                    out[k++] = (byte) (s & 0xFF);
                    out[k++] = (byte) ((s >> 8) & 0xFF);
                }
                data = out;
            }
            return data;
        }

        static void play() {
            if (!SoundFx.enabled) return;
            final float vol = Math.max(0f, Math.min(1f, SoundFx.volume));     // same volume slider as the other sound effects
            POOL.execute(() -> {
                try {
                    byte[] src = pcm(), d = new byte[src.length];
                    for (int i = 0; i + 1 < src.length; i += 2) {
                        short s = (short) ((src[i] & 0xFF) | (src[i + 1] << 8));
                        s = (short) (s * vol);
                        d[i] = (byte) (s & 0xFF);
                        d[i + 1] = (byte) ((s >> 8) & 0xFF);
                    }
                    final Clip c = AudioSystem.getClip();
                    c.open(FMT, d, 0, d.length);
                    c.addLineListener(ev -> { if (ev.getType() == LineEvent.Type.STOP) c.close(); });
                    c.start();
                } catch (Exception ignored) { }
            });
        }
    }

    // =====================================================================
    //  Move list with piece figurines (OpenChess): click a move to see the position after it
    // =====================================================================
    private final class MoveList extends JComponent implements Scrollable {
        private final int rowH = oc ? 30 : 28;
        private final int[] colX = { 52, 168 };

        MoveList() {
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) {
                    int row = e.getY() / rowH;
                    if (row == 0) { setView(0); return; }
                    if (sans.isEmpty()) return;
                    int idx = Math.min(2 * (row - 1) + (e.getX() >= (oc ? 126 : colX[1] - 12) ? 1 : 0), sans.size() - 1);
                    setView(idx + 1);
                }
            });
        }

        private int rows() { return 1 + Math.max(1, (sans.size() + 1) / 2); }   // at least one row under the header ("No moves yet")

        @Override public Dimension getPreferredSize() { return new Dimension(250, rows() * rowH + (oc ? 0 : 8)); }

        // Scrollable: in the OpenChess layout the list fills the width of its frame
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return rowH; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return Math.max(rowH, r.height - rowH); }
        @Override public boolean getScrollableTracksViewportWidth() { return oc; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }

        // history colours: a solid dark panel, bright text, gold for the move that is on the board
        private final Color hRowA = new Color(0x182034), hRowB = new Color(0x1D2640), hHead = new Color(0x26304D),
                hCur = new Color(0x2D3A5E), hLine = new Color(0x34415F), hText = new Color(0xF4F6FB),
                hDim = new Color(0xA9B7D3), hGold = new Color(0xEAD9A2), hChip = new Color(0xA9B7D3), hDark = new Color(0x1B1B1B);

        /** OpenChess rows on a solid dark panel: bright bold text, a light chip behind each figurine (so black pieces show), a gold pill on the shown move. */
        private void paintOc(Graphics2D g, int w, int n, int curRow) {
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 15));
            FontMetrics fm = g.getFontMetrics();
            for (int row = 0; row < n; row++) {
                int y = row * rowH, base = y + (rowH - fm.getHeight()) / 2 + fm.getAscent();
                g.setColor(row == 0 ? hHead : row == curRow ? hCur : row % 2 == 0 ? hRowB : hRowA);
                g.fillRect(0, y, w, rowH);
                if (row == 0) {
                    boolean cur = curRow == 0;
                    if (cur) { g.setColor(hGold); g.fillRect(0, y, 4, rowH); }
                    g.setColor(cur ? hGold : hText);
                    g.drawString(Lang.tr("Starting Position"), 14, base);
                    g.setColor(hLine);
                    g.drawLine(0, y + rowH - 1, w, y + rowH - 1);
                    continue;
                }
                if (sans.isEmpty()) {
                    g.setColor(hDim);
                    g.drawString(Lang.tr("No moves yet"), 14, base);
                    continue;
                }
                g.setColor(hDim);
                g.drawString(String.format("%02d.", row), 8, base);
                for (int k = 0; k < 2; k++) {
                    int idx = 2 * (row - 1) + k;
                    if (idx >= sans.size()) break;
                    int x = k == 0 ? 40 : 132;
                    boolean cur = idx + 1 == viewPly;
                    if (cur) {
                        g.setColor(hGold);
                        g.fill(new RoundRectangle2D.Float(x - 4, y + 3, 88, rowH - 6, 10, 10));
                    }
                    Chess.Position before = past.get(idx);                       // the position the move was played from
                    int piece = Math.abs(before.b[played.get(idx).from]);
                    Ellipse2D chip = new Ellipse2D.Double(x, y + (rowH - 22) / 2.0, 22, 22);
                    g.setColor(hChip);
                    g.fill(chip);
                    g.setColor(new Color(0, 0, 0, 110));
                    g.setStroke(new BasicStroke(1f));
                    g.draw(chip);
                    Art3D.drawPiece(g, piece, before.white, x + 2, y + (rowH - 18) / 2.0, 18, false);
                    String san = sans.get(idx);
                    String shown = "KQRBN".indexOf(san.charAt(0)) >= 0 ? san.substring(1) : san;   // the figurine already shows the piece
                    g.setColor(cur ? hDark : hText);
                    g.drawString(shown, x + 27, base);
                }
            }
        }

        /** Called from refresh(): re-measure, repaint and keep the move on the board in view. */
        void sync() {
            revalidate();
            repaint();
            final int row = viewPly <= 0 ? 0 : (viewPly + 1) / 2;
            SwingUtilities.invokeLater(() -> scrollRectToVisible(new Rectangle(0, row * rowH, 10, rowH)));
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), n = rows();
            int curRow = viewPly <= 0 ? 0 : (viewPly + 1) / 2;
            if (oc) { paintOc(g, w, n, curRow); g.dispose(); return; }
            Font f = new Font(Font.MONOSPACED, Font.BOLD, 15);
            g.setFont(f);
            FontMetrics fm = g.getFontMetrics();
            for (int row = 0; row < n; row++) {
                int y = row * rowH, base = y + (rowH - fm.getHeight()) / 2 + fm.getAscent();
                g.setColor(row == curRow ? alpha(Color.WHITE, 30) : row % 2 == 0 ? alpha(Color.WHITE, 12) : alpha(Color.WHITE, 4));
                g.fillRect(0, y, w, rowH);
                if (row == 0) {
                    g.setColor(viewPly == 0 ? Page.GOLD_LIGHT : TEXT_DIM);
                    g.drawString(Lang.tr("Starting Position"), 12, base);
                    continue;
                }
                g.setColor(TEXT_DIM);
                g.drawString(String.format("%02d.", row), 10, base);
                for (int k = 0; k < 2; k++) {
                    int idx = 2 * (row - 1) + k;
                    if (idx >= sans.size()) break;
                    int x = colX[k] - 22;
                    boolean cur = idx + 1 == viewPly;
                    if (cur) {
                        g.setColor(alpha(Page.GOLD, 110));
                        g.fill(new RoundRectangle2D.Float(x - 4, y + 3, 108, rowH - 6, 10, 10));
                        g.setColor(alpha(Page.GOLD_LIGHT, 200));
                        g.setStroke(new BasicStroke(1.2f));
                        g.draw(new RoundRectangle2D.Float(x - 4, y + 3, 108, rowH - 6, 10, 10));
                    }
                    Chess.Position before = past.get(idx);                       // the position the move was played from
                    int piece = Math.abs(before.b[played.get(idx).from]);
                    g.setColor(new Color(0xA9B7D3));                              // light chip so black figurines show on the dark panel
                    g.fill(new Ellipse2D.Double(x, y + (rowH - 22) / 2.0, 22, 22));
                    Art3D.drawPiece(g, piece, before.white, x + 2, y + (rowH - 18) / 2.0, 18, false);
                    String san = sans.get(idx);
                    String shown = "KQRBN".indexOf(san.charAt(0)) >= 0 ? san.substring(1) : san;   // the figurine already shows the piece
                    g.setColor(cur ? Color.WHITE : TEXT);
                    g.drawString(shown, x + 28, base);
                }
            }
            g.dispose();
        }
    }

    // =====================================================================
    //  Slim scrollbar for the move history: the thumb grows and glows gold (animated) while the mouse is over it
    // =====================================================================
    private static final class HistScrollUI extends javax.swing.plaf.basic.BasicScrollBarUI {
        private float hover = 0f;                               // 0 = resting, 1 = fully highlighted
        private boolean over;
        private final javax.swing.Timer anim = new javax.swing.Timer(15, null);
        private MouseAdapter hoverL;

        @Override protected void installListeners() {
            super.installListeners();
            anim.addActionListener(e -> {
                float target = (over || isDragging) ? 1f : 0f;
                hover += (target - hover) * 0.3f;               // ease towards the target
                if (Math.abs(target - hover) < 0.02f) { hover = target; anim.stop(); }
                if (scrollbar != null) scrollbar.repaint();
            });
            hoverL = new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { over = true; anim.start(); }
                @Override public void mouseExited(MouseEvent e) { over = false; anim.start(); }
                @Override public void mouseReleased(MouseEvent e) { anim.start(); }
            };
            scrollbar.addMouseListener(hoverL);
        }

        @Override protected void uninstallListeners() {
            anim.stop();
            if (hoverL != null && scrollbar != null) scrollbar.removeMouseListener(hoverL);
            super.uninstallListeners();
        }

        private static JButton zeroButton() {                   // no arrow buttons: just track + thumb
            JButton b = new JButton();
            Dimension d = new Dimension(0, 0);
            b.setPreferredSize(d); b.setMinimumSize(d); b.setMaximumSize(d);
            b.setFocusable(false);
            return b;
        }
        @Override protected JButton createDecreaseButton(int orientation) { return zeroButton(); }
        @Override protected JButton createIncreaseButton(int orientation) { return zeroButton(); }
        @Override public Dimension getPreferredSize(JComponent c) { return new Dimension(14, 48); }

        @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
            g.setColor(new Color(0x10162A));
            g.fillRect(r.x, r.y, r.width, r.height);
        }

        @Override protected void paintThumb(Graphics g0, JComponent c, Rectangle r) {
            if (r.isEmpty() || !scrollbar.isEnabled()) return;
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            float t = hover;
            int tw = Math.round(6 + 5 * t);                     // the thumb gets wider ...
            int x = r.x + (r.width - tw) / 2;
            if (t > 0.01f) {                                    // ... gets a soft gold halo ...
                g.setColor(new Color(234, 217, 162, (int) (70 * t)));
                g.fill(new RoundRectangle2D.Float(x - 2, r.y + 1, tw + 4, r.height - 2, tw + 4, tw + 4));
            }
            int cr = Math.round(0x56 + (0xEA - 0x56) * t), cg = Math.round(0x65 + (0xD9 - 0x65) * t), cb = Math.round(0x8C + (0xA2 - 0x8C) * t);
            g.setColor(new Color(cr, cg, cb));                  // ... and turns from slate blue to gold
            g.fill(new RoundRectangle2D.Float(x, r.y + 2, tw, r.height - 4, tw, tw));
            g.dispose();
        }
    }

    /** The history's vertical scrollbar. Always uses HistScrollUI (a look-and-feel change can no longer swap it back to the stock one). */
    private static final class HistScrollBar extends JScrollBar {
        HistScrollBar() { super(JScrollBar.VERTICAL); }
        @Override public void updateUI() { setUI(new HistScrollUI()); }
        @Override public int getUnitIncrement(int direction) { return 30; }                                  // one history row per wheel step
        @Override public int getBlockIncrement(int direction) { return Math.max(30, getVisibleAmount() - 30); }
    }

    // =====================================================================
    //  Drop-down menu item (gold highlight on hover)
    // =====================================================================
    private static class NavItem extends JMenuItem {
        private final Color fg;

        NavItem(String text, Color fg, Runnable action) {
            super(text);
            this.fg = fg;
            setOpaque(false);
            setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 15));
            setBorder(new EmptyBorder(0, 16, 0, 14));
            setHorizontalAlignment(SwingConstants.LEFT);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addActionListener(e -> action.run());
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            if (isEnabled() && (isArmed() || getModel().isRollover())) {
                g.setColor(alpha(Page.GOLD, 80));
                g.fill(new RoundRectangle2D.Float(3, 2, getWidth() - 6, getHeight() - 4, 10, 10));
            }
            g.dispose();
            setForeground(isEnabled() ? fg : new Color(0x7C7668));
            super.paintComponent(g0);
        }
    }

    // =====================================================================
    //  Button: high-contrast text, hover / pressed / disabled states
    // =====================================================================
    private static class Btn extends JComponent {
        private String text;
        private final boolean danger;
        private boolean hover, press;
        boolean burger;                         // draws a three-line menu icon

        Btn(String text, boolean danger, Runnable action) {
            this.text = text;
            this.danger = danger;
            setPreferredSize(new Dimension(150, 46));
            setMinimumSize(new Dimension(100, 40));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e)  { hover = false; press = false; repaint(); }
                @Override public void mousePressed(MouseEvent e) { if (isEnabled()) { press = true; repaint(); } }
                @Override public void mouseReleased(MouseEvent e) {
                    boolean fire = press && isEnabled() && contains(e.getPoint());
                    press = false;
                    repaint();
                    if (fire) action.run();
                }
            });
        }

        void setText(String t) { text = t; repaint(); }

        @Override public void setEnabled(boolean on) {
            super.setEnabled(on);
            setCursor(Cursor.getPredefinedCursor(on ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            repaint();
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), h = getHeight();
            boolean on = isEnabled();

            Color base = danger ? BTN_RED : BTN_BLUE;
            if (!on) base = new Color(0x2A2F3F);
            else if (press) base = base.darker();
            else if (hover) base = base.brighter();

            Shape s = new RoundRectangle2D.Float(1, 1, w - 3, h - 3, 14, 14);
            g.setPaint(new GradientPaint(0, 0, base.brighter(), 0, h, base.darker()));
            g.fill(s);
            g.setColor(new Color(255, 255, 255, on ? 55 : 20));                 // soft top highlight
            g.fill(new RoundRectangle2D.Float(4, 3, w - 9, h / 2f - 3, 10, 10));
            g.setColor(!on ? alpha(Page.GOLD, 70) : hover ? Page.GOLD_LIGHT : Page.GOLD);
            g.setStroke(new BasicStroke(2f));
            g.draw(s);

            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 15));
            FontMetrics fm = g.getFontMetrics();
            int group = burger ? 18 + 10 + fm.stringWidth(text) : fm.stringWidth(text);
            int start = (w - group) / 2;
            int tx = burger ? start + 28 : start;
            int ty = (h - fm.getHeight()) / 2 + fm.getAscent() + (press ? 1 : 0);
            if (burger) {
                g.setColor(on ? Color.WHITE : new Color(0x8A8272));
                g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int bx = start, by = h / 2;
                for (int i = -1; i <= 1; i++) g.drawLine(bx, by + i * 6, bx + 18, by + i * 6);
            }
            shadowText(g, text, tx, ty, on ? Color.WHITE : new Color(0x8A8272));
            g.dispose();
        }
    }

    // =====================================================================
    //  Status banner: normal / check (red) / game over (gold)
    // =====================================================================
    private static class StatusBar extends JComponent {
        private String text = " ";
        private int kind;

        StatusBar() {
            setPreferredSize(new Dimension(300, 46));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        }

        void set(String t, int k) { text = t == null ? " " : t; kind = k; repaint(); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), h = getHeight();
            Color fill = kind == 1 ? new Color(0x7A1F1F) : kind == 2 ? new Color(0x5E4A12) : PANEL_BG;
            Color edge = kind == 1 ? new Color(0xFF8A80) : Page.GOLD;
            Shape s = new RoundRectangle2D.Float(1, 1, w - 3, h - 3, 16, 16);
            g.setColor(alpha(fill, 225));
            g.fill(s);
            g.setColor(edge);
            g.setStroke(new BasicStroke(2f));
            g.draw(s);

            int size = 16;
            Font f = Lang.font(RoyalGambit.SANS, Font.BOLD, size);
            FontMetrics fm = g.getFontMetrics(f);
            while (size > 11 && fm.stringWidth(text) > w - 24) {                // shrink long messages to fit
                f = Lang.font(RoyalGambit.SANS, Font.BOLD, --size);
                fm = g.getFontMetrics(f);
            }
            g.setFont(f);
            shadowText(g, text, (w - fm.stringWidth(text)) / 2, (h - fm.getHeight()) / 2 + fm.getAscent(),
                    kind == 0 ? TEXT : Color.WHITE);
            g.dispose();
        }
    }

    // =====================================================================
    //  Board component: 3D wooden board (perspective camera), gliding pieces, capture animation, drag & drop
    // =====================================================================
    private class BoardView extends JComponent {
        int dragFrom = -1;
        Point dragPt;                    // cursor position while a drag is really in progress (null = just a click)
        Point pressPt;                   // where the mouse button went down
        int grabDx, grabDy;              // cursor -> base of the picked piece, so the piece never jumps when you grab it
        static final int DRAG_START_PX = 7;   // the mouse must travel this far before a press becomes a drag
        Art3D.Tex tex;
        int texTheme = -1;

        // ---------- 3D camera ----------
        final double EL = Math.toRadians(52), SN = Math.sin(EL), CS = Math.cos(EL), DIST = 25, CH = DIST * SN, CZ = DIST * CS;
        double F = 40, cx, cy;

        BoardView() {
            MouseAdapter ma = new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) {
                    if (paused) { togglePause(); return; }
                    dragFrom = -1; dragPt = null; pressPt = null;
                    int s = pressSquare(e.getPoint());
                    if (s < 0) return;
                    click(s);                                                  // select the piece, or play onto a highlighted square
                    if (sel == s) { dragFrom = s; beginGrab(s, e.getPoint()); } // the piece can also be dragged (once the mouse really moves)
                    repaint();
                }
                @Override public void mouseDragged(MouseEvent e) {
                    if (dragFrom < 0 || pressPt == null) return;
                    if (dragPt == null && pressPt.distance(e.getPoint()) < DRAG_START_PX) return;   // a shaky click is not a drag
                    dragPt = e.getPoint();
                    repaint();
                }
                @Override public void mouseReleased(MouseEvent e) {
                    if (dragFrom < 0) return;
                    int from = dragFrom;
                    boolean wasDrag = dragPt != null;
                    dragFrom = -1; dragPt = null; pressPt = null;
                    if (wasDrag) {                                             // only a real drag can drop a piece
                        int to = dropSquare(e.getPoint());
                        if (to >= 0 && to != from && canGo(to)) click(to);
                    }
                    repaint();
                }
            };
            addMouseListener(ma);
            addMouseMotionListener(ma);
        }

        boolean canGo(int to) {
            for (Chess.Move m : selMoves) if (m.to == to) return true;
            return false;
        }

        /** Projects a world point (X right, Y up, Z toward the viewer) to {screenX, screenY, depth}. */
        double[] pj(double X, double Y, double Z) {
            double dY = Y - CH, dZ = Z - CZ;
            double yc = dY * CS - dZ * SN, zc = -dY * SN - dZ * CS;
            return new double[] { cx + F * X / zc, cy - F * yc / zc, zc };
        }

        void layout(int w, int h) {
            F = 1; cx = 0; cy = 0;
            double[][] pts = { { -4.5, 0, -4.5 }, { 4.5, 0, -4.5 }, { -4.5, 0, 4.5 }, { 4.5, 0, 4.5 },
                    { -4, 1.9, -3.5 }, { 4, 1.9, -3.5 }, { -4.9, -0.38, 4.9 }, { 4.9, -0.38, 4.9 } };
            double minx = 1e9, maxx = -1e9, miny = 1e9, maxy = -1e9;
            for (double[] p : pts) {
                double[] q = pj(p[0], p[1], p[2]);
                minx = Math.min(minx, q[0]); maxx = Math.max(maxx, q[0]);
                miny = Math.min(miny, q[1]); maxy = Math.max(maxy, q[1]);
            }
            final double BOARD_SCALE = 0.92;                    // lower = smaller board
            F = Math.max(10, BOARD_SCALE * Math.min((w - 30) / (maxx - minx), (h - 30) / (maxy - miny)));
            cx = w / 2.0 - F * (minx + maxx) / 2;
            cy = h / 2.0 - F * (miny + maxy) / 2;
        }

        int logical(int dr, int dc) { if (flipped) { dr = 7 - dr; dc = 7 - dc; } return dr * 8 + dc; }

        double[] world(int ls) {
            int r = ls / 8, c = ls % 8;
            if (flipped) { r = 7 - r; c = 7 - c; }
            return new double[] { c - 3.5, r - 3.5 };
        }

        Ellipse2D groundEllipse(double X, double Z, double r) {
            double[] c0 = pj(X, 0, Z), a = pj(X - r, 0, Z), b = pj(X + r, 0, Z), n = pj(X, 0, Z - r), f = pj(X, 0, Z + r);
            double w = Math.abs(b[0] - a[0]), h = Math.abs(f[1] - n[1]);
            return new Ellipse2D.Double(c0[0] - w / 2, c0[1] - h / 2, w, h);
        }

        int groundSquare(Point p) {
            double nx = (p.x - cx) / F, ny = (cy - p.y) / F;
            double den = SN - ny * CS;
            if (Math.abs(den) < 1e-6) return -1;
            double zz = -CH * (CS + ny * SN) / den;
            double zc = CH * SN - zz * CS;
            double X = nx * zc, Z = zz + CZ;
            int dc = (int) Math.floor(X + 4), dr = (int) Math.floor(Z + 4);
            if (dc < 0 || dc > 7 || dr < 0 || dr > 7) return -1;
            return logical(dr, dc);
        }

        /** Remembers where the piece's base is relative to the cursor, so the piece stays put under your hand when you pick it up. */
        void beginGrab(int s, Point p) {
            double[] w = world(s), pg = pj(w[0], 0, w[1]);
            grabDx = (int) Math.round(pg[0] - p.x);
            grabDy = (int) Math.round(pg[1] - p.y);
            pressPt = p;
        }

        /** The front-most piece whose body (narrow head, wider foot) is under the point, or -1. */
        int pieceAt(Point p) {
            Chess.Position vp = viewPos();
            for (int dr = 7; dr >= 0; dr--) {
                for (int dc = 0; dc < 8; dc++) {
                    int ls = logical(dr, dc), v = vp.b[ls];
                    if (v == 0) continue;
                    double[] pg = pj(dc - 3.5, 0, dr - 3.5);
                    double sc = F / pg[2], W = 1.1 * sc, H = 1.36 * sc * Art3D.HF[Math.abs(v)];
                    double top = pg[1] - 0.88 * H, bot = pg[1] + 0.08 * H;
                    if (p.y < top || p.y > bot) continue;
                    double t = (p.y - top) / (bot - top);                      // 0 at the head ... 1 at the foot
                    double half = W * (0.17 + 0.15 * t);                       // narrow head, wider base (was a plain box)
                    if (Math.abs(p.x - pg[0]) <= half) return ls;
                }
            }
            return -1;
        }

        /**
         * What a mouse PRESS means. Your own piece under the cursor is always picked (its tall body used to overlap the square
         * in front of it, so touching a pawn played that square). Otherwise a legal capture / destination wins.
         */
        int pressSquare(Point p) {
            int w = getWidth(), h = getHeight();
            if (w < 10 || h < 10 || pos == null) return -1;
            layout(w, h);
            Chess.Position vp = viewPos();
            int ps = pieceAt(p), gs = groundSquare(p);
            if (ps >= 0) {
                int v = vp.b[ps];
                if (v != 0 && (v > 0) == vp.white) return ps;                  // own piece: select it, never "move through" it
                if (canGo(ps)) return ps;                                      // enemy piece on a highlighted square: capture it
            }
            if (gs >= 0 && canGo(gs)) return gs;
            return ps >= 0 ? ps : gs;
        }

        /** Where a dragged piece lands: the square its BASE is over (that is what you see), not the square under the cursor. */
        int dropSquare(Point cursor) {
            int w = getWidth(), h = getHeight();
            if (w < 10 || h < 10 || pos == null) return -1;
            layout(w, h);
            return groundSquare(new Point(cursor.x + grabDx, cursor.y + grabDy));
        }

        void sprite(Graphics2D g, int type, boolean white, double px, double py, double zc, double grow) {
            double sc = F / zc * grow, W = 1.1 * sc, H = 1.36 * sc * Art3D.HF[type];
            Graphics2D g2 = (Graphics2D) g.create();
            g2.translate(px - 0.5 * W, py - 0.88 * H);
            g2.scale(W / 100.0, H / 100.0);
            Art3D.drawPiece(g2, type, white, 0, 0, 100, false);
            g2.dispose();
        }

        void texQuad(Graphics2D g, BufferedImage img, double[] tl, double[] tr, double[] bl, Shape clip) {
            double w = img.getWidth(), h = img.getHeight();
            AffineTransform at = new AffineTransform((tr[0] - tl[0]) / w, (tr[1] - tl[1]) / w,
                    (bl[0] - tl[0]) / h, (bl[1] - tl[1]) / h, tl[0], tl[1]);
            Shape old = g.getClip();
            g.clip(clip);
            g.drawImage(img, at, null);
            g.setClip(old);
        }

        // ---------- slide animation: the piece that just moved glides (with a little hop) to its square ----------
        static final int SLIDE_MS = 220;
        int animFrom = -1, animTo = -1;
        long animT0;
        final javax.swing.Timer animTimer = new javax.swing.Timer(16, e -> {
            if (System.currentTimeMillis() - animT0 > SLIDE_MS) {
                animFrom = animTo = -1;
                ((javax.swing.Timer) e.getSource()).stop();
            }
            repaint();
        });

        void startSlide(int from, int to) {
            animFrom = from; animTo = to; animT0 = System.currentTimeMillis();
            animTimer.start();
        }

        // ---------- capture animation: the piece tips over, fades, shockwave and dust ----------
        static final int DEATH_MS = 750;
        final class Death {
            final int type; final boolean white; final double wx, wz; final long t0 = System.currentTimeMillis();
            Death(int type, boolean white, double wx, double wz) { this.type = type; this.white = white; this.wx = wx; this.wz = wz; }
        }
        final List<Death> deaths = new ArrayList<>();
        final javax.swing.Timer deathTimer = new javax.swing.Timer(16, e -> {
            long now = System.currentTimeMillis();
            deaths.removeIf(d -> now - d.t0 > DEATH_MS);
            if (deaths.isEmpty()) ((javax.swing.Timer) e.getSource()).stop();
            repaint();
        });

        void addDeath(int type, boolean white, int logicalSq) {
            double[] w = world(logicalSq);
            deaths.add(new Death(type, white, w[0], w[1]));
            deathTimer.start();
        }

        /** Cancels the running piece animations (used by undo, restart and when browsing the history). */
        void clearFx() {
            animFrom = animTo = -1;
            deaths.clear();
            dragFrom = -1; dragPt = null;
            animTimer.stop(); deathTimer.stop();
            repaint();
        }

        void stopFx() { animTimer.stop(); deathTimer.stop(); }

        void paintDeaths(Graphics2D g) {
            long now = System.currentTimeMillis();
            for (Death d : deaths) {
                double t = Math.min(1, (now - d.t0) / (double) DEATH_MS), ease = t * t;
                double[] pg = pj(d.wx, 0, d.wz);
                double sc = F / pg[2], W = 1.1 * sc, H = 1.36 * sc * Art3D.HF[d.type];

                Graphics2D g2 = (Graphics2D) g.create();
                g2.setComposite(AlphaComposite.SrcOver.derive((float) Math.max(0, 1 - Math.pow(t, 1.4))));
                g2.translate(pg[0], pg[1]);
                g2.rotate((d.white ? -1 : 1) * ease * Math.toRadians(85));
                g2.translate(-0.5 * W, -0.88 * H);
                g2.scale(W / 100.0, H / 100.0);
                Art3D.drawPiece(g2, d.type, d.white, 0, 0, 100, false);
                g2.dispose();

                g.setColor(new Color(255, 255, 255, (int) (160 * (1 - t))));
                g.setStroke(new BasicStroke(2.5f));
                g.draw(groundEllipse(d.wx, d.wz, 0.25 + 0.7 * t));

                Color pc = d.white ? new Color(235, 220, 180) : new Color(70, 70, 70);
                for (int i = 0; i < 10; i++) {
                    double a = i * Math.PI * 2 / 10 + d.wx * 3, r = 0.15 + 0.55 * t;
                    double[] q = pj(d.wx + Math.cos(a) * r, 0.5 * Math.sin(Math.PI * t) * (0.4 + 0.6 * (i % 3) / 2.0), d.wz + Math.sin(a) * r);
                    double s = Math.max(1, F / q[2] * 0.07 * (1 - t));
                    g.setColor(new Color(pc.getRed(), pc.getGreen(), pc.getBlue(), (int) (220 * (1 - t))));
                    g.fill(new Ellipse2D.Double(q[0] - s, q[1] - s, 2 * s, 2 * s));
                }
            }
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            int w = getWidth(), h = getHeight();
            if (w < 10 || h < 10 || pos == null) { g.dispose(); return; }

            if (tex == null || texTheme != setTheme) {
                tex = Art3D.tex(setTheme, themeLight(), themeDark(), frameColor());
                texTheme = setTheme;
            }
            layout(w, h);
            final Chess.Position vp = viewPos();
            final boolean liveNow = live();
            final Chess.Move lm = setLastMove && viewPly > 0 && viewPly <= played.size() ? played.get(viewPly - 1) : null;
            final double FM = 4.5, TH = 0.38;

            // soft shadow on the table
            for (int k = 3; k >= 1; k--) {
                double e = FM + 0.12 * k;
                g.setColor(new Color(0, 0, 0, 28));
                g.fill(Art3D.poly(pj(-e, -TH, -e), pj(e, -TH, -e), pj(e, -TH, e + 0.1 * k), pj(-e, -TH, e + 0.1 * k)));
            }

            // thick wooden slab: front face
            double[] f0 = pj(-FM, 0, FM), f1 = pj(-FM, -TH, FM);
            Shape front = Art3D.poly(f0, pj(FM, 0, FM), pj(FM, -TH, FM), f1);
            g.setPaint(new GradientPaint(0, (float) f0[1], new Color(0x8A5A2B), 0, (float) f1[1], new Color(0x4A2C12)));
            g.fill(front);
            g.setColor(new Color(0x2E1A0A));
            g.setStroke(new BasicStroke(1.5f));
            g.draw(front);

            // frame top surface
            double[] tl = pj(-FM, 0, -FM), tr = pj(FM, 0, -FM), bl = pj(-FM, 0, FM), br = pj(FM, 0, FM);
            Shape ftop = Art3D.poly(tl, tr, br, bl);
            g.setColor(frameColor());
            g.fill(ftop);
            texQuad(g, tex.frame, tl, tr, bl, ftop);
            g.setPaint(new GradientPaint(0, (float) tl[1], new Color(255, 255, 255, 40), 0, (float) bl[1], new Color(0, 0, 0, 40)));
            g.fill(ftop);
            g.setColor(new Color(0x5A3A1A));
            g.setStroke(new BasicStroke(2f));
            g.draw(ftop);
            g.setColor(new Color(0x4A2A10));
            g.setStroke(new BasicStroke(3f));
            g.draw(Art3D.poly(pj(-4.05, 0, -4.05), pj(4.05, 0, -4.05), pj(4.05, 0, 4.05), pj(-4.05, 0, 4.05)));

            // coordinates on the frame (letters at the bottom, numbers on the right)
            if (setCoords) {
                for (int i = 0; i < 8; i++) {
                    String letter = String.valueOf((char) ('a' + (flipped ? 7 - i : i)));
                    String num = String.valueOf(flipped ? i + 1 : 8 - i);
                    double[] pl = pj(i - 3.5, 0, 4.27), pn = pj(4.27, 0, i - 3.5);
                    g.setFont(new Font(Font.SERIF, Font.BOLD, (int) Math.max(11, 0.5 * F / pl[2])));
                    FontMetrics fm = g.getFontMetrics();
                    g.setColor(new Color(0x3E2711));
                    g.drawString(letter, (float) (pl[0] - fm.stringWidth(letter) / 2.0), (float) (pl[1] + fm.getAscent() / 2.0 - 2));
                    g.drawString(num, (float) (pn[0] - fm.stringWidth(num) / 2.0), (float) (pn[1] + fm.getAscent() / 2.0 - 2));
                }
            }

            // squares (wood texture mapped onto each projected square)
            for (int dr = 0; dr < 8; dr++) {
                for (int dc = 0; dc < 8; dc++) {
                    double[] q0 = pj(dc - 4, 0, dr - 4), q1 = pj(dc - 3, 0, dr - 4), q2 = pj(dc - 3, 0, dr - 3), q3 = pj(dc - 4, 0, dr - 3);
                    Path2D qd = Art3D.poly(q0, q1, q2, q3);
                    boolean light = (dr + dc) % 2 == 0;
                    g.setColor(light ? themeLight() : themeDark());
                    g.fill(qd);
                    texQuad(g, (light ? tex.light : tex.dark)[dr * 8 + dc], q0, q1, q3, qd);
                    int ls = logical(dr, dc);
                    if (lm != null && (ls == lm.from || ls == lm.to)) { g.setColor(alpha(Page.GOLD, 110)); g.fill(qd); }
                    if (liveNow && hintMove != null && (ls == hintMove.from || ls == hintMove.to)) { g.setColor(new Color(70, 150, 255, 150)); g.fill(qd); }
                    if (ls == sel) { g.setColor(alpha(Page.GOLD, 170)); g.fill(qd); }
                }
            }
            // light sheen across the board
            g.setPaint(new GradientPaint(0, (float) tl[1], new Color(255, 255, 255, 34), 0, (float) bl[1], new Color(0, 0, 0, 40)));
            g.fill(Art3D.poly(pj(-4, 0, -4), pj(4, 0, -4), pj(4, 0, 4), pj(-4, 0, 4)));

            // red glow under a checked king
            if (vp.inCheck(vp.white)) {
                double[] kw = world(vp.kingSquare(vp.white));
                g.setColor(new Color(255, 50, 50, 70));
                g.fill(groundEllipse(kw[0], kw[1], 0.78));
                g.setColor(new Color(255, 50, 50, 120));
                g.fill(groundEllipse(kw[0], kw[1], 0.5));
            }

            // legal-move hints on the ground (green dot = move, red ring = capture)
            if (setHints) {
                boolean[] done = new boolean[64];
                for (Chess.Move m : selMoves) {
                    if (done[m.to]) continue;
                    done[m.to] = true;
                    boolean cap = vp.b[m.to] != 0 || (Math.abs(vp.b[m.from]) == Chess.P && (m.from & 7) != (m.to & 7));
                    double[] mw = world(m.to);
                    if (cap) {
                        g.setColor(new Color(0xE05050));
                        g.setStroke(new BasicStroke(3f));
                        g.draw(groundEllipse(mw[0], mw[1], 0.46));
                    } else {
                        g.setColor(new Color(47, 168, 90, 220));
                        g.fill(groundEllipse(mw[0], mw[1], 0.15));
                    }
                }
            }

            final boolean sliding = animTo >= 0 && liveNow;

            // soft little shadow under every pawn
            for (int ls = 0; ls < 64; ls++) {
                if (vp.b[ls] == 0 || (ls == dragFrom && dragPt != null)) continue;
                if (sliding && ls == animTo) continue;                    // the sliding piece draws its own shadow
                double[] pw = world(ls);
                g.setColor(new Color(0, 0, 0, 30));
                g.fill(groundEllipse(pw[0] + 0.07, pw[1] + 0.04, 0.42));
                g.setColor(new Color(0, 0, 0, 45));
                g.fill(groundEllipse(pw[0] + 0.05, pw[1] + 0.03, 0.31));
            }

            // pieces, back to front so nearer pieces overlap farther ones
            for (int dr = 0; dr < 8; dr++) {
                for (int dc = 0; dc < 8; dc++) {
                    int ls = logical(dr, dc), v = vp.b[ls];
                    if (v == 0 || (ls == dragFrom && dragPt != null)) continue;
                    if (sliding && ls == animTo) continue;                // drawn separately below
                    double[] pg = pj(dc - 3.5, 0, dr - 3.5);
                    sprite(g, Math.abs(v), v > 0, pg[0], pg[1], pg[2], 1.0);
                }
            }

            // the piece that just moved glides (with a little hop) to its square
            if (sliding) {
                double t = Math.min(1, (System.currentTimeMillis() - animT0) / (double) SLIDE_MS);
                t = 1 - Math.pow(1 - t, 3);                               // ease-out
                double[] a = world(animFrom), b = world(animTo);
                double X = a[0] + (b[0] - a[0]) * t, Z = a[1] + (b[1] - a[1]) * t;
                double hop = Math.sin(Math.PI * t);
                int v = vp.b[animTo];
                if (v != 0) {
                    g.setColor(new Color(0, 0, 0, (int) (60 - 25 * hop)));
                    g.fill(groundEllipse(X, Z, 0.3 + 0.1 * hop));
                    double[] pg = pj(X, 0, Z);
                    sprite(g, Math.abs(v), v > 0, pg[0], pg[1] - hop * 0.6 * F / pg[2], pg[2], 1 + 0.08 * hop);
                }
            }

            // captured pieces dying
            paintDeaths(g);

            // piece being dragged
            if (dragFrom >= 0 && dragPt != null && vp.b[dragFrom] != 0) {
                int v = vp.b[dragFrom];
                double[] dw = world(dragFrom), pg = pj(dw[0], 0, dw[1]);
                sprite(g, Math.abs(v), v > 0, dragPt.x + grabDx, dragPt.y + grabDy, pg[2], 1.12);
            }

            chatFx.paint(g, w, h);                                        // bot speech bubble + emoji reactions
            if (paused) { if (counting) paintCountdown(g, w, h); else paintPaused(g, w, h); }
            if (anim != null) anim.paint(g, w, h);                        // win / lose / draw animation
            g.dispose();
        }
    }

    // =====================================================================
    //  Player card: avatar, name, colour + turn, captured pieces, material lead
    // =====================================================================
    private class PlayerCard extends JComponent {
        boolean whiteSide;

        PlayerCard() {
            setPreferredSize(new Dimension(300, 92));
            setMinimumSize(new Dimension(220, 92));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 92));
            addMouseMotionListener(new MouseMotionAdapter() {          // the avatar is clickable: it opens the profile card
                @Override public void mouseMoved(MouseEvent e) {
                    boolean on = avatarRect().contains(e.getPoint());
                    setCursor(Cursor.getPredefinedCursor(on ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                    setToolTipText(on ? Lang.tr("View profile") : null);
                }
            });
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { if (avatarRect().contains(e.getPoint())) showProfile(whiteSide); }
            });
        }

        Rectangle avatarRect() { int d = getHeight() - 22; return new Rectangle(12, 11, d, d); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), h = getHeight();
            boolean turn = !gameOver && pos.white == whiteSide;

            Shape s = new RoundRectangle2D.Float(1, 1, w - 3, h - 3, 16, 16);
            g.setColor(alpha(PANEL_BG, 215));
            g.fill(s);
            if (turn) { g.setColor(alpha(Page.GOLD, 45)); g.fill(s); }
            g.setColor(turn ? Page.GOLD_LIGHT : alpha(Page.GOLD, 130));
            g.setStroke(new BasicStroke(turn ? 2.4f : 1.4f));
            g.draw(s);

            int d = h - 22, tx = d + 26;
            drawAvatarPic(g, nameOf(whiteSide), avatar(whiteSide), 12, 11, d);

            // name
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 17));
            String name = nameOf(whiteSide);
            FontMetrics fm = g.getFontMetrics();
            int maxW = w - tx - 40;
            while (name.length() > 3 && fm.stringWidth(name) > maxW) name = name.substring(0, name.length() - 4) + "...";
            shadowText(g, name, tx, 30, TEXT);
            int elo = eloOf(whiteSide);                                            // "elo : 473" next to the name (OpenChess)
            if (elo >= 0) {
                g.setFont(Lang.font(RoyalGambit.SANS, Font.PLAIN, 12));
                String es = "elo : " + elo;
                int ex = tx + fm.stringWidth(name) + 8;
                if (ex + g.getFontMetrics().stringWidth(es) < w - 34) shadowText(g, es, ex, 30, TEXT_DIM);
                g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 17));
            }

            // colour chip
            Ellipse2D chip = new Ellipse2D.Double(w - 28, 16, 14, 14);
            g.setColor(whiteSide ? new Color(0xFFF8E6) : new Color(0x1E1913));
            g.fill(chip);
            g.setColor(Page.GOLD);
            g.setStroke(new BasicStroke(1.4f));
            g.draw(chip);

            // colour + turn line
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 13));
            String sub = Lang.tr(whiteSide ? "White" : "Black") + (turn ? "   \u25CF  " + Lang.tr("to move") : "");
            shadowText(g, sub, tx, 50, turn ? Page.GOLD_LIGHT : TEXT_DIM);

            // clock
            if (clock != null) {
                int side = whiteSide ? ChessClock.WHITE : ChessClock.BLACK;
                long ms = clock.remainingMillis(side);
                boolean ticking = clock.activeSide() == side && clock.isRunning();
                boolean out = clock.isFlagged() && ms == 0 && clock.activeSide() == side;
                boolean low = ticking && ms < 10_000;
                int pw = 84, ph = 30, px = w - 12 - pw, py = 40;
                RoundRectangle2D.Float pill = new RoundRectangle2D.Float(px, py, pw, ph, ph, ph);
                Color fg;
                if (out) {
                    g.setColor(new Color(0x8C2A24)); fg = Color.WHITE;
                } else if (low) {
                    g.setPaint(new GradientPaint(0, py, new Color(0xD2483C), 0, py + ph, new Color(0xA8281F))); fg = Color.WHITE;
                } else if (ticking) {
                    g.setPaint(new GradientPaint(0, py, Page.mix(Page.GOLD_LIGHT, Color.WHITE, 0.25f), 0, py + ph, Page.GOLD));
                    fg = Page.DARK_GOLD_TEXT;
                } else {
                    g.setPaint(new GradientPaint(0, py, new Color(0x22306F), 0, py + ph, new Color(0x111B48))); fg = Page.PANEL_TEXT;
                }
                g.fill(pill);
                g.setColor(ticking ? alpha(Color.WHITE, 200) : alpha(Page.GOLD, 150));
                g.setStroke(new BasicStroke(ticking ? 2f : 1.3f));
                g.draw(pill);
                g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 17));
                FontMetrics cf = g.getFontMetrics();
                String ts = ChessClock.format(ms);
                g.setColor(fg);
                g.drawString(ts, px + (pw - cf.stringWidth(ts)) / 2, py + (ph - cf.getHeight()) / 2 + cf.getAscent());
            }

            // captured pieces (opponent pieces that are missing) and material lead
            int[] init = { 0, 8, 2, 2, 2, 1 }, present = new int[6];
            int mine = 0, theirs = 0;
            for (int v : viewPos().b) {
                int t = Math.abs(v);
                if (v == 0 || t > Chess.Q) continue;
                if ((v > 0) == whiteSide) mine += Chess.VALUE[t]; else { theirs += Chess.VALUE[t]; present[t]++; }
            }
            int capCount = 0;
            for (int t = Chess.Q; t >= Chess.P; t--) capCount += Math.max(0, init[t] - present[t]);
            int avail = (clock != null ? w - 12 - 84 - 8 : w - 12) - tx;       // keep clear of the clock
            int step = capCount == 0 ? 16 : Math.max(7, Math.min(16, (avail - 40) / capCount));
            int x = tx;
            for (int t = Chess.Q; t >= Chess.P; t--) {
                for (int k = 0; k < Math.max(0, init[t] - present[t]); k++) {
                    Art3D.drawPiece(g, t, !whiteSide, x, 57, 26, false);   // captured pieces are the opponent's colour
                    x += step;
                }
                x += 3;
            }
            int lead = (mine - theirs) / 100;
            if (lead > 0) {
                String txt = "+" + lead;
                g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 14));
                FontMetrics f2 = g.getFontMetrics();
                int pw = f2.stringWidth(txt) + 14;
                g.setColor(alpha(Page.GOLD, 70));
                g.fill(new RoundRectangle2D.Float(x + 4, 62, pw, 22, 11, 11));
                g.setColor(Page.GOLD_LIGHT);
                g.drawString(txt, x + 11, 78);
            }
            g.dispose();
        }
    }

    // =====================================================================
    //  OpenChess layout pieces that need the game state (player bars, clocks, avatars, side panel, tools)
    // =====================================================================
    private OcBar ocTop, ocBottom;           // ocTop = the opponent (left), ocBottom = you / player 1 (right)
    private JComponent ocHist, ocTools;
    private JPanel ocMid;
    private JButton ocFirst, ocPrev, ocNext, ocLast;

    private final class OcAvatar extends JComponent {
        final OcBar bar;
        int size = 64;
        OcAvatar(OcBar b) {
            bar = b;
            setPreferredSize(new Dimension(size + 12, size));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText(Lang.tr("View profile"));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { showProfile(bar.white()); }
            });
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            OcUi.aa(g);
            boolean w = bar.white();
            drawAvatarPic(g, nameOf(w), avatar(w), 0, (getHeight() - size) / 2, size);
            g.dispose();
        }
    }

    /** Clock in a dark capsule inside the tab: glows gold while it is that side's turn. */
    private final class OcClock extends JComponent {
        final OcBar bar;
        OcClock(OcBar b) { bar = b; setPreferredSize(new Dimension(132, 52)); }
        @Override protected void paintComponent(Graphics g0) {
            ChessClock c = clock;
            if (c == null) return;
            Graphics2D g = (Graphics2D) g0.create();
            OcUi.aa(g);
            int w = getWidth(), h = getHeight();
            int side = bar.white() ? ChessClock.WHITE : ChessClock.BLACK;
            long ms = c.remainingMillis(side);
            String t = ChessClock.format(ms);
            boolean active = !gameOver && c.activeSide() == side && c.isRunning();

            RoundRectangle2D cap = new RoundRectangle2D.Double(2, 2, w - 4, h - 4, h - 4, h - 4);
            if (active) {                                                           // soft gold glow
                for (int i = 3; i >= 1; i--) {
                    g.setColor(new Color(255, 220, 120, 28));
                    g.setStroke(new BasicStroke(i * 2.4f));
                    g.draw(cap);
                }
            }
            g.setPaint(new GradientPaint(0, 0, new Color(0x0A1440), 0, h, new Color(0x1B2B70)));
            g.fill(cap);
            g.setColor(new Color(255, 255, 255, 22));                               // top sheen
            g.fill(new RoundRectangle2D.Double(4, 3, w - 8, (h - 6) * 0.45, h * 0.4, h * 0.4));
            g.setColor(active ? new Color(0xF4D67A) : new Color(234, 217, 162, 120));
            g.setStroke(new BasicStroke(active ? 2f : 1.2f));
            g.draw(cap);

            Color fg = active ? Color.WHITE : new Color(0xB9C4E6);
            if (ms < 30_000 && active) fg = new Color(0xFF9C8F);
            g.setFont(new Font("Segoe UI", Font.BOLD, (int) Math.max(12, h * 0.70)));
            FontMetrics fm = g.getFontMetrics();
            int tx = (w - fm.stringWidth(t)) / 2, ty = (h - fm.getHeight()) / 2 + fm.getAscent();
            g.setColor(new Color(0, 0, 30, 140));
            g.drawString(t, tx + 1, ty + 1);
            g.setColor(fg);
            g.drawString(t, tx, ty);
            g.dispose();
        }
    }

    /** One of the two blue + gold player panels (name + Elo, clock tab, avatar, captured pieces). The bot is on the left, you on the right. */
    private final class OcBar extends JPanel {
        final boolean you;
        final JLabel name = new OcUi.ShadowLabel(), elo = new OcUi.ShadowLabel(), caps = new OcUi.ShadowLabel();
        final OcClock clk = new OcClock(this);
        final OcAvatar face = new OcAvatar(this);

        OcBar(boolean you) {
            super(null);
            this.you = you;
            setOpaque(false);
            for (JLabel l : new JLabel[] { name, elo, caps }) { ((OcUi.ShadowLabel) l).outline = false; ((OcUi.ShadowLabel) l).soft = true; }
            name.setForeground(Color.WHITE);
            elo.setForeground(new Color(0xE9EEFF));
            add(face); add(name); add(elo); add(caps); add(clk);
        }

        boolean white() { return you == p1White; }

        /** Only the avatar, texts and clock take mouse clicks; everything else falls through to the board. */
        @Override public boolean contains(int x, int y) {
            for (Component c : getComponents()) if (c.isVisible() && c.getBounds().contains(x, y)) return true;
            return false;
        }

        int lastNf = -1;
        double panelR = 287;      // right edge of the name panel (template units); changes with the name length
        static final double BAR_SCALE = 1.0;

        @Override public void doLayout() { layoutBar(); }

        /** Blue panels with gold trim (name + Elo), the clock tab and the hanging banner, all drawn in code. Template size 1037 x 582. */
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            OcUi.aa(g);
            int w = getWidth(), h = getHeight();
            if (w < 10 || h < 10) { g.dispose(); return; }
            double sx = w / 1037.0 * BAR_SCALE, sy = h / 582.0 * BAR_SCALE;
            AffineTransform at = new AffineTransform();
            boolean turn = pos != null && !gameOver && pos.white == white();     // whose turn it is right now
            boolean hasClock = clock != null;
            if (!you) at.scale(sx, sy);                             // bot = left
            else { at.translate(w, 0); at.scale(-sx, sy); }         // you = right, mirrored

            double R = panelR;                                      // right edge of the name panel (template units), fits the name
            Shape panel = at.createTransformedShape(OcUi.poly(new double[] { -10, -10 }, new double[] { R, -10 }, new double[] { R - 10, 10 },
                    new double[] { R - 52, 84 }, new double[] { -10, 84 }));
            Shape tab = at.createTransformedShape(OcUi.poly(new double[] { -10, 88 }, new double[] { 108, 88 }, new double[] { 92, 121 },
                    new double[] { -10, 121 }));
            Shape[] all = hasClock ? new Shape[] { panel, tab } : new Shape[] { panel };
            Color goldHi = new Color(0xFFF3C4), goldLo = new Color(0xC39A45), navy = new Color(0x101C52);

            // layered soft shadow under every shape
            for (Shape sp : all)
                for (int i = 4; i >= 1; i--) {
                    g.setColor(new Color(0, 0, 25, 26));
                    g.fill(AffineTransform.getTranslateInstance(0, 1 + i * 1.8).createTransformedShape(sp));
                }

            for (Shape sp : all) {
                Rectangle2D b = sp.getBounds2D();
                g.setPaint(new GradientPaint(0, (float) b.getY(), new Color(0x4C6BC8), 0, (float) b.getMaxY(), new Color(0x1A2D76)));
                g.fill(sp);
                Shape old = g.getClip();
                g.clip(sp);
                g.setColor(new Color(255, 255, 255, 11));                          // fine diagonal stripes
                g.setStroke(new BasicStroke(6f));
                for (double x = b.getX() - b.getHeight(); x < b.getMaxX(); x += 14)
                    g.draw(new Line2D.Double(x, b.getMaxY(), x + b.getHeight(), b.getY()));
                g.setPaint(new GradientPaint(0, (float) b.getY(), new Color(255, 255, 255, 75),
                        0, (float) (b.getY() + b.getHeight() * 0.5), new Color(255, 255, 255, 0)));   // gloss on the upper half
                g.fill(new Rectangle2D.Double(b.getX(), b.getY(), b.getWidth(), b.getHeight() * 0.5));
                g.setColor(new Color(8, 16, 64, 120));                              // inner shade along the edge
                g.setStroke(new BasicStroke(9f));
                g.draw(sp);
                g.setClip(old);
                if (turn && sp == panel) {                                          // gold glow on the panel of the side to move
                    for (int i = 5; i >= 1; i--) {
                        g.setColor(new Color(255, 214, 110, 30));
                        g.setStroke(new BasicStroke(2.4f + i * 2.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                        g.draw(sp);
                    }
                }
                g.setColor(navy);                                                   // dark outline, then gold trim
                g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(sp);
                g.setPaint(new GradientPaint(0, (float) b.getY(), goldHi, 0, (float) b.getMaxY(), goldLo));
                g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(sp);
            }

            // little gold diamonds on the corners
            double[][] orn = hasClock ? new double[][] { { R - 10, 10 }, { R - 52, 84 }, { 108, 88 }, { 92, 121 } }
                                      : new double[][] { { R - 10, 10 }, { R - 52, 84 } };
            for (double[] o : orn) {
                Point2D p = at.transform(new Point2D.Double(o[0], o[1]), null);
                double d = Math.max(3, 4.6 * Math.min(sx, sy));
                Path2D dm = OcUi.poly(new double[] { p.getX(), p.getY() - d }, new double[] { p.getX() + d, p.getY() },
                        new double[] { p.getX(), p.getY() + d }, new double[] { p.getX() - d, p.getY() });
                g.setColor(navy);
                g.setStroke(new BasicStroke(1.6f));
                g.draw(dm);
                g.setPaint(new GradientPaint(0, (float) (p.getY() - d), goldHi, 0, (float) (p.getY() + d), goldLo));
                g.fill(dm);
            }

            // gold ring + shadow behind the avatar
            Rectangle ab = face.getBounds();
            double acx = ab.x + face.size / 2.0, acy = ab.y + ab.height / 2.0, ar = face.size / 2.0;
            g.setColor(new Color(0, 0, 25, 90));
            g.fill(new Ellipse2D.Double(acx - ar - 3, acy - ar, 2 * ar + 6, 2 * ar + 6));
            g.setPaint(new GradientPaint((float) acx, (float) (acy - ar - 4), goldHi, (float) acx, (float) (acy + ar + 4), goldLo));
            g.fill(new Ellipse2D.Double(acx - ar - 4, acy - ar - 4, 2 * ar + 8, 2 * ar + 8));
            if (turn) {                                                             // extra halo around the avatar of the side to move
                g.setColor(new Color(255, 230, 140, 70));
                g.setStroke(new BasicStroke(6f));
                g.draw(new Ellipse2D.Double(acx - ar - 6, acy - ar - 6, 2 * ar + 12, 2 * ar + 12));
            }
            g.setColor(navy);
            g.fill(new Ellipse2D.Double(acx - ar - 1.5, acy - ar - 1.5, 2 * ar + 3, 2 * ar + 3));

            // fading gold divider between the name and the Elo chip
            Rectangle nb = name.getBounds(), eb = elo.getBounds();
            float ly = (nb.y + nb.height + eb.y) / 2f;
            float x0 = nb.x - 14, x1 = nb.x + nb.width + 14;
            if (x1 - x0 > 10) {
                g.setPaint(new LinearGradientPaint(x0, ly, x1, ly, new float[] { 0f, 0.5f, 1f },
                        new Color[] { new Color(234, 217, 162, 0), new Color(234, 217, 162, 210), new Color(234, 217, 162, 0) }));
                g.setStroke(new BasicStroke(1.6f));
                g.draw(new Line2D.Float(x0, ly, x1, ly));
            }
            // dark rounded chip behind "elo : 473"
            if (eb.width > 4) {
                RoundRectangle2D chip = new RoundRectangle2D.Double(eb.x - 9, eb.y - 1, eb.width + 18, eb.height + 2, eb.height + 2, eb.height + 2);
                g.setColor(new Color(8, 16, 60, 150));
                g.fill(chip);
                g.setColor(new Color(234, 217, 162, 130));
                g.setStroke(new BasicStroke(1f));
                g.draw(chip);
            }
            g.dispose();
        }

        /** Placement in template coordinates (1037 x 582, left side); the right side is the mirror image. */
        void layoutBar() {
            int w = getWidth(), h = getHeight();
            if (w < 10 || h < 10) return;
            boolean left = !you;                              // bot = left, you = right
            double sx = w / 1037.0 * BAR_SCALE, sy = h / 582.0 * BAR_SCALE;
            int nf = (int) Math.max(13, Math.min(30, 21 * sy));
            if (nf != lastNf) {
                lastNf = nf;
                name.setFont(new Font("Segoe UI", Font.BOLD, nf));
                elo.setFont(new Font("Segoe UI", Font.BOLD, Math.max(10, nf - 6)));
                caps.setFont(OcUi.SYM.deriveFont(Font.PLAIN, (float) Math.max(11, nf - 6)));
            }
            java.util.function.DoubleUnaryOperator px = X -> left ? X * sx : w - X * sx;

            int s = (int) Math.max(36, 56 * sx);                           // round avatar in the panel corner
            face.size = s;
            face.setBounds((int) px.applyAsDouble(41) - s / 2, (int) (41 * sy) - s / 2, s, s);

            Dimension d = name.getPreferredSize(), ed = elo.getPreferredSize(), cd = caps.getPreferredSize();
            // reserve room for a full row of captured pieces, so the panel never jumps
            int capsRoom = caps.getFontMetrics(caps.getFont()).stringWidth("\u265F\u265F\u265F\u265F\u265F\u265F (+9)") + 4;
            int row2 = ed.width + 16 + Math.max(capsRoom, cd.width);
            int content = Math.max(d.width, row2);
            panelR = Math.min(360, Math.max(210, 80 + content / sx + 40));   // panel expands a little for the name and the captured pieces

            int nx = left ? (int) (80 * sx) : (int) (w - 80 * sx) - d.width;
            name.setBounds(nx, (int) (32 * sy) - d.height / 2, d.width, d.height);

            int ex = left ? (int) (80 * sx) : (int) (w - 80 * sx) - ed.width;
            int ey = (int) (67 * sy);
            elo.setBounds(ex, ey - ed.height / 2, ed.width, ed.height);
            int capsX = left ? ex + ed.width + 16 : ex - 16 - cd.width;     // captured pieces go on the far side of the Elo
            caps.setBounds(capsX, ey - cd.height / 2, cd.width, cd.height);

            int cw = (int) (84 * sx), ch = (int) (27 * sy);                 // clock inside the TIME tab under the panel
            clk.setBounds((int) px.applyAsDouble(46) - cw / 2, (int) (104.5 * sy) - ch / 2, cw, ch);
        }

        void update() {
            boolean w = white();
            name.setText(you ? p1Name : p2Name);
            int e = eloOf(w);
            elo.setText(e >= 0 ? "elo : " + e : "");
            clk.setVisible(clock != null);

            int[] init = { 0, 8, 2, 2, 2, 1 }, present = new int[6];
            int mine = 0, theirs = 0;
            for (int v : viewPos().b) {
                int t = Math.abs(v);
                if (v == 0 || t > Chess.Q) continue;
                if ((v > 0) == w) mine += Chess.VALUE[t]; else { theirs += Chess.VALUE[t]; present[t]++; }
            }
            StringBuilder sb = new StringBuilder();
            for (int t = Chess.P; t <= Chess.Q; t++) {                      // pawns first, biggest piece last
                char ch = (char) ((w ? 0x265A : 0x2654) + OcUi.GLYPH[t]);   // captured pieces are the opponent's colour
                for (int i = 0; i < Math.max(0, init[t] - present[t]); i++) sb.append(ch);
            }
            int lead = (mine - theirs) / 100;
            if (lead > 0) sb.append(sb.length() > 0 ? " " : "").append("(+").append(lead).append(")");
            caps.setText(sb.toString());
            caps.setForeground(new Color(0xE8EAF0));
            layoutBar();
            repaint();
        }
    }

    private JButton ocNavButton(int type, String tip, Runnable r) {
        JButton b = new OcUi.SoftButton(null, new OcUi.NavIcon(type), OcUi.NAV_BLUE);
        b.setToolTipText(tip);
        b.addActionListener(e -> r.run());
        return b;
    }

    /** Move list (right), |< < > >| buttons and Mirror Board - the OpenChess side panel. */
    private JPanel buildOcSide() {
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(8, 6, 10, 8));
        p.setPreferredSize(new Dimension(250, 0));

        moveList = new MoveList();
        JScrollPane sp = new JScrollPane(moveList, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);   // avoids smearing with transparent rows
        sp.setBorder(BorderFactory.createLineBorder(new Color(0xB89A55), 2));
        sp.getViewport().setOpaque(true);                               // solid dark panel: the history stays readable on any background picture
        sp.getViewport().setBackground(new Color(0x141A2B));
        sp.setVerticalScrollBar(new HistScrollBar());                   // slim scrollbar with an animated hover
        ocHist = sp;
        sp.setVisible(historyShown);
        JPanel histHolder = new JPanel(null) {                          // history sits in the lower right box, not the whole sidebar
            @Override public void doLayout() {
                int hh = getHeight();
                sp.setBounds(0, (int) (hh * 0.44), getWidth(), (int) (hh * 0.52));
            }
        };
        histHolder.setOpaque(false);
        histHolder.add(sp);
        JPanel space = new JPanel();                                    // empty area reserved for the chat popup
        space.setOpaque(false);
        space.setPreferredSize(new Dimension(100, 8));
        p.add(space, BorderLayout.NORTH);
        p.add(histHolder, BorderLayout.CENTER);

        ocFirst = ocNavButton(0, Lang.tr("First move"), () -> setView(0));
        ocPrev  = ocNavButton(1, Lang.tr("Previous move"), () -> setView(viewPly - 1));
        ocNext  = ocNavButton(2, Lang.tr("Next move"), () -> setView(viewPly + 1));
        ocLast  = ocNavButton(3, Lang.tr("Last move"), () -> setView(played.size()));
        JPanel nav = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
        nav.setOpaque(false);
        for (JButton b : new JButton[] { ocFirst, ocPrev, ocNext, ocLast }) { b.setPreferredSize(new Dimension(38, 30)); nav.add(b); }

        JPanel south = new JPanel(new GridLayout(0, 1, 0, 6));
        south.setOpaque(false);
        if (mode != Mode.GLOBAL) south.add(nav);                        // no move-browsing buttons in a global match
        // New Game button removed from the Player vs Bot / Local side panel (still available in the MENU drop-down)
        if (coach != null) {                                            // hints are part of a coach game
            ocHint = new OcUi.SoftButton(Lang.tr("HINT"), null, OcUi.NEW_GREEN);
            ocHint.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 13));
            ocHint.addActionListener(e -> hint());
            south.add(ocHint);
        }
        if (mode == Mode.BOT) {                                         // local: the board turns by itself; global: no mirror button
            JButton mb = new OcUi.SoftButton(Lang.tr("Mirror Board"), new OcUi.ToolIcon(1), OcUi.MIRROR_ORANGE);
            mb.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 13));
            mb.setForeground(new Color(0x3A2A00));
            mb.addActionListener(e -> flip());
            south.add(mb);
        }
        p.add(south, BorderLayout.SOUTH);
        buildNavMenu();                                                 // the drop-down menu (Pause, Settings, Leave ...) opens from the menu button
        return p;
    }

    /** Menu, resign (flag) and emoji buttons: they float in the lower left corner of the window. */
    private JPanel buildOcTools() {
        JPanel center = new JPanel(new GridLayout(0, 1, 0, 10));
        center.setOpaque(false);
        JButton menu = new OcUi.IconButton(2, Lang.tr("Menu"));
        menu.addActionListener(e -> showNav(menu));
        JButton flag = new OcUi.IconButton(1, Lang.tr("Resign"));
        flag.addActionListener(e -> { if (mode == Mode.LOCAL) resignLocal(); else resign(); });   // local: asks who resigns
        center.add(menu);
        center.add(flag);                       // flag above the emoji, as in OpenChess
        ocToolN = 2;
        if (chatOn()) {                         // chat only exists against a bot
            JButton emo = new OcUi.IconButton(0, Lang.tr("Send an emoji or a message"));
            emo.addActionListener(e -> showEmojiPicker(emo));
            center.add(emo);
            ocToolN = 3;
        }
        return center;
    }

    /** The whole Player vs Bot / Local / Global screen: the board fills the window, everything else floats over it. */
    private JPanel buildOcScreen() {
        ocTop = new OcBar(false);
        ocBottom = new OcBar(true);
        final JPanel mid = new JPanel(null) {
            @Override protected void paintComponent(Graphics g0) {
                if (!isOpaque()) return;                         // a background picture is drawn behind the window instead
                Graphics2D g = (Graphics2D) g0.create();
                OcUi.aa(g);
                int w = getWidth(), h = getHeight();
                g.setPaint(new GradientPaint(0, 0, new Color(0x17181C), w, h, new Color(0x2B2D33)));   // neutral charcoal (no blue, no stripes)
                g.fillRect(0, 0, w, h);
                g.setPaint(new RadialGradientPaint(new Point2D.Float(w / 2f, h / 2f), Math.max(w, h) * 0.75f,
                        new float[] { 0.5f, 1f }, new Color[] { new Color(0, 0, 0, 0), new Color(0, 0, 0, 110) }));
                g.fillRect(0, 0, w, h);
                g.dispose();
            }
            @Override public void doLayout() {
                int w = getWidth(), h = getHeight();
                view.setBounds(0, 0, w, h);                                              // board centred in the whole window
                ocSideP.setBounds(w - 250, 0, 250, h);                                   // sidebar floats over the right edge
                edgeTab.setBounds(ocHist.isVisible() ? w - 250 - 18 : w - 24, (int) (h * 0.46) + 40, 24, 64);
                if (coachCard != null) coachCard.setBounds(24, (int) (h * 84.0 / 582.0) + 40, 310, 190);   // coach card: left side, under the coach's bar
                ocTools.setBounds(12, h - (ocToolN * 52 + (ocToolN - 1) * 10) - 14, 52, ocToolN * 52 + (ocToolN - 1) * 10);  // lower left corner, stacked
                ocTop.setBounds(0, 0, w, h);                                             // the two profile bars overlay the whole area
                ocBottom.setBounds(0, 0, w, h);
            }
        };
        mid.setOpaque(backgroundImage() == null);
        mid.setPreferredSize(new Dimension(900, 640));
        ocMid = mid;
        ocSideP = buildOcSide();
        ocTools = buildOcTools();
        edgeTab = new EdgeTab();
        mid.add(ocTools);                                        // added first = painted on top
        if (coach != null) { coachCard = new CoachCard(); mid.add(coachCard); }   // coach bubble + opening name on the left
        mid.add(edgeTab);
        mid.add(ocTop);
        mid.add(ocBottom);
        mid.add(ocSideP);
        mid.add(view);
        return mid;
    }
    private JPanel ocSideP;
    private int ocToolN = 3;                    // buttons in the lower left stack (menu, flag, + emoji against a bot)

    // =====================================================================
    //  Player vs Bot screen = the OpenChess layout (ported from OpenChess.java, look kept as it was):
    //  glossy buttons, blue + gold player bars, flag / emoji / menu buttons in the lower left corner
    // =====================================================================
    static final class OcUi {
        static final Color NAV_BLUE = new Color(0x3A7BE0), NEW_GREEN = new Color(0x1F8FFF), MIRROR_ORANGE = new Color(0xF0B90B);
        static final int[] GLYPH = { 0, 5, 4, 3, 2, 1, 0 };          // piece type -> unicode offset (K Q R B N P)
        static final Font SYM = pickSymbolFont();

        static Font pickSymbolFont() {
            for (String n : new String[] { "Segoe UI Symbol", "Apple Symbols", "DejaVu Sans", "Arial Unicode MS", "FreeSerif" }) {
                Font f = new Font(n, Font.PLAIN, 40);
                if (f.getFamily().equalsIgnoreCase(n) && f.canDisplay('\u265A') && f.canDisplay('\u2654')) return f;
            }
            return new Font(Font.SANS_SERIF, Font.PLAIN, 40);
        }

        static void aa(Graphics2D g) {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        }

        static Path2D poly(double[]... p) {
            Path2D path = new Path2D.Double();
            path.moveTo(p[0][0], p[0][1]);
            for (int i = 1; i < p.length; i++) path.lineTo(p[i][0], p[i][1]);
            path.closePath();
            return path;
        }

        static boolean isPressed(Component c) {
            return c instanceof AbstractButton && c.isEnabled() && ((AbstractButton) c).getModel().isPressed();
        }

        /** White glyph with a soft drop shadow, drawn on top of a coloured glossy button. */
        static void paintGlyph(Graphics2D g, Component c, Shape s) {
            Stroke round = new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
            g.setStroke(round);
            if (c.isEnabled()) {
                Shape sh = AffineTransform.getTranslateInstance(0, 1.4).createTransformedShape(s);
                g.setColor(new Color(0, 0, 0, 70));
                g.fill(sh);
                g.draw(sh);
            }
            g.setColor(c.isEnabled() ? Color.WHITE : new Color(255, 255, 255, 190));
            g.fill(s);
            g.draw(s);
        }

        static class NavIcon implements Icon {
            final int type;                                       // 0 first, 1 prev, 2 next, 3 last
            NavIcon(int t) { type = t; }
            @Override public int getIconWidth() { return 26; }
            @Override public int getIconHeight() { return 18; }

            static Path2D tri(double tipX, double baseX, double cy, double half) {
                Path2D p = new Path2D.Double();
                p.moveTo(tipX, cy);
                p.lineTo(baseX, cy - half);
                p.lineTo(baseX, cy + half);
                p.closePath();
                return p;
            }

            @Override public void paintIcon(Component c, Graphics g0, int x, int y) {
                Graphics2D g = (Graphics2D) g0.create();
                aa(g);
                g.translate(x, y + (isPressed(c) ? 1 : 0));
                double cy = 9, half = 5.2;
                switch (type) {
                    case 0:  // |<
                        paintGlyph(g, c, new RoundRectangle2D.Double(4, 3.6, 2.8, 10.8, 2, 2));
                        paintGlyph(g, c, tri(9.2, 19, cy, half));
                        break;
                    case 1:  // <
                        paintGlyph(g, c, tri(7, 19, cy, half + 0.6));
                        break;
                    case 2:  // >
                        paintGlyph(g, c, tri(19, 7, cy, half + 0.6));
                        break;
                    default: // >|
                        paintGlyph(g, c, tri(16.8, 7, cy, half));
                        paintGlyph(g, c, new RoundRectangle2D.Double(19.2, 3.6, 2.8, 10.8, 2, 2));
                }
                g.dispose();
            }
        }

        /** Sidebar button icons: 0 = bold plus (new game), 1 = circular arrows (mirror). */
        static class ToolIcon implements Icon {
            final int type;
            ToolIcon(int t) { type = t; }
            @Override public int getIconWidth() { return 20; }
            @Override public int getIconHeight() { return 20; }

            static Shape arrowHead(double px, double py, double deg) {
                double th = Math.toRadians(deg);
                double tx = -Math.sin(th), ty = -Math.cos(th);
                double nx = ty, ny = -tx;
                Path2D p = new Path2D.Double();
                p.moveTo(px + tx * 4.2, py + ty * 4.2);
                p.lineTo(px + nx * 3.6, py + ny * 3.6);
                p.lineTo(px - nx * 3.6, py - ny * 3.6);
                p.closePath();
                return p;
            }

            @Override public void paintIcon(Component c, Graphics g0, int x, int y) {
                Graphics2D g = (Graphics2D) g0.create();
                aa(g);
                g.translate(x, y + (isPressed(c) ? 1 : 0));
                if (type == 0) {
                    Path2D plus = new Path2D.Double();
                    plus.append(new RoundRectangle2D.Double(8, 2.5, 4, 15, 2.5, 2.5), false);
                    plus.append(new RoundRectangle2D.Double(2.5, 8, 15, 4, 2.5, 2.5), false);
                    paintGlyph(g, c, new Area(plus));
                } else {
                    double cx = 10, cy = 10, r = 6.6;
                    Shape a1 = new Arc2D.Double(cx - r, cy - r, 2 * r, 2 * r, 25, 130, Arc2D.OPEN);
                    Shape a2 = new Arc2D.Double(cx - r, cy - r, 2 * r, 2 * r, 205, 130, Arc2D.OPEN);
                    Shape h1 = arrowHead(cx + r * Math.cos(Math.toRadians(155)), cy - r * Math.sin(Math.toRadians(155)), 155);
                    Shape h2 = arrowHead(cx + r * Math.cos(Math.toRadians(335)), cy - r * Math.sin(Math.toRadians(335)), 335);
                    g.setStroke(new BasicStroke(2.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    if (c.isEnabled()) {
                        g.translate(0, 1.4);
                        g.setColor(new Color(0, 0, 0, 70));
                        g.draw(a1); g.draw(a2); g.fill(h1); g.fill(h2);
                        g.translate(0, -1.4);
                    }
                    g.setColor(Color.WHITE);
                    g.draw(a1); g.draw(a2); g.fill(h1); g.fill(h2);
                }
                g.dispose();
            }
        }

        static Color mix(Color a, Color b, double t) {
            return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * t), (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                    (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
        }

        /** Glossy coloured rounded button: gradient body, top sheen, hover glow, moving shine and pressed squash. */
        static class SoftButton extends JButton {
            final Color accent;
            float hv = 0f, sweep = 0f;
            boolean over;
            final javax.swing.Timer anim = new javax.swing.Timer(16, e -> {
                hv += ((over ? 1f : 0f) - hv) * 0.22f;
                if (over) { sweep += 0.035f; if (sweep > 2f) sweep = 0f; }
                if (!over && hv < 0.01f) { hv = 0f; sweep = 0f; ((javax.swing.Timer) e.getSource()).stop(); }
                repaint();
            });
            SoftButton(String text, Icon icon) { this(text, icon, NAV_BLUE); }
            SoftButton(String text, Icon icon, Color accent) {
                super(text, icon);
                this.accent = accent;
                setContentAreaFilled(false);
                setBorderPainted(false);
                setFocusPainted(false);
                setFocusable(false);
                setRolloverEnabled(true);
                setIconTextGap(9);
                setForeground(Color.WHITE);
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                addMouseListener(new MouseAdapter() {
                    @Override public void mouseEntered(MouseEvent e) { if (isEnabled()) { over = true; sweep = 0f; anim.start(); } }
                    @Override public void mouseExited(MouseEvent e) { over = false; anim.start(); }
                });
            }
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                aa(g);
                int w = getWidth(), h = getHeight();
                ButtonModel m = getModel();
                Color top, bot, edge;
                if (!isEnabled())            { top = new Color(0xCDD2DA); bot = new Color(0xB4BAC4); edge = new Color(0xA2A9B5); }
                else if (m.isPressed())      { top = accent.darker(); bot = mix(accent, Color.BLACK, 0.35); edge = mix(accent, Color.BLACK, 0.5); }
                else if (m.isRollover())     { top = mix(accent, Color.WHITE, 0.38); bot = mix(accent, Color.WHITE, 0.08); edge = mix(accent, Color.BLACK, 0.3); }
                else                         { top = mix(accent, Color.WHITE, 0.22); bot = mix(accent, Color.BLACK, 0.18); edge = mix(accent, Color.BLACK, 0.4); }
                boolean pressed = m.isPressed();
                int off = isEnabled() && !pressed ? 1 : 0;
                if (pressed) {                                                          // squash a little when pressed
                    g.translate(w / 2.0, h / 2.0); g.scale(0.97, 0.94); g.translate(-w / 2.0, -h / 2.0);
                }
                if (hv > 0.01f) {                                                       // outer glow on hover
                    for (int i = 3; i >= 1; i--) {
                        g.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), (int) (38 * hv / i)));
                        g.setStroke(new BasicStroke(i * 2.2f));
                        g.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, h - 2.5f, 16, 16));
                    }
                }
                if (off == 1) {                                                         // soft drop shadow under the button
                    g.setColor(new Color(0, 0, 0, 45));
                    g.fill(new RoundRectangle2D.Float(0.5f, 2.5f, w - 1, h - 2, 16, 16));
                }
                Shape r = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, h - 2.5f, 16, 16);
                g.setPaint(new GradientPaint(0, 0, top, 0, h, bot));
                g.fill(r);
                Shape old = g.getClip();                                                // glossy sheen on the upper half
                g.clip(r);
                g.setPaint(new GradientPaint(0, 0, new Color(255, 255, 255, isEnabled() ? 120 : 70), 0, h * 0.55f, new Color(255, 255, 255, 8)));
                g.fill(new Rectangle2D.Float(0, 0, w, h * 0.55f));
                if (hv > 0.01f && sweep < 1f) {                                         // shine band sweeping across
                    double sx = -0.3 * w + sweep * 1.6 * w;
                    Path2D band = new Path2D.Double();
                    band.moveTo(sx, 0); band.lineTo(sx + w * 0.18, 0); band.lineTo(sx + w * 0.18 - h * 0.5, h); band.lineTo(sx - h * 0.5, h);
                    band.closePath();
                    g.setColor(new Color(255, 255, 255, (int) (95 * hv)));
                    g.fill(band);
                }
                g.setClip(old);
                g.setColor(edge);
                g.setStroke(new BasicStroke(1f));
                g.draw(r);
                g.dispose();
                super.paintComponent(g0);
            }
        }

        /** Label whose text has a dark outline, so it stays readable on top of the background picture. */
        static class ShadowLabel extends JLabel {
            boolean outline = true, soft = false;
            @Override protected void paintComponent(Graphics g0) {
                String t = getText();
                if (t == null || t.isEmpty()) return;
                Graphics2D g = (Graphics2D) g0.create();
                aa(g);
                g.setFont(getFont());
                FontMetrics fm = g.getFontMetrics();
                Insets in = getInsets();
                int x = in.left, y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                if (outline) {
                    g.setColor(new Color(0, 0, 0, 190));
                    for (int[] d : new int[][] { { -2, 0 }, { 2, 0 }, { 0, -2 }, { 0, 2 }, { -1, -1 }, { 1, 1 }, { -1, 1 }, { 1, -1 }, { 1, 2 } })
                        g.drawString(t, x + d[0], y + d[1]);
                }
                if (soft) {
                    g.setColor(new Color(0, 0, 30, 150));
                    g.drawString(t, x + 1, y + 2);
                }
                g.setColor(getForeground());
                g.drawString(t, x, y);
                g.dispose();
            }
        }

        /** Dark rounded square button with a white icon: 0 = emoji face, 1 = flag (resign). Glows, pops and the flag waves on hover. */
        static class IconButton extends JButton {
            final int type;
            float hv = 0f;
            boolean over;
            final javax.swing.Timer anim = new javax.swing.Timer(16, e -> {
                hv += ((over ? 1f : 0f) - hv) * 0.22f;
                if (!over && hv < 0.01f) { hv = 0f; ((javax.swing.Timer) e.getSource()).stop(); }
                repaint();
            });
            IconButton(int type, String tip) {
                this.type = type;
                setToolTipText(tip);
                setPreferredSize(new Dimension(52, 52));
                setContentAreaFilled(false);
                setBorderPainted(false);
                setFocusPainted(false);
                setFocusable(false);
                setRolloverEnabled(true);
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                addMouseListener(new MouseAdapter() {
                    @Override public void mouseEntered(MouseEvent e) { over = true; anim.start(); }
                    @Override public void mouseExited(MouseEvent e) { over = false; anim.start(); }
                });
            }
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                aa(g);
                int w = getWidth(), h = getHeight();
                ButtonModel m = getModel();
                g.setColor(m.isPressed() ? new Color(0, 0, 0, 235) : m.isRollover() ? new Color(70, 76, 100, 230) : new Color(10, 12, 24, 190));
                g.fill(new RoundRectangle2D.Float(0, 0, w, h, 16, 16));
                g.setColor(new Color(255, 255, 255, 50));
                g.setStroke(new BasicStroke(1f));
                g.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, h - 1, 16, 16));
                if (hv > 0.01f) {                                         // glow ring
                    g.setColor(new Color(120, 170, 255, (int) (120 * hv)));
                    g.setStroke(new BasicStroke(3f));
                    g.draw(new RoundRectangle2D.Float(1.5f, 1.5f, w - 3, h - 3, 16, 16));
                }
                g.translate(w / 2.0, h / 2.0);                            // icon pops up, the flag waves
                if (type == 1) g.rotate(Math.sin(System.currentTimeMillis() / 90.0) * 0.14 * hv);
                g.scale(1 + 0.2 * hv, 1 + 0.2 * hv);
                g.translate(-w / 2.0, -h / 2.0);
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                double cx = w / 2.0, cy = h / 2.0;
                if (type == 0) {
                    g.draw(new Ellipse2D.Double(cx - 11, cy - 11, 22, 22));
                    g.fill(new Ellipse2D.Double(cx - 5.5, cy - 5, 3, 3.5));
                    g.fill(new Ellipse2D.Double(cx + 2.5, cy - 5, 3, 3.5));
                    g.draw(new Arc2D.Double(cx - 6, cy - 4, 12, 10, 200, 140, Arc2D.OPEN));
                } else if (type == 2) {
                    for (int i = 0; i < 3; i++) {
                        double ly = cy - 8 + i * 8;
                        g.fill(new Ellipse2D.Double(cx - 11, ly - 1.6, 3.2, 3.2));
                        g.draw(new Line2D.Double(cx - 5, ly, cx + 11, ly));
                    }
                } else {
                    double x = cx - 8, y = cy - 11;
                    g.draw(new Line2D.Double(x, y, x, y + 22));
                    Path2D f = new Path2D.Double();
                    f.moveTo(x, y + 1);
                    f.curveTo(x + 6, y - 2, x + 10, y + 5, x + 17, y + 2);
                    f.lineTo(x + 17, y + 12);
                    f.curveTo(x + 10, y + 15, x + 6, y + 8, x, y + 11);
                    f.closePath();
                    g.fill(f);
                }
                g.dispose();
            }
        }

    }
}