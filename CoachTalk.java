import java.util.*;

/**
 * CoachTalk - what the coach says in "Play a Coach" games, and the opening name shown under the bubble.
 * Pure text logic (works from SAN strings only), so it needs nothing from Chess.java.
 */
public final class CoachTalk {
    private CoachTalk() {}

    // ---------------------------------------------------------------- openings
    private static final Map<String, String> OPENINGS = new LinkedHashMap<>();
    private static void o(String moves, String name) { OPENINGS.put(moves, name); }
    static {
        o("e4", "King's Pawn Game");
        o("e4 e5", "King's Pawn Game: Open Game");
        o("e4 e5 Nf3", "King's Knight Opening");
        o("e4 e5 Nf3 Nc6", "King's Knight Opening: Normal Variation");
        o("e4 e5 Nf3 Nc6 Bb5", "Ruy Lopez");
        o("e4 e5 Nf3 Nc6 Bc4", "Italian Game");
        o("e4 e5 Nf3 Nc6 d4", "Scotch Game");
        o("e4 e5 Nf3 Nf6", "Petrov's Defense");
        o("e4 e5 Bc4", "Bishop's Opening");
        o("e4 e5 f4", "King's Gambit");
        o("e4 c5", "Sicilian Defense");
        o("e4 e6", "French Defense");
        o("e4 c6", "Caro-Kann Defense");
        o("e4 d5", "Scandinavian Defense");
        o("e4 d6", "Pirc Defense");
        o("e4 Nf6", "Alekhine's Defense");
        o("d4", "Queen's Pawn Game");
        o("d4 d5", "Queen's Pawn Game: Closed Game");
        o("d4 d5 c4", "Queen's Gambit");
        o("d4 d5 c4 e6", "Queen's Gambit Declined");
        o("d4 d5 c4 dxc4", "Queen's Gambit Accepted");
        o("d4 Nf6", "Indian Defense");
        o("d4 Nf6 c4 g6", "King's Indian Defense");
        o("c4", "English Opening");
        o("c4 e5", "English Opening: Reversed Sicilian");
        o("Nf3", "R\u00e9ti Opening");
        o("Nf3 d5", "R\u00e9ti Opening");
        o("Nf3 d5 c4", "R\u00e9ti Opening: Queen's Gambit Reversed");
        o("g3", "Hungarian Opening");
        o("f4", "Bird's Opening");
        o("b3", "Nimzo-Larsen Attack");
        o("b4", "Polish Opening");
        o("Nc3", "Van Geest Opening");
    }

    private static String clean(String san) {
        return san.replace("+", "").replace("#", "").replace("!", "").replace("?", "");
    }

