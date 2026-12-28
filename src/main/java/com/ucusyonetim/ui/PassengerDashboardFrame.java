package com.ucusyonetim.ui;

import com.ucusyonetim.dao.BagajDAO;
import com.ucusyonetim.dao.BagajDAO.KapasiteKontrolSonucu;
import com.ucusyonetim.dao.BiletDAO;
import com.ucusyonetim.dao.UcusDAO;
import com.ucusyonetim.dao.YolcuDAO;
import com.ucusyonetim.model.Bagaj;
import com.ucusyonetim.model.Bilet;
import com.ucusyonetim.model.Kullanici;
import com.ucusyonetim.model.Ucus;
import com.ucusyonetim.model.Yolcu;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * YOLCU rolüne ait kısıtlı arayüz.
 * Yalnızca Aktif Uçuşlar, Biletlerim ve Bagajlarım sekmelerini içerir.
 */
public class PassengerDashboardFrame extends JFrame {

    private static final DateTimeFormatter ZAMAN_FORMATI = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final YolcuDAO yolcuDAO = new YolcuDAO();
    private final UcusDAO ucusDAO = new UcusDAO();
    private final BiletDAO biletDAO = new BiletDAO();
    private final BagajDAO bagajDAO = new BagajDAO();

    private final Kullanici kullanici;
    private Yolcu aktifYolcu;

    // 1. Sekme: Aktif Uçuşlar
    private DefaultTableModel ucusTableModel;
    private JTable ucusTable;
    private List<Ucus> aktifUcusListesi = new ArrayList<>();
    private final JTextField txtYeniKoltuk = new JTextField(6);
    private final JTextField txtBeyanBagaj = new JTextField(6);
    private final JTextField txtUcusArama = new JTextField(14);
    private final JPanel yolcuFiyatKarti = new JPanel(new BorderLayout(8, 2));
    private final JLabel lblIndirimOnizleme = new JLabel("Fiyat ve indirim özeti için tablodan bir uçuş seçin.");
    private final JLabel lblBagajTarife = new JLabel("Bagaj tarifesi: 40 kg'a kadar ücretsiz • 40–60 kg: +2.000 TL • 60–80 kg: +4.000 TL • 80–100 kg: +6.000 TL (En fazla 100 kg)");

    // 2. Sekme: Biletlerim
    private DefaultTableModel biletTableModel;
    private JTable biletTable;
    private List<Bilet> tumBiletlerimListesi = new ArrayList<>();
    private List<Bilet> biletlerimListesi = new ArrayList<>();
    private final JComboBox<String> cmbBiletFiltre = new JComboBox<>(new String[]{
            "Tümü", "Aktif / Planlı", "Geçmiş (Tamamlanan)", "İptal"
    });
    private final JLabel lblBiletOzet = new JLabel("Biletler yükleniyor...");

    // 3. Sekme: Bagajlarım
    private DefaultTableModel bagajTableModel;
    private JTable bagajTable;
    private List<Bagaj> bagajlarimListesi = new ArrayList<>();
    private final JComboBox<Bilet> cmbBiletlerim = new JComboBox<>();
    private final JTextField txtBagajEtiket = new JTextField(14);
    private final JTextField txtBagajAgirlik = new JTextField(10);
    private final JComboBox<String> cmbBagajTip = new JComboBox<>(new String[]{"KABIN_DISI", "KABIN", "OZEL_KARGO"});
    private Integer seciliBagajId = null;

    public PassengerDashboardFrame(Kullanici kullanici) {
        this.kullanici = kullanici;

        setTitle("Uluslararası Uçuş Operasyon ve Bagaj Yönetim Sistemi — Yolcu Paneli");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100, 680);
        setMinimumSize(new Dimension(920, 580));
        setLocationRelativeTo(null);

