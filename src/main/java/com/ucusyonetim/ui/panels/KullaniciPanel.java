package com.ucusyonetim.ui.panels;

import com.ucusyonetim.dao.KullaniciDAO;
import com.ucusyonetim.model.Kullanici;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class KullaniciPanel extends JPanel {

    private static final DateTimeFormatter ZAMAN_FORMATI = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final KullaniciDAO kullaniciDAO = new KullaniciDAO();
    private final int aktifKullaniciId;
    private final Runnable onUserChanged;

    private final DefaultTableModel tableModel;
    private final JTable table;

    private final JTextField txtKullaniciAdi = new JTextField(16);
    private final JPasswordField txtSifre = new JPasswordField(16);
    private final JTextField txtAdSoyad = new JTextField(20);
    private final JComboBox<String> cmbRol = new JComboBox<>(new String[]{"YOLCU", "BAGAJ_PERSONELI", "KONTROL_GOREVLISI"});
    private final JLabel lblBilgi = new JLabel(" ");
    private final JTextField txtArama = new JTextField(16);

    private List<Kullanici> kullaniciListesi = new ArrayList<>();
    private Integer seciliId = null;

    public KullaniciPanel(int aktifKullaniciId, Runnable onUserChanged) {
        this.aktifKullaniciId = aktifKullaniciId;
        this.onUserChanged = onUserChanged;

        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        // Form Paneli
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createTitledBorder(
                "Kullanıcı Bilgileri (3NF: Bağlı Yolcu Hesaplarının Ad-Soyad Bilgisi Yolcular Tablosundan Okunur)"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        formPanel.add(new JLabel("Kullanıcı Adı:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.25;
        formPanel.add(txtKullaniciAdi, gbc);

        gbc.gridx = 2; gbc.weightx = 0;
        formPanel.add(new JLabel("Şifre (SHA-256):"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.25;
        txtSifre.setToolTipText("Güncellemede şifreyi değiştirmek istemiyorsanız boş bırakabilirsiniz.");
        formPanel.add(txtSifre, gbc);

        gbc.gridx = 4; gbc.weightx = 0;
        formPanel.add(new JLabel("Rol:"), gbc);
        gbc.gridx = 5; gbc.weightx = 0.2;
        formPanel.add(cmbRol, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        formPanel.add(new JLabel("Ad Soyad:"), gbc);
        gbc.gridx = 1; gbc.gridwidth = 2; gbc.weightx = 0.45;
        formPanel.add(txtAdSoyad, gbc);

        gbc.gridx = 3; gbc.gridwidth = 3; gbc.weightx = 0.55;
        lblBilgi.setForeground(new Color(80, 95, 115));
        lblBilgi.setFont(lblBilgi.getFont().deriveFont(Font.ITALIC, 12f));
        formPanel.add(lblBilgi, gbc);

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
        aramaPanel.add(new JLabel("Ara (Kullanıcı Adı / Ad / Rol):"));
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
                new String[]{"ID", "Kullanıcı Adı", "Ad Soyad", "Rol", "Oluşturma Tarihi"}, 0) {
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
            kullaniciListesi = kullaniciDAO.ara(txtArama.getText());
            tableModel.setRowCount(0);
            for (Kullanici k : kullaniciListesi) {
                String tarih = (k.getOlusturmaTarihi() != null)
                        ? k.getOlusturmaTarihi().toLocalDateTime().format(ZAMAN_FORMATI)
                        : "-";
                tableModel.addRow(new Object[]{
                        k.getId(),
                        k.getKullaniciAdi(),
                        k.getAdSoyad(),
                        k.getRol(),
                        tarih
                });
            }
        } catch (SQLException ex) {
            hataGoster("Kullanıcılar yüklenirken hata oluştu:\n" + ex.getMessage());
        }
    }

    private void seciliSatiriFormaDoldur() {
        int row = table.getSelectedRow();
        if (row >= 0 && row < kullaniciListesi.size()) {
            Kullanici k = kullaniciListesi.get(row);
            seciliId = k.getId();
            txtKullaniciAdi.setText(k.getKullaniciAdi());
            txtSifre.setText("");
            txtAdSoyad.setText(k.getAdSoyad() != null ? k.getAdSoyad() : "");
            cmbRol.setSelectedItem(k.getRol());

            try {
                boolean bagliYolcu = k.isYolcu() && kullaniciDAO.yolcuProfiliBagliMi(k.getId());
                if (bagliYolcu) {
                    lblBilgi.setText("3NF: Ad-soyad Yolcular sekmesinden yönetilir. Şifreyi değiştirmek istemiyorsanız boş bırakın.");
                } else {
                    lblBilgi.setText("Şifreler SHA-256 özetli saklanır; güncellemede değiştirmek istemiyorsanız boş bırakın.");
                }
            } catch (SQLException ignored) {
                lblBilgi.setText("Şifreler SHA-256 özetli saklanır; güncellemede değiştirmek istemiyorsanız boş bırakın.");
            }
        }
    }

    private void ekle() {
        Kullanici k = formdanOku(false);
        if (k == null) {
            return;
        }
        try {
            kullaniciDAO.ekle(k);
            verileriYukle();
            formuTemizle();
            degisikligiBildir();
            JOptionPane.showMessageDialog(this, "Kullanıcı başarıyla eklendi.", "Bilgi", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Kullanıcı eklenemedi (kullanıcı adı zaten mevcut olabilir):\n" + ex.getMessage());
        }
    }

    private void guncelle() {
        if (seciliId == null) {
            uyariGoster("Lütfen güncellemek için tablodan bir kullanıcı seçin.");
            return;
        }
        Kullanici k = formdanOku(true);
        if (k == null) {
            return;
        }
        try {
            kullaniciDAO.guncelle(k);
            verileriYukle();
            formuTemizle();
            degisikligiBildir();
            JOptionPane.showMessageDialog(this, "Kullanıcı başarıyla güncellendi.", "Bilgi", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Kullanıcı güncellenemedi:\n" + ex.getMessage());
        }
    }

    private void sil() {
        if (seciliId == null) {
            uyariGoster("Lütfen silmek için tablodan bir kullanıcı seçin.");
            return;
        }
        if (seciliId == aktifKullaniciId) {
            uyariGoster("Oturum açmış olduğunuz kendi hesabınızı silemezsiniz.");
            return;
        }
        int onay = JOptionPane.showConfirmDialog(this,
                "Seçili kullanıcıyı silmek istediğinize emin misiniz?",
                "Silme Onayı", JOptionPane.YES_NO_OPTION);
        if (onay != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            kullaniciDAO.sil(seciliId);
            verileriYukle();
            formuTemizle();
            degisikligiBildir();
            JOptionPane.showMessageDialog(this, "Kullanıcı silindi.", "Bilgi", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Kullanıcı silinemedi:\n" + ex.getMessage());
        }
    }

    private Kullanici formdanOku(boolean guncelleme) {
        String kullaniciAdi = txtKullaniciAdi.getText().trim();
        String sifre = new String(txtSifre.getPassword());
        String adSoyad = txtAdSoyad.getText().trim();
        String rol = (String) cmbRol.getSelectedItem();

        if (kullaniciAdi.isEmpty() || (!guncelleme && sifre.isEmpty())) {
            uyariGoster(guncelleme
                    ? "Kullanıcı adı boş bırakılamaz."
                    : "Yeni kullanıcı eklerken kullanıcı adı ve şifre alanları zorunludur.");
            return null;
        }
        if (!"YOLCU".equals(rol) && adSoyad.isEmpty()) {
            uyariGoster("Kontrol Görevlisi ve Bagaj Personeli rolleri için Ad Soyad alanı zorunludur.");
            return null;
        }

        Kullanici k = new Kullanici();
        if (guncelleme) {
            k.setId(seciliId);
        }
        k.setKullaniciAdi(kullaniciAdi);
        k.setSifre(sifre);
        k.setAdSoyad(adSoyad);
        k.setRol(rol);
        return k;
    }

    private void degisikligiBildir() {
        if (onUserChanged != null) {
            onUserChanged.run();
        }
    }

    private void formuTemizle() {
        seciliId = null;
        txtKullaniciAdi.setText("");
        txtSifre.setText("");
        txtAdSoyad.setText("");
        cmbRol.setSelectedIndex(0);
        lblBilgi.setText(" ");
        table.clearSelection();
    }

    private void uyariGoster(String mesaj) {
        JOptionPane.showMessageDialog(this, mesaj, "Uyarı", JOptionPane.WARNING_MESSAGE);
    }

    private void hataGoster(String mesaj) {
        JOptionPane.showMessageDialog(this, mesaj, "Hata", JOptionPane.ERROR_MESSAGE);
    }
}
