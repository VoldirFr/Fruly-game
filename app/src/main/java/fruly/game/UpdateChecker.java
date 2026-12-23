package fruly.game;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

final class UpdateChecker {
    enum Status {
        UP_TO_DATE,
        UPDATE_AVAILABLE,
        ERROR
    }

    static final class Result {
        final Status status;
        final String versionTag;
        final String releaseUrl;
        final String downloadUrl;
        final String errorMessage;

        Result(
                Status status,
                String versionTag,
                String releaseUrl,
                String downloadUrl,
                String errorMessage
        ) {
            this.status = status;
            this.versionTag = versionTag;
            this.releaseUrl = releaseUrl;
            this.downloadUrl = downloadUrl;
            this.errorMessage = errorMessage;
        }

        static Result error(String message) {
            return new Result(Status.ERROR, "", "", "", message);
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
            } catch (Exception exception) {
                result = Result.error(exception.getClass().getSimpleName());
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
        HttpURLConnection connection = (HttpURLConnection) new URL(endpointUrl).openConnection();
        try {
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(8000);
            connection.setInstanceFollowRedirects(false);
            connection.setRequestProperty("Accept", "application/vnd.github+json");
            connection.setRequestProperty("User-Agent", "Fruly-Update-Checker");
            connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28");

            int responseCode = connection.getResponseCode();
            if (responseCode != HttpURLConnection.HTTP_OK) {
                return Result.error("HTTP " + responseCode);
            }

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
            return parseRelease(new JSONObject(body.toString()));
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
        return new Result(status, versionTag, releaseUrl, downloadUrl, "");
    }
}
