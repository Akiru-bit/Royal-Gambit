import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * ROYAL GAMBIT - playable board for the CHESS PUZZLE stages.
 * Keep this file next to RoyalGambit.java and Page.java.
 *
 *   javac RoyalGambit.java Page.java PuzzleBoard.java GameBoard.java && java Page
 *
 * How it works:
 *   - Page.onStartPuzzle(parent, stage) calls PuzzleBoard.open(parent, stage).
 *   - Click a White piece, then click a highlighted square to move it.
 *   - Checkmate puzzles accept ANY move that really forces mate in the required number of moves
 *     (the engine checks it), and the Black bot answers with a legal defence.
 *   - Tactic puzzles (fork, pin, skewer, promotion) follow a scripted solution line.
 *   - Stars: 3 = no mistakes and no hints, 2 = up to 2 mistakes/hints combined, 1 = more than that.
 *   - Solving a stage calls Page.completePuzzle(stage, stars), which unlocks the next stage.
 */
public class PuzzleBoard {

    // =====================================================================
    //  Puzzle data (all positions have White to move, White plays up the board)
    // =====================================================================
    static class Puzzle {
        final String fen;
        final int mateIn;        // > 0: "checkmate in N" puzzle, solved by search. 0: scripted line.
        final String[] line;     // scripted line: White, Black, White, ... (e.g. "d5c7")
        Puzzle(String fen, int mateIn, String... line) { this.fen = fen; this.mateIn = mateIn; this.line = line; }
    }

    static final Puzzle[] PUZZLES = {
        // 1 The First Strike: Scholar's mate, Qxf7#
        new Puzzle("r1bqkb1r/pppp1ppp/2n2n2/4p2Q/2B1P3/8/PPPP1PPP/RNB1K1NR w KQkq - 4 4", 1),
        // 2 Back-Rank Blunder: Rd8#
        new Puzzle("6k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1", 1),
        // 3 Knight's Fork: Nc7+ forks king and queen, then Nxa8
        new Puzzle("q3k3/8/8/3N4/5B2/8/8/4K3 w - - 0 1", 0, "d5c7", "e8d8", "c7a8"),
        // 4 Pinned Down: d5 attacks the pinned knight, dxe6 wins it
        new Puzzle("4k3/8/4n3/8/3P4/8/8/4R1K1 w - - 0 1", 0, "d4d5", "e8f8", "d5e6"),
        // 5 Skewer: Rh4+ drives the king off the rank, Rxa4 wins the rook
        new Puzzle("8/8/8/8/r3k3/8/8/6KR w - - 0 1", 0, "h1h4", "e4d5", "h4a4"),
        // 6 Double Trouble: ladder mate in 2
        new Puzzle("6k1/8/8/8/8/8/R7/1R4K1 w - - 0 1", 2),
        // 7 Deflection: Rd8+! drags the rook away from the back rank, then Qxd8#
        new Puzzle("2r3k1/5ppp/1Q6/8/8/8/5PPP/3R2K1 w - - 0 1", 2),
        // 8 Sacrifice for Glory: Qg8+! Rxg8 Nf7# (smothered mate)
        new Puzzle("5r1k/6pp/7N/8/8/1Q6/8/6K1 w - - 0 1", 2),
        // 9 Endgame Master: bxa8=Q captures the rook and promotes
        new Puzzle("r6k/1P6/8/8/8/8/8/K7 w - - 0 1", 0, "b7a8"),
        // 10 Royal Finale: mate in 3
        new Puzzle("8/5k2/8/8/8/8/K1R1Q3/8 w - - 0 1", 3),
    };

    /** Entry point used by Page.onStartPuzzle. */
    public static void open(Component parent, int stage) {
        new Game(parent, stage).show();
    }

    // =====================================================================
    //  Tiny chess engine: legal moves, check, checkmate (no castling / en passant needed here,
    //  en passant is supported; promotion is always to a queen)
    // =====================================================================
    static class Chess {
        final char[] b = new char[64];     // index = row*8+col, row 0 = rank 8; uppercase = White
        boolean white = true;
        int ep = -1;

        static final int[][] KN = { {1,2},{2,1},{-1,2},{-2,1},{1,-2},{2,-1},{-1,-2},{-2,-1} };
        static final int[][] KG = { {1,0},{-1,0},{0,1},{0,-1},{1,1},{1,-1},{-1,1},{-1,-1} };
        static final int[][] ST = { {1,0},{-1,0},{0,1},{0,-1} };
        static final int[][] DI = { {1,1},{1,-1},{-1,1},{-1,-1} };

        static boolean in(int r, int c) { return r >= 0 && r < 8 && c >= 0 && c < 8; }
        static boolean isWhite(char p) { return Character.isUpperCase(p); }
        static String name(int sq) { return "" + (char) ('a' + sq % 8) + (8 - sq / 8); }

        static Chess fromFen(String fen) {
            Chess c = new Chess();
            String[] parts = fen.split(" ");
            int sq = 0;
            for (char ch : parts[0].toCharArray()) {
                if (ch == '/') continue;
                if (Character.isDigit(ch)) for (int i = 0; i < ch - '0'; i++) c.b[sq++] = '.';
                else c.b[sq++] = ch;
            }
            c.white = parts.length < 2 || parts[1].equals("w");
            return c;
        }

        Chess copy() {
            Chess c = new Chess();
            System.arraycopy(b, 0, c.b, 0, 64);
            c.white = white; c.ep = ep;
            return c;
        }

        int kingSq(boolean w) {
            char k = w ? 'K' : 'k';
            for (int i = 0; i < 64; i++) if (b[i] == k) return i;
            return -1;
        }

        boolean attacked(int sq, boolean byWhite) {
            int r = sq / 8, c = sq % 8;
            int pr = byWhite ? r + 1 : r - 1;
            char pawn = byWhite ? 'P' : 'p';
            for (int dc = -1; dc <= 1; dc += 2)
                if (in(pr, c + dc) && b[pr * 8 + c + dc] == pawn) return true;
            char kn = byWhite ? 'N' : 'n', ki = byWhite ? 'K' : 'k';
            for (int[] d : KN) if (in(r + d[0], c + d[1]) && b[(r + d[0]) * 8 + c + d[1]] == kn) return true;
            for (int[] d : KG) if (in(r + d[0], c + d[1]) && b[(r + d[0]) * 8 + c + d[1]] == ki) return true;
            char rk = byWhite ? 'R' : 'r', bi = byWhite ? 'B' : 'b', qu = byWhite ? 'Q' : 'q';
            for (int pass = 0; pass < 2; pass++) {
                int[][] dirs = pass == 0 ? ST : DI;
                char slider = pass == 0 ? rk : bi;
                for (int[] d : dirs) {
                    int rr = r + d[0], cc = c + d[1];
                    while (in(rr, cc)) {
                        char p = b[rr * 8 + cc];
                        if (p != '.') { if (p == slider || p == qu) return true; break; }
                        rr += d[0]; cc += d[1];
                    }
                }
            }
            return false;
        }

        boolean inCheck(boolean w) {
            int k = kingSq(w);
            return k >= 0 && attacked(k, !w);
        }

