package com.ucusyonetim.ui.panels;

import com.ucusyonetim.dao.BagajDAO;
import com.ucusyonetim.dao.BagajDAO.KapasiteKontrolSonucu;
import com.ucusyonetim.dao.BiletDAO;
import com.ucusyonetim.model.Bagaj;
import com.ucusyonetim.model.Bilet;
import com.ucusyonetim.ui.UiTema;
import com.ucusyonetim.util.ValidationUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class BagajPanel extends JPanel {

    private final BagajDAO bagajDAO = new BagajDAO();
    private final BiletDAO biletDAO = new BiletDAO();
    private final Runnable onCargoChanged;

    private final DefaultTableModel tableModel;
    private final JTable table;

    private final JComboBox<Bilet> cmbBilet = new JComboBox<>();
    private final JTextField txtEtiketNo = new JTextField(14);
    private final JTextField txtAgirlik = new JTextField(10);
    private final JComboBox<String> cmbTip = new JComboBox<>(new String[]{"KABIN_DISI", "KABIN", "OZEL_KARGO"});
    private final JComboBox<String> cmbDurum = new JComboBox<>(new String[]{"TESLIM_ALINDI", "YUKLENDI", "TESLIM_EDILDI", "IPTAL"});
    private final JTextField txtArama = new JTextField(15);

    private List<Bagaj> bagajListesi = new ArrayList<>();
    private Integer seciliId = null;
    private Integer seciliBiletId = null;

    public BagajPanel() {
        this(null);
    }

    public BagajPanel(Runnable onCargoChanged) {
        this.onCargoChanged = onCargoChanged;

        setLayout(new BorderLayout(10, 10));
        setBackground(UiTema.CANVAS_BG);
        setBorder(new EmptyBorder(10, 6, 4, 6));

        // Form Paneli
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        formPanel.add(new JLabel("Bilet:"), gbc);
        gbc.gridx = 1; gbc.gridwidth = 3; gbc.weightx = 0.65;
        formPanel.add(cmbBilet, gbc);

        gbc.gridwidth = 1;
        gbc.gridx = 4; gbc.weightx = 0;
        formPanel.add(new JLabel("Ağırlık (kg):"), gbc);
        gbc.gridx = 5; gbc.weightx = 0.2;
        UiTema.yerTutucu(txtAgirlik, "Örn: 20");
        formPanel.add(txtAgirlik, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        formPanel.add(new JLabel("Etiket No:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.3;
        JPanel etiketPanel = new JPanel(new BorderLayout(4, 0));
        etiketPanel.setOpaque(false);
        UiTema.yerTutucu(txtEtiketNo, "BGJ-2026-...");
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

        // Buton Paneli
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        buttonPanel.setOpaque(false);
        JButton btnEkle = new JButton("Ekle");
        UiTema.birincilButon(btnEkle);
        btnEkle.setToolTipText("Kayıt öncesi sp_agirlik_kapasite_kontrol ile kargo kapasitesi doğrulanır");
        JButton btnGuncelle = new JButton("Güncelle");
        btnGuncelle.setToolTipText("Güncelleme öncesi sp_agirlik_kapasite_kontrol ile kargo kapasitesi doğrulanır");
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
        UiTema.yerTutucu(txtArama, "Etiket, PNR, uçuş veya yolcu ara...");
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
        ustPanel.add(UiTema.kartPanel("Bagaj Bilgileri", formPanel), BorderLayout.CENTER);
        ustPanel.add(toolbar, BorderLayout.SOUTH);
        add(ustPanel, BorderLayout.NORTH);

        // Tablo
        tableModel = new DefaultTableModel(new String[]{
                "ID", "Etiket No", "PNR", "Uçuş", "Yolcu", "Koltuk",
                "Ağırlık (kg)", "Bagaj Tipi", "Durum"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        UiTema.tabloStil(table);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                seciliSatiriFormaDoldur();
            }
        });

        add(new JScrollPane(table), BorderLayout.CENTER);

        btnEtiketUret.addActionListener(e -> txtEtiketNo.setText(rastgeleEtiketUret()));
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
            List<Bilet> biletler = biletDAO.onayliAktifBiletleriGetir();
            cmbBilet.removeAllItems();
            for (Bilet b : biletler) {
                cmbBilet.addItem(b);
            }

            bagajListesi = bagajDAO.ara(txtArama.getText());
            tableModel.setRowCount(0);
            for (Bagaj bg : bagajListesi) {
                tableModel.addRow(new Object[]{
                        bg.getId(), bg.getBagajEtiketNo(), bg.getPnrKodu(), bg.getUcusKodu(),
                        bg.getYolcuAdSoyad(), bg.getKoltukNo(),
                        bg.getAgirlikKg(), bg.getBagajTipi(), bg.getDurum()
                });
            }
            seciliId = null;
            seciliBiletId = null;
        } catch (SQLException ex) {
            hataGoster("Bagajlar yüklenirken hata oluştu:\n" + ex.getMessage());
        }
    }

    private void seciliSatiriFormaDoldur() {
        int row = table.getSelectedRow();
        if (row >= 0 && row < bagajListesi.size()) {
            Bagaj bg = bagajListesi.get(row);
            seciliId = bg.getId();
            seciliBiletId = bg.getBiletId();
            txtEtiketNo.setText(bg.getBagajEtiketNo());
            txtAgirlik.setText(bg.getAgirlikKg().toPlainString());
            cmbTip.setSelectedItem(bg.getBagajTipi());
            cmbDurum.setSelectedItem(bg.getDurum());
            biletSec(bg.getBiletId());
        }
    }

    private void biletSec(int biletId) {
        for (int i = 0; i < cmbBilet.getItemCount(); i++) {
            if (cmbBilet.getItemAt(i).getId() == biletId) {
                cmbBilet.setSelectedIndex(i);
                return;
            }
        }
        cmbBilet.setSelectedIndex(-1);
    }

    private void ekle() {
        Bagaj bg = formdanOku(false);
        if (bg == null) {
            return;
        }
        try {
            KapasiteKontrolSonucu sonuc = bagajDAO.ekle(bg);
            if (!sonuc.isOnay()) {
                JOptionPane.showMessageDialog(this,
                        sonuc.getMesaj() + "\nMevcut Kalan Kapasite: " + sonuc.getKalanKapasite() + " kg",
                        "Kapasite Kontrolü Reddedildi",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }

            verileriYukle();
            formuTemizle();
            degisikligiBildir();
            JOptionPane.showMessageDialog(this,
                    "Bagaj başarıyla eklendi ve uçuş kargo yükü trigger ile güncellendi.\n" +
                            "Prosedür Mesajı: " + sonuc.getMesaj() + "\n" +
                            "Kalan Kapasite: " + sonuc.getKalanKapasite() + " kg",
                    "Başarılı", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Bagaj eklenemedi:\n" + ex.getMessage());
        }
    }

    private void guncelle() {
        if (seciliId == null) {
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
                        "Kapasite Kontrolü Reddedildi",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }

            verileriYukle();
            formuTemizle();
            degisikligiBildir();
            JOptionPane.showMessageDialog(this,
                    "Bagaj güncellendi ve uçuş kargo yükü trigger ile senkronize edildi.\n" +
                            "Kalan Kapasite: " + sonuc.getKalanKapasite() + " kg",
                    "Başarılı", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Bagaj güncellenemedi:\n" + ex.getMessage());
        }
    }

    private void sil() {
        if (seciliId == null) {
            uyariGoster("Lütfen silmek için tablodan bir bagaj seçin.");
            return;
        }
        int onay = JOptionPane.showConfirmDialog(this,
                "Seçili bagajı silmek istediğinize emin misiniz? (Uçuş kargo yükü trigger ile azaltılacaktır.)",
                "Silme Onayı", JOptionPane.YES_NO_OPTION);
        if (onay != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            bagajDAO.sil(seciliId);
            verileriYukle();
            formuTemizle();
            degisikligiBildir();
            JOptionPane.showMessageDialog(this,
                    "Bagaj silindi ve uçuş kargo yükü otomatik güncellendi.",
                    "Bilgi", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Bagaj silinemedi:\n" + ex.getMessage());
        }
    }

    private Bagaj formdanOku(boolean guncelleme) {
        Bilet seciliBilet = (Bilet) cmbBilet.getSelectedItem();
        Integer biletId = (seciliBilet != null) ? seciliBilet.getId() : (guncelleme ? seciliBiletId : null);
        String etiket = txtEtiketNo.getText().trim().toUpperCase();
        String agirlikStr = txtAgirlik.getText().trim().replace(',', '.');
        String tip = (String) cmbTip.getSelectedItem();
        String durum = (String) cmbDurum.getSelectedItem();

        if (biletId == null || etiket.isEmpty() || agirlikStr.isEmpty()) {
            uyariGoster("Onaylı ve aktif bir bilet, bagaj etiket numarası ve ağırlık alanları zorunludur.");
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
            uyariGoster("Ağırlık geçerli bir sayı olmalıdır (örn: 18.5).");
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
            bg.setId(seciliId);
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

    private void degisikligiBildir() {
        if (onCargoChanged != null) {
            onCargoChanged.run();
        }
    }

    private void formuTemizle() {
        seciliId = null;
        seciliBiletId = null;
        txtEtiketNo.setText("");
        txtAgirlik.setText("");
        cmbTip.setSelectedIndex(0);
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
