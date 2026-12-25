package com.ucusyonetim.dao;

import com.ucusyonetim.config.DatabaseConnection;
import com.ucusyonetim.model.Bilet;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class BiletDAO {

    private static final String BASE_SELECT =
            "SELECT b.id, b.pnr_kodu, b.ucus_id, b.yolcu_id, b.koltuk_no, b.bilet_durumu, " +
            "       u.ucus_kodu, " +
            "       (hk.iata_kodu || ' -> ' || hv.iata_kodu) AS guzergah, " +
            "       (y.ad || ' ' || y.soyad) AS yolcu_ad_soyad, " +
            "       y.tc_kimlik_no AS yolcu_tc " +
            "FROM biletler b " +
            "INNER JOIN ucuslar u ON b.ucus_id = u.id " +
            "INNER JOIN havalimanlari hk ON u.kalkis_havalimani_id = hk.id " +
            "INNER JOIN havalimanlari hv ON u.varis_havalimani_id = hv.id " +
            "INNER JOIN yolcular y ON b.yolcu_id = y.id ";

    public List<Bilet> tumunuGetir() throws SQLException {
        List<Bilet> liste = new ArrayList<>();
        String sql = BASE_SELECT + "ORDER BY b.id";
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
                "   OR b.bilet_durumu ILIKE ? OR (y.ad || ' ' || y.soyad) ILIKE ? OR y.tc_kimlik_no ILIKE ? " +
                "ORDER BY b.id";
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

    public List<Bilet> yolcuyaGoreGetir(int yolcuId) throws SQLException {
        List<Bilet> liste = new ArrayList<>();
        String sql = BASE_SELECT + "WHERE b.yolcu_id = ? ORDER BY b.id DESC";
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
        String sql = BASE_SELECT + "WHERE b.yolcu_id = ? AND b.bilet_durumu = 'ONAYLI' AND u.durum IN ('PLANLANDI', 'AKTIF') ORDER BY b.id DESC";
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

    public void ekle(Bilet bilet) throws SQLException {
        String sql = "INSERT INTO biletler (pnr_kodu, ucus_id, yolcu_id, koltuk_no, bilet_durumu) " +
                "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, bilet.getPnrKodu().trim().toUpperCase());
            ps.setInt(2, bilet.getUcusId());
            ps.setInt(3, bilet.getYolcuId());
            ps.setString(4, bilet.getKoltukNo().trim().toUpperCase());
            ps.setString(5, bilet.getBiletDurumu());
            ps.executeUpdate();
        }
    }

    public void guncelle(Bilet bilet) throws SQLException {
        String sql = "UPDATE biletler SET pnr_kodu = ?, ucus_id = ?, yolcu_id = ?, koltuk_no = ?, bilet_durumu = ? " +
                "WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, bilet.getPnrKodu().trim().toUpperCase());
            ps.setInt(2, bilet.getUcusId());
            ps.setInt(3, bilet.getYolcuId());
            ps.setString(4, bilet.getKoltukNo().trim().toUpperCase());
            ps.setString(5, bilet.getBiletDurumu());
            ps.setInt(6, bilet.getId());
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
        b.setUcusKodu(rs.getString("ucus_kodu"));
        b.setGuzergah(rs.getString("guzergah"));
        b.setYolcuAdSoyad(rs.getString("yolcu_ad_soyad"));
        b.setYolcuTc(rs.getString("yolcu_tc"));
        return b;
    }
}
