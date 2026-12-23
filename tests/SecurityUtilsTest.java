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
                "debug asset rejected");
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
        System.out.println("SecurityUtilsTest: " + checks + " checks passed");
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
