package tr.derszili;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.time.LocalDateTime;
import java.time.ZoneId;

/** Her an yalnızca sıradaki tek uyarıyı kurar; uyarı çalınca bir sonraki kurulur. */
final class Zamanlayici {
    static final String EK_AD = "ad";
    static final String EK_NO = "no";
    static final String EK_BASLANGIC = "baslangic";
    static final String EK_UYARI = "uyari";

    private static final int ISTEK_DERS = 1;
    private static final int ISTEK_DENEME = 2;
    private static final int ISTEK_AC = 3;

    private Zamanlayici() {}

    static void kur(Context c) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        Program.Uyari u = Kayit.oku(c).siradaki(LocalDateTime.now());
        if (u == null) {
            am.cancel(uyariIntent(c, ISTEK_DERS, "", 0, 0, 0));
            return;
        }
        long an = milis(u.uyariZamani);
        alarmKur(c, am, an, uyariIntent(c, ISTEK_DERS, u.ad, u.dersNo, milis(u.dersZamani), an));
    }

    static void denemeKur(Context c, int saniye) {
        long an = System.currentTimeMillis() + saniye * 1000L;
        alarmKur(c, c.getSystemService(AlarmManager.class), an,
                uyariIntent(c, ISTEK_DENEME, "Deneme", 0, an + 60_000L, an));
    }

    static boolean tamZamanliMi(Context c) {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S
                || c.getSystemService(AlarmManager.class).canScheduleExactAlarms();
    }

    private static void alarmKur(Context c, AlarmManager am, long an, PendingIntent pi) {
        if (tamZamanliMi(c)) {
            // Çalar saat türü: telefon uykudayken ve pil tasarrufundayken de dakikasında çalar.
            PendingIntent ac = PendingIntent.getActivity(c, ISTEK_AC, new Intent(c, AnaEkran.class),
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            am.setAlarmClock(new AlarmManager.AlarmClockInfo(an, ac), pi);
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, an, pi);
        }
    }

    private static PendingIntent uyariIntent(Context c, int istek, String ad, int no, long baslangic,
                                             long an) {
        Intent i = new Intent(c, UyariAlici.class)
                .putExtra(EK_AD, ad)
                .putExtra(EK_NO, no)
                .putExtra(EK_BASLANGIC, baslangic)
                .putExtra(EK_UYARI, an);
        return PendingIntent.getBroadcast(c, istek, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static long milis(LocalDateTime t) {
        return t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }
}
