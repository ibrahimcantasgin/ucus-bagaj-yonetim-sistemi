package com.ucusyonetim.dao;

import com.ucusyonetim.config.DatabaseConnection;
import com.ucusyonetim.model.Ucak;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class UcakDAO {

    public List<Ucak> tumunuGetir() throws SQLException {
        List<Ucak> liste = new ArrayList<>();
        String sql = "SELECT id, kuyruk_no, model, koltuk_kapasitesi, max_kargo_kapasitesi_kg " +
                "FROM ucaklar ORDER BY id";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(new Ucak(
                        rs.getInt("id"),
                        rs.getString("kuyruk_no"),
                        rs.getString("model"),
                        rs.getInt("koltuk_kapasitesi"),
                        rs.getBigDecimal("max_kargo_kapasitesi_kg")
                ));
            }
        }
        return liste;
    }

    public List<Ucak> ara(String aranan) throws SQLException {
        if (aranan == null || aranan.trim().isEmpty()) {
            return tumunuGetir();
        }
        List<Ucak> liste = new ArrayList<>();
        String desen = "%" + aranan.trim() + "%";
        String sql = "SELECT id, kuyruk_no, model, koltuk_kapasitesi, max_kargo_kapasitesi_kg " +
                "FROM ucaklar WHERE kuyruk_no ILIKE ? OR model ILIKE ? ORDER BY id";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, desen);
            ps.setString(2, desen);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(new Ucak(
                            rs.getInt("id"),
                            rs.getString("kuyruk_no"),
                            rs.getString("model"),
                            rs.getInt("koltuk_kapasitesi"),
                            rs.getBigDecimal("max_kargo_kapasitesi_kg")
                    ));
                }
            }
        }
        return liste;
    }

    public void ekle(Ucak ucak) throws SQLException {
        String sql = "INSERT INTO ucaklar (kuyruk_no, model, koltuk_kapasitesi, max_kargo_kapasitesi_kg) " +
                "VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ucak.getKuyrukNo().trim().toUpperCase());
            ps.setString(2, ucak.getModel().trim());
            ps.setInt(3, ucak.getKoltukKapasitesi());
            ps.setBigDecimal(4, ucak.getMaxKargoKapasitesiKg());
            ps.executeUpdate();
        }
    }

    public void guncelle(Ucak ucak) throws SQLException {
        String sql = "UPDATE ucaklar SET kuyruk_no = ?, model = ?, koltuk_kapasitesi = ?, max_kargo_kapasitesi_kg = ? " +
                "WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ucak.getKuyrukNo().trim().toUpperCase());
            ps.setString(2, ucak.getModel().trim());
            ps.setInt(3, ucak.getKoltukKapasitesi());
            ps.setBigDecimal(4, ucak.getMaxKargoKapasitesiKg());
            ps.setInt(5, ucak.getId());
            ps.executeUpdate();
        }
    }

    public void sil(int id) throws SQLException {
        String sql = "DELETE FROM ucaklar WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }
}
