package tr.derszili;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/** Haftalık ders programı ve sıradaki uyarının hesabı. Android'e bağlı değildir, tek başına sınanabilir. */
public final class Program {
    public static final int GUN = 5;
    public static final int SAAT = 7;

    /** Zil saatleri (gece yarısından itibaren dakika). 1. ders öğretmen zili, diğerleri giriş zili. */
    static final int[] VARSAYILAN_ZIL = {
            7 * 60 + 58, 8 * 60 + 38, 9 * 60 + 24, 10 * 60 + 4, 10 * 60 + 43, 11 * 60 + 23, 12 * 60 + 3
    };

    static final String[][] VARSAYILAN_DERS = {
            {"", "", "", "", "", "", ""},
            {"5A MAT", "8B MBU", "8A MBU", "5B MAT", "", "8A MAT", "8A MAT"},
            {"8B MAT", "8A MAT", "5B MAT", "5B MAT", "", "8B MBU", "5A REH"},
            {"8B MAT", "8B MAT", "", "5B MAT", "5B MAT", "5A MAT", "5A MAT"},
            {"8B MAT", "8B MAT", "5A MAT", "5A MAT", "8A MAT", "8A MAT", "8A MBU"},
    };

    public final int[] zil = VARSAYILAN_ZIL.clone();
    public final String[][] ders = new String[GUN][SAAT];
    /** Zilden kaç dakika önce / sonra uyarılacak; 0 kapalı. */
    public int dakikaOnce = 1;
    public int dakikaSonra = 0;

    /** Uyarıların yeniden başlayacağı gün; null ise susturulmamış, LocalDate.MAX ise açılana kadar kapalı. */
    public LocalDate suskunBitis = null;

    public Program() {
        for (int g = 0; g < GUN; g++) {
            for (int s = 0; s < SAAT; s++) ders[g][s] = VARSAYILAN_DERS[g][s];
        }
    }

    public static final class Uyari {
        public final LocalDateTime uyariZamani;
        public final LocalDateTime dersZamani;
        public final int dersNo;
        public final String ad;

        Uyari(LocalDateTime uyariZamani, LocalDateTime dersZamani, int dersNo, String ad) {
            this.uyariZamani = uyariZamani;
            this.dersZamani = dersZamani;
            this.dersNo = dersNo;
            this.ad = ad;
        }
    }

    public boolean suskunMu(LocalDate bugun) {
        return suskunBitis != null && bugun.isBefore(suskunBitis);
    }

    /** Verilen andan sonraki ilk uyarı (zilden önceki ya da sonraki). Yoksa null. */
    public Uyari siradaki(LocalDateTime simdi) {
        Uyari once = dakikaOnce > 0 ? ilk(simdi, -dakikaOnce) : null;
        Uyari sonra = dakikaSonra > 0 ? ilk(simdi, dakikaSonra) : null;
        if (once == null) return sonra;
        if (sonra == null) return once;
        return sonra.uyariZamani.isBefore(once.uyariZamani) ? sonra : once;
    }

    /** Uyarı ayarlarından bağımsız olarak zili henüz çalmamış ilk ders. */
    public Uyari siradakiDers(LocalDateTime simdi) {
        return ilk(simdi, 0);
    }

    /** Zile kalan süre, telefonun saatiyle uyumlu olsun diye saniyeler atılarak hesaplanır. */
    public static String kalan(LocalDateTime simdi, LocalDateTime zil) {
        long dk = Duration.between(simdi.truncatedTo(ChronoUnit.MINUTES), zil).toMinutes();
        long gun = dk / 1440;
        long saat = dk % 1440 / 60;
        long dakika = dk % 60;
        String y;
        if (gun > 0) y = gun + " gün" + (saat > 0 ? " " + saat + " saat" : "");
        else if (saat > 0) y = saat + " saat" + (dakika > 0 ? " " + dakika + " dakika" : "");
        else y = dakika + " dakika";
        return y + " kaldı";
    }

    /** Zile göre "kayma" dakika ötedeki anı simdi'den sonra olan ilk ders. */
    private Uyari ilk(LocalDateTime simdi, int kayma) {
        LocalDate ilkGun = simdi.toLocalDate();
        if (suskunMu(ilkGun)) {
            if (suskunBitis.equals(LocalDate.MAX)) return null;
            ilkGun = suskunBitis;
        }
        // 8 gün: bugünün geçmiş dersleri bir hafta sonra aynı güne denk gelebilir.
        for (int i = 0; i < 8; i++) {
            LocalDate gun = ilkGun.plusDays(i);
            int g = gun.getDayOfWeek().getValue() - 1;
            if (g >= GUN) continue;
            Uyari enYakin = null;
            for (int s = 0; s < SAAT; s++) {
                String ad = ders[g][s] == null ? "" : ders[g][s].trim();
                if (ad.isEmpty()) continue;
                LocalDateTime baslangic = gun.atStartOfDay().plusMinutes(zil[s]);
                LocalDateTime an = baslangic.plusMinutes(kayma);
                if (!an.isAfter(simdi)) continue;
                if (enYakin == null || an.isBefore(enYakin.uyariZamani)) {
                    enYakin = new Uyari(an, baslangic, s + 1, ad);
                }
            }
            if (enYakin != null) return enYakin;
        }
        return null;
    }
}
