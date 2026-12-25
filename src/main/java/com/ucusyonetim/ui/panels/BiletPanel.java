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
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class BiletPanel extends JPanel {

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
    private final JComboBox<String> cmbDurum = new JComboBox<>(new String[]{"ONAYLI", "IPTAL"});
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
        gbc.gridx = 3; gbc.weightx = 0.15;
        formPanel.add(txtKoltukNo, gbc);

        gbc.gridx = 4; gbc.weightx = 0;
        formPanel.add(new JLabel("Bilet Durumu:"), gbc);
        gbc.gridx = 5; gbc.weightx = 0.2;
        formPanel.add(cmbDurum, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        formPanel.add(new JLabel("Uçuş:"), gbc);
        gbc.gridx = 1; gbc.gridwidth = 2; gbc.weightx = 0.45;
        formPanel.add(cmbUcus, gbc);

        gbc.gridx = 3; gbc.gridwidth = 1; gbc.weightx = 0;
        formPanel.add(new JLabel("Yolcu:"), gbc);
        gbc.gridx = 4; gbc.gridwidth = 2; gbc.weightx = 0.45;
        formPanel.add(cmbYolcu, gbc);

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
                new String[]{"ID", "PNR Kodu", "Uçuş Kodu", "Güzergah", "Yolcu Ad Soyad", "TC Kimlik No", "Koltuk No", "Bilet Durumu"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(26);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                seciliSatiriFormaDoldur();
            }
        });

        add(new JScrollPane(table), BorderLayout.CENTER);

        btnPnrUret.addActionListener(e -> txtPnr.setText(rastgelePnrUret()));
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
                tableModel.addRow(new Object[]{
                        b.getId(), b.getPnrKodu(), b.getUcusKodu(), b.getGuzergah(),
                        b.getYolcuAdSoyad(), b.getYolcuTc(), b.getKoltukNo(), b.getBiletDurumu()
                });
            }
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
            biletDAO.ekle(b);
            verileriYukle();
            formuTemizle();
            degisikligiBildir();
            JOptionPane.showMessageDialog(this, "Bilet başarıyla eklendi.", "Bilgi", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Bilet eklenemedi:\n" + ex.getMessage());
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

        Bilet b = new Bilet();
        if (guncelleme) {
            b.setId(seciliId);
        }
        b.setPnrKodu(pnr);
        b.setUcusId(ucus.getId());
        b.setYolcuId(yolcu.getId());
        b.setKoltukNo(koltuk);
        b.setBiletDurumu(durum);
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
