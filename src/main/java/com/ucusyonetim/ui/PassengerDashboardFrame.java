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
    private final JTextField txtYeniKoltuk = new JTextField(8);
    private final JTextField txtUcusArama = new JTextField(16);

    // 2. Sekme: Biletlerim
    private DefaultTableModel biletTableModel;
    private JTable biletTable;
    private List<Bilet> biletlerimListesi = new ArrayList<>();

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

        setTitle("İç Hatlar Uçuş Operasyon ve Bagaj Yönetim Sistemi — Yolcu Paneli");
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

        JPanel islemPanel = new JPanel(new BorderLayout(8, 4));
        islemPanel.setBorder(BorderFactory.createTitledBorder("Seçili Uçuşa Yeni Bilet Oluştur / Uçuş Ara"));

        JPanel biletSolPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        biletSolPanel.add(new JLabel("Koltuk No (örn: 15A):"));
        biletSolPanel.add(txtYeniKoltuk);
        JButton btnBiletOlustur = new JButton("Seçili Uçuşa Bilet Al");
        JButton btnYenile = new JButton("Yenile");
        biletSolPanel.add(btnBiletOlustur);
        biletSolPanel.add(btnYenile);

        JPanel aramaSagPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        aramaSagPanel.add(new JLabel("Uçuş Ara (Kod / Şehir):"));
        aramaSagPanel.add(txtUcusArama);
        JButton btnUcusAra = new JButton("Ara");
        JButton btnUcusTumu = new JButton("Tümü");
        aramaSagPanel.add(btnUcusAra);
        aramaSagPanel.add(btnUcusTumu);

        islemPanel.add(biletSolPanel, BorderLayout.WEST);
        islemPanel.add(aramaSagPanel, BorderLayout.EAST);

        panel.add(islemPanel, BorderLayout.NORTH);

        ucusTableModel = new DefaultTableModel(new String[]{
                "ID", "Uçuş Kodu", "Uçak", "Kalkış", "Varış",
                "Kalkış Zamanı", "Varış Zamanı",
                "Mevcut Kargo (kg)", "Max Kapasite (kg)", "Durum"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        ucusTable = new JTable(ucusTableModel);
        ucusTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        ucusTable.setRowHeight(26);
        panel.add(new JScrollPane(ucusTable), BorderLayout.CENTER);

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

        JPanel butonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        JButton btnIptalEt = new JButton("Seçili Bileti İptal Et");
        JButton btnYenile = new JButton("Biletlerimi Yenile");
        butonPanel.add(btnIptalEt);
        butonPanel.add(btnYenile);
        panel.add(butonPanel, BorderLayout.NORTH);

        biletTableModel = new DefaultTableModel(new String[]{
                "Bilet ID", "PNR Kodu", "Uçuş Kodu", "Güzergah", "Koltuk No", "Bilet Durumu"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        biletTable = new JTable(biletTableModel);
        biletTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        biletTable.setRowHeight(26);
        panel.add(new JScrollPane(biletTable), BorderLayout.CENTER);

        btnIptalEt.addActionListener(e -> seciliBiletiIptalEt());
        btnYenile.addActionListener(e -> biletlerimiYukle());

        return panel;
    }

    private JPanel bagajlarimSekmesiOlustur() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createTitledBorder("Bagaj İşlemleri (Kapasite Kontrolü Stored Procedure ile Otomatik Yapılır)"));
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
                        u.getMevcutKargoYukuKg(),
                        u.getMaxKargoKapasitesiKg(),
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
            biletlerimListesi = biletDAO.yolcuyaGoreGetir(aktifYolcu.getId());
            biletTableModel.setRowCount(0);
            for (Bilet b : biletlerimListesi) {
                biletTableModel.addRow(new Object[]{
                        b.getId(), b.getPnrKodu(), b.getUcusKodu(), b.getGuzergah(),
                        b.getKoltukNo(), b.getBiletDurumu()
                });
            }
        } catch (SQLException ex) {
            hataGoster("Biletleriniz yüklenemedi:\n" + ex.getMessage());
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

        Ucus seciliUcus = aktifUcusListesi.get(row);
        String pnr = rastgelePnrUret();

        Bilet bilet = new Bilet();
        bilet.setPnrKodu(pnr);
        bilet.setUcusId(seciliUcus.getId());
        bilet.setYolcuId(aktifYolcu.getId());
        bilet.setKoltukNo(koltukNo);
        bilet.setBiletDurumu("ONAYLI");

        try {
            biletDAO.ekle(bilet);
            txtYeniKoltuk.setText("");
            tumVerileriYukle();
            JOptionPane.showMessageDialog(this,
                    "Biletiniz başarıyla oluşturuldu!\nUçuş: " + seciliUcus.getUcusKodu() +
                            "\nPNR Kodu: " + pnr + "\nKoltuk: " + koltukNo,
                    "Bilet Oluşturuldu", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Bilet oluşturulamadı:\n" + ex.getMessage());
        }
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
            JOptionPane.showMessageDialog(this,
                    "Bagajınız başarıyla eklendi!\n" + sonuc.getMesaj() +
                            "\nUçuşta Kalan Kapasite: " + sonuc.getKalanKapasite() + " kg",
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
