package fruly.game;

import java.io.IOException;
import java.io.StringReader;
import java.util.Properties;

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

    static int parseVersionProperties(String content) {
        if (content == null) {
            return -1;
        }
        Properties properties = new Properties();
        try (StringReader reader = new StringReader(content)) {
            properties.load(reader);
        } catch (IOException | IllegalArgumentException exception) {
            return -1;
        }
        return parseVersionCode(properties.getProperty("currentVersion"));
    }

    static boolean isUpdateAvailable(int currentVersionCode, int latestVersionCode) {
        return latestVersionCode > currentVersionCode;
    }
}
