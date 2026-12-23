package fruly.game;

import java.net.URI;

final class SecurityUtils {
    static final String OFFICIAL_API_URL =
            "https://api.github.com/repos/VoldirFr/Fruly-game/releases/latest";
    static final String OFFICIAL_RELEASES_URL =
            "https://github.com/VoldirFr/Fruly-game/releases";

    private static final String RELEASES_PATH = "/VoldirFr/Fruly-game/releases/";

    private SecurityUtils() {
    }

    static boolean isOfficialApiUrl(String value) {
        return matches(value, "api.github.com", "/repos/VoldirFr/Fruly-game/releases/latest");
    }

    static boolean isOfficialReleaseUrl(String value, String versionTag) {
        if (OFFICIAL_RELEASES_URL.equals(value)) {
            return true;
        }
        return isValidTag(versionTag)
                && matches(value, "github.com", RELEASES_PATH + "tag/" + versionTag);
    }

    static boolean isOfficialReleaseAsset(String value, String versionTag) {
        if (!isValidTag(versionTag)) {
            return false;
        }
        String expectedPath = RELEASES_PATH + "download/" + versionTag
                + "/Fraise-Runner-" + versionTag + "-release.apk";
        return matches(value, "github.com", expectedPath);
    }

    private static boolean isValidTag(String versionTag) {
        return versionTag != null && versionTag.matches("v[1-9][0-9]*");
    }

    private static boolean matches(String value, String expectedHost, String expectedPath) {
        if (value == null) {
            return false;
        }
        try {
            URI uri = URI.create(value);
            String scheme = uri.getScheme();
            String host = uri.getHost();
            int port = uri.getPort();
            return "https".equalsIgnoreCase(scheme)
                    && expectedHost.equalsIgnoreCase(host)
                    && (port == -1 || port == 443)
                    && uri.getUserInfo() == null
                    && uri.getQuery() == null
                    && uri.getFragment() == null
                    && expectedPath.equals(uri.getRawPath());
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}
