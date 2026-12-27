package com.ucusyonetim.ui;

import com.ucusyonetim.dao.KullaniciDAO;
import com.ucusyonetim.model.Kullanici;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.SQLException;

public class LoginFrame extends JFrame {

    private final KullaniciDAO kullaniciDAO = new KullaniciDAO();

    private final JTextField txtKullaniciAdi = new JTextField(18);
    private final JPasswordField txtSifre = new JPasswordField(18);
    private final JButton btnGiris = new JButton("Giriş Yap");
    private final JButton btnKayitOl = new JButton("Yeni Yolcu Kaydı");

    public LoginFrame() {
        setTitle("Uluslararası Uçuş Operasyon ve Bagaj Yönetim Sistemi — Giriş");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(470, 365);
        setResizable(false);
        setLocationRelativeTo(null);

        JPanel rootPanel = new JPanel(new BorderLayout(12, 12));
        rootPanel.setBorder(new EmptyBorder(20, 28, 18, 28));

        // Başlık Alanı
        JPanel headerPanel = new JPanel(new GridLayout(2, 1, 2, 4));
        JLabel lblTitle = new JLabel("Uçuş Operasyon ve Bagaj Yönetimi", SwingConstants.CENTER);
        lblTitle.setFont(lblTitle.getFont().deriveFont(Font.BOLD, 18f));
        JLabel lblSub = new JLabel("Lütfen kullanıcı bilgileriniz ile giriş yapın", SwingConstants.CENTER);
        lblSub.setForeground(Color.GRAY);
        headerPanel.add(lblTitle);
        headerPanel.add(lblSub);
        rootPanel.add(headerPanel, BorderLayout.NORTH);

        // Form Alanı
        JPanel formPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 6, 8, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        formPanel.add(new JLabel("Kullanıcı Adı:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1.0;
        formPanel.add(txtKullaniciAdi, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        formPanel.add(new JLabel("Şifre:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1.0;
        formPanel.add(txtSifre, gbc);

        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 2;
        gbc.insets = new Insets(14, 6, 6, 6);
        JPanel actionPanel = new JPanel(new GridLayout(1, 2, 10, 0));
        btnGiris.setPreferredSize(new Dimension(150, 34));
        btnGiris.setFont(btnGiris.getFont().deriveFont(Font.BOLD, 13f));
        btnKayitOl.setPreferredSize(new Dimension(150, 34));
        actionPanel.add(btnGiris);
        actionPanel.add(btnKayitOl);
        formPanel.add(actionPanel, gbc);

        rootPanel.add(formPanel, BorderLayout.CENTER);

        // Demo Hesap İpucu
        JPanel footerPanel = new JPanel(new GridLayout(3, 1, 2, 2));
        footerPanel.setBorder(BorderFactory.createTitledBorder("Demo Hesap Bilgileri (3 Yetki Rolü — SHA-256)"));
        JLabel lblDemoAdmin = new JLabel("Kontrol Görevlisi (Admin): admin / 1234", SwingConstants.CENTER);
        JLabel lblDemoBagaj = new JLabel("Bagaj Personeli (Yer Hizmetleri): bagaj1 / 1234", SwingConstants.CENTER);
        JLabel lblDemoYolcu = new JLabel("Yolcu Hesapları: yolcu1 / 1234  |  yolcu2 / 1234", SwingConstants.CENTER);
        lblDemoAdmin.setFont(lblDemoAdmin.getFont().deriveFont(12f));
        lblDemoBagaj.setFont(lblDemoBagaj.getFont().deriveFont(12f));
        lblDemoYolcu.setFont(lblDemoYolcu.getFont().deriveFont(12f));
        footerPanel.add(lblDemoAdmin);
        footerPanel.add(lblDemoBagaj);
        footerPanel.add(lblDemoYolcu);
        rootPanel.add(footerPanel, BorderLayout.SOUTH);

        setContentPane(rootPanel);
        getRootPane().setDefaultButton(btnGiris);

        btnGiris.addActionListener(e -> girisIslemi());
        btnKayitOl.addActionListener(e -> kayitPenceresiAc());
    }

    private void kayitPenceresiAc() {
        RegisterDialog dialog = new RegisterDialog(this);
        dialog.setVisible(true);
        Kullanici yeniKullanici = dialog.getOlusturulanKullanici();
        if (yeniKullanici != null) {
            int secim = JOptionPane.showConfirmDialog(this,
                    "Yeni oluşturduğunuz hesapla hemen giriş yapmak ister misiniz?",
                    "Hemen Giriş Yap", JOptionPane.YES_NO_OPTION);
            if (secim == JOptionPane.YES_OPTION) {
                PassengerDashboardFrame passengerFrame = new PassengerDashboardFrame(yeniKullanici);
                passengerFrame.setVisible(true);
                dispose();
            } else {
                txtKullaniciAdi.setText(yeniKullanici.getKullaniciAdi());
                txtSifre.setText("");
                txtSifre.requestFocus();
            }
        }
    }

    private void girisIslemi() {
        String kullaniciAdi = txtKullaniciAdi.getText().trim();
        String sifre = new String(txtSifre.getPassword());

        if (kullaniciAdi.isEmpty() || sifre.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Kullanıcı adı ve şifre boş bırakılamaz.",
                    "Uyarı", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            Kullanici kullanici = kullaniciDAO.girisYap(kullaniciAdi, sifre);
            if (kullanici == null) {
                JOptionPane.showMessageDialog(this,
                        "Geçersiz kullanıcı adı veya şifre!",
                        "Giriş Başarısız", JOptionPane.ERROR_MESSAGE);
                txtSifre.setText("");
                txtSifre.requestFocus();
                return;
            }

            if (kullanici.isKontrolGorevlisi()) {
                AdminDashboardFrame adminFrame = new AdminDashboardFrame(kullanici);
                adminFrame.setVisible(true);
                dispose();
            } else if (kullanici.isBagajPersoneli()) {
                BaggageStaffDashboardFrame staffFrame = new BaggageStaffDashboardFrame(kullanici);
                staffFrame.setVisible(true);
                dispose();
            } else if (kullanici.isYolcu()) {
                PassengerDashboardFrame passengerFrame = new PassengerDashboardFrame(kullanici);
                passengerFrame.setVisible(true);
                dispose();
            } else {
                JOptionPane.showMessageDialog(this,
                        "Tanımsız kullanıcı rolü: " + kullanici.getRol(),
                        "Hata", JOptionPane.ERROR_MESSAGE);
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Veritabanı bağlantı hatası:\n" + ex.getMessage(),
                    "Hata", JOptionPane.ERROR_MESSAGE);
        }
    }
}
