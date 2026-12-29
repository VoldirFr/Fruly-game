package fruly.game;

final class PlayerName {
    static final int MAX_LENGTH = 20;

    private PlayerName() {
    }

    static String normalize(String rawValue) {
        if (rawValue == null) {
            return null;
        }
        String normalized = rawValue.trim().replaceAll("\\s+", " ");
        if (normalized.isEmpty()
                || normalized.codePointCount(0, normalized.length()) > MAX_LENGTH) {
            return null;
        }
        return normalized;
    }
}
