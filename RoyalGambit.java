import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.awt.event.*;
import java.awt.font.TextAttribute;
import java.awt.geom.*;
import java.io.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.prefs.Preferences;

/**
 * ROYAL GAMBIT - Create Account / Welcome Back screen + main menu (Java Swing, no extra libraries).
 * Run in VS Code:  javac *.java  &&  java RoyalGambit
 */
public class RoyalGambit {

    // ---------- Palette (matches the reference) ----------
    static final Color BG_DARK      = new Color(0x15171A);
    static final Color BG_LIGHT     = new Color(0x2B2E33);
    static final Color CARD_TOP     = new Color(0x2A2D32);
    static final Color CARD_BOTTOM  = new Color(0x24272B);
    static final Color PANEL        = new Color(0x212428);
    static final Color FIELD        = new Color(0x1C1E22);
    static final Color TILE_LIGHT   = new Color(0x3A3D42);
    static final Color TILE_DARK    = new Color(0x24272B);
    static final Color PIECE        = new Color(0x5C6066);
    static final Color GOLD         = new Color(0xC9A95C);
    static final Color GOLD_LIGHT   = new Color(0xDEC074);
    static final Color GOLD_DARK    = new Color(0xB89849);
    static final Color GOLD_DEEP    = new Color(0x9A7B2F);   // gold that stays readable on the light background image
    static final Color NAVY         = new Color(0x2A3350);
    static final Color CREAM        = new Color(0xEDE5D0);
    static final Color MUTED        = new Color(0x8C8F94);
    static final Color INK          = new Color(0x22252A);
    static final Color ERROR        = new Color(0xE5736A);
    static final Color OK           = new Color(0x7FCB8F);

