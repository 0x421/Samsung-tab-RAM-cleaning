package tr.derszili;

import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.WindowManager;
import android.widget.TextView;

/** Kilit ekranının üstünde açılan büyük uyarı. */
public class UyariEkrani extends Activity {
    private static final long EKRAN_ACIK = 20_000L;
    private static final long KENDI_KAPAN = 2 * 60_000L;
    private final Handler isci = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        } else {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                    | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        }
        setContentView(R.layout.uyari_ekrani);
        findViewById(R.id.tamam).setOnClickListener(v -> kapat());
        doldur(getIntent());
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        doldur(i);
    }

    private void doldur(Intent i) {
        long baslangic = i.getLongExtra(Zamanlayici.EK_BASLANGIC, 0);
        long simdi = System.currentTimeMillis();
        long dk = Math.round((baslangic - simdi) / 60_000.0);
        ((TextView) findViewById(R.id.ad)).setText(i.getStringExtra(Zamanlayici.EK_AD));
        ((TextView) findViewById(R.id.sure)).setText(dk >= 1 ? dk + " dakika sonra" : "Ders başlıyor");
        ((TextView) findViewById(R.id.ayrinti))
                .setText(Bildirim.ayrinti(i.getIntExtra(Zamanlayici.EK_NO, 0), baslangic));

        isci.removeCallbacksAndMessages(null);
        // Ekran kapanınca titreşim de kesildiği için titreşim süresince ekran açık tutulur.
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        isci.postDelayed(() -> getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON), EKRAN_ACIK);
        isci.postDelayed(this::finish, Math.max(EKRAN_ACIK, baslangic - simdi + KENDI_KAPAN));
    }

    /** Ses tuşuna basmak da titreşimi susturur. */
    @Override
    public boolean onKeyDown(int tus, KeyEvent e) {
        if (tus == KeyEvent.KEYCODE_VOLUME_DOWN || tus == KeyEvent.KEYCODE_VOLUME_UP) {
            kapat();
            return true;
        }
        return super.onKeyDown(tus, e);
    }

    private void kapat() {
        Bildirim.kapat(this);
        finish();
    }

    @Override
    protected void onDestroy() {
        isci.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
