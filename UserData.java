import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Per-account data stored in MySQL: user_stats, puzzle_progress, login_streaks and daily_scores.
 * Page.getI/putI/getS/putS call into this class for those keys when a registered player is
 * logged in (see handles()); every other setting stays in the local Preferences.
 *
 * - load(username) reads the stats and puzzle stars into memory once, at login.
 * - put(...) updates memory at once and writes to the database on a background thread
 *   (writes happen in order, so the screen never waits for MySQL).
 * - saveStats() also adds the new games/wins/losses/draws and points to today's row in daily_scores.
 * - The player's nickname (Profile) is stored in accounts.nickname; saveNickname() writes it on
 *   the background thread as soon as the player saves a new name. The column is created
 *   automatically if it does not exist yet.
 * - If the database cannot be reached, active() stays false and Page falls back to the
 *   local Preferences.
 */
public final class UserData {

    private static volatile int accountId = -1;
    private static volatile int currentStreak = 0, longestStreak = 0;
    private static volatile String nickname = "";
    private static final Map<String, String> cache = new ConcurrentHashMap<>();

    private static final ExecutorService WRITER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "userdata-writer");
        t.setDaemon(true);
        return t;
    });

    static {
        // make sure queued writes finish when the window is closed
        Runtime.getRuntime().addShutdownHook(new Thread(UserData::flush));
    }

    private UserData() {}

    // key in the game code -> user_stats column
    private static final String[][] STATS = {
        { "stats.games",  "games"        },
        { "stats.win",    "wins"         },
        { "stats.loss",   "losses"       },
        { "stats.draw",   "draws"        },
        { "stats.bot",    "bot_games"    },
        { "stats.local",  "local_games"  },
    };
    private static final String STARS_PREFIX = "puzzle.stars.";

    // games, wins, losses, draws already counted into daily_scores
    private static final int[] baseline = new int[4];

    // achievement progress last sent to user_achievements (null = nothing sent yet this login)
    private static int[] achLast = null;
    // 1-based ids of achievements the database says are unlocked (they stay unlocked for good)
    private static final java.util.Set<Integer> achUnlocked = ConcurrentHashMap.newKeySet();

    // ------------------------------------------------------------------ state
    /** true while a registered player's data is loaded from the database */
    public static boolean active() { return accountId > 0; }
    /** database id of the logged-in account, or -1 (guest / not logged in) */
    public static int accountId() { return accountId; }
    public static int currentStreak() { return currentStreak; }
    public static int longestStreak() { return longestStreak; }
    /** nickname stored in MySQL for the logged-in account ("" if none has been saved yet) */
    public static String nickname() { return nickname; }
    /** true if the database has this achievement (0-based index, same order as the achievements table) unlocked for the account */
    public static boolean achievementUnlocked(int index) { return achUnlocked.contains(index + 1); }

    /** true for the keys saved in MySQL (stats and puzzle stars); all other keys stay in Preferences. */
    public static boolean handles(String key) {
        if (key == null) return false;
        if (key.startsWith(STARS_PREFIX)) return true;
        for (String[] s : STATS) if (s[0].equals(key)) return true;
        return false;
    }

    /** Loads the account's stats and puzzle stars and updates the login streak. @return false if the database is unavailable. */
    public static synchronized boolean load(String username) {
        logout();
        if (username == null) return false;
        try (Connection c = Database.getConnection()) {
            int id;
            try (PreparedStatement ps = c.prepareStatement("SELECT id FROM accounts WHERE username_key = ?")) {
                ps.setString(1, username.trim().toLowerCase(java.util.Locale.ROOT));
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        System.err.println("[UserData] No row in accounts with username_key = '"
                                + username.trim().toLowerCase(java.util.Locale.ROOT) + "'");
                        return false;
                    }
                    id = rs.getInt(1);
                }
            }
            ensureNicknameColumn(c);
            ensureRankColumn(c);
            String nick = "";
            try (PreparedStatement ps = c.prepareStatement("SELECT nickname, username FROM accounts WHERE id = ?")) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        if (rs.getString(1) != null) nick = cleanNickname(rs.getString(1));
                        if (nick.isEmpty() && rs.getString(2) != null) {      // no nickname yet: use the username and save it
                            nick = cleanNickname(rs.getString(2));
                            try (PreparedStatement up = c.prepareStatement("UPDATE accounts SET nickname = ? WHERE id = ?")) {
                                up.setString(1, nick); up.setInt(2, id);
                                up.executeUpdate();
                            }
                        }
                    }
                }
            } catch (SQLException e) {
                System.err.println("[UserData] Could not read nickname: " + e);
            }
            // older accounts might be missing their default rows
            for (String t : new String[] { "user_stats", "login_streaks" }) {
                try (PreparedStatement ps = c.prepareStatement("INSERT IGNORE INTO " + t + " (account_id) VALUES (?)")) {
                    ps.setInt(1, id); ps.executeUpdate();
                }
            }
            try (java.sql.Statement st = c.createStatement()) {
                st.executeUpdate("CREATE TABLE IF NOT EXISTS daily_scores ("
                    + "account_id INT NOT NULL, `day` DATE NOT NULL, "
                    + "games INT NOT NULL DEFAULT 0, wins INT NOT NULL DEFAULT 0, "
                    + "losses INT NOT NULL DEFAULT 0, draws INT NOT NULL DEFAULT 0, "
                    + "PRIMARY KEY (account_id, `day`))");
            }
            Map<String, String> m = new ConcurrentHashMap<>();

            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT " + statColumns() + " FROM user_stats WHERE account_id = ?")) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) for (int i = 0; i < STATS.length; i++)
                        m.put(STATS[i][0], String.valueOf(rs.getInt(STATS[i][1])));
                }
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT stage_index, stars FROM puzzle_progress WHERE account_id = ?")) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) m.put(STARS_PREFIX + (rs.getInt(1) - 1), String.valueOf(rs.getInt(2)));   // DB stage_index starts at 1
                }
            }
            updateStreak(c, id);

            // achievements already unlocked in the database (kept even if the puzzles are reset)
            java.util.Set<Integer> unlockedIds = new java.util.HashSet<>();
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT achievement_id FROM user_achievements WHERE account_id = ? AND unlocked = 1")) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) unlockedIds.add(rs.getInt(1));
                }
            } catch (SQLException e) {
                System.err.println("[UserData] Could not read user_achievements (did you run royal_gambit_achievements.sql?): " + e);
            }

            cache.putAll(m);
            achUnlocked.addAll(unlockedIds);
            nickname = nick;
            accountId = id;

            // totals at login are the starting point for daily_scores
            baseline[0] = getI("stats.games", 0); baseline[1] = getI("stats.win", 0);
            baseline[2] = getI("stats.loss", 0);  baseline[3] = getI("stats.draw", 0);

            System.out.println("[UserData] Loaded account #" + id + " (" + username + "): saving stats to MySQL");
            return true;
        } catch (SQLException e) {
            System.err.println("[UserData] Could not load account data, using local preferences: " + e);
            return false;
        }
    }

    /**
     * Saves the nickname for a login name, straight to accounts.nickname. Unlike saveNickname()
     * it does not depend on load() having succeeded: it finds the row by username_key.
     * Prints what happened to the console so a failure is easy to see.
     */
    public static void saveNicknameFor(String login, String name) {
        final String key = login == null ? "" : login.trim().toLowerCase(java.util.Locale.ROOT);
        final String n = cleanNickname(name);
        if (key.isEmpty()) { System.err.println("[UserData] Nickname not saved: no login name"); return; }
        if (accountId > 0) nickname = n;
        WRITER.execute(() -> {
            try (Connection c = Database.getConnection()) {
                ensureNicknameColumn(c);
                try (PreparedStatement ps = c.prepareStatement("UPDATE accounts SET nickname = ? WHERE username_key = ?")) {
                    if (n.isEmpty()) ps.setNull(1, java.sql.Types.VARCHAR); else ps.setString(1, n);
                    ps.setString(2, key);
                    int rows = ps.executeUpdate();
                    System.out.println("[UserData] Nickname '" + n + "' -> accounts.username_key='" + key + "' (rows matched: " + rows + ")");
                    if (rows == 0) System.err.println("[UserData] No account row has username_key = '" + key + "', nothing was saved");
                }
            } catch (Exception e) {
                System.err.println("[UserData] Could not save nickname: " + e);
            }
        });
    }

    /** Trims, collapses repeated spaces and limits the nickname to the column size (32). */
    private static String cleanNickname(String name) {
        if (name == null) return "";
        String n = name.trim().replaceAll("\\s+", " ");
        return n.length() > 32 ? n.substring(0, 32).trim() : n;
    }

    /** "games, wins, ..." : the user_stats columns in STATS order (fixed names, never user input). */
    private static String statColumns() {
        StringBuilder sb = new StringBuilder();
        for (String[] s : STATS) sb.append(sb.length() == 0 ? "" : ", ").append(s[1]);
        return sb.toString();
    }

    /** Adds user_stats.player_rank the first time. MySQL works it out from wins by itself, so it is always up to date. */
    private static void ensureRankColumn(Connection c) {
        try (ResultSet rs = c.getMetaData().getColumns(c.getCatalog(), null, "user_stats", "player_rank")) {
            if (rs.next()) return;
        } catch (SQLException e) { return; }
        try (java.sql.Statement st = c.createStatement()) {
            st.executeUpdate("ALTER TABLE user_stats ADD COLUMN player_rank VARCHAR(10) GENERATED ALWAYS AS ("
                    + "CASE WHEN wins >= 100 THEN 'King' WHEN wins >= 50 THEN 'Queen' WHEN wins >= 25 THEN 'Rook' "
                    + "WHEN wins >= 10 THEN 'Bishop' WHEN wins >= 3 THEN 'Knight' ELSE 'Pawn' END) VIRTUAL");
            System.out.println("[UserData] Added column user_stats.player_rank");
        } catch (SQLException e) {
            System.err.println("[UserData] Could not add user_stats.player_rank: " + e);
        }
    }

    /** Adds accounts.nickname the first time (older databases do not have it). */
    private static void ensureNicknameColumn(Connection c) {
        try (ResultSet rs = c.getMetaData().getColumns(c.getCatalog(), null, "accounts", "nickname")) {
            if (rs.next()) return;
        } catch (SQLException ignored) { /* try to add it anyway */ }
        try (java.sql.Statement st = c.createStatement()) {
            st.executeUpdate("ALTER TABLE accounts ADD COLUMN nickname VARCHAR(32) NULL AFTER username_key");
            System.out.println("[UserData] Added column accounts.nickname");
        } catch (SQLException e) {
            if (e.getErrorCode() != 1060)   // 1060 = column already exists
                System.err.println("[UserData] Could not add accounts.nickname: " + e);
        }
    }

    /**
     * Saves the player's nickname to accounts.nickname right away (on the background writer).
     * Call it every time the name is changed in Profile.
     */
    public static void saveNickname(String name) {
        final int id = accountId;
        if (id <= 0) return;
        final String n = cleanNickname(name);
        nickname = n;
        WRITER.execute(() -> {
            try (Connection c = Database.getConnection()) {
                ensureNicknameColumn(c);
                try (PreparedStatement ps = c.prepareStatement("UPDATE accounts SET nickname = ? WHERE id = ?")) {
                    if (n.isEmpty()) ps.setNull(1, java.sql.Types.VARCHAR); else ps.setString(1, n);
                    ps.setInt(2, id);
                    int rows = ps.executeUpdate();
                    System.out.println("[UserData] Saved nickname '" + n + "' for account #" + id + " (rows matched: " + rows + ")");
                }
            } catch (Exception e) {
                System.err.println("[UserData] Could not save nickname: " + e);
            }
        });
    }

    private static void updateStreak(Connection c, int id) throws SQLException {
        int cur = 0, best = 0; LocalDate last = null;
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT current_streak, longest_streak, last_login_date FROM login_streaks WHERE account_id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    cur = rs.getInt(1); best = rs.getInt(2);
                    java.sql.Date d = rs.getDate(3);
                    if (d != null) last = d.toLocalDate();
                }
            }
        }
        LocalDate today = LocalDate.now();
        if (last == null || last.isBefore(today.minusDays(1))) cur = 1;     // first login or a missed day
        else if (last.equals(today.minusDays(1))) cur = cur + 1;            // consecutive day
        // same day: unchanged
        best = Math.max(best, cur);
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE login_streaks SET current_streak = ?, longest_streak = ?, last_login_date = ? WHERE account_id = ?")) {
            ps.setInt(1, cur); ps.setInt(2, best); ps.setDate(3, java.sql.Date.valueOf(today)); ps.setInt(4, id);
            ps.executeUpdate();
        }
        currentStreak = cur; longestStreak = best;
    }

    /** Waits for pending writes, then forgets the account (call on log out). */
    public static synchronized void logout() {
        if (accountId > 0) flush();
        accountId = -1;
        currentStreak = longestStreak = 0;
        nickname = "";
        Arrays.fill(baseline, 0);
        achLast = null;
        achUnlocked.clear();
        cache.clear();
    }

    /** Blocks (max ~3 s) until every queued write has reached the database. */
    public static void flush() {
        try { WRITER.submit(() -> { }).get(3, TimeUnit.SECONDS); } catch (Exception ignored) {}
    }

    // ------------------------------------------------------------------ get / put
    public static String getS(String key, String def) {
        String v = cache.get(key);
        return v == null ? def : v;
    }

    public static int getI(String key, int def) {
        String v = cache.get(key);
        try { return v == null ? def : Integer.parseInt(v); } catch (NumberFormatException e) { return def; }
    }

    public static void putI(String key, int v) { putS(key, String.valueOf(v)); }

    public static void putS(String key, String v) {
        final int id = accountId;
        if (id <= 0 || v == null || !handles(key)) return;
        cache.put(key, v);
        if (key.equals("stats.games") || key.equals("stats.win") || key.equals("stats.loss") || key.equals("stats.draw"))
            recordDaily(id);
        WRITER.execute(() -> {
            try (Connection c = Database.getConnection()) {
                write(c, id, key, v);
                if (key.startsWith(STARS_PREFIX)) System.out.println("[UserData] Saved " + key + " = " + v + " for account #" + id);
            } catch (Exception e) {
                System.err.println("[UserData] Could not save " + key + ": " + e);
            }
        });
    }

    /** Number of chess puzzle stages (rows 1..PUZZLE_STAGES in puzzle_progress). */
    private static final int PUZZLE_STAGES = 10;

    /**
     * Resets the chess puzzle progress of the logged-in account: every stage in puzzle_progress
     * goes back to 0 stars (stage_index 1..10) and the in-memory copy is cleared too.
     * Achievements that were already unlocked stay unlocked.
     */
    public static void resetPuzzles() {
        final int id = accountId;
        if (id <= 0) return;
        for (int i = 0; i < PUZZLE_STAGES; i++) cache.put(STARS_PREFIX + i, "0");
        WRITER.execute(() -> {
            try (Connection c = Database.getConnection()) {
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM puzzle_progress WHERE account_id = ?")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO puzzle_progress (account_id, stage_index, stars) VALUES (?,?,0)")) {
                    for (int stage = 1; stage <= PUZZLE_STAGES; stage++) {
                        ps.setInt(1, id); ps.setInt(2, stage);
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
                System.out.println("[UserData] Reset puzzle_progress for account #" + id);
            } catch (Exception e) {
                System.err.println("[UserData] Could not reset puzzle_progress: " + e);
            }
        });
    }

    /** Writes all stat counters (already updated in memory) to user_stats in one statement. */
    public static void saveStats() {
        final int id = accountId;
        if (id <= 0) return;
        final int[] v = new int[STATS.length];
        for (int i = 0; i < STATS.length; i++) v[i] = getI(STATS[i][0], 0);
        recordDaily(id);
        WRITER.execute(() -> {
            StringBuilder set = new StringBuilder();
            for (String[] s : STATS) set.append(set.length() == 0 ? "" : ", ").append(s[1]).append("=?");
            String sql = "UPDATE user_stats SET " + set + " WHERE account_id=?";
            try (Connection c = Database.getConnection();
                 PreparedStatement ps = c.prepareStatement(sql)) {
                for (int i = 0; i < v.length; i++) ps.setInt(i + 1, v[i]);
                ps.setInt(v.length + 1, id);
                int rows = ps.executeUpdate();
                System.out.println("[UserData] Saved stats for account #" + id + " (rows matched: " + rows + ")");
            } catch (Exception e) {
                System.err.println("[UserData] Could not save stats: " + e);
            }
        });
    }

    /**
     * Adds whatever is new since the last call (games, wins, losses, draws and points)
     * to today's row in daily_scores. Called from putS (stat keys) and saveStats, so it
     * works however the game code saves its stats.
     */
    private static void recordDaily(final int id) {
        final int[] d = new int[4];
        synchronized (UserData.class) {
            int[] now = { getI("stats.games", 0), getI("stats.win", 0), getI("stats.loss", 0), getI("stats.draw", 0) };
            for (int i = 0; i < 4; i++) { d[i] = Math.max(0, now[i] - baseline[i]); baseline[i] = now[i]; }
        }
        if (d[0] == 0 && d[1] == 0 && d[2] == 0 && d[3] == 0) return;
        final LocalDate today = LocalDate.now();
        WRITER.execute(() -> {
            try (Connection c = Database.getConnection();
                 PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO daily_scores (account_id, `day`, games, wins, losses, draws) "
                  + "VALUES (?,?,?,?,?,?) ON DUPLICATE KEY UPDATE "
                  + "games=games+VALUES(games), wins=wins+VALUES(wins), losses=losses+VALUES(losses), "
                  + "draws=draws+VALUES(draws)")) {
                ps.setInt(1, id); ps.setDate(2, java.sql.Date.valueOf(today));
                ps.setInt(3, d[0]); ps.setInt(4, d[1]); ps.setInt(5, d[2]); ps.setInt(6, d[3]);
                ps.executeUpdate();
                System.out.println("[UserData] Saved daily_scores for account #" + id + " (+" + d[0] + " games)");
            } catch (Exception e) {
                System.err.println("[UserData] Could not save daily_scores: " + e);
            }
        });
    }

    /**
     * Saves achievement progress to user_achievements (on the background writer).
     * progress[i] / target[i] belong to achievement_id i+1, in the same order as the achievements table.
     * An achievement is unlocked when progress >= target. unlocked_at is set only the first time,
     * and an unlocked achievement stays unlocked even if the progress later drops (e.g. puzzle reset).
     * Rows are created when missing, so new accounts need no extra setup. Nothing is sent if
     * the progress has not changed since the last call.
     */
    public static void saveAchievements(int[] progress, int[] target) {
        final int id = accountId;
        if (id <= 0 || progress == null || target == null || progress.length != target.length) return;
        final int[] p = progress.clone(), t = target.clone();
        for (int i = 0; i < p.length; i++) if (p[i] >= t[i]) achUnlocked.add(i + 1);   // permanent, also in memory
        synchronized (UserData.class) {
            if (Arrays.equals(p, achLast)) return;
            achLast = p.clone();
        }
        WRITER.execute(() -> {
            String sql = "INSERT INTO user_achievements (account_id, achievement_id, progress, unlocked, unlocked_at) "
                       + "VALUES (?,?,?,?,IF(?=1, NOW(), NULL)) "
                       + "ON DUPLICATE KEY UPDATE progress=VALUES(progress), "
                       + "unlocked_at=IF(unlocked=0 AND VALUES(unlocked)=1, NOW(), unlocked_at), "
                       + "unlocked=IF(unlocked=1, 1, VALUES(unlocked))";
            try (Connection c = Database.getConnection();
                 PreparedStatement ps = c.prepareStatement(sql)) {
                int unlockedNow = 0;
                for (int i = 0; i < p.length; i++) {
                    int done = p[i] >= t[i] ? 1 : 0;
                    unlockedNow += done;
                    ps.setInt(1, id); ps.setInt(2, i + 1);
                    ps.setInt(3, Math.max(0, Math.min(p[i], t[i])));
                    ps.setInt(4, done); ps.setInt(5, done);
                    ps.addBatch();
                }
                ps.executeBatch();
                System.out.println("[UserData] Saved achievements for account #" + id + " (" + unlockedNow + " unlocked)");
            } catch (Exception e) {
                synchronized (UserData.class) { achLast = null; }   // try again on the next change
                System.err.println("[UserData] Could not save achievements (did you run royal_gambit_achievements.sql?): " + e);
            }
        });
    }

    private static void write(Connection c, int id, String key, String v) throws SQLException {
        // column names below come from the fixed table above, never from user input
        for (String[] s : STATS) if (s[0].equals(key)) {
            try (PreparedStatement ps = c.prepareStatement("UPDATE user_stats SET " + s[1] + " = ? WHERE account_id = ?")) {
                ps.setInt(1, toInt(v)); ps.setInt(2, id);
                ps.executeUpdate();
            }
            return;
        }
        if (key.startsWith(STARS_PREFIX)) {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO puzzle_progress (account_id, stage_index, stars) VALUES (?,?,?) "
                  + "ON DUPLICATE KEY UPDATE stars = VALUES(stars)")) {
                ps.setInt(1, id);
                ps.setInt(2, Integer.parseInt(key.substring(STARS_PREFIX.length())) + 1);   // DB stage_index starts at 1
                ps.setInt(3, Math.max(0, Math.min(3, toInt(v))));
                ps.executeUpdate();
            }
        }
    }

    private static int toInt(String v) { try { return Integer.parseInt(v.trim()); } catch (NumberFormatException e) { return 0; } }
}