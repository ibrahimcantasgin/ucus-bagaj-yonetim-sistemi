package com.ucusyonetim.ui.panels;

import com.ucusyonetim.dao.KullaniciDAO;
import com.ucusyonetim.dao.YolcuDAO;
import com.ucusyonetim.model.Kullanici;
import com.ucusyonetim.model.Yolcu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class YolcuPanel extends JPanel {

    private final YolcuDAO yolcuDAO = new YolcuDAO();
    private final KullaniciDAO kullaniciDAO = new KullaniciDAO();

    private final DefaultTableModel tableModel;
    private final JTable table;

    private final JComboBox<KullaniciSecenek> cmbKullanici = new JComboBox<>();
    private final JTextField txtTc = new JTextField(14);
    private final JTextField txtAd = new JTextField(16);
    private final JTextField txtSoyad = new JTextField(16);
    private final JTextField txtTelefon = new JTextField(16);
    private final JTextField txtEmail = new JTextField(20);
    private final JTextField txtArama = new JTextField(16);

    private List<Yolcu> yolcuListesi = new ArrayList<>();
    private Integer seciliId = null;

    private static class KullaniciSecenek {
        private final Integer id;
        private final String etiket;

        KullaniciSecenek(Integer id, String etiket) {
            this.id = id;
            this.etiket = etiket;
        }

        public Integer getId() {
            return id;
        }

        @Override
        public String toString() {
            return etiket;
        }
    }

    public YolcuPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        // Form Paneli
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createTitledBorder("Yolcu Bilgileri"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        formPanel.add(new JLabel("TC Kimlik No (11 Hane):"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.25;
        formPanel.add(txtTc, gbc);

        gbc.gridx = 2; gbc.weightx = 0;
        formPanel.add(new JLabel("Ad:"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.25;
        formPanel.add(txtAd, gbc);

        gbc.gridx = 4; gbc.weightx = 0;
        formPanel.add(new JLabel("Soyad:"), gbc);
        gbc.gridx = 5; gbc.weightx = 0.25;
        formPanel.add(txtSoyad, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        formPanel.add(new JLabel("Telefon:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.25;
        formPanel.add(txtTelefon, gbc);

        gbc.gridx = 2; gbc.weightx = 0;
        formPanel.add(new JLabel("E-posta:"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.25;
        formPanel.add(txtEmail, gbc);

        gbc.gridx = 4; gbc.weightx = 0;
        formPanel.add(new JLabel("Bağlı Kullanıcı:"), gbc);
        gbc.gridx = 5; gbc.weightx = 0.25;
        formPanel.add(cmbKullanici, gbc);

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
        aramaPanel.add(new JLabel("Ara (TC / Ad Soyad / E-posta):"));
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
                new String[]{"ID", "Kullanıcı ID", "TC Kimlik No", "Ad", "Soyad", "Telefon", "E-posta"}, 0) {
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
            List<Kullanici> kullanicilar = kullaniciDAO.yolcuKullanicilariniGetir();
            cmbKullanici.removeAllItems();
            cmbKullanici.addItem(new KullaniciSecenek(null, "-- Kullanıcı Bağlı Değil --"));
            for (Kullanici k : kullanicilar) {
                cmbKullanici.addItem(new KullaniciSecenek(k.getId(), k.getKullaniciAdi() + " (" + k.getAdSoyad() + ")"));
            }

            yolcuListesi = yolcuDAO.ara(txtArama.getText());
            tableModel.setRowCount(0);
            for (Yolcu y : yolcuListesi) {
                tableModel.addRow(new Object[]{
                        y.getId(),
                        y.getKullaniciId() != null ? y.getKullaniciId() : "-",
                        y.getTcKimlikNo(),
                        y.getAd(),
                        y.getSoyad(),
                        y.getTelefon() != null ? y.getTelefon() : "",
                        y.getEmail() != null ? y.getEmail() : ""
                });
            }
        } catch (SQLException ex) {
            hataGoster("Yolcular yüklenirken hata oluştu:\n" + ex.getMessage());
        }
    }

    private void seciliSatiriFormaDoldur() {
        int row = table.getSelectedRow();
        if (row >= 0 && row < yolcuListesi.size()) {
            Yolcu y = yolcuListesi.get(row);
            seciliId = y.getId();
            txtTc.setText(y.getTcKimlikNo());
            txtAd.setText(y.getAd());
            txtSoyad.setText(y.getSoyad());
            txtTelefon.setText(y.getTelefon() != null ? y.getTelefon() : "");
            txtEmail.setText(y.getEmail() != null ? y.getEmail() : "");
            kullaniciSec(y.getKullaniciId());
        }
    }

    private void kullaniciSec(Integer kullaniciId) {
        for (int i = 0; i < cmbKullanici.getItemCount(); i++) {
            Integer itemId = cmbKullanici.getItemAt(i).getId();
            if ((kullaniciId == null && itemId == null) || (kullaniciId != null && kullaniciId.equals(itemId))) {
                cmbKullanici.setSelectedIndex(i);
                return;
            }
        }
    }

    private void ekle() {
        Yolcu y = formdanOku(false);
        if (y == null) {
            return;
        }
        try {
            yolcuDAO.ekle(y);
            verileriYukle();
            formuTemizle();
            JOptionPane.showMessageDialog(this, "Yolcu başarıyla eklendi.", "Bilgi", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Yolcu eklenemedi:\n" + ex.getMessage());
        }
    }

    private void guncelle() {
        if (seciliId == null) {
            uyariGoster("Lütfen güncellemek için tablodan bir yolcu seçin.");
            return;
        }
        Yolcu y = formdanOku(true);
        if (y == null) {
            return;
        }
        try {
            yolcuDAO.guncelle(y);
            verileriYukle();
            formuTemizle();
            JOptionPane.showMessageDialog(this, "Yolcu başarıyla güncellendi.", "Bilgi", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Yolcu güncellenemedi:\n" + ex.getMessage());
        }
    }

    private void sil() {
        if (seciliId == null) {
            uyariGoster("Lütfen silmek için tablodan bir yolcu seçin.");
            return;
        }
        int onay = JOptionPane.showConfirmDialog(this,
                "Seçili yolcuyu silmek istediğinize emin misiniz? (Bağlı bilet ve bagajlar da silinecektir.)",
                "Silme Onayı", JOptionPane.YES_NO_OPTION);
        if (onay != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            yolcuDAO.sil(seciliId);
            verileriYukle();
            formuTemizle();
            JOptionPane.showMessageDialog(this, "Yolcu silindi.", "Bilgi", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Yolcu silinemedi:\n" + ex.getMessage());
        }
    }

    private Yolcu formdanOku(boolean guncelleme) {
        String tc = txtTc.getText().trim();
        String ad = txtAd.getText().trim();
        String soyad = txtSoyad.getText().trim();

        if (!tc.matches("\\d{11}")) {
            uyariGoster("TC Kimlik No 11 haneli rakamlardan oluşmalıdır.");
            return null;
        }
        if (ad.isEmpty() || soyad.isEmpty()) {
            uyariGoster("Ad ve soyad alanları zorunludur.");
            return null;
        }

        KullaniciSecenek seciliKullanici = (KullaniciSecenek) cmbKullanici.getSelectedItem();

        Yolcu y = new Yolcu();
        if (guncelleme) {
            y.setId(seciliId);
        }
        y.setKullaniciId(seciliKullanici != null ? seciliKullanici.getId() : null);
        y.setTcKimlikNo(tc);
        y.setAd(ad);
        y.setSoyad(soyad);
        y.setTelefon(txtTelefon.getText().trim());
        y.setEmail(txtEmail.getText().trim());
        return y;
    }

    private void formuTemizle() {
        seciliId = null;
        txtTc.setText("");
        txtAd.setText("");
        txtSoyad.setText("");
        txtTelefon.setText("");
        txtEmail.setText("");
        if (cmbKullanici.getItemCount() > 0) {
            cmbKullanici.setSelectedIndex(0);
        }
        table.clearSelection();
    }

    private void uyariGoster(String mesaj) {
        JOptionPane.showMessageDialog(this, mesaj, "Uyarı", JOptionPane.WARNING_MESSAGE);
    }

    private void hataGoster(String mesaj) {
        JOptionPane.showMessageDialog(this, mesaj, "Hata", JOptionPane.ERROR_MESSAGE);
    }
}
