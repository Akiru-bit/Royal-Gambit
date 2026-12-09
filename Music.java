import javax.sound.sampled.*;
import java.io.File;
import java.net.URL;

/**
 * Looping background music: the "Royal Cinematic Orchestra" theme (royal_theme.wav) - grand strings,
 * cinematic drums, royal brass.
 * Keep royal_theme.wav in the same folder as the .java files (or in a "music" sub-folder, or on the classpath).
 * Java Sound plays WAV only - convert an MP3 with:  ffmpeg -i song.mp3 royal_theme.wav
 *
 * Music.start()           - call once after login (fades in, loops forever, uses the saved volume)
 * Music.setVolume(0-100)  - 0 pauses the music; the Settings dialog uses this for live preview
 */
public final class Music {
    private Music() { }

    public static final String KEY_VOLUME = "settings.music";
    static final int DEFAULT_VOLUME = 40;
    static final String FILE = "royal_theme.wav";

    private static Clip clip;
    private static boolean tried;
    private static int volume = DEFAULT_VOLUME;
    private static javax.swing.Timer fade;

    /** Volume saved for the current account (or guest session). */
    public static int savedVolume() { return Page.getI(KEY_VOLUME, DEFAULT_VOLUME); }

    /** Starts the loop (if it is not already playing) with a short fade-in. */
    public static synchronized void start() {
        volume = savedVolume();
        if (clip == null && !tried) load();
        if (clip == null) return;
        if (volume <= 0) { clip.stop(); return; }
        if (clip.isRunning()) { applyGain(volume); return; }
        applyGain(0);
        clip.loop(Clip.LOOP_CONTINUOUSLY);
        fadeTo(volume, 2500);
    }

    /** Sets the music volume (0-100) right away. 0 pauses, anything above resumes. */
    public static synchronized void setVolume(int pct) {
        volume = Math.max(0, Math.min(100, pct));
        if (clip == null && !tried) load();
        if (clip == null) return;
        if (fade != null) fade.stop();
        applyGain(volume);
        if (volume == 0) clip.stop();
        else if (!clip.isRunning()) clip.loop(Clip.LOOP_CONTINUOUSLY);
    }

    public static synchronized void stop() {
        if (fade != null) fade.stop();
        if (clip != null) clip.stop();
    }

    // ------------------------------------------------------------------

    private static void load() {
        tried = true;
        try {
            AudioInputStream in = null;
            for (String n : new String[] { FILE, "music/" + FILE }) {
                File f = new File(n);
                if (f.isFile()) { in = AudioSystem.getAudioInputStream(f); break; }
            }
            if (in == null) {
                URL u = Music.class.getResource("/" + FILE);
                if (u != null) in = AudioSystem.getAudioInputStream(u);
            }
            if (in == null) {
                System.err.println("Music: " + FILE + " not found - put it next to the .java files.");
                return;
            }
            Clip c = AudioSystem.getClip();
            c.open(in);
            in.close();
            clip = c;
        } catch (Exception e) {
            System.err.println("Music: could not load " + FILE + " (" + e + ")");
        }
    }

    private static void applyGain(int pct) {
        if (clip == null || !clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) return;
        FloatControl g = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
        float db = pct <= 0 ? g.getMinimum() : (float) (20.0 * Math.log10(pct / 100.0));
        g.setValue(Math.max(g.getMinimum(), Math.min(g.getMaximum(), db)));
    }

    private static void fadeTo(int target, int ms) {
        if (fade != null) fade.stop();
        final int steps = Math.max(1, ms / 50);
        final int[] i = { 0 };
        fade = new javax.swing.Timer(50, e -> {
            i[0]++;
            applyGain((int) Math.round(target * Math.min(1.0, i[0] / (double) steps)));
            if (i[0] >= steps) ((javax.swing.Timer) e.getSource()).stop();
        });
        fade.start();
    }
}