    /** Opening name for the moves played so far (longest known line), or null. */
    public static String opening(List<String> sans) {
        for (int k = Math.min(sans.size(), 8); k >= 1; k--) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < k; i++) { if (i > 0) sb.append(' '); sb.append(clean(sans.get(i))); }
            String name = OPENINGS.get(sb.toString());
            if (name != null) return Lang.tr(name);
        }
        return null;
    }

    // ---------------------------------------------------------------- move classification
    private static boolean castle(String s)  { return s.startsWith("O-O") || s.startsWith("0-0"); }
    private static boolean capture(String s) { return s.indexOf('x') >= 0; }
    private static boolean promo(String s)   { return s.indexOf('=') >= 0; }
    private static boolean isPiece(String s) { return "NBRQK".indexOf(s.charAt(0)) >= 0; }
    private static boolean centerPawn(String s) { return !isPiece(s) && (s.charAt(0) == 'd' || s.charAt(0) == 'e'); }

    private static String pick(int ply, String... options) { return options[ply % options.length]; }

    // ---------------------------------------------------------------- what you played
    private static final Map<String, String> HUMAN_FIRST = Map.of(
        "e4",  "e4 is the most popular first move. It grabs the center and opens lines for your queen and bishop.",
        "d4",  "d4 grabs the center and opens the road for your queen's bishop.",
        "Nf3", "Nf3 develops a knight and eyes e5. A flexible, fun way to open.",
        "c4",  "c4 fights for the d5 square from the side. That's the English Opening.",
        "g3",  "g3 prepares to fianchet your bishop on a long diagonal.",
        "b3",  "b3 prepares to fianchet your bishop and pressure the long diagonal.");

    /** Comment on the move the player just made. All text goes through Lang, so it follows the chosen language. */
    public static String forHuman(String san, int ply, boolean check) {
        san = clean(san);
        if (ply == 1 && HUMAN_FIRST.containsKey(san)) return Lang.tr(HUMAN_FIRST.get(san));
        if (castle(san)) return Lang.tr("Castling! Your king is safer and your rook joins the game. Well done.");
        if (promo(san))  return Lang.tr("Promotion! Reaching the last rank turns a pawn into a powerful piece.");
        if (check)       return Lang.trf("%s is check! I have to deal with that right away.", san);
        if (capture(san)) return pick(ply,
            Lang.trf("%s takes material. Before you capture, make sure your piece is safe from my reply.", san),
            Lang.trf("%s wins a piece. Always check if I can recapture.", san));
        char c = san.charAt(0);
        if (c == 'N' || c == 'B') return pick(ply,
            Lang.tr("Good, you're developing a piece. Knights and bishops belong in the game early."),
            Lang.tr("Nice development. More active pieces means more options."));
        if (c == 'Q') return Lang.tr("Your queen is out. It's powerful, but watch for my pieces chasing it.");
        if (c == 'R') return Lang.tr("A rook move. Rooks love open files and the back rank.");
        if (c == 'K') return Lang.tr("A king move. Keep it safe; it is usually best tucked behind pawns.");
        if (centerPawn(san)) return pick(ply,
            Lang.tr("A central pawn move. Controlling the center gives your pieces room."),
            Lang.tr("Good, you're fighting for the center. That's key."));
        return Lang.tr("A pawn move on the wing. It gains space, but don't forget to develop your pieces.");
    }

    // ---------------------------------------------------------------- what the coach played
    private static final Map<String, String> COACH_FIRST = Map.ofEntries(
        Map.entry("d5",  "I'll aim to control the center, that's key."),
        Map.entry("e5",  "I'll mirror you and take my share of the center."),
        Map.entry("c5",  "I'm fighting for d4 from the side. That's the Sicilian idea."),
        Map.entry("e6",  "A solid reply. It prepares d5 and keeps my structure healthy."),
        Map.entry("c6",  "I'm preparing d5 with a very solid pawn structure."),
        Map.entry("Nf6", "I develop a knight and keep an eye on the center."),
        Map.entry("d6",  "A flexible, solid setup. I'll build my pieces behind it."),
        Map.entry("g6",  "I'm preparing to fianchetto my bishop."),
        Map.entry("Nc6", "I develop a piece toward the center."));

    /** Comment on the coach's own move. */
    public static String forCoach(String san, int ply, boolean check) {
        san = clean(san);
        if (ply == 2 && COACH_FIRST.containsKey(san)) return Lang.tr(COACH_FIRST.get(san));
        if (castle(san)) return Lang.tr("I'll castle now. My king gets safe and my rook joins in.");
        if (promo(san))  return Lang.tr("My pawn promotes! That's the power of reaching the last rank.");
        if (check)       return Lang.tr("Check! You'll need to answer that first.");
        if (capture(san)) return pick(ply,
            Lang.trf("%s: I took a piece. Make sure none of your pieces are left hanging.", san),
            Lang.trf("%s wins material for me. Keep an eye on what's protected.", san));
        char c = san.charAt(0);
        if (c == 'N') return pick(ply, Lang.tr("I'm developing my knight. Pieces first, then attack."), Lang.tr("My knight heads for the center, where it's strongest."));
        if (c == 'B') return pick(ply, Lang.tr("I'm developing my bishop to an active diagonal."), Lang.tr("My bishop comes out. More pieces in play is the idea."));
        if (c == 'Q') return Lang.tr("My queen steps out. I'll be careful not to let it get chased.");
        if (c == 'R') return Lang.tr("I'm putting my rook to work.");
        if (c == 'K') return Lang.tr("A small king move to improve my safety.");
        if (centerPawn(san)) return Lang.tr("A central pawn move to claim space.");
        return Lang.tr("A pawn move to gain space on the wing.");
    }

    // ---------------------------------------------------------------- why a hinted move is good
    public static String why(String san) {
        san = clean(san);
        if (castle(san))  return Lang.tr("It tucks your king to safety.");
        if (capture(san)) return Lang.tr("It wins material, but double-check the recapture.");
        if (promo(san))   return Lang.tr("It promotes your pawn.");
        char c = san.charAt(0);
        if (c == 'N' || c == 'B') return Lang.tr("It develops a piece toward the center.");
        if (c == 'Q') return Lang.tr("It puts your queen to work.");
        if (c == 'R') return Lang.tr("It activates your rook.");
        if (c == 'K') return Lang.tr("It improves your king's position.");
        if (centerPawn(san)) return Lang.tr("It fights for the center.");
        return Lang.tr("It improves your position.");
    }
}