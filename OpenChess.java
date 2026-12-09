import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Supplier;
import java.util.prefs.Preferences;
import javax.imageio.ImageIO;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;

/**
 * OPEN CHESS clone (Java Swing, no extra libraries, single file).
 *
 * Compile & run:   javac OpenChess.java  &&  java OpenChess
 * From Royal Gambit: call  OpenChess.open(playerName);
 *
 * Everything works: legal moves, check/mate/stalemate, castling, en passant, promotion,
 * clocks, move list with figurines, first/prev/next/last buttons, undo, mirror board,
 * opponent selector (3 built-in bots + local human), captured pieces and material count, PGN copy.
 * Bot chat now pops up over the board (under the opponent's bar) and fades out.
 * NEW: captured pieces play a death animation (tip over, fade, shockwave, dust) and the buttons have hover effects.
 * NEW: bordered name/Elo panels and small bordered clocks inside the crown banners.
 * NEW: bot on the LEFT, player on the RIGHT; name panel fits the name; gold glow on the side whose turn it is.
 * NEW: pieces glide (with a little hop) to their square, Victory/Defeat banner with confetti,
 *      and a Board Theme menu (Classic Wood, Ocean Blue, Emerald, Royal Purple).
 */
@SuppressWarnings("serial")
public class OpenChess extends JFrame {
    private static final long serialVersionUID = 1L;

    // ============================== CONFIG ==============================
    static final int PLAYER_ELO = 473;
    static final int START_TIME_MS = 10 * 60 * 1000;           // 10 minutes each

    static final Color LIGHT_SQ  = new Color(0xD8D8D4);
    static final Color DARK_SQ   = new Color(0x93ABCB);
    static final Color BAR_BG    = new Color(0xE6E6E6);
    static final Color SIDE_BG   = new Color(0xF0F0F0);
    static final Color INK       = new Color(0x1A1A1A);

