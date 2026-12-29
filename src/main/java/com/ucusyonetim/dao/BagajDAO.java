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
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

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

    private static class BiletUcusBilgisi {
        final int ucusId;
        final String biletDurumu;
        final String ucusDurumu;
        final BigDecimal mevcutYuk;
        final BigDecimal maxKapasite;

        BiletUcusBilgisi(int ucusId, String biletDurumu, String ucusDurumu,
                         BigDecimal mevcutYuk, BigDecimal maxKapasite) {
            this.ucusId = ucusId;
            this.biletDurumu = biletDurumu;
            this.ucusDurumu = ucusDurumu;
            this.mevcutYuk = mevcutYuk;
            this.maxKapasite = maxKapasite;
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

    public List<Bagaj> ara(String aranan) throws SQLException {
        if (aranan == null || aranan.trim().isEmpty()) {
            return tumunuGetir();
        }
        List<Bagaj> liste = new ArrayList<>();
        String desen = "%" + aranan.trim() + "%";
        String sql = BASE_SELECT +
                "WHERE bg.bagaj_etiket_no ILIKE ? OR b.pnr_kodu ILIKE ? OR u.ucus_kodu ILIKE ? " +
                "   OR (y.ad || ' ' || y.soyad) ILIKE ? OR bg.bagaj_tipi ILIKE ? OR bg.durum ILIKE ? " +
                "ORDER BY bg.id";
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
        try (Connection conn = DatabaseConnection.getConnection()) {
            return idIleGetir(conn, id);
        }
    }

    private Bagaj idIleGetir(Connection conn, int id) throws SQLException {
        String sql = BASE_SELECT + "WHERE bg.id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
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
     * Tek bir veritabanı transaction'ı içinde ilgili uçuş satırını kilitler,
     * bilet/uçuş durumunu ve sp_agirlik_kapasite_kontrol prosedürünü doğrular,
     * onaylanırsa INSERT yapar. Trigger ucuslar.mevcut_kargo_yuku_kg değerini otomatik günceller.
     */
    public KapasiteKontrolSonucu ekle(Bagaj bagaj) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                BiletUcusBilgisi bilgi = biletUcusBilgisiKilitleVeGetir(conn, bagaj.getBiletId());
                if (bilgi == null) {
                    conn.rollback();
                    return new KapasiteKontrolSonucu(false, BigDecimal.ZERO, "HATA: Seçilen bilet bulunamadı.");
                }

                if ("IPTAL".equals(bagaj.getDurum()) || "TESLIM_EDILDI".equals(bagaj.getDurum())) {
                    conn.rollback();
                    return new KapasiteKontrolSonucu(false, kalanHesapla(bilgi.maxKapasite, bilgi.mevcutYuk),
                            "HATA: Yeni bagaj kaydı yalnızca TESLIM_ALINDI veya YUKLENDI durumunda oluşturulabilir.");
                }

                if (!"ONAYLI".equals(bilgi.biletDurumu)) {
                    conn.rollback();
                    return new KapasiteKontrolSonucu(false, kalanHesapla(bilgi.maxKapasite, bilgi.mevcutYuk),
                            "HATA: İptal edilmiş bilete aktif bagaj eklenemez.");
                }
                if (!"PLANLANDI".equals(bilgi.ucusDurumu) && !"AKTIF".equals(bilgi.ucusDurumu)) {
                    conn.rollback();
                    return new KapasiteKontrolSonucu(false, kalanHesapla(bilgi.maxKapasite, bilgi.mevcutYuk),
                            "HATA: İptal edilmiş veya tamamlanmış uçuşa bagaj eklenemez.");
                }

                KapasiteKontrolSonucu kontrol = kapasiteKontrolEt(conn, bilgi.ucusId, bagaj.getAgirlikKg());
                if (!kontrol.isOnay()) {
                    conn.rollback();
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

                conn.commit();
                return kontrol;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    /**
     * Tek bir transaction ve tek bir bağlantı kullanarak bagajı günceller.
     * Net kargo artışı varsa sp_agirlik_kapasite_kontrol prosedürünü çağırır;
     * onaylanırsa UPDATE yapar ve trigger kargo yükünü otomatik senkronize eder.
     */
    public KapasiteKontrolSonucu guncelle(Bagaj bagaj) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Bagaj eskiBagaj = idIleGetir(conn, bagaj.getId());
                if (eskiBagaj == null) {
                    conn.rollback();
                    return new KapasiteKontrolSonucu(false, BigDecimal.ZERO, "HATA: Güncellenecek bagaj bulunamadı.");
                }

                BiletUcusBilgisi yeniBilgi = biletUcusBilgisiKilitleVeGetir(conn, bagaj.getBiletId());
                if (yeniBilgi == null) {
                    conn.rollback();
                    return new KapasiteKontrolSonucu(false, BigDecimal.ZERO, "HATA: Seçilen bilet bulunamadı.");
                }

                boolean yeniAktif = !"IPTAL".equals(bagaj.getDurum());
                boolean eskiAktif = !"IPTAL".equals(eskiBagaj.getDurum());

                if (yeniAktif) {
                    if (!"ONAYLI".equals(yeniBilgi.biletDurumu)) {
                        conn.rollback();
                        return new KapasiteKontrolSonucu(false, kalanHesapla(yeniBilgi.maxKapasite, yeniBilgi.mevcutYuk),
                                "HATA: İptal edilmiş bilete aktif bagaj tanımlanamaz.");
                    }
                    if ("IPTAL".equals(yeniBilgi.ucusDurumu)) {
                        conn.rollback();
                        return new KapasiteKontrolSonucu(false, kalanHesapla(yeniBilgi.maxKapasite, yeniBilgi.mevcutYuk),
                                "HATA: İptal edilmiş uçuşta bagaj güncellenemez.");
                    }
                    if ("TAMAMLANDI".equals(yeniBilgi.ucusDurumu) && (
                            eskiBagaj.getBiletId() != bagaj.getBiletId()
                                    || eskiBagaj.getAgirlikKg().compareTo(bagaj.getAgirlikKg()) != 0
                                    || !eskiAktif
                    )) {
                        conn.rollback();
                        return new KapasiteKontrolSonucu(false, kalanHesapla(yeniBilgi.maxKapasite, yeniBilgi.mevcutYuk),
                                "HATA: Tamamlanmış uçuşta bagaj ağırlığı veya bileti değiştirilemez.");
                    }
                }

                BigDecimal eskiEtkin = eskiAktif ? eskiBagaj.getAgirlikKg() : BigDecimal.ZERO;
                BigDecimal yeniEtkin = yeniAktif ? bagaj.getAgirlikKg() : BigDecimal.ZERO;

                BigDecimal kontrolAgirligi;
                if (eskiBagaj.getUcusId() == yeniBilgi.ucusId) {
                    // Aynı uçuşta net ağırlık farkını hesapla
                    kontrolAgirligi = yeniEtkin.subtract(eskiEtkin);
                } else {
                    // Farklı uçuşa taşınıyorsa yeni uçuşa eklenecek etkin ağırlığı hesapla
                    kontrolAgirligi = yeniEtkin;
                }

                KapasiteKontrolSonucu kontrol;
                if (kontrolAgirligi.compareTo(BigDecimal.ZERO) > 0) {
                    kontrol = kapasiteKontrolEt(conn, yeniBilgi.ucusId, kontrolAgirligi);
                    if (!kontrol.isOnay()) {
                        conn.rollback();
                        return kontrol;
                    }
                } else {
                    BigDecimal tahminiYeniYuk = yeniBilgi.mevcutYuk.add(kontrolAgirligi);
                    if (tahminiYeniYuk.compareTo(BigDecimal.ZERO) < 0) {
                        tahminiYeniYuk = BigDecimal.ZERO;
                    }
                    BigDecimal kalan = kalanHesapla(yeniBilgi.maxKapasite, tahminiYeniYuk);
                    kontrol = new KapasiteKontrolSonucu(true, kalan, "Kapasite uygun. Bagaj güncellenebilir.");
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

                conn.commit();
                return kontrol;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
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

    /**
     * Yer hizmetleri / bagaj personeli için tek adımda durum güncelleme
     * (TESLIM_ALINDI -> YUKLENDI -> TESLIM_EDILDI veya IPTAL).
     * IPTAL'den aktif duruma geçerken sp_agirlik_kapasite_kontrol ile kapasiteyi doğrular;
     * veritabanı trigger'ları durum makinesi, beyan aralığı ve kargo yükünü korur.
     */
    public void durumGuncelle(int bagajId, String yeniDurum) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Bagaj eski = idIleGetir(conn, bagajId);
                if (eski == null) {
                    conn.rollback();
                    throw new SQLException("HATA: Güncellenecek bagaj kaydı bulunamadı.");
                }

                BiletUcusBilgisi bilgi = biletUcusBilgisiKilitleVeGetir(conn, eski.getBiletId());
                if (bilgi == null) {
                    conn.rollback();
                    throw new SQLException("HATA: Bagajın bağlı olduğu bilet bulunamadı.");
                }

                if ("IPTAL".equals(eski.getDurum()) && !"IPTAL".equals(yeniDurum)) {
                    KapasiteKontrolSonucu kontrol = kapasiteKontrolEt(conn, bilgi.ucusId, eski.getAgirlikKg());
                    if (!kontrol.isOnay()) {
                        conn.rollback();
                        throw new SQLException(kontrol.getMesaj() + " (Kalan kapasite: " + kontrol.getKalanKapasite() + " kg)");
                    }
                }

                String sql = "UPDATE bagajlar SET durum = ? WHERE id = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, yeniDurum);
                    ps.setInt(2, bagajId);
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

    /**
     * Güncel yıla göre veritabanında çakışmayan benzersiz bir bagaj etiket numarası üretir.
     */
    public String benzersizEtiketUret() throws SQLException {
        int yil = Year.now().getValue();
        Random rnd = new Random();
        String sql = "SELECT 1 FROM bagajlar WHERE bagaj_etiket_no = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int deneme = 0; deneme < 30; deneme++) {
                String aday = "BGJ-" + yil + "-" + (1000 + rnd.nextInt(9000));
                ps.setString(1, aday);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return aday;
                    }
                }
            }
        }
        return "BGJ-" + yil + "-" + (System.currentTimeMillis() % 100000L);
    }

    private BiletUcusBilgisi biletUcusBilgisiKilitleVeGetir(Connection conn, int biletId) throws SQLException {
        String sql = "SELECT b.ucus_id, b.bilet_durumu, u.durum AS ucus_durumu, " +
                "       u.mevcut_kargo_yuku_kg, a.max_kargo_kapasitesi_kg " +
                "FROM biletler b " +
                "INNER JOIN ucuslar u ON b.ucus_id = u.id " +
                "INNER JOIN ucaklar a ON u.ucak_id = a.id " +
                "WHERE b.id = ? " +
                "FOR UPDATE OF u";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, biletId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new BiletUcusBilgisi(
                            rs.getInt("ucus_id"),
                            rs.getString("bilet_durumu"),
                            rs.getString("ucus_durumu"),
                            rs.getBigDecimal("mevcut_kargo_yuku_kg"),
                            rs.getBigDecimal("max_kargo_kapasitesi_kg")
                    );
                }
            }
        }
        return null;
    }

    private BigDecimal kalanHesapla(BigDecimal maxKapasite, BigDecimal mevcutYuk) {
        BigDecimal kalan = maxKapasite.subtract(mevcutYuk);
        return kalan.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : kalan;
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
