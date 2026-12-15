package tr.derszili;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.NotificationManager;
import android.app.TimePickerDialog;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.InputType;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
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

    private static final int[] DAKIKA_SECENEK = {0, 1, 2, 3, 5, 10, 15};
    private static final int EN_GENIS = 560;

    /** Ekran açıkken kalan süreyi her dakika başında ve saat değişince yeniler; gün değişmişse tabloyu da. */
    private final BroadcastReceiver dakikaBasi = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            if (LocalDate.now().equals(cizilenGun)) siradakiniCiz();
            else ciz();
        }
    };
    private LocalDate cizilenGun;
    private Program program;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.ana_ekran);
        kenarBosluklari(findViewById(R.id.kok));
        Bildirim.kanallariKur(this);

        findViewById(R.id.once).setOnClickListener(v -> dakikaSec(false));
        findViewById(R.id.sonra).setOnClickListener(v -> dakikaSec(true));
        findViewById(R.id.sustur).setOnClickListener(v -> susturTiklandi());
        findViewById(R.id.ses).setOnClickListener(v -> {
            Kayit.sesYaz(this, !Kayit.sesAcik(this));
            altCubuguCiz();
        });
        findViewById(R.id.titresim).setOnClickListener(v -> {
            Kayit.titresimYaz(this, !Kayit.titresimAcik(this));
            altCubuguCiz();
        });
        findViewById(R.id.dene).setOnClickListener(v -> {
            Zamanlayici.denemeKur(this, 10);
            bilgi("10 saniye sonra uyaracak. Ekranı kapatıp bekleyin.");
        });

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
        IntentFilter saat = new IntentFilter(Intent.ACTION_TIME_TICK);
        saat.addAction(Intent.ACTION_TIME_CHANGED);
        saat.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        registerReceiver(dakikaBasi, saat);
    }

    @Override
    protected void onPause() {
        unregisterReceiver(dakikaBasi);
        super.onPause();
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
        cizilenGun = LocalDate.now();
        siradakiniCiz();
        izinUyarilariniCiz();
        tabloyuCiz();
        altCubuguCiz();
    }

    private void altCubuguCiz() {
        int once = program.dakikaOnce;
        int sonra = program.dakikaSonra;
        secenekCiz(R.id.once, once > 0 ? once + " dk önce" : "Önce", once > 0);
        secenekCiz(R.id.sonra, sonra > 0 ? sonra + " dk sonra" : "Sonra", sonra > 0);
        secenekCiz(R.id.sustur, "Sustur", program.suskunMu(LocalDate.now()));
        secenekCiz(R.id.ses, "Ses", Kayit.sesAcik(this));
        secenekCiz(R.id.titresim, "Titreşim", Kayit.titresimAcik(this));
    }

    /** Açık olan seçeneğin yanına tik koyar. */
    private void secenekCiz(int id, String yazi, boolean acik) {
        TextView t = findViewById(id);
        SpannableString y = new SpannableString(acik ? yazi + "\u00A0✓" : yazi);
        if (acik) {
            y.setSpan(new ForegroundColorSpan(getColor(R.color.vurgu)), yazi.length(), y.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        t.setText(y);
        t.setTextColor(getColor(acik ? R.color.yazi : R.color.yazi_soluk));
        t.setContentDescription(yazi + (acik ? ", açık" : ", kapalı"));
    }

    private void bilgi(String yazi) {
        Toast.makeText(this, yazi, Toast.LENGTH_LONG).show();
    }

    // ---- Sıradaki ders ----

    private void siradakiniCiz() {
        LocalDateTime simdi = LocalDateTime.now();
        boolean suskun = program.suskunMu(simdi.toLocalDate());
        Program.Uyari u = program.siradakiDers(simdi);
        TextView etiket = findViewById(R.id.siradaki_etiket);
        TextView zaman = findViewById(R.id.siradaki_zaman);
        TextView ders = findViewById(R.id.siradaki_ders);
        TextView kalan = findViewById(R.id.siradaki_kalan);

        if (u == null) {
            etiket.setText(suskun ? "Siz açana kadar" : "Programda");
            zaman.setText(suskun ? "Sessiz" : "Ders yok");
            ders.setText("");
            kalan.setText("");
            return;
        }
        String gun = gunAdi(u.dersZamani.toLocalDate(), simdi.toLocalDate());
        boolean kapali = program.dakikaOnce == 0 && program.dakikaSonra == 0;
        etiket.setText(suskun ? "Susturuldu · " + gun : kapali ? "Uyarı kapalı · " + gun : gun);
        zaman.setText(saat(u.dersZamani));
        ders.setText(u.ad + " · " + u.dersNo + ". ders");
        kalan.setText(Program.kalan(simdi, u.dersZamani));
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
        baslik.addView(hucre("", R.color.yazi_soluk, null), olcu(32));
        for (int g = 0; g < Program.GUN; g++) {
            baslik.addView(hucre(GUN_KISA[g], g == bugun ? R.color.vurgu : R.color.yazi_soluk, null), olcu(32));
        }
        tablo.addView(baslik);

        for (int s = 0; s < Program.SAAT; s++) {
            final int sira = s;
            LinearLayout satir = new LinearLayout(this);
            satir.setBaselineAligned(false);
            TextView zil = hucre(dakikaYazi(program.zil[s]), R.color.yazi_soluk, v -> zilSec(sira));
            zil.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            zil.setContentDescription((s + 1) + ". ders zili " + dakikaYazi(program.zil[s]) + ", değiştir");
            satir.addView(zil, olcu(48));
            for (int g = 0; g < Program.GUN; g++) {
                final int gun = g;
                String ad = program.ders[g][s].trim();
                int renk = ad.isEmpty() ? R.color.silik : g == bugun ? R.color.vurgu : R.color.yazi;
                TextView t = hucre(ad.isEmpty() ? "–" : ikiSatir(ad), renk, v -> dersDuzenle(gun, sira));
                t.setContentDescription(GUN_UZUN[g] + " " + (s + 1) + ". ders, " + (ad.isEmpty() ? "boş" : ad));
                satir.addView(t, olcu(48));
            }
            tablo.addView(satir);
        }
    }

    /** "8A MAT" → üstte sınıf, altında küçük harflerle ders. */
    private static CharSequence ikiSatir(String ad) {
        SpannableString y = new SpannableString(ad.replaceFirst("\\s+", "\n"));
        int alt = y.toString().indexOf('\n');
        if (alt >= 0) y.setSpan(new RelativeSizeSpan(0.8f), alt, y.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return y;
    }

    private LinearLayout.LayoutParams olcu(int boy) {
        return new LinearLayout.LayoutParams(0, dp(boy), 1f);
    }

    private TextView hucre(CharSequence yazi, int renk, View.OnClickListener tik) {
        TextView t = new TextView(this);
        t.setText(yazi);
        t.setGravity(Gravity.CENTER);
        t.setTextSize(15);
        t.setMaxLines(2);
        t.setTextColor(getColor(renk));
        if (tik != null) {
            TypedValue dalga = new TypedValue();
            getTheme().resolveAttribute(android.R.attr.selectableItemBackground, dalga, true);
            t.setBackgroundResource(dalga.resourceId);
            t.setOnClickListener(tik);
        }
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

    private void dakikaSec(boolean sonra) {
        String ek = sonra ? " dakika sonra" : " dakika önce";
        int simdiki = sonra ? program.dakikaSonra : program.dakikaOnce;
        String[] yazilar = new String[DAKIKA_SECENEK.length];
        int secili = -1;
        for (int i = 0; i < DAKIKA_SECENEK.length; i++) {
            yazilar[i] = DAKIKA_SECENEK[i] == 0 ? "Kapalı" : DAKIKA_SECENEK[i] + ek;
            if (DAKIKA_SECENEK[i] == simdiki) secili = i;
        }
        new AlertDialog.Builder(this)
                .setTitle(sonra ? "Zilden ne kadar sonra?" : "Zilden ne kadar önce?")
                .setSingleChoiceItems(yazilar, secili, (d, hangi) -> {
                    if (sonra) program.dakikaSonra = DAKIKA_SECENEK[hangi];
                    else program.dakikaOnce = DAKIKA_SECENEK[hangi];
                    kaydet();
                    d.dismiss();
                })
                .setNegativeButton("Vazgeç", null)
                .show();
    }

    // ---- Eksik izinler ----

    private void izinUyarilariniCiz() {
        LinearLayout kutu = findViewById(R.id.izinler);
        kutu.removeAllViews();
        NotificationManager nm = getSystemService(NotificationManager.class);
        Uri paket = Uri.parse("package:" + getPackageName());

        if (!nm.areNotificationsEnabled()) {
            izinSatiri(kutu, "Bildirimler kapalı, uyarı görünmez. Açın ›",
                    new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
        }
        if (Build.VERSION.SDK_INT >= 31 && !Zamanlayici.tamZamanliMi(this)) {
            izinSatiri(kutu, "Alarm izni kapalı, uyarı gecikebilir. Açın ›",
                    new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, paket));
        }
        if (Build.VERSION.SDK_INT >= 34 && !nm.canUseFullScreenIntent()) {
            izinSatiri(kutu, "Kilit ekranında uyarı izni kapalı. Açın ›",
                    new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, paket));
        }
        if (!getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName())) {
            izinSatiri(kutu, "Pil kısıtlamasını kaldırın ›",
                    new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, paket));
        }
    }

    private void izinSatiri(LinearLayout kutu, String yazi, Intent ayar) {
        TextView satir = (TextView) getLayoutInflater().inflate(R.layout.izin_satiri, kutu, false);
        satir.setText(yazi);
        satir.setOnClickListener(v -> {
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
        // Tablette yazılar kenarlara dağılmasın diye içerik ortada tutulur.
        int bos = Math.max(0, dp(getResources().getConfiguration().screenWidthDp - EN_GENIS) / 2);
        View icerik = findViewById(R.id.icerik);
        icerik.setPadding(icerik.getPaddingLeft() + bos, icerik.getPaddingTop(),
                icerik.getPaddingRight() + bos, icerik.getPaddingBottom());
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
