package com.ucusyonetim.dao;

import com.ucusyonetim.config.DatabaseConnection;
import com.ucusyonetim.model.Ucus;

import java.math.BigDecimal;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class UcusDAO {

    /**
     * sp_ucus_rotar_ekle Stored Procedure dönüş modeli (Kontrol Görevlisi yetkisi).
     */
    public static class RotarSonucu {
        private final boolean basarili;
        private final Timestamp yeniKalkis;
        private final Timestamp yeniVaris;
        private final String mesaj;

        public RotarSonucu(boolean basarili, Timestamp yeniKalkis, Timestamp yeniVaris, String mesaj) {
            this.basarili = basarili;
            this.yeniKalkis = yeniKalkis;
            this.yeniVaris = yeniVaris;
            this.mesaj = mesaj;
        }

        public boolean isBasarili() { return basarili; }
        public Timestamp getYeniKalkis() { return yeniKalkis; }
        public Timestamp getYeniVaris() { return yeniVaris; }
        public String getMesaj() { return mesaj; }
    }

    /**
     * sp_ucus_bagajlarini_teslim_et Stored Procedure dönüş modeli (Bagaj Personeli yetkisi).
     */
    public static class BagajTeslimSonucu {
        private final boolean basarili;
        private final int yolcuSayisi;
        private final int teslimEdilenBagaj;
        private final BigDecimal toplamKargoKg;
        private final String mesaj;

        public BagajTeslimSonucu(boolean basarili, int yolcuSayisi, int teslimEdilenBagaj,
                                 BigDecimal toplamKargoKg, String mesaj) {
            this.basarili = basarili;
            this.yolcuSayisi = yolcuSayisi;
            this.teslimEdilenBagaj = teslimEdilenBagaj;
            this.toplamKargoKg = toplamKargoKg;
            this.mesaj = mesaj;
        }

        public boolean isBasarili() { return basarili; }
        public int getYolcuSayisi() { return yolcuSayisi; }
        public int getTeslimEdilenBagaj() { return teslimEdilenBagaj; }
        public BigDecimal getToplamKargoKg() { return toplamKargoKg; }
        public String getMesaj() { return mesaj; }
    }

    private static final String BASE_SELECT =
            "SELECT u.id, u.ucus_kodu, u.ucak_id, u.kalkis_havalimani_id, u.varis_havalimani_id, " +
            "       u.kalkis_zamani, u.varis_zamani, u.mevcut_kargo_yuku_kg, u.mevcut_yolcu_sayisi, " +
            "       u.bilet_fiyati, u.durum, " +
            "       a.kuyruk_no, a.model AS ucak_model, a.koltuk_kapasitesi, a.max_kargo_kapasitesi_kg, " +
            "       hk.iata_kodu AS kalkis_iata, hk.sehir AS kalkis_sehir, " +
            "       hv.iata_kodu AS varis_iata, hv.sehir AS varis_sehir, " +
            "       COALESCE((SELECT COUNT(*) FROM bagajlar bg " +
            "                 INNER JOIN biletler b ON bg.bilet_id = b.id " +
            "                 WHERE b.ucus_id = u.id AND b.bilet_durumu = 'ONAYLI' " +
            "                   AND bg.durum = 'YUKLENDI'), 0) AS teslim_bekleyen_bagaj " +
            "FROM ucuslar u " +
            "INNER JOIN ucaklar a ON u.ucak_id = a.id " +
            "INNER JOIN havalimanlari hk ON u.kalkis_havalimani_id = hk.id " +
            "INNER JOIN havalimanlari hv ON u.varis_havalimani_id = hv.id ";

    /**
     * Varış zamanı geçmiş olan PLANLANDI/AKTIF uçuşları otomatik olarak TAMAMLANDI yapar.
     * Bagajlar otomatik teslim edilmez; Bagaj Personeli tarafından toplu teslim edilir.
     */
    public int gecmisUcuslariOtomatikTamamla() throws SQLException {
        String sql = "UPDATE ucuslar SET durum = 'TAMAMLANDI' " +
                "WHERE durum IN ('PLANLANDI', 'AKTIF') AND varis_zamani <= CURRENT_TIMESTAMP";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            return ps.executeUpdate();
        }
    }

    public List<Ucus> tumunuGetir() throws SQLException {
        gecmisUcuslariOtomatikTamamla();
        List<Ucus> liste = new ArrayList<>();
        String sql = BASE_SELECT + "ORDER BY u.kalkis_zamani, u.id";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(mapRow(rs));
            }
        }
        return liste;
    }

    public List<Ucus> aktifVePlanlananlariGetir() throws SQLException {
        gecmisUcuslariOtomatikTamamla();
        List<Ucus> liste = new ArrayList<>();
        String sql = BASE_SELECT +
                "WHERE u.durum IN ('PLANLANDI', 'AKTIF') AND u.kalkis_zamani > CURRENT_TIMESTAMP " +
                "ORDER BY u.kalkis_zamani";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(mapRow(rs));
            }
        }
        return liste;
    }

    /**
     * Bagaj Personeli paneli için iptal edilmemiş tüm uçuşları (TAMAMLANDI + AKTIF + PLANLANDI) getirir.
     */
    public List<Ucus> iptalOlmayanlariGetir() throws SQLException {
        gecmisUcuslariOtomatikTamamla();
        List<Ucus> liste = new ArrayList<>();
        String sql = BASE_SELECT + "WHERE u.durum <> 'IPTAL' ORDER BY u.kalkis_zamani, u.id";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(mapRow(rs));
            }
        }
        return liste;
    }

    public List<Ucus> ara(String aranan) throws SQLException {
        if (aranan == null || aranan.trim().isEmpty()) {
            return tumunuGetir();
        }
        gecmisUcuslariOtomatikTamamla();
        List<Ucus> liste = new ArrayList<>();
        String desen = "%" + aranan.trim() + "%";
        String sql = BASE_SELECT +
                "WHERE u.ucus_kodu ILIKE ? OR a.kuyruk_no ILIKE ? OR a.model ILIKE ? " +
                "   OR hk.iata_kodu ILIKE ? OR hk.sehir ILIKE ? " +
                "   OR hv.iata_kodu ILIKE ? OR hv.sehir ILIKE ? OR u.durum ILIKE ? " +
                "ORDER BY u.kalkis_zamani, u.id";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 1; i <= 8; i++) {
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

    public List<Ucus> aktifVePlanlananAra(String aranan) throws SQLException {
        if (aranan == null || aranan.trim().isEmpty()) {
            return aktifVePlanlananlariGetir();
        }
        gecmisUcuslariOtomatikTamamla();
        List<Ucus> liste = new ArrayList<>();
        String desen = "%" + aranan.trim() + "%";
        String sql = BASE_SELECT +
                "WHERE u.durum IN ('PLANLANDI', 'AKTIF') AND u.kalkis_zamani > CURRENT_TIMESTAMP AND (" +
                "   u.ucus_kodu ILIKE ? OR hk.iata_kodu ILIKE ? OR hk.sehir ILIKE ? " +
                "   OR hv.iata_kodu ILIKE ? OR hv.sehir ILIKE ? OR a.model ILIKE ?) " +
                "ORDER BY u.kalkis_zamani";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 1; i <= 6; i++) {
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

    public Ucus idIleGetir(int id) throws SQLException {
        String sql = BASE_SELECT + "WHERE u.id = ?";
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

    public void ekle(Ucus ucus) throws SQLException {
        String sql = "INSERT INTO ucuslar (ucus_kodu, ucak_id, kalkis_havalimani_id, varis_havalimani_id, " +
                "kalkis_zamani, varis_zamani, bilet_fiyati, durum) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ucus.getUcusKodu().trim().toUpperCase());
            ps.setInt(2, ucus.getUcakId());
            ps.setInt(3, ucus.getKalkisHavalimaniId());
            ps.setInt(4, ucus.getVarisHavalimaniId());
            ps.setTimestamp(5, ucus.getKalkisZamani());
            ps.setTimestamp(6, ucus.getVarisZamani());
            ps.setBigDecimal(7, ucus.getBiletFiyati() != null ? ucus.getBiletFiyati() : new BigDecimal("3000.00"));
            ps.setString(8, ucus.getDurum());
            ps.executeUpdate();
        }
    }

    public void guncelle(Ucus ucus) throws SQLException {
        String sql = "UPDATE ucuslar SET ucus_kodu = ?, ucak_id = ?, kalkis_havalimani_id = ?, " +
                "varis_havalimani_id = ?, kalkis_zamani = ?, varis_zamani = ?, bilet_fiyati = ?, durum = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ucus.getUcusKodu().trim().toUpperCase());
            ps.setInt(2, ucus.getUcakId());
            ps.setInt(3, ucus.getKalkisHavalimaniId());
            ps.setInt(4, ucus.getVarisHavalimaniId());
            ps.setTimestamp(5, ucus.getKalkisZamani());
            ps.setTimestamp(6, ucus.getVarisZamani());
            ps.setBigDecimal(7, ucus.getBiletFiyati() != null ? ucus.getBiletFiyati() : new BigDecimal("3000.00"));
            ps.setString(8, ucus.getDurum());
            ps.setInt(9, ucus.getId());
            ps.executeUpdate();
        }
    }

    public void sil(int id) throws SQLException {
        String sql = "DELETE FROM ucuslar WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    /**
     * PostgreSQL Stored Procedure (sp_ucus_rotar_ekle) çağrısı (Kontrol Görevlisi yetkisi).
     * Seçili aktif/planlı uçuşun kalkış ve varış zamanlarını belirtilen saat kadar ileri kaydırır.
     */
    public RotarSonucu rotarEkle(int ucusId, BigDecimal rotarSaat) throws SQLException {
        gecmisUcuslariOtomatikTamamla();
        String callSql = "CALL sp_ucus_rotar_ekle(?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             CallableStatement cs = conn.prepareCall(callSql)) {
            cs.setInt(1, ucusId);
            cs.setBigDecimal(2, rotarSaat);

            cs.setBoolean(3, false);
            cs.registerOutParameter(3, Types.BOOLEAN);

            cs.setNull(4, Types.TIMESTAMP);
            cs.registerOutParameter(4, Types.TIMESTAMP);

            cs.setNull(5, Types.TIMESTAMP);
            cs.registerOutParameter(5, Types.TIMESTAMP);

            cs.setString(6, "");
            cs.registerOutParameter(6, Types.VARCHAR);

            cs.execute();

            return new RotarSonucu(
                    cs.getBoolean(3),
                    cs.getTimestamp(4),
                    cs.getTimestamp(5),
                    cs.getString(6)
            );
        }
    }

    /**
     * PostgreSQL Stored Procedure (sp_ucus_bagajlarini_teslim_et) çağrısı (Bagaj Personeli yetkisi).
     * Yalnızca inmiş (TAMAMLANDI) uçuşlardaki teslim bekleyen bagajları atomik olarak TESLIM_EDILDI yapar.
     */
    public BagajTeslimSonucu ucusBagajlariniTeslimEt(int ucusId) throws SQLException {
        gecmisUcuslariOtomatikTamamla();
        String callSql = "CALL sp_ucus_bagajlarini_teslim_et(?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             CallableStatement cs = conn.prepareCall(callSql)) {
            cs.setInt(1, ucusId);

            cs.setBoolean(2, false);
            cs.registerOutParameter(2, Types.BOOLEAN);

            cs.setInt(3, 0);
            cs.registerOutParameter(3, Types.INTEGER);

            cs.setInt(4, 0);
            cs.registerOutParameter(4, Types.INTEGER);

            cs.setBigDecimal(5, BigDecimal.ZERO);
            cs.registerOutParameter(5, Types.NUMERIC);

            cs.setString(6, "");
            cs.registerOutParameter(6, Types.VARCHAR);

            cs.execute();

            return new BagajTeslimSonucu(
                    cs.getBoolean(2),
                    cs.getInt(3),
                    cs.getInt(4),
                    cs.getBigDecimal(5),
                    cs.getString(6)
            );
        }
    }

    private Ucus mapRow(ResultSet rs) throws SQLException {
        Ucus u = new Ucus();
        u.setId(rs.getInt("id"));
        u.setUcusKodu(rs.getString("ucus_kodu"));
        u.setUcakId(rs.getInt("ucak_id"));
        u.setKalkisHavalimaniId(rs.getInt("kalkis_havalimani_id"));
        u.setVarisHavalimaniId(rs.getInt("varis_havalimani_id"));
        u.setKalkisZamani(rs.getTimestamp("kalkis_zamani"));
        u.setVarisZamani(rs.getTimestamp("varis_zamani"));
        u.setMevcutKargoYukuKg(rs.getBigDecimal("mevcut_kargo_yuku_kg"));
        u.setMevcutYolcuSayisi(rs.getInt("mevcut_yolcu_sayisi"));
        u.setBiletFiyati(rs.getBigDecimal("bilet_fiyati"));
        u.setDurum(rs.getString("durum"));

        u.setUcakKuyrukNo(rs.getString("kuyruk_no"));
        u.setUcakModel(rs.getString("ucak_model"));
        u.setKoltukKapasitesi(rs.getInt("koltuk_kapasitesi"));
        u.setMaxKargoKapasitesiKg(rs.getBigDecimal("max_kargo_kapasitesi_kg"));
        u.setKalkisIata(rs.getString("kalkis_iata"));
        u.setKalkisSehir(rs.getString("kalkis_sehir"));
        u.setVarisIata(rs.getString("varis_iata"));
        u.setVarisSehir(rs.getString("varis_sehir"));
        u.setTeslimBekleyenBagajSayisi(rs.getInt("teslim_bekleyen_bagaj"));
        return u;
    }
}
