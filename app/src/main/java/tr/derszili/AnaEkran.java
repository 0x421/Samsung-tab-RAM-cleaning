package tr.derszili;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.NotificationManager;
import android.app.TimePickerDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class AnaEkran extends Activity {
    private static final Locale TR = new Locale("tr", "TR");
    private static final String[] GUN_KISA = {"Pzt", "Sal", "Çar", "Per", "Cum"};
    private static final String[] GUN_UZUN = {"Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma"};

    private Program program;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.ana_ekran);
        kenarBosluklari(findViewById(R.id.kok));
        Bildirim.kanallariKur(this);

        findViewById(R.id.azalt).setOnClickListener(v -> dakikaDegistir(-1));
        findViewById(R.id.artir).setOnClickListener(v -> dakikaDegistir(1));
        findViewById(R.id.sustur).setOnClickListener(v -> susturTiklandi());
        findViewById(R.id.dene).setOnClickListener(v -> {
            Zamanlayici.denemeKur(this, 10);
            Toast.makeText(this, "10 saniye sonra uyaracak. Ekranı kapatıp bekleyin.", Toast.LENGTH_LONG).show();
        });
        Switch ses = findViewById(R.id.ses);
        ses.setChecked(Kayit.sesAcik(this));
        ses.setOnCheckedChangeListener((d, acik) -> Kayit.sesYaz(this, acik));

        if (Build.VERSION.SDK_INT >= 33 && !Kayit.izinSoruldu(this)) {
            Kayit.izinSorulduYaz(this);
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        program = Kayit.oku(this);
        Zamanlayici.kur(this);
        ciz();
    }

    @Override
    public void onRequestPermissionsResult(int istek, String[] izinler, int[] sonuc) {
        super.onRequestPermissionsResult(istek, izinler, sonuc);
        izinUyarilariniCiz();
    }

    private void kaydet() {
        Kayit.yaz(this, program);
        Zamanlayici.kur(this);
        ciz();
    }

    private void ciz() {
        siradakiniCiz();
        izinUyarilariniCiz();
        tabloyuCiz();
        ((TextView) findViewById(R.id.dakika)).setText(program.dakikaOnce + " dk");
    }

    // ---- Sıradaki uyarı ----

    private void siradakiniCiz() {
        LocalDateTime simdi = LocalDateTime.now();
        boolean suskun = program.suskunMu(simdi.toLocalDate());
        Program.Uyari u = program.siradaki(simdi);
        TextView etiket = findViewById(R.id.siradaki_etiket);
        TextView zaman = findViewById(R.id.siradaki_zaman);
        TextView ders = findViewById(R.id.siradaki_ders);
        Button sustur = findViewById(R.id.sustur);

        etiket.setText(suskun ? "Susturuldu · sıradaki uyarı" : "Sıradaki uyarı");
        sustur.setText(suskun ? "Uyarıları aç" : "Sustur (tatil, izin)");
        if (u == null) {
            zaman.setText(suskun ? "Siz açana kadar kapalı" : "Ders yok");
            ders.setVisibility(View.GONE);
            return;
        }
        zaman.setText(gunAdi(u.uyariZamani.toLocalDate(), simdi.toLocalDate()) + " " + saat(u.uyariZamani));
        ders.setVisibility(View.VISIBLE);
        ders.setText(u.ad + " · " + u.dersNo + ". ders · zil " + saat(u.dersZamani));
    }

    private static String gunAdi(LocalDate gun, LocalDate bugun) {
        if (gun.equals(bugun)) return "Bugün";
        if (gun.equals(bugun.plusDays(1))) return "Yarın";
        if (gun.isBefore(bugun.plusDays(7))) return GUN_UZUN[gun.getDayOfWeek().getValue() - 1];
        return gun.format(DateTimeFormatter.ofPattern("d MMMM", TR));
    }

    private static String saat(LocalDateTime t) {
        return t.format(DateTimeFormatter.ofPattern("HH:mm"));
    }

    // ---- Susturma ----

    private void susturTiklandi() {
        LocalDate bugun = LocalDate.now();
        if (program.suskunMu(bugun)) {
            program.suskunBitis = null;
            kaydet();
            return;
        }
        String[] secenekler = {"Yalnızca bugün", "Derslerin başlayacağı günü seç", "Ben açana kadar"};
        new AlertDialog.Builder(this)
                .setTitle("Uyarıları sustur")
                .setItems(secenekler, (d, hangi) -> {
                    if (hangi == 1) {
                        tarihSec(bugun.plusDays(1));
                        return;
                    }
                    program.suskunBitis = hangi == 0 ? bugun.plusDays(1) : LocalDate.MAX;
                    kaydet();
                })
                .setNegativeButton("Vazgeç", null)
                .show();
    }

    private void tarihSec(LocalDate ilk) {
        DatePickerDialog d = new DatePickerDialog(this, (v, yil, ay, gun) -> {
            program.suskunBitis = LocalDate.of(yil, ay + 1, gun);
            kaydet();
        }, ilk.getYear(), ilk.getMonthValue() - 1, ilk.getDayOfMonth());
        d.show();
    }

    // ---- Haftalık tablo ----

    private void tabloyuCiz() {
        LinearLayout tablo = findViewById(R.id.tablo);
        tablo.removeAllViews();
        int bugun = LocalDate.now().getDayOfWeek().getValue() - 1;

        LinearLayout baslik = new LinearLayout(this);
        baslik.addView(hucre("", false, false, null), olcu());
        for (int g = 0; g < Program.GUN; g++) {
            TextView t = hucre(GUN_KISA[g], false, false, null);
            t.setTypeface(null, android.graphics.Typeface.BOLD);
            t.setTextColor(getColor(g == bugun ? R.color.vurgu : R.color.yazi_soluk));
            baslik.addView(t, olcu());
        }
        tablo.addView(baslik);

        for (int s = 0; s < Program.SAAT; s++) {
            final int sira = s;
            LinearLayout satir = new LinearLayout(this);
            TextView saat = hucre((s + 1) + ".\n" + dakikaYazi(program.zil[s]), false, false, v -> zilSec(sira));
            saat.setTextColor(getColor(R.color.yazi_soluk));
            saat.setContentDescription((s + 1) + ". ders zili " + dakikaYazi(program.zil[s]) + ", değiştir");
            satir.addView(saat, olcu());
            for (int g = 0; g < Program.GUN; g++) {
                final int gun = g;
                String ad = program.ders[g][s].trim();
                TextView t = hucre(ad.replaceFirst("\\s+", "\n"), true, !ad.isEmpty(), v -> dersDuzenle(gun, sira));
                t.setContentDescription(GUN_UZUN[g] + " " + (s + 1) + ". ders, " + (ad.isEmpty() ? "boş" : ad));
                satir.addView(t, olcu());
            }
            tablo.addView(satir);
        }
    }

    private LinearLayout.LayoutParams olcu() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(52), 1f);
        lp.setMargins(dp(2), dp(2), dp(2), dp(2));
        return lp;
    }

    private TextView hucre(String yazi, boolean kutu, boolean dolu, View.OnClickListener tik) {
        TextView t = new TextView(this);
        t.setText(yazi);
        t.setGravity(Gravity.CENTER);
        t.setTextSize(13);
        t.setMaxLines(2);
        t.setTextColor(getColor(R.color.yazi));
        if (kutu) t.setBackgroundResource(dolu ? R.drawable.hucre_dolu : R.drawable.hucre_bos);
        if (tik != null) t.setOnClickListener(tik);
        return t;
    }

    private void zilSec(int s) {
        new TimePickerDialog(this, (v, saat, dk) -> {
            program.zil[s] = saat * 60 + dk;
            kaydet();
        }, program.zil[s] / 60, program.zil[s] % 60, true).show();
    }

    private void dersDuzenle(int g, int s) {
        EditText giris = new EditText(this);
        giris.setSingleLine(true);
        giris.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        giris.setHint("Örnek: 8A MAT");
        giris.setText(program.ders[g][s]);
        giris.setSelection(giris.getText().length());
        FrameLayout cerceve = new FrameLayout(this);
        cerceve.setPadding(dp(20), dp(8), dp(20), 0);
        cerceve.addView(giris);
        new AlertDialog.Builder(this)
                .setTitle(GUN_UZUN[g] + " " + (s + 1) + ". ders")
                .setView(cerceve)
                .setPositiveButton("Kaydet", (d, w) -> {
                    program.ders[g][s] = giris.getText().toString().trim();
                    kaydet();
                })
                .setNeutralButton("Ders yok", (d, w) -> {
                    program.ders[g][s] = "";
                    kaydet();
                })
                .setNegativeButton("Vazgeç", null)
                .show();
    }

    private static String dakikaYazi(int dk) {
        return String.format(Locale.ROOT, "%02d:%02d", dk / 60, dk % 60);
    }

    private void dakikaDegistir(int fark) {
        int yeni = program.dakikaOnce + fark;
        if (yeni < Program.EN_AZ_ONCE || yeni > Program.EN_COK_ONCE) return;
        program.dakikaOnce = yeni;
        kaydet();
    }

    // ---- Eksik izinler ----

    private void izinUyarilariniCiz() {
        LinearLayout kutu = findViewById(R.id.izinler);
        kutu.removeAllViews();
        NotificationManager nm = getSystemService(NotificationManager.class);
        Uri paket = Uri.parse("package:" + getPackageName());

        if (!nm.areNotificationsEnabled()) {
            izinSatiri(kutu, "Bildirimler kapalı. Açmazsanız uyarı görünmez.",
                    new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
        }
        if (Build.VERSION.SDK_INT >= 31 && !Zamanlayici.tamZamanliMi(this)) {
            izinSatiri(kutu, "Alarm izni kapalı. Uyarı gecikebilir.",
                    new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, paket));
        }
        if (Build.VERSION.SDK_INT >= 34 && !nm.canUseFullScreenIntent()) {
            izinSatiri(kutu, "Tam ekran izni kapalı. Ekran kilitliyken büyük uyarı açılmaz.",
                    new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, paket));
        }
        if (!getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName())) {
            izinSatiri(kutu, "Telefon bu uygulamayı uyutabilir. Pil kısıtlamasını kaldırın.",
                    new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, paket));
        }
    }

    private void izinSatiri(LinearLayout kutu, String yazi, Intent ayar) {
        View satir = getLayoutInflater().inflate(R.layout.izin_satiri, kutu, false);
        ((TextView) satir.findViewById(R.id.izin_yazi)).setText(yazi);
        satir.findViewById(R.id.izin_duzelt).setOnClickListener(v -> {
            try {
                startActivity(ayar);
            } catch (ActivityNotFoundException e) {
                startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + getPackageName())));
            }
        });
        kutu.addView(satir);
    }

    private void kenarBosluklari(View kok) {
        kok.setOnApplyWindowInsetsListener((v, in) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets i = in.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                v.setPadding(i.left, i.top, i.right, i.bottom);
            } else {
                v.setPadding(in.getSystemWindowInsetLeft(), in.getSystemWindowInsetTop(),
                        in.getSystemWindowInsetRight(), in.getSystemWindowInsetBottom());
            }
            return in;
        });
    }

    private int dp(int d) {
        return Math.round(d * getResources().getDisplayMetrics().density);
    }
}
