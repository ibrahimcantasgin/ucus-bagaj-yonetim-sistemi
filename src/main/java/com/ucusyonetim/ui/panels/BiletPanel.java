package com.ucusyonetim.ui.panels;

import com.ucusyonetim.dao.BiletDAO;
import com.ucusyonetim.dao.UcusDAO;
import com.ucusyonetim.dao.YolcuDAO;
import com.ucusyonetim.model.Bilet;
import com.ucusyonetim.model.Ucus;
import com.ucusyonetim.model.Yolcu;
import com.ucusyonetim.ui.BiletOnayDialog;
import com.ucusyonetim.ui.UiTema;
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
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

public class BiletPanel extends JPanel {

    private static final DateTimeFormatter ZAMAN_FORMATI = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final BiletDAO biletDAO = new BiletDAO();
    private final UcusDAO ucusDAO = new UcusDAO();
    private final YolcuDAO yolcuDAO = new YolcuDAO();
    private final Runnable onTicketChanged;

    private final DefaultTableModel tableModel;
    private final JTable table;

    private final JTextField txtPnr = new JTextField(12);
    private final JComboBox<Ucus> cmbUcus = new JComboBox<>();
    private final JComboBox<Yolcu> cmbYolcu = new JComboBox<>();
    private final JComboBox<String> cmbKoltukNo = new JComboBox<>();
    private final JTextField txtBeyanBagaj = new JTextField(8);
    private final JComboBox<String> cmbDurum = new JComboBox<>(new String[]{"ONAYLI", "IPTAL"});
    private final JTextField txtArama = new JTextField(16);
    private final Timer fiyatOnizlemeTimer = new Timer(300, e -> fiyatOnizlemeGuncelle());
    private boolean ucusComboGuncelleniyor = false;
    private String seciliDuzenlenenKoltuk = null;

    // Anlık Fiyat Özeti Kartı Bileşenleri
    private final JPanel fiyatOzetKarti = new JPanel(new BorderLayout(10, 4));
    private final JLabel lblBazFiyatDeger = new JLabel("-");
    private final JLabel lblIndirimDeger = new JLabel("-");
    private final JLabel lblEkBagajDeger = new JLabel("-");
    private final JLabel lblToplamDeger = new JLabel("-");
    private final JLabel lblFiyatNot = new JLabel("Fiyat özeti için uçuş ve bagaj ağırlığı seçiniz.");

    private List<Bilet> biletListesi = new ArrayList<>();
    private Integer seciliId = null;

    public BiletPanel() {
        this(null);
    }

