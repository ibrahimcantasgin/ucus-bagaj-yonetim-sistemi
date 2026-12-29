package com.ucusyonetim.ui.panels;

import com.ucusyonetim.dao.UcakDAO;
import com.ucusyonetim.model.Ucak;
import com.ucusyonetim.ui.UiTema;
import com.ucusyonetim.util.ValidationUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

public class UcakPanel extends JPanel {

    private final UcakDAO ucakDAO = new UcakDAO();

    private final DefaultTableModel tableModel;
    private final JTable table;

    private final JTextField txtKuyrukNo = new JTextField(12);
    private final JTextField txtModel = new JTextField(20);
    private final JTextField txtKoltuk = new JTextField(10);
    private final JTextField txtMaxKargo = new JTextField(12);
    private final JTextField txtArama = new JTextField(16);

    private Integer seciliId = null;

    public UcakPanel() {
        setLayout(new BorderLayout(10, 10));
        setBackground(UiTema.CANVAS_BG);
        setBorder(new EmptyBorder(10, 6, 4, 6));

        // Form Paneli
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        UiTema.yerTutucu(txtKuyrukNo, "TC-JRA");
        UiTema.yerTutucu(txtModel, "Boeing 737-800");

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        formPanel.add(new JLabel("Kuyruk No:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.25;
        formPanel.add(txtKuyrukNo, gbc);

        gbc.gridx = 2; gbc.weightx = 0;
        formPanel.add(new JLabel("Model:"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.35;
        formPanel.add(txtModel, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        formPanel.add(new JLabel("Koltuk Kapasitesi:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.25;
        formPanel.add(txtKoltuk, gbc);

        gbc.gridx = 2; gbc.weightx = 0;
        formPanel.add(new JLabel("Kargo Kapasitesi (kg):"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.35;
        formPanel.add(txtMaxKargo, gbc);

        // Buton Paneli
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
        UiTema.yerTutucu(txtArama, "Kuyruk no veya model ara...");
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
        ustPanel.add(UiTema.kartPanel("Uçak Bilgileri", formPanel), BorderLayout.CENTER);
        ustPanel.add(toolbar, BorderLayout.SOUTH);
        add(ustPanel, BorderLayout.NORTH);

        // Tablo
        tableModel = new DefaultTableModel(
                new String[]{"ID", "Kuyruk No", "Model", "Koltuk Kapasitesi", "Kargo Kapasitesi (kg)"}, 0) {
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
            List<Ucak> liste = ucakDAO.ara(txtArama.getText());
            tableModel.setRowCount(0);
            for (Ucak u : liste) {
                tableModel.addRow(new Object[]{
                        u.getId(), u.getKuyrukNo(), u.getModel(),
                        u.getKoltukKapasitesi(), u.getMaxKargoKapasitesiKg()
                });
            }
            seciliId = null;
        } catch (SQLException ex) {
            hataGoster("Uçaklar yüklenirken hata oluştu:\n" + ex.getMessage());
        }
    }

    private void seciliSatiriFormaDoldur() {
        int row = table.getSelectedRow();
        if (row >= 0) {
            seciliId = (Integer) tableModel.getValueAt(row, 0);
            txtKuyrukNo.setText(String.valueOf(tableModel.getValueAt(row, 1)));
            txtModel.setText(String.valueOf(tableModel.getValueAt(row, 2)));
            txtKoltuk.setText(String.valueOf(tableModel.getValueAt(row, 3)));
            txtMaxKargo.setText(String.valueOf(tableModel.getValueAt(row, 4)));
        }
    }

    private void ekle() {
        Ucak u = formdanOku(false);
        if (u == null) {
            return;
        }
        try {
            ucakDAO.ekle(u);
            verileriYukle();
            formuTemizle();
            JOptionPane.showMessageDialog(this, "Uçak başarıyla eklendi.", "Bilgi", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Uçak eklenemedi:\n" + ex.getMessage());
        }
    }

    private void guncelle() {
        if (seciliId == null) {
            uyariGoster("Lütfen güncellemek için tablodan bir uçak seçin.");
            return;
        }
        Ucak u = formdanOku(true);
        if (u == null) {
            return;
        }
        try {
            ucakDAO.guncelle(u);
            verileriYukle();
            formuTemizle();
            JOptionPane.showMessageDialog(this, "Uçak başarıyla güncellendi.", "Bilgi", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Uçak güncellenemedi:\n" + ex.getMessage());
        }
    }

    private void sil() {
        if (seciliId == null) {
            uyariGoster("Lütfen silmek için tablodan bir uçak seçin.");
            return;
        }
        int onay = JOptionPane.showConfirmDialog(this,
                "Seçili uçağı silmek istediğinize emin misiniz?",
                "Silme Onayı", JOptionPane.YES_NO_OPTION);
        if (onay != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            ucakDAO.sil(seciliId);
            verileriYukle();
            formuTemizle();
            JOptionPane.showMessageDialog(this, "Uçak silindi.", "Bilgi", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Uçak silinemedi (uçuşlara bağlı olabilir):\n" + ex.getMessage());
        }
    }

    private Ucak formdanOku(boolean guncelleme) {
        String kuyrukNo = txtKuyrukNo.getText().trim().toUpperCase();
        String model = txtModel.getText().trim();
        String koltukStr = txtKoltuk.getText().trim();
        String maxKargoStr = txtMaxKargo.getText().trim().replace(',', '.');

        if (kuyrukNo.isEmpty() || model.isEmpty() || koltukStr.isEmpty() || maxKargoStr.isEmpty()) {
            uyariGoster("Tüm alanlar zorunludur.");
            return null;
        }
        if (!ValidationUtil.gecerliKuyrukNo(kuyrukNo)) {
            uyariGoster("Kuyruk numarası 3–20 karakter olmalı; en az bir harf, rakam ve tire içerebilir (örn: TC-JRA).");
            return null;
        }
        if (model.length() > 60) {
            uyariGoster("Uçak modeli en fazla 60 karakter olabilir.");
            return null;
        }

        int koltuk;
        BigDecimal maxKargo;
        try {
            koltuk = Integer.parseInt(koltukStr);
            maxKargo = new BigDecimal(maxKargoStr);
        } catch (NumberFormatException ex) {
            uyariGoster("Koltuk kapasitesi tam sayı, maksimum kargo kapasitesi geçerli bir sayı olmalıdır.");
            return null;
        }

        if (koltuk < ValidationUtil.MIN_KOLTUK_KAPASITE || koltuk > ValidationUtil.MAX_KOLTUK_KAPASITE) {
            uyariGoster("Koltuk kapasitesi 1 ile 850 arasında olmalıdır.");
            return null;
        }
        if (maxKargo.compareTo(ValidationUtil.MIN_KARGO_KAPASITE_KG) < 0
                || maxKargo.compareTo(ValidationUtil.MAX_KARGO_KAPASITE_KG) > 0) {
            uyariGoster("Maksimum kargo kapasitesi 50 kg ile 250.000 kg arasında olmalıdır.");
            return null;
        }

        Ucak u = new Ucak();
        if (guncelleme) {
            u.setId(seciliId);
        }
        u.setKuyrukNo(kuyrukNo);
        u.setModel(model);
        u.setKoltukKapasitesi(koltuk);
        u.setMaxKargoKapasitesiKg(maxKargo);
        return u;
    }

    private void formuTemizle() {
        seciliId = null;
        txtKuyrukNo.setText("");
        txtModel.setText("");
        txtKoltuk.setText("");
        txtMaxKargo.setText("");
        table.clearSelection();
    }

    private void uyariGoster(String mesaj) {
        JOptionPane.showMessageDialog(this, mesaj, "Uyarı", JOptionPane.WARNING_MESSAGE);
    }

    private void hataGoster(String mesaj) {
        JOptionPane.showMessageDialog(this, mesaj, "Hata", JOptionPane.ERROR_MESSAGE);
    }
}
