package com.ucusyonetim.ui.panels;

import com.ucusyonetim.config.DatabaseConnection;
import com.ucusyonetim.dao.BiletDAO;
import com.ucusyonetim.dao.UcusDAO;
import com.ucusyonetim.dao.UcusDAO.UcusTamamlamaSonucu;
import com.ucusyonetim.model.Ucus;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Types;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;

/**
 * Uçuş kargo kapasitesi kontrolü (sp_agirlik_kapasite_kontrol),
 * uçuş tamamlama (sp_ucus_tamamla) ve bilet fiyat/indirim hesaplama (fn_bilet_fiyat_hesapla) paneli.
 */
public class KapasiteKontrolPanel extends JPanel {

    private final UcusDAO ucusDAO = new UcusDAO();
    private final BiletDAO biletDAO = new BiletDAO();

    private final JComboBox<Ucus> cmbUcus = new JComboBox<>();

    // Seçili Uçuş Özet Kartları
    private final JLabel lblYolcuOzet = new JLabel("-");
    private final JLabel lblKargoOzet = new JLabel("-");
    private final JLabel lblBazFiyatOzet = new JLabel("-");
    private final JLabel lblUcusDurumOzet = new JLabel("-");

    // Sol Kart: Kargo Kapasite Kontrolü & Uçuş Tamamlama
    private final JTextField txtKargoAgirlik = new JTextField(10);
    private final JLabel lblKapasiteDurum = new JLabel("Kontrol bekleniyor");
    private final JLabel lblKalanKapasite = new JLabel("-");
    private final JLabel lblKapasiteAciklama = new JLabel("Ağırlık girip 'Kontrol Et' butonuna basın.");

    // Sağ Kart: Bilet Fiyat & İndirim Hesaplama
    private final JTextField txtBeyanBagaj = new JTextField(10);
    private final JLabel lblFiyatBaz = new JLabel("-");
    private final JLabel lblFiyatIndirim = new JLabel("-");
    private final JLabel lblFiyatEkBagaj = new JLabel("-");
    private final JLabel lblFiyatToplam = new JLabel("-");
    private final JLabel lblFiyatAciklama = new JLabel("Uçuş ve beyan ağırlığına göre otomatik hesaplanır.");

    // Alt: İşlem Geçmişi (SQL Çağrı Kayıtları)
    private final JTextArea txtLog = new JTextArea(6, 50);

    public KapasiteKontrolPanel() {
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(14, 16, 14, 16));

        // 1) Üst Alan: Uçuş Seçimi ve 4 Özet Kartı
        JPanel ustKapsayici = new JPanel(new BorderLayout(10, 10));
        ustKapsayici.setBorder(BorderFactory.createTitledBorder("Seçili Uçuş Özeti"));

        JPanel ucusSecimSatiri = new JPanel(new BorderLayout(8, 0));
        ucusSecimSatiri.setBorder(new EmptyBorder(4, 6, 4, 6));
        JLabel lblUcus = new JLabel("Uçuş Seçin:");
        lblUcus.setFont(lblUcus.getFont().deriveFont(Font.BOLD, 12.5f));
        JButton btnYenile = new JButton("Listeyi Yenile");
        ucusSecimSatiri.add(lblUcus, BorderLayout.WEST);
        ucusSecimSatiri.add(cmbUcus, BorderLayout.CENTER);
        ucusSecimSatiri.add(btnYenile, BorderLayout.EAST);

        JPanel ozetKartlar = new JPanel(new GridLayout(1, 4, 10, 0));
        ozetKartlar.setBorder(new EmptyBorder(2, 6, 6, 6));
        ozetKartlar.add(ozetKartiOlustur("Yolcu Doluluğu", lblYolcuOzet, new Color(241, 245, 252)));
        ozetKartlar.add(ozetKartiOlustur("Kargo Yükü", lblKargoOzet, new Color(241, 245, 252)));
        ozetKartlar.add(ozetKartiOlustur("Baz Bilet Fiyatı", lblBazFiyatOzet, new Color(242, 248, 245)));
        ozetKartlar.add(ozetKartiOlustur("Uçuş Durumu", lblUcusDurumOzet, new Color(248, 246, 240)));

        ustKapsayici.add(ucusSecimSatiri, BorderLayout.NORTH);
        ustKapsayici.add(ozetKartlar, BorderLayout.CENTER);
        add(ustKapsayici, BorderLayout.NORTH);

