package com.ucusyonetim.ui.panels;

import com.ucusyonetim.dao.HavalimaniDAO;
import com.ucusyonetim.dao.UcakDAO;
import com.ucusyonetim.dao.UcusDAO;
import com.ucusyonetim.dao.UcusDAO.UcusTamamlamaSonucu;
import com.ucusyonetim.model.Havalimani;
import com.ucusyonetim.model.Ucak;
import com.ucusyonetim.model.Ucus;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class UcusPanel extends JPanel {

    private static final DateTimeFormatter ZAMAN_FORMATI = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final UcusDAO ucusDAO = new UcusDAO();
    private final UcakDAO ucakDAO = new UcakDAO();
    private final HavalimaniDAO havalimaniDAO = new HavalimaniDAO();
    private final Runnable onFlightChanged;

    private final DefaultTableModel tableModel;
    private final JTable table;

    private final JTextField txtUcusKodu = new JTextField(12);
    private final JComboBox<Ucak> cmbUcak = new JComboBox<>();
    private final JComboBox<Havalimani> cmbKalkis = new JComboBox<>();
    private final JComboBox<Havalimani> cmbVaris = new JComboBox<>();
    private final JTextField txtKalkisZamani = new JTextField(16);
    private final JTextField txtVarisZamani = new JTextField(16);
    private final JTextField txtBiletFiyati = new JTextField(10);
    private final JComboBox<String> cmbDurum = new JComboBox<>(new String[]{"PLANLANDI", "AKTIF", "TAMAMLANDI", "IPTAL"});
    private final JTextField txtArama = new JTextField(16);

    private List<Ucus> ucusListesi = new ArrayList<>();
    private Integer seciliId = null;

    public UcusPanel() {
        this(null);
    }

    public UcusPanel(Runnable onFlightChanged) {
        this.onFlightChanged = onFlightChanged;
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        // Form Paneli
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createTitledBorder("Uçuş Bilgileri"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        formPanel.add(new JLabel("Uçuş Kodu:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.25;
        formPanel.add(txtUcusKodu, gbc);

        gbc.gridx = 2; gbc.weightx = 0;
        formPanel.add(new JLabel("Uçak:"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.45;
        formPanel.add(cmbUcak, gbc);

        gbc.gridx = 4; gbc.weightx = 0;
        formPanel.add(new JLabel("Durum:"), gbc);
        gbc.gridx = 5; gbc.weightx = 0.2;
        formPanel.add(cmbDurum, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        formPanel.add(new JLabel("Kalkış Havalimanı:"), gbc);
        gbc.gridx = 1; gbc.gridwidth = 2; gbc.weightx = 0.4;
        formPanel.add(cmbKalkis, gbc);

        gbc.gridx = 3; gbc.gridwidth = 1; gbc.weightx = 0;
        formPanel.add(new JLabel("Varış Havalimanı:"), gbc);
        gbc.gridx = 4; gbc.gridwidth = 2; gbc.weightx = 0.4;
        formPanel.add(cmbVaris, gbc);

        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0;
        formPanel.add(new JLabel("Kalkış (yyyy-AA-gg SS:dd):"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.25;
        formPanel.add(txtKalkisZamani, gbc);

        gbc.gridx = 2; gbc.weightx = 0;
        formPanel.add(new JLabel("Varış (yyyy-AA-gg SS:dd):"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.25;
        formPanel.add(txtVarisZamani, gbc);

        gbc.gridx = 4; gbc.weightx = 0;
        formPanel.add(new JLabel("Baz Fiyat (TL):"), gbc);
        gbc.gridx = 5; gbc.weightx = 0.2;
        txtBiletFiyati.setText("3000");
        formPanel.add(txtBiletFiyati, gbc);

        // Buton Paneli
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton btnEkle = new JButton("Ekle");
        JButton btnGuncelle = new JButton("Güncelle");
        JButton btnTamamla = new JButton("Uçuşu Tamamla");
        btnTamamla.setToolTipText("Seçili uçuşu sp_ucus_tamamla ile tamamlar ve aktif bagajları teslim edildi yapar");
        JButton btnSil = new JButton("Sil");
        JButton btnTemizle = new JButton("Temizle");
        JButton btnYenile = new JButton("Yenile");

        buttonPanel.add(btnEkle);
        buttonPanel.add(btnGuncelle);
        buttonPanel.add(btnTamamla);
        buttonPanel.add(btnSil);
        buttonPanel.add(btnTemizle);
        buttonPanel.add(btnYenile);

        JPanel aramaPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        aramaPanel.add(new JLabel("Ara (Uçuş / Şehir / Uçak / Durum):"));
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

        // Tablo (Yolcu kapasitesi, Kargo kapasitesi ve Baz Fiyat yan yana!)
        tableModel = new DefaultTableModel(new String[]{
                "ID", "Uçuş Kodu", "Uçak", "Kalkış", "Varış",
                "Kalkış Zamanı", "Varış Zamanı", "Yolcu (Mevcut / Kap.)",
                "Kargo (Mevcut / Max kg)", "Baz Fiyat (TL)", "Durum"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(26);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] genislikler = {42, 80, 175, 130, 145, 122, 122, 115, 130, 90, 88};
        for (int i = 0; i < genislikler.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(genislikler[i]);
        }
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                seciliSatiriFormaDoldur();
            }
        });

        add(new JScrollPane(table), BorderLayout.CENTER);

        btnEkle.addActionListener(e -> ekle());
        btnGuncelle.addActionListener(e -> guncelle());
        btnTamamla.addActionListener(e -> ucusTamamla());
        btnSil.addActionListener(e -> sil());
        btnTemizle.addActionListener(e -> formuTemizle());
        btnYenile.addActionListener(e -> verileriYukle());
        btnAra.addActionListener(e -> verileriYukle());
        txtArama.addActionListener(e -> verileriYukle());
        btnTumu.addActionListener(e -> { txtArama.setText(""); verileriYukle(); });

        varsayilanZamanlariDoldur();
        verileriYukle();
    }

    public void verileriYukle() {
        try {
            // ComboBox'ları güncelle
            List<Ucak> ucaklar = ucakDAO.tumunuGetir();
            cmbUcak.removeAllItems();
            for (Ucak u : ucaklar) {
                cmbUcak.addItem(u);
            }

            List<Havalimani> havalimanlari = havalimaniDAO.tumunuGetir();
            cmbKalkis.removeAllItems();
            cmbVaris.removeAllItems();
            for (Havalimani h : havalimanlari) {
                cmbKalkis.addItem(h);
                cmbVaris.addItem(h);
            }
            if (cmbVaris.getItemCount() > 1) {
                cmbVaris.setSelectedIndex(1);
            }

            // Tabloyu güncelle
            ucusListesi = ucusDAO.ara(txtArama.getText());
            tableModel.setRowCount(0);
            for (Ucus u : ucusListesi) {
                tableModel.addRow(new Object[]{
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
            hataGoster("Uçuşlar yüklenirken hata oluştu:\n" + ex.getMessage());
        }
    }

    private void seciliSatiriFormaDoldur() {
        int row = table.getSelectedRow();
        if (row >= 0 && row < ucusListesi.size()) {
            Ucus u = ucusListesi.get(row);
            seciliId = u.getId();
            txtUcusKodu.setText(u.getUcusKodu());
            txtKalkisZamani.setText(u.getKalkisZamani().toLocalDateTime().format(ZAMAN_FORMATI));
            txtVarisZamani.setText(u.getVarisZamani().toLocalDateTime().format(ZAMAN_FORMATI));
            txtBiletFiyati.setText(u.getBiletFiyati() != null ? u.getBiletFiyati().toPlainString() : "3000");
            cmbDurum.setSelectedItem(u.getDurum());

            ucakSec(u.getUcakId());
            havalimaniSec(cmbKalkis, u.getKalkisHavalimaniId());
            havalimaniSec(cmbVaris, u.getVarisHavalimaniId());
        }
    }

    private void ucakSec(int ucakId) {
        for (int i = 0; i < cmbUcak.getItemCount(); i++) {
            if (cmbUcak.getItemAt(i).getId() == ucakId) {
                cmbUcak.setSelectedIndex(i);
                return;
            }
        }
    }

    private void havalimaniSec(JComboBox<Havalimani> combo, int havalimaniId) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (combo.getItemAt(i).getId() == havalimaniId) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    private void ekle() {
        Ucus u = formdanOku(false);
        if (u == null) {
            return;
        }
        try {
            ucusDAO.ekle(u);
            verileriYukle();
            formuTemizle();
            degisikligiBildir();
            JOptionPane.showMessageDialog(this, "Uçuş başarıyla eklendi.", "Bilgi", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Uçuş eklenemedi:\n" + ex.getMessage());
        }
    }

    private void guncelle() {
        if (seciliId == null) {
            uyariGoster("Lütfen güncellemek için tablodan bir uçuş seçin.");
            return;
        }
        Ucus u = formdanOku(true);
        if (u == null) {
            return;
        }
        try {
            ucusDAO.guncelle(u);
            verileriYukle();
            formuTemizle();
            degisikligiBildir();
            JOptionPane.showMessageDialog(this, "Uçuş başarıyla güncellendi.", "Bilgi", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Uçuş güncellenemedi:\n" + ex.getMessage());
        }
    }

    private void ucusTamamla() {
        if (seciliId == null) {
            uyariGoster("Lütfen tamamlamak için tablodan bir uçuş seçin.");
            return;
        }
        int row = table.getSelectedRow();
        String ucusKodu = (row >= 0 && row < ucusListesi.size())
                ? ucusListesi.get(row).getUcusKodu() : ("#" + seciliId);

        int onay = JOptionPane.showConfirmDialog(this,
                ucusKodu + " uçuşunu Stored Procedure (sp_ucus_tamamla) ile TAMAMLANDI durumuna geçirmek istiyor musunuz?\n" +
                        "(Onaylı biletlere ait aktif bagajlar otomatik olarak TESLIM_EDILDI yapılacaktır.)",
                "Uçuş Tamamlama Onayı", JOptionPane.YES_NO_OPTION);
        if (onay != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            UcusTamamlamaSonucu s = ucusDAO.ucusTamamla(seciliId);
            if (!s.isBasarili()) {
                uyariGoster(s.getMesaj());
                return;
            }
            verileriYukle();
            formuTemizle();
            degisikligiBildir();
            JOptionPane.showMessageDialog(this,
                    s.getMesaj() + "\n\n" +
                            "Onaylı Yolcu Sayısı: " + s.getYolcuSayisi() + "\n" +
                            "Teslim Edilen Bagaj Sayısı: " + s.getTeslimEdilenBagaj() + "\n" +
                            "Toplam Kargo Yükü: " + s.getToplamKargoKg() + " kg\n" +
                            "Toplam Bilet Geliri: " + s.getToplamGelir() + " TL",
                    "Uçuş Tamamlandı (Stored Procedure)", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Uçuş tamamlanamadı:\n" + ex.getMessage());
        }
    }

    private void sil() {
        if (seciliId == null) {
            uyariGoster("Lütfen silmek için tablodan bir uçuş seçin.");
            return;
        }
        int onay = JOptionPane.showConfirmDialog(this,
                "Seçili uçuşu silmek istediğinize emin misiniz? (Bağlı bilet ve bagajlar da silinecektir.)",
                "Silme Onayı", JOptionPane.YES_NO_OPTION);
        if (onay != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            ucusDAO.sil(seciliId);
            verileriYukle();
            formuTemizle();
            degisikligiBildir();
            JOptionPane.showMessageDialog(this, "Uçuş silindi.", "Bilgi", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Uçuş silinemedi:\n" + ex.getMessage());
        }
    }

    private void degisikligiBildir() {
        if (onFlightChanged != null) {
            onFlightChanged.run();
        }
    }

    private Ucus formdanOku(boolean guncelleme) {
        String ucusKodu = txtUcusKodu.getText().trim().toUpperCase();
        Ucak seciliUcak = (Ucak) cmbUcak.getSelectedItem();
        Havalimani kalkis = (Havalimani) cmbKalkis.getSelectedItem();
        Havalimani varis = (Havalimani) cmbVaris.getSelectedItem();
        String durum = (String) cmbDurum.getSelectedItem();

        if (ucusKodu.isEmpty() || seciliUcak == null || kalkis == null || varis == null) {
            uyariGoster("Uçuş kodu, uçak ve kalkış/varış havalimanları zorunludur.");
            return null;
        }

        if (kalkis.getId() == varis.getId()) {
            uyariGoster("Kalkış ve varış havalimanı aynı olamaz.");
            return null;
        }

        LocalDateTime kalkisDt;
        LocalDateTime varisDt;
        try {
            kalkisDt = LocalDateTime.parse(txtKalkisZamani.getText().trim(), ZAMAN_FORMATI);
            varisDt = LocalDateTime.parse(txtVarisZamani.getText().trim(), ZAMAN_FORMATI);
        } catch (DateTimeParseException ex) {
            uyariGoster("Tarih/saat formatı geçersiz! Örnek: 2026-12-29 14:30");
            return null;
        }

        if (!varisDt.isAfter(kalkisDt)) {
            uyariGoster("Varış zamanı, kalkış zamanından sonra olmalıdır.");
            return null;
        }

        java.math.BigDecimal fiyat;
        try {
            fiyat = new java.math.BigDecimal(txtBiletFiyati.getText().trim().replace(',', '.'));
            if (fiyat.compareTo(java.math.BigDecimal.ZERO) <= 0) {
                uyariGoster("Baz bilet fiyatı 0'dan büyük olmalıdır.");
                return null;
            }
        } catch (NumberFormatException ex) {
            uyariGoster("Geçerli bir baz fiyat girin (örn: 4000).");
            return null;
        }

        Ucus u = new Ucus();
        if (guncelleme) {
            u.setId(seciliId);
        }
        u.setUcusKodu(ucusKodu);
        u.setUcakId(seciliUcak.getId());
        u.setKalkisHavalimaniId(kalkis.getId());
        u.setVarisHavalimaniId(varis.getId());
        u.setKalkisZamani(Timestamp.valueOf(kalkisDt));
        u.setVarisZamani(Timestamp.valueOf(varisDt));
        u.setBiletFiyati(fiyat);
        u.setDurum(durum);
        return u;
    }

    private void formuTemizle() {
        seciliId = null;
        txtUcusKodu.setText("");
        txtBiletFiyati.setText("3000");
        cmbDurum.setSelectedIndex(0);
        varsayilanZamanlariDoldur();
        table.clearSelection();
    }

    private void varsayilanZamanlariDoldur() {
        LocalDateTime simdi = LocalDateTime.now().plusHours(2).withSecond(0).withNano(0);
        txtKalkisZamani.setText(simdi.format(ZAMAN_FORMATI));
        txtVarisZamani.setText(simdi.plusHours(1).plusMinutes(15).format(ZAMAN_FORMATI));
    }

    private void uyariGoster(String mesaj) {
        JOptionPane.showMessageDialog(this, mesaj, "Uyarı", JOptionPane.WARNING_MESSAGE);
    }

    private void hataGoster(String mesaj) {
        JOptionPane.showMessageDialog(this, mesaj, "Hata", JOptionPane.ERROR_MESSAGE);
    }
}
