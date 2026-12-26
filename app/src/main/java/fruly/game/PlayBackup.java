package fruly.game;

import android.app.Activity;
import android.widget.Button;

/** Implemented by the Google Play Games application only when a game ID is configured. */
interface PlayBackup {
    void open(Activity activity, Button source, PlayerProfile profile, Runnable restored);
}
