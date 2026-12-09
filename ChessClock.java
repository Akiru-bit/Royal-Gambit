import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.util.function.Consumer;

/**
 * ROYAL GAMBIT - chess clock with turn switching.
 *
 * Two clocks, one for each side. Only one clock runs at a time:
 * switchTurn() stops the clock of the side that just moved (adding the increment to it)
 * and starts the opponent's clock.
 *
 * Put this file in the same folder as Page.java / RoyalGambit.java (it reuses their colors and fonts).
 *
 * Usage in your game screen:
 *
 *     ChessClock clock = new ChessClock(10, 5, "You", "Bot");     // 10 minutes + 5 seconds per move
 *     clock.setOnTimeout(side -> { ... });                         // side = ChessClock.WHITE or BLACK ran out of time
 *     sidePanel.add(clock, BorderLayout.CENTER);
 *     clock.start(ChessClock.WHITE);                               // White's clock starts running
 *     ...
 *     clock.switchTurn();                                          // call after every legal move
 *     ...
 *     clock.stop();                                                // checkmate, draw, resign
 *
 * Try it on its own:  javac RoyalGambit.java Lang.java Page.java ChessClock.java && java ChessClock
 */
public class ChessClock extends JPanel {

    public static final int WHITE = 0, BLACK = 1;

    private static final long LOW_MS = 10_000;          // below this the active clock turns red and shows tenths
    private static final Color RED_TOP = new Color(0xD2483C), RED_BOT = new Color(0xA8281F);

    private final long[] remaining = new long[2];       // milliseconds left for White / Black
    private final long incrementMs;
    private final String[] names;
    private final Face[] faces = new Face[2];
    private final javax.swing.Timer timer;

    private int active = -1;                            // side whose turn it is (-1 = game not started / stopped)
    private boolean running = false;                    // true while the active clock is counting down
    private boolean flagged = false;                    // true after someone ran out of time
    private long lastTick;                              // System.nanoTime() of the last update
    private Consumer<Integer> onTimeout;
    private Runnable onTick;                            // called about 10 times a second while a clock runs

    /** minutes = time for each side, incrementSeconds = bonus added after each move (0 for none). */
    public ChessClock(int minutes, int incrementSeconds, String whiteName, String blackName) {
        super(new GridLayout(2, 1, 0, 8));
        setOpaque(false);
        remaining[WHITE] = remaining[BLACK] = minutes * 60_000L;
        incrementMs = incrementSeconds * 1000L;
        names = new String[] { whiteName, blackName };

        faces[BLACK] = new Face(BLACK);                 // Black on top, White at the bottom, like the board
        faces[WHITE] = new Face(WHITE);
        add(faces[BLACK]);
        add(faces[WHITE]);
        setPreferredSize(new Dimension(220, 210));

        timer = new javax.swing.Timer(100, e -> { update(); repaint(); if (onTick != null) onTick.run(); });
        timer.setCoalesce(true);
    }

    // =====================================================================
    //  Clock control
    // =====================================================================
    /** Starts the game: the given side's clock begins to run. */
    public void start(int firstSide) {
        if (flagged) return;
        active = firstSide;
        running = true;
        lastTick = System.nanoTime();
        timer.start();
        repaint();
    }

    /** TURN SWITCHING: stops the clock of the side that just moved and starts the opponent's clock. */
    public void switchTurn() {
        if (active < 0 || flagged) return;              // game not started or already over
        update();                                       // book the time used so far on the current clock (no-op while paused)
        if (flagged) return;                            // that clock just hit zero
        remaining[active] += incrementMs;               // increment goes to the side that just moved
        active = 1 - active;                            // opponent's clock starts now (stays frozen if paused)
        lastTick = System.nanoTime();
        repaint();
    }

    /** Freezes both clocks (for a pause menu, promotion choice, etc.). */
    public void pause() {
        if (!running) return;
        update();
        running = false;
        timer.stop();
        repaint();
    }

