package tr.derszili;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Uyarı saati geldiğinde çalışır. */
public class UyariAlici extends BroadcastReceiver {
    private static final long GECIKME_SINIRI = 5 * 60_000L;

    @Override
    public void onReceive(Context c, Intent i) {
        long baslangic = i.getLongExtra(Zamanlayici.EK_BASLANGIC, 0);
        // Çok geç kalmış bir uyarı artık işe yaramaz, gösterilmez.
        if (System.currentTimeMillis() < baslangic + GECIKME_SINIRI) {
            Bildirim.goster(c, i.getStringExtra(Zamanlayici.EK_AD),
                    i.getIntExtra(Zamanlayici.EK_NO, 0), baslangic);
        }
        Zamanlayici.kur(c);
    }
}
