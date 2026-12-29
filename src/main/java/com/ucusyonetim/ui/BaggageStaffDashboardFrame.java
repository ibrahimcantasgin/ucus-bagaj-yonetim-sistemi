package com.ucusyonetim.ui;

import com.ucusyonetim.dao.BagajDAO;
import com.ucusyonetim.dao.BagajDAO.KapasiteKontrolSonucu;
import com.ucusyonetim.dao.BiletDAO;
import com.ucusyonetim.dao.UcusDAO;
import com.ucusyonetim.dao.UcusDAO.BagajTeslimSonucu;
import com.ucusyonetim.model.Bagaj;
import com.ucusyonetim.model.Bilet;
import com.ucusyonetim.model.Kullanici;
import com.ucusyonetim.model.Ucus;
import com.ucusyonetim.util.SessionContext;
import com.ucusyonetim.util.ValidationUtil;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.Year;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * BAGAJ_PERSONELI rolüne ait sade ve düzenli saha operasyon paneli.
 */
public class BaggageStaffDashboardFrame extends JFrame {

    private static final DateTimeFormatter ZAMAN_FORMATI = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final BagajDAO bagajDAO = new BagajDAO();
    private final BiletDAO biletDAO = new BiletDAO();
    private final UcusDAO ucusDAO = new UcusDAO();

    // 1. Sekme: Bagaj Operasyonu
    private javax.swing.table.DefaultTableModel bagajTableModel;
    private JTable bagajTable;
    private List<Bagaj> bagajListesi = new ArrayList<>();
    private final JComboBox<Bilet> cmbBilet = new JComboBox<>();
    private final JTextField txtEtiketNo = new JTextField(13);
    private final JTextField txtAgirlik = new JTextField(8);
    private final JComboBox<String> cmbTip = new JComboBox<>(new String[]{"KABIN_DISI", "KABIN", "OZEL_KARGO"});
    private final JComboBox<String> cmbDurum = new JComboBox<>(new String[]{"TESLIM_ALINDI", "YUKLENDI", "TESLIM_EDILDI", "IPTAL"});
    private final JTextField txtBagajArama = new JTextField(16);
    private final JComboBox<String> cmbDurumFiltre = new JComboBox<>(new String[]{
            "Tümü", "TESLIM_ALINDI", "YUKLENDI", "TESLIM_EDILDI", "IPTAL"
    });
    private Integer seciliBagajId = null;
    private Integer seciliBagajBiletId = null;

    // 2. Sekme: Bagaj Takip
    private final JTextField txtTakipArama = new JTextField(24);
    private javax.swing.table.DefaultTableModel takipBiletModel;
    private javax.swing.table.DefaultTableModel takipBagajModel;
    private final JLabel lblTakipOzet = new JLabel("PNR, bagaj etiket no, uçuş kodu veya yolcu adı ile arama yapabilirsiniz.");

    // 3. Sekme: Uçuş Kargo Durumu & Toplu Bagaj Teslimi
    private javax.swing.table.DefaultTableModel ucusKargoModel;
    private JTable ucusKargoTable;
    private List<Ucus> tumUcuslarKargo = new ArrayList<>();
    private List<Ucus> gosterilenUcuslarKargo = new ArrayList<>();
    private final JComboBox<String> cmbUcusDurumFiltre = new JComboBox<>(new String[]{
            "Tümü", "Tamamlanan", "Aktif / Planlı"
    });
    private final JTextField txtSpAgirlik = new JTextField(8);
    private final JLabel lblSpSonuc = new JLabel("Kapasite kontrolü veya inmiş uçuş bagajlarını toplu teslim etmek için bir uçuş seçin.");

