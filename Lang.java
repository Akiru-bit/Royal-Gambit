import java.awt.Font;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * ROYAL GAMBIT - language support (20 languages).
 *
 *   Lang.tr("PLAYER VS BOT")          translated text (ALL-CAPS in -> ALL-CAPS out)
 *   Lang.trf("Welcome, %s", name)     translated text with String.format arguments
 *   Lang.set("Japanese")              switch language (English name, see NAMES)
 *   Lang.font(family, style, size)    like new Font(...), but uses the "Dialog" font for
 *                                     scripts the normal font cannot draw (Japanese, Chinese, Korean, Arabic, Hindi, Thai)
 *
 * To translate another sentence: use Lang.tr("English sentence") in the code and add one add(...) row below
 * with the 19 translations in the order of NAMES (without English). Unknown text simply stays English.
 * Keep this file in the same folder as Page.java and GameBoard.java.
 */
public final class Lang {
    private Lang() {}

    /** English names of the languages: this is what is saved in the settings. */
    public static final String[] NAMES  = { "English", "Filipino", "Spanish", "French", "German", "Japanese", "Italian", "Portuguese", "Russian", "Chinese", "Korean", "Arabic", "Hindi", "Turkish", "Dutch", "Polish", "Indonesian", "Vietnamese", "Thai", "Swedish" };
    /** Names as the speakers write them, shown in the Settings drop-down. */
    static final String[] NATIVE = { "English", "Filipino", "Espa\u00f1ol", "Fran\u00e7ais", "Deutsch", "\u65e5\u672c\u8a9e", "Italiano", "Portugu\u00eas", "\u0420\u0443\u0441\u0441\u043a\u0438\u0439", "\u4e2d\u6587", "\ud55c\uad6d\uc5b4", "\u0627\u0644\u0639\u0631\u0628\u064a\u0629", "\u0939\u093f\u0928\u094d\u0926\u0940", "T\u00fcrk\u00e7e", "Nederlands", "Polski", "Bahasa Indonesia", "Ti\u1ebfng Vi\u1ec7t", "\u0e44\u0e17\u0e22", "Svenska" };
    private static final String[] TAGS = { "en", "fil", "es", "fr", "de", "ja", "it", "pt", "ru", "zh", "ko", "ar", "hi", "tr", "nl", "pl", "id", "vi", "th", "sv" };
    private static final Set<String> WIDE = new HashSet<>(java.util.Arrays.asList(
            "Japanese", "Chinese", "Korean", "Arabic", "Hindi", "Thai"));

    public static String current = "English";
    private static int idx = 0;
    private static Locale locale = Locale.ENGLISH;
    private static final Map<String, String[]> T = new HashMap<>();

    /** Switches the language. Unknown names fall back to English. */
    public static void set(String name) {
        int i = 0;
        for (int k = 0; k < NAMES.length; k++) if (NAMES[k].equals(name)) i = k;
        idx = i;
        current = NAMES[i];
        locale = Locale.forLanguageTag(TAGS[i]);
    }

    /** "Japanese" -> the label shown in the drop-down. */
    public static String label(String name) {
        for (int k = 0; k < NAMES.length; k++)
            if (NAMES[k].equals(name)) return k == 0 ? name : NATIVE[k] + "  -  " + name;
        return name;
    }

    private static boolean allCaps(String s) {
        boolean letter = false;
        for (int i = 0; i < s.length(); i++) if (Character.isLetter(s.charAt(i))) { letter = true; break; }
        return letter && s.equals(s.toUpperCase(Locale.ROOT));
    }

    private static String lookup(String en) {
        if (idx == 0 || en == null) return en;
        String[] row = T.get(en.toLowerCase(Locale.ROOT));
        return row == null ? en : row[idx - 1];
    }

    /** Translated text. */
    public static String tr(String en) {
        String s = lookup(en);
        return (idx != 0 && s != en && allCaps(en)) ? s.toUpperCase(locale) : s;
    }

    /** Translated text with arguments, e.g. trf("%s to move", "White"). */
    public static String trf(String en, Object... args) {
        String s = String.format(locale, lookup(en), args);
        return (idx != 0 && allCaps(en)) ? s.toUpperCase(locale) : s;
    }

    /** new Font(family, style, size), switched to the Dialog font for scripts the normal font lacks. */
    public static Font font(String family, int style, int size) {
        return new Font(WIDE.contains(current) ? Font.DIALOG : family, style, size);
    }

    private static void add(String en, String... t) {
        if (t.length != NAMES.length - 1) throw new IllegalStateException("Lang row needs " + (NAMES.length - 1) + " translations: " + en);
        T.put(en.toLowerCase(Locale.ROOT), t);
    }

