package fruly.game;

import java.io.*;

import java.net.URI;

final class SecurityUtils {
    static final String OFFICIAL_API_URL =
            "https://api.github.com/repos/VoldirFr/Fruly-game/releases/latest";
    static final String OFFICIAL_RELEASES_URL =
            "https://github.com/VoldirFr/Fruly-game/releases";

    private static final String RELEASES_PATH = "/VoldirFr/Fruly-game/releases/";
    private static final String DEBUG_API_PATH =
            "/repos/VoldirFr/Fruly-game/contents/version.properties";
    private static final String DEBUG_APK_ROOT = "/VoldirFr/Fruly-game/raw/refs/heads/";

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

    static boolean isOfficialDebugApiUrl(String value, String branch) {
        return isValidBranch(branch)
                && matches(value, "api.github.com", DEBUG_API_PATH, "ref=" + branch);
    }

    static String createDebugApkUrl(String versionTag, String branch) {
        if (!isValidTag(versionTag) || !isValidBranch(branch)) {
            return "";
        }
        return "https://github.com" + debugApkPath(versionTag, branch);
    }

    static boolean isOfficialDebugApkUrl(String value, String versionTag, String branch) {
        return isValidTag(versionTag)
                && isValidBranch(branch)
                && matches(value, "github.com", debugApkPath(versionTag, branch));
    }

    private static String debugApkPath(String versionTag, String branch) {
        return DEBUG_APK_ROOT + branch + "/apk/runner/Fraise-Runner-"
                + versionTag + "-debug.apk";
    }

    private static boolean isValidTag(String versionTag) {
        return versionTag != null && versionTag.matches("v[1-9][0-9]*");
    }

    private static boolean isValidBranch(String branch) {
        return branch != null
                && branch.matches("[A-Za-z0-9][A-Za-z0-9._/-]{0,127}")
                && !branch.contains("..")
                && !branch.contains("//")
                && !branch.endsWith("/")
                && !branch.endsWith(".lock");
    }

    private static boolean matches(String value, String expectedHost, String expectedPath) {
        return matches(value, expectedHost, expectedPath, null);
    }

    private static boolean matches(
            String value,
            String expectedHost,
            String expectedPath,
            String expectedQuery
    ) {
        if (value == null) {
            return false;
        }
        try {
            URI uri = URI.create(value);
            String scheme = uri.getScheme();
            String host = uri.getHost();
            int port = uri.getPort();
            String query = uri.getRawQuery();
            return "https".equalsIgnoreCase(scheme)
                    && expectedHost.equalsIgnoreCase(host)
                    && (port == -1 || port == 443)
                    && uri.getUserInfo() == null
                    && uri.getFragment() == null
                    && expectedPath.equals(uri.getRawPath())
                    && (expectedQuery == null ? query == null : expectedQuery.equals(query));
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    static String betaApi(String tag, String branch) {
        if (!isValidTag(tag) || !isValidBranch(branch)) throw new IllegalArgumentException();
        return "https://api.github.com/repos/VoldirFr/Fruly-game/contents/apk/runner/Fraise-Runner-"
                + tag + "-debug.apk?ref=" + branch;
    }

    interface Progress { void report(int percent) throws IOException; }

    static void copyApk(InputStream in, OutputStream out, int length, Progress progress)
            throws IOException {
        final int limit = 32 * 1024 * 1024;
        if (length > limit || length == 0 || length < -1) throw new IOException();
        byte[] buffer = new byte[32768];
        int total = 0, last = -1;
        for (int n; (n = in.read(buffer)) != -1;) {
            total += n;
            if (total > limit || (length > 0 && total > length)) throw new IOException();
            int percent = length > 0 ? (int) (100L * total / length) : -1;
            progress.report(percent == last ? -1 : percent);
            last = percent;
            out.write(buffer, 0, n);
        }
        if (total == 0 || (length > 0 && total != length)) throw new IOException();
    }
}