    /** Continues after pause(). */
    public void resume() {
        if (running || flagged || active < 0) return;
        running = true;
        lastTick = System.nanoTime();
        timer.start();
        repaint();
    }

    /** Stops both clocks for good (checkmate, draw, resignation). */
    public void stop() {
        pause();
        active = -1;
        repaint();
    }

    /** Sets both clocks back to the starting time. */
    public void reset(int minutes) {
        timer.stop();
        running = false;
        flagged = false;
        active = -1;
        remaining[WHITE] = remaining[BLACK] = minutes * 60_000L;
        repaint();
    }

    /** Called once, with WHITE or BLACK, when that side's time runs out. */
    public void setOnTimeout(Consumer<Integer> onTimeout) { this.onTimeout = onTimeout; }

    /** Called about 10 times a second while a clock runs (use it to repaint your own display). */
    public void setOnTick(Runnable onTick) { this.onTick = onTick; }

    public long remainingMillis(int side) { return remaining[side]; }
    public int activeSide() { return active; }
    public boolean isRunning() { return running; }
    public boolean isFlagged() { return flagged; }

    /** Takes the time that passed since the last update off the active clock. */
    private void update() {
        if (!running) return;
        long now = System.nanoTime();
        remaining[active] -= (now - lastTick) / 1_000_000L;
        lastTick = now;
        if (remaining[active] <= 0) {
            remaining[active] = 0;
            flagged = true;
            running = false;
            timer.stop();
            repaint();
            if (onTimeout != null) onTimeout.accept(active);
        }
    }

    /** m:ss, h:mm:ss, or 0:ss.t under 10 seconds. */
    public static String format(long ms) {
        if (ms < LOW_MS) {                              // under 10 seconds: show tenths
            return String.format("0:%02d.%d", ms / 1000, (ms % 1000) / 100);
        }
        long total = (ms + 999) / 1000;                 // round up so it never shows 0:00 while time is left
        long h = total / 3600, m = (total % 3600) / 60, s = total % 60;
        return h > 0 ? String.format("%d:%02d:%02d", h, m, s) : String.format("%d:%02d", m, s);
    }

    // =====================================================================
    //  One clock face
    // =====================================================================
    private class Face extends JComponent {
        final int side;
        Face(int side) { this.side = side; setPreferredSize(new Dimension(220, 100)); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), h = getHeight(), m = 6;
            long ms = remaining[side];
            boolean turn = active == side;
            boolean out = flagged && ms == 0 && turn;
            boolean low = turn && !out && ms < LOW_MS;
            RoundRectangle2D.Float rr = new RoundRectangle2D.Float(m, m, w - 2 * m, h - 2 * m - 1, 22, 22);

            Color textColor, subColor;
            if (out) {
                g.setPaint(new GradientPaint(0, rr.y, new Color(0x8C2A24), 0, rr.y + rr.height, new Color(0x5C1612)));
                textColor = Color.WHITE; subColor = new Color(0xF3C9C5);
            } else if (low) {
                Page.softGlow(g, rr, 6, 16, RED_TOP, 0);
                g.setPaint(new GradientPaint(0, rr.y, RED_TOP, 0, rr.y + rr.height, RED_BOT));
                textColor = Color.WHITE; subColor = new Color(0xFFE3E0);
            } else if (turn) {
                Page.softGlow(g, rr, 6, 15, Page.GOLD_LIGHT, 0);
                g.setPaint(new GradientPaint(0, rr.y, Page.mix(Page.GOLD_LIGHT, Color.WHITE, 0.25f), 0, rr.y + rr.height, Page.GOLD));
                textColor = Page.DARK_GOLD_TEXT; subColor = new Color(0x4A3710);
            } else {
                g.setPaint(new GradientPaint(0, rr.y, new Color(0x22306F), 0, rr.y + rr.height, new Color(0x111B48)));
                textColor = Page.PANEL_TEXT; subColor = Page.alpha(Page.PANEL_TEXT, 190);
            }
            g.fill(rr);

