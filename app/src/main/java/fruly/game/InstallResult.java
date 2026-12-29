package fruly.game;

import android.content.*;
import android.content.pm.PackageInstaller;
import android.widget.Toast;
import java.lang.ref.WeakReference;

/** Deliver Android's response to the visible activity, never open UI from a background receiver. */
public final class InstallResult extends BroadcastReceiver {
    private static volatile WeakReference<BetaUpdater> active = new WeakReference<>(null);

    static void listen(BetaUpdater updater) {
        active = new WeakReference<>(updater);
    }

    @Override public void onReceive(Context context, Intent intent) {
        int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        int session = intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1);
        BetaUpdater target = active.get();
        if (target != null && target.onStatus(session, status, intent)) return;
        if (status != PackageInstaller.STATUS_SUCCESS)
            Toast.makeText(context, R.string.update_failed, Toast.LENGTH_LONG).show();
    }
}
