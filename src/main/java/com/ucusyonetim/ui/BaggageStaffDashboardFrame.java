package com.ucusyonetim.ui;

import com.ucusyonetim.dao.BagajDAO;
import com.ucusyonetim.dao.BagajDAO.KapasiteKontrolSonucu;
import com.ucusyonetim.dao.BiletDAO;
import com.ucusyonetim.dao.UcusDAO;
import com.ucusyonetim.model.Bagaj;
import com.ucusyonetim.model.Bilet;
import com.ucusyonetim.model.Kullanici;
import com.ucusyonetim.model.Ucus;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * BAGAJ_PERSONELI (Yer Hizmetleri / Check-in ve Rampa Görevlisi) rolüne ait kısıtlı operasyon paneli.
 * Yalnızca bagaj kabul, ağırlık güncelleme, yükleme/teslim durum akışı, PNR/etiket takip
 * ve uçuş kargo kapasite kontrolü (SP) yetkilerini içerir; uçuş, fiyat veya kullanıcı silemez.
 */
public class BaggageStaffDashboardFrame extends JFrame {

    private static final DateTimeFormatter ZAMAN_FORMATI = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final BagajDAO bagajDAO = new BagajDAO();
    private final BiletDAO biletDAO = new BiletDAO();
    private final UcusDAO ucusDAO = new UcusDAO();

    // 1. Sekme: Bagaj Operasyonu
    private DefaultTableModel bagajTableModel;
    private JTable bagajTable;
    private List<Bagaj> bagajListesi = new ArrayList<>();
    private final JComboBox<Bilet> cmbBilet = new JComboBox<>();
    private final JTextField txtEtiketNo = new JTextField(14);
    private final JTextField txtAgirlik = new JTextField(10);
    private final JComboBox<String> cmbTip = new JComboBox<>(new String[]{"KABIN_DISI", "KABIN", "OZEL_KARGO"});
    private final JComboBox<String> cmbDurum = new JComboBox<>(new String[]{"TESLIM_ALINDI", "YUKLENDI", "TESLIM_EDILDI", "IPTAL"});
    private final JTextField txtBagajArama = new JTextField(15);
    private final JComboBox<String> cmbDurumFiltre = new JComboBox<>(new String[]{
            "Tümü", "TESLIM_ALINDI", "YUKLENDI", "TESLIM_EDILDI", "IPTAL"
    });
    private Integer seciliBagajId = null;

    // 2. Sekme: PNR / Etiket Takip
    private final JTextField txtTakipArama = new JTextField(22);
    private DefaultTableModel takipBiletModel;
    private DefaultTableModel takipBagajModel;
    private final JLabel lblTakipOzet = new JLabel("PNR kodu, bagaj etiket no, uçuş kodu veya yolcu adı girerek anlık takip yapabilirsiniz.");

    // 3. Sekme: Uçuş Kargo Özeti & SP Kontrol
    private DefaultTableModel ucusKargoModel;
    private JTable ucusKargoTable;
    private List<Ucus> aktifUcuslar = new ArrayList<>();
    private final JTextField txtSpAgirlik = new JTextField(8);
    private final JLabel lblSpSonuc = new JLabel("Kapasite kontrolü (sp_agirlik_kapasite_kontrol) için tablodan uçuş seçin.");

