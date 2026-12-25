package com.ucusyonetim.ui.panels;

import com.ucusyonetim.dao.RaporDAO;
import com.ucusyonetim.dao.RaporDAO.RaporSonucu;
import com.ucusyonetim.dao.UcusDAO;
import com.ucusyonetim.model.Ucus;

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
            "TUMU", "ucuslar", "biletler", "bagajlar", "kullanicilar"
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
        setBorder(new EmptyBorder(12, 12, 12, 12));

        // Üst Sorgu Kontrol Paneli
        JPanel ustPanel = new JPanel(new BorderLayout(8, 8));
        ustPanel.setBorder(BorderFactory.createTitledBorder("Hazır Raporlar ve SQL Sorguları"));

        JPanel butonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        JButton btnDoluluk = new JButton("Uçuş Bazlı Kargo Doluluk Oranları");
        JButton btnYolcuBagaj = new JButton("Uçuşa Göre Yolcu ve Bagaj Listesi");
        JButton btnHavalimaniSefer = new JButton("Havalimanı Bazlı Sefer Sayıları");
        JButton btnIslemLoglari = new JButton("Sistem İşlem Logları (Audit Trigger)");

        butonPanel.add(btnDoluluk);
        butonPanel.add(btnYolcuBagaj);
        butonPanel.add(btnHavalimaniSefer);
        butonPanel.add(btnIslemLoglari);

        JPanel filtrePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        filtrePanel.add(new JLabel("Yolcu/Bagaj Uçuş Filtresi:"));
        cmbUcusFiltre.setPreferredSize(new Dimension(260, 26));
        filtrePanel.add(cmbUcusFiltre);
        filtrePanel.add(new JLabel("Log Tablo Filtresi:"));
        cmbLogTabloFiltre.setPreferredSize(new Dimension(140, 26));
        filtrePanel.add(cmbLogTabloFiltre);
        JButton btnFiltreYenile = new JButton("Listeyi Yenile");
        filtrePanel.add(btnFiltreYenile);

        ustPanel.add(butonPanel, BorderLayout.NORTH);
        ustPanel.add(filtrePanel, BorderLayout.SOUTH);
        add(ustPanel, BorderLayout.NORTH);

        // Sonuç Tablosu
        tableModel = new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setRowHeight(26);
        table.setAutoCreateRowSorter(true);
        add(new JScrollPane(table), BorderLayout.CENTER);

        // Alt Durum Çubuğu
        lblDurum.setBorder(new EmptyBorder(4, 4, 4, 4));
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
            String tablo = (String) cmbLogTabloFiltre.getSelectedItem();
            RaporSonucu sonuc = raporDAO.islemLoglariRaporu(tablo);
            String baslik = "Sistem İşlem Logları (Audit Trigger)" + (tablo != null ? " [" + tablo + "]" : "");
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
