package com.ucusyonetim.dao;

import com.ucusyonetim.config.DatabaseConnection;
import com.ucusyonetim.model.Bilet;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class BiletDAO {

    /**
     * PostgreSQL fn_bilet_fiyat_hesapla(ucus_id) FUNCTION dönüş modeli.
     */
    public static class FiyatOnizleme {
        private final BigDecimal bazFiyat;
        private final BigDecimal kargoDolulukYuzde;
        private final BigDecimal yolcuDolulukYuzde;
        private final int indirimOrani;
        private final BigDecimal ekBagajUcreti;
        private final BigDecimal odenenFiyat;
        private final String indirimAciklamasi;

        public FiyatOnizleme(BigDecimal bazFiyat, BigDecimal kargoDolulukYuzde, BigDecimal yolcuDolulukYuzde,
                             int indirimOrani, BigDecimal ekBagajUcreti, BigDecimal odenenFiyat, String indirimAciklamasi) {
            this.bazFiyat = bazFiyat;
            this.kargoDolulukYuzde = kargoDolulukYuzde;
            this.yolcuDolulukYuzde = yolcuDolulukYuzde;
            this.indirimOrani = indirimOrani;
            this.ekBagajUcreti = ekBagajUcreti;
            this.odenenFiyat = odenenFiyat;
            this.indirimAciklamasi = indirimAciklamasi;
        }

        public BigDecimal getBazFiyat() { return bazFiyat; }
        public BigDecimal getKargoDolulukYuzde() { return kargoDolulukYuzde; }
        public BigDecimal getYolcuDolulukYuzde() { return yolcuDolulukYuzde; }
        public int getIndirimOrani() { return indirimOrani; }
        public BigDecimal getEkBagajUcreti() { return ekBagajUcreti; }
        public BigDecimal getOdenenFiyat() { return odenenFiyat; }
        public String getIndirimAciklamasi() { return indirimAciklamasi; }
    }

    private static final String BASE_SELECT =
            "SELECT b.id, b.pnr_kodu, b.ucus_id, b.yolcu_id, b.koltuk_no, b.bilet_durumu, " +
            "       b.beyan_bagaj_kg, b.baz_fiyat, b.indirim_orani, b.ek_bagaj_ucreti, b.odenen_fiyat, b.indirim_aciklamasi, " +
            "       u.ucus_kodu, u.kalkis_zamani, u.varis_zamani, u.durum AS ucus_durumu, " +
            "       (hk.iata_kodu || ' -> ' || hv.iata_kodu) AS guzergah, " +
            "       (y.ad || ' ' || y.soyad) AS yolcu_ad_soyad, " +
            "       y.tc_kimlik_no AS yolcu_tc, " +
            "       COALESCE((SELECT SUM(bg.agirlik_kg) FROM bagajlar bg WHERE bg.bilet_id = b.id AND bg.durum <> 'IPTAL'), 0) AS mevcut_bagaj_toplam_kg " +
            "FROM biletler b " +
            "INNER JOIN ucuslar u ON b.ucus_id = u.id " +
            "INNER JOIN havalimanlari hk ON u.kalkis_havalimani_id = hk.id " +
            "INNER JOIN havalimanlari hv ON u.varis_havalimani_id = hv.id " +
            "INNER JOIN yolcular y ON b.yolcu_id = y.id ";

    public FiyatOnizleme fiyatOnizlemeGetir(int ucusId) throws SQLException {
        return fiyatOnizlemeGetir(ucusId, new BigDecimal("40.00"));
    }

    /**
     * Doğrudan PostgreSQL FUNCTION (fn_bilet_fiyat_hesapla) çağırarak
     * seçili uçuşun doluluk indirimini ve beyan edilen bagaj ağırlığına göre ek ücreti hesaplar.
     */
    public FiyatOnizleme fiyatOnizlemeGetir(int ucusId, BigDecimal beyanBagajKg) throws SQLException {
        String sql = "SELECT baz_fiyat, kargo_doluluk_yuzde, yolcu_doluluk_yuzde, " +
                "indirim_orani, ek_bagaj_ucreti, odenen_fiyat, indirim_aciklamasi " +
                "FROM fn_bilet_fiyat_hesapla(?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, ucusId);
            ps.setBigDecimal(2, beyanBagajKg);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new FiyatOnizleme(
                            rs.getBigDecimal("baz_fiyat"),
                            rs.getBigDecimal("kargo_doluluk_yuzde"),
                            rs.getBigDecimal("yolcu_doluluk_yuzde"),
                            rs.getInt("indirim_orani"),
                            rs.getBigDecimal("ek_bagaj_ucreti"),
                            rs.getBigDecimal("odenen_fiyat"),
                            rs.getString("indirim_aciklamasi")
                    );
                }
            }
        }
        return null;
    }

    public List<Bilet> tumunuGetir() throws SQLException {
        List<Bilet> liste = new ArrayList<>();
        String sql = BASE_SELECT + "ORDER BY u.kalkis_zamani, b.id";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(mapRow(rs));
            }
        }
        return liste;
    }

    public List<Bilet> ara(String aranan) throws SQLException {
        if (aranan == null || aranan.trim().isEmpty()) {
            return tumunuGetir();
        }
        List<Bilet> liste = new ArrayList<>();
        String desen = "%" + aranan.trim() + "%";
        String sql = BASE_SELECT +
                "WHERE b.pnr_kodu ILIKE ? OR u.ucus_kodu ILIKE ? OR b.koltuk_no ILIKE ? " +
                "   OR b.bilet_durumu ILIKE ? OR u.durum ILIKE ? OR (y.ad || ' ' || y.soyad) ILIKE ? OR y.tc_kimlik_no ILIKE ? " +
                "ORDER BY u.kalkis_zamani, b.id";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 1; i <= 7; i++) {
                ps.setString(i, desen);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(mapRow(rs));
                }
            }
        }
        return liste;
    }

    public List<Bilet> yolcuyaGoreGetir(int yolcuId) throws SQLException {
        List<Bilet> liste = new ArrayList<>();
        String sql = BASE_SELECT +
                "WHERE b.yolcu_id = ? " +
                "ORDER BY CASE " +
                "            WHEN b.bilet_durumu = 'ONAYLI' AND u.durum IN ('AKTIF', 'PLANLANDI') THEN 0 " +
                "            WHEN b.bilet_durumu = 'ONAYLI' AND u.durum = 'TAMAMLANDI' THEN 1 " +
                "            ELSE 2 " +
                "         END, u.kalkis_zamani ASC, b.id DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, yolcuId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(mapRow(rs));
                }
            }
        }
        return liste;
    }

    public List<Bilet> onayliAktifBiletleriGetir() throws SQLException {
        List<Bilet> liste = new ArrayList<>();
        String sql = BASE_SELECT + "WHERE b.bilet_durumu = 'ONAYLI' AND u.durum IN ('PLANLANDI', 'AKTIF') ORDER BY b.id";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(mapRow(rs));
            }
        }
        return liste;
    }

    public List<Bilet> yolcununOnayliBiletleriniGetir(int yolcuId) throws SQLException {
        List<Bilet> liste = new ArrayList<>();
        String sql = BASE_SELECT + "WHERE b.yolcu_id = ? AND b.bilet_durumu = 'ONAYLI' AND u.durum IN ('PLANLANDI', 'AKTIF') ORDER BY u.kalkis_zamani ASC, b.id DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, yolcuId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(mapRow(rs));
                }
            }
        }
        return liste;
    }

    public Bilet idIleGetir(int id) throws SQLException {
        String sql = BASE_SELECT + "WHERE b.id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    /**
     * Belirtilen uçuşta ONAYLI biletler tarafından alınmış (dolu) koltuk numaralarını döndürür.
     */
    public Set<String> doluKoltuklariGetir(int ucusId) throws SQLException {
        Set<String> dolular = new HashSet<>();
        String sql = "SELECT koltuk_no FROM biletler WHERE ucus_id = ? AND bilet_durumu = 'ONAYLI'";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, ucusId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String k = rs.getString("koltuk_no");
                    if (k != null) {
                        dolular.add(k.trim().toUpperCase());
                    }
                }
            }
        }
        return dolular;
    }

    /**
     * Veritabanında çakışmayan benzersiz bir PNR kodu üretir.
     */
    public String benzersizPnrUret() throws SQLException {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        Random rnd = new Random();
        String sql = "SELECT 1 FROM biletler WHERE pnr_kodu = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int deneme = 0; deneme < 30; deneme++) {
                StringBuilder sb = new StringBuilder("PNR");
                for (int i = 0; i < 5; i++) {
                    sb.append(chars.charAt(rnd.nextInt(chars.length())));
                }
                String aday = sb.toString();
                ps.setString(1, aday);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return aday;
                    }
                }
            }
        }
        return "PNR" + (System.currentTimeMillis() % 1000000L);
    }

    /**
     * Yeni bilet oluşturur. Trigger + fn_bilet_fiyat_hesapla() fonksiyonu tarafından
     * otomatik hesaplanan baz fiyat, indirim oranı, ödenen fiyat ve açıklamayı bilet nesnesine yazar.
     */
    public Bilet ekle(Bilet bilet) throws SQLException {
        String sql = "INSERT INTO biletler (pnr_kodu, ucus_id, yolcu_id, koltuk_no, bilet_durumu, beyan_bagaj_kg) " +
                "VALUES (?, ?, ?, ?, ?, ?) " +
                "RETURNING id, baz_fiyat, indirim_orani, ek_bagaj_ucreti, odenen_fiyat, indirim_aciklamasi";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, bilet.getPnrKodu().trim().toUpperCase());
            ps.setInt(2, bilet.getUcusId());
            ps.setInt(3, bilet.getYolcuId());
            ps.setString(4, bilet.getKoltukNo().trim().toUpperCase());
            ps.setString(5, bilet.getBiletDurumu());
            ps.setBigDecimal(6, bilet.getBeyanBagajKg() != null ? bilet.getBeyanBagajKg() : new BigDecimal("20.00"));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    bilet.setId(rs.getInt("id"));
                    bilet.setBazFiyat(rs.getBigDecimal("baz_fiyat"));
                    bilet.setIndirimOrani(rs.getInt("indirim_orani"));
                    bilet.setEkBagajUcreti(rs.getBigDecimal("ek_bagaj_ucreti"));
                    bilet.setOdenenFiyat(rs.getBigDecimal("odenen_fiyat"));
                    bilet.setIndirimAciklamasi(rs.getString("indirim_aciklamasi"));
                }
            }
        }
        return bilet;
    }

    public void guncelle(Bilet bilet) throws SQLException {
        String sql = "UPDATE biletler SET pnr_kodu = ?, ucus_id = ?, yolcu_id = ?, koltuk_no = ?, " +
                "bilet_durumu = ?, beyan_bagaj_kg = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, bilet.getPnrKodu().trim().toUpperCase());
            ps.setInt(2, bilet.getUcusId());
            ps.setInt(3, bilet.getYolcuId());
            ps.setString(4, bilet.getKoltukNo().trim().toUpperCase());
            ps.setString(5, bilet.getBiletDurumu());
            ps.setBigDecimal(6, bilet.getBeyanBagajKg() != null ? bilet.getBeyanBagajKg() : new BigDecimal("20.00"));
            ps.setInt(7, bilet.getId());
            ps.executeUpdate();
        }
    }

    public void iptalEt(int biletId) throws SQLException {
        String sql = "UPDATE biletler SET bilet_durumu = 'IPTAL' WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, biletId);
            ps.executeUpdate();
        }
    }

    public void sil(int id) throws SQLException {
        String sql = "DELETE FROM biletler WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private Bilet mapRow(ResultSet rs) throws SQLException {
        Bilet b = new Bilet();
        b.setId(rs.getInt("id"));
        b.setPnrKodu(rs.getString("pnr_kodu"));
        b.setUcusId(rs.getInt("ucus_id"));
        b.setYolcuId(rs.getInt("yolcu_id"));
        b.setKoltukNo(rs.getString("koltuk_no"));
        b.setBiletDurumu(rs.getString("bilet_durumu"));
        b.setBeyanBagajKg(rs.getBigDecimal("beyan_bagaj_kg"));
        b.setBazFiyat(rs.getBigDecimal("baz_fiyat"));
        b.setIndirimOrani(rs.getInt("indirim_orani"));
        b.setEkBagajUcreti(rs.getBigDecimal("ek_bagaj_ucreti"));
        b.setOdenenFiyat(rs.getBigDecimal("odenen_fiyat"));
        b.setIndirimAciklamasi(rs.getString("indirim_aciklamasi"));
        b.setUcusKodu(rs.getString("ucus_kodu"));
        b.setKalkisZamani(rs.getTimestamp("kalkis_zamani"));
        b.setVarisZamani(rs.getTimestamp("varis_zamani"));
        b.setUcusDurumu(rs.getString("ucus_durumu"));
        b.setGuzergah(rs.getString("guzergah"));
        b.setYolcuAdSoyad(rs.getString("yolcu_ad_soyad"));
        b.setYolcuTc(rs.getString("yolcu_tc"));
        b.setMevcutBagajToplamKg(rs.getBigDecimal("mevcut_bagaj_toplam_kg"));
        return b;
    }
}