        try {
            aktifYolcu = yolcuDAO.kullaniciIdIleGetir(kullanici.getId());
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Yolcu profili yüklenemedi:\n" + ex.getMessage(),
                    "Hata", JOptionPane.ERROR_MESSAGE);
        }

        JPanel root = new JPanel(new BorderLayout());

        // Üst Çubuk
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBorder(new EmptyBorder(10, 16, 10, 16));
        topBar.setBackground(new Color(240, 246, 255));

        JLabel lblBaslik = new JLabel("Yolcu Self-Servis Paneli");
        lblBaslik.setFont(lblBaslik.getFont().deriveFont(Font.BOLD, 16f));

        JPanel sagPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        sagPanel.setOpaque(false);
        String profilBilgi = (aktifYolcu != null)
                ? (aktifYolcu.getAdSoyad() + " | TC: " + aktifYolcu.getTcKimlikNo())
                : kullanici.getAdSoyad();
        JLabel lblKullanici = new JLabel("Yolcu: " + profilBilgi);
        lblKullanici.setFont(lblKullanici.getFont().deriveFont(Font.BOLD, 13f));
        JButton btnCikis = new JButton("Çıkış Yap");

        sagPanel.add(lblKullanici);
        sagPanel.add(btnCikis);

        topBar.add(lblBaslik, BorderLayout.WEST);
        topBar.add(sagPanel, BorderLayout.EAST);
        root.add(topBar, BorderLayout.NORTH);

        // Yalnızca 3 Yolcu Sekmesi
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.addTab("Aktif Uçuşlar", aktifUcuslarSekmesiOlustur());
        tabbedPane.addTab("Biletlerim", biletlerimSekmesiOlustur());
        tabbedPane.addTab("Bagajlarım", bagajlarimSekmesiOlustur());

        tabbedPane.addChangeListener(e -> tumVerileriYukle());

        root.add(tabbedPane, BorderLayout.CENTER);
        setContentPane(root);

        btnCikis.addActionListener(e -> {
            new LoginFrame().setVisible(true);
            dispose();
        });

        tumVerileriYukle();
    }

    private JPanel aktifUcuslarSekmesiOlustur() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel islemPanel = new JPanel(new BorderLayout(8, 6));
        islemPanel.setBorder(BorderFactory.createTitledBorder("Bilet Satın Al & Uçuş Ara"));

        JPanel biletSolPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        biletSolPanel.add(new JLabel("Koltuk:"));
        biletSolPanel.add(txtYeniKoltuk);
        biletSolPanel.add(new JLabel("Bagaj Beyanı (kg):"));
        txtBeyanBagaj.setText("40");
        biletSolPanel.add(txtBeyanBagaj);
        JButton btnBiletOlustur = new JButton("Seçili Uçuşa Bilet Al");
        JButton btnYenile = new JButton("Yenile");
        biletSolPanel.add(btnBiletOlustur);
        biletSolPanel.add(btnYenile);

        JPanel aramaSagPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        aramaSagPanel.add(new JLabel("Uçuş Ara:"));
        aramaSagPanel.add(txtUcusArama);
        JButton btnUcusAra = new JButton("Ara");
        JButton btnUcusTumu = new JButton("Tümü");
        aramaSagPanel.add(btnUcusAra);
        aramaSagPanel.add(btnUcusTumu);

        JPanel ustSatir = new JPanel(new BorderLayout());
        ustSatir.add(biletSolPanel, BorderLayout.WEST);
        ustSatir.add(aramaSagPanel, BorderLayout.EAST);

        yolcuFiyatKarti.setBackground(new Color(242, 248, 245));
        yolcuFiyatKarti.setBorder(new CompoundBorder(
                new LineBorder(new Color(195, 222, 206), 1, true),
                new EmptyBorder(6, 10, 6, 10)
        ));
        lblIndirimOnizleme.setFont(lblIndirimOnizleme.getFont().deriveFont(Font.BOLD, 12.5f));
        lblIndirimOnizleme.setForeground(new Color(0, 102, 51));
        lblBagajTarife.setFont(lblBagajTarife.getFont().deriveFont(Font.PLAIN, 11f));
        lblBagajTarife.setForeground(new Color(90, 104, 100));
        yolcuFiyatKarti.add(lblIndirimOnizleme, BorderLayout.NORTH);
        yolcuFiyatKarti.add(lblBagajTarife, BorderLayout.SOUTH);

        islemPanel.add(ustSatir, BorderLayout.NORTH);
        islemPanel.add(yolcuFiyatKarti, BorderLayout.SOUTH);

        panel.add(islemPanel, BorderLayout.NORTH);

        ucusTableModel = new DefaultTableModel(new String[]{
                "ID", "Uçuş Kodu", "Uçak", "Kalkış", "Varış",
                "Kalkış Zamanı", "Varış Zamanı", "Yolcu (Mevcut / Kap.)",
                "Kargo (Mevcut / Max kg)", "Baz Fiyat (TL)", "Durum"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        ucusTable = new JTable(ucusTableModel);
        ucusTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        ucusTable.setRowHeight(26);
        ucusTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        kolonGenislikleriAyarla(ucusTable, new int[]{42, 80, 175, 130, 145, 122, 122, 115, 130, 90, 88});
        ucusTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                seciliUcusIndirimGoster();
            }
        });
        panel.add(new JScrollPane(ucusTable), BorderLayout.CENTER);

        txtBeyanBagaj.addActionListener(e -> seciliUcusIndirimGoster());
        txtBeyanBagaj.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { seciliUcusIndirimGoster(); }
            @Override public void removeUpdate(DocumentEvent e) { seciliUcusIndirimGoster(); }
            @Override public void changedUpdate(DocumentEvent e) { seciliUcusIndirimGoster(); }
        });
        btnBiletOlustur.addActionListener(e -> yeniBiletOlustur());
        btnYenile.addActionListener(e -> aktifUcuslariYukle());
        btnUcusAra.addActionListener(e -> aktifUcuslariYukle());
        txtUcusArama.addActionListener(e -> aktifUcuslariYukle());
        btnUcusTumu.addActionListener(e -> { txtUcusArama.setText(""); aktifUcuslariYukle(); });

        return panel;
    }

    private JPanel biletlerimSekmesiOlustur() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel ustCubuk = new JPanel(new BorderLayout(8, 4));
        JPanel butonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        JButton btnIptalEt = new JButton("Seçili Bileti İptal Et");
        JButton btnYenile = new JButton("Biletlerimi Yenile");
        butonPanel.add(btnIptalEt);
        butonPanel.add(btnYenile);

        JPanel filtrePanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        filtrePanel.add(new JLabel("Durum Filtresi:"));
        filtrePanel.add(cmbBiletFiltre);
        lblBiletOzet.setForeground(new Color(60, 75, 95));
        lblBiletOzet.setBorder(new EmptyBorder(0, 8, 0, 4));
        filtrePanel.add(lblBiletOzet);

        ustCubuk.add(butonPanel, BorderLayout.WEST);
        ustCubuk.add(filtrePanel, BorderLayout.EAST);
        panel.add(ustCubuk, BorderLayout.NORTH);

        biletTableModel = new DefaultTableModel(new String[]{
                "ID", "PNR", "Uçuş", "Güzergah", "Kalkış Zamanı", "Varış Zamanı", "Uçuş Durumu", "Koltuk",
                "Beyan Aralığı (kg)", "Mevcut Bagaj",
                "Baz Fiyat", "İndirim", "Ek Bagaj", "Ödenen", "Açıklama", "Bilet Durumu"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        biletTable = new JTable(biletTableModel);
        biletTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        biletTable.setRowHeight(26);
        biletTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        kolonGenislikleriAyarla(biletTable, new int[]{42, 85, 72, 92, 122, 122, 95, 58, 118, 92, 85, 60, 85, 90, 290, 92});
        panel.add(new JScrollPane(biletTable), BorderLayout.CENTER);

        btnIptalEt.addActionListener(e -> seciliBiletiIptalEt());
        btnYenile.addActionListener(e -> biletlerimiYukle());
        cmbBiletFiltre.addActionListener(e -> biletTablosunuFiltrele());

        return panel;
    }

    private JPanel bagajlarimSekmesiOlustur() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createTitledBorder("Bagaj İşlemleri"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        formPanel.add(new JLabel("Onaylı Biletim:"), gbc);
        gbc.gridx = 1; gbc.gridwidth = 3; gbc.weightx = 0.7;
        formPanel.add(cmbBiletlerim, gbc);

        gbc.gridwidth = 1;
        gbc.gridx = 4; gbc.weightx = 0;
        formPanel.add(new JLabel("Ağırlık (kg):"), gbc);
        gbc.gridx = 5; gbc.weightx = 0.2;
        formPanel.add(txtBagajAgirlik, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        formPanel.add(new JLabel("Bagaj Etiket No:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.35;
        JPanel etiketPanel = new JPanel(new BorderLayout(4, 0));
        etiketPanel.add(txtBagajEtiket, BorderLayout.CENTER);
        JButton btnEtiketUret = new JButton("Üret");
        etiketPanel.add(btnEtiketUret, BorderLayout.EAST);
        formPanel.add(etiketPanel, gbc);

        gbc.gridx = 2; gbc.weightx = 0;
        formPanel.add(new JLabel("Bagaj Tipi:"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.3;
        formPanel.add(cmbBagajTip, gbc);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton btnEkle = new JButton("Bagaj Ekle");
        JButton btnGuncelle = new JButton("Ağırlık / Bilgi Güncelle");
        JButton btnSil = new JButton("Bagajı Sil");
        JButton btnTemizle = new JButton("Temizle");
        JButton btnYenile = new JButton("Yenile");

        btnPanel.add(btnEkle);
        btnPanel.add(btnGuncelle);
        btnPanel.add(btnSil);
        btnPanel.add(btnTemizle);
        btnPanel.add(btnYenile);

        JPanel ustPanel = new JPanel(new BorderLayout(5, 5));
        ustPanel.add(formPanel, BorderLayout.CENTER);
        ustPanel.add(btnPanel, BorderLayout.SOUTH);
        panel.add(ustPanel, BorderLayout.NORTH);

        bagajTableModel = new DefaultTableModel(new String[]{
                "Bagaj ID", "Etiket No", "PNR Kodu", "Uçuş Kodu", "Koltuk", "Ağırlık (kg)", "Bagaj Tipi", "Durum"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        bagajTable = new JTable(bagajTableModel);
        bagajTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        bagajTable.setRowHeight(26);
        bagajTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                seciliBagajiFormaDoldur();
            }
        });
        panel.add(new JScrollPane(bagajTable), BorderLayout.CENTER);

        btnEtiketUret.addActionListener(e -> txtBagajEtiket.setText(rastgeleEtiketUret()));
        btnEkle.addActionListener(e -> bagajEkle());
        btnGuncelle.addActionListener(e -> bagajGuncelle());
        btnSil.addActionListener(e -> bagajSil());
        btnTemizle.addActionListener(e -> bagajFormuTemizle());
        btnYenile.addActionListener(e -> bagajlarimiYukle());

        return panel;
    }

    private void tumVerileriYukle() {
        aktifUcuslariYukle();
        biletlerimiYukle();
        bagajlarimiYukle();
    }

    private void aktifUcuslariYukle() {
        try {
            aktifUcusListesi = ucusDAO.aktifVePlanlananAra(txtUcusArama.getText());
            ucusTableModel.setRowCount(0);
            for (Ucus u : aktifUcusListesi) {
                ucusTableModel.addRow(new Object[]{
                        u.getId(),
                        u.getUcusKodu(),
                        u.getUcakKuyrukNo() + " (" + u.getUcakModel() + ")",
                        u.getKalkisIata() + " - " + u.getKalkisSehir(),
                        u.getVarisIata() + " - " + u.getVarisSehir(),
                        u.getKalkisZamani().toLocalDateTime().format(ZAMAN_FORMATI),
                        u.getVarisZamani().toLocalDateTime().format(ZAMAN_FORMATI),
                        u.getMevcutYolcuSayisi() + " / " + u.getKoltukKapasitesi(),
                        u.getMevcutKargoYukuKg() + " / " + u.getMaxKargoKapasitesiKg(),
                        u.getBiletFiyati() + " TL",
                        u.getDurum()
                });
            }
        } catch (SQLException ex) {
            hataGoster("Aktif uçuşlar yüklenemedi:\n" + ex.getMessage());
        }
    }

    private void biletlerimiYukle() {
        if (aktifYolcu == null) {
            return;
        }
        try {
            tumBiletlerimListesi = biletDAO.yolcuyaGoreGetir(aktifYolcu.getId());
            biletTablosunuFiltrele();
        } catch (SQLException ex) {
            hataGoster("Biletleriniz yüklenemedi:\n" + ex.getMessage());
        }
    }

    private void biletTablosunuFiltrele() {
        String seciliFiltre = (String) cmbBiletFiltre.getSelectedItem();
        if (seciliFiltre == null) {
            seciliFiltre = "Tümü";
        }

        int aktifSayisi = 0;
        int gecmisSayisi = 0;
        int iptalSayisi = 0;
        biletlerimListesi = new ArrayList<>();
        biletTableModel.setRowCount(0);

        for (Bilet b : tumBiletlerimListesi) {
            boolean biletIptal = "IPTAL".equals(b.getBiletDurumu()) || "IPTAL".equals(b.getUcusDurumu());
            boolean ucusGecmis = !biletIptal && "TAMAMLANDI".equals(b.getUcusDurumu());
            boolean ucusAktif = !biletIptal && ("AKTIF".equals(b.getUcusDurumu()) || "PLANLANDI".equals(b.getUcusDurumu()));

            if (ucusAktif) {
                aktifSayisi++;
            } else if (ucusGecmis) {
                gecmisSayisi++;
            } else {
                iptalSayisi++;
            }

            boolean goster = switch (seciliFiltre) {
                case "Aktif / Planlı" -> ucusAktif;
                case "Geçmiş (Tamamlanan)" -> ucusGecmis;
                case "İptal" -> biletIptal;
                default -> true;
            };

            if (goster) {
                biletlerimListesi.add(b);
                String kalkisStr = (b.getKalkisZamani() != null)
                        ? b.getKalkisZamani().toLocalDateTime().format(ZAMAN_FORMATI) : "-";
                String varisStr = (b.getVarisZamani() != null)
                        ? b.getVarisZamani().toLocalDateTime().format(ZAMAN_FORMATI) : "-";
                biletTableModel.addRow(new Object[]{
                        b.getId(), b.getPnrKodu(), b.getUcusKodu(), b.getGuzergah(),
                        kalkisStr, varisStr, b.getUcusDurumu(),
                        b.getKoltukNo(), b.getBagajAraligiMetni(),
                        b.getMevcutBagajToplamKg() + " kg",
                        b.getBazFiyat() + " TL",
                        "%" + b.getIndirimOrani(),
                        "+" + b.getEkBagajUcreti() + " TL",
                        b.getOdenenFiyat() + " TL",
                        b.getIndirimAciklamasi(),
                        b.getBiletDurumu()
                });
            }
        }

        lblBiletOzet.setText(String.format(
                "Gösterilen: %d / %d  (Aktif/Planlı: %d | Geçmiş: %d | İptal: %d)",
                biletlerimListesi.size(), tumBiletlerimListesi.size(), aktifSayisi, gecmisSayisi, iptalSayisi
        ));
    }

    private void kolonGenislikleriAyarla(JTable tbl, int[] genislikler) {
        for (int i = 0; i < genislikler.length && i < tbl.getColumnModel().getColumnCount(); i++) {
            tbl.getColumnModel().getColumn(i).setPreferredWidth(genislikler[i]);
        }
    }

    private void bagajlarimiYukle() {
        if (aktifYolcu == null) {
            return;
        }
        try {
            List<Bilet> onayliBiletler = biletDAO.yolcununOnayliBiletleriniGetir(aktifYolcu.getId());
            cmbBiletlerim.removeAllItems();
            for (Bilet b : onayliBiletler) {
                cmbBiletlerim.addItem(b);
            }

            bagajlarimListesi = bagajDAO.yolcuyaGoreGetir(aktifYolcu.getId());
            bagajTableModel.setRowCount(0);
            for (Bagaj bg : bagajlarimListesi) {
                bagajTableModel.addRow(new Object[]{
                        bg.getId(), bg.getBagajEtiketNo(), bg.getPnrKodu(), bg.getUcusKodu(),
                        bg.getKoltukNo(), bg.getAgirlikKg(), bg.getBagajTipi(), bg.getDurum()
                });
            }
        } catch (SQLException ex) {
            hataGoster("Bagajlarınız yüklenemedi:\n" + ex.getMessage());
        }
    }

    private void yeniBiletOlustur() {
        if (aktifYolcu == null) {
            uyariGoster("Bu kullanıcı hesabına bağlı bir yolcu kaydı bulunamadı. Lütfen yöneticiyle iletişime geçin.");
            return;
        }
        int row = ucusTable.getSelectedRow();
        if (row < 0 || row >= aktifUcusListesi.size()) {
            uyariGoster("Lütfen bilet almak için tablodan bir uçuş seçin.");
            return;
        }
        String koltukNo = txtYeniKoltuk.getText().trim().toUpperCase();
        if (koltukNo.isEmpty() || koltukNo.length() > 5) {
            uyariGoster("Lütfen geçerli bir koltuk numarası girin (örn: 15A).");
            return;
        }

        BigDecimal beyanKg;
        try {
            beyanKg = new BigDecimal(txtBeyanBagaj.getText().trim().replace(',', '.'));
            if (beyanKg.compareTo(BigDecimal.ZERO) <= 0) {
                uyariGoster("Bilet alırken kaç kg bagajla geleceğinizi (0'dan büyük) bildirmek zorundasınız (örn: 40).");
                return;
            }
            if (beyanKg.compareTo(new BigDecimal("100")) > 0) {
                uyariGoster("100 kg üzeri bagaj getirilmesine izin verilmemektedir! (En fazla 100 kg beyan edebilirsiniz.)");
                return;
            }
        } catch (NumberFormatException ex) {
            uyariGoster("Lütfen geçerli bir beyan bagaj ağırlığı (kg) girin (örn: 40).");
            return;
        }

        Ucus seciliUcus = aktifUcusListesi.get(row);
        String pnr = rastgelePnrUret();

        Bilet bilet = new Bilet();
        bilet.setPnrKodu(pnr);
        bilet.setUcusId(seciliUcus.getId());
        bilet.setYolcuId(aktifYolcu.getId());
        bilet.setKoltukNo(koltukNo);
        bilet.setBiletDurumu("ONAYLI");
        bilet.setBeyanBagajKg(beyanKg);

        try {
            Bilet olusan = biletDAO.ekle(bilet);
            txtYeniKoltuk.setText("");
            tumVerileriYukle();
            JOptionPane.showMessageDialog(this,
                    "Biletiniz başarıyla oluşturuldu!\n\n" +
                            "Uçuş: " + seciliUcus.getUcusKodu() + " (" + seciliUcus.getGuzergah() + ")\n" +
                            "PNR Kodu: " + pnr + "  |  Koltuk: " + koltukNo + "\n" +
                            "Beyan Edilen Bagaj: " + olusan.getBeyanBagajKg() + " kg\n" +
                            "İzin Verilen Toplam (Kabin + Kabin Altı): " + olusan.getBagajAraligiMetni() + "\n\n" +
                            "Baz Fiyat: " + olusan.getBazFiyat() + " TL\n" +
                            "Kapasite İndirimi: %" + olusan.getIndirimOrani() + "\n" +
                            "Ek Bagaj Ücreti: +" + olusan.getEkBagajUcreti() + " TL\n" +
                            "Detay: " + olusan.getIndirimAciklamasi() + "\n" +
                            "Ödenecek Toplam Tutar: " + olusan.getOdenenFiyat() + " TL",
                    "Bilet Oluşturuldu", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Bilet oluşturulamadı:\n" + ex.getMessage());
        }
    }

    private void seciliUcusIndirimGoster() {
        int row = ucusTable.getSelectedRow();
        if (row < 0 || row >= aktifUcusListesi.size()) {
            lblIndirimOnizleme.setForeground(new Color(70, 90, 85));
            lblIndirimOnizleme.setText("Fiyat ve indirim özeti için tablodan bir uçuş seçin.");
            return;
        }
        Ucus u = aktifUcusListesi.get(row);
        String raw = txtBeyanBagaj.getText().trim().replace(',', '.');
        if (raw.isEmpty()) {
            lblIndirimOnizleme.setForeground(new Color(150, 90, 0));
            lblIndirimOnizleme.setText("Lütfen bagaj beyan ağırlığını (1 – 100 kg) girin.");
            return;
        }
        BigDecimal beyanKg;
        try {
            beyanKg = new BigDecimal(raw);
        } catch (NumberFormatException ex) {
            lblIndirimOnizleme.setForeground(new Color(185, 28, 28));
            lblIndirimOnizleme.setText("Geçerli bir bagaj ağırlığı girin (örn: 40, 55, 75).");
            return;
        }
        if (beyanKg.compareTo(BigDecimal.ZERO) <= 0 || beyanKg.compareTo(new BigDecimal("100")) > 0) {
            lblIndirimOnizleme.setForeground(new Color(185, 28, 28));
            lblIndirimOnizleme.setText("Bagaj beyanı 1 ile 100 kg arasında olmalıdır.");
            return;
        }
        try {
            BiletDAO.FiyatOnizleme f = biletDAO.fiyatOnizlemeGetir(u.getId(), beyanKg);
            if (f != null) {
                String indirimMetni = f.getIndirimOrani() > 0 ? ("%" + f.getIndirimOrani() + " İndirim") : "İndirim Yok";
                lblIndirimOnizleme.setText(String.format(
                        "%s (%s → %s)   •   Baz: %s   •   %s   •   Ek Bagaj: +%s   •   Ödenecek Toplam: %s",
                        u.getUcusKodu(), u.getKalkisIata(), u.getVarisIata(),
                        paraFormatla(f.getBazFiyat()), indirimMetni,
                        paraFormatla(f.getEkBagajUcreti()), paraFormatla(f.getOdenenFiyat())
                ));
                lblIndirimOnizleme.setForeground(f.getIndirimOrani() > 0 ? new Color(0, 115, 55) : new Color(30, 58, 110));
            }
        } catch (SQLException ex) {
            lblIndirimOnizleme.setForeground(new Color(185, 28, 28));
            lblIndirimOnizleme.setText(ex.getMessage());
        }
    }

    private static String paraFormatla(BigDecimal tutar) {
        if (tutar == null) {
            return "-";
        }
        DecimalFormatSymbols sym = new DecimalFormatSymbols(new Locale("tr", "TR"));
        sym.setGroupingSeparator('.');
        sym.setDecimalSeparator(',');
        BigDecimal stripped = tutar.stripTrailingZeros();
        DecimalFormat df = (stripped.scale() <= 0)
                ? new DecimalFormat("#,##0", sym)
                : new DecimalFormat("#,##0.##", sym);
        return df.format(tutar) + " TL";
    }

    private void seciliBiletiIptalEt() {
        int row = biletTable.getSelectedRow();
        if (row < 0 || row >= biletlerimListesi.size()) {
            uyariGoster("Lütfen iptal etmek için bir bilet seçin.");
            return;
        }
        Bilet seciliBilet = biletlerimListesi.get(row);
        if ("IPTAL".equals(seciliBilet.getBiletDurumu())) {
            uyariGoster("Bu bilet zaten iptal edilmiş durumda.");
            return;
        }

        int onay = JOptionPane.showConfirmDialog(this,
                seciliBilet.getPnrKodu() + " PNR kodlu biletinizi iptal etmek istediğinize emin misiniz?\n" +
                        "(Bu bilete bağlı bagajlar da iptal edilecek ve uçuş kargo yükünden düşülecektir.)",
                "Bilet İptal Onayı", JOptionPane.YES_NO_OPTION);
        if (onay != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            biletDAO.iptalEt(seciliBilet.getId());
            tumVerileriYukle();
            JOptionPane.showMessageDialog(this, "Biletiniz iptal edildi.", "Bilgi", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Bilet iptal edilemedi:\n" + ex.getMessage());
        }
    }

    private void seciliBagajiFormaDoldur() {
        int row = bagajTable.getSelectedRow();
        if (row >= 0 && row < bagajlarimListesi.size()) {
            Bagaj bg = bagajlarimListesi.get(row);
            seciliBagajId = bg.getId();
            txtBagajEtiket.setText(bg.getBagajEtiketNo());
            txtBagajAgirlik.setText(bg.getAgirlikKg().toPlainString());
            cmbBagajTip.setSelectedItem(bg.getBagajTipi());

            for (int i = 0; i < cmbBiletlerim.getItemCount(); i++) {
                if (cmbBiletlerim.getItemAt(i).getId() == bg.getBiletId()) {
                    cmbBiletlerim.setSelectedIndex(i);
                    break;
                }
            }
        }
    }

    private void bagajEkle() {
        Bilet seciliBilet = (Bilet) cmbBiletlerim.getSelectedItem();
        if (seciliBilet == null) {
            uyariGoster("Bagaj ekleyebilmek için onaylı bir biletinizin olması gerekir.");
            return;
        }
        String etiket = txtBagajEtiket.getText().trim().toUpperCase();
        if (etiket.isEmpty()) {
            etiket = rastgeleEtiketUret();
            txtBagajEtiket.setText(etiket);
        }
        BigDecimal agirlik = agirlikOku();
        if (agirlik == null) {
            return;
        }

        Bagaj bg = new Bagaj();
        bg.setBiletId(seciliBilet.getId());
        bg.setBagajEtiketNo(etiket);
        bg.setAgirlikKg(agirlik);
        bg.setBagajTipi((String) cmbBagajTip.getSelectedItem());
        bg.setDurum("TESLIM_ALINDI");

        try {
            KapasiteKontrolSonucu sonuc = bagajDAO.ekle(bg);
            if (!sonuc.isOnay()) {
                JOptionPane.showMessageDialog(this,
                        sonuc.getMesaj() + "\nKalan Kapasite: " + sonuc.getKalanKapasite() + " kg",
                        "Kapasite Yetersiz", JOptionPane.ERROR_MESSAGE);
                return;
            }
            tumVerileriYukle();
            bagajFormuTemizle();
            Bilet guncelBilet = biletDAO.idIleGetir(seciliBilet.getId());
            String aralikNotu = "";
            if (guncelBilet != null) {
                BigDecimal toplam = guncelBilet.getMevcutBagajToplamKg();
                BigDecimal min = guncelBilet.getMinBagajKg();
                if (toplam.compareTo(min) < 0) {
                    aralikNotu = String.format(
                            "\n\nBeyan Aralığı Notu (%s): Kabin + kabin altı toplamınız şu an %s kg. " +
                                    "Uçağa biniş için en az %s kg daha eklemeniz gerekmektedir.",
                            guncelBilet.getBagajAraligiMetni(), toplam, min.subtract(toplam));
                } else {
                    aralikNotu = String.format(
                            "\n\nBeyan Aralığı (%s) TAMAMLANDI! (Toplam: %s kg)",
                            guncelBilet.getBagajAraligiMetni(), toplam);
                }
            }
            JOptionPane.showMessageDialog(this,
                    "Bagajınız başarıyla eklendi!\n" + sonuc.getMesaj() +
                            "\nUçuşta Kalan Kapasite: " + sonuc.getKalanKapasite() + " kg" + aralikNotu,
                    "Başarılı", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Bagaj eklenemedi:\n" + ex.getMessage());
        }
    }

    private void bagajGuncelle() {
        if (seciliBagajId == null) {
            uyariGoster("Lütfen güncellemek için tablodan bir bagaj seçin.");
            return;
        }
        int row = bagajTable.getSelectedRow();
        if (row < 0 || row >= bagajlarimListesi.size()) {
            uyariGoster("Lütfen güncellemek için tablodan bir bagaj seçin.");
            return;
        }
        Bagaj mevcut = bagajlarimListesi.get(row);
        if ("IPTAL".equals(mevcut.getDurum())) {
            uyariGoster("İptal edilmiş bir bagaj kaydı güncellenemez.");
            return;
        }
        BigDecimal yeniAgirlik = agirlikOku();
        if (yeniAgirlik == null) {
            return;
        }

        String etiket = txtBagajEtiket.getText().trim().toUpperCase();
        if (etiket.isEmpty()) {
            uyariGoster("Bagaj etiket numarası boş bırakılamaz.");
            return;
        }

        Bagaj guncel = new Bagaj();
        guncel.setId(seciliBagajId);
        guncel.setBiletId(mevcut.getBiletId());
        guncel.setBagajEtiketNo(etiket);
        guncel.setAgirlikKg(yeniAgirlik);
        guncel.setBagajTipi((String) cmbBagajTip.getSelectedItem());
        guncel.setDurum(mevcut.getDurum());

        try {
            KapasiteKontrolSonucu sonuc = bagajDAO.guncelle(guncel);
            if (!sonuc.isOnay()) {
                JOptionPane.showMessageDialog(this,
                        sonuc.getMesaj() + "\nKalan Kapasite: " + sonuc.getKalanKapasite() + " kg",
                        "Kapasite Yetersiz", JOptionPane.ERROR_MESSAGE);
                return;
            }
            tumVerileriYukle();
            bagajFormuTemizle();
            JOptionPane.showMessageDialog(this,
                    "Bagaj bilgileriniz güncellendi.\nKalan Kapasite: " + sonuc.getKalanKapasite() + " kg",
                    "Başarılı", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Bagaj güncellenemedi:\n" + ex.getMessage());
        }
    }

    private void bagajSil() {
        if (seciliBagajId == null) {
            uyariGoster("Lütfen silmek için tablodan bir bagaj seçin.");
            return;
        }
        int onay = JOptionPane.showConfirmDialog(this,
                "Seçili bagajı silmek istediğinize emin misiniz?",
                "Bagaj Silme Onayı", JOptionPane.YES_NO_OPTION);
        if (onay != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            bagajDAO.sil(seciliBagajId);
            tumVerileriYukle();
            bagajFormuTemizle();
            JOptionPane.showMessageDialog(this, "Bagaj silindi.", "Bilgi", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Bagaj silinemedi:\n" + ex.getMessage());
        }
    }

    private BigDecimal agirlikOku() {
        String str = txtBagajAgirlik.getText().trim().replace(',', '.');
        if (str.isEmpty()) {
            uyariGoster("Lütfen bagaj ağırlığını (kg) girin.");
            return null;
        }
        try {
            BigDecimal agirlik = new BigDecimal(str);
            if (agirlik.compareTo(BigDecimal.ZERO) <= 0) {
                uyariGoster("Bagaj ağırlığı 0'dan büyük olmalıdır.");
                return null;
            }
            return agirlik;
        } catch (NumberFormatException ex) {
            uyariGoster("Lütfen geçerli bir sayısal ağırlık girin (örn: 15.5).");
            return null;
        }
    }

    private void bagajFormuTemizle() {
        seciliBagajId = null;
        txtBagajEtiket.setText("");
        txtBagajAgirlik.setText("");
        cmbBagajTip.setSelectedIndex(0);
        bagajTable.clearSelection();
    }

    private String rastgelePnrUret() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        Random rnd = new Random();
        StringBuilder sb = new StringBuilder("PNR");
        for (int i = 0; i < 5; i++) {
            sb.append(chars.charAt(rnd.nextInt(chars.length())));
        }
        return sb.toString();
    }

    private String rastgeleEtiketUret() {
        int sayi = 1000 + new Random().nextInt(9000);
        return "BGJ-2026-" + sayi;
    }

    private void uyariGoster(String mesaj) {
        JOptionPane.showMessageDialog(this, mesaj, "Uyarı", JOptionPane.WARNING_MESSAGE);
    }

    private void hataGoster(String mesaj) {
        JOptionPane.showMessageDialog(this, mesaj, "Hata", JOptionPane.ERROR_MESSAGE);
    }
}
