import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ROYAL GAMBIT - interactive chess tutorial, shown before a Player vs Bot match.
 * Needs GameBoard.java, Chess.java, Page.java, PieceArt.java and RoyalGambit.java in the same folder.
 * The lesson board is now a 3D board (perspective view, wooden frame, a-h / 1-8 on the frame, turned wooden pieces),
 * drawn by the self-contained Tut3D kit at the bottom of this file, so no extra files are needed for it.
 *
 *   ChessTutorial.show(parent, onFinish)
 *
 * onFinish runs when the tutorial is completed OR skipped (so the match can start either way).
 * Instructor: "Wise Chess Master" - 10 lessons, text-to-speech narration (Windows PowerShell speech),
 * every exercise is checked with the real move generator (Chess.Position.legal()).
 */
public class ChessTutorial {

    // ----- one lesson: some text, a position, and (optionally) the move the player must make -----
    private static class Lesson {
        final String title, text, setup, success;
        final int from, to;                       // required move; to == -1 means "just read"
        Lesson(String title, String text, String setup, String from, String to, String success) {
            this.title = title; this.text = text; this.setup = setup; this.success = success;
            this.from = from == null ? -1 : sq(from);
            this.to = to == null ? -1 : sq(to);
        }
        boolean hasTask() { return to >= 0; }
    }

    // setup: "start" = normal start position, "-g1" removes a piece, "wRd4" puts a white rook on d4.
    private static final Lesson[] LESSONS = {
        new Lesson("The Board and the Goal",
            "Welcome, I am the Wise Chess Master. The board has 64 squares. White always moves first, "
          + "then you take turns. The goal is to checkmate the enemy king, which means attacking it so it cannot escape. "
          + "Each side starts with 8 pawns, 2 rooks, 2 knights, 2 bishops, 1 queen and 1 king. "
          + "When you are ready, press Next Part.",
            "start", null, null, null),
        new Lesson("The Pawn",
            "Pawns move forward one square. On their first move they may go two squares. "
          + "They capture one square diagonally forward, never straight ahead. "
          + "Try it: move the pawn from e2 to e4.",
            "wPe2,wKg1,bKb8", "e2", "e4", "Well done! A pawn can jump two squares from its starting square."),
        new Lesson("The Rook",
            "The rook moves in straight lines: forward, backward and sideways, as far as the path is clear. "
          + "Move the rook from d4 to h4.",
            "wRd4,wKg1,bKb8", "d4", "h4", "Perfect! Rooks love open files and open ranks."),
        new Lesson("The Bishop",
            "The bishop moves diagonally, any distance, and always stays on the same colour of square. "
          + "Move the bishop from c1 to a3.",
            "wBc1,wKg1,bKh8", "c1", "a3", "Great! Each side has one light-squared and one dark-squared bishop."),
        new Lesson("The Queen",
            "The queen is the strongest piece. She moves like a rook and a bishop together. "
          + "Move the queen from d1 to h5.",
            "wQd1,wKg1,bKb8", "d1", "h5", "Excellent! Protect your queen, but do not be afraid to use her."),
        new Lesson("The Knight",
            "The knight moves in an L shape: two squares one way, then one square sideways. "
          + "It is the only piece that can jump over others. Move the knight from b1 to c3.",
            "wNb1,wKa1,bKh8", "b1", "c3", "Nice jump! Knights are strong near the centre of the board."),
        new Lesson("The King and Check",
            "The king moves one square in any direction, but never onto a square that is attacked. "
          + "When the king is attacked, that is called check, and you must escape it. "
          + "Give check: move your rook from a1 to a8 to attack the black king.",
            "wRa1,wKg1,bKg8", "a1", "a8", "That is check! The black king must now respond to the attack."),
        new Lesson("Castling",
            "Castling is a special move that protects your king and activates your rook. "
          + "The king moves two squares toward a rook, and the rook jumps to the other side. "
          + "It is only allowed if neither piece has moved, nothing is in between, and the king is not in check. "
          + "The squares next to your king are empty now. Castle by moving the king from e1 to g1.",
            "start,-f1,-g1", "e1", "g1", "You castled! Your king is safe and your rook is in play."),
        new Lesson("Promotion and En Passant",
            "When a pawn reaches the far end of the board it is promoted, usually to a queen. "
          + "There is also en passant: if an enemy pawn jumps two squares and lands beside your pawn, "
          + "you may capture it as if it had moved only one square, but only on the very next move. "
          + "Now promote your pawn: move it from a7 to a8.",
            "wPa7,wKg1,bKg6", "a7", "a8", "Promoted! A pawn that travels all the way becomes a powerful piece."),
        new Lesson("Checkmate",
            "Checkmate ends the game: the king is in check and has no way out. "
          + "A draw happens by stalemate, repetition, the fifty move rule or too little material. "
          + "Here the black king is trapped behind its own pawns. Deliver mate with the rook from a1 to a8.",
            "wRa1,wKg1,bKg8,bPf7,bPg7,bPh7", "a1", "a8", "Checkmate! You have learned the basics.")
    };

    static int sq(String a) { return (8 - (a.charAt(1) - '0')) * 8 + (a.charAt(0) - 'a'); }

    /** Always opens the tutorial (use this from the menu so players can replay it any time). */
    public static void show(Component parent, Runnable onFinish) { new ChessTutorial(parent, onFinish).open(); }

