package fruly.game;

public final class PlayerNameTest {
    private static int checks;

    public static void main(String[] args) {
        check(null, PlayerName.normalize(null), "null pseudo");
        check(null, PlayerName.normalize(""), "empty pseudo");
        check(null, PlayerName.normalize("   "), "blank pseudo");
        check("Alice", PlayerName.normalize("Alice"), "simple pseudo");
        check("Alice", PlayerName.normalize("  Alice  "), "trimmed pseudo");
        check("Alice Dupont", PlayerName.normalize("Alice   Dupont"), "collapsed spaces");
        check("Fraise123", PlayerName.normalize("Fraise123"), "letters and digits");
        check("😀", PlayerName.normalize("😀"), "unicode pseudo");
        check("12345678901234567890", PlayerName.normalize("12345678901234567890"),
                "twenty characters");
        check(null, PlayerName.normalize("123456789012345678901"), "twenty-one characters");
        System.out.println("PlayerNameTest: " + checks + " checks passed");
    }

    private static void check(String expected, String actual, String message) {
        checks++;
        boolean matches = expected == null ? actual == null : expected.equals(actual);
        if (!matches) {
            throw new AssertionError(message + ": expected " + expected + ", got " + actual);
        }
    }
}