    // ---------- Fonts (first one installed wins) ----------
    static String pick(String... names) {
        Set<String> avail = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String n : names) if (avail.contains(n)) return n;
        return names[names.length - 1];
    }
    public static final String SERIF  = pick("Cinzel", "Trajan Pro", "Cormorant Garamond", "Georgia", "Times New Roman", "Serif");
    public static final String SANS   = pick("Roboto", "Segoe UI", "Helvetica Neue", "Arial", "SansSerif");
    static final String SYMBOL = pick("Segoe UI Symbol", "Apple Symbols", "DejaVu Sans", "SansSerif");

    // ---------- Background image (put background.png next to RoyalGambit.java) ----------
    static final BufferedImage BG_IMAGE = loadBackground();
    static BufferedImage loadBackground() {
        try {
            File f = new File("background.png");
            if (f.exists()) return ImageIO.read(f);
            java.net.URL u = RoyalGambit.class.getResource("/background.png");
            if (u != null) return ImageIO.read(u);
        } catch (IOException ignored) { }
        return null;
    }
    /** Draws the image scaled to cover the whole area (like CSS background-size: cover). Returns false if no image. */
    static boolean paintCover(Graphics2D g, int w, int h) {
        if (BG_IMAGE == null) return false;
        double sc = Math.max((double) w / BG_IMAGE.getWidth(), (double) h / BG_IMAGE.getHeight());
        int dw = (int) Math.ceil(BG_IMAGE.getWidth() * sc), dh = (int) Math.ceil(BG_IMAGE.getHeight() * sc);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(BG_IMAGE, (w - dw) / 2, (h - dh) / 2, dw, dh, null);
        return true;
    }

    // ---------- Helpers ----------
    public static void aa(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }
    static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }
    static void fix(JComponent c, int w, int h) {
        Dimension d = new Dimension(w, h);
        c.setPreferredSize(d); c.setMinimumSize(d); c.setMaximumSize(d);
    }
    static JLabel lbl(String t) {
        JLabel l = new JLabel(t);
        l.setForeground(CREAM);
        return l;
    }
    static void hint(JTextComponent c, Graphics g0, String text) {
        if (!c.getText().isEmpty()) return;
        Graphics2D g = (Graphics2D) g0.create();
        aa(g);
        g.setColor(MUTED);
        g.setFont(c.getFont());
        FontMetrics fm = g.getFontMetrics();
        Insets in = c.getInsets();
        g.drawString(text, in.left, (c.getHeight() - fm.getHeight()) / 2 + fm.getAscent());
        g.dispose();
    }

    // =====================================================================
    //  Background: gradient, rounded card, checkerboards, corner pieces
    // =====================================================================
    static class Backdrop extends JPanel {
        Backdrop() { super(new GridBagLayout()); setOpaque(true); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            aa(g);
            int w = getWidth(), h = getHeight();
            if (paintCover(g, w, h)) { g.dispose(); return; }   // image replaces card + decorations
            g.setPaint(new GradientPaint(0, 0, BG_DARK, w, h, BG_LIGHT));
            g.fillRect(0, 0, w, h);

            boolean wide = w >= 900;
            int mx = wide ? (int) (w * 0.08) : 12;
            int my = wide ? (int) (h * 0.063) : 12;
            Shape card = new RoundRectangle2D.Float(mx, my, w - 2 * mx, h - 2 * my, 32, 32);
            g.setPaint(new GradientPaint(0, my, CARD_TOP, 0, h - my, CARD_BOTTOM));
            g.fill(card);
            g.setClip(card);

            if (wide) {
                int formW = clamp((int) (w * 0.36), 300, 520);
                int cell = Math.max(28, (int) (h * 0.08));
                int free = (w - formW) / 2 - mx - 16;
                int cols = Math.min(4, free / cell);
                int rows = 6, y0 = (int) (h * 0.26);
                for (int r = 0; r < rows; r++) {
                    for (int c = 0; c < cols; c++) {
                        g.setColor(((r + c) % 2 == 0) ? TILE_LIGHT : TILE_DARK);
                        g.fillRect(mx + c * cell, y0 + r * cell, cell, cell);
                        g.setColor(((r + c) % 2 == 1) ? TILE_LIGHT : TILE_DARK);
                        g.fillRect(w - mx - (c + 1) * cell, y0 + r * cell, cell, cell);
                    }
                }
                int ps = Math.max(30, (int) (h * 0.07));
                g.setFont(new Font(SYMBOL, Font.PLAIN, ps));
                g.setColor(PIECE);
                g.drawString("\u2659", mx + ps / 2, my + ps + ps / 3);                    // pawn
                g.drawString("\u2658", w - mx - ps * 3 / 2, my + ps + ps / 3);            // knight
                g.drawString("\u2658", mx + ps / 3, h - my - ps / 3);                     // knight
                g.setColor(new Color(GOLD.getRed(), GOLD.getGreen(), GOLD.getBlue(), 190));
                g.drawString("\u2655", w - mx - ps * 3 / 2, h - my - ps / 3);             // queen
            }
            g.dispose();
        }
    }

    // =====================================================================
    //  Rounded text input (placeholder, gold focus border, optional eye)
    // =====================================================================
    static class Input extends JPanel {
        final JTextField field;
        JComponent eye;
        boolean revealed, error;
        int radius = 8;
        String placeholder;

        Input(String ph, boolean password) {
            super(new BorderLayout());
            this.placeholder = ph;
            setOpaque(false);
            field = password
                    ? new JPasswordField() {
                        @Override protected void paintComponent(Graphics g) { super.paintComponent(g); hint(this, g, placeholder); }
                    }
                    : new JTextField() {
                        @Override protected void paintComponent(Graphics g) { super.paintComponent(g); hint(this, g, placeholder); }
                    };
            field.setOpaque(false);
            field.setForeground(CREAM);
            field.setCaretColor(GOLD);
            field.setSelectionColor(new Color(GOLD.getRed(), GOLD.getGreen(), GOLD.getBlue(), 120));
            field.setSelectedTextColor(Color.WHITE);
            field.addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { repaint(); }
                @Override public void focusLost(FocusEvent e) { repaint(); }
            });
            add(field, BorderLayout.CENTER);

            if (password) {
                ((JPasswordField) field).setEchoChar('\u2022');
                eye = new JComponent() {
                    boolean hover;
                    { setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                      addMouseListener(new MouseAdapter() {
                          @Override public void mouseClicked(MouseEvent e) {
                              revealed = !revealed;
                              ((JPasswordField) field).setEchoChar(revealed ? (char) 0 : '\u2022');
                              repaint();
                          }
                          @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                          @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
                      }); }
                    @Override protected void paintComponent(Graphics g0) {
                        Graphics2D g = (Graphics2D) g0.create();
                        aa(g);
                        double cx = getWidth() / 2.0, cy = getHeight() / 2.0, r = Math.min(getWidth(), getHeight()) * 0.28;
                        g.setColor(hover ? GOLD : MUTED);
                        g.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                        Path2D eyeShape = new Path2D.Double();
                        eyeShape.moveTo(cx - r, cy);
                        eyeShape.quadTo(cx, cy - r * 1.25, cx + r, cy);
                        eyeShape.quadTo(cx, cy + r * 1.25, cx - r, cy);
                        g.draw(eyeShape);
                        g.fill(new Ellipse2D.Double(cx - r * 0.3, cy - r * 0.3, r * 0.6, r * 0.6));
                        if (!revealed) g.draw(new Line2D.Double(cx - r, cy + r * 0.8, cx + r, cy - r * 0.8));
                        g.dispose();
                    }
                };
                add(eye, BorderLayout.EAST);
            }
        }

        String text() {
            return field instanceof JPasswordField ? new String(((JPasswordField) field).getPassword()) : field.getText();
        }
        void set(String s) { field.setText(s); }
        void setPlaceholder(String ph) { placeholder = ph; field.repaint(); }
        void setError(boolean e) { error = e; repaint(); }

        void scale(int w, int fh, int gap, float px) {
            setBorder(new EmptyBorder(0, 0, gap, 0));
            fix(this, w, fh + gap);
            field.setFont(new Font(SANS, Font.PLAIN, Math.round(px)));
            int side = (int) (fh * 0.32);
            field.setBorder(new EmptyBorder(0, side, 0, side));
            if (eye != null) fix(eye, (int) (fh * 0.9), fh);
            radius = Math.max(6, fh / 5);
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            aa(g);
            int w = getWidth(), h = getHeight() - getInsets().bottom;
            g.setColor(FIELD);
            g.fill(new RoundRectangle2D.Float(1, 1, w - 2, h - 2, radius, radius));
            boolean f = field.isFocusOwner();
            g.setColor(error ? new Color(0xE5736A) : f ? GOLD : CREAM);
            g.setStroke(new BasicStroke(f ? 2.2f : 1.6f));
            g.draw(new RoundRectangle2D.Float(1.5f, 1.5f, w - 3, h - 3, radius, radius));
            g.dispose();
        }
    }

    // =====================================================================
    //  Gold button
    // =====================================================================
    static class GoldButton extends JButton {
        boolean hover;
        GoldButton(String t) {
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
            aa(g);
            int w = getWidth(), h = getHeight() - getInsets().bottom;
            Color a = hover ? GOLD_LIGHT : GOLD, b = hover ? GOLD : GOLD_DARK;
            if (getModel().isPressed()) { a = GOLD_DARK; b = GOLD_DARK; }
            g.setPaint(new GradientPaint(0, 0, a, 0, h, b));
            int r = Math.max(6, h / 6);
            g.fill(new RoundRectangle2D.Float(0, 0, w, h, r, r));
            g.setFont(getFont());
            g.setColor(INK);
            FontMetrics fm = g.getFontMetrics();
            g.drawString(getText(), (w - fm.stringWidth(getText())) / 2, (h - fm.getHeight()) / 2 + fm.getAscent());
            g.dispose();
        }
    }

    // =====================================================================
    //  Underlined gold link
    // =====================================================================
    static class Link extends JLabel {
        Link(String text, Runnable action) {
            super(text);
            setForeground(GOLD);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { action.run(); }
                @Override public void mouseEntered(MouseEvent e) { setForeground(GOLD_LIGHT); }
                @Override public void mouseExited(MouseEvent e) { setForeground(GOLD); }
            });
        }
        void size(float px) {
            Map<TextAttribute, Object> m = new HashMap<>();
            m.put(TextAttribute.FAMILY, SANS);
            m.put(TextAttribute.SIZE, px);
            m.put(TextAttribute.UNDERLINE, TextAttribute.UNDERLINE_ON);
            setFont(new Font(m));
        }
    }

    // =====================================================================
    //  Gold checkbox
    // =====================================================================
    static class GoldCheck extends JComponent {
        boolean selected;
        GoldCheck() {
            setFocusable(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { toggle(); }
            });
            addKeyListener(new KeyAdapter() {
                @Override public void keyPressed(KeyEvent e) { if (e.getKeyCode() == KeyEvent.VK_SPACE) toggle(); }
            });
            addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { repaint(); }
                @Override public void focusLost(FocusEvent e) { repaint(); }
            });
        }
        void toggle() { selected = !selected; repaint(); }
        void setSelected(boolean s) { selected = s; repaint(); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            aa(g);
            int s = Math.min(getWidth(), getHeight()) - 3;
            g.setColor(isFocusOwner() ? GOLD_LIGHT : GOLD);
            g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new RoundRectangle2D.Float(1.5f, 1.5f, s, s, 5, 5));
            if (selected) {
                Path2D p = new Path2D.Float();
                p.moveTo(s * 0.22, s * 0.54); p.lineTo(s * 0.43, s * 0.74); p.lineTo(s * 0.80, s * 0.28);
                g.translate(1.5, 1.5);
                g.draw(p);
            }
            g.dispose();
        }
    }

    // =====================================================================
    //  Loading dialog: only appears if the work is slow (weak signal)
    // =====================================================================
    static class LoadingDialog {
        static final int DELAY_MS = 600;          // operations faster than this never show the dialog
        private final JDialog dialog;
        private final Timer showTimer;

        LoadingDialog(Component parent, String text) {
            Window owner = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
            if (owner == null && parent instanceof Window) owner = (Window) parent;
            dialog = new JDialog(owner, "Please wait", Dialog.ModalityType.APPLICATION_MODAL);
            dialog.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
            dialog.setResizable(false);
            JProgressBar bar = new JProgressBar();
            bar.setIndeterminate(true);
            JLabel label = new JLabel(text, SwingConstants.CENTER);
            JPanel box = new JPanel(new BorderLayout(0, 12));
            box.setBorder(new EmptyBorder(18, 24, 18, 24));
            box.add(label, BorderLayout.NORTH);
            box.add(bar, BorderLayout.CENTER);
            dialog.getContentPane().add(box);
            dialog.pack();
            dialog.setSize(Math.max(dialog.getWidth(), 300), dialog.getHeight());
            dialog.setLocationRelativeTo(owner);
            showTimer = new Timer(DELAY_MS, ev -> dialog.setVisible(true));   // blocks until close()
            showTimer.setRepeats(false);
        }
        /** Call before starting the background work. */
        void start() { showTimer.start(); }
        /** Call from done(): cancels the pending dialog or closes the visible one. */
        void close() { showTimer.stop(); dialog.setVisible(false); dialog.dispose(); }
    }

    // =====================================================================
    //  Mailer: minimal SMTP-over-SSL client (no libraries)
    //  Reads ~/.royalgambit-mail.properties  (host, port, user, password, from)
    // =====================================================================
    static class Mailer {
        static final File CONFIG = new File(System.getProperty("user.home"), ".royalgambit-mail.properties");
        static boolean configured() { return CONFIG.exists(); }

        static void send(String to, String subject, String body) throws Exception {
            Properties c = new Properties();
            try (InputStream in = new FileInputStream(CONFIG)) { c.load(in); }
            String host = c.getProperty("host"), user = c.getProperty("user"), pass = c.getProperty("password");
            int port = Integer.parseInt(c.getProperty("port", "465"));
            String from = c.getProperty("from", user);

            try (SSLSocket s = (SSLSocket) SSLSocketFactory.getDefault().createSocket()) {
                s.setSoTimeout(15000);
                s.connect(new java.net.InetSocketAddress(host, port), 15000);   // don't hang forever on a bad signal
                s.startHandshake();
                BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
                BufferedWriter out = new BufferedWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8));
                expect(in, "220");
                cmd(in, out, "EHLO royalgambit", "250");
                cmd(in, out, "AUTH LOGIN", "334");
                cmd(in, out, b64(user), "334");
                cmd(in, out, b64(pass), "235");
                cmd(in, out, "MAIL FROM:<" + from + ">", "250");
                cmd(in, out, "RCPT TO:<" + to + ">", "250");
                cmd(in, out, "DATA", "354");
                String msg = "From: Royal Gambit <" + from + ">\r\n"
                        + "To: " + to + "\r\n"
                        + "Subject: " + subject + "\r\n"
                        + "MIME-Version: 1.0\r\n"
                        + "Content-Type: text/plain; charset=UTF-8\r\n\r\n"
                        + body.replace("\n", "\r\n") + "\r\n.\r\n";
                out.write(msg); out.flush();
                expect(in, "250");
                try { cmd(in, out, "QUIT", "221"); } catch (Exception ignored) { }
            }
        }
        /** Turns network exceptions into a message a player can understand. */
        static String friendly(Exception ex) {
            if (ex instanceof java.net.SocketTimeoutException)
                return "Connection timed out. Your signal may be weak - please try again.";
            if (ex instanceof java.net.UnknownHostException || ex instanceof java.net.ConnectException
                    || ex instanceof java.net.NoRouteToHostException)
                return "No internet connection. Please check your signal and try again.";
            return ex.getMessage();
        }
        static String b64(String s) { return Base64.getEncoder().encodeToString(s.getBytes(StandardCharsets.UTF_8)); }
        static void cmd(BufferedReader in, BufferedWriter out, String line, String code) throws IOException {
            out.write(line + "\r\n"); out.flush();
            expect(in, code);
        }
        /** Reads a (possibly multi-line) SMTP reply and checks its status code. */
        static void expect(BufferedReader in, String code) throws IOException {
            String line;
            do {
                line = in.readLine();
                if (line == null) throw new IOException("Mail server closed the connection");
            } while (line.length() > 3 && line.charAt(3) == '-');
            if (!line.startsWith(code)) throw new IOException("Mail server said: " + line);
        }
    }

    // =====================================================================
    //  User store backed by MySQL (accounts + password_resets tables).
    //  Same public API as the old .properties version, so AuthForm is unchanged.
    //  Passwords / reset codes are salted PBKDF2 hashes (Base64), as before.
    // =====================================================================
    static class UserStore {
        static final int SUCCESS = 0, USERNAME_TAKEN = 1, EMAIL_TAKEN = 2;
        static final long RESET_TTL_MS = 5 * 60 * 1000L;      // reset codes are valid for 5 minutes
        static final int MAX_RESET_TRIES = 5;

        UserStore() { }

        private static String b64(byte[] b) { return Base64.getEncoder().encodeToString(b); }
        private static byte[] unb64(String s) { return Base64.getDecoder().decode(s); }
        private static byte[] newSalt() { byte[] s = new byte[16]; new SecureRandom().nextBytes(s); return s; }

        /** accounts.pw_hash holds the salt and the hash together: "salt:hash" (both Base64). */
        private static String packPw(byte[] salt, byte[] hash) { return b64(salt) + ":" + b64(hash); }

        /**
         * Splits a stored pw_hash into {salt, hash} (Base64 strings). The separator is the first
         * character that is not part of Base64 (":" for new accounts; "$", "|", "." and "&" also work).
         * @return null if the value has no separator
         */
        private static String[] splitPw(String stored) {
            if (stored == null) return null;
            for (int i = 0; i < stored.length(); i++) {
                char ch = stored.charAt(i);
                boolean base64 = (ch < 128 && Character.isLetterOrDigit(ch)) || ch == '+' || ch == '/' || ch == '=';
                if (!base64) return new String[] { stored.substring(0, i), stored.substring(i + 1) };
            }
            return null;
        }

        /** @return true if any existing account already uses this username (case-insensitive) */
        boolean usernameTaken(String user) throws Exception {
            try (Connection c = Database.getConnection()) {
                return exists(c, "SELECT 1 FROM accounts WHERE username_key = ?", user.trim().toLowerCase(Locale.ROOT));
            }
        }

        /** @return true if any existing account already uses this email (case-insensitive) */
        boolean emailTaken(String email) throws Exception {
            try (Connection c = Database.getConnection();
                 PreparedStatement ps = c.prepareStatement("SELECT 1 FROM accounts WHERE email = ?")) {
                ps.setString(1, email.trim());
                try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
            }
        }

        /** @return SUCCESS, USERNAME_TAKEN or EMAIL_TAKEN */
        int register(String user, String email, String pw) throws Exception {
            String key = user.toLowerCase(Locale.ROOT);
            byte[] salt = newSalt();
            String hash = packPw(salt, hash(pw.toCharArray(), salt));
            try (Connection c = Database.getConnection()) {
                c.setAutoCommit(false);
                try {
                    if (exists(c, "SELECT 1 FROM accounts WHERE username_key = ?", key)) return USERNAME_TAKEN;
                    if (exists(c, "SELECT 1 FROM accounts WHERE email = ?", email.trim())) return EMAIL_TAKEN;

                    int id;
                    try (PreparedStatement ps = c.prepareStatement(
                            "INSERT INTO accounts (username, username_key, nickname, email, pw_hash) VALUES (?,?,?,?,?)",
                            Statement.RETURN_GENERATED_KEYS)) {
                        ps.setString(1, user);
                        ps.setString(2, key);
                        ps.setString(3, user.length() > 32 ? user.substring(0, 32) : user);   // nickname starts as the typed username
                        ps.setString(4, email.trim());
                        ps.setString(5, hash);               // "salt:hash" in the single pw_hash column
                        ps.executeUpdate();
                        try (ResultSet rs = ps.getGeneratedKeys()) { rs.next(); id = rs.getInt(1); }
                    }
                    // every account gets its default stats / streak rows
                    // (settings stay in local Preferences, so there is no user_settings table)
                    for (String sql : new String[] {
                            "INSERT IGNORE INTO user_stats (account_id) VALUES (?)",
                            "INSERT IGNORE INTO login_streaks (account_id) VALUES (?)" }) {
                        try (PreparedStatement ps = c.prepareStatement(sql)) { ps.setInt(1, id); ps.executeUpdate(); }
                    }
                    c.commit();
                    return SUCCESS;
                } catch (SQLException ex) {
                    c.rollback();
                    if ("23000".equals(ex.getSQLState())) {      // duplicate key: someone registered at the same moment
                        if (exists2(user, key, email)) return USERNAME_TAKEN;
                        return EMAIL_TAKEN;
                    }
                    throw ex;
                }
            }
        }

        private static boolean exists(Connection c, String sql, String val) throws SQLException {
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, val);
                try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
            }
        }
        /** After a duplicate-key race: was it the username that collided? */
        private static boolean exists2(String user, String key, String email) {
            try (Connection c = Database.getConnection()) {
                return exists(c, "SELECT 1 FROM accounts WHERE username_key = ?", key);
            } catch (SQLException e) { return false; }
        }

        /** @return the account's display name on success, otherwise null */
        String login(String user, String pw) throws Exception {
            String key = user.toLowerCase(Locale.ROOT);
            try (Connection c = Database.getConnection();
                 PreparedStatement ps = c.prepareStatement(
                         "SELECT id, username, pw_hash FROM accounts WHERE username_key = ?")) {
                ps.setString(1, key);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) return null;
                    String[] parts = splitPw(rs.getString("pw_hash"));
                    if (parts == null) return null;
                    byte[] expected, actual;
                    try {
                        expected = unb64(parts[1]);
                        actual = hash(pw.toCharArray(), unb64(parts[0]));
                    } catch (IllegalArgumentException badBase64) { return null; }
                    if (!MessageDigest.isEqual(expected, actual)) return null;
                    int id = rs.getInt("id");
                    String name = rs.getString("username");
                    try (PreparedStatement up = c.prepareStatement(
                            "UPDATE accounts SET last_login_at = CURRENT_TIMESTAMP WHERE id = ?")) {
                        up.setInt(1, id); up.executeUpdate();
                    }
                    return name;
                }
            }
        }

        static byte[] hash(char[] pw, byte[] salt) throws Exception {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(new PBEKeySpec(pw, salt, 120_000, 256)).getEncoded();
        }

        // ----- password reset -----

        /** @return {displayName, code} or null if no account uses this email */
        String[] createResetCode(String email) throws Exception {
            try (Connection c = Database.getConnection()) {
                int id; String name;
                try (PreparedStatement ps = c.prepareStatement("SELECT id, username FROM accounts WHERE email = ?")) {
                    ps.setString(1, email.trim());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) return null;
                        id = rs.getInt("id"); name = rs.getString("username");
                    }
                }
                SecureRandom rnd = new SecureRandom();
                String code = String.format("%06d", rnd.nextInt(1_000_000));
                byte[] salt = newSalt();
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO password_resets (account_id, code_hash, expires_at, tries) "
                      + "VALUES (?,?,?,0) ON DUPLICATE KEY UPDATE "
                      + "code_hash = VALUES(code_hash), "
                      + "expires_at = VALUES(expires_at), tries = 0")) {
                    ps.setInt(1, id);
                    ps.setString(2, packPw(salt, hash(code.toCharArray(), salt)));   // "salt:hash" in the single code_hash column
                    ps.setTimestamp(3, new Timestamp(System.currentTimeMillis() + RESET_TTL_MS));
                    ps.executeUpdate();
                }
                return new String[] { name, code };
            }
        }

        /** @return null on success, otherwise an error message */
        String resetPassword(String email, String code, String newPw) throws Exception {
            try (Connection c = Database.getConnection()) {
                c.setAutoCommit(false);
                int id; String stored; Timestamp exp; int tries;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT a.id, r.code_hash, r.expires_at, r.tries "
                      + "FROM accounts a JOIN password_resets r ON r.account_id = a.id "
                      + "WHERE a.email = ? FOR UPDATE")) {
                    ps.setString(1, email.trim());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) return "Invalid or expired code";
                        id = rs.getInt("id"); stored = rs.getString("code_hash");
                        exp = rs.getTimestamp("expires_at"); tries = rs.getInt("tries");
                    }
                }
                if (System.currentTimeMillis() > exp.getTime() || tries >= MAX_RESET_TRIES) {
                    deleteReset(c, id); c.commit();
                    return "Code expired - please request a new one";
                }
                String[] parts = splitPw(stored);   // {salt, hash}
                boolean ok = parts != null
                        && MessageDigest.isEqual(unb64(parts[1]), hash(code.toCharArray(), unb64(parts[0])));
                if (!ok) {
                    try (PreparedStatement ps = c.prepareStatement(
                            "UPDATE password_resets SET tries = tries + 1 WHERE account_id = ?")) {
                        ps.setInt(1, id); ps.executeUpdate();
                    }
                    c.commit();
                    return "Wrong code";
                }
                if (newPw == null) return null;     // code is right, but the new password is not valid yet: change nothing
                byte[] salt = newSalt();
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE accounts SET pw_hash = ? WHERE id = ?")) {
                    ps.setString(1, packPw(salt, hash(newPw.toCharArray(), salt)));
                    ps.setInt(2, id);
                    ps.executeUpdate();
                }
                deleteReset(c, id);
                c.commit();
                return null;
            }
        }
        private static void deleteReset(Connection c, int id) throws SQLException {
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM password_resets WHERE account_id = ?")) {
                ps.setInt(1, id); ps.executeUpdate();
            }
        }
    }

    // =====================================================================
    //  The form card (Create Account <-> Welcome Back)
    // =====================================================================
    static class AuthForm extends JPanel {
        final UserStore store = new UserStore();
        final Preferences prefs = Preferences.userNodeForPackage(RoyalGambit.class);
        boolean registerMode = true;
        int fh = 44;

        final JLabel titleLbl = new JLabel("Create Account", SwingConstants.CENTER);
        final Input user = new Input("e.g. Knight_42", false);
        final Input email = new Input("e.g. name@example.com", false);
        final Input pass = new Input("At least 6 characters", true);
        final JLabel userLbl = fieldLabel("Username"), emailLbl = fieldLabel("Email"), passLbl = fieldLabel("Password");
        final GoldCheck terms = new GoldCheck(), remember = new GoldCheck();
        final JLabel termsText = lbl("I agree to the"), rememberText = lbl("Remember me");
        final JLabel msg = lbl(" "), switchText = lbl("Already have an account?");
        final Link termsLink = new Link("Terms of Service", this::showTerms);
        final Link forgot = new Link("Forgot password?", this::forgotPassword);
        final Link switchLink = new Link("Log In", () -> setMode(!registerMode));
        final GoldButton submit = new GoldButton("REGISTER");
        final JPanel termsRow = row(), loginRow = row(), switchRow = row(), guestRow = row();
        final Link guestLink = new Link("Play as Guest", () -> onGuest(this));

        /** Small left-aligned caption shown above an input field. */
        static JLabel fieldLabel(String t) {
            JLabel l = new JLabel(t, SwingConstants.LEFT);
            l.setForeground(CREAM);
            return l;
        }

        static JPanel row() {
            JPanel p = new JPanel();
            p.setOpaque(false);
            p.setLayout(new BoxLayout(p, BoxLayout.X_AXIS));
            return p;
        }

        AuthForm() {
            setOpaque(false);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            titleLbl.setForeground(GOLD);
            msg.setHorizontalAlignment(SwingConstants.CENTER);

            termsRow.add(terms);
            termsRow.add(Box.createHorizontalStrut(10));
            termsRow.add(termsText);
            termsRow.add(Box.createHorizontalStrut(5));
            termsRow.add(termsLink);
            termsRow.add(Box.createHorizontalGlue());

            loginRow.add(remember);
            loginRow.add(Box.createHorizontalStrut(10));
            loginRow.add(rememberText);
            loginRow.add(Box.createHorizontalGlue());
            loginRow.add(forgot);
            rememberText.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { remember.toggle(); }
            });

            switchRow.add(Box.createHorizontalGlue());
            switchRow.add(switchText);
            switchRow.add(Box.createHorizontalStrut(6));
            switchRow.add(switchLink);
            switchRow.add(Box.createHorizontalGlue());

            guestRow.add(Box.createHorizontalGlue());
            guestRow.add(guestLink);
            guestRow.add(Box.createHorizontalGlue());

            JComponent[] all = { titleLbl, userLbl, user, emailLbl, email, passLbl, pass, termsRow, loginRow, msg, submit, switchRow, guestRow };
            for (JComponent c : all) { c.setAlignmentX(Component.CENTER_ALIGNMENT); add(c); }
            loginRow.setVisible(false);

            submit.addActionListener(e -> submit());
            liveTimer.setRepeats(false);
            javax.swing.event.DocumentListener live = new javax.swing.event.DocumentListener() {
                public void insertUpdate(javax.swing.event.DocumentEvent e) { scheduleLiveCheck(); }
                public void removeUpdate(javax.swing.event.DocumentEvent e) { scheduleLiveCheck(); }
                public void changedUpdate(javax.swing.event.DocumentEvent e) { }
            };
            FocusAdapter liveOnBlur = new FocusAdapter() {
                @Override public void focusLost(FocusEvent e) { if (registerMode) { liveTimer.stop(); liveCheck(); } }
            };
            for (Input in : new Input[] { user, email }) {
                in.field.getDocument().addDocumentListener(live);
                in.field.addFocusListener(liveOnBlur);
            }
            for (Input in : new Input[] { user, email, pass }) {
                in.field.addActionListener(e -> submit.doClick());
                in.field.addKeyListener(new KeyAdapter() {
                    @Override public void keyTyped(KeyEvent e) { clearErrors(); }
                });
            }
        }

        // ----- responsive sizing -----
        void applyScale(int rootW, int rootH) {
            fh = clamp((int) (rootH * 0.050), 32, 52);
            int formW = Math.min(clamp((int) (rootW * 0.36), 300, 520), rootW - 32);
            int pad = Math.max(16, (int) (formW * 0.11));
            int innerW = formW - 2 * pad;
            int gap = Math.max(8, (int) (fh * 0.28));
            float base = Math.max(12f, fh * 0.36f);

            setBorder(new EmptyBorder((int) (pad * 0.85), pad, (int) (pad * 0.75), pad));
            fix(this, formW, 10); // width fixed, height comes from the layout
            setMaximumSize(new Dimension(formW, Short.MAX_VALUE));
            setPreferredSize(null);
            setMinimumSize(new Dimension(formW, 0));

            int titlePx = Math.round(base * 1.9f);
            titleLbl.setFont(new Font(SANS, Font.PLAIN, titlePx));
            int titleBottom = (int) (gap * 1.5);
            titleLbl.setBorder(new EmptyBorder(0, 0, titleBottom, 0));
            fix(titleLbl, innerW, (int) (titlePx * 1.3) + titleBottom);

            user.scale(innerW, fh, gap, base * 1.1f);
            email.scale(innerW, fh, gap, base * 1.1f);
            pass.scale(innerW, fh, gap, base * 1.1f);

            Font labelFont = new Font(SANS, Font.BOLD, Math.round(base * 0.9f));
            int labelGap = Math.max(3, gap / 3);
            for (JLabel l : new JLabel[] { userLbl, emailLbl, passLbl }) {
                l.setFont(labelFont);
                l.setBorder(new EmptyBorder(0, 0, labelGap, 0));
                fix(l, innerW, (int) (base * 1.3) + labelGap);
            }

            Font small = new Font(SANS, Font.PLAIN, Math.round(base));
            for (JLabel l : new JLabel[] { termsText, rememberText, switchText }) l.setFont(small);
            termsLink.size(base); forgot.size(base); switchLink.size(base); guestLink.size(base);
            msg.setFont(new Font(SANS, Font.PLAIN, Math.round(base * 0.95f)));

            int cb = Math.round(base * 1.5f);
            fix(terms, cb, cb); fix(remember, cb, cb);
            int rowH = cb + 4;
            for (JPanel r : new JPanel[] { termsRow, loginRow }) {
                r.setBorder(new EmptyBorder(0, 0, gap, 0));
                fix(r, innerW, rowH + gap);
            }
            int msgH = (int) (base * 1.5);
            msg.setBorder(new EmptyBorder(0, 0, gap / 2, 0));
            fix(msg, innerW, msgH + gap / 2);

            int btnGap = (int) (gap * 1.2);
            submit.setBorder(new EmptyBorder(0, 0, btnGap, 0));
            submit.setFont(new Font(SANS, Font.BOLD, Math.round(base * 1.15f)));
            fix(submit, innerW, fh + btnGap);

            fix(switchRow, innerW, (int) (base * 1.8));
            guestRow.setBorder(new EmptyBorder((int) (gap * 0.6), 0, 0, 0));
            fix(guestRow, innerW, (int) (base * 1.8) + (int) (gap * 0.6));
            revalidate();
            repaint();
        }

        // ----- live "already taken" check (registration only) -----
        static final String EMAIL_RE = "^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$";
        int checkSeq = 0;
        final javax.swing.Timer liveTimer = new javax.swing.Timer(450, e -> liveCheck());

        void scheduleLiveCheck() { if (registerMode) liveTimer.restart(); }

        /** Asks MySQL (off the UI thread) whether the typed username / email already belong to an account. */
        void liveCheck() {
            if (!registerMode) return;
            final String u = user.text().trim(), em = email.text().trim();
            final boolean chkUser = u.matches("[A-Za-z0-9_]{3,16}");
            final boolean chkMail = em.matches(EMAIL_RE);
            if (!chkUser && !chkMail) return;
            final int seq = ++checkSeq;
            new SwingWorker<boolean[], Void>() {
                @Override protected boolean[] doInBackground() throws Exception {
                    return new boolean[] { chkUser && store.usernameTaken(u), chkMail && store.emailTaken(em) };
                }
                @Override protected void done() {
                    if (seq != checkSeq || !registerMode) return;      // stale result
                    try {
                        boolean[] r = get();
                        clearErrors();
                        user.setError(r[0]); email.setError(r[1]);
                        if (r[0] && r[1]) { msg.setForeground(RoyalGambit.ERROR); msg.setText("Username and email are already taken"); }
                        else if (r[0])    { msg.setForeground(RoyalGambit.ERROR); msg.setText("That username is already taken"); }
                        else if (r[1])    { msg.setForeground(RoyalGambit.ERROR); msg.setText("This email is already registered"); }
                        else if (chkUser) { msg.setForeground(OK);    msg.setText("Username is available"); }
                    } catch (Exception ignored) { /* DB offline: the Register button reports it */ }
                }
            }.execute();
        }

        // ----- mode switch -----
        void setMode(boolean register) {
            liveTimer.stop(); checkSeq++;
            registerMode = register;
            titleLbl.setText(register ? "Create Account" : "Welcome Back");
            email.setVisible(register);
            emailLbl.setVisible(register);
            user.setPlaceholder(register ? "e.g. Knight_42  (3-16 letters/numbers/_)" : "e.g. Knight_42");
            pass.setPlaceholder(register ? "At least 6 characters" : "");
            termsRow.setVisible(register);
            loginRow.setVisible(!register);
            submit.setText(register ? "REGISTER" : "LOG IN");
            switchText.setText(register ? "Already have an account?" : "New to Royal Gambit?");
            switchLink.setText(register ? "Log In" : "Create Account");
            email.set(""); pass.set("");
            clearErrors();
            String saved = prefs.get("lastUser", "");
            user.set(register ? "" : saved);
            remember.setSelected(!register && !saved.isEmpty());
            revalidate();
            repaint();
            SwingUtilities.invokeLater(() -> (user.text().isEmpty() ? user : pass).field.requestFocusInWindow());
        }

        void clearErrors() {
            user.setError(false); email.setError(false); pass.setError(false);
            msg.setText(" ");
        }
        void fail(Input in, String text) {
            clearErrors();
            if (in != null) { in.setError(true); in.field.requestFocusInWindow(); }
            msg.setForeground(new Color(0xE5736A));
            msg.setText(text);
        }

        // ----- actions -----
        void submit() {
            String u = user.text().trim(), p = pass.text();
            try {
                if (registerMode) {
                    String e = email.text().trim();
                    if (!u.matches("[A-Za-z0-9_]{3,16}")) { fail(user, "Username: 3-16 letters, numbers or _"); return; }
                    if (!e.matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$")) { fail(email, "Please enter a valid email"); return; }
                    if (p.length() < 6) { fail(pass, "Password must be at least 6 characters"); return; }
                    if (!terms.selected) { fail(null, "Please accept the Terms of Service"); return; }
                    int result = store.register(u, e, p);
                    if (result == UserStore.USERNAME_TAKEN) { fail(user, "That username is already taken"); return; }
                    if (result == UserStore.EMAIL_TAKEN) { fail(email, "This email is already registered"); return; }
                    setMode(false);
                    user.set(u);
                    msg.setForeground(OK);
                    msg.setText("Account created - please log in");
                    pass.field.requestFocusInWindow();
                } else {
                    if (u.isEmpty()) { fail(user, "Enter your username"); return; }
                    if (p.isEmpty()) { fail(pass, "Enter your password"); return; }
                    String name = store.login(u, p);
                    if (name == null) { fail(pass, "Wrong username or password"); return; }
                    if (remember.selected) prefs.put("lastUser", name); else prefs.remove("lastUser");
                    prefs.put(SESSION_KEY, name);          // stay signed in until Log Out
                    flushPrefs(prefs);
                    onLoginSuccess(this, name);
                }
            } catch (Exception ex) {
                fail(null, "Something went wrong: " + ex.getMessage());
            }
        }

        /** Creates a fresh code (replacing any old one) and emails it. @return null if the email is unknown. */
        String[] issueAndSendCode(String email) throws Exception {
            String[] r = store.createResetCode(email);
            if (r == null) return null;                           // unknown email: say nothing
            String body = "Hi " + r[0] + ",\n\n"
                    + "We received a request to reset your Royal Gambit password.\n"
                    + "Your reset code is: " + r[1] + "\n\n"
                    + "It expires in 5 minutes. If you didn't ask for this, you can ignore this email.\n\n"
                    + "- Royal Gambit";
            if (Mailer.configured()) Mailer.send(email, "Royal Gambit - password reset code", body);
            else System.out.println("[DEV] No mail config found. Reset code for " + email + ": " + r[1]);
            return r;
        }

        void forgotPassword() {
            String e = JOptionPane.showInputDialog(this, "Enter the email linked to your account:",
                    "Reset password", JOptionPane.PLAIN_MESSAGE);
            if (e == null || e.isBlank()) return;
            final String email = e.trim();
            if (!email.matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$")) {
                JOptionPane.showMessageDialog(this, "Please enter a valid email account.",
                        "Invalid email", JOptionPane.ERROR_MESSAGE);
                return;
            }

            msg.setForeground(MUTED);
            msg.setText("Sending reset code...");
            final LoadingDialog loading = new LoadingDialog(this, "Sending reset code...");
            loading.start();
            new SwingWorker<String, Void>() {
                @Override protected String doInBackground() {
                    try {
                        // null result = code sent; otherwise an error message
                        return issueAndSendCode(email) == null ? "NOT_FOUND" : null;
                    } catch (Exception ex) { return Mailer.friendly(ex); }
                }
                @Override protected void done() {
                    loading.close();
                    String err;
                    try { err = get(); } catch (Exception ex) { err = ex.getMessage(); }
                    if ("NOT_FOUND".equals(err)) {
                        msg.setText(" ");
                        JOptionPane.showMessageDialog(AuthForm.this,
                                "No account is linked to that email. Please enter a valid email account.",
                                "Invalid email", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    if (err != null) { fail(null, "Could not send email: " + err); return; }
                    msg.setForeground(OK);
                    msg.setText("A reset code was sent to your email");
                    showResetDialog(email);
                }
            }.execute();
        }

        static final int RESEND_COOLDOWN_SEC = 30;

        void showResetDialog(String email) {
            final Color okGreen = new Color(0x2E7D32);
            JDialog d = new JDialog(SwingUtilities.getWindowAncestor(this), "Create a new password",
                    Dialog.ModalityType.APPLICATION_MODAL);
            d.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

            JTextField code = new JTextField();
            JPasswordField n1 = new JPasswordField(), n2 = new JPasswordField();
            JLabel timerLbl = new JLabel(" ");
            JLabel err = new JLabel(" ");
            JButton resend = new JButton("Resend code");
            JButton cancel = new JButton("Cancel");
            JButton reset = new JButton("Reset password");

            JPanel p = new JPanel(new GridLayout(0, 1, 0, 6));
            p.setBorder(new EmptyBorder(16, 16, 4, 16));
            p.add(new JLabel("6-digit code from your email:")); p.add(code);
            p.add(timerLbl);
            p.add(new JLabel("New password:"));                 p.add(n1);
            p.add(new JLabel("Confirm new password:"));         p.add(n2);
            p.add(err);

            JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
            buttons.add(resend); buttons.add(cancel); buttons.add(reset);

            long[] expiresAt = { System.currentTimeMillis() + UserStore.RESET_TTL_MS };   // 5 minutes
            long[] resendAt  = { System.currentTimeMillis() + RESEND_COOLDOWN_SEC * 1000L };
            boolean[] sending = { false };

            Runnable refresh = () -> {
                long now = System.currentTimeMillis();
                long left = expiresAt[0] - now;
                if (left <= 0) {
                    timerLbl.setText("Code expired - click Resend code");
                    timerLbl.setForeground(RoyalGambit.ERROR);
                    reset.setEnabled(false);
                } else {
                    long s = (left + 999) / 1000;
                    timerLbl.setText(String.format("Code expires in %d:%02d", s / 60, s % 60));
                    timerLbl.setForeground(Color.DARK_GRAY);
                    reset.setEnabled(true);
                }
                long wait = (resendAt[0] - now + 999) / 1000;
                if (sending[0])    { resend.setEnabled(false); resend.setText("Sending..."); }
                else if (wait > 0) { resend.setEnabled(false); resend.setText("Resend code (" + wait + "s)"); }
                else               { resend.setEnabled(true);  resend.setText("Resend code"); }
            };
            Timer tick = new Timer(250, ev -> refresh.run());

            resend.addActionListener(ev -> {
                sending[0] = true;
                err.setText(" ");
                refresh.run();
                final LoadingDialog loading = new LoadingDialog(d, "Sending a new code...");
                loading.start();
                new SwingWorker<String, Void>() {
                    @Override protected String doInBackground() {
                        try { issueAndSendCode(email); return null; }
                        catch (Exception ex) { return Mailer.friendly(ex); }
                    }
                    @Override protected void done() {
                        loading.close();
                        sending[0] = false;
                        String er;
                        try { er = get(); } catch (Exception ex) { er = ex.getMessage(); }
                        if (er != null) {
                            err.setForeground(RoyalGambit.ERROR);
                            err.setText("Could not send email: " + er);
                        } else {
                            long now = System.currentTimeMillis();
                            expiresAt[0] = now + UserStore.RESET_TTL_MS;          // new code = new 5 minutes
                            resendAt[0]  = now + RESEND_COOLDOWN_SEC * 1000L;
                            code.setText("");
                            err.setForeground(okGreen);
                            err.setText("A new code was sent (the old one no longer works)");
                            code.requestFocusInWindow();
                        }
                        refresh.run();
                    }
                }.execute();
            });

            cancel.addActionListener(ev -> d.dispose());

            reset.addActionListener(ev -> {
                String np = new String(n1.getPassword());
                String er;
                if (code.getText().trim().isEmpty()) er = "Enter the 6-digit code";
                else {
                    // check the code first, so every wrong code is counted even if the password boxes are not filled in
                    String pwErr = np.length() < 6 ? "Password must be at least 6 characters"
                            : !np.equals(new String(n2.getPassword())) ? "Passwords do not match" : null;
                    try {
                        er = store.resetPassword(email, code.getText().trim(), pwErr == null ? np : null);
                        if (er == null) er = pwErr;
                    }
                    catch (Exception ex) { er = "Something went wrong: " + ex.getMessage(); }
                }
                if (er == null) {
                    d.dispose();
                    setMode(false);                       // go to "Welcome Back"
                    msg.setForeground(OK);
                    msg.setText("Password updated - please log in");
                    JOptionPane.showMessageDialog(this, "You successfully reset your password.",
                            "Password reset", JOptionPane.INFORMATION_MESSAGE);
                } else {
                    err.setForeground(RoyalGambit.ERROR);
                    err.setText(er);
                }
            });

            d.addWindowListener(new WindowAdapter() {
                @Override public void windowClosed(WindowEvent we) { tick.stop(); }
            });
            d.getContentPane().add(p, BorderLayout.CENTER);
            d.getContentPane().add(buttons, BorderLayout.SOUTH);
            d.getRootPane().setDefaultButton(reset);
            d.pack();
            d.setSize(Math.max(d.getWidth(), 420), d.getHeight());
            d.setResizable(false);
            d.setLocationRelativeTo(this);
            refresh.run();
            tick.start();
            d.setVisible(true);
        }

        void showTerms() {
            JOptionPane.showMessageDialog(this,
                    "Royal Gambit Terms of Service\n\nPlay fair, no cheating, respect other players.\n(Replace this text with your real terms.)",
                    "Terms of Service", JOptionPane.INFORMATION_MESSAGE);
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            aa(g);
            int w = getWidth(), h = getHeight();
            g.setColor(new Color(0, 0, 0, 40));
            g.fill(new RoundRectangle2D.Float(2, 5, w - 4, h - 4, 26, 26));
            g.setColor(PANEL);
            g.fill(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, 26, 26));
            g.setColor(new Color(255, 255, 255, 12));
            g.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w - 2, h - 2, 26, 26));
            g.dispose();
        }
    }

    /** Opens the full main menu (Page.java) if it is compiled alongside; otherwise falls back to the built-in simple menu. */
    static void launchPage(String method, String username) {
        try {
            Class<?> pageClass = Class.forName("Page");
            java.lang.reflect.Method m = (username == null)
                    ? pageClass.getDeclaredMethod(method)
                    : pageClass.getDeclaredMethod(method, String.class);
            m.setAccessible(true);
            if (username == null) m.invoke(null); else m.invoke(null, username);
        } catch (Throwable t) {
            t.printStackTrace();   // shows why Page could not open
            MainMenu.open(username == null ? "Guest" : username);
        }
    }

    /** Guest: skips login/register. Nothing is saved to this computer. */
    static void onGuest(Component parent) {
        int c = JOptionPane.showConfirmDialog(parent,
                "Play as a guest?\n\nYour progress, stats and settings will NOT be saved.\nCreate an account any time to keep your data.",
                "Play as Guest", JOptionPane.OK_CANCEL_OPTION, JOptionPane.INFORMATION_MESSAGE);
        if (c != JOptionPane.OK_OPTION) return;
        Window w = SwingUtilities.getWindowAncestor(parent);
        if (w != null) w.dispose();
        launchPage("openGuest", null);
    }

    /** Hook: open your main menu / lobby here. */
    static void onLoginSuccess(Component parent, String username) {
        Window w = SwingUtilities.getWindowAncestor(parent);
        if (w != null) w.dispose();
        launchPage("open", username);
    }

    static final String TAGLINE = "PLAY. OUTSMART. REIGN.";

    /** Small, widely letter-spaced tagline shown under the ROYAL GAMBIT title. */
    static Font taglineFont(int size) {
        java.util.Map<java.awt.font.TextAttribute, Object> a = new java.util.HashMap<>();
        a.put(java.awt.font.TextAttribute.FAMILY, SANS);
        a.put(java.awt.font.TextAttribute.SIZE, (float) size);
        a.put(java.awt.font.TextAttribute.WEIGHT, java.awt.font.TextAttribute.WEIGHT_BOLD);
        a.put(java.awt.font.TextAttribute.TRACKING, 0.18f);
        return new Font(a);
    }

    // =====================================================================
    //  Window
    // =====================================================================
    static class App extends JFrame {
        final Backdrop root = new Backdrop();
        final JLabel title = new JLabel("ROYAL GAMBIT", SwingConstants.CENTER);
        final JLabel tagline = new JLabel(TAGLINE, SwingConstants.CENTER);
        final AuthForm form = new AuthForm();

        App() {
            super("Royal Gambit");
            setDefaultCloseOperation(EXIT_ON_CLOSE);

            JPanel content = new JPanel();
            content.setOpaque(false);
            content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
            title.setForeground(BG_IMAGE != null ? NAVY : GOLD);
            tagline.setForeground(BG_IMAGE != null ? GOLD_DEEP : MUTED);
            title.setAlignmentX(Component.CENTER_ALIGNMENT);
            tagline.setAlignmentX(Component.CENTER_ALIGNMENT);
            form.setAlignmentX(Component.CENTER_ALIGNMENT);
            content.add(title);
            content.add(tagline);
            content.add(form);
            root.add(content, new GridBagConstraints());

            root.addComponentListener(new ComponentAdapter() {
                @Override public void componentResized(ComponentEvent e) { relayout(); }
            });
            setContentPane(root);
            setMinimumSize(new Dimension(420, 620));
            setSize(1280, 720);
            setLocationRelativeTo(null);
            relayout();
        }

        void relayout() {
            int w = root.getWidth(), h = root.getHeight();
            if (w <= 0 || h <= 0) { w = 1280; h = 720; }
            form.applyScale(w, h);
            int fh = form.fh;

            int s = Math.max(22, Math.min((int) (fh * 1.7), (w - 32) / 9));
            int top = (int) (s * 0.25), bottom = (int) (fh * 0.5);
            title.setFont(new Font(SERIF, Font.PLAIN, s));
            title.setBorder(new EmptyBorder(top, 0, 2, 0));
            fix(title, Math.max(200, w - 32), (int) (s * 1.3) + top + 2);

            int ts = Math.max(11, (int) (s * 0.24));
            tagline.setFont(taglineFont(ts));
            tagline.setBorder(new EmptyBorder(0, 0, bottom, 0));
            fix(tagline, Math.max(200, w - 32), (int) (ts * 1.5) + bottom);

            root.revalidate();
            root.repaint();
        }
    }

    // =====================================================================
    //  Main menu (shown after login): Player vs Bot, Player vs Player, Levels, Settings
    // =====================================================================
    static class MainMenu extends JFrame {

        static final String[] LEVELS = { "Easy", "Medium", "Hard", "Extreme" };
        static String level = LEVELS[0];          // bot difficulty chosen in LEVELS

        // =====================================================================
        //  Hooks - plug your real screens in here
        // =====================================================================
        static void onPlayVsBot(Component parent, String player) {
            info(parent, "Player vs Bot  (" + level + ")\nOpen your game board here.");
        }
        static void onPlayVsPlayer(Component parent, String player) {
            info(parent, "Player vs Player\nOpen your matchmaking / game board here.");
        }
        static void onLevels(Component parent) {
            Object pick = JOptionPane.showInputDialog(parent, "Choose bot difficulty:", "Levels",
                    JOptionPane.PLAIN_MESSAGE, null, LEVELS, level);
            if (pick != null) level = pick.toString();
        }
        static void onSettings(Component parent) {
            info(parent, "Settings\n(sound volume, language, ...)");
        }
        static void info(Component parent, String text) {
            JOptionPane.showMessageDialog(parent, text, "Royal Gambit", JOptionPane.INFORMATION_MESSAGE);
        }

        // =====================================================================
        //  Background: soft radial glow, no board
        // =====================================================================
        static class Bg extends JPanel {
            Bg() { setLayout(new BorderLayout()); }
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                aa(g);
                int w = getWidth(), h = getHeight();
                if (paintCover(g, w, h)) { g.dispose(); return; }
                g.setColor(BG_DARK);
                g.fillRect(0, 0, w, h);
                float r = Math.max(w, h) * 0.65f;
                g.setPaint(new RadialGradientPaint(new Point2D.Float(w / 2f, h * 0.42f), r,
                        new float[] { 0f, 1f }, new Color[] { BG_LIGHT, BG_DARK }));
                g.fillRect(0, 0, w, h);
                g.dispose();
            }
        }

        // =====================================================================
        //  Outlined gold button (secondary actions)
        // =====================================================================
        static class OutlineButton extends JButton {
            boolean hover;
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
                aa(g);
                int w = getWidth(), h = getHeight() - getInsets().bottom;
                int r = Math.max(6, h / 6);
                Shape s = new RoundRectangle2D.Float(1, 1, w - 2, h - 2, r, r);
                if (hover || getModel().isPressed()) {
                    g.setColor(new Color(GOLD.getRed(), GOLD.getGreen(), GOLD.getBlue(), getModel().isPressed() ? 50 : 30));
                    g.fill(s);
                }
                g.setColor(BG_IMAGE != null ? (hover ? GOLD_DARK : GOLD_DEEP) : (hover ? GOLD_LIGHT : GOLD));
                g.setStroke(new BasicStroke(1.6f));
                g.draw(s);
                g.setFont(getFont());
                FontMetrics fm = g.getFontMetrics();
                g.drawString(getText(), (w - fm.stringWidth(getText())) / 2, (h - fm.getHeight()) / 2 + fm.getAscent());
                g.dispose();
            }
        }

        // =====================================================================
        //  Settings gear (vector)
        // =====================================================================
        static class GearButton extends JComponent {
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
                aa(g);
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
        //  Window
        // =====================================================================
        final String player;
        final Bg root = new Bg();
        final JLabel title = new JLabel("ROYAL GAMBIT", SwingConstants.CENTER);
        final JLabel tagline = new JLabel(TAGLINE, SwingConstants.CENTER);
        final JLabel welcome;
        final GoldButton vsBot = new GoldButton("PLAYER VS BOT");
        final OutlineButton vsPlayer = new OutlineButton("PLAYER VS PLAYER");
        final OutlineButton levels = new OutlineButton("LEVELS");
        final GearButton gear;
        final JPanel topBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));

        MainMenu(String player) {
            super("Royal Gambit");
            this.player = player;
            setDefaultCloseOperation(EXIT_ON_CLOSE);

            welcome = new JLabel(player == null || player.isEmpty() ? " " : "Welcome, " + player, SwingConstants.CENTER);
            boolean light = BG_IMAGE != null;
            welcome.setForeground(light ? new Color(0x5A5F6B) : MUTED);
            title.setForeground(light ? NAVY : GOLD);
            tagline.setForeground(light ? GOLD_DEEP : MUTED);

            gear = new GearButton(() -> onSettings(this));
            topBar.setOpaque(false);
            topBar.add(gear);

            vsBot.addActionListener(e -> onPlayVsBot(this, player));
            vsPlayer.addActionListener(e -> onPlayVsPlayer(this, player));
            levels.addActionListener(e -> onLevels(this));
            vsPlayer.setForeground(light ? GOLD_DEEP : GOLD);
            levels.setForeground(light ? GOLD_DEEP : GOLD);

            JPanel content = new JPanel();
            content.setOpaque(false);
            content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
            for (JComponent c : new JComponent[] { title, tagline, welcome, vsBot, vsPlayer, levels }) {
                c.setAlignmentX(Component.CENTER_ALIGNMENT);
                content.add(c);
            }

            JPanel center = new JPanel(new GridBagLayout());
            center.setOpaque(false);
            center.add(content, new GridBagConstraints());

            root.add(topBar, BorderLayout.NORTH);
            root.add(center, BorderLayout.CENTER);

            root.addComponentListener(new ComponentAdapter() {
                @Override public void componentResized(ComponentEvent e) { relayout(); }
            });
            setContentPane(root);
            setMinimumSize(new Dimension(420, 560));
            setSize(1280, 720);
            setLocationRelativeTo(null);
            relayout();
        }

        void relayout() {
            int w = root.getWidth(), h = root.getHeight();
            if (w <= 0 || h <= 0) { w = 1280; h = 720; }

            int bh = clamp((int) (h * 0.075), 40, 60);
            int bw = Math.min(clamp((int) (w * 0.30), 260, 420), w - 48);
            int gap = (int) (bh * 0.3);
            float base = Math.max(13f, bh * 0.34f);

            int gs = clamp((int) (bh * 0.7), 28, 40);
            fix(gear, gs, gs);
            topBar.setBorder(new EmptyBorder(16, 16, 0, 20));

            int s = Math.max(24, Math.min((int) (bh * 1.6), (w - 32) / 9));
            int top = (int) (s * 0.25);
            title.setFont(new Font(SERIF, Font.PLAIN, s));
            title.setBorder(new EmptyBorder(top, 0, 2, 0));
            fix(title, Math.max(200, w - 32), (int) (s * 1.3) + top + 2);

            int ts = Math.max(11, (int) (s * 0.24));
            int tb = (int) (bh * 0.35);
            tagline.setFont(taglineFont(ts));
            tagline.setBorder(new EmptyBorder(0, 0, tb, 0));
            fix(tagline, Math.max(200, w - 32), (int) (ts * 1.5) + tb);

            int wb = (int) (bh * 0.7);
            welcome.setFont(new Font(SANS, Font.PLAIN, Math.round(base)));
            welcome.setBorder(new EmptyBorder(0, 0, wb, 0));
            fix(welcome, bw, (int) (base * 1.5) + wb);

            Font bf = new Font(SANS, Font.BOLD, Math.round(base * 1.1f));
            for (AbstractButton b : new AbstractButton[] { vsBot, vsPlayer, levels }) {
                b.setFont(bf);
                b.setBorder(new EmptyBorder(0, 0, gap, 0));
                fix((JComponent) b, bw, bh + gap);
            }

            root.revalidate();
            root.repaint();
        }

        /** Call this after a successful login. */
        static void open(String username) {
            SwingUtilities.invokeLater(() -> new MainMenu(username).setVisible(true));
        }
    }

    // =====================================================================
    //  Intro opening: animated title screen shown before register / login.
    //  Click or press any key to skip.
    // =====================================================================
    static class Intro extends JFrame {
        static final int TOTAL_MS = 6000;
        static final int FADE_OUT_MS = 800;
        static final String PIECES = "\u2654\u2655\u2656\u2657\u2658\u2659";

        // ---- logo (put logo.png next to RoyalGambit.java; falls back to the chess-piece row if missing) ----
        static final int LOGO_H = 250;
        static final BufferedImage LOGO = loadLogo();
        /** Backdrop colour taken from the logo's corner so its edges blend in seamlessly. */
        static final Color LOGO_BG = logoBackdrop();

        static BufferedImage loadLogo() {
            try {
                BufferedImage src = null;
                File f = new File("logo.png");
                if (f.exists()) src = ImageIO.read(f);
                else {
                    java.net.URL u = RoyalGambit.class.getResource("/logo.png");
                    if (u != null) src = ImageIO.read(u);
                }
                if (src == null) return null;
                int th = LOGO_H * 2;                                   // keep 2x for crisp HiDPI scaling
                int tw = Math.round(src.getWidth() * (th / (float) src.getHeight()));
                return cutBackground(smooth(src, tw, th));
            } catch (IOException ignored) { return null; }
        }
        /** Makes the picture's light, slightly uneven backdrop transparent (flood fill from the edges, so white
         *  chessboard squares inside the artwork are untouched). */
        static BufferedImage cutBackground(BufferedImage img) {
            int w = img.getWidth(), h = img.getHeight();
            boolean[] seen = new boolean[w * h];
            int[] q = new int[w * h];
            int head = 0, tail = 0;
            for (int x = 0; x < w; x++) { q[tail++] = x; q[tail++] = (h - 1) * w + x; }
            for (int y = 1; y < h - 1; y++) { q[tail++] = y * w; q[tail++] = y * w + w - 1; }
            // the border seeds were added twice at the corners; that is harmless
            int[] dx = { 1, -1, 0, 0 }, dy = { 0, 0, 1, -1 };
            while (head < tail) {
                int idx = q[head++];
                if (seen[idx]) continue;
                int x = idx % w, y = idx / w;
                int p = img.getRGB(x, y);
                int r = (p >> 16) & 255, gg = (p >> 8) & 255, b = p & 255;
                int mx = Math.max(r, Math.max(gg, b)), mn = Math.min(r, Math.min(gg, b));
                if (mn < 205 || mx - mn > 24) continue;             // artwork pixel: stop here
                seen[idx] = true;
                img.setRGB(x, y, p & 0x00FFFFFF);                    // transparent
                for (int d = 0; d < 4; d++) {
                    int nx = x + dx[d], ny = y + dy[d];
                    if (nx >= 0 && ny >= 0 && nx < w && ny < h && !seen[ny * w + nx]) {
                        if (tail >= q.length) { q = java.util.Arrays.copyOf(q, q.length * 2); }
                        q[tail++] = ny * w + nx;
                    }
                }
            }
            return img;
        }
        /** Matches the logo's own off-white so the picture sits on the screen without a visible box. */
        static Color logoBackdrop() { return LOGO == null ? BG_DARK : new Color(0xF6F7F3); }
        /** Fades the outer edge of the image to transparent (hides the uneven grey vignette in the picture's corners). */
        static BufferedImage feather(BufferedImage img, float frac) {
            int w = img.getWidth(), h = img.getHeight();
            float fx = Math.max(1f, w * frac), fy = Math.max(1f, h * frac);
            for (int y = 0; y < h; y++) {
                float ay = Math.min(1f, Math.min(y, h - 1 - y) / fy);
                for (int x = 0; x < w; x++) {
                    float ax = Math.min(1f, Math.min(x, w - 1 - x) / fx);
                    float k = Math.min(ax, ay);
                    k = k * k * (3f - 2f * k);                       // smoothstep
                    int p = img.getRGB(x, y);
                    int a = Math.round(((p >>> 24) & 0xFF) * k);
                    img.setRGB(x, y, (a << 24) | (p & 0xFFFFFF));
                }
            }
            return img;
        }
        /** High-quality downscale: halve repeatedly, then a final bicubic step. */
        static BufferedImage smooth(BufferedImage src, int tw, int th) {
            BufferedImage cur = src;
            int w = src.getWidth(), h = src.getHeight();
            while (w / 2 >= tw && h / 2 >= th) {
                w /= 2; h /= 2;
                cur = scaleStep(cur, w, h);
            }
            return scaleStep(cur, tw, th);
        }
        static BufferedImage scaleStep(BufferedImage src, int w, int h) {
            BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = out.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(src, 0, 0, w, h, null);
            g.dispose();
            return out;
        }

        final Runnable next;
        final long start = System.currentTimeMillis();
        final Timer timer;
        boolean finished;

        /** Plays the intro, then runs {@code next} (on the Swing thread). */
        static void show(Runnable next) { new Intro(next).setVisible(true); }

        Intro(Runnable next) {
            super("Royal Gambit");
            this.next = next;
            setUndecorated(true);
            setDefaultCloseOperation(DISPOSE_ON_CLOSE);
            Stage stage = new Stage();
            setContentPane(stage);
            setSize(1000, 580);
            setLocationRelativeTo(null);

            MouseAdapter skipMouse = new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) { finish(); }
            };
            KeyAdapter skipKey = new KeyAdapter() {
                @Override public void keyPressed(KeyEvent e) { finish(); }
            };
            stage.addMouseListener(skipMouse);
            stage.addKeyListener(skipKey);
            addKeyListener(skipKey);
            stage.setFocusable(true);

            timer = new Timer(16, e -> {
                stage.repaint();
                if (System.currentTimeMillis() - start >= TOTAL_MS) finish();
            });
            addWindowListener(new WindowAdapter() {
                @Override public void windowOpened(WindowEvent e) { stage.requestFocusInWindow(); }
            });
            timer.start();
        }

        void finish() {
            if (finished) return;
            finished = true;
            timer.stop();
            dispose();
            if (next != null) next.run();
        }

        static float ramp(long t, long from, long dur) {
            float x = Math.max(0f, Math.min(1f, (t - from) / (float) dur));
            return 1f - (1f - x) * (1f - x) * (1f - x);          // ease-out cubic
        }
        static Color alpha(Color c, float a) {
            return new Color(c.getRed(), c.getGreen(), c.getBlue(), clamp(Math.round(255 * a), 0, 255));
        }
        /** Smooth ease-in-out progress (0..1) for an animation that starts at {@code from} and lasts {@code dur} ms. */
        static float prog(long t, long from, long dur) {
            float x = Math.max(0f, Math.min(1f, (t - from) / (float) dur));
            return x * x * (3f - 2f * x);
        }

        class Stage extends JPanel {
            // drifting gold specks (fixed seed so every launch looks the same)
            final int N = 30;
            final float[] spX = new float[N], spY = new float[N], spSize = new float[N],
                          spSpeed = new float[N], spPhase = new float[N];
            Stage() {
                setOpaque(true);
                java.util.Random rnd = new java.util.Random(11);
                for (int i = 0; i < N; i++) {
                    spX[i] = rnd.nextFloat(); spY[i] = rnd.nextFloat();
                    spSize[i] = 1.2f + rnd.nextFloat() * 2.4f;
                    spSpeed[i] = 0.4f + rnd.nextFloat() * 0.9f;
                    spPhase[i] = rnd.nextFloat() * 6.28f;
                }
            }

            void diamond(Graphics2D g, double cx, double cy, double r) {
                Path2D p = new Path2D.Double();
                p.moveTo(cx, cy - r); p.lineTo(cx + r, cy); p.lineTo(cx, cy + r); p.lineTo(cx - r, cy); p.closePath();
                g.fill(p);
            }

            /** The refined presentation used when logo.png is available. */
            void paintElegant(Graphics2D g, int w, int h, long t) {
                float cx = w / 2f;

                // soft light backdrop with a gentle vignette
                g.setColor(LOGO_BG);
                g.fillRect(0, 0, w, h);
                g.setPaint(new RadialGradientPaint(new Point2D.Float(cx, h * 0.40f), Math.max(w, h) * 0.78f,
                        new float[] { 0f, 1f }, new Color[] { new Color(0xFEFEFC), new Color(0xE8E9E1) }));
                g.fillRect(0, 0, w, h);

                // drifting gold specks
                float sa = prog(t, 500, 1800);
                for (int i = 0; i < N; i++) {
                    float x = spX[i] * w + (float) Math.sin(t * 0.0005 * spSpeed[i] + spPhase[i]) * 16f;
                    float y = h * (1f - ((spY[i] + t * spSpeed[i] / 42000f) % 1f));
                    float tw = 0.55f + 0.45f * (float) Math.sin(t * 0.0012 * spSpeed[i] + spPhase[i]);
                    g.setColor(alpha(GOLD, 0.30f * tw * sa));
                    g.fill(new Ellipse2D.Float(x - spSize[i] / 2, y - spSize[i] / 2, spSize[i], spSize[i]));
                }

                // thin double gold frame with corner diamonds
                float fa = prog(t, 100, 1400);
                g.setStroke(new BasicStroke(1.3f));
                g.setColor(alpha(GOLD, 0.70f * fa));
                g.draw(new Rectangle2D.Float(18, 18, w - 36, h - 36));
                g.setStroke(new BasicStroke(1f));
                g.setColor(alpha(GOLD, 0.32f * fa));
                g.draw(new Rectangle2D.Float(25, 25, w - 50, h - 50));
                g.setColor(alpha(GOLD, 0.9f * fa));
                diamond(g, 18, 18, 5); diamond(g, w - 18, 18, 5);
                diamond(g, 18, h - 18, 5); diamond(g, w - 18, h - 18, 5);

                // logo: warm glow, ground shadow, slow fade-in with a slight rise and grow
                float la = prog(t, 250, 1600);
                int logoTop = 52;
                float lcy = logoTop + LOGO_H / 2f;
                float pulse = 0.85f + 0.15f * (float) Math.sin(t * 0.0021);
                g.setPaint(new RadialGradientPaint(new Point2D.Float(cx, lcy), 230f,
                        new float[] { 0f, 1f },
                        new Color[] { alpha(GOLD_LIGHT, 0.26f * la * pulse), alpha(GOLD_LIGHT, 0f) }));
                g.fill(new Ellipse2D.Float(cx - 230, lcy - 230, 460, 460));
                for (int i = 0; i < 6; i++) {
                    float ew = 230 - i * 24, eh = 22 - i * 3;
                    g.setColor(alpha(INK, 0.022f * la));
                    g.fill(new Ellipse2D.Float(cx - ew / 2, logoTop + LOGO_H * 0.885f - eh / 2 + 6, ew, eh));
                }
                int lh = Math.round(LOGO_H * (0.92f + 0.08f * la));
                int lw2 = Math.round(LOGO.getWidth() * (lh / (float) LOGO.getHeight()));
                Graphics2D lg = (Graphics2D) g.create();
                lg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                lg.setComposite(AlphaComposite.SrcOver.derive(la));
                lg.drawImage(LOGO, Math.round(cx - lw2 / 2f), logoTop + (LOGO_H - lh) / 2 + Math.round((1f - la) * 10f),
                        lw2, lh, null);
                lg.dispose();

                // title: letters appear one by one, then a soft light sweeps across
                final String T = "ROYAL GAMBIT";
                Map<TextAttribute, Object> m = new HashMap<>();
                m.put(TextAttribute.FAMILY, SERIF);
                m.put(TextAttribute.SIZE, 52f);
                m.put(TextAttribute.TRACKING, 0.16f);
                Font tf = new Font(m);
                java.awt.font.FontRenderContext frc = g.getFontRenderContext();
                float titleY = logoTop + LOGO_H + 62;
                double total = new java.awt.font.TextLayout(T, tf, frc).getAdvance();
                float x0 = (float) ((w - total) / 2.0);
                for (int i = 0; i < T.length(); i++) {
                    if (T.charAt(i) == ' ') continue;
                    float a = prog(t, 1700 + i * 90L, 750);
                    double off = i == 0 ? 0 : new java.awt.font.TextLayout(T.substring(0, i), tf, frc).getAdvance();
                    java.awt.font.TextLayout cl = new java.awt.font.TextLayout(String.valueOf(T.charAt(i)), tf, frc);
                    g.setColor(alpha(NAVY, a));
                    cl.draw(g, x0 + (float) off, titleY + (1f - a) * 12f);
                }
                float sp = (t - 3400) / 1300f;
                if (sp > 0f && sp < 1f) {
                    Graphics2D sg = (Graphics2D) g.create();
                    Shape outline = new java.awt.font.TextLayout(T, tf, frc)
                            .getOutline(AffineTransform.getTranslateInstance(x0, titleY));
                    sg.clip(outline);
                    float e = sp * sp * (3f - 2f * sp);
                    float sx = x0 - 140 + (float) (total + 280) * e;
                    sg.setPaint(new LinearGradientPaint(sx - 110, 0, sx + 110, 0,
                            new float[] { 0f, 0.5f, 1f },
                            new Color[] { alpha(GOLD_LIGHT, 0f), alpha(GOLD_LIGHT, 0.95f), alpha(GOLD_LIGHT, 0f) }));
                    sg.fillRect(0, (int) titleY - 70, w, 100);
                    sg.dispose();
                }

                // ornamental divider
                float da = prog(t, 2900, 1100);
                float dy = titleY + 26;
                float half = 170 * da;
                g.setStroke(new BasicStroke(1.2f));
                g.setColor(alpha(GOLD_DEEP, 0.85f * da));
                g.draw(new Line2D.Float(cx - 16 - half, dy, cx - 16, dy));
                g.draw(new Line2D.Float(cx + 16, dy, cx + 16 + half, dy));
                diamond(g, cx, dy, 5.5);

                // tagline (wide letter-spacing)
                float ga = prog(t, 3300, 1100);
                Map<TextAttribute, Object> tm = new HashMap<>();
                tm.put(TextAttribute.FAMILY, SANS);
                tm.put(TextAttribute.SIZE, 14f);
                tm.put(TextAttribute.TRACKING, 0.34f);
                centered(g, TAGLINE, new Font(tm), dy + 36 + (1f - ga) * 6f, alpha(GOLD_DEEP, ga));

                // slim progress line and skip hint
                float pa = prog(t, 900, 900);
                int bw = 200, bx = Math.round(cx - bw / 2f), by = h - 74;
                float pr = Math.min(1f, t / (float) (TOTAL_MS - FADE_OUT_MS));
                g.setColor(alpha(NAVY, 0.12f * pa));
                g.fillRect(bx, by, bw, 2);
                g.setPaint(new GradientPaint(bx, 0, alpha(GOLD_DARK, pa), bx + bw, 0, alpha(GOLD_LIGHT, pa)));
                g.fillRect(bx, by, Math.round(bw * pr), 2);
                float ha = prog(t, 2200, 1000);
                centered(g, "Click or press any key to skip", new Font(SANS, Font.PLAIN, 11), h - 44,
                        alpha(new Color(0x6A6F7A), 0.8f * ha));

                // gentle fade into the next screen
                float out = Math.max(0f, Math.min(1f, (t - (TOTAL_MS - FADE_OUT_MS)) / (float) FADE_OUT_MS));
                if (out > 0f) {
                    out = out * out * (3f - 2f * out);
                    g.setColor(alpha(BG_DARK, out));
                    g.fillRect(0, 0, w, h);
                }
            }

            void centered(Graphics2D g, String s, Font f, float cy, Color c) {
                java.awt.font.TextLayout tl = new java.awt.font.TextLayout(s, f, g.getFontRenderContext());
                g.setColor(c);
                tl.draw(g, (float) ((getWidth() - tl.getAdvance()) / 2.0), cy);
            }

            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                aa(g);
                int w = getWidth(), h = getHeight();
                long t = System.currentTimeMillis() - start;
                if (LOGO != null) { paintElegant(g, w, h, t); g.dispose(); return; }
                boolean logoMode = LOGO != null;
                boolean light = logoMode || BG_IMAGE != null;

                // background
                if (logoMode) {
                    g.setColor(LOGO_BG);
                    g.fillRect(0, 0, w, h);
                } else if (!paintCover(g, w, h)) {
                    g.setPaint(new GradientPaint(0, 0, BG_DARK, w, h, BG_LIGHT));
                    g.fillRect(0, 0, w, h);
                    // faint checkerboard band that fades in behind the pieces
                    float bandA = ramp(t, 0, 900) * 0.55f;
                    int cell = 60, rows = 2, y0 = 90;
                    int cols = w / cell + 2;
                    for (int r = 0; r < rows; r++)
                        for (int c = 0; c < cols; c++) {
                            g.setColor(alpha(((r + c) % 2 == 0) ? TILE_LIGHT : TILE_DARK, bandA));
                            g.fillRect(c * cell - (cell / 2), y0 + r * cell, cell, cell);
                        }
                }

                Color pieceCol = light ? NAVY : PIECE;
                Color titleCol = light ? NAVY : GOLD;
                Color tagCol   = light ? GOLD_DEEP : MUTED;

                if (logoMode) {
                    // logo eases in: fades up and grows slightly
                    float a = ramp(t, 200, 1000);
                    int lh = (int) (LOGO_H * (0.86f + 0.14f * a));
                    int lw2 = Math.round(LOGO.getWidth() * (lh / (float) LOGO.getHeight()));
                    Graphics2D lg = (Graphics2D) g.create();
                    lg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                    lg.setComposite(AlphaComposite.SrcOver.derive(Math.max(0f, Math.min(1f, a))));
                    lg.drawImage(LOGO, (w - lw2) / 2, 24 + (LOGO_H - lh) / 2, lw2, lh, null);
                    lg.dispose();
                } else {
                    // chess pieces rise in one after another
                    Font pf = new Font(SYMBOL, Font.PLAIN, 64);
                    g.setFont(pf);
                    int step = 84, x0 = (w - step * PIECES.length()) / 2 + 10;
                    for (int i = 0; i < PIECES.length(); i++) {
                        float a = ramp(t, 300 + i * 170L, 600);
                        float rise = (1f - a) * 26f;
                        boolean queen = i == 1;
                        g.setColor(alpha(queen ? GOLD : pieceCol, a));
                        g.drawString(String.valueOf(PIECES.charAt(i)), x0 + i * step, 175 + rise);
                    }
                }

                // vertical layout (title block sits lower when the larger logo is shown)
                int titleY = logoMode ? 342 : 300, ruleY = logoMode ? 362 : 322, tagY = logoMode ? 396 : 362;

                // title
                float ta = ramp(t, 1300, 900);
                Map<TextAttribute, Object> m = new HashMap<>();
                m.put(TextAttribute.FAMILY, SERIF);
                m.put(TextAttribute.SIZE, logoMode ? 54f : 72f);
                m.put(TextAttribute.TRACKING, 0.14f - 0.06f * ta);     // letters glide together
                centered(g, "ROYAL GAMBIT", new Font(m), titleY + (1f - ta) * 14f, alpha(titleCol, ta));

                // gold rule that grows from the centre
                float la = ramp(t, 2000, 700);
                int lw = (int) (360 * la);
                g.setColor(alpha(logoMode ? GOLD_DEEP : GOLD, la));
                g.fillRect((w - lw) / 2, ruleY, lw, 2);

                // tagline
                float ga = ramp(t, 2300, 800);
                centered(g, TAGLINE, taglineFont(15), tagY, alpha(tagCol, ga));

                // progress bar
                int bw = 280, bx = (w - bw) / 2, by = h - 84;
                float prog = Math.min(1f, t / (float) (TOTAL_MS - 400));
                g.setColor(alpha(light ? NAVY : TILE_LIGHT, 0.45f));
                g.fillRoundRect(bx, by, bw, 4, 4, 4);
                g.setPaint(new GradientPaint(bx, 0, GOLD_DARK, bx + bw, 0, GOLD_LIGHT));
                g.fillRoundRect(bx, by, (int) (bw * prog), 4, 4, 4);

                // skip hint
                float ha = ramp(t, 1500, 800);
                centered(g, "Click or press any key to skip", new Font(SANS, Font.PLAIN, 12), h - 40,
                        alpha(light ? new Color(0x5A5F6B) : MUTED, ha));

                // fade out to the dark background at the very end
                float lin = Math.max(0f, Math.min(1f, (t - (TOTAL_MS - 450)) / 450f));
                if (lin > 0f) {
                    g.setColor(alpha(BG_DARK, lin));
                    g.fillRect(0, 0, w, h);
                }
                g.dispose();
            }
        }
    }

    // ---------- Stay signed in until Log Out ----------
    static final String SESSION_KEY = "sessionUser";
    static Preferences sessionPrefs() { return Preferences.userNodeForPackage(RoyalGambit.class); }
    static void flushPrefs(Preferences p) { try { p.flush(); } catch (Exception ignored) { } }
    /** Forgets the signed-in user (called on Log Out). */
    static void clearSession() {
        Preferences p = sessionPrefs();
        p.remove(SESSION_KEY);
        flushPrefs(p);
    }

    /** Startup: go straight to the main menu if someone is still signed in, otherwise show Create Account. */
    static void startApp() {
        String user = sessionPrefs().get(SESSION_KEY, "");
        if (!user.isEmpty()) launchPage("open", user);
        else showRegister();
    }

    /** Shows the login screen (used after Log Out). */
    static void showLogin() {
        clearSession();                                 // logged out -> next run shows registration/login again
        SwingUtilities.invokeLater(() -> {
            App app = new App();
            app.form.setMode(false);                    // open on "Welcome Back"
            app.setVisible(true);
            app.form.pass.field.requestFocusInWindow();
        });
    }

    /** Opens the Create Account screen (shown at startup). */
    static void showRegister() {
        App app = new App();
        app.setVisible(true);
        app.form.user.field.requestFocusInWindow(); // gold focus ring on Username, like the reference 
    }

    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        // Intro opening first, then straight to the Create Account screen
        SwingUtilities.invokeLater(() -> Intro.show(RoyalGambit::startApp));
    }
}