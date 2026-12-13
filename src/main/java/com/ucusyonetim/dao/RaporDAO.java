package com.ucusyonetim.dao;

import com.ucusyonetim.config.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class RaporDAO {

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
     * Rapor 1: Uçuş Bazlı Kargo Doluluk Oranları
     */
    public RaporSonucu ucusBazliKargoDolulukRaporu() throws SQLException {
        String[] kolonlar = {
                "Uçuş Kodu", "Güzergah", "Uçak (Kuyruk / Model)",
                "Mevcut Yük (kg)", "Max Kapasite (kg)", "Kalan Kapasite (kg)",
                "Doluluk Oranı (%)", "Durum"
        };

        String sql =
                "SELECT u.ucus_kodu, " +
                "       (hk.iata_kodu || ' (' || hk.sehir || ') -> ' || hv.iata_kodu || ' (' || hv.sehir || ')') AS guzergah, " +
                "       (a.kuyruk_no || ' - ' || a.model) AS ucak_bilgi, " +
                "       u.mevcut_kargo_yuku_kg, " +
                "       a.max_kargo_kapasitesi_kg, " +
                "       (a.max_kargo_kapasitesi_kg - u.mevcut_kargo_yuku_kg) AS kalan_kapasite, " +
                "       ROUND((u.mevcut_kargo_yuku_kg / a.max_kargo_kapasitesi_kg) * 100, 2) AS doluluk_orani, " +
                "       u.durum " +
                "FROM ucuslar u " +
                "INNER JOIN ucaklar a ON u.ucak_id = a.id " +
                "INNER JOIN havalimanlari hk ON u.kalkis_havalimani_id = hk.id " +
                "INNER JOIN havalimanlari hv ON u.varis_havalimani_id = hv.id " +
                "ORDER BY doluluk_orani DESC, u.ucus_kodu";

        List<Object[]> satirlar = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                satirlar.add(new Object[]{
                        rs.getString("ucus_kodu"),
                        rs.getString("guzergah"),
                        rs.getString("ucak_bilgi"),
                        rs.getBigDecimal("mevcut_kargo_yuku_kg"),
                        rs.getBigDecimal("max_kargo_kapasitesi_kg"),
                        rs.getBigDecimal("kalan_kapasite"),
                        rs.getBigDecimal("doluluk_orani") + " %",
                        rs.getString("durum")
                });
            }
        }
        return new RaporSonucu(kolonlar, satirlar);
    }

    /**
     * Rapor 2: Uçuşa Göre Yolcu ve Bagaj Listesi
     */
    public RaporSonucu ucusaGoreYolcuVeBagajListesi(Integer ucusId) throws SQLException {
        String[] kolonlar = {
                "Uçuş Kodu", "Güzergah", "PNR Kodu", "Yolcu Ad Soyad",
                "TC Kimlik No", "Koltuk", "Bilet Durumu",
                "Bagaj Sayısı", "Toplam Ağırlık (kg)"
        };

        String sql =
                "SELECT u.ucus_kodu, " +
                "       (hk.iata_kodu || ' -> ' || hv.iata_kodu) AS guzergah, " +
                "       b.pnr_kodu, " +
                "       (y.ad || ' ' || y.soyad) AS yolcu_ad_soyad, " +
                "       y.tc_kimlik_no, " +
                "       b.koltuk_no, " +
                "       b.bilet_durumu, " +
                "       COUNT(bg.id) AS bagaj_sayisi, " +
                "       COALESCE(SUM(bg.agirlik_kg), 0) AS toplam_agirlik " +
                "FROM biletler b " +
                "INNER JOIN ucuslar u ON b.ucus_id = u.id " +
                "INNER JOIN havalimanlari hk ON u.kalkis_havalimani_id = hk.id " +
                "INNER JOIN havalimanlari hv ON u.varis_havalimani_id = hv.id " +
                "INNER JOIN yolcular y ON b.yolcu_id = y.id " +
                "LEFT JOIN bagajlar bg ON bg.bilet_id = b.id " +
                (ucusId != null ? "WHERE u.id = ? " : "") +
                "GROUP BY u.ucus_kodu, hk.iata_kodu, hv.iata_kodu, b.pnr_kodu, y.ad, y.soyad, y.tc_kimlik_no, b.koltuk_no, b.bilet_durumu " +
                "ORDER BY u.ucus_kodu, b.koltuk_no";

        List<Object[]> satirlar = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (ucusId != null) {
                ps.setInt(1, ucusId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    satirlar.add(new Object[]{
                            rs.getString("ucus_kodu"),
                            rs.getString("guzergah"),
                            rs.getString("pnr_kodu"),
                            rs.getString("yolcu_ad_soyad"),
                            rs.getString("tc_kimlik_no"),
                            rs.getString("koltuk_no"),
                            rs.getString("bilet_durumu"),
                            rs.getInt("bagaj_sayisi"),
                            rs.getBigDecimal("toplam_agirlik")
                    });
                }
            }
        }
        return new RaporSonucu(kolonlar, satirlar);
    }

    /**
     * Rapor 3: Havalimanı Bazlı Sefer Sayıları
     */
    public RaporSonucu havalimaniBazliSeferSayilari() throws SQLException {
        String[] kolonlar = {
                "IATA Kodu", "Havalimanı Adı", "Şehir",
                "Kalkış Sefer Sayısı", "Varış Sefer Sayısı", "Toplam Sefer Sayısı"
        };

        String sql =
                "SELECT h.iata_kodu, h.ad, h.sehir, " +
                "       COUNT(DISTINCT uk.id) AS kalkis_sayisi, " +
                "       COUNT(DISTINCT uv.id) AS varis_sayisi, " +
                "       (COUNT(DISTINCT uk.id) + COUNT(DISTINCT uv.id)) AS toplam_sefer " +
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
                        rs.getInt("toplam_sefer")
                });
            }
        }
        return new RaporSonucu(kolonlar, satirlar);
    }
}
