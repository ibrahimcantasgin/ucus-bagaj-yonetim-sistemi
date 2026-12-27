package com.ucusyonetim.dao;

import com.ucusyonetim.config.DatabaseConnection;
import com.ucusyonetim.model.Kullanici;
import com.ucusyonetim.util.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class KullaniciDAO {

    /**
     * 3NF: Yolcu profiline bağlı hesaplarda ad-soyad bilgisi kullanicilar tablosunda tekrar saklanmaz;
     * yolcular tablosundan LEFT JOIN + COALESCE ile dinamik olarak okunur.
     */
    private static final String BASE_SELECT =
            "SELECT k.id, k.kullanici_adi, k.sifre, " +
            "       COALESCE(y.ad || ' ' || y.soyad, k.ad_soyad, k.kullanici_adi) AS ad_soyad, " +
            "       k.rol, k.olusturma_tarihi " +
            "FROM kullanicilar k " +
            "LEFT JOIN yolcular y ON y.kullanici_id = k.id ";

    public Kullanici girisYap(String kullaniciAdi, String sifre) throws SQLException {
        String sifreHash = PasswordUtil.hashIfNeeded(sifre);
        String sql = BASE_SELECT + "WHERE k.kullanici_adi = ? AND k.sifre = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kullaniciAdi);
            ps.setString(2, sifreHash);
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
        String sql = BASE_SELECT + "ORDER BY k.id";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(mapRow(rs));
            }
        }
        return liste;
    }

    public List<Kullanici> ara(String aranan) throws SQLException {
        if (aranan == null || aranan.trim().isEmpty()) {
            return tumunuGetir();
        }
        List<Kullanici> liste = new ArrayList<>();
        String desen = "%" + aranan.trim() + "%";
        String sql = BASE_SELECT +
                "WHERE k.kullanici_adi ILIKE ? OR COALESCE(y.ad || ' ' || y.soyad, k.ad_soyad, '') ILIKE ? OR k.rol ILIKE ? " +
                "ORDER BY k.id";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, desen);
            ps.setString(2, desen);
            ps.setString(3, desen);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(mapRow(rs));
                }
            }
        }
        return liste;
    }

    public List<Kullanici> yolcuKullanicilariniGetir() throws SQLException {
        List<Kullanici> liste = new ArrayList<>();
        String sql = BASE_SELECT + "WHERE k.rol = 'YOLCU' ORDER BY k.id";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(mapRow(rs));
            }
        }
        return liste;
    }

    public void ekle(Kullanici kullanici) throws SQLException {
        String sql = "INSERT INTO kullanicilar (kullanici_adi, sifre, ad_soyad, rol) VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kullanici.getKullaniciAdi().trim());
            ps.setString(2, PasswordUtil.hashIfNeeded(kullanici.getSifre()));
            String adSoyad = boslukVeyaNull(kullanici.getAdSoyad());
            if (adSoyad != null) {
                ps.setString(3, adSoyad);
            } else {
                ps.setNull(3, Types.VARCHAR);
            }
            ps.setString(4, kullanici.getRol());
            ps.executeUpdate();
        }
    }

    public void guncelle(Kullanici kullanici) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                boolean yolcuBagli = yolcuProfiliBagliMi(conn, kullanici.getId());

                // Eğer son Kontrol Görevlisi'nin rolü YOLCU yapılmaya çalışılıyorsa engelle
                if (!"KONTROL_GOREVLISI".equals(kullanici.getRol()) && baskaAdminSayisi(conn, kullanici.getId()) == 0) {
                    throw new SQLException("Sistemde en az bir Kontrol Görevlisi (Admin) bulunmalıdır!");
                }

                // Şifre boş gönderildiyse mevcut SHA-256 şifreyi koru; doluysa SHA-256 ile özetle
                boolean sifreDegisti = kullanici.getSifre() != null && !kullanici.getSifre().isEmpty();
                String sql = sifreDegisti
                        ? "UPDATE kullanicilar SET kullanici_adi = ?, sifre = ?, ad_soyad = ?, rol = ? WHERE id = ?"
                        : "UPDATE kullanicilar SET kullanici_adi = ?, ad_soyad = ?, rol = ? WHERE id = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    int idx = 1;
                    ps.setString(idx++, kullanici.getKullaniciAdi().trim());
                    if (sifreDegisti) {
                        ps.setString(idx++, PasswordUtil.hashIfNeeded(kullanici.getSifre()));
                    }
                    // 3NF: Yolcu profiline bağlı YOLCU hesabında ad_soyad tekrar saklanmaz
                    if (yolcuBagli && "YOLCU".equals(kullanici.getRol())) {
                        ps.setNull(idx++, Types.VARCHAR);
                    } else {
                        String adSoyad = boslukVeyaNull(kullanici.getAdSoyad());
                        if (adSoyad != null) {
                            ps.setString(idx++, adSoyad);
                        } else {
                            ps.setNull(idx++, Types.VARCHAR);
                        }
                    }
                    ps.setString(idx++, kullanici.getRol());
                    ps.setInt(idx, kullanici.getId());
                    ps.executeUpdate();
                }

                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public void sil(int id) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            if (baskaAdminSayisi(conn, id) == 0 && adminMi(conn, id)) {
                throw new SQLException("Sistemdeki son Kontrol Görevlisi (Admin) hesabı silinemez!");
            }
            String sql = "DELETE FROM kullanicilar WHERE id = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, id);
                ps.executeUpdate();
            }
        }
    }

    /**
     * Yeni yolcu kaydını tek bir veritabanı transaction'ı içinde oluşturur:
     * 1) kullanicilar tablosuna rol='YOLCU', ad_soyad=NULL (3NF) kaydı ekler
     * 2) yolcular tablosuna bağlı yolcu profilini ekler
     */
    public Kullanici yolcuKayitOl(String kullaniciAdi, String sifre, String tcKimlikNo,
                                  String ad, String soyad, String telefon, String email) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int yeniKullaniciId;
                String userSql = "INSERT INTO kullanicilar (kullanici_adi, sifre, ad_soyad, rol) " +
                        "VALUES (?, ?, NULL, 'YOLCU') RETURNING id";
                try (PreparedStatement ps = conn.prepareStatement(userSql)) {
                    ps.setString(1, kullaniciAdi.trim());
                    ps.setString(2, PasswordUtil.hashIfNeeded(sifre));
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Kullanıcı oluşturulamadı.");
                        }
                        yeniKullaniciId = rs.getInt(1);
                    }
                }

                String yolcuSql = "INSERT INTO yolcular (kullanici_id, tc_kimlik_no, ad, soyad, telefon, email) " +
                        "VALUES (?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(yolcuSql)) {
                    ps.setInt(1, yeniKullaniciId);
                    ps.setString(2, tcKimlikNo.trim());
                    ps.setString(3, ad.trim());
                    ps.setString(4, soyad.trim());
                    ps.setString(5, boslukVeyaNull(telefon));
                    ps.setString(6, boslukVeyaNull(email));
                    ps.executeUpdate();
                }

                conn.commit();
                return girisYap(kullaniciAdi.trim(), sifre);
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public boolean yolcuProfiliBagliMi(int kullaniciId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            return yolcuProfiliBagliMi(conn, kullaniciId);
        }
    }

    private boolean yolcuProfiliBagliMi(Connection conn, int kullaniciId) throws SQLException {
        String sql = "SELECT 1 FROM yolcular WHERE kullanici_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, kullaniciId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private boolean adminMi(Connection conn, int kullaniciId) throws SQLException {
        String sql = "SELECT 1 FROM kullanicilar WHERE id = ? AND rol = 'KONTROL_GOREVLISI'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, kullaniciId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private int baskaAdminSayisi(Connection conn, int haricId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM kullanicilar WHERE rol = 'KONTROL_GOREVLISI' AND id <> ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, haricId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private String boslukVeyaNull(String deger) {
        if (deger == null || deger.trim().isEmpty()) {
            return null;
        }
        return deger.trim();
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