    public BiletPanel(Runnable onTicketChanged) {
        this.onTicketChanged = onTicketChanged;
        setLayout(new BorderLayout(10, 10));
        setBackground(UiTema.CANVAS_BG);
        setBorder(new EmptyBorder(10, 6, 4, 6));

        // 1) Sol: Bilet Form Paneli
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Satır 0: Uçuş ve Yolcu
        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        formPanel.add(new JLabel("Uçuş:"), gbc);
        gbc.gridx = 1; gbc.gridwidth = 3; gbc.weightx = 0.55;
        formPanel.add(cmbUcus, gbc);

        gbc.gridx = 4; gbc.gridwidth = 1; gbc.weightx = 0;
        formPanel.add(new JLabel("Yolcu:"), gbc);
        gbc.gridx = 5; gbc.gridwidth = 3; gbc.weightx = 0.45;
        formPanel.add(cmbYolcu, gbc);

        // Satır 1: PNR, Koltuk, Bagaj Beyanı, Durum
        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        formPanel.add(new JLabel("PNR Kodu:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.25;
        JPanel pnrPanel = new JPanel(new BorderLayout(4, 0));
        pnrPanel.setOpaque(false);
        UiTema.yerTutucu(txtPnr, "PNR...");
        pnrPanel.add(txtPnr, BorderLayout.CENTER);
        JButton btnPnrUret = new JButton("Üret");
        btnPnrUret.setToolTipText("Rastgele PNR kodu üret");
        pnrPanel.add(btnPnrUret, BorderLayout.EAST);
        formPanel.add(pnrPanel, gbc);

        gbc.gridx = 2; gbc.weightx = 0;
        formPanel.add(new JLabel("Koltuk:"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.14;
        cmbKoltukNo.setEditable(true);
        cmbKoltukNo.setToolTipText("Boş koltuk seçin veya yazın (örn: 12A; geçerli sıra + A-F)");
        if (cmbKoltukNo.getEditor().getEditorComponent() instanceof JTextField tfKoltuk) {
            UiTema.yerTutucu(tfKoltuk, "12A");
        }
        formPanel.add(cmbKoltukNo, gbc);

        gbc.gridx = 4; gbc.weightx = 0;
        formPanel.add(new JLabel("Bagaj Beyanı (kg):"), gbc);
        gbc.gridx = 5; gbc.weightx = 0.14;
        txtBeyanBagaj.setText("40");
        txtBeyanBagaj.setToolTipText("0 kg (bagajsız) – 100 kg. <=40 kg ücretsiz; 40-60: +2.000 TL, 60-80: +4.000 TL, 80-100: +6.000 TL");
        formPanel.add(txtBeyanBagaj, gbc);

        gbc.gridx = 6; gbc.weightx = 0;
        formPanel.add(new JLabel("Durum:"), gbc);
        gbc.gridx = 7; gbc.weightx = 0.16;
        formPanel.add(cmbDurum, gbc);

        // 2) Sağ: Temiz Anlık Fiyat Özeti Kartı
        fiyatOzetKartiniOlustur();

        JPanel formVeFiyat = new JPanel(new BorderLayout(10, 0));
        formVeFiyat.setOpaque(false);
        formVeFiyat.add(UiTema.kartPanel("Bilet Bilgileri", formPanel), BorderLayout.CENTER);
        formVeFiyat.add(fiyatOzetKarti, BorderLayout.EAST);

        // 3) Buton ve Arama Çubuğu
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        buttonPanel.setOpaque(false);
        JButton btnEkle = new JButton("Ekle");
        UiTema.birincilButon(btnEkle);
        JButton btnGuncelle = new JButton("Güncelle");
        JButton btnSil = new JButton("Sil");
        UiTema.tehlikeButon(btnSil);
        JButton btnTemizle = new JButton("Temizle");
        JButton btnYenile = new JButton("Yenile");

        buttonPanel.add(btnEkle);
        buttonPanel.add(btnGuncelle);
        buttonPanel.add(btnSil);
        buttonPanel.add(btnTemizle);
        buttonPanel.add(btnYenile);

        JPanel aramaPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 2));
        aramaPanel.setOpaque(false);
        UiTema.yerTutucu(txtArama, "PNR, uçuş, yolcu veya TC ara...");
        aramaPanel.add(txtArama);
        JButton btnAra = new JButton("Ara");
        JButton btnTumu = new JButton("Tümü");
        aramaPanel.add(btnAra);
        aramaPanel.add(btnTumu);

        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setOpaque(false);
        toolbar.add(buttonPanel, BorderLayout.WEST);
        toolbar.add(aramaPanel, BorderLayout.EAST);

        JPanel ustPanel = new JPanel(new BorderLayout(0, 8));
        ustPanel.setOpaque(false);
        ustPanel.add(formVeFiyat, BorderLayout.CENTER);
        ustPanel.add(toolbar, BorderLayout.SOUTH);
        add(ustPanel, BorderLayout.NORTH);

        // 4) Tablo
        tableModel = new DefaultTableModel(
                new String[]{"ID", "PNR", "Uçuş", "Güzergah", "Kalkış", "Varış", "Uçuş Durumu", "Yolcu", "Koltuk",
                        "Bagaj Hakkı", "Mevcut Bagaj", "Baz Fiyat", "İndirim", "Ek Bagaj", "Toplam", "İndirim Nedeni", "Bilet Durumu"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        UiTema.tabloStil(table);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] genislikler = {42, 85, 72, 92, 120, 120, 92, 130, 56, 115, 88, 82, 58, 82, 88, 250, 90};
        for (int i = 0; i < genislikler.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(genislikler[i]);
        }
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                seciliSatiriFormaDoldur();
            }
        });

        add(new JScrollPane(table), BorderLayout.CENTER);

        btnPnrUret.addActionListener(e -> txtPnr.setText(rastgelePnrUret()));
        fiyatOnizlemeTimer.setRepeats(false);
        cmbUcus.addActionListener(e -> {
            if (!ucusComboGuncelleniyor) {
                koltukSecenekleriniGuncelle(seciliDuzenlenenKoltuk);
                fiyatOnizlemeGuncelle();
            }
        });
        txtBeyanBagaj.addActionListener(e -> fiyatOnizlemeGuncelle());
        txtBeyanBagaj.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { fiyatOnizlemeTimer.restart(); }
            @Override public void removeUpdate(DocumentEvent e) { fiyatOnizlemeTimer.restart(); }
            @Override public void changedUpdate(DocumentEvent e) { fiyatOnizlemeTimer.restart(); }
        });
        btnEkle.addActionListener(e -> ekle());
        btnGuncelle.addActionListener(e -> guncelle());
        btnSil.addActionListener(e -> sil());
        btnTemizle.addActionListener(e -> formuTemizle());
        btnYenile.addActionListener(e -> verileriYukle());
        btnAra.addActionListener(e -> verileriYukle());
        txtArama.addActionListener(e -> verileriYukle());
        btnTumu.addActionListener(e -> { txtArama.setText(""); verileriYukle(); });

        verileriYukle();
    }

    private void fiyatOzetKartiniOlustur() {
        fiyatOzetKarti.setPreferredSize(new Dimension(335, 108));
        fiyatOzetKarti.setBackground(new Color(242, 248, 245));
        fiyatOzetKarti.setBorder(new CompoundBorder(
                new LineBorder(new Color(185, 218, 200), 1, true),
                new EmptyBorder(8, 12, 8, 12)
        ));
        fiyatOzetKarti.setToolTipText("PostgreSQL fn_bilet_fiyat_hesapla fonksiyonu ile anlık hesaplanır");

        JLabel lblKartBaslik = new JLabel("Anlık Fiyat Özeti");
        lblKartBaslik.setFont(lblKartBaslik.getFont().deriveFont(Font.BOLD, 12f));
        lblKartBaslik.setForeground(new Color(30, 64, 55));

        JPanel degerIzgara = new JPanel(new GridLayout(2, 2, 12, 4));
        degerIzgara.setOpaque(false);

        lblBazFiyatDeger.setFont(lblBazFiyatDeger.getFont().deriveFont(Font.PLAIN, 12f));
        lblIndirimDeger.setFont(lblIndirimDeger.getFont().deriveFont(Font.BOLD, 12f));
        lblEkBagajDeger.setFont(lblEkBagajDeger.getFont().deriveFont(Font.PLAIN, 12f));
        lblToplamDeger.setFont(lblToplamDeger.getFont().deriveFont(Font.BOLD, 13.5f));
        lblToplamDeger.setForeground(new Color(0, 115, 55));

        degerIzgara.add(etiketliSatir("Baz Fiyat:", lblBazFiyatDeger));
        degerIzgara.add(etiketliSatir("İndirim:", lblIndirimDeger));
        degerIzgara.add(etiketliSatir("Ek Bagaj:", lblEkBagajDeger));
        degerIzgara.add(etiketliSatir("Toplam:", lblToplamDeger));

        lblFiyatNot.setFont(lblFiyatNot.getFont().deriveFont(Font.PLAIN, 11f));
        lblFiyatNot.setForeground(new Color(75, 95, 90));

        fiyatOzetKarti.add(lblKartBaslik, BorderLayout.NORTH);
        fiyatOzetKarti.add(degerIzgara, BorderLayout.CENTER);
        fiyatOzetKarti.add(lblFiyatNot, BorderLayout.SOUTH);
    }

    private JPanel etiketliSatir(String baslik, JLabel degerLabel) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        p.setOpaque(false);
        JLabel l = new JLabel(baslik);
        l.setFont(l.getFont().deriveFont(Font.PLAIN, 11.5f));
        l.setForeground(new Color(90, 105, 100));
        p.add(l);
        p.add(degerLabel);
        return p;
    }

    public void verileriYukle() {
        try {
            ucusComboGuncelleniyor = true;
            try {
                List<Ucus> ucuslar = ucusDAO.tumunuGetir();
                cmbUcus.removeAllItems();
                for (Ucus u : ucuslar) {
                    cmbUcus.addItem(u);
                }

                List<Yolcu> yolcular = yolcuDAO.tumunuGetir();
                cmbYolcu.removeAllItems();
                for (Yolcu y : yolcular) {
                    cmbYolcu.addItem(y);
                }
            } finally {
                ucusComboGuncelleniyor = false;
            }

            biletListesi = biletDAO.ara(txtArama.getText());
            tableModel.setRowCount(0);
            for (Bilet b : biletListesi) {
                String kalkisStr = (b.getKalkisZamani() != null)
                        ? b.getKalkisZamani().toLocalDateTime().format(ZAMAN_FORMATI) : "-";
                String varisStr = (b.getVarisZamani() != null)
                        ? b.getVarisZamani().toLocalDateTime().format(ZAMAN_FORMATI) : "-";
                tableModel.addRow(new Object[]{
                        b.getId(), b.getPnrKodu(), b.getUcusKodu(), b.getGuzergah(),
                        kalkisStr, varisStr, b.getUcusDurumu(),
                        b.getYolcuAdSoyad(), b.getKoltukNo(),
                        UiTema.beyanBagajMetni(b),
                        UiTema.sayiFormatla(b.getMevcutBagajToplamKg()) + " kg",
                        paraFormatla(b.getBazFiyat()),
                        "%" + b.getIndirimOrani(),
                        "+" + paraFormatla(b.getEkBagajUcreti()),
                        paraFormatla(b.getOdenenFiyat()),
                        UiTema.kisaIndirimAciklamasi(b),
                        b.getBiletDurumu()
                });
            }
            seciliId = null;
            seciliDuzenlenenKoltuk = null;
            koltukSecenekleriniGuncelle(null);
            fiyatOnizlemeGuncelle();
        } catch (SQLException ex) {
            hataGoster("Biletler yüklenirken hata oluştu:\n" + ex.getMessage());
        }
    }

    private void seciliSatiriFormaDoldur() {
        int row = table.getSelectedRow();
        if (row >= 0 && row < biletListesi.size()) {
            Bilet b = biletListesi.get(row);
            seciliId = b.getId();
            seciliDuzenlenenKoltuk = b.getKoltukNo();
            txtPnr.setText(b.getPnrKodu());
            txtBeyanBagaj.setText(b.getBeyanBagajKg() != null ? b.getBeyanBagajKg().toPlainString() : "20");
            cmbDurum.setSelectedItem(b.getBiletDurumu());
            ucusComboGuncelleniyor = true;
            try {
                ucusSec(b.getUcusId());
                yolcuSec(b.getYolcuId());
            } finally {
                ucusComboGuncelleniyor = false;
            }
            koltukSecenekleriniGuncelle(b.getKoltukNo());
            cmbKoltukNo.setSelectedItem(b.getKoltukNo());
            fiyatOnizlemeGuncelle();
        }
    }

    private void koltukSecenekleriniGuncelle(String dahilEdilecekKoltuk) {
        cmbKoltukNo.removeAllItems();
        Ucus u = (Ucus) cmbUcus.getSelectedItem();
        if (u == null) {
            return;
        }
        try {
            Set<String> dolular = biletDAO.doluKoltuklariGetir(u.getId());
            List<String> boslar = ValidationUtil.bosKoltuklariUret(u.getKoltukKapasitesi(), dolular, dahilEdilecekKoltuk);
            for (String k : boslar) {
                cmbKoltukNo.addItem(k);
            }
            if (dahilEdilecekKoltuk != null && !dahilEdilecekKoltuk.isBlank()) {
                cmbKoltukNo.setSelectedItem(dahilEdilecekKoltuk);
            } else if (cmbKoltukNo.getItemCount() > 0) {
                cmbKoltukNo.setSelectedIndex(0);
            } else {
                cmbKoltukNo.setSelectedItem("");
            }
        } catch (SQLException ignored) {
            if (dahilEdilecekKoltuk != null) {
                cmbKoltukNo.setSelectedItem(dahilEdilecekKoltuk);
            }
        }
    }

    private String seciliKoltukMetni() {
        Object editorVal = cmbKoltukNo.getEditor().getItem();
        if (editorVal != null) {
            return editorVal.toString().trim().toUpperCase();
        }
        Object sel = cmbKoltukNo.getSelectedItem();
        return sel != null ? sel.toString().trim().toUpperCase() : "";
    }

    private void ucusSec(int ucusId) {
        for (int i = 0; i < cmbUcus.getItemCount(); i++) {
            if (cmbUcus.getItemAt(i).getId() == ucusId) {
                cmbUcus.setSelectedIndex(i);
                return;
            }
        }
    }

    private void yolcuSec(int yolcuId) {
        for (int i = 0; i < cmbYolcu.getItemCount(); i++) {
            if (cmbYolcu.getItemAt(i).getId() == yolcuId) {
                cmbYolcu.setSelectedIndex(i);
                return;
            }
        }
    }

    private void ekle() {
        Bilet b = formdanOku(false);
        if (b == null) {
            return;
        }
        Ucus seciliUcus = (Ucus) cmbUcus.getSelectedItem();
        Yolcu seciliYolcu = (Yolcu) cmbYolcu.getSelectedItem();
        try {
            Bilet olusan = biletDAO.ekle(b);
            verileriYukle();
            formuTemizle();
            degisikligiBildir();
            Window owner = SwingUtilities.getWindowAncestor(this);
            String yolcuAdi = (seciliYolcu != null) ? seciliYolcu.getAdSoyad() : olusan.getYolcuAdSoyad();
            new BiletOnayDialog(owner, olusan, seciliUcus, yolcuAdi,
                    "Bilet oluşturuldu ve Biletler tablosuna eklendi.").setVisible(true);
        } catch (SQLException ex) {
            hataGoster("Bilet eklenemedi:\n" + ex.getMessage());
        }
    }

    private void fiyatOnizlemeGuncelle() {
        Ucus secili = (Ucus) cmbUcus.getSelectedItem();
        if (secili == null) {
            fiyatKartiniSifirla("Fiyat özeti için uçuş seçiniz.");
            return;
        }
        if ("IPTAL".equals(secili.getDurum()) || "TAMAMLANDI".equals(secili.getDurum())) {
            fiyatKartiHata("Bu uçuş " + secili.getDurum() + " durumunda — yeni bilet satışına kapalı.");
            return;
        }
        if (secili.getKalkisZamani() != null && !secili.getKalkisZamani().after(new Timestamp(System.currentTimeMillis()))) {
            fiyatKartiHata("Bu uçuşun kalkış saati geçti — yeni bilet satışına kapalı.");
            return;
        }
        String rawBagaj = txtBeyanBagaj.getText().trim().replace(',', '.');
        if (rawBagaj.isEmpty()) {
            fiyatKartiniSifirla("Bagaj ağırlığı (0 – 100 kg) giriniz.");
            return;
        }
        BigDecimal beyanKg;
        try {
            beyanKg = new BigDecimal(rawBagaj);
        } catch (NumberFormatException ex) {
            fiyatKartiHata("Geçerli bir sayısal bagaj ağırlığı girin.");
            return;
        }
        if (beyanKg.compareTo(BigDecimal.ZERO) < 0) {
            fiyatKartiHata("Bagaj ağırlığı 0 veya daha büyük olmalıdır.");
            return;
        }
        if (beyanKg.compareTo(ValidationUtil.MAX_BEYAN_BAGAJ_KG) > 0) {
            fiyatKartiHata("En fazla 100 kg bagaj kabul edilmektedir.");
            return;
        }

        try {
            BiletDAO.FiyatOnizleme f = biletDAO.fiyatOnizlemeGetir(secili.getId(), beyanKg);
            if (f != null) {
                fiyatOzetKarti.setBackground(f.getIndirimOrani() > 0
                        ? new Color(242, 248, 245) : new Color(248, 249, 252));
                fiyatOzetKarti.setBorder(new CompoundBorder(
                        new LineBorder(f.getIndirimOrani() > 0 ? new Color(185, 218, 200) : new Color(205, 213, 224), 1, true),
                        new EmptyBorder(8, 12, 8, 12)
                ));

                lblBazFiyatDeger.setText(paraFormatla(f.getBazFiyat()));
                lblIndirimDeger.setText(f.getIndirimOrani() > 0 ? ("%" + f.getIndirimOrani()) : "Yok");
                lblIndirimDeger.setForeground(f.getIndirimOrani() > 0 ? new Color(0, 120, 60) : new Color(110, 110, 110));
                lblEkBagajDeger.setText("+" + paraFormatla(f.getEkBagajUcreti()));
                lblToplamDeger.setText(paraFormatla(f.getOdenenFiyat()));
                lblToplamDeger.setForeground(f.getIndirimOrani() > 0 ? new Color(0, 115, 55) : new Color(30, 58, 110));

                lblFiyatNot.setForeground(new Color(75, 95, 90));
                lblFiyatNot.setText(kisaIndirimNedeni(f, beyanKg));
            }
        } catch (SQLException ex) {
            fiyatKartiHata(ex.getMessage());
        }
    }

    private void fiyatKartiniSifirla(String not) {
        lblBazFiyatDeger.setText("-");
        lblIndirimDeger.setText("-");
        lblEkBagajDeger.setText("-");
        lblToplamDeger.setText("-");
        lblFiyatNot.setForeground(new Color(95, 105, 115));
        lblFiyatNot.setText(not);
    }

    private void fiyatKartiHata(String hata) {
        fiyatOzetKarti.setBackground(new Color(254, 242, 242));
        fiyatOzetKarti.setBorder(new CompoundBorder(
                new LineBorder(new Color(235, 180, 180), 1, true),
                new EmptyBorder(8, 12, 8, 12)
        ));
        lblBazFiyatDeger.setText("-");
        lblIndirimDeger.setText("-");
        lblEkBagajDeger.setText("-");
        lblToplamDeger.setText("-");
        lblFiyatNot.setForeground(new Color(185, 28, 28));
        lblFiyatNot.setText(hata);
    }

    private String kisaIndirimNedeni(BiletDAO.FiyatOnizleme f, BigDecimal beyanKg) {
        String indirimKismi;
        if (f.getIndirimOrani() == 30) {
            indirimKismi = "Kargo & yolcu doluluğu %50 altı (%30)";
        } else if (f.getIndirimOrani() == 20) {
            boolean kargoAz = f.getKargoDolulukYuzde().compareTo(new BigDecimal("50")) < 0;
            indirimKismi = kargoAz ? "Kargo doluluğu %50 altı (%20)" : "Yolcu doluluğu %50 altı (%20)";
        } else {
            indirimKismi = "Doluluk %50 üzeri (indirim yok)";
        }
        String bagajKismi = beyanKg.compareTo(BigDecimal.ZERO) == 0
                ? "Bagajsız uçuş"
                : (beyanKg.compareTo(new BigDecimal("40")) <= 0 ? "Standart bagaj" : "Ek bagaj tarifesi");
        return indirimKismi + " • " + bagajKismi;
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

    private void guncelle() {
        if (seciliId == null) {
            uyariGoster("Lütfen güncellemek için tablodan bir bilet seçin.");
            return;
        }
        Bilet b = formdanOku(true);
        if (b == null) {
            return;
        }
        try {
            biletDAO.guncelle(b);
            verileriYukle();
            formuTemizle();
            degisikligiBildir();
            JOptionPane.showMessageDialog(this, "Bilet başarıyla güncellendi.", "Bilgi", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Bilet güncellenemedi:\n" + ex.getMessage());
        }
    }

    private void sil() {
        if (seciliId == null) {
            uyariGoster("Lütfen silmek için tablodan bir bilet seçin.");
            return;
        }
        int onay = JOptionPane.showConfirmDialog(this,
                "Seçili bileti silmek istediğinize emin misiniz? (Bağlı bagajlar silinecek ve uçuş kargo yükünden düşülecektir.)",
                "Silme Onayı", JOptionPane.YES_NO_OPTION);
        if (onay != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            biletDAO.sil(seciliId);
            verileriYukle();
            formuTemizle();
            degisikligiBildir();
            JOptionPane.showMessageDialog(this, "Bilet silindi.", "Bilgi", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Bilet silinemedi:\n" + ex.getMessage());
        }
    }

    private void degisikligiBildir() {
        if (onTicketChanged != null) {
            onTicketChanged.run();
        }
    }

    private Bilet formdanOku(boolean guncelleme) {
        String pnr = txtPnr.getText().trim().toUpperCase();
        String koltuk = seciliKoltukMetni();
        Ucus ucus = (Ucus) cmbUcus.getSelectedItem();
        Yolcu yolcu = (Yolcu) cmbYolcu.getSelectedItem();
        String durum = (String) cmbDurum.getSelectedItem();

        if (pnr.isEmpty() || ucus == null || yolcu == null) {
            uyariGoster("PNR kodu, uçuş, yolcu ve koltuk numarası zorunludur.");
            return null;
        }
        if (!ValidationUtil.gecerliPnr(pnr)) {
            uyariGoster("PNR kodu 5–10 karakter olmalı ve yalnızca harf/rakam içermelidir (örn: PNR2099).");
            return null;
        }
        if (!guncelleme && !"ONAYLI".equals(durum)) {
            uyariGoster("Yeni bilet yalnızca ONAYLI durumunda oluşturulabilir.");
            return null;
        }
        String koltukHata = ValidationUtil.koltukDogrula(koltuk, ucus.getKoltukKapasitesi());
        if (koltukHata != null) {
            uyariGoster(koltukHata);
            return null;
        }

        BigDecimal beyanKg;
        try {
            beyanKg = new BigDecimal(txtBeyanBagaj.getText().trim().replace(',', '.'));
            if (beyanKg.compareTo(BigDecimal.ZERO) < 0) {
                uyariGoster("Beyan edilen bagaj ağırlığı 0 veya daha büyük olmalıdır (bagajsız uçuş için 0 girebilirsiniz).");
                return null;
            }
            if (beyanKg.compareTo(ValidationUtil.MAX_BEYAN_BAGAJ_KG) > 0) {
                uyariGoster("100 kg üzeri bagaj getirilmesine izin verilmemektedir! (Max: 100 kg)");
                return null;
            }
        } catch (NumberFormatException ex) {
            uyariGoster("Lütfen geçerli bir beyan bagaj ağırlığı (kg) girin (örn: 0 veya 40).");
            return null;
        }

        Bilet b = new Bilet();
        if (guncelleme) {
            b.setId(seciliId);
        }
        b.setPnrKodu(pnr);
        b.setUcusId(ucus.getId());
        b.setYolcuId(yolcu.getId());
        b.setKoltukNo(koltuk);
        b.setBiletDurumu(durum);
        b.setBeyanBagajKg(beyanKg);
        return b;
    }

    private String rastgelePnrUret() {
        try {
            return biletDAO.benzersizPnrUret();
        } catch (SQLException ex) {
            String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
            Random rnd = new Random();
            StringBuilder sb = new StringBuilder("PNR");
            for (int i = 0; i < 5; i++) {
                sb.append(chars.charAt(rnd.nextInt(chars.length())));
            }
            return sb.toString();
        }
    }

    private void formuTemizle() {
        seciliId = null;
        seciliDuzenlenenKoltuk = null;
        txtPnr.setText("");
        txtBeyanBagaj.setText("40");
        cmbDurum.setSelectedIndex(0);
        table.clearSelection();
        koltukSecenekleriniGuncelle(null);
    }

    private void uyariGoster(String mesaj) {
        JOptionPane.showMessageDialog(this, mesaj, "Uyarı", JOptionPane.WARNING_MESSAGE);
    }

    private void hataGoster(String mesaj) {
        JOptionPane.showMessageDialog(this, mesaj, "Hata", JOptionPane.ERROR_MESSAGE);
    }
}
