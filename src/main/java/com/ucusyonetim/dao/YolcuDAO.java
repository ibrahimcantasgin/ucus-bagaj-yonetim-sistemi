package com.ucusyonetim.dao;

import com.ucusyonetim.config.DatabaseConnection;
import com.ucusyonetim.model.Yolcu;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class YolcuDAO {

    public List<Yolcu> tumunuGetir() throws SQLException {
        List<Yolcu> liste = new ArrayList<>();
        String sql = "SELECT id, kullanici_id, tc_kimlik_no, ad, soyad, telefon, email " +
                "FROM yolcular ORDER BY id";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(mapRow(rs));
            }
        }
        return liste;
    }

    public List<Yolcu> ara(String aranan) throws SQLException {
        if (aranan == null || aranan.trim().isEmpty()) {
            return tumunuGetir();
        }
        List<Yolcu> liste = new ArrayList<>();
        String desen = "%" + aranan.trim() + "%";
        String sql = "SELECT id, kullanici_id, tc_kimlik_no, ad, soyad, telefon, email FROM yolcular " +
                "WHERE tc_kimlik_no ILIKE ? OR ad ILIKE ? OR soyad ILIKE ? OR (ad || ' ' || soyad) ILIKE ? " +
                "   OR COALESCE(telefon, '') ILIKE ? OR COALESCE(email, '') ILIKE ? ORDER BY id";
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

    public Yolcu kullaniciIdIleGetir(int kullaniciId) throws SQLException {
        String sql = "SELECT id, kullanici_id, tc_kimlik_no, ad, soyad, telefon, email " +
                "FROM yolcular WHERE kullanici_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, kullaniciId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    public void ekle(Yolcu yolcu) throws SQLException {
        String sql = "INSERT INTO yolcular (kullanici_id, tc_kimlik_no, ad, soyad, telefon, email) " +
                "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (yolcu.getKullaniciId() != null) {
                ps.setInt(1, yolcu.getKullaniciId());
            } else {
                ps.setNull(1, Types.INTEGER);
            }
            ps.setString(2, yolcu.getTcKimlikNo().trim());
            ps.setString(3, yolcu.getAd().trim());
            ps.setString(4, yolcu.getSoyad().trim());
            ps.setString(5, boslukVeyaNull(yolcu.getTelefon()));
            ps.setString(6, boslukVeyaNull(yolcu.getEmail()));
            ps.executeUpdate();
        }
    }

    public void guncelle(Yolcu yolcu) throws SQLException {
        String sql = "UPDATE yolcular SET kullanici_id = ?, tc_kimlik_no = ?, ad = ?, soyad = ?, " +
                "telefon = ?, email = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (yolcu.getKullaniciId() != null) {
                ps.setInt(1, yolcu.getKullaniciId());
            } else {
                ps.setNull(1, Types.INTEGER);
            }
            ps.setString(2, yolcu.getTcKimlikNo().trim());
            ps.setString(3, yolcu.getAd().trim());
            ps.setString(4, yolcu.getSoyad().trim());
            ps.setString(5, boslukVeyaNull(yolcu.getTelefon()));
            ps.setString(6, boslukVeyaNull(yolcu.getEmail()));
            ps.setInt(7, yolcu.getId());
            ps.executeUpdate();
        }
    }

    public void sil(int id) throws SQLException {
        String sql = "DELETE FROM yolcular WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private Yolcu mapRow(ResultSet rs) throws SQLException {
        int rawKullaniciId = rs.getInt("kullanici_id");
        Integer kullaniciId = rs.wasNull() ? null : rawKullaniciId;
        return new Yolcu(
                rs.getInt("id"),
                kullaniciId,
                rs.getString("tc_kimlik_no"),
                rs.getString("ad"),
                rs.getString("soyad"),
                rs.getString("telefon"),
                rs.getString("email")
        );
    }

    private String boslukVeyaNull(String deger) {
        if (deger == null || deger.trim().isEmpty()) {
            return null;
        }
        return deger.trim();
    }
}
