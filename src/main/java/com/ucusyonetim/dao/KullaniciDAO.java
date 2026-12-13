package com.ucusyonetim.dao;

import com.ucusyonetim.config.DatabaseConnection;
import com.ucusyonetim.model.Kullanici;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class KullaniciDAO {

    public Kullanici girisYap(String kullaniciAdi, String sifre) throws SQLException {
        String sql = "SELECT id, kullanici_adi, sifre, ad_soyad, rol, olusturma_tarihi " +
                "FROM kullanicilar WHERE kullanici_adi = ? AND sifre = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kullaniciAdi);
            ps.setString(2, sifre);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    public List<Kullanici> tumunuGetir() throws SQLException {
        List<Kullanici> liste = new ArrayList<>();
        String sql = "SELECT id, kullanici_adi, sifre, ad_soyad, rol, olusturma_tarihi " +
                "FROM kullanicilar ORDER BY id";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(mapRow(rs));
            }
        }
        return liste;
    }

    public List<Kullanici> yolcuKullanicilariniGetir() throws SQLException {
        List<Kullanici> liste = new ArrayList<>();
        String sql = "SELECT id, kullanici_adi, sifre, ad_soyad, rol, olusturma_tarihi " +
                "FROM kullanicilar WHERE rol = 'YOLCU' ORDER BY id";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(mapRow(rs));
            }
        }
        return liste;
    }

    private Kullanici mapRow(ResultSet rs) throws SQLException {
        return new Kullanici(
                rs.getInt("id"),
                rs.getString("kullanici_adi"),
                rs.getString("sifre"),
                rs.getString("ad_soyad"),
                rs.getString("rol"),
                rs.getTimestamp("olusturma_tarihi")
        );
    }
}
