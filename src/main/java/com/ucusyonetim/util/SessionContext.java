package com.ucusyonetim.util;

/**
 * Uygulama oturumundaki aktif kullanıcı bilgisini tutar.
 * DatabaseConnection bu bilgiyi PostgreSQL ApplicationName olarak iletir;
 * böylece audit trigger'ları işlemi kimin yaptığını ekstra sorgu açmadan kaydedebilir.
 */
public final class SessionContext {

    private static volatile String aktifKullaniciAdi = "SISTEM";

    private SessionContext() {
    }

    public static String getAktifKullaniciAdi() {
        return (aktifKullaniciAdi != null && !aktifKullaniciAdi.isBlank()) ? aktifKullaniciAdi : "SISTEM";
    }

    public static void setAktifKullaniciAdi(String kullaniciAdi) {
        if (kullaniciAdi == null || kullaniciAdi.trim().isEmpty()) {
            aktifKullaniciAdi = "SISTEM";
        } else {
            aktifKullaniciAdi = kullaniciAdi.trim();
        }
    }

    public static void temizle() {
        aktifKullaniciAdi = "SISTEM";
    }
}
