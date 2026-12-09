import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.font.TextLayout;
import java.awt.geom.*;
import java.util.function.Consumer;
import java.util.prefs.Preferences;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.PlainDocument;

/**
 * ROYAL GAMBIT - main menu (Java Swing, no extra libraries, no board).
 * Keep this file in the same folder as RoyalGambit.java (it reuses its colors and fonts)
 * and Sfx.java (button click sound effects).
 * Run in VS Code:  javac RoyalGambit.java Sfx.java Page.java && java Page
 *
 * Menu:
 *   PLAYER VS BOT     -> choose a bot (name + avatar) and a difficulty (Easy / Medium / Hard / Extreme)
 *   PLAYER VS PLAYER  -> Local Player (same device) or Global Player (online matchmaking)
 *   LEARN             -> Play a Coach (live coach comments), Learn Chess (lessons) or Chess Puzzle
 *                        (10 stage challenges, unlocked one by one, stars saved on this computer)
 *
 * Top-right navigation:
 *   MENU (drop-down, opens below on the right) -> Profile, Stats, Achievements, Settings
 */
@SuppressWarnings({"serial", "this-escape"})
public class Page extends JFrame {
    private static final long serialVersionUID = 1L;

    static {   // dark tooltips with a gold frame, readable on every dialog
        UIManager.put("ToolTip.background", new Color(0x0E1A3F));
        UIManager.put("ToolTip.foreground", new Color(0xFFF8E6));
        UIManager.put("ToolTip.font", new Font(Font.DIALOG, Font.PLAIN, 13));
        UIManager.put("ToolTip.border", BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(RoyalGambit.GOLD, 1), new EmptyBorder(4, 9, 4, 9)));
    }

    public static final Color BG_DARK    = RoyalGambit.BG_DARK;
    public static final Color BG_LIGHT   = RoyalGambit.BG_LIGHT;
    public static final Color GOLD       = RoyalGambit.GOLD;
    public static final Color GOLD_LIGHT = RoyalGambit.GOLD_LIGHT;
    public static final Color CREAM      = RoyalGambit.CREAM;
    // Brighter than RoyalGambit.MUTED so secondary text stays readable on the dark picture background
    public static final Color MUTED      = new Color(0xE6E0CC);

    // Dark text colours used on the light-blue dialogs (Player vs Bot, Player vs Player, Chess Puzzle)
    public static final Color INK        = new Color(0x0B2545);   // main text
    static final Color INK_SOFT   = new Color(0x1F3F66);   // secondary text
    public static final Color BLUE_EDGE  = new Color(0x1B4F8F);   // borders

    // =====================================================================
    //  Data: difficulties, bots, puzzle stages
    // =====================================================================
    public static final String[] DIFFICULTIES = { "Easy", "Medium", "Hard", "Extreme" };
    static final String[] DIFF_DESC = {
        "Relaxed play. The bot makes plenty of mistakes.",
        "A fair fight. The bot plays solid, sensible moves.",
        "Tough opponent. The bot rarely misses tactics.",
        "No mercy. The bot calculates deeply and punishes errors."
    };
    static String level = DIFFICULTIES[0];   // chosen bot difficulty

    // ==== BOTS-BEGIN
    public static class Bot {
        // look flags (combine with |)
        static final int GLASSES = 1, BEARD = 2, TIE = 4, BADGE = 8, EMBLEM = 16, STRIPES = 32, CROWN = 64;
        // lapel pin (chess piece), stored in bits 8-10 of extras
        static final int PAWN = 1 << 8, ROOK = 2 << 8, KNIGHT = 3 << 8, BISHOP = 4 << 8, QUEEN = 5 << 8, KING = 6 << 8;

        public final String name, tagline;
        final Color bg, skin, hair, outfit, trim;
        final int hairStyle;   // 0 short crop, 1 side-swept quiff, 2 wavy, 3 curly, 4 spiky, 5 long bob
        final int extras;      // flags above + optional lapel pin

        /** outfit = blazer colour, trim = tie / accent colour. */
        Bot(String name, String tagline, int bg, int skin, int hair, int outfit, int trim, int hairStyle, int extras) {
            this.name = name; this.tagline = tagline;
            this.bg = new Color(bg); this.skin = new Color(skin);
            this.hair = new Color(hair); this.outfit = new Color(outfit); this.trim = new Color(trim);
            this.hairStyle = hairStyle; this.extras = extras;
        }

        /** Short form used by the coaches: style 0 short hair, 1 long hair, 3 crown, 4 wise master (glasses, beard, tie). */
        public Bot(String name, String tagline, int bg, int skin, int hair, int outfit, int style) {
            this(name, tagline, bg, skin, hair, outfit, 0xD9B44A,
                 style == 1 ? 5 : 0,
                 style == 4 ? (GLASSES | BEARD | TIE | KING) : style == 3 ? CROWN : 0);
        }
    }

    /** The 8 bots: a portrait in a blazer with a small gold chess-piece pin on the lapel. */
    public static final Bot[] BOTS = {
        new Bot("Pawny",              "Fresh recruit, still learning", 0xB4472F, 0x8A5A3C, 0x16161A, 0x23324F, 0xE3BE4A, 0, Bot.TIE | Bot.PAWN),
        new Bot("Sir Galahad",        "Charges in with the knights",   0x2C6FA8, 0xF3CDAA, 0xB5382F, 0x8B2E3A, 0xE3BE4A, 1, Bot.KNIGHT),
        new Bot("Rook Rolland",       "Solid as a castle wall",        0x2A5F9E, 0xD2996F, 0x17171E, 0x3B3F4A, 0xB8303A, 2, Bot.TIE | Bot.ROOK),
        new Bot("Blitz Bruno",        "Lightning-fast moves",          0x1B2A5E, 0xF3CDAA, 0xC9472F, 0xC9892E, 0xE3BE4A, 0, Bot.KNIGHT),
        new Bot("Bishop Marcus",      "Strikes from the diagonals",    0x3D2A5E, 0x74462B, 0x0E0E12, 0x2E6B5A, 0xE3BE4A, 3, Bot.TIE | Bot.BISHOP),
        new Bot("Professor Zugzwang", "Endgame specialist",            0x2F8F57, 0xF3CDAA, 0xC4552E, 0x1B2A5E, 0xE3BE4A, 4, Bot.GLASSES | Bot.TIE | Bot.PAWN),
        new Bot("King Aurelio",       "Calm, patient, strategic",      0xC98420, 0xC48660, 0x1A1A22, 0x2D3F66, 0xB8303A, 0, Bot.BEARD | Bot.TIE | Bot.KING),
        new Bot("Queen Vera",         "Fierce and relentless",         0x2C6FA8, 0xF3CDAA, 0xC8344F, 0x6D1F3A, 0xE3BE4A, 5, Bot.QUEEN),
    };
    // ==== BOTS-END
    static Bot bot = BOTS[0];                // chosen opponent

    /** Index in BOTS whose avatar the coach uses (6 = King Aurelio). Change this number to use another bot's face. */
    static final int COACH_AVATAR_FROM = 6;

    /** Coaches for LEARN > PLAY A COACH. level 0-3 = bot strength (Easy, Medium, Hard, Extreme). */
    public static class Coach {
        public final String name, intro;
        public final int rating, level;
        public final Bot look;
        Coach(String name, int rating, int level, String blurb, String intro,
              int bg, int skin, int hair, int outfit, int style) {
            this.name = name; this.rating = rating; this.level = level; this.intro = intro;
            // Wise Chess Master uses the same man avatar as King Aurelio in PLAYER VS BOT (BOTS[6]).
            Bot m = BOTS[COACH_AVATAR_FROM];
            this.look = new Bot(name, rating + " - " + blurb,
                    m.bg.getRGB() & 0xFFFFFF, m.skin.getRGB() & 0xFFFFFF, m.hair.getRGB() & 0xFFFFFF,
                    m.outfit.getRGB() & 0xFFFFFF, m.trim.getRGB() & 0xFFFFFF, m.hairStyle, m.extras);
        }
    }

    /** One coach, Wise Chess Master, at four levels. Each entry is the same coach at a different strength (level 0-3, rating = Elo). */
    static final String[] COACH_LEVEL_NAMES = { "Casual", "Balanced", "Challenging", "Master" };
    static final Coach[] COACHES = {
        new Coach("Wise Chess Master", 400, 0, "An easier game so you can focus on learning.",
                  "Welcome, I'm the Wise Chess Master. We'll take it easy. You play White, so make the first move whenever you're ready.",
                  0x2B2F4F, 0xD9A066, 0xC9C9C9, 0x14172E, 4),
        new Coach("Wise Chess Master", 800, 1, "An even match to play while you learn.",
                  "Welcome, I'm the Wise Chess Master. Let's develop our pieces and keep our kings safe. Your move!",
                  0x2B2F4F, 0xD9A066, 0xC9C9C9, 0x14172E, 4),
        new Coach("Wise Chess Master", 1200, 2, "A hard game that pushes you to compete and learn.",
                  "Welcome, I'm the Wise Chess Master. Watch for forks and pins, I won't go easy on you. You're White, go ahead!",
                  0x2B2F4F, 0xD9A066, 0xC9C9C9, 0x14172E, 4),
        new Coach("Wise Chess Master", 1600, 3, "The full strength of the Wise Chess Master.",
                  "Welcome, I'm the Wise Chess Master. Think about structure; every pawn move counts. Your move.",
                  0x2B2F4F, 0xD9A066, 0xC9C9C9, 0x14172E, 4),
    };
    static String coachLevelName(Coach c) {
        for (int i = 0; i < COACHES.length; i++) if (COACHES[i] == c) return COACH_LEVEL_NAMES[i];
        return COACH_LEVEL_NAMES[0];
    }
    static Coach coachSel = COACHES[0];       // chosen coach level

    public static class Stage {
        public final String title, goal, hint;
        Stage(String title, String goal, String hint) { this.title = title; this.goal = goal; this.hint = hint; }
    }

    public static final Stage[] STAGES = {
        new Stage("The First Strike",     "Checkmate in 1 move.",                       "Look for a queen move that leaves the king no escape."),
        new Stage("Back-Rank Blunder",    "Checkmate the king on the back rank.",       "The king is trapped behind its own pawns."),
        new Stage("Knight's Fork",        "Win a queen with a knight fork.",            "One knight jump can attack two pieces at once."),
        new Stage("Pinned Down",          "Win material by exploiting a pin.",          "A pinned piece cannot move without losing something bigger."),
        new Stage("Skewer",               "Win a rook with a skewer.",                  "Attack the valuable piece first so it has to move away."),
        new Stage("Double Trouble",       "Checkmate in 2 moves.",                      "Start with a forcing check or a quiet killer move."),
        new Stage("Deflection",           "Lure the defender away, then checkmate.", "Whatever guards the key square can be chased off."),
        new Stage("Sacrifice for Glory",  "Sacrifice a piece to force checkmate.",      "Give up material now to open the king's defences."),
        new Stage("Endgame Master",       "Promote a pawn and win the endgame.",        "Use your king to escort the pawn."),
        new Stage("Royal Finale",         "Checkmate in 3 moves.",                      "Calculate every check and every reply."),
    };

    // Puzzle progress (0-3 stars per stage), saved on this computer
    static final Preferences PREFS = Preferences.userNodeForPackage(Page.class);

    // ---------- Guest mode: nothing is written to disk; data lives in memory until the app closes ----------
    static boolean guest = false;
    static final java.util.Map<String, String> GUEST_DATA = new java.util.HashMap<>();

    public static int getI(String k, int d) {
        if (!guest) return UserData.active() && UserData.handles(k) ? UserData.getI(k, d) : PREFS.getInt(k, d);   // stats + puzzle stars: MySQL
        String v = GUEST_DATA.get(k);
        try { return v == null ? d : Integer.parseInt(v); } catch (NumberFormatException e) { return d; }
    }
    public static void putI(String k, int v) {
        if (guest) GUEST_DATA.put(k, String.valueOf(v));
        else if (UserData.active() && UserData.handles(k)) UserData.putI(k, v);
        else PREFS.putInt(k, v);
    }
    static String getS(String k, String d) {
        if (guest) return GUEST_DATA.getOrDefault(k, d);
        return UserData.active() && UserData.handles(k) ? UserData.getS(k, d) : PREFS.get(k, d);
    }
    static void putS(String k, String v) {
        if (guest) GUEST_DATA.put(k, v);
        else if (UserData.active() && UserData.handles(k)) UserData.putS(k, v);
        else PREFS.put(k, v);
    }

    /** Reloads puzzle stars: empty for a guest, the saved ones for a registered account. */
    static void loadStars() {
        for (int i = 0; i < stars.length; i++) stars[i] = guest ? 0 : getI("puzzle.stars." + i, 0);
    }
    public static final int[] stars = new int[STAGES.length];
    static {
        for (int i = 0; i < stars.length; i++) stars[i] = getI("puzzle.stars." + i, 0);
    }
    public static boolean unlocked(int i) { return i == 0 || stars[i - 1] > 0; }
    public static int completedCount() { int n = 0; for (int s : stars) if (s > 0) n++; return n; }
    public static void completePuzzle(int i, int s) {
        stars[i] = Math.max(stars[i], s);
        System.out.println("[Page] completePuzzle stage=" + i + " stars=" + stars[i]
                + " guest=" + guest + " savingToMySQL=" + UserData.active());
        putI("puzzle.stars." + i, stars[i]);
        syncAchievements();
    }
    static void resetPuzzles() {
        for (int i = 0; i < stars.length; i++) stars[i] = 0;
        if (!guest && UserData.active()) UserData.resetPuzzles();     // MySQL puzzle_progress: stages 1..10 back to 0 stars
        else for (int i = 0; i < stars.length; i++) putI("puzzle.stars." + i, 0);
        syncAchievements();
    }

    // =====================================================================
    //  Menu data: avatar, stats, achievements, settings (saved on this computer)
    // =====================================================================
    // Fixed court colours (the theme chooser was removed)
    static final Color THEME_DARK  = BG_DARK;
    static final Color THEME_LIGHT = BG_LIGHT;

    // Player nickname: editable in Profile, saved on this computer, shown on the top-right button
    static final int MAX_NAME = 16;
    // Saved per login username, so every account on this computer keeps its own name
    static String nameKey(String login) {
        try {
            byte[] h = java.security.MessageDigest.getInstance("SHA-256").digest(
                    (login == null ? "" : login.trim()).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder("profile.name.");
            for (int i = 0; i < 8; i++) sb.append(String.format("%02x", h[i]));
            return sb.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            return "profile.name";
        }
    }
    static String nickname(String login, String fallback) {
        String saved = getS(nameKey(login), "").trim();
        if (!guest && UserData.active()) {
            String db = UserData.nickname();
            if (!db.isEmpty()) return db;                          // MySQL (phpMyAdmin) is the source of truth
            if (!saved.isEmpty()) UserData.saveNicknameFor(login, saved);   // first time: copy the name saved on this computer to MySQL
        }
        return saved.isEmpty() ? fallback : saved;
    }

    public static int avatarIndex() { return Math.max(0, Math.min(BOTS.length - 1, getI("profile.avatar", 0))); }

    static final String[] LANGUAGES = Lang.NAMES;   // 20 languages, see Lang.java

    static int stat(String k) { return getI("stats." + k, 0); }
    static void bump(String k) { putI("stats." + k, stat(k) + 1); }
    static int totalStars() { int n = 0; for (int s : stars) n += s; return n; }

    /**
     * Call this from your game screens when a match ends so Stats and Achievements update.
     * mode: "bot" or "local"      result: "win", "loss" or "draw"
     */
    public static void recordGame(String mode, String result) {
        bump("games");
        bump(result);
        bump(mode);
        System.out.println("[Page] recordGame mode=" + mode + " result=" + result
                + " guest=" + guest + " savingToMySQL=" + UserData.active());
        if (!guest && UserData.active()) UserData.saveStats();
        syncAchievements();
    }

    /** Coach taglines look like "400 - An easier game...": keep the Elo number, translate the sentence. */
    static String trTag(String t) {
        int i = t.indexOf(" - ");
        if (i > 0 && t.substring(0, i).matches("\\d+")) return t.substring(0, i) + " - " + Lang.tr(t.substring(i + 3));
        return Lang.tr(t);
    }

    static String rankTitle() {
        int w = stat("win");
        if (w < 3) return "Pawn";
        if (w < 10) return "Knight";
        if (w < 25) return "Bishop";
        if (w < 50) return "Rook";
        if (w < 100) return "Queen";
        return "King";
    }

    static final String[] ACH_NAME = {
        "First Game", "Winner", "Veteran", "Social Player",
        "First Strike", "Puzzle Apprentice", "Puzzle Master", "Star Collector", "Perfectionist"
    };
    static final String[] ACH_DESC = {
        "Finish your first game.",
        "Win a game.",
        "Win 10 games.",
        "Play 5 games against other players.",
        "Solve the first chess puzzle.",
        "Complete 5 puzzle stages.",
        "Complete all 10 puzzle stages.",
        "Collect 15 puzzle stars.",
        "Earn 3 stars on every puzzle stage."
    };
    /** {current, target} for every achievement, in the same order as ACH_NAME. */
    static int[][] achProgress() {
        int[][] r = new int[ACH_NAME.length][2];
        int[] cur = {
            stat("games"), stat("win"), stat("win"), stat("local"),
            stars[0] > 0 ? 1 : 0, completedCount(), completedCount(), totalStars(), totalStars()
        };
        int[] tgt = { 1, 1, 10, 5, 1, 5, STAGES.length, 15, STAGES.length * 3 };
        for (int i = 0; i < r.length; i++) {
            r[i][0] = Math.min(cur[i], tgt[i]); r[i][1] = tgt[i];
            if (dbUnlocked(i)) r[i][0] = tgt[i];     // earned once = full bar, even after a puzzle reset
        }
        return r;
    }

    /** true if the logged-in account has this achievement unlocked in MySQL (achievements are permanent). */
    static boolean dbUnlocked(int i) { return !guest && UserData.active() && UserData.achievementUnlocked(i); }

    static boolean[] achievements() {
        boolean[] live = liveAchievements();
        for (int i = 0; i < live.length; i++) if (dbUnlocked(i)) live[i] = true;
        return live;
    }

    /** Achievements reached by the current stats and stars (a puzzle reset lowers these). */
    private static boolean[] liveAchievements() {
        return new boolean[] {
            stat("games") >= 1,
            stat("win") >= 1,
            stat("win") >= 10,
            stat("local") >= 5,
            stars[0] > 0,
            completedCount() >= 5,
            completedCount() >= STAGES.length,
            totalStars() >= 15,
            totalStars() >= STAGES.length * 3
        };
    }

    /** Saves achievement progress and unlock times to MySQL (user_achievements). Does nothing for guests. */
    static void syncAchievements() {
        if (guest || !UserData.active()) return;
        int[][] pr = achProgress();
        int[] cur = new int[pr.length], tgt = new int[pr.length];
        for (int i = 0; i < pr.length; i++) { cur[i] = pr[i][0]; tgt[i] = pr[i][1]; }
        UserData.saveAchievements(cur, tgt);
    }

    // =====================================================================
    //  Hooks - plug your real game screens in here
    // =====================================================================
    /**
     * Hides the Royal Gambit menu window while a game / tutorial window is open, and shows it again
     * once every window that was opened by open.run() has been closed.
     * Works for modal windows (open.run() blocks) and for windows that open and return right away.
     */
    static void hideMenuWhile(Component parent, Runnable open) {
        final Window w = parent instanceof Window ? (Window) parent : SwingUtilities.getWindowAncestor(parent);
        if (!(w instanceof Page)) { open.run(); return; }
        final java.util.Set<Window> before = new java.util.HashSet<>(java.util.Arrays.asList(Window.getWindows()));
        final java.util.Set<Window> watched = new java.util.HashSet<>();
        final Runnable[] check = new Runnable[1];
        check[0] = () -> {
            boolean anyOpen = false;
            for (Window x : Window.getWindows()) {
                if (x == w || before.contains(x) || !x.isShowing()) continue;
                if (!(x instanceof Frame) && !(x instanceof Dialog)) continue;   // ignore tooltips / popups
                anyOpen = true;
                if (watched.add(x)) {
                    x.addWindowListener(new WindowAdapter() {
                        @Override public void windowClosed(WindowEvent e) { SwingUtilities.invokeLater(check[0]); }
                    });
                    x.addComponentListener(new ComponentAdapter() {
                        @Override public void componentHidden(ComponentEvent e) { SwingUtilities.invokeLater(check[0]); }
                    });
                }
            }
            if (!anyOpen) { w.setVisible(true); w.toFront(); }
        };
        w.setVisible(false);
        try {
            open.run();
        } catch (RuntimeException ex) {
            w.setVisible(true);
            throw ex;
        }
        // small delay: a modal dialog (e.g. the first-time tutorial) may open the real game window right after it closes
        javax.swing.Timer t = new javax.swing.Timer(350, e -> check[0].run());
        t.setRepeats(false);
        t.start();
    }

    /** Called when the player presses START in the bot picker. */
    static void startBotGame(Component parent, String player, Bot b, String difficulty) {
        withLoading(parent, "PLAYER VS BOT  -  " + b.name + "  (" + difficulty + ")", "Waking " + b.name + "...",
            () -> hideMenuWhile(parent, () -> GameBoard.playBot(parent, player, b, difficulty)));
    }
    /** Local match: two people on the same device. */
    static void startLocalGame(Component parent, String white, String black) {
        withLoading(parent, "PLAYER VS PLAYER  -  " + white + " vs " + black, "Seating the players...",
            () -> hideMenuWhile(parent, () -> GameBoard.playLocal(parent, white, black)));
    }
    /** Global match: replace the simulated search in searchGlobal() with your real matchmaking. */
    static void startGlobalGame(Component parent, String player, String opponent) {
        withLoading(parent, "PLAYER VS PLAYER  -  " + player + " vs " + opponent, "Seating your opponent...",
            () -> hideMenuWhile(parent, () -> GameBoard.playGlobal(parent, player, opponent)));
    }
    /** Called when a puzzle stage starts: opens the playable PuzzleBoard. */
    public static void onStartPuzzle(Component parent, int stage) {
        hideMenuWhile(parent, () -> PuzzleBoard.open(parent, stage));   // playable board; calls completePuzzle(stage, stars) when solved
    }
    /** Called when the player presses START in the coach picker (LEARN > PLAY A COACH). */
    static void startCoachGame(Component parent, String player, Coach c) {
        hideMenuWhile(parent, () -> GameBoard.playCoach(parent, player, c));
    }
    static void onSettings(Component parent) {
        showSettings(parent);
    }
    public static void info(Component parent, String text) {
        JOptionPane.showMessageDialog(parent, text, "Royal Gambit", JOptionPane.INFORMATION_MESSAGE);
    }

    // ---- start hooks: every game now plays the loading screen first ----
    static boolean loadingActive = false;

    /** Plays the loading screen over the menu window, then runs "then" (which opens the board).
     *  The loader fades away only after the board is open, so the transition is seamless. */
    static void withLoading(Component parent, String subtitle, String waking, Runnable then) {
        if (loadingActive) return;                       // a loader is already playing (double click on START)
        Window w = parent instanceof Window ? (Window) parent : SwingUtilities.getWindowAncestor(parent);
        loadingActive = true;
        final LoadingScreen ls = new LoadingScreen(w, subtitle, waking);
        ls.onDone = () -> {
            loadingActive = false;
            SwingUtilities.invokeLater(ls::fadeOut);     // runs once the board window exists (also when the board is modal)
            then.run();
        };
        ls.setVisible(true);
        ls.start();
    }

    /** Decodes loadinggame.jpg in the background right after login, so START has no hitch. */
    static void preloadLoadingArt() {
        Thread t = new Thread(() -> java.util.Objects.isNull(LoadingScreen.IMG));   // touching IMG triggers the decode
        t.setDaemon(true);
        t.start();
    }

    // =====================================================================
    //  Loading screen: plays before a Player vs Bot / Player vs Player board opens
    //  Put "loadinggame.jpg" in the same folder as the .java files (like background1.png).
    // =====================================================================
    static class LoadingScreen extends JWindow {
        private static final long serialVersionUID = 1L;
        static final int DURATION_MS = 5500;     // gold bar goes 0% -> 100% in this time
        static final int HOLD_MS = 350;          // short pause on 100% before the fade
        static final int FADE_IN_MS = 350, FADE_OUT_MS = 550;

        static final java.awt.image.BufferedImage IMG = loadImage();

        static java.awt.image.BufferedImage loadImage() {
            // Collect every loading-screen image we can find and use the NEWEST one,
            // so a fresh LoadingGame.png always beats an old copy sitting in another folder.
            String[] names = { "LoadingGame.png", "loadinggame.png", "LoadingGame.jpg", "loadinggame.jpg", "loadinggame.jpeg" };
            String[] dirs  = { "", "src/", "assets/", "bin/" };
            try {
                java.io.File best = null;
                for (String n : names)
                    for (String d : dirs) {
                        java.io.File f = new java.io.File(d + n);
                        if (f.isFile() && (best == null || f.lastModified() > best.lastModified())) best = f;
                    }
                if (best != null) {
                    System.out.println("[LoadingScreen] using image: " + best.getAbsolutePath());
                    return javax.imageio.ImageIO.read(best);
                }
                for (String n : names) {
                    java.net.URL u = Page.class.getResource("/" + n);
                    if (u != null) {
                        System.out.println("[LoadingScreen] using classpath image: " + u);
                        return javax.imageio.ImageIO.read(u);
                    }
                }
                System.out.println("[LoadingScreen] NO loading image found - using the dark gradient");
            } catch (Exception e) { /* fall back to the dark gradient */ }
            return null;
        }

        static final String[] TIPS = {
            "Plan ahead. A better move always wins.", "Control the center of the board.",
            "Develop your knights and bishops early.", "Keep your king safe - castle early.",
            "Check every capture before you move."
        };

        static final String[] STATUS = {
            "Prepare your strategies...", "Gathering the pieces...", "Waking the bots...",
            "Polishing the crown...", "Ready to play!"
        };

        final Canvas canvas = new Canvas();
        final javax.swing.Timer timer;
        Runnable onDone;                         // called once, when the bar is full
        long startNs;
        boolean finished;
        boolean canFade = true;

        final String[] status;

        /** owner = the menu window (the loader covers the whole screen); subtitle = e.g. "PLAYER VS BOT - Pawny (Easy)";
         *  waking = the third status message ("Waking Pawny..."). */
        LoadingScreen(Window owner, String subtitle, String waking) {
            status = new String[] { STATUS[0], STATUS[1], waking, STATUS[3], STATUS[4] };
            canvas.subtitle = subtitle;
            canvas.status = status;
            setContentPane(canvas);
            // full screen: cover the whole monitor the menu is on (taskbar included)
            GraphicsConfiguration gc = owner != null && owner.isShowing() ? owner.getGraphicsConfiguration() : null;
            Rectangle scr = gc != null ? gc.getBounds()
                    : GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDefaultConfiguration().getBounds();
            setBounds(scr);
            setAlwaysOnTop(true);
            setOpacity0(0f);
            timer = new javax.swing.Timer(16, e -> tick());
        }

        void setOpacity0(float f) {
            if (!canFade) return;
            try { setOpacity(Math.max(0f, Math.min(1f, f))); } catch (Exception ex) { canFade = false; }
        }

        void start() {
            startNs = System.nanoTime();
            timer.start();
        }

        /** Smooth ease with small natural slowdowns so the bar does not look robotic. */
        static float ease(float t) {
            float s = 0.5f - 0.5f * (float) Math.cos(Math.PI * t);
            return 0.35f * t + 0.65f * s;
        }

        void tick() {
            long ms = (System.nanoTime() - startNs) / 1_000_000L;
            canvas.time = ms / 1000.0;
            canvas.progress = ease(Math.min(1f, ms / (float) DURATION_MS));
            setOpacity0(ms / (float) FADE_IN_MS);
            canvas.repaint();
            if (!finished && ms >= DURATION_MS + HOLD_MS) {
                finished = true;
                timer.stop();
                if (onDone != null) onDone.run();
            }
        }

        /** Fades this window away (the board is already open underneath), then closes it. */
        void fadeOut() {
            if (!canFade) { dispose(); return; }
            final long t0 = System.nanoTime();
            final javax.swing.Timer t = new javax.swing.Timer(16, null);
            t.addActionListener(e -> {
                float k = (System.nanoTime() - t0) / 1_000_000f / FADE_OUT_MS;
                if (k >= 1f) { t.stop(); dispose(); return; }
                setOpacity0(1f - k * k * (3f - 2f * k));     // smoothstep
            });
            t.start();
        }

        static Path2D.Double crownShape(double cx, double yb, double ch) {
            double cw = ch * 1.5, top = yb - ch;
            Path2D.Double cr = new Path2D.Double();
            cr.moveTo(cx - cw / 2, yb);
            cr.lineTo(cx - cw / 2, yb - ch * 0.62);
            cr.lineTo(cx - cw * 0.25, yb - ch * 0.30);
            cr.lineTo(cx, top);
            cr.lineTo(cx + cw * 0.25, yb - ch * 0.30);
            cr.lineTo(cx + cw / 2, yb - ch * 0.62);
            cr.lineTo(cx + cw / 2, yb);
            cr.closePath();
            return cr;
        }

        static class Canvas extends JComponent {
            private static final long serialVersionUID = 1L;
            volatile double time;        // seconds since the loader started
            volatile float progress;     // 0..1
            String subtitle = "";
            String[] status = STATUS;
            private java.awt.image.BufferedImage cache;
            private int cw, chh;

            Canvas() { setOpaque(true); }

            private java.awt.image.BufferedImage scaled(int w, int h) {
                if (cache != null && cw == w && chh == h) return cache;
                java.awt.image.BufferedImage out = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_RGB);
                Graphics2D g = out.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                double k = Math.max((double) w / IMG.getWidth(), (double) h / IMG.getHeight());   // "cover"
                int iw = (int) Math.round(IMG.getWidth() * k), ih = (int) Math.round(IMG.getHeight() * k);
                g.drawImage(IMG, (w - iw) / 2, (h - ih) / 2, iw, ih, null);
                g.dispose();
                cache = out; cw = w; chh = h;
                return out;
            }

            static final Color EDGE = new Color(0x0A1240);

            /** One title word in small caps (big first letter), centered on cx; returns its width. */
            private static double capsLine(Graphics2D g, String word, double cx, double base, int size, Color[] cols) {
                String fam = elegantFamily(word);
                Font big = new Font(fam, Font.BOLD, size);
                Font small = new Font(fam, Font.BOLD, Math.round(size * 0.78f));
                FontMetrics fb = g.getFontMetrics(big), fs = g.getFontMetrics(small);
                double track = size * 0.05;                         // gentle letter-spacing
                double total = fb.charWidth(word.charAt(0)) + track;
                for (int k = 1; k < word.length(); k++) total += fs.charWidth(word.charAt(k)) + track;
                total -= track;
                double x0 = cx - total / 2, capH = size * 0.70;
                Paint fill = new LinearGradientPaint(0, (float) (base - capH), 0, (float) base,
                        new float[] { 0f, 0.5f, 1f }, cols);
                float edge = Math.max(1.1f, size / 42f);
                for (int pass = 0; pass < 4; pass++) {
                    double px = x0;
                    for (int k = 0; k < word.length(); k++) {
                        Font f = k == 0 ? big : small;
                        FontMetrics m = k == 0 ? fb : fs;
                        Shape o = new TextLayout(String.valueOf(word.charAt(k)), f, g.getFontRenderContext())
                                .getOutline(AffineTransform.getTranslateInstance(px, base));
                        if (pass == 0) {                            // soft drop shadow
                            Graphics2D gs = (Graphics2D) g.create();
                            gs.translate(0, Math.max(2, size / 20.0));
                            gs.setColor(new Color(3, 6, 30, 130));
                            gs.setStroke(new BasicStroke(edge * 2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                            gs.draw(o); gs.fill(o);
                            gs.dispose();
                        } else if (pass == 1) {                     // fine dark outline
                            g.setColor(EDGE);
                            g.setStroke(new BasicStroke(edge * 1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                            g.draw(o);
                        } else if (pass == 2) {                     // foil fill
                            g.setPaint(fill);
                            g.fill(o);
                        } else {                                    // thin shine along the top of the letters
                            Shape old = g.getClip();
                            g.clip(new Rectangle2D.Double(px - size, base - capH - size * 0.15, size * 3, capH * 0.42));
                            g.setColor(new Color(255, 255, 255, 110));
                            g.setStroke(new BasicStroke(Math.max(0.7f, edge * 0.45f)));
                            g.draw(o);
                            g.setClip(old);
                        }
                        px += m.charWidth(word.charAt(k)) + track;
                    }
                }
                return total;
            }

            /** Width of a string drawn with extra letter spacing. */
            private static double spacedWidth(FontMetrics fm, String s, double sp) {
                return fm.stringWidth(s) + sp * Math.max(0, s.length() - 1);
            }
            /** Draws text letter by letter with extra spacing, centered on cx. */
            private static void drawSpaced(Graphics2D g, String s, double cx, double y, double sp) {
                FontMetrics fm = g.getFontMetrics();
                double x = cx - spacedWidth(fm, s, sp) / 2;
                for (int i = 0; i < s.length(); i++) {
                    String c = String.valueOf(s.charAt(i));
                    g.drawString(c, (float) x, (float) y);
                    x += fm.stringWidth(c) + sp;
                }
            }

            private static void sideLines(Graphics2D g, double cx, double halfText, double y, double len) {
                fadeLine(g, (int) (cx - halfText - 18), (int) (cx - halfText - 18 - len), (int) y);
                fadeLine(g, (int) (cx + halfText + 18), (int) (cx + halfText + 18 + len), (int) y);
            }

            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                RoyalGambit.aa(g);
                g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
                int w = getWidth(), h = getHeight();
                double tm = time, cx = w / 2.0, H = Math.min(h, w * 0.75);
                float p = progress;
                Color navy = new Color(5, 10, 46);

                // ---- artwork + a dark navy pool behind the text (like the reference) ----
                if (IMG != null) g.drawImage(scaled(w, h), 0, 0, null);
                else {
                    g.setPaint(new GradientPaint(0, 0, new Color(0x16226B), 0, h, new Color(0x070B24)));
                    g.fillRect(0, 0, w, h);
                }
                g.setPaint(new RadialGradientPaint(new Point2D.Double(cx, h * 0.47), (float) (H * 0.80),
                        new float[] { 0f, 0.55f, 1f }, new Color[] { alpha(navy, 95), alpha(navy, 55), alpha(navy, 0) }));
                g.fillRect(0, 0, w, h);
                g.setPaint(new GradientPaint(0, h * 0.72f, alpha(navy, 0), 0, h, alpha(navy, 60)));
                g.fillRect(0, 0, w, h);

                // ---- crown with a slow pulsing glow ----
                double ch = H * 0.092, cw = ch * 1.65, cyb = h * 0.238;
                double pulse = 0.5 + 0.5 * Math.sin(tm * 2 * Math.PI / 1.8);
                float gl = (float) (0.55 + 0.45 * pulse);
                g.setPaint(new RadialGradientPaint(new Point2D.Double(cx, cyb - ch * 0.5), (float) (ch * 2.0),
                        new float[] { 0f, 1f }, new Color[] { alpha(GOLD_LIGHT, Math.round(110 * gl)), alpha(GOLD_LIGHT, 0) }));
                g.fill(new Rectangle2D.Double(cx - ch * 2.2, cyb - ch * 2.6, ch * 4.4, ch * 4.2));
                drawTitleCrown(g, cx, cyb, cw, ch);
                sideLines(g, cx, cw / 2, cyb - ch * 0.25, w * 0.09);

                // ---- title: ROYAL (silver-white) over GAMBIT (gold) ----
                capsLine(g, "ROYAL", cx, h * 0.340, (int) (H * 0.122),
                        new Color[] { Color.WHITE, new Color(0xEEF2FF), new Color(0xA9B8EA) });
                double gw = capsLine(g, "GAMBIT", cx, h * 0.452, (int) (H * 0.148),
                        new Color[] { new Color(0xFFF3C8), new Color(0xEDC565), new Color(0xB98A2E) });
                double ry = h * 0.488, half = Math.max(gw / 2, H * 0.26);
                fadeLine(g, (int) (cx - 16), (int) (cx - half), (int) ry);
                fadeLine(g, (int) (cx + 16), (int) (cx + half), (int) ry);
                g.setColor(GOLD_LIGHT);
                diamond(g, cx, ry + 1, 9);
                g.setColor(new Color(0x2B47B8));
                diamond(g, cx, ry + 1, 4);

                // ---- tagline ----
                Font gf = new Font(RoyalGambit.SERIF, Font.ITALIC, Math.max(13, (int) (H * 0.032)));
                g.setFont(gf);
                String tag = "Play. Strategize. Win more.";
                double tsp = gf.getSize() * 0.07;
                double gtw = spacedWidth(g.getFontMetrics(), tag, tsp), gy = h * 0.541;
                g.setColor(new Color(0xD6DCFA));
                drawSpaced(g, tag, cx, gy, tsp);
                sideLines(g, cx, gtw / 2, gy - gf.getSize() * 0.30, w * 0.07);

                // ---- "Loading Game..." ----
                Font lf = new Font(RoyalGambit.SERIF, Font.ITALIC, Math.max(14, (int) (H * 0.038)));
                g.setFont(lf);
                FontMetrics lm = g.getFontMetrics();
                String base = "Loading Game", dots = "...";
                double tw = lm.stringWidth(base + dots), lx = cx - tw / 2, ly = h * 0.636;
                g.setColor(Color.WHITE);
                g.drawString(base, (float) lx, (float) ly);
                double dx = lx + lm.stringWidth(base);
                int shown = (int) (tm * 2.2) % 4;
                for (int i = 0; i < 3; i++) {
                    g.setColor(new Color(255, 255, 255, i < shown ? 255 : 70));
                    g.drawString(".", (float) dx, (float) ly);
                    dx += lm.stringWidth(".");
                }
                sideLines(g, cx, tw / 2, ly - lf.getSize() * 0.30, w * 0.07);

                // ---- gold progress bar ----
                double bw = Math.min(w * 0.46, H * 0.62), bh = Math.max(13, H * 0.028);
                double bx = cx - bw / 2, by = h * 0.672;
                RoundRectangle2D.Float outer = new RoundRectangle2D.Float((float) bx, (float) by, (float) bw, (float) bh, (float) bh, (float) bh);
                softGlow(g, outer, 7, 5, GOLD_LIGHT, 0);
                g.setPaint(new GradientPaint(0, (float) by, new Color(0x0B1550), 0, (float) (by + bh), new Color(0x050A2B)));
                g.fill(outer);
                double in = Math.max(3, bh * 0.14), fh = bh - 2 * in, fw = Math.max(fh, (bw - 2 * in) * p);
                if (p > 0.004f) {
                    RoundRectangle2D fillShape = new RoundRectangle2D.Double(bx + in, by + in, fw, fh, fh, fh);
                    g.setPaint(new LinearGradientPaint(0, (float) (by + in), 0, (float) (by + in + fh), new float[] { 0f, 0.5f, 1f },
                            new Color[] { new Color(0xFFF4CC), new Color(0xF2CE74), new Color(0xD1A33F) }));
                    g.fill(fillShape);
                    Shape oc = g.getClip();
                    g.clip(fillShape);
                    double shx = bx - bh * 4 + ((tm * 0.8) % 1.0) * (bw + bh * 8);      // moving shimmer
                    g.setPaint(new GradientPaint((float) shx, 0, new Color(255, 255, 255, 0), (float) (shx + bh * 1.6), 0, new Color(255, 255, 255, 150)));
                    g.fill(new Rectangle2D.Double(shx, by, bh * 1.6, bh));
                    g.setPaint(new GradientPaint((float) (shx + bh * 1.6), 0, new Color(255, 255, 255, 150), (float) (shx + bh * 3.2), 0, new Color(255, 255, 255, 0)));
                    g.fill(new Rectangle2D.Double(shx + bh * 1.6, by, bh * 1.6, bh));
                    g.setClip(oc);
                    double tipX = bx + in + fw;                                            // bright glow at the tip
                    g.setPaint(new RadialGradientPaint(new Point2D.Double(tipX - bh * 0.4, by + bh / 2), (float) (bh * 1.5),
                            new float[] { 0f, 1f }, new Color[] { new Color(255, 250, 225, 210), new Color(255, 240, 190, 0) }));
                    g.fill(new Ellipse2D.Double(tipX - bh * 1.9, by - bh, bh * 3, bh * 3));
                }
                g.setPaint(new GradientPaint(0, (float) by, new Color(0xFFE9A8), 0, (float) (by + bh), new Color(0xC99A38)));
                g.setStroke(new BasicStroke((float) Math.max(2.4, bh * 0.09)));
                g.draw(outer);

                // ---- percentage under the bar ----
                Font pf = new Font(RoyalGambit.SERIF, Font.PLAIN, Math.max(11, (int) (H * 0.024)));
                g.setFont(pf);
                String pct = Math.round(Math.min(1f, p) * 100) + "%";
                g.setColor(new Color(0xD6DCFA));
                drawSpaced(g, pct, cx, h * 0.742, pf.getSize() * 0.12);

                // ---- tip pill ----
                String tip = TIPS[Math.min(TIPS.length - 1, (int) (Math.min(0.999f, p) * TIPS.length))];
                Font tf = new Font(RoyalGambit.SERIF, Font.ITALIC, Math.max(11, (int) (H * 0.024)));
                Font tb = tf.deriveFont(Font.BOLD | Font.ITALIC);
                g.setFont(tb);
                int labW = g.getFontMetrics().stringWidth("Tip: ");
                g.setFont(tf);
                int bodyW = g.getFontMetrics().stringWidth(tip);
                double ph = Math.max(24, H * 0.054), icon = ph * 0.50, pad = ph * 0.62;
                double pw = pad + icon + pad * 0.5 + labW + bodyW + pad;
                double px = cx - pw / 2, py = h * 0.830 - ph / 2;
                RoundRectangle2D.Double pill = new RoundRectangle2D.Double(px, py, pw, ph, ph, ph);
                g.setColor(alpha(navy, 175));
                g.fill(pill);
                g.setColor(alpha(GOLD_LIGHT, 90));
                g.setStroke(new BasicStroke(1.1f));
                g.draw(pill);
                // light bulb icon
                double bx0 = px + pad, bcy = py + ph / 2 - icon * 0.08, br = icon * 0.36;
                g.setColor(GOLD_LIGHT);
                g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Ellipse2D.Double(bx0 + icon / 2 - br, bcy - br, 2 * br, 2 * br));
                g.draw(new Line2D.Double(bx0 + icon / 2 - br * 0.5, bcy + br + 3, bx0 + icon / 2 + br * 0.5, bcy + br + 3));
                g.draw(new Line2D.Double(bx0 + icon / 2 - br * 0.3, bcy + br + 6, bx0 + icon / 2 + br * 0.3, bcy + br + 6));
                double tx = px + pad + icon + pad * 0.5, ty = h * 0.830 + tf.getSize() * 0.34;
                g.setFont(tb);
                g.setColor(GOLD_LIGHT);
                g.drawString("Tip:", (float) tx, (float) ty);
                g.setFont(tf);
                g.setColor(Color.WHITE);
                g.drawString(tip, (float) (tx + labW), (float) ty);

                g.dispose();
            }
        }
    }

    // =====================================================================
    //  Small UI helpers
    // =====================================================================
    static JLabel lbl(String t, int size, int style, Color c, String family) {
        JLabel l = new JLabel(t);
        l.setFont(Lang.font(family, style, size));
        l.setForeground(c);
        return l;
    }

    // =====================================================================
    //  Custom title bar (replaces the native one so we decide which buttons exist)
    //    main menu window -> Close only
    //    sub windows      -> Minimize, Maximize / Restore, Close
    // =====================================================================
    public static Color goldA(int alpha) { return new Color(GOLD.getRed(), GOLD.getGreen(), GOLD.getBlue(), alpha); }

    static javax.swing.border.Border windowBorder() { return BorderFactory.createLineBorder(goldA(170), 1); }

    /** Puts a custom title bar at the top of a JFrame / JDialog (it sits in the root pane's menu-bar slot). */
    public static void installTitleBar(JRootPane rp, Window w, String title, boolean canMin, boolean canMax) {
        installTitleBar(rp, w, title, canMin, canMax, true);
    }

    /** Same as above, but canClose = false leaves out the Close (X) button. */
    public static void installTitleBar(JRootPane rp, Window w, String title, boolean canMin, boolean canMax, boolean canClose) {
        JMenuBar holder = new JMenuBar();
        holder.setLayout(new BorderLayout());
        holder.setBorder(null);
        holder.setOpaque(false);
        holder.add(new TitleBar(w, title, canMin, canMax, canClose), BorderLayout.CENTER);
        rp.setJMenuBar(holder);
        rp.setBorder(windowBorder());
    }

    static class TitleBar extends JPanel {
        private static final long serialVersionUID = 1L;
        private final Window win;
        private final boolean canMax;
        private final CtlButton maxBtn;
        private Rectangle restoreBounds;
        private boolean maxed = false;
        private Dimension baseSize;      // window size before maximizing; the content is stretched relative to it
        private Point grab;

        TitleBar(Window win, String title, boolean canMin, boolean canMax) {
            this(win, title, canMin, canMax, true);
        }

        TitleBar(Window win, String title, boolean canMin, boolean canMax, boolean canClose) {
            super(new BorderLayout());
            this.win = win;
            this.canMax = canMax;
            setOpaque(true);
            setBackground(THEME_DARK);
            setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, goldA(120)));
            setPreferredSize(new Dimension(10, 36));

            JLabel text = lbl(title, 13, Font.PLAIN, CREAM, RoyalGambit.SANS);
            text.setBorder(new EmptyBorder(0, 14, 0, 0));
            add(text, BorderLayout.CENTER);

            JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            btns.setOpaque(false);
            if (canMin) btns.add(new CtlButton(0, "Minimize", this::minimize));
            maxBtn = canMax ? new CtlButton(1, "Maximize", this::toggleMaximize) : null;
            if (maxBtn != null) btns.add(maxBtn);
            if (canClose) btns.add(new CtlButton(2, "Close", this::close));
            add(btns, BorderLayout.EAST);

            // drag the window by its title bar; double-click toggles maximize
            MouseAdapter drag = new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) {
                    if (!SwingUtilities.isLeftMouseButton(e) || maxed) { grab = null; return; }
                    Point p = e.getLocationOnScreen();
                    grab = new Point(p.x - win.getX(), p.y - win.getY());
                }
                @Override public void mouseDragged(MouseEvent e) {
                    if (grab == null || maxed) return;
                    Point p = e.getLocationOnScreen();
                    win.setLocation(p.x - grab.x, p.y - grab.y);
                }
                @Override public void mouseReleased(MouseEvent e) { grab = null; }
                @Override public void mouseClicked(MouseEvent e) {
                    if (TitleBar.this.canMax && SwingUtilities.isLeftMouseButton(e) && e.getClickCount() == 2)
                        toggleMaximize();
                }
            };
            addMouseListener(drag);
            addMouseMotionListener(drag);
            text.addMouseListener(drag);
            text.addMouseMotionListener(drag);
        }

        void close() { win.dispatchEvent(new WindowEvent(win, WindowEvent.WINDOW_CLOSING)); }

        /** The main window keeps the normal minimize. A game / puzzle / tutorial dialog is modal and undecorated, and
         *  Windows cannot minimize that cleanly (it leaves a stub and the blocked window does not come back),
         *  so for dialogs the whole game is parked off screen and a normal minimized taskbar window stands in for it. */
        void minimize() {
            if (win instanceof Frame) { ((Frame) win).setExtendedState(Frame.ICONIFIED); return; }
            MinimizeSession.start(win);
        }

        /** Stretches the window's content (sizes + fonts) to fit the maximized window, or restores it. */
        private void rescaleContent() {
            if (win instanceof Page) return;     // the main menu re-lays itself out in relayout()
            if (!(win instanceof RootPaneContainer) || baseSize == null) return;
            float f = 1f;
            if (maxed) {
                Dimension cur = win.getSize();
                f = Math.min(cur.width / (float) baseSize.width, cur.height / (float) baseSize.height);
                f = Math.max(1f, Math.min(f, 2.2f));
            }
            scaleTree(((RootPaneContainer) win).getContentPane(), f);
        }

        void toggleMaximize() {
            if (!canMax) return;
            if (!maxed) {
                restoreBounds = win.getBounds();
                baseSize = win.getSize();
                GraphicsConfiguration gc = win.getGraphicsConfiguration();
                Rectangle sb = gc != null ? gc.getBounds()
                        : GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
                Insets in = gc != null ? Toolkit.getDefaultToolkit().getScreenInsets(gc) : new Insets(0, 0, 0, 0);
                win.setBounds(sb.x + in.left, sb.y + in.top,
                        sb.width - in.left - in.right, sb.height - in.top - in.bottom);
            } else if (restoreBounds != null) {
                win.setBounds(restoreBounds);
            }
            maxed = !maxed;
            rescaleContent();                       // stretch (or shrink back) everything inside the window
            maxBtn.restore = maxed;
            maxBtn.setToolTipText(maxed ? "Restore" : "Maximize");
            maxBtn.repaint();
            win.validate();
            win.repaint();
        }
    }

    /** Scales fixed sizes and fonts of a component tree by f (f = 1 puts the originals back). */
    static void scaleTree(Component c, float f) {
        if (c instanceof JComponent) {
            JComponent jc = (JComponent) c;
            Object[] o = (Object[]) jc.getClientProperty("rg.orig");
            if (o == null) {
                o = new Object[] {
                    jc.isPreferredSizeSet() ? jc.getPreferredSize() : null,
                    jc.isMinimumSizeSet()   ? jc.getMinimumSize()   : null,
                    jc.isMaximumSizeSet()   ? jc.getMaximumSize()   : null,
                    jc.isFontSet()          ? jc.getFont()          : null };
                jc.putClientProperty("rg.orig", o);
            }
            jc.setPreferredSize(scaledSize((Dimension) o[0], f));
            jc.setMinimumSize(scaledSize((Dimension) o[1], f));
            jc.setMaximumSize(scaledSize((Dimension) o[2], f));
            Font fo = (Font) o[3];
            if (fo != null) jc.setFont(f == 1f ? fo : fo.deriveFont(fo.getSize2D() * f));
            jc.invalidate();
        }
        if (c instanceof Container)
            for (Component k : ((Container) c).getComponents()) scaleTree(k, f);
    }

    static Dimension scaledSize(Dimension d, float f) {
        if (d == null || f == 1f) return d;
        return new Dimension(d.width >= 20000 ? d.width : Math.round(d.width * f),
                             d.height >= 20000 ? d.height : Math.round(d.height * f));
    }

    /** Minimize for the undecorated modal dialogs (see TitleBar.minimize). Everything is put back by Restore. */
    static final class MinimizeSession {
        private static MinimizeSession current;
        private final java.util.Map<Window, Point> home = new java.util.LinkedHashMap<>();
        private final java.util.Map<Window, WindowAdapter> hooks = new java.util.HashMap<>();
        private final JFrame proxy;
        private final long parkedAt = System.currentTimeMillis();
        private boolean restored;

        static void start(Window from) {
            if (current != null) return;
            Window top = from;
            while (top.getOwner() != null) top = top.getOwner();
            if (!(top instanceof Frame)) return;
            current = new MinimizeSession((Frame) top);
            current.park();
        }

        private static void addOwned(Window w, java.util.List<Window> out) {
            for (Window o : w.getOwnedWindows()) { out.add(o); addOwned(o, out); }
        }

        private MinimizeSession(Frame root) {
            java.util.List<Window> all = new java.util.ArrayList<>();
            all.add(root);
            addOwned(root, all);
            for (Window w : all) if (w.isShowing()) home.put(w, w.getLocation());
            proxy = new JFrame(root.getTitle());
            proxy.setIconImages(root.getIconImages());
            proxy.setSize(320, 120);
            proxy.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
            // the stand-in must not be blocked by the modal game dialog, or it could not be restored from the taskbar
            proxy.setModalExclusionType(Dialog.ModalExclusionType.APPLICATION_EXCLUDE);
            proxy.addWindowListener(new WindowAdapter() {
                @Override public void windowClosing(WindowEvent e) { restore(); }
            });
            proxy.addWindowStateListener(e -> {
                if ((e.getNewState() & Frame.ICONIFIED) == 0 && System.currentTimeMillis() - parkedAt > 400) restore();
            });
        }

        private void park() {
            proxy.setExtendedState(Frame.ICONIFIED);
            proxy.setVisible(true);
            for (Window w : home.keySet()) {
                WindowAdapter a = new WindowAdapter() {
                    // clicking the game's own taskbar button also brings everything back
                    @Override public void windowActivated(WindowEvent e) {
                        if (System.currentTimeMillis() - parkedAt > 600) restore();
                    }
                    @Override public void windowIconified(WindowEvent e) {
                        Window x = e.getWindow();
                        restore();
                        if (x instanceof Frame) ((Frame) x).setExtendedState(Frame.NORMAL);
                    }
                };
                hooks.put(w, a);
                w.addWindowListener(a);
                w.setLocation(-32000, -32000);          // where Windows itself parks minimized windows
            }
        }

        private void restore() {
            if (restored) return;
            restored = true;
            current = null;
            Window front = null;
            for (java.util.Map.Entry<Window, Point> en : home.entrySet()) {
                Window w = en.getKey();
                w.removeWindowListener(hooks.get(w));
                w.setLocation(en.getValue());
                front = w;                              // the last one is the game dialog on top
            }
            proxy.dispose();
            if (front != null) { front.toFront(); front.requestFocus(); }
        }
    }

    /** One title-bar button: kind 0 = minimize, 1 = maximize / restore, 2 = close. */
    public static class CtlButton extends JComponent {
        private static final long serialVersionUID = 1L;
        public final int kind;
        boolean hover, restore;

        CtlButton(int kind, String tip, Runnable r) {
            this.kind = kind;
            Dimension d = new Dimension(46, 35);
            setPreferredSize(d);
            setMinimumSize(d);
            setMaximumSize(d);
            setToolTipText(tip);
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e)  { hover = false; repaint(); }
                @Override public void mouseReleased(MouseEvent e) {
                    if (SwingUtilities.isLeftMouseButton(e) && contains(e.getPoint())) r.run();
                }
            });
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            if (hover) {
                g.setColor(kind == 2 ? new Color(0xE81123) : new Color(255, 255, 255, 38));
                g.fillRect(0, 0, w, h);
            }
            g.setColor(kind == 2 && hover ? Color.WHITE : CREAM);
            g.setStroke(new BasicStroke(1.3f));
            int cx = w / 2, cy = h / 2;
            switch (kind) {
                case 0:
                    g.drawLine(cx - 5, cy, cx + 5, cy);
                    break;
                case 1:
                    if (!restore) {
                        g.drawRect(cx - 5, cy - 5, 10, 10);
                    } else {
                        g.drawRect(cx - 5, cy - 2, 7, 7);
                        g.drawLine(cx - 2, cy - 5, cx + 5, cy - 5);
                        g.drawLine(cx + 5, cy - 5, cx + 5, cy + 2);
                        g.drawLine(cx - 2, cy - 5, cx - 2, cy - 2);
                    }
                    break;
                default:
                    g.drawLine(cx - 5, cy - 5, cx + 5, cy + 5);
                    g.drawLine(cx - 5, cy + 5, cx + 5, cy - 5);
            }
            g.dispose();
        }
    }

    public static JDialog dialog(Component parent, String title, int w, int h) {
        return dialog(parent, title, w, h, false);
    }

    /** lightBlue = true gives the dialog a light-blue background instead of the picture. */
    public static JDialog dialog(Component parent, String title, int w, int h, boolean lightBlue) {
        Window owner = parent instanceof Window ? (Window) parent : SwingUtilities.getWindowAncestor(parent);
        JDialog d = new JDialog(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
        d.setUndecorated(true);                                   // custom title bar below replaces the native one
        installTitleBar(d.getRootPane(), d, title, true, true);   // Minimize, Maximize, Close
        Bg p = new Bg();
        p.lightBlue = lightBlue;
        p.scrim = 150;
        p.setBorder(new EmptyBorder(22, 26, 20, 26));
        d.setContentPane(p);
        d.setSize(w, h);
        d.setLocationRelativeTo(parent);
        return d;
    }

    /** Dialog for the top-right Menu pages (Profile, Stats, Achievements, Settings): no title-bar buttons (use the dialog's own buttons). */
    static JDialog menuDialog(Component parent, String title, int w, int h) {
        JDialog d = dialog(parent, title, w, h, false);
        installTitleBar(d.getRootPane(), d, title, false, false, false);   // no Minimize, no Maximize, no Close (X)
        if (d.getContentPane() instanceof Bg) ((Bg) d.getContentPane()).scrim = 205;   // calmer background = clearer cards
        return d;
    }

    static JPanel header(String title, String sub) { return header(title, sub, false); }

    /** ink = true uses dark text for the light-blue dialogs. */
    static JPanel header(String title, String sub, boolean ink) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(new EmptyBorder(0, 0, 14, 0));
        JLabel t = ink ? lbl(title, 26, Font.BOLD, INK, RoyalGambit.SERIF)
                       : lbl(title, 26, Font.PLAIN, GOLD, RoyalGambit.SERIF);
        t.setAlignmentX(Component.CENTER_ALIGNMENT);
        p.add(t);
        if (sub != null) {
            JLabel s = ink ? lbl(sub, 15, Font.BOLD, INK_SOFT, RoyalGambit.SANS)
                           : lbl(sub, 16, Font.PLAIN, new Color(0xFFF8E6), RoyalGambit.SANS);
            s.setAlignmentX(Component.CENTER_ALIGNMENT);
            s.setBorder(new EmptyBorder(0, 8, 0, 8));
            p.add(Box.createVerticalStrut(4));
            p.add(s);
        }
        return p;
    }

    static RoyalGambit.GoldButton gold(String text, int w, int h, Runnable r) {
        RoyalGambit.GoldButton b = new RoyalGambit.GoldButton(text);
        b.setBorder(new EmptyBorder(0, 0, 0, 0));
        b.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 15));
        RoyalGambit.fix(b, w, h);
        b.addActionListener(e -> r.run());
        return b;
    }

    static OutlineButton outline(String text, int w, int h, int fontSize, Runnable r) {
        OutlineButton b = new OutlineButton(text);
        b.setBorder(new EmptyBorder(0, 0, 0, 0));
        b.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, fontSize));
        RoyalGambit.fix(b, w, h);
        b.addActionListener(e -> r.run());
        return b;
    }

    /** Outline button with dark text, for the light-blue dialogs. */
    static OutlineButton outlineLight(String text, int w, int h, int fontSize, Runnable r) {
        OutlineButton b = outline(text, w, h, fontSize, r);
        b.light = true;
        return b;
    }

    public static String[] wrap(String s, FontMetrics fm, int maxW) {
        java.util.ArrayList<String> out = new java.util.ArrayList<>();
        String cur = "";
        for (String w : s.split(" ")) {
            String t = cur.isEmpty() ? w : cur + " " + w;
            if (fm.stringWidth(t) > maxW && !cur.isEmpty()) { out.add(cur); cur = w; } else cur = t;
        }
        if (!cur.isEmpty()) out.add(cur);
        return out.toArray(new String[0]);
    }

    static void centered(Graphics2D g, String s, int cx, int y) {
        g.drawString(s, cx - g.getFontMetrics().stringWidth(s) / 2, y);
    }

    public static Shape starShape(double cx, double cy, double R) {
        Path2D.Double s = new Path2D.Double();
        for (int i = 0; i < 10; i++) {
            double r = i % 2 == 0 ? R : R * 0.45, a = -Math.PI / 2 + i * Math.PI / 5;
            double x = cx + r * Math.cos(a), y = cy + r * Math.sin(a);
            if (i == 0) s.moveTo(x, y); else s.lineTo(x, y);
        }
        s.closePath();
        return s;
    }

    // =====================================================================
    //  Background: soft radial glow, no board
    // =====================================================================
    // Background picture: put "background1.png" in the same folder as the .java files (or on the classpath).
    // If it cannot be loaded, the old dark gradient is used instead.
    static final java.awt.image.BufferedImage BG_IMG = loadBackground();

    static java.awt.image.BufferedImage loadBackground() {
        String[] names = { "background1.png", "background (2).png", "background.png" };
        try {
            for (String n : names) {
                java.io.File f = new java.io.File(n);
                if (f.exists()) return javax.imageio.ImageIO.read(f);
                java.net.URL u = Page.class.getResource("/" + n);
                if (u != null) return javax.imageio.ImageIO.read(u);
            }
        } catch (Exception e) { /* fall back to gradient */ }
        return null;
    }

    static class Bg extends JPanel {
        private static final long serialVersionUID = 1L;
        private java.awt.image.BufferedImage cache;
        private int cw, ch;
        boolean lightBlue;   // true = soft light-blue gradient instead of the background picture
        boolean modernCard;  // true = floating white rounded card with a soft shadow (needs setOpaque(false))
        int scrim = 0;       // 0-255: dark overlay on top of the picture so light text stays readable
        Color fill;          // not null = plain background color instead of the picture
        Bg() { setLayout(new BorderLayout()); }

        /** Whole image stretched to fill the panel, so the full frame is always visible (no bars, no crop).
         *  Very tall/narrow panels (small dialogs) would look badly squashed, so those use "cover" instead. */
        private java.awt.image.BufferedImage scaled(int w, int h) {
            if (cache != null && cw == w && ch == h) return cache;
            double imgAspect = (double) BG_IMG.getWidth() / BG_IMG.getHeight();
            double aspect = (double) w / h;
            boolean stretch = aspect > imgAspect * 0.75 && aspect < imgAspect * 1.25;
            int iw = w, ih = h;
            if (!stretch) {
                double k = Math.max((double) w / BG_IMG.getWidth(), (double) h / BG_IMG.getHeight());
                iw = Math.max(1, (int) Math.round(BG_IMG.getWidth() * k));
                ih = Math.max(1, (int) Math.round(BG_IMG.getHeight() * k));
            }
            java.awt.image.BufferedImage out = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_RGB);
            Graphics2D g = out.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.setRenderingHint(RenderingHints.KEY_COLOR_RENDERING, RenderingHints.VALUE_COLOR_RENDER_QUALITY);
            g.drawImage(BG_IMG, (w - iw) / 2, (h - ih) / 2, iw, ih, null);
            g.dispose();
            cache = out; cw = w; ch = h;
            return out;
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), h = getHeight();
            if (fill != null) {
                g.setColor(fill);
                g.fillRect(0, 0, w, h);
                g.dispose();
                return;
            }
            if (modernCard) {
                RoundRectangle2D.Float card = new RoundRectangle2D.Float(8, 8, w - 16, h - 16, 34, 34);
                softShadow(g, new RoundRectangle2D.Float(8, 12, w - 16, h - 20, 34, 34), 8, 7);
                g.setPaint(new GradientPaint(0, 8, new Color(0x22, 0x33, 0x7A, 238), 0, h - 8, new Color(0x0B, 0x13, 0x35, 244)));
                g.fill(card);
                Shape oc = g.getClip();                                    // soft sheen across the top
                g.clip(card);
                g.setPaint(new GradientPaint(0, 8, new Color(255, 255, 255, 40), 0, 150, new Color(255, 255, 255, 0)));
                g.fillRect(8, 8, w - 16, 150);
                g.setClip(oc);
                g.setPaint(new GradientPaint(0, 8, GOLD_LIGHT, 0, h - 8, GOLD.darker()));    // gold frame + inner hairline
                g.setStroke(new BasicStroke(2.4f));
                g.draw(card);
                g.setColor(alpha(GOLD, 70));
                g.setStroke(new BasicStroke(1f));
                g.draw(new RoundRectangle2D.Float(15, 15, w - 30, h - 30, 28, 28));
                g.dispose();
                return;
            }
            if (lightBlue) {
                g.setPaint(new GradientPaint(0, 0, new Color(0xCFE8FB), 0, h, new Color(0x9CCBF0)));
                g.fillRect(0, 0, w, h);
            } else if (BG_IMG != null && w > 0 && h > 0) {
                g.drawImage(scaled(w, h), 0, 0, null);
            } else {
                g.setColor(THEME_DARK);
                g.fillRect(0, 0, w, h);
                float r = Math.max(w, h) * 0.65f;
                g.setPaint(new RadialGradientPaint(new Point2D.Float(w / 2f, h * 0.42f), r,
                        new float[] { 0f, 1f }, new Color[] { THEME_LIGHT, THEME_DARK }));
                g.fillRect(0, 0, w, h);
            }
            if (!lightBlue && scrim > 0) {
                g.setColor(new Color(0, 0, 0, scrim));
                g.fillRect(0, 0, w, h);
            }
            g.dispose();
        }
    }

    // =====================================================================
    //  Outlined gold button (secondary actions, can be "selected")
    // =====================================================================
    static class OutlineButton extends JButton {
        private static final long serialVersionUID = 1L;
        boolean hover, selected, filled, light;   // filled = solid yellow inside, light = dark text for light backgrounds
        OutlineButton(String t) {
            super(t);
            setContentAreaFilled(false); setFocusPainted(false); setBorderPainted(false); setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), h = getHeight() - getInsets().bottom;
            int r = Math.max(6, h / 6);
            if (!isEnabled()) g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f));
            Shape s = new RoundRectangle2D.Float(1, 1, w - 2, h - 2, r, r);
            if (light) {
                g.setColor(new Color(255, 255, 255, selected ? 230 : hover || getModel().isPressed() ? 170 : 110));
                g.fill(s);
            } else if (filled) {
                g.setPaint(new GradientPaint(0, 0, hover || getModel().isPressed() ? GOLD_LIGHT : GOLD.brighter(),
                        0, h, hover || getModel().isPressed() ? GOLD : GOLD.darker()));
                g.fill(s);
            } else if (selected) {
                g.setColor(new Color(GOLD.getRed(), GOLD.getGreen(), GOLD.getBlue(), 80));
                g.fill(s);
            } else if (hover || getModel().isPressed()) {
                g.setColor(new Color(GOLD.getRed(), GOLD.getGreen(), GOLD.getBlue(), getModel().isPressed() ? 50 : 30));
                g.fill(s);
            }
            g.setColor(light ? (selected ? INK : BLUE_EDGE) : hover || selected ? GOLD_LIGHT : GOLD);
            g.setStroke(new BasicStroke(light && selected ? 2.4f : 1.6f));
            g.draw(s);
            g.setFont(getFont());
            if (filled) g.setColor(BG_DARK);              // dark text on the yellow fill
            else if (light) g.setColor(INK);              // dark text on the light-blue dialogs
            FontMetrics fm = g.getFontMetrics();
            g.drawString(getText(), (w - fm.stringWidth(getText())) / 2, (h - fm.getHeight()) / 2 + fm.getAscent());
            g.dispose();
        }
    }

    // =====================================================================
    //  Settings gear (vector)
    // =====================================================================
    public static class GearButton extends JComponent {
        private static final long serialVersionUID = 1L;
        boolean hover;
        GearButton(Runnable action) {
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("Settings");
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { action.run(); }
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            double cx = getWidth() / 2.0, cy = getHeight() / 2.0, r = Math.min(cx, cy) - 2;
            Area gear = new Area(new Ellipse2D.Double(cx - r * 0.68, cy - r * 0.68, r * 1.36, r * 1.36));
            Rectangle2D tooth = new Rectangle2D.Double(cx - r * 0.2, cy - r, r * 0.4, r * 0.5);
            for (int i = 0; i < 8; i++) {
                AffineTransform t = AffineTransform.getRotateInstance(i * Math.PI / 4, cx, cy);
                gear.add(new Area(t.createTransformedShape(tooth)));
            }
            gear.subtract(new Area(new Ellipse2D.Double(cx - r * 0.3, cy - r * 0.3, r * 0.6, r * 0.6)));
            g.setColor(hover ? GOLD_LIGHT : GOLD);
            g.fill(gear);
            g.dispose();
        }
    }

    // =====================================================================
    //  PLAYER VS BOT: avatars, bot cards, picker dialog
    // =====================================================================
    // ==== AVATAR-BEGIN
    /** Flat fill with a very soft top-to-bottom shading (no outline: modern flat-portrait style, unit space). */
    private static void soft(Graphics2D g, Shape s, Color fill) {
        Rectangle2D bb = s.getBounds2D();
        g.setPaint(new GradientPaint(0, (float) bb.getMinY(), mix(fill, Color.WHITE, 0.07f),
                                     0, (float) bb.getMaxY(), mix(fill, Color.BLACK, 0.10f)));
        g.fill(s);
    }

    private static void flat(Graphics2D g, Shape s, Color c) { g.setColor(c); g.fill(s); }

    /** Small gold chess piece centred at (cx, cy); s is its overall size. kind: 1 pawn, 2 rook, 3 knight, 4 bishop, 5 queen, 6 king. */
    private static void chessPin(Graphics2D g, int kind, double cx, double cy, double s) {
        Path2D.Double p = new Path2D.Double(Path2D.WIND_NON_ZERO);
        Area a = new Area();
        a.add(new Area(new RoundRectangle2D.Double(cx - 0.42 * s, cy + 0.36 * s, 0.84 * s, 0.14 * s, 0.06 * s, 0.06 * s)));   // base
        switch (kind) {
            case 1:   // pawn
                a.add(new Area(new Ellipse2D.Double(cx - 0.20 * s, cy - 0.46 * s, 0.40 * s, 0.40 * s)));
                p.moveTo(cx - 0.24 * s, cy + 0.38 * s); p.lineTo(cx - 0.09 * s, cy - 0.06 * s);
                p.lineTo(cx + 0.09 * s, cy - 0.06 * s); p.lineTo(cx + 0.24 * s, cy + 0.38 * s); p.closePath();
                a.add(new Area(p));
                break;
            case 2:   // rook
                a.add(new Area(new Rectangle2D.Double(cx - 0.26 * s, cy - 0.10 * s, 0.52 * s, 0.48 * s)));
                a.add(new Area(new Rectangle2D.Double(cx - 0.34 * s, cy - 0.40 * s, 0.17 * s, 0.34 * s)));
                a.add(new Area(new Rectangle2D.Double(cx - 0.085 * s, cy - 0.40 * s, 0.17 * s, 0.34 * s)));
                a.add(new Area(new Rectangle2D.Double(cx + 0.17 * s, cy - 0.40 * s, 0.17 * s, 0.34 * s)));
                a.add(new Area(new Rectangle2D.Double(cx - 0.34 * s, cy - 0.12 * s, 0.68 * s, 0.10 * s)));
                break;
            case 3:   // knight
                p.moveTo(cx - 0.30 * s, cy + 0.38 * s); p.lineTo(cx - 0.22 * s, cy + 0.10 * s);
                p.lineTo(cx - 0.38 * s, cy - 0.02 * s); p.lineTo(cx - 0.30 * s, cy - 0.14 * s);
                p.lineTo(cx - 0.10 * s, cy - 0.42 * s); p.lineTo(cx + 0.02 * s, cy - 0.34 * s);
                p.lineTo(cx + 0.10 * s, cy - 0.48 * s); p.lineTo(cx + 0.20 * s, cy - 0.20 * s);
                p.lineTo(cx + 0.22 * s, cy + 0.10 * s); p.lineTo(cx + 0.30 * s, cy + 0.38 * s); p.closePath();
                a.add(new Area(p));
                break;
            case 4:   // bishop
                a.add(new Area(new Ellipse2D.Double(cx - 0.19 * s, cy - 0.40 * s, 0.38 * s, 0.52 * s)));
                a.add(new Area(new Ellipse2D.Double(cx - 0.07 * s, cy - 0.52 * s, 0.14 * s, 0.14 * s)));
                p.moveTo(cx - 0.24 * s, cy + 0.38 * s); p.lineTo(cx - 0.09 * s, cy + 0.08 * s);
                p.lineTo(cx + 0.09 * s, cy + 0.08 * s); p.lineTo(cx + 0.24 * s, cy + 0.38 * s); p.closePath();
                a.add(new Area(p));
                break;
            case 5:   // queen
                p.moveTo(cx - 0.26 * s, cy + 0.38 * s); p.lineTo(cx - 0.34 * s, cy - 0.24 * s);
                p.lineTo(cx - 0.17 * s, cy - 0.06 * s); p.lineTo(cx, cy - 0.30 * s);
                p.lineTo(cx + 0.17 * s, cy - 0.06 * s); p.lineTo(cx + 0.34 * s, cy - 0.24 * s);
                p.lineTo(cx + 0.26 * s, cy + 0.38 * s); p.closePath();
                a.add(new Area(p));
                for (int i = -2; i <= 2; i++)
                    a.add(new Area(new Ellipse2D.Double(cx + i * 0.17 * s - 0.05 * s, cy - (Math.abs(i) == 1 ? 0.14 : Math.abs(i) == 2 ? 0.30 : 0.36) * s - 0.05 * s, 0.10 * s, 0.10 * s)));
                break;
            default:  // king
                a.add(new Area(new Ellipse2D.Double(cx - 0.22 * s, cy - 0.24 * s, 0.44 * s, 0.34 * s)));
                p.moveTo(cx - 0.26 * s, cy + 0.38 * s); p.lineTo(cx - 0.12 * s, cy);
                p.lineTo(cx + 0.12 * s, cy); p.lineTo(cx + 0.26 * s, cy + 0.38 * s); p.closePath();
                a.add(new Area(p));
                a.add(new Area(new Rectangle2D.Double(cx - 0.05 * s, cy - 0.52 * s, 0.10 * s, 0.30 * s)));
                a.add(new Area(new Rectangle2D.Double(cx - 0.15 * s, cy - 0.44 * s, 0.30 * s, 0.09 * s)));
        }
        g.setColor(alpha(Color.BLACK, 70));           // tiny shadow, then the gold piece
        g.translate(0.004, 0.006); g.fill(a); g.translate(-0.004, -0.006);
        Rectangle2D bb = a.getBounds2D();
        g.setPaint(new GradientPaint(0, (float) bb.getMinY(), GOLD_LIGHT, 0, (float) bb.getMaxY(), GOLD.darker()));
        g.fill(a);
    }

    /** Draws a round flat-portrait avatar for a bot at (x, y) with diameter d. */
    public static void drawAvatar(Graphics2D g0, Bot b, int x, int y, int d) {
        Graphics2D g = (Graphics2D) g0.create();      // inherits the Swing clip (e.g. the scroll viewport)
        RoyalGambit.aa(g);
        g.translate(x, y);
        g.scale(d, d);                                // from here on everything is drawn in 0..1 units
        final Color skinD = mix(b.skin, new Color(0x5A2E14), 0.26f);
        final Color hairD = mix(b.hair, Color.BLACK, 0.28f);
        final Color hairL = mix(b.hair, Color.WHITE, 0.30f);
        final Color shirt = new Color(0xF5F2EA);
        final boolean female = b.hairStyle == 5;
        final boolean light = b.skin.getRed() > 0xE0;

        // backdrop: vertical gradient, a soft halo and a faint chessboard glow near the bottom
        Shape circle = new Ellipse2D.Double(0, 0, 1, 1);
        g.setPaint(new GradientPaint(0, 0, mix(b.bg, Color.WHITE, 0.12f), 0, 1, mix(b.bg, new Color(0x0B1230), 0.40f)));
        g.fill(circle);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(0.5, 0.40), 0.50f,
                new float[] { 0f, 1f }, new Color[] { new Color(255, 255, 255, 60), new Color(255, 255, 255, 0) }));
        g.fill(circle);
        g.clip(circle);
        g.translate(0.5, 0.525);                      // frame the portrait inside the circle
        g.scale(1.05, 1.05);
        g.translate(-0.5, -0.5);

        // long hair behind the head and shoulders
        if (female) {
            Path2D.Double bh = new Path2D.Double();
            bh.moveTo(0.50, 0.11);
            bh.curveTo(0.21, 0.10, 0.19, 0.44, 0.21, 0.66);
            bh.curveTo(0.22, 0.80, 0.28, 0.86, 0.35, 0.84);
            bh.lineTo(0.65, 0.84);
            bh.curveTo(0.72, 0.86, 0.78, 0.80, 0.79, 0.66);
            bh.curveTo(0.81, 0.44, 0.79, 0.10, 0.50, 0.11);
            bh.closePath();
            soft(g, bh, hairD);
        }

        // neck + shadow of the chin
        Shape neck = new RoundRectangle2D.Double(0.435, 0.56, 0.13, 0.26, 0.05, 0.05);
        soft(g, neck, b.skin);
        flat(g, new Ellipse2D.Double(0.43, 0.63, 0.14, 0.085), alpha(skinD, 170));

        // blazer
        Path2D.Double sh = new Path2D.Double();
        sh.moveTo(-0.06, 1.08);
        sh.curveTo(-0.02, 0.86, 0.15, 0.78, 0.38, 0.735);
        sh.lineTo(0.62, 0.735);
        sh.curveTo(0.85, 0.78, 1.02, 0.86, 1.06, 1.08);
        sh.closePath();
        soft(g, sh, b.outfit);
        Shape keep = g.getClip();
        g.clip(sh);
        flat(g, new Rectangle2D.Double(0.52, 0.6, 0.6, 0.6), alpha(Color.BLACK, 26));    // flat side shadow
        // shirt (V between the lapels)
        Path2D.Double shv = new Path2D.Double();
        shv.moveTo(0.385, 0.722); shv.lineTo(0.50, 1.02); shv.lineTo(0.615, 0.722); shv.closePath();
        flat(g, shv, shirt);
        flat(g, new Rectangle2D.Double(0.5, 0.7, 0.2, 0.4), alpha(skinD, 0));
        Path2D.Double shd = new Path2D.Double();      // soft shadow cast by the chin on the shirt
        shd.moveTo(0.40, 0.722); shd.lineTo(0.50, 0.80); shd.lineTo(0.60, 0.722); shd.closePath();
        flat(g, shd, female ? alpha(skinD, 120) : alpha(Color.BLACK, 28));
        if (female) {                                 // open neckline shows skin + a fine gold chain
            Path2D.Double vn = new Path2D.Double();
            vn.moveTo(0.40, 0.722); vn.lineTo(0.50, 0.86); vn.lineTo(0.60, 0.722); vn.closePath();
            flat(g, vn, b.skin);
            g.setColor(alpha(GOLD_LIGHT, 230));
            g.setStroke(new BasicStroke(0.008f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new QuadCurve2D.Double(0.41, 0.735, 0.50, 0.84, 0.59, 0.735));
            flat(g, new Ellipse2D.Double(0.488, 0.822, 0.024, 0.024), GOLD_LIGHT);
        }
        // lapels
        Path2D.Double ll = new Path2D.Double();
        ll.moveTo(0.385, 0.722); ll.lineTo(0.50, 0.96); ll.lineTo(0.42, 1.08); ll.lineTo(0.27, 0.86); ll.lineTo(0.33, 0.775); ll.closePath();
        flat(g, ll, mix(b.outfit, Color.WHITE, 0.08f));
        Path2D.Double rl = new Path2D.Double();
        rl.moveTo(0.615, 0.722); rl.lineTo(0.50, 0.96); rl.lineTo(0.58, 1.08); rl.lineTo(0.73, 0.86); rl.lineTo(0.67, 0.775); rl.closePath();
        flat(g, rl, mix(b.outfit, Color.BLACK, 0.06f));
        g.setColor(alpha(Color.BLACK, 70));           // lapel edges
        g.setStroke(new BasicStroke(0.008f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(0.385, 0.722, 0.50, 0.96));
        g.draw(new Line2D.Double(0.615, 0.722, 0.50, 0.96));
        // shirt collar
        Path2D.Double cl = new Path2D.Double();
        cl.moveTo(0.40, 0.715); cl.lineTo(0.495, 0.80); cl.lineTo(0.445, 0.842); cl.lineTo(0.385, 0.74); cl.closePath();
        flat(g, cl, shirt);
        Path2D.Double cr = new Path2D.Double();
        cr.moveTo(0.60, 0.715); cr.lineTo(0.505, 0.80); cr.lineTo(0.555, 0.842); cr.lineTo(0.615, 0.74); cr.closePath();
        flat(g, cr, mix(shirt, Color.BLACK, 0.05f));
        if ((b.extras & Bot.TIE) != 0) {
            Path2D.Double tie = new Path2D.Double();
            tie.moveTo(0.480, 0.815); tie.lineTo(0.520, 0.815); tie.lineTo(0.545, 0.99);
            tie.lineTo(0.50, 1.04); tie.lineTo(0.455, 0.99); tie.closePath();
            soft(g, tie, b.trim);
            g.setColor(alpha(Color.WHITE, 70));
            g.setStroke(new BasicStroke(0.010f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(0.497, 0.88, 0.492, 0.98));
            soft(g, new RoundRectangle2D.Double(0.468, 0.795, 0.064, 0.05, 0.02, 0.02), b.trim);
        }
        // lapel pin: gold chess piece
        int kind = (b.extras >> 8) & 7;
        if (kind != 0) chessPin(g, kind, 0.372, 0.855, 0.100);
        g.setClip(keep);

        // ears + head
        for (int i = 0; i < 2; i++) {
            double ex = i == 0 ? 0.250 : 0.675;
            soft(g, new Ellipse2D.Double(ex, 0.40, 0.075, 0.12), b.skin);
            flat(g, new Ellipse2D.Double(ex + 0.02, 0.425, 0.035, 0.06), alpha(skinD, 150));
        }
        Path2D.Double hd = new Path2D.Double();
        hd.moveTo(0.290, 0.40);
        hd.curveTo(0.290, 0.15, 0.710, 0.15, 0.710, 0.40);
        hd.curveTo(0.710, 0.58, 0.64, 0.70, 0.50, 0.70);
        hd.curveTo(0.36, 0.70, 0.290, 0.58, 0.290, 0.40);
        hd.closePath();
        soft(g, hd, b.skin);
        Shape keep2 = g.getClip();
        g.clip(hd);                                   // flat shadow on the right side of the face + hairline shadow
        flat(g, new Ellipse2D.Double(0.62, 0.20, 0.28, 0.62), alpha(skinD, 38));
        flat(g, new Ellipse2D.Double(0.25, 0.15, 0.50, 0.20), alpha(skinD, 42));
        g.setClip(keep2);

        // neat trimmed beard
        if ((b.extras & Bot.BEARD) != 0) {
            Path2D.Double bd = new Path2D.Double();
            bd.moveTo(0.292, 0.43);
            bd.curveTo(0.285, 0.62, 0.34, 0.74, 0.50, 0.745);
            bd.curveTo(0.66, 0.74, 0.715, 0.62, 0.708, 0.43);
            bd.lineTo(0.682, 0.51);
            bd.curveTo(0.655, 0.545, 0.60, 0.55, 0.50, 0.535);
            bd.curveTo(0.40, 0.55, 0.345, 0.545, 0.318, 0.51);
            bd.closePath();
            soft(g, bd, b.hair);
            g.setColor(alpha(hairL, 90));
            g.setStroke(new BasicStroke(0.012f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new QuadCurve2D.Double(0.37, 0.63, 0.43, 0.70, 0.50, 0.71));
        }

        // cheeks
        g.setColor(new Color(240, 110, 110, light ? 60 : 0));
        g.fill(new Ellipse2D.Double(0.318, 0.525, 0.09, 0.05));
        g.fill(new Ellipse2D.Double(0.592, 0.525, 0.09, 0.05));

        // eyes (flat almond shapes with a light glint), lashes for the long-haired characters, fine eyebrows
        for (int i = 0; i < 2; i++) {
            double cx = i == 0 ? 0.405 : 0.595, cy = 0.450, s = i == 0 ? 1 : -1;
            g.setColor(new Color(0x231712));
            g.fill(new Ellipse2D.Double(cx - 0.026, cy - 0.030, 0.052, 0.062));
            g.setColor(Color.WHITE);
            g.fill(new Ellipse2D.Double(cx - 0.012, cy - 0.022, 0.016, 0.016));
            g.setColor(alpha(new Color(0x231712), 220));
            g.setStroke(new BasicStroke(0.012f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new QuadCurve2D.Double(cx - 0.042, cy - 0.006, cx, cy - 0.050, cx + 0.042, cy - 0.006));
            if (female) {
                g.setStroke(new BasicStroke(0.010f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Double(cx + 0.040 * s * -1, cy - 0.008, cx + 0.054 * s * -1, cy - 0.024));
            }
            g.setColor(mix(b.hair, Color.BLACK, 0.30f));
            g.setStroke(new BasicStroke(0.018f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new QuadCurve2D.Double(cx - 0.048 * s, cy - 0.062, cx, cy - 0.090, cx + 0.050 * s, cy - 0.070));
        }

        // nose (soft shadow stroke) and a calm closed smile
        g.setColor(alpha(mix(b.skin, new Color(0x4A230E), 0.50f), 190));
        g.setStroke(new BasicStroke(0.014f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new QuadCurve2D.Double(0.497, 0.485, 0.528, 0.535, 0.490, 0.548));
        Color lip = female ? new Color(0xB8324A) : mix(b.skin, new Color(0x7A2A2A), 0.55f);
        if (female) {                                 // lipstick
            Path2D.Double lp = new Path2D.Double();
            lp.moveTo(0.435, 0.592); lp.quadTo(0.47, 0.578, 0.50, 0.588); lp.quadTo(0.53, 0.578, 0.565, 0.592);
            lp.quadTo(0.50, 0.640, 0.435, 0.592); lp.closePath();
            flat(g, lp, lip);
        } else {
            g.setColor(lip);
            g.setStroke(new BasicStroke(0.016f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new QuadCurve2D.Double(0.436, 0.588, 0.50, 0.632, 0.564, 0.588));
        }

        // hair (front)
        Path2D.Double cap = new Path2D.Double();
        cap.moveTo(0.285, 0.44);
        cap.curveTo(0.235, 0.08, 0.765, 0.08, 0.715, 0.44);
        cap.lineTo(0.690, 0.35);
        cap.curveTo(0.64, 0.26, 0.36, 0.26, 0.310, 0.35);
        cap.closePath();
        g.setStroke(new BasicStroke(0.016f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (b.hairStyle) {
            case 1: {   // side-swept quiff
                Path2D.Double q = new Path2D.Double();
                q.moveTo(0.285, 0.44);
                q.curveTo(0.17, 0.14, 0.50, -0.02, 0.755, 0.17);
                q.curveTo(0.80, 0.27, 0.735, 0.37, 0.715, 0.44);
                q.lineTo(0.690, 0.35);
                q.curveTo(0.60, 0.19, 0.42, 0.22, 0.310, 0.36);
                q.closePath();
                soft(g, q, b.hair);
                g.setColor(alpha(hairL, 150));
                g.draw(new QuadCurve2D.Double(0.37, 0.16, 0.50, 0.08, 0.65, 0.13));
                break;
            }
            case 2: {   // wavy, voluminous
                Area a = new Area(cap);
                a.add(new Area(new Ellipse2D.Double(0.230, 0.13, 0.20, 0.23)));
                a.add(new Area(new Ellipse2D.Double(0.350, 0.04, 0.23, 0.21)));
                a.add(new Area(new Ellipse2D.Double(0.490, 0.05, 0.23, 0.22)));
                a.add(new Area(new Ellipse2D.Double(0.585, 0.15, 0.19, 0.25)));
                soft(g, a, b.hair);
                g.setColor(alpha(hairL, 130));
                g.draw(new Arc2D.Double(0.37, 0.07, 0.17, 0.12, 40, 100, Arc2D.OPEN));
                g.draw(new Arc2D.Double(0.51, 0.08, 0.17, 0.12, 40, 100, Arc2D.OPEN));
                break;
            }
            case 3: {   // curly
                Area a = new Area(cap);
                for (int deg = 185; deg <= 355; deg += 17) {
                    double r = Math.toRadians(deg);
                    double cx = 0.50 + 0.235 * Math.cos(r), cy = 0.345 + 0.225 * Math.sin(r);
                    a.add(new Area(new Ellipse2D.Double(cx - 0.062, cy - 0.062, 0.124, 0.124)));
                }
                soft(g, a, b.hair);
                g.setColor(alpha(hairL, 120));
                for (int deg = 215; deg <= 330; deg += 28) {
                    double r = Math.toRadians(deg);
                    double cx = 0.50 + 0.225 * Math.cos(r), cy = 0.345 + 0.215 * Math.sin(r);
                    g.draw(new Arc2D.Double(cx - 0.03, cy - 0.03, 0.06, 0.06, 60, 110, Arc2D.OPEN));
                }
                break;
            }
            case 4: {   // spiky
                Path2D.Double sp = new Path2D.Double();
                sp.moveTo(0.285, 0.44);
                sp.lineTo(0.240, 0.23); sp.lineTo(0.262, 0.10); sp.lineTo(0.33, 0.18);
                sp.lineTo(0.372, 0.03); sp.lineTo(0.44, 0.15); sp.lineTo(0.50, 0.04);
                sp.lineTo(0.56, 0.15); sp.lineTo(0.628, 0.03); sp.lineTo(0.67, 0.18);
                sp.lineTo(0.738, 0.10); sp.lineTo(0.760, 0.23); sp.lineTo(0.715, 0.44);
                sp.lineTo(0.690, 0.35);
                sp.curveTo(0.64, 0.26, 0.36, 0.26, 0.310, 0.35);
                sp.closePath();
                soft(g, sp, b.hair);
                g.setColor(alpha(hairL, 160));
                g.draw(new Line2D.Double(0.38, 0.12, 0.40, 0.18));
                g.draw(new Line2D.Double(0.52, 0.10, 0.54, 0.16));
                break;
            }
            case 5: {   // long hair with a centre-side fringe
                Path2D.Double f = new Path2D.Double();
                f.moveTo(0.272, 0.56);
                f.curveTo(0.18, 0.08, 0.82, 0.08, 0.728, 0.56);
                f.lineTo(0.700, 0.40);
                f.curveTo(0.64, 0.30, 0.52, 0.24, 0.45, 0.22);
                f.curveTo(0.40, 0.31, 0.34, 0.35, 0.300, 0.40);
                f.closePath();
                soft(g, f, b.hair);
                g.setColor(alpha(hairL, 160));
                g.draw(new QuadCurve2D.Double(0.31, 0.27, 0.50, 0.15, 0.69, 0.27));
                break;
            }
            default: {
                soft(g, cap, b.hair);
                g.setColor(alpha(hairL, 150));
                g.draw(new QuadCurve2D.Double(0.36, 0.25, 0.46, 0.17, 0.60, 0.23));
            }
        }
        if ((b.extras & Bot.CROWN) != 0) {
            Path2D.Double c = new Path2D.Double();
            c.moveTo(0.32, 0.22); c.lineTo(0.30, 0.06); c.lineTo(0.41, 0.15);
            c.lineTo(0.50, 0.03); c.lineTo(0.59, 0.15); c.lineTo(0.70, 0.06);
            c.lineTo(0.68, 0.22); c.closePath();
            soft(g, c, GOLD);
        }

        // thin round glasses
        if ((b.extras & Bot.GLASSES) != 0) {
            Color fr = new Color(0x2B2F45);
            for (int i = 0; i < 2; i++) {
                Ellipse2D.Double lens = new Ellipse2D.Double((i == 0 ? 0.405 : 0.595) - 0.078, 0.450 - 0.078, 0.156, 0.156);
                g.setColor(new Color(210, 235, 255, 55));
                g.fill(lens);
                g.setColor(alpha(Color.WHITE, 130));
                g.setStroke(new BasicStroke(0.012f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Arc2D.Double(lens.x + 0.02, lens.y + 0.02, 0.116, 0.116, 110, 50, Arc2D.OPEN));
                g.setColor(fr);
                g.setStroke(new BasicStroke(0.016f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(lens);
            }
            g.draw(new Line2D.Double(0.483, 0.43, 0.517, 0.43));
            g.draw(new Line2D.Double(0.327, 0.43, 0.290, 0.41));
            g.draw(new Line2D.Double(0.673, 0.43, 0.710, 0.41));
        }
        g.dispose();

        // polished gold ring (drawn without the circle clip, but inside the original Swing clip)
        Graphics2D r = (Graphics2D) g0.create();
        RoyalGambit.aa(r);
        r.translate(x, y);
        float rw = Math.max(1.6f, d / 28f);
        r.setPaint(new GradientPaint(0, 0, GOLD_LIGHT, d, d, GOLD.darker()));
        r.setStroke(new BasicStroke(rw));
        r.draw(new Ellipse2D.Double(rw / 2, rw / 2, d - rw, d - rw));
        r.setColor(alpha(Color.WHITE, 110));
        r.setStroke(new BasicStroke(Math.max(0.8f, rw / 4f)));
        double in = rw * 1.05;
        r.draw(new Ellipse2D.Double(in, in, d - 2 * in, d - 2 * in));
        r.dispose();
    }
    // ==== AVATAR-END

    // ---- small colour helpers for the picker ----
    public static Color mix(Color a, Color b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        return new Color(Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                         Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                         Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    /** Soft layered shadow / glow under a rounded rectangle. */
    static void softShadow(Graphics2D g, RoundRectangle2D.Float r, int spread, int alphaEach) {
        softGlow(g, r, spread, alphaEach, new Color(5, 10, 35), spread / 2f);
    }

    public static void softGlow(Graphics2D g, RoundRectangle2D.Float r, int spread, int alphaEach, Color c, float dy) {
        for (int i = spread; i >= 1; i--) {
            g.setColor(alpha(c, alphaEach));
            g.fill(new RoundRectangle2D.Float(r.x - i, r.y - i + dy, r.width + 2 * i, r.height + 2 * i, r.arcwidth + i, r.archeight + i));
        }
    }

    public static final Color DARK_GOLD_TEXT = new Color(0x2A1E08);
    public static final Color PANEL_TEXT     = new Color(0xD9DDF5);

    // =====================================================================
    //  Title with the last word in gold
    // =====================================================================
    static class TwoToneTitle extends JComponent {
        private static final long serialVersionUID = 1L;
        final String text;
        TwoToneTitle(String text) {
            this.text = text;
            setPreferredSize(new Dimension(300, 46));
            setMaximumSize(new Dimension(Short.MAX_VALUE, 46));
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            g.setFont(Lang.font(RoyalGambit.SERIF, Font.BOLD, 32));
            FontMetrics fm = g.getFontMetrics();
            int cut = text.lastIndexOf(' ') + 1;
            String a = text.substring(0, cut), b = text.substring(cut);
            int wa = fm.stringWidth(a), wb = fm.stringWidth(b);
            int x = (getWidth() - wa - wb) / 2, y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
            g.setColor(new Color(0, 0, 0, 120));
            g.drawString(a, x, y + 2); g.drawString(b, x + wa, y + 2);
            g.setColor(Color.WHITE);
            g.drawString(a, x, y);
            g.setPaint(new GradientPaint(0, y - fm.getAscent(), GOLD_LIGHT, 0, y, GOLD));
            g.drawString(b, x + wa, y);
            g.dispose();
        }
    }

    // =====================================================================
    //  Centered text flanked by fading gold lines
    // =====================================================================
    static class RuleText extends JComponent {
        private static final long serialVersionUID = 1L;
        final String text;
        RuleText(String text) {
            this.text = text;
            setPreferredSize(new Dimension(300, 26));
            setMaximumSize(new Dimension(Short.MAX_VALUE, 26));
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            g.setFont(Lang.font(RoyalGambit.SANS, Font.PLAIN, 16));
            FontMetrics fm = g.getFontMetrics();
            int w = getWidth(), cy = getHeight() / 2, tw = fm.stringWidth(text);
            int x = (w - tw) / 2;
            g.setColor(PANEL_TEXT);
            g.drawString(text, x, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            int len = Math.max(0, Math.min(150, x - 28));
            g.setPaint(new GradientPaint(x - 14 - len, 0, alpha(GOLD, 0), x - 14, 0, alpha(GOLD_LIGHT, 230)));
            g.fillRect(x - 14 - len, cy, len, 2);
            g.setPaint(new GradientPaint(x + tw + 14, 0, alpha(GOLD_LIGHT, 230), x + tw + 14 + len, 0, alpha(GOLD, 0)));
            g.fillRect(x + tw + 14, cy, len, 2);
            g.dispose();
        }
    }

    // =====================================================================
    //  Bot card: glossy lavender glass tile; the selected one glows gold with a check badge
    // =====================================================================
    public static class BotCard extends JComponent {
        private static final long serialVersionUID = 1L;
        final Bot bot;
        boolean selected, hover;
        BotCard(Bot b) {
            this.bot = b;
            setPreferredSize(new Dimension(270, 70));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), h = getHeight(), m = 6;
            RoundRectangle2D.Float rr = new RoundRectangle2D.Float(m, m, w - 2 * m, h - 2 * m - 1, 22, 22);

            if (selected) softGlow(g, rr, 6, 16, GOLD_LIGHT, 0);
            else softShadow(g, rr, 3, 10);

            Color top, bottom;
            if (selected) { top = new Color(0xFFF6E0); bottom = new Color(0xF5D98F); }
            else {
                top = mix(new Color(0xE6E8FA), Color.WHITE, hover ? 0.35f : 0f);
                bottom = mix(new Color(0xBBC1E4), Color.WHITE, hover ? 0.30f : 0f);
            }
            g.setPaint(new GradientPaint(0, rr.y, top, 0, rr.y + rr.height, bottom));
            g.fill(rr);

            Shape old = g.getClip();                                  // glossy sheen on the upper half
            g.clip(rr);
            g.setPaint(new GradientPaint(0, rr.y, new Color(255, 255, 255, 120), 0, rr.y + rr.height * 0.55f, new Color(255, 255, 255, 0)));
            g.fillRect(m, (int) rr.y, w, (int) (rr.height * 0.6f));
            g.setClip(old);

            g.setColor(selected ? GOLD_LIGHT : new Color(255, 255, 255, hover ? 230 : 140));
            g.setStroke(new BasicStroke(selected ? 2.6f : 1.3f));
            g.draw(rr);

            int d = h - 2 * m - 12, ax = m + 10, ay = (h - d) / 2;
            g.setColor(alpha(bot.bg, 90));
            g.fill(new Ellipse2D.Double(ax - 3, ay - 3, d + 6, d + 6));
            drawAvatar(g, bot, ax, ay, d);

            int tx = ax + d + 14, right = w - m - (selected ? 46 : 14);
            g.setColor(selected ? new Color(0x3B2A0A) : INK);
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 16));
            g.drawString(fit(g, Lang.tr(bot.name), right - tx), tx, h / 2 - 2);
            g.setColor(selected ? new Color(0x6B4E1E) : INK_SOFT);
            g.setFont(Lang.font(RoyalGambit.SANS, Font.PLAIN, 13));
            String tag = trTag(bot.tagline);
            Font tf = g.getFont();
            FontMetrics tfm = g.getFontMetrics();
            while (tfm.stringWidth(tag) > right - tx && tf.getSize() > 9) {   // longer translations shrink to fit
                tf = tf.deriveFont(tf.getSize2D() - 1f);
                g.setFont(tf);
                tfm = g.getFontMetrics();
            }
            g.drawString(tag, tx, h / 2 + 16);

            if (selected) {
                int bd = 26, bx = w - m - 14 - bd, by = (h - bd) / 2;
                g.setPaint(new GradientPaint(0, by, GOLD_LIGHT, 0, by + bd, GOLD.darker()));
                g.fill(new Ellipse2D.Double(bx, by, bd, bd));
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                Path2D.Double ck = new Path2D.Double();
                double cx = bx + bd / 2.0, cy = by + bd / 2.0;
                ck.moveTo(cx - 5, cy + 0.5); ck.lineTo(cx - 1.5, cy + 4); ck.lineTo(cx + 5.2, cy - 3.4);
                g.draw(ck);
            }
            g.dispose();
        }
        private static String fit(Graphics2D g, String s, int maxW) {
            FontMetrics fm = g.getFontMetrics();
            if (fm.stringWidth(s) <= maxW) return s;
            while (s.length() > 1 && fm.stringWidth(s + "…") > maxW) s = s.substring(0, s.length() - 1);
            return s + "…";
        }
    }

    // =====================================================================
    //  "DIFFICULTY" heading with a small gold bar-chart icon
    // =====================================================================
    static class DiffTitle extends JComponent {
        private static final long serialVersionUID = 1L;
        final String text;
        DiffTitle(String text) {
            this.text = text;
            setPreferredSize(new Dimension(200, 26));
            setMaximumSize(new Dimension(Short.MAX_VALUE, 26));
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 15));
            FontMetrics fm = g.getFontMetrics();
            int iw = 16, gap = 8, tw = fm.stringWidth(text);
            int x = (getWidth() - iw - gap - tw) / 2, h = getHeight(), base = h / 2 + 7;
            g.setColor(GOLD);
            for (int i = 0; i < 3; i++) {
                int bh = 6 + i * 4;
                g.fill(new RoundRectangle2D.Float(x + i * 6, base - bh, 4, bh, 2, 2));
            }
            g.setColor(GOLD_LIGHT);
            g.drawString(text, x + iw + gap, (h - fm.getHeight()) / 2 + fm.getAscent());
            g.dispose();
        }
    }

    // =====================================================================
    //  Difficulty pills: dark glass pills with stars; a gold thumb slides to the chosen one
    // =====================================================================
    static class DifficultyBar extends JComponent {
        private static final long serialVersionUID = 1L;
        int sel;
        float pos;                       // animated thumb position (0..3)
        final Consumer<Integer> onChange;
        final javax.swing.Timer anim;
        final boolean[] hoverSeg = new boolean[DIFFICULTIES.length];
        static final int GAP = 16;

        DifficultyBar(int initial, Consumer<Integer> onChange) {
            this.sel = initial; this.pos = initial; this.onChange = onChange;
            setPreferredSize(new Dimension(480, 46));
            setMaximumSize(new Dimension(Short.MAX_VALUE, 46));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFocusable(true);
            anim = new javax.swing.Timer(14, e -> {
                pos += (sel - pos) * 0.3f;
                if (Math.abs(sel - pos) < 0.01f) { pos = sel; ((javax.swing.Timer) e.getSource()).stop(); }
                repaint();
            });
            MouseAdapter ma = new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) { requestFocusInWindow(); select(segAt(e.getX())); }
                @Override public void mouseMoved(MouseEvent e) { setHover(segAt(e.getX())); }
                @Override public void mouseExited(MouseEvent e) { setHover(-1); }
            };
            addMouseListener(ma);
            addMouseMotionListener(ma);
            addKeyListener(new KeyAdapter() {
                @Override public void keyPressed(KeyEvent e) {
                    if (e.getKeyCode() == KeyEvent.VK_LEFT) select(sel - 1);
                    else if (e.getKeyCode() == KeyEvent.VK_RIGHT) select(sel + 1);
                }
            });
        }
        private float segW() { int n = DIFFICULTIES.length; return (getWidth() - 2f - GAP * (n - 1)) / n; }
        private int segAt(int x) {
            return Math.max(0, Math.min(DIFFICULTIES.length - 1, (int) ((x - 1) / (segW() + GAP))));
        }
        private void setHover(int i) {
            for (int k = 0; k < hoverSeg.length; k++) hoverSeg[k] = k == i;
            repaint();
        }
        void select(int i) {
            i = Math.max(0, Math.min(DIFFICULTIES.length - 1, i));
            if (i == sel) return;
            sel = i;
            onChange.accept(i);
            anim.start();
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int h = getHeight(), n = DIFFICULTIES.length;
            float sw = segW();
            for (int i = 0; i < n; i++) {                              // dark pills
                RoundRectangle2D.Float r = new RoundRectangle2D.Float(1 + i * (sw + GAP), 1, sw, h - 3, h, h);
                g.setPaint(new GradientPaint(0, 0, new Color(0x22306F), 0, h, new Color(0x111B48)));
                g.fill(r);
                g.setColor(hoverSeg[i] ? alpha(GOLD_LIGHT, 230) : alpha(GOLD, 100));
                g.setStroke(new BasicStroke(hoverSeg[i] ? 1.8f : 1.2f));
                g.draw(r);
            }
            float tx = 1 + pos * (sw + GAP);                           // gold thumb
            RoundRectangle2D.Float thumb = new RoundRectangle2D.Float(tx, 1, sw, h - 3, h, h);
            softGlow(g, thumb, 4, 14, GOLD_LIGHT, 0);
            g.setPaint(new GradientPaint(0, 1, mix(GOLD_LIGHT, Color.WHITE, 0.25f), 0, h, GOLD));
            g.fill(thumb);
            g.setColor(alpha(GOLD_LIGHT, 255));
            g.setStroke(new BasicStroke(1.4f));
            g.draw(thumb);

            for (int i = 0; i < n; i++) {
                float near = Math.max(0f, 1f - Math.abs(pos - i));
                float cx = 1 + i * (sw + GAP) + sw / 2f;
                String s = Lang.tr(DIFFICULTIES[i].toUpperCase());
                g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 13));
                FontMetrics fm = g.getFontMetrics();
                float x0 = cx - fm.stringWidth(s) / 2f;     // label only, centered (no stars)
                g.setColor(mix(Color.WHITE, DARK_GOLD_TEXT, near));
                g.drawString(s, x0, (h - fm.getHeight()) / 2f + fm.getAscent());
            }
            if (isFocusOwner()) {
                g.setColor(alpha(Color.WHITE, 150));
                g.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{3f, 3f}, 0f));
                g.draw(new RoundRectangle2D.Float(tx + 3, 4, sw - 6, h - 9, h, h));
            }
            g.dispose();
        }
    }

    // =====================================================================
    //  Info line: (i) icon + short description
    // =====================================================================
    static class InfoLine extends JComponent {
        private static final long serialVersionUID = 1L;
        String text = "";
        InfoLine() {
            setPreferredSize(new Dimension(300, 24));
            setMaximumSize(new Dimension(Short.MAX_VALUE, 24));
        }
        void setText(String t) { text = t; repaint(); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            Font f = Lang.font(RoyalGambit.SANS, Font.PLAIN, 14);
            g.setFont(f);
            FontMetrics fm = g.getFontMetrics();
            int w = getWidth(), h = getHeight(), ic = 16, gap = 8;
            while (fm.stringWidth(text) + ic + gap > w - 8 && f.getSize() > 9) {
                f = f.deriveFont(f.getSize2D() - 1f); g.setFont(f); fm = g.getFontMetrics();
            }
            int tw = fm.stringWidth(text), x = (w - tw - ic - gap) / 2, cy = h / 2;
            g.setColor(PANEL_TEXT);
            g.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Ellipse2D.Double(x + 0.7, cy - ic / 2.0 + 0.7, ic - 1.4, ic - 1.4));
            g.fill(new Ellipse2D.Double(x + ic / 2.0 - 1.1, cy - 4.4, 2.2, 2.2));
            g.draw(new Line2D.Double(x + ic / 2.0, cy - 1, x + ic / 2.0, cy + 4));
            g.drawString(text, x + ic + gap, (h - fm.getHeight()) / 2 + fm.getAscent());
            g.dispose();
        }
    }

    // =====================================================================
    //  Pill button with a vector icon: primary = glossy gold (play), ghost = dark outline (back arrow)
    // =====================================================================
    static class FlatButton extends JButton {
        private static final long serialVersionUID = 1L;
        final boolean primary;
        final int icon;                    // 0 none, 1 play triangle, 2 back arrow
        boolean hover;
        FlatButton(String t, boolean primary, int icon) {
            super(t);
            this.primary = primary; this.icon = icon;
            setContentAreaFilled(false); setFocusPainted(false); setBorderPainted(false); setOpaque(false);
            setBorder(new EmptyBorder(0, 0, 0, 0));
            setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 17));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), h = getHeight();
            boolean press = getModel().isPressed();
            RoundRectangle2D.Float r = new RoundRectangle2D.Float(3, 3, w - 6, h - 8, h, h);
            Color fg;
            if (primary) {
                softGlow(g, r, hover ? 7 : 4, hover ? 14 : 9, GOLD_LIGHT, 2);
                Color t = mix(GOLD_LIGHT, Color.WHITE, hover ? 0.4f : 0.22f), b = mix(GOLD, Color.BLACK, press ? 0.2f : 0f);
                g.setPaint(new GradientPaint(0, r.y, t, 0, r.y + r.height, b));
                g.fill(r);
                g.setPaint(new GradientPaint(0, r.y, new Color(255, 255, 255, 130), 0, r.y + r.height * 0.5f, new Color(255, 255, 255, 0)));
                g.fill(new RoundRectangle2D.Float(r.x + 2, r.y + 1, r.width - 4, r.height * 0.5f, h, h));
                g.setColor(alpha(GOLD_LIGHT, 255));
                g.setStroke(new BasicStroke(1.4f));
                g.draw(r);
                fg = DARK_GOLD_TEXT;
            } else {
                g.setPaint(new GradientPaint(0, r.y, new Color(0x1A2662), 0, r.y + r.height, new Color(0x0E1640)));
                g.fill(r);
                g.setColor(hover ? GOLD_LIGHT : alpha(GOLD, 190));
                g.setStroke(new BasicStroke(1.8f));
                g.draw(r);
                fg = hover ? Color.WHITE : CREAM;
            }
            g.setFont(getFont());
            FontMetrics fm = g.getFontMetrics();
            int iw = icon == 0 ? 0 : 18, gap = icon == 0 ? 0 : 12;
            int x = (w - iw - gap - fm.stringWidth(getText())) / 2, cy = h / 2 - 1;
            g.setColor(fg);
            if (icon == 1) {
                Path2D.Double tri = new Path2D.Double();
                tri.moveTo(x, cy - 9); tri.lineTo(x + 16, cy); tri.lineTo(x, cy + 9); tri.closePath();
                g.fill(tri);
            } else if (icon == 2) {
                g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Double(x + 1, cy, x + 17, cy));
                g.draw(new Line2D.Double(x + 1, cy, x + 8, cy - 7));
                g.draw(new Line2D.Double(x + 1, cy, x + 8, cy + 7));
            }
            g.drawString(getText(), x + iw + gap, (h - 2 - fm.getHeight()) / 2 + fm.getAscent());
            g.dispose();
        }
    }

    static int levelIndex() {
        for (int i = 0; i < DIFFICULTIES.length; i++) if (DIFFICULTIES[i].equals(level)) return i;
        return 0;
    }

    static void onPlayVsBot(Component parent, String player) {
        Window w = parent instanceof Window ? (Window) parent : SwingUtilities.getWindowAncestor(parent);
        if (w instanceof Page) { ((Page) w).showBotPicker(); return; }   // shown inside the main Royal Gambit window

        // fallback (no main window): separate dialog
        Rectangle scr = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        JDialog d = dialog(parent, "Player vs Bot", 700, Math.min(800, scr.height - 20), false);
        buildBotPicker((JPanel) d.getContentPane(), parent, player, d::dispose, null);
        d.setVisible(true);
    }

    /** Fills p with the bot picker. close runs right before the game starts; back (may be null) adds a BACK button. */
    static void buildBotPicker(JPanel p, Component parent, String player, Runnable close, Runnable back) {
        JPanel north = new JPanel();
        north.setOpaque(false);
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
        north.setBorder(new EmptyBorder(0, 0, 12, 0));
        TwoToneTitle title = new TwoToneTitle(Lang.tr("CHOOSE YOUR OPPONENT"));
        RuleText sub = new RuleText(Lang.tr("Pick a bot, then pick a difficulty"));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);
        north.add(title);
        north.add(sub);
        p.add(north, BorderLayout.NORTH);

        // bot grid (scrollable)
        JPanel grid = new JPanel(new GridLayout(0, 2, 4, 0));
        grid.setOpaque(false);
        BotCard[] cards = new BotCard[BOTS.length];
        for (int i = 0; i < BOTS.length; i++) {
            final BotCard card = new BotCard(BOTS[i]);
            card.selected = BOTS[i] == bot;
            card.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) {
                    bot = card.bot;
                    for (BotCard c : cards) { if (c != null) { c.selected = c == card; c.repaint(); } }
                }
            });
            cards[i] = card;
            grid.add(card);
        }
        JPanel gridWrap = new JPanel(new BorderLayout());
        gridWrap.setOpaque(false);
        gridWrap.add(grid, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(gridWrap, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        HoverScrollBarUI.apply(scroll);
        p.add(scroll, BorderLayout.CENTER);

        // difficulty + actions
        JPanel south = new JPanel();
        south.setOpaque(false);
        south.setLayout(new BoxLayout(south, BoxLayout.Y_AXIS));
        south.setBorder(new EmptyBorder(14, 6, 0, 6));

        DiffTitle dl = new DiffTitle(Lang.tr("DIFFICULTY"));
        dl.setAlignmentX(Component.CENTER_ALIGNMENT);
        DifficultyBar bar = new DifficultyBar(levelIndex(), k -> level = DIFFICULTIES[k]);
        bar.setAlignmentX(Component.CENTER_ALIGNMENT);

        FlatButton start = new FlatButton(Lang.tr("START GAME"), true, 1);
        start.addActionListener(e -> {
            close.run();
            startBotGame(parent, player, bot, level);
        });
        Dimension bs = new Dimension(320, 56);                      // START GAME and BACK are stacked, same width
        start.setPreferredSize(bs);
        start.setMaximumSize(bs);
        start.setAlignmentX(Component.CENTER_ALIGNMENT);

        south.add(dl);
        south.add(Box.createVerticalStrut(12));
        south.add(bar);
        south.add(Box.createVerticalStrut(22));
        south.add(start);
        if (back != null) {
            FlatButton bk = new FlatButton(Lang.tr("BACK"), false, 2);
            bk.addActionListener(e -> back.run());
            bk.setPreferredSize(bs);
            bk.setMaximumSize(bs);
            bk.setAlignmentX(Component.CENTER_ALIGNMENT);
            south.add(Box.createVerticalStrut(8));
            south.add(bk);
        }
        p.add(south, BorderLayout.SOUTH);
    }

    // =====================================================================
    //  PLAYER VS PLAYER: Local / Global (same royal style as Player vs Bot)
    // =====================================================================
    /** Glossy lavender tile with a navy icon badge; glows gold on hover / keyboard focus. */
    public static class ModeCard extends JComponent {
        private static final long serialVersionUID = 1L;
        final String title, desc, tag;
        final boolean globe;
        boolean hover;
        boolean disabled;   // "Coming soon": dimmed, no hover glow, clicks do nothing

        int kind = -1;   // >= 0: draw menuIcon(kind) instead of the globe / two-players icon
        ModeCard[] peers;   // cards shown side by side: they share one title font size

        /** Marks this card as not available yet (see GLOBAL PLAYER in buildMatchPicker). */
        ModeCard comingSoon() {
            disabled = true;
            hover = false;
            setFocusable(false);
            setCursor(Cursor.getDefaultCursor());
            setToolTipText(Lang.tr("Online play is coming soon"));
            repaint();
            return this;
        }

        ModeCard(String title, String desc, String tag, int kind, Runnable click) {
            this(title, desc, tag, false, click);
            this.kind = kind;
        }

        ModeCard(String title, String desc, String tag, boolean globe, Runnable click) {
            this.title = title; this.desc = desc; this.tag = tag; this.globe = globe;
            setPreferredSize(new Dimension(270, 280));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFocusable(true);
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { if (!disabled) { hover = true; repaint(); } }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
                @Override public void mouseClicked(MouseEvent e) { if (disabled) return; requestFocusInWindow(); click.run(); }
            });
            addKeyListener(new KeyAdapter() {
                @Override public void keyPressed(KeyEvent e) {
                    if (disabled) return;
                    if (e.getKeyCode() == KeyEvent.VK_ENTER || e.getKeyCode() == KeyEvent.VK_SPACE) click.run();
                }
            });
            addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { repaint(); }
                @Override public void focusLost(FocusEvent e) { repaint(); }
            });
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            if (disabled) g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.55f));   // dimmed card
            int w = getWidth(), h = getHeight(), m = 8;
            boolean lit = !disabled && (hover || isFocusOwner());
            RoundRectangle2D.Float rr = new RoundRectangle2D.Float(m, m, w - 2 * m, h - 2 * m - 1, 26, 26);

            if (lit) softGlow(g, rr, 7, 15, GOLD_LIGHT, 0);
            else softShadow(g, rr, 4, 10);

            Color top = mix(new Color(0xE6E8FA), Color.WHITE, lit ? 0.35f : 0f);
            Color bottom = mix(new Color(0xBBC1E4), Color.WHITE, lit ? 0.30f : 0f);
            g.setPaint(new GradientPaint(0, rr.y, top, 0, rr.y + rr.height, bottom));
            g.fill(rr);

            Shape old = g.getClip();                                   // glossy sheen on the upper half
            g.clip(rr);
            g.setPaint(new GradientPaint(0, rr.y, new Color(255, 255, 255, 120),
                    0, rr.y + rr.height * 0.55f, new Color(255, 255, 255, 0)));
            g.fillRect(m, (int) rr.y, w, (int) (rr.height * 0.6f));
            g.setClip(old);

            g.setColor(lit ? GOLD_LIGHT : new Color(255, 255, 255, 140));
            g.setStroke(new BasicStroke(lit ? 2.6f : 1.3f));
            g.draw(rr);

            // icon badge: navy disc with a gold ring
            int bd = 88, bx = (w - bd) / 2, by = m + 24;
            double cx = bx + bd / 2.0, cy = by + bd / 2.0;
            g.setColor(alpha(GOLD, lit ? 95 : 55));
            g.fill(new Ellipse2D.Double(bx - 6, by - 6, bd + 12, bd + 12));
            g.setPaint(new GradientPaint(0, by, new Color(0x22306F), 0, by + bd, new Color(0x111B48)));
            g.fill(new Ellipse2D.Double(bx, by, bd, bd));
            g.setColor(GOLD);
            g.setStroke(new BasicStroke(2.4f));
            g.draw(new Ellipse2D.Double(bx + 1, by + 1, bd - 2, bd - 2));

            g.setColor(GOLD_LIGHT);
            g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            if (kind >= 0) {
                menuIcon(g, kind, cx, cy, 56, GOLD_LIGHT, new Color(0x111B48));
            } else if (globe) {
                double r = 25;
                g.draw(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
                g.draw(new Ellipse2D.Double(cx - r * 0.42, cy - r, r * 0.84, r * 2));
                g.draw(new Line2D.Double(cx - r, cy, cx + r, cy));
                g.draw(new Arc2D.Double(cx - r * 0.9, cy - r * 0.55, r * 1.8, r * 1.1, 0, 180, Arc2D.OPEN));
                g.draw(new Arc2D.Double(cx - r * 0.9, cy - r * 0.55, r * 1.8, r * 1.1, 180, 180, Arc2D.OPEN));
            } else {
                for (int k = -1; k <= 1; k += 2) {
                    double px = cx + k * 14;
                    g.draw(new Ellipse2D.Double(px - 7.5, cy - 22, 15, 15));
                    g.draw(new Arc2D.Double(px - 15, cy - 3, 30, 32, 0, 180, Arc2D.OPEN));
                }
            }

            // title (shrinks if a translation is long)
            // all cards in the same row share ONE font size (the smallest that fits the longest title)
            int avail = w - 2 * m - 24, fsz = 21;
            for (ModeCard c : peers == null ? new ModeCard[] { this } : peers) {
                int sz = 21;
                while (sz > 11 && g.getFontMetrics(Lang.font(RoyalGambit.SERIF, Font.BOLD, sz)).stringWidth(c.title) > avail) sz--;
                fsz = Math.min(fsz, sz);
            }
            Font tf = Lang.font(RoyalGambit.SERIF, Font.BOLD, fsz);
            g.setFont(tf);
            int ty = by + bd + 40;
            g.setColor(INK);
            centered(g, title, w / 2, ty);

            // short gold divider
            g.setPaint(new GradientPaint(w / 2f - 22, 0, alpha(GOLD, 0), w / 2f, 0, GOLD));
            g.fill(new RoundRectangle2D.Float(w / 2f - 22, ty + 11, 22, 3, 3, 3));
            g.setPaint(new GradientPaint(w / 2f, 0, GOLD, w / 2f + 22, 0, alpha(GOLD, 0)));
            g.fill(new RoundRectangle2D.Float(w / 2f, ty + 11, 22, 3, 3, 3));

            // description
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 13));
            g.setColor(INK_SOFT);
            int y = ty + 36;
            for (String line : wrap(desc, g.getFontMetrics(), w - 2 * m - 36)) { centered(g, line, w / 2, y); y += 19; }

            // tag pill at the bottom
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 12));
            FontMetrics pf = g.getFontMetrics();
            int pw = pf.stringWidth(tag) + 40, ph = 28, px = (w - pw) / 2, py = h - m - 16 - ph;
            RoundRectangle2D.Float pill = new RoundRectangle2D.Float(px, py, pw, ph, ph, ph);
            g.setPaint(new GradientPaint(0, py, new Color(0x22306F), 0, py + ph, new Color(0x111B48)));
            g.fill(pill);
            g.setColor(lit ? GOLD_LIGHT : alpha(GOLD, 190));
            g.setStroke(new BasicStroke(1.4f));
            g.draw(pill);
            g.setColor(lit ? Color.WHITE : GOLD_LIGHT);
            g.drawString(tag, px + (pw - pf.stringWidth(tag)) / 2, py + (ph - pf.getHeight()) / 2 + pf.getAscent());
            g.dispose();
        }
    }

    // =====================================================================
    //  LEARN: Play a Coach / Learn Chess (same royal style as the other pickers)
    // =====================================================================
    /** Makes the ModeCards of a row share one title font size. */
    static void linkPeers(JPanel row) {
        java.util.List<ModeCard> l = new java.util.ArrayList<>();
        for (Component c : row.getComponents()) if (c instanceof ModeCard) l.add((ModeCard) c);
        ModeCard[] arr = l.toArray(new ModeCard[0]);
        for (ModeCard c : arr) c.peers = arr;
    }

    /** Fills p with the two Learn choices. close runs before a lesson opens; back adds a BACK button. */
    static void buildLearnPicker(JPanel p, Component parent, String player, Runnable close, Runnable back) {
        JPanel north = new JPanel();
        north.setOpaque(false);
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
        north.setBorder(new EmptyBorder(0, 0, 14, 0));
        TwoToneTitle title = new TwoToneTitle(Lang.tr("LEARN"));
        RuleText sub = new RuleText(Lang.tr("Choose how you want to improve"));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);
        north.add(title);
        north.add(sub);
        p.add(north, BorderLayout.NORTH);

        JPanel row = new JPanel(new GridLayout(1, 3, 18, 0));
        row.setOpaque(false);
        row.add(new ModeCard(Lang.tr("PLAY A COACH"),
                "",
                Lang.tr("COACH GAME"), 4, () -> {
                    Window w = parent instanceof Window ? (Window) parent : SwingUtilities.getWindowAncestor(parent);
                    if (w instanceof Page) ((Page) w).showCoachPicker();
                }));
        row.add(new ModeCard(Lang.tr("LEARN CHESS"),
                "",
                Lang.tr("LESSONS"), 3, () -> {
                    Window w = parent instanceof Window ? (Window) parent : SwingUtilities.getWindowAncestor(parent);
                    close.run();
                    hideMenuWhile(w, () -> ChessTutorial.show(w, () -> { }));
                }));
        row.add(new ModeCard(Lang.tr("CHESS PUZZLE"),
                "",
                Lang.tr("10 STAGES"), 2, () -> {
                    Window w = parent instanceof Window ? (Window) parent : SwingUtilities.getWindowAncestor(parent);
                    if (w instanceof Page) ((Page) w).showPuzzleFromLearn();
                }));
        linkPeers(row);
        p.add(row, BorderLayout.CENTER);

        JPanel south = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        south.setOpaque(false);
        south.setBorder(new EmptyBorder(12, 0, 0, 0));
        if (back != null) {
            FlatButton bk = new FlatButton(Lang.tr("BACK"), false, 2);
            bk.addActionListener(e -> back.run());
            bk.setPreferredSize(new Dimension(170, 56));
            south.add(bk);
        }
        p.add(south, BorderLayout.SOUTH);
    }

    /** Fills p with the coach picker: Wise Chess Master + a level drop-down (with Elo). close runs right before the game starts. */
    static void buildCoachPicker(JPanel p, Component parent, String player, Runnable close, Runnable back) {
        JPanel north = new JPanel();
        north.setOpaque(false);
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
        north.setBorder(new EmptyBorder(0, 0, 14, 0));
        TwoToneTitle title = new TwoToneTitle(Lang.tr("CHOOSE YOUR COACH"));
        RuleText sub = new RuleText(Lang.tr("Higher levels play stronger moves"));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);
        north.add(title);
        north.add(sub);
        p.add(north, BorderLayout.NORTH);

        // coach card (always selected: there is only one coach)
        JPanel cardHolder = new JPanel(new BorderLayout());
        cardHolder.setOpaque(false);
        Dimension cardSize = new Dimension(380, 70);
        cardHolder.setPreferredSize(cardSize);
        cardHolder.setMaximumSize(cardSize);
        cardHolder.setAlignmentX(Component.CENTER_ALIGNMENT);

        InfoLine info = new InfoLine();
        info.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel iq = lbl("", 18, Font.BOLD, GOLD_LIGHT, RoyalGambit.SANS);

        Runnable refresh = () -> {
            BotCard card = new BotCard(coachSel.look);
            card.selected = true;
            card.setPreferredSize(cardSize);
            cardHolder.removeAll();
            cardHolder.add(card, BorderLayout.CENTER);
            cardHolder.revalidate();
            cardHolder.repaint();
            iq.setText("Elo " + coachSel.rating);
            info.setText(Lang.tr(coachSel.look.tagline.substring(coachSel.look.tagline.indexOf(" - ") + 3)));
        };

        // level drop-down
        JComboBox<Coach> cb = new JComboBox<>(COACHES);
        cb.setUI(new GoldComboUI());
        cb.setSelectedItem(coachSel);
        cb.setMaximumRowCount(4);
        cb.setBackground(BG_LIGHT);
        cb.setForeground(CREAM);
        cb.setBorder(BorderFactory.createLineBorder(alpha(GOLD, 170), 1));
        cb.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                                    boolean sel, boolean focus) {
                super.getListCellRendererComponent(list, value, index, sel, focus);
                Coach c = (Coach) value;
                setText(Lang.tr(coachLevelName(c)) + "  -  Elo " + c.rating);
                setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 15));
                setOpaque(true);
                setBackground(sel ? GOLD : BG_LIGHT);
                setForeground(sel ? INK : CREAM);
                setBorder(new EmptyBorder(6, 14, 6, 10));
                return this;
            }
        });
        cb.addActionListener(e -> { coachSel = (Coach) cb.getSelectedItem(); refresh.run(); });
        Dimension cbSize = new Dimension(250, 40);
        cb.setPreferredSize(cbSize);
        cb.setMaximumSize(cbSize);

        JLabel lvlCaption = lbl(Lang.tr("LEVEL"), 15, Font.BOLD, GOLD_LIGHT, RoyalGambit.SANS);
        JPanel levelRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        levelRow.setOpaque(false);
        levelRow.add(lvlCaption);
        levelRow.add(cb);
        levelRow.setAlignmentX(Component.CENTER_ALIGNMENT);
        levelRow.setMaximumSize(new Dimension(Short.MAX_VALUE, 46));

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        center.add(Box.createVerticalStrut(10));
        center.add(cardHolder);
        center.add(Box.createVerticalStrut(22));
        center.add(levelRow);
        center.add(Box.createVerticalStrut(12));
        center.add(info);
        p.add(center, BorderLayout.CENTER);
        refresh.run();

        JPanel south = new JPanel();
        south.setOpaque(false);
        south.setLayout(new BoxLayout(south, BoxLayout.Y_AXIS));
        south.setBorder(new EmptyBorder(14, 6, 0, 6));
        FlatButton start = new FlatButton(Lang.tr("START GAME"), true, 1);
        start.addActionListener(e -> {
            close.run();
            startCoachGame(parent, player, coachSel);
        });
        Dimension bs = new Dimension(320, 56);
        start.setPreferredSize(bs);
        start.setMaximumSize(bs);
        start.setAlignmentX(Component.CENTER_ALIGNMENT);
        south.add(start);
        if (back != null) {
            FlatButton bk = new FlatButton(Lang.tr("BACK"), false, 2);
            bk.addActionListener(e -> back.run());
            bk.setPreferredSize(bs);
            bk.setMaximumSize(bs);
            bk.setAlignmentX(Component.CENTER_ALIGNMENT);
            south.add(Box.createVerticalStrut(8));
            south.add(bk);
        }
        p.add(south, BorderLayout.SOUTH);
    }

    static void onPlayVsPlayer(Component parent, String player) {
        Window w = parent instanceof Window ? (Window) parent : SwingUtilities.getWindowAncestor(parent);
        if (w instanceof Page) { ((Page) w).showMatchPicker(); return; }   // shown inside the main Royal Gambit window

        // fallback (no main window): separate dialog
        JDialog d = dialog(parent, "Player vs Player", 680, 520, false);
        buildMatchPicker((JPanel) d.getContentPane(), parent, player, d::dispose, null);
        d.setVisible(true);
    }

    /** Fills p with the match-type picker. close runs right before the match starts; back (may be null) adds a BACK button. */
    static void buildMatchPicker(JPanel p, Component parent, String player, Runnable close, Runnable back) {
        JPanel north = new JPanel();
        north.setOpaque(false);
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
        north.setBorder(new EmptyBorder(0, 0, 14, 0));
        TwoToneTitle title = new TwoToneTitle(Lang.tr("CHOOSE MATCH TYPE"));
        RuleText sub = new RuleText(Lang.tr("Play with a friend or find a rival online"));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);
        north.add(title);
        north.add(sub);
        p.add(north, BorderLayout.NORTH);

        JPanel row = new JPanel(new GridLayout(1, 2, 18, 0));
        row.setOpaque(false);
        row.add(new ModeCard(Lang.tr("LOCAL PLAYER"), Lang.tr("Two players share this device and take turns."),
                Lang.tr("SAME DEVICE"), false, () -> { close.run(); startLocal(parent, player); }));
        // Online matchmaking is not built yet: shown dimmed with a COMING SOON tag (clicks do nothing).
        // When the server is ready, remove .comingSoon(), change the tag back to "ONLINE", and the card works again.
        row.add(new ModeCard(Lang.tr("GLOBAL PLAYER"), Lang.tr("Online matches are on the way. Stay tuned!"),
                Lang.tr("COMING SOON"), true, () -> { close.run(); searchGlobal(parent, player); }).comingSoon());
        linkPeers(row);
        p.add(row, BorderLayout.CENTER);

        JPanel south = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        south.setOpaque(false);
        south.setBorder(new EmptyBorder(12, 0, 0, 0));
        if (back != null) {
            FlatButton bk = new FlatButton(Lang.tr("BACK"), false, 2);
            bk.addActionListener(e -> back.run());
            bk.setPreferredSize(new Dimension(170, 56));
            south.add(bk);
        }
        p.add(south, BorderLayout.SOUTH);
    }

    static void startLocal(Component parent, String player) {
        String p1 = Lang.tr("Player 1"), p2 = Lang.tr("Player 2");
        JTextField white = new JTextField(player == null || player.isEmpty() ? p1 : player, 16);
        JTextField black = new JTextField(p2, 16);
        JPanel form = new JPanel(new GridLayout(4, 1, 0, 4));
        form.add(new JLabel(Lang.tr("White player name:")));
        form.add(white);
        form.add(new JLabel(Lang.tr("Black player name:")));
        form.add(black);
        Object[] opts = { Lang.tr("OK"), Lang.tr("Cancel") };
        int ok = JOptionPane.showOptionDialog(parent, form, Lang.tr("Local match"),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE, null, opts, opts[0]);
        if (ok != 0) return;
        String w = white.getText().trim().isEmpty() ? p1 : white.getText().trim();
        String b = black.getText().trim().isEmpty() ? p2 : black.getText().trim();
        startLocalGame(parent, w, b);
    }

    /**
     * Animated matchmaking card: you on the left, a sonar-scanning "?" slot on the right,
     * a live status line with fading dots, and an elapsed-time counter. On success the slot
     * pops in with the rival's initial and name.
     */
    static class MatchPulse extends JComponent {
        private static final long serialVersionUID = 1L;
        final String me;
        final String[] pool;
        final long t0 = System.currentTimeMillis();
        String rival;           // null while searching
        long foundAt;

        MatchPulse(String me, String[] pool) {
            this.me = me;
            this.pool = pool;
            setOpaque(false);
            setPreferredSize(new Dimension(400, 230));
        }

        void found(String name) { rival = name; foundAt = System.currentTimeMillis(); }

        private void avatar(Graphics2D g, int cx, int cy, int r, String letter, boolean solid) {
            g.setPaint(new RadialGradientPaint(cx, cy, r + 16, new float[] { 0.55f, 1f },
                    new Color[] { goldA(solid ? 80 : 30), goldA(0) }));
            g.fill(new Ellipse2D.Double(cx - r - 16, cy - r - 16, 2 * r + 32, 2 * r + 32));
            g.setPaint(new GradientPaint(cx, cy - r, new Color(0x263A66), cx, cy + r, new Color(0x0D172F)));
            g.fill(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
            g.setColor(solid ? GOLD_LIGHT : goldA(160));
            g.setStroke(new BasicStroke(solid ? 2.5f : 1.6f));
            g.draw(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
            g.setFont(Lang.font(RoyalGambit.SERIF, Font.BOLD, (int) (r * 0.95)));
            g.setColor(solid ? GOLD_LIGHT : goldA(210));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(letter, cx - fm.stringWidth(letter) / 2, cy + (fm.getAscent() - fm.getDescent()) / 2);
        }

        private void centered(Graphics2D g, String s, int cx, int y, int maxW) {
            FontMetrics fm = g.getFontMetrics();
            while (s.length() > 3 && fm.stringWidth(s) > maxW) s = s.substring(0, s.length() - 2) + "\u2026";
            g.drawString(s, cx - fm.stringWidth(s) / 2, y);
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            long now = System.currentTimeMillis();
            double t = (now - t0) / 1000.0;
            boolean done = rival != null;
            int w = getWidth(), cx = w / 2, cy = 76, r = 36, lx = cx - 115, rx = cx + 115;

            // sonar rings spreading from the empty rival slot
            if (!done) {
                for (int k = 0; k < 3; k++) {
                    double p = (t * 0.55 + k / 3.0) % 1.0, rr = r + 14 + p * 22;
                    g.setColor(goldA((int) ((1 - p) * 120)));
                    g.setStroke(new BasicStroke(1.6f));
                    g.draw(new Ellipse2D.Double(rx - rr, cy - rr, 2 * rr, 2 * rr));
                }
            }

            // connector: marching dots while searching, solid gold line once matched
            if (done) {
                g.setStroke(new BasicStroke(2f));
                g.setColor(GOLD_LIGHT);
            } else {
                g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f,
                        new float[] { 0.1f, 9f }, (float) ((t * 18) % 9.1)));
                g.setColor(goldA(150));
            }
            g.drawLine(rx - r - 16, cy, lx + r + 16, cy);   // drawn right-to-left so the dots travel toward the rival

            // VS badge
            g.setColor(new Color(0x0D172F));
            g.fill(new RoundRectangle2D.Double(cx - 22, cy - 14, 44, 28, 14, 14));
            g.setColor(goldA(200));
            g.setStroke(new BasicStroke(1.2f));
            g.draw(new RoundRectangle2D.Double(cx - 22, cy - 14, 44, 28, 14, 14));
            g.setFont(Lang.font(RoyalGambit.SERIF, Font.BOLD, 14));
            g.setColor(GOLD_LIGHT);
            centered(g, "VS", cx, cy + 5, 40);

            // you
            avatar(g, lx, cy, r, me.substring(0, 1).toUpperCase(), true);

            // rival slot (pops in when found)
            Graphics2D g2 = (Graphics2D) g.create();
            if (done) {
                double p = Math.min(1, (now - foundAt) / 400.0), s = 1 + 0.14 * Math.sin(p * Math.PI);
                g2.translate(rx, cy);
                g2.scale(s, s);
                g2.translate(-rx, -cy);
            }
            avatar(g2, rx, cy, r, done ? rival.substring(0, 1).toUpperCase() : "?", done);
            g2.dispose();

            // spinning arcs around the slot
            if (!done) {
                g.setColor(GOLD_LIGHT);
                g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                double a = (t * 220) % 360;
                int rr = r + 8;
                g.draw(new Arc2D.Double(rx - rr, cy - rr, 2 * rr, 2 * rr, -a, 70, Arc2D.OPEN));
                g.draw(new Arc2D.Double(rx - rr, cy - rr, 2 * rr, 2 * rr, -a + 180, 70, Arc2D.OPEN));
            }

            // names under the avatars (the right one flickers through candidates while scanning)
            int ny = cy + r + 40;
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 14));
            g.setColor(CREAM);
            centered(g, me, lx, ny, 150);
            if (done) {
                g.setColor(GOLD_LIGHT);
                centered(g, rival, rx, ny, 150);
            } else {
                g.setColor(new Color(MUTED.getRed(), MUTED.getGreen(), MUTED.getBlue(), 140));
                centered(g, pool[(int) (t * 4) % pool.length], rx, ny, 150);
            }

            // status line
            int sy = ny + 38;
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 18));
            FontMetrics fm = g.getFontMetrics();
            if (done) {
                g.setColor(GOLD_LIGHT);
                centered(g, Lang.tr("Opponent found!"), cx, sy, w - 20);
            } else {
                String base = Lang.tr("Searching for an opponent");
                int dotW = fm.stringWidth("."), total = fm.stringWidth(base) + dotW * 3;
                int x0 = (w - total) / 2, n = (int) (t * 2.5) % 4;
                g.setColor(Color.WHITE);
                g.drawString(base, x0, sy);
                for (int i = 0; i < 3; i++) {
                    g.setColor(new Color(255, 255, 255, i < n ? 255 : 55));
                    g.drawString(".", x0 + fm.stringWidth(base) + i * dotW, sy);
                }
            }

            // elapsed time
            g.setFont(Lang.font(RoyalGambit.SANS, Font.PLAIN, 13));
            g.setColor(new Color(MUTED.getRed(), MUTED.getGreen(), MUTED.getBlue(), 190));
            int sec = (int) t;
            centered(g, done ? Lang.tr("Get ready to play") : String.format("%d:%02d", sec / 60, sec % 60), cx, sy + 24, w - 20);
            g.dispose();
        }
    }

    /** Simulated matchmaking (about 3 seconds). Replace the timer body with your real online search. */
    static void searchGlobal(Component parent, String player) {
        String[] names = { "KnightRider", "QueenGambit_88", "EndgameEric", "SilentBishop", "RookieRaven", "CheckmateKai" };
        String[] tips = {
            "Tip: control the centre early.",
            "Tip: castle early to keep your king safe.",
            "Tip: develop your knights before your bishops.",
            "Tip: think twice before trading your queen." };
        final String me = (player == null || player.isEmpty()) ? "You" : player;
        final String rival = names[(int) (Math.random() * names.length)];
        final int SEARCH_MS = 3200, FOUND_HOLD_MS = 1100;

        JDialog d = dialog(parent, "Global match", 460, 430);
        JPanel p = (JPanel) d.getContentPane();
        p.add(header("GLOBAL MATCH", "Finding a worthy rival..."), BorderLayout.NORTH);

        MatchPulse pulse = new MatchPulse(me, names);
        p.add(pulse, BorderLayout.CENTER);

        JLabel tip = lbl(tips[(int) (Math.random() * tips.length)], 13, Font.ITALIC, MUTED, RoyalGambit.SANS);
        tip.setAlignmentX(Component.CENTER_ALIGNMENT);
        final javax.swing.Timer t = new javax.swing.Timer(30, null);
        OutlineButton cancel = outline("CANCEL", 170, 42, 14, () -> { t.stop(); d.dispose(); });
        cancel.setAlignmentX(Component.CENTER_ALIGNMENT);
        JPanel foot = new JPanel();
        foot.setOpaque(false);
        foot.setLayout(new BoxLayout(foot, BoxLayout.Y_AXIS));
        foot.add(tip);
        foot.add(Box.createVerticalStrut(12));
        foot.add(cancel);
        foot.setPreferredSize(new Dimension(10, 82));   // fixed height so hiding CANCEL doesn't shift the layout
        p.add(foot, BorderLayout.SOUTH);

        final long start = System.currentTimeMillis();
        final boolean[] found = { false };
        t.addActionListener(e -> {
            long el = System.currentTimeMillis() - start;
            if (!found[0] && el >= SEARCH_MS) {
                found[0] = true;
                pulse.found(rival);
                cancel.setVisible(false);
                tip.setVisible(false);
            }
            if (found[0] && el >= SEARCH_MS + FOUND_HOLD_MS) {
                t.stop();
                d.dispose();
                startGlobalGame(parent, me, rival);
                return;
            }
            pulse.repaint();
        });
        d.addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent e) { t.stop(); }
        });
        t.start();
        d.setVisible(true);
    }

    // =====================================================================
    //  CHESS PUZZLE: 10 stages
    // =====================================================================
    /** One puzzle stage: glossy tile (open), gold tile with a check (solved) or dim glass tile with a padlock (locked). */
    public static class StageCard extends JComponent {
        private static final long serialVersionUID = 1L;
        public final int idx;
        boolean hover;
        StageCard(int idx, Runnable click) {
            this.idx = idx;
            setPreferredSize(new Dimension(150, 190));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) {
                    hover = true;
                    setCursor(Cursor.getPredefinedCursor(unlocked(idx) ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                    repaint();
                }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
                @Override public void mouseClicked(MouseEvent e) {
                    if (unlocked(idx)) click.run();
                    // locked stage: Sfx plays the low "locked" tone on mouse press
                }
            });
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), h = getHeight(), m = 5;
            boolean open = unlocked(idx), done = stars[idx] > 0, lit = hover && open;
            RoundRectangle2D.Float rr = new RoundRectangle2D.Float(m, m, w - 2 * m, h - 2 * m - 1, 22, 22);

            if (lit) softGlow(g, rr, 6, 15, GOLD_LIGHT, 0);
            else if (open) softShadow(g, rr, 3, 10);

            Color top, bottom;
            if (done) { top = new Color(0xFFF6E0); bottom = new Color(0xF5D98F); }
            else if (open) {
                top = mix(new Color(0xE6E8FA), Color.WHITE, lit ? 0.35f : 0f);
                bottom = mix(new Color(0xBBC1E4), Color.WHITE, lit ? 0.30f : 0f);
            } else { top = new Color(255, 255, 255, 32); bottom = new Color(255, 255, 255, 12); }
            g.setPaint(new GradientPaint(0, rr.y, top, 0, rr.y + rr.height, bottom));
            g.fill(rr);
            if (open) {                                                // glossy sheen on the upper half
                Shape old = g.getClip();
                g.clip(rr);
                g.setPaint(new GradientPaint(0, rr.y, new Color(255, 255, 255, 120),
                        0, rr.y + rr.height * 0.55f, new Color(255, 255, 255, 0)));
                g.fillRect(m, (int) rr.y, w, (int) (rr.height * 0.6f));
                g.setClip(old);
            }
            g.setColor(done ? GOLD_LIGHT : open ? (lit ? GOLD_LIGHT : new Color(255, 255, 255, 140)) : new Color(255, 255, 255, 70));
            g.setStroke(new BasicStroke(lit || done ? 2.4f : 1.3f));
            g.draw(rr);

            // badge: number (open), check (solved) or padlock (locked)
            int bd = 50, bx = (w - bd) / 2, by = m + 14;
            double cx = bx + bd / 2.0, cy = by + bd / 2.0;
            if (done) {
                g.setPaint(new GradientPaint(0, by, GOLD_LIGHT, 0, by + bd, GOLD.darker()));
                g.fill(new Ellipse2D.Double(bx, by, bd, bd));
                g.setColor(INK);
                g.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                Path2D.Double ck = new Path2D.Double();
                ck.moveTo(cx - 10, cy + 1); ck.lineTo(cx - 3, cy + 8); ck.lineTo(cx + 11, cy - 7);
                g.draw(ck);
            } else if (open) {
                g.setColor(alpha(GOLD, lit ? 95 : 55));
                g.fill(new Ellipse2D.Double(bx - 4, by - 4, bd + 8, bd + 8));
                g.setPaint(new GradientPaint(0, by, new Color(0x22306F), 0, by + bd, new Color(0x111B48)));
                g.fill(new Ellipse2D.Double(bx, by, bd, bd));
                g.setColor(GOLD);
                g.setStroke(new BasicStroke(2.2f));
                g.draw(new Ellipse2D.Double(bx + 1, by + 1, bd - 2, bd - 2));
                g.setFont(Lang.font(RoyalGambit.SERIF, Font.BOLD, 24));
                g.setColor(GOLD_LIGHT);
                centered(g, String.valueOf(idx + 1), (int) cx, (int) cy + 9);
            } else {
                g.setColor(new Color(255, 255, 255, 24));
                g.fill(new Ellipse2D.Double(bx, by, bd, bd));
                g.setColor(new Color(255, 255, 255, 90));
                g.setStroke(new BasicStroke(1.6f));
                g.draw(new Ellipse2D.Double(bx + 1, by + 1, bd - 2, bd - 2));
                g.setColor(alpha(PANEL_TEXT, 210));
                g.fill(new RoundRectangle2D.Double(cx - 9, cy - 1, 18, 13, 4, 4));
                g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Arc2D.Double(cx - 6, cy - 13, 12, 16, 0, 180, Arc2D.OPEN));
            }

            Color ink = done ? new Color(0x3B2A0A) : open ? INK : PANEL_TEXT;
            Color soft = done ? new Color(0x6B4E1E) : open ? INK_SOFT : alpha(PANEL_TEXT, 170);

            // title: max two lines, shrinks instead of colliding with the status line
            int maxW = w - 2 * m - 18;
            String[] lines = new String[0];
            FontMetrics fm = g.getFontMetrics();
            for (int size = 14; size >= 11; size--) {
                g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, size));
                fm = g.getFontMetrics();
                lines = wrap(Lang.tr(STAGES[idx].title), fm, maxW);
                if (lines.length <= 2) break;
            }
            int lh = fm.getHeight(), regionTop = by + bd + 8, regionBot = h - m - 50;
            int y = regionTop + (regionBot - regionTop - lines.length * lh) / 2 + fm.getAscent();
            g.setColor(ink);
            for (String line : lines) { centered(g, line, w / 2, y); y += lh; }

            // status
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 11));
            g.setColor(done ? new Color(0x0A5C2B) : soft);
            centered(g, Lang.tr(!open ? "LOCKED" : done ? "COMPLETED" : "TAP TO START"), w / 2, h - m - 32);

            // stars
            for (int i = 0; i < 3; i++) {
                Shape st = starShape(w / 2.0 + (i - 1) * 25, h - m - 16, 9);
                if (i < stars[idx]) {
                    g.setColor(done ? GOLD.darker() : GOLD); g.fill(st);
                    g.setColor(INK); g.setStroke(new BasicStroke(1.2f)); g.draw(st);
                } else {
                    g.setColor(soft); g.setStroke(new BasicStroke(1.4f)); g.draw(st);
                }
            }
            g.dispose();
        }
    }

    /** Progress block at the bottom-left of the puzzle screen: text, one segment per stage and total stars. */
    static class PuzzleBar extends JComponent {
        private static final long serialVersionUID = 1L;
        PuzzleBar() { setPreferredSize(new Dimension(300, 52)); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), h = getHeight();
            int by = h / 2 + 8, bh = 10, barW = Math.min(w - 8, 280);
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 14));
            g.setColor(Color.WHITE);
            g.drawString(Lang.tr("Completed") + " " + completedCount() + " / " + STAGES.length, 2, by - 10);
            String st = totalStars() + " / " + (STAGES.length * 3);
            FontMetrics fm = g.getFontMetrics();
            g.setColor(GOLD_LIGHT);
            g.drawString(st, barW - fm.stringWidth(st), by - 10);
            g.fill(starShape(barW - fm.stringWidth(st) - 12, by - 15, 7));
            int n = STAGES.length, gap = 4, sw = (barW - gap * (n - 1)) / n;
            for (int i = 0; i < n; i++) {
                Shape seg = new RoundRectangle2D.Float(2 + i * (sw + gap), by, sw, bh, bh, bh);
                g.setColor(alpha(GOLD, 50));
                g.fill(seg);
                if (stars[i] > 0) {
                    g.setColor(stars[i] >= 3 ? GOLD_LIGHT : alpha(GOLD, 120 + stars[i] * 40));
                    g.fill(seg);
                }
            }
            g.dispose();
        }
    }

    /** Fills p with the puzzle stage picker. back runs for BACK (in a dialog: close it). */
    static void buildPuzzlePicker(JPanel p, Component parent, Runnable back) {
        JPanel north = new JPanel();
        north.setOpaque(false);
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
        north.setBorder(new EmptyBorder(0, 0, 14, 0));
        TwoToneTitle title = new TwoToneTitle(Lang.tr("CHESS PUZZLE"));
        RuleText sub = new RuleText(Lang.tr("Solve each stage to unlock the next"));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);
        north.add(title);
        north.add(sub);
        p.add(north, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(2, 5, 6, 6));
        grid.setOpaque(false);
        PuzzleBar bar = new PuzzleBar();
        Runnable refresh = () -> { grid.repaint(); bar.repaint(); };
        for (int i = 0; i < STAGES.length; i++) {
            final int idx = i;
            grid.add(new StageCard(idx, () -> { openStage(parent, idx); refresh.run(); }));
        }
        p.add(grid, BorderLayout.CENTER);

        JPanel south = new JPanel(new BorderLayout());
        south.setOpaque(false);
        south.setBorder(new EmptyBorder(12, 4, 0, 4));
        south.add(bar, BorderLayout.WEST);
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        btns.setOpaque(false);
        FlatButton reset = new FlatButton(Lang.tr("RESET PROGRESS"), false, 0);
        reset.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 14));
        reset.setPreferredSize(new Dimension(190, 48));
        reset.addActionListener(e -> {
            int ok = JOptionPane.showConfirmDialog(parent, Lang.tr("Reset all puzzle progress?"), Lang.tr("Chess Puzzle"),
                    JOptionPane.YES_NO_OPTION);
            if (ok == JOptionPane.YES_OPTION) { resetPuzzles(); refresh.run(); }
        });
        FlatButton bk = new FlatButton(Lang.tr("BACK"), false, 2);
        bk.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 14));
        bk.setPreferredSize(new Dimension(140, 48));
        bk.addActionListener(e -> back.run());
        btns.add(reset);
        btns.add(bk);
        south.add(btns, BorderLayout.EAST);
        p.add(south, BorderLayout.SOUTH);
    }

    static void onChessPuzzle(Component parent) {
        Window w = parent instanceof Window ? (Window) parent : SwingUtilities.getWindowAncestor(parent);
        if (w instanceof Page) { ((Page) w).showPuzzlePicker(); return; }   // shown inside the main Royal Gambit window

        // fallback (no main window): separate dialog
        JDialog d = dialog(parent, Lang.tr("Chess Puzzle"), 880, 650, false);
        buildPuzzlePicker((JPanel) d.getContentPane(), parent, d::dispose);
        d.setVisible(true);
    }

    /** Card with the goal and hint of the chosen stage. */
    static class StageInfo extends JComponent {
        private static final long serialVersionUID = 1L;
        final Stage st;
        StageInfo(Stage st) { this.st = st; setPreferredSize(new Dimension(480, 200)); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), h = getHeight(), x = 26;
            Shape s = new RoundRectangle2D.Float(1, 1, w - 2, h - 2, 20, 20);
            g.setColor(new Color(11, 21, 48, 150));
            g.fill(s);
            g.setColor(alpha(GOLD, 150));
            g.setStroke(new BasicStroke(1.3f));
            g.draw(s);
            String[][] rows = { { Lang.tr("GOAL"), Lang.tr(st.goal) }, { Lang.tr("HINT"), Lang.tr(st.hint) } };
            int y = 38;
            for (int i = 0; i < rows.length; i++) {
                g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 12));
                g.setColor(GOLD_LIGHT);
                g.fill(starShape(x + 6, y - 4, 6));
                g.drawString(rows[i][0], x + 20, y);
                g.setFont(Lang.font(RoyalGambit.SANS, Font.PLAIN, 16));
                g.setColor(i == 0 ? Color.WHITE : MUTED);
                FontMetrics fm = g.getFontMetrics();
                y += 24;
                for (String line : wrap(rows[i][1], fm, w - 2 * x)) { g.drawString(line, x, y); y += fm.getHeight() + 2; }
                y += 22;
            }
            g.dispose();
        }
    }

    static void openStage(Component parent, int idx) {
        Stage s = STAGES[idx];
        JDialog d = dialog(parent, Lang.tr("Chess Puzzle"), 560, 470, false);
        installTitleBar(d.getRootPane(), d, Lang.tr("Chess Puzzle"), true, true, false);   // Minimize + Maximize only, no Close (X)
        JPanel p = (JPanel) d.getContentPane();
        if (p instanceof Bg) ((Bg) p).fill = new Color(0x1B2A5E);   // stage dialog background color
        p.add(header(Lang.tr("STAGE") + " " + (idx + 1) + " / " + STAGES.length, Lang.tr(s.title)), BorderLayout.NORTH);
        p.add(new StageInfo(s), BorderLayout.CENTER);

        boolean[] start = { false };
        JPanel south = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        south.setOpaque(false);
        south.setBorder(new EmptyBorder(16, 0, 4, 0));
        FlatButton cancel = new FlatButton(Lang.tr("CANCEL"), false, 0);
        cancel.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 15));
        cancel.setPreferredSize(new Dimension(150, 52));
        cancel.addActionListener(e -> d.dispose());
        FlatButton go = new FlatButton(Lang.tr("START"), true, 1);
        go.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 16));
        go.setPreferredSize(new Dimension(190, 52));
        go.addActionListener(e -> { start[0] = true; d.dispose(); });
        south.add(cancel);
        south.add(go);
        p.add(south, BorderLayout.SOUTH);
        d.setVisible(true);                       // modal: returns when closed
        if (start[0]) onStartPuzzle(parent, idx);
    }

    // =====================================================================
    //  TUTORIAL: Coach Royal teaches the rules step by step
    // =====================================================================
    static final Bot COACH = new Bot("Coach Royal", "Your AI chess guide",
            0x1F3B5C, 0xF2C9A0, 0xB0B0B0, 0x24344F, 3);

    /** One tutorial step. pieces = "wK e1,bP d5,..." or "START". show = square whose moves are shown
     *  and can be clicked. green / red = extra squares to mark (comma separated). */
    static class Lesson {
        final String text, pieces, show, green, red;
        Lesson(String text, String pieces, String show, String green, String red) {
            this.text = text; this.pieces = pieces; this.show = show; this.green = green; this.red = red;
        }
    }

    static final Lesson[] LESSONS = {
        new Lesson("I'm Coach Royal, and I'll teach you chess step by step. The game is played on a board of 64 squares, "
                + "8 by 8. Each player has 16 pieces. You play White at the bottom, and White always moves first. "
                + "Press NEXT to continue, or SKIP & PLAY to jump straight into a game.",
                "START", null, null, null),
        new Lesson("The goal of chess is checkmate: attacking the enemy king so that it cannot escape. Look here: the White "
                + "rook on a8 attacks the Black king, and its own pawns block every escape square. That is checkmate, "
                + "and White wins. The king is never actually captured.",
                "bK g8,bP f7,bP g7,bP h7,wR a8,wK g1", null, null, "g8"),
        new Lesson("Let's meet the pieces, starting with the pawn. A pawn moves one square straight forward, or two squares "
                + "on its very first move. It captures one square diagonally forward. Pawns never move backward.",
                "wP e2,bP d3,bP f3", "e2", null, null),
        new Lesson("The rook moves any number of squares in a straight line: forward, backward, left or right. It cannot "
                + "jump over pieces. It stops before its own pieces, and it can capture an enemy piece in its way.",
                "wR d4,wP d6,bP g4", "d4", null, null),
        new Lesson("The bishop moves any number of squares diagonally, and it cannot jump over pieces either. Each bishop "
                + "stays on the same square color for the whole game, so you start with one light-squared and one "
                + "dark-squared bishop.",
                "wB c4,bP f7,wP a2", "c4", null, null),
        new Lesson("The queen is your most powerful piece. She moves like a rook and a bishop combined: any number of "
                + "squares in a straight line or diagonally. Protect her carefully!",
                "wQ d4,bP g7,bN a4", "d4", null, null),
        new Lesson("The knight moves in an L shape: two squares in one direction, then one square to the side. It is the "
                + "only piece that can jump over other pieces, so being surrounded does not trap it.",
                "wN e4,wP e5,wP d4,wP f4,wP e3,bP f6", "e4", null, null),
        new Lesson("The king moves one square in any direction. He is the most important piece, but he can never move to "
                + "a square that an enemy piece attacks. If your king is trapped, you lose the game.",
                "wK e4", "e4", null, null),
        new Lesson("Castling is a special move that protects your king. The king slides two squares toward a rook, and "
                + "that rook jumps over to the other side of him. The green dots show where the king would land. You can "
                + "castle only if neither piece has moved, nothing stands between them, and the king is not in check "
                + "or passing through an attacked square.",
                "wK e1,wR a1,wR h1", null, "g1,c1", null),
        new Lesson("En passant is a special pawn capture. If an enemy pawn moves two squares and lands right beside your "
                + "pawn, you may capture it on your very next move, as if it had moved only one square. Here Black just "
                + "played d7 to d5, so White can capture by moving to d6, marked in red.",
                "wP e5,bP d5", null, null, "d6"),
        new Lesson("Promotion: when a pawn reaches the far end of the board, it becomes a queen, rook, bishop or knight "
                + "of your choice, almost always a queen. Move the pawn forward and watch it transform!",
                "wP e7,bP a7,wK g1,bK h6", "e7", null, null),
        new Lesson("Check means your king is under attack, and you must answer at once by moving the king, blocking the "
                + "attack, or capturing the attacker. If you cannot, it is checkmate. If a player has no legal move but "
                + "is not in check, it is stalemate and the game is a draw.",
                "bK e8,wR e1,bP a7,wK g1", null, null, "e8"),
        new Lesson("Almost ready! Pieces are worth points: pawn 1, knight 3, bishop 3, rook 5, queen 9. Fight for the "
                + "center, bring out your knights and bishops early, castle to keep your king safe, and avoid trading "
                + "big pieces for small ones. You are ready to play. Good luck!",
                "START", null, null, null),
    };

    /** Picks an installed font that can draw the chess symbols. */
    static final String PIECE_FAMILY = pickPieceFont();
    static String pickPieceFont() {
        String[] c = { "Segoe UI Symbol", "DejaVu Sans", "Apple Symbols", "Noto Sans Symbols2", "Arial Unicode MS", "FreeSerif" };
        java.util.Set<String> have = new java.util.HashSet<>(java.util.Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String n : c) if (have.contains(n) && new Font(n, Font.PLAIN, 20).canDisplay('\u265F')) return n;
        return Font.DIALOG;
    }

    static void drawPiece(Graphics2D g, String p, double x, double y, double sq) {
        char[] glyphs = { '\u265A', '\u265B', '\u265C', '\u265D', '\u265E', '\u265F' };   // K Q R B N P
        char gl = glyphs["KQRBNP".indexOf(p.charAt(1))];
        Font f = new Font(PIECE_FAMILY, Font.PLAIN, (int) (sq * 0.8));
        Shape o = new TextLayout(String.valueOf(gl), f, g.getFontRenderContext()).getOutline(null);
        Rectangle2D b = o.getBounds2D();
        Shape s = AffineTransform.getTranslateInstance(x + sq / 2 - b.getCenterX(), y + sq / 2 - b.getCenterY())
                .createTransformedShape(o);
        boolean white = p.charAt(0) == 'w';
        g.setColor(white ? new Color(0xFFF8E6) : new Color(0x1E1913));
        g.fill(s);
        g.setColor(white ? new Color(0x2A2118) : new Color(0xE6D7AE));
        g.setStroke(new BasicStroke(white ? 1.6f : 1.1f));
        g.draw(s);
    }

    /** Mini board used by the tutorial. Click a marked square to try the move yourself. */
    static class TutorialBoard extends JComponent {
        private static final long serialVersionUID = 1L;
        static final Color LIGHT = new Color(0xEBD9B0), DARK = new Color(0x9B7442);
        final String[][] grid = new String[8][8];                       // row 0 = rank 8, col 0 = file a
        final java.util.Set<Integer> targets = new java.util.HashSet<>();
        final java.util.Set<Integer> extraG = new java.util.HashSet<>();
        final java.util.Set<Integer> extraR = new java.util.HashSet<>();
        int showR = -1, showC = -1;
        Runnable onMove;

        TutorialBoard() {
            setPreferredSize(new Dimension(400, 400));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) {
                    int sq = hit(e.getX(), e.getY());
                    if (showR < 0 || sq < 0 || !targets.contains(sq)) return;
                    int r = sq / 8, c = sq % 8;
                    String piece = grid[showR][showC];
                    grid[showR][showC] = null;
                    if (piece.charAt(1) == 'P' && (r == 0 || r == 7)) piece = piece.charAt(0) + "Q";
                    grid[r][c] = piece;
                    showR = showC = -1;
                    targets.clear(); extraG.clear(); extraR.clear();
                    repaint();
                    if (onMove != null) onMove.run();
                }
            });
            addMouseMotionListener(new MouseMotionAdapter() {
                @Override public void mouseMoved(MouseEvent e) {
                    int sq = hit(e.getX(), e.getY());
                    setCursor(Cursor.getPredefinedCursor(sq >= 0 && targets.contains(sq) ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                }
            });
        }

        int[] geom() {
            int sq = Math.min(getWidth(), getHeight()) / 8;
            return new int[] { sq, (getWidth() - sq * 8) / 2, (getHeight() - sq * 8) / 2 };
        }
        /** Returns row*8+col of the square under the mouse, or -1. */
        int hit(int mx, int my) {
            int[] gm = geom();
            if (mx < gm[1] || my < gm[2]) return -1;
            int c = (mx - gm[1]) / gm[0], r = (my - gm[2]) / gm[0];
            return c > 7 || r > 7 ? -1 : r * 8 + c;
        }

        static int rowOf(String sq) { return 8 - (sq.charAt(1) - '0'); }
        static int colOf(String sq) { return sq.charAt(0) - 'a'; }
        static boolean in(int r, int c) { return r >= 0 && r < 8 && c >= 0 && c < 8; }

        void mark(String csv, java.util.Set<Integer> out) {
            if (csv == null) return;
            for (String t : csv.split(",")) out.add(rowOf(t.trim()) * 8 + colOf(t.trim()));
        }

        void load(Lesson s) {
            for (String[] row : grid) java.util.Arrays.fill(row, null);
            targets.clear(); extraG.clear(); extraR.clear();
            showR = showC = -1;
            if (s.pieces.equals("START")) {
                String back = "RNBQKBNR";
                for (int c = 0; c < 8; c++) {
                    grid[0][c] = "b" + back.charAt(c); grid[1][c] = "bP";
                    grid[6][c] = "wP";                 grid[7][c] = "w" + back.charAt(c);
                }
            } else {
                for (String tok : s.pieces.split(",")) {
                    tok = tok.trim();
                    grid[rowOf(tok.substring(3))][colOf(tok.substring(3))] = tok.substring(0, 2);
                }
            }
            if (s.show != null) {
                showR = rowOf(s.show); showC = colOf(s.show);
                targetsFor(showR, showC, targets);
            }
            mark(s.green, extraG);
            mark(s.red, extraR);
            repaint();
        }

        /** Simple move rules (ignores check) so the diagram always matches the lesson. */
        void targetsFor(int r, int c, java.util.Set<Integer> out) {
            String p = grid[r][c];
            char col = p.charAt(0), t = p.charAt(1);
            if (t == 'P') {
                int dir = col == 'w' ? -1 : 1, start = col == 'w' ? 6 : 1, r1 = r + dir;
                if (in(r1, c) && grid[r1][c] == null) {
                    out.add(r1 * 8 + c);
                    int r2 = r + 2 * dir;
                    if (r == start && grid[r2][c] == null) out.add(r2 * 8 + c);
                }
                for (int dc = -1; dc <= 1; dc += 2) {
                    int cc = c + dc;
                    if (in(r1, cc) && grid[r1][cc] != null && grid[r1][cc].charAt(0) != col) out.add(r1 * 8 + cc);
                }
            } else if (t == 'N' || t == 'K') {
                int[][] d = t == 'N'
                    ? new int[][] { {1,2},{2,1},{-1,2},{-2,1},{1,-2},{2,-1},{-1,-2},{-2,-1} }
                    : new int[][] { {1,0},{-1,0},{0,1},{0,-1},{1,1},{1,-1},{-1,1},{-1,-1} };
                for (int[] v : d) {
                    int rr = r + v[0], cc = c + v[1];
                    if (in(rr, cc) && (grid[rr][cc] == null || grid[rr][cc].charAt(0) != col)) out.add(rr * 8 + cc);
                }
            } else {
                int[][] straight = { {1,0},{-1,0},{0,1},{0,-1} }, diag = { {1,1},{1,-1},{-1,1},{-1,-1} };
                for (int[][] set : new int[][][] { straight, diag }) {
                    if (set == straight && t == 'B') continue;
                    if (set == diag && t == 'R') continue;
                    for (int[] v : set) {
                        int rr = r + v[0], cc = c + v[1];
                        while (in(rr, cc)) {
                            if (grid[rr][cc] == null) out.add(rr * 8 + cc);
                            else { if (grid[rr][cc].charAt(0) != col) out.add(rr * 8 + cc); break; }
                            rr += v[0]; cc += v[1];
                        }
                    }
                }
            }
        }

        void marker(Graphics2D g, boolean capture, int x, int y, int sq) {
            if (capture) {
                g.setColor(new Color(0xE05050));
                g.setStroke(new BasicStroke(Math.max(3f, sq / 14f)));
                g.draw(new Ellipse2D.Double(x + sq * 0.08, y + sq * 0.08, sq * 0.84, sq * 0.84));
            } else {
                g.setColor(new Color(47, 168, 90, 200));
                g.fill(new Ellipse2D.Double(x + sq * 0.35, y + sq * 0.35, sq * 0.30, sq * 0.30));
            }
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int[] gm = geom();
            int sq = gm[0], ox = gm[1], oy = gm[2];
            for (int r = 0; r < 8; r++)
                for (int c = 0; c < 8; c++) {
                    g.setColor((r + c) % 2 == 0 ? LIGHT : DARK);
                    g.fillRect(ox + c * sq, oy + r * sq, sq, sq);
                }
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, Math.max(9, sq / 5)));
            FontMetrics fm = g.getFontMetrics();
            for (int i = 0; i < 8; i++) {
                g.setColor((7 + i) % 2 == 0 ? DARK : LIGHT);
                String f = String.valueOf((char) ('a' + i));
                g.drawString(f, ox + i * sq + sq - fm.stringWidth(f) - 3, oy + 8 * sq - 3);
                g.setColor(i % 2 == 0 ? DARK : LIGHT);
                g.drawString(String.valueOf(8 - i), ox + 3, oy + i * sq + fm.getAscent() + 2);
            }
            if (showR >= 0) {
                g.setColor(new Color(GOLD.getRed(), GOLD.getGreen(), GOLD.getBlue(), 120));
                g.fillRect(ox + showC * sq, oy + showR * sq, sq, sq);
            }
            for (int r = 0; r < 8; r++)
                for (int c = 0; c < 8; c++)
                    if (grid[r][c] != null) drawPiece(g, grid[r][c], ox + c * sq, oy + r * sq, sq);
            for (int t : targets) marker(g, grid[t / 8][t % 8] != null, ox + (t % 8) * sq, oy + (t / 8) * sq, sq);
            for (int t : extraG) marker(g, false, ox + (t % 8) * sq, oy + (t / 8) * sq, sq);
            for (int t : extraR) marker(g, true, ox + (t % 8) * sq, oy + (t / 8) * sq, sq);
            g.setColor(GOLD);
            g.setStroke(new BasicStroke(3f));
            g.drawRect(ox - 1, oy - 1, sq * 8 + 2, sq * 8 + 2);
            g.dispose();
        }
    }

    /** Coach avatar + name. */
    static class CoachHeader extends JComponent {
        private static final long serialVersionUID = 1L;
        CoachHeader() { setPreferredSize(new Dimension(380, 84)); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            drawAvatar(g, COACH, 2, 2, 80);
            g.setColor(GOLD);
            g.setFont(new Font(RoyalGambit.SERIF, Font.BOLD, 22));
            g.drawString(COACH.name, 100, 38);
            g.setColor(MUTED);
            g.setFont(Lang.font(RoyalGambit.SANS, Font.PLAIN, 15));
            g.drawString(COACH.tagline, 100, 60);
            g.dispose();
        }
    }

    /** Speech bubble with a typewriter effect. Click it to show the full text instantly. */
    static class Bubble extends JComponent {
        private static final long serialVersionUID = 1L;
        String full = "";
        int shown;
        final javax.swing.Timer timer = new javax.swing.Timer(16, null);
        Bubble() {
            setPreferredSize(new Dimension(380, 300));
            timer.addActionListener(e -> {
                shown = Math.min(full.length(), shown + 2);
                repaint();
                if (shown >= full.length()) timer.stop();
            });
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { shown = full.length(); timer.stop(); repaint(); }
            });
        }
        void say(String t) { full = t; shown = 0; timer.restart(); }
        void stop() { timer.stop(); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), h = getHeight(), tail = 12;
            Shape box = new RoundRectangle2D.Float(1, tail, w - 2, h - tail - 1, 22, 22);
            Path2D.Float arrow = new Path2D.Float();
            arrow.moveTo(36, tail + 1); arrow.lineTo(50, 1); arrow.lineTo(64, tail + 1); arrow.closePath();
            Area bubble = new Area(box);
            bubble.add(new Area(arrow));
            g.setColor(new Color(255, 255, 255, 18));
            g.fill(bubble);
            g.setColor(GOLD);
            g.setStroke(new BasicStroke(1.5f));
            g.draw(bubble);

            g.setFont(Lang.font(RoyalGambit.SANS, Font.PLAIN, 18));
            g.setColor(Color.WHITE);
            FontMetrics fm = g.getFontMetrics();
            int y = tail + 36, rem = shown;
            for (String line : wrap(full, fm, w - 44)) {
                if (rem <= 0) break;
                g.drawString(line.substring(0, Math.min(rem, line.length())), 22, y);
                rem -= line.length() + 1;
                y += fm.getHeight() + 5;
            }
            g.dispose();
        }
    }

    static void onTutorial(Component parent, String player) {
        JDialog d = dialog(parent, "Tutorial", 920, 650);
        JPanel p = (JPanel) d.getContentPane();
        p.add(header("CHESS TUTORIAL", "Learn the rules step by step with Coach Royal"), BorderLayout.NORTH);

        CoachHeader coach = new CoachHeader();
        Bubble bubble = new Bubble();
        JPanel left = new JPanel(new BorderLayout(0, 10));
        left.setOpaque(false);
        left.setPreferredSize(new Dimension(380, 400));
        left.add(coach, BorderLayout.NORTH);
        left.add(bubble, BorderLayout.CENTER);

        TutorialBoard board = new TutorialBoard();
        JPanel right = new JPanel(new GridBagLayout());
        right.setOpaque(false);
        right.add(board);

        JPanel center = new JPanel(new BorderLayout(24, 0));
        center.setOpaque(false);
        center.add(left, BorderLayout.WEST);
        center.add(right, BorderLayout.CENTER);
        p.add(center, BorderLayout.CENTER);

        final int[] step = { 0 };
        final Runnable[] render = new Runnable[1];

        JLabel stepLbl = lbl("", 15, Font.BOLD, MUTED, RoyalGambit.SANS);
        stepLbl.setHorizontalAlignment(SwingConstants.CENTER);
        OutlineButton skip = outline("SKIP & PLAY", 170, 40, 13, () -> {
            bubble.stop();
            d.dispose();
            startBotGame(parent, player, bot, level);      // start a game right away
        });
        OutlineButton back = outline("BACK", 110, 40, 13, () -> {
            if (step[0] > 0) { step[0]--; render[0].run(); }
        });
        RoyalGambit.GoldButton next = gold("NEXT", 150, 44, () -> {
            if (step[0] < LESSONS.length - 1) { step[0]++; render[0].run(); }
            else { bubble.stop(); d.dispose(); onPlayVsBot(parent, player); }   // finished: pick a bot and play
        });

        JPanel south = new JPanel(new BorderLayout());
        south.setOpaque(false);
        south.setBorder(new EmptyBorder(14, 0, 0, 0));
        JPanel sl = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        sl.setOpaque(false);
        sl.add(skip);
        JPanel sr = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        sr.setOpaque(false);
        sr.add(back);
        sr.add(next);
        south.add(sl, BorderLayout.WEST);
        south.add(stepLbl, BorderLayout.CENTER);
        south.add(sr, BorderLayout.EAST);
        p.add(south, BorderLayout.SOUTH);

        render[0] = () -> {
            Lesson s = LESSONS[step[0]];
            board.load(s);
            String t = s.text;
            if (step[0] == 0) t = (player == null || player.isEmpty() ? "Welcome! " : "Welcome, " + player + "! ") + t;
            if (s.show != null) t += " Try it: click a highlighted square to move the piece.";
            bubble.say(t);
            stepLbl.setText("Step " + (step[0] + 1) + " of " + LESSONS.length);
            back.setEnabled(step[0] > 0);
            back.repaint();
            next.setText(step[0] == LESSONS.length - 1 ? "PLAY NOW" : "NEXT");
            next.repaint();
        };
        board.onMove = () -> bubble.say("Well done! That is a legal move for this piece. Press NEXT when you are ready to continue.");
        d.addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent e) { bubble.stop(); }
        });
        render[0].run();
        d.setVisible(true);
    }

    // =====================================================================
    //  MAIN MENU: drop-down with Profile / Stats / Achievements / Settings
    // =====================================================================
    static Shape gearShape(double cx, double cy, double r) {
        Area gear = new Area(new Ellipse2D.Double(cx - r * 0.68, cy - r * 0.68, r * 1.36, r * 1.36));
        Rectangle2D tooth = new Rectangle2D.Double(cx - r * 0.2, cy - r, r * 0.4, r * 0.5);
        for (int i = 0; i < 8; i++) {
            AffineTransform t = AffineTransform.getRotateInstance(i * Math.PI / 4, cx, cy);
            gear.add(new Area(t.createTransformedShape(tooth)));
        }
        gear.subtract(new Area(new Ellipse2D.Double(cx - r * 0.3, cy - r * 0.3, r * 0.6, r * 0.6)));
        return gear;
    }

    /** Small vector icons: 0 profile, 1 stats, 2 leaderboard, 3 achievements, 4 settings, 5 log out. */
    static void drawIcon(Graphics2D g, int kind, double cx, double cy, double r) {
        switch (kind) {
            case 0:
                g.fill(new Ellipse2D.Double(cx - r * 0.35, cy - r * 0.85, r * 0.7, r * 0.7));
                g.fill(new Arc2D.Double(cx - r * 0.8, cy - r * 0.05, r * 1.6, r * 1.6, 0, 180, Arc2D.CHORD));
                break;
            case 1:
                g.fill(new Rectangle2D.Double(cx - r * 0.8, cy + r * 0.1, r * 0.4, r * 0.8));
                g.fill(new Rectangle2D.Double(cx - r * 0.2, cy - r * 0.4, r * 0.4, r * 1.3));
                g.fill(new Rectangle2D.Double(cx + r * 0.4, cy - r * 0.9, r * 0.4, r * 1.8));
                break;
            case 2: {   // trophy
                Path2D cup = new Path2D.Double();
                cup.moveTo(cx - r * 0.6, cy - r * 0.85);
                cup.lineTo(cx + r * 0.6, cy - r * 0.85);
                cup.lineTo(cx + r * 0.5, cy + r * 0.05);
                cup.quadTo(cx + r * 0.4, cy + r * 0.45, cx, cy + r * 0.5);
                cup.quadTo(cx - r * 0.4, cy + r * 0.45, cx - r * 0.5, cy + r * 0.05);
                cup.closePath();
                g.fill(cup);
                g.fill(new Rectangle2D.Double(cx - r * 0.12, cy + r * 0.45, r * 0.24, r * 0.3));
                g.fill(new Rectangle2D.Double(cx - r * 0.5, cy + r * 0.75, r * 1.0, r * 0.2));
                g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Arc2D.Double(cx - r * 1.05, cy - r * 0.75, r * 0.7, r * 0.8, 90, 180, Arc2D.OPEN));
                g.draw(new Arc2D.Double(cx + r * 0.35, cy - r * 0.75, r * 0.7, r * 0.8, 270, 180, Arc2D.OPEN));
                break;
            }
            case 3:
                g.fill(starShape(cx, cy + r * 0.05, r * 1.0));
                break;
            case 5: {
                g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                // door frame, open on the right
                Path2D door = new Path2D.Double();
                door.moveTo(cx + r * 0.1, cy - r * 0.85);
                door.lineTo(cx - r * 0.8, cy - r * 0.85);
                door.lineTo(cx - r * 0.8, cy + r * 0.85);
                door.lineTo(cx + r * 0.1, cy + r * 0.85);
                g.draw(door);
                // arrow pointing out
                g.draw(new Line2D.Double(cx - r * 0.25, cy, cx + r * 0.9, cy));
                Path2D head = new Path2D.Double();
                head.moveTo(cx + r * 0.45, cy - r * 0.4);
                head.lineTo(cx + r * 0.9, cy);
                head.lineTo(cx + r * 0.45, cy + r * 0.4);
                g.draw(head);
                break;
            }
            default:
                g.fill(gearShape(cx, cy, r * 1.05));
        }
    }

    /** Popup shell: rounded dark panel, gold frame, soft shadow (the 8/16 px border leaves room for the shadow). */
    static class DropMenu extends JPopupMenu {
        private static final long serialVersionUID = 1L;
        DropMenu() {
            setOpaque(false);
            setBorder(new EmptyBorder(8, 8, 16, 8));
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            Insets in = getInsets();
            int x = in.left, y = in.top, w = getWidth() - in.left - in.right, h = getHeight() - in.top - in.bottom;
            RoundRectangle2D.Float body = new RoundRectangle2D.Float(x, y, w, h, 20, 20);
            softShadow(g, body, 8, 7);
            g.setPaint(new GradientPaint(0, y, mix(THEME_LIGHT, THEME_DARK, 0.30f), 0, y + h, THEME_DARK));
            g.fill(body);
            g.setPaint(new GradientPaint(x, y, alpha(GOLD_LIGHT, 255), x, y + h, alpha(GOLD, 150)));
            g.setStroke(new BasicStroke(1.4f));
            g.draw(new RoundRectangle2D.Float(x + 0.7f, y + 0.7f, w - 1.4f, h - 1.4f, 20, 20));
            g.setColor(alpha(Color.WHITE, 16));                      // inner top highlight
            g.draw(new RoundRectangle2D.Float(x + 2.2f, y + 2.2f, w - 4.4f, h - 4.4f, 17, 17));
            g.dispose();
        }
        @Override protected void paintBorder(Graphics g) { }
    }

    /** Top card of the drop-down: avatar with a gold ring, nickname and a small rank (or GUEST) tag. */
    static class MenuHeader extends JComponent {
        private static final long serialVersionUID = 1L;
        final String name;
        MenuHeader(String name) {
            this.name = name == null || name.isEmpty() ? "Player" : name;
            setPreferredSize(new Dimension(232, 70));
            setMinimumSize(new Dimension(232, 70));
            setMaximumSize(new Dimension(232, 70));
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), h = getHeight();
            RoundRectangle2D.Float card = new RoundRectangle2D.Float(0, 0, w, h, 14, 14);
            g.setPaint(new GradientPaint(0, 0, alpha(GOLD, 52), w, h, alpha(GOLD, 10)));
            g.fill(card);
            g.setColor(alpha(GOLD, 95));
            g.setStroke(new BasicStroke(1f));
            g.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, h - 1, 14, 14));

            int d = 42, ax = 14, ay = (h - d) / 2;
            g.setPaint(new GradientPaint(ax, ay, GOLD_LIGHT, ax, ay + d, GOLD));
            g.setStroke(new BasicStroke(2f));
            g.draw(new Ellipse2D.Double(ax - 3, ay - 3, d + 6, d + 6));
            drawAvatar(g, BOTS[avatarIndex()], ax, ay, d);

            int tx = ax + d + 16, avail = w - tx - 12;
            g.setColor(Color.WHITE);
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 16));
            FontMetrics fm = g.getFontMetrics();
            String txt = displayName(name);
            if (fm.stringWidth(txt) > avail) {
                while (txt.length() > 1 && fm.stringWidth(txt + "...") > avail) txt = txt.substring(0, txt.length() - 1);
                txt += "...";
            }
            g.drawString(txt, tx, h / 2 - 4);

            // rank / guest tag
            String tag = (guest ? Lang.tr("Guest") : Lang.tr(rankTitle())).toUpperCase();
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 10));
            FontMetrics tf = g.getFontMetrics();
            int pw = tf.stringWidth(tag) + 28, ph = 18, py = h / 2 + 4;
            g.setColor(alpha(GOLD, 45));
            g.fill(new RoundRectangle2D.Float(tx, py, pw, ph, ph, ph));
            g.setColor(alpha(GOLD, 130));
            g.draw(new RoundRectangle2D.Float(tx + 0.5f, py + 0.5f, pw - 1, ph - 1, ph, ph));
            g.setColor(GOLD_LIGHT);
            diamond(g, tx + 11, py + ph / 2.0, 3.2);
            g.drawString(tag, tx + 19, py + (ph - tf.getHeight()) / 2 + tf.getAscent());
            g.dispose();
        }
    }

    /** Thin gold line that fades out at both ends. */
    static class MenuDivider extends JComponent {
        private static final long serialVersionUID = 1L;
        MenuDivider() {
            setPreferredSize(new Dimension(232, 13));
            setMinimumSize(new Dimension(232, 13));
            setMaximumSize(new Dimension(232, 13));
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            int w = getWidth(), y = getHeight() / 2;
            g.setPaint(new LinearGradientPaint(0, 0, w, 0, new float[] { 0f, 0.5f, 1f },
                    new Color[] { alpha(GOLD, 0), alpha(GOLD, 120), alpha(GOLD, 0) }));
            g.fillRect(0, y, w, 1);
            g.dispose();
        }
    }

    /** One row of the drop-down: icon badge, label, and a gold accent + arrow on hover (Log Out is red). */
    static class SubItem extends JMenuItem {
        private static final long serialVersionUID = 1L;
        final int kind;
        boolean soon;   // "Coming soon": dimmed, no hover glow, clicks do nothing

        /** Marks this menu row as not available yet (used for the Leaderboard). */
        SubItem comingSoon(String tip) {
            soon = true;
            setEnabled(false);                       // no click, no rollover
            setCursor(Cursor.getDefaultCursor());
            setToolTipText(tip);
            return this;
        }

        SubItem(String text, int kind, Runnable r) {
            super(text);
            this.kind = kind;
            setOpaque(false);
            setBorder(new EmptyBorder(0, 0, 0, 0));
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            Dimension sz = new Dimension(232, 46);
            setPreferredSize(sz);
            setMinimumSize(sz);
            setMaximumSize(sz);
            addActionListener(e -> r.run());
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), h = getHeight() - 6;      // 3 px breathing room above and below every row
            g.translate(0, 3);
            boolean hot = !soon && (getModel().isArmed() || getModel().isRollover());
            boolean danger = kind == 5;
            Color accent = danger ? new Color(0xEB5757) : GOLD;
            Color accentLight = danger ? new Color(0xFF8E8E) : GOLD_LIGHT;

            if (hot) {
                g.setPaint(new GradientPaint(0, 0, alpha(accent, 80), w, 0, alpha(accent, 10)));
                g.fill(new RoundRectangle2D.Float(0, 0, w, h, 14, 14));
                g.setColor(accentLight);                  // left accent bar
                g.fill(new RoundRectangle2D.Float(0, h * 0.24f, 3.5f, h * 0.52f, 3, 3));
            }

            int bs = 30, bx = 12, by = (h - bs) / 2;       // icon badge
            g.setPaint(new GradientPaint(0, by, alpha(accent, hot ? 85 : 48), 0, by + bs, alpha(accent, hot ? 45 : 22)));
            g.fill(new RoundRectangle2D.Float(bx, by, bs, bs, 10, 10));
            g.setColor(alpha(accent, hot ? 170 : 90));
            g.setStroke(new BasicStroke(1f));
            g.draw(new RoundRectangle2D.Float(bx + 0.5f, by + 0.5f, bs - 1, bs - 1, 10, 10));
            g.setColor(hot ? accentLight : accent);
            drawIcon(g, kind, bx + bs / 2.0, h / 2.0, 7.5);

            g.setColor(hot ? Color.WHITE : (danger ? new Color(0xFFB4B4) : new Color(0xE9ECF8)));
            if (soon) g.setColor(new Color(0x8A90A8));                 // dimmed text
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 15));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(getText(), bx + bs + 14, (h - fm.getHeight()) / 2 + fm.getAscent());

            if (soon) {                                     // COMING SOON pill on the right
                g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 9));
                FontMetrics pf = g.getFontMetrics();
                String t = Lang.tr("COMING SOON");
                int pw = pf.stringWidth(t) + 14, ph = 18, px = w - pw - 10, py = (h - ph) / 2;
                g.setColor(alpha(GOLD, 40));
                g.fill(new RoundRectangle2D.Float(px, py, pw, ph, ph, ph));
                g.setColor(alpha(GOLD, 150));
                g.setStroke(new BasicStroke(1f));
                g.draw(new RoundRectangle2D.Float(px + 0.5f, py + 0.5f, pw - 1, ph - 1, ph, ph));
                g.setColor(GOLD_LIGHT);
                g.drawString(t, px + 7, py + (ph - pf.getHeight()) / 2 + pf.getAscent());
            }

            if (hot) {                                      // arrow slides in on hover
                double cx = w - 20, cy = h / 2.0, k = 4.5;
                Path2D.Double ar = new Path2D.Double();
                ar.moveTo(cx - k / 2, cy - k); ar.lineTo(cx + k / 2, cy); ar.lineTo(cx - k / 2, cy + k);
                g.setColor(accentLight);
                g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(ar);
            }
            g.dispose();
        }
    }

    /** Button with the player's avatar and nickname plus a chevron; opens the drop-down menu. */
    public static class AccountButton extends JComponent {
        private static final long serialVersionUID = 1L;
        boolean hover, open;
        long closedAt;
        String label = "MENU";   // replaced by the player's nickname
        AccountButton(Runnable action) {
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("Menu");
            addMouseListener(new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) {
                    if (System.currentTimeMillis() - closedAt < 250) return;   // click that just closed the menu
                    action.run();
                }
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), h = getHeight();
            float arc = Math.max(10, h / 2.6f);
            Shape s = new RoundRectangle2D.Float(3, 3, w - 6, h - 6, arc, arc);
            Color c = hover || open ? GOLD_LIGHT : GOLD;

            // soft outer glow so the bar lifts off the background
            for (int i = 2; i >= 1; i--) {
                g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), hover || open ? 26 * (3 - i) : 16 * (3 - i)));
                g.setStroke(new BasicStroke(2f + i * 1.4f));
                g.draw(s);
            }

            // near-opaque dark navy panel (streaks of the background no longer show through the text)
            Color top = open ? new Color(0x1B2A5E) : hover ? new Color(0x16254F) : new Color(0x101C42);
            Color bot = open ? new Color(0x121E46) : hover ? new Color(0x0F1A3C) : new Color(0x09112C);
            g.setPaint(new GradientPaint(0, 3, new Color(top.getRed(), top.getGreen(), top.getBlue(), 245),
                                         0, h - 3, new Color(bot.getRed(), bot.getGreen(), bot.getBlue(), 245)));
            g.fill(s);

            // thicker gold border
            g.setColor(c);
            g.setStroke(new BasicStroke(2f));
            g.draw(s);

            // avatar with a gold ring
            int pad = Math.max(6, Math.round(h * 0.16f));   // same gap left, top and bottom
            int d = h - 2 * pad;
            int ax = pad + 2, ay = (h - d) / 2;
            drawAvatar(g, BOTS[avatarIndex()], ax, ay, d);
            g.setColor(c);
            g.setStroke(new BasicStroke(2f));
            g.draw(new java.awt.geom.Ellipse2D.Float(ax - 1.5f, ay - 1.5f, d + 3, d + 3));

            // name: bold, bright cream with a dark shadow
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, Math.max(13, Math.round(h * 0.36f))));
            FontMetrics fm = g.getFontMetrics();
            int tx = ax + d + Math.max(10, pad), avail = w - tx - 44;   // leave room for the chevron
            String txt = displayName(label);
            if (fm.stringWidth(txt) > avail) {
                while (txt.length() > 1 && fm.stringWidth(txt + "...") > avail) txt = txt.substring(0, txt.length() - 1);
                txt += "...";
            }
            int ty = (h - fm.getHeight()) / 2 + fm.getAscent();
            g.setColor(new Color(0, 0, 0, 150));
            g.drawString(txt, tx + 1, ty + 1);
            g.setColor(hover || open ? Color.WHITE : new Color(0xF6E7BC));
            g.drawString(txt, tx, ty);

            // thin divider + bigger, brighter chevron
            int dx = w - 36;
            g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 110));
            g.setStroke(new BasicStroke(1.2f));
            g.drawLine(dx, h / 2 - h / 5, dx, h / 2 + h / 5);

            double cx = w - 20, cy = h / 2.0, k = 5.5;
            Path2D.Double ch = new Path2D.Double();
            if (open) { ch.moveTo(cx - k, cy + k / 2); ch.lineTo(cx, cy - k / 2); ch.lineTo(cx + k, cy + k / 2); }
            else      { ch.moveTo(cx - k, cy - k / 2); ch.lineTo(cx, cy + k / 2); ch.lineTo(cx + k, cy - k / 2); }
            g.setColor(GOLD_LIGHT);
            g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(ch);
            g.dispose();
        }
    }

    // ---- small components used by the menu dialogs ----
    static class AvatarView extends JComponent {
        private static final long serialVersionUID = 1L;
        int idx;
        AvatarView(int idx) { this.idx = idx; }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), h = getHeight(), cx = w / 2, cy = h / 2;
            int size = Math.min(w, h);
            float gr = size * 0.52f;
            g.setPaint(new RadialGradientPaint(cx, cy, gr, new float[] { 0.55f, 1f },
                    new Color[] { alpha(GOLD, 95), alpha(GOLD, 0) }));
            g.fill(new Ellipse2D.Double(cx - gr, cy - gr, gr * 2, gr * 2));
            int d = size - 26;
            drawAvatar(g, BOTS[idx], cx - d / 2, cy - d / 2, d);
            g.setColor(GOLD_LIGHT);
            g.setStroke(new BasicStroke(3f));
            g.draw(new Ellipse2D.Double(cx - d / 2.0 - 6, cy - d / 2.0 - 6, d + 12, d + 12));
            g.setColor(alpha(GOLD, 90));
            g.setStroke(new BasicStroke(1.2f));
            g.draw(new Ellipse2D.Double(cx - d / 2.0 - 11, cy - d / 2.0 - 11, d + 22, d + 22));
            g.dispose();
        }
    }

    /** Avatar choice card: rounded tile, gold border + check badge when selected. */
    public static class AvatarPick extends JComponent {
        private static final long serialVersionUID = 1L;
        final int idx;
        boolean on, hover;
        AvatarPick(int idx, Runnable click) {
            this.idx = idx;
            setPreferredSize(new Dimension(84, 84));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText(BOTS[idx].name);
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { click.run(); }
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), h = getHeight();
            Shape card = new RoundRectangle2D.Float(2, 2, w - 4, h - 4, 20, 20);
            g.setColor(on ? alpha(GOLD, 55) : new Color(11, 21, 48, hover ? 210 : 180));
            g.fill(card);
            g.setColor(on ? GOLD_LIGHT : hover ? GOLD : alpha(GOLD, 130));
            g.setStroke(new BasicStroke(on ? 2.6f : hover ? 1.8f : 1.1f));
            g.draw(card);
            int d = (int) (Math.min(w, h) * (hover || on ? 0.70 : 0.66));
            drawAvatar(g, BOTS[idx], (w - d) / 2, (h - d) / 2, d);
            if (on) {
                int br = 10, bx = w - 8 - br, by = 8 + br;
                g.setColor(GOLD_LIGHT);
                g.fill(new Ellipse2D.Double(bx - br, by - br, br * 2, br * 2));
                g.setColor(INK);
                g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(bx - 4, by, bx - 1, by + 3);
                g.drawLine(bx - 1, by + 3, bx + 4, by - 3);
            }
            g.dispose();
        }
    }

    /** Rounded name input with a pencil icon and a character counter. */
    static class NameBox extends JPanel {
        private static final long serialVersionUID = 1L;
        final JTextField f;
        boolean focus;
        NameBox(JTextField f) {
            super(new BorderLayout());
            this.f = f;
            setOpaque(false);
            f.setOpaque(false);
            f.setBorder(new EmptyBorder(0, 0, 0, 0));
            f.setHorizontalAlignment(SwingConstants.CENTER);
            setBorder(new EmptyBorder(0, 56, 0, 56));
            add(f, BorderLayout.CENTER);
            f.addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { focus = true; repaint(); }
                @Override public void focusLost(FocusEvent e) { focus = false; repaint(); }
            });
            f.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
                public void insertUpdate(javax.swing.event.DocumentEvent e) { repaint(); }
                public void removeUpdate(javax.swing.event.DocumentEvent e) { repaint(); }
                public void changedUpdate(javax.swing.event.DocumentEvent e) { repaint(); }
            });
            RoyalGambit.fix(this, 320, 48);
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), h = getHeight();
            Shape s = new RoundRectangle2D.Float(1, 1, w - 2, h - 2, h - 2, h - 2);
            g.setColor(new Color(11, 21, 48, 215));
            g.fill(s);
            g.setColor(focus ? GOLD_LIGHT : alpha(GOLD, 170));
            g.setStroke(new BasicStroke(focus ? 2.2f : 1.4f));
            g.draw(s);
            // pencil icon
            int cx = 28, cy = h / 2;
            g.setColor(focus ? GOLD_LIGHT : GOLD);
            g.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(cx + 5, cy - 5, cx - 3, cy + 3);
            g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(cx - 6, cy + 6, cx - 6, cy + 3);
            g.drawLine(cx - 6, cy + 6, cx - 3, cy + 6);
            // counter
            String c = f.getText().length() + "/" + MAX_NAME;
            g.setColor(MUTED);
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 13));
            g.drawString(c, w - 22 - g.getFontMetrics().stringWidth(c), h / 2 + 4);
            g.dispose();
        }
    }

    /** "RANK: PAWN" badge. */
    static class RankPill extends JComponent {
        private static final long serialVersionUID = 1L;
        final String text;
        RankPill(String rank) {
            this.text = Lang.tr("Rank").toUpperCase() + "  -  " + Lang.tr(rank).toUpperCase();
            RoyalGambit.fix(this, 190, 30);
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), h = getHeight();
            Shape s = new RoundRectangle2D.Float(1, 1, w - 2, h - 2, h - 2, h - 2);
            g.setColor(new Color(11, 21, 48, 200));
            g.fill(s);
            g.setColor(alpha(GOLD, 38));
            g.fill(s);
            g.setColor(alpha(GOLD, 200));
            g.setStroke(new BasicStroke(1.3f));
            g.draw(s);
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 12));
            int tw = g.getFontMetrics().stringWidth(text);
            int total = 16 + 10 + tw, x0 = (w - total) / 2;
            g.setColor(GOLD_LIGHT);
            g.fill(starShape(x0 + 8, h / 2.0, 8));
            g.drawString(text, x0 + 26, h / 2 + 4);
            g.dispose();
        }
    }

    /** Centered caption with a thin gold line on each side. */
    static class SectionLabel extends JComponent {
        private static final long serialVersionUID = 1L;
        final String text;
        SectionLabel(String text) { this.text = text; RoyalGambit.fix(this, 440, 24); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), h = getHeight();
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 13));
            int tw = g.getFontMetrics().stringWidth(text), y = h / 2;
            g.setColor(alpha(GOLD, 180));
            g.setStroke(new BasicStroke(1f));
            g.drawLine(0, y, (w - tw) / 2 - 12, y);
            g.drawLine((w + tw) / 2 + 12, y, w, y);
            g.setColor(new Color(0xFFF8E6));
            g.drawString(text, (w - tw) / 2, y + 5);
            g.dispose();
        }
    }

    /** Summary card at the top of Achievements: count, overall progress bar and next goal. */
    static class AchSummary extends JComponent {
        private static final long serialVersionUID = 1L;
        final int got, total;
        final String next;
        AchSummary(int got, int total, String next) {
            this.got = got; this.total = total; this.next = next;
            setPreferredSize(new Dimension(440, 92));
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), h = getHeight();
            Shape card = new RoundRectangle2D.Float(1, 1, w - 2, h - 2, 20, 20);
            g.setColor(new Color(11, 21, 48, 210));
            g.fill(card);
            g.setPaint(new GradientPaint(0, 0, alpha(GOLD, 46), 0, h, alpha(GOLD, 14)));
            g.fill(card);
            g.setColor(GOLD);
            g.setStroke(new BasicStroke(1.5f));
            g.draw(card);

            g.setColor(GOLD_LIGHT);
            g.setFont(new Font(RoyalGambit.SERIF, Font.PLAIN, 42));
            String big = String.valueOf(got);
            g.drawString(big, 24, 56);
            int bx = 24 + g.getFontMetrics().stringWidth(big);
            g.setColor(MUTED);
            g.setFont(new Font(RoyalGambit.SERIF, Font.PLAIN, 22));
            g.drawString(" / " + total, bx, 56);
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 12));
            g.setColor(MUTED);
            g.drawString("UNLOCKED", 26, 76);

            int x0 = 170, x1 = w - 24, by = 46, bh = 12;
            int pct = total == 0 ? 0 : Math.round(100f * got / total);
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 13));
            g.setColor(Color.WHITE);
            g.drawString("Collection progress", x0, by - 9);
            String ps = pct + "%";
            g.setColor(GOLD_LIGHT);
            g.drawString(ps, x1 - g.getFontMetrics().stringWidth(ps), by - 9);
            g.setColor(alpha(GOLD, 95));
            g.fill(new RoundRectangle2D.Float(x0, by, x1 - x0, bh, bh, bh));
            if (got > 0) {
                g.setPaint(new GradientPaint(x0, 0, GOLD, x1, 0, GOLD_LIGHT));
                g.fill(new RoundRectangle2D.Float(x0, by, Math.max(bh, (x1 - x0) * got / (float) total), bh, bh, bh));
            }
            g.setColor(MUTED);
            g.setFont(Lang.font(RoyalGambit.SANS, Font.PLAIN, 13));
            g.drawString(next, x0, by + bh + 18);
            g.dispose();
        }
    }

    /** One achievement: medallion, name, description, progress bar and status. */
    static class AchCard extends JComponent {
        private static final long serialVersionUID = 1L;
        final String name, desc;
        final boolean got;
        final int cur, target;
        AchCard(String name, String desc, boolean got, int cur, int target) {
            this.name = name; this.desc = desc; this.got = got; this.cur = cur; this.target = target;
            setPreferredSize(new Dimension(440, 78));
            setMinimumSize(new Dimension(240, 78));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 78));
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), h = getHeight();
            Shape card = new RoundRectangle2D.Float(1, 1, w - 2, h - 2, 18, 18);
            if (got) {
                g.setPaint(new GradientPaint(0, 0, alpha(GOLD, 58), w, 0, alpha(GOLD, 16)));
                g.fill(card);
            } else {
                g.setColor(new Color(11, 21, 48, 200));
                g.fill(card);
            }
            g.setColor(got ? GOLD_LIGHT : alpha(MUTED, 160));
            g.setStroke(new BasicStroke(got ? 1.8f : 1.2f));
            g.draw(card);

            // medallion
            int cx = 40, cy = h / 2, r = 23;
            if (got) {
                g.setPaint(new RadialGradientPaint(cx, cy - 6, r * 1.3f, new float[] { 0f, 1f },
                        new Color[] { GOLD_LIGHT, GOLD }));
                g.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
                g.setColor(INK);
                g.fill(starShape(cx, cy + 1, 13));
                g.setColor(alpha(GOLD_LIGHT, 120));
                g.setStroke(new BasicStroke(1.4f));
                g.draw(new Ellipse2D.Double(cx - r - 4, cy - r - 4, r * 2 + 8, r * 2 + 8));
            } else {
                g.setColor(new Color(255, 255, 255, 22));
                g.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
                g.setColor(alpha(MUTED, 170));
                g.setStroke(new BasicStroke(1.4f));
                g.draw(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
                g.setColor(MUTED);
                g.fill(new RoundRectangle2D.Double(cx - 7, cy - 1, 14, 11, 3, 3));
                g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Arc2D.Double(cx - 5, cy - 11, 10, 14, 0, 180, Arc2D.OPEN));
            }

            int tx = 82;
            g.setColor(got ? Color.WHITE : alpha(Color.WHITE, 240));
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 16));
            g.drawString(name, tx, 27);
            g.setColor(MUTED);
            g.setFont(Lang.font(RoyalGambit.SANS, Font.PLAIN, 14));
            g.drawString(desc, tx, 45);

            // progress bar
            int bx0 = tx, bx1 = w - 100, by = h - 20, bh = 7;
            g.setColor(alpha(GOLD, 90));
            g.fill(new RoundRectangle2D.Float(bx0, by, Math.max(10, bx1 - bx0), bh, bh, bh));
            float f = target == 0 ? 0 : cur / (float) target;
            if (f > 0) {
                g.setColor(got ? GOLD_LIGHT : alpha(GOLD, 190));
                g.fill(new RoundRectangle2D.Float(bx0, by, Math.max(bh, (bx1 - bx0) * f), bh, bh, bh));
            }

            // status (right side)
            if (got) {
                int pw = 88, ph = 24, px = w - 14 - pw, py = h / 2 - ph / 2;
                g.setColor(GOLD_LIGHT);
                g.fill(new RoundRectangle2D.Float(px, py, pw, ph, ph, ph));
                g.setColor(INK);
                g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 11));
                g.drawString("UNLOCKED", px + 24, py + 16);
                g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(px + 10, py + 12, px + 13, py + 15);
                g.drawLine(px + 13, py + 15, px + 18, py + 9);
            } else {
                g.setColor(MUTED);
                g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 12));
                String l = "LOCKED";
                g.drawString(l, w - 16 - g.getFontMetrics().stringWidth(l), 26);
                g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 13));
                g.setColor(GOLD_LIGHT);
                String c = cur + " / " + target;
                g.drawString(c, w - 16 - g.getFontMetrics().stringWidth(c), by + bh + 1);
            }
            g.dispose();
        }
    }

    /** Gives a JSlider the gold look and makes a click on the track jump straight there. */
    public static void goldSlider(JSlider s) {
        s.setOpaque(false);
        s.setFocusable(false);
        s.setUI(new GoldSliderUI(s));
        s.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        s.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                if (s.getUI() instanceof javax.swing.plaf.basic.BasicSliderUI)
                    s.setValue(((javax.swing.plaf.basic.BasicSliderUI) s.getUI()).valueForXPosition(e.getX()));
            }
        });
    }

    /** Gold slider: rounded track with a filled part and a round thumb. Clicking the track jumps there. */
    static class GoldSliderUI extends javax.swing.plaf.basic.BasicSliderUI {
        GoldSliderUI(JSlider s) { super(s); }
        @Override protected Dimension getThumbSize() { return new Dimension(24, 24); }
        @Override public void paintFocus(Graphics g) { }
        @Override public void paintTrack(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int cy = trackRect.y + trackRect.height / 2;
            int x0 = trackRect.x, x1 = trackRect.x + trackRect.width;
            g.setColor(alpha(GOLD, 100));
            g.fill(new RoundRectangle2D.Float(x0, cy - 4, x1 - x0, 8, 8, 8));
            int tx = thumbRect.x + thumbRect.width / 2;
            if (tx > x0) {
                g.setPaint(new GradientPaint(x0, 0, GOLD, x1, 0, GOLD_LIGHT));
                g.fill(new RoundRectangle2D.Float(x0, cy - 4, tx - x0, 8, 8, 8));
            }
            g.dispose();
        }
        @Override public void paintThumb(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            double cx = thumbRect.x + thumbRect.width / 2.0, cy = thumbRect.y + thumbRect.height / 2.0;
            g.setColor(alpha(GOLD_LIGHT, 70));
            g.fill(new Ellipse2D.Double(cx - 12, cy - 12, 24, 24));
            g.setColor(GOLD_LIGHT);
            g.fill(new Ellipse2D.Double(cx - 9, cy - 9, 18, 18));
            g.setColor(Color.WHITE);
            g.fill(new Ellipse2D.Double(cx - 4, cy - 4, 8, 8));
            g.dispose();
        }
    }

    /** Title row of a settings card: icon (0 = speaker, 1 = globe), title and an optional value on the right. */
    static class SettingTitle extends JComponent {
        private static final long serialVersionUID = 1L;
        final int icon;
        final String title;
        String right = "";
        SettingTitle(int icon, String title) {
            this.icon = icon; this.title = title;
            setPreferredSize(new Dimension(300, 28));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), h = getHeight(), oy = h / 2 - 9;
            g.translate(0, oy);
            g.setColor(GOLD_LIGHT);
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            if (icon == 0) {
                Path2D.Double sp = new Path2D.Double();
                sp.moveTo(0, 6); sp.lineTo(4, 6); sp.lineTo(10, 1); sp.lineTo(10, 17); sp.lineTo(4, 12); sp.lineTo(0, 12);
                sp.closePath();
                g.fill(sp);
                g.draw(new Arc2D.Double(7, 4, 8, 10, -55, 110, Arc2D.OPEN));
                g.draw(new Arc2D.Double(5, 1, 14, 16, -55, 110, Arc2D.OPEN));
            } else if (icon == 2) {
                g.fill(new Ellipse2D.Double(1, 11, 7, 5.5));
                g.fill(new Ellipse2D.Double(10, 9, 7, 5.5));
                g.setStroke(new BasicStroke(1.8f));
                g.drawLine(7, 13, 7, 3);
                g.drawLine(16, 11, 16, 1);
                g.setStroke(new BasicStroke(2.8f));
                g.drawLine(7, 3, 16, 1);
            } else {
                g.draw(new Ellipse2D.Double(1, 1, 16, 16));
                g.setStroke(new BasicStroke(1.4f));
                g.draw(new Ellipse2D.Double(5.5, 1, 7, 16));
                g.drawLine(1, 9, 17, 9);
                g.drawLine(3, 5, 15, 5);
                g.drawLine(3, 13, 15, 13);
            }
            g.translate(0, -oy);
            g.setColor(Color.WHITE);
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 16));
            g.drawString(title, 32, h / 2 + 6);
            if (!right.isEmpty()) {
                g.setColor(GOLD_LIGHT);
                g.setFont(new Font(RoyalGambit.SERIF, Font.PLAIN, 22));
                g.drawString(right, w - g.getFontMetrics().stringWidth(right), h / 2 + 7);
            }
            g.dispose();
        }
    }

    /** Rounded translucent card that groups one setting. */
    public static class SettingCard extends JPanel {
        private static final long serialVersionUID = 1L;
        public SettingCard() {
            setOpaque(false);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(new EmptyBorder(14, 20, 16, 20));
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            Shape s = new RoundRectangle2D.Float(1, 1, getWidth() - 2, getHeight() - 2, 20, 20);
            g.setColor(new Color(11, 21, 48, 210));
            g.fill(s);
            g.setColor(alpha(GOLD, 205));
            g.setStroke(new BasicStroke(1.3f));
            g.draw(s);
            g.dispose();
        }
    }

    /** Drop-down skin: gold chevron, gold frame, gold popup frame. */
    public static class GoldComboUI extends javax.swing.plaf.basic.BasicComboBoxUI {
        @Override protected JButton createArrowButton() {
            JButton b = new JButton() {
                @Override protected void paintComponent(Graphics g0) {
                    Graphics2D g = (Graphics2D) g0.create();
                    RoyalGambit.aa(g);
                    int cx = getWidth() / 2, cy = getHeight() / 2;
                    g.setColor(GOLD_LIGHT);
                    g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.drawLine(cx - 5, cy - 2, cx, cy + 3);
                    g.drawLine(cx, cy + 3, cx + 5, cy - 2);
                    g.dispose();
                }
            };
            b.setBorder(new EmptyBorder(0, 0, 0, 0));
            b.setContentAreaFilled(false);
            b.setFocusPainted(false);
            b.setPreferredSize(new Dimension(38, 38));
            return b;
        }
        @Override public void paintCurrentValue(Graphics g, Rectangle bounds, boolean hasFocus) {
            super.paintCurrentValue(g, bounds, false);   // keep dark panel + light text even while focused
        }
        @Override public void paintCurrentValueBackground(Graphics g, Rectangle r, boolean hasFocus) {
            g.setColor(BG_LIGHT);
            g.fillRect(r.x, r.y, r.width, r.height);
        }
        @Override protected javax.swing.plaf.basic.ComboPopup createPopup() {
            javax.swing.plaf.basic.BasicComboPopup pp = new javax.swing.plaf.basic.BasicComboPopup(comboBox) {
                @Override protected JScrollPane createScroller() {
                    JScrollPane sp = super.createScroller();
                    sp.setBorder(null);
                    sp.getVerticalScrollBar().setUnitIncrement(16);
                    HoverScrollBarUI.apply(sp);
                    return sp;
                }
            };
            pp.setBorder(BorderFactory.createLineBorder(GOLD, 1));
            return pp;
        }
    }

    static class StatTile extends JComponent {
        private static final long serialVersionUID = 1L;
        final String value, label;
        StatTile(String value, String label) {
            this.value = value; this.label = label;
            setPreferredSize(new Dimension(150, 100));
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), h = getHeight();
            Shape s = new RoundRectangle2D.Float(1, 1, w - 2, h - 2, 16, 16);
            g.setColor(new Color(GOLD.getRed(), GOLD.getGreen(), GOLD.getBlue(), 28));
            g.fill(s);
            g.setColor(GOLD);
            g.setStroke(new BasicStroke(1.4f));
            g.draw(s);
            g.setColor(GOLD_LIGHT);
            g.setFont(new Font(RoyalGambit.SERIF, Font.PLAIN, Math.max(22, (int) (h * 0.38))));
            centered(g, value, w / 2, (int) (h * 0.55));
            g.setColor(MUTED);
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 14));
            centered(g, label, w / 2, (int) (h * 0.80));
            g.dispose();
        }
    }

    static class AchRow extends JComponent {
        private static final long serialVersionUID = 1L;
        final String name, desc;
        final boolean got;
        AchRow(String name, String desc, boolean got) {
            this.name = name; this.desc = desc; this.got = got;
            setPreferredSize(new Dimension(400, 58));
            setMinimumSize(new Dimension(200, 58));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), h = getHeight();
            Shape s = new RoundRectangle2D.Float(1, 1, w - 2, h - 2, 14, 14);
            if (got) {
                g.setColor(new Color(GOLD.getRed(), GOLD.getGreen(), GOLD.getBlue(), 30));
                g.fill(s);
            }
            g.setColor(got ? GOLD : new Color(MUTED.getRed(), MUTED.getGreen(), MUTED.getBlue(), 120));
            g.setStroke(new BasicStroke(1.4f));
            g.draw(s);

            Shape star = starShape(34, h / 2.0, 14);
            if (got) { g.setColor(GOLD_LIGHT); g.fill(star); }
            else     { g.setColor(new Color(MUTED.getRed(), MUTED.getGreen(), MUTED.getBlue(), 140)); g.draw(star); }

            g.setColor(got ? Color.WHITE : MUTED);
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 16));
            g.drawString(name, 62, h / 2 - 3);
            g.setColor(MUTED);
            g.setFont(Lang.font(RoyalGambit.SANS, Font.PLAIN, 13));
            g.drawString(desc, 62, h / 2 + 15);

            g.setColor(got ? GOLD_LIGHT : MUTED);
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 12));
            String st = got ? "UNLOCKED" : "LOCKED";
            g.drawString(st, w - 16 - g.getFontMetrics().stringWidth(st), h / 2 + 4);
            g.dispose();
        }
    }

    // ---- Stats page components ----
    static final Color WIN_C  = new Color(0x6FCF97);
    static final Color LOSS_C = new Color(0xEB5757);
    static final Color DRAW_C = new Color(0x6FA8DC);

    public static Color alpha(Color c, int a) { return new Color(c.getRed(), c.getGreen(), c.getBlue(), a); }

    static final int[] RANK_AT = { 3, 10, 25, 50, 100 };
    static final String[] RANK_NEXT = { "Knight", "Bishop", "Rook", "Queen", "King" };

    /** Hero card: avatar, name, rank + progress to next rank, win-rate ring and a results bar. */
    static class StatsHero extends JComponent {
        private static final long serialVersionUID = 1L;
        final int wins, losses, draws, games, rate;
        final String name;
        StatsHero(String name, int wins, int losses, int draws) {
            this.name = name; this.wins = wins; this.losses = losses; this.draws = draws;
            this.games = wins + losses + draws;
            this.rate = games == 0 ? 0 : Math.round(100f * wins / games);
            setPreferredSize(new Dimension(440, 176));
            setMinimumSize(new Dimension(300, 176));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 176));
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), h = getHeight();
            Shape card = new RoundRectangle2D.Float(1, 1, w - 2, h - 2, 20, 20);
            g.setColor(new Color(11, 21, 48, 210));
            g.fill(card);
            g.setPaint(new GradientPaint(0, 0, alpha(GOLD, 46), 0, h, alpha(GOLD, 14)));
            g.fill(card);
            g.setColor(GOLD);
            g.setStroke(new BasicStroke(1.5f));
            g.draw(card);

            // avatar with gold ring
            int ad = 84, ax = 20, ay = 18;
            drawAvatar(g, BOTS[avatarIndex()], ax, ay, ad);
            g.setColor(GOLD_LIGHT);
            g.setStroke(new BasicStroke(2.5f));
            g.draw(new Ellipse2D.Double(ax - 3, ay - 3, ad + 6, ad + 6));

            // rank text
            int tx = ax + ad + 20;
            g.setColor(MUTED);
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 12));
            g.drawString("RANK", tx, ay + 14);
            g.setColor(GOLD_LIGHT);
            g.setFont(new Font(RoyalGambit.SERIF, Font.PLAIN, 30));
            g.drawString(rankTitle(), tx, ay + 46);

            // progress to next rank
            int nextIdx = -1;
            for (int i = 0; i < RANK_AT.length; i++) if (wins < RANK_AT[i]) { nextIdx = i; break; }
            int bx = tx, by = ay + 62, bw = Math.max(60, w - tx - 130 - 24), bh = 8;
            g.setColor(alpha(GOLD, 100));
            g.fill(new RoundRectangle2D.Float(bx, by, bw, bh, bh, bh));
            String note;
            if (nextIdx < 0) {
                g.setColor(GOLD_LIGHT);
                g.fill(new RoundRectangle2D.Float(bx, by, bw, bh, bh, bh));
                note = "Highest rank reached";
            } else {
                int from = nextIdx == 0 ? 0 : RANK_AT[nextIdx - 1], to = RANK_AT[nextIdx];
                float f = (wins - from) / (float) (to - from);
                g.setPaint(new GradientPaint(bx, 0, GOLD, bx + bw, 0, GOLD_LIGHT));
                g.fill(new RoundRectangle2D.Float(bx, by, Math.max(bh, bw * f), bh, bh, bh));
                int left = to - wins;
                note = left + (left == 1 ? " win" : " wins") + " to " + RANK_NEXT[nextIdx];
            }
            g.setColor(MUTED);
            g.setFont(Lang.font(RoyalGambit.SANS, Font.PLAIN, 13));
            g.drawString(note, bx, by + bh + 17);

            // win-rate ring
            int r = 44, cx = w - 24 - r - 6, cy = ay + 44;
            g.setStroke(new BasicStroke(9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(alpha(GOLD, 100));
            g.draw(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
            if (rate > 0) {
                g.setColor(WIN_C);
                g.draw(new Arc2D.Double(cx - r, cy - r, 2 * r, 2 * r, 90, -360.0 * rate / 100.0, Arc2D.OPEN));
            }
            g.setColor(Color.WHITE);
            g.setFont(new Font(RoyalGambit.SERIF, Font.PLAIN, 26));
            centered(g, rate + "%", cx, cy + 5);
            g.setColor(MUTED);
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 12));
            centered(g, "WIN RATE", cx, cy + 22);

            // results bar (wins / draws / losses)
            int rx = 20, rw = w - 40, ry = h - 30, rh = 10;
            g.setColor(MUTED);
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 12));
            g.drawString("RESULTS", rx, ry - 6);
            Shape track = new RoundRectangle2D.Float(rx, ry, rw, rh, rh, rh);
            g.setColor(alpha(GOLD, 90));
            g.fill(track);
            if (games > 0) {
                Shape oldClip = g.getClip();
                g.setClip(track);
                float x = rx;
                int[] vals = { wins, draws, losses };
                Color[] cols = { WIN_C, DRAW_C, LOSS_C };
                for (int i = 0; i < 3; i++) {
                    float seg = rw * vals[i] / (float) games;
                    g.setColor(cols[i]);
                    g.fill(new Rectangle2D.Float(x, ry, seg, rh));
                    x += seg;
                }
                g.setClip(oldClip);
            }
            g.dispose();
        }
    }

    /** Small stat card with a coloured accent line on top. */
    static class StatCard extends JComponent {
        private static final long serialVersionUID = 1L;
        final String value, label;
        final Color accent;
        StatCard(String value, String label, Color accent) {
            this.value = value; this.label = label; this.accent = accent;
            setPreferredSize(new Dimension(100, 86));
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), h = getHeight();
            Shape s = new RoundRectangle2D.Float(1, 1, w - 2, h - 2, 16, 16);
            g.setColor(new Color(11, 21, 48, 200));
            g.fill(s);
            g.setColor(alpha(GOLD, 24));
            g.fill(s);
            g.setColor(alpha(GOLD, 200));
            g.setStroke(new BasicStroke(1.3f));
            g.draw(s);
            // accent line
            g.setColor(accent);
            g.fill(new RoundRectangle2D.Float(w / 2f - 18, 1, 36, 4, 4, 4));
            g.setColor(accent == GOLD ? GOLD_LIGHT : accent);
            g.setFont(new Font(RoyalGambit.SERIF, Font.PLAIN, Math.max(24, (int) (h * 0.40))));
            centered(g, value, w / 2, (int) (h * 0.57));
            g.setColor(MUTED);
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 13));
            centered(g, label, w / 2, (int) (h * 0.84));
            g.dispose();
        }
    }

    /** Puzzle progress: one segment per stage, filled by the stars earned there. */
    static class PuzzleProgress extends JComponent {
        private static final long serialVersionUID = 1L;
        PuzzleProgress() {
            setPreferredSize(new Dimension(440, 86));
            setMinimumSize(new Dimension(300, 86));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 86));
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), h = getHeight();
            Shape s = new RoundRectangle2D.Float(1, 1, w - 2, h - 2, 16, 16);
            g.setColor(new Color(11, 21, 48, 200));
            g.fill(s);
            g.setColor(alpha(GOLD, 24));
            g.fill(s);
            g.setColor(alpha(GOLD, 200));
            g.setStroke(new BasicStroke(1.3f));
            g.draw(s);

            g.setColor(Color.WHITE);
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 14));
            g.drawString("Chess puzzles", 18, 26);
            g.setColor(GOLD_LIGHT);
            g.fill(starShape(w - 18 - 8, 21, 8));
            String right = totalStars() + " / " + (STAGES.length * 3);
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 14));
            g.drawString(right, w - 18 - 20 - g.getFontMetrics().stringWidth(right), 26);

            int n = STAGES.length, gap = 5, x0 = 18, sw = (w - 36 - gap * (n - 1)) / n, y = 40, sh = 12;
            for (int i = 0; i < n; i++) {
                int x = x0 + i * (sw + gap);
                Shape seg = new RoundRectangle2D.Float(x, y, sw, sh, 6, 6);
                g.setColor(alpha(GOLD, 90));
                g.fill(seg);
                if (stars[i] > 0) {
                    g.setColor(stars[i] >= 3 ? GOLD_LIGHT : alpha(GOLD, 110 + stars[i] * 35));
                    g.fill(seg);
                }
            }
            g.setColor(MUTED);
            g.setFont(Lang.font(RoyalGambit.SANS, Font.PLAIN, 13));
            g.drawString(completedCount() + " of " + STAGES.length + " stages solved", 18, 76);
            g.dispose();
        }
    }

    /** Pill showing how many games were played in one mode. */
    static class ModeChip extends JComponent {
        private static final long serialVersionUID = 1L;
        final String label, value;
        ModeChip(String label, int value) {
            this.label = label; this.value = String.valueOf(value);
            setPreferredSize(new Dimension(120, 36));
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), h = getHeight();
            Shape s = new RoundRectangle2D.Float(1, 1, w - 2, h - 2, h - 2, h - 2);
            g.setColor(new Color(11, 21, 48, 200));
            g.fill(s);
            g.setColor(alpha(GOLD, 24));
            g.fill(s);
            g.setColor(alpha(GOLD, 170));
            g.setStroke(new BasicStroke(1.2f));
            g.draw(s);
            g.setColor(MUTED);
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 13));
            g.drawString(label, 16, h / 2 + 5);
            g.setColor(GOLD_LIGHT);
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 15));
            g.drawString(value, w - 16 - g.getFontMetrics().stringWidth(value), h / 2 + 5);
            g.dispose();
        }
    }

    static JPanel closeRow(JDialog d) {
        JPanel s = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        s.setOpaque(false);
        s.setBorder(new EmptyBorder(14, 0, 0, 0));
        s.add(gold(Lang.tr("CLOSE"), 150, 44, d::dispose));
        return s;
    }

    // ---- dialogs ----
    static void showProfile(Component parent, String player, Consumer<String> onNameSaved) {
        JDialog d = menuDialog(parent, Lang.tr("Profile"), 540, 740);
        JPanel p = (JPanel) d.getContentPane();
        p.add(header(Lang.tr("PROFILE"), Lang.tr("Choose your name and avatar")), BorderLayout.NORTH);

        int[] sel = { avatarIndex() };
        AvatarView big = new AvatarView(sel[0]);
        RoyalGambit.fix(big, 160, 160);

        JTextField name = new JTextField();
        name.setDocument(new PlainDocument() {
            @Override public void insertString(int off, String str, AttributeSet a) throws BadLocationException {
                if (str == null) return;
                int room = MAX_NAME - getLength();
                if (room <= 0) return;
                super.insertString(off, str.length() > room ? str.substring(0, room) : str, a);
            }
        });
        name.setText(player == null || player.isEmpty() ? "Player" : player);
        name.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 21));
        name.setForeground(Color.WHITE);
        name.setCaretColor(GOLD_LIGHT);
        name.setToolTipText(Lang.trf("Your player name (max %s characters)", MAX_NAME));
        NameBox nameBox = new NameBox(name);

        RankPill rank = new RankPill(rankTitle());
        SectionLabel pickLabel = new SectionLabel(Lang.tr("CHOOSE YOUR AVATAR"));
        JLabel avInfo = lbl(BOTS[sel[0]].name + "  -  " + Lang.tr(BOTS[sel[0]].tagline), 13, Font.BOLD, GOLD_LIGHT, RoyalGambit.SANS);

        JPanel grid = new JPanel(new GridLayout(2, 4, 10, 10));   // 8 avatars
        grid.setOpaque(false);
        grid.setMaximumSize(new Dimension(390, 188));
        AvatarPick[] picks = new AvatarPick[BOTS.length];
        for (int i = 0; i < BOTS.length; i++) {
            final int idx = i;
            picks[i] = new AvatarPick(i, () -> {
                sel[0] = idx;
                big.idx = idx;
                big.repaint();
                avInfo.setText(BOTS[idx].name + "  -  " + Lang.tr(BOTS[idx].tagline));
                for (AvatarPick a : picks) { a.on = a.idx == idx; a.repaint(); }
            });
            picks[i].on = i == sel[0];
            grid.add(picks[i]);
        }

        JPanel mid = new JPanel();
        mid.setOpaque(false);
        mid.setLayout(new BoxLayout(mid, BoxLayout.Y_AXIS));
        for (JComponent c : new JComponent[] { big, nameBox, rank, pickLabel, avInfo, grid })
            c.setAlignmentX(Component.CENTER_ALIGNMENT);
        mid.add(big);
        mid.add(Box.createVerticalStrut(6));
        mid.add(nameBox);
        mid.add(Box.createVerticalStrut(10));
        mid.add(rank);
        mid.add(Box.createVerticalStrut(18));
        mid.add(pickLabel);
        mid.add(Box.createVerticalStrut(6));
        mid.add(avInfo);
        mid.add(Box.createVerticalStrut(10));
        mid.add(grid);
        p.add(mid, BorderLayout.CENTER);

        Runnable save = () -> {
            putI("profile.avatar", sel[0]);
            String n = name.getText().trim();
            if (n.isEmpty()) n = player == null || player.isEmpty() ? "Player" : player;   // never save a blank name
            if (onNameSaved != null) onNameSaved.accept(n);
            d.dispose();
            for (Window w : Window.getWindows()) w.repaint();
        };
        name.addActionListener(e -> save.run());          // Enter saves

        JPanel south = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        south.setOpaque(false);
        south.setBorder(new EmptyBorder(16, 0, 8, 0));
        south.add(outline(Lang.tr("CANCEL"), 130, 44, 13, d::dispose));
        south.add(gold(Lang.tr("SAVE"), 150, 44, save));
        p.add(south, BorderLayout.SOUTH);
        d.setVisible(true);
    }

    static void showStats(Component parent, String player) {
        JDialog d = menuDialog(parent, Lang.tr("Stats"), 580, 690);
        JPanel p = (JPanel) d.getContentPane();
        String who = player == null || player.isEmpty() ? "Player" : player;
        p.add(header(Lang.tr("STATS"), null), BorderLayout.NORTH);

        int wins = stat("win"), losses = stat("loss"), draws = stat("draw");
        int games = stat("games");

        JPanel col = new JPanel();
        col.setOpaque(false);
        col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));

        StatsHero hero = new StatsHero(who, wins, losses, draws);
        hero.setAlignmentX(Component.CENTER_ALIGNMENT);
        col.add(hero);
        col.add(Box.createVerticalStrut(12));

        JPanel tiles = new JPanel(new GridLayout(1, 4, 10, 0));
        tiles.setOpaque(false);
        tiles.add(new StatCard(String.valueOf(games), "Played", GOLD));
        tiles.add(new StatCard(String.valueOf(wins), "Wins", WIN_C));
        tiles.add(new StatCard(String.valueOf(draws), "Draws", DRAW_C));
        tiles.add(new StatCard(String.valueOf(losses), "Losses", LOSS_C));
        tiles.setMaximumSize(new Dimension(Integer.MAX_VALUE, 86));
        tiles.setAlignmentX(Component.CENTER_ALIGNMENT);
        col.add(tiles);
        col.add(Box.createVerticalStrut(12));

        PuzzleProgress pp = new PuzzleProgress();
        pp.setAlignmentX(Component.CENTER_ALIGNMENT);
        col.add(pp);
        col.add(Box.createVerticalStrut(12));

        JPanel chips = new JPanel(new GridLayout(1, 2, 10, 0));
        chips.setOpaque(false);
        chips.add(new ModeChip("Vs Bot", stat("bot")));
        chips.add(new ModeChip("Local", stat("local")));
        chips.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        chips.setAlignmentX(Component.CENTER_ALIGNMENT);
        col.add(chips);

        if (games == 0) {
            JLabel hint = lbl("Play your first game to start your record.", 13, Font.PLAIN, MUTED, RoyalGambit.SANS);
            hint.setAlignmentX(Component.CENTER_ALIGNMENT);
            hint.setBorder(new EmptyBorder(12, 0, 0, 0));
            col.add(hint);
        }

        p.add(col, BorderLayout.CENTER);
        p.add(closeRow(d), BorderLayout.SOUTH);
        d.setVisible(true);
    }

    static void showAchievements(Component parent) {
        JDialog d = menuDialog(parent, Lang.tr("Achievements"), 580, 720);
        JPanel p = (JPanel) d.getContentPane();
        boolean[] got = achievements();
        int[][] prog = achProgress();
        int n = 0, firstLocked = -1;
        for (int i = 0; i < got.length; i++) {
            if (got[i]) n++;
            else if (firstLocked < 0) firstLocked = i;
        }
        String next = firstLocked < 0 ? "Legend! Every achievement unlocked." : "Next goal: " + ACH_NAME[firstLocked];

        JPanel north = new JPanel(new BorderLayout());
        north.setOpaque(false);
        north.setBorder(new EmptyBorder(0, 0, 12, 0));
        north.add(header(Lang.tr("ACHIEVEMENTS"), null), BorderLayout.NORTH);
        north.add(new AchSummary(n, got.length, next), BorderLayout.CENTER);
        p.add(north, BorderLayout.NORTH);

        JPanel list = new JPanel();
        list.setOpaque(false);
        list.setBorder(new EmptyBorder(0, 0, 0, 6));
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        for (int i = 0; i < got.length; i++) {
            list.add(new AchCard(ACH_NAME[i], ACH_DESC[i], got[i], prog[i][0], prog[i][1]));
            list.add(Box.createVerticalStrut(10));
        }
        JScrollPane sp = new JScrollPane(list, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.setBorder(null);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        HoverScrollBarUI.apply(sp);
        p.add(sp, BorderLayout.CENTER);
        p.add(closeRow(d), BorderLayout.SOUTH);
        d.setVisible(true);
    }

    static void showSettings(Component parent) {
        JDialog d = menuDialog(parent, Lang.tr("Settings"), 540, 700);
        JPanel p = (JPanel) d.getContentPane();
        p.add(header(Lang.tr("SETTINGS"), null), BorderLayout.NORTH);

        // ---- Sound card ----
        int vol = getI("settings.volume", 70);
        SettingTitle soundTitle = new SettingTitle(0, Lang.tr("Sound effects"));
        soundTitle.right = vol + "%";
        JSlider sl = new JSlider(0, 100, vol);
        goldSlider(sl);
        sl.addChangeListener(e -> { soundTitle.right = sl.getValue() + "%"; soundTitle.repaint(); });
        JLabel lo = lbl("Mute", 13, Font.BOLD, new Color(0xFFF8E6), RoyalGambit.SANS);
        JLabel hi = lbl("Max", 13, Font.BOLD, new Color(0xFFF8E6), RoyalGambit.SANS);
        JPanel ends = new JPanel(new BorderLayout());
        ends.setOpaque(false);
        ends.add(lo, BorderLayout.WEST);
        ends.add(hi, BorderLayout.EAST);
        ends.setMaximumSize(new Dimension(Integer.MAX_VALUE, 18));

        SettingCard soundCard = new SettingCard();
        for (JComponent c : new JComponent[] { soundTitle, sl, ends }) c.setAlignmentX(Component.LEFT_ALIGNMENT);
        soundCard.add(soundTitle);
        soundCard.add(Box.createVerticalStrut(8));
        soundCard.add(sl);
        soundCard.add(ends);
        soundCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, soundCard.getPreferredSize().height));

        // ---- Music card (live preview while dragging; Cancel / closing restores the saved volume) ----
        final int musOld = Music.savedVolume();
        SettingTitle musicTitle = new SettingTitle(2, Lang.tr("Background music"));
        musicTitle.right = musOld == 0 ? "Off" : musOld + "%";
        JSlider ms = new JSlider(0, 100, musOld);
        goldSlider(ms);
        ms.addChangeListener(e -> {
            musicTitle.right = ms.getValue() == 0 ? "Off" : ms.getValue() + "%";
            musicTitle.repaint();
            Music.setVolume(ms.getValue());
        });
        SettingCard musicCard = new SettingCard();
        for (JComponent c : new JComponent[] { musicTitle, ms }) c.setAlignmentX(Component.LEFT_ALIGNMENT);
        musicCard.add(musicTitle);
        musicCard.add(Box.createVerticalStrut(8));
        musicCard.add(ms);
        musicCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, musicCard.getPreferredSize().height));
        final boolean[] saved = { false };

        // ---- Language card: drop-down with 20 languages (each shown in its own writing), applied on SAVE ----
        SettingTitle langTitle = new SettingTitle(1, Lang.tr("Language"));
        JComboBox<String> cb = new JComboBox<>(Lang.NAMES);
        cb.setUI(new GoldComboUI());
        cb.setSelectedItem(Lang.current);
        cb.setMaximumRowCount(8);
        cb.setFont(new Font(Font.DIALOG, Font.PLAIN, 15));      // the Dialog font can draw every script
        cb.setBackground(BG_LIGHT);
        cb.setForeground(CREAM);
        cb.setBorder(BorderFactory.createLineBorder(alpha(GOLD, 170), 1));
        cb.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                                    boolean sel, boolean focus) {
                super.getListCellRendererComponent(list, value, index, sel, focus);
                setText(Lang.label(String.valueOf(value)));
                setFont(new Font(Font.DIALOG, Font.PLAIN, 15));
                setOpaque(true);
                setBackground(sel ? GOLD : BG_LIGHT);
                setForeground(sel ? INK : CREAM);
                setBorder(new EmptyBorder(6, 14, 6, 10));
                return this;
            }
        });
        cb.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        cb.setPreferredSize(new Dimension(300, 40));

        SettingCard langCard = new SettingCard();
        for (JComponent c : new JComponent[] { langTitle, cb }) c.setAlignmentX(Component.LEFT_ALIGNMENT);
        langCard.add(langTitle);
        langCard.add(Box.createVerticalStrut(10));
        langCard.add(cb);
        langCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, langCard.getPreferredSize().height));

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        soundCard.setAlignmentX(Component.CENTER_ALIGNMENT);
        musicCard.setAlignmentX(Component.CENTER_ALIGNMENT);
        langCard.setAlignmentX(Component.CENTER_ALIGNMENT);
        form.add(soundCard);
        form.add(Box.createVerticalStrut(14));
        form.add(musicCard);
        form.add(Box.createVerticalStrut(14));
        form.add(langCard);
        form.add(Box.createVerticalGlue());
        p.add(form, BorderLayout.CENTER);

        JPanel south = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        south.setOpaque(false);
        south.setBorder(new EmptyBorder(14, 0, 8, 0));
        south.add(outline(Lang.tr("CANCEL"), 130, 44, 13, d::dispose));
        south.add(gold(Lang.tr("SAVE"), 150, 44, () -> {
            putI("settings.volume", sl.getValue());
            putI(Music.KEY_VOLUME, ms.getValue());
            saved[0] = true;
            String chosen = String.valueOf(cb.getSelectedItem());
            putS("settings.language", chosen);
            Lang.set(chosen);                                   // every text from now on is in the new language
            d.dispose();
            Window w = parent instanceof Window ? (Window) parent : SwingUtilities.getWindowAncestor(parent);
            if (w instanceof Page) ((Page) w).applyLanguage();  // refresh the main menu right away
        }));
        p.add(south, BorderLayout.SOUTH);
        d.addWindowListener(new WindowAdapter() {            // cancelled or closed with X: undo the live preview
            @Override public void windowClosed(WindowEvent e) { if (!saved[0]) Music.setVolume(musOld); }
        });
        d.setVisible(true);
    }

    // =====================================================================
    //  Main-menu royal style: crown title, gold rules, ticket-shaped buttons with a diamond badge
    // =====================================================================
    /** Gold line that is strong at xStrong and fades out towards xWeak. */
    static void fadeLine(Graphics2D g, int xStrong, int xWeak, int y) {
        int len = Math.abs(xWeak - xStrong);
        if (len < 4) return;
        g.setPaint(new GradientPaint(xStrong, 0, alpha(GOLD_LIGHT, 235), xWeak, 0, alpha(GOLD, 0)));
        g.fillRect(Math.min(xStrong, xWeak), y, len, 2);
    }

    static void diamond(Graphics2D g, double cx, double cy, double r) {
        Path2D.Double d = new Path2D.Double();
        d.moveTo(cx, cy - r); d.lineTo(cx + r * 0.75, cy); d.lineTo(cx, cy + r); d.lineTo(cx - r * 0.75, cy); d.closePath();
        g.fill(d);
    }

    /** Most elegant installed serif for display text (falls back to the game's serif). */
    static final String ELEGANT = pickElegantFont();
    static String pickElegantFont() {
        String[] c = { "Cinzel", "Trajan Pro", "Trajan Pro 3", "Cormorant Garamond", "Cormorant", "Playfair Display",
                       "Palatino Linotype", "Book Antiqua", "Palatino", "Georgia", "Garamond", RoyalGambit.SERIF };
        java.util.Set<String> have = new java.util.HashSet<>(java.util.Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String n : c) if (have.contains(n)) return n;
        return RoyalGambit.SERIF;
    }
    /** Elegant family if it can draw the text (Latin), otherwise the language-aware font so other scripts still render. */
    static String elegantFamily(String text) {
        return new Font(ELEGANT, Font.PLAIN, 12).canDisplayUpTo(text) == -1 ? ELEGANT : Lang.font(RoyalGambit.SERIF, Font.PLAIN, 12).getFamily();
    }

    /** Elegant title crown: five swept points with pearl finials, a jewelled band, soft shine and a fine outline. */
    static void drawTitleCrown(Graphics2D g0, double cx, double yb, double cw, double ch) {
        Graphics2D g = (Graphics2D) g0.create();
        double y0 = yb - ch, bandTop = y0 + ch * 0.76, bandH = ch * 0.24;
        double[][] tips = { {-0.46, 0.34}, {-0.23, 0.20}, {0, 0.07}, {0.23, 0.20}, {0.46, 0.34} };
        double[] valleyY = { 0.62, 0.57, 0.57, 0.62 };
        double[] valleyX = { -0.345, -0.115, 0.115, 0.345 };
        Path2D.Double body = new Path2D.Double();
        body.moveTo(cx - cw * 0.46, y0 + ch * 0.80);
        body.lineTo(cx + tips[0][0] * cw, y0 + tips[0][1] * ch);
        for (int i = 0; i < 4; i++) {
            double ax = cx + tips[i][0] * cw;
            double vx = cx + valleyX[i] * cw, vy = y0 + valleyY[i] * ch;
            double bx = cx + tips[i + 1][0] * cw, by = y0 + tips[i + 1][1] * ch;
            body.quadTo(ax + (vx - ax) * 0.38, vy, vx, vy);
            body.quadTo(bx - (bx - vx) * 0.38, vy, bx, by);
        }
        body.lineTo(cx + cw * 0.46, y0 + ch * 0.80);
        body.closePath();

        // soft shadow, then the gold body
        g.translate(0, 1.2);
        g.setColor(new Color(0, 0, 0, 70));
        g.fill(body);
        g.translate(0, -1.2);
        g.setPaint(new LinearGradientPaint(0, (float) y0, 0, (float) bandTop, new float[] { 0f, 0.5f, 1f },
                new Color[] { new Color(0xFFF1BE), new Color(0xE9BE56), new Color(0xB98A2E) }));
        g.fill(body);

        // gentle highlight on the left half, fine ribs rising from each valley
        Shape oldClip = g.getClip();
        g.clip(body);
        g.setPaint(new GradientPaint((float) (cx - cw * 0.5), 0, new Color(255, 255, 255, 120), (float) cx, 0, new Color(255, 255, 255, 0)));
        g.fill(new Rectangle2D.Double(cx - cw * 0.5, y0, cw, ch));
        g.setColor(alpha(new Color(0x7A5A16), 70));
        g.setStroke(new BasicStroke(1f));
        for (int i = 0; i < 4; i++)
            g.draw(new Line2D.Double(cx + valleyX[i] * cw, y0 + valleyY[i] * ch, cx + valleyX[i] * cw, bandTop));
        g.setClip(oldClip);

        g.setColor(alpha(new Color(0x6B4E14), 190));
        g.setStroke(new BasicStroke(1.1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(body);

        // band
        RoundRectangle2D.Double band = new RoundRectangle2D.Double(cx - cw * 0.5, bandTop, cw, bandH, bandH, bandH);
        g.setPaint(new LinearGradientPaint(0, (float) band.y, 0, (float) (band.y + band.height), new float[] { 0f, 0.45f, 1f },
                new Color[] { new Color(0xFBE29A), new Color(0xE0B04A), new Color(0xA97A22) }));
        g.fill(band);
        g.setColor(alpha(new Color(0x6B4E14), 200));
        g.draw(band);
        g.setColor(new Color(255, 255, 255, 150));
        g.draw(new Line2D.Double(cx - cw * 0.5 + bandH * 0.6, band.y + 2, cx + cw * 0.5 - bandH * 0.6, band.y + 2));

        // jewels: sapphire in the middle, small pearls beside it
        double gr = Math.max(3, ch * 0.10);
        g.setColor(new Color(0x2B49B8));
        diamond(g, cx, band.y + bandH / 2, gr);
        g.setColor(new Color(255, 255, 255, 190));
        diamond(g, cx - gr * 0.25, band.y + bandH / 2 - gr * 0.25, gr * 0.28);
        double sr = Math.max(1.6, ch * 0.04);
        g.setColor(mix(GOLD_LIGHT, Color.WHITE, 0.8f));
        for (int k : new int[] { -2, -1, 1, 2 })
            g.fill(new Ellipse2D.Double(cx + k * cw * 0.17 - sr, band.y + bandH / 2 - sr, 2 * sr, 2 * sr));

        // pearl finials on the five tips (the centre one is larger)
        for (int i = 0; i < tips.length; i++) {
            double r = Math.max(2.4, ch * (i == 2 ? 0.095 : 0.07));
            double px = cx + tips[i][0] * cw, py = y0 + tips[i][1] * ch - r * 0.4;
            g.setPaint(new RadialGradientPaint(new Point2D.Double(px - r * 0.35, py - r * 0.35), (float) (r * 1.5),
                    new float[] { 0f, 0.55f, 1f },
                    new Color[] { Color.WHITE, new Color(0xF7ECCF), new Color(0xC9A24E) }));
            g.fill(new Ellipse2D.Double(px - r, py - r, 2 * r, 2 * r));
            g.setColor(alpha(new Color(0x6B4E14), 150));
            g.setStroke(new BasicStroke(0.8f));
            g.draw(new Ellipse2D.Double(px - r, py - r, 2 * r, 2 * r));
        }
        g.dispose();
    }

    /** "ROYAL GAMBIT": gold small-caps title under a crown with fading lines at its sides. */
    static class FancyTitle extends JLabel {
        private static final long serialVersionUID = 1L;
        int crownH = 40;
        FancyTitle(String t) { super(t, SwingConstants.CENTER); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), cx = w / 2;

            // crown
            double ch = crownH * 0.9, cw = ch * 1.5, yb = crownH - 2;
            drawTitleCrown(g, cx, yb, cw, ch);
            int ly = (int) (yb - ch * 0.45);
            fadeLine(g, (int) (cx - cw / 2 - 22), Math.max(10, (int) (cx - cw / 2 - 22 - 200)), ly);
            fadeLine(g, (int) (cx + cw / 2 + 22), Math.min(w - 10, (int) (cx + cw / 2 + 22 + 200)), ly);

            // small-caps text: big first letter of each word, smaller rest, letter-spaced, outlined, gold-foil gradient
            String[] words = getText().split(" ");
            String fam = elegantFamily(getText());
            int size = Math.max(12, getFont().getSize());
            Font big, small; FontMetrics fb, fs; double total, track, wordGap;
            while (true) {
                big = new Font(fam, Font.BOLD, size);
                small = new Font(fam, Font.BOLD, Math.round(size * 0.76f));
                fb = g.getFontMetrics(big); fs = g.getFontMetrics(small);
                track = size * 0.055;                       // gentle tracking between letters
                wordGap = size * 0.34;
                total = 0;
                for (int i = 0; i < words.length; i++) {
                    String wd = words[i];
                    if (wd.isEmpty()) continue;
                    total += fb.charWidth(wd.charAt(0)) + track;
                    for (int k = 1; k < wd.length(); k++) total += fs.charWidth(wd.charAt(k)) + track;
                    if (i < words.length - 1) total += wordGap;
                }
                total -= track;
                if (total <= w - 24 || size <= 12) break;
                size -= 2;
            }
            double x0 = (w - total) / 2.0;
            int base = crownH + 8 + fb.getAscent();
            int capH = (int) (size * 0.70);
            Paint foil = new LinearGradientPaint(0, base - capH, 0, base,
                    new float[] { 0f, 0.42f, 0.55f, 1f },
                    new Color[] { new Color(0xFFF6D6), new Color(0xE9C46A), new Color(0xD2A94A), new Color(0x9C7425) });
            Paint silver = new LinearGradientPaint(0, base - capH, 0, base,
                    new float[] { 0f, 0.42f, 0.55f, 1f },
                    new Color[] { Color.WHITE, new Color(0xEEF2FF), new Color(0xC3CEF0), new Color(0x8F9DCB) });
            float edge = Math.max(0.9f, size / 46f);
            for (int pass = 0; pass < 3; pass++) {
                double px = x0;
                for (int i = 0; i < words.length; i++) {
                    String wd = words[i];
                    if (wd.isEmpty()) continue;
                    boolean silverWord = words.length > 1 && i == 0;     // ROYAL silver-white, GAMBIT gold
                    for (int k = 0; k < wd.length(); k++) {
                        Font f = k == 0 ? big : small;
                        FontMetrics m = k == 0 ? fb : fs;
                        Shape o = new TextLayout(String.valueOf(wd.charAt(k)), f, g.getFontRenderContext())
                                .getOutline(AffineTransform.getTranslateInstance(px, base));
                        if (pass == 0) {                                    // soft drop shadow
                            Graphics2D gs = (Graphics2D) g.create();
                            gs.translate(0, Math.max(2, size / 22.0));
                            gs.setColor(new Color(10, 14, 40, 120));
                            gs.setStroke(new BasicStroke(edge * 2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                            gs.draw(o); gs.fill(o);
                            gs.dispose();
                        } else if (pass == 1) {                             // fine dark outline (navy for the silver word)
                            g.setColor(silverWord ? new Color(0x1B2358) : new Color(0x5A4210));
                            g.setStroke(new BasicStroke(edge, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                            g.draw(o);
                        } else {                                            // gold foil + thin highlight
                            g.setPaint(silverWord ? silver : foil);
                            g.fill(o);
                            g.setColor(new Color(255, 250, 225, 90));
                            g.setStroke(new BasicStroke(Math.max(0.6f, edge * 0.45f)));
                            Shape old = g.getClip();
                            g.clip(new Rectangle2D.Double(0, base - capH - size * 0.15, w, capH * 0.40));
                            g.draw(o);
                            g.setClip(old);
                        }
                        px += m.charWidth(wd.charAt(k)) + track;
                    }
                    if (i < words.length - 1) px += wordGap;
                }
            }
            g.dispose();
        }
    }

    /** "Welcome, name" with fading gold lines at its sides and a diamond rule below. */
    static class FancyWelcome extends JLabel {
        private static final long serialVersionUID = 1L;
        FancyWelcome(String t) { super(t, SwingConstants.CENTER); }
        static double spaced(FontMetrics m, String s, double trk) {
            double r = 0;
            for (int i = 0; i < s.length(); i++) r += m.charWidth(s.charAt(i)) + trk;
            return Math.max(0, r - trk);
        }
        static double spacedDraw(Graphics2D g, Font f, String s, double x, double y, double trk) {
            FontMetrics m = g.getFontMetrics(f);
            g.setFont(f);
            for (int i = 0; i < s.length(); i++) {
                g.drawString(String.valueOf(s.charAt(i)), (float) x, (float) y);
                x += m.charWidth(s.charAt(i)) + trk;
            }
            return x;
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), bottom = getInsets().bottom, th = getHeight() - bottom;
            String t = getText();
            // "Welcome," in soft ivory italic, the name in gold; letter-spaced for an elegant feel
            int comma = t.indexOf(',');
            String lead = comma >= 0 ? t.substring(0, comma + 1) : "";
            String rest = comma >= 0 ? t.substring(comma + 1) : t;
            String fam = elegantFamily(t);
            float sz = Math.max(11f, getFont().getSize2D() * 1.12f);
            Font fl, fr; FontMetrics ml, mr; double trk, gap, tw;
            while (true) {
                fl = new Font(fam, Font.ITALIC, Math.round(sz));
                fr = new Font(fam, Font.BOLD | Font.ITALIC, Math.round(sz));
                ml = g.getFontMetrics(fl); mr = g.getFontMetrics(fr);
                trk = sz * 0.05; gap = lead.isEmpty() ? 0 : sz * 0.30;
                tw = spaced(ml, lead, trk) + gap + spaced(mr, rest.trim(), trk);
                if (tw <= w - 20 || sz <= 9) break;
                sz -= 1f;
            }
            int x = (int) ((w - tw) / 2), y = (th - ml.getHeight()) / 2 + ml.getAscent();
            double px = x;
            for (int pass = 0; pass < 2; pass++) {
                px = x;
                if (!lead.isEmpty()) {
                    if (pass == 0) g.setColor(new Color(10, 14, 40, 130)); else g.setColor(new Color(0xF6EFD8));
                    px = spacedDraw(g, fl, lead, px, y + (pass == 0 ? 2 : 0), trk) + gap;
                }
                if (pass == 0) g.setColor(new Color(10, 14, 40, 130));
                else g.setPaint(new GradientPaint(0, y - ml.getAscent(), mix(GOLD_LIGHT, Color.WHITE, 0.55f), 0, y, GOLD));
                spacedDraw(g, fr, rest.trim(), px, y + (pass == 0 ? 2 : 0), trk);
            }
            int len = (int) Math.min(160, (w - tw) / 2 - 26);
            fadeLine(g, x - 16, x - 16 - len, th / 2);
            fadeLine(g, (int) (x + tw + 16), (int) (x + tw + 16 + len), th / 2);
            if (bottom >= 14) {
                int cy = th + bottom / 2, cx = w / 2;
                g.setColor(GOLD);
                diamond(g, cx, cy, 5);
                int l2 = Math.min(150, w / 2 - 20);
                fadeLine(g, cx - 12, cx - 12 - l2, cy - 1);
                fadeLine(g, cx + 12, cx + 12 + l2, cy - 1);
            }
            g.dispose();
        }
    }

    /** Gold line with a diamond in the middle (bottom decoration of the menu). */
    static class GoldRule extends JComponent {
        private static final long serialVersionUID = 1L;
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), cx = w / 2, cy = getHeight() / 2, len = Math.min(190, w / 2 - 20);
            fadeLine(g, cx - 14, cx - 14 - len, cy - 1);
            fadeLine(g, cx + 14, cx + 14 + len, cy - 1);
            g.setColor(GOLD_LIGHT);
            diamond(g, cx, cy, 6);
            g.dispose();
        }
    }

    /** Vector icons for the menu badges: 0 = robot, 1 = two players, 2 = puzzle piece. */
    static void menuIcon(Graphics2D g, int kind, double cx, double cy, double S, Color c, Color hole) {
        g.setColor(c);
        if (kind == 0) {
            g.fill(new RoundRectangle2D.Double(cx - 0.40 * S, cy - 0.16 * S, 0.80 * S, 0.58 * S, 0.22 * S, 0.22 * S));   // head
            g.fill(new RoundRectangle2D.Double(cx - 0.50 * S, cy + 0.02 * S, 0.09 * S, 0.24 * S, 0.05 * S, 0.05 * S));   // ears
            g.fill(new RoundRectangle2D.Double(cx + 0.41 * S, cy + 0.02 * S, 0.09 * S, 0.24 * S, 0.05 * S, 0.05 * S));
            g.setStroke(new BasicStroke((float) (0.07 * S), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(cx, cy - 0.16 * S, cx, cy - 0.34 * S));                                             // antenna
            g.fill(new Ellipse2D.Double(cx - 0.08 * S, cy - 0.44 * S, 0.16 * S, 0.16 * S));
            g.setColor(hole);
            g.fill(new Ellipse2D.Double(cx - 0.24 * S, cy + 0.02 * S, 0.15 * S, 0.15 * S));                              // eyes
            g.fill(new Ellipse2D.Double(cx + 0.09 * S, cy + 0.02 * S, 0.15 * S, 0.15 * S));
        } else if (kind == 1) {
            g.fill(new Ellipse2D.Double(cx + 0.06 * S, cy - 0.38 * S, 0.30 * S, 0.30 * S));                              // back player
            g.fill(new Arc2D.Double(cx - 0.06 * S, cy - 0.04 * S, 0.54 * S, 0.50 * S, 0, 180, Arc2D.CHORD));
            g.setColor(hole);                                                                                            // separation outline
            g.setStroke(new BasicStroke((float) (0.07 * S)));
            g.draw(new Ellipse2D.Double(cx - 0.40 * S, cy - 0.30 * S, 0.36 * S, 0.36 * S));
            g.draw(new Arc2D.Double(cx - 0.52 * S, cy + 0.12 * S, 0.60 * S, 0.60 * S, 0, 180, Arc2D.CHORD));
            g.setColor(c);
            g.fill(new Ellipse2D.Double(cx - 0.40 * S, cy - 0.30 * S, 0.36 * S, 0.36 * S));                              // front player
            g.fill(new Arc2D.Double(cx - 0.52 * S, cy + 0.12 * S, 0.60 * S, 0.60 * S, 0, 180, Arc2D.CHORD));
        } else if (kind == 3) {                                                                                           // graduation cap
            Path2D.Double top = new Path2D.Double();
            top.moveTo(cx, cy - 0.38 * S); top.lineTo(cx + 0.54 * S, cy - 0.12 * S);
            top.lineTo(cx, cy + 0.14 * S); top.lineTo(cx - 0.54 * S, cy - 0.12 * S); top.closePath();
            g.fill(top);
            g.setColor(hole);                                                                                            // gap between board and cap
            g.setStroke(new BasicStroke((float) (0.07 * S), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D.Double edge = new Path2D.Double();
            edge.moveTo(cx - 0.54 * S, cy - 0.12 * S); edge.lineTo(cx, cy + 0.14 * S); edge.lineTo(cx + 0.54 * S, cy - 0.12 * S);
            g.draw(edge);
            g.setColor(c);
            Path2D.Double base = new Path2D.Double();
            base.moveTo(cx - 0.30 * S, cy + 0.04 * S); base.lineTo(cx - 0.30 * S, cy + 0.26 * S);
            base.quadTo(cx, cy + 0.44 * S, cx + 0.30 * S, cy + 0.26 * S); base.lineTo(cx + 0.30 * S, cy + 0.04 * S);
            base.lineTo(cx, cy + 0.17 * S); base.closePath();
            g.fill(base);
            g.setStroke(new BasicStroke((float) (0.06 * S), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(cx + 0.46 * S, cy - 0.09 * S, cx + 0.46 * S, cy + 0.22 * S));                      // tassel
            g.fill(new Ellipse2D.Double(cx + 0.41 * S, cy + 0.20 * S, 0.10 * S, 0.12 * S));
        } else if (kind == 4) {                                                                                           // speech bubble
            g.fill(new RoundRectangle2D.Double(cx - 0.46 * S, cy - 0.36 * S, 0.92 * S, 0.64 * S, 0.22 * S, 0.22 * S));
            Path2D.Double tail = new Path2D.Double();
            tail.moveTo(cx - 0.22 * S, cy + 0.24 * S); tail.lineTo(cx - 0.32 * S, cy + 0.46 * S); tail.lineTo(cx, cy + 0.24 * S);
            tail.closePath();
            g.fill(tail);
            g.setColor(hole);
            for (int k = -1; k <= 1; k++) g.fill(new Ellipse2D.Double(cx + k * 0.26 * S - 0.07 * S, cy - 0.11 * S, 0.14 * S, 0.14 * S));
        } else {
            g.fill(new RoundRectangle2D.Double(cx - 0.36 * S, cy - 0.22 * S, 0.66 * S, 0.62 * S, 0.12 * S, 0.12 * S));   // body
            g.fill(new Ellipse2D.Double(cx - 0.17 * S, cy - 0.40 * S, 0.26 * S, 0.26 * S));                              // top knob
            g.fill(new Ellipse2D.Double(cx + 0.22 * S, cy - 0.01 * S, 0.26 * S, 0.26 * S));                              // right knob
            g.setColor(hole);
            g.fill(new Ellipse2D.Double(cx - 0.47 * S, cy - 0.01 * S, 0.22 * S, 0.22 * S));                              // left notch
        }
    }

    /** Menu button: pill body, diamond badge with an icon on the left, centered label, chevron on the right. */
    static class MenuButton extends OutlineButton {
        private static final long serialVersionUID = 1L;
        final int icon;
        final boolean primary;
        MenuButton(String t, int icon, boolean primary) {
            super(t);
            this.icon = icon; this.primary = primary;
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), h = getHeight() - getInsets().bottom;
            boolean press = getModel().isPressed();
            if (!isEnabled()) g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.4f));
            double half = h / 2.0 - 1, dcx = half + 3, cy = h / 2.0;
            double bh = h * 0.76, by = (h - bh) / 2.0;
            RoundRectangle2D.Double body = new RoundRectangle2D.Double(dcx, by, w - 3 - dcx, bh, bh, bh);

            // body
            if (primary) {
                Color top = mix(GOLD_LIGHT, Color.WHITE, hover ? 0.65f : 0.5f), bot = mix(GOLD, Color.BLACK, press ? 0.15f : 0f);
                g.setPaint(new GradientPaint(0, (float) by, top, 0, (float) (by + bh), bot));
            } else {
                g.setPaint(new GradientPaint(0, (float) by, new Color(hover ? 0x2A3A85 : 0x22306F), 0, (float) (by + bh), new Color(0x0F1844)));
            }
            g.fill(body);
            Shape old = g.getClip();
            g.clip(body);
            g.setPaint(new GradientPaint(0, (float) by, new Color(255, 255, 255, primary ? 90 : 26), 0, (float) (by + bh * 0.55), new Color(255, 255, 255, 0)));
            g.fillRect(0, (int) by, w, (int) (bh * 0.6));
            g.setClip(old);
            g.setColor(primary ? mix(GOLD, DARK_GOLD_TEXT, 0.15f) : hover ? GOLD_LIGHT : GOLD);
            g.setStroke(new BasicStroke(2f));
            g.draw(body);
            g.setColor(alpha(primary ? Color.WHITE : GOLD, 90));
            g.setStroke(new BasicStroke(1f));
            g.draw(new RoundRectangle2D.Double(dcx + 2, by + 4, w - 3 - dcx - 4, bh - 8, bh - 8, bh - 8));

            // diamond badge
            Color dfill = primary ? mix(GOLD_LIGHT, Color.WHITE, 0.3f) : new Color(0x131C50);
            Graphics2D d = (Graphics2D) g.create();
            double side = half * Math.sqrt(2);
            d.rotate(Math.PI / 4, dcx, cy);
            RoundRectangle2D.Double dm = new RoundRectangle2D.Double(dcx - side / 2, cy - side / 2, side, side, 10, 10);
            d.setColor(dfill);
            d.fill(dm);
            d.setColor(primary ? mix(GOLD, DARK_GOLD_TEXT, 0.15f) : GOLD);
            d.setStroke(new BasicStroke(2.2f));
            d.draw(dm);
            d.setColor(alpha(primary ? DARK_GOLD_TEXT : GOLD, 100));
            d.setStroke(new BasicStroke(1f));
            d.draw(new RoundRectangle2D.Double(dcx - side / 2 + 4, cy - side / 2 + 4, side - 8, side - 8, 6, 6));
            d.dispose();
            menuIcon(g, icon, dcx, cy, half * 0.95, primary ? new Color(0x1A2250) : GOLD_LIGHT, dfill);

            // label
            Font f = getFont();
            g.setFont(f);
            FontMetrics fm = g.getFontMetrics();
            int left = (int) (dcx + half + 8), right = w - 46;
            while (fm.stringWidth(getText()) > right - left && f.getSize() > 9) {
                f = f.deriveFont(f.getSize2D() - 1f); g.setFont(f); fm = g.getFontMetrics();
            }
            g.setColor(primary ? DARK_GOLD_TEXT : hover ? Color.WHITE : CREAM);
            g.drawString(getText(), (left + right) / 2 - fm.stringWidth(getText()) / 2, (h - fm.getHeight()) / 2 + fm.getAscent());

            // chevron
            g.setColor(primary ? DARK_GOLD_TEXT : GOLD_LIGHT);
            g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            double chx = w - 30;
            Path2D.Double ch = new Path2D.Double();
            ch.moveTo(chx - 3, cy - 6); ch.lineTo(chx + 3, cy); ch.lineTo(chx - 3, cy + 6);
            g.draw(ch);
            g.dispose();
        }
    }

    // =====================================================================
    //  Hover effect: the wrapped button grows slightly and glows gold
    // =====================================================================
    static class HoverGlow extends JPanel {
        private static final long serialVersionUID = 1L;
        final AbstractButton button;
        float t;                 // 0 = idle ... 1 = fully hovered (animated)
        boolean hover;
        final javax.swing.Timer anim;

        HoverGlow(AbstractButton b) {
            super(new BorderLayout());
            this.button = b;
            setOpaque(false);
            add(b, BorderLayout.CENTER);
            anim = new javax.swing.Timer(15, e -> {
                float target = hover ? 1f : 0f;
                t += (target - t) * 0.28f;
                if (Math.abs(target - t) < 0.01f) { t = target; ((javax.swing.Timer) e.getSource()).stop(); }
                repaint();
            });
            b.addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; anim.start(); }
                @Override public void mouseExited(MouseEvent e)  { hover = false; anim.start(); }
            });
            b.getModel().addChangeListener(e -> repaint());   // keep pressed/rollover repaints inside the effect
        }

        void setPad(int x, int y) { setBorder(new EmptyBorder(y, x, y, x)); }

        /** Makes repaints of the button go through this panel, so the scaling is always applied. */
        @Override protected boolean isPaintingOrigin() { return true; }

        @Override public void paint(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            Rectangle b = button.getBounds();
            double cx = b.getCenterX(), cy = b.getCenterY();
            double sc = 1 + 0.07 * t;                              // grows by up to 7%
            if (t > 0.01f) {                                       // soft golden glow behind the button
                double w = b.width * sc, h = b.height * sc;
                int r = button instanceof MenuButton ? b.height : Math.max(6, b.height / 6);
                for (int i = 9; i >= 1; i--) {
                    double e = i * 1.2;
                    g.setColor(new Color(GOLD_LIGHT.getRed(), GOLD_LIGHT.getGreen(), GOLD_LIGHT.getBlue(),
                            Math.min(255, Math.round(t * 11))));
                    g.fill(new RoundRectangle2D.Double(cx - w / 2 - e, cy - h / 2 - e, w + 2 * e, h + 2 * e, r + e, r + e));
                }
            }
            g.translate(cx, cy);
            g.scale(sc, sc);
            g.translate(-cx, -cy);
            super.paint(g);
            g.dispose();
        }
    }

    // =====================================================================
    //  Window
    // =====================================================================
    final String login;   // username used to log in (the nickname is saved under it)
    String player;        // current nickname (can be changed in Profile)
    final Bg root = new Bg();
    { root.scrim = 70; }
    final FancyTitle title = new FancyTitle("ROYAL GAMBIT");
    final JLabel welcome;
    final OutlineButton vsBot = new MenuButton(Lang.tr("PLAYER VS BOT"), 0, true);
    final OutlineButton vsPlayer = new MenuButton(Lang.tr("PLAYER VS PLAYER"), 1, false);
    final OutlineButton learn = new MenuButton(Lang.tr("LEARN"), 3, false);
    final HoverGlow glowBot = new HoverGlow(vsBot);
    final HoverGlow glowPlayer = new HoverGlow(vsPlayer);
    final HoverGlow glowLearn = new HoverGlow(learn);
    final GoldRule bottomRule = new GoldRule();
    final AccountButton account;
    final JPanel topBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
    JPanel mainCenter;     // the normal menu (title + three buttons)
    JPanel pickerHost;     // holds the bot picker while it is shown inside this window (else null)
    Bg pickerCard;
    int pickW = 700, pickH = 730;   // size of the picker card currently shown

    /** Shows a picker card inside this window (replaces the menu until BACK / START is pressed). */
    void showPicker(int w, int h, Consumer<JPanel> build) {
        if (pickerHost != null) return;
        pickW = w; pickH = h;
        pickerCard = new Bg();
        pickerCard.lightBlue = true;
        pickerCard.modernCard = true;
        pickerCard.setOpaque(false);
        pickerCard.setBorder(new EmptyBorder(30, 34, 26, 34));
        build.accept(pickerCard);
        pickerHost = new JPanel(new GridBagLayout());
        pickerHost.setOpaque(false);
        pickerHost.add(pickerCard);
        root.remove(mainCenter);
        root.remove(topBar);                      // more room for the content
        root.add(pickerHost, BorderLayout.CENTER);
        sizePicker();
        root.revalidate();
        root.repaint();
    }

    /** Player vs Bot inside this window. */
    public void showBotPicker() {
        showPicker(700, 790, c -> buildBotPicker(c, this, player, this::showMainMenu, this::showMainMenu));
    }

    /** Chess Puzzle stage picker inside this window. */
    void showPuzzlePicker() {
        showPicker(900, 660, c -> buildPuzzlePicker(c, this, this::showMainMenu));
    }

    /** Player vs Player (Local / Global) inside this window. */
    public void showMatchPicker() {
        showPicker(640, 500, c -> buildMatchPicker(c, this, player, this::showMainMenu, this::showMainMenu));
    }

    /** Learn (Play a Coach / Learn Chess) inside this window. */
    public void showLearnPicker() {
        showPicker(900, 500, c -> buildLearnPicker(c, this, player, this::showMainMenu, this::showMainMenu));
    }

    /** Replaces the content of the picker card that is already showing (e.g. Learn -> Coach list). */
    void swapPicker(int w, int h, Consumer<JPanel> build) {
        if (pickerCard == null) return;
        pickW = w; pickH = h;
        pickerCard.removeAll();
        build.accept(pickerCard);
        sizePicker();
        pickerCard.revalidate();
        pickerCard.repaint();
    }

    /** Coach list; BACK returns to the two Learn choices. */
    public void showCoachPicker() {
        swapPicker(700, 520, c -> buildCoachPicker(c, this, player, this::showMainMenu,
                this::backToLearn));
    }

    /** Chess Puzzle stages; BACK returns to the Learn choices. */
    void showPuzzleFromLearn() {
        swapPicker(900, 660, c -> buildPuzzlePicker(c, this, this::backToLearn));
    }

    void backToLearn() {
        swapPicker(900, 500, k -> buildLearnPicker(k, this, player, this::showMainMenu, this::showMainMenu));
    }

    /** Back to the three-button menu. */
    void showMainMenu() {
        if (pickerHost == null) return;
        root.remove(pickerHost);
        pickerHost = null;
        pickerCard = null;
        root.add(topBar, BorderLayout.NORTH);
        root.add(mainCenter, BorderLayout.CENTER);
        root.revalidate();
        root.repaint();
    }

    void sizePicker() {
        if (pickerCard == null) return;
        int w = Math.max(320, Math.min(pickW, root.getWidth() - 40));
        int h = Math.max(380, Math.min(pickH, root.getHeight() - 24));
        RoyalGambit.fix(pickerCard, w, h);
    }

    Page(String player) {
        super("Royal Gambit");
        setUndecorated(true);                     // custom title bar: Close only (no minimize / maximize)
        this.login = player;
        this.player = nickname(login, player);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);      // the X button below saves to MySQL first, then exits
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {
                int choice = JOptionPane.showConfirmDialog(Page.this, Lang.tr("Exit Royal Gambit?"),
                        Lang.tr("Exit"), JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
                if (choice != JOptionPane.YES_OPTION) return;
                try { UserData.flush(); } catch (Throwable ignored) { }   // let queued MySQL writes finish
                System.exit(0);
            }
        });

        welcome = new FancyWelcome(welcomeText(this.player));
        welcome.setForeground(Color.WHITE);
        title.setForeground(GOLD);

        account = new AccountButton(this::showAccountMenu);
        account.label = this.player == null || this.player.isEmpty() ? Lang.tr("MENU") : this.player;
        topBar.setOpaque(false);
        topBar.add(account);

        vsBot.addActionListener(e -> onPlayVsBot(this, this.player));
        vsPlayer.addActionListener(e -> onPlayVsPlayer(this, this.player));
        learn.addActionListener(e -> showLearnPicker());
        learn.setForeground(GOLD);
        learn.filled = true;
        vsPlayer.setForeground(GOLD);
        vsBot.setForeground(GOLD);
        vsBot.filled = true;
        vsPlayer.filled = true;

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        for (JComponent c : new JComponent[] { title, welcome, glowBot, glowPlayer, glowLearn, bottomRule }) {
            c.setAlignmentX(Component.CENTER_ALIGNMENT);
            content.add(c);
        }

        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);
        center.add(content, new GridBagConstraints());

        root.add(topBar, BorderLayout.NORTH);
        mainCenter = center;
        root.add(center, BorderLayout.CENTER);

        root.addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { relayout(); }
        });
        setContentPane(root);
        installTitleBar(getRootPane(), this, "Royal Gambit", true, true, true);   // Minimize, Maximize, Close (X)
        setMinimumSize(new Dimension(420, 560));
        // tall enough to show all bots in the in-window picker (capped for small screens)
        setSize(1100, Math.min(780, GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds().height - 20));
        setLocationRelativeTo(null);
        setExtendedState(JFrame.NORMAL);          // starts as a normal window, not maximized

        // Re-stretch the menu every time the window is minimized/restored/maximized
        addWindowStateListener(e -> SwingUtilities.invokeLater(() -> {
            root.revalidate();
            relayout();
            root.repaint();
        }));
        addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { relayout(); }
        });
        JRootPane rp = getRootPane();
        rp.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_F11, 0), "fs");
        rp.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "fsExit");
        rp.getActionMap().put("fs", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { setFullScreen(!fullScreen); }
        });
        rp.getActionMap().put("fsExit", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { if (fullScreen) setFullScreen(false); }
        });
        relayout();
    }

    boolean fullScreen = false;

    /** F11 toggles true full screen (no title bar / taskbar); ESC leaves it. */
    void setFullScreen(boolean on) {
        if (on == fullScreen) return;
        GraphicsDevice dev = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
        fullScreen = on;
        getJMenuBar().setVisible(!on);                         // hide the custom title bar in full screen
        getRootPane().setBorder(on ? null : windowBorder());
        dev.setFullScreenWindow(on ? this : null);
        if (!on) setExtendedState(JFrame.NORMAL);
        revalidate();
        repaint();
        SwingUtilities.invokeLater(this::relayout);
    }

    /** Name as shown in the navigation: the default "Player" name follows the language, custom nicknames stay as typed. */
    static String displayName(String n) {
        if (n == null || n.isEmpty()) return Lang.tr("MENU");
        return "Player".equals(n) ? Lang.tr("Player") : n;
    }

    static String welcomeText(String n) {
        String base = (n == null || n.isEmpty()) ? " " : Lang.trf("Welcome, %s", displayName(n));
        return guest ? base + "  -  " + Lang.tr("Guest mode: progress is not saved") : base;
    }

    /** Called when the nickname is saved in Profile: updates the top-right button and the welcome text. */
    void setPlayerName(String n) {
        player = n;
        putS(nameKey(login), n);
        System.out.println("[Page] Nickname changed to '" + n + "' (login=" + login + ", guest=" + guest + ", mysql=" + UserData.active() + ")");
        if (!guest) UserData.saveNicknameFor(login, n);   // reflect the new nickname in MySQL right away
        welcome.setText(welcomeText(n));
        account.label = n;
        account.repaint();
        root.revalidate();
        root.repaint();
    }

    /** Re-writes the main menu texts in the current language (called after the language is saved in Settings). */
    void applyLanguage() {
        vsBot.setText(Lang.tr("PLAYER VS BOT"));
        vsPlayer.setText(Lang.tr("PLAYER VS PLAYER"));
        learn.setText(Lang.tr("LEARN"));
        welcome.setText(welcomeText(player));
        account.setToolTipText(Lang.tr("Menu"));   // top-right navigation button
        account.repaint();
        relayout();                              // also re-applies the fonts for the new language
        root.revalidate();
        root.repaint();
    }

    /** Opens the Menu drop-down just below the button, aligned to the right edge. */
    void showAccountMenu() {
        JPopupMenu pm = new DropMenu();
        pm.add(new MenuHeader(player));
        pm.add(Box.createVerticalStrut(6));
        pm.add(new SubItem(Lang.tr("Profile"),      0, () -> showProfile(this, player, this::setPlayerName)));
        pm.add(new SubItem(Lang.tr("Stats"),        1, () -> showStats(this, player)));
        // Leaderboard is not live yet: shown dimmed with a COMING SOON tag. When it is ready, add Leaderboard.java
        // back and replace the empty action below with () -> Leaderboard.show(this), then remove .comingSoon(...).
        pm.add(new SubItem(Lang.tr("Leaderboard"),  2, () -> { })
                .comingSoon(Lang.tr("Leaderboard is coming soon")));
        pm.add(new SubItem(Lang.tr("Achievements"), 3, () -> showAchievements(this)));
        pm.add(new SubItem(Lang.tr("Settings"),     4, () -> showSettings(this)));
        pm.add(new MenuDivider());
        pm.add(new SubItem(Lang.tr(guest ? "Sign Up / Log In" : "Log Out"), 5, this::logout));
        pm.addPopupMenuListener(new PopupMenuListener() {
            @Override public void popupMenuWillBecomeVisible(PopupMenuEvent e) { }
            @Override public void popupMenuWillBecomeInvisible(PopupMenuEvent e) {
                account.open = false;
                account.closedAt = System.currentTimeMillis();
                account.repaint();
            }
            @Override public void popupMenuCanceled(PopupMenuEvent e) { }
        });
        account.open = true;
        account.repaint();
        int pw = pm.getPreferredSize().width;
        pm.show(account, account.getWidth() - pw + 8, account.getHeight() - 2);
    }

    /** Asks for confirmation, closes the main menu and returns to the Welcome Back screen. */
    void logout() {
        int choice = JOptionPane.showConfirmDialog(this, guest
                ? Lang.tr("Leave guest mode? Your guest progress will be lost.")
                : Lang.tr("Are you sure you want to log out?"),
                Lang.tr("Log Out"), JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) return;
        for (Window w : Window.getWindows())      // close any open dialogs too
            if (w != this && w.isDisplayable() && w instanceof JDialog) w.dispose();
        UserData.logout();                        // saves pending changes to MySQL
        dispose();
        RoyalGambit.showLogin();
    }

    void relayout() {
        int w = root.getWidth(), h = root.getHeight();
        if (w <= 0 || h <= 0) { w = 1280; h = 720; }

        int bh = RoyalGambit.clamp((int) (h * 0.075), 40, 60);
        int bw = Math.min(RoyalGambit.clamp((int) (w * 0.30), 260, 420), w - 48);
        float base = Math.max(13f, bh * 0.34f);

        int ah = RoyalGambit.clamp((int) (h * 0.062), 40, 50);
        int aw = RoyalGambit.clamp((int) (w * 0.16), 185, 230);
        RoyalGambit.fix(account, aw, ah);
        topBar.setBorder(new EmptyBorder(16, 16, 0, 20));

        int s = Math.max(24, Math.min((int) (bh * 1.6), (w - 32) / 9));

        title.setFont(new Font(RoyalGambit.SERIF, Font.BOLD, s));
        title.setBorder(new EmptyBorder(0, 0, 0, 0));
        title.crownH = Math.max(24, (int) (s * 0.7));
        RoyalGambit.fix(title, Math.max(200, w - 32), title.crownH + (int) (s * 1.2) + 12);

        int wb = (int) (bh * 0.7);
        welcome.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, Math.round(base * 1.1f)));
        welcome.setBorder(new EmptyBorder(0, 0, wb, 0));
        RoyalGambit.fix(welcome, Math.min(w - 32, bw + 160), (int) (base * 1.5) + wb);
        RoyalGambit.fix(bottomRule, Math.min(w - 32, bw + 160), 30);

        // one font size for all three buttons: the largest that fits the longest label
        int bsz = Math.round(base * 1.1f);
        int availT = bw - 46 - (bh + 9);
        for (AbstractButton b : new AbstractButton[] { vsBot, vsPlayer, learn }) {
            int sz = Math.round(base * 1.1f);
            while (sz > 9 && b.getFontMetrics(Lang.font(RoyalGambit.SANS, Font.BOLD, sz)).stringWidth(b.getText()) > availT) sz--;
            bsz = Math.min(bsz, sz);
        }
        Font bf = Lang.font(RoyalGambit.SANS, Font.BOLD, bsz);
        int padX = 20, padY = 12;                   // room around each button for the glow and the enlargement
        for (HoverGlow hg : new HoverGlow[] { glowBot, glowPlayer, glowLearn }) {
            AbstractButton b = hg.button;
            b.setFont(bf);
            b.setBorder(new EmptyBorder(0, 0, 0, 0));
            RoyalGambit.fix(b, bw, bh);
            hg.setPad(padX, padY);
            RoyalGambit.fix(hg, bw + 2 * padX, bh + 2 * padY);
        }

        sizePicker();
        root.revalidate();
        root.repaint();
    }

    /** Call this after a successful login. */
    static void open(String username) {
        guest = false;
        GUEST_DATA.clear();
        if (!UserData.load(username))      // settings, stats and puzzle stars come from MySQL
            System.err.println("[Page] MySQL data not loaded for '" + username + "': progress is saved on this computer only");
        loadStars();
        syncAchievements();                // catch up achievements already earned before this feature existed
        Sfx.install();                     // button click sound effects
        preloadLoadingArt();               // loading-screen artwork
        Music.start();                     // background music (royal_theme.wav)
        Lang.set(getS("settings.language", "English"));
        SwingUtilities.invokeLater(() -> {
            Page pg = new Page(username);
            pg.setVisible(true);
            // Leaderboard.claimRewardsAsync(pg);  // pays yesterday's top-10 diamonds, once (re-enable with Leaderboard.java)
        });
    }

    /** Play without an account: fresh progress, nothing is saved. */
    static void openGuest() {
        guest = true;
        GUEST_DATA.clear();
        UserData.logout();
        loadStars();                       // all puzzle stages start locked
        Sfx.install();                     // button click sound effects
        preloadLoadingArt();               // loading-screen artwork
        Music.start();                     // background music (royal_theme.wav)
        Lang.set(getS("settings.language", "English"));
        SwingUtilities.invokeLater(() -> new Page("Guest").setVisible(true));
    }

    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        open("Player");
    }
}