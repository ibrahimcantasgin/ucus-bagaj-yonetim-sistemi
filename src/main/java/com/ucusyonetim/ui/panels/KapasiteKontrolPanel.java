package com.ucusyonetim.ui.panels;

import com.ucusyonetim.config.DatabaseConnection;
import com.ucusyonetim.dao.UcusDAO;
import com.ucusyonetim.model.Ucus;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Types;
import java.util.List;

/**
 * Doğrudan PostgreSQL Stored Procedure (CALL sp_agirlik_kapasite_kontrol) test paneli.
 */
public class KapasiteKontrolPanel extends JPanel {

    private final UcusDAO ucusDAO = new UcusDAO();

    private final JComboBox<Ucus> cmbUcus = new JComboBox<>();
    private final JTextField txtTestAgirlik = new JTextField(12);

    private final JLabel lblMevcutYuk = new JLabel("-");
    private final JLabel lblMaxKapasite = new JLabel("-");
    private final JLabel lblSonucDurum = new JLabel("Henüz test çalıştırılmadı.");
    private final JLabel lblKalanKapasite = new JLabel("-");
    private final JLabel lblProsedureMesaj = new JLabel("-");
    private final JTextArea txtLog = new JTextArea(8, 50);

    public KapasiteKontrolPanel() {
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(16, 16, 16, 16));