    public BaggageStaffDashboardFrame(Kullanici kullanici) {
        setTitle("Uçuş Operasyon ve Bagaj Yönetimi — Bagaj Personeli Paneli");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 720);
        setMinimumSize(new Dimension(1020, 620));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiTema.CANVAS_BG);

        JPanel topBar = UiTema.ustBaslikOlustur(
                "Bagaj Operasyon Paneli",
                "Bagaj Personeli",
                kullanici.getAdSoyad(),
                UiTema.TEAL,
                () -> {
                    SessionContext.temizle();
                    new LoginFrame().setVisible(true);
                    dispose();
                }
        );
        root.add(topBar, BorderLayout.NORTH);

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setBorder(new EmptyBorder(6, 10, 10, 10));
        tabbedPane.addTab("Bagaj Operasyonu", bagajOperasyonSekmesiOlustur());
        tabbedPane.addTab("Bagaj Takip", bagajTakipSekmesiOlustur());
        tabbedPane.addTab("Uçuş Kargo Durumu", ucusKargoSekmesiOlustur());

        tabbedPane.addChangeListener(e -> tumVerileriYukle());

        root.add(tabbedPane, BorderLayout.CENTER);
        setContentPane(root);

        tumVerileriYukle();
    }

    private JPanel bagajOperasyonSekmesiOlustur() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(UiTema.CANVAS_BG);
        panel.setBorder(new EmptyBorder(10, 6, 4, 6));

        // Temiz 2 satırlı giriş formu
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Satır 0: Bilet ve Ağırlık
        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        formPanel.add(new JLabel("Bilet:"), gbc);
        gbc.gridx = 1; gbc.gridwidth = 3; gbc.weightx = 0.72;
        formPanel.add(cmbBilet, gbc);

        gbc.gridwidth = 1;
        gbc.gridx = 4; gbc.weightx = 0;
        formPanel.add(new JLabel("Ağırlık (kg):"), gbc);
        gbc.gridx = 5; gbc.weightx = 0.22;
        UiTema.yerTutucu(txtAgirlik, "Örn: 20");
        formPanel.add(txtAgirlik, gbc);

        // Satır 1: Etiket No, Bagaj Tipi, Durum
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        formPanel.add(new JLabel("Etiket No:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.34;
        JPanel etiketPanel = new JPanel(new BorderLayout(4, 0));
        etiketPanel.setOpaque(false);
        UiTema.yerTutucu(txtEtiketNo, "BGJ-2027-...");
        etiketPanel.add(txtEtiketNo, BorderLayout.CENTER);
        JButton btnEtiketUret = new JButton("Üret");
        etiketPanel.add(btnEtiketUret, BorderLayout.EAST);
        formPanel.add(etiketPanel, gbc);

        gbc.gridx = 2; gbc.weightx = 0;
        formPanel.add(new JLabel("Bagaj Tipi:"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.26;
        formPanel.add(cmbTip, gbc);

        gbc.gridx = 4; gbc.weightx = 0;
        formPanel.add(new JLabel("Durum:"), gbc);
        gbc.gridx = 5; gbc.weightx = 0.22;
        formPanel.add(cmbDurum, gbc);

        // Tek satır temiz aksiyon + filtre çubuğu (parantez karmaşası yok!)
        JPanel solButonlar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        solButonlar.setOpaque(false);
        JButton btnEkle = new JButton("Bagaj Ekle");
        UiTema.birincilButon(btnEkle);
        JButton btnGuncelle = new JButton("Güncelle");
        JButton btnTemizle = new JButton("Temizle");

        JSeparator sep = new JSeparator(SwingConstants.VERTICAL);
        sep.setPreferredSize(new Dimension(2, 22));

        JButton btnYukle = new JButton("Uçağa Yükle");
        UiTema.basariButon(btnYukle);
        btnYukle.setToolTipText("Seçili bagajı YUKLENDI durumuna geçirir");
        JButton btnTeslimEt = new JButton("Teslim Et");
        btnTeslimEt.setToolTipText("Seçili bagajı TESLIM_EDILDI durumuna geçirir");
        JButton btnIptal = new JButton("İptal Et");
        UiTema.tehlikeButon(btnIptal);

        solButonlar.add(btnEkle);
        solButonlar.add(btnGuncelle);
        solButonlar.add(btnTemizle);
        solButonlar.add(sep);
        solButonlar.add(btnYukle);
        solButonlar.add(btnTeslimEt);
        solButonlar.add(btnIptal);

        JPanel sagArama = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 2));
        sagArama.setOpaque(false);
        sagArama.add(new JLabel("Durum:"));
        sagArama.add(cmbDurumFiltre);
        UiTema.yerTutucu(txtBagajArama, "Etiket, PNR, uçuş veya yolcu...");
        sagArama.add(txtBagajArama);
        JButton btnAra = new JButton("Ara");
        JButton btnYenile = new JButton("Yenile");
        sagArama.add(btnAra);
        sagArama.add(btnYenile);

        JPanel toolbar = new JPanel(new BorderLayout(8, 0));
        toolbar.setOpaque(false);
        toolbar.add(solButonlar, BorderLayout.WEST);
        toolbar.add(sagArama, BorderLayout.EAST);

        JPanel ustPanel = new JPanel(new BorderLayout(0, 8));
        ustPanel.setOpaque(false);
        ustPanel.add(UiTema.kartPanel("Bagaj Kayıt ve Tartım", formPanel), BorderLayout.CENTER);
        ustPanel.add(toolbar, BorderLayout.SOUTH);
        panel.add(ustPanel, BorderLayout.NORTH);

        bagajTableModel = new javax.swing.table.DefaultTableModel(new String[]{
                "ID", "Etiket No", "PNR", "Uçuş", "Yolcu", "Koltuk",
                "Ağırlık (kg)", "Bagaj Tipi", "Durum"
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
        panel.setBackground(UiTema.CANVAS_BG);
        panel.setBorder(new EmptyBorder(10, 6, 4, 6));

        JPanel ustIcerik = new JPanel(new BorderLayout(6, 6));
        ustIcerik.setOpaque(false);

        JPanel aramaSatir = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        aramaSatir.setOpaque(false);
        UiTema.yerTutucu(txtTakipArama, "PNR, bagaj etiket no, uçuş kodu veya yolcu adı...");
        aramaSatir.add(txtTakipArama);
        JButton btnSorgula = new JButton("Sorgula");
        UiTema.birincilButon(btnSorgula);
        JButton btnTemizle = new JButton("Tümü");
        aramaSatir.add(btnSorgula);
        aramaSatir.add(btnTemizle);

        lblTakipOzet.setFont(lblTakipOzet.getFont().deriveFont(Font.PLAIN, 12f));
        lblTakipOzet.setForeground(UiTema.TEXT_MUTED);
        lblTakipOzet.setBorder(new EmptyBorder(0, 8, 0, 8));

        ustIcerik.add(aramaSatir, BorderLayout.NORTH);
        ustIcerik.add(lblTakipOzet, BorderLayout.SOUTH);
        panel.add(UiTema.kartPanel("Anlık Bagaj ve Bilet Sorgulama", ustIcerik), BorderLayout.NORTH);

        takipBiletModel = new javax.swing.table.DefaultTableModel(new String[]{
                "PNR", "Uçuş", "Güzergah", "Kalkış", "Varış",
                "Uçuş Durumu", "Yolcu", "Koltuk", "Bagaj Hakkı", "Mevcut Bagaj", "Bilet Durumu"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable tblTakipBilet = new JTable(takipBiletModel);
        UiTema.tabloStil(tblTakipBilet);
        JPanel biletKart = UiTema.kartPanel("Eşleşen Biletler", new JScrollPane(tblTakipBilet));

        takipBagajModel = new javax.swing.table.DefaultTableModel(new String[]{
                "Etiket No", "PNR", "Uçuş", "Yolcu", "Koltuk", "Ağırlık (kg)", "Bagaj Tipi", "Durum"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable tblTakipBagaj = new JTable(takipBagajModel);
        UiTema.tabloStil(tblTakipBagaj);
        JPanel bagajKart = UiTema.kartPanel("Eşleşen Bagajlar", new JScrollPane(tblTakipBagaj));

        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, biletKart, bagajKart);
        splitPane.setResizeWeight(0.5);
        splitPane.setBorder(null);
        splitPane.setDividerSize(8);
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
        panel.setBackground(UiTema.CANVAS_BG);
        panel.setBorder(new EmptyBorder(10, 6, 4, 6));

        JPanel spIcerik = new JPanel(new BorderLayout(8, 8));
        spIcerik.setOpaque(false);

        JPanel kontrolSatir = new JPanel(new BorderLayout(8, 0));
        kontrolSatir.setOpaque(false);

        JPanel solKontrol = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        solKontrol.setOpaque(false);
        solKontrol.add(new JLabel("Eklenecek Ağırlık (kg):"));
        txtSpAgirlik.setText("30");
        solKontrol.add(txtSpAgirlik);
        JButton btnSpKontrol = new JButton("Kapasiteyi Kontrol Et");
        UiTema.birincilButon(btnSpKontrol);
        btnSpKontrol.setToolTipText("PostgreSQL sp_agirlik_kapasite_kontrol saklı yordamını çağırır");

        JSeparator sep = new JSeparator(SwingConstants.VERTICAL);
        sep.setPreferredSize(new Dimension(2, 22));

        JButton btnTopluTeslim = new JButton("Uçuş Bagajlarını Teslim Et");
        UiTema.basariButon(btnTopluTeslim);
        btnTopluTeslim.setToolTipText("İnmiş (TAMAMLANDI) uçuşun teslim bekleyen tüm bagajlarını toplu teslim eder (sp_ucus_bagajlarini_teslim_et)");

        solKontrol.add(btnSpKontrol);
        solKontrol.add(sep);
        solKontrol.add(btnTopluTeslim);

        JPanel sagKontrol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 2));
        sagKontrol.setOpaque(false);
        sagKontrol.add(new JLabel("Uçuş Durumu:"));
        sagKontrol.add(cmbUcusDurumFiltre);
        JButton btnYenile = new JButton("Yenile");
        sagKontrol.add(btnYenile);

        kontrolSatir.add(solKontrol, BorderLayout.WEST);
        kontrolSatir.add(sagKontrol, BorderLayout.EAST);

        JPanel sonucKutusu = new JPanel(new BorderLayout());
        sonucKutusu.setBackground(new Color(242, 248, 245));
        sonucKutusu.setBorder(new CompoundBorder(
                new LineBorder(new Color(195, 222, 206), 1, true),
                new EmptyBorder(6, 10, 6, 10)
        ));
        lblSpSonuc.setFont(lblSpSonuc.getFont().deriveFont(Font.BOLD, 12.5f));
        lblSpSonuc.setForeground(UiTema.SUCCESS);
        sonucKutusu.add(lblSpSonuc, BorderLayout.CENTER);

        spIcerik.add(kontrolSatir, BorderLayout.NORTH);
        spIcerik.add(sonucKutusu, BorderLayout.SOUTH);
        panel.add(UiTema.kartPanel("Kargo Kapasite Kontrolü & Toplu Bagaj Teslimi", spIcerik), BorderLayout.NORTH);

        ucusKargoModel = new javax.swing.table.DefaultTableModel(new String[]{
                "ID", "Uçuş", "Uçak", "Güzergah", "Kalkış", "Varış",
                "Yolcu", "Kargo (kg)", "Kalan Kargo", "Teslim Bekleyen", "Durum"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        ucusKargoTable = new JTable(ucusKargoModel);
        ucusKargoTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        UiTema.tabloStil(ucusKargoTable);
        panel.add(new JScrollPane(ucusKargoTable), BorderLayout.CENTER);

        btnSpKontrol.addActionListener(e -> spKapasiteKontrolCalistir());
        txtSpAgirlik.addActionListener(e -> spKapasiteKontrolCalistir());
        btnTopluTeslim.addActionListener(e -> ucusBagajlariniTopluTeslimEt());
        cmbUcusDurumFiltre.addActionListener(e -> ucusKargoTablosunuFiltrele());
        btnYenile.addActionListener(e -> tumVerileriYukle());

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
            seciliBagajId = null;
            seciliBagajBiletId = null;
        } catch (SQLException ex) {
            hataGoster("Bagaj listesi yüklenemedi:\n" + ex.getMessage());
        }
    }

    private void bagajTakipSorgula() {
        String sorgu = txtTakipArama.getText().trim();
        try {
            List<Bagaj> bagajlar = bagajDAO.ara(sorgu);
            List<Bilet> biletler = biletDAO.ara(sorgu);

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
                        UiTema.beyanBagajMetni(b), UiTema.sayiFormatla(b.getMevcutBagajToplamKg()) + " kg", b.getBiletDurumu()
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
                    "%d bilet ve %d bagaj listelendi%s.",
                    biletler.size(), bagajlar.size(),
                    sorgu.isEmpty() ? "" : ("  •  Aranan: \"" + sorgu + "\"")
            ));
        } catch (SQLException ex) {
            hataGoster("Takip sorgusu başarısız:\n" + ex.getMessage());
        }
    }

    private void ucusKargoYukle() {
        try {
            tumUcuslarKargo = ucusDAO.iptalOlmayanlariGetir();
            ucusKargoTablosunuFiltrele();
        } catch (SQLException ex) {
            hataGoster("Uçuş kargo durumu yüklenemedi:\n" + ex.getMessage());
        }
    }

    private void ucusKargoTablosunuFiltrele() {
        String filtre = (String) cmbUcusDurumFiltre.getSelectedItem();
        if (filtre == null) {
            filtre = "Tümü";
        }
        gosterilenUcuslarKargo = new ArrayList<>();
        ucusKargoModel.setRowCount(0);

        for (Ucus u : tumUcuslarKargo) {
            boolean tamamlandi = "TAMAMLANDI".equals(u.getDurum());
            boolean goster = switch (filtre) {
                case "Tamamlanan" -> tamamlandi;
                case "Aktif / Planlı" -> !tamamlandi;
                default -> true;
            };
            if (!goster) {
                continue;
            }
            gosterilenUcuslarKargo.add(u);
            BigDecimal kalan = u.getMaxKargoKapasitesiKg().subtract(u.getMevcutKargoYukuKg());
            if (kalan.compareTo(BigDecimal.ZERO) < 0) {
                kalan = BigDecimal.ZERO;
            }
            int bekleyen = u.getTeslimBekleyenBagajSayisi();
            String bekleyenStr = bekleyen > 0
                    ? (bekleyen + " bagaj")
                    : (tamamlandi ? "Teslim Edildi" : "0");

            ucusKargoModel.addRow(new Object[]{
                    u.getId(), u.getUcusKodu(),
                    u.getUcakKuyrukNo() + " (" + u.getUcakModel() + ")",
                    u.getKalkisIata() + " → " + u.getVarisIata(),
                    u.getKalkisZamani().toLocalDateTime().format(ZAMAN_FORMATI),
                    u.getVarisZamani().toLocalDateTime().format(ZAMAN_FORMATI),
                    u.getMevcutYolcuSayisi() + " / " + u.getKoltukKapasitesi(),
                    UiTema.sayiFormatla(u.getMevcutKargoYukuKg()) + " / " + UiTema.sayiFormatla(u.getMaxKargoKapasitesiKg()),
                    UiTema.sayiFormatla(kalan) + " kg",
                    bekleyenStr,
                    u.getDurum()
            });
        }
    }

    private void seciliBagajiFormaDoldur() {
        int row = bagajTable.getSelectedRow();
        if (row >= 0 && row < bagajListesi.size()) {
            Bagaj bg = bagajListesi.get(row);
            seciliBagajId = bg.getId();
            seciliBagajBiletId = bg.getBiletId();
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
                    "Bagaj başarıyla eklendi.\nKalan Kapasite: " + UiTema.sayiFormatla(sonuc.getKalanKapasite()) + " kg",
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
                    "Bagaj güncellendi.\nKalan Kapasite: " + UiTema.sayiFormatla(sonuc.getKalanKapasite()) + " kg",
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
        if (row < 0 || row >= gosterilenUcuslarKargo.size()) {
            uyariGoster("Lütfen kapasite kontrolü için tablodan bir uçuş seçin.");
            return;
        }
        BigDecimal agirlik;
        try {
            agirlik = new BigDecimal(txtSpAgirlik.getText().trim().replace(',', '.'));
        } catch (NumberFormatException ex) {
            uyariGoster("Lütfen geçerli bir ağırlık girin (örn: 30).");
            return;
        }
        Ucus u = gosterilenUcuslarKargo.get(row);
        try {
            KapasiteKontrolSonucu s = bagajDAO.kapasiteKontrolEt(u.getId(), agirlik);
            lblSpSonuc.setForeground(s.isOnay() ? UiTema.SUCCESS : UiTema.DANGER);
            lblSpSonuc.setText(String.format(
                    "%s (%s → %s) +%s kg  •  %s  •  Kalan Kapasite: %s kg  •  %s",
                    u.getUcusKodu(), u.getKalkisIata(), u.getVarisIata(), UiTema.sayiFormatla(agirlik),
                    s.isOnay() ? "Uygun" : "Kapasite Yetersiz", UiTema.sayiFormatla(s.getKalanKapasite()), s.getMesaj()
            ));
        } catch (SQLException ex) {
            hataGoster("Kapasite kontrolü başarısız:\n" + ex.getMessage());
        }
    }

    private void ucusBagajlariniTopluTeslimEt() {
        int row = ucusKargoTable.getSelectedRow();
        if (row < 0 || row >= gosterilenUcuslarKargo.size()) {
            uyariGoster("Lütfen bagajlarını teslim etmek için tablodan inmiş (TAMAMLANDI) bir uçuş seçin.");
            return;
        }
        Ucus u = gosterilenUcuslarKargo.get(row);
        if (!"TAMAMLANDI".equals(u.getDurum())) {
            uyariGoster("Toplu bagaj teslimi yalnızca inmiş (TAMAMLANDI) uçuşlar için yapılabilir.\n" +
                    "Seçili uçuş (" + u.getUcusKodu() + ") şu an " + u.getDurum() + " durumundadır.");
            return;
        }
        int onay = JOptionPane.showConfirmDialog(this,
                u.getUcusKodu() + " (" + u.getKalkisIata() + " → " + u.getVarisIata() + ") uçuşuna ait teslim bekleyen " +
                        "tüm bagajları TESLIM_EDILDI olarak işaretlemek istiyor musunuz?",
                "Toplu Bagaj Teslim Onayı", JOptionPane.YES_NO_OPTION);
        if (onay != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            BagajTeslimSonucu s = ucusDAO.ucusBagajlariniTeslimEt(u.getId());
            lblSpSonuc.setForeground(s.isBasarili() ? UiTema.SUCCESS : UiTema.DANGER);
            lblSpSonuc.setText(s.getMesaj());
            if (!s.isBasarili()) {
                uyariGoster(s.getMesaj());
                return;
            }
            tumVerileriYukle();
            JOptionPane.showMessageDialog(this,
                    s.getMesaj() + "\n\n" +
                            "Onaylı Yolcu Sayısı: " + s.getYolcuSayisi() + "\n" +
                            "Teslim Edilen Bagaj: " + s.getTeslimEdilenBagaj() + "\n" +
                            "Toplam Kargo Yükü: " + UiTema.sayiFormatla(s.getToplamKargoKg()) + " kg",
                    "Bagajlar Teslim Edildi", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Toplu bagaj teslimi başarısız:\n" + ex.getMessage());
        }
    }

    private Bagaj formdanOku(boolean guncelleme) {
        Bilet seciliBilet = (Bilet) cmbBilet.getSelectedItem();
        Integer biletId = (seciliBilet != null) ? seciliBilet.getId() : (guncelleme ? seciliBagajBiletId : null);
        String etiket = txtEtiketNo.getText().trim().toUpperCase();
        String agirlikStr = txtAgirlik.getText().trim().replace(',', '.');
        String tip = (String) cmbTip.getSelectedItem();
        String durum = (String) cmbDurum.getSelectedItem();

        if (biletId == null || etiket.isEmpty() || agirlikStr.isEmpty()) {
            uyariGoster("Bilet, etiket numarası ve ağırlık alanları zorunludur.");
            return null;
        }
        if (!ValidationUtil.gecerliEtiketNo(etiket)) {
            uyariGoster("Bagaj etiket no 4–20 karakter olmalı; yalnızca harf, rakam ve tire içerebilir (örn: BGJ-2027-1234).");
            return null;
        }
        if (!guncelleme && ("TESLIM_EDILDI".equals(durum) || "IPTAL".equals(durum))) {
            uyariGoster("Yeni bagaj kaydı yalnızca TESLIM_ALINDI veya YUKLENDI durumunda eklenebilir.");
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
        if ("KABIN".equals(tip) && agirlik.compareTo(ValidationUtil.MAX_KABIN_BAGAJ_KG) > 0) {
            uyariGoster("Kabin (el) bagajı en fazla 10 kg olabilir! Daha ağır bagajlar için KABIN_DISI seçiniz.");
            return null;
        }

        Bagaj bg = new Bagaj();
        if (guncelleme) {
            bg.setId(seciliBagajId);
        }
        bg.setBiletId(biletId);
        bg.setBagajEtiketNo(etiket);
        bg.setAgirlikKg(agirlik);
        bg.setBagajTipi(tip);
        bg.setDurum(durum);
        return bg;
    }

    private String rastgeleEtiketUret() {
        try {
            return bagajDAO.benzersizEtiketUret();
        } catch (SQLException ex) {
            int sayi = 1000 + new Random().nextInt(9000);
            return "BGJ-" + Year.now().getValue() + "-" + sayi;
        }
    }

    private void formuTemizle() {
        seciliBagajId = null;
        seciliBagajBiletId = null;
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
