package com.ucusyonetim.ui.panels;

import com.ucusyonetim.dao.KullaniciDAO;
import com.ucusyonetim.dao.YolcuDAO;
import com.ucusyonetim.model.Kullanici;
import com.ucusyonetim.model.Yolcu;
import com.ucusyonetim.ui.UiTema;
import com.ucusyonetim.util.ValidationUtil;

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
    private final Runnable onPassengerChanged;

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
    private String seciliOrijinalTc = null;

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
        this(null);
    }

    public YolcuPanel(Runnable onPassengerChanged) {
        this.onPassengerChanged = onPassengerChanged;
        setLayout(new BorderLayout(10, 10));
        setBackground(UiTema.CANVAS_BG);
        setBorder(new EmptyBorder(10, 6, 4, 6));

        // Form Paneli
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        UiTema.yerTutucu(txtTc, "11 haneli geçerli TC");
        UiTema.yerTutucu(txtTelefon, "0532 111 22 33");
        UiTema.yerTutucu(txtEmail, "ad.soyad@ornek.com");

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        formPanel.add(new JLabel("TC Kimlik No *:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.25;
        formPanel.add(txtTc, gbc);

        gbc.gridx = 2; gbc.weightx = 0;
        formPanel.add(new JLabel("Ad *:"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.25;
        formPanel.add(txtAd, gbc);

        gbc.gridx = 4; gbc.weightx = 0;
        formPanel.add(new JLabel("Soyad *:"), gbc);
        gbc.gridx = 5; gbc.weightx = 0.25;
        formPanel.add(txtSoyad, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        formPanel.add(new JLabel("Telefon *:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.25;
        formPanel.add(txtTelefon, gbc);

        gbc.gridx = 2; gbc.weightx = 0;
        formPanel.add(new JLabel("E-posta *:"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.25;
        formPanel.add(txtEmail, gbc);

        gbc.gridx = 4; gbc.weightx = 0;
        formPanel.add(new JLabel("Bağlı Hesap:"), gbc);
        gbc.gridx = 5; gbc.weightx = 0.25;
        formPanel.add(cmbKullanici, gbc);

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
        UiTema.yerTutucu(txtArama, "TC, ad soyad veya e-posta ara...");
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
        ustPanel.add(UiTema.kartPanel("Yolcu Bilgileri", formPanel), BorderLayout.CENTER);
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
            uygunKullanicilariYukle(null);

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
            seciliId = null;
            seciliOrijinalTc = null;
        } catch (SQLException ex) {
            hataGoster("Yolcular yüklenirken hata oluştu:\n" + ex.getMessage());
        }
    }

    private void uygunKullanicilariYukle(Integer dahilEdilecekKullaniciId) throws SQLException {
        List<Kullanici> kullanicilar = kullaniciDAO.uygunYolcuKullanicilariniGetir(dahilEdilecekKullaniciId);
        cmbKullanici.removeAllItems();
        cmbKullanici.addItem(new KullaniciSecenek(null, "Hesap Bağlı Değil (Gişe Yolcusu)"));
        for (Kullanici k : kullanicilar) {
            cmbKullanici.addItem(new KullaniciSecenek(k.getId(), k.getKullaniciAdi() + " (" + k.getAdSoyad() + ")"));
        }
    }

    private void seciliSatiriFormaDoldur() {
        int row = table.getSelectedRow();
        if (row >= 0 && row < yolcuListesi.size()) {
            Yolcu y = yolcuListesi.get(row);
            seciliId = y.getId();
            seciliOrijinalTc = y.getTcKimlikNo();
            txtTc.setText(y.getTcKimlikNo());
            txtAd.setText(y.getAd());
            txtSoyad.setText(y.getSoyad());
            txtTelefon.setText(y.getTelefon() != null ? y.getTelefon() : "");
            txtEmail.setText(y.getEmail() != null ? y.getEmail() : "");
            try {
                uygunKullanicilariYukle(y.getKullaniciId());
            } catch (SQLException ignored) {
            }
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
            degisikligiBildir();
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
            degisikligiBildir();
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
                "Seçili yolcuyu silmek istediğinize emin misiniz?\n(Bileti bulunan yolcular veri bütünlüğü gereği silinemez.)",
                "Silme Onayı", JOptionPane.YES_NO_OPTION);
        if (onay != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            yolcuDAO.sil(seciliId);
            verileriYukle();
            formuTemizle();
            degisikligiBildir();
            JOptionPane.showMessageDialog(this, "Yolcu silindi.", "Bilgi", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Yolcu silinemedi (mevcut/geçmiş bileti bulunuyor olabilir):\n" + ex.getMessage());
        }
    }

    private Yolcu formdanOku(boolean guncelleme) {
        String tc = txtTc.getText().trim();
        String ad = txtAd.getText().trim();
        String soyad = txtSoyad.getText().trim();
        String telefon = txtTelefon.getText().trim();
        String email = txtEmail.getText().trim();

        boolean tcDegisti = !guncelleme || seciliOrijinalTc == null || !seciliOrijinalTc.equals(tc);
        if (tcDegisti && !ValidationUtil.gecerliTcKimlikNo(tc)) {
            uyariGoster("Geçerli bir 11 haneli TC Kimlik Numarası giriniz (0 ile başlayamaz, son hane çift ve kontrol basamakları doğru olmalıdır; örn: 10000000146).");
            return null;
        }
        if (!ValidationUtil.gecerliAdVeyaSoyad(ad) || !ValidationUtil.gecerliAdVeyaSoyad(soyad)) {
            uyariGoster("Ad ve soyad en az 2 karakter olmalı ve yalnızca harflerden oluşmalıdır.");
            return null;
        }
        if (!ValidationUtil.gecerliTelefon(telefon)) {
            uyariGoster("Telefon numarası zorunludur ve geçerli biçimde girilmelidir (örn: 0532 111 22 33).");
            return null;
        }
        if (!ValidationUtil.gecerliEmail(email)) {
            uyariGoster("E-posta adresi zorunludur ve geçerli biçimde girilmelidir (örn: ad.soyad@ornek.com).");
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
        y.setTelefon(telefon);
        y.setEmail(email);
        return y;
    }

    private void degisikligiBildir() {
        if (onPassengerChanged != null) {
            onPassengerChanged.run();
        }
    }

    private void formuTemizle() {
        seciliId = null;
        seciliOrijinalTc = null;
        txtTc.setText("");
        txtAd.setText("");
        txtSoyad.setText("");
        txtTelefon.setText("");
        txtEmail.setText("");
        try {
            uygunKullanicilariYukle(null);
        } catch (SQLException ignored) {
        }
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
