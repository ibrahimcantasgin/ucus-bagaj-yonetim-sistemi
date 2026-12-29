package com.ucusyonetim.ui.panels;

import com.ucusyonetim.dao.HavalimaniDAO;
import com.ucusyonetim.model.Havalimani;
import com.ucusyonetim.ui.UiTema;
import com.ucusyonetim.util.ValidationUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;

public class HavalimaniPanel extends JPanel {

    private final HavalimaniDAO havalimaniDAO = new HavalimaniDAO();

    private final DefaultTableModel tableModel;
    private final JTable table;

    private final JTextField txtIata = new JTextField(10);
    private final JTextField txtAd = new JTextField(25);
    private final JTextField txtSehir = new JTextField(18);
    private final JTextField txtArama = new JTextField(16);

    private Integer seciliId = null;

    public HavalimaniPanel() {
        setLayout(new BorderLayout(10, 10));
        setBackground(UiTema.CANVAS_BG);
        setBorder(new EmptyBorder(10, 6, 4, 6));

        // Form Paneli
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        UiTema.yerTutucu(txtIata, "IST");
        UiTema.yerTutucu(txtAd, "Havalimanı adı");
        UiTema.yerTutucu(txtSehir, "Şehir");

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        formPanel.add(new JLabel("IATA Kodu:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.2;
        formPanel.add(txtIata, gbc);

        gbc.gridx = 2; gbc.weightx = 0;
        formPanel.add(new JLabel("Havalimanı Adı:"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.5;
        formPanel.add(txtAd, gbc);

        gbc.gridx = 4; gbc.weightx = 0;
        formPanel.add(new JLabel("Şehir:"), gbc);
        gbc.gridx = 5; gbc.weightx = 0.3;
        formPanel.add(txtSehir, gbc);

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
        UiTema.yerTutucu(txtArama, "IATA, ad veya şehir ara...");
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
        ustPanel.add(UiTema.kartPanel("Havalimanı Bilgileri", formPanel), BorderLayout.CENTER);
        ustPanel.add(toolbar, BorderLayout.SOUTH);
        add(ustPanel, BorderLayout.NORTH);

        // Tablo
        tableModel = new DefaultTableModel(new String[]{"ID", "IATA Kodu", "Havalimanı Adı", "Şehir"}, 0) {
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

        // Aksiyonlar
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
            List<Havalimani> liste = havalimaniDAO.ara(txtArama.getText());
            tableModel.setRowCount(0);
            for (Havalimani h : liste) {
                tableModel.addRow(new Object[]{h.getId(), h.getIataKodu(), h.getAd(), h.getSehir()});
            }
            seciliId = null;
        } catch (SQLException ex) {
            hataGoster("Havalimanları yüklenirken hata oluştu:\n" + ex.getMessage());
        }
    }

    private void seciliSatiriFormaDoldur() {
        int row = table.getSelectedRow();
        if (row >= 0) {
            seciliId = (Integer) tableModel.getValueAt(row, 0);
            txtIata.setText(String.valueOf(tableModel.getValueAt(row, 1)));
            txtAd.setText(String.valueOf(tableModel.getValueAt(row, 2)));
            txtSehir.setText(String.valueOf(tableModel.getValueAt(row, 3)));
        }
    }

    private void ekle() {
        Havalimani h = formdanOku(false);
        if (h == null) {
            return;
        }
        try {
            havalimaniDAO.ekle(h);
            verileriYukle();
            formuTemizle();
            JOptionPane.showMessageDialog(this, "Havalimanı başarıyla eklendi.", "Bilgi", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Havalimanı eklenemedi:\n" + ex.getMessage());
        }
    }

    private void guncelle() {
        if (seciliId == null) {
            uyariGoster("Lütfen güncellemek için tablodan bir havalimanı seçin.");
            return;
        }
        Havalimani h = formdanOku(true);
        if (h == null) {
            return;
        }
        try {
            havalimaniDAO.guncelle(h);
            verileriYukle();
            formuTemizle();
            JOptionPane.showMessageDialog(this, "Havalimanı başarıyla güncellendi.", "Bilgi", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Havalimanı güncellenemedi:\n" + ex.getMessage());
        }
    }

    private void sil() {
        if (seciliId == null) {
            uyariGoster("Lütfen silmek için tablodan bir havalimanı seçin.");
            return;
        }
        int onay = JOptionPane.showConfirmDialog(this,
                "Seçili havalimanını silmek istediğinize emin misiniz?",
                "Silme Onayı", JOptionPane.YES_NO_OPTION);
        if (onay != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            havalimaniDAO.sil(seciliId);
            verileriYukle();
            formuTemizle();
            JOptionPane.showMessageDialog(this, "Havalimanı silindi.", "Bilgi", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Havalimanı silinemedi (aktif uçuşlarda kullanılıyor olabilir):\n" + ex.getMessage());
        }
    }

    private Havalimani formdanOku(boolean guncelleme) {
        String iata = txtIata.getText().trim().toUpperCase();
        String ad = txtAd.getText().trim();
        String sehir = txtSehir.getText().trim();

        if (!ValidationUtil.gecerliIata(iata)) {
            uyariGoster("IATA kodu yalnızca 3 büyük İngilizce harften oluşmalıdır (örn: IST, LHR).");
            return null;
        }
        if (ad.isEmpty() || sehir.isEmpty() || ad.length() > 100 || sehir.length() > 60) {
            uyariGoster("Havalimanı adı (en fazla 100 karakter) ve şehir (en fazla 60 karakter) alanları boş bırakılmamalıdır.");
            return null;
        }

        Havalimani h = new Havalimani();
        if (guncelleme) {
            h.setId(seciliId);
        }
        h.setIataKodu(iata);
        h.setAd(ad);
        h.setSehir(sehir);
        return h;
    }

    private void formuTemizle() {
        seciliId = null;
        txtIata.setText("");
        txtAd.setText("");
        txtSehir.setText("");
        table.clearSelection();
    }

    private void uyariGoster(String mesaj) {
        JOptionPane.showMessageDialog(this, mesaj, "Uyarı", JOptionPane.WARNING_MESSAGE);
    }

    private void hataGoster(String mesaj) {
        JOptionPane.showMessageDialog(this, mesaj, "Hata", JOptionPane.ERROR_MESSAGE);
    }
}
