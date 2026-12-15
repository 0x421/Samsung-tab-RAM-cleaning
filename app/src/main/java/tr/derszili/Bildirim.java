package tr.derszili;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.os.VibrationEffect;
import android.os.Vibrator;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/** Uyarı bildirimi, tam ekran uyarı ve titreşim. */
final class Bildirim {
    static final int NO = 100;
    private static final String KANAL_SESLI = "ders_sesli";
    private static final String KANAL_SESSIZ = "ders_sessiz";
    private static final int TITRESIM_SAYISI = 3;

    private Bildirim() {}

    static void kanallariKur(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);

        NotificationChannel sesli = new NotificationChannel(KANAL_SESLI, "Ders uyarısı (sesli)",
                NotificationManager.IMPORTANCE_HIGH);
        sesli.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).build());
        sesli.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(sesli);

        NotificationChannel sessiz = new NotificationChannel(KANAL_SESSIZ, "Ders uyarısı (yalnızca titreşim)",
                NotificationManager.IMPORTANCE_HIGH);
        sessiz.setSound(null, null);
        sessiz.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(sessiz);
    }

    static void goster(Context c, String ad, int no, long baslangic) {
        kanallariKur(c);
        if (Kayit.titresimAcik(c)) titret(c);

        Intent ekran = new Intent(c, UyariEkrani.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(Zamanlayici.EK_AD, ad)
                .putExtra(Zamanlayici.EK_NO, no)
                .putExtra(Zamanlayici.EK_BASLANGIC, baslangic);
        int bayrak = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        PendingIntent tamEkran = PendingIntent.getActivity(c, 10, ekran, bayrak);
        PendingIntent kapat = PendingIntent.getBroadcast(c, 11, new Intent(c, KapatAlici.class), bayrak);

        long simdi = System.currentTimeMillis();
        Notification n = new Notification.Builder(c, Kayit.sesAcik(c) ? KANAL_SESLI : KANAL_SESSIZ)
                .setSmallIcon(R.drawable.ic_zil)
                .setColor(c.getColor(R.color.vurgu))
                .setContentTitle(ad + " · " + sure(baslangic, simdi))
                .setContentText(ayrinti(no, baslangic))
                .setCategory(Notification.CATEGORY_ALARM)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setFullScreenIntent(tamEkran, true)
                .setContentIntent(tamEkran)
                .setDeleteIntent(kapat)
                .setAutoCancel(true)
                .setTimeoutAfter(Math.max(0, baslangic - simdi) + 5 * 60_000L)
                .addAction(new Notification.Action.Builder(null, "Tamam", kapat).build())
                .build();
        c.getSystemService(NotificationManager.class).notify(NO, n);
    }

    static void kapat(Context c) {
        c.getSystemService(Vibrator.class).cancel();
        c.getSystemService(NotificationManager.class).cancel(NO);
    }

    static String sure(long baslangic, long simdi) {
        long dk = Math.round((baslangic - simdi) / 60_000.0);
        if (dk > 0) return dk + " dakika sonra";
        if (dk < 0) return -dk + " dakika önce başladı";
        return "Ders başlıyor";
    }

    static String ayrinti(int no, long baslangic) {
        if (no == 0) return "Uyarı böyle görünecek";
        String saat = DateTimeFormatter.ofPattern("HH:mm")
                .format(Instant.ofEpochMilli(baslangic).atZone(ZoneId.systemDefault()));
        return no + ". ders · zil " + saat;
    }

    private static void titret(Context c) {
        Vibrator v = c.getSystemService(Vibrator.class);
        if (v == null || !v.hasVibrator()) return;
        long[] desen = new long[TITRESIM_SAYISI * 2];
        for (int i = 0; i < TITRESIM_SAYISI; i++) {
            desen[2 * i] = i == 0 ? 0 : 300;
            desen[2 * i + 1] = 700;
        }
        // Alarm türü titreşim: telefon sessizdeyken de çalışır.
        v.vibrate(VibrationEffect.createWaveform(desen, -1),
                new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build());
    }
}