        // 2) Orta Alan: İki Ayrı Temiz İşlem Kartı (Kapasite + Fiyat)
        JPanel ikiKartPanel = new JPanel(new GridLayout(1, 2, 12, 0));
        ikiKartPanel.add(kapasiteKartiniOlustur());
        ikiKartPanel.add(fiyatKartiniOlustur());

        // 3) Alt Alan: İşlem Geçmişi
        txtLog.setEditable(false);
        txtLog.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JPanel logPanel = new JPanel(new BorderLayout(4, 4));
        logPanel.setBorder(BorderFactory.createTitledBorder("İşlem Geçmişi (Veritabanı Çağrı Kayıtları)"));
        logPanel.add(new JScrollPane(txtLog), BorderLayout.CENTER);

        JPanel logAlt = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 2));
        JButton btnLogTemizle = new JButton("Geçmişi Temizle");
        logAlt.add(btnLogTemizle);
        logPanel.add(logAlt, BorderLayout.SOUTH);

        JPanel merkezPanel = new JPanel(new BorderLayout(10, 10));
        merkezPanel.add(ikiKartPanel, BorderLayout.NORTH);
        merkezPanel.add(logPanel, BorderLayout.CENTER);
        add(merkezPanel, BorderLayout.CENTER);

        cmbUcus.addActionListener(e -> seciliUcusBilgisiniGoster());
        btnYenile.addActionListener(e -> verileriYukle());
        btnLogTemizle.addActionListener(e -> txtLog.setText(""));

        verileriYukle();
    }

    private JPanel ozetKartiOlustur(String baslik, JLabel degerLabel, Color bg) {
        JPanel kart = new JPanel(new GridLayout(2, 1, 2, 2));
        kart.setBackground(bg);
        kart.setBorder(new CompoundBorder(
                new LineBorder(new Color(210, 218, 228), 1, true),
                new EmptyBorder(6, 10, 6, 10)
        ));
        JLabel lblBaslik = new JLabel(baslik);
        lblBaslik.setFont(lblBaslik.getFont().deriveFont(Font.PLAIN, 11f));
        lblBaslik.setForeground(new Color(95, 108, 122));

        degerLabel.setFont(degerLabel.getFont().deriveFont(Font.BOLD, 13.5f));
        degerLabel.setForeground(new Color(26, 40, 60));

        kart.add(lblBaslik);
        kart.add(degerLabel);
        return kart;
    }

    private JPanel kapasiteKartiniOlustur() {
        JPanel kart = new JPanel(new BorderLayout(8, 10));
        kart.setBorder(new CompoundBorder(
                BorderFactory.createTitledBorder("Kargo Kapasite Kontrolü & Uçuş Tamamlama"),
                new EmptyBorder(6, 10, 8, 10)
        ));

        // Üst giriş satırı
        JPanel girisSatiri = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        girisSatiri.add(new JLabel("Eklenecek Ağırlık (kg):"));
        txtKargoAgirlik.setText("25");
        girisSatiri.add(txtKargoAgirlik);
        JButton btnKontrolEt = new JButton("Kapasiteyi Kontrol Et");
        btnKontrolEt.setToolTipText("PostgreSQL sp_agirlik_kapasite_kontrol saklı yordamını çağırır");
        girisSatiri.add(btnKontrolEt);

        // Sonuç satırları (insan dostu Türkçe başlıklar!)
        JPanel sonucIzgara = new JPanel(new GridBagLayout());
        sonucIzgara.setBackground(new Color(248, 250, 252));
        sonucIzgara.setBorder(new CompoundBorder(
                new LineBorder(new Color(216, 222, 232), 1, true),
                new EmptyBorder(8, 10, 8, 10)
        ));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 6, 4, 6);
        g.anchor = GridBagConstraints.WEST;
        g.fill = GridBagConstraints.HORIZONTAL;

        lblKapasiteDurum.setFont(lblKapasiteDurum.getFont().deriveFont(Font.BOLD, 14f));
        lblKapasiteDurum.setForeground(new Color(90, 105, 120));
        lblKalanKapasite.setFont(lblKalanKapasite.getFont().deriveFont(Font.BOLD, 13f));
        lblKapasiteAciklama.setFont(lblKapasiteAciklama.getFont().deriveFont(Font.PLAIN, 12f));
        lblKapasiteAciklama.setForeground(new Color(70, 82, 95));

        g.gridx = 0; g.gridy = 0; g.weightx = 0;
        sonucIzgara.add(new JLabel("Kontrol Sonucu:"), g);
        g.gridx = 1; g.weightx = 1.0;
        sonucIzgara.add(lblKapasiteDurum, g);

        g.gridx = 0; g.gridy = 1; g.weightx = 0;
        sonucIzgara.add(new JLabel("Kalan Kargo Kapasitesi:"), g);
        g.gridx = 1; g.weightx = 1.0;
        sonucIzgara.add(lblKalanKapasite, g);

        g.gridx = 0; g.gridy = 2; g.weightx = 0;
        sonucIzgara.add(new JLabel("Açıklama:"), g);
        g.gridx = 1; g.weightx = 1.0;
        sonucIzgara.add(lblKapasiteAciklama, g);

        // Alt: Uçuş Tamamlama (SP 2)
        JPanel tamamlamaSatiri = new JPanel(new BorderLayout(8, 0));
        tamamlamaSatiri.setBorder(new EmptyBorder(4, 2, 0, 2));
        JButton btnUcusTamamla = new JButton("Seçili Uçuşu Tamamla");
        btnUcusTamamla.setToolTipText("PostgreSQL sp_ucus_tamamla saklı yordamı ile uçuşu kapatır ve aktif bagajları teslim edildi yapar");
        JLabel lblTamamlaBilgi = new JLabel("Aktif bagajları teslim edildi yapar ve uçuşu kapatır.");
        lblTamamlaBilgi.setFont(lblTamamlaBilgi.getFont().deriveFont(Font.PLAIN, 11.5f));
        lblTamamlaBilgi.setForeground(new Color(95, 108, 122));
        tamamlamaSatiri.add(btnUcusTamamla, BorderLayout.WEST);
        tamamlamaSatiri.add(lblTamamlaBilgi, BorderLayout.CENTER);

        kart.add(girisSatiri, BorderLayout.NORTH);
        kart.add(sonucIzgara, BorderLayout.CENTER);
        kart.add(tamamlamaSatiri, BorderLayout.SOUTH);

        btnKontrolEt.addActionListener(e -> proseduruCalistir());
        txtKargoAgirlik.addActionListener(e -> proseduruCalistir());
        btnUcusTamamla.addActionListener(e -> ucusTamamlaProseduruCalistir());

        return kart;
    }

    private JPanel fiyatKartiniOlustur() {
        JPanel kart = new JPanel(new BorderLayout(8, 10));
        kart.setBorder(new CompoundBorder(
                BorderFactory.createTitledBorder("Bilet Fiyat & İndirim Hesaplama"),
                new EmptyBorder(6, 10, 8, 10)
        ));

        // Üst giriş satırı
        JPanel girisSatiri = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        girisSatiri.add(new JLabel("Bagaj Beyanı (kg):"));
        txtBeyanBagaj.setText("40");
        girisSatiri.add(txtBeyanBagaj);
        JButton btnFiyatHesapla = new JButton("Fiyatı Hesapla");
        btnFiyatHesapla.setToolTipText("PostgreSQL fn_bilet_fiyat_hesapla fonksiyonunu çağırır");
        girisSatiri.add(btnFiyatHesapla);

        // Sonuç satırları
        JPanel sonucIzgara = new JPanel(new GridBagLayout());
        sonucIzgara.setBackground(new Color(242, 248, 245));
        sonucIzgara.setBorder(new CompoundBorder(
                new LineBorder(new Color(195, 222, 206), 1, true),
                new EmptyBorder(8, 10, 8, 10)
        ));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 6, 4, 6);
        g.anchor = GridBagConstraints.WEST;
        g.fill = GridBagConstraints.HORIZONTAL;

        lblFiyatBaz.setFont(lblFiyatBaz.getFont().deriveFont(Font.PLAIN, 13f));
        lblFiyatIndirim.setFont(lblFiyatIndirim.getFont().deriveFont(Font.BOLD, 13f));
        lblFiyatEkBagaj.setFont(lblFiyatEkBagaj.getFont().deriveFont(Font.PLAIN, 13f));
        lblFiyatToplam.setFont(lblFiyatToplam.getFont().deriveFont(Font.BOLD, 15f));
        lblFiyatToplam.setForeground(new Color(0, 115, 55));

        g.gridx = 0; g.gridy = 0; g.weightx = 0;
        sonucIzgara.add(new JLabel("Baz Fiyat:"), g);
        g.gridx = 1; g.weightx = 0.45;
        sonucIzgara.add(lblFiyatBaz, g);

        g.gridx = 2; g.weightx = 0;
        sonucIzgara.add(new JLabel("Uygulanan İndirim:"), g);
        g.gridx = 3; g.weightx = 0.55;
        sonucIzgara.add(lblFiyatIndirim, g);

        g.gridx = 0; g.gridy = 1; g.weightx = 0;
        sonucIzgara.add(new JLabel("Ek Bagaj Ücreti:"), g);
        g.gridx = 1; g.weightx = 0.45;
        sonucIzgara.add(lblFiyatEkBagaj, g);

        g.gridx = 2; g.weightx = 0;
        sonucIzgara.add(new JLabel("Ödenecek Toplam:"), g);
        g.gridx = 3; g.weightx = 0.55;
        sonucIzgara.add(lblFiyatToplam, g);

        g.gridx = 0; g.gridy = 2; g.gridwidth = 4; g.weightx = 1.0;
        lblFiyatAciklama.setFont(lblFiyatAciklama.getFont().deriveFont(Font.PLAIN, 11.5f));
        lblFiyatAciklama.setForeground(new Color(70, 92, 85));
        sonucIzgara.add(lblFiyatAciklama, g);

        // Alt: Kısa tarife rehberi
        JLabel lblTarife = new JLabel("Tarife: ≤40 kg ücretsiz • 40–60 kg: +2.000 TL • 60–80 kg: +4.000 TL • 80–100 kg: +6.000 TL");
        lblTarife.setFont(lblTarife.getFont().deriveFont(Font.PLAIN, 11f));
        lblTarife.setForeground(new Color(95, 108, 122));
        lblTarife.setBorder(new EmptyBorder(4, 2, 0, 2));

        kart.add(girisSatiri, BorderLayout.NORTH);
        kart.add(sonucIzgara, BorderLayout.CENTER);
        kart.add(lblTarife, BorderLayout.SOUTH);

        btnFiyatHesapla.addActionListener(e -> fonksiyonuCalistir(true));
        txtBeyanBagaj.addActionListener(e -> fonksiyonuCalistir(true));

        return kart;
    }

    public void verileriYukle() {
        try {
            Ucus oncekiSecim = (Ucus) cmbUcus.getSelectedItem();
            Integer oncekiId = oncekiSecim != null ? oncekiSecim.getId() : null;

            List<Ucus> ucuslar = ucusDAO.tumunuGetir();
            cmbUcus.removeAllItems();
            int secilecekIndex = 0;
            for (int i = 0; i < ucuslar.size(); i++) {
                Ucus u = ucuslar.get(i);
                cmbUcus.addItem(u);
                if (oncekiId != null && oncekiId.equals(u.getId())) {
                    secilecekIndex = i;
                }
            }
            if (cmbUcus.getItemCount() > 0) {
                cmbUcus.setSelectedIndex(secilecekIndex);
            }
            seciliUcusBilgisiniGoster();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Uçuş listesi yüklenemedi:\n" + ex.getMessage(),
                    "Hata", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void seciliUcusBilgisiniGoster() {
        Ucus u = (Ucus) cmbUcus.getSelectedItem();
        if (u != null) {
            int yolcuYuzde = u.getKoltukKapasitesi() > 0
                    ? Math.round((u.getMevcutYolcuSayisi() * 100f) / u.getKoltukKapasitesi()) : 0;
            BigDecimal kargoYuzde = (u.getMaxKargoKapasitesiKg() != null
                    && u.getMaxKargoKapasitesiKg().compareTo(BigDecimal.ZERO) > 0)
                    ? u.getMevcutKargoYukuKg().multiply(new BigDecimal("100"))
                        .divide(u.getMaxKargoKapasitesiKg(), 0, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;

            lblYolcuOzet.setText(u.getMevcutYolcuSayisi() + " / " + u.getKoltukKapasitesi() + " (%" + yolcuYuzde + ")");
            lblKargoOzet.setText(sayiFormatla(u.getMevcutKargoYukuKg()) + " / " + sayiFormatla(u.getMaxKargoKapasitesiKg()) + " kg (%" + kargoYuzde + ")");
            lblBazFiyatOzet.setText(paraFormatla(u.getBiletFiyati()));
            lblUcusDurumOzet.setText(u.getDurum());

            fonksiyonuCalistir(false);
        } else {
            lblYolcuOzet.setText("-");
            lblKargoOzet.setText("-");
            lblBazFiyatOzet.setText("-");
            lblUcusDurumOzet.setText("-");
        }
    }

    private void proseduruCalistir() {
        Ucus ucus = (Ucus) cmbUcus.getSelectedItem();
        if (ucus == null) {
            JOptionPane.showMessageDialog(this, "Lütfen bir uçuş seçin.", "Uyarı", JOptionPane.WARNING_MESSAGE);
            return;
        }

        BigDecimal testAgirlik;
        try {
            testAgirlik = new BigDecimal(txtKargoAgirlik.getText().trim().replace(',', '.'));
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Lütfen geçerli bir ağırlık girin (örn: 25 veya 150.5).", "Uyarı", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String callSql = "CALL sp_agirlik_kapasite_kontrol(?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             CallableStatement cs = conn.prepareCall(callSql)) {

            cs.setInt(1, ucus.getId());
            cs.setBigDecimal(2, testAgirlik);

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

            lblKapasiteDurum.setText(onay ? "Uygun — Bagaj Eklenebilir" : "Uygun Değil — Reddedildi");
            lblKapasiteDurum.setForeground(onay ? new Color(0, 128, 55) : new Color(185, 28, 28));
            lblKalanKapasite.setText(sayiFormatla(kalan) + " kg");
            lblKapasiteAciklama.setText(mesaj);

            txtLog.append(String.format(
                    "[Kapasite Kontrolü] %s (+%s kg) → %s | Kalan: %s kg | %s  (sp_agirlik_kapasite_kontrol)%n",
                    ucus.getUcusKodu(), sayiFormatla(testAgirlik),
                    onay ? "ONAYLANDI" : "REDDEDİLDİ", sayiFormatla(kalan), mesaj
            ));
            txtLog.setCaretPosition(txtLog.getDocument().getLength());

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Kapasite kontrolü çalıştırılırken hata oluştu:\n" + ex.getMessage(),
                    "Hata", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void ucusTamamlaProseduruCalistir() {
        Ucus ucus = (Ucus) cmbUcus.getSelectedItem();
        if (ucus == null) {
            JOptionPane.showMessageDialog(this, "Lütfen bir uçuş seçin.", "Uyarı", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int onay = JOptionPane.showConfirmDialog(this,
                ucus.getUcusKodu() + " uçuşunu TAMAMLANDI durumuna geçirmek istediğinize emin misiniz?\n" +
                        "(Onaylı biletlere ait aktif bagajlar otomatik olarak TESLIM_EDILDI yapılacaktır.)",
                "Uçuş Tamamlama Onayı", JOptionPane.YES_NO_OPTION);
        if (onay != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            UcusTamamlamaSonucu s = ucusDAO.ucusTamamla(ucus.getId());
            lblKapasiteDurum.setText(s.isBasarili() ? "Uçuş Tamamlandı" : "İşlem Reddedildi");
            lblKapasiteDurum.setForeground(s.isBasarili() ? new Color(0, 128, 55) : new Color(185, 28, 28));
            lblKalanKapasite.setText(String.format("%d yolcu • %d bagaj teslim • %s",
                    s.getYolcuSayisi(), s.getTeslimEdilenBagaj(), paraFormatla(s.getToplamGelir())));
            lblKapasiteAciklama.setText(s.getMesaj());

            txtLog.append(String.format(
                    "[Uçuş Tamamlama] %s → %s | Yolcu: %d, Teslim Bagaj: %d, Kargo: %s kg, Gelir: %s  (sp_ucus_tamamla)%n",
                    ucus.getUcusKodu(), s.isBasarili() ? "TAMAMLANDI" : "REDDEDİLDİ",
                    s.getYolcuSayisi(), s.getTeslimEdilenBagaj(), sayiFormatla(s.getToplamKargoKg()), paraFormatla(s.getToplamGelir())
            ));
            txtLog.setCaretPosition(txtLog.getDocument().getLength());
            verileriYukle();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Uçuş tamamlama işlemi başarısız:\n" + ex.getMessage(),
                    "Hata", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void fonksiyonuCalistir(boolean logaYaz) {
        Ucus ucus = (Ucus) cmbUcus.getSelectedItem();
        if (ucus == null) {
            return;
        }
        BigDecimal beyanAgirlik;
        try {
            beyanAgirlik = new BigDecimal(txtBeyanBagaj.getText().trim().replace(',', '.'));
        } catch (NumberFormatException ex) {
            if (logaYaz) {
                JOptionPane.showMessageDialog(this, "Lütfen geçerli bir bagaj ağırlığı girin (örn: 40 veya 55).", "Uyarı", JOptionPane.WARNING_MESSAGE);
            }
            return;
        }
        try {
            BiletDAO.FiyatOnizleme f = biletDAO.fiyatOnizlemeGetir(ucus.getId(), beyanAgirlik);
            if (f != null) {
                lblFiyatBaz.setText(paraFormatla(f.getBazFiyat()));
                lblFiyatIndirim.setText(f.getIndirimOrani() > 0 ? ("%" + f.getIndirimOrani() + " İndirim") : "İndirim Yok");
                lblFiyatIndirim.setForeground(f.getIndirimOrani() > 0 ? new Color(0, 120, 60) : new Color(110, 110, 110));
                lblFiyatEkBagaj.setText("+" + paraFormatla(f.getEkBagajUcreti()));
                lblFiyatToplam.setText(paraFormatla(f.getOdenenFiyat()));
                lblFiyatToplam.setForeground(f.getIndirimOrani() > 0 ? new Color(0, 115, 55) : new Color(30, 58, 110));

                String kisaAciklama;
                if (f.getIndirimOrani() == 30) {
                    kisaAciklama = "Kargo ve yolcu doluluğu %50 altında olduğu için %30 indirim uygulandı.";
                } else if (f.getIndirimOrani() == 20) {
                    boolean kargoAz = f.getKargoDolulukYuzde().compareTo(new BigDecimal("50")) < 0;
                    kisaAciklama = kargoAz
                            ? "Kargo doluluğu %50 altında olduğu için %20 indirim uygulandı."
                            : "Yolcu doluluğu %50 altında olduğu için %20 indirim uygulandı.";
                } else {
                    kisaAciklama = "Yolcu ve kargo doluluğu %50 üzerinde olduğu için indirim uygulanmadı.";
                }
                lblFiyatAciklama.setForeground(new Color(70, 92, 85));
                lblFiyatAciklama.setText(kisaAciklama);

                if (logaYaz) {
                    txtLog.append(String.format(
                            "[Fiyat Hesaplama] %s (%s kg) → Baz: %s, İndirim: %%%d, Ek Bagaj: +%s, Toplam: %s  (fn_bilet_fiyat_hesapla)%n",
                            ucus.getUcusKodu(), sayiFormatla(beyanAgirlik),
                            paraFormatla(f.getBazFiyat()), f.getIndirimOrani(),
                            paraFormatla(f.getEkBagajUcreti()), paraFormatla(f.getOdenenFiyat())
                    ));
                    txtLog.setCaretPosition(txtLog.getDocument().getLength());
                }
            }
        } catch (SQLException ex) {
            lblFiyatBaz.setText("-");
            lblFiyatIndirim.setText("-");
            lblFiyatEkBagaj.setText("-");
            lblFiyatToplam.setText("-");
            lblFiyatAciklama.setForeground(new Color(185, 28, 28));
            lblFiyatAciklama.setText(ex.getMessage());
            if (logaYaz) {
                txtLog.append(String.format(
                        "[Fiyat Hesaplama] %s (%s kg) → HATA: %s  (fn_bilet_fiyat_hesapla)%n",
                        ucus.getUcusKodu(), sayiFormatla(beyanAgirlik), ex.getMessage()
                ));
                txtLog.setCaretPosition(txtLog.getDocument().getLength());
            }
        }
    }

    private static String paraFormatla(BigDecimal tutar) {
        if (tutar == null) {
            return "-";
        }
        return sayiFormatla(tutar) + " TL";
    }

    private static String sayiFormatla(BigDecimal deger) {
        if (deger == null) {
            return "-";
        }
        DecimalFormatSymbols sym = new DecimalFormatSymbols(new Locale("tr", "TR"));
        sym.setGroupingSeparator('.');
        sym.setDecimalSeparator(',');
        BigDecimal stripped = deger.stripTrailingZeros();
        DecimalFormat df = (stripped.scale() <= 0)
                ? new DecimalFormat("#,##0", sym)
                : new DecimalFormat("#,##0.##", sym);
        return df.format(deger);
    }
}
