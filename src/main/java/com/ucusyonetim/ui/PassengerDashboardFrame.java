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
import com.ucusyonetim.util.SessionContext;
import com.ucusyonetim.util.ValidationUtil;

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
import java.sql.Timestamp;
import java.time.Year;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * YOLCU rolüne ait sade self-servis arayüzü.
 * Aktif Uçuşlar, Biletlerim ve Bagajlarım sekmelerini içerir.
 */
public class PassengerDashboardFrame extends JFrame {

    private static final DateTimeFormatter ZAMAN_FORMATI = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final YolcuDAO yolcuDAO = new YolcuDAO();
    private final UcusDAO ucusDAO = new UcusDAO();
    private final BiletDAO biletDAO = new BiletDAO();
    private final BagajDAO bagajDAO = new BagajDAO();

    private Yolcu aktifYolcu;

    // 1. Sekme: Aktif Uçuşlar
    private DefaultTableModel ucusTableModel;
    private JTable ucusTable;
    private List<Ucus> aktifUcusListesi = new ArrayList<>();
    private final JComboBox<String> cmbYeniKoltuk = new JComboBox<>();
    private final JTextField txtBeyanBagaj = new JTextField(6);
    private final JTextField txtUcusArama = new JTextField(16);
    private final JPanel yolcuFiyatKarti = new JPanel(new BorderLayout(8, 2));
    private final JLabel lblIndirimOnizleme = new JLabel("Fiyat ve indirim özeti için tablodan bir uçuş seçin.");
    private final JLabel lblBagajTarife = new JLabel("Bagaj tarifesi: 0 kg bagajsız • 1–40 kg ücretsiz • 40–60 kg: +2.000 TL • 60–80 kg: +4.000 TL • 80–100 kg: +6.000 TL (En fazla 100 kg)");
    private final Timer fiyatOnizlemeTimer = new Timer(300, e -> seciliUcusIndirimGoster());

