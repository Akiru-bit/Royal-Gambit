import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Royal Gambit - animated loading screen (navy + gold, uses LoadingGame.png as background).
 *
 * Startup splash (same as before):
 *   SwingUtilities.invokeLater(() ->
 *       LoadingSplash.show(() -> new RoyalGambit().setVisible(true)));
 *
 * Game loading screen (e.g. before a Player vs Bot match):
 *   LoadingSplash.show("PLAYER VS BOT  -  Rook Rolland  (Easy)",
 *                      new String[]{"Setting up the board", "Waking Rook Rolland"},
 *                      () -> startBotGame(...));
 *
 * Put LoadingGame.png next to the .class files (or in assets/, resources/ or src/).
 * The image should have NO text/bar baked in - this class draws everything on top.
 */
public class LoadingSplash extends JWindow {

    // ---- palette ----
    private static final Color NAVY     = new Color(6, 14, 52);
    private static final Color GOLD     = new Color(244, 190, 70);
    private static final Color GOLD_HI  = new Color(255, 226, 140);
    private static final Color GOLD_LO  = new Color(190, 130, 30);
    private static final Color SILVER   = new Color(236, 238, 252);
    private static final Color LAVENDER = new Color(190, 196, 235);
    private static final Color TRACK    = new Color(8, 12, 58);

    private static final int W = 960, H = 540;       // 16:9 window
    private static final String TITLE_TOP = "Royal";
    private static final String TITLE_BOT = "Gambit";
    private static final int MIN_MS = 3200;           // minimum time the screen stays up
    private static final int FADE_OUT_MS = 450;

    // ---- loading steps: replace the sleeps with your real loading work ----
    public static class Step {
        final String label; final Runnable work;
        public Step(String label, Runnable work) { this.label = label; this.work = work; }
    }

    private final List<Step> steps = new ArrayList<>();
    private final Runnable onDone;
    private final String footer;                      // e.g. "PLAYER VS BOT  -  Rook Rolland  (Easy)" (null = hidden)
    private final BufferedImage bg;

    private volatile int stepsDone = 0;
    private volatile String status = "Starting";
    private volatile boolean workFinished = false;

    private float shown = 0f;                         // eased progress 0..1
    private final long start = System.nanoTime();
    private long fadeStart = -1;

