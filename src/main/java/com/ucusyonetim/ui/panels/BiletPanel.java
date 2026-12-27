package com.ucusyonetim.ui.panels;

import com.ucusyonetim.dao.BiletDAO;
import com.ucusyonetim.dao.UcusDAO;
import com.ucusyonetim.dao.YolcuDAO;
import com.ucusyonetim.model.Bilet;
import com.ucusyonetim.model.Ucus;
import com.ucusyonetim.model.Yolcu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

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
    private final JTextField txtKoltukNo = new JTextField(8);
    private final JTextField txtBeyanBagaj = new JTextField(8);
    private final JComboBox<String> cmbDurum = new JComboBox<>(new String[]{"ONAYLI", "IPTAL"});
    private final JLabel lblFiyatOnizleme = new JLabel("Dinamik Fiyat (Function): Uçuş seçiniz...");
    private final JTextField txtArama = new JTextField(16);

    private List<Bilet> biletListesi = new ArrayList<>();
    private Integer seciliId = null;

    public BiletPanel() {
        this(null);
    }

    public BiletPanel(Runnable onTicketChanged) {
        this.onTicketChanged = onTicketChanged;
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        // Form Paneli
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createTitledBorder("Bilet Bilgileri"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        formPanel.add(new JLabel("PNR Kodu:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.25;
        JPanel pnrPanel = new JPanel(new BorderLayout(4, 0));
        pnrPanel.add(txtPnr, BorderLayout.CENTER);
        JButton btnPnrUret = new JButton("Üret");
        btnPnrUret.setToolTipText("Rastgele PNR kodu üret");
        pnrPanel.add(btnPnrUret, BorderLayout.EAST);
        formPanel.add(pnrPanel, gbc);

        gbc.gridx = 2; gbc.weightx = 0;
        formPanel.add(new JLabel("Koltuk No:"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.12;
        formPanel.add(txtKoltukNo, gbc);

        gbc.gridx = 4; gbc.weightx = 0;
        formPanel.add(new JLabel("Beyan Bagaj (<=100 kg):"), gbc);
        gbc.gridx = 5; gbc.weightx = 0.12;
        txtBeyanBagaj.setText("40");
        formPanel.add(txtBeyanBagaj, gbc);

        gbc.gridx = 6; gbc.weightx = 0;
        formPanel.add(new JLabel("Durum:"), gbc);
        gbc.gridx = 7; gbc.weightx = 0.15;
        formPanel.add(cmbDurum, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        formPanel.add(new JLabel("Uçuş:"), gbc);
        gbc.gridx = 1; gbc.gridwidth = 3; gbc.weightx = 0.5;
        formPanel.add(cmbUcus, gbc);

        gbc.gridx = 4; gbc.gridwidth = 1; gbc.weightx = 0;
        formPanel.add(new JLabel("Yolcu:"), gbc);
        gbc.gridx = 5; gbc.gridwidth = 3; gbc.weightx = 0.45;
        formPanel.add(cmbYolcu, gbc);

        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 8; gbc.weightx = 1.0;
        lblFiyatOnizleme.setFont(lblFiyatOnizleme.getFont().deriveFont(Font.BOLD, 12f));
        lblFiyatOnizleme.setForeground(new Color(0, 102, 51));
        formPanel.add(lblFiyatOnizleme, gbc);

        // Buton Paneli
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton btnEkle = new JButton("Ekle");
        JButton btnGuncelle = new JButton("Güncelle");
        JButton btnSil = new JButton("Sil");
        JButton btnTemizle = new JButton("Temizle");
        JButton btnYenile = new JButton("Yenile");

        buttonPanel.add(btnEkle);
        buttonPanel.add(btnGuncelle);
        buttonPanel.add(btnSil);
        buttonPanel.add(btnTemizle);
        buttonPanel.add(btnYenile);

        JPanel aramaPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        aramaPanel.add(new JLabel("Ara (PNR / Uçuş / Yolcu / TC):"));
        aramaPanel.add(txtArama);
        JButton btnAra = new JButton("Ara");
        JButton btnTumu = new JButton("Tümü");
        aramaPanel.add(btnAra);
        aramaPanel.add(btnTumu);

        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.add(buttonPanel, BorderLayout.WEST);
        toolbar.add(aramaPanel, BorderLayout.EAST);

        JPanel ustPanel = new JPanel(new BorderLayout(5, 5));
        ustPanel.add(formPanel, BorderLayout.CENTER);
        ustPanel.add(toolbar, BorderLayout.SOUTH);
        add(ustPanel, BorderLayout.NORTH);

        // Tablo
        tableModel = new DefaultTableModel(
                new String[]{"ID", "PNR", "Uçuş", "Güzergah", "Kalkış Zamanı", "Varış Zamanı", "Uçuş Durumu", "Yolcu", "Koltuk",
                        "Beyan Aralığı (kg)", "Bagaj Toplam", "Baz Fiyat", "İndirim", "Ek Bagaj", "Ödenen", "Açıklama", "Bilet Durumu"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(26);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] genislikler = {42, 85, 72, 92, 122, 122, 95, 130, 58, 118, 92, 85, 60, 85, 90, 290, 92};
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
        cmbUcus.addActionListener(e -> fiyatOnizlemeGuncelle());
        txtBeyanBagaj.addActionListener(e -> fiyatOnizlemeGuncelle());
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

    public void verileriYukle() {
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
                        b.getBagajAraligiMetni(),
                        b.getMevcutBagajToplamKg() + " kg",
                        b.getBazFiyat() + " TL",
                        "%" + b.getIndirimOrani(),
                        "+" + b.getEkBagajUcreti() + " TL",
                        b.getOdenenFiyat() + " TL",
                        b.getIndirimAciklamasi(),
                        b.getBiletDurumu()
                });
            }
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
            txtPnr.setText(b.getPnrKodu());
            txtKoltukNo.setText(b.getKoltukNo());
            txtBeyanBagaj.setText(b.getBeyanBagajKg() != null ? b.getBeyanBagajKg().toPlainString() : "20");
            cmbDurum.setSelectedItem(b.getBiletDurumu());
            ucusSec(b.getUcusId());
            yolcuSec(b.getYolcuId());
        }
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
        try {
            Bilet olusan = biletDAO.ekle(b);
            verileriYukle();
            formuTemizle();
            degisikligiBildir();
            JOptionPane.showMessageDialog(this,
                    "Bilet başarıyla eklendi!\n" +
                            "Beyan Bagaj Aralığı (Kabin + Kabin Altı): " + olusan.getBagajAraligiMetni() + "\n" +
                            "Baz Fiyat: " + olusan.getBazFiyat() + " TL\n" +
                            "Uygulanan İndirim: %" + olusan.getIndirimOrani() + "\n" +
                            "Ek Bagaj Ücreti: +" + olusan.getEkBagajUcreti() + " TL\n" +
                            "Detay: " + olusan.getIndirimAciklamasi() + "\n" +
                            "Ödenen Nihai Fiyat: " + olusan.getOdenenFiyat() + " TL",
                    "Bilet Oluşturuldu", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Bilet eklenemedi:\n" + ex.getMessage());
        }
    }

    private void fiyatOnizlemeGuncelle() {
        Ucus secili = (Ucus) cmbUcus.getSelectedItem();
        if (secili == null) {
            lblFiyatOnizleme.setText("Dinamik Fiyat (Function): Uçuş seçiniz...");
            return;
        }
        java.math.BigDecimal beyanKg;
        try {
            beyanKg = new java.math.BigDecimal(txtBeyanBagaj.getText().trim().replace(',', '.'));
        } catch (NumberFormatException ex) {
            beyanKg = new java.math.BigDecimal("40.00");
        }
        try {
            BiletDAO.FiyatOnizleme f = biletDAO.fiyatOnizlemeGetir(secili.getId(), beyanKg);
            if (f != null) {
                lblFiyatOnizleme.setText(String.format(
                        "Anlık Fiyat (fn_bilet_fiyat_hesapla): Baz %s TL | Ek Bagaj: +%s TL -> Toplam %s TL  |  %s",
                        f.getBazFiyat(), f.getEkBagajUcreti(), f.getOdenenFiyat(), f.getIndirimAciklamasi()
                ));
                lblFiyatOnizleme.setForeground(f.getIndirimOrani() > 0 ? new Color(0, 115, 55) : new Color(130, 80, 0));
            }
        } catch (SQLException ex) {
            lblFiyatOnizleme.setForeground(new Color(185, 28, 28));
            lblFiyatOnizleme.setText(ex.getMessage());
        }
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
        String koltuk = txtKoltukNo.getText().trim().toUpperCase();
        Ucus ucus = (Ucus) cmbUcus.getSelectedItem();
        Yolcu yolcu = (Yolcu) cmbYolcu.getSelectedItem();
        String durum = (String) cmbDurum.getSelectedItem();

        if (pnr.isEmpty() || koltuk.isEmpty() || ucus == null || yolcu == null) {
            uyariGoster("PNR kodu, uçuş, yolcu ve koltuk numarası zorunludur.");
            return null;
        }

        java.math.BigDecimal beyanKg;
        try {
            beyanKg = new java.math.BigDecimal(txtBeyanBagaj.getText().trim().replace(',', '.'));
            if (beyanKg.compareTo(java.math.BigDecimal.ZERO) <= 0) {
                uyariGoster("Beyan edilen bagaj ağırlığı 0'dan büyük olmalıdır (örn: 40).");
                return null;
            }
            if (beyanKg.compareTo(new java.math.BigDecimal("100")) > 0) {
                uyariGoster("100 kg üzeri bagaj getirilmesine izin verilmemektedir! (Max: 100 kg)");
                return null;
            }
        } catch (NumberFormatException ex) {
            uyariGoster("Lütfen geçerli bir beyan bagaj ağırlığı (kg) girin (örn: 40).");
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
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        Random rnd = new Random();
        StringBuilder sb = new StringBuilder("PNR");
        for (int i = 0; i < 5; i++) {
            sb.append(chars.charAt(rnd.nextInt(chars.length())));
        }
        return sb.toString();
    }

    private void formuTemizle() {
        seciliId = null;
        txtPnr.setText("");
        txtKoltukNo.setText("");
        txtBeyanBagaj.setText("25");
        cmbDurum.setSelectedIndex(0);
        table.clearSelection();
    }

    private void uyariGoster(String mesaj) {
        JOptionPane.showMessageDialog(this, mesaj, "Uyarı", JOptionPane.WARNING_MESSAGE);
    }

    private void hataGoster(String mesaj) {
        JOptionPane.showMessageDialog(this, mesaj, "Hata", JOptionPane.ERROR_MESSAGE);
    }
}
