package com.ucusyonetim.dao;

import com.ucusyonetim.config.DatabaseConnection;
import com.ucusyonetim.model.Havalimani;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class HavalimaniDAO {

    public List<Havalimani> tumunuGetir() throws SQLException {
        List<Havalimani> liste = new ArrayList<>();
        String sql = "SELECT id, iata_kodu, ad, sehir FROM havalimanlari ORDER BY id";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(new Havalimani(
                        rs.getInt("id"),
                        rs.getString("iata_kodu"),
                        rs.getString("ad"),
                        rs.getString("sehir")
                ));
            }
        }
        return liste;
    }

    public List<Havalimani> ara(String aranan) throws SQLException {
        if (aranan == null || aranan.trim().isEmpty()) {
            return tumunuGetir();
        }
        List<Havalimani> liste = new ArrayList<>();
        String desen = "%" + aranan.trim() + "%";
        String sql = "SELECT id, iata_kodu, ad, sehir FROM havalimanlari " +
                "WHERE iata_kodu ILIKE ? OR ad ILIKE ? OR sehir ILIKE ? ORDER BY id";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, desen);
            ps.setString(2, desen);
            ps.setString(3, desen);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(new Havalimani(
                            rs.getInt("id"),
                            rs.getString("iata_kodu"),
                            rs.getString("ad"),
                            rs.getString("sehir")
                    ));
                }
            }
        }
        return liste;
    }

    public void ekle(Havalimani havalimani) throws SQLException {
        String sql = "INSERT INTO havalimanlari (iata_kodu, ad, sehir) VALUES (?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, havalimani.getIataKodu().trim().toUpperCase());
            ps.setString(2, havalimani.getAd().trim());
            ps.setString(3, havalimani.getSehir().trim());
            ps.executeUpdate();
        }
    }

    public void guncelle(Havalimani havalimani) throws SQLException {
        String sql = "UPDATE havalimanlari SET iata_kodu = ?, ad = ?, sehir = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, havalimani.getIataKodu().trim().toUpperCase());
            ps.setString(2, havalimani.getAd().trim());
            ps.setString(3, havalimani.getSehir().trim());
            ps.setInt(4, havalimani.getId());
            ps.executeUpdate();
        }
    }

    public void sil(int id) throws SQLException {
        String sql = "DELETE FROM havalimanlari WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }
}
