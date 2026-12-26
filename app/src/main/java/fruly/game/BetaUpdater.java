package fruly.game;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.widget.Toast;
import java.io.*;
import java.net.URL;
import java.util.Arrays;
import javax.net.ssl.HttpsURLConnection;

/** Only the local beta declares the installer permission and callback. */
final class BetaUpdater {
    static final int SETTINGS = 672;
    private final Activity host;
    private final UpdateChecker.Result result;
    private final Runnable fallback;
    private volatile boolean cancelled;
    private ProgressDialog dialog;

    BetaUpdater(Activity host, UpdateChecker.Result result, Runnable fallback) {
        this.host = host;
        this.result = result;
        this.fallback = fallback;
    }

    private boolean allowed() {
        return Build.VERSION.SDK_INT < 26 || host.getPackageManager().canRequestPackageInstalls();
    }

    void start() {
        try {
            if (allowed()) resumeInstall();
            else {
                Toast.makeText(host, R.string.update_permission, Toast.LENGTH_LONG).show();
                host.startActivityForResult(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + host.getPackageName())), SETTINGS);
            }
        } catch (RuntimeException unavailable) {
            failed();
        }
    }

    void resumeInstall() {
        if (!allowed() || cancelled) return;
        dialog = new ProgressDialog(host);
        dialog.setTitle(host.getString(R.string.update_progress, result.versionTag));
        dialog.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);
        dialog.setIndeterminate(true);
        dialog.setCanceledOnTouchOutside(false);
        dialog.setOnCancelListener(d -> cancel());
        dialog.show();
        new Thread(this::run, "fruly-beta").start();
    }

    void cancel() {
        cancelled = true;
        if (dialog != null) dialog.dismiss();
    }

    private void failed() {
        if (cancelled || host.isFinishing() || host.isDestroyed()) return;
        if (dialog != null) dialog.dismiss();
        new AlertDialog.Builder(host).setMessage(R.string.update_failed)
                .setNegativeButton(R.string.update_later, null)
                .setPositiveButton(R.string.update_manual, (d, w) -> fallback.run()).show();
    }

    private void run() {
        File file = null;
        try {
            String tag = result.versionTag;
            String branch = BuildConfig.UPDATE_BRANCH;
            if (!BuildConfig.DEBUG_UPDATES_ENABLED || !result.debug
                    || !SecurityUtils.isOfficialDebugApkUrl(result.downloadUrl, tag, branch))
                throw new SecurityException();
            int version = Integer.parseInt(tag.substring(1));
            if (version <= BuildConfig.VERSION_CODE) throw new SecurityException();
            file = File.createTempFile("beta-", ".apk", host.getCacheDir());
            download(file, SecurityUtils.betaApi(tag, branch));
            if (cancelled) return;
            verify(file, version);
            install(file);
            host.runOnUiThread(() -> { if (!cancelled) dialog.dismiss(); });
        } catch (Exception error) {
            host.runOnUiThread(this::failed);
        } finally {
            if (file != null) file.delete();
        }
    }

    private void download(File file, String url) throws IOException {
        HttpsURLConnection http = (HttpsURLConnection) new URL(url).openConnection();
        try {
            http.setInstanceFollowRedirects(false);
            http.setConnectTimeout(12000);
            http.setReadTimeout(20000);
            http.setUseCaches(false);
            http.setRequestProperty("Accept", "application/vnd.github.raw+json");
            http.setRequestProperty("Accept-Encoding", "identity");
            http.setRequestProperty("User-Agent", "Fruly-Android/" + BuildConfig.VERSION_NAME);
            if (http.getResponseCode() != 200) throw new IOException();
            int length = http.getContentLength();
            try (InputStream input = http.getInputStream(); OutputStream out = new FileOutputStream(file)) {
                SecurityUtils.copyApk(input, out, length, percent -> {
                    if (cancelled) throw new InterruptedIOException();
                    if (percent >= 0) host.runOnUiThread(() -> {
                        if (cancelled) return;
                        dialog.setIndeterminate(false);
                        dialog.setProgress(percent);
                    });
                });
            }
        } finally {
            http.disconnect();
        }
    }

    private static Signature[] signers(PackageInfo info) {
        if (Build.VERSION.SDK_INT < 29) return info.signatures;
        return info.signingInfo.getApkContentsSigners();
    }

    private void verify(File file, int version) throws Exception {
        PackageManager pm = host.getPackageManager();
        // Android 9 can leave SigningInfo null for archives.
        int flags = Build.VERSION.SDK_INT >= 29 ? PackageManager.GET_SIGNING_CERTIFICATES
                : PackageManager.GET_SIGNATURES;
        PackageInfo apk = pm.getPackageArchiveInfo(file.getPath(), flags);
        PackageInfo installed = pm.getPackageInfo(host.getPackageName(), flags);
        Signature[] current = signers(installed);
        if (apk == null || !installed.packageName.equals(apk.packageName)
                || (Build.VERSION.SDK_INT >= 28 ? apk.getLongVersionCode() : apk.versionCode) != version
                || !result.versionTag.equals(apk.versionName)
                || current == null || current.length == 0 || !Arrays.equals(current, signers(apk)))
            throw new SecurityException();
    }

    private void install(File file) throws IOException {
        PackageInstaller installer = host.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams params = new PackageInstaller.SessionParams(
                PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        params.setAppPackageName(host.getPackageName());
        params.setSize(file.length());
        if (Build.VERSION.SDK_INT >= 31) params.setRequireUserAction(
                PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED);
        int id = installer.createSession(params);
        boolean committed = false;
        try (PackageInstaller.Session session = installer.openSession(id)) {
            try (InputStream in = new FileInputStream(file);
                 OutputStream out = session.openWrite("base.apk", 0, file.length())) {
                SecurityUtils.copyApk(in, out, (int) file.length(), p -> {
                    if (cancelled) throw new InterruptedIOException();
                });
                session.fsync(out);
            }
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 31) flags |= PendingIntent.FLAG_MUTABLE;
            PendingIntent reply = PendingIntent.getBroadcast(host, id,
                    new Intent(host, InstallResult.class), flags);
            if (cancelled) return;
            session.commit(reply.getIntentSender());
            committed = true;
        } finally {
            if (!committed) installer.abandonSession(id);
        }
    }
}
