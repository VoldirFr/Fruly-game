package fruly.game;

import android.os.Handler;
import android.os.Looper;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

final class UpdateChecker {
    enum Status {
        UP_TO_DATE,
        UPDATE_AVAILABLE,
        NO_RELEASE,
        ERROR
    }

    static final class Result {
        final Status status;
        final String versionTag;
        final String releaseUrl;
        final String downloadUrl;
        final String errorMessage;
        final boolean debug;

        Result(
                Status status,
                String versionTag,
                String releaseUrl,
                String downloadUrl,
                String errorMessage,
                boolean debug
        ) {
            this.status = status;
            this.versionTag = versionTag;
            this.releaseUrl = releaseUrl;
            this.downloadUrl = downloadUrl;
            this.errorMessage = errorMessage;
            this.debug = debug;
        }

        static Result error(String message) {
            return new Result(Status.ERROR, "", "", "", message, false);
        }

        static Result noRelease() {
            return new Result(Status.NO_RELEASE, "", "", "", "", false);
        }
    }

    interface Callback {
        void onComplete(Result result);
    }

    private static final String FALLBACK_RELEASE_URL = SecurityUtils.OFFICIAL_RELEASES_URL;

    private final String endpointUrl;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    UpdateChecker(String endpointUrl) {
        this.endpointUrl = endpointUrl;
    }

    void check(Callback callback) {
        Thread worker = new Thread(() -> {
            Result result;
            try {
                result = requestLatestRelease();
                if (result.status == Status.NO_RELEASE && BuildConfig.DEBUG_UPDATES_ENABLED) {
                    result = requestDebugUpdate();
                }
            } catch (Exception exception) {
                result = Result.error("Réseau ou réponse GitHub invalide ("
                        + exception.getClass().getSimpleName() + ")");
            }
            Result completedResult = result;
            mainHandler.post(() -> callback.onComplete(completedResult));
        }, "fruly-update-check");
        worker.start();
    }

    private Result requestLatestRelease() throws Exception {
        if (!SecurityUtils.isOfficialApiUrl(endpointUrl)) {
            return Result.error("URL de mise à jour non officielle");
        }
        HttpURLConnection connection = openConnection(endpointUrl);
        try {
            int responseCode = connection.getResponseCode();
            if (responseCode == HttpURLConnection.HTTP_NOT_FOUND) {
                return Result.noRelease();
            }
            if (responseCode != HttpURLConnection.HTTP_OK) {
                return Result.error("GitHub releases a répondu HTTP " + responseCode);
            }
            return parseRelease(new JSONObject(readBody(connection)));
        } finally {
            connection.disconnect();
        }
    }

    private Result requestDebugUpdate() throws Exception {
        String branch = BuildConfig.UPDATE_BRANCH;
        if (!SecurityUtils.isOfficialDebugApiUrl(BuildConfig.DEBUG_UPDATE_URL, branch)) {
            return Result.error("URL du canal debug non officielle");
        }
        HttpURLConnection connection = openConnection(BuildConfig.DEBUG_UPDATE_URL);
        try {
            int responseCode = connection.getResponseCode();
            if (responseCode == HttpURLConnection.HTTP_NOT_FOUND) {
                return Result.error("Version debug introuvable sur la branche GitHub");
            }
            if (responseCode != HttpURLConnection.HTTP_OK) {
                return Result.error("GitHub debug a répondu HTTP " + responseCode);
            }
            JSONObject response = new JSONObject(readBody(connection));
            if (!"base64".equals(response.optString("encoding", ""))) {
                return Result.error("Encodage de la version debug invalide");
            }
            String content;
            try {
                content = new String(Base64.decode(
                        response.optString("content", ""),
                        Base64.DEFAULT
                ), StandardCharsets.UTF_8);
            } catch (IllegalArgumentException exception) {
                return Result.error("Contenu de la version debug invalide");
            }
            int latestVersionCode = VersionUtils.parseVersionProperties(content);
            if (latestVersionCode < 0) {
                return Result.error("Version debug invalide dans version.properties");
            }
            String versionTag = "v" + latestVersionCode;
            String downloadUrl = SecurityUtils.createDebugApkUrl(versionTag, branch);
            if (downloadUrl.isEmpty()
                    || !SecurityUtils.isOfficialDebugApkUrl(downloadUrl, versionTag, branch)) {
                return Result.error("URL de l’APK debug non officielle");
            }
            Status status = VersionUtils.isUpdateAvailable(
                    BuildConfig.VERSION_CODE,
                    latestVersionCode
            ) ? Status.UPDATE_AVAILABLE : Status.UP_TO_DATE;
            return new Result(
                    status,
                    versionTag,
                    downloadUrl,
                    downloadUrl,
                    "",
                    true
            );
        } finally {
            connection.disconnect();
        }
    }

    private Result parseRelease(JSONObject release) {
        String versionTag = release.optString("tag_name", "");
        int latestVersionCode = VersionUtils.parseVersionCode(versionTag);
        if (latestVersionCode < 0) {
            return Result.error("Tag de version invalide");
        }

        String candidateReleaseUrl = release.optString("html_url", "");
        String releaseUrl = SecurityUtils.isOfficialReleaseUrl(candidateReleaseUrl, versionTag)
                ? candidateReleaseUrl
                : FALLBACK_RELEASE_URL;
        String downloadUrl = releaseUrl;
        String expectedAssetName = "Fraise-Runner-" + versionTag + "-release.apk";
        JSONArray assets = release.optJSONArray("assets");
        if (assets != null) {
            for (int index = 0; index < assets.length(); index++) {
                JSONObject asset = assets.optJSONObject(index);
                if (asset == null) {
                    continue;
                }
                String name = asset.optString("name", "");
                String url = asset.optString("browser_download_url", "");
                if (expectedAssetName.equals(name)
                        && SecurityUtils.isOfficialReleaseAsset(url, versionTag)) {
                    downloadUrl = url;
                    break;
                }
            }
        }

        Status status = VersionUtils.isUpdateAvailable(BuildConfig.VERSION_CODE, latestVersionCode)
                ? Status.UPDATE_AVAILABLE
                : Status.UP_TO_DATE;
        return new Result(status, versionTag, releaseUrl, downloadUrl, "", false);
    }

    private static HttpURLConnection openConnection(String endpoint) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(endpoint).openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(8000);
        connection.setReadTimeout(8000);
        connection.setInstanceFollowRedirects(false);
        connection.setRequestProperty("Accept", "application/vnd.github+json");
        connection.setRequestProperty("User-Agent", "Fruly-Update-Checker");
        connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28");
        return connection;
    }

    private static String readBody(HttpURLConnection connection) throws IOException {
        StringBuilder body = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                connection.getInputStream(),
                StandardCharsets.UTF_8
        ))) {
            String line;
            while ((line = reader.readLine()) != null) {
                body.append(line);
            }
        }
        return body.toString();
    }
}