            Shape old = g.getClip();                                    // glossy sheen on the upper half
            g.clip(rr);
            g.setPaint(new GradientPaint(0, rr.y, new Color(255, 255, 255, turn ? 90 : 26),
                    0, rr.y + rr.height * 0.55f, new Color(255, 255, 255, 0)));
            g.fillRect(m, (int) rr.y, w, (int) (rr.height * 0.6f));
            g.setClip(old);

            g.setColor(turn ? Page.alpha(Color.WHITE, 200) : Page.alpha(Page.GOLD, 120));
            g.setStroke(new BasicStroke(turn ? 2f : 1.3f));
            g.draw(rr);

            // piece-colour dot + player name
            int dot = 14, dx = m + 16, dy = m + 14;
            g.setColor(side == WHITE ? new Color(0xFFF8E6) : new Color(0x1E1913));
            g.fill(new Ellipse2D.Double(dx, dy, dot, dot));
            g.setColor(side == WHITE ? new Color(0x2A2118) : new Color(0xE6D7AE));
            g.setStroke(new BasicStroke(1.4f));
            g.draw(new Ellipse2D.Double(dx, dy, dot, dot));
            g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 13));
            FontMetrics nf = g.getFontMetrics();
            String nm = names[side] == null ? "" : names[side];
            int maxName = w - dx - dot - 10 - 90;
            while (nm.length() > 1 && nf.stringWidth(nm) > maxName) nm = nm.substring(0, nm.length() - 1);
            g.setColor(subColor);
            g.drawString(nm, dx + dot + 8, dy + (dot - nf.getHeight()) / 2 + nf.getAscent());

            // status (top right)
            String status = out ? "TIME'S UP" : (turn && !running) ? "PAUSED" : turn ? "TO MOVE" : "";
            if (!status.isEmpty()) {
                g.setFont(Lang.font(RoyalGambit.SANS, Font.BOLD, 11));
                FontMetrics sf = g.getFontMetrics();
                g.setColor(subColor);
                g.drawString(status, w - m - 14 - sf.stringWidth(status), dy + (dot - sf.getHeight()) / 2 + sf.getAscent());
            }

            // time
            String t = format(ms);
            Font tf = new Font(Font.MONOSPACED, Font.BOLD, 38);
            g.setFont(tf);
            FontMetrics fm = g.getFontMetrics();
            while (fm.stringWidth(t) > w - 2 * m - 28 && tf.getSize() > 14) {
                tf = tf.deriveFont(tf.getSize2D() - 2f);
                g.setFont(tf);
                fm = g.getFontMetrics();
            }
            g.setColor(textColor);
            g.drawString(t, (w - fm.stringWidth(t)) / 2, h - m - 14 - fm.getDescent() + 2);
            g.dispose();
        }
    }

    // =====================================================================
    //  Demo: java ChessClock
    // =====================================================================
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame f = new JFrame("Chess clock demo");
            f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            JPanel root = new JPanel(new BorderLayout(0, 12));
            root.setBackground(Page.BG_DARK);
            root.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

            ChessClock clock = new ChessClock(1, 2, "White", "Black");
            clock.setOnTimeout(side -> JOptionPane.showMessageDialog(f,
                    (side == WHITE ? "White" : "Black") + " ran out of time."));
            root.add(clock, BorderLayout.CENTER);

            JButton start = new JButton("Start (White)");
            JButton sw = new JButton("Switch turn");
            JButton pause = new JButton("Pause / Resume");
            start.addActionListener(e -> clock.start(WHITE));
            sw.addActionListener(e -> clock.switchTurn());
            pause.addActionListener(e -> { if (clock.isRunning()) clock.pause(); else clock.resume(); });
            JPanel btns = new JPanel(new GridLayout(1, 3, 8, 0));
            btns.setOpaque(false);
            btns.add(start); btns.add(sw); btns.add(pause);
            root.add(btns, BorderLayout.SOUTH);

            f.setContentPane(root);
            f.pack();
            f.setLocationRelativeTo(null);
            f.setVisible(true);
        });
    }
}