    public BaggageStaffDashboardFrame(Kullanici kullanici) {
        setTitle("Uluslararası Uçuş Operasyon ve Bagaj Yönetim Sistemi — Bagaj Personeli Paneli");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1180, 720);
        setMinimumSize(new Dimension(980, 620));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());

        // Üst Çubuk
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBorder(new EmptyBorder(10, 16, 10, 16));
        topBar.setBackground(new Color(236, 250, 245));

        JLabel lblBaslik = new JLabel("Yer Hizmetleri & Bagaj Operasyon Paneli");
        lblBaslik.setFont(lblBaslik.getFont().deriveFont(Font.BOLD, 16f));

        JPanel sagPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        sagPanel.setOpaque(false);
        JLabel lblKullanici = new JLabel("Personel: " + kullanici.getAdSoyad() + " (Bagaj Personeli)");
        lblKullanici.setFont(lblKullanici.getFont().deriveFont(Font.BOLD, 13f));
        JButton btnCikis = new JButton("Çıkış Yap");

        sagPanel.add(lblKullanici);
        sagPanel.add(btnCikis);

        topBar.add(lblBaslik, BorderLayout.WEST);
        topBar.add(sagPanel, BorderLayout.EAST);
        root.add(topBar, BorderLayout.NORTH);

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.addTab("Bagaj Operasyonu & Durum Akışı", bagajOperasyonSekmesiOlustur());
        tabbedPane.addTab("PNR / Etiket Bagaj Takip", bagajTakipSekmesiOlustur());
        tabbedPane.addTab("Uçuş Kargo Durumu (SP Kontrol)", ucusKargoSekmesiOlustur());

        tabbedPane.addChangeListener(e -> tumVerileriYukle());

        root.add(tabbedPane, BorderLayout.CENTER);
        setContentPane(root);

        btnCikis.addActionListener(e -> {
            new LoginFrame().setVisible(true);
            dispose();
        });

        tumVerileriYukle();
    }

    private JPanel bagajOperasyonSekmesiOlustur() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createTitledBorder(
                "Bagaj Kabul ve Tartım (Stored Procedure Kapasite & Trigger Beyan Aralığı Korumalı)"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        formPanel.add(new JLabel("Onaylı Bilet:"), gbc);
        gbc.gridx = 1; gbc.gridwidth = 3; gbc.weightx = 0.65;
        formPanel.add(cmbBilet, gbc);

        gbc.gridwidth = 1;
        gbc.gridx = 4; gbc.weightx = 0;
        formPanel.add(new JLabel("Ağırlık (kg):"), gbc);
        gbc.gridx = 5; gbc.weightx = 0.2;
        formPanel.add(txtAgirlik, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        formPanel.add(new JLabel("Etiket No:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.3;
        JPanel etiketPanel = new JPanel(new BorderLayout(4, 0));
        etiketPanel.add(txtEtiketNo, BorderLayout.CENTER);
        JButton btnEtiketUret = new JButton("Üret");
        etiketPanel.add(btnEtiketUret, BorderLayout.EAST);
        formPanel.add(etiketPanel, gbc);

        gbc.gridx = 2; gbc.weightx = 0;
        formPanel.add(new JLabel("Bagaj Tipi:"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.25;
        formPanel.add(cmbTip, gbc);

        gbc.gridx = 4; gbc.weightx = 0;
        formPanel.add(new JLabel("Durum:"), gbc);
        gbc.gridx = 5; gbc.weightx = 0.25;
        formPanel.add(cmbDurum, gbc);

        JPanel islemSatir = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        JButton btnEkle = new JButton("Bagaj Kabul (Ekle)");
        JButton btnGuncelle = new JButton("Güncelle");
        JButton btnYukle = new JButton("Uçağa Yükle (YUKLENDI)");
        JButton btnTeslimEt = new JButton("Teslim Et (TESLIM_EDILDI)");
        JButton btnIptal = new JButton("İptal Et");
        JButton btnTemizle = new JButton("Temizle");
        islemSatir.add(btnEkle);
        islemSatir.add(btnGuncelle);
        islemSatir.add(btnYukle);
        islemSatir.add(btnTeslimEt);
        islemSatir.add(btnIptal);
        islemSatir.add(btnTemizle);

        JPanel aramaSatir = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        aramaSatir.add(new JLabel("Durum Filtresi:"));
        aramaSatir.add(cmbDurumFiltre);
        aramaSatir.add(new JLabel("Ara (Etiket / PNR / Uçuş / Yolcu):"));
        aramaSatir.add(txtBagajArama);
        JButton btnAra = new JButton("Ara");
        JButton btnYenile = new JButton("Tümü / Yenile");
        aramaSatir.add(btnAra);
        aramaSatir.add(btnYenile);

        JPanel aksiyonlar = new JPanel(new GridLayout(2, 1, 2, 2));
        aksiyonlar.add(islemSatir);
        aksiyonlar.add(aramaSatir);

        JPanel ustPanel = new JPanel(new BorderLayout(5, 5));
        ustPanel.add(formPanel, BorderLayout.CENTER);
        ustPanel.add(aksiyonlar, BorderLayout.SOUTH);
        panel.add(ustPanel, BorderLayout.NORTH);

        bagajTableModel = new DefaultTableModel(new String[]{
                "ID", "Etiket No", "PNR Kodu", "Uçuş Kodu", "Yolcu", "Koltuk",
                "Ağırlık (kg)", "Bagaj Tipi", "Durum"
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

        btnEtiketUret.addActionListener(e -> txtEtiketNo.setText(rastgeleEtiketUret()));
        btnEkle.addActionListener(e -> bagajEkle());
        btnGuncelle.addActionListener(e -> bagajGuncelle());
        btnYukle.addActionListener(e -> hizliDurumGecisi("YUKLENDI"));
        btnTeslimEt.addActionListener(e -> hizliDurumGecisi("TESLIM_EDILDI"));
        btnIptal.addActionListener(e -> hizliDurumGecisi("IPTAL"));
        btnTemizle.addActionListener(e -> formuTemizle());
        btnAra.addActionListener(e -> bagajlariYukle());
        txtBagajArama.addActionListener(e -> bagajlariYukle());
        cmbDurumFiltre.addActionListener(e -> bagajlariYukle());
        btnYenile.addActionListener(e -> {
            txtBagajArama.setText("");
            cmbDurumFiltre.setSelectedIndex(0);
            tumVerileriYukle();
        });

        return panel;
    }

    private JPanel bagajTakipSekmesiOlustur() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel ustPanel = new JPanel(new BorderLayout(6, 6));
        ustPanel.setBorder(BorderFactory.createTitledBorder("Anlık PNR / Bagaj Etiket Sorgulama"));

        JPanel aramaSatir = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        aramaSatir.add(new JLabel("PNR / Etiket No / Uçuş / Yolcu:"));
        aramaSatir.add(txtTakipArama);
        JButton btnSorgula = new JButton("Sorgula");
        JButton btnTemizle = new JButton("Tümünü Göster");
        aramaSatir.add(btnSorgula);
        aramaSatir.add(btnTemizle);

        lblTakipOzet.setFont(lblTakipOzet.getFont().deriveFont(Font.BOLD, 12.5f));
        lblTakipOzet.setForeground(new Color(0, 102, 85));
        lblTakipOzet.setBorder(new EmptyBorder(2, 8, 2, 8));

        ustPanel.add(aramaSatir, BorderLayout.NORTH);
        ustPanel.add(lblTakipOzet, BorderLayout.SOUTH);
        panel.add(ustPanel, BorderLayout.NORTH);

        takipBiletModel = new DefaultTableModel(new String[]{
                "PNR", "Uçuş", "Güzergah", "Kalkış Zamanı", "Varış Zamanı",
                "Uçuş Durumu", "Yolcu", "Koltuk", "Beyan Aralığı", "Mevcut Bagaj", "Bilet Durumu"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable tblTakipBilet = new JTable(takipBiletModel);
        tblTakipBilet.setRowHeight(26);
        JScrollPane scrollBilet = new JScrollPane(tblTakipBilet);
        scrollBilet.setBorder(BorderFactory.createTitledBorder("Eşleşen Bilet ve Uçuş Bilgileri"));

        takipBagajModel = new DefaultTableModel(new String[]{
                "Etiket No", "PNR", "Uçuş", "Yolcu", "Koltuk", "Ağırlık (kg)", "Bagaj Tipi", "Bagaj Durumu"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable tblTakipBagaj = new JTable(takipBagajModel);
        tblTakipBagaj.setRowHeight(26);
        JScrollPane scrollBagaj = new JScrollPane(tblTakipBagaj);
        scrollBagaj.setBorder(BorderFactory.createTitledBorder("Eşleşen Bagaj Parçaları ve Durumları"));

        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, scrollBilet, scrollBagaj);
        splitPane.setResizeWeight(0.5);
        panel.add(splitPane, BorderLayout.CENTER);

        btnSorgula.addActionListener(e -> bagajTakipSorgula());
        txtTakipArama.addActionListener(e -> bagajTakipSorgula());
        btnTemizle.addActionListener(e -> {
            txtTakipArama.setText("");
            bagajTakipSorgula();
        });

        return panel;
    }

    private JPanel ucusKargoSekmesiOlustur() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel spPanel = new JPanel(new BorderLayout(6, 6));
        spPanel.setBorder(BorderFactory.createTitledBorder("Uçuş Kargo Kapasite Testi (CALL sp_agirlik_kapasite_kontrol)"));

        JPanel kontrolSatir = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        kontrolSatir.add(new JLabel("Test Bagaj Ağırlığı (kg):"));
        txtSpAgirlik.setText("30");
        kontrolSatir.add(txtSpAgirlik);
        JButton btnSpKontrol = new JButton("Seçili Uçuşta Kapasite Kontrol Et (SP)");
        JButton btnYenile = new JButton("Uçuşları Yenile");
        kontrolSatir.add(btnSpKontrol);
        kontrolSatir.add(btnYenile);

        lblSpSonuc.setFont(lblSpSonuc.getFont().deriveFont(Font.BOLD, 12.5f));
        lblSpSonuc.setForeground(new Color(0, 102, 51));
        lblSpSonuc.setBorder(new EmptyBorder(2, 8, 2, 8));

        spPanel.add(kontrolSatir, BorderLayout.NORTH);
        spPanel.add(lblSpSonuc, BorderLayout.SOUTH);
        panel.add(spPanel, BorderLayout.NORTH);

        ucusKargoModel = new DefaultTableModel(new String[]{
                "ID", "Uçuş Kodu", "Uçak", "Güzergah", "Kalkış Zamanı", "Varış Zamanı",
                "Yolcu", "Mevcut Kargo (kg)", "Max Kargo (kg)", "Kalan Kargo (kg)", "Durum"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        ucusKargoTable = new JTable(ucusKargoModel);
        ucusKargoTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        ucusKargoTable.setRowHeight(26);
        panel.add(new JScrollPane(ucusKargoTable), BorderLayout.CENTER);

        btnSpKontrol.addActionListener(e -> spKapasiteKontrolCalistir());
        btnYenile.addActionListener(e -> ucusKargoYukle());

        return panel;
    }

    private void tumVerileriYukle() {
        bagajlariYukle();
        bagajTakipSorgula();
        ucusKargoYukle();
    }

    private void bagajlariYukle() {
        try {
            List<Bilet> biletler = biletDAO.onayliAktifBiletleriGetir();
            cmbBilet.removeAllItems();
            for (Bilet b : biletler) {
                cmbBilet.addItem(b);
            }

            List<Bagaj> tumEslesen = bagajDAO.ara(txtBagajArama.getText());
            String seciliFiltre = (String) cmbDurumFiltre.getSelectedItem();
            bagajListesi = new ArrayList<>();
            bagajTableModel.setRowCount(0);

            for (Bagaj bg : tumEslesen) {
                if (seciliFiltre != null && !"Tümü".equals(seciliFiltre) && !seciliFiltre.equals(bg.getDurum())) {
                    continue;
                }
                bagajListesi.add(bg);
                bagajTableModel.addRow(new Object[]{
                        bg.getId(), bg.getBagajEtiketNo(), bg.getPnrKodu(), bg.getUcusKodu(),
                        bg.getYolcuAdSoyad(), bg.getKoltukNo(),
                        bg.getAgirlikKg(), bg.getBagajTipi(), bg.getDurum()
                });
            }
        } catch (SQLException ex) {
            hataGoster("Bagaj listesi yüklenemedi:\n" + ex.getMessage());
        }
    }

    private void bagajTakipSorgula() {
        String sorgu = txtTakipArama.getText().trim();
        try {
            List<Bagaj> bagajlar = bagajDAO.ara(sorgu);
            List<Bilet> biletler = biletDAO.ara(sorgu);

            // Eğer arama doğrudan bagaj etiket no ile yapıldıysa, o bagajın biletini de getir
            if (biletler.isEmpty() && !bagajlar.isEmpty()) {
                List<Bilet> bagajBiletleri = new ArrayList<>();
                for (Bagaj bg : bagajlar) {
                    Bilet b = biletDAO.idIleGetir(bg.getBiletId());
                    if (b != null && bagajBiletleri.stream().noneMatch(x -> x.getId() == b.getId())) {
                        bagajBiletleri.add(b);
                    }
                }
                biletler = bagajBiletleri;
            }

            takipBiletModel.setRowCount(0);
            for (Bilet b : biletler) {
                String kalkis = (b.getKalkisZamani() != null) ? b.getKalkisZamani().toLocalDateTime().format(ZAMAN_FORMATI) : "-";
                String varis = (b.getVarisZamani() != null) ? b.getVarisZamani().toLocalDateTime().format(ZAMAN_FORMATI) : "-";
                takipBiletModel.addRow(new Object[]{
                        b.getPnrKodu(), b.getUcusKodu(), b.getGuzergah(), kalkis, varis,
                        b.getUcusDurumu(), b.getYolcuAdSoyad(), b.getKoltukNo(),
                        b.getBagajAraligiMetni(), b.getMevcutBagajToplamKg() + " kg", b.getBiletDurumu()
                });
            }

            takipBagajModel.setRowCount(0);
            for (Bagaj bg : bagajlar) {
                takipBagajModel.addRow(new Object[]{
                        bg.getBagajEtiketNo(), bg.getPnrKodu(), bg.getUcusKodu(),
                        bg.getYolcuAdSoyad(), bg.getKoltukNo(), bg.getAgirlikKg(),
                        bg.getBagajTipi(), bg.getDurum()
                });
            }

            lblTakipOzet.setText(String.format(
                    "Sorgu sonucu: %d bilet ve %d bagaj kaydı listelendi%s.",
                    biletler.size(), bagajlar.size(),
                    sorgu.isEmpty() ? "" : (" (Aranan: '" + sorgu + "')")
            ));
        } catch (SQLException ex) {
            hataGoster("Takip sorgusu başarısız:\n" + ex.getMessage());
        }
    }

    private void ucusKargoYukle() {
        try {
            aktifUcuslar = ucusDAO.aktifVePlanlananlariGetir();
            ucusKargoModel.setRowCount(0);
            for (Ucus u : aktifUcuslar) {
                BigDecimal kalan = u.getMaxKargoKapasitesiKg().subtract(u.getMevcutKargoYukuKg());
                if (kalan.compareTo(BigDecimal.ZERO) < 0) {
                    kalan = BigDecimal.ZERO;
                }
                ucusKargoModel.addRow(new Object[]{
                        u.getId(), u.getUcusKodu(),
                        u.getUcakKuyrukNo() + " (" + u.getUcakModel() + ")",
                        u.getKalkisIata() + " -> " + u.getVarisIata(),
                        u.getKalkisZamani().toLocalDateTime().format(ZAMAN_FORMATI),
                        u.getVarisZamani().toLocalDateTime().format(ZAMAN_FORMATI),
                        u.getMevcutYolcuSayisi() + " / " + u.getKoltukKapasitesi(),
                        u.getMevcutKargoYukuKg(),
                        u.getMaxKargoKapasitesiKg(),
                        kalan,
                        u.getDurum()
                });
            }
        } catch (SQLException ex) {
            hataGoster("Uçuş kargo durumu yüklenemedi:\n" + ex.getMessage());
        }
    }

    private void seciliBagajiFormaDoldur() {
        int row = bagajTable.getSelectedRow();
        if (row >= 0 && row < bagajListesi.size()) {
            Bagaj bg = bagajListesi.get(row);
            seciliBagajId = bg.getId();
            txtEtiketNo.setText(bg.getBagajEtiketNo());
            txtAgirlik.setText(bg.getAgirlikKg().toPlainString());
            cmbTip.setSelectedItem(bg.getBagajTipi());
            cmbDurum.setSelectedItem(bg.getDurum());
            for (int i = 0; i < cmbBilet.getItemCount(); i++) {
                if (cmbBilet.getItemAt(i).getId() == bg.getBiletId()) {
                    cmbBilet.setSelectedIndex(i);
                    return;
                }
            }
            cmbBilet.setSelectedIndex(-1);
        }
    }

    private void bagajEkle() {
        Bagaj bg = formdanOku(false);
        if (bg == null) {
            return;
        }
        try {
            KapasiteKontrolSonucu sonuc = bagajDAO.ekle(bg);
            if (!sonuc.isOnay()) {
                JOptionPane.showMessageDialog(this,
                        sonuc.getMesaj() + "\nKalan Kapasite: " + sonuc.getKalanKapasite() + " kg",
                        "Kapasite Yetersiz", JOptionPane.ERROR_MESSAGE);
                return;
            }
            tumVerileriYukle();
            formuTemizle();
            JOptionPane.showMessageDialog(this,
                    "Bagaj kabul edildi ve uçuş kargo yükü trigger ile güncellendi.\nKalan Kapasite: "
                            + sonuc.getKalanKapasite() + " kg",
                    "Başarılı", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Bagaj kabul edilemedi:\n" + ex.getMessage());
        }
    }

    private void bagajGuncelle() {
        if (seciliBagajId == null) {
            uyariGoster("Lütfen güncellemek için tablodan bir bagaj seçin.");
            return;
        }
        Bagaj bg = formdanOku(true);
        if (bg == null) {
            return;
        }
        try {
            KapasiteKontrolSonucu sonuc = bagajDAO.guncelle(bg);
            if (!sonuc.isOnay()) {
                JOptionPane.showMessageDialog(this,
                        sonuc.getMesaj() + "\nKalan Kapasite: " + sonuc.getKalanKapasite() + " kg",
                        "Kapasite Yetersiz", JOptionPane.ERROR_MESSAGE);
                return;
            }
            tumVerileriYukle();
            formuTemizle();
            JOptionPane.showMessageDialog(this,
                    "Bagaj güncellendi.\nKalan Kapasite: " + sonuc.getKalanKapasite() + " kg",
                    "Başarılı", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Bagaj güncellenemedi:\n" + ex.getMessage());
        }
    }

    private void hizliDurumGecisi(String yeniDurum) {
        if (seciliBagajId == null) {
            uyariGoster("Lütfen durumunu güncellemek için tablodan bir bagaj seçin.");
            return;
        }
        try {
            bagajDAO.durumGuncelle(seciliBagajId, yeniDurum);
            tumVerileriYukle();
            formuTemizle();
            JOptionPane.showMessageDialog(this,
                    "Bagaj durumu '" + yeniDurum + "' olarak güncellendi.",
                    "Durum Güncellendi", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Bagaj durumu değiştirilemedi:\n" + ex.getMessage());
        }
    }

    private void spKapasiteKontrolCalistir() {
        int row = ucusKargoTable.getSelectedRow();
        if (row < 0 || row >= aktifUcuslar.size()) {
            uyariGoster("Lütfen kapasite testi için tablodan bir uçuş seçin.");
            return;
        }
        BigDecimal agirlik;
        try {
            agirlik = new BigDecimal(txtSpAgirlik.getText().trim().replace(',', '.'));
        } catch (NumberFormatException ex) {
            uyariGoster("Lütfen geçerli bir test ağırlığı girin (örn: 30).");
            return;
        }
        Ucus u = aktifUcuslar.get(row);
        try {
            KapasiteKontrolSonucu s = bagajDAO.kapasiteKontrolEt(u.getId(), agirlik);
            lblSpSonuc.setForeground(s.isOnay() ? new Color(0, 115, 55) : new Color(185, 28, 28));
            lblSpSonuc.setText(String.format(
                    "%s (%s -> %s) +%s kg => %s | Kalan Kapasite: %s kg | %s",
                    u.getUcusKodu(), u.getKalkisIata(), u.getVarisIata(), agirlik,
                    s.isOnay() ? "ONAYLANDI" : "REDDEDİLDİ", s.getKalanKapasite(), s.getMesaj()
            ));
        } catch (SQLException ex) {
            hataGoster("Stored Procedure çağrısı başarısız:\n" + ex.getMessage());
        }
    }

    private Bagaj formdanOku(boolean guncelleme) {
        Bilet seciliBilet = (Bilet) cmbBilet.getSelectedItem();
        String etiket = txtEtiketNo.getText().trim().toUpperCase();
        String agirlikStr = txtAgirlik.getText().trim().replace(',', '.');

        if (seciliBilet == null || etiket.isEmpty() || agirlikStr.isEmpty()) {
            uyariGoster("Onaylı bir bilet, bagaj etiket numarası ve ağırlık zorunludur.");
            return null;
        }
        BigDecimal agirlik;
        try {
            agirlik = new BigDecimal(agirlikStr);
        } catch (NumberFormatException ex) {
            uyariGoster("Geçerli bir ağırlık girin (örn: 22.5).");
            return null;
        }
        if (agirlik.compareTo(BigDecimal.ZERO) <= 0) {
            uyariGoster("Bagaj ağırlığı 0'dan büyük olmalıdır.");
            return null;
        }

        Bagaj bg = new Bagaj();
        if (guncelleme) {
            bg.setId(seciliBagajId);
        }
        bg.setBiletId(seciliBilet.getId());
        bg.setBagajEtiketNo(etiket);
        bg.setAgirlikKg(agirlik);
        bg.setBagajTipi((String) cmbTip.getSelectedItem());
        bg.setDurum((String) cmbDurum.getSelectedItem());
        return bg;
    }

    private String rastgeleEtiketUret() {
        int sayi = 1000 + new Random().nextInt(9000);
        return "BGJ-2027-" + sayi;
    }

    private void formuTemizle() {
        seciliBagajId = null;
        txtEtiketNo.setText("");
        txtAgirlik.setText("");
        cmbTip.setSelectedIndex(0);
        cmbDurum.setSelectedIndex(0);
        bagajTable.clearSelection();
    }

    private void uyariGoster(String mesaj) {
        JOptionPane.showMessageDialog(this, mesaj, "Uyarı", JOptionPane.WARNING_MESSAGE);
    }

    private void hataGoster(String mesaj) {
        JOptionPane.showMessageDialog(this, mesaj, "Hata", JOptionPane.ERROR_MESSAGE);
    }
}
