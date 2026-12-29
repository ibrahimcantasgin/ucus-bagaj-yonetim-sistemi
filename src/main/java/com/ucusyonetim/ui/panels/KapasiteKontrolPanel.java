package com.ucusyonetim.ui.panels;

import com.ucusyonetim.config.DatabaseConnection;
import com.ucusyonetim.dao.BiletDAO;
import com.ucusyonetim.dao.UcusDAO;
import com.ucusyonetim.dao.UcusDAO.RotarSonucu;
import com.ucusyonetim.model.Ucus;
import com.ucusyonetim.ui.UiTema;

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
 * uçuş rötar ekleme (sp_ucus_rotar_ekle) ve bilet fiyat/indirim hesaplama (fn_bilet_fiyat_hesapla) paneli.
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

    // Sol Kart: Kargo Kapasite Kontrolü & Rötar Ekleme
    private final JTextField txtKargoAgirlik = new JTextField(10);
    private final JTextField txtRotarSaat = new JTextField(6);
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
        setLayout(new BorderLayout(10, 10));
        setBackground(UiTema.CANVAS_BG);
        setBorder(new EmptyBorder(10, 6, 4, 6));

        // 1) Üst Alan: Uçuş Seçimi ve 4 Özet Kartı
        JPanel ustIcerik = new JPanel(new BorderLayout(10, 8));
        ustIcerik.setOpaque(false);

        JPanel ucusSecimSatiri = new JPanel(new BorderLayout(8, 0));
        ucusSecimSatiri.setOpaque(false);
        JLabel lblUcus = new JLabel("Uçuş:");
        lblUcus.setFont(lblUcus.getFont().deriveFont(Font.BOLD, 12.5f));
        JButton btnYenile = new JButton("Yenile");
        ucusSecimSatiri.add(lblUcus, BorderLayout.WEST);
        ucusSecimSatiri.add(cmbUcus, BorderLayout.CENTER);
        ucusSecimSatiri.add(btnYenile, BorderLayout.EAST);

        JPanel ozetKartlar = new JPanel(new GridLayout(1, 4, 10, 0));
        ozetKartlar.setOpaque(false);
        ozetKartlar.add(ozetKartiOlustur("Yolcu Doluluğu", lblYolcuOzet, new Color(241, 245, 252)));
        ozetKartlar.add(ozetKartiOlustur("Kargo Yükü", lblKargoOzet, new Color(241, 245, 252)));
        ozetKartlar.add(ozetKartiOlustur("Baz Bilet Fiyatı", lblBazFiyatOzet, new Color(242, 248, 245)));
        ozetKartlar.add(ozetKartiOlustur("Uçuş Durumu", lblUcusDurumOzet, new Color(248, 246, 240)));

        ustIcerik.add(ucusSecimSatiri, BorderLayout.NORTH);
        ustIcerik.add(ozetKartlar, BorderLayout.CENTER);
        add(UiTema.kartPanel("Seçili Uçuş Özeti", ustIcerik), BorderLayout.NORTH);

        // 2) Orta Alan: İki Ayrı Temiz İşlem Kartı (Kapasite + Fiyat)
        JPanel ikiKartPanel = new JPanel(new GridLayout(1, 2, 12, 0));
        ikiKartPanel.setOpaque(false);
        ikiKartPanel.add(kapasiteKartiniOlustur());
        ikiKartPanel.add(fiyatKartiniOlustur());

        // 3) Alt Alan: İşlem Geçmişi
        txtLog.setEditable(false);
        txtLog.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JPanel logIcerik = new JPanel(new BorderLayout(4, 4));
        logIcerik.setOpaque(false);
        logIcerik.add(new JScrollPane(txtLog), BorderLayout.CENTER);

        JPanel logAlt = new JPanel(new FlowLayout(FlowLayout.RIGHT, 2, 0));
        logAlt.setOpaque(false);
        JButton btnLogTemizle = new JButton("Geçmişi Temizle");
        logAlt.add(btnLogTemizle);
        logIcerik.add(logAlt, BorderLayout.SOUTH);

        JPanel merkezPanel = new JPanel(new BorderLayout(10, 10));
        merkezPanel.setOpaque(false);
        merkezPanel.add(ikiKartPanel, BorderLayout.NORTH);
        merkezPanel.add(UiTema.kartPanel("İşlem Geçmişi", logIcerik), BorderLayout.CENTER);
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
        JPanel icerik = new JPanel(new BorderLayout(8, 8));
        icerik.setOpaque(false);

        // Üst giriş satırı
        JPanel girisSatiri = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        girisSatiri.setOpaque(false);
        girisSatiri.add(new JLabel("Eklenecek Ağırlık (kg):"));
        txtKargoAgirlik.setText("25");
        girisSatiri.add(txtKargoAgirlik);
        JButton btnKontrolEt = new JButton("Kapasiteyi Kontrol Et");
        UiTema.birincilButon(btnKontrolEt);
        btnKontrolEt.setToolTipText("PostgreSQL sp_agirlik_kapasite_kontrol saklı yordamını çağırır");
        girisSatiri.add(btnKontrolEt);

        // Sonuç satırları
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
        lblKapasiteDurum.setForeground(UiTema.TEXT_MUTED);
        lblKalanKapasite.setFont(lblKalanKapasite.getFont().deriveFont(Font.BOLD, 13f));
        lblKapasiteAciklama.setFont(lblKapasiteAciklama.getFont().deriveFont(Font.PLAIN, 12f));
        lblKapasiteAciklama.setForeground(UiTema.TEXT_MUTED);

        g.gridx = 0; g.gridy = 0; g.weightx = 0;
        sonucIzgara.add(new JLabel("Kontrol Sonucu:"), g);
        g.gridx = 1; g.weightx = 1.0;
        sonucIzgara.add(lblKapasiteDurum, g);

        g.gridx = 0; g.gridy = 1; g.weightx = 0;
        sonucIzgara.add(new JLabel("Kalan Kapasite:"), g);
        g.gridx = 1; g.weightx = 1.0;
        sonucIzgara.add(lblKalanKapasite, g);

        g.gridx = 0; g.gridy = 2; g.weightx = 0;
        sonucIzgara.add(new JLabel("Açıklama:"), g);
        g.gridx = 1; g.weightx = 1.0;
        sonucIzgara.add(lblKapasiteAciklama, g);

        // Alt: Rötar Ekleme (Kontrol Görevlisi Yetkisi)
        JPanel rotarSatiri = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        rotarSatiri.setOpaque(false);
        rotarSatiri.add(new JLabel("Rötar Süresi (saat):"));
        txtRotarSaat.setText("2");
        rotarSatiri.add(txtRotarSaat);
        JButton btnRotarEkle = new JButton("Rötar Ekle");
        btnRotarEkle.setToolTipText("PostgreSQL sp_ucus_rotar_ekle saklı yordamı ile kalkış ve varış saatlerini ileri kaydırır");
        rotarSatiri.add(btnRotarEkle);

        icerik.add(girisSatiri, BorderLayout.NORTH);
        icerik.add(sonucIzgara, BorderLayout.CENTER);
        icerik.add(rotarSatiri, BorderLayout.SOUTH);

        btnKontrolEt.addActionListener(e -> proseduruCalistir());
        txtKargoAgirlik.addActionListener(e -> proseduruCalistir());
        btnRotarEkle.addActionListener(e -> rotarProseduruCalistir());
        txtRotarSaat.addActionListener(e -> rotarProseduruCalistir());

        return UiTema.kartPanel("Kargo Kapasite Kontrolü & Rötar", icerik);
    }

    private JPanel fiyatKartiniOlustur() {
        JPanel icerik = new JPanel(new BorderLayout(8, 8));
        icerik.setOpaque(false);

        // Üst giriş satırı
        JPanel girisSatiri = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        girisSatiri.setOpaque(false);
        girisSatiri.add(new JLabel("Bagaj Beyanı (kg):"));
        txtBeyanBagaj.setText("40");
        girisSatiri.add(txtBeyanBagaj);
        JButton btnFiyatHesapla = new JButton("Fiyatı Hesapla");
        UiTema.birincilButon(btnFiyatHesapla);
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
        lblFiyatToplam.setForeground(UiTema.SUCCESS);

        g.gridx = 0; g.gridy = 0; g.weightx = 0;
        sonucIzgara.add(new JLabel("Baz Fiyat:"), g);
        g.gridx = 1; g.weightx = 0.45;
        sonucIzgara.add(lblFiyatBaz, g);

        g.gridx = 2; g.weightx = 0;
        sonucIzgara.add(new JLabel("İndirim:"), g);
        g.gridx = 3; g.weightx = 0.55;
        sonucIzgara.add(lblFiyatIndirim, g);

        g.gridx = 0; g.gridy = 1; g.weightx = 0;
        sonucIzgara.add(new JLabel("Ek Bagaj:"), g);
        g.gridx = 1; g.weightx = 0.45;
        sonucIzgara.add(lblFiyatEkBagaj, g);

        g.gridx = 2; g.weightx = 0;
        sonucIzgara.add(new JLabel("Toplam:"), g);
        g.gridx = 3; g.weightx = 0.55;
        sonucIzgara.add(lblFiyatToplam, g);

        g.gridx = 0; g.gridy = 2; g.gridwidth = 4; g.weightx = 1.0;
        lblFiyatAciklama.setFont(lblFiyatAciklama.getFont().deriveFont(Font.PLAIN, 11.5f));
        lblFiyatAciklama.setForeground(UiTema.TEXT_MUTED);
        sonucIzgara.add(lblFiyatAciklama, g);

        JLabel lblTarife = new JLabel("Tarife: 0 kg bagajsız • 1–40 kg ücretsiz • 40–60 kg: +2.000 TL • 60–80 kg: +4.000 TL • 80–100 kg: +6.000 TL");
        lblTarife.setFont(lblTarife.getFont().deriveFont(Font.PLAIN, 11f));
        lblTarife.setForeground(UiTema.TEXT_MUTED);

        icerik.add(girisSatiri, BorderLayout.NORTH);
        icerik.add(sonucIzgara, BorderLayout.CENTER);
        icerik.add(lblTarife, BorderLayout.SOUTH);

        btnFiyatHesapla.addActionListener(e -> fonksiyonuCalistir(true));
        txtBeyanBagaj.addActionListener(e -> fonksiyonuCalistir(true));

        return UiTema.kartPanel("Bilet Fiyat & İndirim Hesaplama", icerik);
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

    private void rotarProseduruCalistir() {
        Ucus ucus = (Ucus) cmbUcus.getSelectedItem();
        if (ucus == null) {
            JOptionPane.showMessageDialog(this, "Lütfen bir uçuş seçin.", "Uyarı", JOptionPane.WARNING_MESSAGE);
            return;
        }
        BigDecimal rotarSaat;
        try {
            rotarSaat = new BigDecimal(txtRotarSaat.getText().trim().replace(',', '.'));
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Lütfen geçerli bir rötar saati girin (örn: 1, 2 veya 1.5).", "Uyarı", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int onay = JOptionPane.showConfirmDialog(this,
                ucus.getUcusKodu() + " uçuşuna +" + sayiFormatla(rotarSaat) + " saat rötar eklemek istediğinize emin misiniz?\n" +
                        "Kalkış ve varış saatleri ileri kaydırılacaktır.",
                "Rötar Onayı", JOptionPane.YES_NO_OPTION);
        if (onay != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            RotarSonucu s = ucusDAO.rotarEkle(ucus.getId(), rotarSaat);
            lblKapasiteDurum.setText(s.isBasarili() ? ("Rötar Uygulandı (+" + sayiFormatla(rotarSaat) + " saat)") : "İşlem Reddedildi");
            lblKapasiteDurum.setForeground(s.isBasarili() ? UiTema.SUCCESS : UiTema.DANGER);
            lblKalanKapasite.setText(s.isBasarili() && s.getYeniKalkis() != null
                    ? (s.getYeniKalkis().toLocalDateTime().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                    + " → " + s.getYeniVaris().toLocalDateTime().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")))
                    : "-");
            lblKapasiteAciklama.setText(s.getMesaj());

            txtLog.append(String.format(
                    "[Rötar Ekleme] %s (+%s saat) → %s | %s  (sp_ucus_rotar_ekle)%n",
                    ucus.getUcusKodu(), sayiFormatla(rotarSaat),
                    s.isBasarili() ? "UYGULANDI" : "REDDEDİLDİ", s.getMesaj()
            ));
            txtLog.setCaretPosition(txtLog.getDocument().getLength());
            verileriYukle();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Rötar ekleme işlemi başarısız:\n" + ex.getMessage(),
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
