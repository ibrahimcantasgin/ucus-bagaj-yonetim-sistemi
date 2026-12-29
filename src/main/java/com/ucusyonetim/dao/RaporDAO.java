package com.ucusyonetim.dao;

import com.ucusyonetim.config.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class RaporDAO {

    private static final DateTimeFormatter LOG_ZAMAN_FORMATI = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter UCUS_ZAMAN_FORMATI = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public static class RaporSonucu {
        private final String[] kolonlar;
        private final List<Object[]> satirlar;

        public RaporSonucu(String[] kolonlar, List<Object[]> satirlar) {
            this.kolonlar = kolonlar;
            this.satirlar = satirlar;
        }

        public String[] getKolonlar() {
            return kolonlar;
        }

        public List<Object[]> getSatirlar() {
            return satirlar;
        }
    }

    /**
     * Rapor 1: Uçuş Bazlı Yolcu ve Kargo Doluluk Oranları (+ Dinamik İndirim Fonksiyonu)
     */
    public RaporSonucu ucusBazliKargoDolulukRaporu() throws SQLException {
        String[] kolonlar = {
                "Uçuş Kodu", "Güzergah", "Uçak",
                "Yolcu (Doluluk)", "Kargo (Doluluk)",
                "Baz Fiyat (TL)", "Anlık İndirim (Function)", "İndirimli Fiyat (TL)", "Durum"
        };

        String sql =
                "SELECT u.ucus_kodu, " +
                "       (hk.iata_kodu || ' (' || hk.sehir || ') -> ' || hv.iata_kodu || ' (' || hv.sehir || ')') AS guzergah, " +
                "       (a.kuyruk_no || ' - ' || a.model) AS ucak_bilgi, " +
                "       u.mevcut_yolcu_sayisi, a.koltuk_kapasitesi, " +
                "       u.mevcut_kargo_yuku_kg, a.max_kargo_kapasitesi_kg, " +
                "       f.baz_fiyat, f.kargo_doluluk_yuzde, f.yolcu_doluluk_yuzde, " +
                "       f.indirim_orani, f.odenen_fiyat, f.indirim_aciklamasi, " +
                "       u.durum, u.kalkis_zamani " +
                "FROM ucuslar u " +
                "INNER JOIN ucaklar a ON u.ucak_id = a.id " +
                "INNER JOIN havalimanlari hk ON u.kalkis_havalimani_id = hk.id " +
                "INNER JOIN havalimanlari hv ON u.varis_havalimani_id = hv.id " +
                "CROSS JOIN LATERAL fn_bilet_fiyat_hesapla(u.id) f " +
                "ORDER BY f.kargo_doluluk_yuzde DESC, u.ucus_kodu";

        List<Object[]> satirlar = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            Timestamp simdi = new Timestamp(System.currentTimeMillis());
            while (rs.next()) {
                String durum = rs.getString("durum");
                Timestamp kalkis = rs.getTimestamp("kalkis_zamani");
                boolean satisaAcik = ("PLANLANDI".equals(durum) || "AKTIF".equals(durum))
                        && (kalkis == null || kalkis.after(simdi));
                satirlar.add(new Object[]{
                        rs.getString("ucus_kodu"),
                        rs.getString("guzergah"),
                        rs.getString("ucak_bilgi"),
                        rs.getInt("mevcut_yolcu_sayisi") + " / " + rs.getInt("koltuk_kapasitesi")
                                + " (%" + rs.getBigDecimal("yolcu_doluluk_yuzde") + ")",
                        rs.getBigDecimal("mevcut_kargo_yuku_kg") + " / " + rs.getBigDecimal("max_kargo_kapasitesi_kg")
                                + " kg (%" + rs.getBigDecimal("kargo_doluluk_yuzde") + ")",
                        rs.getBigDecimal("baz_fiyat") + " TL",
                        satisaAcik ? ("%" + rs.getInt("indirim_orani") + " — " + rs.getString("indirim_aciklamasi")) : "Satışa Kapalı",
                        satisaAcik ? (rs.getBigDecimal("odenen_fiyat") + " TL") : "-",
                        durum
                });
            }
        }
        return new RaporSonucu(kolonlar, satirlar);
    }

    /**
     * Rapor 2: Uçuşa Göre Yolcu, Beyan Bagaj ve Dinamik Bilet Fiyat Listesi
     */
    public RaporSonucu ucusaGoreYolcuVeBagajListesi(Integer ucusId) throws SQLException {
        String[] kolonlar = {
                "Uçuş Kodu", "Güzergah", "Kalkış Zamanı", "Uçuş Durumu", "PNR", "Yolcu",
                "Koltuk", "Beyan Aralığı (kg)", "Bagaj Toplamı (kg)",
                "İndirim (%)", "Ek Bagaj (TL)", "Ödenen (TL)", "Bilet Durumu"
        };

        String sql =
                "SELECT u.ucus_kodu, " +
                "       (hk.iata_kodu || ' -> ' || hv.iata_kodu) AS guzergah, " +
                "       u.kalkis_zamani, " +
                "       u.durum AS ucus_durumu, " +
                "       b.pnr_kodu, " +
                "       (y.ad || ' ' || y.soyad) AS yolcu_ad_soyad, " +
                "       b.koltuk_no, " +
                "       GREATEST(0, b.beyan_bagaj_kg - 5) AS min_beyan, " +
                "       b.beyan_bagaj_kg, " +
                "       COALESCE(SUM(bg.agirlik_kg), 0) AS toplam_agirlik, " +
                "       b.indirim_orani, " +
                "       b.ek_bagaj_ucreti, " +
                "       b.odenen_fiyat, " +
                "       b.bilet_durumu " +
                "FROM biletler b " +
                "INNER JOIN ucuslar u ON b.ucus_id = u.id " +
                "INNER JOIN havalimanlari hk ON u.kalkis_havalimani_id = hk.id " +
                "INNER JOIN havalimanlari hv ON u.varis_havalimani_id = hv.id " +
                "INNER JOIN yolcular y ON b.yolcu_id = y.id " +
                "LEFT JOIN bagajlar bg ON bg.bilet_id = b.id AND bg.durum <> 'IPTAL' " +
                (ucusId != null ? "WHERE u.id = ? " : "") +
                "GROUP BY u.ucus_kodu, hk.iata_kodu, hv.iata_kodu, u.kalkis_zamani, u.durum, b.pnr_kodu, y.ad, y.soyad, " +
                "         b.koltuk_no, b.beyan_bagaj_kg, b.indirim_orani, b.ek_bagaj_ucreti, b.odenen_fiyat, b.bilet_durumu " +
                "ORDER BY u.kalkis_zamani, u.ucus_kodu, b.koltuk_no";

        List<Object[]> satirlar = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (ucusId != null) {
                ps.setInt(1, ucusId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp kalkisTs = rs.getTimestamp("kalkis_zamani");
                    String kalkisStr = (kalkisTs != null) ? kalkisTs.toLocalDateTime().format(UCUS_ZAMAN_FORMATI) : "-";
                    satirlar.add(new Object[]{
                            rs.getString("ucus_kodu"),
                            rs.getString("guzergah"),
                            kalkisStr,
                            rs.getString("ucus_durumu"),
                            rs.getString("pnr_kodu"),
                            rs.getString("yolcu_ad_soyad"),
                            rs.getString("koltuk_no"),
                            rs.getBigDecimal("min_beyan") + " - " + rs.getBigDecimal("beyan_bagaj_kg"),
                            rs.getBigDecimal("toplam_agirlik"),
                            "%" + rs.getInt("indirim_orani"),
                            "+" + rs.getBigDecimal("ek_bagaj_ucreti") + " TL",
                            rs.getBigDecimal("odenen_fiyat") + " TL",
                            rs.getString("bilet_durumu")
                    });
                }
            }
        }
        return new RaporSonucu(kolonlar, satirlar);
    }

    /**
     * Rapor 3: Havalimanı Bazlı Sefer Sayıları (İptal seferler ayrı sütunda gösterilir)
     */
    public RaporSonucu havalimaniBazliSeferSayilari() throws SQLException {
        String[] kolonlar = {
                "IATA Kodu", "Havalimanı Adı", "Şehir",
                "Kalkış Seferi", "Varış Seferi", "Toplam Geçerli Sefer", "İptal Sefer"
        };

        String sql =
                "SELECT h.iata_kodu, h.ad, h.sehir, " +
                "       COUNT(DISTINCT CASE WHEN uk.durum <> 'IPTAL' THEN uk.id END) AS kalkis_sayisi, " +
                "       COUNT(DISTINCT CASE WHEN uv.durum <> 'IPTAL' THEN uv.id END) AS varis_sayisi, " +
                "       (COUNT(DISTINCT CASE WHEN uk.durum <> 'IPTAL' THEN uk.id END) " +
                "        + COUNT(DISTINCT CASE WHEN uv.durum <> 'IPTAL' THEN uv.id END)) AS toplam_sefer, " +
                "       (COUNT(DISTINCT CASE WHEN uk.durum = 'IPTAL' THEN uk.id END) " +
                "        + COUNT(DISTINCT CASE WHEN uv.durum = 'IPTAL' THEN uv.id END)) AS iptal_sefer " +
                "FROM havalimanlari h " +
                "LEFT JOIN ucuslar uk ON uk.kalkis_havalimani_id = h.id " +
                "LEFT JOIN ucuslar uv ON uv.varis_havalimani_id = h.id " +
                "GROUP BY h.id, h.iata_kodu, h.ad, h.sehir " +
                "ORDER BY toplam_sefer DESC, h.iata_kodu";

        List<Object[]> satirlar = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                satirlar.add(new Object[]{
                        rs.getString("iata_kodu"),
                        rs.getString("ad"),
                        rs.getString("sehir"),
                        rs.getInt("kalkis_sayisi"),
                        rs.getInt("varis_sayisi"),
                        rs.getInt("toplam_sefer"),
                        rs.getInt("iptal_sefer")
                });
            }
        }
        return new RaporSonucu(kolonlar, satirlar);
    }

    /**
     * Rapor 4: Sistem İşlem Logları (Audit Trigger Kayıtları)
     */
    public RaporSonucu islemLoglariRaporu(String tabloFiltre) throws SQLException {
        String[] kolonlar = {
                "Log ID", "Tablo", "İşlem Tipi", "Kayıt ID", "İşlemi Yapan", "Açıklama", "İşlem Zamanı"
        };

        boolean filtreVar = tabloFiltre != null && !tabloFiltre.isBlank() && !"TUMU".equals(tabloFiltre);
        String sql =
                "SELECT id, tablo_adi, islem_tipi, kayit_id, islem_yapan, aciklama, islem_zamani " +
                "FROM islem_loglari " +
                (filtreVar ? "WHERE tablo_adi = ? " : "") +
                "ORDER BY id DESC " +
                "LIMIT 200";

        List<Object[]> satirlar = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (filtreVar) {
                ps.setString(1, tabloFiltre);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("islem_zamani");
                    String zaman = (ts != null) ? ts.toLocalDateTime().format(LOG_ZAMAN_FORMATI) : "-";
                    satirlar.add(new Object[]{
                            rs.getInt("id"),
                            rs.getString("tablo_adi"),
                            rs.getString("islem_tipi"),
                            rs.getInt("kayit_id"),
                            rs.getString("islem_yapan"),
                            rs.getString("aciklama"),
                            zaman
                    });
                }
            }
        }
        return new RaporSonucu(kolonlar, satirlar);
    }
}
