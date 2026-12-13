package com.ucusyonetim.dao;

import com.ucusyonetim.config.DatabaseConnection;
import com.ucusyonetim.model.Bagaj;

import java.math.BigDecimal;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class BagajDAO {

    /**
     * sp_agirlik_kapasite_kontrol Stored Procedure dönüş modeli.
     */
    public static class KapasiteKontrolSonucu {
        private final boolean onay;
        private final BigDecimal kalanKapasite;
        private final String mesaj;

        public KapasiteKontrolSonucu(boolean onay, BigDecimal kalanKapasite, String mesaj) {
            this.onay = onay;
            this.kalanKapasite = kalanKapasite;
            this.mesaj = mesaj;
        }

        public boolean isOnay() {
            return onay;
        }

        public BigDecimal getKalanKapasite() {
            return kalanKapasite;
        }

        public String getMesaj() {
            return mesaj;
        }
    }

    private static final String BASE_SELECT =
            "SELECT bg.id, bg.bilet_id, bg.bagaj_etiket_no, bg.agirlik_kg, bg.bagaj_tipi, bg.durum, " +
            "       b.pnr_kodu, b.ucus_id, b.koltuk_no, " +
            "       u.ucus_kodu, " +
            "       (y.ad || ' ' || y.soyad) AS yolcu_ad_soyad " +
            "FROM bagajlar bg " +
            "INNER JOIN biletler b ON bg.bilet_id = b.id " +
            "INNER JOIN ucuslar u ON b.ucus_id = u.id " +
            "INNER JOIN yolcular y ON b.yolcu_id = y.id ";

    public List<Bagaj> tumunuGetir() throws SQLException {
        List<Bagaj> liste = new ArrayList<>();
        String sql = BASE_SELECT + "ORDER BY bg.id";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(mapRow(rs));
            }
        }
        return liste;
    }

    public List<Bagaj> yolcuyaGoreGetir(int yolcuId) throws SQLException {
        List<Bagaj> liste = new ArrayList<>();
        String sql = BASE_SELECT + "WHERE b.yolcu_id = ? ORDER BY bg.id DESC";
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

    public Bagaj idIleGetir(int id) throws SQLException {
        String sql = BASE_SELECT + "WHERE bg.id = ?";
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
     * PostgreSQL Stored Procedure (sp_agirlik_kapasite_kontrol) çağrısı.
     * CALL sözdizimi ve CallableStatement ile doğrudan veritabanı prosedürünü yürütür.
     */
    public KapasiteKontrolSonucu kapasiteKontrolEt(int ucusId, BigDecimal eklenecekAgirlik) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            return kapasiteKontrolEt(conn, ucusId, eklenecekAgirlik);
        }
    }

    private KapasiteKontrolSonucu kapasiteKontrolEt(Connection conn, int ucusId, BigDecimal eklenecekAgirlik) throws SQLException {
        String callSql = "CALL sp_agirlik_kapasite_kontrol(?, ?, ?, ?, ?)";
        try (CallableStatement cs = conn.prepareCall(callSql)) {
            cs.setInt(1, ucusId);
            cs.setBigDecimal(2, eklenecekAgirlik);

            cs.setBoolean(3, false);
            cs.registerOutParameter(3, Types.BOOLEAN);

            cs.setBigDecimal(4, BigDecimal.ZERO);
            cs.registerOutParameter(4, Types.NUMERIC);

            cs.setString(5, "");
            cs.registerOutParameter(5, Types.VARCHAR);

            cs.execute();

            boolean onay = cs.getBoolean(3);
            BigDecimal kalan = cs.getBigDecimal(4);
            String mesaj = cs.getString(5);

            return new KapasiteKontrolSonucu(onay, kalan, mesaj);
        }
    }

    /**
     * Yeni bagaj eklemeden önce sp_agirlik_kapasite_kontrol prosedürünü çağırır.
     * Onaylanmazsa INSERT işlemini yapmaz ve prosedürün döndürdüğü sonucu iletir.
     * Onaylanırsa INSERT yapar ve veritabanı trigger'ı ucuslar.mevcut_kargo_yuku_kg değerini otomatik günceller.
     */
    public KapasiteKontrolSonucu ekle(Bagaj bagaj) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            Integer ucusId = biletUcusIdGetir(conn, bagaj.getBiletId());
            if (ucusId == null) {
                return new KapasiteKontrolSonucu(false, BigDecimal.ZERO, "HATA: Seçilen bilet bulunamadı.");
            }

            KapasiteKontrolSonucu kontrol = kapasiteKontrolEt(conn, ucusId, bagaj.getAgirlikKg());
            if (!kontrol.isOnay()) {
                return kontrol;
            }

            String insertSql = "INSERT INTO bagajlar (bilet_id, bagaj_etiket_no, agirlik_kg, bagaj_tipi, durum) " +
                    "VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                ps.setInt(1, bagaj.getBiletId());
                ps.setString(2, bagaj.getBagajEtiketNo().trim().toUpperCase());
                ps.setBigDecimal(3, bagaj.getAgirlikKg());
                ps.setString(4, bagaj.getBagajTipi());
                ps.setString(5, bagaj.getDurum());
                ps.executeUpdate();
            }

            return kontrol;
        }
    }

    /**
     * Bagaj güncellemeden önce ağırlık farkı veya uçuş değişimi için sp_agirlik_kapasite_kontrol prosedürünü çağırır.
     * Onaylanırsa UPDATE yapar ve trigger anlık kargo yükünü otomatik tutarlı hale getirir.
     */
    public KapasiteKontrolSonucu guncelle(Bagaj bagaj) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            Bagaj eskiBagaj = idIleGetir(bagaj.getId());
            if (eskiBagaj == null) {
                return new KapasiteKontrolSonucu(false, BigDecimal.ZERO, "HATA: Güncellenecek bagaj bulunamadı.");
            }

            Integer yeniUcusId = biletUcusIdGetir(conn, bagaj.getBiletId());
            if (yeniUcusId == null) {
                return new KapasiteKontrolSonucu(false, BigDecimal.ZERO, "HATA: Seçilen bilet bulunamadı.");
            }

            BigDecimal kontrolAgirligi;
            if (eskiBagaj.getUcusId() == yeniUcusId) {
                // Aynı uçuşta sadece ağırlık farkını kontrol et
                kontrolAgirligi = bagaj.getAgirlikKg().subtract(eskiBagaj.getAgirlikKg());
            } else {
                // Farklı uçuşa taşınıyorsa yeni uçuş için tam ağırlığı kontrol et
                kontrolAgirligi = bagaj.getAgirlikKg();
            }

            KapasiteKontrolSonucu kontrol = kapasiteKontrolEt(conn, yeniUcusId, kontrolAgirligi);
            if (!kontrol.isOnay()) {
                return kontrol;
            }

            String updateSql = "UPDATE bagajlar SET bilet_id = ?, bagaj_etiket_no = ?, agirlik_kg = ?, " +
                    "bagaj_tipi = ?, durum = ? WHERE id = ?";
            try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                ps.setInt(1, bagaj.getBiletId());
                ps.setString(2, bagaj.getBagajEtiketNo().trim().toUpperCase());
                ps.setBigDecimal(3, bagaj.getAgirlikKg());
                ps.setString(4, bagaj.getBagajTipi());
                ps.setString(5, bagaj.getDurum());
                ps.setInt(6, bagaj.getId());
                ps.executeUpdate();
            }

            return kontrol;
        }
    }

    public void sil(int id) throws SQLException {
        String sql = "DELETE FROM bagajlar WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private Integer biletUcusIdGetir(Connection conn, int biletId) throws SQLException {
        String sql = "SELECT ucus_id FROM biletler WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, biletId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("ucus_id");
                }
            }
        }
        return null;
    }

    private Bagaj mapRow(ResultSet rs) throws SQLException {
        Bagaj bg = new Bagaj();
        bg.setId(rs.getInt("id"));
        bg.setBiletId(rs.getInt("bilet_id"));
        bg.setBagajEtiketNo(rs.getString("bagaj_etiket_no"));
        bg.setAgirlikKg(rs.getBigDecimal("agirlik_kg"));
        bg.setBagajTipi(rs.getString("bagaj_tipi"));
        bg.setDurum(rs.getString("durum"));
        bg.setPnrKodu(rs.getString("pnr_kodu"));
        bg.setUcusId(rs.getInt("ucus_id"));
        bg.setUcusKodu(rs.getString("ucus_kodu"));
        bg.setKoltukNo(rs.getString("koltuk_no"));
        bg.setYolcuAdSoyad(rs.getString("yolcu_ad_soyad"));
        return bg;
    }
}
