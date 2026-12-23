package fruly.game;

public final class SecurityUtilsTest {
    private static int checks;

    public static void main(String[] args) {
        check(SecurityUtils.isOfficialApiUrl(SecurityUtils.OFFICIAL_API_URL), "official API");
        check(SecurityUtils.isOfficialApiUrl(
                "https://api.github.com:443/repos/VoldirFr/Fruly-game/releases/latest"),
                "API on port 443");
        check(!SecurityUtils.isOfficialApiUrl(
                "http://api.github.com/repos/VoldirFr/Fruly-game/releases/latest"),
                "cleartext API rejected");
        check(!SecurityUtils.isOfficialApiUrl(
                "https://evil.example/repos/VoldirFr/Fruly-game/releases/latest"),
                "unofficial API host rejected");
        check(!SecurityUtils.isOfficialApiUrl(
                "https://user@api.github.com/repos/VoldirFr/Fruly-game/releases/latest"),
                "API user info rejected");
        check(!SecurityUtils.isOfficialApiUrl(SecurityUtils.OFFICIAL_API_URL + "?token=abc"),
                "API query rejected");

        String asset = "https://github.com/VoldirFr/Fruly-game/releases/download/v7/"
                + "Fraise-Runner-v7-release.apk";
        check(SecurityUtils.isOfficialReleaseAsset(asset, "v7"), "official release asset");
        check(!SecurityUtils.isOfficialReleaseAsset(asset, "v6"), "wrong asset version rejected");
        check(!SecurityUtils.isOfficialReleaseAsset(asset.replace("https://", "http://"), "v7"),
                "cleartext asset rejected");
        check(!SecurityUtils.isOfficialReleaseAsset(
                asset.replace("github.com", "evil.example"), "v7"),
                "unofficial asset host rejected");
        check(!SecurityUtils.isOfficialReleaseAsset(
                asset.replace("release.apk", "debug.apk"), "v7"),
                "debug asset rejected from release channel");
        check(!SecurityUtils.isOfficialReleaseAsset(asset + "?token=abc", "v7"),
                "asset query rejected");
        check(!SecurityUtils.isOfficialReleaseAsset(
                asset.replace("github.com", "user@github.com"), "v7"),
                "asset user info rejected");
        check(!SecurityUtils.isOfficialReleaseAsset("not a url", "v7"),
                "malformed asset rejected");

        check(SecurityUtils.isOfficialReleaseUrl(SecurityUtils.OFFICIAL_RELEASES_URL, "v7"),
                "official releases page");
        check(SecurityUtils.isOfficialReleaseUrl(
                "https://github.com/VoldirFr/Fruly-game/releases/tag/v7", "v7"),
                "official tag page");
        check(!SecurityUtils.isOfficialReleaseUrl(
                "https://github.com/AnotherOwner/Fruly-game/releases/tag/v7", "v7"),
                "another repository rejected");
        check(!SecurityUtils.isOfficialReleaseUrl(
                "https://github.com/VoldirFr/Fruly-game/releases/tag/v6", "v7"),
                "wrong release tag rejected");

        String branch = "vibe/fruly-shovel-12489f";
        String debugApi = "https://api.github.com/repos/VoldirFr/Fruly-game/contents/"
                + "version.properties?ref=" + branch;
        check(SecurityUtils.isOfficialDebugApiUrl(debugApi, branch), "official debug API");
        check(SecurityUtils.isOfficialDebugApiUrl(
                debugApi.replace("api.github.com", "api.github.com:443"), branch),
                "debug API on port 443");
        check(!SecurityUtils.isOfficialDebugApiUrl(debugApi, "main"),
                "wrong debug branch rejected");
        check(!SecurityUtils.isOfficialDebugApiUrl(debugApi + "&token=abc", branch),
                "extra debug API query rejected");
        check(!SecurityUtils.isOfficialDebugApiUrl(
                debugApi.replace("https://", "http://"), branch),
                "cleartext debug API rejected");
        check(!SecurityUtils.isOfficialDebugApiUrl(
                debugApi.replace("api.github.com", "evil.example"), branch),
                "unofficial debug API host rejected");
        check(!SecurityUtils.isOfficialDebugApiUrl(
                debugApi.replace("https://", "https://user@"), branch),
                "debug API user info rejected");

        String debugAsset = "https://github.com/VoldirFr/Fruly-game/raw/refs/heads/"
                + branch + "/apk/runner/Fraise-Runner-v12-debug.apk";
        check(SecurityUtils.createDebugApkUrl("v12", branch).equals(debugAsset),
                "debug APK URL created");
        check(SecurityUtils.isOfficialDebugApkUrl(debugAsset, "v12", branch),
                "official debug APK");
        check(SecurityUtils.isOfficialDebugApkUrl(
                debugAsset.replace("github.com", "github.com:443"), "v12", branch),
                "debug APK on port 443");
        check(!SecurityUtils.isOfficialDebugApkUrl(debugAsset, "v8", branch),
                "wrong debug APK version rejected");
        check(!SecurityUtils.isOfficialDebugApkUrl(debugAsset, "v12", "main"),
                "wrong debug APK branch rejected");
        check(!SecurityUtils.isOfficialDebugApkUrl(
                debugAsset.replace("debug.apk", "release.apk"), "v12", branch),
                "release APK rejected from debug channel");
        check(!SecurityUtils.isOfficialDebugApkUrl(debugAsset + "?token=abc", "v12", branch),
                "debug APK query rejected");
        check(!SecurityUtils.isOfficialDebugApkUrl(debugAsset + "#apk", "v12", branch),
                "debug APK fragment rejected");
        check(!SecurityUtils.isOfficialDebugApkUrl(
                debugAsset.replace("https://", "http://"), "v12", branch),
                "cleartext debug APK rejected");
        check(!SecurityUtils.isOfficialDebugApkUrl(
                debugAsset.replace("github.com", "evil.example"), "v12", branch),
                "unofficial debug APK host rejected");
        check(SecurityUtils.createDebugApkUrl("v12", "vibe/../main").isEmpty(),
                "branch traversal rejected");
        check(SecurityUtils.createDebugApkUrl("v09", branch).isEmpty(),
                "invalid debug tag rejected");
        check(SecurityUtils.createDebugApkUrl("v12", "vibe//main").isEmpty(),
                "invalid debug branch rejected");
        System.out.println("SecurityUtilsTest: " + checks + " checks passed");
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
