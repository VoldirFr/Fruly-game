package fruly.game;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Application;
import android.widget.Button;
import android.widget.Toast;

import com.google.android.gms.games.PlayGames;
import com.google.android.gms.games.PlayGamesSdk;
import com.google.android.gms.games.SnapshotsClient;
import com.google.android.gms.games.snapshot.Snapshot;
import com.google.android.gms.games.snapshot.SnapshotMetadataChange;
import java.io.IOException;

public final class PlayApplication extends Application implements PlayBackup {
    private static final String SLOT="fruly-progress-v1";

    @Override public void onCreate() {
        super.onCreate();
        PlayGamesSdk.initialize(this);
    }

    @Override public void open(Activity activity,Button source,PlayerProfile profile,Runnable restored) {
        source.setEnabled(false);
        PlayGames.getGamesSignInClient(activity).signIn().addOnCompleteListener(login -> {
            source.setEnabled(true);
            if (!active(activity,source)) return;
            if (!login.isSuccessful() || !login.getResult().isAuthenticated()) {
                message("Connexion à Google Play Jeux indisponible. Ta partie reste sur cet appareil.");
                return;
            }
            new AlertDialog.Builder(activity).setTitle(R.string.play_backup)
                    .setMessage("Sur cet appareil\n"+profile.snapshot().summary()
                            +"\n\nUtilise le compte Play Jeux connecté pour transférer ta progression.")
                    .setPositiveButton("Sauvegarder",(d,i)->transfer(activity,source,profile,restored,true))
                    .setNegativeButton("Restaurer",(d,i)->transfer(activity,source,profile,restored,false))
                    .setNeutralButton(android.R.string.cancel,null).show();
        });
    }

    private static boolean active(Activity a,Button source) {
        return !a.isFinishing() && !a.isDestroyed() && source.isAttachedToWindow();
    }

    private void message(String text) {
        Toast.makeText(this,text,Toast.LENGTH_LONG).show();
    }

    private void transfer(Activity a,Button source,PlayerProfile profile,Runnable restored,boolean upload) {
        source.setEnabled(false);
        SnapshotsClient client=PlayGames.getSnapshotsClient(a);
        client.open(SLOT,upload,SnapshotsClient.RESOLUTION_POLICY_MOST_RECENTLY_MODIFIED)
                .addOnCompleteListener(task -> {
            source.setEnabled(true);
            if (!task.isSuccessful() || task.getResult().isConflict()) {
                if (active(a,source)) message("Sauvegarde inaccessible ou absente. La partie locale est conservée.");
                return;
            }
            Snapshot slot=task.getResult().getData();
            if (slot==null) { message("Aucune sauvegarde disponible."); return; }
            if (!active(a,source)) { client.discardAndClose(slot); return; }
            ProgressSave remote;
            try {
                byte[] bytes=slot.getSnapshotContents().readFully();
                remote=bytes.length==0 ? null : ProgressSave.decode(bytes);
            } catch(IOException | RuntimeException e) {
                client.discardAndClose(slot);
                message("Sauvegarde illisible ou incompatible. Aucun remplacement.");
                return;
            }
            if (!upload) client.discardAndClose(slot);
            if (!upload && remote==null) { message("Aucune sauvegarde à restaurer."); return; }
            ProgressSave local=profile.snapshot();
            String comparison="Téléphone\n"+local.summary()+"\n\nGoogle Play Jeux\n"
                    +(remote==null?"Aucune partie":remote.summary());
            AlertDialog dialog=new AlertDialog.Builder(a)
                    .setTitle(upload?"Envoyer la partie ?":"Restaurer la partie ?")
                    .setMessage(comparison+"\n\n"+(upload?
                            "La partie du téléphone remplacera celle de Google Play Jeux.":
                            "La partie Google Play Jeux remplacera celle du téléphone, y compris les achats du jeu."))
                    .setNegativeButton(android.R.string.cancel,null)
                    .setPositiveButton(upload?"Envoyer":"Restaurer",(d,i)->{
                        if (upload) {
                            ((AlertDialog)d).setOnDismissListener(null);
                            send(client,source,slot,local);
                        } else {
                            profile.restore(remote);
                            restored.run();
                            message("Progression restaurée.");
                        }
                    }).create();
            if (upload) dialog.setOnDismissListener(d->client.discardAndClose(slot));
            dialog.show();
        });
    }

    private void send(SnapshotsClient client,Button source,Snapshot slot,ProgressSave local) {
        try {
            if (!slot.getSnapshotContents().writeBytes(local.encode())) throw new IOException();
        } catch(IOException | RuntimeException e) {
            client.discardAndClose(slot);
            message("Écriture impossible. Ta partie locale est conservée.");
            return;
        }
        source.setEnabled(false);
        SnapshotMetadataChange metadata=new SnapshotMetadataChange.Builder()
                .setDescription("La course aux Früly • "+local.steps+" pas").build();
        client.commitAndClose(slot,metadata).addOnCompleteListener(task->{
            source.setEnabled(true);
            message(task.isSuccessful()?"Sauvegarde confiée à Google Play Jeux.":
                    "Envoi non confirmé. Ta partie locale est conservée.");
        });
    }
}
