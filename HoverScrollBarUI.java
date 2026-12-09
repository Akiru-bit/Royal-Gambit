import javax.swing.*;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * Slim scrollbar that fades to a gold highlight when the mouse is over it
 * (and stays highlighted while it is being dragged).
 * Keep this file in the same folder as Page.java and RoyalGambit.java.
 *
 * Usage:  HoverScrollBarUI.apply(scrollPane);
 */
public class HoverScrollBarUI extends BasicScrollBarUI {

    private float t;                 // 0 = idle ... 1 = hovered (animated)
    private boolean hover;
    private javax.swing.Timer anim;

    /** Applies the hover-highlight scrollbar to a scroll pane's vertical bar. */
    public static void apply(JScrollPane sp) {
        JScrollBar bar = sp.getVerticalScrollBar();
        bar.setUI(new HoverScrollBarUI());
        bar.setOpaque(false);
        bar.setPreferredSize(new Dimension(14, 0));
    }

    @Override protected void installListeners() {
        super.installListeners();
        anim = new javax.swing.Timer(15, e -> {
            float target = hover || isDragging ? 1f : 0f;
            t += (target - t) * 0.25f;
            if (Math.abs(target - t) < 0.01f) { t = target; anim.stop(); }
            scrollbar.repaint();
        });
        scrollbar.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e)  { hover = true;  anim.start(); }
            @Override public void mouseExited(MouseEvent e)   { hover = false; anim.start(); }
            @Override public void mouseReleased(MouseEvent e) { anim.start(); }
        });
    }

    @Override protected void uninstallListeners() {
        if (anim != null) anim.stop();
        super.uninstallListeners();
    }

    private static Color mix(Color a, Color b, float k) {
        return new Color(
            Math.round(a.getRed()   + (b.getRed()   - a.getRed())   * k),
            Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * k),
            Math.round(a.getBlue()  + (b.getBlue()  - a.getBlue())  * k));
    }

    private JButton zero() {
        JButton b = new JButton();
        Dimension d = new Dimension(0, 0);
        b.setPreferredSize(d);
        b.setMinimumSize(d);
        b.setMaximumSize(d);
        return b;
    }

    @Override protected JButton createDecreaseButton(int orientation) { return zero(); }
    @Override protected JButton createIncreaseButton(int orientation) { return zero(); }

    @Override protected void paintTrack(Graphics g0, JComponent c, Rectangle r) {
        Graphics2D g = (Graphics2D) g0.create();
        RoyalGambit.aa(g);
        g.setColor(new Color(255, 255, 255, Math.round(60 + 60 * t)));   // track brightens on hover
        g.fill(new RoundRectangle2D.Float(r.x + 2, r.y, r.width - 4, r.height, r.width, r.width));
        g.dispose();
    }

    @Override protected void paintThumb(Graphics g0, JComponent c, Rectangle r) {
        if (r.isEmpty() || !scrollbar.isEnabled()) return;
        Graphics2D g = (Graphics2D) g0.create();
        RoyalGambit.aa(g);
        float k = isDragging ? 1f : t;
        g.setColor(mix(Page.BLUE_EDGE, Page.GOLD, k));                    // blue -> gold
        int pad = Math.round(3 - 2 * k);                                  // thumb widens slightly
        g.fill(new RoundRectangle2D.Float(r.x + pad, r.y + 1, r.width - 2 * pad, r.height - 2,
                r.width, r.width));
        g.dispose();
    }

    @Override public Dimension getPreferredSize(JComponent c) { return new Dimension(14, 14); }
}