    static {
        add("Player vs Bot",
            "Manlalaro laban sa Bot", "Jugador contra Bot", "Joueur contre Bot", "Spieler gegen Bot",
            "\u30d7\u30ec\u30a4\u30e4\u30fc\u5bfe\u30dc\u30c3\u30c8", "Giocatore contro Bot", "Jogador contra Bot", "\u0418\u0433\u0440\u043e\u043a \u043f\u0440\u043e\u0442\u0438\u0432 \u0431\u043e\u0442\u0430",
            "\u73a9\u5bb6\u5bf9\u6218\u673a\u5668\u4eba", "\ud50c\ub808\uc774\uc5b4 \ub300 \ubd07", "\u0644\u0627\u0639\u0628 \u0636\u062f \u0627\u0644\u0631\u0648\u0628\u0648\u062a", "\u0916\u093f\u0932\u093e\u0921\u093c\u0940 \u092c\u0928\u093e\u092e \u092c\u0949\u091f",
            "Oyuncu - Bot", "Speler tegen Bot", "Gracz kontra bot", "Pemain vs Bot",
            "Ng\u01b0\u1eddi ch\u01a1i v\u1edbi Bot", "\u0e1c\u0e39\u0e49\u0e40\u0e25\u0e48\u0e19 vs \u0e1a\u0e2d\u0e17", "Spelare mot bot");
        add("Player vs Player",
            "Manlalaro laban sa Manlalaro", "Jugador contra jugador", "Joueur contre joueur", "Spieler gegen Spieler",
            "\u30d7\u30ec\u30a4\u30e4\u30fc\u5bfe\u30d7\u30ec\u30a4\u30e4\u30fc", "Giocatore contro giocatore", "Jogador contra jogador", "\u0418\u0433\u0440\u043e\u043a \u043f\u0440\u043e\u0442\u0438\u0432 \u0438\u0433\u0440\u043e\u043a\u0430",
            "\u73a9\u5bb6\u5bf9\u6218\u73a9\u5bb6", "\ud50c\ub808\uc774\uc5b4 \ub300 \ud50c\ub808\uc774\uc5b4", "\u0644\u0627\u0639\u0628 \u0636\u062f \u0644\u0627\u0639\u0628", "\u0916\u093f\u0932\u093e\u0921\u093c\u0940 \u092c\u0928\u093e\u092e \u0916\u093f\u0932\u093e\u0921\u093c\u0940",
            "Oyuncu - Oyuncu", "Speler tegen speler", "Gracz kontra gracz", "Pemain vs Pemain",
            "Ng\u01b0\u1eddi ch\u01a1i v\u1edbi ng\u01b0\u1eddi ch\u01a1i", "\u0e1c\u0e39\u0e49\u0e40\u0e25\u0e48\u0e19 vs \u0e1c\u0e39\u0e49\u0e40\u0e25\u0e48\u0e19", "Spelare mot spelare");
        add("Chess Puzzle",
            "Palaisipan sa Chess", "Rompecabezas de ajedrez", "Probl\u00e8me d'\u00e9checs", "Schachr\u00e4tsel",
            "\u30c1\u30a7\u30b9\u30d1\u30ba\u30eb", "Puzzle di scacchi", "Quebra-cabe\u00e7a de xadrez", "\u0428\u0430\u0445\u043c\u0430\u0442\u043d\u044b\u0435 \u0437\u0430\u0434\u0430\u0447\u0438",
            "\u56fd\u9645\u8c61\u68cb\u8c1c\u9898", "\uccb4\uc2a4 \ud37c\uc990", "\u0623\u0644\u063a\u0627\u0632 \u0627\u0644\u0634\u0637\u0631\u0646\u062c", "\u0936\u0924\u0930\u0902\u091c \u092a\u0939\u0947\u0932\u0940",
            "Satran\u00e7 Bulmacas\u0131", "Schaakpuzzel", "Zagadka szachowa", "Teka-teki Catur",
            "C\u00e2u \u0111\u1ed1 c\u1edd vua", "\u0e1b\u0e23\u0e34\u0e28\u0e19\u0e32\u0e2b\u0e21\u0e32\u0e01\u0e23\u0e38\u0e01", "Schackpussel");
        add("Welcome, %s",
            "Maligayang pagdating, %s", "Bienvenido, %s", "Bienvenue, %s", "Willkommen, %s",
            "\u3088\u3046\u3053\u305d\u3001%s\u3055\u3093", "Benvenuto, %s", "Bem-vindo, %s", "\u0414\u043e\u0431\u0440\u043e \u043f\u043e\u0436\u0430\u043b\u043e\u0432\u0430\u0442\u044c, %s",
            "\u6b22\u8fce\uff0c%s", "\ud658\uc601\ud569\ub2c8\ub2e4, %s\ub2d8", "\u0645\u0631\u062d\u0628\u064b\u0627\u060c %s", "\u0938\u094d\u0935\u093e\u0917\u0924 \u0939\u0948, %s",
            "Ho\u015f geldin, %s", "Welkom, %s", "Witaj, %s", "Selamat datang, %s",
            "Ch\u00e0o m\u1eebng, %s", "\u0e22\u0e34\u0e19\u0e14\u0e35\u0e15\u0e49\u0e2d\u0e19\u0e23\u0e31\u0e1a, %s", "V\u00e4lkommen, %s");
        add("Guest mode: progress is not saved",
            "Guest mode: hindi nase-save ang progreso", "Modo invitado: el progreso no se guarda", "Mode invit\u00e9 : la progression n'est pas enregistr\u00e9e", "Gastmodus: Fortschritt wird nicht gespeichert",
            "\u30b2\u30b9\u30c8\u30e2\u30fc\u30c9\uff1a\u9032\u884c\u72b6\u6cc1\u306f\u4fdd\u5b58\u3055\u308c\u307e\u305b\u3093", "Modalit\u00e0 ospite: i progressi non vengono salvati", "Modo convidado: o progresso n\u00e3o \u00e9 salvo", "\u0413\u043e\u0441\u0442\u0435\u0432\u043e\u0439 \u0440\u0435\u0436\u0438\u043c: \u043f\u0440\u043e\u0433\u0440\u0435\u0441\u0441 \u043d\u0435 \u0441\u043e\u0445\u0440\u0430\u043d\u044f\u0435\u0442\u0441\u044f",
            "\u8bbf\u5ba2\u6a21\u5f0f\uff1a\u8fdb\u5ea6\u4e0d\u4f1a\u4fdd\u5b58", "\uac8c\uc2a4\ud2b8 \ubaa8\ub4dc: \uc9c4\ud589 \uc0c1\ud669\uc774 \uc800\uc7a5\ub418\uc9c0 \uc54a\uc2b5\ub2c8\ub2e4", "\u0648\u0636\u0639 \u0627\u0644\u0636\u064a\u0641: \u0644\u0627 \u064a\u064f\u062d\u0641\u0638 \u0627\u0644\u062a\u0642\u062f\u0645", "\u0905\u0924\u093f\u0925\u093f \u092e\u094b\u0921: \u092a\u094d\u0930\u0917\u0924\u093f \u0938\u0939\u0947\u091c\u0940 \u0928\u0939\u0940\u0902 \u091c\u093e\u0924\u0940",
            "Misafir modu: ilerleme kaydedilmez", "Gastmodus: voortgang wordt niet opgeslagen", "Tryb go\u015bcia: post\u0119p nie jest zapisywany", "Mode tamu: kemajuan tidak disimpan",
            "Ch\u1ebf \u0111\u1ed9 kh\u00e1ch: ti\u1ebfn tr\u00ecnh kh\u00f4ng \u0111\u01b0\u1ee3c l\u01b0u", "\u0e42\u0e2b\u0e21\u0e14\u0e1c\u0e39\u0e49\u0e40\u0e22\u0e35\u0e48\u0e22\u0e21\u0e0a\u0e21: \u0e44\u0e21\u0e48\u0e1a\u0e31\u0e19\u0e17\u0e36\u0e01\u0e04\u0e27\u0e32\u0e21\u0e04\u0e37\u0e1a\u0e2b\u0e19\u0e49\u0e32", "G\u00e4stl\u00e4ge: framsteg sparas inte");
        add("Are you sure you want to log out?",
            "Sigurado ka bang gusto mong mag-log out?", "\u00bfSeguro que quieres cerrar sesi\u00f3n?", "Voulez-vous vraiment vous d\u00e9connecter ?", "M\u00f6chtest du dich wirklich abmelden?",
            "\u672c\u5f53\u306b\u30ed\u30b0\u30a2\u30a6\u30c8\u3057\u307e\u3059\u304b\uff1f", "Vuoi davvero uscire?", "Tem certeza de que quer sair?", "\u0412\u044b \u0443\u0432\u0435\u0440\u0435\u043d\u044b, \u0447\u0442\u043e \u0445\u043e\u0442\u0438\u0442\u0435 \u0432\u044b\u0439\u0442\u0438?",
            "\u786e\u5b9a\u8981\u9000\u51fa\u767b\u5f55\u5417\uff1f", "\uc815\ub9d0 \ub85c\uadf8\uc544\uc6c3\ud558\uc2dc\uaca0\uc2b5\ub2c8\uae4c?", "\u0647\u0644 \u0623\u0646\u062a \u0645\u062a\u0623\u0643\u062f \u0623\u0646\u0643 \u062a\u0631\u064a\u062f \u062a\u0633\u062c\u064a\u0644 \u0627\u0644\u062e\u0631\u0648\u062c\u061f", "\u0915\u094d\u092f\u093e \u0906\u092a \u0935\u093e\u0915\u0908 \u0932\u0949\u0917 \u0906\u0909\u091f \u0915\u0930\u0928\u093e \u091a\u093e\u0939\u0924\u0947 \u0939\u0948\u0902?",
            "\u00c7\u0131k\u0131\u015f yapmak istedi\u011finizden emin misiniz?", "Weet je zeker dat je wilt uitloggen?", "Czy na pewno chcesz si\u0119 wylogowa\u0107?", "Yakin ingin keluar?",
            "B\u1ea1n c\u00f3 ch\u1eafc mu\u1ed1n \u0111\u0103ng xu\u1ea5t kh\u00f4ng?", "\u0e04\u0e38\u0e13\u0e41\u0e19\u0e48\u0e43\u0e08\u0e2b\u0e23\u0e37\u0e2d\u0e44\u0e21\u0e48\u0e27\u0e48\u0e32\u0e15\u0e49\u0e2d\u0e07\u0e01\u0e32\u0e23\u0e2d\u0e2d\u0e01\u0e08\u0e32\u0e01\u0e23\u0e30\u0e1a\u0e1a", "\u00c4r du s\u00e4ker p\u00e5 att du vill logga ut?");
        add("Leave guest mode? Your guest progress will be lost.",
            "Lalabas sa guest mode? Mawawala ang progreso mo bilang guest.", "\u00bfSalir del modo invitado? Se perder\u00e1 tu progreso.", "Quitter le mode invit\u00e9 ? Votre progression sera perdue.", "Gastmodus verlassen? Dein Fortschritt geht verloren.",
            "\u30b2\u30b9\u30c8\u30e2\u30fc\u30c9\u3092\u7d42\u4e86\u3057\u307e\u3059\u304b\uff1f\u9032\u884c\u72b6\u6cc1\u306f\u5931\u308f\u308c\u307e\u3059\u3002", "Uscire dalla modalit\u00e0 ospite? I tuoi progressi andranno persi.", "Sair do modo convidado? Seu progresso ser\u00e1 perdido.", "\u0412\u044b\u0439\u0442\u0438 \u0438\u0437 \u0433\u043e\u0441\u0442\u0435\u0432\u043e\u0433\u043e \u0440\u0435\u0436\u0438\u043c\u0430? \u0412\u0430\u0448 \u043f\u0440\u043e\u0433\u0440\u0435\u0441\u0441 \u0431\u0443\u0434\u0435\u0442 \u043f\u043e\u0442\u0435\u0440\u044f\u043d.",
            "\u9000\u51fa\u8bbf\u5ba2\u6a21\u5f0f\uff1f\u4f60\u7684\u8fdb\u5ea6\u5c06\u4f1a\u4e22\u5931\u3002", "\uac8c\uc2a4\ud2b8 \ubaa8\ub4dc\ub97c \uc885\ub8cc\ud560\uae4c\uc694? \uc9c4\ud589 \uc0c1\ud669\uc774 \uc0ac\ub77c\uc9d1\ub2c8\ub2e4.", "\u0647\u0644 \u062a\u0631\u064a\u062f \u0645\u063a\u0627\u062f\u0631\u0629 \u0648\u0636\u0639 \u0627\u0644\u0636\u064a\u0641\u061f \u0633\u064a\u0636\u064a\u0639 \u062a\u0642\u062f\u0645\u0643.", "\u0905\u0924\u093f\u0925\u093f \u092e\u094b\u0921 \u091b\u094b\u0921\u093c\u0947\u0902? \u0906\u092a\u0915\u0940 \u092a\u094d\u0930\u0917\u0924\u093f \u0916\u094b \u091c\u093e\u090f\u0917\u0940\u0964",
            "Misafir modundan \u00e7\u0131k\u0131ls\u0131n m\u0131? \u0130lerlemeniz kaybolacak.", "Gastmodus verlaten? Je voortgang gaat verloren.", "Opu\u015bci\u0107 tryb go\u015bcia? Tw\u00f3j post\u0119p zostanie utracony.", "Keluar dari mode tamu? Kemajuan Anda akan hilang.",
            "Tho\u00e1t ch\u1ebf \u0111\u1ed9 kh\u00e1ch? Ti\u1ebfn tr\u00ecnh c\u1ee7a b\u1ea1n s\u1ebd b\u1ecb m\u1ea5t.", "\u0e2d\u0e2d\u0e01\u0e08\u0e32\u0e01\u0e42\u0e2b\u0e21\u0e14\u0e1c\u0e39\u0e49\u0e40\u0e22\u0e35\u0e48\u0e22\u0e21\u0e0a\u0e21? \u0e04\u0e27\u0e32\u0e21\u0e04\u0e37\u0e1a\u0e2b\u0e19\u0e49\u0e32\u0e02\u0e2d\u0e07\u0e04\u0e38\u0e13\u0e08\u0e30\u0e2b\u0e32\u0e22\u0e44\u0e1b", "L\u00e4mna g\u00e4stl\u00e4get? Dina framsteg g\u00e5r f\u00f6rlorade.");
        add("1st",
            "Ika-1", "1.\u00ba", "1er", "1.",
            "1\u4f4d", "1\u00ba", "1\u00ba", "1-\u0435",
            "\u7b2c1\u540d", "1\uc704", "\u0627\u0644\u0623\u0648\u0644", "\u092a\u0939\u0932\u093e",
            "1.", "1e", "1.", "Ke-1",
            "Nh\u1ea5t", "\u0e17\u0e35\u0e48 1", "1:a");
        add("2nd",
            "Ika-2", "2.\u00ba", "2e", "2.",
            "2\u4f4d", "2\u00ba", "2\u00ba", "2-\u0435",
            "\u7b2c2\u540d", "2\uc704", "\u0627\u0644\u062b\u0627\u0646\u064a", "\u0926\u0942\u0938\u0930\u093e",
            "2.", "2e", "2.", "Ke-2",
            "Nh\u00ec", "\u0e17\u0e35\u0e48 2", "2:a");
        add("3rd",
            "Ika-3", "3.\u00ba", "3e", "3.",
            "3\u4f4d", "3\u00ba", "3\u00ba", "3-\u0435",
            "\u7b2c3\u540d", "3\uc704", "\u0627\u0644\u062b\u0627\u0644\u062b", "\u0924\u0940\u0938\u0930\u093e",
            "3.", "3e", "3.", "Ke-3",
            "Ba", "\u0e17\u0e35\u0e48 3", "3:e");
        add("4th-10th",
            "Ika-4 hanggang 10", "4.\u00ba-10.\u00ba", "4e-10e", "4.-10.",
            "4\u301c10\u4f4d", "4\u00ba-10\u00ba", "4\u00ba-10\u00ba", "4-10-\u0435",
            "\u7b2c4-10\u540d", "4~10\uc704", "\u0627\u0644\u0631\u0627\u0628\u0639-\u0627\u0644\u0639\u0627\u0634\u0631", "\u091a\u094c\u0925\u093e-10\u0935\u093e\u0902",
            "4.-10.", "4e-10e", "4.-10.", "Ke-4 s/d 10",
            "H\u1ea1ng 4-10", "\u0e17\u0e35\u0e48 4-10", "4:e-10:e");
        add("W",
            "P", "G", "V", "S",
            "\u52dd", "V", "V", "\u0412",
            "\u80dc", "\uc2b9", "\u0641", "\u091c\u0940",
            "G", "W", "W", "M",
            "T", "\u0e0a", "V");
        add("D",
            "T", "E", "N", "U",
            "\u5206", "P", "E", "\u041d",
            "\u548c", "\ubb34", "\u062a", "\u0921\u094d\u0930",
            "B", "G", "R", "S",
            "H", "\u0e2a", "O");
        add("L",
            "T", "P", "D", "N",
            "\u8ca0", "S", "D", "\u041f",
            "\u8d1f", "\ud328", "\u062e", "\u0939\u093e",
            "K", "V", "P", "K",
            "B", "\u0e1e", "F");
        add("Player",
            "Manlalaro", "Jugador", "Joueur", "Spieler",
            "\u30d7\u30ec\u30a4\u30e4\u30fc", "Giocatore", "Jogador", "\u0418\u0433\u0440\u043e\u043a",
            "\u73a9\u5bb6", "\ud50c\ub808\uc774\uc5b4", "\u0644\u0627\u0639\u0628", "\u0916\u093f\u0932\u093e\u0921\u093c\u0940",
            "Oyuncu", "Speler", "Gracz", "Pemain",
            "Ng\u01b0\u1eddi ch\u01a1i", "\u0e1c\u0e39\u0e49\u0e40\u0e25\u0e48\u0e19", "Spelare");
        add("Profile",
            "Profile", "Perfil", "Profil", "Profil",
            "\u30d7\u30ed\u30d5\u30a3\u30fc\u30eb", "Profilo", "Perfil", "\u041f\u0440\u043e\u0444\u0438\u043b\u044c",
            "\u4e2a\u4eba\u8d44\u6599", "\ud504\ub85c\ud544", "\u0627\u0644\u0645\u0644\u0641 \u0627\u0644\u0634\u062e\u0635\u064a", "\u092a\u094d\u0930\u094b\u092b\u093c\u093e\u0907\u0932",
            "Profil", "Profiel", "Profil", "Profil",
            "H\u1ed3 s\u01a1", "\u0e42\u0e1b\u0e23\u0e44\u0e1f\u0e25\u0e4c", "Profil");
        add("Stats",
            "Estadistika", "Estad\u00edsticas", "Statistiques", "Statistiken",
            "\u7d71\u8a08", "Statistiche", "Estat\u00edsticas", "\u0421\u0442\u0430\u0442\u0438\u0441\u0442\u0438\u043a\u0430",
            "\u7edf\u8ba1", "\ud1b5\uacc4", "\u0627\u0644\u0625\u062d\u0635\u0627\u0626\u064a\u0627\u062a", "\u0906\u0901\u0915\u0921\u093c\u0947",
            "\u0130statistikler", "Statistieken", "Statystyki", "Statistik",
            "Th\u1ed1ng k\u00ea", "\u0e2a\u0e16\u0e34\u0e15\u0e34", "Statistik");
        add("Achievements",
            "Mga Nakamit", "Logros", "Succ\u00e8s", "Erfolge",
            "\u5b9f\u7e3e", "Obiettivi", "Conquistas", "\u0414\u043e\u0441\u0442\u0438\u0436\u0435\u043d\u0438\u044f",
            "\u6210\u5c31", "\uc5c5\uc801", "\u0627\u0644\u0625\u0646\u062c\u0627\u0632\u0627\u062a", "\u0909\u092a\u0932\u092c\u094d\u0927\u093f\u092f\u093e\u0901",
            "Ba\u015far\u0131lar", "Prestaties", "Osi\u0105gni\u0119cia", "Pencapaian",
            "Th\u00e0nh t\u1ef1u", "\u0e04\u0e27\u0e32\u0e21\u0e2a\u0e33\u0e40\u0e23\u0e47\u0e08", "Prestationer");
        add("Settings",
            "Mga Setting", "Ajustes", "Param\u00e8tres", "Einstellungen",
            "\u8a2d\u5b9a", "Impostazioni", "Configura\u00e7\u00f5es", "\u041d\u0430\u0441\u0442\u0440\u043e\u0439\u043a\u0438",
            "\u8bbe\u7f6e", "\uc124\uc815", "\u0627\u0644\u0625\u0639\u062f\u0627\u062f\u0627\u062a", "\u0938\u0947\u091f\u093f\u0902\u0917\u094d\u0938",
            "Ayarlar", "Instellingen", "Ustawienia", "Pengaturan",
            "C\u00e0i \u0111\u1eb7t", "\u0e01\u0e32\u0e23\u0e15\u0e31\u0e49\u0e07\u0e04\u0e48\u0e32", "Inst\u00e4llningar");
        add("Log Out",
            "Mag-log out", "Cerrar sesi\u00f3n", "Se d\u00e9connecter", "Abmelden",
            "\u30ed\u30b0\u30a2\u30a6\u30c8", "Esci", "Sair", "\u0412\u044b\u0439\u0442\u0438",
            "\u9000\u51fa\u767b\u5f55", "\ub85c\uadf8\uc544\uc6c3", "\u062a\u0633\u062c\u064a\u0644 \u0627\u0644\u062e\u0631\u0648\u062c", "\u0932\u0949\u0917 \u0906\u0909\u091f",
            "\u00c7\u0131k\u0131\u015f yap", "Uitloggen", "Wyloguj", "Keluar",
            "\u0110\u0103ng xu\u1ea5t", "\u0e2d\u0e2d\u0e01\u0e08\u0e32\u0e01\u0e23\u0e30\u0e1a\u0e1a", "Logga ut");
        add("Sign Up / Log In",
            "Mag-sign up / Mag-log in", "Registrarse / Iniciar sesi\u00f3n", "S'inscrire / Se connecter", "Registrieren / Anmelden",
            "\u767b\u9332 / \u30ed\u30b0\u30a4\u30f3", "Registrati / Accedi", "Cadastrar / Entrar", "\u0420\u0435\u0433\u0438\u0441\u0442\u0440\u0430\u0446\u0438\u044f / \u0412\u0445\u043e\u0434",
            "\u6ce8\u518c / \u767b\u5f55", "\uac00\uc785 / \ub85c\uadf8\uc778", "\u0625\u0646\u0634\u0627\u0621 \u062d\u0633\u0627\u0628 / \u062a\u0633\u062c\u064a\u0644 \u0627\u0644\u062f\u062e\u0648\u0644", "\u0938\u093e\u0907\u0928 \u0905\u092a / \u0932\u0949\u0917 \u0907\u0928",
            "Kay\u0131t ol / Giri\u015f yap", "Registreren / Inloggen", "Zarejestruj si\u0119 / Zaloguj si\u0119", "Daftar / Masuk",
            "\u0110\u0103ng k\u00fd / \u0110\u0103ng nh\u1eadp", "\u0e2a\u0e21\u0e31\u0e04\u0e23 / \u0e40\u0e02\u0e49\u0e32\u0e2a\u0e39\u0e48\u0e23\u0e30\u0e1a\u0e1a", "Registrera / Logga in");
        add("Make it yours",
            "Gawing iyo", "Hazlo tuyo", "Personnalisez-le", "Mach es zu deinem",
            "\u81ea\u5206\u597d\u307f\u306b\u8a2d\u5b9a", "Personalizzalo", "Deixe do seu jeito", "\u041d\u0430\u0441\u0442\u0440\u043e\u0439\u0442\u0435 \u043f\u043e\u0434 \u0441\u0435\u0431\u044f",
            "\u4e2a\u6027\u5316\u8bbe\u7f6e", "\ub098\uc5d0\uac8c \ub9de\uac8c \uc124\uc815", "\u0627\u062c\u0639\u0644\u0647\u0627 \u0644\u0643", "\u0907\u0938\u0947 \u0905\u092a\u0928\u093e \u092c\u0928\u093e\u090f\u0901",
            "Kendine g\u00f6re ayarla", "Maak het jouw eigen", "Dostosuj do siebie", "Sesuaikan dengan gayamu",
            "T\u00f9y ch\u1ec9nh theo \u00fd b\u1ea1n", "\u0e1b\u0e23\u0e31\u0e1a\u0e41\u0e15\u0e48\u0e07\u0e43\u0e2b\u0e49\u0e40\u0e1b\u0e47\u0e19\u0e02\u0e2d\u0e07\u0e04\u0e38\u0e13", "G\u00f6r det till ditt");
        add("Sound effects volume: %s%%",
            "Lakas ng sound effects: %s%%", "Volumen de efectos de sonido: %s%%", "Volume des effets sonores : %s%%", "Lautst\u00e4rke der Soundeffekte: %s%%",
            "\u52b9\u679c\u97f3\u306e\u97f3\u91cf: %s%%", "Volume effetti sonori: %s%%", "Volume dos efeitos sonoros: %s%%", "\u0413\u0440\u043e\u043c\u043a\u043e\u0441\u0442\u044c \u0437\u0432\u0443\u043a\u043e\u0432\u044b\u0445 \u044d\u0444\u0444\u0435\u043a\u0442\u043e\u0432: %s%%",
            "\u97f3\u6548\u97f3\u91cf\uff1a%s%%", "\ud6a8\uacfc\uc74c \ubcfc\ub968: %s%%", "\u0645\u0633\u062a\u0648\u0649 \u0635\u0648\u062a \u0627\u0644\u0645\u0624\u062b\u0631\u0627\u062a: %s%%", "\u0927\u094d\u0935\u0928\u093f \u092a\u094d\u0930\u092d\u093e\u0935 \u0915\u0940 \u092e\u093e\u0924\u094d\u0930\u093e: %s%%",
            "Ses efektleri seviyesi: %s%%", "Volume geluidseffecten: %s%%", "G\u0142o\u015bno\u015b\u0107 efekt\u00f3w d\u017awi\u0119kowych: %s%%", "Volume efek suara: %s%%",
            "\u00c2m l\u01b0\u1ee3ng hi\u1ec7u \u1ee9ng: %s%%", "\u0e23\u0e30\u0e14\u0e31\u0e1a\u0e40\u0e2a\u0e35\u0e22\u0e07\u0e40\u0e2d\u0e1f\u0e40\u0e1f\u0e01\u0e15\u0e4c: %s%%", "Ljudeffektvolym: %s%%");
        add("Language",
            "Wika", "Idioma", "Langue", "Sprache",
            "\u8a00\u8a9e", "Lingua", "Idioma", "\u042f\u0437\u044b\u043a",
            "\u8bed\u8a00", "\uc5b8\uc5b4", "\u0627\u0644\u0644\u063a\u0629", "\u092d\u093e\u0937\u093e",
            "Dil", "Taal", "J\u0119zyk", "Bahasa",
            "Ng\u00f4n ng\u1eef", "\u0e20\u0e32\u0e29\u0e32", "Spr\u00e5k");
        add("Cancel",
            "Kanselahin", "Cancelar", "Annuler", "Abbrechen",
            "\u30ad\u30e3\u30f3\u30bb\u30eb", "Annulla", "Cancelar", "\u041e\u0442\u043c\u0435\u043d\u0430",
            "\u53d6\u6d88", "\ucde8\uc18c", "\u0625\u0644\u063a\u0627\u0621", "\u0930\u0926\u094d\u0926 \u0915\u0930\u0947\u0902",
            "\u0130ptal", "Annuleren", "Anuluj", "Batal",
            "H\u1ee7y", "\u0e22\u0e01\u0e40\u0e25\u0e34\u0e01", "Avbryt");
        add("Save",
            "I-save", "Guardar", "Enregistrer", "Speichern",
            "\u4fdd\u5b58", "Salva", "Salvar", "\u0421\u043e\u0445\u0440\u0430\u043d\u0438\u0442\u044c",
            "\u4fdd\u5b58", "\uc800\uc7a5", "\u062d\u0641\u0638", "\u0938\u0939\u0947\u091c\u0947\u0902",
            "Kaydet", "Opslaan", "Zapisz", "Simpan",
            "L\u01b0u", "\u0e1a\u0e31\u0e19\u0e17\u0e36\u0e01", "Spara");
        add("Choose your opponent",
            "Piliin ang iyong kalaban", "Elige a tu oponente", "Choisissez votre adversaire", "W\u00e4hle deinen Gegner",
            "\u5bfe\u6226\u76f8\u624b\u3092\u9078\u307c\u3046", "Scegli il tuo avversario", "Escolha seu oponente", "\u0412\u044b\u0431\u0435\u0440\u0438\u0442\u0435 \u0441\u043e\u043f\u0435\u0440\u043d\u0438\u043a\u0430",
            "\u9009\u62e9\u4f60\u7684\u5bf9\u624b", "\uc0c1\ub300\ub97c \uc120\ud0dd\ud558\uc138\uc694", "\u0627\u062e\u062a\u0631 \u062e\u0635\u0645\u0643", "\u0905\u092a\u0928\u093e \u092a\u094d\u0930\u0924\u093f\u0926\u094d\u0935\u0902\u0926\u094d\u0935\u0940 \u091a\u0941\u0928\u0947\u0902",
            "Rakibini se\u00e7", "Kies je tegenstander", "Wybierz przeciwnika", "Pilih lawanmu",
            "Ch\u1ecdn \u0111\u1ed1i th\u1ee7 c\u1ee7a b\u1ea1n", "\u0e40\u0e25\u0e37\u0e2d\u0e01\u0e04\u0e39\u0e48\u0e15\u0e48\u0e2d\u0e2a\u0e39\u0e49\u0e02\u0e2d\u0e07\u0e04\u0e38\u0e13", "V\u00e4lj din motst\u00e5ndare");
        add("Pick a bot, then pick a difficulty",
            "Pumili ng bot, saka pumili ng antas", "Elige un bot y luego la dificultad", "Choisissez un bot, puis une difficult\u00e9", "W\u00e4hle einen Bot und dann den Schwierigkeitsgrad",
            "\u30dc\u30c3\u30c8\u3092\u9078\u3093\u3067\u3001\u96e3\u6613\u5ea6\u3092\u9078\u3093\u3067\u304f\u3060\u3055\u3044", "Scegli un bot, poi la difficolt\u00e0", "Escolha um bot e depois a dificuldade", "\u0412\u044b\u0431\u0435\u0440\u0438\u0442\u0435 \u0431\u043e\u0442\u0430, \u0437\u0430\u0442\u0435\u043c \u0441\u043b\u043e\u0436\u043d\u043e\u0441\u0442\u044c",
            "\u5148\u9009\u62e9\u673a\u5668\u4eba\uff0c\u518d\u9009\u62e9\u96be\u5ea6", "\ubd07\uc744 \uace0\ub978 \ub2e4\uc74c \ub09c\uc774\ub3c4\ub97c \uace0\ub974\uc138\uc694", "\u0627\u062e\u062a\u0631 \u0631\u0648\u0628\u0648\u062a\u064b\u0627 \u062b\u0645 \u0627\u062e\u062a\u0631 \u0627\u0644\u0635\u0639\u0648\u0628\u0629", "\u090f\u0915 \u092c\u0949\u091f \u091a\u0941\u0928\u0947\u0902, \u092b\u093f\u0930 \u0915\u0920\u093f\u0928\u093e\u0908 \u091a\u0941\u0928\u0947\u0902",
            "Bir bot se\u00e7, sonra zorlu\u011fu se\u00e7", "Kies een bot en daarna een moeilijkheidsgraad", "Wybierz bota, a potem poziom trudno\u015bci", "Pilih bot, lalu pilih tingkat kesulitan",
            "Ch\u1ecdn m\u1ed9t bot, r\u1ed3i ch\u1ecdn \u0111\u1ed9 kh\u00f3", "\u0e40\u0e25\u0e37\u0e2d\u0e01\u0e1a\u0e2d\u0e17 \u0e41\u0e25\u0e49\u0e27\u0e40\u0e25\u0e37\u0e2d\u0e01\u0e23\u0e30\u0e14\u0e31\u0e1a\u0e04\u0e27\u0e32\u0e21\u0e22\u0e32\u0e01", "V\u00e4lj en bot och sedan sv\u00e5righetsgrad");
        add("Difficulty",
            "Antas ng hirap", "Dificultad", "Difficult\u00e9", "Schwierigkeit",
            "\u96e3\u6613\u5ea6", "Difficolt\u00e0", "Dificuldade", "\u0421\u043b\u043e\u0436\u043d\u043e\u0441\u0442\u044c",
            "\u96be\u5ea6", "\ub09c\uc774\ub3c4", "\u0627\u0644\u0635\u0639\u0648\u0628\u0629", "\u0915\u0920\u093f\u0928\u093e\u0908",
            "Zorluk", "Moeilijkheid", "Poziom trudno\u015bci", "Tingkat kesulitan",
            "\u0110\u1ed9 kh\u00f3", "\u0e23\u0e30\u0e14\u0e31\u0e1a\u0e04\u0e27\u0e32\u0e21\u0e22\u0e32\u0e01", "Sv\u00e5righetsgrad");
        add("Easy",
            "Madali", "F\u00e1cil", "Facile", "Leicht",
            "\u304b\u3093\u305f\u3093", "Facile", "F\u00e1cil", "\u041b\u0435\u0433\u043a\u043e",
            "\u7b80\u5355", "\uc26c\uc6c0", "\u0633\u0647\u0644", "\u0906\u0938\u093e\u0928",
            "Kolay", "Makkelijk", "\u0141atwy", "Mudah",
            "D\u1ec5", "\u0e07\u0e48\u0e32\u0e22", "L\u00e4tt");
        add("Medium",
            "Katamtaman", "Medio", "Moyen", "Mittel",
            "\u3075\u3064\u3046", "Medio", "M\u00e9dio", "\u0421\u0440\u0435\u0434\u043d\u0435",
            "\u4e2d\u7b49", "\ubcf4\ud1b5", "\u0645\u062a\u0648\u0633\u0637", "\u092e\u0927\u094d\u092f\u092e",
            "Orta", "Gemiddeld", "\u015aredni", "Sedang",
            "Trung b\u00ecnh", "\u0e1b\u0e32\u0e19\u0e01\u0e25\u0e32\u0e07", "Medel");
        add("Hard",
            "Mahirap", "Dif\u00edcil", "Difficile", "Schwer",
            "\u3080\u305a\u304b\u3057\u3044", "Difficile", "Dif\u00edcil", "\u0421\u043b\u043e\u0436\u043d\u043e",
            "\u56f0\u96be", "\uc5b4\ub824\uc6c0", "\u0635\u0639\u0628", "\u0915\u0920\u093f\u0928",
            "Zor", "Moeilijk", "Trudny", "Sulit",
            "Kh\u00f3", "\u0e22\u0e32\u0e01", "Sv\u00e5r");
        add("Extreme",
            "Matindi", "Extremo", "Extr\u00eame", "Extrem",
            "\u30a8\u30af\u30b9\u30c8\u30ea\u30fc\u30e0", "Estremo", "Extremo", "\u042d\u043a\u0441\u0442\u0440\u0438\u043c",
            "\u6781\u9650", "\uadf9\ud55c", "\u0642\u0635\u0648\u0649", "\u091a\u0930\u092e",
            "A\u015f\u0131r\u0131", "Extreem", "Ekstremalny", "Ekstrem",
            "C\u1ef1c kh\u00f3", "\u0e2a\u0e38\u0e14\u0e42\u0e2b\u0e14", "Extrem");
        add("Relaxed play. The bot makes plenty of mistakes.",
            "Relaks na laro. Maraming pagkakamali ang bot.", "Juego relajado. El bot comete muchos errores.", "Partie d\u00e9tendue. Le bot fait beaucoup d'erreurs.", "Entspanntes Spiel. Der Bot macht viele Fehler.",
            "\u306e\u3093\u3073\u308a\u30d7\u30ec\u30a4\u3002\u30dc\u30c3\u30c8\u306f\u305f\u304f\u3055\u3093\u30df\u30b9\u3092\u3057\u307e\u3059\u3002", "Gioco rilassato. Il bot commette molti errori.", "Jogo tranquilo. O bot comete muitos erros.", "\u0421\u043f\u043e\u043a\u043e\u0439\u043d\u0430\u044f \u0438\u0433\u0440\u0430. \u0411\u043e\u0442 \u0434\u0435\u043b\u0430\u0435\u0442 \u043c\u043d\u043e\u0433\u043e \u043e\u0448\u0438\u0431\u043e\u043a.",
            "\u8f7b\u677e\u5bf9\u5c40\u3002\u673a\u5668\u4eba\u4f1a\u72af\u5f88\u591a\u9519\u8bef\u3002", "\ub290\uae0b\ud55c \ub300\uad6d. \ubd07\uc774 \uc2e4\uc218\ub97c \ub9ce\uc774 \ud569\ub2c8\ub2e4.", "\u0644\u0639\u0628 \u0645\u0631\u064a\u062d. \u0627\u0644\u0631\u0648\u0628\u0648\u062a \u064a\u0631\u062a\u0643\u0628 \u0623\u062e\u0637\u0627\u0621 \u0643\u062b\u064a\u0631\u0629.", "\u0906\u0930\u093e\u092e \u0938\u0947 \u0916\u0947\u0932\u0947\u0902\u0964 \u092c\u0949\u091f \u0915\u0908 \u0917\u0932\u0924\u093f\u092f\u093e\u0901 \u0915\u0930\u0924\u093e \u0939\u0948\u0964",
            "Rahat oyun. Bot \u00e7ok hata yapar.", "Ontspannen spel. De bot maakt veel fouten.", "Spokojna gra. Bot pope\u0142nia wiele b\u0142\u0119d\u00f3w.", "Bermain santai. Bot banyak membuat kesalahan.",
            "Ch\u01a1i th\u01b0 gi\u00e3n. Bot m\u1eafc r\u1ea5t nhi\u1ec1u l\u1ed7i.", "\u0e40\u0e25\u0e48\u0e19\u0e2a\u0e1a\u0e32\u0e22 \u0e46 \u0e1a\u0e2d\u0e17\u0e1e\u0e25\u0e32\u0e14\u0e1a\u0e48\u0e2d\u0e22\u0e21\u0e32\u0e01", "Avslappnat spel. Boten g\u00f6r m\u00e5nga misstag.");
        add("A fair fight. The bot plays solid, sensible moves.",
            "Patas na laban. Matino at maayos ang mga galaw ng bot.", "Una pelea justa. El bot juega movimientos s\u00f3lidos y sensatos.", "Un combat \u00e9quilibr\u00e9. Le bot joue des coups solides et sens\u00e9s.", "Ein fairer Kampf. Der Bot spielt solide, vern\u00fcnftige Z\u00fcge.",
            "\u4e92\u89d2\u306e\u52dd\u8ca0\u3002\u30dc\u30c3\u30c8\u306f\u5805\u5b9f\u3067\u7406\u306b\u304b\u306a\u3063\u305f\u624b\u3092\u6307\u3057\u307e\u3059\u3002", "Uno scontro equo. Il bot gioca mosse solide e sensate.", "Uma luta justa. O bot joga lances s\u00f3lidos e sensatos.", "\u0427\u0435\u0441\u0442\u043d\u044b\u0439 \u0431\u043e\u0439. \u0411\u043e\u0442 \u0434\u0435\u043b\u0430\u0435\u0442 \u043d\u0430\u0434\u0451\u0436\u043d\u044b\u0435, \u0440\u0430\u0437\u0443\u043c\u043d\u044b\u0435 \u0445\u043e\u0434\u044b.",
            "\u52bf\u5747\u529b\u654c\u3002\u673a\u5668\u4eba\u8d70\u68cb\u7a33\u5065\u5408\u7406\u3002", "\uacf5\uc815\ud55c \uc2b9\ubd80. \ubd07\uc774 \ud0c4\ud0c4\ud558\uace0 \ud569\ub9ac\uc801\uc778 \uc218\ub97c \ub461\ub2c8\ub2e4.", "\u0645\u0628\u0627\u0631\u0627\u0629 \u0645\u062a\u0643\u0627\u0641\u0626\u0629. \u0627\u0644\u0631\u0648\u0628\u0648\u062a \u064a\u0644\u0639\u0628 \u0646\u0642\u0644\u0627\u062a \u0642\u0648\u064a\u0629 \u0648\u0645\u0639\u0642\u0648\u0644\u0629.", "\u092c\u0930\u093e\u092c\u0930\u0940 \u0915\u0940 \u091f\u0915\u094d\u0915\u0930\u0964 \u092c\u0949\u091f \u0920\u094b\u0938 \u0914\u0930 \u0938\u092e\u091d\u0926\u093e\u0930 \u091a\u093e\u0932\u0947\u0902 \u091a\u0932\u0924\u093e \u0939\u0948\u0964",
            "Adil bir m\u00fccadele. Bot sa\u011flam, mant\u0131kl\u0131 hamleler yapar.", "Een eerlijk gevecht. De bot speelt solide, verstandige zetten.", "Uczciwa walka. Bot gra solidne, rozs\u0105dne ruchy.", "Pertarungan seimbang. Bot memainkan langkah yang kokoh dan masuk akal.",
            "M\u1ed9t tr\u1eadn \u0111\u1ea5u c\u00f4ng b\u1eb1ng. Bot \u0111i nh\u1eefng n\u01b0\u1edbc ch\u1eafc ch\u1eafn, h\u1ee3p l\u00fd.", "\u0e2a\u0e39\u0e2a\u0e35\u0e1e\u0e2d\u0e14\u0e35 \u0e1a\u0e2d\u0e17\u0e40\u0e14\u0e34\u0e19\u0e2b\u0e21\u0e32\u0e01\u0e21\u0e31\u0e48\u0e19\u0e04\u0e07\u0e41\u0e25\u0e30\u0e2a\u0e21\u0e40\u0e2b\u0e15\u0e38\u0e2a\u0e21\u0e1c\u0e25", "En r\u00e4ttvis kamp. Boten spelar stabila, vettiga drag.");
        add("Tough opponent. The bot rarely misses tactics.",
            "Matigas na kalaban. Bihirang makaligtaan ng bot ang taktika.", "Rival duro. El bot rara vez pasa por alto una t\u00e1ctica.", "Adversaire coriace. Le bot rate rarement une tactique.", "Harter Gegner. Der Bot \u00fcbersieht selten Taktiken.",
            "\u624b\u5f37\u3044\u76f8\u624b\u3002\u30dc\u30c3\u30c8\u306f\u6226\u8853\u3092\u3081\u3063\u305f\u306b\u898b\u9003\u3057\u307e\u305b\u3093\u3002", "Avversario tosto. Il bot manca raramente una tattica.", "Oponente duro. O bot raramente deixa passar uma t\u00e1tica.", "\u0421\u0438\u043b\u044c\u043d\u044b\u0439 \u0441\u043e\u043f\u0435\u0440\u043d\u0438\u043a. \u0411\u043e\u0442 \u0440\u0435\u0434\u043a\u043e \u043f\u0440\u043e\u043f\u0443\u0441\u043a\u0430\u0435\u0442 \u0442\u0430\u043a\u0442\u0438\u043a\u0443.",
            "\u5f3a\u52b2\u5bf9\u624b\u3002\u673a\u5668\u4eba\u5f88\u5c11\u6f0f\u6389\u6218\u672f\u3002", "\ub9cc\ub9cc\uce58 \uc54a\uc740 \uc0c1\ub300. \ubd07\uc774 \uc804\uc220\uc744 \uac70\uc758 \ub193\uce58\uc9c0 \uc54a\uc2b5\ub2c8\ub2e4.", "\u062e\u0635\u0645 \u0642\u0648\u064a. \u0646\u0627\u062f\u0631\u064b\u0627 \u0645\u0627 \u064a\u0641\u0648\u0651\u062a \u0627\u0644\u0631\u0648\u0628\u0648\u062a \u0627\u0644\u062a\u0643\u062a\u064a\u0643\u0627\u062a.", "\u0915\u0921\u093c\u093e \u092a\u094d\u0930\u0924\u093f\u0926\u094d\u0935\u0902\u0926\u094d\u0935\u0940\u0964 \u092c\u0949\u091f \u0936\u093e\u092f\u0926 \u0939\u0940 \u0915\u094b\u0908 \u0926\u093e\u0901\u0935 \u091a\u0942\u0915\u0924\u093e \u0939\u0948\u0964",
            "Zorlu rakip. Bot taktikleri nadiren ka\u00e7\u0131r\u0131r.", "Taaie tegenstander. De bot mist zelden een tactiek.", "Trudny przeciwnik. Bot rzadko pomija taktyki.", "Lawan tangguh. Bot jarang melewatkan taktik.",
            "\u0110\u1ed1i th\u1ee7 kh\u00f3 nh\u1eb1n. Bot hi\u1ebfm khi b\u1ecf l\u1ee1 chi\u1ebfn thu\u1eadt.", "\u0e04\u0e39\u0e48\u0e15\u0e48\u0e2d\u0e2a\u0e39\u0e49\u0e23\u0e30\u0e14\u0e31\u0e1a\u0e42\u0e2b\u0e14 \u0e1a\u0e2d\u0e17\u0e41\u0e17\u0e1a\u0e44\u0e21\u0e48\u0e1e\u0e25\u0e32\u0e14\u0e01\u0e25\u0e22\u0e38\u0e17\u0e18\u0e4c", "Tuff motst\u00e5ndare. Boten missar s\u00e4llan taktiska chanser.");
        add("No mercy. The bot calculates deeply and punishes errors.",
            "Walang awa. Malalim kung magkalkula ang bot at pinaparusahan ang mga mali.", "Sin piedad. El bot calcula en profundidad y castiga los errores.", "Sans piti\u00e9. Le bot calcule en profondeur et punit les erreurs.", "Keine Gnade. Der Bot rechnet tief und bestraft Fehler.",
            "\u5bb9\u8d66\u306a\u3057\u3002\u30dc\u30c3\u30c8\u306f\u6df1\u304f\u8aad\u307f\u3001\u30df\u30b9\u3092\u7a81\u3044\u3066\u304d\u307e\u3059\u3002", "Nessuna piet\u00e0. Il bot calcola a fondo e punisce gli errori.", "Sem piedade. O bot calcula em profundidade e pune os erros.", "\u0411\u0435\u0437 \u043f\u043e\u0449\u0430\u0434\u044b. \u0411\u043e\u0442 \u0441\u0447\u0438\u0442\u0430\u0435\u0442 \u0433\u043b\u0443\u0431\u043e\u043a\u043e \u0438 \u043d\u0430\u043a\u0430\u0437\u044b\u0432\u0430\u0435\u0442 \u0437\u0430 \u043e\u0448\u0438\u0431\u043a\u0438.",
            "\u6beb\u4e0d\u7559\u60c5\u3002\u673a\u5668\u4eba\u8ba1\u7b97\u6df1\u5165\uff0c\u4f1a\u60e9\u7f5a\u6bcf\u4e2a\u5931\u8bef\u3002", "\uc790\ube44\ub294 \uc5c6\ub2e4. \ubd07\uc774 \uae4a\uc774 \uacc4\uc0b0\ud558\uace0 \uc2e4\uc218\ub97c \uc751\uc9d5\ud569\ub2c8\ub2e4.", "\u0628\u0644\u0627 \u0631\u062d\u0645\u0629. \u064a\u062d\u0633\u0628 \u0627\u0644\u0631\u0648\u0628\u0648\u062a \u0628\u0639\u0645\u0642 \u0648\u064a\u0639\u0627\u0642\u0628 \u0639\u0644\u0649 \u0627\u0644\u0623\u062e\u0637\u0627\u0621.", "\u0915\u094b\u0908 \u0930\u0939\u092e \u0928\u0939\u0940\u0902\u0964 \u092c\u0949\u091f \u0917\u0939\u0930\u093e\u0908 \u0938\u0947 \u0917\u0923\u0928\u093e \u0915\u0930\u0924\u093e \u0939\u0948 \u0914\u0930 \u0917\u0932\u0924\u093f\u092f\u094b\u0902 \u0915\u0940 \u0938\u091c\u093c\u093e \u0926\u0947\u0924\u093e \u0939\u0948\u0964",
            "Ac\u0131mas\u0131z. Bot derinlemesine hesaplar ve hatalar\u0131 cezaland\u0131r\u0131r.", "Geen genade. De bot rekent diep door en straft fouten af.", "Bez lito\u015bci. Bot liczy g\u0142\u0119boko i karze b\u0142\u0119dy.", "Tanpa ampun. Bot menghitung dalam dan menghukum kesalahan.",
            "Kh\u00f4ng khoan nh\u01b0\u1ee3ng. Bot t\u00ednh to\u00e1n s\u00e2u v\u00e0 tr\u1eebng ph\u1ea1t m\u1ecdi sai l\u1ea7m.", "\u0e44\u0e23\u0e49\u0e04\u0e27\u0e32\u0e21\u0e1b\u0e23\u0e32\u0e19\u0e35 \u0e1a\u0e2d\u0e17\u0e04\u0e33\u0e19\u0e27\u0e13\u0e25\u0e36\u0e01\u0e41\u0e25\u0e30\u0e25\u0e07\u0e42\u0e17\u0e29\u0e17\u0e38\u0e01\u0e04\u0e27\u0e32\u0e21\u0e1c\u0e34\u0e14\u0e1e\u0e25\u0e32\u0e14", "Ingen n\u00e5d. Boten r\u00e4knar djupt och straffar misstag.");
        add("Start game",
            "Simulan ang laro", "Empezar partida", "Commencer la partie", "Spiel starten",
            "\u30b2\u30fc\u30e0\u958b\u59cb", "Inizia partita", "Iniciar jogo", "\u041d\u0430\u0447\u0430\u0442\u044c \u0438\u0433\u0440\u0443",
            "\u5f00\u59cb\u6e38\u620f", "\uac8c\uc784 \uc2dc\uc791", "\u0627\u0628\u062f\u0623 \u0627\u0644\u0644\u0639\u0628\u0629", "\u0916\u0947\u0932 \u0936\u0941\u0930\u0942 \u0915\u0930\u0947\u0902",
            "Oyunu ba\u015flat", "Spel starten", "Rozpocznij gr\u0119", "Mulai game",
            "B\u1eaft \u0111\u1ea7u v\u00e1n \u0111\u1ea5u", "\u0e40\u0e23\u0e34\u0e48\u0e21\u0e40\u0e01\u0e21", "Starta spel");
        add("Back",
            "Bumalik", "Atr\u00e1s", "Retour", "Zur\u00fcck",
            "\u623b\u308b", "Indietro", "Voltar", "\u041d\u0430\u0437\u0430\u0434",
            "\u8fd4\u56de", "\ub4a4\ub85c", "\u0631\u062c\u0648\u0639", "\u0935\u093e\u092a\u0938",
            "Geri", "Terug", "Wstecz", "Kembali",
            "Quay l\u1ea1i", "\u0e22\u0e49\u0e2d\u0e19\u0e01\u0e25\u0e31\u0e1a", "Tillbaka");
        add("Fresh recruit, still learning",
            "Bagong rekrut, nag-aaral pa", "Recluta novato, a\u00fan aprendiendo", "Jeune recrue, encore en apprentissage", "Frischer Rekrut, lernt noch",
            "\u65b0\u5175\u3001\u307e\u3060\u4fee\u884c\u4e2d", "Recluta fresca, sta ancora imparando", "Recruta novato, ainda aprendendo", "\u041d\u043e\u0432\u043e\u0431\u0440\u0430\u043d\u0435\u0446, \u0435\u0449\u0451 \u0443\u0447\u0438\u0442\u0441\u044f",
            "\u65b0\u5175\uff0c\u4ecd\u5728\u5b66\u4e60", "\uc2e0\ubcd1, \uc544\uc9c1 \ubc30\uc6b0\ub294 \uc911", "\u0645\u062c\u0646\u0651\u062f \u062c\u062f\u064a\u062f \u0644\u0627 \u064a\u0632\u0627\u0644 \u064a\u062a\u0639\u0644\u0645", "\u0928\u092f\u093e \u0930\u0902\u0917\u0930\u0942\u091f, \u0905\u092d\u0940 \u0938\u0940\u0916 \u0930\u0939\u093e \u0939\u0948",
            "Yeni asker, h\u00e2l\u00e2 \u00f6\u011freniyor", "Groene rekruut, leert nog", "\u015awie\u017cy rekrut, wci\u0105\u017c si\u0119 uczy", "Rekrut baru, masih belajar",
            "T\u00e2n binh, v\u1eabn \u0111ang h\u1ecdc", "\u0e17\u0e2b\u0e32\u0e23\u0e43\u0e2b\u0e21\u0e48 \u0e22\u0e31\u0e07\u0e15\u0e49\u0e2d\u0e07\u0e40\u0e23\u0e35\u0e22\u0e19\u0e23\u0e39\u0e49", "Nyrekryterad, l\u00e4r sig fortfarande");
        add("Charges in with the knights",
            "Sumusugod kasama ang mga kabalyero", "Carga junto a los caballeros", "Charge avec les cavaliers", "St\u00fcrmt mit den Rittern los",
            "\u9a0e\u58eb\u3068\u5171\u306b\u7a81\u6483\u3059\u308b", "Carica insieme ai cavalieri", "Avan\u00e7a com os cavaleiros", "\u0410\u0442\u0430\u043a\u0443\u0435\u0442 \u0432\u043c\u0435\u0441\u0442\u0435 \u0441 \u043a\u043e\u043d\u044f\u043c\u0438",
            "\u4e0e\u9a91\u58eb\u4e00\u540c\u51b2\u950b", "\uae30\uc0ac\ub4e4\uacfc \ud568\uaed8 \ub3cc\uaca9", "\u064a\u0646\u062f\u0641\u0639 \u0645\u0639 \u0627\u0644\u0641\u0631\u0633\u0627\u0646", "\u0918\u0941\u0921\u093c\u0938\u0935\u093e\u0930\u094b\u0902 \u0915\u0947 \u0938\u093e\u0925 \u0927\u093e\u0935\u093e \u092c\u094b\u0932\u0924\u093e \u0939\u0948",
            "Atlarla h\u00fccuma kalkar", "Valt aan met de paarden", "Szar\u017cuje ze skoczkami", "Menyerbu bersama para kuda",
            "Xung phong c\u00f9ng c\u00e1c m\u00e3", "\u0e1a\u0e38\u0e01\u0e44\u0e1b\u0e1e\u0e23\u0e49\u0e2d\u0e21\u0e01\u0e31\u0e1a\u0e2d\u0e31\u0e28\u0e27\u0e34\u0e19", "Anfaller med riddarna");
        add("Strikes from the diagonals",
            "Sumasalakay mula sa mga dayagonal", "Ataca desde las diagonales", "Frappe depuis les diagonales", "Greift \u00fcber die Diagonalen an",
            "\u659c\u3081\u304b\u3089\u653b\u3081\u308b", "Colpisce dalle diagonali", "Ataca pelas diagonais", "\u0411\u044c\u0451\u0442 \u043f\u043e \u0434\u0438\u0430\u0433\u043e\u043d\u0430\u043b\u044f\u043c",
            "\u4ece\u659c\u7ebf\u53d1\u8d77\u653b\u51fb", "\ub300\uac01\uc120\uc5d0\uc11c \uacf5\uaca9", "\u062a\u0636\u0631\u0628 \u0645\u0646 \u0627\u0644\u0623\u0642\u0637\u0627\u0631", "\u0924\u093f\u0930\u091b\u0940 \u0930\u0947\u0916\u093e\u0913\u0902 \u0938\u0947 \u0935\u093e\u0930 \u0915\u0930\u0924\u0940 \u0939\u0948",
            "\u00c7aprazlardan sald\u0131r\u0131r", "Slaat toe vanaf de diagonalen", "Uderza po przek\u0105tnych", "Menyerang dari diagonal",
            "T\u1ea5n c\u00f4ng t\u1eeb c\u00e1c \u0111\u01b0\u1eddng ch\u00e9o", "\u0e42\u0e08\u0e21\u0e15\u0e35\u0e08\u0e32\u0e01\u0e40\u0e2a\u0e49\u0e19\u0e17\u0e41\u0e22\u0e07", "Sl\u00e5r till fr\u00e5n diagonalerna");
        add("Solid as a castle wall",
            "Matibay na parang pader ng kastilyo", "S\u00f3lido como un muro de castillo", "Solide comme un rempart", "Fest wie eine Burgmauer",
            "\u57ce\u58c1\u306e\u3088\u3046\u306b\u5805\u3044", "Solido come le mura di un castello", "S\u00f3lido como a muralha de um castelo", "\u041f\u0440\u043e\u0447\u043d\u044b\u0439, \u043a\u0430\u043a \u0441\u0442\u0435\u043d\u0430 \u0437\u0430\u043c\u043a\u0430",
            "\u575a\u5982\u57ce\u5899", "\uc131\ubcbd\ucc98\ub7fc \ub2e8\ub2e8\ud55c", "\u0635\u0644\u0628 \u0643\u0633\u0648\u0631 \u0627\u0644\u0642\u0644\u0639\u0629", "\u0915\u093f\u0932\u0947 \u0915\u0940 \u0926\u0940\u0935\u093e\u0930 \u091c\u0948\u0938\u093e \u092e\u091c\u093c\u092c\u0942\u0924",
            "Kale duvar\u0131 kadar sa\u011flam", "Zo stevig als een kasteelmuur", "Solidny jak mur zamkowy", "Kokoh seperti tembok benteng",
            "V\u1eefng nh\u01b0 t\u01b0\u1eddng th\u00e0nh", "\u0e41\u0e02\u0e47\u0e07\u0e41\u0e01\u0e23\u0e48\u0e07\u0e14\u0e31\u0e48\u0e07\u0e01\u0e33\u0e41\u0e1e\u0e07\u0e1b\u0e23\u0e32\u0e2a\u0e32\u0e17", "Stabil som en slottsmur");
        add("Fierce and relentless",
            "Mabagsik at walang humpay", "Feroz e implacable", "F\u00e9roce et implacable", "Wild und unerbittlich",
            "\u82db\u70c8\u3067\u5bb9\u8d66\u306a\u3044", "Feroce e implacabile", "Feroz e implac\u00e1vel", "\u0421\u0432\u0438\u0440\u0435\u043f\u0430\u044f \u0438 \u043d\u0435\u0443\u043c\u043e\u043b\u0438\u043c\u0430\u044f",
            "\u51f6\u731b\u800c\u65e0\u60c5", "\uc0ac\ub0a9\uace0 \uac00\ucc28 \uc5c6\ub294", "\u0634\u0631\u0633\u0629 \u0644\u0627 \u062a\u0644\u064a\u0646", "\u0909\u0917\u094d\u0930 \u0914\u0930 \u0928\u093f\u0930\u094d\u0926\u092f\u0940",
            "H\u0131r\u00e7\u0131n ve ac\u0131mas\u0131z", "Fel en meedogenloos", "Zaci\u0119ta i bezlitosna", "Garang dan tanpa henti",
            "D\u1eef d\u1ed9i v\u00e0 kh\u00f4ng khoan nh\u01b0\u1ee3ng", "\u0e14\u0e38\u0e14\u0e31\u0e19\u0e41\u0e25\u0e30\u0e44\u0e21\u0e48\u0e1b\u0e23\u0e32\u0e19\u0e35", "H\u00e5rd och skoningsl\u00f6s");
        add("Calm, patient, strategic",
            "Kalmado, matiyaga, estratehiko", "Calmado, paciente, estrat\u00e9gico", "Calme, patient, strat\u00e8ge", "Ruhig, geduldig, strategisch",
            "\u51b7\u9759\u3067\u5fcd\u8010\u5f37\u3044\u6226\u7565\u5bb6", "Calmo, paziente, strategico", "Calmo, paciente, estrat\u00e9gico", "\u0421\u043f\u043e\u043a\u043e\u0439\u043d\u044b\u0439, \u0442\u0435\u0440\u043f\u0435\u043b\u0438\u0432\u044b\u0439, \u0441\u0442\u0440\u0430\u0442\u0435\u0433",
            "\u6c89\u7740\u3001\u8010\u5fc3\u3001\u5584\u4e8e\u8c0b\u5212", "\uce68\ucc29\ud558\uace0 \uc778\ub0b4\uc2ec \uc788\ub294 \uc804\ub7b5\uac00", "\u0647\u0627\u062f\u0626 \u0648\u0635\u0628\u0648\u0631 \u0648\u0627\u0633\u062a\u0631\u0627\u062a\u064a\u062c\u064a", "\u0936\u093e\u0902\u0924, \u0927\u0948\u0930\u094d\u092f\u0935\u093e\u0928, \u0930\u0923\u0928\u0940\u0924\u093f\u0915",
            "Sakin, sab\u0131rl\u0131, stratejik", "Kalm, geduldig, strategisch", "Spokojny, cierpliwy, strategiczny", "Tenang, sabar, strategis",
            "\u0110i\u1ec1m t\u0129nh, ki\u00ean nh\u1eabn, chi\u1ebfn l\u01b0\u1ee3c", "\u0e2a\u0e38\u0e02\u0e38\u0e21 \u0e2d\u0e14\u0e17\u0e19 \u0e0a\u0e32\u0e0d\u0e09\u0e25\u0e32\u0e14", "Lugn, t\u00e5lmodig, strategisk");
        add("Endgame specialist",
            "Eksperto sa endgame", "Especialista en finales", "Sp\u00e9cialiste des finales", "Endspiel-Spezialist",
            "\u7d42\u76e4\u306e\u30b9\u30da\u30b7\u30e3\u30ea\u30b9\u30c8", "Specialista dei finali", "Especialista em finais", "\u041c\u0430\u0441\u0442\u0435\u0440 \u044d\u043d\u0434\u0448\u043f\u0438\u043b\u044f",
            "\u6b8b\u5c40\u4e13\u5bb6", "\uc5d4\ub4dc\uac8c\uc784 \uc804\ubb38\uac00", "\u062e\u0628\u064a\u0631 \u0627\u0644\u0646\u0647\u0627\u064a\u0627\u062a", "\u0905\u0902\u0924\u093f\u092e \u091a\u0930\u0923 \u0915\u093e \u0935\u093f\u0936\u0947\u0937\u091c\u094d\u091e",
            "Oyun sonu uzman\u0131", "Eindspelspecialist", "Specjalista od ko\u0144c\u00f3wek", "Spesialis akhir permainan",
            "Chuy\u00ean gia t\u00e0n cu\u1ed9c", "\u0e1c\u0e39\u0e49\u0e40\u0e0a\u0e35\u0e48\u0e22\u0e27\u0e0a\u0e32\u0e0d\u0e0a\u0e48\u0e27\u0e07\u0e17\u0e49\u0e32\u0e22\u0e40\u0e01\u0e21", "Slutspelsspecialist");
        add("Lightning-fast moves",
            "Kidlat sa bilis ng galaw", "Jugadas r\u00e1pidas como el rayo", "Des coups fulgurants", "Blitzschnelle Z\u00fcge",
            "\u96fb\u5149\u77f3\u706b\u306e\u6307\u3057\u624b", "Mosse fulminee", "Jogadas r\u00e1pidas como um raio", "\u041c\u043e\u043b\u043d\u0438\u0435\u043d\u043e\u0441\u043d\u044b\u0435 \u0445\u043e\u0434\u044b",
            "\u5feb\u5982\u95ea\u7535\u7684\u8d70\u6cd5", "\ubc88\uac1c\ucc98\ub7fc \ube60\ub978 \uc218", "\u0646\u0642\u0644\u0627\u062a \u0633\u0631\u064a\u0639\u0629 \u0643\u0627\u0644\u0628\u0631\u0642", "\u092c\u093f\u091c\u0932\u0940 \u091c\u0948\u0938\u0940 \u0924\u0947\u091c\u093c \u091a\u093e\u0932\u0947\u0902",
            "\u015eim\u015fek h\u0131z\u0131nda hamleler", "Bliksemsnelle zetten", "B\u0142yskawiczne ruchy", "Langkah secepat kilat",
            "N\u01b0\u1edbc \u0111i nhanh nh\u01b0 ch\u1edbp", "\u0e40\u0e14\u0e34\u0e19\u0e2b\u0e21\u0e32\u0e01\u0e44\u0e27\u0e14\u0e31\u0e48\u0e07\u0e2a\u0e32\u0e22\u0e1f\u0e49\u0e32", "Blixtsnabba drag");
        add("Calculates ten moves ahead",
            "Kumakalkula ng sampung galaw nang una", "Calcula diez jugadas por adelantado", "Calcule dix coups \u00e0 l'avance", "Rechnet zehn Z\u00fcge voraus",
            "\u5341\u624b\u5148\u307e\u3067\u8aad\u3080", "Calcola dieci mosse in anticipo", "Calcula dez jogadas \u00e0 frente", "\u041f\u0440\u043e\u0441\u0447\u0438\u0442\u044b\u0432\u0430\u0435\u0442 \u043d\u0430 \u0434\u0435\u0441\u044f\u0442\u044c \u0445\u043e\u0434\u043e\u0432 \u0432\u043f\u0435\u0440\u0451\u0434",
            "\u80fd\u7b97\u5230\u5341\u6b65\u4e4b\u540e", "\uc5f4 \uc218 \uc55e\uc744 \uacc4\uc0b0", "\u064a\u062d\u0633\u0628 \u0639\u0634\u0631 \u0646\u0642\u0644\u0627\u062a \u0645\u0642\u062f\u0645\u064b\u0627", "\u0926\u0938 \u091a\u093e\u0932\u0947\u0902 \u0906\u0917\u0947 \u0924\u0915 \u0917\u0923\u0928\u093e \u0915\u0930\u0924\u093e \u0939\u0948",
            "On hamle ilerisini hesaplar", "Rekent tien zetten vooruit", "Liczy dziesi\u0119\u0107 ruch\u00f3w naprz\u00f3d", "Menghitung sepuluh langkah ke depan",
            "T\u00ednh tr\u01b0\u1edbc m\u01b0\u1eddi n\u01b0\u1edbc \u0111i", "\u0e04\u0e33\u0e19\u0e27\u0e13\u0e25\u0e48\u0e27\u0e07\u0e2b\u0e19\u0e49\u0e32\u0e2a\u0e34\u0e1a\u0e15\u0e32", "R\u00e4knar tio drag fram\u00e5t");
        add("Plays in silence",
            "Naglalaro nang tahimik", "Juega en silencio", "Joue en silence", "Spielt schweigend",
            "\u7121\u8a00\u3067\u6307\u3059", "Gioca in silenzio", "Joga em sil\u00eancio", "\u0418\u0433\u0440\u0430\u0435\u0442 \u043c\u043e\u043b\u0447\u0430",
            "\u6c89\u9ed8\u5bf9\u5f08", "\ub9d0\uc5c6\uc774 \ub450\ub294", "\u064a\u0644\u0639\u0628 \u0628\u0635\u0645\u062a", "\u091a\u0941\u092a\u091a\u093e\u092a \u0916\u0947\u0932\u0924\u093e \u0939\u0948",
            "Sessizce oynar", "Speelt in stilte", "Gra w milczeniu", "Bermain dalam diam",
            "Ch\u01a1i trong im l\u1eb7ng", "\u0e40\u0e25\u0e48\u0e19\u0e2d\u0e22\u0e48\u0e32\u0e07\u0e40\u0e07\u0e35\u0e22\u0e1a\u0e07\u0e31\u0e19", "Spelar under tystnad");
        add("Move history",
            "Kasaysayan ng galaw", "Historial de jugadas", "Historique des coups", "Zugverlauf",
            "\u68cb\u8b5c", "Cronologia mosse", "Hist\u00f3rico de jogadas", "\u0418\u0441\u0442\u043e\u0440\u0438\u044f \u0445\u043e\u0434\u043e\u0432",
            "\u8d70\u68cb\u8bb0\u5f55", "\uc218 \uae30\ub85d", "\u0633\u062c\u0644 \u0627\u0644\u0646\u0642\u0644\u0627\u062a", "\u091a\u093e\u0932\u094b\u0902 \u0915\u093e \u0907\u0924\u093f\u0939\u093e\u0938",
            "Hamle ge\u00e7mi\u015fi", "Zetgeschiedenis", "Historia ruch\u00f3w", "Riwayat langkah",
            "L\u1ecbch s\u1eed n\u01b0\u1edbc \u0111i", "\u0e1b\u0e23\u0e30\u0e27\u0e31\u0e15\u0e34\u0e01\u0e32\u0e23\u0e40\u0e14\u0e34\u0e19", "Draghistorik");
        add("Menu",
            "Menu", "Men\u00fa", "Menu", "Men\u00fc",
            "\u30e1\u30cb\u30e5\u30fc", "Menu", "Menu", "\u041c\u0435\u043d\u044e",
            "\u83dc\u5355", "\uba54\ub274", "\u0627\u0644\u0642\u0627\u0626\u0645\u0629", "\u092e\u0947\u0928\u0942",
            "Men\u00fc", "Menu", "Menu", "Menu",
            "Menu", "\u0e40\u0e21\u0e19\u0e39", "Meny");
        add("Hint (%s)",
            "Pahiwatig (%s)", "Pista (%s)", "Indice (%s)", "Tipp (%s)",
            "\u30d2\u30f3\u30c8 (%s)", "Suggerimento (%s)", "Dica (%s)", "\u041f\u043e\u0434\u0441\u043a\u0430\u0437\u043a\u0430 (%s)",
            "\u63d0\u793a (%s)", "\ud78c\ud2b8 (%s)", "\u062a\u0644\u0645\u064a\u062d (%s)", "\u0938\u0902\u0915\u0947\u0924 (%s)",
            "\u0130pucu (%s)", "Hint (%s)", "Podpowied\u017a (%s)", "Petunjuk (%s)",
            "G\u1ee3i \u00fd (%s)", "\u0e04\u0e33\u0e43\u0e1a\u0e49 (%s)", "Tips (%s)");
        add("Hint",
            "Pahiwatig", "Pista", "Indice", "Tipp",
            "\u30d2\u30f3\u30c8", "Suggerimento", "Dica", "\u041f\u043e\u0434\u0441\u043a\u0430\u0437\u043a\u0430",
            "\u63d0\u793a", "\ud78c\ud2b8", "\u062a\u0644\u0645\u064a\u062d", "\u0938\u0902\u0915\u0947\u0924",
            "\u0130pucu", "Hint", "Podpowied\u017a", "Petunjuk",
            "G\u1ee3i \u00fd", "\u0e04\u0e33\u0e43\u0e1a\u0e49", "Tips");
        add("Flip board",
            "Baliktarin ang board", "Girar tablero", "Retourner l'\u00e9chiquier", "Brett drehen",
            "\u76e4\u3092\u53cd\u8ee2", "Ruota scacchiera", "Girar tabuleiro", "\u041f\u043e\u0432\u0435\u0440\u043d\u0443\u0442\u044c \u0434\u043e\u0441\u043a\u0443",
            "\u7ffb\u8f6c\u68cb\u76d8", "\ubcf4\ub4dc \ub4a4\uc9d1\uae30", "\u0642\u0644\u0628 \u0627\u0644\u0644\u0648\u062d\u0629", "\u092c\u094b\u0930\u094d\u0921 \u092a\u0932\u091f\u0947\u0902",
            "Tahtay\u0131 \u00e7evir", "Bord draaien", "Obr\u00f3\u0107 szachownic\u0119", "Balik papan",
            "L\u1eadt b\u00e0n c\u1edd", "\u0e1e\u0e25\u0e34\u0e01\u0e01\u0e23\u0e30\u0e14\u0e32\u0e19", "V\u00e4nd br\u00e4det");
        add("Restart",
            "I-restart", "Reiniciar", "Recommencer", "Neustart",
            "\u3084\u308a\u76f4\u3059", "Ricomincia", "Reiniciar", "\u0417\u0430\u043d\u043e\u0432\u043e",
            "\u91cd\u65b0\u5f00\u59cb", "\ub2e4\uc2dc \uc2dc\uc791", "\u0625\u0639\u0627\u062f\u0629 \u0627\u0644\u0628\u062f\u0621", "\u092b\u093f\u0930 \u0938\u0947 \u0936\u0941\u0930\u0942 \u0915\u0930\u0947\u0902",
            "Yeniden ba\u015flat", "Opnieuw beginnen", "Zacznij od nowa", "Mulai ulang",
            "Ch\u01a1i l\u1ea1i", "\u0e40\u0e23\u0e34\u0e48\u0e21\u0e43\u0e2b\u0e21\u0e48", "Starta om");
        add("Tutorial",
            "Tutorial", "Tutorial", "Tutoriel", "Anleitung",
            "\u30c1\u30e5\u30fc\u30c8\u30ea\u30a2\u30eb", "Tutorial", "Tutorial", "\u041e\u0431\u0443\u0447\u0435\u043d\u0438\u0435",
            "\u6559\u7a0b", "\ud29c\ud1a0\ub9ac\uc5bc", "\u0627\u0644\u062f\u0644\u064a\u0644 \u0627\u0644\u062a\u0639\u0644\u064a\u0645\u064a", "\u091f\u094d\u092f\u0942\u091f\u094b\u0930\u093f\u092f\u0932",
            "E\u011fitim", "Handleiding", "Samouczek", "Tutorial",
            "H\u01b0\u1edbng d\u1eabn", "\u0e1a\u0e17\u0e2a\u0e2d\u0e19", "Handledning");
        add("Leave",
            "Umalis", "Salir", "Quitter", "Verlassen",
            "\u9000\u51fa", "Esci", "Sair", "\u0412\u044b\u0439\u0442\u0438",
            "\u79bb\u5f00", "\ub098\uac00\uae30", "\u0645\u063a\u0627\u062f\u0631\u0629", "\u091b\u094b\u0921\u093c\u0947\u0902",
            "Ayr\u0131l", "Verlaten", "Opu\u015b\u0107", "Keluar",
            "R\u1eddi \u0111i", "\u0e2d\u0e2d\u0e01", "L\u00e4mna");
        add("White",
            "Puti", "Blancas", "Blancs", "Wei\u00df",
            "\u767d", "Bianco", "Brancas", "\u0411\u0435\u043b\u044b\u0435",
            "\u767d\u65b9", "\ubc31", "\u0627\u0644\u0623\u0628\u064a\u0636", "\u0938\u092b\u093c\u0947\u0926",
            "Beyaz", "Wit", "Bia\u0142e", "Putih",
            "Tr\u1eafng", "\u0e02\u0e32\u0e27", "Vit");
        add("Black",
            "Itim", "Negras", "Noirs", "Schwarz",
            "\u9ed2", "Nero", "Pretas", "\u0427\u0451\u0440\u043d\u044b\u0435",
            "\u9ed1\u65b9", "\ud751", "\u0627\u0644\u0623\u0633\u0648\u062f", "\u0915\u093e\u0932\u093e",
            "Siyah", "Zwart", "Czarne", "Hitam",
            "\u0110en", "\u0e14\u0e33", "Svart");
        add("%s to move",
            "Susunod: %s", "Juegan %s", "Aux %s de jouer", "%s ist am Zug",
            "%s\u306e\u756a", "Muove il %s", "Vez das %s", "\u0425\u043e\u0434: %s",
            "\u8f6e\u5230%s\u8d70\u68cb", "%s \ucc28\ub840", "\u062f\u0648\u0631 %s", "%s \u0915\u0940 \u092c\u093e\u0930\u0940",
            "S\u0131ra: %s", "%s is aan zet", "Ruch: %s", "Giliran %s",
            "L\u01b0\u1ee3t c\u1ee7a %s", "\u0e15\u0e32\u0e02\u0e2d\u0e07%s", "%s i tur");
        add("to move",
            "susunod", "le toca", "au trait", "am Zug",
            "\u624b\u756a", "al tratto", "a jogar", "\u0445\u043e\u0434\u0438\u0442",
            "\u8be5\u8d70\u68cb", "\ucc28\ub840", "\u062f\u0648\u0631\u0647", "\u092c\u093e\u0930\u0940",
            "s\u0131rada", "aan zet", "na ruchu", "giliran",
            "\u0111\u1ebfn l\u01b0\u1ee3t", "\u0e15\u0e32\u0e40\u0e14\u0e34\u0e19", "i tur");
        add("Check!",
            "Tsek!", "\u00a1Jaque!", "\u00c9chec !", "Schach!",
            "\u738b\u624b\uff01", "Scacco!", "Xeque!", "\u0428\u0430\u0445!",
            "\u5c06\u519b\uff01", "\uccb4\ud06c!", "\u0643\u0634!", "\u0936\u0939!",
            "\u015eah!", "Schaak!", "Szach!", "Skak!",
            "Chi\u1ebfu!", "\u0e23\u0e38\u0e01!", "Schack!");
        add("%s is thinking...",
            "Nag-iisip si %s...", "%s est\u00e1 pensando...", "%s r\u00e9fl\u00e9chit...", "%s denkt nach...",
            "%s\u304c\u8003\u3048\u4e2d...", "%s sta pensando...", "%s est\u00e1 pensando...", "%s \u0434\u0443\u043c\u0430\u0435\u0442...",
            "%s\u6b63\u5728\u601d\u8003...", "%s\uc774(\uac00) \uc0dd\uac01 \uc911...", "%s \u064a\u0641\u0643\u0631...", "%s \u0938\u094b\u091a \u0930\u0939\u093e \u0939\u0948...",
            "%s d\u00fc\u015f\u00fcn\u00fcyor...", "%s denkt na...", "%s my\u015bli...", "%s sedang berpikir...",
            "%s \u0111ang suy ngh\u0129...", "%s \u0e01\u0e33\u0e25\u0e31\u0e07\u0e04\u0e34\u0e14...", "%s funderar...");
        add("Checkmate! %s wins.",
            "Checkmate! Panalo si %s.", "\u00a1Jaque mate! Gana %s.", "\u00c9chec et mat ! %s gagne.", "Schachmatt! %s gewinnt.",
            "\u30c1\u30a7\u30c3\u30af\u30e1\u30a4\u30c8\uff01%s\u306e\u52dd\u3061\u3002", "Scacco matto! Vince %s.", "Xeque-mate! %s vence.", "\u041c\u0430\u0442! \u041f\u043e\u0431\u0435\u0434\u0438\u0442\u0435\u043b\u044c: %s.",
            "\u5c06\u6b7b\uff01%s\u83b7\u80dc\u3002", "\uccb4\ud06c\uba54\uc774\ud2b8! %s \uc2b9\ub9ac.", "\u0643\u0634 \u0645\u0627\u062a! \u0641\u0627\u0632 %s.", "\u0936\u0939 \u0914\u0930 \u092e\u093e\u0924! %s \u091c\u0940\u0924\u093e\u0964",
            "\u015eah mat! %s kazand\u0131.", "Schaakmat! %s wint.", "Szach-mat! Wygrywa %s.", "Skakmat! %s menang.",
            "Chi\u1ebfu h\u1ebft! %s th\u1eafng.", "\u0e23\u0e38\u0e01\u0e06\u0e32\u0e15! %s \u0e0a\u0e19\u0e30", "Schackmatt! %s vinner.");
        add("Stalemate - the game is a draw.",
            "Stalemate - tabla ang laro.", "Rey ahogado: la partida es tablas.", "Pat - la partie est nulle.", "Patt - die Partie endet remis.",
            "\u30b9\u30c6\u30a4\u30eb\u30e1\u30a4\u30c8 - \u5f15\u304d\u5206\u3051\u3067\u3059\u3002", "Stallo - la partita \u00e8 patta.", "Afogamento - o jogo termina empatado.", "\u041f\u0430\u0442 - \u043f\u0430\u0440\u0442\u0438\u044f \u0437\u0430\u043a\u043e\u043d\u0447\u0438\u043b\u0430\u0441\u044c \u0432\u043d\u0438\u0447\u044c\u044e.",
            "\u903c\u548c - \u672c\u5c40\u4e3a\u548c\u68cb\u3002", "\uc2a4\ud14c\uc77c\uba54\uc774\ud2b8 - \ubb34\uc2b9\ubd80\uc785\ub2c8\ub2e4.", "\u062c\u0645\u0648\u062f - \u0627\u0646\u062a\u0647\u062a \u0627\u0644\u0645\u0628\u0627\u0631\u0627\u0629 \u0628\u0627\u0644\u062a\u0639\u0627\u062f\u0644.", "\u092a\u093e\u0924 - \u0916\u0947\u0932 \u0921\u094d\u0930\u0949 \u0930\u0939\u093e\u0964",
            "Pat - oyun berabere.", "Pat - het spel eindigt in remise.", "Pat - partia ko\u0144czy si\u0119 remisem.", "Stalemate - permainan berakhir seri.",
            "H\u00f2a c\u1edd - v\u00e1n \u0111\u1ea5u h\u00f2a.", "\u0e40\u0e2a\u0e21\u0e2d (\u0e2a\u0e40\u0e15\u0e25\u0e40\u0e21\u0e15) - \u0e40\u0e01\u0e21\u0e08\u0e1a\u0e14\u0e49\u0e27\u0e22\u0e01\u0e32\u0e23\u0e40\u0e2a\u0e21\u0e2d", "Patt - partiet slutar oavgjort.");
        add("Draw - not enough material to checkmate.",
            "Tabla - kulang ang piyesa para sa checkmate.", "Tablas: no hay material suficiente para dar jaque mate.", "Nulle - mat\u00e9riel insuffisant pour mater.", "Remis - zu wenig Material f\u00fcr ein Matt.",
            "\u5f15\u304d\u5206\u3051 - \u30c1\u30a7\u30c3\u30af\u30e1\u30a4\u30c8\u306b\u5fc5\u8981\u306a\u99d2\u304c\u8db3\u308a\u307e\u305b\u3093\u3002", "Patta - materiale insufficiente per dare scacco matto.", "Empate - material insuficiente para dar xeque-mate.", "\u041d\u0438\u0447\u044c\u044f - \u043d\u0435\u0434\u043e\u0441\u0442\u0430\u0442\u043e\u0447\u043d\u043e \u043c\u0430\u0442\u0435\u0440\u0438\u0430\u043b\u0430 \u0434\u043b\u044f \u043c\u0430\u0442\u0430.",
            "\u548c\u68cb - \u5b50\u529b\u4e0d\u8db3\uff0c\u65e0\u6cd5\u5c06\u6b7b\u3002", "\ubb34\uc2b9\ubd80 - \uccb4\ud06c\uba54\uc774\ud2b8\uc5d0 \ud544\uc694\ud55c \uae30\ubb3c\uc774 \ubd80\uc871\ud569\ub2c8\ub2e4.", "\u062a\u0639\u0627\u062f\u0644 - \u0644\u0627 \u062a\u0648\u062c\u062f \u0642\u0637\u0639 \u0643\u0627\u0641\u064a\u0629 \u0644\u0625\u0646\u0647\u0627\u0621 \u0627\u0644\u0643\u0634 \u0645\u0627\u062a.", "\u0921\u094d\u0930\u0949 - \u0936\u0939 \u0914\u0930 \u092e\u093e\u0924 \u0915\u0947 \u0932\u093f\u090f \u092a\u0930\u094d\u092f\u093e\u092a\u094d\u0924 \u092e\u094b\u0939\u0930\u0947 \u0928\u0939\u0940\u0902\u0964",
            "Berabere - \u015fah mat i\u00e7in yeterli ta\u015f yok.", "Remise - onvoldoende materiaal voor schaakmat.", "Remis - za ma\u0142o materia\u0142u do mata.", "Seri - material tidak cukup untuk skakmat.",
            "H\u00f2a - kh\u00f4ng \u0111\u1ee7 qu\u00e2n \u0111\u1ec3 chi\u1ebfu h\u1ebft.", "\u0e40\u0e2a\u0e21\u0e2d - \u0e2b\u0e21\u0e32\u0e01\u0e44\u0e21\u0e48\u0e1e\u0e2d\u0e2a\u0e33\u0e2b\u0e23\u0e31\u0e1a\u0e23\u0e38\u0e01\u0e06\u0e32\u0e15", "Oavgjort - otillr\u00e4ckligt material f\u00f6r schackmatt.");
        add("Draw by the fifty-move rule.",
            "Tabla dahil sa fifty-move rule.", "Tablas por la regla de los cincuenta movimientos.", "Nulle par la r\u00e8gle des cinquante coups.", "Remis nach der 50-Z\u00fcge-Regel.",
            "50\u624b\u30eb\u30fc\u30eb\u306b\u3088\u308b\u5f15\u304d\u5206\u3051\u3002", "Patta per la regola delle cinquanta mosse.", "Empate pela regra dos cinquenta lances.", "\u041d\u0438\u0447\u044c\u044f \u043f\u043e \u043f\u0440\u0430\u0432\u0438\u043b\u0443 \u043f\u044f\u0442\u0438\u0434\u0435\u0441\u044f\u0442\u0438 \u0445\u043e\u0434\u043e\u0432.",
            "\u4f9d\u636e\u4e94\u5341\u56de\u5408\u89c4\u5219\u5224\u548c\u3002", "50\uc218 \uaddc\uce59\uc5d0 \uc758\ud55c \ubb34\uc2b9\ubd80.", "\u062a\u0639\u0627\u062f\u0644 \u0628\u0642\u0627\u0639\u062f\u0629 \u0627\u0644\u062e\u0645\u0633\u064a\u0646 \u0646\u0642\u0644\u0629.", "\u092a\u091a\u093e\u0938-\u091a\u093e\u0932 \u0928\u093f\u092f\u092e \u0938\u0947 \u0921\u094d\u0930\u0949\u0964",
            "Elli hamle kural\u0131yla berabere.", "Remise door de vijftigzettenregel.", "Remis na mocy zasady pi\u0119\u0107dziesi\u0119ciu ruch\u00f3w.", "Seri karena aturan lima puluh langkah.",
            "H\u00f2a theo lu\u1eadt n\u0103m m\u01b0\u01a1i n\u01b0\u1edbc.", "\u0e40\u0e2a\u0e21\u0e2d\u0e15\u0e32\u0e21\u0e01\u0e0e\u0e2b\u0e49\u0e32\u0e2a\u0e34\u0e1a\u0e15\u0e32", "Oavgjort enligt femtiodragsregeln.");
        add("Draw by threefold repetition.",
            "Tabla dahil sa tatlong ulit na pag-uulit.", "Tablas por triple repetici\u00f3n.", "Nulle par triple r\u00e9p\u00e9tition.", "Remis durch dreifache Stellungswiederholung.",
            "\u4e09\u56de\u540c\u4e00\u5c40\u9762\u306b\u3088\u308b\u5f15\u304d\u5206\u3051\u3002", "Patta per triplice ripetizione.", "Empate por tripla repeti\u00e7\u00e3o.", "\u041d\u0438\u0447\u044c\u044f \u043f\u043e \u0442\u0440\u043e\u0435\u043a\u0440\u0430\u0442\u043d\u043e\u043c\u0443 \u043f\u043e\u0432\u0442\u043e\u0440\u0435\u043d\u0438\u044e.",
            "\u4e09\u6b21\u91cd\u590d\u5c40\u9762\uff0c\u5224\u548c\u3002", "3\ud68c \ub3d9\ud615 \ubc18\ubcf5\uc73c\ub85c \ubb34\uc2b9\ubd80.", "\u062a\u0639\u0627\u062f\u0644 \u0628\u062a\u0643\u0631\u0627\u0631 \u0627\u0644\u0648\u0636\u0639 \u062b\u0644\u0627\u062b \u0645\u0631\u0627\u062a.", "\u0924\u0940\u0928 \u092c\u093e\u0930 \u0926\u094b\u0939\u0930\u093e\u0935 \u0938\u0947 \u0921\u094d\u0930\u0949\u0964",
            "\u00dc\u00e7l\u00fc tekrarla berabere.", "Remise door driemaal dezelfde stelling.", "Remis przez trzykrotne powt\u00f3rzenie.", "Seri karena pengulangan tiga kali.",
            "H\u00f2a do l\u1eb7p l\u1ea1i ba l\u1ea7n.", "\u0e40\u0e2a\u0e21\u0e2d\u0e08\u0e32\u0e01\u0e01\u0e32\u0e23\u0e0b\u0e49\u0e33\u0e15\u0e33\u0e41\u0e2b\u0e19\u0e48\u0e07\u0e2a\u0e32\u0e21\u0e04\u0e23\u0e31\u0e49\u0e07", "Oavgjort genom trefaldig upprepning.");
        add("Show legal move hints",
            "Ipakita ang mga pahiwatig ng legal na galaw", "Mostrar pistas de jugadas legales", "Afficher les coups l\u00e9gaux", "Legale Z\u00fcge anzeigen",
            "\u5408\u6cd5\u624b\u306e\u30d2\u30f3\u30c8\u3092\u8868\u793a", "Mostra suggerimenti mosse legali", "Mostrar dicas de lances legais", "\u041f\u043e\u043a\u0430\u0437\u044b\u0432\u0430\u0442\u044c \u0434\u043e\u043f\u0443\u0441\u0442\u0438\u043c\u044b\u0435 \u0445\u043e\u0434\u044b",
            "\u663e\u793a\u5408\u6cd5\u8d70\u6cd5\u63d0\u793a", "\uac00\ub2a5\ud55c \uc218 \ud45c\uc2dc", "\u0625\u0638\u0647\u0627\u0631 \u0627\u0644\u0646\u0642\u0644\u0627\u062a \u0627\u0644\u0645\u0633\u0645\u0648\u062d\u0629", "\u0935\u0948\u0927 \u091a\u093e\u0932\u094b\u0902 \u0915\u0947 \u0938\u0902\u0915\u0947\u0924 \u0926\u093f\u0916\u093e\u090f\u0901",
            "Ge\u00e7erli hamleleri g\u00f6ster", "Toegestane zetten tonen", "Pokazuj dozwolone ruchy", "Tampilkan petunjuk langkah legal",
            "Hi\u1ec7n g\u1ee3i \u00fd n\u01b0\u1edbc \u0111i h\u1ee3p l\u1ec7", "\u0e41\u0e2a\u0e14\u0e07\u0e15\u0e32\u0e40\u0e14\u0e34\u0e19\u0e17\u0e35\u0e48\u0e17\u0e33\u0e44\u0e14\u0e49", "Visa lagliga drag");
        add("Show board coordinates",
            "Ipakita ang mga koordinado ng board", "Mostrar coordenadas del tablero", "Afficher les coordonn\u00e9es", "Brettkoordinaten anzeigen",
            "\u5ea7\u6a19\u3092\u8868\u793a", "Mostra coordinate della scacchiera", "Mostrar coordenadas do tabuleiro", "\u041f\u043e\u043a\u0430\u0437\u044b\u0432\u0430\u0442\u044c \u043a\u043e\u043e\u0440\u0434\u0438\u043d\u0430\u0442\u044b \u0434\u043e\u0441\u043a\u0438",
            "\u663e\u793a\u68cb\u76d8\u5750\u6807", "\ubcf4\ub4dc \uc88c\ud45c \ud45c\uc2dc", "\u0625\u0638\u0647\u0627\u0631 \u0625\u062d\u062f\u0627\u062b\u064a\u0627\u062a \u0627\u0644\u0644\u0648\u062d\u0629", "\u092c\u094b\u0930\u094d\u0921 \u0928\u093f\u0930\u094d\u0926\u0947\u0936\u093e\u0902\u0915 \u0926\u093f\u0916\u093e\u090f\u0901",
            "Tahta koordinatlar\u0131n\u0131 g\u00f6ster", "Bordco\u00f6rdinaten tonen", "Pokazuj wsp\u00f3\u0142rz\u0119dne planszy", "Tampilkan koordinat papan",
            "Hi\u1ec7n t\u1ecda \u0111\u1ed9 b\u00e0n c\u1edd", "\u0e41\u0e2a\u0e14\u0e07\u0e1e\u0e34\u0e01\u0e31\u0e14\u0e01\u0e23\u0e30\u0e14\u0e32\u0e19", "Visa br\u00e4dkoordinater");
        add("Highlight last move",
            "I-highlight ang huling galaw", "Resaltar la \u00faltima jugada", "Surligner le dernier coup", "Letzten Zug hervorheben",
            "\u76f4\u524d\u306e\u624b\u3092\u5f37\u8abf\u8868\u793a", "Evidenzia l'ultima mossa", "Destacar o \u00faltimo lance", "\u041f\u043e\u0434\u0441\u0432\u0435\u0447\u0438\u0432\u0430\u0442\u044c \u043f\u043e\u0441\u043b\u0435\u0434\u043d\u0438\u0439 \u0445\u043e\u0434",
            "\u9ad8\u4eae\u4e0a\u4e00\u6b65", "\ub9c8\uc9c0\ub9c9 \uc218 \uac15\uc870", "\u062a\u0645\u064a\u064a\u0632 \u0622\u062e\u0631 \u0646\u0642\u0644\u0629", "\u092a\u093f\u091b\u0932\u0940 \u091a\u093e\u0932 \u0939\u093e\u0907\u0932\u093e\u0907\u091f \u0915\u0930\u0947\u0902",
            "Son hamleyi vurgula", "Laatste zet markeren", "Pod\u015bwietlaj ostatni ruch", "Sorot langkah terakhir",
            "L\u00e0m n\u1ed5i b\u1eadt n\u01b0\u1edbc \u0111i cu\u1ed1i", "\u0e44\u0e2e\u0e44\u0e25\u0e15\u0e4c\u0e15\u0e32\u0e25\u0e48\u0e32\u0e2a\u0e38\u0e14", "Markera senaste draget");
        add("Auto-flip board each turn",
            "Awtomatikong baliktarin ang board bawat turno", "Girar el tablero autom\u00e1ticamente cada turno", "Retourner l'\u00e9chiquier \u00e0 chaque tour", "Brett jeden Zug automatisch drehen",
            "\u6bce\u624b\u756a\u3054\u3068\u306b\u76e4\u3092\u81ea\u52d5\u53cd\u8ee2", "Ruota automaticamente la scacchiera a ogni turno", "Girar o tabuleiro automaticamente a cada turno", "\u0410\u0432\u0442\u043e\u043f\u043e\u0432\u043e\u0440\u043e\u0442 \u0434\u043e\u0441\u043a\u0438 \u043a\u0430\u0436\u0434\u044b\u0439 \u0445\u043e\u0434",
            "\u6bcf\u56de\u5408\u81ea\u52a8\u7ffb\u8f6c\u68cb\u76d8", "\ub9e4 \ud134\ub9c8\ub2e4 \ubcf4\ub4dc \uc790\ub3d9 \ub4a4\uc9d1\uae30", "\u0642\u0644\u0628 \u0627\u0644\u0644\u0648\u062d\u0629 \u062a\u0644\u0642\u0627\u0626\u064a\u064b\u0627 \u0643\u0644 \u062f\u0648\u0631", "\u0939\u0930 \u092c\u093e\u0930\u0940 \u092c\u094b\u0930\u094d\u0921 \u0905\u092a\u0928\u0947-\u0906\u092a \u092a\u0932\u091f\u0947\u0902",
            "Her turda tahtay\u0131 otomatik \u00e7evir", "Bord elke beurt automatisch draaien", "Automatycznie obracaj plansz\u0119 co ruch", "Balik papan otomatis tiap giliran",
            "T\u1ef1 \u0111\u1ed9ng l\u1eadt b\u00e0n c\u1edd m\u1ed7i l\u01b0\u1ee3t", "\u0e1e\u0e25\u0e34\u0e01\u0e01\u0e23\u0e30\u0e14\u0e32\u0e19\u0e2d\u0e31\u0e15\u0e42\u0e19\u0e21\u0e31\u0e15\u0e34\u0e17\u0e38\u0e01\u0e15\u0e32", "V\u00e4nd br\u00e4det automatiskt varje tur");
        add("Sound effects",
            "Mga sound effect", "Efectos de sonido", "Effets sonores", "Soundeffekte",
            "\u52b9\u679c\u97f3", "Effetti sonori", "Efeitos sonoros", "\u0417\u0432\u0443\u043a\u043e\u0432\u044b\u0435 \u044d\u0444\u0444\u0435\u043a\u0442\u044b",
            "\u97f3\u6548", "\ud6a8\uacfc\uc74c", "\u0627\u0644\u0645\u0624\u062b\u0631\u0627\u062a \u0627\u0644\u0635\u0648\u062a\u064a\u0629", "\u0927\u094d\u0935\u0928\u093f \u092a\u094d\u0930\u092d\u093e\u0935",
            "Ses efektleri", "Geluidseffecten", "Efekty d\u017awi\u0119kowe", "Efek suara",
            "Hi\u1ec7u \u1ee9ng \u00e2m thanh", "\u0e40\u0e2d\u0e1f\u0e40\u0e1f\u0e01\u0e15\u0e4c\u0e40\u0e2a\u0e35\u0e22\u0e07", "Ljudeffekter");
        add("Sound volume",
            "Lakas ng tunog", "Volumen del sonido", "Volume sonore", "Lautst\u00e4rke",
            "\u97f3\u91cf", "Volume audio", "Volume do som", "\u0413\u0440\u043e\u043c\u043a\u043e\u0441\u0442\u044c",
            "\u97f3\u91cf", "\uc18c\ub9ac \ud06c\uae30", "\u0645\u0633\u062a\u0648\u0649 \u0627\u0644\u0635\u0648\u062a", "\u0927\u094d\u0935\u0928\u093f \u0915\u0940 \u092e\u093e\u0924\u094d\u0930\u093e",
            "Ses seviyesi", "Geluidsvolume", "G\u0142o\u015bno\u015b\u0107", "Volume suara",
            "\u00c2m l\u01b0\u1ee3ng", "\u0e23\u0e30\u0e14\u0e31\u0e1a\u0e40\u0e2a\u0e35\u0e22\u0e07", "Ljudvolym");
        add("Board colours",
            "Kulay ng board", "Colores del tablero", "Couleurs de l'\u00e9chiquier", "Brettfarben",
            "\u76e4\u306e\u8272", "Colori della scacchiera", "Cores do tabuleiro", "\u0426\u0432\u0435\u0442\u0430 \u0434\u043e\u0441\u043a\u0438",
            "\u68cb\u76d8\u989c\u8272", "\ubcf4\ub4dc \uc0c9\uc0c1", "\u0623\u0644\u0648\u0627\u0646 \u0627\u0644\u0644\u0648\u062d\u0629", "\u092c\u094b\u0930\u094d\u0921 \u0915\u0947 \u0930\u0902\u0917",
            "Tahta renkleri", "Bordkleuren", "Kolory planszy", "Warna papan",
            "M\u00e0u b\u00e0n c\u1edd", "\u0e2a\u0e35\u0e01\u0e23\u0e30\u0e14\u0e32\u0e19", "Br\u00e4df\u00e4rger");
        add("Done",
            "Tapos na", "Listo", "Termin\u00e9", "Fertig",
            "\u5b8c\u4e86", "Fatto", "Conclu\u00eddo", "\u0413\u043e\u0442\u043e\u0432\u043e",
            "\u5b8c\u6210", "\uc644\ub8cc", "\u062a\u0645", "\u0939\u094b \u0917\u092f\u093e",
            "Bitti", "Klaar", "Gotowe", "Selesai",
            "Xong", "\u0e40\u0e2a\u0e23\u0e47\u0e08\u0e2a\u0e34\u0e49\u0e19", "Klar");
        add("Restart this game with the same colours?",
            "I-restart ang larong ito gamit ang parehong kulay?", "\u00bfReiniciar esta partida con los mismos colores?", "Recommencer cette partie avec les m\u00eames couleurs ?", "Dieses Spiel mit denselben Farben neu starten?",
            "\u540c\u3058\u8272\u3067\u3053\u306e\u5bfe\u5c40\u3092\u3084\u308a\u76f4\u3057\u307e\u3059\u304b\uff1f", "Ricominciare questa partita con gli stessi colori?", "Reiniciar este jogo com as mesmas cores?", "\u041d\u0430\u0447\u0430\u0442\u044c \u044d\u0442\u0443 \u043f\u0430\u0440\u0442\u0438\u044e \u0437\u0430\u043d\u043e\u0432\u043e \u0441 \u0442\u0435\u043c\u0438 \u0436\u0435 \u0446\u0432\u0435\u0442\u0430\u043c\u0438?",
            "\u8981\u4ee5\u76f8\u540c\u7684\u989c\u8272\u91cd\u65b0\u5f00\u59cb\u672c\u5c40\u5417\uff1f", "\uac19\uc740 \uc0c9\uc73c\ub85c \uc774 \uac8c\uc784\uc744 \ub2e4\uc2dc \uc2dc\uc791\ud560\uae4c\uc694?", "\u0647\u0644 \u062a\u0631\u064a\u062f \u0625\u0639\u0627\u062f\u0629 \u0647\u0630\u0647 \u0627\u0644\u0644\u0639\u0628\u0629 \u0628\u0646\u0641\u0633 \u0627\u0644\u0623\u0644\u0648\u0627\u0646\u061f", "\u0915\u094d\u092f\u093e \u0907\u0938\u0940 \u0930\u0902\u0917 \u0915\u0947 \u0938\u093e\u0925 \u092f\u0939 \u0916\u0947\u0932 \u092b\u093f\u0930 \u0938\u0947 \u0936\u0941\u0930\u0942 \u0915\u0930\u0947\u0902?",
            "Bu oyun ayn\u0131 renklerle yeniden ba\u015flat\u0131ls\u0131n m\u0131?", "Dit spel opnieuw beginnen met dezelfde kleuren?", "Zacz\u0105\u0107 t\u0119 parti\u0119 od nowa w tych samych kolorach?", "Mulai ulang game ini dengan warna yang sama?",
            "Ch\u01a1i l\u1ea1i v\u00e1n n\u00e0y v\u1edbi c\u00f9ng m\u00e0u qu\u00e2n?", "\u0e40\u0e23\u0e34\u0e48\u0e21\u0e40\u0e01\u0e21\u0e19\u0e35\u0e49\u0e43\u0e2b\u0e21\u0e48\u0e14\u0e49\u0e27\u0e22\u0e2a\u0e35\u0e40\u0e14\u0e34\u0e21\u0e2b\u0e23\u0e37\u0e2d\u0e44\u0e21\u0e48?", "Starta om partiet med samma f\u00e4rger?");
        add("Leave the game? The current game will be lost.",
            "Aalis sa laro? Mawawala ang kasalukuyang laro.", "\u00bfSalir de la partida? Se perder\u00e1 la partida actual.", "Quitter la partie ? La partie en cours sera perdue.", "Spiel verlassen? Die aktuelle Partie geht verloren.",
            "\u5bfe\u5c40\u3092\u9000\u51fa\u3057\u307e\u3059\u304b\uff1f\u73fe\u5728\u306e\u5bfe\u5c40\u306f\u5931\u308f\u308c\u307e\u3059\u3002", "Uscire dalla partita? La partita in corso andr\u00e0 persa.", "Sair do jogo? A partida atual ser\u00e1 perdida.", "\u0412\u044b\u0439\u0442\u0438 \u0438\u0437 \u0438\u0433\u0440\u044b? \u0422\u0435\u043a\u0443\u0449\u0430\u044f \u043f\u0430\u0440\u0442\u0438\u044f \u0431\u0443\u0434\u0435\u0442 \u043f\u043e\u0442\u0435\u0440\u044f\u043d\u0430.",
            "\u8981\u79bb\u5f00\u6e38\u620f\u5417\uff1f\u5f53\u524d\u5bf9\u5c40\u5c06\u4e22\u5931\u3002", "\uac8c\uc784\uc744 \ub098\uac08\uae4c\uc694? \uc9c4\ud589 \uc911\uc778 \uac8c\uc784\uc774 \uc0ac\ub77c\uc9d1\ub2c8\ub2e4.", "\u0647\u0644 \u062a\u0631\u064a\u062f \u0645\u063a\u0627\u062f\u0631\u0629 \u0627\u0644\u0644\u0639\u0628\u0629\u061f \u0633\u062a\u0641\u0642\u062f \u0627\u0644\u0644\u0639\u0628\u0629 \u0627\u0644\u062d\u0627\u0644\u064a\u0629.", "\u0915\u094d\u092f\u093e \u0916\u0947\u0932 \u091b\u094b\u0921\u093c\u0928\u093e \u091a\u093e\u0939\u0924\u0947 \u0939\u0948\u0902? \u092e\u094c\u091c\u0942\u0926\u093e \u0916\u0947\u0932 \u0916\u094b \u091c\u093e\u090f\u0917\u093e\u0964",
            "Oyundan ayr\u0131l\u0131ns\u0131n m\u0131? Mevcut oyun kaybolacak.", "Het spel verlaten? Het huidige spel gaat verloren.", "Opu\u015bci\u0107 gr\u0119? Bie\u017c\u0105ca partia zostanie utracona.", "Keluar dari game? Game saat ini akan hilang.",
            "R\u1eddi v\u00e1n \u0111\u1ea5u? V\u00e1n hi\u1ec7n t\u1ea1i s\u1ebd b\u1ecb m\u1ea5t.", "\u0e2d\u0e2d\u0e01\u0e08\u0e32\u0e01\u0e40\u0e01\u0e21\u0e2b\u0e23\u0e37\u0e2d\u0e44\u0e21\u0e48? \u0e40\u0e01\u0e21\u0e1b\u0e31\u0e08\u0e08\u0e38\u0e1a\u0e31\u0e19\u0e08\u0e30\u0e2b\u0e32\u0e22\u0e44\u0e1b", "L\u00e4mna partiet? Det p\u00e5g\u00e5ende partiet g\u00e5r f\u00f6rlorat.");
        add("Promote your pawn to:",
            "I-promote ang iyong pawn bilang:", "Corona tu pe\u00f3n en:", "Promouvez votre pion en :", "Wandle deinen Bauern um in:",
            "\u30dd\u30fc\u30f3\u306e\u6607\u683c\u5148:", "Promuovi il tuo pedone a:", "Promova seu pe\u00e3o para:", "\u041f\u0440\u0435\u0432\u0440\u0430\u0442\u0438\u0442\u0435 \u043f\u0435\u0448\u043a\u0443 \u0432:",
            "\u5c06\u5175\u5347\u53d8\u4e3a\uff1a", "\ud3f0\uc744 \uc2b9\uae09\ud560 \uae30\ubb3c:", "\u0631\u0642\u0650\u0651 \u0627\u0644\u0628\u064a\u062f\u0642 \u0625\u0644\u0649:", "\u0905\u092a\u0928\u0947 \u092a\u094d\u092f\u093e\u0926\u0947 \u0915\u094b \u092c\u0926\u0932\u0947\u0902:",
            "Piyonunu \u015funa terfi ettir:", "Promoveer je pion naar:", "Promuj swojego piona na:", "Promosikan pion Anda menjadi:",
            "Phong c\u1ea5p t\u1ed1t th\u00e0nh:", "\u0e40\u0e25\u0e37\u0e48\u0e2d\u0e19\u0e02\u0e31\u0e49\u0e19\u0e40\u0e1a\u0e35\u0e49\u0e22\u0e40\u0e1b\u0e47\u0e19:", "Befordra din bonde till:");
        add("Promotion",
            "Promosyon", "Coronaci\u00f3n", "Promotion", "Umwandlung",
            "\u6607\u683c", "Promozione", "Promo\u00e7\u00e3o", "\u041f\u0440\u0435\u0432\u0440\u0430\u0449\u0435\u043d\u0438\u0435",
            "\u5347\u53d8", "\uc2b9\uae09", "\u0627\u0644\u062a\u0631\u0642\u064a\u0629", "\u092a\u0926\u094b\u0928\u094d\u0928\u0924\u093f",
            "Terfi", "Promotie", "Promocja", "Promosi",
            "Phong c\u1ea5p", "\u0e40\u0e25\u0e37\u0e48\u0e2d\u0e19\u0e02\u0e31\u0e49\u0e19", "Befordran");
        add("Queen",
            "Reyna", "Dama", "Dame", "Dame",
            "\u30af\u30a4\u30fc\u30f3", "Donna", "Dama", "\u0424\u0435\u0440\u0437\u044c",
            "\u540e", "\ud038", "\u0627\u0644\u0648\u0632\u064a\u0631", "\u0935\u091c\u093c\u0940\u0930",
            "Vezir", "Dame", "Hetman", "Ratu",
            "H\u1eadu", "\u0e04\u0e27\u0e35\u0e19", "Dam");
        add("Rook",
            "Rook", "Torre", "Tour", "Turm",
            "\u30eb\u30fc\u30af", "Torre", "Torre", "\u041b\u0430\u0434\u044c\u044f",
            "\u8f66", "\ub8e9", "\u0627\u0644\u0642\u0644\u0639\u0629", "\u0939\u093e\u0925\u0940",
            "Kale", "Toren", "Wie\u017ca", "Benteng",
            "Xe", "\u0e40\u0e23\u0e37\u0e2d", "Torn");
        add("Bishop",
            "Bishop", "Alfil", "Fou", "L\u00e4ufer",
            "\u30d3\u30b7\u30e7\u30c3\u30d7", "Alfiere", "Bispo", "\u0421\u043b\u043e\u043d",
            "\u8c61", "\ube44\uc20d", "\u0627\u0644\u0641\u064a\u0644", "\u090a\u0901\u091f",
            "Fil", "Loper", "Goniec", "Gajah",
            "T\u01b0\u1ee3ng", "\u0e1a\u0e34\u0e0a\u0e2d\u0e1b", "L\u00f6pare");
        add("Knight",
            "Knight", "Caballo", "Cavalier", "Springer",
            "\u30ca\u30a4\u30c8", "Cavallo", "Cavalo", "\u041a\u043e\u043d\u044c",
            "\u9a6c", "\ub098\uc774\ud2b8", "\u0627\u0644\u062d\u0635\u0627\u0646", "\u0918\u094b\u0921\u093c\u093e",
            "At", "Paard", "Skoczek", "Kuda",
            "M\u00e3", "\u0e21\u0e49\u0e32", "Springare");
        // ---- Learn, Chess Puzzle, Profile and Leaderboard texts ----
        add("Learn",
            "Matuto", "Aprender", "Apprendre", "Lernen",
            "\u5b66\u3076", "Impara", "Aprender", "\u041e\u0431\u0443\u0447\u0435\u043d\u0438\u0435",
            "\u5b66\u4e60", "\ubc30\uc6b0\uae30", "\u062a\u0639\u0644\u0651\u0645", "\u0938\u0940\u0916\u0947\u0902",
            "\u00d6\u011fren", "Leren", "Nauka", "Belajar",
            "H\u1ecdc", "\u0e40\u0e23\u0e35\u0e22\u0e19\u0e23\u0e39\u0e49", "L\u00e4r dig");
        add("Choose how you want to improve",
            "Piliin kung paano mo gustong gumaling", "Elige c\u00f3mo quieres mejorar", "Choisissez comment progresser", "W\u00e4hle, wie du dich verbessern m\u00f6chtest",
            "\u4e0a\u9054\u306e\u65b9\u6cd5\u3092\u9078\u307c\u3046", "Scegli come vuoi migliorare", "Escolha como quer melhorar", "\u0412\u044b\u0431\u0435\u0440\u0438\u0442\u0435, \u043a\u0430\u043a \u0445\u043e\u0442\u0438\u0442\u0435 \u0441\u043e\u0432\u0435\u0440\u0448\u0435\u043d\u0441\u0442\u0432\u043e\u0432\u0430\u0442\u044c\u0441\u044f",
            "\u9009\u62e9\u4f60\u60f3\u8981\u7684\u63d0\u5347\u65b9\u5f0f", "\uc2e4\ub825\uc744 \ud0a4\uc6b8 \ubc29\ubc95\uc744 \uc120\ud0dd\ud558\uc138\uc694", "\u0627\u062e\u062a\u0631 \u0643\u064a\u0641 \u062a\u0631\u064a\u062f \u0623\u0646 \u062a\u062a\u062d\u0633\u0646", "\u091a\u0941\u0928\u0947\u0902 \u0915\u093f \u0906\u092a \u0915\u0948\u0938\u0947 \u092c\u0947\u0939\u0924\u0930 \u092c\u0928\u0928\u093e \u091a\u093e\u0939\u0924\u0947 \u0939\u0948\u0902",
            "Nas\u0131l geli\u015fmek istedi\u011fini se\u00e7", "Kies hoe je beter wilt worden", "Wybierz, jak chcesz si\u0119 doskonali\u0107", "Pilih cara kamu ingin berkembang",
            "Ch\u1ecdn c\u00e1ch b\u1ea1n mu\u1ed1n ti\u1ebfn b\u1ed9", "\u0e40\u0e25\u0e37\u0e2d\u0e01\u0e27\u0e34\u0e18\u0e35\u0e17\u0e35\u0e48\u0e04\u0e38\u0e13\u0e2d\u0e22\u0e32\u0e01\u0e1e\u0e31\u0e12\u0e19\u0e32", "V\u00e4lj hur du vill bli b\u00e4ttre");
        add("Play a Coach",
            "Maglaro laban sa Coach", "Jugar con un entrenador", "Jouer avec un coach", "Mit Trainer spielen",
            "\u30b3\u30fc\u30c1\u3068\u5bfe\u6226", "Gioca con un coach", "Jogar com um treinador", "\u0418\u0433\u0440\u0430 \u0441 \u0442\u0440\u0435\u043d\u0435\u0440\u043e\u043c",
            "\u4e0e\u6559\u7ec3\u5bf9\u5f08", "\ucf54\uce58\uc640 \ub300\uad6d", "\u0627\u0644\u0639\u0628 \u0645\u0639 \u0645\u062f\u0631\u0651\u0628", "\u0915\u094b\u091a \u0915\u0947 \u0938\u093e\u0925 \u0916\u0947\u0932\u0947\u0902",
            "Ko\u00e7la oyna", "Speel met een coach", "Graj z trenerem", "Main dengan pelatih",
            "Ch\u01a1i v\u1edbi hu\u1ea5n luy\u1ec7n vi\u00ean", "\u0e40\u0e25\u0e48\u0e19\u0e01\u0e31\u0e1a\u0e42\u0e04\u0e49\u0e0a", "Spela mot en coach");
        add("Coach game",
            "Laro kasama ang coach", "Partida con entrenador", "Partie avec coach", "Trainerspiel",
            "\u30b3\u30fc\u30c1\u5bfe\u5c40", "Partita con coach", "Jogo com treinador", "\u041f\u0430\u0440\u0442\u0438\u044f \u0441 \u0442\u0440\u0435\u043d\u0435\u0440\u043e\u043c",
            "\u6559\u7ec3\u5bf9\u5c40", "\ucf54\uce58 \ub300\uad6d", "\u0644\u0639\u0628\u0629 \u0645\u0639 \u0645\u062f\u0631\u0651\u0628", "\u0915\u094b\u091a \u0917\u0947\u092e",
            "Ko\u00e7 oyunu", "Coachspel", "Gra z trenerem", "Game pelatih",
            "V\u00e1n v\u1edbi HLV", "\u0e40\u0e01\u0e21\u0e01\u0e31\u0e1a\u0e42\u0e04\u0e49\u0e0a", "Coachparti");
        add("Learn Chess",
            "Matutong Mag-chess", "Aprender ajedrez", "Apprendre les \u00e9checs", "Schach lernen",
            "\u30c1\u30a7\u30b9\u3092\u5b66\u3076", "Impara gli scacchi", "Aprender xadrez", "\u0423\u0447\u0438\u0442\u044c\u0441\u044f \u0448\u0430\u0445\u043c\u0430\u0442\u0430\u043c",
            "\u5b66\u56fd\u9645\u8c61\u68cb", "\uccb4\uc2a4 \ubc30\uc6b0\uae30", "\u062a\u0639\u0644\u0651\u0645 \u0627\u0644\u0634\u0637\u0631\u0646\u062c", "\u0936\u0924\u0930\u0902\u091c \u0938\u0940\u0916\u0947\u0902",
            "Satran\u00e7 \u00f6\u011fren", "Schaken leren", "Nauka szach\u00f3w", "Belajar catur",
            "H\u1ecdc c\u1edd vua", "\u0e40\u0e23\u0e35\u0e22\u0e19\u0e2b\u0e21\u0e32\u0e01\u0e23\u0e38\u0e01", "L\u00e4r dig schack");
        add("Lessons",
            "Mga Aralin", "Lecciones", "Le\u00e7ons", "Lektionen",
            "\u30ec\u30c3\u30b9\u30f3", "Lezioni", "Li\u00e7\u00f5es", "\u0423\u0440\u043e\u043a\u0438",
            "\u8bfe\u7a0b", "\ub808\uc2a8", "\u0627\u0644\u062f\u0631\u0648\u0633", "\u092a\u093e\u0920",
            "Dersler", "Lessen", "Lekcje", "Pelajaran",
            "B\u00e0i h\u1ecdc", "\u0e1a\u0e17\u0e40\u0e23\u0e35\u0e22\u0e19", "Lektioner");
        add("10 stages",
            "10 yugto", "10 etapas", "10 niveaux", "10 Stufen",
            "10\u30b9\u30c6\u30fc\u30b8", "10 livelli", "10 fases", "10 \u044d\u0442\u0430\u043f\u043e\u0432",
            "10 \u4e2a\u5173\u5361", "10\ub2e8\uacc4", "10 \u0645\u0631\u0627\u062d\u0644", "10 \u091a\u0930\u0923",
            "10 a\u015fama", "10 levels", "10 etap\u00f3w", "10 tahap",
            "10 m\u00e0n", "10 \u0e14\u0e48\u0e32\u0e19", "10 niv\u00e5er");
        add("Choose your coach",
            "Piliin ang iyong coach", "Elige a tu entrenador", "Choisissez votre coach", "W\u00e4hle deinen Trainer",
            "\u30b3\u30fc\u30c1\u3092\u9078\u307c\u3046", "Scegli il tuo coach", "Escolha seu treinador", "\u0412\u044b\u0431\u0435\u0440\u0438\u0442\u0435 \u0442\u0440\u0435\u043d\u0435\u0440\u0430",
            "\u9009\u62e9\u4f60\u7684\u6559\u7ec3", "\ucf54\uce58\ub97c \uc120\ud0dd\ud558\uc138\uc694", "\u0627\u062e\u062a\u0631 \u0645\u062f\u0631\u0651\u0628\u0643", "\u0905\u092a\u0928\u093e \u0915\u094b\u091a \u091a\u0941\u0928\u0947\u0902",
            "Ko\u00e7unu se\u00e7", "Kies je coach", "Wybierz trenera", "Pilih pelatihmu",
            "Ch\u1ecdn hu\u1ea5n luy\u1ec7n vi\u00ean", "\u0e40\u0e25\u0e37\u0e2d\u0e01\u0e42\u0e04\u0e49\u0e0a\u0e02\u0e2d\u0e07\u0e04\u0e38\u0e13", "V\u00e4lj din coach");
        add("Higher levels play stronger moves",
            "Mas malakas ang galaw sa mas mataas na antas", "Los niveles m\u00e1s altos juegan movimientos m\u00e1s fuertes", "Les niveaux \u00e9lev\u00e9s jouent des coups plus forts", "H\u00f6here Stufen spielen st\u00e4rkere Z\u00fcge",
            "\u30ec\u30d9\u30eb\u304c\u9ad8\u3044\u307b\u3069\u5f37\u3044\u624b\u3092\u6307\u3057\u307e\u3059", "I livelli pi\u00f9 alti giocano mosse pi\u00f9 forti", "N\u00edveis mais altos jogam lances mais fortes", "\u0427\u0435\u043c \u0432\u044b\u0448\u0435 \u0443\u0440\u043e\u0432\u0435\u043d\u044c, \u0442\u0435\u043c \u0441\u0438\u043b\u044c\u043d\u0435\u0435 \u0445\u043e\u0434\u044b",
            "\u7b49\u7ea7\u8d8a\u9ad8\uff0c\u8d70\u6cd5\u8d8a\u5f3a", "\ub808\ubca8\uc774 \ub192\uc744\uc218\ub85d \ub354 \uac15\ud55c \uc218\ub97c \ub461\ub2c8\ub2e4", "\u0627\u0644\u0645\u0633\u062a\u0648\u064a\u0627\u062a \u0627\u0644\u0623\u0639\u0644\u0649 \u062a\u0644\u0639\u0628 \u0646\u0642\u0644\u0627\u062a \u0623\u0642\u0648\u0649", "\u0909\u091a\u094d\u091a \u0938\u094d\u0924\u0930 \u092a\u0930 \u091a\u093e\u0932\u0947\u0902 \u0914\u0930 \u092e\u091c\u093c\u092c\u0942\u0924 \u0939\u094b\u0924\u0940 \u0939\u0948\u0902",
            "Y\u00fcksek seviyeler daha g\u00fc\u00e7l\u00fc hamleler yapar", "Hogere niveaus spelen sterkere zetten", "Wy\u017csze poziomy graj\u0105 silniejsze ruchy", "Level lebih tinggi bermain langkah lebih kuat",
            "C\u1ea5p c\u00e0ng cao n\u01b0\u1edbc \u0111i c\u00e0ng m\u1ea1nh", "\u0e23\u0e30\u0e14\u0e31\u0e1a\u0e22\u0e34\u0e48\u0e07\u0e2a\u0e39\u0e07 \u0e22\u0e34\u0e48\u0e07\u0e40\u0e14\u0e34\u0e19\u0e2b\u0e21\u0e32\u0e01\u0e40\u0e01\u0e48\u0e07\u0e02\u0e36\u0e49\u0e19", "H\u00f6gre niv\u00e5er spelar starkare drag");
        add("Level",
            "Antas", "Nivel", "Niveau", "Stufe",
            "\u30ec\u30d9\u30eb", "Livello", "N\u00edvel", "\u0423\u0440\u043e\u0432\u0435\u043d\u044c",
            "\u7b49\u7ea7", "\ub808\ubca8", "\u0627\u0644\u0645\u0633\u062a\u0648\u0649", "\u0938\u094d\u0924\u0930",
            "Seviye", "Niveau", "Poziom", "Level",
            "C\u1ea5p \u0111\u1ed9", "\u0e23\u0e30\u0e14\u0e31\u0e1a", "Niv\u00e5");
        add("Casual",
            "Kaswal", "Casual", "D\u00e9contract\u00e9", "Entspannt",
            "\u30ab\u30b8\u30e5\u30a2\u30eb", "Rilassato", "Casual", "\u041b\u0451\u0433\u043a\u0438\u0439",
            "\u4f11\u95f2", "\uce90\uc8fc\uc5bc", "\u0639\u0627\u062f\u064a", "\u0906\u0930\u093e\u092e\u0926\u093e\u092f\u0915",
            "Rahat", "Ontspannen", "Swobodny", "Santai",
            "Tho\u1ea3i m\u00e1i", "\u0e2a\u0e1a\u0e32\u0e22\u0e46", "Avslappnad");
        add("Balanced",
            "Balanse", "Equilibrado", "\u00c9quilibr\u00e9", "Ausgewogen",
            "\u30d0\u30e9\u30f3\u30b9", "Equilibrato", "Equilibrado", "\u0421\u0431\u0430\u043b\u0430\u043d\u0441\u0438\u0440\u043e\u0432\u0430\u043d\u043d\u044b\u0439",
            "\u5747\u8861", "\uade0\ud615", "\u0645\u062a\u0648\u0627\u0632\u0646", "\u0938\u0902\u0924\u0941\u0932\u093f\u0924",
            "Dengeli", "Gebalanceerd", "Wywa\u017cony", "Seimbang",
            "C\u00e2n b\u1eb1ng", "\u0e2a\u0e21\u0e14\u0e38\u0e25", "Balanserad");
        add("Challenging",
            "Mapanghamon", "Desafiante", "Exigeant", "Herausfordernd",
            "\u30c1\u30e3\u30ec\u30f3\u30b8", "Impegnativo", "Desafiador", "\u0421\u043b\u043e\u0436\u043d\u044b\u0439",
            "\u6311\u6218", "\ub3c4\uc804\uc801", "\u062a\u062d\u062f\u064d\u0651", "\u091a\u0941\u0928\u094c\u0924\u0940\u092a\u0942\u0930\u094d\u0923",
            "Zorlay\u0131c\u0131", "Uitdagend", "Wymagaj\u0105cy", "Menantang",
            "Th\u1eed th\u00e1ch", "\u0e17\u0e49\u0e32\u0e17\u0e32\u0e22", "Utmanande");
        add("Master",
            "Master", "Maestro", "Ma\u00eetre", "Meister",
            "\u30de\u30b9\u30bf\u30fc", "Maestro", "Mestre", "\u041c\u0430\u0441\u0442\u0435\u0440",
            "\u5927\u5e08", "\ub9c8\uc2a4\ud130", "\u0623\u0633\u062a\u0627\u0630", "\u092e\u093e\u0938\u094d\u091f\u0930",
            "Usta", "Meester", "Mistrz", "Master",
            "Cao th\u1ee7", "\u0e21\u0e32\u0e2a\u0e40\u0e15\u0e2d\u0e23\u0e4c", "M\u00e4stare");
        add("Wise Chess Master",
            "Matalinong Chess Master", "Sabio Maestro de Ajedrez", "Sage Ma\u00eetre d'\u00e9checs", "Weiser Schachmeister",
            "\u8ce2\u3044\u30c1\u30a7\u30b9\u30de\u30b9\u30bf\u30fc", "Saggio Maestro di Scacchi", "S\u00e1bio Mestre de Xadrez", "\u041c\u0443\u0434\u0440\u044b\u0439 \u0448\u0430\u0445\u043c\u0430\u0442\u043d\u044b\u0439 \u043c\u0430\u0441\u0442\u0435\u0440",
            "\u667a\u6167\u68cb\u5723", "\ud604\uba85\ud55c \uccb4\uc2a4 \ub9c8\uc2a4\ud130", "\u0623\u0633\u062a\u0627\u0630 \u0627\u0644\u0634\u0637\u0631\u0646\u062c \u0627\u0644\u062d\u0643\u064a\u0645", "\u092c\u0941\u0926\u094d\u0927\u093f\u092e\u093e\u0928 \u0936\u0924\u0930\u0902\u091c \u092e\u093e\u0938\u094d\u091f\u0930",
            "Bilge Satran\u00e7 Ustas\u0131", "Wijze Schaakmeester", "M\u0105dry Mistrz Szachowy", "Master Catur yang Bijak",
            "Ki\u1ec7n t\u01b0\u1edbng c\u1edd vua th\u00f4ng th\u00e1i", "\u0e1b\u0e23\u0e21\u0e32\u0e08\u0e32\u0e23\u0e22\u0e4c\u0e2b\u0e21\u0e32\u0e01\u0e23\u0e38\u0e01\u0e1c\u0e39\u0e49\u0e0a\u0e32\u0e0d\u0e09\u0e25\u0e32\u0e14", "Vis schackm\u00e4stare");
        add("An easier game so you can focus on learning.",
            "Mas madaling laro para makapokus ka sa pag-aaral.", "Una partida m\u00e1s f\u00e1cil para que te centres en aprender.", "Une partie plus facile pour vous concentrer sur l'apprentissage.", "Ein leichteres Spiel, damit du dich aufs Lernen konzentrieren kannst.",
            "\u5b66\u7fd2\u306b\u96c6\u4e2d\u3067\u304d\u308b\u3001\u3084\u3055\u3057\u3044\u5bfe\u5c40\u3067\u3059\u3002", "Una partita pi\u00f9 facile per concentrarti sull'apprendimento.", "Um jogo mais f\u00e1cil para voc\u00ea se concentrar em aprender.", "\u0418\u0433\u0440\u0430 \u043f\u043e\u043f\u0440\u043e\u0449\u0435, \u0447\u0442\u043e\u0431\u044b \u0432\u044b \u043c\u043e\u0433\u043b\u0438 \u0441\u043e\u0441\u0440\u0435\u0434\u043e\u0442\u043e\u0447\u0438\u0442\u044c\u0441\u044f \u043d\u0430 \u043e\u0431\u0443\u0447\u0435\u043d\u0438\u0438.",
            "\u66f4\u8f7b\u677e\u7684\u5bf9\u5c40\uff0c\u8ba9\u4f60\u4e13\u6ce8\u4e8e\u5b66\u4e60\u3002", "\ubc30\uc6c0\uc5d0 \uc9d1\uc911\ud560 \uc218 \uc788\ub294 \uc26c\uc6b4 \ub300\uad6d\uc785\ub2c8\ub2e4.", "\u0644\u0639\u0628\u0629 \u0623\u0633\u0647\u0644 \u0644\u062a\u0631\u0643\u0651\u0632 \u0639\u0644\u0649 \u0627\u0644\u062a\u0639\u0644\u0651\u0645.", "\u0906\u0938\u093e\u0928 \u0916\u0947\u0932, \u0924\u093e\u0915\u093f \u0906\u092a \u0938\u0940\u0916\u0928\u0947 \u092a\u0930 \u0927\u094d\u092f\u093e\u0928 \u0926\u0947 \u0938\u0915\u0947\u0902\u0964",
            "\u00d6\u011frenmeye odaklanabilmeniz i\u00e7in daha kolay bir oyun.", "Een makkelijker spel, zodat je je op leren kunt richten.", "\u0141atwiejsza gra, by\u015b m\u00f3g\u0142 skupi\u0107 si\u0119 na nauce.", "Permainan yang lebih mudah agar kamu fokus belajar.",
            "V\u00e1n d\u1ec5 h\u01a1n \u0111\u1ec3 b\u1ea1n t\u1eadp trung h\u1ecdc.", "\u0e40\u0e01\u0e21\u0e17\u0e35\u0e48\u0e07\u0e48\u0e32\u0e22\u0e02\u0e36\u0e49\u0e19 \u0e40\u0e1e\u0e37\u0e48\u0e2d\u0e43\u0e2b\u0e49\u0e04\u0e38\u0e13\u0e42\u0e1f\u0e01\u0e31\u0e2a\u0e01\u0e31\u0e1a\u0e01\u0e32\u0e23\u0e40\u0e23\u0e35\u0e22\u0e19\u0e23\u0e39\u0e49", "Ett enklare parti s\u00e5 att du kan fokusera p\u00e5 att l\u00e4ra dig.");
        add("An even match to play while you learn.",
            "Pantay na laban habang natututo ka.", "Una partida equilibrada para jugar mientras aprendes.", "Une partie \u00e9quilibr\u00e9e pour jouer tout en apprenant.", "Ein ausgeglichenes Spiel, w\u00e4hrend du lernst.",
            "\u5b66\u3073\u306a\u304c\u3089\u697d\u3057\u3081\u308b\u3001\u4e92\u89d2\u306e\u5bfe\u5c40\u3067\u3059\u3002", "Una partita alla pari per giocare mentre impari.", "Um jogo equilibrado para jogar enquanto aprende.", "\u0420\u0430\u0432\u043d\u0430\u044f \u0438\u0433\u0440\u0430, \u043f\u043e\u043a\u0430 \u0432\u044b \u0443\u0447\u0438\u0442\u0435\u0441\u044c.",
            "\u52bf\u5747\u529b\u654c\u7684\u5bf9\u5c40\uff0c\u8fb9\u73a9\u8fb9\u5b66\u3002", "\ubc30\uc6b0\uba74\uc11c \uc990\uae30\ub294 \ud33d\ud33d\ud55c \ub300\uad6d\uc785\ub2c8\ub2e4.", "\u0645\u0628\u0627\u0631\u0627\u0629 \u0645\u062a\u0643\u0627\u0641\u0626\u0629 \u062a\u0644\u0639\u0628\u0647\u0627 \u0623\u062b\u0646\u0627\u0621 \u0627\u0644\u062a\u0639\u0644\u0651\u0645.", "\u0938\u0940\u0916\u0924\u0947 \u0939\u0941\u090f \u0916\u0947\u0932\u0928\u0947 \u0915\u0947 \u0932\u093f\u090f \u092c\u0930\u093e\u092c\u0930\u0940 \u0915\u093e \u092e\u0941\u0915\u093c\u093e\u092c\u0932\u093e\u0964",
            "\u00d6\u011frenirken oynamak i\u00e7in dengeli bir ma\u00e7.", "Een gelijkwaardig spel om te spelen terwijl je leert.", "Wyr\u00f3wnana gra podczas nauki.", "Pertandingan seimbang untuk dimainkan sambil belajar.",
            "V\u00e1n c\u00e2n s\u1ee9c \u0111\u1ec3 ch\u01a1i trong l\u00fac h\u1ecdc.", "\u0e40\u0e01\u0e21\u0e17\u0e35\u0e48\u0e2a\u0e39\u0e2a\u0e35 \u0e40\u0e25\u0e48\u0e19\u0e44\u0e1b\u0e40\u0e23\u0e35\u0e22\u0e19\u0e23\u0e39\u0e49\u0e44\u0e1b", "Ett j\u00e4mnt parti att spela medan du l\u00e4r dig.");
        add("A hard game that pushes you to compete and learn.",
            "Mahirap na laro na hahamon sa iyong makipagsabayan at matuto.", "Una partida dif\u00edcil que te impulsa a competir y aprender.", "Une partie difficile qui vous pousse \u00e0 vous battre et \u00e0 apprendre.", "Ein schweres Spiel, das dich zum K\u00e4mpfen und Lernen antreibt.",
            "\u7af6\u3044\u5408\u3044\u306a\u304c\u3089\u5b66\u3079\u308b\u3001\u624b\u3054\u308f\u3044\u5bfe\u5c40\u3067\u3059\u3002", "Una partita dura che ti spinge a competere e imparare.", "Um jogo dif\u00edcil que te impulsiona a competir e aprender.", "\u0422\u0440\u0443\u0434\u043d\u0430\u044f \u0438\u0433\u0440\u0430, \u043a\u043e\u0442\u043e\u0440\u0430\u044f \u0437\u0430\u0441\u0442\u0430\u0432\u043b\u044f\u0435\u0442 \u0431\u043e\u0440\u043e\u0442\u044c\u0441\u044f \u0438 \u0443\u0447\u0438\u0442\u044c\u0441\u044f.",
            "\u6709\u96be\u5ea6\u7684\u5bf9\u5c40\uff0c\u4fc3\u4f7f\u4f60\u7ade\u4e89\u5e76\u5b66\u4e60\u3002", "\uacbd\uc7c1\ud558\uba70 \ubc30\uc6b0\ub3c4\ub85d \uc774\ub044\ub294 \uc5b4\ub824\uc6b4 \ub300\uad6d\uc785\ub2c8\ub2e4.", "\u0644\u0639\u0628\u0629 \u0635\u0639\u0628\u0629 \u062a\u062f\u0641\u0639\u0643 \u0625\u0644\u0649 \u0627\u0644\u0645\u0646\u0627\u0641\u0633\u0629 \u0648\u0627\u0644\u062a\u0639\u0644\u0651\u0645.", "\u0915\u0920\u093f\u0928 \u0916\u0947\u0932 \u091c\u094b \u0906\u092a\u0915\u094b \u092e\u0941\u0915\u093c\u093e\u092c\u0932\u093e \u0915\u0930\u0928\u0947 \u0914\u0930 \u0938\u0940\u0916\u0928\u0947 \u0915\u0947 \u0932\u093f\u090f \u092a\u094d\u0930\u0947\u0930\u093f\u0924 \u0915\u0930\u0924\u093e \u0939\u0948\u0964",
            "Sizi yar\u0131\u015fmaya ve \u00f6\u011frenmeye iten zor bir oyun.", "Een pittig spel dat je uitdaagt te strijden en te leren.", "Trudna gra, kt\u00f3ra zmusza do rywalizacji i nauki.", "Permainan sulit yang mendorongmu bersaing dan belajar.",
            "V\u00e1n kh\u00f3 th\u00fac \u0111\u1ea9y b\u1ea1n thi \u0111\u1ea5u v\u00e0 h\u1ecdc h\u1ecfi.", "\u0e40\u0e01\u0e21\u0e22\u0e32\u0e01\u0e17\u0e35\u0e48\u0e1c\u0e25\u0e31\u0e01\u0e14\u0e31\u0e19\u0e43\u0e2b\u0e49\u0e04\u0e38\u0e13\u0e41\u0e02\u0e48\u0e07\u0e02\u0e31\u0e19\u0e41\u0e25\u0e30\u0e40\u0e23\u0e35\u0e22\u0e19\u0e23\u0e39\u0e49", "Ett sv\u00e5rt parti som f\u00e5r dig att t\u00e4vla och l\u00e4ra dig.");
        add("The full strength of the Wise Chess Master.",
            "Ang buong lakas ng Matalinong Chess Master.", "La fuerza total del Sabio Maestro de Ajedrez.", "Toute la force du Sage Ma\u00eetre d'\u00e9checs.", "Die volle St\u00e4rke des Weisen Schachmeisters.",
            "\u8ce2\u3044\u30c1\u30a7\u30b9\u30de\u30b9\u30bf\u30fc\u306e\u5168\u529b\u3067\u3059\u3002", "La piena forza del Saggio Maestro di Scacchi.", "A for\u00e7a total do S\u00e1bio Mestre de Xadrez.", "\u041f\u043e\u043b\u043d\u0430\u044f \u0441\u0438\u043b\u0430 \u041c\u0443\u0434\u0440\u043e\u0433\u043e \u0448\u0430\u0445\u043c\u0430\u0442\u043d\u043e\u0433\u043e \u043c\u0430\u0441\u0442\u0435\u0440\u0430.",
            "\u667a\u6167\u68cb\u5723\u7684\u5168\u90e8\u5b9e\u529b\u3002", "\ud604\uba85\ud55c \uccb4\uc2a4 \ub9c8\uc2a4\ud130\uc758 \uc804\ub825\uc785\ub2c8\ub2e4.", "\u0627\u0644\u0642\u0648\u0629 \u0627\u0644\u0643\u0627\u0645\u0644\u0629 \u0644\u0623\u0633\u062a\u0627\u0630 \u0627\u0644\u0634\u0637\u0631\u0646\u062c \u0627\u0644\u062d\u0643\u064a\u0645.", "\u092c\u0941\u0926\u094d\u0927\u093f\u092e\u093e\u0928 \u0936\u0924\u0930\u0902\u091c \u092e\u093e\u0938\u094d\u091f\u0930 \u0915\u0940 \u092a\u0942\u0930\u0940 \u0924\u093e\u0915\u093c\u0924\u0964",
            "Bilge Satran\u00e7 Ustas\u0131'n\u0131n tam g\u00fcc\u00fc.", "De volle kracht van de Wijze Schaakmeester.", "Pe\u0142na si\u0142a M\u0105drego Mistrza Szachowego.", "Kekuatan penuh Master Catur yang Bijak.",
            "To\u00e0n b\u1ed9 s\u1ee9c m\u1ea1nh c\u1ee7a Ki\u1ec7n t\u01b0\u1edbng c\u1edd vua th\u00f4ng th\u00e1i.", "\u0e1e\u0e25\u0e31\u0e07\u0e40\u0e15\u0e47\u0e21\u0e17\u0e35\u0e48\u0e02\u0e2d\u0e07\u0e1b\u0e23\u0e21\u0e32\u0e08\u0e32\u0e23\u0e22\u0e4c\u0e2b\u0e21\u0e32\u0e01\u0e23\u0e38\u0e01\u0e1c\u0e39\u0e49\u0e0a\u0e32\u0e0d\u0e09\u0e25\u0e32\u0e14", "Den visa schackm\u00e4starens fulla styrka.");
        add("Solve each stage to unlock the next",
            "Lutasin ang bawat yugto para mabuksan ang susunod", "Resuelve cada etapa para desbloquear la siguiente", "R\u00e9solvez chaque niveau pour d\u00e9bloquer le suivant", "L\u00f6se jede Stufe, um die n\u00e4chste freizuschalten",
            "\u5404\u30b9\u30c6\u30fc\u30b8\u3092\u30af\u30ea\u30a2\u3057\u3066\u6b21\u3092\u89e3\u653e\u3057\u3088\u3046", "Risolvi ogni livello per sbloccare il successivo", "Resolva cada fase para desbloquear a pr\u00f3xima", "\u0420\u0435\u0448\u0438\u0442\u0435 \u043a\u0430\u0436\u0434\u044b\u0439 \u044d\u0442\u0430\u043f, \u0447\u0442\u043e\u0431\u044b \u043e\u0442\u043a\u0440\u044b\u0442\u044c \u0441\u043b\u0435\u0434\u0443\u044e\u0449\u0438\u0439",
            "\u5b8c\u6210\u6bcf\u4e2a\u5173\u5361\u4ee5\u89e3\u9501\u4e0b\u4e00\u5173", "\uac01 \ub2e8\uacc4\ub97c \ud480\uc5b4 \ub2e4\uc74c \ub2e8\uacc4\ub97c \uc5ec\uc138\uc694", "\u0623\u0646\u0647\u0650 \u0643\u0644 \u0645\u0631\u062d\u0644\u0629 \u0644\u0641\u062a\u062d \u0627\u0644\u062a\u0627\u0644\u064a\u0629", "\u0905\u0917\u0932\u093e \u091a\u0930\u0923 \u0916\u094b\u0932\u0928\u0947 \u0915\u0947 \u0932\u093f\u090f \u0939\u0930 \u091a\u0930\u0923 \u0939\u0932 \u0915\u0930\u0947\u0902",
            "Bir sonrakinin kilidini a\u00e7mak i\u00e7in her a\u015famay\u0131 \u00e7\u00f6z", "Los elk level op om het volgende te ontgrendelen", "Rozwi\u0105\u017c ka\u017cdy etap, aby odblokowa\u0107 nast\u0119pny", "Selesaikan setiap tahap untuk membuka berikutnya",
            "Gi\u1ea3i t\u1eebng m\u00e0n \u0111\u1ec3 m\u1edf m\u00e0n ti\u1ebfp theo", "\u0e1c\u0e48\u0e32\u0e19\u0e41\u0e15\u0e48\u0e25\u0e30\u0e14\u0e48\u0e32\u0e19\u0e40\u0e1e\u0e37\u0e48\u0e2d\u0e1b\u0e25\u0e14\u0e25\u0e47\u0e2d\u0e01\u0e14\u0e48\u0e32\u0e19\u0e16\u0e31\u0e14\u0e44\u0e1b", "L\u00f6s varje niv\u00e5 f\u00f6r att l\u00e5sa upp n\u00e4sta");
        add("Completed",
            "Natapos", "Completado", "Termin\u00e9", "Abgeschlossen",
            "\u30af\u30ea\u30a2\u6e08\u307f", "Completato", "Conclu\u00eddo", "\u041f\u0440\u043e\u0439\u0434\u0435\u043d\u043e",
            "\u5df2\u5b8c\u6210", "\uc644\ub8cc", "\u0645\u0643\u062a\u0645\u0644", "\u092a\u0942\u0930\u094d\u0923",
            "Tamamlanan", "Voltooid", "Uko\u0144czone", "Selesai",
            "Ho\u00e0n th\u00e0nh", "\u0e40\u0e2a\u0e23\u0e47\u0e08\u0e2a\u0e34\u0e49\u0e19", "Avklarat");
        add("Reset progress",
            "I-reset ang progreso", "Reiniciar progreso", "R\u00e9initialiser la progression", "Fortschritt zur\u00fccksetzen",
            "\u9032\u884c\u72b6\u6cc1\u3092\u30ea\u30bb\u30c3\u30c8", "Azzera i progressi", "Redefinir progresso", "\u0421\u0431\u0440\u043e\u0441\u0438\u0442\u044c \u043f\u0440\u043e\u0433\u0440\u0435\u0441\u0441",
            "\u91cd\u7f6e\u8fdb\u5ea6", "\uc9c4\ud589 \ucd08\uae30\ud654", "\u0625\u0639\u0627\u062f\u0629 \u062a\u0639\u064a\u064a\u0646 \u0627\u0644\u062a\u0642\u062f\u0651\u0645", "\u092a\u094d\u0930\u0917\u0924\u093f \u0930\u0940\u0938\u0947\u091f \u0915\u0930\u0947\u0902",
            "\u0130lerlemeyi s\u0131f\u0131rla", "Voortgang resetten", "Zresetuj post\u0119p", "Reset kemajuan",
            "\u0110\u1eb7t l\u1ea1i ti\u1ebfn tr\u00ecnh", "\u0e23\u0e35\u0e40\u0e0b\u0e47\u0e15\u0e04\u0e27\u0e32\u0e21\u0e04\u0e37\u0e1a\u0e2b\u0e19\u0e49\u0e32", "\u00c5terst\u00e4ll framsteg");
        add("Reset all puzzle progress?",
            "I-reset ang lahat ng progreso sa puzzle?", "\u00bfReiniciar todo el progreso de los puzles?", "R\u00e9initialiser toute la progression des probl\u00e8mes ?", "Den gesamten R\u00e4tselfortschritt zur\u00fccksetzen?",
            "\u3059\u3079\u3066\u306e\u30d1\u30ba\u30eb\u306e\u9032\u884c\u72b6\u6cc1\u3092\u30ea\u30bb\u30c3\u30c8\u3057\u307e\u3059\u304b\uff1f", "Azzerare tutti i progressi dei puzzle?", "Redefinir todo o progresso dos quebra-cabe\u00e7as?", "\u0421\u0431\u0440\u043e\u0441\u0438\u0442\u044c \u0432\u0435\u0441\u044c \u043f\u0440\u043e\u0433\u0440\u0435\u0441\u0441 \u043f\u043e \u0437\u0430\u0434\u0430\u0447\u0430\u043c?",
            "\u8981\u91cd\u7f6e\u6240\u6709\u8c1c\u9898\u8fdb\u5ea6\u5417\uff1f", "\ubaa8\ub4e0 \ud37c\uc990 \uc9c4\ud589 \uc0c1\ud669\uc744 \ucd08\uae30\ud654\ud560\uae4c\uc694?", "\u0647\u0644 \u062a\u0631\u064a\u062f \u0625\u0639\u0627\u062f\u0629 \u062a\u0639\u064a\u064a\u0646 \u0643\u0644 \u062a\u0642\u062f\u0651\u0645 \u0627\u0644\u0623\u0644\u063a\u0627\u0632\u061f", "\u0938\u092d\u0940 \u092a\u0939\u0947\u0932\u0940 \u092a\u094d\u0930\u0917\u0924\u093f \u0930\u0940\u0938\u0947\u091f \u0915\u0930\u0947\u0902?",
            "T\u00fcm bulmaca ilerlemesi s\u0131f\u0131rlans\u0131n m\u0131?", "Alle puzzelvoortgang resetten?", "Zresetowa\u0107 ca\u0142y post\u0119p w zagadkach?", "Reset semua kemajuan teka-teki?",
            "\u0110\u1eb7t l\u1ea1i to\u00e0n b\u1ed9 ti\u1ebfn tr\u00ecnh c\u00e2u \u0111\u1ed1?", "\u0e23\u0e35\u0e40\u0e0b\u0e47\u0e15\u0e04\u0e27\u0e32\u0e21\u0e04\u0e37\u0e1a\u0e2b\u0e19\u0e49\u0e32\u0e1b\u0e23\u0e34\u0e28\u0e19\u0e32\u0e17\u0e31\u0e49\u0e07\u0e2b\u0e21\u0e14\u0e2b\u0e23\u0e37\u0e2d\u0e44\u0e21\u0e48", "\u00c5terst\u00e4lla alla framsteg i pussel?");
        add("Stage",
            "Yugto", "Etapa", "Niveau", "Stufe",
            "\u30b9\u30c6\u30fc\u30b8", "Livello", "Fase", "\u042d\u0442\u0430\u043f",
            "\u5173\u5361", "\ub2e8\uacc4", "\u0627\u0644\u0645\u0631\u062d\u0644\u0629", "\u091a\u0930\u0923",
            "A\u015fama", "Level", "Etap", "Tahap",
            "M\u00e0n", "\u0e14\u0e48\u0e32\u0e19", "Niv\u00e5");
        add("Goal",
            "Layunin", "Objetivo", "Objectif", "Ziel",
            "\u76ee\u6a19", "Obiettivo", "Objetivo", "\u0426\u0435\u043b\u044c",
            "\u76ee\u6807", "\ubaa9\ud45c", "\u0627\u0644\u0647\u062f\u0641", "\u0932\u0915\u094d\u0937\u094d\u092f",
            "Hedef", "Doel", "Cel", "Tujuan",
            "M\u1ee5c ti\u00eau", "\u0e40\u0e1b\u0e49\u0e32\u0e2b\u0e21\u0e32\u0e22", "M\u00e5l");
        add("Start",
            "Simulan", "Empezar", "Commencer", "Start",
            "\u30b9\u30bf\u30fc\u30c8", "Inizia", "Iniciar", "\u041d\u0430\u0447\u0430\u0442\u044c",
            "\u5f00\u59cb", "\uc2dc\uc791", "\u0627\u0628\u062f\u0623", "\u0936\u0941\u0930\u0942 \u0915\u0930\u0947\u0902",
            "Ba\u015fla", "Start", "Start", "Mulai",
            "B\u1eaft \u0111\u1ea7u", "\u0e40\u0e23\u0e34\u0e48\u0e21", "Starta");
        add("Locked",
            "Naka-lock", "Bloqueado", "Verrouill\u00e9", "Gesperrt",
            "\u30ed\u30c3\u30af\u4e2d", "Bloccato", "Bloqueado", "\u0417\u0430\u043a\u0440\u044b\u0442\u043e",
            "\u672a\u89e3\u9501", "\uc7a0\uae40", "\u0645\u0642\u0641\u0644", "\u0932\u0949\u0915",
            "Kilitli", "Vergrendeld", "Zablokowane", "Terkunci",
            "\u0110\u00e3 kh\u00f3a", "\u0e25\u0e47\u0e2d\u0e01\u0e2d\u0e22\u0e39\u0e48", "L\u00e5st");
        add("Tap to start",
            "I-tap para magsimula", "Toca para empezar", "Touchez pour commencer", "Zum Starten tippen",
            "\u30bf\u30c3\u30d7\u3057\u3066\u958b\u59cb", "Tocca per iniziare", "Toque para iniciar", "\u041d\u0430\u0436\u043c\u0438\u0442\u0435, \u0447\u0442\u043e\u0431\u044b \u043d\u0430\u0447\u0430\u0442\u044c",
            "\u70b9\u51fb\u5f00\u59cb", "\ud0ed\ud558\uc5ec \uc2dc\uc791", "\u0627\u0644\u0645\u0633 \u0644\u0644\u0628\u062f\u0621", "\u0936\u0941\u0930\u0942 \u0915\u0930\u0928\u0947 \u0915\u0947 \u0932\u093f\u090f \u091f\u0948\u092a \u0915\u0930\u0947\u0902",
            "Ba\u015flamak i\u00e7in dokun", "Tik om te starten", "Dotknij, aby zacz\u0105\u0107", "Ketuk untuk mulai",
            "Ch\u1ea1m \u0111\u1ec3 b\u1eaft \u0111\u1ea7u", "\u0e41\u0e15\u0e30\u0e40\u0e1e\u0e37\u0e48\u0e2d\u0e40\u0e23\u0e34\u0e48\u0e21", "Tryck f\u00f6r att starta");
        add("The First Strike",
            "Ang Unang Atake", "El primer golpe", "La premi\u00e8re frappe", "Der erste Schlag",
            "\u6700\u521d\u306e\u4e00\u624b", "Il primo colpo", "O primeiro golpe", "\u041f\u0435\u0440\u0432\u044b\u0439 \u0443\u0434\u0430\u0440",
            "\u7b2c\u4e00\u51fb", "\uccab \ubc88\uc9f8 \uacf5\uaca9", "\u0627\u0644\u0636\u0631\u0628\u0629 \u0627\u0644\u0623\u0648\u0644\u0649", "\u092a\u0939\u0932\u093e \u0935\u093e\u0930",
            "\u0130lk Darbe", "De eerste slag", "Pierwsze uderzenie", "Serangan Pertama",
            "\u0110\u00f2n \u0111\u1ea7u ti\u00ean", "\u0e01\u0e32\u0e23\u0e42\u0e08\u0e21\u0e15\u0e35\u0e04\u0e23\u0e31\u0e49\u0e07\u0e41\u0e23\u0e01", "Det f\u00f6rsta slaget");
        add("Back-Rank Blunder",
            "Pagkakamali sa Likurang Hanay", "Error en la \u00faltima fila", "Gaffe sur la derni\u00e8re rang\u00e9e", "Grundreihenfehler",
            "\u30d0\u30c3\u30af\u30e9\u30f3\u30af\u306e\u5931\u7b56", "Errore sull'ultima traversa", "Erro na \u00faltima fileira", "\u041e\u0448\u0438\u0431\u043a\u0430 \u043d\u0430 \u043f\u043e\u0441\u043b\u0435\u0434\u043d\u0435\u0439 \u0433\u043e\u0440\u0438\u0437\u043e\u043d\u0442\u0430\u043b\u0438",
            "\u5e95\u7ebf\u5931\u8bef", "\ubc31\ub7ad\ud06c \uc2e4\uc218", "\u062e\u0637\u0623 \u0627\u0644\u0635\u0641 \u0627\u0644\u0623\u062e\u064a\u0631", "\u092a\u093f\u091b\u0932\u0940 \u092a\u0902\u0915\u094d\u0924\u093f \u0915\u0940 \u092d\u0942\u0932",
            "Son S\u0131ra Hatas\u0131", "Fout op de achterste rij", "B\u0142\u0105d ostatniej linii", "Kesalahan Baris Belakang",
            "Sai l\u1ea7m h\u00e0ng cu\u1ed1i", "\u0e1e\u0e25\u0e32\u0e14\u0e41\u0e16\u0e27\u0e2b\u0e25\u0e31\u0e07\u0e2a\u0e38\u0e14", "Misstag p\u00e5 bakre raden");
        add("Knight's Fork",
            "Tinidor ng Kabayo", "Horquilla de caballo", "Fourchette de cavalier", "Springergabel",
            "\u30ca\u30a4\u30c8\u306e\u30d5\u30a9\u30fc\u30af", "Forchetta di cavallo", "Garfo de cavalo", "\u0412\u0438\u043b\u043a\u0430 \u043a\u043e\u043d\u0451\u043c",
            "\u9a6c\u7684\u6349\u53cc", "\ub098\uc774\ud2b8 \ud3ec\ud06c", "\u0634\u0648\u0643\u0629 \u0627\u0644\u062d\u0635\u0627\u0646", "\u0918\u094b\u0921\u093c\u0947 \u0915\u093e \u092b\u094b\u0930\u094d\u0915",
            "At \u00c7atal\u0131", "Paardenvork", "Wide\u0142ki skoczka", "Garpu Kuda",
            "\u0110\u00f2n ch\u0129a c\u1ee7a M\u00e3", "\u0e2e\u0e2d\u0e23\u0e4c\u0e2a\u0e1f\u0e2d\u0e23\u0e4c\u0e01", "Springargaffel");
        add("Pinned Down",
            "Nakakulong sa Pin", "Clavada", "Clou\u00e9", "Gefesselt",
            "\u30d4\u30f3\u3067\u52d5\u3051\u306a\u3044", "Inchiodato", "Cravado", "\u0421\u0432\u044f\u0437\u043a\u0430",
            "\u7275\u5236", "\ud540\uc5d0 \ubb36\uc774\ub2e4", "\u0645\u062b\u0628\u0651\u062a", "\u092a\u093f\u0928 \u092e\u0947\u0902 \u091c\u0915\u0921\u093c\u093e",
            "\u00c7ivilenmi\u015f", "Vastgepind", "Zwi\u0105zanie", "Terkunci Pin",
            "B\u1ecb ghim", "\u0e16\u0e39\u0e01\u0e15\u0e23\u0e36\u0e07", "Fastnaglad");
        add("Skewer",
            "Skewer", "Ensartado", "Enfilade", "Spie\u00df",
            "\u30b9\u30ad\u30e5\u30ef\u30fc", "Infilata", "Espeto", "\u0421\u043a\u0432\u043e\u0437\u043d\u0430\u044f \u0430\u0442\u0430\u043a\u0430",
            "\u7a7f\u523a", "\uc2a4\ud050\uc5b4", "\u0627\u0644\u0627\u062e\u062a\u0631\u0627\u0642", "\u0938\u094d\u0915\u094d\u092f\u0942\u0905\u0930",
            "\u015ei\u015f", "Spies", "Przebicie", "Skewer",
            "Xi\u00ean", "\u0e2a\u0e01\u0e34\u0e27\u0e40\u0e27\u0e2d\u0e23\u0e4c", "Spett");
        add("Double Trouble",
            "Dobleng Gulo", "Doble problema", "Double menace", "Doppelte Gefahr",
            "\u30c0\u30d6\u30eb\u30c8\u30e9\u30d6\u30eb", "Doppio guaio", "Problema em dobro", "\u0414\u0432\u043e\u0439\u043d\u0430\u044f \u0443\u0433\u0440\u043e\u0437\u0430",
            "\u53cc\u91cd\u9ebb\u70e6", "\ub354\ube14 \ud2b8\ub7ec\ube14", "\u0645\u0634\u0643\u0644\u0629 \u0645\u0632\u062f\u0648\u062c\u0629", "\u0926\u094b\u0939\u0930\u0940 \u092e\u0941\u0938\u0940\u092c\u0924",
            "\u00c7ifte Bela", "Dubbele ellende", "Podw\u00f3jne k\u0142opoty", "Masalah Ganda",
            "R\u1eafc r\u1ed1i k\u00e9p", "\u0e1b\u0e31\u0e0d\u0e2b\u0e32\u0e2a\u0e2d\u0e07\u0e15\u0e48\u0e2d", "Dubbelt trubbel");
        add("Deflection",
            "Pagliligaw", "Desviaci\u00f3n", "D\u00e9viation", "Ablenkung",
            "\u30c7\u30d5\u30ec\u30af\u30b7\u30e7\u30f3", "Deviazione", "Desvio", "\u041e\u0442\u0432\u043b\u0435\u0447\u0435\u043d\u0438\u0435",
            "\u5f15\u79bb", "\ub514\ud50c\ub809\uc158", "\u0627\u0644\u062a\u062d\u0648\u064a\u0644", "\u0927\u094d\u092f\u093e\u0928 \u092d\u091f\u0915\u093e\u0928\u093e",
            "Sapt\u0131rma", "Afleiding", "Odci\u0105gni\u0119cie", "Pengalihan",
            "D\u1ee5 chuy\u1ec3n h\u01b0\u1edbng", "\u0e01\u0e32\u0e23\u0e40\u0e1a\u0e35\u0e48\u0e22\u0e07\u0e40\u0e1a\u0e19", "Avledning");
        add("Sacrifice for Glory",
            "Sakripisyo para sa Kaluwalhatian", "Sacrificio por la gloria", "Sacrifice pour la gloire", "Opfer f\u00fcr den Ruhm",
            "\u6804\u5149\u306e\u305f\u3081\u306e\u72a0\u7272", "Sacrificio per la gloria", "Sacrif\u00edcio pela gl\u00f3ria", "\u0416\u0435\u0440\u0442\u0432\u0430 \u0440\u0430\u0434\u0438 \u0441\u043b\u0430\u0432\u044b",
            "\u4e3a\u8363\u8000\u800c\u727a\u7272", "\uc601\uad11\uc744 \uc704\ud55c \ud76c\uc0dd", "\u062a\u0636\u062d\u064a\u0629 \u0645\u0646 \u0623\u062c\u0644 \u0627\u0644\u0645\u062c\u062f", "\u0917\u094c\u0930\u0935 \u0915\u0947 \u0932\u093f\u090f \u092c\u0932\u093f\u0926\u093e\u0928",
            "Zafer \u0130\u00e7in Fedak\u00e2rl\u0131k", "Offer voor de glorie", "Po\u015bwi\u0119cenie dla chwa\u0142y", "Pengorbanan demi Kejayaan",
            "Hy sinh v\u00ec vinh quang", "\u0e40\u0e2a\u0e35\u0e22\u0e2a\u0e25\u0e30\u0e40\u0e1e\u0e37\u0e48\u0e2d\u0e0a\u0e31\u0e22\u0e0a\u0e19\u0e30", "Offer f\u00f6r \u00e4ra");
        add("Endgame Master",
            "Master ng Endgame", "Maestro del final", "Ma\u00eetre de finale", "Endspielmeister",
            "\u30a8\u30f3\u30c9\u30b2\u30fc\u30e0\u306e\u9054\u4eba", "Maestro del finale", "Mestre do final", "\u041c\u0430\u0441\u0442\u0435\u0440 \u044d\u043d\u0434\u0448\u043f\u0438\u043b\u044f",
            "\u6b8b\u5c40\u5927\u5e08", "\uc5d4\ub4dc\uac8c\uc784 \ub9c8\uc2a4\ud130", "\u0623\u0633\u062a\u0627\u0630 \u0627\u0644\u0646\u0647\u0627\u064a\u0629", "\u090f\u0902\u0921\u0917\u0947\u092e \u092e\u093e\u0938\u094d\u091f\u0930",
            "Oyun Sonu Ustas\u0131", "Eindspelmeester", "Mistrz ko\u0144c\u00f3wek", "Master Endgame",
            "Cao th\u1ee7 t\u00e0n cu\u1ed9c", "\u0e1b\u0e23\u0e21\u0e32\u0e08\u0e32\u0e23\u0e22\u0e4c\u0e40\u0e2d\u0e19\u0e14\u0e4c\u0e40\u0e01\u0e21", "Slutspelsm\u00e4stare");
        add("Royal Finale",
            "Maharlikang Pagtatapos", "Final real", "Finale royale", "K\u00f6nigliches Finale",
            "\u30ed\u30a4\u30e4\u30eb\u30d5\u30a3\u30ca\u30fc\u30ec", "Finale reale", "Final real", "\u041a\u043e\u0440\u043e\u043b\u0435\u0432\u0441\u043a\u0438\u0439 \u0444\u0438\u043d\u0430\u043b",
            "\u7687\u5bb6\u7ec8\u7ae0", "\ub85c\uc5f4 \ud53c\ub0a0\ub808", "\u0627\u0644\u062e\u062a\u0627\u0645 \u0627\u0644\u0645\u0644\u0643\u064a", "\u0936\u093e\u0939\u0940 \u0938\u092e\u093e\u092a\u0928",
            "Kraliyet Finali", "Koninklijke finale", "Kr\u00f3lewski fina\u0142", "Final Kerajaan",
            "M\u00e0n chung k\u1ebft ho\u00e0ng gia", "\u0e09\u0e32\u0e01\u0e08\u0e1a\u0e41\u0e2b\u0e48\u0e07\u0e23\u0e32\u0e0a\u0e32", "Kunglig final");
        add("Checkmate in 1 move.",
            "Checkmate sa 1 galaw.", "Jaque mate en 1 jugada.", "\u00c9chec et mat en 1 coup.", "Matt in 1 Zug.",
            "1\u624b\u3067\u30c1\u30a7\u30c3\u30af\u30e1\u30a4\u30c8\u3002", "Scacco matto in 1 mossa.", "Xeque-mate em 1 lance.", "\u041c\u0430\u0442 \u0432 1 \u0445\u043e\u0434.",
            "\u4e00\u6b65\u5c06\u6740\u3002", "\ud55c \uc218\ub85c \uccb4\ud06c\uba54\uc774\ud2b8.", "\u0643\u0634 \u0645\u0627\u062a \u0641\u064a \u0646\u0642\u0644\u0629 \u0648\u0627\u062d\u062f\u0629.", "1 \u091a\u093e\u0932 \u092e\u0947\u0902 \u0936\u0939-\u092e\u093e\u0924\u0964",
            "1 hamlede \u015fah mat.", "Mat in 1 zet.", "Mat w 1 ruchu.", "Skakmat dalam 1 langkah.",
            "Chi\u1ebfu h\u1ebft trong 1 n\u01b0\u1edbc.", "\u0e23\u0e38\u0e01\u0e06\u0e32\u0e15\u0e43\u0e19 1 \u0e15\u0e32", "Schackmatt i 1 drag.");
        add("Checkmate the king on the back rank.",
            "I-checkmate ang hari sa likurang hanay.", "Da jaque mate al rey en la \u00faltima fila.", "Mattez le roi sur la derni\u00e8re rang\u00e9e.", "Setze den K\u00f6nig auf der Grundreihe matt.",
            "\u30d0\u30c3\u30af\u30e9\u30f3\u30af\u3067\u30ad\u30f3\u30b0\u3092\u30c1\u30a7\u30c3\u30af\u30e1\u30a4\u30c8\u3057\u3088\u3046\u3002", "Dai scacco matto al re sull'ultima traversa.", "D\u00ea xeque-mate no rei na \u00faltima fileira.", "\u041f\u043e\u0441\u0442\u0430\u0432\u044c\u0442\u0435 \u043c\u0430\u0442 \u043a\u043e\u0440\u043e\u043b\u044e \u043d\u0430 \u043f\u043e\u0441\u043b\u0435\u0434\u043d\u0435\u0439 \u0433\u043e\u0440\u0438\u0437\u043e\u043d\u0442\u0430\u043b\u0438.",
            "\u5728\u5e95\u7ebf\u5c06\u6b7b\u5bf9\u65b9\u7684\u738b\u3002", "\ubc31\ub7ad\ud06c\uc5d0\uc11c \ud0b9\uc744 \uccb4\ud06c\uba54\uc774\ud2b8\ud558\uc138\uc694.", "\u0643\u0634 \u0645\u0627\u062a \u0627\u0644\u0645\u0644\u0643 \u0641\u064a \u0627\u0644\u0635\u0641 \u0627\u0644\u0623\u062e\u064a\u0631.", "\u092a\u093f\u091b\u0932\u0940 \u092a\u0902\u0915\u094d\u0924\u093f \u092a\u0930 \u0930\u093e\u091c\u093e \u0915\u094b \u0936\u0939-\u092e\u093e\u0924 \u0926\u0947\u0902\u0964",
            "\u015eah\u0131 son s\u0131rada mat edin.", "Zet de koning mat op de achterste rij.", "Zamatuj kr\u00f3la na ostatniej linii.", "Skakmat raja di baris belakang.",
            "Chi\u1ebfu h\u1ebft vua \u1edf h\u00e0ng cu\u1ed1i.", "\u0e23\u0e38\u0e01\u0e06\u0e32\u0e15\u0e04\u0e34\u0e07\u0e17\u0e35\u0e48\u0e41\u0e16\u0e27\u0e2b\u0e25\u0e31\u0e07\u0e2a\u0e38\u0e14", "S\u00e4tt kungen matt p\u00e5 bakre raden.");
        add("Win a queen with a knight fork.",
            "Manalo ng reyna gamit ang tinidor ng kabayo.", "Gana una dama con una horquilla de caballo.", "Gagnez une dame avec une fourchette de cavalier.", "Gewinne eine Dame mit einer Springergabel.",
            "\u30ca\u30a4\u30c8\u306e\u30d5\u30a9\u30fc\u30af\u3067\u30af\u30a4\u30fc\u30f3\u3092\u53d6\u308d\u3046\u3002", "Vinci una donna con una forchetta di cavallo.", "Ganhe uma dama com um garfo de cavalo.", "\u0412\u044b\u0438\u0433\u0440\u0430\u0439\u0442\u0435 \u0444\u0435\u0440\u0437\u044f \u0432\u0438\u043b\u043a\u043e\u0439 \u043a\u043e\u043d\u0451\u043c.",
            "\u7528\u9a6c\u7684\u6349\u53cc\u8d62\u5f97\u5bf9\u65b9\u7684\u540e\u3002", "\ub098\uc774\ud2b8 \ud3ec\ud06c\ub85c \ud038\uc744 \uc7a1\uc73c\uc138\uc694.", "\u0627\u0643\u0633\u0628 \u0627\u0644\u0648\u0632\u064a\u0631 \u0628\u0634\u0648\u0643\u0629 \u0627\u0644\u062d\u0635\u0627\u0646.", "\u0918\u094b\u0921\u093c\u0947 \u0915\u0947 \u092b\u094b\u0930\u094d\u0915 \u0938\u0947 \u0935\u091c\u093c\u0940\u0930 \u091c\u0940\u0924\u0947\u0902\u0964",
            "At \u00e7atal\u0131yla bir vezir kazan\u0131n.", "Win een dame met een paardenvork.", "Wygraj hetmana wide\u0142kami skoczka.", "Menangkan ratu dengan garpu kuda.",
            "Th\u1eafng qu\u00e2n H\u1eadu b\u1eb1ng \u0111\u00f2n ch\u0129a c\u1ee7a M\u00e3.", "\u0e0a\u0e19\u0e30\u0e04\u0e27\u0e35\u0e19\u0e14\u0e49\u0e27\u0e22\u0e2e\u0e2d\u0e23\u0e4c\u0e2a\u0e1f\u0e2d\u0e23\u0e4c\u0e01", "Vinn en dam med en springargaffel.");
        add("Win material by exploiting a pin.",
            "Manalo ng materyal sa pamamagitan ng pin.", "Gana material aprovechando una clavada.", "Gagnez du mat\u00e9riel en exploitant un clouage.", "Gewinne Material durch Ausnutzen einer Fesselung.",
            "\u30d4\u30f3\u3092\u5229\u7528\u3057\u3066\u99d2\u3092\u5f97\u3088\u3046\u3002", "Vinci materiale sfruttando un'inchiodatura.", "Ganhe material explorando uma cravada.", "\u0412\u044b\u0438\u0433\u0440\u0430\u0439\u0442\u0435 \u043c\u0430\u0442\u0435\u0440\u0438\u0430\u043b, \u0438\u0441\u043f\u043e\u043b\u044c\u0437\u0443\u044f \u0441\u0432\u044f\u0437\u043a\u0443.",
            "\u5229\u7528\u7275\u5236\u8d62\u5f97\u5b50\u529b\u3002", "\ud540\uc744 \uc774\uc6a9\ud574 \uae30\ubb3c\uc744 \uc5bb\uc73c\uc138\uc694.", "\u0627\u0643\u0633\u0628 \u0645\u0627\u062f\u0629 \u0628\u0627\u0633\u062a\u063a\u0644\u0627\u0644 \u0627\u0644\u062a\u062b\u0628\u064a\u062a.", "\u092a\u093f\u0928 \u0915\u093e \u092b\u093c\u093e\u092f\u0926\u093e \u0909\u0920\u093e\u0915\u0930 \u092e\u094b\u0939\u0930\u0947 \u091c\u0940\u0924\u0947\u0902\u0964",
            "\u00c7ivilemeden yararlanarak materyal kazan\u0131n.", "Win materiaal door een vastpinning te benutten.", "Wygraj materia\u0142, wykorzystuj\u0105c zwi\u0105zanie.", "Menangkan materi dengan memanfaatkan pin.",
            "Th\u1eafng qu\u00e2n b\u1eb1ng c\u00e1ch khai th\u00e1c \u0111\u00f2n ghim.", "\u0e0a\u0e19\u0e30\u0e2b\u0e21\u0e32\u0e01\u0e42\u0e14\u0e22\u0e43\u0e0a\u0e49\u0e01\u0e32\u0e23\u0e15\u0e23\u0e36\u0e07", "Vinn material genom att utnyttja en fastnaglning.");
        add("Win a rook with a skewer.",
            "Manalo ng rook gamit ang skewer.", "Gana una torre con un ensartado.", "Gagnez une tour avec une enfilade.", "Gewinne einen Turm mit einem Spie\u00df.",
            "\u30b9\u30ad\u30e5\u30ef\u30fc\u3067\u30eb\u30fc\u30af\u3092\u53d6\u308d\u3046\u3002", "Vinci una torre con un'infilata.", "Ganhe uma torre com um espeto.", "\u0412\u044b\u0438\u0433\u0440\u0430\u0439\u0442\u0435 \u043b\u0430\u0434\u044c\u044e \u0441\u043a\u0432\u043e\u0437\u043d\u043e\u0439 \u0430\u0442\u0430\u043a\u043e\u0439.",
            "\u7528\u7a7f\u523a\u8d62\u5f97\u4e00\u4e2a\u8f66\u3002", "\uc2a4\ud050\uc5b4\ub85c \ub8e9\uc744 \uc7a1\uc73c\uc138\uc694.", "\u0627\u0643\u0633\u0628 \u0642\u0644\u0639\u0629 \u0628\u0627\u0644\u0627\u062e\u062a\u0631\u0627\u0642.", "\u0938\u094d\u0915\u094d\u092f\u0942\u0905\u0930 \u0938\u0947 \u0939\u093e\u0925\u0940 \u091c\u0940\u0924\u0947\u0902\u0964",
            "\u015ei\u015fle bir kale kazan\u0131n.", "Win een toren met een spies.", "Wygraj wie\u017c\u0119 przebiciem.", "Menangkan benteng dengan skewer.",
            "Th\u1eafng qu\u00e2n Xe b\u1eb1ng \u0111\u00f2n xi\u00ean.", "\u0e0a\u0e19\u0e30\u0e40\u0e23\u0e37\u0e2d\u0e14\u0e49\u0e27\u0e22\u0e2a\u0e01\u0e34\u0e27\u0e40\u0e27\u0e2d\u0e23\u0e4c", "Vinn ett torn med ett spett.");
        add("Checkmate in 2 moves.",
            "Checkmate sa 2 galaw.", "Jaque mate en 2 jugadas.", "\u00c9chec et mat en 2 coups.", "Matt in 2 Z\u00fcgen.",
            "2\u624b\u3067\u30c1\u30a7\u30c3\u30af\u30e1\u30a4\u30c8\u3002", "Scacco matto in 2 mosse.", "Xeque-mate em 2 lances.", "\u041c\u0430\u0442 \u0432 2 \u0445\u043e\u0434\u0430.",
            "\u4e24\u6b65\u5c06\u6740\u3002", "\ub450 \uc218\ub85c \uccb4\ud06c\uba54\uc774\ud2b8.", "\u0643\u0634 \u0645\u0627\u062a \u0641\u064a \u0646\u0642\u0644\u062a\u064a\u0646.", "2 \u091a\u093e\u0932\u094b\u0902 \u092e\u0947\u0902 \u0936\u0939-\u092e\u093e\u0924\u0964",
            "2 hamlede \u015fah mat.", "Mat in 2 zetten.", "Mat w 2 ruchach.", "Skakmat dalam 2 langkah.",
            "Chi\u1ebfu h\u1ebft trong 2 n\u01b0\u1edbc.", "\u0e23\u0e38\u0e01\u0e06\u0e32\u0e15\u0e43\u0e19 2 \u0e15\u0e32", "Schackmatt i 2 drag.");
        add("Lure the defender away, then checkmate.",
            "Akitin palayo ang tagapagtanggol, saka mag-checkmate.", "Aleja al defensor y da jaque mate.", "\u00c9loignez le d\u00e9fenseur, puis mattez.", "Locke den Verteidiger weg und setze matt.",
            "\u5b88\u308a\u306e\u99d2\u3092\u304a\u3073\u304d\u51fa\u3057\u3066\u304b\u3089\u30c1\u30a7\u30c3\u30af\u30e1\u30a4\u30c8\u3002", "Allontana il difensore, poi dai scacco matto.", "Afaste o defensor e d\u00ea xeque-mate.", "\u041e\u0442\u0432\u043b\u0435\u043a\u0438\u0442\u0435 \u0437\u0430\u0449\u0438\u0442\u043d\u0438\u043a\u0430, \u0437\u0430\u0442\u0435\u043c \u043f\u043e\u0441\u0442\u0430\u0432\u044c\u0442\u0435 \u043c\u0430\u0442.",
            "\u5f15\u5f00\u9632\u5b88\u8005\uff0c\u7136\u540e\u5c06\u6740\u3002", "\uc218\ube44 \uae30\ubb3c\uc744 \uc720\uc778\ud55c \ub4a4 \uccb4\ud06c\uba54\uc774\ud2b8\ud558\uc138\uc694.", "\u0623\u0628\u0639\u062f \u0627\u0644\u0645\u062f\u0627\u0641\u0639 \u062b\u0645 \u0627\u0639\u0645\u0644 \u0643\u0634 \u0645\u0627\u062a.", "\u0930\u0915\u094d\u0937\u0915 \u0915\u094b \u0926\u0942\u0930 \u092d\u0917\u093e\u090f\u0901, \u092b\u093f\u0930 \u0936\u0939-\u092e\u093e\u0924 \u0926\u0947\u0902\u0964",
            "Savunucuyu uzakla\u015ft\u0131r\u0131n, sonra mat edin.", "Lok de verdediger weg en geef dan mat.", "Odci\u0105gnij obro\u0144c\u0119, a potem zamatuj.", "Pancing pembela menjauh, lalu skakmat.",
            "D\u1ee5 qu\u00e2n ph\u00f2ng th\u1ee7 \u0111i ch\u1ed7 kh\u00e1c r\u1ed3i chi\u1ebfu h\u1ebft.", "\u0e25\u0e48\u0e2d\u0e1c\u0e39\u0e49\u0e1b\u0e49\u0e2d\u0e07\u0e01\u0e31\u0e19\u0e2d\u0e2d\u0e01\u0e44\u0e1b \u0e41\u0e25\u0e49\u0e27\u0e23\u0e38\u0e01\u0e06\u0e32\u0e15", "Locka bort f\u00f6rsvararen och s\u00e4tt sedan matt.");
        add("Sacrifice a piece to force checkmate.",
            "Isakripisyo ang isang piyesa para pilitin ang checkmate.", "Sacrifica una pieza para forzar el jaque mate.", "Sacrifiez une pi\u00e8ce pour forcer le mat.", "Opfere eine Figur, um Matt zu erzwingen.",
            "\u99d2\u3092\u72a0\u7272\u306b\u3057\u3066\u5f37\u5236\u7684\u306b\u30c1\u30a7\u30c3\u30af\u30e1\u30a4\u30c8\u3002", "Sacrifica un pezzo per forzare lo scacco matto.", "Sacrifique uma pe\u00e7a para for\u00e7ar o xeque-mate.", "\u041f\u043e\u0436\u0435\u0440\u0442\u0432\u0443\u0439\u0442\u0435 \u0444\u0438\u0433\u0443\u0440\u0443, \u0447\u0442\u043e\u0431\u044b \u0444\u043e\u0440\u0441\u0438\u0440\u043e\u0432\u0430\u0442\u044c \u043c\u0430\u0442.",
            "\u5f03\u5b50\u4ee5\u5f3a\u5236\u5c06\u6740\u3002", "\uae30\ubb3c\uc744 \ud76c\uc0dd\ud574 \uccb4\ud06c\uba54\uc774\ud2b8\ub97c \uac15\uc81c\ud558\uc138\uc694.", "\u0636\u062d\u0650\u0651 \u0628\u0642\u0637\u0639\u0629 \u0644\u0641\u0631\u0636 \u0643\u0634 \u0645\u0627\u062a.", "\u0936\u0939-\u092e\u093e\u0924 \u0915\u0947 \u0932\u093f\u090f \u090f\u0915 \u092e\u094b\u0939\u0930\u0947 \u0915\u0940 \u0915\u0941\u0930\u094d\u092c\u093e\u0928\u0940 \u0926\u0947\u0902\u0964",
            "\u015eah mat i\u00e7in bir ta\u015f feda edin.", "Offer een stuk om mat te forceren.", "Po\u015bwi\u0119\u0107 figur\u0119, by wymusi\u0107 mata.", "Korbankan bidak untuk memaksa skakmat.",
            "Hy sinh m\u1ed9t qu\u00e2n \u0111\u1ec3 \u00e9p chi\u1ebfu h\u1ebft.", "\u0e40\u0e2a\u0e35\u0e22\u0e2a\u0e25\u0e30\u0e2b\u0e21\u0e32\u0e01\u0e40\u0e1e\u0e37\u0e48\u0e2d\u0e1a\u0e31\u0e07\u0e04\u0e31\u0e1a\u0e23\u0e38\u0e01\u0e06\u0e32\u0e15", "Offra en pj\u00e4s f\u00f6r att tvinga fram matt.");
        add("Promote a pawn and win the endgame.",
            "I-promote ang pawn at manalo sa endgame.", "Corona un pe\u00f3n y gana el final.", "Promouvez un pion et gagnez la finale.", "Wandle einen Bauern um und gewinne das Endspiel.",
            "\u30dd\u30fc\u30f3\u3092\u30d7\u30ed\u30e2\u30fc\u30b7\u30e7\u30f3\u3057\u3066\u7d42\u76e4\u306b\u52dd\u3068\u3046\u3002", "Promuovi un pedone e vinci il finale.", "Promova um pe\u00e3o e ven\u00e7a o final.", "\u041f\u0440\u0435\u0432\u0440\u0430\u0442\u0438\u0442\u0435 \u043f\u0435\u0448\u043a\u0443 \u0438 \u0432\u044b\u0438\u0433\u0440\u0430\u0439\u0442\u0435 \u044d\u043d\u0434\u0448\u043f\u0438\u043b\u044c.",
            "\u5347\u53d8\u4e00\u4e2a\u5175\u5e76\u8d62\u5f97\u6b8b\u5c40\u3002", "\ud3f0\uc744 \uc2b9\uae09\uc2dc\ucf1c \uc5d4\ub4dc\uac8c\uc784\uc5d0\uc11c \uc774\uae30\uc138\uc694.", "\u0631\u0642\u0650\u0651 \u062c\u0646\u062f\u064a\u064b\u0627 \u0648\u0627\u0631\u0628\u062d \u0627\u0644\u0646\u0647\u0627\u064a\u0629.", "\u092a\u094d\u092f\u093e\u0926\u0947 \u0915\u093e \u092a\u094d\u0930\u092e\u094b\u0936\u0928 \u0915\u0930\u0947\u0902 \u0914\u0930 \u090f\u0902\u0921\u0917\u0947\u092e \u091c\u0940\u0924\u0947\u0902\u0964",
            "Piyonu terfi ettirip oyun sonunu kazan\u0131n.", "Promoveer een pion en win het eindspel.", "Wypromuj pionka i wygraj ko\u0144c\u00f3wk\u0119.", "Promosikan pion dan menangkan endgame.",
            "Phong c\u1ea5p m\u1ed9t T\u1ed1t v\u00e0 th\u1eafng t\u00e0n cu\u1ed9c.", "\u0e40\u0e25\u0e37\u0e48\u0e2d\u0e19\u0e02\u0e31\u0e49\u0e19\u0e40\u0e1a\u0e35\u0e49\u0e22\u0e41\u0e25\u0e30\u0e0a\u0e19\u0e30\u0e40\u0e2d\u0e19\u0e14\u0e4c\u0e40\u0e01\u0e21", "Promovera en bonde och vinn slutspelet.");
        add("Checkmate in 3 moves.",
            "Checkmate sa 3 galaw.", "Jaque mate en 3 jugadas.", "\u00c9chec et mat en 3 coups.", "Matt in 3 Z\u00fcgen.",
            "3\u624b\u3067\u30c1\u30a7\u30c3\u30af\u30e1\u30a4\u30c8\u3002", "Scacco matto in 3 mosse.", "Xeque-mate em 3 lances.", "\u041c\u0430\u0442 \u0432 3 \u0445\u043e\u0434\u0430.",
            "\u4e09\u6b65\u5c06\u6740\u3002", "\uc138 \uc218\ub85c \uccb4\ud06c\uba54\uc774\ud2b8.", "\u0643\u0634 \u0645\u0627\u062a \u0641\u064a 3 \u0646\u0642\u0644\u0627\u062a.", "3 \u091a\u093e\u0932\u094b\u0902 \u092e\u0947\u0902 \u0936\u0939-\u092e\u093e\u0924\u0964",
            "3 hamlede \u015fah mat.", "Mat in 3 zetten.", "Mat w 3 ruchach.", "Skakmat dalam 3 langkah.",
            "Chi\u1ebfu h\u1ebft trong 3 n\u01b0\u1edbc.", "\u0e23\u0e38\u0e01\u0e06\u0e32\u0e15\u0e43\u0e19 3 \u0e15\u0e32", "Schackmatt i 3 drag.");
        add("Look for a queen move that leaves the king no escape.",
            "Maghanap ng galaw ng reyna na walang matatakasan ang hari.", "Busca una jugada de dama que no deje escape al rey.", "Cherchez un coup de dame qui ne laisse aucune issue au roi.", "Suche einen Damenzug, der dem K\u00f6nig keine Fluchtm\u00f6glichkeit l\u00e4sst.",
            "\u30ad\u30f3\u30b0\u306e\u9003\u3052\u5834\u3092\u306a\u304f\u3059\u30af\u30a4\u30fc\u30f3\u306e\u52d5\u304d\u3092\u63a2\u305d\u3046\u3002", "Cerca una mossa di donna che non lasci scampo al re.", "Procure um lance de dama que n\u00e3o deixe sa\u00edda para o rei.", "\u0418\u0449\u0438\u0442\u0435 \u0445\u043e\u0434 \u0444\u0435\u0440\u0437\u0451\u043c, \u043f\u043e\u0441\u043b\u0435 \u043a\u043e\u0442\u043e\u0440\u043e\u0433\u043e \u043a\u043e\u0440\u043e\u043b\u044e \u043d\u0435\u043a\u0443\u0434\u0430 \u0431\u0435\u0436\u0430\u0442\u044c.",
            "\u5bfb\u627e\u4e00\u6b65\u8ba9\u738b\u65e0\u8def\u53ef\u9003\u7684\u540e\u68cb\u7740\u6cd5\u3002", "\ud0b9\uc774 \ub3c4\ub9dd\uac08 \uacf3\uc774 \uc5c6\uac8c \ub9cc\ub4dc\ub294 \ud038\uc758 \uc218\ub97c \ucc3e\uc544\ubcf4\uc138\uc694.", "\u0627\u0628\u062d\u062b \u0639\u0646 \u0646\u0642\u0644\u0629 \u0644\u0644\u0648\u0632\u064a\u0631 \u0644\u0627 \u062a\u062a\u0631\u0643 \u0644\u0644\u0645\u0644\u0643 \u0645\u0647\u0631\u0628\u064b\u0627.", "\u0910\u0938\u0940 \u0935\u091c\u093c\u0940\u0930 \u0915\u0940 \u091a\u093e\u0932 \u0916\u094b\u091c\u0947\u0902 \u091c\u093f\u0938\u0938\u0947 \u0930\u093e\u091c\u093e \u0915\u0947 \u092a\u093e\u0938 \u092d\u093e\u0917\u0928\u0947 \u0915\u093e \u0930\u093e\u0938\u094d\u0924\u093e \u0928 \u092c\u091a\u0947\u0964",
            "\u015eaha ka\u00e7\u0131\u015f b\u0131rakmayan bir vezir hamlesi aray\u0131n.", "Zoek een damezet waarna de koning geen uitweg heeft.", "Szukaj ruchu hetmana, po kt\u00f3rym kr\u00f3l nie ma ucieczki.", "Cari langkah ratu yang tidak menyisakan jalan keluar bagi raja.",
            "T\u00ecm n\u01b0\u1edbc \u0111i c\u1ee7a H\u1eadu khi\u1ebfn Vua kh\u00f4ng c\u00f2n \u0111\u01b0\u1eddng tho\u00e1t.", "\u0e2b\u0e32\u0e01\u0e32\u0e23\u0e40\u0e14\u0e34\u0e19\u0e04\u0e27\u0e35\u0e19\u0e17\u0e35\u0e48\u0e17\u0e33\u0e43\u0e2b\u0e49\u0e04\u0e34\u0e07\u0e44\u0e21\u0e48\u0e21\u0e35\u0e17\u0e32\u0e07\u0e2b\u0e19\u0e35", "Leta efter ett damdrag som inte l\u00e4mnar kungen n\u00e5gon flyktv\u00e4g.");
        add("The king is trapped behind its own pawns.",
            "Nakulong ang hari sa likod ng sarili nitong mga pawn.", "El rey est\u00e1 atrapado tras sus propios peones.", "Le roi est pi\u00e9g\u00e9 derri\u00e8re ses propres pions.", "Der K\u00f6nig ist hinter seinen eigenen Bauern gefangen.",
            "\u30ad\u30f3\u30b0\u306f\u81ea\u5206\u306e\u30dd\u30fc\u30f3\u306e\u5f8c\u308d\u3067\u52d5\u3051\u307e\u305b\u3093\u3002", "Il re \u00e8 intrappolato dietro i suoi stessi pedoni.", "O rei est\u00e1 preso atr\u00e1s dos pr\u00f3prios pe\u00f5es.", "\u041a\u043e\u0440\u043e\u043b\u044c \u0437\u0430\u043f\u0435\u0440\u0442 \u0437\u0430 \u0441\u043e\u0431\u0441\u0442\u0432\u0435\u043d\u043d\u044b\u043c\u0438 \u043f\u0435\u0448\u043a\u0430\u043c\u0438.",
            "\u738b\u88ab\u81ea\u5df1\u7684\u5175\u56f0\u4f4f\u4e86\u3002", "\ud0b9\uc774 \uc790\uc2e0\uc758 \ud3f0\ub4e4 \ub4a4\uc5d0 \uac07\ud600 \uc788\uc2b5\ub2c8\ub2e4.", "\u0627\u0644\u0645\u0644\u0643 \u0645\u062d\u0627\u0635\u0631 \u062e\u0644\u0641 \u062c\u0646\u0648\u062f\u0647.", "\u0930\u093e\u091c\u093e \u0905\u092a\u0928\u0947 \u0939\u0940 \u092a\u094d\u092f\u093e\u0926\u094b\u0902 \u0915\u0947 \u092a\u0940\u091b\u0947 \u092b\u0901\u0938\u093e \u0939\u0948\u0964",
            "\u015eah kendi piyonlar\u0131n\u0131n arkas\u0131nda s\u0131k\u0131\u015fm\u0131\u015f.", "De koning zit gevangen achter zijn eigen pionnen.", "Kr\u00f3l jest uwi\u0119ziony za w\u0142asnymi pionkami.", "Raja terjebak di balik pion-pionnya sendiri.",
            "Vua b\u1ecb k\u1eb9t sau nh\u1eefng qu\u00e2n T\u1ed1t c\u1ee7a ch\u00ednh n\u00f3.", "\u0e04\u0e34\u0e07\u0e16\u0e39\u0e01\u0e02\u0e31\u0e07\u0e2d\u0e22\u0e39\u0e48\u0e2b\u0e25\u0e31\u0e07\u0e40\u0e1a\u0e35\u0e49\u0e22\u0e02\u0e2d\u0e07\u0e15\u0e31\u0e27\u0e40\u0e2d\u0e07", "Kungen \u00e4r inst\u00e4ngd bakom sina egna b\u00f6nder.");
        add("One knight jump can attack two pieces at once.",
            "Isang talon ng kabayo ay kayang umatake ng dalawang piyesa nang sabay.", "Un solo salto de caballo puede atacar dos piezas a la vez.", "Un seul saut de cavalier peut attaquer deux pi\u00e8ces \u00e0 la fois.", "Ein Springersprung kann zwei Figuren gleichzeitig angreifen.",
            "\u30ca\u30a4\u30c8\u306e\u4e00\u8df3\u3073\u30672\u3064\u306e\u99d2\u3092\u540c\u6642\u306b\u653b\u6483\u3067\u304d\u307e\u3059\u3002", "Un solo salto di cavallo pu\u00f2 attaccare due pezzi insieme.", "Um \u00fanico salto de cavalo pode atacar duas pe\u00e7as ao mesmo tempo.", "\u041e\u0434\u0438\u043d \u043f\u0440\u044b\u0436\u043e\u043a \u043a\u043e\u043d\u044f \u043c\u043e\u0436\u0435\u0442 \u0430\u0442\u0430\u043a\u043e\u0432\u0430\u0442\u044c \u0441\u0440\u0430\u0437\u0443 \u0434\u0432\u0435 \u0444\u0438\u0433\u0443\u0440\u044b.",
            "\u9a6c\u7684\u4e00\u8df3\u53ef\u4ee5\u540c\u65f6\u653b\u51fb\u4e24\u4e2a\u68cb\u5b50\u3002", "\ub098\uc774\ud2b8\uac00 \ud55c \ubc88 \ub6f0\uba74 \ub450 \uae30\ubb3c\uc744 \ub3d9\uc2dc\uc5d0 \uacf5\uaca9\ud560 \uc218 \uc788\uc2b5\ub2c8\ub2e4.", "\u0642\u0641\u0632\u0629 \u0648\u0627\u062d\u062f\u0629 \u0644\u0644\u062d\u0635\u0627\u0646 \u0642\u062f \u062a\u0647\u0627\u062c\u0645 \u0642\u0637\u0639\u062a\u064a\u0646 \u0645\u0639\u064b\u0627.", "\u0918\u094b\u0921\u093c\u0947 \u0915\u0940 \u090f\u0915 \u091b\u0932\u093e\u0901\u0917 \u090f\u0915 \u0938\u093e\u0925 \u0926\u094b \u092e\u094b\u0939\u0930\u094b\u0902 \u092a\u0930 \u0939\u092e\u0932\u093e \u0915\u0930 \u0938\u0915\u0924\u0940 \u0939\u0948\u0964",
            "Tek bir at s\u0131\u00e7ramas\u0131 ayn\u0131 anda iki ta\u015fa sald\u0131rabilir.", "E\u00e9n paardensprong kan twee stukken tegelijk aanvallen.", "Jeden skok skoczka mo\u017ce zaatakowa\u0107 dwie figury naraz.", "Satu lompatan kuda bisa menyerang dua bidak sekaligus.",
            "M\u1ed9t b\u01b0\u1edbc nh\u1ea3y c\u1ee7a M\u00e3 c\u00f3 th\u1ec3 t\u1ea5n c\u00f4ng hai qu\u00e2n c\u00f9ng l\u00fac.", "\u0e01\u0e32\u0e23\u0e01\u0e23\u0e30\u0e42\u0e14\u0e14\u0e02\u0e2d\u0e07\u0e21\u0e49\u0e32\u0e04\u0e23\u0e31\u0e49\u0e07\u0e40\u0e14\u0e35\u0e22\u0e27\u0e42\u0e08\u0e21\u0e15\u0e35\u0e2b\u0e21\u0e32\u0e01\u0e2a\u0e2d\u0e07\u0e15\u0e31\u0e27\u0e44\u0e14\u0e49\u0e1e\u0e23\u0e49\u0e2d\u0e21\u0e01\u0e31\u0e19", "Ett enda springarhopp kan angripa tv\u00e5 pj\u00e4ser samtidigt.");
        add("A pinned piece cannot move without losing something bigger.",
            "Hindi makagalaw ang naka-pin na piyesa nang hindi nawawalan ng mas malaki.", "Una pieza clavada no puede moverse sin perder algo mayor.", "Une pi\u00e8ce clou\u00e9e ne peut pas bouger sans perdre plus gros.", "Eine gefesselte Figur kann nicht ziehen, ohne etwas Gr\u00f6\u00dferes zu verlieren.",
            "\u30d4\u30f3\u3055\u308c\u305f\u99d2\u306f\u3001\u52d5\u304f\u3068\u3055\u3089\u306b\u5927\u304d\u306a\u99d2\u3092\u5931\u3044\u307e\u3059\u3002", "Un pezzo inchiodato non pu\u00f2 muoversi senza perdere qualcosa di pi\u00f9 grande.", "Uma pe\u00e7a cravada n\u00e3o pode se mover sem perder algo maior.", "\u0421\u0432\u044f\u0437\u0430\u043d\u043d\u0430\u044f \u0444\u0438\u0433\u0443\u0440\u0430 \u043d\u0435 \u043c\u043e\u0436\u0435\u0442 \u0445\u043e\u0434\u0438\u0442\u044c, \u043d\u0435 \u043f\u043e\u0442\u0435\u0440\u044f\u0432 \u043d\u0435\u0447\u0442\u043e \u0431\u043e\u043b\u0435\u0435 \u0446\u0435\u043d\u043d\u043e\u0435.",
            "\u88ab\u7275\u5236\u7684\u68cb\u5b50\u4e00\u65e6\u79fb\u52a8\uff0c\u5c31\u4f1a\u635f\u5931\u66f4\u5927\u7684\u5b50\u529b\u3002", "\ud540\uc5d0 \uac78\ub9b0 \uae30\ubb3c\uc740 \uc6c0\uc9c1\uc774\uba74 \ub354 \ud070 \uae30\ubb3c\uc744 \uc783\uc2b5\ub2c8\ub2e4.", "\u0627\u0644\u0642\u0637\u0639\u0629 \u0627\u0644\u0645\u062b\u0628\u0651\u062a\u0629 \u0644\u0627 \u062a\u0633\u062a\u0637\u064a\u0639 \u0627\u0644\u062a\u062d\u0631\u0643 \u062f\u0648\u0646 \u062e\u0633\u0627\u0631\u0629 \u0642\u0637\u0639\u0629 \u0623\u0643\u0628\u0631.", "\u092a\u093f\u0928 \u0939\u0941\u0906 \u092e\u094b\u0939\u0930\u093e \u091a\u0932\u0947 \u0924\u094b \u0909\u0938\u0938\u0947 \u092c\u0921\u093c\u093e \u092e\u094b\u0939\u0930\u093e \u0916\u094b \u091c\u093e\u090f\u0917\u093e\u0964",
            "\u00c7ivilenmi\u015f bir ta\u015f, daha b\u00fcy\u00fck bir \u015fey kaybetmeden oynayamaz.", "Een vastgepind stuk kan niet bewegen zonder iets groters te verliezen.", "Zwi\u0105zana figura nie mo\u017ce si\u0119 ruszy\u0107 bez straty czego\u015b wi\u0119kszego.", "Bidak yang terkunci pin tidak bisa bergerak tanpa kehilangan yang lebih besar.",
            "Qu\u00e2n b\u1ecb ghim kh\u00f4ng th\u1ec3 di chuy\u1ec3n m\u00e0 kh\u00f4ng m\u1ea5t qu\u00e2n l\u1edbn h\u01a1n.", "\u0e2b\u0e21\u0e32\u0e01\u0e17\u0e35\u0e48\u0e16\u0e39\u0e01\u0e15\u0e23\u0e36\u0e07\u0e02\u0e22\u0e31\u0e1a\u0e44\u0e21\u0e48\u0e44\u0e14\u0e49 \u0e44\u0e21\u0e48\u0e40\u0e0a\u0e48\u0e19\u0e19\u0e31\u0e49\u0e19\u0e08\u0e30\u0e40\u0e2a\u0e35\u0e22\u0e2b\u0e21\u0e32\u0e01\u0e17\u0e35\u0e48\u0e43\u0e2b\u0e0d\u0e48\u0e01\u0e27\u0e48\u0e32", "En fastnaglad pj\u00e4s kan inte r\u00f6ra sig utan att f\u00f6rlora n\u00e5got st\u00f6rre.");
        add("Attack the valuable piece first so it has to move away.",
            "Atakihin muna ang mahalagang piyesa para kailangan nitong umalis.", "Ataca primero la pieza valiosa para que tenga que apartarse.", "Attaquez d'abord la pi\u00e8ce de valeur pour qu'elle doive s'\u00e9carter.", "Greife zuerst die wertvolle Figur an, damit sie ausweichen muss.",
            "\u4fa1\u5024\u306e\u9ad8\u3044\u99d2\u3092\u5148\u306b\u653b\u6483\u3057\u3066\u3001\u52d5\u304b\u3056\u308b\u3092\u5f97\u306a\u304f\u3057\u3088\u3046\u3002", "Attacca prima il pezzo di valore cos\u00ec deve spostarsi.", "Ataque primeiro a pe\u00e7a valiosa para que ela tenha de sair.", "\u0421\u043d\u0430\u0447\u0430\u043b\u0430 \u0430\u0442\u0430\u043a\u0443\u0439\u0442\u0435 \u0446\u0435\u043d\u043d\u0443\u044e \u0444\u0438\u0433\u0443\u0440\u0443, \u0447\u0442\u043e\u0431\u044b \u0435\u0439 \u043f\u0440\u0438\u0448\u043b\u043e\u0441\u044c \u0443\u0439\u0442\u0438.",
            "\u5148\u653b\u51fb\u4ef7\u503c\u9ad8\u7684\u68cb\u5b50\uff0c\u8feb\u4f7f\u5b83\u79fb\u5f00\u3002", "\uba3c\uc800 \uac00\uce58\uac00 \ub192\uc740 \uae30\ubb3c\uc744 \uacf5\uaca9\ud574 \ube44\ucf1c\ub098\uac8c \ud558\uc138\uc694.", "\u0647\u0627\u062c\u0645 \u0627\u0644\u0642\u0637\u0639\u0629 \u0627\u0644\u062b\u0645\u064a\u0646\u0629 \u0623\u0648\u0644\u064b\u0627 \u0644\u062a\u0636\u0637\u0631 \u0625\u0644\u0649 \u0627\u0644\u062a\u062d\u0631\u0643.", "\u092a\u0939\u0932\u0947 \u0915\u0940\u092e\u0924\u0940 \u092e\u094b\u0939\u0930\u0947 \u092a\u0930 \u0939\u092e\u0932\u093e \u0915\u0930\u0947\u0902 \u0924\u093e\u0915\u093f \u0909\u0938\u0947 \u0939\u091f\u0928\u093e \u092a\u0921\u093c\u0947\u0964",
            "\u00d6nce de\u011ferli ta\u015fa sald\u0131r\u0131n ki \u00e7ekilmek zorunda kals\u0131n.", "Val eerst het waardevolle stuk aan, zodat het weg moet.", "Najpierw zaatakuj cenn\u0105 figur\u0119, aby musia\u0142a si\u0119 usun\u0105\u0107.", "Serang bidak berharga lebih dulu agar ia harus menyingkir.",
            "T\u1ea5n c\u00f4ng qu\u00e2n gi\u00e1 tr\u1ecb tr\u01b0\u1edbc \u0111\u1ec3 n\u00f3 ph\u1ea3i r\u1eddi \u0111i.", "\u0e42\u0e08\u0e21\u0e15\u0e35\u0e2b\u0e21\u0e32\u0e01\u0e17\u0e35\u0e48\u0e21\u0e35\u0e04\u0e48\u0e32\u0e01\u0e48\u0e2d\u0e19\u0e40\u0e1e\u0e37\u0e48\u0e2d\u0e43\u0e2b\u0e49\u0e21\u0e31\u0e19\u0e15\u0e49\u0e2d\u0e07\u0e2b\u0e19\u0e35\u0e44\u0e1b", "Angrip den v\u00e4rdefulla pj\u00e4sen f\u00f6rst s\u00e5 att den m\u00e5ste flytta.");
        add("Start with a forcing check or a quiet killer move.",
            "Magsimula sa isang sapilitang tsek o tahimik na nakamamatay na galaw.", "Empieza con un jaque forzado o una jugada silenciosa letal.", "Commencez par un \u00e9chec forc\u00e9 ou un coup tranquille d\u00e9cisif.", "Beginne mit einem erzwingenden Schach oder einem stillen Killerzug.",
            "\u5f37\u5236\u529b\u306e\u3042\u308b\u30c1\u30a7\u30c3\u30af\u304b\u3001\u9759\u304b\u306a\u6c7a\u3081\u624b\u304b\u3089\u59cb\u3081\u3088\u3046\u3002", "Inizia con uno scacco forzante o una mossa quieta micidiale.", "Comece com um xeque for\u00e7ado ou um lance silencioso letal.", "\u041d\u0430\u0447\u043d\u0438\u0442\u0435 \u0441 \u043f\u0440\u0438\u043d\u0443\u0434\u0438\u0442\u0435\u043b\u044c\u043d\u043e\u0433\u043e \u0448\u0430\u0445\u0430 \u0438\u043b\u0438 \u0442\u0438\u0445\u043e\u0433\u043e \u0440\u0435\u0448\u0430\u044e\u0449\u0435\u0433\u043e \u0445\u043e\u0434\u0430.",
            "\u4ece\u4e00\u6b65\u5f3a\u5236\u6027\u7684\u5c06\u519b\u6216\u4e00\u6b65\u5b89\u9759\u7684\u6740\u62db\u5f00\u59cb\u3002", "\uac15\uc81c\uc801\uc778 \uccb4\ud06c\ub098 \uc870\uc6a9\ud55c \uacb0\uc815\ud0c0\ub85c \uc2dc\uc791\ud558\uc138\uc694.", "\u0627\u0628\u062f\u0623 \u0628\u0643\u0634 \u0625\u062c\u0628\u0627\u0631\u064a \u0623\u0648 \u0646\u0642\u0644\u0629 \u0647\u0627\u062f\u0626\u0629 \u0642\u0627\u062a\u0644\u0629.", "\u0915\u093f\u0938\u0940 \u091c\u093c\u094b\u0930\u0926\u093e\u0930 \u0936\u0939 \u092f\u093e \u0936\u093e\u0902\u0924 \u0932\u0947\u0915\u093f\u0928 \u0918\u093e\u0924\u0915 \u091a\u093e\u0932 \u0938\u0947 \u0936\u0941\u0930\u0941\u0906\u0924 \u0915\u0930\u0947\u0902\u0964",
            "Zorlay\u0131c\u0131 bir \u015fahla veya sessiz bir \u00f6ld\u00fcr\u00fcc\u00fc hamleyle ba\u015flay\u0131n.", "Begin met een afdwingend schaak of een stille killerzet.", "Zacznij od wymuszaj\u0105cego szacha lub cichego, zab\u00f3jczego ruchu.", "Mulailah dengan sekak paksa atau langkah senyap yang mematikan.",
            "B\u1eaft \u0111\u1ea7u b\u1eb1ng m\u1ed9t n\u01b0\u1edbc chi\u1ebfu b\u1eaft bu\u1ed9c ho\u1eb7c n\u01b0\u1edbc \u0111i \u00eam nh\u01b0ng ch\u00ed t\u1eed.", "\u0e40\u0e23\u0e34\u0e48\u0e21\u0e14\u0e49\u0e27\u0e22\u0e01\u0e32\u0e23\u0e23\u0e38\u0e01\u0e1a\u0e31\u0e07\u0e04\u0e31\u0e1a\u0e2b\u0e23\u0e37\u0e2d\u0e01\u0e32\u0e23\u0e40\u0e14\u0e34\u0e19\u0e40\u0e07\u0e35\u0e22\u0e1a\u0e17\u0e35\u0e48\u0e40\u0e14\u0e47\u0e14\u0e02\u0e32\u0e14", "B\u00f6rja med ett tvingande schack eller ett tyst d\u00f6dande drag.");
        add("Whatever guards the key square can be chased off.",
            "Anumang nagbabantay sa mahalagang parisukat ay maaaring itaboy.", "Lo que protege la casilla clave puede ser expulsado.", "Ce qui garde la case cl\u00e9 peut \u00eatre chass\u00e9.", "Was das Schl\u00fcsselfeld deckt, l\u00e4sst sich vertreiben.",
            "\u91cd\u8981\u306a\u30de\u30b9\u3092\u5b88\u308b\u99d2\u306f\u8ffd\u3044\u6255\u3046\u3053\u3068\u304c\u3067\u304d\u307e\u3059\u3002", "Ci\u00f2 che difende la casa chiave pu\u00f2 essere scacciato.", "Aquilo que protege a casa-chave pode ser afastado.", "\u0422\u043e\u0442, \u043a\u0442\u043e \u043e\u0445\u0440\u0430\u043d\u044f\u0435\u0442 \u043a\u043b\u044e\u0447\u0435\u0432\u043e\u0435 \u043f\u043e\u043b\u0435, \u043c\u043e\u0436\u0435\u0442 \u0431\u044b\u0442\u044c \u043f\u0440\u043e\u0433\u043d\u0430\u043d.",
            "\u5b88\u4f4f\u5173\u952e\u683c\u7684\u68cb\u5b50\u53ef\u4ee5\u88ab\u8d76\u8d70\u3002", "\ud575\uc2ec \uce78\uc744 \uc9c0\ud0a4\ub294 \uae30\ubb3c\uc740 \ucad3\uc544\ub0bc \uc218 \uc788\uc2b5\ub2c8\ub2e4.", "\u0645\u0627 \u064a\u062d\u0631\u0633 \u0627\u0644\u0645\u0631\u0628\u0639 \u0627\u0644\u0623\u0633\u0627\u0633\u064a \u064a\u0645\u0643\u0646 \u0637\u0631\u062f\u0647.", "\u091c\u094b \u092e\u094b\u0939\u0930\u093e \u0905\u0939\u092e \u0916\u093e\u0928\u0947 \u0915\u0940 \u0930\u0915\u094d\u0937\u093e \u0915\u0930\u0924\u093e \u0939\u0948, \u0909\u0938\u0947 \u092d\u0917\u093e\u092f\u093e \u091c\u093e \u0938\u0915\u0924\u093e \u0939\u0948\u0964",
            "Kilit kareyi koruyan ta\u015f kovalanabilir.", "Wat het sleutelveld bewaakt, kan worden weggejaagd.", "To, co strze\u017ce kluczowego pola, mo\u017cna przegoni\u0107.", "Apa pun yang menjaga petak kunci dapat diusir.",
            "Qu\u00e2n b\u1ea3o v\u1ec7 \u00f4 then ch\u1ed1t c\u00f3 th\u1ec3 b\u1ecb \u0111u\u1ed5i \u0111i.", "\u0e2b\u0e21\u0e32\u0e01\u0e17\u0e35\u0e48\u0e40\u0e1d\u0e49\u0e32\u0e0a\u0e48\u0e2d\u0e07\u0e2a\u0e33\u0e04\u0e31\u0e0d\u0e2a\u0e32\u0e21\u0e32\u0e23\u0e16\u0e16\u0e39\u0e01\u0e02\u0e31\u0e1a\u0e44\u0e25\u0e48\u0e44\u0e14\u0e49", "Det som vaktar nyckelrutan kan jagas bort.");
        add("Give up material now to open the king's defences.",
            "Isuko ang materyal ngayon para mabuksan ang depensa ng hari.", "Cede material ahora para abrir las defensas del rey.", "Abandonnez du mat\u00e9riel maintenant pour ouvrir les d\u00e9fenses du roi.", "Gib jetzt Material her, um die K\u00f6nigsstellung zu \u00f6ffnen.",
            "\u4eca\u306f\u99d2\u3092\u6368\u3066\u3066\u3001\u30ad\u30f3\u30b0\u306e\u5b88\u308a\u3092\u3053\u3058\u958b\u3051\u3088\u3046\u3002", "Cedi materiale ora per aprire le difese del re.", "Ceda material agora para abrir as defesas do rei.", "\u041e\u0442\u0434\u0430\u0439\u0442\u0435 \u043c\u0430\u0442\u0435\u0440\u0438\u0430\u043b \u0441\u0435\u0439\u0447\u0430\u0441, \u0447\u0442\u043e\u0431\u044b \u0432\u0441\u043a\u0440\u044b\u0442\u044c \u0437\u0430\u0449\u0438\u0442\u0443 \u043a\u043e\u0440\u043e\u043b\u044f.",
            "\u73b0\u5728\u820d\u5f03\u5b50\u529b\uff0c\u4ee5\u6495\u5f00\u738b\u7684\u9632\u7ebf\u3002", "\uc9c0\uae08 \uae30\ubb3c\uc744 \ub0b4\uc8fc\uace0 \ud0b9\uc758 \ubc29\uc5b4\ub97c \uc5f4\uc5b4 \ubcf4\uc138\uc694.", "\u062a\u062e\u0644\u064e\u0651 \u0639\u0646 \u0645\u0627\u062f\u0629 \u0627\u0644\u0622\u0646 \u0644\u0641\u062a\u062d \u062f\u0641\u0627\u0639\u0627\u062a \u0627\u0644\u0645\u0644\u0643.", "\u0930\u093e\u091c\u093e \u0915\u0940 \u0930\u0915\u094d\u0937\u093e \u0916\u094b\u0932\u0928\u0947 \u0915\u0947 \u0932\u093f\u090f \u0905\u092d\u0940 \u092e\u094b\u0939\u0930\u0947 \u091b\u094b\u0921\u093c \u0926\u0947\u0902\u0964",
            "\u015eah\u0131n savunmas\u0131n\u0131 a\u00e7mak i\u00e7in \u015fimdi materyalden vazge\u00e7in.", "Geef nu materiaal op om de verdediging van de koning te openen.", "Oddaj teraz materia\u0142, by otworzy\u0107 obron\u0119 kr\u00f3la.", "Relakan materi sekarang untuk membuka pertahanan raja.",
            "Hy sinh qu\u00e2n ngay b\u00e2y gi\u1edd \u0111\u1ec3 m\u1edf ph\u00f2ng th\u1ee7 c\u1ee7a Vua.", "\u0e22\u0e2d\u0e21\u0e40\u0e2a\u0e35\u0e22\u0e2b\u0e21\u0e32\u0e01\u0e15\u0e2d\u0e19\u0e19\u0e35\u0e49\u0e40\u0e1e\u0e37\u0e48\u0e2d\u0e40\u0e1b\u0e34\u0e14\u0e41\u0e19\u0e27\u0e1b\u0e49\u0e2d\u0e07\u0e01\u0e31\u0e19\u0e02\u0e2d\u0e07\u0e04\u0e34\u0e07", "Ge upp material nu f\u00f6r att \u00f6ppna kungens f\u00f6rsvar.");
        add("Use your king to escort the pawn.",
            "Gamitin ang iyong hari para samahan ang pawn.", "Usa tu rey para escoltar al pe\u00f3n.", "Utilisez votre roi pour escorter le pion.", "Nutze deinen K\u00f6nig, um den Bauern zu begleiten.",
            "\u30ad\u30f3\u30b0\u3092\u4f7f\u3063\u3066\u30dd\u30fc\u30f3\u3092\u8b77\u885b\u3057\u3088\u3046\u3002", "Usa il tuo re per scortare il pedone.", "Use seu rei para escoltar o pe\u00e3o.", "\u0418\u0441\u043f\u043e\u043b\u044c\u0437\u0443\u0439\u0442\u0435 \u043a\u043e\u0440\u043e\u043b\u044f, \u0447\u0442\u043e\u0431\u044b \u0441\u043e\u043f\u0440\u043e\u0432\u043e\u0436\u0434\u0430\u0442\u044c \u043f\u0435\u0448\u043a\u0443.",
            "\u7528\u4f60\u7684\u738b\u62a4\u9001\u5175\u524d\u8fdb\u3002", "\ud0b9\uc744 \uc774\uc6a9\ud574 \ud3f0\uc744 \ud638\uc704\ud558\uc138\uc694.", "\u0627\u0633\u062a\u062e\u062f\u0645 \u0645\u0644\u0643\u0643 \u0644\u0645\u0631\u0627\u0641\u0642\u0629 \u0627\u0644\u062c\u0646\u062f\u064a.", "\u092a\u094d\u092f\u093e\u0926\u0947 \u0915\u094b \u0906\u0917\u0947 \u092c\u0922\u093c\u093e\u0928\u0947 \u0915\u0947 \u0932\u093f\u090f \u0905\u092a\u0928\u0947 \u0930\u093e\u091c\u093e \u0915\u093e \u0938\u093e\u0925 \u0932\u0947\u0902\u0964",
            "Piyonu korumak i\u00e7in \u015fah\u0131n\u0131z\u0131 kullan\u0131n.", "Gebruik je koning om de pion te escorteren.", "U\u017cyj kr\u00f3la do eskortowania pionka.", "Gunakan rajamu untuk mengawal pion.",
            "D\u00f9ng Vua c\u1ee7a b\u1ea1n \u0111\u1ec3 h\u1ed9 t\u1ed1ng qu\u00e2n T\u1ed1t.", "\u0e43\u0e0a\u0e49\u0e04\u0e34\u0e07\u0e02\u0e2d\u0e07\u0e04\u0e38\u0e13\u0e04\u0e38\u0e49\u0e21\u0e01\u0e31\u0e19\u0e40\u0e1a\u0e35\u0e49\u0e22", "Anv\u00e4nd din kung f\u00f6r att eskortera bonden.");
        add("Calculate every check and every reply.",
            "Kalkulahin ang bawat tsek at bawat tugon.", "Calcula cada jaque y cada respuesta.", "Calculez chaque \u00e9chec et chaque r\u00e9ponse.", "Berechne jedes Schach und jede Antwort.",
            "\u3059\u3079\u3066\u306e\u30c1\u30a7\u30c3\u30af\u3068\u5fdc\u624b\u3092\u8aad\u307f\u5207\u308d\u3046\u3002", "Calcola ogni scacco e ogni risposta.", "Calcule cada xeque e cada resposta.", "\u041f\u0440\u043e\u0441\u0447\u0438\u0442\u0430\u0439\u0442\u0435 \u043a\u0430\u0436\u0434\u044b\u0439 \u0448\u0430\u0445 \u0438 \u043a\u0430\u0436\u0434\u044b\u0439 \u043e\u0442\u0432\u0435\u0442.",
            "\u8ba1\u7b97\u6bcf\u4e00\u6b21\u5c06\u519b\u548c\u6bcf\u4e00\u79cd\u5e94\u5bf9\u3002", "\ubaa8\ub4e0 \uccb4\ud06c\uc640 \ubaa8\ub4e0 \uc751\uc218\ub97c \uacc4\uc0b0\ud558\uc138\uc694.", "\u0627\u062d\u0633\u0628 \u0643\u0644 \u0643\u0634 \u0648\u0643\u0644 \u0631\u062f.", "\u0939\u0930 \u0936\u0939 \u0914\u0930 \u0939\u0930 \u091c\u0935\u093e\u092c \u0915\u0940 \u0917\u0923\u0928\u093e \u0915\u0930\u0947\u0902\u0964",
            "Her \u015fah\u0131 ve her cevab\u0131 hesaplay\u0131n.", "Bereken elk schaak en elk antwoord.", "Przelicz ka\u017cdy szach i ka\u017cd\u0105 odpowied\u017a.", "Hitung setiap sekak dan setiap balasan.",
            "T\u00ednh to\u00e1n m\u1ecdi n\u01b0\u1edbc chi\u1ebfu v\u00e0 m\u1ecdi \u0111\u00e1p tr\u1ea3.", "\u0e04\u0e33\u0e19\u0e27\u0e13\u0e17\u0e38\u0e01\u0e01\u0e32\u0e23\u0e23\u0e38\u0e01\u0e41\u0e25\u0e30\u0e17\u0e38\u0e01\u0e01\u0e32\u0e23\u0e15\u0e2d\u0e1a\u0e42\u0e15\u0e49", "R\u00e4kna ut varje schack och varje svar.");
        add("Choose your name and avatar",
            "Piliin ang iyong pangalan at avatar", "Elige tu nombre y avatar", "Choisissez votre nom et votre avatar", "W\u00e4hle deinen Namen und Avatar",
            "\u540d\u524d\u3068\u30a2\u30d0\u30bf\u30fc\u3092\u9078\u307c\u3046", "Scegli il tuo nome e avatar", "Escolha seu nome e avatar", "\u0412\u044b\u0431\u0435\u0440\u0438\u0442\u0435 \u0438\u043c\u044f \u0438 \u0430\u0432\u0430\u0442\u0430\u0440",
            "\u9009\u62e9\u4f60\u7684\u540d\u5b57\u548c\u5934\u50cf", "\uc774\ub984\uacfc \uc544\ubc14\ud0c0\ub97c \uc120\ud0dd\ud558\uc138\uc694", "\u0627\u062e\u062a\u0631 \u0627\u0633\u0645\u0643 \u0648\u0635\u0648\u0631\u062a\u0643 \u0627\u0644\u0631\u0645\u0632\u064a\u0629", "\u0905\u092a\u0928\u093e \u0928\u093e\u092e \u0914\u0930 \u0905\u0935\u0924\u093e\u0930 \u091a\u0941\u0928\u0947\u0902",
            "Ad\u0131n\u0131 ve avatar\u0131n\u0131 se\u00e7", "Kies je naam en avatar", "Wybierz nazw\u0119 i awatar", "Pilih nama dan avatarmu",
            "Ch\u1ecdn t\u00ean v\u00e0 \u1ea3nh \u0111\u1ea1i di\u1ec7n", "\u0e40\u0e25\u0e37\u0e2d\u0e01\u0e0a\u0e37\u0e48\u0e2d\u0e41\u0e25\u0e30\u0e2d\u0e27\u0e32\u0e15\u0e32\u0e23\u0e4c\u0e02\u0e2d\u0e07\u0e04\u0e38\u0e13", "V\u00e4lj ditt namn och din avatar");
        add("Your player name (max %s characters)",
            "Pangalan mo bilang manlalaro (hanggang %s karakter)", "Tu nombre de jugador (m\u00e1x. %s caracteres)", "Votre nom de joueur (max. %s caract\u00e8res)", "Dein Spielername (max. %s Zeichen)",
            "\u30d7\u30ec\u30a4\u30e4\u30fc\u540d\uff08\u6700\u5927%s\u6587\u5b57\uff09", "Il tuo nome giocatore (max %s caratteri)", "Seu nome de jogador (m\u00e1x. %s caracteres)", "\u0412\u0430\u0448\u0435 \u0438\u043c\u044f \u0438\u0433\u0440\u043e\u043a\u0430 (\u043c\u0430\u043a\u0441. %s \u0441\u0438\u043c\u0432\u043e\u043b\u043e\u0432)",
            "\u4f60\u7684\u73a9\u5bb6\u540d\u79f0\uff08\u6700\u591a%s\u4e2a\u5b57\u7b26\uff09", "\ud50c\ub808\uc774\uc5b4 \uc774\ub984 (\ucd5c\ub300 %s\uc790)", "\u0627\u0633\u0645 \u0627\u0644\u0644\u0627\u0639\u0628 (\u0628\u062d\u062f \u0623\u0642\u0635\u0649 %s \u062d\u0631\u0641\u064b\u0627)", "\u0906\u092a\u0915\u093e \u0916\u093f\u0932\u093e\u0921\u093c\u0940 \u0928\u093e\u092e (\u0905\u0927\u093f\u0915\u0924\u092e %s \u0905\u0915\u094d\u0937\u0930)",
            "Oyuncu ad\u0131n\u0131z (en fazla %s karakter)", "Je spelersnaam (max. %s tekens)", "Twoja nazwa gracza (maks. %s znak\u00f3w)", "Nama pemainmu (maks. %s karakter)",
            "T\u00ean ng\u01b0\u1eddi ch\u01a1i (t\u1ed1i \u0111a %s k\u00fd t\u1ef1)", "\u0e0a\u0e37\u0e48\u0e2d\u0e1c\u0e39\u0e49\u0e40\u0e25\u0e48\u0e19\u0e02\u0e2d\u0e07\u0e04\u0e38\u0e13 (\u0e2a\u0e39\u0e07\u0e2a\u0e38\u0e14 %s \u0e15\u0e31\u0e27\u0e2d\u0e31\u0e01\u0e29\u0e23)", "Ditt spelarnamn (max %s tecken)");
        add("Choose your avatar",
            "Piliin ang iyong avatar", "Elige tu avatar", "Choisissez votre avatar", "W\u00e4hle deinen Avatar",
            "\u30a2\u30d0\u30bf\u30fc\u3092\u9078\u307c\u3046", "Scegli il tuo avatar", "Escolha seu avatar", "\u0412\u044b\u0431\u0435\u0440\u0438\u0442\u0435 \u0430\u0432\u0430\u0442\u0430\u0440",
            "\u9009\u62e9\u4f60\u7684\u5934\u50cf", "\uc544\ubc14\ud0c0\ub97c \uc120\ud0dd\ud558\uc138\uc694", "\u0627\u062e\u062a\u0631 \u0635\u0648\u0631\u062a\u0643 \u0627\u0644\u0631\u0645\u0632\u064a\u0629", "\u0905\u092a\u0928\u093e \u0905\u0935\u0924\u093e\u0930 \u091a\u0941\u0928\u0947\u0902",
            "Avatar\u0131n\u0131 se\u00e7", "Kies je avatar", "Wybierz awatar", "Pilih avatarmu",
            "Ch\u1ecdn \u1ea3nh \u0111\u1ea1i di\u1ec7n", "\u0e40\u0e25\u0e37\u0e2d\u0e01\u0e2d\u0e27\u0e32\u0e15\u0e32\u0e23\u0e4c\u0e02\u0e2d\u0e07\u0e04\u0e38\u0e13", "V\u00e4lj din avatar");
        add("Rank",
            "Ranggo", "Rango", "Rang", "Rang",
            "\u30e9\u30f3\u30af", "Grado", "Rank", "\u0420\u0430\u043d\u0433",
            "\u6bb5\u4f4d", "\ub7ad\ud06c", "\u0627\u0644\u0631\u062a\u0628\u0629", "\u0930\u0948\u0902\u0915",
            "R\u00fctbe", "Rang", "Ranga", "Peringkat",
            "H\u1ea1ng", "\u0e2d\u0e31\u0e19\u0e14\u0e31\u0e1a", "Rang");
        add("Pawn",
            "Pawn", "Pe\u00f3n", "Pion", "Bauer",
            "\u30dd\u30fc\u30f3", "Pedone", "Pe\u00e3o", "\u041f\u0435\u0448\u043a\u0430",
            "\u5175", "\ud3f0", "\u0627\u0644\u062c\u0646\u062f\u064a", "\u092a\u094d\u092f\u093e\u0926\u093e",
            "Piyon", "Pion", "Pionek", "Pion",
            "T\u1ed1t", "\u0e40\u0e1a\u0e35\u0e49\u0e22", "Bonde");
        add("King",
            "King", "Rey", "Roi", "K\u00f6nig",
            "\u30ad\u30f3\u30b0", "Re", "Rei", "\u041a\u043e\u0440\u043e\u043b\u044c",
            "\u738b", "\ud0b9", "\u0627\u0644\u0645\u0644\u0643", "\u0930\u093e\u091c\u093e",
            "\u015eah", "Koning", "Kr\u00f3l", "Raja",
            "Vua", "\u0e04\u0e34\u0e07", "Kung");
        add("Close",
            "Isara", "Cerrar", "Fermer", "Schlie\u00dfen",
            "\u9589\u3058\u308b", "Chiudi", "Fechar", "\u0417\u0430\u043a\u0440\u044b\u0442\u044c",
            "\u5173\u95ed", "\ub2eb\uae30", "\u0625\u063a\u0644\u0627\u0642", "\u092c\u0902\u0926 \u0915\u0930\u0947\u0902",
            "Kapat", "Sluiten", "Zamknij", "Tutup",
            "\u0110\u00f3ng", "\u0e1b\u0e34\u0e14", "St\u00e4ng");
        add("Leaderboard",
            "Talaan ng mga Pinuno", "Clasificaci\u00f3n", "Classement", "Bestenliste",
            "\u30e9\u30f3\u30ad\u30f3\u30b0", "Classifica", "Classifica\u00e7\u00e3o", "\u0422\u0430\u0431\u043b\u0438\u0446\u0430 \u043b\u0438\u0434\u0435\u0440\u043e\u0432",
            "\u6392\u884c\u699c", "\ub9ac\ub354\ubcf4\ub4dc", "\u0644\u0648\u062d\u0629 \u0627\u0644\u0645\u062a\u0635\u062f\u0631\u064a\u0646", "\u0932\u0940\u0921\u0930\u092c\u094b\u0930\u094d\u0921",
            "Liderlik Tablosu", "Ranglijst", "Ranking", "Papan Peringkat",
            "B\u1ea3ng x\u1ebfp h\u1ea1ng", "\u0e25\u0e35\u0e14\u0e40\u0e14\u0e2d\u0e23\u0e4c\u0e1a\u0e2d\u0e23\u0e4c\u0e14", "Topplista");
        add("Today",
            "Ngayon", "Hoy", "Aujourd'hui", "Heute",
            "\u4eca\u65e5", "Oggi", "Hoje", "\u0421\u0435\u0433\u043e\u0434\u043d\u044f",
            "\u4eca\u65e5", "\uc624\ub298", "\u0627\u0644\u064a\u0648\u0645", "\u0906\u091c",
            "Bug\u00fcn", "Vandaag", "Dzi\u015b", "Hari ini",
            "H\u00f4m nay", "\u0e27\u0e31\u0e19\u0e19\u0e35\u0e49", "Idag");
        add("All-time",
            "Lahat ng panahon", "Hist\u00f3rico", "Tous les temps", "Gesamt",
            "\u901a\u7b97", "Di sempre", "Geral", "\u0417\u0430 \u0432\u0441\u0451 \u0432\u0440\u0435\u043c\u044f",
            "\u603b\u699c", "\uc804\uccb4", "\u0643\u0644 \u0627\u0644\u0623\u0648\u0642\u0627\u062a", "\u0938\u0930\u094d\u0935\u0915\u093e\u0932\u093f\u0915",
            "T\u00fcm zamanlar", "Aller tijden", "Wszech czas\u00f3w", "Sepanjang masa",
            "M\u1ecdi th\u1eddi \u0111\u1ea1i", "\u0e15\u0e25\u0e2d\u0e14\u0e01\u0e32\u0e25", "Genom tiderna");
        add("Resets in",
            "Magre-reset sa", "Se reinicia en", "R\u00e9initialisation dans", "Zur\u00fccksetzung in",
            "\u30ea\u30bb\u30c3\u30c8\u307e\u3067", "Si azzera tra", "Reinicia em", "\u0421\u0431\u0440\u043e\u0441 \u0447\u0435\u0440\u0435\u0437",
            "\u91cd\u7f6e\u5012\u8ba1\u65f6", "\ucd08\uae30\ud654\uae4c\uc9c0", "\u0625\u0639\u0627\u062f\u0629 \u0627\u0644\u062a\u0639\u064a\u064a\u0646 \u062e\u0644\u0627\u0644", "\u0930\u0940\u0938\u0947\u091f \u092e\u0947\u0902",
            "S\u0131f\u0131rlanmaya", "Reset over", "Reset za", "Reset dalam",
            "\u0110\u1eb7t l\u1ea1i sau", "\u0e23\u0e35\u0e40\u0e0b\u0e47\u0e15\u0e43\u0e19", "\u00c5terst\u00e4lls om");
        add("Can't reach the database - showing the last ranking",
            "Hindi maabot ang database - ipinapakita ang huling ranggo", "No se puede acceder a la base de datos - mostrando la \u00faltima clasificaci\u00f3n", "Base de donn\u00e9es inaccessible - dernier classement affich\u00e9", "Datenbank nicht erreichbar - letzte Rangliste wird angezeigt",
            "\u30c7\u30fc\u30bf\u30d9\u30fc\u30b9\u306b\u63a5\u7d9a\u3067\u304d\u307e\u305b\u3093 - \u524d\u56de\u306e\u30e9\u30f3\u30ad\u30f3\u30b0\u3092\u8868\u793a\u4e2d", "Impossibile raggiungere il database - mostro l'ultima classifica", "N\u00e3o foi poss\u00edvel acessar o banco de dados - mostrando o \u00faltimo ranking", "\u041d\u0435\u0442 \u0441\u0432\u044f\u0437\u0438 \u0441 \u0431\u0430\u0437\u043e\u0439 \u0434\u0430\u043d\u043d\u044b\u0445 - \u043f\u043e\u043a\u0430\u0437\u0430\u043d \u043f\u043e\u0441\u043b\u0435\u0434\u043d\u0438\u0439 \u0440\u0435\u0439\u0442\u0438\u043d\u0433",
            "\u65e0\u6cd5\u8fde\u63a5\u6570\u636e\u5e93 - \u663e\u793a\u4e0a\u6b21\u6392\u540d", "\ub370\uc774\ud130\ubca0\uc774\uc2a4\uc5d0 \uc5f0\uacb0\ud560 \uc218 \uc5c6\uc74c - \ub9c8\uc9c0\ub9c9 \uc21c\uc704\ub97c \ud45c\uc2dc \uc911", "\u062a\u0639\u0630\u0651\u0631 \u0627\u0644\u0648\u0635\u0648\u0644 \u0625\u0644\u0649 \u0642\u0627\u0639\u062f\u0629 \u0627\u0644\u0628\u064a\u0627\u0646\u0627\u062a - \u0639\u0631\u0636 \u0622\u062e\u0631 \u062a\u0631\u062a\u064a\u0628", "\u0921\u0947\u091f\u093e\u092c\u0947\u0938 \u0924\u0915 \u0928\u0939\u0940\u0902 \u092a\u0939\u0941\u0901\u091a \u092a\u093e\u090f - \u0906\u0916\u093c\u093f\u0930\u0940 \u0930\u0948\u0902\u0915\u093f\u0902\u0917 \u0926\u093f\u0916\u093e \u0930\u0939\u0947 \u0939\u0948\u0902",
            "Veritaban\u0131na ula\u015f\u0131lam\u0131yor - son s\u0131ralama g\u00f6steriliyor", "Database onbereikbaar - laatste ranglijst wordt getoond", "Brak po\u0142\u0105czenia z baz\u0105 danych - pokazano ostatni ranking", "Tidak dapat menjangkau database - menampilkan peringkat terakhir",
            "Kh\u00f4ng k\u1ebft n\u1ed1i \u0111\u01b0\u1ee3c c\u01a1 s\u1edf d\u1eef li\u1ec7u - \u0111ang hi\u1ec7n b\u1ea3ng x\u1ebfp h\u1ea1ng g\u1ea7n nh\u1ea5t", "\u0e40\u0e0a\u0e37\u0e48\u0e2d\u0e21\u0e15\u0e48\u0e2d\u0e10\u0e32\u0e19\u0e02\u0e49\u0e2d\u0e21\u0e39\u0e25\u0e44\u0e21\u0e48\u0e44\u0e14\u0e49 - \u0e41\u0e2a\u0e14\u0e07\u0e2d\u0e31\u0e19\u0e14\u0e31\u0e1a\u0e25\u0e48\u0e32\u0e2a\u0e38\u0e14", "Det g\u00e5r inte att n\u00e5 databasen - visar senaste ranking");
        add("Loading...",
            "Naglo-load...", "Cargando...", "Chargement...", "L\u00e4dt...",
            "\u8aad\u307f\u8fbc\u307f\u4e2d...", "Caricamento...", "Carregando...", "\u0417\u0430\u0433\u0440\u0443\u0437\u043a\u0430...",
            "\u52a0\u8f7d\u4e2d...", "\ubd88\ub7ec\uc624\ub294 \uc911...", "\u062c\u0627\u0631\u064d \u0627\u0644\u062a\u062d\u0645\u064a\u0644...", "\u0932\u094b\u0921 \u0939\u094b \u0930\u0939\u093e \u0939\u0948...",
            "Y\u00fckleniyor...", "Laden...", "\u0141adowanie...", "Memuat...",
            "\u0110ang t\u1ea3i...", "\u0e01\u0e33\u0e25\u0e31\u0e07\u0e42\u0e2b\u0e25\u0e14...", "Laddar...");
        add("LIVE  -  updated %ss ago",
            "LIVE  -  na-update %s s ang nakalipas", "EN VIVO  -  actualizado hace %s s", "EN DIRECT  -  mis \u00e0 jour il y a %s s", "LIVE  -  vor %s s aktualisiert",
            "\u30e9\u30a4\u30d6  -  %s\u79d2\u524d\u306b\u66f4\u65b0", "LIVE  -  aggiornato %s s fa", "AO VIVO  -  atualizado h\u00e1 %s s", "LIVE  -  \u043e\u0431\u043d\u043e\u0432\u043b\u0435\u043d\u043e %s \u0441 \u043d\u0430\u0437\u0430\u0434",
            "\u5b9e\u65f6  -  %s\u79d2\u524d\u66f4\u65b0", "\uc2e4\uc2dc\uac04  -  %s\ucd08 \uc804 \uc5c5\ub370\uc774\ud2b8", "\u0645\u0628\u0627\u0634\u0631  -  \u062a\u0645 \u0627\u0644\u062a\u062d\u062f\u064a\u062b \u0642\u0628\u0644 %s \u062b", "\u0932\u093e\u0907\u0935  -  %s \u0938\u0947\u0915\u0902\u0921 \u092a\u0939\u0932\u0947 \u0905\u092a\u0921\u0947\u091f",
            "CANLI  -  %s sn \u00f6nce g\u00fcncellendi", "LIVE  -  %s s geleden bijgewerkt", "NA \u017bYWO  -  zaktualizowano %s s temu", "LANGSUNG  -  diperbarui %s dtk lalu",
            "TR\u1ef0C TI\u1ebeP  -  c\u1eadp nh\u1eadt %s gi\u00e2y tr\u01b0\u1edbc", "\u0e2a\u0e14  -  \u0e2d\u0e31\u0e1b\u0e40\u0e14\u0e15\u0e40\u0e21\u0e37\u0e48\u0e2d %s \u0e27\u0e34\u0e19\u0e32\u0e17\u0e35\u0e17\u0e35\u0e48\u0e41\u0e25\u0e49\u0e27", "LIVE  -  uppdaterad f\u00f6r %s s sedan");
        add("No champions yet today",
            "Wala pang kampeon ngayong araw", "A\u00fan no hay campeones hoy", "Pas encore de champions aujourd'hui", "Heute noch keine Champions",
            "\u4eca\u65e5\u306f\u307e\u3060\u30c1\u30e3\u30f3\u30d4\u30aa\u30f3\u304c\u3044\u307e\u305b\u3093", "Ancora nessun campione oggi", "Ainda n\u00e3o h\u00e1 campe\u00f5es hoje", "\u0421\u0435\u0433\u043e\u0434\u043d\u044f \u0447\u0435\u043c\u043f\u0438\u043e\u043d\u043e\u0432 \u043f\u043e\u043a\u0430 \u043d\u0435\u0442",
            "\u4eca\u5929\u8fd8\u6ca1\u6709\u51a0\u519b", "\uc624\ub298\uc740 \uc544\uc9c1 \ucc54\ud53c\uc5b8\uc774 \uc5c6\uc2b5\ub2c8\ub2e4", "\u0644\u0627 \u064a\u0648\u062c\u062f \u0623\u0628\u0637\u0627\u0644 \u0627\u0644\u064a\u0648\u0645 \u0628\u0639\u062f", "\u0906\u091c \u0905\u092d\u0940 \u0915\u094b\u0908 \u091a\u0948\u0902\u092a\u093f\u092f\u0928 \u0928\u0939\u0940\u0902",
            "Bug\u00fcn hen\u00fcz \u015fampiyon yok", "Vandaag nog geen kampioenen", "Dzi\u015b jeszcze nie ma mistrz\u00f3w", "Belum ada juara hari ini",
            "H\u00f4m nay ch\u01b0a c\u00f3 nh\u00e0 v\u00f4 \u0111\u1ecbch", "\u0e27\u0e31\u0e19\u0e19\u0e35\u0e49\u0e22\u0e31\u0e07\u0e44\u0e21\u0e48\u0e21\u0e35\u0e41\u0e0a\u0e21\u0e1b\u0e4c", "Inga m\u00e4stare \u00e4nnu idag");
        add("No ranked players yet",
            "Wala pang ranggong manlalaro", "A\u00fan no hay jugadores clasificados", "Aucun joueur class\u00e9 pour l'instant", "Noch keine platzierten Spieler",
            "\u30e9\u30f3\u30af\u30a4\u30f3\u3057\u305f\u30d7\u30ec\u30a4\u30e4\u30fc\u306f\u307e\u3060\u3044\u307e\u305b\u3093", "Ancora nessun giocatore in classifica", "Ainda n\u00e3o h\u00e1 jogadores classificados", "\u041f\u043e\u043a\u0430 \u043d\u0435\u0442 \u0438\u0433\u0440\u043e\u043a\u043e\u0432 \u0432 \u0440\u0435\u0439\u0442\u0438\u043d\u0433\u0435",
            "\u8fd8\u6ca1\u6709\u4e0a\u699c\u73a9\u5bb6", "\uc544\uc9c1 \uc21c\uc704\uc5d0 \uc624\ub978 \ud50c\ub808\uc774\uc5b4\uac00 \uc5c6\uc2b5\ub2c8\ub2e4", "\u0644\u0627 \u064a\u0648\u062c\u062f \u0644\u0627\u0639\u0628\u0648\u0646 \u0645\u0635\u0646\u0651\u0641\u0648\u0646 \u0628\u0639\u062f", "\u0905\u092d\u0940 \u0915\u094b\u0908 \u0930\u0948\u0902\u0915 \u0935\u093e\u0932\u093e \u0916\u093f\u0932\u093e\u0921\u093c\u0940 \u0928\u0939\u0940\u0902",
            "Hen\u00fcz s\u0131ralanm\u0131\u015f oyuncu yok", "Nog geen gerangschikte spelers", "Brak sklasyfikowanych graczy", "Belum ada pemain berperingkat",
            "Ch\u01b0a c\u00f3 ng\u01b0\u1eddi ch\u01a1i n\u00e0o \u0111\u01b0\u1ee3c x\u1ebfp h\u1ea1ng", "\u0e22\u0e31\u0e07\u0e44\u0e21\u0e48\u0e21\u0e35\u0e1c\u0e39\u0e49\u0e40\u0e25\u0e48\u0e19\u0e15\u0e34\u0e14\u0e2d\u0e31\u0e19\u0e14\u0e31\u0e1a", "Inga rankade spelare \u00e4n");
        add("Win or draw a game against a bot or online to take 1st place.",
            "Manalo o makipag-draw laban sa bot o online para makuha ang 1st place.", "Gana o empata una partida contra un bot u online para ser el 1.\u00ba.", "Gagnez ou faites match nul contre un bot ou en ligne pour prendre la 1re place.", "Gewinne oder remisiere gegen einen Bot oder online, um Platz 1 zu holen.",
            "\u30dc\u30c3\u30c8\u307e\u305f\u306f\u30aa\u30f3\u30e9\u30a4\u30f3\u3067\u52dd\u3064\u304b\u5f15\u304d\u5206\u3051\u30661\u4f4d\u3092\u76ee\u6307\u305d\u3046\u3002", "Vinci o pareggia contro un bot o online per conquistare il 1\u00ba posto.", "Ven\u00e7a ou empate contra um bot ou online para ficar em 1.\u00ba lugar.", "\u0412\u044b\u0438\u0433\u0440\u0430\u0439\u0442\u0435 \u0438\u043b\u0438 \u0441\u044b\u0433\u0440\u0430\u0439\u0442\u0435 \u0432\u043d\u0438\u0447\u044c\u044e \u0441 \u0431\u043e\u0442\u043e\u043c \u0438\u043b\u0438 \u043e\u043d\u043b\u0430\u0439\u043d, \u0447\u0442\u043e\u0431\u044b \u0437\u0430\u043d\u044f\u0442\u044c 1-\u0435 \u043c\u0435\u0441\u0442\u043e.",
            "\u4e0e\u673a\u5668\u4eba\u6216\u5728\u7ebf\u5bf9\u624b\u8d62\u68cb\u6216\u548c\u68cb\uff0c\u5373\u53ef\u593a\u5f97\u7b2c\u4e00\u540d\u3002", "\ubd07\uc774\ub098 \uc628\ub77c\uc778 \uc0c1\ub300\uc640 \uc774\uae30\uac70\ub098 \ube44\uae30\uba74 1\uc704\ub97c \ucc28\uc9c0\ud560 \uc218 \uc788\uc2b5\ub2c8\ub2e4.", "\u0627\u0631\u0628\u062d \u0623\u0648 \u062a\u0639\u0627\u062f\u0644 \u0636\u062f \u0631\u0648\u0628\u0648\u062a \u0623\u0648 \u0639\u0628\u0631 \u0627\u0644\u0625\u0646\u062a\u0631\u0646\u062a \u0644\u062a\u062d\u0635\u0644 \u0639\u0644\u0649 \u0627\u0644\u0645\u0631\u0643\u0632 \u0627\u0644\u0623\u0648\u0644.", "\u092c\u0949\u091f \u092f\u093e \u0911\u0928\u0932\u093e\u0907\u0928 \u0915\u0947 \u0916\u093c\u093f\u0932\u093e\u092b\u093c \u091c\u0940\u0924\u0947\u0902 \u092f\u093e \u0921\u094d\u0930\u0949 \u0916\u0947\u0932\u0947\u0902 \u0914\u0930 \u092a\u0939\u0932\u093e \u0938\u094d\u0925\u093e\u0928 \u092a\u093e\u090f\u0901\u0964",
            "1. olmak i\u00e7in bota kar\u015f\u0131 veya \u00e7evrimi\u00e7i bir oyunu kazan\u0131n ya da berabere bitirin.", "Win of speel gelijk tegen een bot of online om de 1e plaats te pakken.", "Wygraj lub zremisuj z botem albo online, aby zaj\u0105\u0107 1. miejsce.", "Menang atau seri melawan bot atau online untuk meraih peringkat 1.",
            "Th\u1eafng ho\u1eb7c h\u00f2a v\u1edbi bot ho\u1eb7c tr\u1ef1c tuy\u1ebfn \u0111\u1ec3 gi\u00e0nh h\u1ea1ng 1.", "\u0e0a\u0e19\u0e30\u0e2b\u0e23\u0e37\u0e2d\u0e40\u0e2a\u0e21\u0e2d\u0e01\u0e31\u0e1a\u0e1a\u0e2d\u0e17\u0e2b\u0e23\u0e37\u0e2d\u0e2d\u0e2d\u0e19\u0e44\u0e25\u0e19\u0e4c\u0e40\u0e1e\u0e37\u0e48\u0e2d\u0e02\u0e36\u0e49\u0e19\u0e2d\u0e31\u0e19\u0e14\u0e31\u0e1a 1", "Vinn eller spela oavgjort mot en bot eller online f\u00f6r att ta f\u00f6rstaplatsen.");
        add("Finish a game and your name will appear here.",
            "Tapusin ang isang laro at lilitaw dito ang iyong pangalan.", "Termina una partida y tu nombre aparecer\u00e1 aqu\u00ed.", "Terminez une partie et votre nom appara\u00eetra ici.", "Beende ein Spiel und dein Name erscheint hier.",
            "\u30b2\u30fc\u30e0\u3092\u7d42\u3048\u308b\u3068\u3001\u3053\u3053\u306b\u3042\u306a\u305f\u306e\u540d\u524d\u304c\u8868\u793a\u3055\u308c\u307e\u3059\u3002", "Finisci una partita e il tuo nome apparir\u00e0 qui.", "Termine uma partida e seu nome aparecer\u00e1 aqui.", "\u0417\u0430\u0432\u0435\u0440\u0448\u0438\u0442\u0435 \u043f\u0430\u0440\u0442\u0438\u044e, \u0438 \u0432\u0430\u0448\u0435 \u0438\u043c\u044f \u043f\u043e\u044f\u0432\u0438\u0442\u0441\u044f \u0437\u0434\u0435\u0441\u044c.",
            "\u5b8c\u6210\u4e00\u5c40\u6e38\u620f\u540e\uff0c\u4f60\u7684\u540d\u5b57\u5c31\u4f1a\u51fa\u73b0\u5728\u8fd9\u91cc\u3002", "\uac8c\uc784\uc744 \ub9c8\uce58\uba74 \uc5ec\uae30\uc5d0 \uc774\ub984\uc774 \ud45c\uc2dc\ub429\ub2c8\ub2e4.", "\u0623\u0646\u0647\u0650 \u0644\u0639\u0628\u0629 \u0648\u0633\u064a\u0638\u0647\u0631 \u0627\u0633\u0645\u0643 \u0647\u0646\u0627.", "\u090f\u0915 \u0916\u0947\u0932 \u092a\u0942\u0930\u093e \u0915\u0930\u0947\u0902 \u0914\u0930 \u0906\u092a\u0915\u093e \u0928\u093e\u092e \u092f\u0939\u093e\u0901 \u0926\u093f\u0916\u0947\u0917\u093e\u0964",
            "Bir oyunu bitirin, ad\u0131n\u0131z burada g\u00f6r\u00fcnecek.", "Maak een spel af en je naam verschijnt hier.", "Zako\u0144cz parti\u0119, a Twoja nazwa pojawi si\u0119 tutaj.", "Selesaikan satu permainan dan namamu akan muncul di sini.",
            "Ho\u00e0n th\u00e0nh m\u1ed9t v\u00e1n v\u00e0 t\u00ean b\u1ea1n s\u1ebd xu\u1ea5t hi\u1ec7n \u1edf \u0111\u00e2y.", "\u0e40\u0e25\u0e48\u0e19\u0e40\u0e01\u0e21\u0e43\u0e2b\u0e49\u0e08\u0e1a\u0e41\u0e25\u0e49\u0e27\u0e0a\u0e37\u0e48\u0e2d\u0e02\u0e2d\u0e07\u0e04\u0e38\u0e13\u0e08\u0e30\u0e1b\u0e23\u0e32\u0e01\u0e0f\u0e17\u0e35\u0e48\u0e19\u0e35\u0e48", "Avsluta ett parti s\u00e5 dyker ditt namn upp h\u00e4r.");
        add("1st place wins %s diamonds",
            "Ang 1st place ay mananalo ng %s diamond", "El 1.\u00ba puesto gana %s diamantes", "La 1re place gagne %s diamants", "Platz 1 gewinnt %s Diamanten",
            "1\u4f4d\u306f%s\u500b\u306e\u30c0\u30a4\u30e4\u30e2\u30f3\u30c9\u3092\u7372\u5f97", "Il 1\u00ba posto vince %s diamanti", "O 1.\u00ba lugar ganha %s diamantes", "1-\u0435 \u043c\u0435\u0441\u0442\u043e \u043f\u043e\u043b\u0443\u0447\u0430\u0435\u0442 %s \u0430\u043b\u043c\u0430\u0437\u043e\u0432",
            "\u7b2c\u4e00\u540d\u53ef\u83b7\u5f97%s\u9897\u94bb\u77f3", "1\uc704\ub294 \ub2e4\uc774\uc544\ubaac\ub4dc %s\uac1c \ud68d\ub4dd", "\u0635\u0627\u062d\u0628 \u0627\u0644\u0645\u0631\u0643\u0632 \u0627\u0644\u0623\u0648\u0644 \u064a\u0631\u0628\u062d %s \u0645\u0627\u0633\u0629", "\u092a\u0939\u0932\u0947 \u0938\u094d\u0925\u093e\u0928 \u0915\u094b %s \u0939\u0940\u0930\u0947 \u092e\u093f\u0932\u0924\u0947 \u0939\u0948\u0902",
            "1. olan %s elmas kazan\u0131r", "Plaats 1 wint %s diamanten", "1. miejsce wygrywa %s diament\u00f3w", "Peringkat 1 memenangkan %s berlian",
            "H\u1ea1ng 1 nh\u1eadn %s kim c\u01b0\u01a1ng", "\u0e2d\u0e31\u0e19\u0e14\u0e31\u0e1a 1 \u0e44\u0e14\u0e49\u0e23\u0e31\u0e1a %s \u0e40\u0e1e\u0e0a\u0e23", "F\u00f6rstaplatsen vinner %s diamanter");
        add("pts",
            "pts", "pts", "pts", "Pkt.",
            "pt", "pt", "pts", "\u043e\u0447\u043a.",
            "\u5206", "\uc810", "\u0646\u0642\u0637\u0629", "\u0905\u0902\u0915",
            "puan", "ptn", "pkt", "poin",
            "\u0111i\u1ec3m", "\u0e41\u0e15\u0e49\u0e21", "p");
        add("Points",
            "Puntos", "Puntos", "Points", "Punkte",
            "\u30dd\u30a4\u30f3\u30c8", "Punti", "Pontos", "\u041e\u0447\u043a\u0438",
            "\u79ef\u5206", "\ud3ec\uc778\ud2b8", "\u0627\u0644\u0646\u0642\u0627\u0637", "\u0905\u0902\u0915",
            "Puan", "Punten", "Punkty", "Poin",
            "\u0110i\u1ec3m", "\u0e41\u0e15\u0e49\u0e21", "Po\u00e4ng");
        add("You",
            "Ikaw", "T\u00fa", "Vous", "Du",
            "\u3042\u306a\u305f", "Tu", "Voc\u00ea", "\u0412\u044b",
            "\u4f60", "\ub098", "\u0623\u0646\u062a", "\u0906\u092a",
            "Sen", "Jij", "Ty", "Kamu",
            "B\u1ea1n", "\u0e04\u0e38\u0e13", "Du");
        add("Your rank",
            "Ang iyong ranggo", "Tu posici\u00f3n", "Votre rang", "Dein Rang",
            "\u3042\u306a\u305f\u306e\u9806\u4f4d", "La tua posizione", "Sua posi\u00e7\u00e3o", "\u0412\u0430\u0448\u0435 \u043c\u0435\u0441\u0442\u043e",
            "\u4f60\u7684\u6392\u540d", "\ub0b4 \uc21c\uc704", "\u062a\u0631\u062a\u064a\u0628\u0643", "\u0906\u092a\u0915\u0940 \u0930\u0948\u0902\u0915",
            "S\u0131ralaman\u0131z", "Jouw positie", "Twoja pozycja", "Peringkatmu",
            "H\u1ea1ng c\u1ee7a b\u1ea1n", "\u0e2d\u0e31\u0e19\u0e14\u0e31\u0e1a\u0e02\u0e2d\u0e07\u0e04\u0e38\u0e13", "Din placering");
        add("Not ranked",
            "Walang ranggo", "Sin clasificar", "Non class\u00e9", "Nicht platziert",
            "\u30e9\u30f3\u30af\u5916", "Non classificato", "Sem classifica\u00e7\u00e3o", "\u041d\u0435\u0442 \u0432 \u0440\u0435\u0439\u0442\u0438\u043d\u0433\u0435",
            "\u672a\u4e0a\u699c", "\uc21c\uc704 \uc5c6\uc74c", "\u063a\u064a\u0631 \u0645\u0635\u0646\u0651\u0641", "\u0930\u0948\u0902\u0915 \u0928\u0939\u0940\u0902",
            "S\u0131ralanmad\u0131", "Niet gerangschikt", "Brak w rankingu", "Belum berperingkat",
            "Ch\u01b0a x\u1ebfp h\u1ea1ng", "\u0e22\u0e31\u0e07\u0e44\u0e21\u0e48\u0e21\u0e35\u0e2d\u0e31\u0e19\u0e14\u0e31\u0e1a", "Ej rankad");
        add("Log in with an account to be ranked.",
            "Mag-log in gamit ang account para magkaroon ng ranggo.", "Inicia sesi\u00f3n con una cuenta para aparecer en la clasificaci\u00f3n.", "Connectez-vous avec un compte pour \u00eatre class\u00e9.", "Melde dich mit einem Konto an, um platziert zu werden.",
            "\u30e9\u30f3\u30ad\u30f3\u30b0\u306b\u53c2\u52a0\u3059\u308b\u306b\u306f\u30a2\u30ab\u30a6\u30f3\u30c8\u3067\u30ed\u30b0\u30a4\u30f3\u3057\u3066\u304f\u3060\u3055\u3044\u3002", "Accedi con un account per essere in classifica.", "Entre com uma conta para ser classificado.", "\u0412\u043e\u0439\u0434\u0438\u0442\u0435 \u0432 \u0430\u043a\u043a\u0430\u0443\u043d\u0442, \u0447\u0442\u043e\u0431\u044b \u043f\u043e\u043f\u0430\u0441\u0442\u044c \u0432 \u0440\u0435\u0439\u0442\u0438\u043d\u0433.",
            "\u8bf7\u767b\u5f55\u8d26\u53f7\u4ee5\u53c2\u4e0e\u6392\u540d\u3002", "\uc21c\uc704\uc5d0 \uc624\ub974\ub824\uba74 \uacc4\uc815\uc73c\ub85c \ub85c\uadf8\uc778\ud558\uc138\uc694.", "\u0633\u062c\u0651\u0644 \u0627\u0644\u062f\u062e\u0648\u0644 \u0628\u062d\u0633\u0627\u0628 \u0644\u062a\u064f\u062f\u0631\u062c \u0641\u064a \u0627\u0644\u062a\u0631\u062a\u064a\u0628.", "\u0930\u0948\u0902\u0915 \u092a\u093e\u0928\u0947 \u0915\u0947 \u0932\u093f\u090f \u0916\u093e\u0924\u0947 \u0938\u0947 \u0932\u0949\u0917 \u0907\u0928 \u0915\u0930\u0947\u0902\u0964",
            "S\u0131ralamaya girmek i\u00e7in bir hesapla giri\u015f yap\u0131n.", "Log in met een account om gerangschikt te worden.", "Zaloguj si\u0119 na konto, aby znale\u017a\u0107 si\u0119 w rankingu.", "Masuk dengan akun agar masuk peringkat.",
            "\u0110\u0103ng nh\u1eadp b\u1eb1ng t\u00e0i kho\u1ea3n \u0111\u1ec3 \u0111\u01b0\u1ee3c x\u1ebfp h\u1ea1ng.", "\u0e40\u0e02\u0e49\u0e32\u0e2a\u0e39\u0e48\u0e23\u0e30\u0e1a\u0e1a\u0e14\u0e49\u0e27\u0e22\u0e1a\u0e31\u0e0d\u0e0a\u0e35\u0e40\u0e1e\u0e37\u0e48\u0e2d\u0e43\u0e2b\u0e49\u0e15\u0e34\u0e14\u0e2d\u0e31\u0e19\u0e14\u0e31\u0e1a", "Logga in med ett konto f\u00f6r att bli rankad.");
        add("Win or draw a game today to enter the ranking.",
            "Manalo o makipag-draw ngayon para makapasok sa ranggo.", "Gana o empata una partida hoy para entrar en la clasificaci\u00f3n.", "Gagnez ou faites match nul aujourd'hui pour entrer au classement.", "Gewinne oder remisiere heute ein Spiel, um in die Rangliste zu kommen.",
            "\u4eca\u65e51\u5c40\u52dd\u3064\u304b\u5f15\u304d\u5206\u3051\u308b\u3068\u30e9\u30f3\u30ad\u30f3\u30b0\u306b\u5165\u308c\u307e\u3059\u3002", "Vinci o pareggia una partita oggi per entrare in classifica.", "Ven\u00e7a ou empate uma partida hoje para entrar no ranking.", "\u0412\u044b\u0438\u0433\u0440\u0430\u0439\u0442\u0435 \u0438\u043b\u0438 \u0441\u044b\u0433\u0440\u0430\u0439\u0442\u0435 \u0432\u043d\u0438\u0447\u044c\u044e \u0441\u0435\u0433\u043e\u0434\u043d\u044f, \u0447\u0442\u043e\u0431\u044b \u043f\u043e\u043f\u0430\u0441\u0442\u044c \u0432 \u0440\u0435\u0439\u0442\u0438\u043d\u0433.",
            "\u4eca\u5929\u8d62\u4e00\u5c40\u6216\u548c\u4e00\u5c40\u5373\u53ef\u8fdb\u5165\u6392\u540d\u3002", "\uc624\ub298 \uac8c\uc784\uc5d0\uc11c \uc774\uae30\uac70\ub098 \ube44\uae30\uba74 \uc21c\uc704\uc5d0 \uc9c4\uc785\ud569\ub2c8\ub2e4.", "\u0627\u0631\u0628\u062d \u0623\u0648 \u062a\u0639\u0627\u062f\u0644 \u0641\u064a \u0644\u0639\u0628\u0629 \u0627\u0644\u064a\u0648\u0645 \u0644\u062a\u062f\u062e\u0644 \u0627\u0644\u062a\u0631\u062a\u064a\u0628.", "\u0930\u0948\u0902\u0915\u093f\u0902\u0917 \u092e\u0947\u0902 \u0906\u0928\u0947 \u0915\u0947 \u0932\u093f\u090f \u0906\u091c \u090f\u0915 \u0916\u0947\u0932 \u091c\u0940\u0924\u0947\u0902 \u092f\u093e \u0921\u094d\u0930\u0949 \u0916\u0947\u0932\u0947\u0902\u0964",
            "S\u0131ralamaya girmek i\u00e7in bug\u00fcn bir oyun kazan\u0131n veya berabere bitirin.", "Win of speel vandaag gelijk om op de ranglijst te komen.", "Wygraj lub zremisuj dzi\u015b parti\u0119, aby wej\u015b\u0107 do rankingu.", "Menang atau seri hari ini untuk masuk peringkat.",
            "Th\u1eafng ho\u1eb7c h\u00f2a m\u1ed9t v\u00e1n h\u00f4m nay \u0111\u1ec3 v\u00e0o b\u1ea3ng x\u1ebfp h\u1ea1ng.", "\u0e0a\u0e19\u0e30\u0e2b\u0e23\u0e37\u0e2d\u0e40\u0e2a\u0e21\u0e2d\u0e27\u0e31\u0e19\u0e19\u0e35\u0e49\u0e40\u0e1e\u0e37\u0e48\u0e2d\u0e40\u0e02\u0e49\u0e32\u0e2a\u0e39\u0e48\u0e2d\u0e31\u0e19\u0e14\u0e31\u0e1a", "Vinn eller spela oavgjort idag f\u00f6r att komma med p\u00e5 rankingen.");
        add("Finish a game to get your rank.",
            "Tapusin ang isang laro para makuha ang iyong ranggo.", "Termina una partida para obtener tu posici\u00f3n.", "Terminez une partie pour obtenir votre rang.", "Beende ein Spiel, um deinen Rang zu erhalten.",
            "\u30b2\u30fc\u30e0\u3092\u7d42\u3048\u308b\u3068\u9806\u4f4d\u304c\u4ed8\u304d\u307e\u3059\u3002", "Finisci una partita per ottenere la tua posizione.", "Termine uma partida para obter sua posi\u00e7\u00e3o.", "\u0417\u0430\u0432\u0435\u0440\u0448\u0438\u0442\u0435 \u043f\u0430\u0440\u0442\u0438\u044e, \u0447\u0442\u043e\u0431\u044b \u043f\u043e\u043b\u0443\u0447\u0438\u0442\u044c \u043c\u0435\u0441\u0442\u043e.",
            "\u5b8c\u6210\u4e00\u5c40\u6e38\u620f\u5373\u53ef\u83b7\u5f97\u6392\u540d\u3002", "\uac8c\uc784\uc744 \ub9c8\uce58\uba74 \uc21c\uc704\uac00 \uc0dd\uae41\ub2c8\ub2e4.", "\u0623\u0646\u0647\u0650 \u0644\u0639\u0628\u0629 \u0644\u062a\u062d\u0635\u0644 \u0639\u0644\u0649 \u062a\u0631\u062a\u064a\u0628\u0643.", "\u0905\u092a\u0928\u0940 \u0930\u0948\u0902\u0915 \u092a\u093e\u0928\u0947 \u0915\u0947 \u0932\u093f\u090f \u090f\u0915 \u0916\u0947\u0932 \u092a\u0942\u0930\u093e \u0915\u0930\u0947\u0902\u0964",
            "S\u0131ran\u0131z\u0131 almak i\u00e7in bir oyunu bitirin.", "Maak een spel af om je positie te krijgen.", "Zako\u0144cz parti\u0119, aby zdoby\u0107 pozycj\u0119.", "Selesaikan satu permainan untuk mendapat peringkat.",
            "Ho\u00e0n th\u00e0nh m\u1ed9t v\u00e1n \u0111\u1ec3 c\u00f3 th\u1ee9 h\u1ea1ng.", "\u0e40\u0e25\u0e48\u0e19\u0e40\u0e01\u0e21\u0e43\u0e2b\u0e49\u0e08\u0e1a\u0e40\u0e1e\u0e37\u0e48\u0e2d\u0e23\u0e31\u0e1a\u0e2d\u0e31\u0e19\u0e14\u0e31\u0e1a", "Avsluta ett parti f\u00f6r att f\u00e5 din placering.");
        add("You finished #%s on the daily leaderboard!",
            "Nakapuwesto ka sa #%s sa pang-araw-araw na leaderboard!", "\u00a1Terminaste en el puesto #%s de la clasificaci\u00f3n diaria!", "Vous avez termin\u00e9 n\u00b0 %s au classement quotidien !", "Du bist auf Platz %s der Tagesrangliste gelandet!",
            "\u30c7\u30a4\u30ea\u30fc\u30e9\u30f3\u30ad\u30f3\u30b0\u3067%s\u4f4d\u306b\u306a\u308a\u307e\u3057\u305f\uff01", "Hai chiuso al #%s nella classifica giornaliera!", "Voc\u00ea terminou em #%s no ranking di\u00e1rio!", "\u0412\u044b \u0437\u0430\u043d\u044f\u043b\u0438 %s-\u0435 \u043c\u0435\u0441\u0442\u043e \u0432 \u0434\u043d\u0435\u0432\u043d\u043e\u043c \u0440\u0435\u0439\u0442\u0438\u043d\u0433\u0435!",
            "\u4f60\u5728\u6bcf\u65e5\u6392\u884c\u699c\u4e2d\u6392\u540d\u7b2c%s\uff01", "\uc77c\uc77c \ub9ac\ub354\ubcf4\ub4dc\uc5d0\uc11c %s\uc704\ub97c \uae30\ub85d\ud588\uc2b5\ub2c8\ub2e4!", "\u0623\u0646\u0647\u064a\u062a\u064e \u0641\u064a \u0627\u0644\u0645\u0631\u0643\u0632 %s \u0641\u064a \u0644\u0648\u062d\u0629 \u0627\u0644\u0645\u062a\u0635\u062f\u0631\u064a\u0646 \u0627\u0644\u064a\u0648\u0645\u064a\u0629!", "\u0906\u092a \u0926\u0948\u0928\u093f\u0915 \u0932\u0940\u0921\u0930\u092c\u094b\u0930\u094d\u0921 \u092e\u0947\u0902 #%s \u092a\u0930 \u0930\u0939\u0947!",
            "G\u00fcnl\u00fck s\u0131ralamada %s. oldunuz!", "Je eindigde als #%s op de dagelijkse ranglijst!", "Zaj\u0105\u0142e\u015b %s. miejsce w rankingu dziennym!", "Kamu finis di peringkat #%s papan peringkat harian!",
            "B\u1ea1n \u0111\u1ea1t h\u1ea1ng %s tr\u00ean b\u1ea3ng x\u1ebfp h\u1ea1ng ng\u00e0y!", "\u0e04\u0e38\u0e13\u0e44\u0e14\u0e49\u0e2d\u0e31\u0e19\u0e14\u0e31\u0e1a %s \u0e43\u0e19\u0e25\u0e35\u0e14\u0e40\u0e14\u0e2d\u0e23\u0e4c\u0e1a\u0e2d\u0e23\u0e4c\u0e14\u0e23\u0e32\u0e22\u0e27\u0e31\u0e19!", "Du slutade p\u00e5 plats %s p\u00e5 dagliga topplistan!");
        add("You placed in the top 10 on %s daily leaderboards!",
            "Pumasok ka sa top 10 sa %s pang-araw-araw na leaderboard!", "\u00a1Entraste en el top 10 de %s clasificaciones diarias!", "Vous \u00eates entr\u00e9 dans le top 10 de %s classements quotidiens !", "Du warst in %s Tagesranglisten in den Top 10!",
            "%s\u56de\u306e\u30c7\u30a4\u30ea\u30fc\u30e9\u30f3\u30ad\u30f3\u30b0\u3067\u30c8\u30c3\u30d710\u5165\u308a\u3057\u307e\u3057\u305f\uff01", "Sei entrato nella top 10 di %s classifiche giornaliere!", "Voc\u00ea ficou no top 10 em %s rankings di\u00e1rios!", "\u0412\u044b \u0432\u043e\u0448\u043b\u0438 \u0432 \u0442\u043e\u043f-10 \u0432 %s \u0434\u043d\u0435\u0432\u043d\u044b\u0445 \u0440\u0435\u0439\u0442\u0438\u043d\u0433\u0430\u0445!",
            "\u4f60\u5728%s\u4e2a\u6bcf\u65e5\u6392\u884c\u699c\u4e2d\u8fdb\u5165\u4e86\u524d\u5341\uff01", "\uc77c\uc77c \ub9ac\ub354\ubcf4\ub4dc %s\uacf3\uc5d0\uc11c \uc0c1\uc704 10\uc704\uc5d0 \ub4e4\uc5c8\uc2b5\ub2c8\ub2e4!", "\u062f\u062e\u0644\u062a\u064e \u0636\u0645\u0646 \u0623\u0641\u0636\u0644 10 \u0641\u064a %s \u0645\u0646 \u0644\u0648\u062d\u0627\u062a \u0627\u0644\u0645\u062a\u0635\u062f\u0631\u064a\u0646 \u0627\u0644\u064a\u0648\u0645\u064a\u0629!", "\u0906\u092a %s \u0926\u0948\u0928\u093f\u0915 \u0932\u0940\u0921\u0930\u092c\u094b\u0930\u094d\u0921 \u092e\u0947\u0902 \u091f\u0949\u092a 10 \u092e\u0947\u0902 \u0930\u0939\u0947!",
            "%s g\u00fcnl\u00fck s\u0131ralamada ilk 10'a girdiniz!", "Je stond in de top 10 van %s dagelijkse ranglijsten!", "Znalaz\u0142e\u015b si\u0119 w top 10 w %s rankingach dziennych!", "Kamu masuk 10 besar di %s papan peringkat harian!",
            "B\u1ea1n l\u1ecdt top 10 \u1edf %s b\u1ea3ng x\u1ebfp h\u1ea1ng ng\u00e0y!", "\u0e04\u0e38\u0e13\u0e15\u0e34\u0e14 10 \u0e2d\u0e31\u0e19\u0e14\u0e31\u0e1a\u0e41\u0e23\u0e01\u0e43\u0e19 %s \u0e25\u0e35\u0e14\u0e40\u0e14\u0e2d\u0e23\u0e4c\u0e1a\u0e2d\u0e23\u0e4c\u0e14\u0e23\u0e32\u0e22\u0e27\u0e31\u0e19!", "Du hamnade bland de 10 b\u00e4sta p\u00e5 %s dagliga topplistor!");
        add("Reward: +%s diamonds   (total %s)",
            "Gantimpala: +%s diamond   (kabuuan %s)", "Recompensa: +%s diamantes   (total %s)", "R\u00e9compense : +%s diamants   (total %s)", "Belohnung: +%s Diamanten   (gesamt %s)",
            "\u5831\u916c: +%s \u30c0\u30a4\u30e4\u30e2\u30f3\u30c9   (\u5408\u8a08 %s)", "Premio: +%s diamanti   (totale %s)", "Recompensa: +%s diamantes   (total %s)", "\u041d\u0430\u0433\u0440\u0430\u0434\u0430: +%s \u0430\u043b\u043c\u0430\u0437\u043e\u0432   (\u0432\u0441\u0435\u0433\u043e %s)",
            "\u5956\u52b1\uff1a+%s \u94bb\u77f3   \uff08\u5171 %s\uff09", "\ubcf4\uc0c1: \ub2e4\uc774\uc544\ubaac\ub4dc +%s   (\ucd1d %s)", "\u0627\u0644\u0645\u0643\u0627\u0641\u0623\u0629: +%s \u0645\u0627\u0633\u0629   (\u0627\u0644\u0645\u062c\u0645\u0648\u0639 %s)", "\u0907\u0928\u093e\u092e: +%s \u0939\u0940\u0930\u0947   (\u0915\u0941\u0932 %s)",
            "\u00d6d\u00fcl: +%s elmas   (toplam %s)", "Beloning: +%s diamanten   (totaal %s)", "Nagroda: +%s diament\u00f3w   (razem %s)", "Hadiah: +%s berlian   (total %s)",
            "Ph\u1ea7n th\u01b0\u1edfng: +%s kim c\u01b0\u01a1ng   (t\u1ed5ng %s)", "\u0e23\u0e32\u0e07\u0e27\u0e31\u0e25: +%s \u0e40\u0e1e\u0e0a\u0e23   (\u0e23\u0e27\u0e21 %s)", "Bel\u00f6ning: +%s diamanter   (totalt %s)");
        add("Choose match type",
            "Piliin ang uri ng laban", "Elige el tipo de partida", "Choisissez le type de partie", "W\u00e4hle die Spielart",
            "\u5bfe\u6226\u30bf\u30a4\u30d7\u3092\u9078\u307c\u3046", "Scegli il tipo di partita", "Escolha o tipo de partida", "\u0412\u044b\u0431\u0435\u0440\u0438\u0442\u0435 \u0442\u0438\u043f \u043c\u0430\u0442\u0447\u0430",
            "\u9009\u62e9\u5bf9\u6218\u7c7b\u578b", "\ub300\uad6d \uc720\ud615\uc744 \uc120\ud0dd\ud558\uc138\uc694", "\u0627\u062e\u062a\u0631 \u0646\u0648\u0639 \u0627\u0644\u0645\u0628\u0627\u0631\u0627\u0629", "\u092e\u0948\u091a \u0915\u093e \u092a\u094d\u0930\u0915\u093e\u0930 \u091a\u0941\u0928\u0947\u0902",
            "Ma\u00e7 t\u00fcr\u00fcn\u00fc se\u00e7", "Kies het speltype", "Wybierz typ meczu", "Pilih jenis pertandingan",
            "Ch\u1ecdn lo\u1ea1i tr\u1eadn \u0111\u1ea5u", "\u0e40\u0e25\u0e37\u0e2d\u0e01\u0e1b\u0e23\u0e30\u0e40\u0e20\u0e17\u0e01\u0e32\u0e23\u0e41\u0e02\u0e48\u0e07", "V\u00e4lj matchtyp");
        add("Play with a friend or find a rival online",
            "Maglaro kasama ang kaibigan o maghanap ng karibal online", "Juega con un amigo o busca un rival en l\u00ednea", "Jouez avec un ami ou trouvez un rival en ligne", "Spiele mit einem Freund oder finde online einen Rivalen",
            "\u53cb\u9054\u3068\u904a\u3076\u304b\u3001\u30aa\u30f3\u30e9\u30a4\u30f3\u3067\u30e9\u30a4\u30d0\u30eb\u3092\u63a2\u305d\u3046", "Gioca con un amico o trova un rivale online", "Jogue com um amigo ou encontre um rival online", "\u0418\u0433\u0440\u0430\u0439\u0442\u0435 \u0441 \u0434\u0440\u0443\u0433\u043e\u043c \u0438\u043b\u0438 \u043d\u0430\u0439\u0434\u0438\u0442\u0435 \u0441\u043e\u043f\u0435\u0440\u043d\u0438\u043a\u0430 \u043e\u043d\u043b\u0430\u0439\u043d",
            "\u4e0e\u670b\u53cb\u5bf9\u6218\uff0c\u6216\u5728\u7ebf\u5bfb\u627e\u5bf9\u624b", "\uce5c\uad6c\uc640 \ud568\uaed8 \ud558\uac70\ub098 \uc628\ub77c\uc778\uc5d0\uc11c \ub77c\uc774\ubc8c\uc744 \ucc3e\uc544\ubcf4\uc138\uc694", "\u0627\u0644\u0639\u0628 \u0645\u0639 \u0635\u062f\u064a\u0642 \u0623\u0648 \u0627\u0628\u062d\u062b \u0639\u0646 \u0645\u0646\u0627\u0641\u0633 \u0639\u0628\u0631 \u0627\u0644\u0625\u0646\u062a\u0631\u0646\u062a", "\u0926\u094b\u0938\u094d\u0924 \u0915\u0947 \u0938\u093e\u0925 \u0916\u0947\u0932\u0947\u0902 \u092f\u093e \u0911\u0928\u0932\u093e\u0907\u0928 \u092a\u094d\u0930\u0924\u093f\u0926\u094d\u0935\u0902\u0926\u094d\u0935\u0940 \u0916\u094b\u091c\u0947\u0902",
            "Bir arkada\u015f\u0131nla oyna ya da \u00e7evrimi\u00e7i rakip bul", "Speel met een vriend of zoek online een rivaal", "Zagraj z przyjacielem lub znajd\u017a rywala online", "Main bersama teman atau cari lawan secara online",
            "Ch\u01a1i v\u1edbi b\u1ea1n b\u00e8 ho\u1eb7c t\u00ecm \u0111\u1ed1i th\u1ee7 tr\u1ef1c tuy\u1ebfn", "\u0e40\u0e25\u0e48\u0e19\u0e01\u0e31\u0e1a\u0e40\u0e1e\u0e37\u0e48\u0e2d\u0e19\u0e2b\u0e23\u0e37\u0e2d\u0e2b\u0e32\u0e04\u0e39\u0e48\u0e41\u0e02\u0e48\u0e07\u0e2d\u0e2d\u0e19\u0e44\u0e25\u0e19\u0e4c", "Spela med en v\u00e4n eller hitta en rival online");
        add("Local player",
            "Lokal na manlalaro", "Jugador local", "Joueur local", "Lokaler Spieler",
            "\u30ed\u30fc\u30ab\u30eb\u30d7\u30ec\u30a4\u30e4\u30fc", "Giocatore locale", "Jogador local", "\u041b\u043e\u043a\u0430\u043b\u044c\u043d\u044b\u0439 \u0438\u0433\u0440\u043e\u043a",
            "\u672c\u5730\u73a9\u5bb6", "\ub85c\uceec \ud50c\ub808\uc774\uc5b4", "\u0644\u0627\u0639\u0628 \u0645\u062d\u0644\u064a", "\u0938\u094d\u0925\u093e\u0928\u0940\u092f \u0916\u093f\u0932\u093e\u0921\u093c\u0940",
            "Yerel oyuncu", "Lokale speler", "Gracz lokalny", "Pemain lokal",
            "Ng\u01b0\u1eddi ch\u01a1i c\u1ee5c b\u1ed9", "\u0e1c\u0e39\u0e49\u0e40\u0e25\u0e48\u0e19\u0e43\u0e19\u0e40\u0e04\u0e23\u0e37\u0e48\u0e2d\u0e07", "Lokal spelare");
        add("Two players share this device and take turns.",
            "Dalawang manlalaro ang magbabahagi ng device na ito at salitan sa paglalaro.", "Dos jugadores comparten este dispositivo y juegan por turnos.", "Deux joueurs partagent cet appareil et jouent \u00e0 tour de r\u00f4le.", "Zwei Spieler teilen sich dieses Ger\u00e4t und ziehen abwechselnd.",
            "2\u4eba\u3067\u3053\u306e\u7aef\u672b\u3092\u5171\u6709\u3057\u3066\u4ea4\u4e92\u306b\u6307\u3057\u307e\u3059\u3002", "Due giocatori condividono questo dispositivo e giocano a turno.", "Dois jogadores compartilham este dispositivo e jogam em turnos.", "\u0414\u0432\u043e\u0435 \u0438\u0433\u0440\u043e\u043a\u043e\u0432 \u0438\u0433\u0440\u0430\u044e\u0442 \u043d\u0430 \u043e\u0434\u043d\u043e\u043c \u0443\u0441\u0442\u0440\u043e\u0439\u0441\u0442\u0432\u0435 \u043f\u043e \u043e\u0447\u0435\u0440\u0435\u0434\u0438.",
            "\u4e24\u4f4d\u73a9\u5bb6\u5171\u7528\u6b64\u8bbe\u5907\uff0c\u8f6e\u6d41\u8d70\u68cb\u3002", "\ub450 \uba85\uc774 \uc774 \uae30\uae30\ub97c \ud568\uaed8 \uc0ac\uc6a9\ud558\uba70 \ubc88\uac08\uc544 \ub461\ub2c8\ub2e4.", "\u064a\u062a\u0634\u0627\u0631\u0643 \u0644\u0627\u0639\u0628\u0627\u0646 \u0647\u0630\u0627 \u0627\u0644\u062c\u0647\u0627\u0632 \u0648\u064a\u062a\u0646\u0627\u0648\u0628\u0627\u0646 \u0639\u0644\u0649 \u0627\u0644\u0644\u0639\u0628.", "\u0926\u094b \u0916\u093f\u0932\u093e\u0921\u093c\u0940 \u0907\u0938 \u0921\u093f\u0935\u093e\u0907\u0938 \u0915\u094b \u0938\u093e\u091d\u093e \u0915\u0930\u0915\u0947 \u092c\u093e\u0930\u0940-\u092c\u093e\u0930\u0940 \u0938\u0947 \u0916\u0947\u0932\u0924\u0947 \u0939\u0948\u0902\u0964",
            "\u0130ki oyuncu bu cihaz\u0131 payla\u015f\u0131r ve s\u0131rayla oynar.", "Twee spelers delen dit apparaat en spelen om de beurt.", "Dw\u00f3ch graczy dzieli to urz\u0105dzenie i gra na zmian\u0119.", "Dua pemain berbagi perangkat ini dan bermain bergiliran.",
            "Hai ng\u01b0\u1eddi ch\u01a1i d\u00f9ng chung thi\u1ebft b\u1ecb n\u00e0y v\u00e0 thay phi\u00ean nhau \u0111i.", "\u0e1c\u0e39\u0e49\u0e40\u0e25\u0e48\u0e19\u0e2a\u0e2d\u0e07\u0e04\u0e19\u0e43\u0e0a\u0e49\u0e2d\u0e38\u0e1b\u0e01\u0e23\u0e13\u0e4c\u0e40\u0e04\u0e23\u0e37\u0e48\u0e2d\u0e07\u0e19\u0e35\u0e49\u0e23\u0e48\u0e27\u0e21\u0e01\u0e31\u0e19\u0e41\u0e25\u0e30\u0e1c\u0e25\u0e31\u0e14\u0e01\u0e31\u0e19\u0e40\u0e14\u0e34\u0e19", "Tv\u00e5 spelare delar den h\u00e4r enheten och turas om.");
        add("Same device",
            "Parehong device", "Mismo dispositivo", "M\u00eame appareil", "Gleiches Ger\u00e4t",
            "\u540c\u3058\u7aef\u672b", "Stesso dispositivo", "Mesmo dispositivo", "\u041e\u0434\u043d\u043e \u0443\u0441\u0442\u0440\u043e\u0439\u0441\u0442\u0432\u043e",
            "\u540c\u4e00\u8bbe\u5907", "\uac19\uc740 \uae30\uae30", "\u0646\u0641\u0633 \u0627\u0644\u062c\u0647\u0627\u0632", "\u090f\u0915 \u0939\u0940 \u0921\u093f\u0935\u093e\u0907\u0938",
            "Ayn\u0131 cihaz", "Zelfde apparaat", "To samo urz\u0105dzenie", "Perangkat sama",
            "C\u00f9ng thi\u1ebft b\u1ecb", "\u0e2d\u0e38\u0e1b\u0e01\u0e23\u0e13\u0e4c\u0e40\u0e14\u0e35\u0e22\u0e27\u0e01\u0e31\u0e19", "Samma enhet");
        add("Global player",
            "Pandaigdigang manlalaro", "Jugador global", "Joueur mondial", "Globaler Spieler",
            "\u30b0\u30ed\u30fc\u30d0\u30eb\u30d7\u30ec\u30a4\u30e4\u30fc", "Giocatore globale", "Jogador global", "\u0413\u043b\u043e\u0431\u0430\u043b\u044c\u043d\u044b\u0439 \u0438\u0433\u0440\u043e\u043a",
            "\u5168\u7403\u73a9\u5bb6", "\uae00\ub85c\ubc8c \ud50c\ub808\uc774\uc5b4", "\u0644\u0627\u0639\u0628 \u0639\u0627\u0644\u0645\u064a", "\u0935\u0948\u0936\u094d\u0935\u093f\u0915 \u0916\u093f\u0932\u093e\u0921\u093c\u0940",
            "K\u00fcresel oyuncu", "Wereldwijde speler", "Gracz globalny", "Pemain global",
            "Ng\u01b0\u1eddi ch\u01a1i to\u00e0n c\u1ea7u", "\u0e1c\u0e39\u0e49\u0e40\u0e25\u0e48\u0e19\u0e17\u0e31\u0e48\u0e27\u0e42\u0e25\u0e01", "Global spelare");
        add("Get matched with a player from anywhere in the world.",
            "Makipaglaro sa isang manlalaro mula saanman sa mundo.", "Empar\u00e9jate con un jugador de cualquier parte del mundo.", "Soyez jumel\u00e9 avec un joueur du monde entier.", "Lass dich mit einem Spieler von \u00fcberall auf der Welt zusammenbringen.",
            "\u4e16\u754c\u4e2d\u306e\u30d7\u30ec\u30a4\u30e4\u30fc\u3068\u30de\u30c3\u30c1\u30f3\u30b0\u3057\u307e\u3059\u3002", "Vieni abbinato a un giocatore da qualsiasi parte del mondo.", "Seja pareado com um jogador de qualquer lugar do mundo.", "\u041d\u0430\u0439\u0434\u0438\u0442\u0435 \u0441\u043e\u043f\u0435\u0440\u043d\u0438\u043a\u0430 \u0438\u0437 \u043b\u044e\u0431\u043e\u0439 \u0442\u043e\u0447\u043a\u0438 \u043c\u0438\u0440\u0430.",
            "\u4e0e\u4e16\u754c\u5404\u5730\u7684\u73a9\u5bb6\u5339\u914d\u5bf9\u6218\u3002", "\uc804 \uc138\uacc4 \uc5b4\ub514\uc11c\ub4e0 \ud50c\ub808\uc774\uc5b4\uc640 \ub9e4\uce6d\ub429\ub2c8\ub2e4.", "\u0627\u0644\u0644\u0639\u0628 \u0645\u0639 \u0644\u0627\u0639\u0628 \u0645\u0646 \u0623\u064a \u0645\u0643\u0627\u0646 \u0641\u064a \u0627\u0644\u0639\u0627\u0644\u0645.", "\u0926\u0941\u0928\u093f\u092f\u093e \u092e\u0947\u0902 \u0915\u0939\u0940\u0902 \u0938\u0947 \u092d\u0940 \u0915\u093f\u0938\u0940 \u0916\u093f\u0932\u093e\u0921\u093c\u0940 \u0938\u0947 \u092e\u0948\u091a \u092a\u093e\u090f\u0901\u0964",
            "D\u00fcnyan\u0131n her yerinden bir oyuncuyla e\u015fle\u015f.", "Word gekoppeld aan een speler van overal ter wereld.", "Zosta\u0144 po\u0142\u0105czony z graczem z dowolnego miejsca na \u015bwiecie.", "Dicocokkan dengan pemain dari mana saja di dunia.",
            "Gh\u00e9p c\u1eb7p v\u1edbi ng\u01b0\u1eddi ch\u01a1i t\u1eeb kh\u1eafp n\u01a1i tr\u00ean th\u1ebf gi\u1edbi.", "\u0e08\u0e31\u0e1a\u0e04\u0e39\u0e48\u0e01\u0e31\u0e1a\u0e1c\u0e39\u0e49\u0e40\u0e25\u0e48\u0e19\u0e08\u0e32\u0e01\u0e17\u0e38\u0e01\u0e21\u0e38\u0e21\u0e42\u0e25\u0e01", "Matcha med en spelare var som helst i v\u00e4rlden.");
        add("Online",
            "Online", "En l\u00ednea", "En ligne", "Online",
            "\u30aa\u30f3\u30e9\u30a4\u30f3", "Online", "Online", "\u041e\u043d\u043b\u0430\u0439\u043d",
            "\u5728\u7ebf", "\uc628\ub77c\uc778", "\u0639\u0628\u0631 \u0627\u0644\u0625\u0646\u062a\u0631\u0646\u062a", "\u0911\u0928\u0932\u093e\u0907\u0928",
            "\u00c7evrimi\u00e7i", "Online", "Online", "Online",
            "Tr\u1ef1c tuy\u1ebfn", "\u0e2d\u0e2d\u0e19\u0e44\u0e25\u0e19\u0e4c", "Online");
        add("White player name:",
            "Pangalan ng manlalarong Puti:", "Nombre del jugador blanco:", "Nom du joueur blanc :", "Name des wei\u00dfen Spielers:",
            "\u767d\u756a\u30d7\u30ec\u30a4\u30e4\u30fc\u540d:", "Nome del giocatore bianco:", "Nome do jogador branco:", "\u0418\u043c\u044f \u0438\u0433\u0440\u043e\u043a\u0430 \u0431\u0435\u043b\u044b\u043c\u0438:",
            "\u767d\u65b9\u73a9\u5bb6\u540d\u79f0\uff1a", "\ubc31 \ud50c\ub808\uc774\uc5b4 \uc774\ub984:", "\u0627\u0633\u0645 \u0627\u0644\u0644\u0627\u0639\u0628 \u0627\u0644\u0623\u0628\u064a\u0636:", "\u0938\u092b\u093c\u0947\u0926 \u0916\u093f\u0932\u093e\u0921\u093c\u0940 \u0915\u093e \u0928\u093e\u092e:",
            "Beyaz oyuncunun ad\u0131:", "Naam van de witspeler:", "Nazwa gracza bia\u0142ych:", "Nama pemain putih:",
            "T\u00ean ng\u01b0\u1eddi ch\u01a1i qu\u00e2n tr\u1eafng:", "\u0e0a\u0e37\u0e48\u0e2d\u0e1c\u0e39\u0e49\u0e40\u0e25\u0e48\u0e19\u0e1d\u0e48\u0e32\u0e22\u0e02\u0e32\u0e27:", "Vit spelares namn:");
        add("Black player name:",
            "Pangalan ng manlalarong Itim:", "Nombre del jugador negro:", "Nom du joueur noir :", "Name des schwarzen Spielers:",
            "\u9ed2\u756a\u30d7\u30ec\u30a4\u30e4\u30fc\u540d:", "Nome del giocatore nero:", "Nome do jogador preto:", "\u0418\u043c\u044f \u0438\u0433\u0440\u043e\u043a\u0430 \u0447\u0451\u0440\u043d\u044b\u043c\u0438:",
            "\u9ed1\u65b9\u73a9\u5bb6\u540d\u79f0\uff1a", "\ud751 \ud50c\ub808\uc774\uc5b4 \uc774\ub984:", "\u0627\u0633\u0645 \u0627\u0644\u0644\u0627\u0639\u0628 \u0627\u0644\u0623\u0633\u0648\u062f:", "\u0915\u093e\u0932\u0947 \u0916\u093f\u0932\u093e\u0921\u093c\u0940 \u0915\u093e \u0928\u093e\u092e:",
            "Siyah oyuncunun ad\u0131:", "Naam van de zwartspeler:", "Nazwa gracza czarnych:", "Nama pemain hitam:",
            "T\u00ean ng\u01b0\u1eddi ch\u01a1i qu\u00e2n \u0111en:", "\u0e0a\u0e37\u0e48\u0e2d\u0e1c\u0e39\u0e49\u0e40\u0e25\u0e48\u0e19\u0e1d\u0e48\u0e32\u0e22\u0e14\u0e33:", "Svart spelares namn:");
        add("Local match",
            "Lokal na laban", "Partida local", "Partie locale", "Lokale Partie",
            "\u30ed\u30fc\u30ab\u30eb\u5bfe\u6226", "Partita locale", "Partida local", "\u041b\u043e\u043a\u0430\u043b\u044c\u043d\u0430\u044f \u043f\u0430\u0440\u0442\u0438\u044f",
            "\u672c\u5730\u5bf9\u5c40", "\ub85c\uceec \ub300\uad6d", "\u0645\u0628\u0627\u0631\u0627\u0629 \u0645\u062d\u0644\u064a\u0629", "\u0938\u094d\u0925\u093e\u0928\u0940\u092f \u092e\u0948\u091a",
            "Yerel ma\u00e7", "Lokale partij", "Mecz lokalny", "Pertandingan lokal",
            "Tr\u1eadn \u0111\u1ea5u c\u1ee5c b\u1ed9", "\u0e41\u0e21\u0e15\u0e0a\u0e4c\u0e43\u0e19\u0e40\u0e04\u0e23\u0e37\u0e48\u0e2d\u0e07", "Lokal match");
        add("Player 1",
            "Manlalaro 1", "Jugador 1", "Joueur 1", "Spieler 1",
            "\u30d7\u30ec\u30a4\u30e4\u30fc1", "Giocatore 1", "Jogador 1", "\u0418\u0433\u0440\u043e\u043a 1",
            "\u73a9\u5bb61", "\ud50c\ub808\uc774\uc5b4 1", "\u0627\u0644\u0644\u0627\u0639\u0628 1", "\u0916\u093f\u0932\u093e\u0921\u093c\u0940 1",
            "Oyuncu 1", "Speler 1", "Gracz 1", "Pemain 1",
            "Ng\u01b0\u1eddi ch\u01a1i 1", "\u0e1c\u0e39\u0e49\u0e40\u0e25\u0e48\u0e19 1", "Spelare 1");
        add("Player 2",
            "Manlalaro 2", "Jugador 2", "Joueur 2", "Spieler 2",
            "\u30d7\u30ec\u30a4\u30e4\u30fc2", "Giocatore 2", "Jogador 2", "\u0418\u0433\u0440\u043e\u043a 2",
            "\u73a9\u5bb62", "\ud50c\ub808\uc774\uc5b4 2", "\u0627\u0644\u0644\u0627\u0639\u0628 2", "\u0916\u093f\u0932\u093e\u0921\u093c\u0940 2",
            "Oyuncu 2", "Speler 2", "Gracz 2", "Pemain 2",
            "Ng\u01b0\u1eddi ch\u01a1i 2", "\u0e1c\u0e39\u0e49\u0e40\u0e25\u0e48\u0e19 2", "Spelare 2");
        add("Guest",
            "Bisita", "Invitado", "Invit\u00e9", "Gast",
            "\u30b2\u30b9\u30c8", "Ospite", "Convidado", "\u0413\u043e\u0441\u0442\u044c",
            "\u8bbf\u5ba2", "\uac8c\uc2a4\ud2b8", "\u0636\u064a\u0641", "\u0905\u0924\u093f\u0925\u093f",
            "Misafir", "Gast", "Go\u015b\u0107", "Tamu",
            "Kh\u00e1ch", "\u0e1c\u0e39\u0e49\u0e40\u0e22\u0e35\u0e48\u0e22\u0e21\u0e0a\u0e21", "G\u00e4st");
        add("OK",
            "OK", "Aceptar", "OK", "OK",
            "OK", "OK", "OK", "\u041e\u041a",
            "\u786e\u5b9a", "\ud655\uc778", "\u0645\u0648\u0627\u0641\u0642", "\u0920\u0940\u0915 \u0939\u0948",
            "Tamam", "OK", "OK", "OK",
            "OK", "\u0e15\u0e01\u0e25\u0e07", "OK");
    }
}