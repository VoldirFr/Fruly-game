package fruly.game;

public final class VersionUtilsTest {
    private static int checks;

    public static void main(String[] args) {
        check(VersionUtils.parseVersionCode("v1") == 1, "v1");
        check(VersionUtils.parseVersionCode("v2") == 2, "v2");
        check(VersionUtils.parseVersionCode("v3") == 3, "v3");
        check(VersionUtils.parseVersionCode("v10") == 10, "v10");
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
        System.out.println("VersionUtilsTest: " + checks + " checks passed");
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
