package com.ucusyonetim.util;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Uygulama genelinde kullanılan giriş ve iş kuralı doğrulama yardımcısı.
 */
public final class ValidationUtil {

    private static final Pattern PAT_KULLANICI_ADI = Pattern.compile("^[a-zA-Z0-9._-]{3,50}$");
    private static final Pattern PAT_AD_SOYAD = Pattern.compile("^[\\p{L}][\\p{L}\\s'\\-.]{1,49}$");
    private static final Pattern PAT_TAM_AD_SOYAD = Pattern.compile("^[\\p{L}][\\p{L}\\s'\\-.]{1,99}$");
    private static final Pattern PAT_EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PAT_TELEFON_KARAKTER = Pattern.compile("^\\+?[0-9][0-9\\s\\-()]{8,18}[0-9]$");
    private static final Pattern PAT_IATA = Pattern.compile("^[A-Z]{3}$");
    private static final Pattern PAT_KUYRUK_NO = Pattern.compile("^(?=.*[A-Z])[A-Z0-9\\-]{3,20}$");
    private static final Pattern PAT_UCUS_KODU = Pattern.compile("^[A-Z0-9]{2,3}[0-9]{1,4}[A-Z]?$");
    private static final Pattern PAT_PNR = Pattern.compile("^[A-Z0-9]{5,10}$");
    private static final Pattern PAT_ETIKET = Pattern.compile("^[A-Z0-9\\-]{4,20}$");
    private static final Pattern PAT_KOLTUK = Pattern.compile("^([1-9][0-9]*)([A-F])$");

    public static final BigDecimal MAX_KABIN_BAGAJ_KG = new BigDecimal("10.00");
    public static final BigDecimal MAX_BEYAN_BAGAJ_KG = new BigDecimal("100.00");
    public static final BigDecimal MIN_KARGO_KAPASITE_KG = new BigDecimal("50.00");
    public static final BigDecimal MAX_KARGO_KAPASITE_KG = new BigDecimal("250000.00");
    public static final BigDecimal MIN_BILET_FIYATI = new BigDecimal("100.00");
    public static final BigDecimal MAX_BILET_FIYATI = new BigDecimal("500000.00");
    public static final int MIN_KOLTUK_KAPASITE = 1;
    public static final int MAX_KOLTUK_KAPASITE = 850;
    public static final int MIN_SIFRE_UZUNLUK = 4;

    private ValidationUtil() {
    }

    public static boolean gecerliKullaniciAdi(String deger) {
        return deger != null && PAT_KULLANICI_ADI.matcher(deger.trim()).matches();
    }

    public static boolean gecerliSifre(String sifre) {
        return sifre != null
                && sifre.length() >= MIN_SIFRE_UZUNLUK
                && sifre.length() <= 64
                && !sifre.trim().isEmpty();
    }

    public static boolean gecerliAdVeyaSoyad(String deger) {
        return deger != null && PAT_AD_SOYAD.matcher(deger.trim()).matches();
    }

    public static boolean gecerliTamAdSoyad(String deger) {
        return deger != null && PAT_TAM_AD_SOYAD.matcher(deger.trim()).matches();
    }

    /**
     * Türkiye TC Kimlik Numarası algoritma doğrulaması:
     * - 11 rakamdan oluşur, 0 ile başlayamaz.
     * - 10. hane: ((1,3,5,7,9. haneler toplamı * 7) - (2,4,6,8. haneler toplamı)) mod 10
     * - 11. hane: ilk 10 hanenin toplamı mod 10 (çift rakam)
     */
    public static boolean gecerliTcKimlikNo(String tc) {
        if (tc == null) {
            return false;
        }
        String t = tc.trim();
        if (!t.matches("^[1-9][0-9]{10}$")) {
            return false;
        }
        int[] d = new int[11];
        for (int i = 0; i < 11; i++) {
            d[i] = t.charAt(i) - '0';
        }
        int tekToplam = d[0] + d[2] + d[4] + d[6] + d[8];
        int ciftToplam = d[1] + d[3] + d[5] + d[7];
        int hane10 = ((tekToplam * 7) - ciftToplam) % 10;
        if (hane10 < 0) {
            hane10 += 10;
        }
        if (d[9] != hane10) {
            return false;
        }
        int ilk10Toplam = 0;
        for (int i = 0; i < 10; i++) {
            ilk10Toplam += d[i];
        }
        return d[10] == (ilk10Toplam % 10);
    }

    public static boolean gecerliTelefon(String telefon) {
        if (telefon == null) {
            return false;
        }
        String t = telefon.trim();
        if (t.length() > 20 || !PAT_TELEFON_KARAKTER.matcher(t).matches()) {
            return false;
        }
        String rakamlar = t.replaceAll("[^0-9]", "");
        return rakamlar.length() >= 10 && rakamlar.length() <= 15;
    }

    public static boolean gecerliEmail(String email) {
        if (email == null) {
            return false;
        }
        String e = email.trim();
        return e.length() <= 100 && PAT_EMAIL.matcher(e).matches();
    }

