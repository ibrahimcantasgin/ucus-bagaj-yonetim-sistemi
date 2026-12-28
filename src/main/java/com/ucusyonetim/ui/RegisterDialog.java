package com.ucusyonetim.ui;

import com.ucusyonetim.dao.KullaniciDAO;
import com.ucusyonetim.model.Kullanici;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.SQLException;

/**
 * Giriş ekranından açılan Yeni Yolcu Kaydı (Kayıt Ol) penceresi.
 * Tek transaction içinde hem kullanicilar (YOLCU) hem yolcular kaydını oluşturur.
 */
public class RegisterDialog extends JDialog {

    private final KullaniciDAO kullaniciDAO = new KullaniciDAO();

    private final JTextField txtKullaniciAdi = new JTextField(18);
    private final JPasswordField txtSifre = new JPasswordField(18);
    private final JPasswordField txtSifreTekrar = new JPasswordField(18);
    private final JTextField txtTc = new JTextField(18);
    private final JTextField txtAd = new JTextField(18);
    private final JTextField txtSoyad = new JTextField(18);
    private final JTextField txtTelefon = new JTextField(18);
    private final JTextField txtEmail = new JTextField(18);

    private Kullanici olusturulanKullanici = null;

    public RegisterDialog(Frame owner) {
        super(owner, "Yeni Yolcu Kaydı", true);
        setSize(450, 445);
        setResizable(false);
        setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(UiTema.CANVAS_BG);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UiTema.NAVY);
        header.setBorder(new EmptyBorder(14, 20, 14, 20));
        JLabel lblBaslik = new JLabel("Yeni Yolcu Hesabı Oluştur", SwingConstants.CENTER);
        lblBaslik.setFont(lblBaslik.getFont().deriveFont(Font.BOLD, 15.5f));
        lblBaslik.setForeground(Color.WHITE);
        header.add(lblBaslik, BorderLayout.CENTER);
        root.add(header, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(UiTema.CARD_BG);
        form.setBorder(new EmptyBorder(12, 18, 12, 18));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        UiTema.yerTutucu(txtTc, "11 haneli TC kimlik numarası");

        int row = 0;
        ekleSatir(form, gbc, row++, "Kullanıcı Adı *:", txtKullaniciAdi);
        ekleSatir(form, gbc, row++, "Şifre *:", txtSifre);
        ekleSatir(form, gbc, row++, "Şifre Tekrar *:", txtSifreTekrar);
        ekleSatir(form, gbc, row++, "TC Kimlik No *:", txtTc);
        ekleSatir(form, gbc, row++, "Ad *:", txtAd);
        ekleSatir(form, gbc, row++, "Soyad *:", txtSoyad);
        ekleSatir(form, gbc, row++, "Telefon:", txtTelefon);
        ekleSatir(form, gbc, row, "E-posta:", txtEmail);

        JPanel formWrapper = new JPanel(new BorderLayout());
        formWrapper.setOpaque(false);
        formWrapper.setBorder(new EmptyBorder(4, 16, 0, 16));
        formWrapper.add(UiTema.kartPanel(null, form), BorderLayout.CENTER);
        root.add(formWrapper, BorderLayout.CENTER);

        JPanel butonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 8));
        butonPanel.setOpaque(false);
        butonPanel.setBorder(new EmptyBorder(0, 16, 6, 16));
        JButton btnIptal = new JButton("İptal");
        JButton btnKayitOl = new JButton("Kayıt Ol");
        UiTema.birincilButon(btnKayitOl);
        butonPanel.add(btnIptal);
        butonPanel.add(btnKayitOl);
        root.add(butonPanel, BorderLayout.SOUTH);

        setContentPane(root);
        getRootPane().setDefaultButton(btnKayitOl);

        btnIptal.addActionListener(e -> dispose());
        btnKayitOl.addActionListener(e -> kayitIslemi());
    }

    private void ekleSatir(JPanel panel, GridBagConstraints gbc, int row, String etiket, JComponent alan) {
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        panel.add(new JLabel(etiket), gbc);
        gbc.gridx = 1; gbc.weightx = 1.0;
        panel.add(alan, gbc);
    }

    private void kayitIslemi() {
        String kullaniciAdi = txtKullaniciAdi.getText().trim();
        String sifre = new String(txtSifre.getPassword());
        String sifreTekrar = new String(txtSifreTekrar.getPassword());
        String tc = txtTc.getText().trim();
        String ad = txtAd.getText().trim();
        String soyad = txtSoyad.getText().trim();
        String telefon = txtTelefon.getText().trim();
        String email = txtEmail.getText().trim();

        if (kullaniciAdi.isEmpty() || sifre.isEmpty() || ad.isEmpty() || soyad.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Kullanıcı adı, şifre, ad ve soyad alanları zorunludur.",
                    "Uyarı", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!sifre.equals(sifreTekrar)) {
            JOptionPane.showMessageDialog(this,
                    "Girilen şifreler birbiriyle eşleşmiyor!",
                    "Uyarı", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!tc.matches("\\d{11}")) {
            JOptionPane.showMessageDialog(this,
                    "TC Kimlik No 11 haneli rakamlardan oluşmalıdır.",
                    "Uyarı", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            olusturulanKullanici = kullaniciDAO.yolcuKayitOl(
                    kullaniciAdi, sifre, tc, ad, soyad, telefon, email
            );
            JOptionPane.showMessageDialog(this,
                    "Yolcu hesabınız başarıyla oluşturuldu!\nKullanıcı Adı: " + kullaniciAdi,
                    "Kayıt Başarılı", JOptionPane.INFORMATION_MESSAGE);
            dispose();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Kayıt oluşturulamadı (kullanıcı adı veya TC Kimlik No zaten kayıtlı olabilir):\n" + ex.getMessage(),
                    "Kayıt Hatası", JOptionPane.ERROR_MESSAGE);
        }
    }

    public Kullanici getOlusturulanKullanici() {
        return olusturulanKullanici;
    }
}
