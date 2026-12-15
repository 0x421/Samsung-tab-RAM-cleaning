package tr.derszili;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Telefon yeniden açıldığında, saat değiştiğinde ya da uygulama güncellendiğinde uyarıyı yeniden kurar. */
public class AcilisAlici extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        Zamanlayici.kur(c);
    }
}
