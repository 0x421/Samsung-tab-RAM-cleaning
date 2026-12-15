package tr.derszili;

import android.content.Context;
import android.content.SharedPreferences;

import java.time.LocalDate;

/** Programı ve ayarları telefonda saklar. */
final class Kayit {
    private static final String DOSYA = "ders_zili";

    private Kayit() {}

    private static SharedPreferences ayar(Context c) {
        return c.getSharedPreferences(DOSYA, Context.MODE_PRIVATE);
    }

    static Program oku(Context c) {
        SharedPreferences a = ayar(c);
        Program p = new Program();
        for (int s = 0; s < Program.SAAT; s++) {
            p.zil[s] = a.getInt("zil_" + s, p.zil[s]);
            for (int g = 0; g < Program.GUN; g++) {
                p.ders[g][s] = a.getString("ders_" + g + "_" + s, p.ders[g][s]);
            }
        }
        p.dakikaOnce = a.getInt("dakika_once", p.dakikaOnce);
        p.dakikaSonra = a.getInt("dakika_sonra", p.dakikaSonra);
        long bitis = a.getLong("suskun_bitis", Long.MIN_VALUE);
        if (bitis == Long.MAX_VALUE) p.suskunBitis = LocalDate.MAX;
        else if (bitis != Long.MIN_VALUE) p.suskunBitis = LocalDate.ofEpochDay(bitis);
        return p;
    }

    static void yaz(Context c, Program p) {
        SharedPreferences.Editor e = ayar(c).edit();
        for (int s = 0; s < Program.SAAT; s++) {
            e.putInt("zil_" + s, p.zil[s]);
            for (int g = 0; g < Program.GUN; g++) e.putString("ders_" + g + "_" + s, p.ders[g][s]);
        }
        e.putInt("dakika_once", p.dakikaOnce);
        e.putInt("dakika_sonra", p.dakikaSonra);
        if (p.suskunBitis == null) e.remove("suskun_bitis");
        else if (p.suskunBitis.equals(LocalDate.MAX)) e.putLong("suskun_bitis", Long.MAX_VALUE);
        else e.putLong("suskun_bitis", p.suskunBitis.toEpochDay());
        e.apply();
    }

    static boolean sesAcik(Context c) {
        return ayar(c).getBoolean("ses", true);
    }

    static void sesYaz(Context c, boolean acik) {
        ayar(c).edit().putBoolean("ses", acik).apply();
    }

    static boolean titresimAcik(Context c) {
        return ayar(c).getBoolean("titresim", true);
    }

    static void titresimYaz(Context c, boolean acik) {
        ayar(c).edit().putBoolean("titresim", acik).apply();
    }

    static boolean izinSoruldu(Context c) {
        return ayar(c).getBoolean("izin_soruldu", false);
    }

    static void izinSorulduYaz(Context c) {
        ayar(c).edit().putBoolean("izin_soruldu", true).apply();
    }
}