    public static boolean gecerliIata(String iata) {
        return iata != null && PAT_IATA.matcher(iata.trim().toUpperCase(Locale.ROOT)).matches();
    }

    public static boolean gecerliKuyrukNo(String kuyrukNo) {
        return kuyrukNo != null && PAT_KUYRUK_NO.matcher(kuyrukNo.trim().toUpperCase(Locale.ROOT)).matches();
    }

    public static boolean gecerliUcusKodu(String kod) {
        if (kod == null) {
            return false;
        }
        String k = kod.trim().toUpperCase(Locale.ROOT);
        return k.length() <= 20 && PAT_UCUS_KODU.matcher(k).matches();
    }

    public static boolean gecerliPnr(String pnr) {
        return pnr != null && PAT_PNR.matcher(pnr.trim().toUpperCase(Locale.ROOT)).matches();
    }

    public static boolean gecerliEtiketNo(String etiket) {
        return etiket != null && PAT_ETIKET.matcher(etiket.trim().toUpperCase(Locale.ROOT)).matches();
    }

    /**
     * Uçağın koltuk kapasitesine göre her sıradaki koltuk sayısını döndürür.
     * Küçük/VIP jetler (<= 12 koltuk): A-B (2'li düzen)
     * Standart yolcu uçakları (> 12 koltuk): A-F (6'lı düzen)
     */
    public static int siradakiKoltukSayisi(int koltukKapasitesi) {
        return koltukKapasitesi <= 12 ? 2 : 6;
    }

    /**
     * Verilen koltuk numarasını format (Sıra + A-F) ve uçak koltuk kapasitesine göre doğrular.
     * Geçerliyse null, geçersizse kullanıcıya gösterilecek hata mesajını döndürür.
     */
    public static String koltukDogrula(String koltukNo, int koltukKapasitesi) {
        if (koltukNo == null || koltukNo.trim().isEmpty()) {
            return "Koltuk numarası boş bırakılamaz (örn: 12A).";
        }
        String k = koltukNo.trim().toUpperCase(Locale.ROOT);
        if (k.length() > 5) {
            return "Koltuk numarası en fazla 5 karakter olabilir (örn: 12A).";
        }
        Matcher m = PAT_KOLTUK.matcher(k);
        if (!m.matches()) {
            return "Geçersiz koltuk numarası: '" + k + "'. Sıra numarası ve ardından A-F harflerinden biri girilmelidir (örn: 15A, 12F).";
        }

        if (koltukKapasitesi <= 0) {
            return null;
        }

        int sira = Integer.parseInt(m.group(1));
        int harfIdx = (m.group(2).charAt(0) - 'A') + 1;
        int siradaki = siradakiKoltukSayisi(koltukKapasitesi);
        int maxSira = (koltukKapasitesi + siradaki - 1) / siradaki;
        char maxHarf = (char) ('A' + siradaki - 1);

        if (harfIdx > siradaki) {
            return String.format(
                    "Bu uçak (%d koltuk) %s düzenindedir; yalnızca A-%c harfleri kullanılabilir (örn: 1A–%d%c).",
                    koltukKapasitesi, (siradaki == 2 ? "2'li (A-B)" : "6'lı (A-F)"), maxHarf, maxSira, maxHarf
            );
        }

        int koltukSiraNo = (sira - 1) * siradaki + harfIdx;
        if (koltukSiraNo > koltukKapasitesi) {
            int sonSiraHarfSayisi = koltukKapasitesi - (maxSira - 1) * siradaki;
            char sonKoltukHarf = (char) ('A' + sonSiraHarfSayisi - 1);
            return String.format(
                    "'%s' bu uçağın (%d koltuk) kapasitesi dışındadır! Geçerli aralık: 1A – %d%c.",
                    k, koltukKapasitesi, maxSira, sonKoltukHarf
            );
        }
        return null;
    }

    /**
     * Bir uçak için geçerli tüm koltukları sırayla üretir; dolu olanları hariç tutar.
     */
    public static List<String> bosKoltuklariUret(int koltukKapasitesi, Set<String> doluKoltuklar, String dahilEdilecekKoltuk) {
        List<String> boslar = new ArrayList<>();
        if (koltukKapasitesi <= 0) {
            return boslar;
        }
        int siradaki = siradakiKoltukSayisi(koltukKapasitesi);
        String dahil = dahilEdilecekKoltuk != null ? dahilEdilecekKoltuk.trim().toUpperCase(Locale.ROOT) : null;
        int uretilen = 0;
        int sira = 1;
        while (uretilen < koltukKapasitesi) {
            for (int c = 0; c < siradaki && uretilen < koltukKapasitesi; c++) {
                String koltuk = sira + String.valueOf((char) ('A' + c));
                uretilen++;
                boolean dolu = doluKoltuklar != null && doluKoltuklar.contains(koltuk);
                if (!dolu || koltuk.equals(dahil)) {
                    boslar.add(koltuk);
                }
            }
            sira++;
        }
        return boslar;
    }
}
