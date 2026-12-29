package com.ucusyonetim.ui.panels;

import com.ucusyonetim.dao.RaporDAO;
import com.ucusyonetim.dao.RaporDAO.RaporSonucu;
import com.ucusyonetim.dao.UcusDAO;
import com.ucusyonetim.model.Ucus;
import com.ucusyonetim.ui.UiTema;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;

public class RaporPanel extends JPanel {

    private final RaporDAO raporDAO = new RaporDAO();
    private final UcusDAO ucusDAO = new UcusDAO();

    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JComboBox<UcusFiltreItem> cmbUcusFiltre = new JComboBox<>();
    private final JComboBox<String> cmbLogTabloFiltre = new JComboBox<>(new String[]{
            "Tümü", "ucuslar", "biletler", "bagajlar", "kullanicilar", "yolcular", "ucaklar", "havalimanlari"
    });
    private final JLabel lblDurum = new JLabel("Bir rapor seçerek sorguyu çalıştırabilirsiniz.");

    private static class UcusFiltreItem {
        private final Integer ucusId;
        private final String etiket;

        UcusFiltreItem(Integer ucusId, String etiket) {
            this.ucusId = ucusId;
            this.etiket = etiket;
        }

        public Integer getUcusId() {
            return ucusId;
        }

        @Override
        public String toString() {
            return etiket;
        }
    }

    public RaporPanel() {
        setLayout(new BorderLayout(10, 10));
        setBackground(UiTema.CANVAS_BG);
        setBorder(new EmptyBorder(10, 6, 4, 6));

        // Üst Sorgu Kontrol Paneli
        JPanel ustIcerik = new JPanel(new BorderLayout(8, 8));
        ustIcerik.setOpaque(false);

        JPanel butonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        butonPanel.setOpaque(false);
        JButton btnDoluluk = new JButton("Uçuş Doluluk Oranları");
        UiTema.birincilButon(btnDoluluk);
        JButton btnYolcuBagaj = new JButton("Yolcu ve Bagaj Listesi");
        JButton btnHavalimaniSefer = new JButton("Havalimanı Sefer Sayıları");
        JButton btnIslemLoglari = new JButton("Sistem İşlem Logları");

        butonPanel.add(btnDoluluk);
        butonPanel.add(btnYolcuBagaj);
        butonPanel.add(btnHavalimaniSefer);
        butonPanel.add(btnIslemLoglari);

        JPanel filtrePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        filtrePanel.setOpaque(false);
        filtrePanel.add(new JLabel("Uçuş Filtresi:"));
        cmbUcusFiltre.setPreferredSize(new Dimension(250, 28));
        filtrePanel.add(cmbUcusFiltre);
        filtrePanel.add(new JLabel("Log Tablosu:"));
        cmbLogTabloFiltre.setPreferredSize(new Dimension(135, 28));
        filtrePanel.add(cmbLogTabloFiltre);
        JButton btnFiltreYenile = new JButton("Yenile");
        filtrePanel.add(btnFiltreYenile);

        ustIcerik.add(butonPanel, BorderLayout.NORTH);
        ustIcerik.add(filtrePanel, BorderLayout.SOUTH);
        add(UiTema.kartPanel("Raporlar", ustIcerik), BorderLayout.NORTH);

        // Sonuç Tablosu
        tableModel = new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        UiTema.tabloStil(table);
        table.setAutoCreateRowSorter(true);
        add(new JScrollPane(table), BorderLayout.CENTER);

        // Alt Durum Çubuğu
        lblDurum.setForeground(UiTema.TEXT_MUTED);
        lblDurum.setBorder(new EmptyBorder(4, 4, 2, 4));
        add(lblDurum, BorderLayout.SOUTH);

        btnDoluluk.addActionListener(e -> kargoDolulukRaporuCalistir());
        btnYolcuBagaj.addActionListener(e -> yolcuBagajRaporuCalistir());
        btnHavalimaniSefer.addActionListener(e -> havalimaniSeferRaporuCalistir());
        btnIslemLoglari.addActionListener(e -> islemLoglariRaporuCalistir());
        btnFiltreYenile.addActionListener(e -> verileriYukle());

        verileriYukle();
        kargoDolulukRaporuCalistir();
    }

    public void verileriYukle() {
        try {
            List<Ucus> ucuslar = ucusDAO.tumunuGetir();
            cmbUcusFiltre.removeAllItems();
            cmbUcusFiltre.addItem(new UcusFiltreItem(null, "Tüm Uçuşlar"));
            for (Ucus u : ucuslar) {
                cmbUcusFiltre.addItem(new UcusFiltreItem(u.getId(), u.getUcusKodu() + " (" + u.getKalkisIata() + " -> " + u.getVarisIata() + ")"));
            }
        } catch (SQLException ex) {
            hataGoster("Uçuş filtresi yüklenemedi:\n" + ex.getMessage());
        }
    }

    private void kargoDolulukRaporuCalistir() {
        try {
            RaporSonucu sonuc = raporDAO.ucusBazliKargoDolulukRaporu();
            tabloyuDoldur("Uçuş Bazlı Kargo Doluluk Oranları", sonuc);
        } catch (SQLException ex) {
            hataGoster("Rapor çalıştırılırken hata oluştu:\n" + ex.getMessage());
        }
    }

    private void yolcuBagajRaporuCalistir() {
        try {
            UcusFiltreItem secim = (UcusFiltreItem) cmbUcusFiltre.getSelectedItem();
            Integer ucusId = (secim != null) ? secim.getUcusId() : null;
            RaporSonucu sonuc = raporDAO.ucusaGoreYolcuVeBagajListesi(ucusId);
            String baslik = "Uçuşa Göre Yolcu ve Bagaj Listesi" + (secim != null ? " [" + secim + "]" : "");
            tabloyuDoldur(baslik, sonuc);
        } catch (SQLException ex) {
            hataGoster("Rapor çalıştırılırken hata oluştu:\n" + ex.getMessage());
        }
    }

    private void havalimaniSeferRaporuCalistir() {
        try {
            RaporSonucu sonuc = raporDAO.havalimaniBazliSeferSayilari();
            tabloyuDoldur("Havalimanı Bazlı Sefer Sayıları", sonuc);
        } catch (SQLException ex) {
            hataGoster("Rapor çalıştırılırken hata oluştu:\n" + ex.getMessage());
        }
    }

    private void islemLoglariRaporuCalistir() {
        try {
            String secim = (String) cmbLogTabloFiltre.getSelectedItem();
            String tablo = "Tümü".equals(secim) ? "TUMU" : secim;
            RaporSonucu sonuc = raporDAO.islemLoglariRaporu(tablo);
            String baslik = "Sistem İşlem Logları" + (secim != null ? " — " + secim : "");
            tabloyuDoldur(baslik, sonuc);
        } catch (SQLException ex) {
            hataGoster("İşlem logları yüklenirken hata oluştu:\n" + ex.getMessage());
        }
    }

    private void tabloyuDoldur(String raporAdi, RaporSonucu sonuc) {
        tableModel.setDataVector(null, sonuc.getKolonlar());
        for (Object[] satir : sonuc.getSatirlar()) {
            tableModel.addRow(satir);
        }
        lblDurum.setText(raporAdi + " — Toplam " + sonuc.getSatirlar().size() + " kayıt listelendi.");
    }

    private void hataGoster(String mesaj) {
        JOptionPane.showMessageDialog(this, mesaj, "Hata", JOptionPane.ERROR_MESSAGE);
    }
}