    // 2. Sekme: Biletlerim
    private DefaultTableModel biletTableModel;
    private JTable biletTable;
    private List<Bilet> tumBiletlerimListesi = new ArrayList<>();
    private List<Bilet> biletlerimListesi = new ArrayList<>();
    private final JComboBox<String> cmbBiletFiltre = new JComboBox<>(new String[]{
            "Tümü", "Aktif", "Tamamlanan", "İptal"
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
        setTitle("Uçuş Operasyon ve Bagaj Yönetimi — Yolcu Paneli");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1120, 690);
        setMinimumSize(new Dimension(940, 580));
        setLocationRelativeTo(null);

        try {
            aktifYolcu = yolcuDAO.kullaniciIdIleGetir(kullanici.getId());
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Yolcu profili yüklenemedi:\n" + ex.getMessage(),
                    "Hata", JOptionPane.ERROR_MESSAGE);
        }

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiTema.CANVAS_BG);

        String profilBilgi = (aktifYolcu != null)
                ? (aktifYolcu.getAdSoyad() + "  •  TC: " + aktifYolcu.getTcKimlikNo())
                : kullanici.getAdSoyad();
        JPanel topBar = UiTema.ustBaslikOlustur(
                "Yolcu Paneli",
                "Self-Servis",
                profilBilgi,
                UiTema.SLATE_BLUE,
                () -> {
                    SessionContext.temizle();
                    new LoginFrame().setVisible(true);
                    dispose();
                }
        );
        root.add(topBar, BorderLayout.NORTH);

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setBorder(new EmptyBorder(6, 10, 10, 10));
        tabbedPane.addTab("Aktif Uçuşlar", aktifUcuslarSekmesiOlustur());
        tabbedPane.addTab("Biletlerim", biletlerimSekmesiOlustur());
        tabbedPane.addTab("Bagajlarım", bagajlarimSekmesiOlustur());

        tabbedPane.addChangeListener(e -> tumVerileriYukle());

        root.add(tabbedPane, BorderLayout.CENTER);
        setContentPane(root);

        tumVerileriYukle();
    }

    private JPanel aktifUcuslarSekmesiOlustur() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(UiTema.CANVAS_BG);
        panel.setBorder(new EmptyBorder(10, 6, 4, 6));

        JPanel islemIcerik = new JPanel(new BorderLayout(8, 8));
        islemIcerik.setOpaque(false);

        JPanel biletSolPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        biletSolPanel.setOpaque(false);
        cmbYeniKoltuk.setEditable(true);
        cmbYeniKoltuk.setPreferredSize(new Dimension(88, 28));
        cmbYeniKoltuk.setToolTipText("Boş koltuk seçin veya yazın (örn: 15A; yalnızca geçerli sıra + A-F)");
        if (cmbYeniKoltuk.getEditor().getEditorComponent() instanceof JTextField tfKoltuk) {
            UiTema.yerTutucu(tfKoltuk, "12A");
        }
        biletSolPanel.add(new JLabel("Koltuk:"));
        biletSolPanel.add(cmbYeniKoltuk);
        biletSolPanel.add(new JLabel("Bagaj Beyanı (kg):"));
        txtBeyanBagaj.setText("40");
        txtBeyanBagaj.setToolTipText("0 kg (bagajsız) ile 100 kg arası beyan edebilirsiniz");
        biletSolPanel.add(txtBeyanBagaj);

        JButton btnBiletOlustur = new JButton("Bilet Al");
        UiTema.birincilButon(btnBiletOlustur);
        JButton btnYenile = new JButton("Yenile");
        biletSolPanel.add(btnBiletOlustur);
        biletSolPanel.add(btnYenile);

        JPanel aramaSagPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 2));
        aramaSagPanel.setOpaque(false);
        UiTema.yerTutucu(txtUcusArama, "Uçuş kodu veya şehir ara...");
        aramaSagPanel.add(txtUcusArama);
        JButton btnUcusAra = new JButton("Ara");
        JButton btnUcusTumu = new JButton("Tümü");
        aramaSagPanel.add(btnUcusAra);
        aramaSagPanel.add(btnUcusTumu);

        JPanel ustSatir = new JPanel(new BorderLayout());
        ustSatir.setOpaque(false);
        ustSatir.add(biletSolPanel, BorderLayout.WEST);
        ustSatir.add(aramaSagPanel, BorderLayout.EAST);

        yolcuFiyatKarti.setBackground(new Color(242, 248, 245));
        yolcuFiyatKarti.setBorder(new CompoundBorder(
                new LineBorder(new Color(195, 222, 206), 1, true),
                new EmptyBorder(7, 12, 7, 12)
        ));
        lblIndirimOnizleme.setFont(lblIndirimOnizleme.getFont().deriveFont(Font.BOLD, 12.5f));
        lblIndirimOnizleme.setForeground(UiTema.SUCCESS);
        lblBagajTarife.setFont(lblBagajTarife.getFont().deriveFont(Font.PLAIN, 11f));
        lblBagajTarife.setForeground(UiTema.TEXT_MUTED);
        yolcuFiyatKarti.add(lblIndirimOnizleme, BorderLayout.NORTH);
        yolcuFiyatKarti.add(lblBagajTarife, BorderLayout.SOUTH);

        islemIcerik.add(ustSatir, BorderLayout.NORTH);
        islemIcerik.add(yolcuFiyatKarti, BorderLayout.SOUTH);

        panel.add(UiTema.kartPanel("Bilet Satın Al", islemIcerik), BorderLayout.NORTH);

        // Yolcu için yalnızca yolcuyu ilgilendiren sütunlar (Kargo sütunu kaldırıldı)
        ucusTableModel = new DefaultTableModel(new String[]{
                "ID", "Uçuş Kodu", "Uçak", "Kalkış", "Varış",
                "Kalkış Zamanı", "Varış Zamanı", "Yolcu Doluluğu", "Baz Fiyat", "Durum"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        ucusTable = new JTable(ucusTableModel);
        ucusTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        UiTema.tabloStil(ucusTable);
        ucusTable.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        kolonGenislikleriAyarla(ucusTable, new int[]{42, 82, 185, 130, 155, 125, 125, 100, 90, 88});
        ucusTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                seciliUcusKoltuklariniYukle();
                seciliUcusIndirimGoster();
            }
        });
        panel.add(new JScrollPane(ucusTable), BorderLayout.CENTER);

        fiyatOnizlemeTimer.setRepeats(false);
        txtBeyanBagaj.addActionListener(e -> seciliUcusIndirimGoster());
        txtBeyanBagaj.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { fiyatOnizlemeTimer.restart(); }
            @Override public void removeUpdate(DocumentEvent e) { fiyatOnizlemeTimer.restart(); }
            @Override public void changedUpdate(DocumentEvent e) { fiyatOnizlemeTimer.restart(); }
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
        panel.setBackground(UiTema.CANVAS_BG);
        panel.setBorder(new EmptyBorder(10, 6, 4, 6));

        JPanel ustCubuk = new JPanel(new BorderLayout(8, 0));
        ustCubuk.setOpaque(false);

        JPanel butonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        butonPanel.setOpaque(false);
        JButton btnIptalEt = new JButton("Bileti İptal Et");
        UiTema.tehlikeButon(btnIptalEt);
        JButton btnYenile = new JButton("Yenile");
        butonPanel.add(btnIptalEt);
        butonPanel.add(btnYenile);

        JPanel filtrePanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        filtrePanel.setOpaque(false);
        filtrePanel.add(new JLabel("Durum:"));
        filtrePanel.add(cmbBiletFiltre);
        lblBiletOzet.setForeground(UiTema.TEXT_MUTED);
        lblBiletOzet.setBorder(new EmptyBorder(0, 8, 0, 2));
        filtrePanel.add(lblBiletOzet);

        ustCubuk.add(butonPanel, BorderLayout.WEST);
        ustCubuk.add(filtrePanel, BorderLayout.EAST);
        panel.add(UiTema.kartPanel(null, ustCubuk), BorderLayout.NORTH);

        biletTableModel = new DefaultTableModel(new String[]{
                "ID", "PNR", "Uçuş", "Güzergah", "Kalkış", "Varış", "Uçuş Durumu", "Koltuk",
                "Bagaj Hakkı", "Mevcut Bagaj",
                "Baz Fiyat", "İndirim", "Ek Bagaj", "Ödenen", "İndirim Nedeni", "Bilet Durumu"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        biletTable = new JTable(biletTableModel);
        biletTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        UiTema.tabloStil(biletTable);
        biletTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        kolonGenislikleriAyarla(biletTable, new int[]{34, 76, 62, 86, 112, 112, 82, 48, 96, 76, 70, 50, 72, 74, 245, 76});
        panel.add(new JScrollPane(biletTable), BorderLayout.CENTER);

        btnIptalEt.addActionListener(e -> seciliBiletiIptalEt());
        btnYenile.addActionListener(e -> biletlerimiYukle());
        cmbBiletFiltre.addActionListener(e -> biletTablosunuFiltrele());

        return panel;
    }

    private JPanel bagajlarimSekmesiOlustur() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(UiTema.CANVAS_BG);
        panel.setBorder(new EmptyBorder(10, 6, 4, 6));

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setOpaque(false);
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
        UiTema.yerTutucu(txtBagajAgirlik, "Örn: 20");
        formPanel.add(txtBagajAgirlik, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        formPanel.add(new JLabel("Etiket No:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.35;
        JPanel etiketPanel = new JPanel(new BorderLayout(4, 0));
        etiketPanel.setOpaque(false);
        UiTema.yerTutucu(txtBagajEtiket, "Otomatik üretilebilir");
        etiketPanel.add(txtBagajEtiket, BorderLayout.CENTER);
        JButton btnEtiketUret = new JButton("Üret");
        etiketPanel.add(btnEtiketUret, BorderLayout.EAST);
        formPanel.add(etiketPanel, gbc);

        gbc.gridx = 2; gbc.weightx = 0;
        formPanel.add(new JLabel("Bagaj Tipi:"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.3;
        formPanel.add(cmbBagajTip, gbc);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        btnPanel.setOpaque(false);
        JButton btnEkle = new JButton("Bagaj Ekle");
        UiTema.birincilButon(btnEkle);
        JButton btnGuncelle = new JButton("Güncelle");
        JButton btnSil = new JButton("Sil");
        UiTema.tehlikeButon(btnSil);
        JButton btnTemizle = new JButton("Temizle");
        JButton btnYenile = new JButton("Yenile");

        btnPanel.add(btnEkle);
        btnPanel.add(btnGuncelle);
        btnPanel.add(btnSil);
        btnPanel.add(btnTemizle);
        btnPanel.add(btnYenile);

        JPanel ustIcerik = new JPanel(new BorderLayout(4, 6));
        ustIcerik.setOpaque(false);
        ustIcerik.add(formPanel, BorderLayout.CENTER);
        ustIcerik.add(btnPanel, BorderLayout.SOUTH);
        panel.add(UiTema.kartPanel("Bagaj İşlemleri", ustIcerik), BorderLayout.NORTH);

        bagajTableModel = new DefaultTableModel(new String[]{
                "ID", "Etiket No", "PNR", "Uçuş", "Koltuk", "Ağırlık (kg)", "Bagaj Tipi", "Durum"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        bagajTable = new JTable(bagajTableModel);
        bagajTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        UiTema.tabloStil(bagajTable);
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
                        UiTema.paraFormatla(u.getBiletFiyati()),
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
                case "Aktif" -> ucusAktif;
                case "Tamamlanan" -> ucusGecmis;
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
                        b.getKoltukNo(), UiTema.beyanBagajMetni(b),
                        UiTema.sayiFormatla(b.getMevcutBagajToplamKg()) + " kg",
                        UiTema.paraFormatla(b.getBazFiyat()),
                        "%" + b.getIndirimOrani(),
                        "+" + UiTema.paraFormatla(b.getEkBagajUcreti()),
                        UiTema.paraFormatla(b.getOdenenFiyat()),
                        UiTema.kisaIndirimAciklamasi(b),
                        b.getBiletDurumu()
                });
            }
        }

        lblBiletOzet.setText(String.format(
                "Toplam: %d  •  Aktif: %d  •  Tamamlanan: %d  •  İptal: %d",
                tumBiletlerimListesi.size(), aktifSayisi, gecmisSayisi, iptalSayisi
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
            seciliBagajId = null;
        } catch (SQLException ex) {
            hataGoster("Bagajlarınız yüklenemedi:\n" + ex.getMessage());
        }
    }

    private void seciliUcusKoltuklariniYukle() {
        cmbYeniKoltuk.removeAllItems();
        int row = ucusTable.getSelectedRow();
        if (row < 0 || row >= aktifUcusListesi.size()) {
            return;
        }
        Ucus u = aktifUcusListesi.get(row);
        try {
            Set<String> dolular = biletDAO.doluKoltuklariGetir(u.getId());
            List<String> boslar = ValidationUtil.bosKoltuklariUret(u.getKoltukKapasitesi(), dolular, null);
            for (String k : boslar) {
                cmbYeniKoltuk.addItem(k);
            }
            if (cmbYeniKoltuk.getItemCount() > 0) {
                cmbYeniKoltuk.setSelectedIndex(0);
            } else {
                cmbYeniKoltuk.setSelectedItem("");
            }
        } catch (SQLException ignored) {
            cmbYeniKoltuk.setSelectedItem("");
        }
    }

    private String seciliKoltukMetni() {
        Object editorVal = cmbYeniKoltuk.getEditor().getItem();
        if (editorVal != null) {
            return editorVal.toString().trim().toUpperCase();
        }
        Object sel = cmbYeniKoltuk.getSelectedItem();
        return sel != null ? sel.toString().trim().toUpperCase() : "";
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
        Ucus seciliUcus = aktifUcusListesi.get(row);

        String koltukNo = seciliKoltukMetni();
        String koltukHata = ValidationUtil.koltukDogrula(koltukNo, seciliUcus.getKoltukKapasitesi());
        if (koltukHata != null) {
            uyariGoster(koltukHata);
            return;
        }

        BigDecimal beyanKg;
        try {
            beyanKg = new BigDecimal(txtBeyanBagaj.getText().trim().replace(',', '.'));
            if (beyanKg.compareTo(BigDecimal.ZERO) < 0) {
                uyariGoster("Beyan edilen bagaj ağırlığı 0 veya daha büyük olmalıdır (bagajsız uçuş için 0 girebilirsiniz).");
                return;
            }
            if (beyanKg.compareTo(ValidationUtil.MAX_BEYAN_BAGAJ_KG) > 0) {
                uyariGoster("100 kg üzeri bagaj getirilmesine izin verilmemektedir! (En fazla 100 kg beyan edebilirsiniz.)");
                return;
            }
        } catch (NumberFormatException ex) {
            uyariGoster("Lütfen geçerli bir beyan bagaj ağırlığı (kg) girin (örn: 0 veya 40).");
            return;
        }

        try {
            String pnr = biletDAO.benzersizPnrUret();

            Bilet bilet = new Bilet();
            bilet.setPnrKodu(pnr);
            bilet.setUcusId(seciliUcus.getId());
            bilet.setYolcuId(aktifYolcu.getId());
            bilet.setKoltukNo(koltukNo);
            bilet.setBiletDurumu("ONAYLI");
            bilet.setBeyanBagajKg(beyanKg);

            Bilet olusan = biletDAO.ekle(bilet);
            cmbYeniKoltuk.setSelectedItem("");
            tumVerileriYukle();
            new BiletOnayDialog(this, olusan, seciliUcus, aktifYolcu.getAdSoyad()).setVisible(true);
        } catch (SQLException ex) {
            hataGoster("Bilet oluşturulamadı:\n" + ex.getMessage());
        }
    }

    private void seciliUcusIndirimGoster() {
        int row = ucusTable.getSelectedRow();
        if (row < 0 || row >= aktifUcusListesi.size()) {
            lblIndirimOnizleme.setForeground(UiTema.TEXT_MUTED);
            lblIndirimOnizleme.setText("Fiyat ve indirim özeti için tablodan bir uçuş seçin.");
            return;
        }
        Ucus u = aktifUcusListesi.get(row);
        String raw = txtBeyanBagaj.getText().trim().replace(',', '.');
        if (raw.isEmpty()) {
            lblIndirimOnizleme.setForeground(new Color(150, 90, 0));
            lblIndirimOnizleme.setText("Lütfen bagaj beyan ağırlığını (0 – 100 kg) girin.");
            return;
        }
        BigDecimal beyanKg;
        try {
            beyanKg = new BigDecimal(raw);
        } catch (NumberFormatException ex) {
            lblIndirimOnizleme.setForeground(UiTema.DANGER);
            lblIndirimOnizleme.setText("Geçerli bir bagaj ağırlığı girin (örn: 0, 40, 55, 75).");
            return;
        }
        if (beyanKg.compareTo(BigDecimal.ZERO) < 0 || beyanKg.compareTo(ValidationUtil.MAX_BEYAN_BAGAJ_KG) > 0) {
            lblIndirimOnizleme.setForeground(UiTema.DANGER);
            lblIndirimOnizleme.setText("Bagaj beyanı 0 ile 100 kg arasında olmalıdır.");
            return;
        }
        try {
            BiletDAO.FiyatOnizleme f = biletDAO.fiyatOnizlemeGetir(u.getId(), beyanKg);
            if (f != null) {
                String indirimMetni = f.getIndirimOrani() > 0 ? ("%" + f.getIndirimOrani() + " İndirim") : "İndirim Yok";
                lblIndirimOnizleme.setText(String.format(
                        "%s (%s → %s)   •   Baz: %s   •   %s   •   Ek Bagaj: +%s   •   Ödenecek Toplam: %s",
                        u.getUcusKodu(), u.getKalkisIata(), u.getVarisIata(),
                        UiTema.paraFormatla(f.getBazFiyat()), indirimMetni,
                        UiTema.paraFormatla(f.getEkBagajUcreti()), UiTema.paraFormatla(f.getOdenenFiyat())
                ));
                lblIndirimOnizleme.setForeground(f.getIndirimOrani() > 0 ? UiTema.SUCCESS : UiTema.NAVY);
            }
        } catch (SQLException ex) {
            lblIndirimOnizleme.setForeground(UiTema.DANGER);
            lblIndirimOnizleme.setText(ex.getMessage());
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
        if ("TAMAMLANDI".equals(seciliBilet.getUcusDurumu()) || "IPTAL".equals(seciliBilet.getUcusDurumu())) {
            uyariGoster("Tamamlanmış veya iptal edilmiş bir uçuşun bileti iptal edilemez.");
            return;
        }
        if (seciliBilet.getKalkisZamani() != null
                && !seciliBilet.getKalkisZamani().after(new Timestamp(System.currentTimeMillis()))) {
            uyariGoster("Kalkış saati geçmiş bir uçuşun bileti iptal edilemez.");
            return;
        }

        int onay = JOptionPane.showConfirmDialog(this,
                seciliBilet.getPnrKodu() + " PNR kodlu biletinizi iptal etmek istediğinize emin misiniz?\n" +
                        "Bu bilete bağlı bagajlar da otomatik olarak iptal edilecektir.",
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
        if (seciliBilet.getBeyanBagajKg() != null && seciliBilet.getBeyanBagajKg().compareTo(BigDecimal.ZERO) == 0) {
            uyariGoster("Bu bilet bagajsız (0 kg) olarak alınmıştır; bagaj ekleyemezsiniz.");
            return;
        }
        String etiket = txtBagajEtiket.getText().trim().toUpperCase();
        if (etiket.isEmpty()) {
            etiket = rastgeleEtiketUret();
            txtBagajEtiket.setText(etiket);
        }
        if (!ValidationUtil.gecerliEtiketNo(etiket)) {
            uyariGoster("Bagaj etiket no 4–20 karakter olmalı; yalnızca harf, rakam ve tire içerebilir (örn: BGJ-2027-1234).");
            return;
        }
        BigDecimal agirlik = agirlikOku();
        if (agirlik == null) {
            return;
        }
        String tip = (String) cmbBagajTip.getSelectedItem();
        if ("KABIN".equals(tip) && agirlik.compareTo(ValidationUtil.MAX_KABIN_BAGAJ_KG) > 0) {
            uyariGoster("Kabin (el) bagajı en fazla 10 kg olabilir! Daha ağır bagajlar için KABIN_DISI seçiniz.");
            return;
        }

        Bagaj bg = new Bagaj();
        bg.setBiletId(seciliBilet.getId());
        bg.setBagajEtiketNo(etiket);
        bg.setAgirlikKg(agirlik);
        bg.setBagajTipi(tip);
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
                            "\n\nBagaj Hakkı Notu (%s): Toplam bagajınız şu an %s kg. " +
                                    "Uçağa biniş için en az %s kg daha eklemeniz gerekmektedir.",
                            UiTema.beyanBagajMetni(guncelBilet), UiTema.sayiFormatla(toplam), UiTema.sayiFormatla(min.subtract(toplam)));
                } else {
                    aralikNotu = String.format(
                            "\n\nBagaj Hakkı (%s) tamamlandı. (Toplam: %s kg)",
                            UiTema.beyanBagajMetni(guncelBilet), UiTema.sayiFormatla(toplam));
                }
            }
            JOptionPane.showMessageDialog(this,
                    "Bagajınız başarıyla eklendi.\n" + sonuc.getMesaj() + aralikNotu,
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
        if (!"TESLIM_ALINDI".equals(mevcut.getDurum())) {
            uyariGoster("Yalnızca henüz uçağa yüklenmemiş (TESLIM_ALINDI) bagajlarınızı güncelleyebilirsiniz. (Mevcut durum: " + mevcut.getDurum() + ")");
            return;
        }
        BigDecimal yeniAgirlik = agirlikOku();
        if (yeniAgirlik == null) {
            return;
        }

        String etiket = txtBagajEtiket.getText().trim().toUpperCase();
        if (!ValidationUtil.gecerliEtiketNo(etiket)) {
            uyariGoster("Geçerli bir bagaj etiket numarası girin (4–20 karakter, harf/rakam/tire).");
            return;
        }
        String tip = (String) cmbBagajTip.getSelectedItem();
        if ("KABIN".equals(tip) && yeniAgirlik.compareTo(ValidationUtil.MAX_KABIN_BAGAJ_KG) > 0) {
            uyariGoster("Kabin (el) bagajı en fazla 10 kg olabilir! Daha ağır bagajlar için KABIN_DISI seçiniz.");
            return;
        }

        Bagaj guncel = new Bagaj();
        guncel.setId(seciliBagajId);
        guncel.setBiletId(mevcut.getBiletId());
        guncel.setBagajEtiketNo(etiket);
        guncel.setAgirlikKg(yeniAgirlik);
        guncel.setBagajTipi(tip);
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
            JOptionPane.showMessageDialog(this, "Bagaj bilgileriniz güncellendi.", "Başarılı", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Bagaj güncellenemedi:\n" + ex.getMessage());
        }
    }

    private void bagajSil() {
        if (seciliBagajId == null) {
            uyariGoster("Lütfen silmek için tablodan bir bagaj seçin.");
            return;
        }
        int row = bagajTable.getSelectedRow();
        if (row >= 0 && row < bagajlarimListesi.size()) {
            Bagaj mevcut = bagajlarimListesi.get(row);
            if (!"TESLIM_ALINDI".equals(mevcut.getDurum())) {
                uyariGoster("Yalnızca henüz uçağa yüklenmemiş (TESLIM_ALINDI) bagajlarınızı silebilirsiniz. (Mevcut durum: " + mevcut.getDurum() + ")");
                return;
            }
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

    private String rastgeleEtiketUret() {
        try {
            return bagajDAO.benzersizEtiketUret();
        } catch (SQLException ex) {
            int sayi = 1000 + new Random().nextInt(9000);
            return "BGJ-" + Year.now().getValue() + "-" + sayi;
        }
    }

    private void uyariGoster(String mesaj) {
        JOptionPane.showMessageDialog(this, mesaj, "Uyarı", JOptionPane.WARNING_MESSAGE);
    }

    private void hataGoster(String mesaj) {
        JOptionPane.showMessageDialog(this, mesaj, "Hata", JOptionPane.ERROR_MESSAGE);
    }
}
