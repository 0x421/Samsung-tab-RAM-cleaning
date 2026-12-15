package tr.derszili;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Bildirimdeki "Tamam" düğmesi ya da bildirimin kaydırılıp atılması. */
public class KapatAlici extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        Bildirim.kapat(c);
    }
}