        List<int[]> pseudo() {
            List<int[]> out = new ArrayList<>();
            for (int s = 0; s < 64; s++) {
                char p = b[s];
                if (p == '.' || isWhite(p) != white) continue;
                int r = s / 8, c = s % 8;
                char t = Character.toUpperCase(p);
                if (t == 'P') {
                    int dir = white ? -1 : 1, start = white ? 6 : 1, r1 = r + dir;
                    if (in(r1, c) && b[r1 * 8 + c] == '.') {
                        out.add(new int[] { s, r1 * 8 + c });
                        int r2 = r + 2 * dir;
                        if (r == start && b[r2 * 8 + c] == '.') out.add(new int[] { s, r2 * 8 + c });
                    }
                    for (int dc = -1; dc <= 1; dc += 2) {
                        int cc = c + dc;
                        if (!in(r1, cc)) continue;
                        int to = r1 * 8 + cc;
                        if ((b[to] != '.' && isWhite(b[to]) != white) || to == ep) out.add(new int[] { s, to });
                    }
                } else if (t == 'N' || t == 'K') {
                    for (int[] d : t == 'N' ? KN : KG) {
                        int rr = r + d[0], cc = c + d[1];
                        if (in(rr, cc) && (b[rr * 8 + cc] == '.' || isWhite(b[rr * 8 + cc]) != white))
                            out.add(new int[] { s, rr * 8 + cc });
                    }
                } else {
                    for (int pass = 0; pass < 2; pass++) {
                        if (pass == 0 && t == 'B') continue;
                        if (pass == 1 && t == 'R') continue;
                        for (int[] d : pass == 0 ? ST : DI) {
                            int rr = r + d[0], cc = c + d[1];
                            while (in(rr, cc)) {
                                char q = b[rr * 8 + cc];
                                if (q == '.') out.add(new int[] { s, rr * 8 + cc });
                                else { if (isWhite(q) != white) out.add(new int[] { s, rr * 8 + cc }); break; }
                                rr += d[0]; cc += d[1];
                            }
                        }
                    }
                }
            }
            return out;
        }

        List<int[]> legal() {
            List<int[]> out = new ArrayList<>();
            for (int[] m : pseudo()) {
                Chess q = copy();
                q.make(m);
                if (!q.inCheck(!q.white)) out.add(m);
            }
            return out;
        }

        void make(int[] m) {
            char p = b[m[0]];
            char t = Character.toUpperCase(p);
            int fr = m[0] / 8, fc = m[0] % 8, tr = m[1] / 8, tc = m[1] % 8;
            if (t == 'P' && m[1] == ep && fc != tc && b[m[1]] == '.') b[fr * 8 + tc] = '.';   // en passant
            int newEp = (t == 'P' && Math.abs(tr - fr) == 2) ? ((fr + tr) / 2) * 8 + fc : -1;
            b[m[1]] = p;
            b[m[0]] = '.';
            if (t == 'P' && (tr == 0 || tr == 7)) b[m[1]] = white ? 'Q' : 'q';                  // promotion
            ep = newEp;
            white = !white;
        }

        boolean isMate() { return inCheck(white) && legal().isEmpty(); }
    }

    // ----- forced-mate search -----
    /** Attacker to move in p: can he force mate within n of his own moves? */
    static boolean matesIn(Chess p, int n) {
        if (n < 1) return false;
        for (int[] m : p.legal()) {
            Chess q = p.copy();
            q.make(m);
            if (defenderLoses(q, n - 1)) return true;
        }
        return false;
    }
    /** Defender to move in q: is he mated now, or does every reply allow mate within k attacker moves? */
    static boolean defenderLoses(Chess q, int k) {
        List<int[]> replies = q.legal();
        if (replies.isEmpty()) return q.inCheck(q.white);
        if (k < 1) return false;
        for (int[] r : replies) {
            Chess z = q.copy();
            z.make(r);
            if (!matesIn(z, k)) return false;
        }
        return true;
    }

    static int sq(String s) { return (8 - (s.charAt(1) - '0')) * 8 + (s.charAt(0) - 'a'); }
    static int[] parse(String uci) { return new int[] { sq(uci.substring(0, 2)), sq(uci.substring(2, 4)) }; }

    static String notate(Chess before, int[] m) {
        char t = Character.toUpperCase(before.b[m[0]]);
        boolean cap = before.b[m[1]] != '.' || (t == 'P' && m[1] == before.ep && m[0] % 8 != m[1] % 8);
        Chess after = before.copy();
        after.make(m);
        String s = (t == 'P' ? "" : "" + t) + Chess.name(m[0]) + (cap ? "x" : "-") + Chess.name(m[1]);
        if (t == 'P' && (m[1] / 8 == 0 || m[1] / 8 == 7)) s += "=Q";
        if (after.inCheck(after.white)) s += after.legal().isEmpty() ? "#" : "+";
        return s;
    }

    // =====================================================================
    //  The puzzle window
    // =====================================================================
    static final Color OKC = new Color(0x7FCB8F), ERRC = new Color(0xE5736A), HINTC = new Color(0x6FA8DC);

    // ----- small painting helpers -----
    static Color al(Color c, int a) { return new Color(c.getRed(), c.getGreen(), c.getBlue(), a); }

    static Font sans(int style, float size, float tracking) {
        Font f = new Font(RoyalGambit.SANS, style, 12).deriveFont(size);
        if (tracking != 0) {
            Map<TextAttribute, Object> m = new HashMap<>();
            m.put(TextAttribute.TRACKING, tracking);
            f = f.deriveFont(m);
        }
        return f;
    }

    static Font serif(int style, float size) { return new Font(RoyalGambit.SERIF, style, 12).deriveFont(size); }

    static float adv(Graphics2D g, String s, Font f) {
        return s.isEmpty() ? 0f : new TextLayout(s, f, g.getFontRenderContext()).getAdvance();
    }

    static void str(Graphics2D g, String s, float x, float y, Font f, Color c) {
        if (s.isEmpty()) return;
        g.setColor(c);
        new TextLayout(s, f, g.getFontRenderContext()).draw(g, x, y);
    }

    static void strC(Graphics2D g, String s, float cx, float y, Font f, Color c) {
        str(g, s, cx - adv(g, s, f) / 2f, y, f, c);
    }

    // =====================================================================
    //  Button used on the puzzle screen (outline or solid gold, with a small vector icon)
    // =====================================================================
    static class Btn extends JButton {
        static final int OUTLINE = 0, PRIMARY = 1;
        static final int NONE = 0, BULB = 1, RETRY = 2, ARROW = 3;
        final int kind, icon;
        boolean hover;