    // remembers on this computer that the tutorial was already shown
    private static final java.util.prefs.Preferences PREFS =
            java.util.prefs.Preferences.userNodeForPackage(ChessTutorial.class);

    static boolean wasShown() { return PREFS.getBoolean("tutorialShown", false); }

    /**
     * Use this before a Player vs Bot match: shows the tutorial only the FIRST time,
     * afterwards it calls onFinish straight away so the match starts immediately.
     */
    public static void showOnce(Component parent, Runnable onFinish) {
        if (wasShown()) onFinish.run();
        else show(parent, onFinish);
    }

    /** Standalone test only: java ChessTutorial. In the real game it is opened from GameBoard.playBot. */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame owner = new JFrame();              // Page.dialog needs a window to attach to
            owner.setUndecorated(true);
            owner.setSize(1, 1);
            owner.setLocationRelativeTo(null);
            show(owner, () -> System.exit(0));
        });
    }

    // =====================================================================
    //  State
    // =====================================================================
    private final Component parent;
    private final Runnable onFinish;
    private JDialog dialog;
    private BoardView view;
    private JTextArea speech;
    private ProgressBar progress;
    private JLabel stepLabel, titleLabel;
    private TBtn bBack, bNext, bShow, bMute;
    private int index = 0;                  // 0..LESSONS.length-1, LESSONS.length = completion screen
    private Chess.Position pos;
    private int sel = -1;
    private boolean solved, muted, ended, showTarget;
    private final List<Chess.Move> selMoves = new ArrayList<>();

    // persistent speech engine (started once, so there is no start-up delay for each sentence)
    private Process voiceProc;
    private BufferedWriter voiceIn;

    private ChessTutorial(Component parent, Runnable onFinish) { this.parent = parent; this.onFinish = onFinish; }

    // =====================================================================
    //  Window
    // =====================================================================
    /** Removes the X from the dialog's custom title bar (leaves Minimize and Maximize). */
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
        startVoiceEngine();                               // warm up the voice while the window is built
        dialog = Page.dialog(parent, "Wise Chess Master - Tutorial", 1010, 730);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        Dimension scr = Toolkit.getDefaultToolkit().getScreenSize();     // never taller than the screen
        dialog.setSize(Math.min(1010, scr.width - 40), Math.min(730, scr.height - 80));
        dialog.setResizable(true);
        dialog.setMinimumSize(new Dimension(780, 520));
        dialog.setLocationRelativeTo(parent);
        removeCloseButton(dialog.getRootPane().getJMenuBar());   // title bar keeps only Minimize + Maximize

        JPanel p = (JPanel) dialog.getContentPane();
        view = new BoardView();
        view.setPreferredSize(new Dimension(560, 560));
        p.add(view, BorderLayout.CENTER);
        p.add(buildSide(), BorderLayout.EAST);

        dialog.addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent e) { shutdownVoice(); cancelDemo(); if (typeTimer != null) typeTimer.stop(); finish(); }
        });
        load(0);
        dialog.setVisible(true);
    }

    private JPanel buildSide() {
        JPanel side = new JPanel();
        side.setOpaque(false);
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBorder(new EmptyBorder(0, 20, 0, 0));
        side.setPreferredSize(new Dimension(340, 560));

        stepLabel = new JLabel(" ");
        stepLabel.setFont(new Font(RoyalGambit.SANS, Font.BOLD, 13));
        stepLabel.setForeground(Page.GOLD_LIGHT);
        stepLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        progress = new ProgressBar();
        progress.setAlignmentX(Component.LEFT_ALIGNMENT);

        // instructor card
        JPanel card = new JPanel(new BorderLayout(10, 6)) {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                RoyalGambit.aa(g);
                Shape s = new RoundRectangle2D.Float(1, 1, getWidth() - 3, getHeight() - 3, 16, 16);
                g.setColor(GameBoard.alpha(GameBoard.PANEL_BG, 215));
                g.fill(s);
                g.setColor(GameBoard.alpha(Page.GOLD, 160));
                g.setStroke(new BasicStroke(1.6f));
                g.draw(s);
                Page.drawAvatar(g, Page.COACHES[0].look, 12, 10, 48);   // same man avatar as PLAY A COACH
                g.dispose();
            }
        };
        card.setOpaque(false);
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setBorder(new EmptyBorder(12, 72, 12, 12));
        JPanel head = new JPanel(new GridLayout(2, 1));
        head.setOpaque(false);
        JLabel name = new JLabel("Wise Chess Master");
        name.setFont(new Font(RoyalGambit.SANS, Font.BOLD, 16));
        name.setForeground(GameBoard.TEXT);
        titleLabel = new JLabel(" ");
        titleLabel.setFont(new Font(RoyalGambit.SANS, Font.BOLD, 13));
        titleLabel.setForeground(Page.GOLD_LIGHT);
        head.add(name);
        head.add(titleLabel);
        card.add(head, BorderLayout.CENTER);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 72));
        card.setPreferredSize(new Dimension(300, 72));

        speech = new JTextArea();
        speech.setEditable(false);
        speech.setLineWrap(true);
        speech.setWrapStyleWord(true);
        speech.setOpaque(false);
        speech.setForeground(GameBoard.TEXT);
        speech.setFont(new Font(RoyalGambit.SANS, Font.PLAIN, 15));
        speech.setBorder(new EmptyBorder(10, 12, 10, 12));
        JScrollPane sp = new JScrollPane(speech, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.setBorder(null);
        JPanel bubble = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                RoyalGambit.aa(g);
                Shape s = new RoundRectangle2D.Float(1, 1, getWidth() - 3, getHeight() - 3, 16, 16);
                g.setColor(GameBoard.alpha(GameBoard.PANEL_BG, 205));
                g.fill(s);
                g.setColor(GameBoard.alpha(Page.GOLD, 150));
                g.setStroke(new BasicStroke(1.5f));
                g.draw(s);
                g.dispose();
            }
        };
        bubble.setOpaque(false);
        bubble.add(sp, BorderLayout.CENTER);
        bubble.setAlignmentX(Component.LEFT_ALIGNMENT);

        bMute   = new TBtn("MUTE", this::toggleMute);
        bShow   = new TBtn("SHOW ME", () -> { cancelDemo(); showTarget = true; startDemo(); });
        bBack   = new TBtn("BACK", () -> { if (index > 0) load(index - 1); });
        bNext   = new TBtn("NEXT PART", this::next);
        TBtn bSkip = new TBtn("SKIP TUTORIAL", this::skip);

        JPanel r1 = new JPanel(new GridLayout(1, 2, 8, 0));
        r1.setOpaque(false);
        r1.add(bMute); r1.add(bShow);
        JPanel r2 = new JPanel(new GridLayout(1, 2, 8, 0));
        r2.setOpaque(false);
        r2.add(bBack); r2.add(bNext);
        for (JPanel r : new JPanel[] { r1, r2 }) {
            r.setAlignmentX(Component.LEFT_ALIGNMENT);
            r.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        }
        bSkip.setAlignmentX(Component.LEFT_ALIGNMENT);
        bSkip.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        side.add(stepLabel);
        side.add(Box.createVerticalStrut(6));
        side.add(progress);
        side.add(Box.createVerticalStrut(12));
        side.add(card);
        side.add(Box.createVerticalStrut(10));
        side.add(bubble);
        side.add(Box.createVerticalStrut(10));
        side.add(r1);
        side.add(Box.createVerticalStrut(8));
        side.add(r2);
        side.add(Box.createVerticalStrut(8));
        side.add(bSkip);
        return side;
    }

    // =====================================================================
    //  Lesson flow
    // =====================================================================
    private void load(int i) {
        index = i;
        sel = -1; selMoves.clear(); showTarget = false;
        boolean finalScreen = i >= LESSONS.length;
        Lesson l = finalScreen ? null : LESSONS[i];
        pos = l == null ? Chess.Position.start() : build(l.setup);
        solved = finalScreen || !l.hasTask();
        String text = finalScreen
                ? "Congratulations, you finished the tutorial! You know how every piece moves, and the special rules. "
                + "Now it is time to face your opponent. Good luck, and have fun!"
                : l.text;
        stepLabel.setText(finalScreen ? "TUTORIAL COMPLETE" : "LESSON " + (i + 1) + " OF " + LESSONS.length);
        titleLabel.setText(finalScreen ? "Ready to play" : l.title);
        progress.value = finalScreen ? LESSONS.length : i;
        progress.repaint();
        say(text);
        updateButtons();
        view.repaint();
        cancelDemo();
        if (!solved) {                                  // watch first (after a short pause), then try it yourself
            demoDelay = new javax.swing.Timer(400, e -> startDemo());
            demoDelay.setRepeats(false);
            demoDelay.start();
        }
    }

    private javax.swing.Timer demoDelay;

    private void cancelDemo() {
        if (demoDelay != null) demoDelay.stop();
        if (view != null) view.stopAnim();
    }

    /** The Wise Chess Master shows the move: the piece slides to its target square. */
    private void startDemo() {
        if (index >= LESSONS.length || solved) return;
        Lesson l = LESSONS[index];
        if (!l.hasTask() || pos.b[l.from] == 0) return;
        view.animate(l.from, l.to, pos.b[l.from], true, null);
    }

    private void updateButtons() {
        boolean finalScreen = index >= LESSONS.length;
        bBack.setEnabled(index > 0 && !finalScreen);
        bNext.setText(finalScreen ? "START MATCH" : index == LESSONS.length - 1 ? "FINISH" : "NEXT PART");
        bNext.setEnabled(true);                 // always clickable: Next Part never gets stuck
        bShow.setEnabled(!solved);
        bMute.setText(muted ? "UNMUTE" : "MUTE");
    }

    /** Next Part always goes straight to the next lesson. */
    private void next() {
        if (index >= LESSONS.length) { dialog.dispose(); return; }        // finish() runs from windowClosed
        load(index + 1);
    }

    private void skip() {
        int ok = JOptionPane.showConfirmDialog(dialog,
                "Skip the tutorial?", "Skip tutorial", JOptionPane.YES_NO_OPTION);
        if (ok == JOptionPane.YES_OPTION) dialog.dispose();
    }

    private void finish() {
        if (ended) return;
        ended = true;
        try { PREFS.putBoolean("tutorialShown", true); } catch (Exception ignored) { }   // never show it automatically again
        SwingUtilities.invokeLater(onFinish);
    }

    /** Builds a lesson position on top of the real start position. */
    private static Chess.Position build(String setup) {
        Chess.Position p = Chess.Position.start();
        if (!setup.startsWith("start")) Arrays.fill(p.b, 0);
        for (String tok : setup.split(",")) {
            tok = tok.trim();
            if (tok.equals("start") || tok.isEmpty()) continue;
            if (tok.startsWith("-")) { p.b[sq(tok.substring(1))] = 0; continue; }
            int v = "PNBRQK".indexOf(tok.charAt(1)) + 1;
            p.b[sq(tok.substring(2))] = tok.charAt(0) == 'w' ? v : -v;
        }
        return p;
    }

    // =====================================================================
    //  Narration (text + text-to-speech through ONE long-running Windows PowerShell)
    //  The voice engine is started once and kept alive, so each sentence starts instantly.
    // =====================================================================
    private String fullText = "";
    private javax.swing.Timer typeTimer;

    private void say(String text) {
        fullText = text == null ? "" : text;
        typeText(fullText);                               // the description is "written" while the master speaks
        speak(fullText);
    }

    /** Typewriter animation: the words appear one by one, roughly at the pace of the voice. */
    private void typeText(final String text) {
        if (typeTimer != null) typeTimer.stop();
        speech.setText("");
        final int[] n = { 0 };
        typeTimer = new javax.swing.Timer(10, e -> {                     // fast: 3 characters every 10 ms
            n[0] = Math.min(text.length(), n[0] + 3);
            speech.setText(text.substring(0, n[0]));
            speech.setCaretPosition(speech.getDocument().getLength());   // keeps the newest words in view
            if (n[0] >= text.length()) ((javax.swing.Timer) e.getSource()).stop();
        });
        typeTimer.start();
    }

    private void toggleMute() {
        muted = !muted;
        if (muted) stopVoice(); else speak(fullText);
        updateButtons();
    }

    private synchronized void startVoiceEngine() {
        if (voiceProc != null && voiceProc.isAlive()) return;
        try {
            String script =
                  "[Console]::InputEncoding = [Text.Encoding]::UTF8; "
                + "Add-Type -AssemblyName System.Speech; "
                + "$s = New-Object System.Speech.Synthesis.SpeechSynthesizer; "
                // Wise Chess Master: a deep, older male voice (falls back step by step if the PC lacks one)
                + "$s.Volume = 90; $s.Rate = -1; "                    // soft volume, calm unhurried pace
                + "$s.SetOutputToDefaultAudioDevice(); "              // open the sound device right away
                // preferred voice: Microsoft Mark, then David, then the soft female Windows voices, then any female voice
                + "$v = @($s.GetInstalledVoices() | Where-Object { $_.Enabled } | ForEach-Object { $_.VoiceInfo }); "
                + "$pick = $null; "
                + "foreach ($n in 'Mark','David','Zira','Hazel','Aria','Jenny','Susan','Eva','Catherine') { "
                + "  if (-not $pick) { $pick = $v | Where-Object { $_.Name -like ('*' + $n + '*') } | Select-Object -First 1 } } "
                + "if (-not $pick) { $pick = $v | Where-Object { $_.Gender -eq 'Female' } | Select-Object -First 1 } "
                + "if ($pick) { try { $s.SelectVoice($pick.Name) } catch { } } "
                // warm-up: one silent word so the first real sentence starts instantly
                + "$s.Volume = 0; [void]$s.Speak('a'); $s.Volume = 90; "
                // each line is cut into sentences and queued, so audio starts on the first sentence
                + "while (($l = [Console]::In.ReadLine()) -ne $null) { "
                + "  if ($l -eq '__STOP__') { $s.SpeakAsyncCancelAll() } "
                + "  elseif ($l.Length -gt 0) { "
                + "    foreach ($part in ($l -split '(?<=[.!?:])\\s+')) { "
                + "      if ($part.Trim().Length -gt 0) { [void]$s.SpeakAsync($part) } } "
                + "  } "
                + "}";
            final Process pr = new ProcessBuilder("powershell", "-NoProfile", "-NonInteractive",
                    "-ExecutionPolicy", "Bypass", "-Command", script).redirectErrorStream(true).start();
            voiceProc = pr;
            voiceIn = new BufferedWriter(new OutputStreamWriter(pr.getOutputStream(), "UTF-8"));
            Thread drain = new Thread(() -> {               // keep the pipe empty so the process never blocks
                try (InputStream in = pr.getInputStream()) { while (in.read() != -1) { /* ignore */ } }
                catch (IOException ignored) { }
            }, "tutorial-voice-drain");
            drain.setDaemon(true);
            drain.start();
        } catch (Exception ex) {
            voiceProc = null;                               // no speech available: the text is still shown
            voiceIn = null;
        }
    }

    private synchronized void sendVoice(String line) {
        try {
            if (voiceProc == null || !voiceProc.isAlive()) startVoiceEngine();
            if (voiceIn == null) return;
            voiceIn.write(line);
            voiceIn.write("\n");
            voiceIn.flush();
        } catch (IOException ex) {
            voiceProc = null;
            voiceIn = null;
        }
    }

    private void speak(String text) {
        stopVoice();
        if (muted || text == null || text.trim().isEmpty()) return;
        sendVoice(text.replace("\r", " ").replace("\n", " ").trim());
    }

    /** Cuts the current sentence immediately (the engine stays alive). */
    private void stopVoice() { sendVoice("__STOP__"); }

    private synchronized void shutdownVoice() {
        try { if (voiceIn != null) { voiceIn.write("__STOP__\n"); voiceIn.close(); } } catch (IOException ignored) { }
        if (voiceProc != null) voiceProc.destroyForcibly();
        voiceProc = null;
        voiceIn = null;
    }

    // =====================================================================
    //  Input
    // =====================================================================
    private void click(int s) {
        if (solved || index >= LESSONS.length) return;
        Lesson l = LESSONS[index];
        if (sel >= 0) {
            Chess.Move chosen = null;
            for (Chess.Move m : selMoves) if (m.to == s) { chosen = m; if (m.promo == Chess.Q) break; }
            if (chosen != null) {
                if (chosen.from == l.from && chosen.to == l.to) {
                    int movedPiece = pos.b[chosen.from];
                    pos = pos.make(chosen);
                    view.animate(chosen.from, chosen.to, movedPiece, false, null);
                    solved = true; sel = -1; selMoves.clear(); showTarget = false;
                    say(l.success);
                    updateButtons();
                } else {
                    sel = -1; selMoves.clear();
                    say("That is a legal move, but this lesson asks for a different one. " + l.text.substring(l.text.lastIndexOf('.', l.text.length() - 2) + 1).trim());
                }
                view.repaint();
                return;
            }
        }
        int piece = pos.b[s];
        selMoves.clear();
        if (piece != 0 && (piece > 0) == pos.white) {
            sel = s;
            for (Chess.Move m : pos.legal()) if (m.from == s) selMoves.add(m);
        } else sel = -1;
        view.repaint();
    }

    // =====================================================================
    //  Board: 3D view (perspective camera, wooden slab frame, turned wooden pieces)
    // =====================================================================
    private class BoardView extends JComponent {
        // piece animation: aDemo = "watch me" (piece slides away from its square and comes back),
        // otherwise the piece slides from its old square onto the square it just moved to
        int aFrom = -1, aTo = -1, aPiece;
        float aT;
        boolean aDemo;
        javax.swing.Timer aTimer;

        // wood textures (rebuilt only when the board theme colours change)
        BufferedImage[] subLight, subDark;
        BufferedImage texFrame;
        int texL = -1, texD = -1;
        /** Frame wood: the dark square colour warmed up with oak, exactly like the Player vs Bot board. */
        Color frameColor() {
            Color a = GameBoard.themeDark(), b = new Color(0xD6B070);
            return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * 0.45), (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * 0.45),
                    (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * 0.45));
        }

        // camera: looks down at the board from the white side (a-h along the bottom, like the reference picture)
        final double EL = Math.toRadians(52), SN = Math.sin(EL), CS = Math.cos(EL), DIST = 17, CH = DIST * SN, CZ = DIST * CS;
        double F = 40, cx, cy;

        void animate(int from, int to, int piece, boolean demo, Runnable after) {
            stopAnim();
            aFrom = from; aTo = to; aPiece = piece; aDemo = demo; aT = 0;
            aTimer = new javax.swing.Timer(16, e -> {
                aT += demo ? 0.025f : 0.06f;
                if (aT >= 1f) {
                    aT = 1f;
                    ((javax.swing.Timer) e.getSource()).stop();
                    aFrom = -1;
                    if (after != null) after.run();
                }
                repaint();
            });
            aTimer.start();
        }

        void stopAnim() {
            if (aTimer != null) aTimer.stop();
            aFrom = -1;
            repaint();
        }

        BoardView() {
            setOpaque(false);
            addMouseListener(new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) {
                    cancelDemo();
                    if (pos == null) return;
                    int s = pressSquare(e.getPoint());
                    if (s >= 0) click(s);
                }
            });
        }

        // ---------- textures ----------
        void ensureTex() {
            int l = GameBoard.themeLight().getRGB() & 0xFFFFFF, d = GameBoard.themeDark().getRGB() & 0xFFFFFF;
            if (subLight != null && l == texL && d == texD) return;
            texL = l; texD = d;
            int n = 8 * Tut3D.TS;
            BufferedImage li = Tut3D.wood(n, n, l, 0.22, 1), da = Tut3D.wood(n, n, d, 0.24, 2);   // same grain strength as the Player vs Bot board
            subLight = new BufferedImage[64];
            subDark = new BufferedImage[64];
            for (int k = 0; k < 64; k++) {
                int c = k % 8, r = k / 8;
                subLight[k] = li.getSubimage(c * Tut3D.TS, r * Tut3D.TS, Tut3D.TS, Tut3D.TS);
                subDark[k] = da.getSubimage(c * Tut3D.TS, r * Tut3D.TS, Tut3D.TS, Tut3D.TS);
            }
            texFrame = Tut3D.wood(18 * 24, 18 * 24, frameColor().getRGB() & 0xFFFFFF, 0.16, 3);   // same frame wood as the Player vs Bot board
        }

        // ---------- 3D camera ----------
        /** Projects a world point (X right, Y up, Z toward the viewer) to {screenX, screenY, depth}. */
        double[] pj(double X, double Y, double Z) {
            double dY = Y - CH, dZ = Z - CZ;
            double yc = dY * CS - dZ * SN, zc = -dY * SN - dZ * CS;
            return new double[] { cx + F * X / zc, cy - F * yc / zc, zc };
        }

        void layout3d(int w, int h) {
            F = 1; cx = 0; cy = 0;
            double[][] pts = { { -4.5, 0, -4.5 }, { 4.5, 0, -4.5 }, { -4.5, 0, 4.5 }, { 4.5, 0, 4.5 },
                    { -4, 1.9, -3.5 }, { 4, 1.9, -3.5 }, { -4.9, -0.38, 4.9 }, { 4.9, -0.38, 4.9 } };
            double minx = 1e9, maxx = -1e9, miny = 1e9, maxy = -1e9;
            for (double[] p : pts) {
                double[] q = pj(p[0], p[1], p[2]);
                minx = Math.min(minx, q[0]); maxx = Math.max(maxx, q[0]);
                miny = Math.min(miny, q[1]); maxy = Math.max(maxy, q[1]);
            }
            F = Math.max(10, Math.min((w - 24) / (maxx - minx), (h - 24) / (maxy - miny)));
            cx = w / 2.0 - F * (minx + maxx) / 2;
            cy = h / 2.0 - F * (miny + maxy) / 2;
        }

        /** Centre of a square in world coordinates {X, Z}. */
        double[] world(int s) { return new double[] { (s & 7) - 3.5, (s >> 3) - 3.5 }; }

        Ellipse2D groundEllipse(double X, double Z, double r) {
            double[] c0 = pj(X, 0, Z), a = pj(X - r, 0, Z), b = pj(X + r, 0, Z), n = pj(X, 0, Z - r), f = pj(X, 0, Z + r);
            double w = Math.abs(b[0] - a[0]), h = Math.abs(f[1] - n[1]);
            return new Ellipse2D.Double(c0[0] - w / 2, c0[1] - h / 2, w, h);
        }

        /** Board square under a screen point (looking at the floor of the board), or -1. */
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

        /** The front-most piece whose body (narrow head, wider foot) is under the point, or -1. */
        int pieceAt(Point p) {
            for (int dr = 7; dr >= 0; dr--) {                 // nearest rows first
                for (int dc = 0; dc < 8; dc++) {
                    int s = dr * 8 + dc, v = pos.b[s];
                    if (v == 0) continue;
                    double[] pg = pj(dc - 3.5, 0, dr - 3.5);
                    double sc = F / pg[2], W = 1.1 * sc, H = 1.36 * sc * Tut3D.HF[Math.abs(v)];
                    double top = pg[1] - 0.88 * H, bot = pg[1] + 0.08 * H;
                    if (p.y < top || p.y > bot) continue;
                    double t = (p.y - top) / (bot - top);      // 0 at the head ... 1 at the foot
                    double half = W * (0.17 + 0.15 * t);       // narrow head, wider base (was a plain box)
                    if (Math.abs(p.x - pg[0]) <= half) return s;
                }
            }
            return -1;
        }

        /**
         * What a mouse PRESS means. Your own piece under the cursor is always picked (its tall body overlaps the square
         * in front of it, so touching a pawn used to play that square). Otherwise a legal capture / destination wins.
         */
        int pressSquare(Point p) {
            if (pos == null) return -1;
            layout3d(getWidth(), getHeight());
            int ps = pieceAt(p), gs = groundSquare(p);
            if (ps >= 0) {
                int v = pos.b[ps];
                if (v != 0 && (v > 0) == pos.white) return ps;     // own piece: select it, never "move through" it
                if (isDest(ps)) return ps;                         // enemy piece on a highlighted square: capture it
            }
            if (gs >= 0 && isDest(gs)) return gs;
            return ps >= 0 ? ps : gs;
        }

        boolean isDest(int s) {
            for (Chess.Move m : selMoves) if (m.to == s) return true;
            return false;
        }

        void sprite(Graphics2D g, int type, boolean white, double px, double py, double zc, double grow) {
            double sc = F / zc * grow, W = 1.1 * sc, H = 1.36 * sc * Tut3D.HF[type];
            Graphics2D g2 = (Graphics2D) g.create();
            g2.translate(px - 0.5 * W, py - 0.88 * H);
            g2.scale(W / 100.0, H / 100.0);
            Tut3D.drawPiece(g2, type, white, 0, 0, 100, false);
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

        /** True while this square's piece is being drawn by the slide animation instead of in place. */
        boolean sliding(int s) { return aFrom >= 0 && (aDemo ? s == aFrom : s == aTo); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Tut3D.aa(g);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            int w = getWidth(), h = getHeight();
            if (w < 40 || h < 40 || pos == null) { g.dispose(); return; }
            ensureTex();
            layout3d(w, h);
            Lesson l = index < LESSONS.length ? LESSONS[index] : null;
            final double FM = 4.5, TH = 0.38;

            // soft shadow on the table
            for (int k = 3; k >= 1; k--) {
                double e = FM + 0.12 * k;
                g.setColor(new Color(0, 0, 0, 28));
                g.fill(Tut3D.poly(pj(-e, -TH, -e), pj(e, -TH, -e), pj(e, -TH, e + 0.1 * k), pj(-e, -TH, e + 0.1 * k)));
            }

            // thick wooden slab: front face
            double[] f0 = pj(-FM, 0, FM), f1 = pj(-FM, -TH, FM);
            Shape front = Tut3D.poly(f0, pj(FM, 0, FM), pj(FM, -TH, FM), f1);
            g.setPaint(new GradientPaint(0, (float) f0[1], new Color(0x8A5A2B), 0, (float) f1[1], new Color(0x4A2C12)));
            g.fill(front);
            g.setColor(new Color(0x2E1A0A));
            g.setStroke(new BasicStroke(1.5f));
            g.draw(front);

            // frame top surface
            double[] tl = pj(-FM, 0, -FM), tr = pj(FM, 0, -FM), bl = pj(-FM, 0, FM), br = pj(FM, 0, FM);
            Shape ftop = Tut3D.poly(tl, tr, br, bl);
            g.setColor(frameColor());
            g.fill(ftop);
            final int FC = 18, CP = texFrame.getWidth() / FC;
            for (int fr = 0; fr < FC; fr++) {
                for (int fc = 0; fc < FC; fc++) {
                    if (fr >= 1 && fr <= FC - 2 && fc >= 1 && fc <= FC - 2) continue;   // playing area is drawn below
                    double x0 = -FM + 0.5 * fc, x1 = x0 + 0.5, z0 = -FM + 0.5 * fr, z1 = z0 + 0.5;
                    double[] c0 = pj(x0, 0, z0), c1 = pj(x1, 0, z0), c2 = pj(x1, 0, z1), c3 = pj(x0, 0, z1);
                    texQuad(g, texFrame.getSubimage(fc * CP, fr * CP, CP, CP), c0, c1, c3, Tut3D.poly(c0, c1, c2, c3));
                }
            }
            g.setPaint(new GradientPaint(0, (float) tl[1], new Color(255, 255, 255, 40), 0, (float) bl[1], new Color(0, 0, 0, 40)));
            g.fill(ftop);
            g.setColor(new Color(0x5A3A1A));
            g.setStroke(new BasicStroke(2f));
            g.draw(ftop);
            g.setColor(new Color(0x4A2A10));                  // dark inner edge around the playing area
            g.setStroke(new BasicStroke(3f));
            g.draw(Tut3D.poly(pj(-4.05, 0, -4.05), pj(4.05, 0, -4.05), pj(4.05, 0, 4.05), pj(-4.05, 0, 4.05)));

            // coordinates on the frame: a-h along the bottom, 1-8 up the right side (as in the reference picture)
            for (int i = 0; i < 8; i++) {
                String letter = String.valueOf((char) ('a' + i));
                String num = String.valueOf(8 - i);
                double[] pl = pj(i - 3.5, 0, 4.27), pn = pj(4.27, 0, i - 3.5);
                g.setFont(new Font(Font.SERIF, Font.BOLD, (int) Math.max(10, 0.42 * F / pl[2])));
                FontMetrics fm = g.getFontMetrics();
                g.setColor(new Color(0x3E2711));
                g.drawString(letter, (float) (pl[0] - fm.stringWidth(letter) / 2.0), (float) (pl[1] + fm.getAscent() / 2.0 - 2));
                g.drawString(num, (float) (pn[0] - fm.stringWidth(num) / 2.0), (float) (pn[1] + fm.getAscent() / 2.0 - 2));
            }

            // squares: wood texture mapped onto every projected square, plus the lesson highlights
            for (int dr = 0; dr < 8; dr++) {
                for (int dc = 0; dc < 8; dc++) {
                    double[] q0 = pj(dc - 4, 0, dr - 4), q1 = pj(dc - 3, 0, dr - 4), q2 = pj(dc - 3, 0, dr - 3), q3 = pj(dc - 4, 0, dr - 3);
                    Path2D qd = Tut3D.poly(q0, q1, q2, q3);
                    boolean light = (dr + dc) % 2 == 0;
                    g.setColor(light ? GameBoard.themeLight() : GameBoard.themeDark());
                    g.fill(qd);
                    texQuad(g, (light ? subLight : subDark)[dr * 8 + dc], q0, q1, q3, qd);
                    int s = dr * 8 + dc;
                    if (s == sel) {                                   // selected square: warm gold tint + bright outline
                        g.setColor(new Color(255, 205, 60, 150)); g.fill(qd);
                        g.setColor(new Color(255, 236, 140, 230)); g.setStroke(new BasicStroke(2.5f)); g.draw(qd);
                    }
                    if (showTarget && l != null && !solved && (s == l.from || s == l.to)) {
                        g.setColor(new Color(70, 150, 255, 150));
                        g.fill(qd);
                    }
                }
            }
            // light sheen across the board
            g.setPaint(new GradientPaint(0, (float) tl[1], new Color(255, 255, 255, 34), 0, (float) bl[1], new Color(0, 0, 0, 40)));
            g.fill(Tut3D.poly(pj(-4, 0, -4), pj(4, 0, -4), pj(4, 0, 4), pj(-4, 0, 4)));

            // soft glow on the target square while the master demonstrates
            if (aFrom >= 0 && aDemo) {
                double[] tw = world(aTo);
                g.setColor(new Color(70, 150, 255, 90));
                g.fill(groundEllipse(tw[0], tw[1], 0.62));
            }

            // legal-move hints (green dots, red rings for captures), lying on the board
            boolean[] done = new boolean[64];
            for (Chess.Move m : selMoves) {
                if (done[m.to]) continue;
                done[m.to] = true;
                double[] mw = world(m.to);
                if (pos.b[m.to] != 0) {
                    g.setColor(new Color(0xE05050));
                    g.setStroke(new BasicStroke(3f));
                    g.draw(groundEllipse(mw[0], mw[1], 0.46));
                } else {
                    g.setColor(new Color(47, 168, 90, 220));
                    g.fill(groundEllipse(mw[0], mw[1], 0.21));
                }
            }

            // soft shadow under every piece
            for (int s = 0; s < 64; s++) {
                if (pos.b[s] == 0 || sliding(s)) continue;
                double[] pw = world(s);
                g.setColor(new Color(0, 0, 0, 30));
                g.fill(groundEllipse(pw[0] + 0.07, pw[1] + 0.04, 0.36));
                g.setColor(new Color(0, 0, 0, 45));
                g.fill(groundEllipse(pw[0] + 0.05, pw[1] + 0.03, 0.27));
            }

            // pieces, back to front so nearer pieces overlap farther ones
            for (int dr = 0; dr < 8; dr++) {
                for (int dc = 0; dc < 8; dc++) {
                    int s = dr * 8 + dc, v = pos.b[s];
                    if (v == 0 || sliding(s)) continue;
                    double[] pg = pj(dc - 3.5, 0, dr - 3.5);
                    sprite(g, Math.abs(v), v > 0, pg[0], pg[1], pg[2], 1.0);
                }
            }

            // the piece being demonstrated / just moved glides to its square (knights hop higher)
            if (aFrom >= 0) {
                float t = aT * aT * (3 - 2 * aT);                                  // smooth start and stop
                double fx = aFrom & 7, fy = aFrom >> 3, tx = aTo & 7, ty = aTo >> 3;
                double X = fx + (tx - fx) * t - 3.5, Z = fy + (ty - fy) * t - 3.5;
                boolean knight = Math.abs(aPiece) == Chess.N;
                double hop = Math.sin(Math.PI * t) * (knight ? 0.9 : 0.35);
                g.setColor(new Color(0, 0, 0, (int) Math.max(20, 60 - 40 * hop)));
                g.fill(groundEllipse(X + 0.05, Z + 0.03, 0.3 + 0.1 * hop));
                double[] pg = pj(X, 0, Z);
                sprite(g, Math.abs(aPiece), aPiece > 0, pg[0], pg[1] - hop * F / pg[2], pg[2], 1 + 0.06 * hop);
            }
            g.dispose();
        }
    }

    // =====================================================================
    //  3D drawing kit (same turned-wood pieces and wood texture as the Player vs Bot board in OpenChess)
    // =====================================================================
    private static final class Tut3D {
        private Tut3D() { }
        static final int P = 1, N = 2, B = 3, R = 4, Q = 5, K = 6;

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

        static final int TS = 48;                                       // texture pixels per board square
        static final double[] HF = { 0, 0.80, 0.92, 0.96, 0.90, 1.0, 1.0 };   // piece height factors (pawn shortest, king tallest)

        static Path2D poly(double[]... p) {
            Path2D path = new Path2D.Double();
            path.moveTo(p[0][0], p[0][1]);
            for (int i = 1; i < p.length; i++) path.lineTo(p[i][0], p[i][1]);
            path.closePath();
            return path;
        }

    }

    // =====================================================================
    //  Small UI pieces
    // =====================================================================
    private static class ProgressBar extends JComponent {
        int value;
        ProgressBar() {
            setPreferredSize(new Dimension(300, 12));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 12));
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int n = LESSONS.length, gap = 4, w = (getWidth() - gap * (n - 1)) / n;
            for (int i = 0; i < n; i++) {
                g.setColor(i < value ? Page.GOLD : i == value ? Page.GOLD_LIGHT : GameBoard.alpha(Page.GOLD, 60));
                g.fill(new RoundRectangle2D.Float(i * (w + gap), 1, w, getHeight() - 2, 8, 8));
            }
            g.dispose();
        }
    }

    private static class TBtn extends JButton {
        private boolean hover, press;
        TBtn(String text, Runnable action) {
            super(text);
            setFocusPainted(false);
            setFocusable(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setOpaque(false);
            setForeground(Color.WHITE);
            setFont(new Font(RoyalGambit.SANS, Font.BOLD, 13));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(100, 40));
            addActionListener(e -> action.run());
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e)  { hover = false; press = false; repaint(); }
                @Override public void mousePressed(MouseEvent e) { press = true; repaint(); }
                @Override public void mouseReleased(MouseEvent e) { press = false; repaint(); }
            });
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            RoyalGambit.aa(g);
            int w = getWidth(), h = getHeight();
            boolean on = isEnabled();
            Color base = !on ? new Color(0x2A2F3F) : press ? GameBoard.BTN_BLUE.darker()
                    : hover ? GameBoard.BTN_BLUE.brighter() : GameBoard.BTN_BLUE;
            Shape s = new RoundRectangle2D.Float(1, 1, w - 3, h - 3, 14, 14);
            g.setPaint(new GradientPaint(0, 0, base.brighter(), 0, h, base.darker()));
            g.fill(s);
            g.setColor(!on ? GameBoard.alpha(Page.GOLD, 70) : hover ? Page.GOLD_LIGHT : Page.GOLD);
            g.setStroke(new BasicStroke(2f));
            g.draw(s);
            g.setFont(getFont());
            FontMetrics fm = g.getFontMetrics();
            GameBoard.shadowText(g, getText(), (w - fm.stringWidth(getText())) / 2,
                    (h - fm.getHeight()) / 2 + fm.getAscent(), on ? Color.WHITE : new Color(0x8A8272));
            g.dispose();
        }
    }
}