    static { try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) { } }

    // ============================== PIECES / DRAWING ==============================
    static final int EMPTY = 0, P = 1, N = 2, B = 3, R = 4, Q = 5, K = 6;
    static final char[] LETTER = { ' ', 'P', 'N', 'B', 'R', 'Q', 'K' };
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

    // ---- 3D "turned wood" pieces: shaded lathe-turned parts (curved profiles, rings, beads, details) ----
    static class Part {
        final Shape s, top;
        final double u0, u1;          // horizontal extent (unit coordinates) used for the cylinder shading
        final int kind;               // 0 = shaded body, 1 = flat dark detail, 2 = soft highlight
        Part(Shape s, double u0, double u1, int kind, Shape top) { this.s = s; this.u0 = u0; this.u1 = u1; this.kind = kind; this.top = top; }
    }

    static final Map<Integer, List<Part>> SHAPES = new HashMap<>();
    static final float[] FR = { 0f, 0.28f, 0.55f, 0.82f, 1f };
    static final Color[] WC = { new Color(0x9C8868), new Color(0xFFFBEF), new Color(0xE2D2B0), new Color(0xB09C7A), new Color(0x7A674C) };
    static final Color[] BC = { new Color(0x000000), new Color(0x707070), new Color(0x2A2A2A), new Color(0x0C0C0C), new Color(0x000000) };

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
    static Part lathe(double[][] p) {
        int n = p.length;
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
        l.add(disc(0.84, 0.92, 0.30));
        l.add(disc(0.80, 0.84, 0.265));
    }

    static synchronized List<Part> shape(int type) {
        List<Part> l = SHAPES.get(type);
        if (l != null) return l;
        l = new ArrayList<>();
        plinth(l);
        switch (type) {
            case P:
                // pawn copied from the reference screenshot: round head, dark gap, stacked collar rings,
                // slim waist flaring into a concave body, a ring band above the wide turned base
                l.add(lathe(new double[][] { { 0.38, 0.06 }, { 0.47, 0.065 }, { 0.58, 0.085 }, { 0.68, 0.125 }, { 0.75, 0.19 }, { 0.80, 0.25 } }));
                l.add(disc(0.745, 0.785, 0.215));                                    // ring band above the base
                l.add(disc(0.44, 0.485, 0.165));                                     // lower collar
                l.add(disc(0.415, 0.44, 0.125));                                     // upper collar
                l.add(detail(new Ellipse2D.Double(0.5 - 0.07, 0.396, 0.14, 0.02)));  // dark gap under the head
                l.add(ball(0.5, 0.26, 0.135));                                       // head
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
                // --- ears (behind the head) ---
                Path2D ear2 = new Path2D.Double();
                ear2.moveTo(0.40, 0.20); ear2.quadTo(0.40, 0.10, 0.45, 0.055); ear2.quadTo(0.51, 0.10, 0.52, 0.20); ear2.closePath();
                l.add(new Part(ear2, 0.40, 0.52, 0, null));
                Path2D ear1 = new Path2D.Double();
                ear1.moveTo(0.29, 0.22); ear1.quadTo(0.29, 0.10, 0.34, 0.035); ear1.quadTo(0.42, 0.09, 0.44, 0.20); ear1.closePath();
                l.add(new Part(ear1, 0.29, 0.44, 0, null));
                Path2D earIn = new Path2D.Double();
                earIn.moveTo(0.32, 0.19); earIn.quadTo(0.32, 0.11, 0.345, 0.075); earIn.quadTo(0.39, 0.11, 0.40, 0.19); earIn.closePath();
                l.add(detail(earIn));

                // --- head and neck silhouette, facing left ---
                l.add(new Part(smooth(new double[][] {
                        { 0.27, 0.80 }, { 0.27, 0.70 }, { 0.32, 0.62 }, { 0.37, 0.55 }, { 0.33, 0.505 }, { 0.25, 0.50 },
                        { 0.17, 0.49 }, { 0.125, 0.45 }, { 0.115, 0.395 }, { 0.14, 0.34 }, { 0.19, 0.285 }, { 0.25, 0.235 },
                        { 0.31, 0.17 }, { 0.40, 0.155 }, { 0.50, 0.17 }, { 0.60, 0.23 }, { 0.67, 0.32 }, { 0.72, 0.43 },
                        { 0.75, 0.55 }, { 0.75, 0.67 }, { 0.76, 0.80 } }), 0.11, 0.78, 0, null));

                // --- mane: scalloped locks along the back of the neck ---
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

                // --- forelock falling over the forehead ---
                l.add(strand(0.33, 0.16, 0.31, 0.22, 0.27, 0.28, 0.014));
                l.add(strand(0.38, 0.17, 0.36, 0.24, 0.33, 0.31, 0.012));

                // --- face details ---
                l.add(strand(0.17, 0.275, 0.21, 0.245, 0.27, 0.265, 0.009));                  // brow
                l.add(detail(new Ellipse2D.Double(0.205, 0.295, 0.055, 0.034)));              // eye
                l.add(glow(0.225, 0.298, 0.014, 0.012));                                      // eye sparkle
                l.add(detail(new Ellipse2D.Double(0.128, 0.385, 0.024, 0.036)));              // nostril
                l.add(strand(0.205, 0.33, 0.235, 0.40, 0.205, 0.48, 0.016));                  // noseband
                Path2D mouth = new Path2D.Double();
                mouth.moveTo(0.14, 0.455); mouth.quadTo(0.21, 0.485, 0.29, 0.47);
                mouth.lineTo(0.29, 0.483); mouth.quadTo(0.21, 0.50, 0.135, 0.468);
                mouth.closePath();
                l.add(detail(mouth));
                l.add(strand(0.30, 0.33, 0.37, 0.40, 0.35, 0.50, 0.011));                     // cheek line

                // --- soft highlights on forehead, neck and muzzle ---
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
                    l.add(strand(0.43, 0.25, 0.43, 0.29, 0.44, 0.33, 0.008));
                    l.add(strand(0.50, 0.25, 0.50, 0.29, 0.50, 0.34, 0.008));
                    l.add(strand(0.57, 0.25, 0.57, 0.29, 0.56, 0.33, 0.008));
                } else {
                    l.add(lathe(new double[][] { { 0.075, 0.04 }, { 0.10, 0.075 }, { 0.14, 0.11 }, { 0.19, 0.13 } }));
                    l.add(block(0.468, 0.005, 0.064, 0.115));
                    l.add(block(0.42, 0.035, 0.16, 0.05));
                    l.add(strand(0.43, 0.25, 0.43, 0.29, 0.44, 0.33, 0.008));
                    l.add(strand(0.50, 0.25, 0.50, 0.29, 0.50, 0.34, 0.008));
                    l.add(strand(0.57, 0.25, 0.57, 0.29, 0.56, 0.33, 0.008));
                }
                break;
            }
            default:
        }
        SHAPES.put(type, l);
        return l;
    }

    /** Optional piece photos: put piece_wp.png, piece_bn.png ... next to the program (w/b + p n b r q k). */
    static BufferedImage pieceImage(int type, boolean white) {
        String name = "piece_" + (white ? "w" : "b") + Character.toLowerCase(LETTER[type]);
        String key = "piece:" + name;
        if (AV_CACHE.containsKey(key)) return AV_CACHE.get(key);
        BufferedImage img = null;
        try {
            File f = new File(name + ".png");
            if (f.exists()) img = ImageIO.read(f);
        } catch (IOException ignored) { }
        AV_CACHE.put(key, img);
        return img;
    }

    /** Draws a 3D-style piece (ivory white / glossy black) inside a size x size box. */
    static void drawPiece(Graphics2D g, int type, boolean white, double x, double y, double size) {
        drawPiece(g, type, white, x, y, size, true);
    }

    static void drawPiece(Graphics2D g, int type, boolean white, double x, double y, double size, boolean shadow) {
        BufferedImage pic = pieceImage(type, white);
        if (pic != null) {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.drawImage(pic, (int) Math.round(x), (int) Math.round(y), (int) Math.round(size), (int) Math.round(size), null);
            return;
        }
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

    static final int TS = 48;                                       // texture pixels per board square
    static final double[] HF = { 0, 0.80, 0.92, 0.96, 0.90, 1.0, 1.0 };   // piece height factors (pawn shortest, king tallest)

    static Path2D poly(double[]... p) {
        Path2D path = new Path2D.Double();
        path.moveTo(p[0][0], p[0][1]);
        for (int i = 1; i < p.length; i++) path.lineTo(p[i][0], p[i][1]);
        path.closePath();
        return path;
    }

    // ============================== AVATARS / PROFILES / BOT CHAT TEXT ==============================
    static final Preferences PREFS = Preferences.userNodeForPackage(OpenChess.class);
    static final Map<String, BufferedImage> AV_CACHE = new HashMap<>();
    static final Random CHAT_RND = new Random();
    static final Map<String, String[]> LINES = new HashMap<>();
    static void lines(String key, String... v) { LINES.put(key, v); }

    static {
        // personal lines: category|bot name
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
        // shared in-game lines
        lines("botMove", "Sometimes the right move is not pretty.", "I like where this is going.", "Your move.", "Hmm, interesting position.", "Let's see how you handle this.");
        lines("playerMove", "Interesting choice.", "Hmm, I did not expect that.", "Bold.", "Are you sure about that?", "Smart, how are you so smart?");
        lines("botCapture", "Thank you for the piece.", "I'll take that.", "Was that piece important?", "Sorry, I could not resist.", "Do not try to bribe my rooks, they are loyal to me.");
        lines("playerCapture", "Hey, that was mine!", "Ouch.", "Fine, take it. I have more.", "This is ugly. My mother would be disappointed.", "Okay, that one hurt.");
        lines("checkByBot", "Check! Better move your king.", "Your king looks nervous.", "Knock knock. Check.");
        lines("checkByPlayer", "Check?! Rude.", "Hm, my king is in danger.", "You are getting dangerous.");
        // replies that match what the player said: "msg|<text>" (general) and "msg|<text>|<bot>" (personal)
        lines("msg|Good luck!", "Thanks, you too!", "Good luck to you as well!", "May the best player win.");
        lines("msg|Good luck!|Stockfish (Bot)", "Luck is for the unprepared.", "Thanks. I won't need it.");
        lines("msg|Good luck!|Rookie (Bot)", "Thank you! I'll need it!", "You too! Please be nice to my pawns.");
        lines("msg|Good luck!|Master (Bot)", "Luck favors the prepared.", "Skill matters more. Begin.");
        lines("msg|Have fun!", "I will, thanks!", "Always. Let's play!", "Fun is guaranteed.");
        lines("msg|Nice move!", "Thanks, I try.", "I have more where that came from.", "Wait until you see the next one.");
        lines("msg|Nice move!|Rookie (Bot)", "Really? I just guessed!", "Thank you! I did not know it was good!");
        lines("msg|Well played!", "Thank you, but it's not over yet.", "You too, good game so far.", "Appreciated. Keep going.");
        lines("msg|Good game!", "Good game! Thanks for playing.", "GG, well fought.", "Thanks, that was fun.");
        lines("msg|Thanks!", "You're welcome!", "Anytime.", "No problem.");
        lines("msg|Oops!", "Everyone makes mistakes.", "Don't worry about it.", "I noticed. Thank you.");
        lines("msg|Hurry up!", "Good moves take time.", "Patience. The clock runs for both of us.", "I'm thinking, I promise.");
        lines("msg|Hurry up!|Master (Bot)", "Haste is the enemy of good chess.", "A hurried mind loses games.");
        lines("msg|Think carefully", "Always do.", "Hmm, now I'm nervous.", "I will consider every option.");
        lines("msg|Rematch?", "Anytime! Press New Game.", "Sure, bring it on.", "Gladly. I'll be ready.");
        lines("msg|Rematch?|Stockfish (Bot)", "Another loss for you? Gladly.", "Sure. Same result, probably.");
    }

    /** Picks a random chat line for this bot and category (personal first, then shared). */
    static String lastSaid = "";
    static String say(String botName, String cat) {
        String[] a = LINES.get(cat + "|" + botName);
        if (a == null) a = LINES.get(cat);
        if (a == null) return null;
        String s = a[CHAT_RND.nextInt(a.length)];
        for (int i = 0; i < 6 && a.length > 1 && s.equals(lastSaid); i++) s = a[CHAT_RND.nextInt(a.length)];   // no immediate repeats
        lastSaid = s;
        return s;
    }

    static List<String> wrap(String t, FontMetrics fm, int maxW) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : t.split(" ")) {
            String test = line.length() == 0 ? word : line + " " + word;
            if (fm.stringWidth(test) > maxW && line.length() > 0) { out.add(line.toString()); line = new StringBuilder(word); }
            else line = new StringBuilder(test);
        }
        if (line.length() > 0) out.add(line.toString());
        return out;
    }

    /** Optional photo: put avatar_<name>.png next to the program (e.g. avatar_andy.png, avatar_stockfish_bot.png). */
    static BufferedImage avatarImage(String key) {
        if (AV_CACHE.containsKey(key)) return AV_CACHE.get(key);
        BufferedImage img = null;
        try {
            File f = new File("avatar_" + key.toLowerCase().replaceAll("[^a-z0-9]+", "_").replaceAll("^_|_$", "") + ".png");
            if (f.exists()) img = ImageIO.read(f);
        } catch (IOException ignored) { }
        AV_CACHE.put(key, img);
        return img;
    }

    /** Optional background picture: put backgroundv1.jpg (or .png / .jpeg) next to the program. */
    static BufferedImage backgroundImage() {
        if (AV_CACHE.containsKey("bg")) return AV_CACHE.get("bg");
        BufferedImage img = null;
        File[] fs = new File(".").listFiles();                  // case-insensitive, so BackGroundv1.jpg works too
        if (fs != null) {
            search:
            for (String base : new String[] { "backgroundv1", "background" }) {
                for (File f : fs) {
                    String n = f.getName().toLowerCase();
                    if (n.equals(base + ".jpg") || n.equals(base + ".jpeg") || n.equals(base + ".png")) {
                        try { img = ImageIO.read(f); } catch (IOException ignored) { }
                        if (img != null) break search;
                    }
                }
            }
        }
        AV_CACHE.put("bg", img);
        return img;
    }

    /** Rounded profile picture: your PNG if present, otherwise a generated avatar. */
    static void drawAvatar(Graphics2D g, String key, int x, int y, int size) {
        Shape clip = new Ellipse2D.Float(x, y, size, size);
        Shape old = g.getClip();
        g.clip(clip);
        BufferedImage img = avatarImage(key);
        if (img != null) {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.drawImage(img, x, y, size, size, null);
        } else {
            Color c1 = Color.getHSBColor((Math.abs(key.hashCode()) % 360) / 360f, 0.45f, 0.78f);
            g.setPaint(new GradientPaint(x, y, c1, x, y + size, c1.darker()));
            g.fillRect(x, y, size, size);
            g.setColor(new Color(255, 255, 255, 225));
            double hr = size * 0.2;
            g.fill(new Ellipse2D.Double(x + size / 2.0 - hr, y + size * 0.18, hr * 2, hr * 2));
            g.fill(new Ellipse2D.Double(x + size * 0.18, y + size * 0.62, size * 0.64, size * 0.8));
        }
        g.setClip(old);
        g.setColor(new Color(255, 255, 255, 230));
        g.setStroke(new BasicStroke(2.4f));
        g.draw(clip);
    }

    // ============================== SOUND EFFECTS (generated in code, no files) ==============================
    static class Sfx {
        static final int MOVE = 0, PAWN = 1, CAPTURE = 2, CHECK = 3, END = 4;
        static volatile boolean enabled = true;
        static volatile boolean metal = false;          // pawn sound style: false = wood, true = metal
        static final float RATE = 44100f;
        static final AudioFormat FMT = new AudioFormat(RATE, 16, 1, true, false);
        static final byte[][] DATA = new byte[5][];
        static final java.util.concurrent.ExecutorService POOL = java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "sfx");
            t.setDaemon(true);
            return t;
        });

        static double[] part(int ms, double f, double noise, double decay, double vol) {
            int n = (int) (RATE * ms / 1000);
            double[] o = new double[n];
            Random r = new Random(7);
            for (int i = 0; i < n; i++) {
                double t = i / (double) RATE;
                double env = Math.exp(-t * decay) * Math.min(1.0, i / 40.0);
                double tone = Math.sin(2 * Math.PI * f * t) + 0.4 * Math.sin(2 * Math.PI * f * 2.01 * t);
                o[i] = vol * env * ((1 - noise) * tone / 1.4 + noise * (r.nextDouble() * 2 - 1));
            }
            return o;
        }

        /** Struck-object sound: several inharmonic partials (higher ones fade faster) plus a short click. */
        static double[] hit(int ms, double[] freq, double[] amp, double decay, double click, double vol) {
            int n = (int) (RATE * ms / 1000);
            double[] o = new double[n];
            double sum = 0;
            for (double a : amp) sum += a;
            Random r = new Random(11);
            for (int i = 0; i < n; i++) {
                double t = i / (double) RATE;
                double tone = 0;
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

        static synchronized void setMetal(boolean m) { metal = m; DATA[PAWN] = null; }

        static byte[] pcm(double[]... parts) {
            int n = 0;
            for (double[] p : parts) n += p.length;
            byte[] out = new byte[n * 2];
            int k = 0;
            for (double[] p : parts) {
                for (double v : p) {
                    short s = (short) Math.max(-32767, Math.min(32767, v * 32767));
                    out[k++] = (byte) (s & 0xFF);
                    out[k++] = (byte) ((s >> 8) & 0xFF);
                }
            }
            return out;
        }

        static synchronized byte[] data(int kind) {
            if (DATA[kind] == null) {
                switch (kind) {
                    case MOVE:    DATA[kind] = pcm(part(110, 190, 0.55, 38, 0.7)); break;
                    case PAWN:    DATA[kind] = pcm(metal ? metalHit() : woodHit()); break;
                    case CAPTURE: DATA[kind] = pcm(part(190, 120, 0.70, 24, 0.95)); break;
                    case CHECK:   DATA[kind] = pcm(part(130, 880, 0, 16, 0.5), part(200, 1175, 0, 12, 0.5)); break;
                    default:      DATA[kind] = pcm(part(220, 660, 0, 9, 0.5), part(220, 523, 0, 9, 0.5), part(380, 392, 0, 6, 0.5));
                }
            }
            return DATA[kind];
        }

        static void play(int kind) {
            if (!enabled) return;
            POOL.execute(() -> {
                try {
                    byte[] d = data(kind);
                    Clip c = AudioSystem.getClip();
                    c.open(FMT, d, 0, d.length);
                    c.addLineListener(ev -> { if (ev.getType() == LineEvent.Type.STOP) c.close(); });
                    c.start();
                } catch (Exception ignored) { }
            });
        }
    }

    // ============================== CHESS RULES ==============================
    static class Move {
        final int from, to, promo;
        Move(int f, int t, int p) { from = f; to = t; promo = p; }
    }

    static class MoveRec {
        final Move m; final String san; final int piece; final boolean white;
        MoveRec(Move m, String san, int piece, boolean white) { this.m = m; this.san = san; this.piece = piece; this.white = white; }
        String shown() { return "KQRBN".indexOf(san.charAt(0)) >= 0 ? san.substring(1) : san; }
    }

    static final int[][] KN = { { 1, 2 }, { 2, 1 }, { -1, 2 }, { -2, 1 }, { 1, -2 }, { 2, -1 }, { -1, -2 }, { -2, -1 } };
    static final int[][] KG = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 }, { 1, 1 }, { 1, -1 }, { -1, 1 }, { -1, -1 } };

    static class Position {
        final int[] b = new int[64];            // index = row*8+col, row 0 = rank 8. + white, - black
        boolean white = true;
        boolean[] castle = { true, true, true, true };   // WK, WQ, BK, BQ
        int ep = -1, half = 0, full = 1;

        static Position start() {
            Position p = new Position();
            int[] back = { R, N, B, Q, K, B, N, R };
            for (int c = 0; c < 8; c++) {
                p.b[c] = -back[c]; p.b[8 + c] = -P; p.b[48 + c] = P; p.b[56 + c] = back[c];
            }
            return p;
        }
        Position copy() {
            Position p = new Position();
            System.arraycopy(b, 0, p.b, 0, 64);
            p.white = white; p.castle = castle.clone(); p.ep = ep; p.half = half; p.full = full;
            return p;
        }
        String key() {
            StringBuilder sb = new StringBuilder();
            for (int v : b) sb.append((char) ('a' + v + 6));
            sb.append(white).append(castle[0]).append(castle[1]).append(castle[2]).append(castle[3]).append(ep);
            return sb.toString();
        }
        int kingSq(boolean w) {
            int k = w ? K : -K;
            for (int i = 0; i < 64; i++) if (b[i] == k) return i;
            return -1;
        }
        boolean inCheck(boolean w) { int k = kingSq(w); return k >= 0 && attacked(k, !w); }

        boolean attacked(int sq, boolean byWhite) {
            int r = sq / 8, c = sq % 8, s = byWhite ? 1 : -1;
            int pr = r + (byWhite ? 1 : -1);
            for (int dc = -1; dc <= 1; dc += 2) {
                int pc = c + dc;
                if (pr >= 0 && pr < 8 && pc >= 0 && pc < 8 && b[pr * 8 + pc] == s * P) return true;
            }
            for (int[] d : KN) {
                int rr = r + d[0], cc = c + d[1];
                if (rr >= 0 && rr < 8 && cc >= 0 && cc < 8 && b[rr * 8 + cc] == s * N) return true;
            }
            for (int[] d : KG) {
                int rr = r + d[0], cc = c + d[1];
                if (rr >= 0 && rr < 8 && cc >= 0 && cc < 8 && b[rr * 8 + cc] == s * K) return true;
            }
            for (int i = 0; i < 8; i++) {
                boolean diag = i >= 4;
                int rr = r + KG[i][0], cc = c + KG[i][1];
                while (rr >= 0 && rr < 8 && cc >= 0 && cc < 8) {
                    int v = b[rr * 8 + cc];
                    if (v != 0) {
                        if (v * s > 0) {
                            int t = Math.abs(v);
                            if (t == Q || (diag && t == B) || (!diag && t == R)) return true;
                        }
                        break;
                    }
                    rr += KG[i][0]; cc += KG[i][1];
                }
            }
            return false;
        }

        static void add(List<Move> m, int f, int t, boolean promo) {
            if (promo) { for (int p : new int[] { Q, R, B, N }) m.add(new Move(f, t, p)); }
            else m.add(new Move(f, t, 0));
        }

        List<Move> pseudo() {
            List<Move> m = new ArrayList<>(48);
            int s = white ? 1 : -1;
            for (int sq = 0; sq < 64; sq++) {
                int v = b[sq];
                if (v * s <= 0) continue;
                int t = Math.abs(v), r = sq / 8, c = sq % 8;
                if (t == P) {
                    int dir = white ? -1 : 1, r1 = r + dir;
                    if (r1 < 0 || r1 > 7) continue;
                    boolean promo = r1 == (white ? 0 : 7);
                    if (b[r1 * 8 + c] == 0) {
                        add(m, sq, r1 * 8 + c, promo);
                        if (r == (white ? 6 : 1) && b[(r + 2 * dir) * 8 + c] == 0) m.add(new Move(sq, (r + 2 * dir) * 8 + c, 0));
                    }
                    for (int dc = -1; dc <= 1; dc += 2) {
                        int cc = c + dc;
                        if (cc < 0 || cc > 7) continue;
                        int to = r1 * 8 + cc;
                        if (b[to] * s < 0) add(m, sq, to, promo);
                        else if (to == ep) m.add(new Move(sq, to, 0));
                    }
                } else if (t == N || t == K) {
                    for (int[] d : (t == N ? KN : KG)) {
                        int rr = r + d[0], cc = c + d[1];
                        if (rr < 0 || rr > 7 || cc < 0 || cc > 7) continue;
                        int to = rr * 8 + cc;
                        if (b[to] * s <= 0) m.add(new Move(sq, to, 0));
                    }
                } else {
                    int i0 = t == B ? 4 : 0, i1 = t == R ? 4 : 8;
                    for (int i = i0; i < i1; i++) {
                        int rr = r + KG[i][0], cc = c + KG[i][1];
                        while (rr >= 0 && rr < 8 && cc >= 0 && cc < 8) {
                            int to = rr * 8 + cc;
                            if (b[to] * s > 0) break;
                            m.add(new Move(sq, to, 0));
                            if (b[to] != 0) break;
                            rr += KG[i][0]; cc += KG[i][1];
                        }
                    }
                }
            }
            int kr = white ? 60 : 4;
            if (b[kr] == s * K && !attacked(kr, !white)) {
                if (castle[white ? 0 : 2] && b[kr + 1] == 0 && b[kr + 2] == 0 && b[kr + 3] == s * R
                        && !attacked(kr + 1, !white) && !attacked(kr + 2, !white)) m.add(new Move(kr, kr + 2, 0));
                if (castle[white ? 1 : 3] && b[kr - 1] == 0 && b[kr - 2] == 0 && b[kr - 3] == 0 && b[kr - 4] == s * R
                        && !attacked(kr - 1, !white) && !attacked(kr - 2, !white)) m.add(new Move(kr, kr - 2, 0));
            }
            return m;
        }

        List<Move> legal() {
            List<Move> out = new ArrayList<>();
            for (Move m : pseudo()) {
                Position q = copy();
                q.apply(m);
                if (!q.inCheck(white)) out.add(m);
            }
            return out;
        }

        boolean isCapture(Move m) {
            return b[m.to] != 0 || (Math.abs(b[m.from]) == P && m.to == ep && m.from % 8 != m.to % 8);
        }

        void apply(Move m) {
            int v = b[m.from], t = Math.abs(v), s = white ? 1 : -1;
            boolean cap = b[m.to] != 0;
            if (t == P && m.to == ep && !cap && m.from % 8 != m.to % 8) { b[(m.from / 8) * 8 + m.to % 8] = 0; cap = true; }
            b[m.to] = v; b[m.from] = 0;
            if (m.promo != 0) b[m.to] = s * m.promo;
            if (t == K && Math.abs(m.to - m.from) == 2) {
                if (m.to > m.from) { b[m.to - 1] = b[m.to + 1]; b[m.to + 1] = 0; }
                else { b[m.to + 1] = b[m.to - 2]; b[m.to - 2] = 0; }
            }
            if (t == K) { if (white) { castle[0] = false; castle[1] = false; } else { castle[2] = false; castle[3] = false; } }
            if (m.from == 63 || m.to == 63) castle[0] = false;
            if (m.from == 56 || m.to == 56) castle[1] = false;
            if (m.from == 7 || m.to == 7) castle[2] = false;
            if (m.from == 0 || m.to == 0) castle[3] = false;
            ep = (t == P && Math.abs(m.to - m.from) == 16) ? (m.from + m.to) / 2 : -1;
            half = (t == P || cap) ? 0 : half + 1;
            if (!white) full++;
            white = !white;
        }

        boolean insufficient() {
            int minors = 0;
            for (int v : b) {
                int t = Math.abs(v);
                if (t == P || t == R || t == Q) return false;
                if (t == N || t == B) minors++;
            }
            return minors <= 1;
        }
    }

    static String sqName(int sq) { return "" + (char) ('a' + sq % 8) + (char) ('8' - sq / 8); }

    /** Standard algebraic notation, without the +/# suffix. */
    static String san(Position p, Move m, List<Move> legal) {
        int t = Math.abs(p.b[m.from]);
        if (t == K && Math.abs(m.to - m.from) == 2) return m.to > m.from ? "O-O" : "O-O-O";
        boolean cap = p.isCapture(m);
        StringBuilder sb = new StringBuilder();
        if (t == P) {
            if (cap) sb.append((char) ('a' + m.from % 8)).append('x');
            sb.append(sqName(m.to));
            if (m.promo != 0) sb.append('=').append(LETTER[m.promo]);
        } else {
            sb.append(LETTER[t]);
            boolean amb = false, sameFile = false, sameRank = false;
            for (Move o : legal) {
                if (o.from != m.from && o.to == m.to && Math.abs(p.b[o.from]) == t) {
                    amb = true;
                    if (o.from % 8 == m.from % 8) sameFile = true;
                    if (o.from / 8 == m.from / 8) sameRank = true;
                }
            }
            if (amb) {
                if (!sameFile) sb.append((char) ('a' + m.from % 8));
                else if (!sameRank) sb.append((char) ('8' - m.from / 8));
                else sb.append(sqName(m.from));
            }
            if (cap) sb.append('x');
            sb.append(sqName(m.to));
        }
        return sb.toString();
    }

    // ============================== BOT ENGINE ==============================
    static class Opp {
        final String name, bio; final int elo, depth, noise; final boolean human;
        Opp(String n, int e, int d, int z, boolean h, String b) { name = n; elo = e; depth = d; noise = z; human = h; bio = b; }
        @Override public String toString() { return name; }
    }
    static final Opp[] OPPS = {
        new Opp("Stockfish (Bot)", 800, 2, 40, false, "Calm, calculating, and a little smug."),
        new Opp("Rookie (Bot)", 400, 1, 150, false, "Just learned how the knight moves. Very friendly."),
        new Opp("Master (Bot)", 1600, 3, 0, false, "Plays slow, thinks deep, forgives nothing."),
        new Opp("Human (Local)", 0, 0, 0, true, "A friend sitting next to you.")
    };

    static class Engine {
        static final int[] VAL = { 0, 100, 320, 330, 500, 900, 0 };
        static final int INF = 1_000_000, MATE = 100_000;
        static final Random RND = new Random();

        static int center(int r, int c) { return (7 - Math.max(Math.abs(2 * r - 7), Math.abs(2 * c - 7))) / 2; }

        static int eval(Position p) {
            int s = 0;
            for (int sq = 0; sq < 64; sq++) {
                int v = p.b[sq];
                if (v == 0) continue;
                int t = Math.abs(v), r = sq / 8, c = sq % 8, val = VAL[t];
                if (t == P) val += (v > 0 ? 6 - r : r - 1) * 6 + center(r, c) * 2;
                else if (t == N || t == B) val += center(r, c) * 6;
                else if (t == Q) val += center(r, c);
                s += v > 0 ? val : -val;
            }
            return p.white ? s : -s;
        }
        static int score(Position p, Move m) {
            int s = 0;
            if (p.isCapture(m)) { int cap = Math.abs(p.b[m.to]); if (cap == 0) cap = P; s = 10 * VAL[cap] - VAL[Math.abs(p.b[m.from])] / 10; }
            if (m.promo != 0) s += VAL[m.promo];
            return s;
        }
        static void order(List<Move> ms, Position p) { ms.sort((a, b) -> score(p, b) - score(p, a)); }

        static int quiesce(Position p, int alpha, int beta, int qd) {
            int stand = eval(p);
            if (stand >= beta) return beta;
            if (stand > alpha) alpha = stand;
            if (qd == 0) return alpha;
            List<Move> caps = new ArrayList<>();
            for (Move m : p.pseudo()) if (p.isCapture(m)) caps.add(m);
            order(caps, p);
            for (Move m : caps) {
                Position q = p.copy();
                q.apply(m);
                if (q.inCheck(p.white)) continue;
                int sc = -quiesce(q, -beta, -alpha, qd - 1);
                if (sc >= beta) return beta;
                if (sc > alpha) alpha = sc;
            }
            return alpha;
        }
        static int search(Position p, int depth, int alpha, int beta, int ply) {
            if (depth <= 0) return quiesce(p, alpha, beta, 4);
            List<Move> ms = p.legal();
            if (ms.isEmpty()) return p.inCheck(p.white) ? -MATE + ply : 0;
            order(ms, p);
            for (Move m : ms) {
                Position q = p.copy();
                q.apply(m);
                int sc = -search(q, depth - 1, -beta, -alpha, ply + 1);
                if (sc >= beta) return beta;
                if (sc > alpha) alpha = sc;
            }
            return alpha;
        }
        static Move best(Position p, int depth, int noise) {
            List<Move> ms = p.legal();
            if (ms.isEmpty()) return null;
            Move bm = ms.get(0);
            int bs = -INF * 2;
            for (Move m : ms) {
                Position q = p.copy();
                q.apply(m);
                int sc = -search(q, depth - 1, -INF, INF, 1);
                if (noise > 0) sc += RND.nextInt(noise * 2 + 1) - noise;
                if (sc > bs) { bs = sc; bm = m; }
            }
            return bm;
        }
    }

    // ============================== GAME STATE ==============================
    final String playerName;
    final List<Position> positions = new ArrayList<>();
    final List<MoveRec> recs = new ArrayList<>();
    int view = 0, gameId = 0;
    boolean flipped = false, over = false, thinking = false, clockStarted = false, ignoreCombo = false;
    String result = "*";
    Opp opp = OPPS[0];
    final long[] clock = { START_TIME_MS, START_TIME_MS };     // [0] white, [1] black
    long lastTick = System.currentTimeMillis();
    int lastChatPly = -10;

    // ---- loading intro: blurred screen while the pieces drop onto the board one by one ----
    static final int INTRO_PLACE_MS = 85;        // delay between two pieces
    static final int INTRO_DROP_MS = 380;        // how long one piece takes to fall in
    static final int INTRO_TOTAL = 4200;         // whole intro, including the fade-out
    static final int INTRO_FADE = 700;           // the blur fades away during the last part
    long introT0 = 0;
    boolean introOn = false;                     // loading screen disabled (set to true and call startIntro() to bring it back)
    final javax.swing.Timer introTimer = new javax.swing.Timer(33, e -> introTick());

    void introTick() {
        if (introT0 > 0 && System.currentTimeMillis() - introT0 >= INTRO_TOTAL) {
            introOn = false;
            introTimer.stop();
        }
        board.repaint();
        chat.repaint();
        topBar.repaint();
        bottomBar.repaint();
    }

    void startIntro() {
        introT0 = System.currentTimeMillis();
        introTimer.start();
    }

    // ---- UI pieces ----
    final BoardPanel board = new BoardPanel();
    final ChatPanel chat = new ChatPanel();
    PlayerBar topBar, bottomBar;
    JPanel sidePanel, tools;
    JScrollPane histPane;
    EdgeTab edgeTab;
    final JList<Integer> list = new JList<>();
    JButton bFirst, bPrev, bNext, bLast;
    JComboBox<Opp> combo;
    final javax.swing.Timer tick = new javax.swing.Timer(100, e -> onTick());

    Position cur() { return positions.get(positions.size() - 1); }

    // ============================== GAME FLOW ==============================
    void newGame() {
        gameId++;
        thinking = false; over = false; clockStarted = false; result = "*";
        positions.clear(); recs.clear();
        positions.add(Position.start());
        view = 0;
        clock[0] = clock[1] = START_TIME_MS;
        board.clearSel();
        board.animFrom = board.animTo = -1;
        board.deaths.clear();
        chat.clear();
        lastChatPly = -10;
        refreshAll();
        botSay(say(opp.name, "greet"), 700);
    }

    boolean confirmAbandon() {
        if (over || recs.isEmpty()) return true;
        return JOptionPane.showConfirmDialog(this, "Abandon the current game?", "Open Chess",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    /** Called when the player moves from a rewound position: drops the later moves and continues from here. */
    void branchHere() {
        if (view >= positions.size() - 1) return;
        gameId++; thinking = false;                              // cancel any bot move that is still being calculated
        while (positions.size() - 1 > view) { positions.remove(positions.size() - 1); recs.remove(recs.size() - 1); }
        over = false; result = "*";
        for (int i = 0; i < 2; i++) if (clock[i] <= 0) clock[i] = 60_000;   // give a flagged clock a little time back
        lastTick = System.currentTimeMillis();
        chat.clear();
    }

    void playMove(Move m) {
        Position p = cur();
        boolean cap = p.isCapture(m);
        if (cap) {   // en passant removes the pawn beside the destination, not on it
            int victimSq = (Math.abs(p.b[m.from]) == P && p.b[m.to] == 0) ? (m.from / 8) * 8 + m.to % 8 : m.to;
            board.addDeath(Math.abs(p.b[victimSq]), p.b[victimSq] > 0, victimSq);
        }
        String s = san(p, m, p.legal());
        Position q = p.copy();
        q.apply(m);
        boolean chk = q.inCheck(q.white);
        List<Move> next = q.legal();
        if (chk) s += next.isEmpty() ? "#" : "+";
        recs.add(new MoveRec(m, s, Math.abs(p.b[m.from]), p.white));
        positions.add(q);
        view = positions.size() - 1;
        board.startSlide(m.from, m.to);                          // the moved piece glides to its new square
        if (!clockStarted) { clockStarted = true; lastTick = System.currentTimeMillis(); }

        String msg = null, res = "1/2-1/2";
        if (next.isEmpty()) {
            if (chk) { msg = (p.white ? "White" : "Black") + " wins by checkmate"; res = p.white ? "1-0" : "0-1"; }
            else msg = "Draw by stalemate";
        } else if (q.half >= 100) msg = "Draw by the fifty-move rule";
        else if (q.insufficient()) msg = "Draw by insufficient material";
        else {
            int reps = 0; String k = q.key();
            for (Position x : positions) if (x.key().equals(k)) reps++;
            if (reps >= 3) msg = "Draw by threefold repetition";
        }
        board.clearSel();
        Sfx.play(msg != null ? Sfx.END : chk ? Sfx.CHECK : cap ? Sfx.CAPTURE : Math.abs(p.b[m.from]) == P ? Sfx.PAWN : Sfx.MOVE);
        if (msg != null) { endGame(msg, res); return; }
        chatAfterMove(p.white, cap, chk);
        refreshAll();
        maybeBotMove();
    }

    void endGame(String msg, String res) {
        over = true; result = res;
        recordResult(res);
        refreshAll();
        botSay(say(opp.name, res.equals("1-0") ? "lose" : res.equals("0-1") ? "win" : "draw"), 350);
        boolean draw = res.equals("1/2-1/2");
        boolean win = !draw && !opp.human && res.equals("1-0");
        String title = draw ? "DRAW" : opp.human ? (res.equals("1-0") ? "WHITE WINS" : "BLACK WINS") : win ? "VICTORY!" : "DEFEAT";
        chat.showBanner(title, msg, win || (opp.human && !draw));
    }

    void maybeBotMove() {
        if (over || opp.human || cur().white) return;           // the bot always plays Black
        final int id = gameId;
        final Position snap = cur().copy();
        final Opp o = opp;
        thinking = true;
        new SwingWorker<Move, Void>() {
            @Override protected Move doInBackground() throws Exception {
                long start = System.currentTimeMillis();
                Move m = Engine.best(snap, o.depth, o.noise);
                // pretend to think so the bot's clock visibly counts down (Rookie ~1-2s, Stockfish ~1.5-4s, Master ~2-6s)
                long target = 700L * o.depth + Engine.RND.nextInt(1500 * o.depth);
                long left = target - (System.currentTimeMillis() - start);
                if (left > 0) Thread.sleep(left);
                return m;
            }
            @Override protected void done() {
                if (id != gameId) return;
                thinking = false;
                try { Move m = get(); if (m != null && !over) { view = positions.size() - 1; playMove(m); } } catch (Exception ignored) { }
            }
        }.execute();
    }

    void undo() {
        if (recs.isEmpty()) return;
        gameId++; thinking = false; over = false; result = "*";
        chat.clear();
        board.deaths.clear();
        board.animFrom = board.animTo = -1;
        int n = opp.human ? 1 : (cur().white ? 2 : 1);
        n = Math.min(n, recs.size());
        for (int i = 0; i < n; i++) { recs.remove(recs.size() - 1); positions.remove(positions.size() - 1); }
        view = positions.size() - 1;
        board.clearSel();
        refreshAll();
        maybeBotMove();
    }

    void resign() {
        if (over || recs.isEmpty()) return;
        if (JOptionPane.showConfirmDialog(this, "Resign this game?", "Open Chess",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) != JOptionPane.YES_OPTION) return;
        gameId++; thinking = false;
        boolean whiteResigns = opp.human ? cur().white : true;
        endGame((whiteResigns ? "White" : "Black") + " resigned - " + (whiteResigns ? "Black" : "White") + " wins",
                whiteResigns ? "0-1" : "1-0");
    }

    // ---- bot chat ----
    void botSay(String text, int delay) {
        if (opp.human || text == null) return;
        final int id = gameId;
        if (introOn) {                                            // wait until the loading screen is gone, then talk
            javax.swing.Timer wait = new javax.swing.Timer(INTRO_TOTAL + 100, e -> { if (id == gameId) botSay(text, delay); });
            wait.setRepeats(false);
            wait.start();
            return;
        }
        lastChatPly = recs.size();
        chat.showTyping();
        javax.swing.Timer t = new javax.swing.Timer(delay, e -> {
            if (id != gameId) return;
            chat.pop(text);
        });
        t.setRepeats(false);
        t.start();
    }

    void chatAfterMove(boolean whiteMoved, boolean cap, boolean chk) {
        if (opp.human) return;
        boolean bot = !whiteMoved;
        String cat;
        double pr;
        if (chk) { cat = bot ? "checkByBot" : "checkByPlayer"; pr = 0.8; }
        else if (cap) { cat = bot ? "botCapture" : "playerCapture"; pr = 0.55; }
        else { cat = bot ? "botMove" : "playerMove"; pr = bot ? 0.18 : 0.12; }
        if (!chk && recs.size() - lastChatPly < 3) return;
        if (CHAT_RND.nextDouble() < pr) botSay(say(opp.name, cat), bot ? 500 : 900);
    }

    // ---- emoji ----
    void showEmojiPicker(Component anchor) {
        final JPopupMenu pm = new JPopupMenu();
        JPanel grid = new JPanel(new GridLayout(2, 3, 6, 6));
        grid.setBorder(new EmptyBorder(8, 8, 8, 8));
        grid.setBackground(new Color(0x1B1F2E));
        for (int i = 0; i < EMOJI_COUNT; i++) {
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
                    aa(g);
                    if (hover) {
                        g.setColor(new Color(255, 255, 255, 40));
                        g.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 14, 14));
                    }
                    drawEmoji(g, type, getWidth() / 2.0, getHeight() / 2.0, hover ? 21 : 19);
                    g.dispose();
                }
            };
            grid.add(cell);
        }
        JPanel box = new JPanel();
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setBackground(new Color(0x1B1F2E));
        box.add(grid);
        JPanel msgs = new JPanel(new GridLayout(0, 2, 6, 6));
        msgs.setBackground(new Color(0x1B1F2E));
        msgs.setBorder(new EmptyBorder(0, 8, 8, 8));
        for (String m : QUICK_MSGS) {
            JButton b = new SoftButton(m, null, NAV_BLUE);
            b.setFont(new Font("Segoe UI", Font.BOLD, 12));
            b.setMargin(new Insets(5, 4, 5, 4));
            b.addActionListener(e -> { pm.setVisible(false); sendMessage(m); });
            msgs.add(b);
        }
        box.add(msgs);
        pm.add(box);
        Dimension d = pm.getPreferredSize();
        pm.show(anchor, anchor.getWidth() + 8, anchor.getHeight() - d.height);   // opens to the right, growing upward
    }

    static final String[] QUICK_MSGS = { "Good luck!", "Have fun!", "Nice move!", "Well played!", "Good game!", "Thanks!",
            "Oops!", "Hurry up!", "Think carefully", "Rematch?" };

    /** Shows your message next to your avatar; the bot sometimes answers. */
    void sendMessage(String text) {
        chat.showMine(text);
        if (opp.human) return;
        botSay(say(opp.name, "msg|" + text), 1100);          // always answers, and the answer matches the message
    }

    /** Shows your emoji next to your avatar; the bot sometimes answers with one of its own. */
    void sendEmoji(int type) {
        chat.showEmoji(0, type);
        if (opp.human || CHAT_RND.nextDouble() > 0.75) return;
        final int id = gameId;
        int[] replies = type == 3 ? new int[] { 0, 1, 5 } : type == 4 ? new int[] { 1, 2 } : new int[] { 0, 1, 2, 5, 3 };
        final int reply = replies[CHAT_RND.nextInt(replies.length)];
        javax.swing.Timer t = new javax.swing.Timer(900 + CHAT_RND.nextInt(900), e -> { if (id == gameId) chat.showEmoji(1, reply); });
        t.setRepeats(false);
        t.start();
    }

    // ---- profiles ----
    void recordResult(String res) {
        if (opp.human || recs.isEmpty()) return;
        String k = "rec." + playerName + "." + opp.name + (res.equals("1-0") ? ".w" : res.equals("0-1") ? ".l" : ".d");
        PREFS.putInt(k, PREFS.getInt(k, 0) + 1);
    }

    static void addLine(JPanel p, String t, Font f) {
        JLabel l = new JLabel(t);
        l.setFont(f);
        l.setAlignmentX(Component.CENTER_ALIGNMENT);
        p.add(l);
        p.add(Box.createVerticalStrut(4));
    }

    /** side 0 = you (White), side 1 = opponent (Black). */
    void showProfile(int side) {
        boolean me = side == 0;
        final String key = me ? playerName : (opp.human ? "Guest" : opp.name);
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(new EmptyBorder(6, 24, 6, 24));
        JPanel av = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        av.setOpaque(false);
        av.add(new AvatarView(96, () -> key, null));
        p.add(av);
        p.add(Box.createVerticalStrut(10));
        addLine(p, key, new Font("Segoe UI", Font.BOLD, 20));
        addLine(p, "Elo: " + (me ? String.valueOf(PLAYER_ELO) : (opp.human ? "--" : String.valueOf(opp.elo))), new Font("Segoe UI", Font.PLAIN, 14));
        addLine(p, me ? "Plays White" : "Plays Black", new Font("Segoe UI", Font.PLAIN, 14));
        if (!me) addLine(p, opp.bio, new Font("Segoe UI", Font.ITALIC, 13));
        if (!opp.human) {
            String base = "rec." + playerName + "." + opp.name;
            int w = PREFS.getInt(base + ".w", 0), l = PREFS.getInt(base + ".l", 0), d = PREFS.getInt(base + ".d", 0);
            p.add(Box.createVerticalStrut(6));
            addLine(p, me ? "Your record vs " + opp.name : opp.name + " record vs you", new Font("Segoe UI", Font.BOLD, 13));
            addLine(p, (me ? w : l) + " W    " + (me ? l : w) + " L    " + d + " D", new Font("Segoe UI", Font.PLAIN, 14));
        }
        JOptionPane.showMessageDialog(this, p, me ? "Your profile" : "Opponent profile", JOptionPane.PLAIN_MESSAGE);
    }

    void setView(int v) {
        view = Math.max(0, Math.min(positions.size() - 1, v));
        board.clearSel();
        board.animFrom = board.animTo = -1;
        refreshAll();
    }

    void mirror() { flipped = !flipped; refreshAll(); }

    /** Shows or hides the move history (which piece moved where). */
    void toggleHistory() {
        histPane.setVisible(!histPane.isVisible());
        sidePanel.revalidate();
        sidePanel.repaint();
        if (edgeTab != null && edgeTab.getParent() != null) { edgeTab.getParent().revalidate(); edgeTab.getParent().repaint(); }
    }

    String pgn() {
        StringBuilder sb = new StringBuilder();
        sb.append("[Event \"Open Chess\"]\n[White \"").append(playerName).append("\"]\n[Black \"").append(opp.name)
          .append("\"]\n[Result \"").append(result).append("\"]\n\n");
        for (int i = 0; i < recs.size(); i++) {
            if (i % 2 == 0) sb.append(i / 2 + 1).append(". ");
            sb.append(recs.get(i).san).append(' ');
        }
        return sb.append(result).toString();
    }

    void copyPgn() {
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(pgn()), null);
        JOptionPane.showMessageDialog(this, "Game copied to the clipboard as PGN.", "Open Chess", JOptionPane.INFORMATION_MESSAGE);
    }

    void onTick() {
        long now = System.currentTimeMillis(), dt = now - lastTick;
        lastTick = now;
        if (clockStarted && !over) {
            int s = cur().white ? 0 : 1;
            clock[s] -= dt;
            if (clock[s] <= 0) {
                clock[s] = 0;
                gameId++; thinking = false;
                endGame((s == 0 ? "Black" : "White") + " wins on time", s == 0 ? "0-1" : "1-0");
            }
        }
        topBar.clock.repaint();
        bottomBar.clock.repaint();
    }

    void refreshAll() {
        topBar.side = 1;          // opponent (bot), left side
        bottomBar.side = 0;       // you, right side
        topBar.update();
        bottomBar.update();
        final int n = 1 + Math.max(1, (recs.size() + 1) / 2);   // at least one row under the header ("No moves yet")
        list.setModel(new AbstractListModel<Integer>() {
            @Override public int getSize() { return n; }
            @Override public Integer getElementAt(int i) { return i; }
        });
        list.ensureIndexIsVisible(view == 0 ? 0 : (view + 1) / 2);
        boolean back = view > 0, fwd = view < positions.size() - 1;
        bFirst.setEnabled(back); bPrev.setEnabled(back);
        bNext.setEnabled(fwd);   bLast.setEnabled(fwd);
        board.repaint();
        topBar.repaint();         // refresh the turn glow
        bottomBar.repaint();
        repaint();
    }

    // ============================== UI: BOARD ==============================
    @SuppressWarnings("serial")
    class BoardPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        int bx, by, sq;
        int sel = -1, dragFrom = -1;
        Point dragPt;                    // cursor position while a drag is really in progress (null = just a click)
        Point pressPt;                   // where the mouse button went down
        int grabDx, grabDy;              // cursor -> base of the picked piece, so the piece never jumps when you grab it
        static final int DRAG_START_PX = 7;   // the mouse must travel this far before a press becomes a drag
        List<Move> selMoves = new ArrayList<>();
        BufferedImage[] subLight, subDark;
        BufferedImage texFrame;

        BufferedImage bgScaled;
        int bgW = -1, bgH = -1;

        /** Loads the background picture once and keeps a copy scaled to cover the panel (cropped from the centre). */
        BufferedImage scaledBackground(int w, int h) {
            BufferedImage src = backgroundImage();
            if (src == null || w < 2 || h < 2) return null;
            if (bgScaled != null && bgW == w && bgH == h) return bgScaled;
            double k = Math.max(w / (double) src.getWidth(), h / (double) src.getHeight());
            int dw = (int) Math.ceil(src.getWidth() * k), dh = (int) Math.ceil(src.getHeight() * k);
            BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            BufferedImage cur = src;
            // halve step by step while shrinking a lot, so the picture stays smooth
            while (cur.getWidth() / 2 >= dw && cur.getHeight() / 2 >= dh) {
                BufferedImage half = new BufferedImage(cur.getWidth() / 2, cur.getHeight() / 2, BufferedImage.TYPE_INT_RGB);
                Graphics2D hg = half.createGraphics();
                hg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                hg.drawImage(cur, 0, 0, half.getWidth(), half.getHeight(), null);
                hg.dispose();
                cur = half;
            }
            Graphics2D og = out.createGraphics();
            og.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            og.drawImage(cur, (w - dw) / 2, (h - dh) / 2, dw, dh, null);
            og.dispose();
            bgScaled = out; bgW = w; bgH = h;
            return out;
        }

        // ---------- board theme ----------
        int themeLight = 0xE3C58E, themeDark = 0x7C3F20, themeFrame = 0xD6B070;

        void setTheme(int l, int d, int f) {
            themeLight = l; themeDark = d; themeFrame = f;
            subLight = null;                       // forces ensureTex() to rebuild the textures
            repaint();
        }

        void ensureTex() {
            if (subLight != null) return;
            int n = 8 * TS;
            BufferedImage l = wood(n, n, themeLight, 0.16, 1), d = wood(n, n, themeDark, 0.20, 2);
            subLight = new BufferedImage[64];
            subDark = new BufferedImage[64];
            for (int k = 0; k < 64; k++) {
                int c = k % 8, r = k / 8;
                subLight[k] = l.getSubimage(c * TS, r * TS, TS, TS);
                subDark[k] = d.getSubimage(c * TS, r * TS, TS, TS);
            }
            texFrame = wood(n, n, themeFrame, 0.16, 3);
        }

        BoardPanel() {
            setPreferredSize(new Dimension(700, 640));
            setOpaque(false);
            MouseAdapter ma = new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) {
                    if (!canPlay()) return;
                    dragFrom = -1; dragPt = null; pressPt = null;
                    int s = pressSquare(e.getPoint());
                    if (s < 0) return;
                    if (sel >= 0 && !movesTo(s).isEmpty()) { tryMove(s); return; }
                    Position vpos = positions.get(view);      // works on the position being viewed (also after rewinding)
                    int v = vpos.b[s];
                    if (v != 0 && (v > 0) == vpos.white) {
                        sel = s; dragFrom = s; beginGrab(s, e.getPoint());
                        selMoves.clear();
                        for (Move m : vpos.legal()) if (m.from == s) selMoves.add(m);
                    } else clearSel();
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
                        int s = dropSquare(e.getPoint());
                        if (s >= 0 && s != from && !movesTo(s).isEmpty()) tryMove(s);
                    }
                    repaint();
                }
            };
            addMouseListener(ma);
            addMouseMotionListener(ma);
        }

        /** 0 = not placed yet, 0..1 = falling in, 1 = on its square. Pawns drop first, then the back rows. */
        double introP(int ls, int v) {
            if (!introOn) return 1;
            if (introT0 == 0) return 0;
            int slot = (Math.abs(v) == P ? 0 : 16) + (v > 0 ? 0 : 8) + ls % 8;
            double t = (System.currentTimeMillis() - introT0 - 250 - slot * (double) INTRO_PLACE_MS) / INTRO_DROP_MS;
            return Math.max(0, Math.min(1, t));
        }

        boolean canPlay() {
            if (introOn) return false;                                // nothing can be played during the loading screen
            boolean past = view < positions.size() - 1;               // looking at an earlier position (after pressing back)
            if (past) return true;                                    // you can always move again from there
            return !over && !thinking && (opp.human || cur().white);
        }
        void clearSel() { sel = -1; dragFrom = -1; dragPt = null; selMoves.clear(); }

        List<Move> movesTo(int to) {
            List<Move> out = new ArrayList<>();
            for (Move m : selMoves) if (m.to == to) out.add(m);
            return out;
        }

        void tryMove(int to) {
            List<Move> c = movesTo(to);
            Move m = c.get(0);
            if (c.size() > 1) {                                  // promotion choice
                String[] names = { "Queen", "Rook", "Bishop", "Knight" };
                int[] codes = { Q, R, B, N };
                int ch = JOptionPane.showOptionDialog(OpenChess.this, "Promote pawn to:", "Promotion",
                        JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, names, names[0]);
                if (ch < 0) { dragFrom = -1; repaint(); return; }
                for (Move x : c) if (x.promo == codes[ch]) m = x;
            }
            clearSel();
            branchHere();
            playMove(m);
        }

        // ---------- slide animation: the piece that just moved glides to its square ----------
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

        // ---------- death animation ----------
        static final int DEATH_MS = 750;
        class Death {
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

        void paintDeaths(Graphics2D g) {
            long now = System.currentTimeMillis();
            for (Death d : deaths) {
                double t = Math.min(1, (now - d.t0) / (double) DEATH_MS), ease = t * t;
                double[] pg = pj(d.wx, 0, d.wz);
                double sc = F / pg[2], W = 1.1 * sc, H = 1.36 * sc * HF[d.type];

                // the piece tips over around its base and fades
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setComposite(AlphaComposite.SrcOver.derive((float) Math.max(0, 1 - Math.pow(t, 1.4))));
                g2.translate(pg[0], pg[1]);
                g2.rotate((d.white ? -1 : 1) * ease * Math.toRadians(85));
                g2.translate(-0.5 * W, -0.88 * H);
                g2.scale(W / 100.0, H / 100.0);
                drawPiece(g2, d.type, d.white, 0, 0, 100, false);
                g2.dispose();

                // shockwave ring
                g.setColor(new Color(255, 255, 255, (int) (160 * (1 - t))));
                g.setStroke(new BasicStroke(2.5f));
                g.draw(groundEllipse(d.wx, d.wz, 0.25 + 0.7 * t));

                // dust particles flying up and outward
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

        // ---------- 3D camera ----------
        final double EL = Math.toRadians(52), SN = Math.sin(EL), CS = Math.cos(EL), DIST = 17, CH = DIST * SN, CZ = DIST * CS;
        double F = 40, cx, cy;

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
            final double BOARD_SCALE = 0.82;                    // lower = smaller board (1.0 = old size)
            F = Math.max(10, BOARD_SCALE * Math.min((w - 40) / (maxx - minx), (h - 40) / (maxy - miny)));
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
            Position vp = positions.get(view);
            for (int dr = 7; dr >= 0; dr--) {
                for (int dc = 0; dc < 8; dc++) {
                    int ls = logical(dr, dc), v = vp.b[ls];
                    if (v == 0) continue;
                    double[] pg = pj(dc - 3.5, 0, dr - 3.5);
                    double sc = F / pg[2], W = 1.1 * sc, H = 1.36 * sc * HF[Math.abs(v)];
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
            layout(getWidth(), getHeight());
            Position vp = positions.get(view);
            int ps = pieceAt(p), gs = groundSquare(p);
            if (ps >= 0) {
                int v = vp.b[ps];
                if (v != 0 && (v > 0) == vp.white) return ps;                  // own piece: select it, never "move through" it
                if (!movesTo(ps).isEmpty()) return ps;                         // enemy piece on a highlighted square: capture it
            }
            if (gs >= 0 && !movesTo(gs).isEmpty()) return gs;
            return ps >= 0 ? ps : gs;
        }

        /** Where a dragged piece lands: the square its BASE is over (that is what you see), not the square under the cursor. */
        int dropSquare(Point cursor) {
            layout(getWidth(), getHeight());
            return groundSquare(new Point(cursor.x + grabDx, cursor.y + grabDy));
        }

        void sprite(Graphics2D g, int type, boolean white, double px, double py, double zc, double grow) {
            double sc = F / zc * grow, W = 1.1 * sc, H = 1.36 * sc * HF[type];
            Graphics2D g2 = (Graphics2D) g.create();
            g2.translate(px - 0.5 * W, py - 0.88 * H);
            g2.scale(W / 100.0, H / 100.0);
            drawPiece(g2, type, white, 0, 0, 100, false);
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

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            aa(g);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            int w = getWidth(), h = getHeight();

            // the background picture is painted by BgPanel behind the board and the sidebar

            ensureTex();
            layout(w, h);
            Position vp = positions.get(view);
            Move last = view > 0 ? recs.get(view - 1).m : null;
            final double FM = 4.5, TH = 0.38;

            // soft shadow on the table
            for (int k = 3; k >= 1; k--) {
                double e = FM + 0.12 * k;
                g.setColor(new Color(0, 0, 0, 28));
                g.fill(poly(pj(-e, -TH, -e), pj(e, -TH, -e), pj(e, -TH, e + 0.1 * k), pj(-e, -TH, e + 0.1 * k)));
            }

            // thick wooden slab: front face
            double[] f0 = pj(-FM, 0, FM), f1 = pj(-FM, -TH, FM);
            Shape front = poly(f0, pj(FM, 0, FM), pj(FM, -TH, FM), f1);
            g.setPaint(new GradientPaint(0, (float) f0[1], new Color(0x8A5A2B), 0, (float) f1[1], new Color(0x4A2C12)));
            g.fill(front);
            g.setColor(new Color(0x2E1A0A));
            g.setStroke(new BasicStroke(1.5f));
            g.draw(front);

            // frame top surface
            double[] tl = pj(-FM, 0, -FM), tr = pj(FM, 0, -FM), bl = pj(-FM, 0, FM), br = pj(FM, 0, FM);
            Shape ftop = poly(tl, tr, br, bl);
            g.setColor(new Color(0xCFA765));
            g.fill(ftop);
            texQuad(g, texFrame, tl, tr, bl, ftop);
            g.setPaint(new GradientPaint(0, (float) tl[1], new Color(255, 255, 255, 40), 0, (float) bl[1], new Color(0, 0, 0, 40)));
            g.fill(ftop);
            g.setColor(new Color(0x5A3A1A));
            g.setStroke(new BasicStroke(2f));
            g.draw(ftop);
            g.setColor(new Color(0x4A2A10));
            g.setStroke(new BasicStroke(3f));
            g.draw(poly(pj(-4.05, 0, -4.05), pj(4.05, 0, -4.05), pj(4.05, 0, 4.05), pj(-4.05, 0, 4.05)));

            // coordinates on the frame (letters at the bottom, numbers on the right)
            for (int i = 0; i < 8; i++) {
                String letter = String.valueOf((char) ('A' + (flipped ? 7 - i : i)));
                String num = String.valueOf(flipped ? i + 1 : 8 - i);
                double[] pl = pj(i - 3.5, 0, 4.27), pn = pj(4.27, 0, i - 3.5);
                g.setFont(new Font(Font.SERIF, Font.BOLD, (int) Math.max(10, 0.42 * F / pl[2])));
                FontMetrics fm = g.getFontMetrics();
                g.setColor(new Color(0x3E2711));
                g.drawString(letter, (float) (pl[0] - fm.stringWidth(letter) / 2.0), (float) (pl[1] + fm.getAscent() / 2.0 - 2));
                g.drawString(num, (float) (pn[0] - fm.stringWidth(num) / 2.0), (float) (pn[1] + fm.getAscent() / 2.0 - 2));
            }

            // squares (wood texture mapped onto each projected square)
            for (int dr = 0; dr < 8; dr++) {
                for (int dc = 0; dc < 8; dc++) {
                    double[] q0 = pj(dc - 4, 0, dr - 4), q1 = pj(dc - 3, 0, dr - 4), q2 = pj(dc - 3, 0, dr - 3), q3 = pj(dc - 4, 0, dr - 3);
                    Path2D qd = poly(q0, q1, q2, q3);
                    boolean light = (dr + dc) % 2 == 0;
                    g.setColor(light ? new Color(0xC9A56B) : new Color(0x6B3519));
                    g.fill(qd);
                    texQuad(g, (light ? subLight : subDark)[dr * 8 + dc], q0, q1, q3, qd);
                    int ls = logical(dr, dc);
                    if (last != null && (ls == last.from || ls == last.to)) { g.setColor(new Color(220, 220, 80, 120)); g.fill(qd); }
                    if (ls == sel) { g.setColor(new Color(246, 246, 100, 160)); g.fill(qd); }
                }
            }
            // light sheen across the board
            g.setPaint(new GradientPaint(0, (float) tl[1], new Color(255, 255, 255, 34), 0, (float) bl[1], new Color(0, 0, 0, 40)));
            g.fill(poly(pj(-4, 0, -4), pj(4, 0, -4), pj(4, 0, 4), pj(-4, 0, 4)));

            // red glow under a checked king
            if (vp.inCheck(vp.white)) {
                double[] kw = world(vp.kingSq(vp.white));
                g.setColor(new Color(255, 50, 50, 70));
                g.fill(groundEllipse(kw[0], kw[1], 0.78));
                g.setColor(new Color(255, 50, 50, 120));
                g.fill(groundEllipse(kw[0], kw[1], 0.5));
            }

            // ground layer: legal-move hints and piece shadows
            {
                for (Move m : selMoves) {
                    if (m.promo != 0 && m.promo != Q) continue;
                    double[] mw = world(m.to);
                    if (vp.isCapture(m)) {
                        g.setColor(new Color(210, 40, 40, 170));
                        g.setStroke(new BasicStroke(3f));
                        g.draw(groundEllipse(mw[0], mw[1], 0.46));
                    } else {
                        g.setColor(new Color(20, 20, 20, 110));
                        g.fill(groundEllipse(mw[0], mw[1], 0.15));
                    }
                }
            }

            // soft little shadow under every pawn
            for (int ls = 0; ls < 64; ls++) {
                if (Math.abs(vp.b[ls]) != P || (ls == dragFrom && dragPt != null) || introP(ls, vp.b[ls]) < 1) continue;
                if (animTo >= 0 && ls == animTo && view == positions.size() - 1) continue;   // the sliding piece draws its own shadow
                double[] pw = world(ls);
                g.setColor(new Color(0, 0, 0, 30));
                g.fill(groundEllipse(pw[0] + 0.07, pw[1] + 0.04, 0.36));
                g.setColor(new Color(0, 0, 0, 45));
                g.fill(groundEllipse(pw[0] + 0.05, pw[1] + 0.03, 0.27));
            }

            // pieces, back to front so nearer pieces overlap farther ones
            for (int dr = 0; dr < 8; dr++) {
                for (int dc = 0; dc < 8; dc++) {
                    int ls = logical(dr, dc), v = vp.b[ls];
                    if (v == 0 || (ls == dragFrom && dragPt != null)) continue;
                    if (animTo >= 0 && ls == animTo && view == positions.size() - 1) continue;   // drawn separately below
                    double[] pg = pj(dc - 3.5, 0, dr - 3.5);
                    double ip = introP(ls, v);
                    if (ip <= 0) continue;                                   // not placed yet
                    if (ip < 1) {                                            // falling onto the board with a growing shadow
                        double[] iw = world(ls);
                        g.setColor(new Color(0, 0, 0, (int) (55 * ip)));
                        g.fill(groundEllipse(iw[0], iw[1], 0.12 + 0.24 * ip));
                        double drop = (1 - ip) * (1 - ip);
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setComposite(AlphaComposite.SrcOver.derive((float) Math.min(1.0, ip * 2.5)));
                        sprite(g2, Math.abs(v), v > 0, pg[0], pg[1] - drop * 3.2 * F / pg[2], pg[2], 1.0);
                        g2.dispose();
                    } else sprite(g, Math.abs(v), v > 0, pg[0], pg[1], pg[2], 1.0);
                }
            }

            // the piece that just moved glides (with a little hop) to its square
            if (animTo >= 0 && view == positions.size() - 1) {
                double t = Math.min(1, (System.currentTimeMillis() - animT0) / (double) SLIDE_MS);
                t = 1 - Math.pow(1 - t, 3);                                   // ease-out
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
            if (dragFrom >= 0 && dragPt != null) {
                int v = vp.b[dragFrom];
                double[] dw = world(dragFrom), pg = pj(dw[0], 0, dw[1]);
                sprite(g, Math.abs(v), v > 0, dragPt.x + grabDx, dragPt.y + grabDy, pg[2], 1.12);
            }
            g.dispose();
        }
    }

    /** Paints the background picture (or the blue gradient) behind both the board and the sidebar. */
    @SuppressWarnings("serial")
    class BgPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        BgPanel() { super(new BorderLayout()); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            aa(g);
            int w = getWidth(), h = getHeight();
            BufferedImage bg = board.scaledBackground(w, h);
            if (bg != null) g.drawImage(bg, 0, 0, null);
            else {
                g.setPaint(new GradientPaint(0, 0, new Color(0x1E2A44), w, h, new Color(0x4B6A9B)));
                g.fillRect(0, 0, w, h);
                g.setColor(new Color(255, 255, 255, 12));
                for (int i = -h; i < w; i += 36) g.fillPolygon(new int[] { i, i + 18, i + 18 + h, i + h }, new int[] { 0, 0, h, h }, 4);
                g.setPaint(new RadialGradientPaint(new Point2D.Float(w / 2f, h / 2f), Math.max(w, h) * 0.75f,
                        new float[] { 0.5f, 1f }, new Color[] { new Color(0, 0, 0, 0), new Color(0, 0, 0, 110) }));
                g.fillRect(0, 0, w, h);
            }
            g.dispose();
        }
    }

    /** Small arrow tab on the edge of the move history: click to hide it (arrow points right) or bring it back (arrow points left). */
    @SuppressWarnings("serial")
    class EdgeTab extends JComponent {
        private static final long serialVersionUID = 1L;
        boolean hover;
        EdgeTab() {
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("Hide / show move history");
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
                @Override public void mouseClicked(MouseEvent e) { toggleHistory(); }
            });
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            aa(g);
            int w = getWidth(), h = getHeight();
            g.setColor(hover ? new Color(70, 76, 100, 235) : new Color(10, 12, 24, 200));
            g.fill(new RoundRectangle2D.Float(0, 0, w, h, 12, 12));
            g.setColor(new Color(255, 255, 255, 60));
            g.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, h - 1, 12, 12));
            boolean shown = histPane != null && histPane.isVisible();
            double cx = w / 2.0, cy = h / 2.0, d = shown ? 1 : -1;      // shown: arrow points right (hide)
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

    // ============================== UI: AVATAR & CHAT ==============================
    @SuppressWarnings("serial")
    class AvatarView extends JComponent {
        private static final long serialVersionUID = 1L;
        int size;
        final Supplier<String> key;
        AvatarView(int size, Supplier<String> key, Runnable click) {
            this.size = size; this.key = key;
            setPreferredSize(new Dimension(size + 12, size));
            if (click != null) {
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                setToolTipText("View profile");
                addMouseListener(new MouseAdapter() {
                    @Override public void mouseClicked(MouseEvent e) { click.run(); }
                });
            }
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            aa(g);
            drawAvatar(g, key.get(), 0, (getHeight() - size) / 2, size);
            g.dispose();
        }
    }

    /** Popup bubble drawn on the glass pane: appears at the top of the right sidebar, then fades out. */
    @SuppressWarnings("serial")
    class ChatPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        String text;
        boolean typing;
        float alpha = 0f;
        final javax.swing.Timer fade = new javax.swing.Timer(30, e -> {
            alpha -= 0.06f;
            if (alpha <= 0f) { alpha = 0f; text = null; ((javax.swing.Timer) e.getSource()).stop(); }
            repaint();
        });
        final javax.swing.Timer hold = new javax.swing.Timer(4000, e -> fade.start());

        ChatPanel() {
            setOpaque(false);
            hold.setRepeats(false);
        }

        /** Let every mouse click fall through to the board underneath. */
        @Override public boolean contains(int x, int y) { return false; }

        final javax.swing.Timer dotTimer = new javax.swing.Timer(40, e -> {
            if (!typing) ((javax.swing.Timer) e.getSource()).stop();
            repaint();
        });

        void showTyping() { fade.stop(); hold.stop(); typing = true; text = null; alpha = 1f; dotTimer.start(); repaint(); }
        void pop(String t) { typing = false; text = t; alpha = 1f; fade.stop(); hold.restart(); repaint(); }
        void clear() { hold.stop(); fade.stop(); typing = false; text = null; alpha = 0f; emoType[0] = emoType[1] = -1; myText = null; banTitle = null; repaint(); }

        // ---- game-over banner (VICTORY / DEFEAT / DRAW) with confetti ----
        String banTitle, banSub;
        boolean banWin;
        long banStart;
        final javax.swing.Timer banTimer = new javax.swing.Timer(16, e -> {
            if (System.currentTimeMillis() - banStart > 5200) { banTitle = null; ((javax.swing.Timer) e.getSource()).stop(); }
            repaint();
        });

        void showBanner(String title, String sub, boolean win) {
            banTitle = title; banSub = sub; banWin = win; banStart = System.currentTimeMillis();
            banTimer.start();
            repaint();
        }

        void paintBanner(Graphics g0) {
            if (banTitle == null) return;
            long age = System.currentTimeMillis() - banStart;
            int w = getWidth(), h = getHeight();
            Graphics2D g = (Graphics2D) g0.create();
            aa(g);
            float a = age < 4700 ? 1f : Math.max(0f, 1f - (age - 4700) / 500f);
            g.setComposite(AlphaComposite.SrcOver.derive(a));

            if (banWin) {                                                     // gold confetti
                Color[] pal = { new Color(0xFFD86B), new Color(0xFFF3C4), new Color(0x7FB2FF), new Color(0xFF8FA3) };
                for (int i = 0; i < 70; i++) {
                    double px = hash(i, 3) * w + Math.sin(age / 400.0 + i) * 20;
                    double py = (hash(i, 5) * h + age * (0.12 + 0.25 * hash(i, 9))) % h;
                    Graphics2D gc = (Graphics2D) g.create();
                    gc.setColor(pal[i % pal.length]);
                    gc.translate(px, py);
                    gc.rotate(age / 300.0 + i);
                    gc.fill(new Rectangle2D.Double(-4, -2, 8, 4));
                    gc.dispose();
                }
            }

            double in = Math.min(1, age / 450.0), ease = 1 - Math.pow(1 - in, 3);
            int bw = Math.min(540, w - 80), bh = 150, x = (w - bw) / 2;
            int target = (int) (h * 0.14), y = (int) (-bh + ease * (target + bh));
            RoundRectangle2D box = new RoundRectangle2D.Double(x, y, bw, bh, 28, 28);
            for (int i = 5; i >= 1; i--) {
                g.setColor(new Color(0, 0, 25, 28));
                g.fill(new RoundRectangle2D.Double(x, y + 2 + i * 2.4, bw, bh, 28, 28));
            }
            g.setPaint(new GradientPaint(0, y, new Color(0x4C6BC8), 0, y + bh, new Color(0x16276E)));
            g.fill(box);
            g.setPaint(new GradientPaint(0, y, new Color(255, 255, 255, 80), 0, y + bh * 0.5f, new Color(255, 255, 255, 0)));
            g.fill(new RoundRectangle2D.Double(x, y, bw, bh * 0.5, 28, 28));
            g.setColor(new Color(0x101C52));
            g.setStroke(new BasicStroke(6f));
            g.draw(box);
            g.setPaint(new GradientPaint(0, y, new Color(0xFFF3C4), 0, y + bh, new Color(0xC39A45)));
            g.setStroke(new BasicStroke(3f));
            g.draw(box);

            g.setFont(new Font("Segoe UI", Font.BOLD, 52));
            FontMetrics fm = g.getFontMetrics();
            int tx = x + (bw - fm.stringWidth(banTitle)) / 2, ty = y + 72;
            g.setColor(new Color(0, 0, 30, 160));
            g.drawString(banTitle, tx + 2, ty + 3);
            g.setPaint(new GradientPaint(0, ty - 40, Color.WHITE, 0, ty, new Color(0xFFE08A)));
            g.drawString(banTitle, tx, ty);
            g.setFont(new Font("Segoe UI", Font.PLAIN, 17));
            fm = g.getFontMetrics();
            g.setColor(new Color(0xE9EEFF));
            g.drawString(banSub, x + (bw - fm.stringWidth(banSub)) / 2, y + 112);
            g.dispose();
        }

        // ---- emoji reactions (0 = you, 1 = opponent), shown under the avatar and then faded out ----
        final int[] emoType = { -1, -1 };
        final long[] emoStart = new long[2];
        final javax.swing.Timer emoTimer = new javax.swing.Timer(40, e -> {
            long now = System.currentTimeMillis();
            boolean any = false;
            for (int i = 0; i < 2; i++) {
                if (emoType[i] >= 0 && now - emoStart[i] > 3000) emoType[i] = -1;
                if (emoType[i] >= 0) any = true;
            }
            if (!any) ((javax.swing.Timer) e.getSource()).stop();
            repaint();
        });

        void showEmoji(int who, int type) {
            emoType[who] = type;
            emoStart[who] = System.currentTimeMillis();
            emoTimer.start();
            repaint();
        }

        void paintEmojis(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            aa(g);
            long now = System.currentTimeMillis();
            for (int who = 0; who < 2; who++) {
                if (emoType[who] < 0) continue;
                PlayerBar bar = who == 0 ? bottomBar : topBar;
                if (!bar.isShowing()) continue;
                long age = now - emoStart[who];
                float a = age < 2500 ? 1f : Math.max(0f, 1f - (age - 2500) / 500f);
                double pop = age < 180 ? 0.4 + 0.6 * (age / 180.0) : 1.0;       // quick pop-in
                Rectangle cb = SwingUtilities.convertRectangle(bar, bar.clock.getBounds(), this);
                double r = 28 * pop;
                double cx = who == 1 ? cb.x + cb.width + 56 + 28 : cb.x - 56 - 28;   // bot: right of its clock, you: left of yours
                double cy = cb.y + cb.height / 2.0;
                g.setComposite(AlphaComposite.SrcOver.derive(a));
                g.setColor(new Color(0, 0, 0, 60));
                g.fill(new Ellipse2D.Double(cx - r + 2, cy - r + 3, 2 * r, 2 * r));
                drawEmoji(g, emoType[who], cx, cy, r);
            }
            g.dispose();
        }

        // ---- your own quick message, shown to the left of your avatar and then faded out ----
        String myText;
        long myStart;
        final javax.swing.Timer myTimer = new javax.swing.Timer(40, e -> {
            if (myText != null && System.currentTimeMillis() - myStart > 3500) myText = null;
            if (myText == null) ((javax.swing.Timer) e.getSource()).stop();
            repaint();
        });

        void showMine(String t) { myText = t; myStart = System.currentTimeMillis(); myTimer.start(); repaint(); }

        void paintMine(Graphics g0) {
            if (myText == null || !bottomBar.isShowing()) return;
            long age = System.currentTimeMillis() - myStart;
            float a = age < 3000 ? 1f : Math.max(0f, 1f - (age - 3000) / 500f);
            Graphics2D g = (Graphics2D) g0.create();
            aa(g);
            g.setComposite(AlphaComposite.SrcOver.derive(a));
            g.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            FontMetrics fm = g.getFontMetrics();
            List<String> ls = wrap(myText, fm, 278);
            int tw = 0;
            for (String s : ls) tw = Math.max(tw, fm.stringWidth(s));
            int bw = tw + 24, bh = ls.size() * fm.getHeight() + 16;
            Rectangle cb = SwingUtilities.convertRectangle(bottomBar, bottomBar.clock.getBounds(), this);   // your clock
            // you are on the right: the bubble sits in the empty space to the left of your clock
            int x = cb.x - 56 - bw, y = cb.y + cb.height / 2 - bh / 2 - 4;
            Shape bub = new RoundRectangle2D.Float(x, y + 4, bw, bh, 16, 16);
            g.setColor(new Color(0, 0, 0, 40));
            g.fill(new RoundRectangle2D.Float(x + 1, y + 7, bw, bh, 16, 16));
            g.setColor(Color.WHITE); g.fill(bub);
            g.setColor(new Color(0xCCCCCC)); g.draw(bub);
            g.setColor(new Color(0x222222));
            for (int i = 0; i < ls.size(); i++) g.drawString(ls.get(i), x + 12, y + 4 + 8 + fm.getAscent() + i * fm.getHeight());
            g.dispose();
        }

        /** Loading screen: the whole window is captured, shrunk and stretched back (= blur), so the dropping pieces stay visible but soft. */
        void paintIntro(Graphics g0) {
            if (!introOn) return;
            int w = getWidth(), h = getHeight();
            if (w < 8 || h < 8) return;
            long el = introT0 == 0 ? 0 : System.currentTimeMillis() - introT0;
            long fadeAt = INTRO_TOTAL - INTRO_FADE;
            float a = el < fadeAt ? 1f : Math.max(0f, 1f - (el - fadeAt) / (float) INTRO_FADE);

            BufferedImage half = new BufferedImage(Math.max(1, w / 2), Math.max(1, h / 2), BufferedImage.TYPE_INT_RGB);
            Graphics2D ga = half.createGraphics();
            ga.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            ga.scale(0.5, 0.5);
            getRootPane().getLayeredPane().paint(ga);                 // everything except the glass pane itself
            ga.dispose();
            BufferedImage small = new BufferedImage(Math.max(1, w / 4), Math.max(1, h / 4), BufferedImage.TYPE_INT_RGB);
            Graphics2D gs = small.createGraphics();
            gs.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            gs.drawImage(half, 0, 0, small.getWidth(), small.getHeight(), null);
            gs.dispose();

            Graphics2D g = (Graphics2D) g0.create();
            aa(g);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setComposite(AlphaComposite.SrcOver.derive(a));
            g.drawImage(small, 0, 0, w, h, null);
            g.setColor(new Color(10, 16, 40, 70));
            g.fillRect(0, 0, w, h);

            // soft dark vignette around the edges
            g.setPaint(new RadialGradientPaint(new Point2D.Float(w / 2f, h / 2f), Math.max(w, h) * 0.7f,
                    new float[] { 0.45f, 1f }, new Color[] { new Color(0, 0, 0, 0), new Color(4, 8, 30, 170) }));
            g.fillRect(0, 0, w, h);

            // floating gold sparkles drifting upward
            for (int i = 0; i < 34; i++) {
                double r1 = hash(i, 7), r2 = hash(i, 19), r3 = hash(i, 31);
                double spx = r1 * w + Math.sin(el / 650.0 + i) * 14;
                double spy = h - ((r3 * h + el * (0.03 + 0.05 * r2)) % h);
                double tw = 0.5 + 0.5 * Math.sin(el / 240.0 + i * 1.7);
                double sr = 1.4 + 2.4 * r2;
                g.setColor(new Color(255, 226, 140, (int) (40 + 60 * tw)));
                g.fill(new Ellipse2D.Double(spx - sr * 2.2, spy - sr * 2.2, sr * 4.4, sr * 4.4));
                g.setColor(new Color(255, 245, 205, (int) (130 + 110 * tw)));
                g.fill(new Ellipse2D.Double(spx - sr, spy - sr, sr * 2, sr * 2));
            }

            // ornate loading panel at the bottom centre (same blue + gold style as the player panels)
            double p = Math.min(1.0, el / 3300.0), e = p * p * (3 - 2 * p);
            int pw = Math.min(560, (int) (w * 0.55)), ph = 132, px = (w - pw) / 2, py = h - ph - 24;
            double c = 16;
            Shape panel = poly(new double[] { px + c, py }, new double[] { px + pw - c, py }, new double[] { px + pw, py + c },
                    new double[] { px + pw, py + ph - c }, new double[] { px + pw - c, py + ph }, new double[] { px + c, py + ph },
                    new double[] { px, py + ph - c }, new double[] { px, py + c });
            Color goldHi = new Color(0xFFF3C4), goldLo = new Color(0xC39A45), navy = new Color(0x101C52);
            for (int i = 4; i >= 1; i--) {
                g.setColor(new Color(0, 0, 25, 28));
                g.fill(AffineTransform.getTranslateInstance(0, 2 + i * 2.2).createTransformedShape(panel));
            }
            g.setPaint(new GradientPaint(0, py, new Color(0x4C6BC8), 0, py + ph, new Color(0x16276E)));
            g.fill(panel);
            Shape oc = g.getClip();
            g.clip(panel);
            g.setColor(new Color(255, 255, 255, 11));
            g.setStroke(new BasicStroke(6f));
            for (double sx = px - ph; sx < px + pw; sx += 14) g.draw(new Line2D.Double(sx, py + ph, sx + ph, py));
            g.setPaint(new GradientPaint(0, py, new Color(255, 255, 255, 80), 0, py + ph * 0.5f, new Color(255, 255, 255, 0)));
            g.fill(new Rectangle2D.Double(px, py, pw, ph * 0.5));
            g.setClip(oc);
            g.setColor(navy);
            g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(panel);
            g.setPaint(new GradientPaint(0, py, goldHi, 0, py + ph, goldLo));
            g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(panel);
            double[][] orn = { { px + c, py }, { px + pw - c, py }, { px + pw - c, py + ph }, { px + c, py + ph } };
            for (double[] o : orn) {
                double d = 5;
                Path2D dm = poly(new double[] { o[0], o[1] - d }, new double[] { o[0] + d, o[1] }, new double[] { o[0], o[1] + d }, new double[] { o[0] - d, o[1] });
                g.setColor(navy);
                g.setStroke(new BasicStroke(1.6f));
                g.draw(dm);
                g.setPaint(new GradientPaint(0, (float) (o[1] - d), goldHi, 0, (float) (o[1] + d), goldLo));
                g.fill(dm);
            }

            // knight medallion on the left, gently bobbing
            double bob = Math.sin(el / 350.0) * 2.5;
            double icx = px + 62, icy = py + ph / 2.0, ir = 40;
            g.setColor(new Color(0, 0, 25, 90));
            g.fill(new Ellipse2D.Double(icx - ir - 3, icy - ir, 2 * ir + 6, 2 * ir + 6));
            g.setPaint(new GradientPaint((float) icx, (float) (icy - ir - 4), goldHi, (float) icx, (float) (icy + ir + 4), goldLo));
            g.fill(new Ellipse2D.Double(icx - ir - 4, icy - ir - 4, 2 * ir + 8, 2 * ir + 8));
            g.setPaint(new GradientPaint((float) icx, (float) (icy - ir), new Color(0x35519F), (float) icx, (float) (icy + ir), new Color(0x101C52)));
            g.fill(new Ellipse2D.Double(icx - ir, icy - ir, 2 * ir, 2 * ir));
            drawPiece(g, N, true, icx - 34, icy - 38 + bob, 68);

            // title with letter spacing, fading gold divider, status line and percentage
            double x0 = px + 122, tw2 = pw - 122 - 30;
            g.setFont(new Font("Segoe UI", Font.BOLD, 26));
            FontMetrics fm = g.getFontMetrics();
            double tx = x0;
            for (char ch : "OPEN CHESS".toCharArray()) {
                g.setColor(new Color(0, 0, 30, 150));
                g.drawString(String.valueOf(ch), (float) tx + 2f, py + 38f);
                g.setColor(Color.WHITE);
                g.drawString(String.valueOf(ch), (float) tx, py + 36f);
                tx += fm.charWidth(ch) + 4;
            }
            g.setPaint(new LinearGradientPaint((float) x0, py + 48f, (float) (x0 + tw2), py + 48f, new float[] { 0f, 0.5f, 1f },
                    new Color[] { new Color(234, 217, 162, 0), new Color(234, 217, 162, 210), new Color(234, 217, 162, 0) }));
            g.setStroke(new BasicStroke(1.6f));
            g.draw(new Line2D.Double(x0, py + 48, x0 + tw2, py + 48));
            g.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            fm = g.getFontMetrics();
            String st = p >= 1.0 ? "Ready!" : "Setting up the board" + ".".repeat((int) ((el / 300) % 4));
            g.setColor(new Color(0xE9EEFF));
            g.drawString(st, (float) x0, py + 70f);
            String pct = (int) Math.round(e * 100) + "%";
            g.setFont(new Font("Segoe UI", Font.BOLD, 13));
            fm = g.getFontMetrics();
            g.setColor(goldHi);
            g.drawString(pct, (float) (x0 + tw2 - fm.stringWidth(pct)), py + 70f);

            // glossy progress bar with a moving shine and a glowing tip
            double bx = x0, by = py + 80, bw = tw2, bh = 14;
            RoundRectangle2D track = new RoundRectangle2D.Double(bx, by, bw, bh, bh, bh);
            g.setColor(new Color(6, 12, 50, 190));
            g.fill(track);
            double fw = Math.max(bh, bw * e);
            if (e > 0.005) {
                RoundRectangle2D fillShape = new RoundRectangle2D.Double(bx, by, fw, bh, bh, bh);
                Shape oc2 = g.getClip();
                g.clip(fillShape);
                g.setPaint(new GradientPaint(0, (float) by, goldHi, 0, (float) (by + bh), goldLo));
                g.fill(fillShape);
                g.setPaint(new GradientPaint(0, (float) by, new Color(255, 255, 255, 120), 0, (float) (by + bh * 0.55), new Color(255, 255, 255, 0)));
                g.fill(new Rectangle2D.Double(bx, by, fw, bh * 0.55));
                double shx = bx + (((el / 900.0) % 1.5) - 0.25) * bw;
                Path2D band = poly(new double[] { shx, by }, new double[] { shx + 26, by }, new double[] { shx + 14, by + bh }, new double[] { shx - 12, by + bh });
                g.setColor(new Color(255, 255, 255, 110));
                g.fill(band);
                g.setClip(oc2);
                g.setPaint(new RadialGradientPaint(new Point2D.Float((float) (bx + fw), (float) (by + bh / 2)), 20f,
                        new float[] { 0f, 1f }, new Color[] { new Color(255, 240, 180, 150), new Color(255, 240, 180, 0) }));
                g.fill(new Ellipse2D.Double(bx + fw - 20, by + bh / 2 - 20, 40, 40));
            }
            g.setColor(new Color(234, 217, 162, 190));
            g.setStroke(new BasicStroke(1.4f));
            g.draw(track);

            // rotating tip
            String[] tips = { "Tip: control the centre early.", "Tip: knights love outposts.", "Tip: castle to keep your king safe.",
                    "Tip: think before you move.", "Tip: develop all your pieces." };
            g.setFont(new Font("Segoe UI", Font.ITALIC, 12));
            g.setColor(new Color(233, 238, 255, 190));
            g.drawString(tips[(int) ((el / 1300) % tips.length)], (float) x0, py + 116f);
            g.dispose();
        }

        @Override protected void paintComponent(Graphics g0) {
            paintIntro(g0);
            paintEmojis(g0);
            paintMine(g0);
            paintBubble(g0);
            paintBanner(g0);
        }

        void paintBubble(Graphics g0) {
            if (opp.human || alpha <= 0f || (text == null && !typing) || !topBar.isShowing()) return;
            Graphics2D g = (Graphics2D) g0.create();
            aa(g);
            g.setComposite(AlphaComposite.SrcOver.derive(Math.min(1f, alpha)));

            Rectangle cb = SwingUtilities.convertRectangle(topBar, topBar.clock.getBounds(), this);   // the bot's clock
            int bx = cb.x + cb.width + 56, y = 0;                // bubble sits in the empty space beside the clock
            g.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            FontMetrics fm = g.getFontMetrics();
            Shape bub;
            List<String> ls = null;
            int bh;
            if (typing) {
                bh = 30;
                y = cb.y + cb.height / 2 - bh / 2 - 4;                                    // bot is on the left: bubble grows to the right
                bub = new RoundRectangle2D.Float(bx, y + 4, 54, bh, 16, 16);
            } else {
                int maxW = 300;
                ls = wrap(text, fm, maxW - 22);
                int tw = 0;
                for (String s : ls) tw = Math.max(tw, fm.stringWidth(s));
                bh = ls.size() * fm.getHeight() + 16;
                y = cb.y + cb.height / 2 - bh / 2 - 4;
                bub = new RoundRectangle2D.Float(bx, y + 4, tw + 24, bh, 16, 16);
            }
            Rectangle2D rb = bub.getBounds2D();
            g.setColor(new Color(0, 0, 0, 40));                                   // soft shadow
            g.fill(new RoundRectangle2D.Double(rb.getX() + 1, rb.getY() + 3, rb.getWidth(), rb.getHeight(), 16, 16));
            g.setColor(Color.WHITE); g.fill(bub);
            g.setColor(new Color(0xCCCCCC)); g.draw(bub);
            if (typing) {
                long tNow = System.currentTimeMillis();
                for (int i = 0; i < 3; i++) {                               // each dot hops up and darkens in turn
                    double up = Math.max(0, Math.sin(tNow / 450.0 * 2 * Math.PI - i * 0.9));
                    int shade = (int) (0xB4 - up * 0x58);
                    double sz = 6 + up * 1.4;
                    g.setColor(new Color(shade, shade, shade));
                    g.fill(new Ellipse2D.Double(bx + 14 + i * 10 + 3 - sz / 2, y + 4 + bh / 2.0 - up * 4 - sz / 2, sz, sz));
                }
            } else {
                g.setColor(new Color(0x222222));
                for (int i = 0; i < ls.size(); i++)
                    g.drawString(ls.get(i), bx + 12, y + 4 + 8 + fm.getAscent() + i * fm.getHeight());
            }
            g.dispose();
        }
    }

    // ============================== UI: PLAYER BARS & CLOCK ==============================
    /** Clock in a dark capsule inside the tab: glows gold while it is that side's turn. */
    @SuppressWarnings("serial")
    class ClockLabel extends JComponent {
        private static final long serialVersionUID = 1L;
        final PlayerBar bar;
        ClockLabel(PlayerBar b) { bar = b; setPreferredSize(new Dimension(132, 52)); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            aa(g);
            int w = getWidth(), h = getHeight();
            long ms = clock[bar.side];
            long sec = (ms + 999) / 1000;
            String t = String.format("%02d:%02d", sec / 60, sec % 60);
            boolean active = clockStarted && !over && (cur().white == (bar.side == 0));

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

    @SuppressWarnings("serial")
    class PlayerBar extends JPanel {
        private static final long serialVersionUID = 1L;
        int side;                                              // 0 = white (you, right), 1 = black (opponent, left)
        final JLabel name = new ShadowLabel(), elo = new ShadowLabel(), caps = new ShadowLabel();
        final ClockLabel clock = new ClockLabel(this);
        final AvatarView avatar = new AvatarView(64, () -> side == 0 ? playerName : (opp.human ? "Guest" : opp.name), () -> showProfile(side));

        PlayerBar(int side) {
            super(null);
            this.side = side;
            setOpaque(false);
            ((ShadowLabel) name).outline = false;
            ((ShadowLabel) elo).outline = false;
            ((ShadowLabel) caps).outline = false;
            ((ShadowLabel) name).soft = true;
            ((ShadowLabel) elo).soft = true;
            ((ShadowLabel) caps).soft = true;
            name.setForeground(Color.WHITE);
            elo.setForeground(new Color(0xE9EEFF));
            add(avatar);
            add(name);
            add(elo);
            add(caps);
            add(clock);
        }

        /** Only the avatar, texts and clock take mouse clicks; everything else falls through to the board. */
        @Override public boolean contains(int x, int y) {
            for (Component c : getComponents()) if (c.isVisible() && c.getBounds().contains(x, y)) return true;
            return false;
        }

        /** Blue panels with gold trim (name + Elo), the clock tab and the hanging banner, all drawn in code. Template size 1037 x 582. */
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            aa(g);
            int w = getWidth(), h = getHeight();
            if (w < 10 || h < 10) { g.dispose(); return; }
            double sx = w / 1037.0 * BAR_SCALE, sy = h / 582.0 * BAR_SCALE;
            AffineTransform at = new AffineTransform();
            boolean turn = !over && cur().white == (side == 0);     // whose turn it is right now
            if (side == 1) at.scale(sx, sy);                        // bot = left
            else { at.translate(w, 0); at.scale(-sx, sy); }         // you (Andy) = right, mirrored

            double R = panelR;                                      // right edge of the name panel (template units), fits the name
            Shape panel = at.createTransformedShape(poly(new double[] { -10, -10 }, new double[] { R, -10 }, new double[] { R - 10, 10 },
                    new double[] { R - 52, 84 }, new double[] { -10, 84 }));
            Shape tab = at.createTransformedShape(poly(new double[] { -10, 88 }, new double[] { 108, 88 }, new double[] { 92, 121 },
                    new double[] { -10, 121 }));
            Shape[] all = { panel, tab };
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
            double[][] orn = { { R - 10, 10 }, { R - 52, 84 }, { 108, 88 }, { 92, 121 } };
            for (double[] o : orn) {
                Point2D p = at.transform(new Point2D.Double(o[0], o[1]), null);
                double d = Math.max(3, 4.6 * Math.min(sx, sy));
                Path2D dm = poly(new double[] { p.getX(), p.getY() - d }, new double[] { p.getX() + d, p.getY() },
                        new double[] { p.getX(), p.getY() + d }, new double[] { p.getX() - d, p.getY() });
                g.setColor(navy);
                g.setStroke(new BasicStroke(1.6f));
                g.draw(dm);
                g.setPaint(new GradientPaint(0, (float) (p.getY() - d), goldHi, 0, (float) (p.getY() + d), goldLo));
                g.fill(dm);
            }

            // gold ring + shadow behind the avatar
            Rectangle ab = avatar.getBounds();
            double acx = ab.x + ab.width / 2.0, acy = ab.y + ab.height / 2.0, ar = ab.width / 2.0;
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

        int lastNf = -1;
        double panelR = 287;      // right edge of the name panel (template units); changes with the name length

        @Override public void doLayout() { layoutBar(); }

        static final double BAR_SCALE = 1.0;                  // size of the panels, tab and banner (1.0 = full size, lower = smaller)

        /** Placement in template coordinates (1037 x 582, left side); the right side is the mirror image. */
        void layoutBar() {
            int w = getWidth(), h = getHeight();
            if (w < 10 || h < 10) return;
            boolean left = side == 1;                         // bot = left, you = right
            double sx = w / 1037.0 * BAR_SCALE, sy = h / 582.0 * BAR_SCALE;
            int nf = (int) Math.max(13, Math.min(30, 21 * sy));
            if (nf != lastNf) {
                lastNf = nf;
                name.setFont(new Font("Segoe UI", Font.BOLD, nf));
                elo.setFont(new Font("Segoe UI", Font.BOLD, Math.max(10, nf - 6)));
                caps.setFont(SYM.deriveFont(Font.PLAIN, (float) Math.max(11, nf - 6)));
            }
            // x in template coordinates measured from the left edge (bot) or the right edge (you, mirrored)
            java.util.function.DoubleUnaryOperator px = X -> left ? X * sx : w - X * sx;

            // round avatar in the panel corner
            int s = (int) Math.max(36, 56 * sx);
            avatar.size = s;
            avatar.setBounds((int) px.applyAsDouble(41) - s / 2, (int) (41 * sy) - s / 2, s, s);

            Dimension d = name.getPreferredSize(), ed = elo.getPreferredSize(), cd = caps.getPreferredSize();
            // reserve room for a full row of captured pieces (8 pawns + a few others + material count), so the panel never jumps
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

            // clock inside the TIME tab under the panel
            int cw = (int) (84 * sx), ch = (int) (27 * sy);
            clock.setBounds((int) px.applyAsDouble(46) - cw / 2, (int) (104.5 * sy) - ch / 2, cw, ch);
        }

        void update() {
            boolean w = side == 0;
            name.setText(w ? playerName : (opp.human ? "Guest" : opp.name));
            elo.setText("elo : " + (w ? String.valueOf(PLAYER_ELO) : (opp.human ? "--" : String.valueOf(opp.elo))));

            Position vp = positions.get(view);
            int[] cnt = new int[13];
            for (int v : vp.b) { if (v > 0) cnt[v]++; else if (v < 0) cnt[6 - v]++; }
            int[] init = { 0, 8, 2, 2, 2, 1, 1 }, mat = { 0, 1, 3, 3, 5, 9, 0 };
            int matW = 0, matB = 0;
            for (int t = 1; t <= 5; t++) { matW += mat[t] * cnt[t]; matB += mat[t] * cnt[6 + t]; }
            int diff = w ? matW - matB : matB - matW;
            StringBuilder sb = new StringBuilder();
            int[] order = { P, N, B, R, Q };                    // pawns first, biggest piece last
            for (int t : order) {
                int missing = init[t] - cnt[(w ? 6 : 0) + t];
                char ch = (char) ((w ? 0x265A : 0x2654) + GLYPH[t]);
                for (int i = 0; i < missing; i++) sb.append(ch);
            }
            if (diff > 0) sb.append(sb.length() > 0 ? " " : "").append("(+").append(diff).append(")");
            caps.setText(sb.toString());
            caps.setForeground(new Color(0xE8EAF0));
            layoutBar();
        }
    }

    // ============================== UI: MOVE LIST ==============================
    static final int[] COL = { 40, 132 };

    @SuppressWarnings("serial")
    class RowView extends JComponent implements ListCellRenderer<Integer> {
        private static final long serialVersionUID = 1L;
        // history colours: a solid dark panel, bright text, gold for the move that is on the board
        private final Color hRowA = new Color(0x182034), hRowB = new Color(0x1D2640), hHead = new Color(0x26304D),
                hCur = new Color(0x2D3A5E), hLine = new Color(0x34415F), hText = new Color(0xF4F6FB),
                hDim = new Color(0xA9B7D3), hGold = new Color(0xEAD9A2), hChip = new Color(0xA9B7D3), hDark = new Color(0x1B1B1B);
        int row;
        @Override public Component getListCellRendererComponent(JList<? extends Integer> l, Integer v, int i, boolean s, boolean f) {
            row = i; return this;
        }
        @Override public Dimension getPreferredSize() { return new Dimension(100, 30); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            aa(g);
            int w = getWidth(), h = getHeight();
            int curRow = view == 0 ? 0 : (view + 1) / 2;
            g.setColor(row == 0 ? hHead : row == curRow ? hCur : row % 2 == 0 ? hRowB : hRowA);
            g.fillRect(0, 0, w, h);
            g.setFont(new Font("Segoe UI", Font.BOLD, 15));
            FontMetrics fm = g.getFontMetrics();
            int base = (h - fm.getHeight()) / 2 + fm.getAscent();
            if (row == 0) {
                boolean cur = curRow == 0;
                if (cur) { g.setColor(hGold); g.fillRect(0, 0, 4, h); }
                g.setColor(cur ? hGold : hText);
                g.drawString("Starting Position", 14, base);
                g.setColor(hLine);
                g.drawLine(0, h - 1, w, h - 1);
                g.dispose();
                return;
            }
            if (recs.isEmpty()) {
                g.setColor(hDim);
                g.drawString("No moves yet", 14, base);
                g.dispose();
                return;
            }
            g.setColor(hDim);
            g.drawString(String.format("%02d.", row), 8, base);
            for (int k = 0; k < 2; k++) {
                int idx = 2 * (row - 1) + k;
                if (idx >= recs.size()) break;
                MoveRec r = recs.get(idx);
                int x = COL[k];
                boolean cur = idx + 1 == view;
                if (cur) {
                    g.setColor(hGold);
                    g.fill(new RoundRectangle2D.Float(x - 4, 3, 88, h - 6, 10, 10));
                }
                Ellipse2D chip = new Ellipse2D.Double(x, (h - 22) / 2.0, 22, 22);   // light chip so black figurines show on the dark panel
                g.setColor(hChip);
                g.fill(chip);
                g.setColor(new Color(0, 0, 0, 110));
                g.setStroke(new BasicStroke(1f));
                g.draw(chip);
                drawPiece(g, r.piece, r.white, x + 2, (h - 18) / 2.0, 18);
                g.setColor(cur ? hDark : hText);
                g.drawString(r.shown(), x + 27, base);
            }
            g.dispose();
        }
    }

    // =====================================================================
    //  Slim scrollbar for the move history: the thumb grows and glows gold (animated) while the mouse is over it
    // =====================================================================
    static final class HistScrollUI extends javax.swing.plaf.basic.BasicScrollBarUI {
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
    static final class HistScrollBar extends JScrollBar {
        HistScrollBar() { super(JScrollBar.VERTICAL); }
        @Override public void updateUI() { setUI(new HistScrollUI()); }
        @Override public int getUnitIncrement(int direction) { return 30; }                                  // one history row per wheel step
        @Override public int getBlockIncrement(int direction) { return Math.max(30, getVisibleAmount() - 30); }
    }

    // ============================== UI: NAV ICONS (GLOSSY) ==============================
    static final Color PANEL_TOP = new Color(0x3A56A8), PANEL_BOT = new Color(0x1F3680), GOLD = new Color(0xEAD9A2), GOLD_DK = new Color(0xB89A55);
    static final Color NAV_BLUE = new Color(0x3A7BE0), NEW_GREEN = new Color(0x1F8FFF), MIRROR_ORANGE = new Color(0xF0B90B);   // New Game = blue, Mirror = yellow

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
    @SuppressWarnings("serial")
    static class SoftButton extends JButton {
        private static final long serialVersionUID = 1L;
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

    static final int EMOJI_COUNT = 6;

    /** Label whose text has a dark outline, so it stays readable on top of the background picture. */
    @SuppressWarnings("serial")
    static class ShadowLabel extends JLabel {
        private static final long serialVersionUID = 1L;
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

    /** Vector emoji face: 0 smile, 1 laugh, 2 cool, 3 angry, 4 cry, 5 wow. */
    static void drawEmoji(Graphics2D g, int type, double cx, double cy, double r) {
        Color face = type == 3 ? new Color(0xF0654A) : new Color(0xFFD23F);
        g.setPaint(new GradientPaint((float) cx, (float) (cy - r), mix(face, Color.WHITE, 0.35), (float) cx, (float) (cy + r), mix(face, Color.BLACK, 0.12)));
        Ellipse2D head = new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r);
        g.fill(head);
        g.setColor(new Color(0x8A5A00));
        g.setStroke(new BasicStroke((float) (r * 0.07)));
        g.draw(head);
        Color ink = new Color(0x3A2500);
        g.setColor(ink);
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

    /** Dark rounded square button with a white icon: 0 = emoji face, 1 = flag (resign). Glows, pops and the flag waves on hover. */
    @SuppressWarnings("serial")
    static class IconButton extends JButton {
        private static final long serialVersionUID = 1L;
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

    /** Emoji, resign and history buttons: they float in the lower left corner of the window. */
    JPanel buildTools() {
        JPanel center = new JPanel(new GridLayout(0, 1, 0, 10));
        center.setOpaque(false);
        JButton emo = new IconButton(0, "Send an emoji or a message");
        emo.addActionListener(e -> showEmojiPicker(emo));
        JButton flag = new IconButton(1, "Resign");
        flag.addActionListener(e -> resign());
        center.add(flag);                       // flag on top
        center.add(emo);                        // emoji below
        return center;
    }

    JButton navButton(int type, String tip, Runnable r) {
        JButton b = new SoftButton(null, new NavIcon(type), NAV_BLUE);
        b.setToolTipText(tip);
        b.addActionListener(e -> r.run());
        return b;
    }

    // ============================== WINDOW ==============================
    JMenuItem item(String text, KeyStroke ks, Runnable r) {
        JMenuItem i = new JMenuItem(text);
        if (ks != null) i.setAccelerator(ks);
        i.addActionListener(e -> r.run());
        return i;
    }

    JMenuBar buildMenu() {
        int ctrl = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
        JMenu game = new JMenu("Game");
        game.setMnemonic('G');
        game.add(item("New Game", KeyStroke.getKeyStroke(KeyEvent.VK_N, ctrl), () -> { if (confirmAbandon()) newGame(); }));
        game.add(item("Mirror Board", KeyStroke.getKeyStroke(KeyEvent.VK_F, ctrl), this::mirror));
        game.add(item("Resign", null, this::resign));
        game.addSeparator();
        game.add(item("Copy PGN", KeyStroke.getKeyStroke(KeyEvent.VK_C, ctrl | InputEvent.SHIFT_DOWN_MASK), this::copyPgn));
        game.addSeparator();
        JMenu pawnSnd = new JMenu("Pawn Sound");
        ButtonGroup bg = new ButtonGroup();
        JRadioButtonMenuItem wood = new JRadioButtonMenuItem("Wood", true);
        JRadioButtonMenuItem metalItem = new JRadioButtonMenuItem("Metal");
        wood.addActionListener(e -> { Sfx.setMetal(false); Sfx.play(Sfx.PAWN); });
        metalItem.addActionListener(e -> { Sfx.setMetal(true); Sfx.play(Sfx.PAWN); });
        bg.add(wood); bg.add(metalItem);
        pawnSnd.add(wood); pawnSnd.add(metalItem);
        game.add(pawnSnd);

        // board colour themes
        JMenu themes = new JMenu("Board Theme");
        ButtonGroup tg = new ButtonGroup();
        Object[][] TH = {
            { "Classic Wood", 0xE3C58E, 0x7C3F20, 0xD6B070 },
            { "Ocean Blue",   0xD8D8D4, 0x93ABCB, 0x6B86B0 },
            { "Emerald",      0xEFE8D0, 0x4E8B5F, 0x8A6B3A },
            { "Royal Purple", 0xE8DDF2, 0x7A5AA6, 0xB89A55 } };
        for (Object[] t : TH) {
            JRadioButtonMenuItem mi = new JRadioButtonMenuItem((String) t[0], t[0].equals("Classic Wood"));
            mi.addActionListener(e -> board.setTheme((Integer) t[1], (Integer) t[2], (Integer) t[3]));
            tg.add(mi);
            themes.add(mi);
        }
        game.add(themes);

        JCheckBoxMenuItem snd = new JCheckBoxMenuItem("Sound", true);
        snd.addActionListener(e -> Sfx.enabled = snd.isSelected());
        game.add(snd);
        game.add(item("Exit", null, this::dispose));

        JMenu moves = new JMenu("Moves");
        moves.setMnemonic('M');
        moves.add(item("Undo Move", KeyStroke.getKeyStroke(KeyEvent.VK_Z, ctrl), this::undo));
        moves.add(item("Show / Hide History", KeyStroke.getKeyStroke(KeyEvent.VK_H, ctrl), this::toggleHistory));
        moves.addSeparator();
        moves.add(item("First Move", KeyStroke.getKeyStroke(KeyEvent.VK_HOME, 0), () -> setView(0)));
        moves.add(item("Previous Move", KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, 0), () -> setView(view - 1)));
        moves.add(item("Next Move", KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, 0), () -> setView(view + 1)));
        moves.add(item("Last Move", KeyStroke.getKeyStroke(KeyEvent.VK_END, 0), () -> setView(positions.size() - 1)));

        JMenuBar mb = new JMenuBar();
        mb.add(game); mb.add(moves);
        return mb;
    }

    JPanel buildSide() {
        JPanel p = new JPanel(new BorderLayout(0, 8));
        sidePanel = p;
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(8, 6, 10, 8));
        p.setPreferredSize(new Dimension(250, 0));

        JLabel h = new JLabel("Moves:") {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                aa(g);
                g.setColor(new Color(255, 255, 255, 215));
                g.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 12, 12));
                g.dispose();
                super.paintComponent(g0);
            }
        };
        h.setOpaque(false);
        h.setBorder(new EmptyBorder(2, 8, 2, 8));
        h.setFont(new Font("Segoe UI", Font.BOLD, 13));
        JPanel space = new JPanel();                       // empty area reserved for the chat popup
        space.setOpaque(false);
        space.setPreferredSize(new Dimension(100, 8));
        JPanel head = new JPanel(new BorderLayout(0, 4));
        head.setOpaque(false);
        head.add(space, BorderLayout.NORTH);
        p.add(head, BorderLayout.NORTH);

        list.setCellRenderer(new RowView());
        list.setFixedCellHeight(30);
        list.setFocusable(false);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int i = list.locationToIndex(e.getPoint());
                if (i < 0) return;
                Rectangle rc = list.getCellBounds(i, i);
                if (rc == null || !rc.contains(e.getPoint())) return;
                if (i == 0) { setView(0); return; }
                if (recs.isEmpty()) return;
                int idx = Math.min(2 * (i - 1) + (e.getX() >= 126 ? 1 : 0), recs.size() - 1);
                setView(idx + 1);
            }
        });
        list.setOpaque(false);
        JScrollPane sp = new JScrollPane(list);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);   // avoids smearing with transparent rows
        sp.setBorder(BorderFactory.createLineBorder(new Color(0xB89A55), 2));
        sp.getViewport().setOpaque(true);                         // solid dark panel: the history stays readable on any background picture
        sp.getViewport().setBackground(new Color(0x141A2B));
        sp.setVerticalScrollBar(new HistScrollBar());             // slim scrollbar with an animated hover
        histPane = sp;
        JPanel histHolder = new JPanel(null) {                    // history sits in the lower right box, not the whole sidebar
            @Override public void doLayout() {
                int hh = getHeight();
                sp.setBounds(0, (int) (hh * 0.44), getWidth(), (int) (hh * 0.52));
            }
        };
        histHolder.setOpaque(false);
        histHolder.add(sp);
        p.add(histHolder, BorderLayout.CENTER);

        bFirst = navButton(0, "First move", () -> setView(0));
        bPrev  = navButton(1, "Previous move", () -> setView(view - 1));
        bNext  = navButton(2, "Next move", () -> setView(view + 1));
        bLast  = navButton(3, "Last move", () -> setView(positions.size() - 1));
        JPanel nav = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
        nav.setOpaque(false);
        for (JButton b : new JButton[] { bFirst, bPrev, bNext, bLast }) { b.setPreferredSize(new Dimension(38, 30)); nav.add(b); }

        JLabel ol = new JLabel("Opponent:");
        ol.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        combo = new JComboBox<>(OPPS);
        combo.setFocusable(false);
        combo.addActionListener(e -> {
            if (ignoreCombo) return;
            Opp n = (Opp) combo.getSelectedItem();
            if (n == opp) return;
            if (!confirmAbandon()) { ignoreCombo = true; combo.setSelectedItem(opp); ignoreCombo = false; return; }
            opp = n;
            newGame();
        });
        JButton ng = new SoftButton("New Game", new ToolIcon(0), NEW_GREEN);
        ng.setFont(new Font("Segoe UI", Font.BOLD, 13));
        ng.addActionListener(e -> { if (confirmAbandon()) newGame(); });
        JButton mb = new SoftButton("Mirror Board", new ToolIcon(1), MIRROR_ORANGE);
        mb.setFont(new Font("Segoe UI", Font.BOLD, 13));
        mb.setForeground(new Color(0x3A2A00));
        mb.addActionListener(e -> mirror());

        JPanel south = new JPanel(new GridLayout(0, 1, 0, 6));
        south.setOpaque(false);
        south.add(nav); south.add(ng); south.add(mb);
        p.add(south, BorderLayout.SOUTH);
        return p;
    }

    OpenChess(String player) {
        super("Open Chess");
        this.playerName = (player == null || player.isEmpty()) ? "Player" : player;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        topBar = new PlayerBar(1);
        bottomBar = new PlayerBar(0);
        setJMenuBar(buildMenu());
        setGlassPane(chat);
        chat.setVisible(true);
        setContentPane(new BgPanel());
        JPanel mid = new JPanel(null) {
            @Override public void doLayout() {
                int w = getWidth(), h = getHeight();
                board.setBounds(0, 0, w, h);                       // board centred in the whole window
                sidePanel.setBounds(w - 250, 0, 250, h);           // sidebar floats over the right edge
                edgeTab.setBounds(histPane.isVisible() ? w - 250 - 18 : w - 24, (int) (h * 0.46) + 40, 24, 64);
                tools.setBounds(12, h - (2 * 52 + 10) - 14, 52, 2 * 52 + 10);   // lower left corner, stacked
                topBar.setBounds(0, 0, w, h);                      // the two profile bars overlay the whole area
                bottomBar.setBounds(0, 0, w, h);
            }
        };
        mid.setOpaque(false);
        mid.setPreferredSize(new Dimension(900, 640));
        tools = buildTools();
        edgeTab = new EdgeTab();
        mid.add(tools);                                            // added first = painted on top
        mid.add(edgeTab);
        mid.add(topBar);
        mid.add(bottomBar);
        mid.add(buildSide());
        mid.add(board);
        add(mid, BorderLayout.CENTER);

        BufferedImage icon = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D ig = icon.createGraphics();
        aa(ig);
        ig.setColor(DARK_SQ);
        ig.fill(new RoundRectangle2D.Float(0, 0, 64, 64, 16, 16));
        drawPiece(ig, N, true, 4, 4, 56);
        ig.dispose();
        setIconImage(icon);

        addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent e) { tick.stop(); gameId++; chat.clear(); }
        });
        setMinimumSize(new Dimension(1010, 700));
        setSize(1060, 820);
        setLocationRelativeTo(null);
        setExtendedState(JFrame.MAXIMIZED_BOTH);                   // start maximized
        newGame();
        tick.start();
    }

    /** Opens the game window (call this from your Royal Gambit "Player vs Bot" button). */
    public static void open(String player) {
        SwingUtilities.invokeLater(() -> {
            OpenChess oc = new OpenChess(player);
            oc.setVisible(true);
        });
    }

    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        open(args.length > 0 ? args[0] : "Andy");
    }
}