        Btn(String text, int kind, int icon, int w, int h, Runnable r) {
            super(text);
            this.kind = kind;
            this.icon = icon;
            setContentAreaFilled(false); setFocusPainted(false); setBorderPainted(false); setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFont(new Font(RoyalGambit.SANS, Font.BOLD, 13));
            Dimension d = new Dimension(w, h);
            setPreferredSize(d); setMinimumSize(d); setMaximumSize(d);
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
            addActionListener(e -> r.run());
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), h = getHeight();
            if (!isEnabled()) g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.38f));
            boolean hot = (hover || getModel().isPressed()) && isEnabled();
            RoundRectangle2D.Float s = new RoundRectangle2D.Float(1, 1, w - 2, h - 2, h * 0.5f, h * 0.5f);
            Color text;
            if (kind == PRIMARY) {
                g.setPaint(new GradientPaint(0, 0, hot ? Page.GOLD_LIGHT : Page.GOLD.brighter(),
                        0, h, hot ? Page.GOLD : Page.GOLD.darker()));
                g.fill(s);
                g.setColor(al(Color.WHITE, 90));
                g.setStroke(new BasicStroke(1f));
                g.draw(new RoundRectangle2D.Float(2, 2, w - 4, h / 2f, h * 0.45f, h * 0.45f));
                g.setColor(Page.GOLD.darker());
                g.setStroke(new BasicStroke(1.4f));
                g.draw(s);
                text = Page.BG_DARK;
            } else {
                g.setColor(new Color(8, 14, 34, 150));
                g.fill(s);
                if (hot) { g.setColor(al(Page.GOLD, getModel().isPressed() ? 70 : 45)); g.fill(s); }
                g.setColor(hot ? Page.GOLD_LIGHT : Page.GOLD);
                g.setStroke(new BasicStroke(1.6f));
                g.draw(s);
                text = hot ? Page.GOLD_LIGHT : Page.CREAM;
            }
            Font f = getFont();
            g.setFont(f);
            FontMetrics fm = g.getFontMetrics();
            String t = getText();
            float is = icon == NONE ? 0 : f.getSize2D() * 1.15f, gap = icon == NONE ? 0 : 8;
            float total = is + gap + fm.stringWidth(t);
            float x = (w - total) / 2f;
            float base = (h - fm.getHeight()) / 2f + fm.getAscent();
            boolean iconLeft = icon != ARROW;
            if (iconLeft) { drawIcon(g, x, (h - is) / 2f, is, text); x += is + gap; }
            g.setColor(text);
            g.drawString(t, x, base);
            if (!iconLeft) drawIcon(g, x + fm.stringWidth(t) + gap, (h - is) / 2f, is, text);
            g.dispose();
        }

        void drawIcon(Graphics2D g, float x, float y, float s, Color c) {
            if (icon == NONE) return;
            g.setColor(c);
            g.setStroke(new BasicStroke(Math.max(1.5f, s / 9f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            if (icon == BULB) {
                g.draw(new Ellipse2D.Float(x + s * 0.18f, y + s * 0.04f, s * 0.64f, s * 0.64f));
                g.draw(new Line2D.Float(x + s * 0.36f, y + s * 0.82f, x + s * 0.64f, y + s * 0.82f));
                g.draw(new Line2D.Float(x + s * 0.42f, y + s * 0.95f, x + s * 0.58f, y + s * 0.95f));
            } else if (icon == RETRY) {
                float cx = x + s / 2f, cy = y + s / 2f, r = s * 0.36f;
                g.draw(new Arc2D.Float(cx - r, cy - r, 2 * r, 2 * r, 60, 270, Arc2D.OPEN));
                double a = Math.toRadians(330);
                float px = cx + (float) (r * Math.cos(a)), py = cy - (float) (r * Math.sin(a));
                float tx = (float) -Math.sin(a), ty = (float) -Math.cos(a);   // direction of travel
                float nx = -ty, ny = tx;
                Path2D.Float head = new Path2D.Float();
                head.moveTo(px + tx * s * 0.20f, py + ty * s * 0.20f);
                head.lineTo(px - tx * s * 0.04f + nx * s * 0.17f, py - ty * s * 0.04f + ny * s * 0.17f);
                head.lineTo(px - tx * s * 0.04f - nx * s * 0.17f, py - ty * s * 0.04f - ny * s * 0.17f);
                head.closePath();
                g.fill(head);
            } else if (icon == ARROW) {
                g.draw(new Line2D.Float(x + s * 0.08f, y + s * 0.5f, x + s * 0.88f, y + s * 0.5f));
                Path2D.Float head = new Path2D.Float();
                head.moveTo(x + s * 0.56f, y + s * 0.2f);
                head.lineTo(x + s * 0.90f, y + s * 0.5f);
                head.lineTo(x + s * 0.56f, y + s * 0.8f);
                g.draw(head);
            }
        }
    }

    static class Game {
        final Component parent;
        final int stage;
        final Puzzle pz;
        final Page.Stage info;

        Chess pos;
        int idx, mistakes, hints, hintLevel;
        boolean busy, solved;
        final List<String> log = new ArrayList<>();
        javax.swing.Timer timer;
        JDialog dlg;

        String statusText = " ";
        Color statusColor = Page.CREAM;
        String ratingText = "RATING IF SOLVED NOW";

        final Board board = new Board();
        final Banner banner = new Banner();
        final SideCard card = new SideCard();
        Btn hintBtn, retryBtn, nextBtn;

        Game(Component parent, int stage) {
            this.parent = parent;
            this.stage = stage;
            this.pz = PUZZLES[stage];
            this.info = Page.STAGES[stage];
            this.pos = Chess.fromFen(pz.fen);
        }

        void show() {
            dlg = Page.dialog(parent, "Chess Puzzle", 1000, 740);
            // Minimize + Maximize only: no Close (X) in the title bar. Leave with the CLOSE button.
            Page.installTitleBar(dlg.getRootPane(), dlg, "Chess Puzzle", true, true, false);
            build((JPanel) dlg.getContentPane());
            dlg.addWindowListener(new WindowAdapter() {
                @Override public void windowClosed(WindowEvent e) { if (timer != null) timer.stop(); }
            });
            dlg.setVisible(true);
        }

        void build(JPanel p) {
            // ----- banner -----
            JPanel top = new JPanel(new BorderLayout());
            top.setOpaque(false);
            top.setBorder(new EmptyBorder(0, 0, 14, 0));
            top.add(banner, BorderLayout.CENTER);
            p.add(top, BorderLayout.NORTH);

            // ----- board + side card -----
            JPanel boardWrap = new JPanel(new BorderLayout());   // the board scales to the space available
            boardWrap.setOpaque(false);
            boardWrap.add(board, BorderLayout.CENTER);

            JPanel center = new JPanel(new BorderLayout(18, 0));
            center.setOpaque(false);
            center.add(boardWrap, BorderLayout.CENTER);
            center.add(card, BorderLayout.EAST);
            p.add(center, BorderLayout.CENTER);

            // ----- buttons -----
            hintBtn = new Btn("HINT", Btn.OUTLINE, Btn.BULB, 124, 40, this::hint);
            retryBtn = new Btn("RETRY", Btn.OUTLINE, Btn.RETRY, 124, 40, this::retry);
            nextBtn = new Btn("NEXT STAGE", Btn.PRIMARY, Btn.ARROW, 180, 40, this::nextStage);
            nextBtn.setVisible(false);
            Btn close = new Btn("CLOSE", Btn.OUTLINE, Btn.NONE, 124, 40, () -> { if (dlg != null) dlg.dispose(); });

            JPanel south = new JPanel(new BorderLayout());
            south.setOpaque(false);
            south.setBorder(new EmptyBorder(14, 0, 0, 0));
            JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
            left.setOpaque(false);
            left.add(hintBtn);
            left.add(retryBtn);
            JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
            right.setOpaque(false);
            right.add(nextBtn);
            right.add(close);
            south.add(left, BorderLayout.WEST);
            south.add(right, BorderLayout.EAST);
            p.add(south, BorderLayout.SOUTH);

            setStatus("Your move. Click a piece, then a highlighted square.", Page.CREAM);
            refresh();
        }

        // ----- state helpers -----
        int preview() {
            int penalty = mistakes + hints;
            return penalty == 0 ? 3 : penalty <= 2 ? 2 : 1;
        }

        void setStatus(String t, Color c) {
            statusText = t;
            statusColor = c;
            card.repaint();
        }

        void refresh() {
            banner.repaint();
            card.repaint();
            board.repaint();
        }

        // ----- interaction -----
        void onClick(int s) {
            if (busy || solved) return;
            char p = pos.b[s];
            if (board.sel >= 0 && board.targets.contains(s)) { attempt(board.sel, s); return; }
            if (p != '.' && Chess.isWhite(p) == pos.white) board.select(s);
            else board.select(-1);
        }

        void attempt(int from, int to) {
            int[] m = { from, to };
            Chess q = pos.copy();
            q.make(m);
            boolean ok;
            if (pz.mateIn == 0) {
                int[] e = parse(pz.line[idx * 2]);
                ok = e[0] == from && e[1] == to;
            } else {
                ok = defenderLoses(q, pz.mateIn - idx - 1);
            }
            board.select(-1);
            if (!ok) {
                mistakes++;
                board.flashWrong(from, to);
                setStatus("Not quite - that move does not solve it. Try again!", ERRC);
                refresh();
                return;
            }
            log.add(notate(pos, m));
            board.fx(from, to);
            board.lastFrom = from; board.lastTo = to;
            board.hintFrom = board.hintTo = -1;
            pos = q;
            int i = idx;
            idx++;
            hintLevel = 0;
            boolean done = pz.mateIn == 0 ? (2 * i + 1 >= pz.line.length) : q.isMate();
            if (done) { finish(); return; }
            busy = true;
            setStatus("Good move! Black replies...", OKC);
            refresh();
            timer = new javax.swing.Timer(650, e -> opponentReply());
            timer.setRepeats(false);
            timer.start();
        }

        void opponentReply() {
            int[] r;
            if (pz.mateIn == 0) {
                r = parse(pz.line[2 * (idx - 1) + 1]);
            } else {
                r = chooseDefence();
            }
            log.add(notate(pos, r));
            board.fx(r[0], r[1]);
            pos.make(r);
            board.lastFrom = r[0]; board.lastTo = r[1];
            busy = false;
            setStatus(pos.inCheck(pos.white) ? "Check! Find the best continuation." : "Your move.", Page.CREAM);
            refresh();
        }

        /** Black picks the toughest legal defence (the one that delays mate longest). */
        int[] chooseDefence() {
            int rem = pz.mateIn - idx;
            List<int[]> replies = pos.legal();
            for (int[] r : replies) {
                Chess z = pos.copy();
                z.make(r);
                if (rem - 1 >= 1 && !matesIn(z, rem - 1)) return r;
            }
            return replies.get(0);
        }

        void finish() {
            solved = true;
            busy = false;
            boolean allBefore = Page.completedCount() == Page.STAGES.length;
            int s = preview();
            Page.completePuzzle(stage, s);
            hintBtn.setEnabled(false);
            hintBtn.repaint();
            ratingText = "YOUR RATING";
            String praise = s == 3 ? "Perfect!" : s == 2 ? "Well done!" : "Solved!";
            setStatus(praise + " You earned " + s + (s == 1 ? " star." : " stars."), OKC);
            refresh();
            boolean last = stage + 1 >= Page.STAGES.length;
            nextBtn.setVisible(!last);
            if (!allBefore && Page.completedCount() == Page.STAGES.length) {
                final Component owner = dlg != null ? dlg : parent;
                SwingUtilities.invokeLater(() -> Page.info(owner, "Congratulations! You completed all 10 stages!"));
            }
        }

        int[] hintMove() {
            if (pz.mateIn == 0) return parse(pz.line[idx * 2]);
            int rem = pz.mateIn - idx;
            for (int[] m : pos.legal()) {
                Chess q = pos.copy();
                q.make(m);
                if (defenderLoses(q, rem - 1)) return m;
            }
            return null;
        }

        void hint() {
            if (busy || solved) return;
            int[] m = hintMove();
            if (m == null) return;
            if (hintLevel < 2) { hintLevel++; hints++; }
            board.hintFrom = m[0];
            board.hintTo = hintLevel >= 2 ? m[1] : -1;
            setStatus(hintLevel >= 2 ? "Hint: move the marked piece to the marked square."
                                     : "Hint: " + info.hint + " The piece to move is marked. Press HINT again to see the square.",
                      Page.GOLD_LIGHT);
            refresh();
        }

        void retry() {
            if (timer != null) timer.stop();
            pos = Chess.fromFen(pz.fen);
            idx = mistakes = hints = hintLevel = 0;
            busy = solved = false;
            log.clear();
            board.reset();
            ratingText = "RATING IF SOLVED NOW";
            nextBtn.setVisible(false);
            hintBtn.setEnabled(true);
            hintBtn.repaint();
            setStatus("Your move. Click a piece, then a highlighted square.", Page.CREAM);
            refresh();
        }

        void nextStage() {
            if (dlg != null) dlg.dispose();
            final int n = stage + 1;
            if (n < Page.STAGES.length) SwingUtilities.invokeLater(() -> Page.onStartPuzzle(parent, n));
        }

        // =================================================================
        //  Banner: stage badge, title and best stars (sits on a dark plaque so it never fights the background)
        // =================================================================
        class Banner extends JComponent {
            Banner() {
                setPreferredSize(new Dimension(10, 78));
                setMinimumSize(new Dimension(10, 54));
            }

            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                RoyalGambit.aa(g);
                int w = getWidth(), h = getHeight();
                RoundRectangle2D.Float shape = new RoundRectangle2D.Float(1, 1, w - 2, h - 2, h * 0.4f, h * 0.4f);
                g.setPaint(new GradientPaint(0, 0, new Color(16, 28, 62, 222), 0, h, new Color(8, 14, 34, 228)));
                g.fill(shape);
                g.setColor(Page.goldA(160));
                g.setStroke(new BasicStroke(1.6f));
                g.draw(shape);
                g.setColor(Page.goldA(45));
                g.setStroke(new BasicStroke(1f));
                g.draw(new RoundRectangle2D.Float(5, 5, w - 10, h - 10, h * 0.32f, h * 0.32f));

                // stage badge
                float bd = h * 0.62f, bx = h * 0.34f, by = (h - bd) / 2f;
                g.setPaint(new GradientPaint(0, by, Page.GOLD_LIGHT, 0, by + bd, Page.GOLD.darker()));
                g.fill(new Ellipse2D.Float(bx, by, bd, bd));
                g.setColor(Page.BG_DARK);
                g.fill(new Ellipse2D.Float(bx + 3, by + 3, bd - 6, bd - 6));
                Font nf = serif(Font.BOLD, bd * 0.52f);
                strC(g, String.valueOf(stage + 1), bx + bd / 2f, by + bd / 2f + bd * 0.19f, nf, Page.GOLD_LIGHT);

                // title block
                float cx = w / 2f;
                strC(g, "STAGE " + (stage + 1) + " / " + Page.STAGES.length, cx, h * 0.33f,
                        sans(Font.BOLD, h * 0.16f, 0.2f), al(Page.GOLD_LIGHT, 215));
                String title = info.title.toUpperCase();
                float fs = h * 0.38f, avail = w - 2f * h * 1.45f;
                Font tf = serif(Font.PLAIN, fs);
                while (adv(g, title, tf) > avail && fs > 10) { fs -= 1; tf = serif(Font.PLAIN, fs); }
                strC(g, title, cx + 1.5f, h * 0.74f + 1.5f, tf, new Color(0, 0, 0, 150));
                strC(g, title, cx, h * 0.74f, tf, Page.GOLD);

                // best stars so far
                int best = Page.stars[stage];
                float r = h * 0.13f, gap = r * 2.7f, right = w - h * 0.42f;
                float left = right - (2 * gap + 2 * r);
                strC(g, "BEST", left + gap + r, h * 0.36f, sans(Font.BOLD, h * 0.14f, 0.2f), al(Page.MUTED, 170));
                for (int i = 0; i < 3; i++) {
                    Shape st = Page.starShape(left + r + i * gap, h * 0.63f, r);
                    if (i < best) { g.setColor(Page.GOLD); g.fill(st); }
                    else { g.setColor(al(Page.MUTED, 130)); g.setStroke(new BasicStroke(1.2f)); g.draw(st); }
                }
                g.dispose();
            }
        }

        // =================================================================
        //  Side card: turn, goal, message, counters, rating and move list.
        //  Everything is drawn in a 320-unit-wide design space and scaled, so it follows the window size.
        // =================================================================
        class SideCard extends JComponent {
            SideCard() {
                setPreferredSize(new Dimension(320, 500));
                setMinimumSize(new Dimension(240, 340));
            }

            void chip(Graphics2D g, float x, float y, float w, float h, String label, String value, Color vc) {
                RoundRectangle2D.Float s = new RoundRectangle2D.Float(x, y, w, h, 12, 12);
                g.setColor(new Color(255, 255, 255, 16));
                g.fill(s);
                g.setColor(new Color(255, 255, 255, 46));
                g.setStroke(new BasicStroke(1f));
                g.draw(s);
                str(g, label, x + 12, y + 18, sans(Font.BOLD, 10f, 0.14f), al(Page.MUTED, 175));
                str(g, value, x + 12, y + 41, sans(Font.BOLD, 22f, 0), vc);
            }

            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                RoyalGambit.aa(g);
                int w = getWidth(), h = getHeight();

                // card
                RoundRectangle2D.Float cardShape = new RoundRectangle2D.Float(1, 1, w - 2, h - 2, 24, 24);
                g.setPaint(new GradientPaint(0, 0, new Color(16, 28, 62, 220), 0, h, new Color(8, 14, 34, 232)));
                g.fill(cardShape);
                g.setColor(Page.goldA(150));
                g.setStroke(new BasicStroke(1.6f));
                g.draw(cardShape);
                g.setColor(Page.goldA(40));
                g.setStroke(new BasicStroke(1f));
                g.draw(new RoundRectangle2D.Float(5, 5, w - 10, h - 10, 20, 20));

                float k = Math.min(w / 320f, h / 504f);
                g.scale(k, k);
                float wd = w / k, hd = h / k, m = 22, cw = wd - 2 * m, y = 22;
                Color muted = al(Page.MUTED, 175);

                // ----- whose turn -----
                String who = solved ? "PUZZLE SOLVED" : busy ? "BLACK IS REPLYING" : pos.white ? "WHITE TO MOVE" : "BLACK TO MOVE";
                RoundRectangle2D.Float pill = new RoundRectangle2D.Float(m, y, cw, 36, 36, 36);
                g.setColor(solved ? al(OKC, 40) : Page.goldA(30));
                g.fill(pill);
                g.setColor(solved ? al(OKC, 170) : Page.goldA(130));
                g.setStroke(new BasicStroke(1.3f));
                g.draw(pill);
                float dx = m + 22, dy = y + 18;
                if (solved) {
                    Path2D.Float tick = new Path2D.Float();
                    tick.moveTo(dx - 7, dy); tick.lineTo(dx - 2, dy + 5); tick.lineTo(dx + 7, dy - 5);
                    g.setColor(OKC);
                    g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.draw(tick);
                } else {
                    boolean white = !busy && pos.white;
                    g.setColor(white ? new Color(0xFFF8E6) : new Color(0x1E1913));
                    g.fill(new Ellipse2D.Float(dx - 8, dy - 8, 16, 16));
                    g.setColor(white ? new Color(0x2A2118) : new Color(0xE6D7AE));
                    g.setStroke(new BasicStroke(1.5f));
                    g.draw(new Ellipse2D.Float(dx - 8, dy - 8, 16, 16));
                }
                str(g, who, m + 42, y + 23, sans(Font.BOLD, 14f, 0.1f), solved ? OKC : Page.GOLD);
                y += 36 + 18;

                // ----- goal -----
                str(g, "GOAL", m, y + 9, sans(Font.BOLD, 10.5f, 0.16f), muted);
                y += 22;
                Font gf = sans(Font.PLAIN, 15f, 0);
                String[] gl = Page.wrap(info.goal, g.getFontMetrics(gf), (int) cw);
                for (int i = 0; i < Math.min(2, gl.length); i++) str(g, gl[i], m, y + 14 + i * 20, gf, Page.CREAM);
                y += 48;
                g.setColor(Page.goldA(55));
                g.setStroke(new BasicStroke(1f));
                g.draw(new Line2D.Float(m, y, wd - m, y));
                y += 14;

                // ----- message box -----
                float mh = 108;
                RoundRectangle2D.Float box = new RoundRectangle2D.Float(m, y, cw, mh, 14, 14);
                g.setColor(al(statusColor, 30));
                g.fill(box);
                Shape oldClip = g.getClip();
                g.clip(box);
                g.setColor(statusColor);
                g.fill(new Rectangle2D.Float(m, y, 4, mh));
                g.setClip(oldClip);
                Font mf = sans(Font.PLAIN, 14f, 0);
                String[] ml = Page.wrap(statusText.trim(), g.getFontMetrics(mf), (int) (cw - 34));
                int shown = Math.min(5, ml.length);
                if (ml.length > 5) ml[4] = ml[4] + "...";
                float ty = y + 14 + (mh - 14 - shown * 19) / 2f + 13;
                for (int i = 0; i < shown; i++) str(g, ml[i], m + 18, ty + i * 19, mf, statusColor);
                y += mh + 14;

                // ----- counters -----
                float gap = 10, chW = (cw - gap) / 2f, chH = 50;
                chip(g, m, y, chW, chH, "MISTAKES", String.valueOf(mistakes), mistakes > 0 ? ERRC : Page.CREAM);
                chip(g, m + chW + gap, y, chW, chH, "HINTS USED", String.valueOf(hints), hints > 0 ? HINTC : Page.CREAM);
                y += chH + 18;

                // ----- rating -----
                str(g, ratingText, m, y + 9, sans(Font.BOLD, 10.5f, 0.16f), muted);
                y += 20;
                int n = preview();
                for (int i = 0; i < 3; i++) {
                    float sx = m + 15 + i * 38, sy = y + 15;
                    if (i < n) {
                        g.setColor(al(Page.GOLD, 55));
                        g.fill(Page.starShape(sx, sy, 17));
                        g.setColor(Page.GOLD);
                        g.fill(Page.starShape(sx, sy, 14));
                        g.setColor(al(Page.GOLD_LIGHT, 200));
                        g.setStroke(new BasicStroke(1f));
                        g.draw(Page.starShape(sx, sy, 14));
                    } else {
                        g.setColor(al(Page.MUTED, 130));
                        g.setStroke(new BasicStroke(1.3f));
                        g.draw(Page.starShape(sx, sy, 14));
                    }
                }
                y += 30 + 16;
                g.setColor(Page.goldA(55));
                g.setStroke(new BasicStroke(1f));
                g.draw(new Line2D.Float(m, y, wd - m, y));
                y += 14;

                // ----- moves -----
                str(g, "MOVES", m, y + 9, sans(Font.BOLD, 10.5f, 0.16f), muted);
                y += 20;
                float rowH = 24;
                if (log.isEmpty()) {
                    str(g, "No moves yet", m, y + 17, sans(Font.ITALIC, 14f, 0), al(Page.MUTED, 140));
                } else {
                    int rowsTotal = (log.size() + 1) / 2;
                    int maxRows = Math.max(0, (int) ((hd - y - 14) / rowH));
                    int start = Math.max(0, rowsTotal - maxRows);
                    Font nf = sans(Font.PLAIN, 13f, 0), mv = sans(Font.BOLD, 14f, 0);
                    float col2 = m + 36, col3 = m + 36 + (cw - 36) / 2f;
                    for (int r = start; r < rowsTotal; r++) {
                        float ry = y + (r - start) * rowH;
                        if ((r - start) % 2 == 0) {
                            g.setColor(new Color(255, 255, 255, 12));
                            g.fill(new RoundRectangle2D.Float(m - 6, ry, cw + 12, rowH - 2, 8, 8));
                        }
                        str(g, (r + 1) + ".", m, ry + 16, nf, muted);
                        str(g, log.get(r * 2), col2, ry + 16, mv, Page.CREAM);
                        if (r * 2 + 1 < log.size()) str(g, log.get(r * 2 + 1), col3, ry + 16, mv, Page.GOLD_LIGHT);
                    }
                }
                g.dispose();
            }
        }

        // =================================================================
        //  The board: 3D wooden board seen in perspective (same look as the Player vs Bot board),
        //  thick wooden frame with coordinates on it, turned-wood pieces, soft highlights
        // =================================================================
        class Board extends JComponent {
            int sel = -1, lastFrom = -1, lastTo = -1, hintFrom = -1, hintTo = -1, wrongFrom = -1, wrongTo = -1, hov = -1;
            final Set<Integer> targets = new HashSet<>();

            // ---------- 3D camera (same numbers as GameBoard.BoardView) ----------
            final double EL = Math.toRadians(52), SN = Math.sin(EL), CS = Math.cos(EL), DIST = 25, CH = DIST * SN, CZ = DIST * CS;
            double F = 40, cx, cy;
            GameBoard.Art3D.Tex tex;
            int texTheme = -1;

            // ---------- drag & drop, slide animation and capture animation (same as the Player vs Bot board) ----------
            int dragFrom = -1;
            Point dragPt;                    // cursor position while a drag is really in progress (null = just a click)
            Point pressPt;                   // where the mouse button went down
            int grabDx, grabDy;              // cursor -> base of the picked piece, so the piece never jumps when you grab it
            static final int DRAG_START_PX = 7;   // the mouse must travel this far before a press becomes a drag
            boolean skipSlide = false;

            static final int SLIDE_MS = 220, DEATH_MS = 750;
            int animFrom = -1, animTo = -1;
            long animT0;
            final javax.swing.Timer animTimer = new javax.swing.Timer(16, e -> {
                if (System.currentTimeMillis() - animT0 > SLIDE_MS) {
                    animFrom = animTo = -1;
                    ((javax.swing.Timer) e.getSource()).stop();
                }
                repaint();
            });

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

            /** Call BEFORE the move is played on pos: starts the glide and, for a capture, the tip-over effect. */
            void fx(int from, int to) {
                char mover = pos.b[from], victim = pos.b[to];
                int vsq = to;
                if (victim == '.' && Character.toUpperCase(mover) == 'P' && from % 8 != to % 8) {   // en passant
                    vsq = (from / 8) * 8 + to % 8;
                    victim = pos.b[vsq];
                }
                if (victim != '.') {
                    deaths.add(new Death(typeOf(victim), Chess.isWhite(victim), vsq % 8 - 3.5, vsq / 8 - 3.5));
                    deathTimer.start();
                }
                if (!skipSlide) {
                    animFrom = from; animTo = to; animT0 = System.currentTimeMillis();
                    animTimer.start();
                }
            }

            void clearFx() {
                animFrom = animTo = -1;
                deaths.clear();
                dragFrom = -1; dragPt = null; pressPt = null;
                animTimer.stop(); deathTimer.stop();
            }

            Board() {
                setPreferredSize(new Dimension(560, 520));
                setMinimumSize(new Dimension(260, 240));
                new Thread(() -> GameBoard.Art3D.tex(GameBoard.setTheme, GameBoard.themeLight(), GameBoard.themeDark(), frameColor())).start();   // build the wood textures in the background
                MouseAdapter ma = new MouseAdapter() {
                    @Override public void mousePressed(MouseEvent e) {
                        if (!SwingUtilities.isLeftMouseButton(e)) return;
                        dragFrom = -1; dragPt = null; pressPt = null;
                        int s = pressSquare(e.getPoint());
                        if (s < 0) return;
                        onClick(s);                                            // select the piece, or play onto a highlighted square
                        if (!busy && !solved && sel == s && pos.b[s] != '.') { dragFrom = s; beginGrab(s, e.getPoint()); }   // the piece can also be dragged (once the mouse really moves)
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
                        if (wasDrag) {                                         // only a real drag can drop a piece
                            int to = dropSquare(e.getPoint());
                            if (to >= 0 && to != from && targets.contains(to)) {
                                skipSlide = true;                       // already dropped on the square, no glide
                                onClick(to);
                                skipSlide = false;
                            }
                        }
                        repaint();
                    }
                    @Override public void mouseExited(MouseEvent e) {
                        if (hov != -1) { hov = -1; repaint(); }
                    }
                };
                addMouseListener(ma);
                addMouseMotionListener(ma);
                addMouseMotionListener(new MouseMotionAdapter() {
                    @Override public void mouseMoved(MouseEvent e) {
                        int s = pressSquare(e.getPoint());
                        boolean hand = !busy && !solved && s >= 0 && (targets.contains(s)
                                || (pos.b[s] != '.' && Chess.isWhite(pos.b[s]) == pos.white));
                        setCursor(Cursor.getPredefinedCursor(hand ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                        int h = s >= 0 && targets.contains(s) ? s : -1;
                        if (hov != h) { hov = h; repaint(); }
                    }
                });
            }

            Color frameColor() { return GameBoard.Art3D.mix(GameBoard.themeDark(), new Color(0xD6B070), 0.45); }

            void reset() {
                sel = lastFrom = lastTo = hintFrom = hintTo = wrongFrom = wrongTo = -1;
                targets.clear();
                clearFx();
                repaint();
            }

            void select(int s) {
                sel = s;
                targets.clear();
                if (s >= 0) for (int[] m : pos.legal()) if (m[0] == s) targets.add(m[1]);
                if (targets.isEmpty()) sel = s >= 0 && pos.b[s] != '.' ? s : -1;
                repaint();
            }

            void flashWrong(int f, int t) {
                wrongFrom = f; wrongTo = t;
                repaint();
                javax.swing.Timer w = new javax.swing.Timer(700, e -> { wrongFrom = wrongTo = -1; repaint(); });
                w.setRepeats(false);
                w.start();
            }

            // ---------- projection ----------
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
                // BOARD_FILL: 1.0 = board + tallest pieces just fit the panel (minus a small margin). Lower = smaller board.
                final double BOARD_FILL = 1.0;
                F = Math.max(10, BOARD_FILL * Math.min((w - 16) / (maxx - minx), (h - 16) / (maxy - miny)));
                cx = w / 2.0 - F * (minx + maxx) / 2;
                cy = h / 2.0 - F * (miny + maxy) / 2;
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
                return dr * 8 + dc;
            }

            int typeOf(char p) {
                switch (Character.toUpperCase(p)) {
                    case 'P': return GameBoard.Art3D.P;
                    case 'N': return GameBoard.Art3D.N;
                    case 'B': return GameBoard.Art3D.B;
                    case 'R': return GameBoard.Art3D.R;
                    case 'Q': return GameBoard.Art3D.Q;
                    default:  return GameBoard.Art3D.K;
                }
            }

            /** Remembers where the piece's base is relative to the cursor, so the piece stays put under your hand when you pick it up. */
            void beginGrab(int s, Point p) {
                double[] pg = pj(s % 8 - 3.5, 0, s / 8 - 3.5);
                grabDx = (int) Math.round(pg[0] - p.x);
                grabDy = (int) Math.round(pg[1] - p.y);
                pressPt = p;
            }

            /** The front-most piece whose body (narrow head, wider foot) is under the point, or -1. */
            int pieceAt(Point p) {
                for (int dr = 7; dr >= 0; dr--) {
                    for (int dc = 0; dc < 8; dc++) {
                        char v = pos.b[dr * 8 + dc];
                        if (v == '.') continue;
                        double[] pg = pj(dc - 3.5, 0, dr - 3.5);
                        double sc = F / pg[2], W = 1.1 * sc, H = 1.36 * sc * GameBoard.Art3D.HF[typeOf(v)];
                        double top = pg[1] - 0.88 * H, bot = pg[1] + 0.08 * H;
                        if (p.y < top || p.y > bot) continue;
                        double t = (p.y - top) / (bot - top);                  // 0 at the head ... 1 at the foot
                        double half = W * (0.17 + 0.15 * t);                   // narrow head, wider base (was a plain box)
                        if (Math.abs(p.x - pg[0]) <= half) return dr * 8 + dc;
                    }
                }
                return -1;
            }

            /**
             * What a mouse PRESS means. Your own piece under the cursor is always picked (its tall body overlaps the square
             * in front of it, so touching a pawn used to play that square). Otherwise a legal capture / destination wins.
             */
            int pressSquare(Point p) {
                int w = getWidth(), h = getHeight();
                if (w < 10 || h < 10) return -1;
                layout(w, h);
                int ps = pieceAt(p), gs = groundSquare(p);
                if (ps >= 0) {
                    char v = pos.b[ps];
                    if (v != '.' && Chess.isWhite(v) == pos.white) return ps;  // own piece: select it, never "move through" it
                    if (targets.contains(ps)) return ps;                       // enemy piece on a highlighted square: capture it
                }
                if (gs >= 0 && targets.contains(gs)) return gs;
                return ps >= 0 ? ps : gs;
            }

            /** Where a dragged piece lands: the square its BASE is over (that is what you see), not the square under the cursor. */
            int dropSquare(Point cursor) {
                int w = getWidth(), h = getHeight();
                if (w < 10 || h < 10) return -1;
                layout(w, h);
                return groundSquare(new Point(cursor.x + grabDx, cursor.y + grabDy));
            }

            void sprite(Graphics2D g, int type, boolean white, double px, double py, double zc, double grow) {
                double sc = F / zc * grow, W = 1.1 * sc, H = 1.36 * sc * GameBoard.Art3D.HF[type];
                Graphics2D g2 = (Graphics2D) g.create();
                g2.translate(px - 0.5 * W, py - 0.88 * H);
                g2.scale(W / 100.0, H / 100.0);
                GameBoard.Art3D.drawPiece(g2, type, white, 0, 0, 100, false);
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

            /** The projected outline of board square s (row*8+col). */
            Path2D quad(int s) {
                int dr = s / 8, dc = s % 8;
                return GameBoard.Art3D.poly(pj(dc - 4, 0, dr - 4), pj(dc - 3, 0, dr - 4), pj(dc - 3, 0, dr - 3), pj(dc - 4, 0, dr - 3));
            }

            void mark(Graphics2D g, int s, Color fill, Color edge) {
                if (s < 0) return;
                Path2D q = quad(s);
                if (fill != null) { g.setColor(fill); g.fill(q); }
                if (edge != null) { g.setColor(edge); g.setStroke(new BasicStroke(2.5f)); g.draw(q); }
            }

            /** Captured pieces tip over, fade, with a shockwave ring and dust. */
            void paintDeaths(Graphics2D g) {
                long now = System.currentTimeMillis();
                for (Death d : deaths) {
                    double tt = Math.min(1, (now - d.t0) / (double) DEATH_MS), ease = tt * tt;
                    double[] pg = pj(d.wx, 0, d.wz);
                    double sc = F / pg[2], W = 1.1 * sc, H = 1.36 * sc * GameBoard.Art3D.HF[d.type];

                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setComposite(AlphaComposite.SrcOver.derive((float) Math.max(0, 1 - Math.pow(tt, 1.4))));
                    g2.translate(pg[0], pg[1]);
                    g2.rotate((d.white ? -1 : 1) * ease * Math.toRadians(85));
                    g2.translate(-0.5 * W, -0.88 * H);
                    g2.scale(W / 100.0, H / 100.0);
                    GameBoard.Art3D.drawPiece(g2, d.type, d.white, 0, 0, 100, false);
                    g2.dispose();

                    g.setColor(new Color(255, 255, 255, (int) (160 * (1 - tt))));
                    g.setStroke(new BasicStroke(2.5f));
                    g.draw(groundEllipse(d.wx, d.wz, 0.25 + 0.7 * tt));

                    Color pc = d.white ? new Color(235, 220, 180) : new Color(70, 70, 70);
                    for (int i = 0; i < 10; i++) {
                        double a = i * Math.PI * 2 / 10 + d.wx * 3, r = 0.15 + 0.55 * tt;
                        double[] q = pj(d.wx + Math.cos(a) * r, 0.5 * Math.sin(Math.PI * tt) * (0.4 + 0.6 * (i % 3) / 2.0), d.wz + Math.sin(a) * r);
                        double s = Math.max(1, F / q[2] * 0.07 * (1 - tt));
                        g.setColor(new Color(pc.getRed(), pc.getGreen(), pc.getBlue(), (int) (220 * (1 - tt))));
                        g.fill(new Ellipse2D.Double(q[0] - s, q[1] - s, 2 * s, 2 * s));
                    }
                }
            }

            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                RoyalGambit.aa(g);
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                int w = getWidth(), h = getHeight();
                if (w < 10 || h < 10) { g.dispose(); return; }

                if (tex == null || texTheme != GameBoard.setTheme) {
                    tex = GameBoard.Art3D.tex(GameBoard.setTheme, GameBoard.themeLight(), GameBoard.themeDark(), frameColor());
                    texTheme = GameBoard.setTheme;
                }
                layout(w, h);
                final double FM = 4.5, TH = 0.38;

                // soft shadow on the table
                for (int k = 3; k >= 1; k--) {
                    double e = FM + 0.12 * k;
                    g.setColor(new Color(0, 0, 0, 28));
                    g.fill(GameBoard.Art3D.poly(pj(-e, -TH, -e), pj(e, -TH, -e), pj(e, -TH, e + 0.1 * k), pj(-e, -TH, e + 0.1 * k)));
                }

                // thick wooden slab: front face
                double[] f0 = pj(-FM, 0, FM), f1 = pj(-FM, -TH, FM);
                Shape front = GameBoard.Art3D.poly(f0, pj(FM, 0, FM), pj(FM, -TH, FM), f1);
                g.setPaint(new GradientPaint(0, (float) f0[1], new Color(0x8A5A2B), 0, (float) f1[1], new Color(0x4A2C12)));
                g.fill(front);
                g.setColor(new Color(0x2E1A0A));
                g.setStroke(new BasicStroke(1.5f));
                g.draw(front);

                // frame top surface
                double[] tl = pj(-FM, 0, -FM), tr = pj(FM, 0, -FM), bl = pj(-FM, 0, FM), br = pj(FM, 0, FM);
                Shape ftop = GameBoard.Art3D.poly(tl, tr, br, bl);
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
                g.draw(GameBoard.Art3D.poly(pj(-4.05, 0, -4.05), pj(4.05, 0, -4.05), pj(4.05, 0, 4.05), pj(-4.05, 0, 4.05)));

                // coordinates on the frame (letters at the bottom, numbers on the right)
                for (int i = 0; i < 8; i++) {
                    String letter = String.valueOf((char) ('a' + i));
                    String num = String.valueOf(8 - i);
                    double[] pl = pj(i - 3.5, 0, 4.27), pn = pj(4.27, 0, i - 3.5);
                    g.setFont(new Font(Font.SERIF, Font.BOLD, (int) Math.max(11, 0.5 * F / pl[2])));
                    FontMetrics fm = g.getFontMetrics();
                    g.setColor(new Color(0x3E2711));
                    g.drawString(letter, (float) (pl[0] - fm.stringWidth(letter) / 2.0), (float) (pl[1] + fm.getAscent() / 2.0 - 2));
                    g.drawString(num, (float) (pn[0] - fm.stringWidth(num) / 2.0), (float) (pn[1] + fm.getAscent() / 2.0 - 2));
                }

                // squares (wood texture mapped onto each projected square) + highlights
                Color gold = Page.GOLD, blue = new Color(70, 150, 255), red = new Color(224, 80, 80);
                for (int dr = 0; dr < 8; dr++) {
                    for (int dc = 0; dc < 8; dc++) {
                        int s = dr * 8 + dc;
                        double[] q0 = pj(dc - 4, 0, dr - 4), q1 = pj(dc - 3, 0, dr - 4), q3 = pj(dc - 4, 0, dr - 3);
                        Path2D qd = quad(s);
                        boolean light = (dr + dc) % 2 == 0;
                        g.setColor(light ? GameBoard.themeLight() : GameBoard.themeDark());
                        g.fill(qd);
                        texQuad(g, (light ? tex.light : tex.dark)[s], q0, q1, q3, qd);
                    }
                }
                // light sheen across the board
                g.setPaint(new GradientPaint(0, (float) tl[1], new Color(255, 255, 255, 34), 0, (float) bl[1], new Color(0, 0, 0, 40)));
                g.fill(GameBoard.Art3D.poly(pj(-4, 0, -4), pj(4, 0, -4), pj(4, 0, 4), pj(-4, 0, 4)));

                mark(g, lastFrom, al(gold, 80), null);
                mark(g, lastTo, al(gold, 120), null);
                mark(g, sel, al(gold, 170), null);
                mark(g, hintFrom, al(blue, 150), null);
                mark(g, hintTo, al(blue, 150), null);
                mark(g, wrongFrom, al(red, 120), red);
                mark(g, wrongTo, al(red, 120), red);
                if (hov >= 0 && targets.contains(hov)) mark(g, hov, new Color(47, 168, 90, 55), new Color(47, 168, 90, 230));

                // red glow under a checked king
                if (pos.inCheck(pos.white)) {
                    int k = pos.kingSq(pos.white);
                    if (k >= 0) {
                        double kx = k % 8 - 3.5, kz = k / 8 - 3.5;
                        g.setColor(new Color(255, 50, 50, 70));
                        g.fill(groundEllipse(kx, kz, 0.78));
                        g.setColor(new Color(255, 50, 50, 120));
                        g.fill(groundEllipse(kx, kz, 0.5));
                    }
                }

                // legal-move hints on the ground (green dot = move, red ring = capture)
                for (int t : targets) {
                    boolean capture = pos.b[t] != '.' || (t == pos.ep && sel >= 0 && pos.b[sel] != '.'
                            && Character.toUpperCase(pos.b[sel]) == 'P' && t % 8 != sel % 8);
                    double mx = t % 8 - 3.5, mz = t / 8 - 3.5;
                    if (capture) {
                        g.setColor(new Color(0xE05050));
                        g.setStroke(new BasicStroke(3f));
                        g.draw(groundEllipse(mx, mz, 0.46));
                    } else {
                        g.setColor(new Color(47, 168, 90, 220));
                        g.fill(groundEllipse(mx, mz, 0.15));
                    }
                }

                final boolean sliding = animTo >= 0 && pos.b[animTo] != '.';

                // soft little shadow under every piece
                for (int s = 0; s < 64; s++) {
                    if (pos.b[s] == '.' || (s == dragFrom && dragPt != null) || (sliding && s == animTo)) continue;
                    double px = s % 8 - 3.5, pz = s / 8 - 3.5;
                    g.setColor(new Color(0, 0, 0, 30));
                    g.fill(groundEllipse(px + 0.07, pz + 0.04, 0.42));
                    g.setColor(new Color(0, 0, 0, 45));
                    g.fill(groundEllipse(px + 0.05, pz + 0.03, 0.31));
                }

                // pieces, back to front so nearer pieces overlap farther ones
                for (int dr = 0; dr < 8; dr++) {
                    for (int dc = 0; dc < 8; dc++) {
                        int s = dr * 8 + dc;
                        char p = pos.b[s];
                        if (p == '.' || (s == dragFrom && dragPt != null) || (sliding && s == animTo)) continue;
                        double[] pg = pj(dc - 3.5, 0, dr - 3.5);
                        sprite(g, typeOf(p), Chess.isWhite(p), pg[0], pg[1], pg[2], 1.0);
                    }
                }

                // the piece that just moved glides (with a little hop) to its square
                if (sliding) {
                    double tt = Math.min(1, (System.currentTimeMillis() - animT0) / (double) SLIDE_MS);
                    tt = 1 - Math.pow(1 - tt, 3);                               // ease-out
                    double ax = animFrom % 8 - 3.5, az = animFrom / 8 - 3.5, bx = animTo % 8 - 3.5, bz = animTo / 8 - 3.5;
                    double X = ax + (bx - ax) * tt, Z = az + (bz - az) * tt, hop = Math.sin(Math.PI * tt);
                    char p = pos.b[animTo];
                    g.setColor(new Color(0, 0, 0, (int) (60 - 25 * hop)));
                    g.fill(groundEllipse(X, Z, 0.3 + 0.1 * hop));
                    double[] pg = pj(X, 0, Z);
                    sprite(g, typeOf(p), Chess.isWhite(p), pg[0], pg[1] - hop * 0.6 * F / pg[2], pg[2], 1 + 0.08 * hop);
                }

                paintDeaths(g);

                // piece being dragged
                if (dragFrom >= 0 && dragPt != null && pos.b[dragFrom] != '.') {
                    char p = pos.b[dragFrom];
                    double[] pg = pj(dragFrom % 8 - 3.5, 0, dragFrom / 8 - 3.5);
                    sprite(g, typeOf(p), Chess.isWhite(p), dragPt.x + grabDx, dragPt.y + grabDy, pg[2], 1.12);
                }
                g.dispose();
            }
        }
    }
}