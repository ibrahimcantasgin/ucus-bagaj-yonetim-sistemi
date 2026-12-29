package com.ucusyonetim.ui;

import com.ucusyonetim.dao.KullaniciDAO;
import com.ucusyonetim.model.Kullanici;
import com.ucusyonetim.util.SessionContext;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.sql.SQLException;

public class LoginFrame extends JFrame {

    private final KullaniciDAO kullaniciDAO = new KullaniciDAO();

    private final JTextField txtKullaniciAdi = new JTextField(18);
    private final JPasswordField txtSifre = new JPasswordField(18);
    private final JButton btnGiris = new JButton("Giriş Yap");
    private final JButton btnKayitOl = new JButton("Yeni Yolcu Kaydı");

    public LoginFrame() {
        SessionContext.temizle();
        setTitle("Uçuş Operasyon ve Bagaj Yönetimi — Giriş");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(470, 395);
        setResizable(false);
        setLocationRelativeTo(null);

        JPanel rootPanel = new JPanel(new BorderLayout());
        rootPanel.setBackground(UiTema.CANVAS_BG);

        // Üst Lacivert Başlık Şeridi
        JPanel headerPanel = new JPanel(new GridLayout(2, 1, 2, 3));
        headerPanel.setBackground(UiTema.NAVY);
        headerPanel.setBorder(new EmptyBorder(18, 24, 16, 24));
        JLabel lblTitle = new JLabel("Uçuş Operasyon ve Bagaj Yönetimi", SwingConstants.CENTER);
        lblTitle.setFont(lblTitle.getFont().deriveFont(Font.BOLD, 17f));
        lblTitle.setForeground(Color.WHITE);
        JLabel lblSub = new JLabel("Devam etmek için hesabınızla giriş yapın", SwingConstants.CENTER);
        lblSub.setFont(lblSub.getFont().deriveFont(Font.PLAIN, 12f));
        lblSub.setForeground(new Color(205, 222, 242));
        headerPanel.add(lblTitle);
        headerPanel.add(lblSub);
        rootPanel.add(headerPanel, BorderLayout.NORTH);

        // Orta Beyaz Kart
        JPanel bodyWrapper = new JPanel(new BorderLayout(0, 12));
        bodyWrapper.setOpaque(false);
        bodyWrapper.setBorder(new EmptyBorder(16, 24, 16, 24));

        JPanel formCard = new JPanel(new GridBagLayout());
        formCard.setBackground(UiTema.CARD_BG);
        formCard.setBorder(new CompoundBorder(
                new LineBorder(UiTema.CARD_BORDER, 1, true),
                new EmptyBorder(14, 18, 14, 18)
        ));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        UiTema.yerTutucu(txtKullaniciAdi, "Kullanıcı adınız");
        UiTema.yerTutucu(txtSifre, "Şifreniz");

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        formCard.add(new JLabel("Kullanıcı Adı:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1.0;
        formCard.add(txtKullaniciAdi, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        formCard.add(new JLabel("Şifre:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1.0;
        formCard.add(txtSifre, gbc);

        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 2;
        gbc.insets = new Insets(12, 6, 2, 6);
        JPanel actionPanel = new JPanel(new GridLayout(1, 2, 10, 0));
        actionPanel.setOpaque(false);
        btnGiris.setPreferredSize(new Dimension(150, 34));
        UiTema.birincilButon(btnGiris);
        btnKayitOl.setPreferredSize(new Dimension(150, 34));
        actionPanel.add(btnGiris);
        actionPanel.add(btnKayitOl);
        formCard.add(actionPanel, gbc);

        bodyWrapper.add(formCard, BorderLayout.CENTER);

        // Alt Demo Hesap Kartı (Sade)
        JPanel footerPanel = new JPanel(new GridLayout(3, 1, 2, 3));
        footerPanel.setBackground(new Color(236, 241, 248));
        footerPanel.setBorder(new CompoundBorder(
                new LineBorder(UiTema.CARD_BORDER, 1, true),
                new EmptyBorder(8, 12, 8, 12)
        ));
        JLabel lblDemoAdmin = new JLabel("Kontrol Görevlisi: admin / 1234", SwingConstants.CENTER);
        JLabel lblDemoBagaj = new JLabel("Bagaj Personeli: bagaj1 / 1234", SwingConstants.CENTER);
        JLabel lblDemoYolcu = new JLabel("Yolcu: yolcu1 / 1234   •   yolcu2 / 1234", SwingConstants.CENTER);
        for (JLabel l : new JLabel[]{lblDemoAdmin, lblDemoBagaj, lblDemoYolcu}) {
            l.setFont(l.getFont().deriveFont(Font.PLAIN, 11.5f));
            l.setForeground(UiTema.TEXT_DARK);
            footerPanel.add(l);
        }
        bodyWrapper.add(footerPanel, BorderLayout.SOUTH);

        rootPanel.add(bodyWrapper, BorderLayout.CENTER);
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
                SessionContext.setAktifKullaniciAdi(yeniKullanici.getKullaniciAdi());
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

            SessionContext.setAktifKullaniciAdi(kullanici.getKullaniciAdi());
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