        // Giriş Paneli
        JPanel inputPanel = new JPanel(new GridBagLayout());
        inputPanel.setBorder(BorderFactory.createTitledBorder("Stored Procedure Testi: CALL sp_agirlik_kapasite_kontrol(?, ?, ?, ?, ?)"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        inputPanel.add(new JLabel("Uçuş Seçin:"), gbc);
        gbc.gridx = 1; gbc.gridwidth = 3; gbc.weightx = 1.0;
        inputPanel.add(cmbUcus, gbc);

        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        inputPanel.add(new JLabel("Mevcut Kargo Yükü:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.4;
        lblMevcutYuk.setFont(lblMevcutYuk.getFont().deriveFont(Font.BOLD));
        inputPanel.add(lblMevcutYuk, gbc);

        gbc.gridx = 2; gbc.weightx = 0;
        inputPanel.add(new JLabel("Maksimum Kargo Kapasitesi:"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.4;
        lblMaxKapasite.setFont(lblMaxKapasite.getFont().deriveFont(Font.BOLD));
        inputPanel.add(lblMaxKapasite, gbc);

        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0;
        inputPanel.add(new JLabel("Test Ağırlığı (kg):"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.4;
        txtTestAgirlik.setText("25.00");
        inputPanel.add(txtTestAgirlik, gbc);

        JButton btnTestEt = new JButton("Kapasite Kontrolü Çalıştır");
        JButton btnYenile = new JButton("Uçuşları Yenile");
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btnPanel.add(btnTestEt);
        btnPanel.add(btnYenile);

        gbc.gridx = 2; gbc.gridwidth = 2; gbc.weightx = 0.6;
        inputPanel.add(btnPanel, gbc);

        add(inputPanel, BorderLayout.NORTH);

        // Sonuç Paneli
        JPanel resultPanel = new JPanel(new GridBagLayout());
        resultPanel.setBorder(BorderFactory.createTitledBorder("Stored Procedure Çıktı Parametreleri (INOUT)"));
        GridBagConstraints rgbc = new GridBagConstraints();
        rgbc.insets = new Insets(8, 10, 8, 10);
        rgbc.anchor = GridBagConstraints.WEST;
        rgbc.fill = GridBagConstraints.HORIZONTAL;

        lblSonucDurum.setFont(lblSonucDurum.getFont().deriveFont(Font.BOLD, 15f));
        lblKalanKapasite.setFont(lblKalanKapasite.getFont().deriveFont(Font.BOLD, 14f));
        lblProsedureMesaj.setFont(lblProsedureMesaj.getFont().deriveFont(Font.PLAIN, 14f));

        rgbc.gridx = 0; rgbc.gridy = 0; rgbc.weightx = 0;
        resultPanel.add(new JLabel("p_onay (BOOLEAN):"), rgbc);
        rgbc.gridx = 1; rgbc.weightx = 1.0;
        resultPanel.add(lblSonucDurum, rgbc);

        rgbc.gridx = 0; rgbc.gridy = 1; rgbc.weightx = 0;
        resultPanel.add(new JLabel("p_kalan_kapasite (NUMERIC):"), rgbc);
        rgbc.gridx = 1; rgbc.weightx = 1.0;
        resultPanel.add(lblKalanKapasite, rgbc);

        rgbc.gridx = 0; rgbc.gridy = 2; rgbc.weightx = 0;
        resultPanel.add(new JLabel("p_mesaj (TEXT):"), rgbc);
        rgbc.gridx = 1; rgbc.weightx = 1.0;
        resultPanel.add(lblProsedureMesaj, rgbc);

        txtLog.setEditable(false);
        txtLog.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));

        JPanel centerPanel = new JPanel(new BorderLayout(10, 10));
        centerPanel.add(resultPanel, BorderLayout.NORTH);
        JScrollPane logScroll = new JScrollPane(txtLog);
        logScroll.setBorder(BorderFactory.createTitledBorder("Çağrı Geçmişi"));
        centerPanel.add(logScroll, BorderLayout.CENTER);
        add(centerPanel, BorderLayout.CENTER);

        cmbUcus.addActionListener(e -> seciliUcusBilgisiniGoster());
        btnTestEt.addActionListener(e -> proseduruCalistir());
        btnYenile.addActionListener(e -> verileriYukle());

        verileriYukle();
    }

    public void verileriYukle() {
        try {
            Ucus oncekiSecim = (Ucus) cmbUcus.getSelectedItem();
            Integer oncekiId = oncekiSecim != null ? oncekiSecim.getId() : null;

            List<Ucus> ucuslar = ucusDAO.tumunuGetir();
            cmbUcus.removeAllItems();
            int secilecekIndex = 0;
            for (int i = 0; i < ucuslar.size(); i++) {
                Ucus u = ucuslar.get(i);
                cmbUcus.addItem(u);
                if (oncekiId != null && oncekiId.equals(u.getId())) {
                    secilecekIndex = i;
                }
            }
            if (cmbUcus.getItemCount() > 0) {
                cmbUcus.setSelectedIndex(secilecekIndex);
            }
            seciliUcusBilgisiniGoster();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Uçuş listesi yüklenemedi:\n" + ex.getMessage(),
                    "Hata", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void seciliUcusBilgisiniGoster() {
        Ucus u = (Ucus) cmbUcus.getSelectedItem();
        if (u != null) {
            lblMevcutYuk.setText(u.getMevcutKargoYukuKg() + " kg");
            lblMaxKapasite.setText(u.getMaxKargoKapasitesiKg() + " kg");
        } else {
            lblMevcutYuk.setText("-");
            lblMaxKapasite.setText("-");
        }
    }

    private void proseduruCalistir() {
        Ucus ucus = (Ucus) cmbUcus.getSelectedItem();
        if (ucus == null) {
            JOptionPane.showMessageDialog(this, "Lütfen bir uçuş seçin.", "Uyarı", JOptionPane.WARNING_MESSAGE);
            return;
        }

        BigDecimal testAgirlik;
        try {
            testAgirlik = new BigDecimal(txtTestAgirlik.getText().trim().replace(',', '.'));
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Lütfen geçerli bir ağırlık girin (örn: 150.5).", "Uyarı", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String callSql = "CALL sp_agirlik_kapasite_kontrol(?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             CallableStatement cs = conn.prepareCall(callSql)) {

            cs.setInt(1, ucus.getId());
            cs.setBigDecimal(2, testAgirlik);

            cs.setBoolean(3, false);
            cs.registerOutParameter(3, Types.BOOLEAN);

            cs.setBigDecimal(4, BigDecimal.ZERO);
            cs.registerOutParameter(4, Types.NUMERIC);

            cs.setString(5, "");
            cs.registerOutParameter(5, Types.VARCHAR);

            cs.execute();

            boolean onay = cs.getBoolean(3);
            BigDecimal kalan = cs.getBigDecimal(4);
            String mesaj = cs.getString(5);

            lblSonucDurum.setText(onay ? "ONAYLANDI (TRUE)" : "REDDEDİLDİ (FALSE)");
            lblSonucDurum.setForeground(onay ? new Color(0, 128, 0) : new Color(185, 28, 28));
            lblKalanKapasite.setText(kalan + " kg");
            lblProsedureMesaj.setText(mesaj);

            txtLog.append(String.format(
                    "CALL sp_agirlik_kapasite_kontrol(%d [%s], %s kg) => p_onay=%s | p_kalan_kapasite=%s kg | p_mesaj='%s'%n",
                    ucus.getId(), ucus.getUcusKodu(), testAgirlik, onay, kalan, mesaj
            ));
            txtLog.setCaretPosition(txtLog.getDocument().getLength());

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Stored Procedure çalıştırılırken hata oluştu:\n" + ex.getMessage(),
                    "Hata", JOptionPane.ERROR_MESSAGE);
        }
    }
}