    private LoadingSplash(String footer, List<Step> steps, Runnable onDone) {
        this.onDone = onDone;
        this.footer = footer;
        this.bg = loadBackground();
        this.steps.addAll(steps);

        JPanel panel = new JPanel() {
            @Override protected void paintComponent(Graphics g0) { paintSplash((Graphics2D) g0, getWidth(), getHeight()); }
        };
        panel.setPreferredSize(new Dimension(W, H));
        setContentPane(panel);
        pack();
        setLocationRelativeTo(null);
        setShape(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 28, 28));
    }

    // ------------------------------------------------------------------ public API
    /** Startup splash with default steps. */
    public static void show(Runnable onDone) {
        show(null, new String[]{"Loading assets", "Preparing board", "Loading pieces", "Starting game engine"}, onDone);
    }

    /** Game loading screen with a footer line and your own status labels (simulated work). */
    public static void show(String footer, String[] labels, Runnable onDone) {
        List<Step> list = new ArrayList<>();
        for (String l : labels) list.add(new Step(l, () -> sleep(600)));
        show(footer, list, onDone);
    }

    /** Game loading screen with real work per step. */
    public static void show(String footer, List<Step> steps, Runnable onDone) {
        LoadingSplash s = new LoadingSplash(footer, steps, onDone);
        s.setVisible(true);
        s.begin();
    }

    private void begin() {
        new Thread(() -> {
            for (Step st : steps) {
                status = st.label;
                try { st.work.run(); } catch (Exception ignored) {}
                stepsDone++;
            }
            workFinished = true;
        }, "splash-loader").start();

        new Timer(16, e -> {
            float target = steps.isEmpty() ? 1f : stepsDone / (float) steps.size();
            shown += (target - shown) * 0.08f;

            long elapsed = (System.nanoTime() - start) / 1_000_000;
            if (fadeStart < 0 && workFinished && shown > 0.995f && elapsed >= MIN_MS) {
                fadeStart = System.nanoTime();
            }
            if (fadeStart >= 0 && (System.nanoTime() - fadeStart) / 1_000_000 >= FADE_OUT_MS) {
                ((Timer) e.getSource()).stop();
                dispose();
                if (onDone != null) {
                    try { onDone.run(); }
                    catch (Throwable ex) { ex.printStackTrace(); }
                }
                return;
            }
            repaint();
        }).start();
    }

    // ------------------------------------------------------------------ painting
    private void paintSplash(Graphics2D g, int w, int h) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        double t = (System.nanoTime() - start) / 1_000_000_000.0;
        int cx = w / 2;
        Composite old = g.getComposite();

        // --- background (cover-fit) + soft dark centre so text stays readable ---
        if (bg != null) {
            double s = Math.max(w / (double) bg.getWidth(), h / (double) bg.getHeight());
            int bw = (int) (bg.getWidth() * s), bh = (int) (bg.getHeight() * s);
            g.drawImage(bg, (w - bw) / 2, (h - bh) / 2, bw, bh, null);
        } else {
            g.setPaint(new GradientPaint(0, 0, new Color(20, 50, 160), 0, h, NAVY));
            g.fillRect(0, 0, w, h);
        }
        g.setPaint(new RadialGradientPaint(cx, h * 0.55f, w * 0.42f,
                new float[]{0f, 1f}, new Color[]{new Color(4, 10, 50, 120), new Color(4, 10, 50, 0)}));
        g.fillRect(0, 0, w, h);

        // --- crown: drops in and fades ---
        float crownA = ease(clamp(t / 0.8));
        g.setComposite(AlphaComposite.SrcOver.derive(crownA));
        drawCrown(g, cx, 50 + (int) ((1 - crownA) * -14), 200);

        // --- title: ROYAL (silver) / GAMBIT (gold) in small caps ---
        float titleA = ease(clamp((t - 0.35) / 0.7));
        int rise = (int) ((1 - titleA) * 16);
        g.setComposite(AlphaComposite.SrcOver.derive(titleA));
        drawSmallCaps(g, TITLE_TOP, cx, 190 + rise, 78, 58, true);
        drawSmallCaps(g, TITLE_BOT, cx, 272 + rise, 96, 72, false);

        // --- ornament under the title ---
        float orn = ease(clamp((t - 1.0) / 0.5));
        g.setComposite(AlphaComposite.SrcOver.derive(orn));
        drawOrnament(g, cx, 292, (int) (170 * orn));

        // --- "Loading Game..." ---
        float lgA = ease(clamp((t - 1.1) / 0.5));
        g.setComposite(AlphaComposite.SrcOver.derive(lgA));
        g.setFont(new Font("Georgia", Font.BOLD | Font.ITALIC, 27));
        FontMetrics fm = g.getFontMetrics();
        String lg = "Loading Game...";
        int tw = fm.stringWidth(lg);
        g.setColor(NAVY);
        drawCentered(g, lg, cx + 1, 358 + 2);
        g.setColor(Color.WHITE);
        drawCentered(g, lg, cx, 358);
        g.setColor(new Color(GOLD.getRed(), GOLD.getGreen(), GOLD.getBlue(), 150));
        g.fillRect(cx - tw / 2 - 20 - 120, 350, 120, 1);
        g.fillRect(cx + tw / 2 + 20, 350, 120, 1);

        // --- progress bar ---
        float barA = ease(clamp((t - 1.3) / 0.5));
        g.setComposite(AlphaComposite.SrcOver.derive(barA));
        int bw = 440, bh = 20, bx = cx - bw / 2, by = 376;
        RoundRectangle2D track = new RoundRectangle2D.Float(bx, by, bw, bh, bh, bh);
        g.setColor(TRACK);
        g.fill(track);
        int fill = (int) ((bw - 6) * Math.min(1f, shown));
        if (fill > 0) {
            int fw = Math.max(fill, bh - 6);
            RoundRectangle2D fillShape = new RoundRectangle2D.Float(bx + 3, by + 3, fw, bh - 6, bh - 6, bh - 6);
            g.setPaint(new GradientPaint(0, by + 3, GOLD_HI, 0, by + bh - 3, GOLD_LO));
            g.fill(fillShape);
            // shimmer sweep
            Shape clip = g.getClip();
            g.setClip(fillShape);
            int sx = bx + (int) (((t * 0.9) % 1.4 - 0.2) * bw);
            g.setPaint(new GradientPaint(sx - 30, 0, new Color(255, 255, 255, 0),
                                         sx,      0, new Color(255, 255, 255, 140), true));
            g.fillRect(sx - 30, by, 60, bh);
            g.setClip(clip);
            // glow at the bar head
            float gx = bx + 3 + fw, gy = by + bh / 2f;
            g.setPaint(new RadialGradientPaint(gx, gy, 26f, new float[]{0f, 1f},
                    new Color[]{new Color(255, 236, 170, 190), new Color(255, 236, 170, 0)}));
            g.fill(new Ellipse2D.Float(gx - 26, gy - 26, 52, 52));
        }
        g.setPaint(null);
        g.setColor(GOLD);
        g.setStroke(new BasicStroke(2f));
        g.draw(track);

        // --- status text with animated dots ---
        g.setFont(new Font("Georgia", Font.ITALIC, 20));
        g.setColor(LAVENDER);
        int dots = (int) (t * 2.5) % 4;
        String msg = workFinished ? "Ready" : status + ".".repeat(dots);
        drawCentered(g, msg, cx, by + 52);

        // --- footer: PLAYER VS BOT - Rook Rolland (Easy) ---
        if (footer != null && !footer.isEmpty()) {
            float fA = ease(clamp((t - 1.5) / 0.5));
            g.setComposite(AlphaComposite.SrcOver.derive(fA));
            g.setFont(new Font("Segoe UI", Font.BOLD, 15));
            g.setColor(GOLD);
            drawCentered(g, footer, cx, h - 48);
            drawOrnament(g, cx, h - 22, 150);
        }
        g.setComposite(old);

        // --- fade-out overlay ---
        if (fadeStart >= 0) {
            float f = clamp((System.nanoTime() - fadeStart) / 1_000_000.0 / FADE_OUT_MS);
            g.setColor(new Color(NAVY.getRed(), NAVY.getGreen(), NAVY.getBlue(), (int) (255 * f)));
            g.fillRect(0, 0, w, h);
        }
    }

    // ------------------------------------------------------------------ drawing helpers
    /** Gold crown with pearls and three blue diamonds on the band. */
    private static void drawCrown(Graphics2D g, int cx, int top, int width) {
        double k = width / 200.0;
        int[][] pts = {{-100,62},{-100,14},{-75,46},{-50,22},{-25,46},{0,0},{25,46},{50,22},{75,46},{100,14},{100,62}};
        Path2D p = new Path2D.Double();
        for (int i = 0; i < pts.length; i++) {
            double x = cx + pts[i][0] * k, y = top + pts[i][1] * k;
            if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
        }
        p.closePath();
        g.setPaint(new GradientPaint(0, top, GOLD_HI, 0, (float) (top + 62 * k), GOLD_LO));
        g.fill(p);
        // band
        g.setPaint(new GradientPaint(0, (float) (top + 48 * k), GOLD_HI, 0, (float) (top + 70 * k), GOLD));
        g.fill(new RoundRectangle2D.Double(cx - 100 * k, top + 48 * k, 200 * k, 22 * k, 4 * k, 4 * k));
        // pearls on the tips
        g.setColor(SILVER);
        for (int i : new int[]{1, 3, 5, 7, 9}) {
            double r = (i == 5 ? 7 : 6) * k;
            g.fill(new Ellipse2D.Double(cx + pts[i][0] * k - r, top + pts[i][1] * k - r, r * 2, r * 2));
        }
        // blue diamonds on the band
        g.setColor(new Color(60, 90, 230));
        for (int dx : new int[]{-40, 0, 40}) {
            double x = cx + dx * k, y = top + 59 * k, s = 5 * k;
            Path2D d = new Path2D.Double();
            d.moveTo(x, y - s); d.lineTo(x + s * 0.7, y); d.lineTo(x, y + s); d.lineTo(x - s * 0.7, y); d.closePath();
            g.fill(d);
        }
    }

    /** Small-caps title: first letter big, rest smaller, with drop shadow and vertical gradient. */
    private static void drawSmallCaps(Graphics2D g, String text, int cx, int baseline,
                                      int bigSize, int smallSize, boolean silver) {
        Font big = new Font("Georgia", Font.BOLD, bigSize);
        Font small = new Font("Georgia", Font.BOLD, smallSize);
        String up = text.toUpperCase();
        int tracking = 3, total = 0;
        for (int i = 0; i < up.length(); i++) {
            total += g.getFontMetrics(i == 0 ? big : small).charWidth(up.charAt(i)) + tracking;
        }
        total -= tracking;
        int x = cx - total / 2;
        Paint fillPaint = silver
                ? new GradientPaint(0, baseline - bigSize, Color.WHITE, 0, baseline, new Color(170, 176, 226))
                : new GradientPaint(0, baseline - bigSize, GOLD_HI, 0, baseline, GOLD_LO);
        for (int i = 0; i < up.length(); i++) {
            Font f = i == 0 ? big : small;
            g.setFont(f);
            String c = String.valueOf(up.charAt(i));
            g.setColor(new Color(0, 0, 30, 170));
            g.drawString(c, x + 3, baseline + 4);
            g.setPaint(fillPaint);
            g.drawString(c, x, baseline);
            x += g.getFontMetrics(f).charWidth(up.charAt(i)) + tracking;
        }
    }

    /** Thin gold line with a small diamond in the middle. */
    private static void drawOrnament(Graphics2D g, int cx, int y, int half) {
        g.setColor(new Color(GOLD.getRed(), GOLD.getGreen(), GOLD.getBlue(), 160));
        g.fillRect(cx - half, y, half - 12, 1);
        g.fillRect(cx + 12, y, half - 12, 1);
        g.setColor(GOLD);
        Path2D d = new Path2D.Double();
        d.moveTo(cx, y - 6); d.lineTo(cx + 5, y); d.lineTo(cx, y + 6); d.lineTo(cx - 5, y); d.closePath();
        g.fill(d);
    }

    private static void drawCentered(Graphics2D g, String s, int cx, int y) {
        g.drawString(s, cx - g.getFontMetrics().stringWidth(s) / 2, y);
    }
    private static float clamp(double v) { return (float) Math.max(0, Math.min(1, v)); }
    private static float ease(double v)  { return (float) (1 - Math.pow(1 - v, 3)); } // ease-out cubic
    private static void sleep(long ms)   { try { Thread.sleep(ms); } catch (InterruptedException ignored) {} }

    private static BufferedImage loadBackground() {
        String n = "LoadingGame.png";
        try (InputStream in = LoadingSplash.class.getResourceAsStream("/" + n)) {
            if (in != null) return ImageIO.read(in);
        } catch (Exception ignored) {}
        for (String dir : new String[]{"", "assets/", "resources/", "src/"}) {
            File f = new File(dir + n);
            if (f.exists()) {
                try { return ImageIO.read(f); } catch (Exception ignored) {}
            }
        }
        return null; // falls back to a navy gradient
    }

    // Running either class does the same thing: splash -> Create Account screen
    public static void main(String[] args) {
        RoyalGambit.main(args);
    }
}