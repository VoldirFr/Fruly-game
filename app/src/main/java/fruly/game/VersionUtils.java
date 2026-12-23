package fruly.game;

final class VersionUtils {
    private VersionUtils() {
    }

    static int parseVersionCode(String tag) {
        if (tag == null || !tag.matches("v[1-9][0-9]*")) {
            return -1;
        }
        try {
            return Integer.parseInt(tag.substring(1));
        } catch (NumberFormatException exception) {
            return -1;
        }
    }

    static boolean isUpdateAvailable(int currentVersionCode, int latestVersionCode) {
        return latestVersionCode > currentVersionCode;
    }
}
