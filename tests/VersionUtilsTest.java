package fruly.game;

public final class VersionUtilsTest {
    private static int checks;

    public static void main(String[] args) {
        check(VersionUtils.parseVersionCode("v1") == 1, "v1");
        check(VersionUtils.parseVersionCode("v2") == 2, "v2");
        check(VersionUtils.parseVersionCode("v3") == 3, "v3");
        check(VersionUtils.parseVersionCode("v4") == 4, "v4");
        check(VersionUtils.parseVersionCode("v5") == 5, "v5");
        check(VersionUtils.parseVersionCode("v6") == 6, "v6");
        check(VersionUtils.parseVersionCode("v7") == 7, "v7");
        check(VersionUtils.parseVersionCode("v10") == 10, "v10");
        check(VersionUtils.parseVersionCode("v11") == 11, "v11");
        check(VersionUtils.parseVersionCode(null) == -1, "null");
        check(VersionUtils.parseVersionCode("") == -1, "empty");
        check(VersionUtils.parseVersionCode("1") == -1, "missing v");
        check(VersionUtils.parseVersionCode("v") == -1, "missing number");
        check(VersionUtils.parseVersionCode("v0") == -1, "zero");
        check(VersionUtils.parseVersionCode("v01") == -1, "leading zero");
        check(VersionUtils.parseVersionCode("v-1") == -1, "negative");
        check(VersionUtils.parseVersionCode("v1.0") == -1, "decimal");
        check(VersionUtils.parseVersionCode("V1") == -1, "uppercase");
        check(VersionUtils.parseVersionCode("v999999999999") == -1, "overflow");
        check(VersionUtils.isUpdateAvailable(1, 3), "v1 can update to v3");
        check(VersionUtils.isUpdateAvailable(2, 3), "v2 can update to v3");
        check(!VersionUtils.isUpdateAvailable(3, 3), "v3 is current");
        check(!VersionUtils.isUpdateAvailable(3, 2), "v3 is newer than v2");
        check(VersionUtils.isUpdateAvailable(3, 4), "v3 can update to v4");
        check(VersionUtils.isUpdateAvailable(4, 5), "v4 can update to v5");
        check(!VersionUtils.isUpdateAvailable(5, 4), "v5 is newer than v4");
        check(VersionUtils.isUpdateAvailable(5, 6), "v5 can update to v6");
        check(!VersionUtils.isUpdateAvailable(6, 5), "v6 is newer than v5");
        check(VersionUtils.isUpdateAvailable(6, 7), "v6 can update to v7");
        check(!VersionUtils.isUpdateAvailable(7, 6), "v7 is newer than v6");
        check(VersionUtils.isUpdateAvailable(9, 10), "v9 can update to v10");
        check(!VersionUtils.isUpdateAvailable(10, 9), "v10 is newer than v9");
        check(!VersionUtils.isUpdateAvailable(4, 4), "v4 is current");
        check(VersionUtils.isUpdateAvailable(8, 9), "v8 can update to v9");
        check(!VersionUtils.isUpdateAvailable(9, 8), "v9 is newer than v8");
        check(VersionUtils.parseVersionProperties("currentVersion=v8\n") == 8,
                "version properties");
        check(VersionUtils.parseVersionProperties("currentVersion = v9\n") == 9,
                "version properties whitespace");
        check(VersionUtils.parseVersionProperties("other=v10\n") == -1,
                "missing current version");
        check(VersionUtils.parseVersionProperties("currentVersion=v03\n") == -1,
                "invalid current version");
        check(VersionUtils.parseVersionProperties(null) == -1,
                "null version properties");
        check(VersionUtils.parseVersionProperties("currentVersion=\\uZZZZ") == -1,
                "malformed version properties");
        System.out.println("VersionUtilsTest: " + checks + " checks passed");
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
