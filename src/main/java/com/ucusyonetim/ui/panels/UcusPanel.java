package com.ucusyonetim.ui.panels;

import com.ucusyonetim.dao.HavalimaniDAO;
import com.ucusyonetim.dao.UcakDAO;
import com.ucusyonetim.dao.UcusDAO;
import com.ucusyonetim.dao.UcusDAO.RotarSonucu;
import com.ucusyonetim.model.Havalimani;
import com.ucusyonetim.model.Ucak;
import com.ucusyonetim.model.Ucus;
import com.ucusyonetim.ui.UiTema;
import com.ucusyonetim.util.ValidationUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class UcusPanel extends JPanel {

    private static final DateTimeFormatter ZAMAN_FORMATI = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final UcusDAO ucusDAO = new UcusDAO();
    private final UcakDAO ucakDAO = new UcakDAO();
    private final HavalimaniDAO havalimaniDAO = new HavalimaniDAO();
    private final Runnable onFlightChanged;

    private final DefaultTableModel tableModel;
    private final JTable table;

    private final JTextField txtUcusKodu = new JTextField(12);
    private final JComboBox<Ucak> cmbUcak = new JComboBox<>();
    private final JComboBox<Havalimani> cmbKalkis = new JComboBox<>();
    private final JComboBox<Havalimani> cmbVaris = new JComboBox<>();
    private final JTextField txtKalkisZamani = new JTextField(16);
    private final JTextField txtVarisZamani = new JTextField(16);
    private final JTextField txtBiletFiyati = new JTextField(10);
    private final JComboBox<String> cmbDurum = new JComboBox<>(new String[]{"PLANLANDI", "AKTIF", "TAMAMLANDI", "IPTAL"});
    private final JTextField txtArama = new JTextField(16);

    private List<Ucus> ucusListesi = new ArrayList<>();
    private Integer seciliId = null;

    public UcusPanel() {
        this(null);
    }

    public UcusPanel(Runnable onFlightChanged) {
        this.onFlightChanged = onFlightChanged;
        setLayout(new BorderLayout(10, 10));
        setBackground(UiTema.CANVAS_BG);
        setBorder(new EmptyBorder(10, 6, 4, 6));

        // Form Paneli
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        UiTema.yerTutucu(txtUcusKodu, "TK1981");
        txtKalkisZamani.setToolTipText("Format: yyyy-AA-gg SS:dd (örn: 2026-12-29 14:30)");
        txtVarisZamani.setToolTipText("Format: yyyy-AA-gg SS:dd (örn: 2026-12-29 18:15)");

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        formPanel.add(new JLabel("Uçuş Kodu:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.25;
        formPanel.add(txtUcusKodu, gbc);

        gbc.gridx = 2; gbc.weightx = 0;
        formPanel.add(new JLabel("Uçak:"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.45;
        formPanel.add(cmbUcak, gbc);

        gbc.gridx = 4; gbc.weightx = 0;
        formPanel.add(new JLabel("Durum:"), gbc);
        gbc.gridx = 5; gbc.weightx = 0.2;
        formPanel.add(cmbDurum, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        formPanel.add(new JLabel("Kalkış:"), gbc);
        gbc.gridx = 1; gbc.gridwidth = 2; gbc.weightx = 0.4;
        formPanel.add(cmbKalkis, gbc);

        gbc.gridx = 3; gbc.gridwidth = 1; gbc.weightx = 0;
        formPanel.add(new JLabel("Varış:"), gbc);
        gbc.gridx = 4; gbc.gridwidth = 2; gbc.weightx = 0.4;
        formPanel.add(cmbVaris, gbc);

        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0;
        formPanel.add(new JLabel("Kalkış Zamanı:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.25;
        formPanel.add(txtKalkisZamani, gbc);

        gbc.gridx = 2; gbc.weightx = 0;
        formPanel.add(new JLabel("Varış Zamanı:"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.25;
        formPanel.add(txtVarisZamani, gbc);

        gbc.gridx = 4; gbc.weightx = 0;
        formPanel.add(new JLabel("Baz Fiyat (TL):"), gbc);
        gbc.gridx = 5; gbc.weightx = 0.2;
        txtBiletFiyati.setText("3000");
        formPanel.add(txtBiletFiyati, gbc);

        // Buton Paneli
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        buttonPanel.setOpaque(false);
        JButton btnEkle = new JButton("Ekle");
        UiTema.birincilButon(btnEkle);
        JButton btnGuncelle = new JButton("Güncelle");
        JButton btnRotar = new JButton("Rötar Ekle");
        btnRotar.setToolTipText("Seçili aktif veya planlı uçuşa saat bazlı rötar ekler (sp_ucus_rotar_ekle)");
        JButton btnSil = new JButton("Sil");
        UiTema.tehlikeButon(btnSil);
        JButton btnTemizle = new JButton("Temizle");
        JButton btnYenile = new JButton("Yenile");

        buttonPanel.add(btnEkle);
        buttonPanel.add(btnGuncelle);
        buttonPanel.add(btnRotar);
        buttonPanel.add(btnSil);
        buttonPanel.add(btnTemizle);
        buttonPanel.add(btnYenile);

        JPanel aramaPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 2));
        aramaPanel.setOpaque(false);
        UiTema.yerTutucu(txtArama, "Uçuş, şehir, uçak veya durum ara...");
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
        ustPanel.add(UiTema.kartPanel("Uçuş Bilgileri", formPanel), BorderLayout.CENTER);
        ustPanel.add(toolbar, BorderLayout.SOUTH);
        add(ustPanel, BorderLayout.NORTH);

        // Tablo
        tableModel = new DefaultTableModel(new String[]{
                "ID", "Uçuş", "Uçak", "Kalkış", "Varış",
                "Kalkış Zamanı", "Varış Zamanı", "Yolcu",
                "Kargo (kg)", "Baz Fiyat", "Durum"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        UiTema.tabloStil(table);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] genislikler = {42, 76, 175, 128, 148, 122, 122, 85, 118, 86, 90};
        for (int i = 0; i < genislikler.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(genislikler[i]);
        }
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                seciliSatiriFormaDoldur();
            }
        });

        add(new JScrollPane(table), BorderLayout.CENTER);

        btnEkle.addActionListener(e -> ekle());
        btnGuncelle.addActionListener(e -> guncelle());
        btnRotar.addActionListener(e -> rotarEkle());
        btnSil.addActionListener(e -> sil());
        btnTemizle.addActionListener(e -> formuTemizle());
        btnYenile.addActionListener(e -> verileriYukle());
        btnAra.addActionListener(e -> verileriYukle());
        txtArama.addActionListener(e -> verileriYukle());
        btnTumu.addActionListener(e -> { txtArama.setText(""); verileriYukle(); });

        varsayilanZamanlariDoldur();
        verileriYukle();
    }

    public void verileriYukle() {
        try {
            // ComboBox'ları güncelle
            List<Ucak> ucaklar = ucakDAO.tumunuGetir();
            cmbUcak.removeAllItems();
            for (Ucak u : ucaklar) {
                cmbUcak.addItem(u);
            }

            List<Havalimani> havalimanlari = havalimaniDAO.tumunuGetir();
            cmbKalkis.removeAllItems();
            cmbVaris.removeAllItems();
            for (Havalimani h : havalimanlari) {
                cmbKalkis.addItem(h);
                cmbVaris.addItem(h);
            }
            if (cmbVaris.getItemCount() > 1) {
                cmbVaris.setSelectedIndex(1);
            }

            // Tabloyu güncelle
            ucusListesi = ucusDAO.ara(txtArama.getText());
            tableModel.setRowCount(0);
            for (Ucus u : ucusListesi) {
                tableModel.addRow(new Object[]{
                        u.getId(),
                        u.getUcusKodu(),
                        u.getUcakKuyrukNo() + " (" + u.getUcakModel() + ")",
                        u.getKalkisIata() + " - " + u.getKalkisSehir(),
                        u.getVarisIata() + " - " + u.getVarisSehir(),
                        u.getKalkisZamani().toLocalDateTime().format(ZAMAN_FORMATI),
                        u.getVarisZamani().toLocalDateTime().format(ZAMAN_FORMATI),
                        u.getMevcutYolcuSayisi() + " / " + u.getKoltukKapasitesi(),
                        UiTema.sayiFormatla(u.getMevcutKargoYukuKg()) + " / " + UiTema.sayiFormatla(u.getMaxKargoKapasitesiKg()),
                        UiTema.paraFormatla(u.getBiletFiyati()),
                        u.getDurum()
                });
            }
            seciliId = null;
        } catch (SQLException ex) {
            hataGoster("Uçuşlar yüklenirken hata oluştu:\n" + ex.getMessage());
        }
    }

    private void seciliSatiriFormaDoldur() {
        int row = table.getSelectedRow();
        if (row >= 0 && row < ucusListesi.size()) {
            Ucus u = ucusListesi.get(row);
            seciliId = u.getId();
            txtUcusKodu.setText(u.getUcusKodu());
            txtKalkisZamani.setText(u.getKalkisZamani().toLocalDateTime().format(ZAMAN_FORMATI));
            txtVarisZamani.setText(u.getVarisZamani().toLocalDateTime().format(ZAMAN_FORMATI));
            txtBiletFiyati.setText(u.getBiletFiyati() != null ? u.getBiletFiyati().toPlainString() : "3000");
            cmbDurum.setSelectedItem(u.getDurum());

            ucakSec(u.getUcakId());
            havalimaniSec(cmbKalkis, u.getKalkisHavalimaniId());
            havalimaniSec(cmbVaris, u.getVarisHavalimaniId());
        }
    }

    private void ucakSec(int ucakId) {
        for (int i = 0; i < cmbUcak.getItemCount(); i++) {
            if (cmbUcak.getItemAt(i).getId() == ucakId) {
                cmbUcak.setSelectedIndex(i);
                return;
            }
        }
    }

    private void havalimaniSec(JComboBox<Havalimani> combo, int havalimaniId) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (combo.getItemAt(i).getId() == havalimaniId) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    private void ekle() {
        Ucus u = formdanOku(false);
        if (u == null) {
            return;
        }
        try {
            ucusDAO.ekle(u);
            verileriYukle();
            formuTemizle();
            degisikligiBildir();
            JOptionPane.showMessageDialog(this, "Uçuş başarıyla eklendi.", "Bilgi", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Uçuş eklenemedi:\n" + ex.getMessage());
        }
    }

    private void guncelle() {
        if (seciliId == null) {
            uyariGoster("Lütfen güncellemek için tablodan bir uçuş seçin.");
            return;
        }
        Ucus u = formdanOku(true);
        if (u == null) {
            return;
        }
        try {
            ucusDAO.guncelle(u);
            verileriYukle();
            formuTemizle();
            degisikligiBildir();
            JOptionPane.showMessageDialog(this, "Uçuş başarıyla güncellendi.", "Bilgi", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Uçuş güncellenemedi:\n" + ex.getMessage());
        }
    }

    private void rotarEkle() {
        if (seciliId == null) {
            uyariGoster("Lütfen rötar eklemek için tablodan bir uçuş seçin.");
            return;
        }
        int row = table.getSelectedRow();
        Ucus secili = (row >= 0 && row < ucusListesi.size()) ? ucusListesi.get(row) : null;
        String ucusKodu = (secili != null) ? secili.getUcusKodu() : ("#" + seciliId);

        if (secili != null && ("TAMAMLANDI".equals(secili.getDurum()) || "IPTAL".equals(secili.getDurum()))) {
            uyariGoster(ucusKodu + " uçuşu " + secili.getDurum() + " durumunda olduğu için rötar eklenemez.");
            return;
        }
        if (secili != null && secili.getKalkisZamani() != null
                && !secili.getKalkisZamani().after(new Timestamp(System.currentTimeMillis()))) {
            uyariGoster(ucusKodu + " uçuşunun kalkış saati geçtiği için rötar eklenemez.");
            return;
        }

        String giris = (String) JOptionPane.showInputDialog(
                this,
                ucusKodu + " uçuşu kaç saat rötarlı kalkacak?\n(Örnek: 1, 2 veya 1.5)",
                "Uçuşa Rötar Ekle",
                JOptionPane.QUESTION_MESSAGE,
                null,
                null,
                "2"
        );
        if (giris == null) {
            return;
        }

        java.math.BigDecimal rotarSaat;
        try {
            rotarSaat = new java.math.BigDecimal(giris.trim().replace(',', '.'));
            if (rotarSaat.compareTo(java.math.BigDecimal.ZERO) <= 0 || rotarSaat.compareTo(new java.math.BigDecimal("48")) > 0) {
                uyariGoster("Rötar süresi 0'dan büyük ve en fazla 48 saat olmalıdır.");
                return;
            }
        } catch (NumberFormatException ex) {
            uyariGoster("Lütfen geçerli bir saat değeri girin (örn: 1, 2 veya 1.5).");
            return;
        }

        try {
            RotarSonucu s = ucusDAO.rotarEkle(seciliId, rotarSaat);
            if (!s.isBasarili()) {
                uyariGoster(s.getMesaj());
                return;
            }
            verileriYukle();
            formuTemizle();
            degisikligiBildir();
            JOptionPane.showMessageDialog(this,
                    s.getMesaj(),
                    "Rötar Uygulandı", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Rötar eklenemedi:\n" + ex.getMessage());
        }
    }

    private void sil() {
        if (seciliId == null) {
            uyariGoster("Lütfen silmek için tablodan bir uçuş seçin.");
            return;
        }
        int onay = JOptionPane.showConfirmDialog(this,
                "Seçili uçuşu silmek istediğinize emin misiniz?\n(Bilet kesilmiş uçuşlar veri bütünlüğü gereği silinemez; iptal için durumunu IPTAL yapın.)",
                "Silme Onayı", JOptionPane.YES_NO_OPTION);
        if (onay != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            ucusDAO.sil(seciliId);
            verileriYukle();
            formuTemizle();
            degisikligiBildir();
            JOptionPane.showMessageDialog(this, "Uçuş silindi.", "Bilgi", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            hataGoster("Uçuş silinemedi:\n" + ex.getMessage());
        }
    }

    private void degisikligiBildir() {
        if (onFlightChanged != null) {
            onFlightChanged.run();
        }
    }

    private Ucus formdanOku(boolean guncelleme) {
        String ucusKodu = txtUcusKodu.getText().trim().toUpperCase();
        Ucak seciliUcak = (Ucak) cmbUcak.getSelectedItem();
        Havalimani kalkis = (Havalimani) cmbKalkis.getSelectedItem();
        Havalimani varis = (Havalimani) cmbVaris.getSelectedItem();
        String durum = (String) cmbDurum.getSelectedItem();

        if (ucusKodu.isEmpty() || seciliUcak == null || kalkis == null || varis == null) {
            uyariGoster("Uçuş kodu, uçak ve kalkış/varış havalimanları zorunludur.");
            return null;
        }
        if (!ValidationUtil.gecerliUcusKodu(ucusKodu)) {
            uyariGoster("Geçerli bir uçuş kodu girin (örn: TK1981, PC1271).");
            return null;
        }

        if (kalkis.getId() == varis.getId()) {
            uyariGoster("Kalkış ve varış havalimanı aynı olamaz.");
            return null;
        }

        LocalDateTime kalkisDt;
        LocalDateTime varisDt;
        try {
            kalkisDt = LocalDateTime.parse(txtKalkisZamani.getText().trim(), ZAMAN_FORMATI);
            varisDt = LocalDateTime.parse(txtVarisZamani.getText().trim(), ZAMAN_FORMATI);
        } catch (DateTimeParseException ex) {
            uyariGoster("Tarih/saat formatı geçersiz! Örnek: 2026-12-29 14:30");
            return null;
        }

        if (!varisDt.isAfter(kalkisDt)) {
            uyariGoster("Varış zamanı, kalkış zamanından sonra olmalıdır.");
            return null;
        }
        long sureDakika = Duration.between(kalkisDt, varisDt).toMinutes();
        if (sureDakika < 20 || sureDakika > 24 * 60) {
            uyariGoster("Uçuş süresi en az 20 dakika ve en fazla 24 saat olmalıdır.");
            return null;
        }
        if (!guncelleme && ("PLANLANDI".equals(durum) || "AKTIF".equals(durum))
                && !kalkisDt.isAfter(LocalDateTime.now())) {
            uyariGoster("Geçmiş bir tarih/saat için yeni aktif veya planlı uçuş eklenemez.");
            return null;
        }

        java.math.BigDecimal fiyat;
        try {
            fiyat = new java.math.BigDecimal(txtBiletFiyati.getText().trim().replace(',', '.'));
            if (fiyat.compareTo(ValidationUtil.MIN_BILET_FIYATI) < 0
                    || fiyat.compareTo(ValidationUtil.MAX_BILET_FIYATI) > 0) {
                uyariGoster("Baz bilet fiyatı 100 TL ile 500.000 TL arasında olmalıdır.");
                return null;
            }
        } catch (NumberFormatException ex) {
            uyariGoster("Geçerli bir baz fiyat girin (örn: 4000).");
            return null;
        }

        Ucus u = new Ucus();
        if (guncelleme) {
            u.setId(seciliId);
        }
        u.setUcusKodu(ucusKodu);
        u.setUcakId(seciliUcak.getId());
        u.setKalkisHavalimaniId(kalkis.getId());
        u.setVarisHavalimaniId(varis.getId());
        u.setKalkisZamani(Timestamp.valueOf(kalkisDt));
        u.setVarisZamani(Timestamp.valueOf(varisDt));
        u.setBiletFiyati(fiyat);
        u.setDurum(durum);
        return u;
    }

    private void formuTemizle() {
        seciliId = null;
        txtUcusKodu.setText("");
        txtBiletFiyati.setText("3000");
        cmbDurum.setSelectedIndex(0);
        varsayilanZamanlariDoldur();
        table.clearSelection();
    }

    private void varsayilanZamanlariDoldur() {
        LocalDateTime simdi = LocalDateTime.now().plusHours(2).withSecond(0).withNano(0);
        txtKalkisZamani.setText(simdi.format(ZAMAN_FORMATI));
        txtVarisZamani.setText(simdi.plusHours(1).plusMinutes(15).format(ZAMAN_FORMATI));
    }

    private void uyariGoster(String mesaj) {
        JOptionPane.showMessageDialog(this, mesaj, "Uyarı", JOptionPane.WARNING_MESSAGE);
    }

    private void hataGoster(String mesaj) {
        JOptionPane.showMessageDialog(this, mesaj, "Hata", JOptionPane.ERROR_MESSAGE);
    }
}
