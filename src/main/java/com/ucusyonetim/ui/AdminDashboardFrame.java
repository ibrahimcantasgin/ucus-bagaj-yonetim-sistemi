package com.ucusyonetim.ui;

import com.ucusyonetim.model.Kullanici;
import com.ucusyonetim.ui.panels.BagajPanel;
import com.ucusyonetim.ui.panels.BiletPanel;
import com.ucusyonetim.ui.panels.HavalimaniPanel;
import com.ucusyonetim.ui.panels.KapasiteKontrolPanel;
import com.ucusyonetim.ui.panels.KullaniciPanel;
import com.ucusyonetim.ui.panels.RaporPanel;
import com.ucusyonetim.ui.panels.UcakPanel;
import com.ucusyonetim.ui.panels.UcusPanel;
import com.ucusyonetim.ui.panels.YolcuPanel;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * KONTROL_GOREVLISI rolüne ait tam yetkili yönetim paneli.
 */
public class AdminDashboardFrame extends JFrame {

    private final HavalimaniPanel havalimaniPanel;
    private final UcakPanel ucakPanel;
    private final UcusPanel ucusPanel;
    private final KullaniciPanel kullaniciPanel;
    private final YolcuPanel yolcuPanel;
    private final BiletPanel biletPanel;
    private final BagajPanel bagajPanel;
    private final KapasiteKontrolPanel kapasiteKontrolPanel;
    private final RaporPanel raporPanel;

    public AdminDashboardFrame(Kullanici kullanici) {
        setTitle("Uluslararası Uçuş Operasyon ve Bagaj Yönetim Sistemi — Kontrol Görevlisi Paneli");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1240, 760);
        setMinimumSize(new Dimension(1024, 650));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());

        // Üst Bilgi ve Çıkış Çubuğu
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBorder(new EmptyBorder(10, 16, 10, 16));
        topBar.setBackground(new Color(240, 244, 248));

        JLabel lblBaslik = new JLabel("Uluslararası Uçuş Operasyon ve Bagaj Yönetimi");
        lblBaslik.setFont(lblBaslik.getFont().deriveFont(Font.BOLD, 16f));

        JPanel sagPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        sagPanel.setOpaque(false);
        JLabel lblKullanici = new JLabel("Kullanıcı: " + kullanici.getAdSoyad() + " (Kontrol Görevlisi)");
        lblKullanici.setFont(lblKullanici.getFont().deriveFont(Font.BOLD, 13f));
        JButton btnCikis = new JButton("Çıkış Yap");

        sagPanel.add(lblKullanici);
        sagPanel.add(btnCikis);

        topBar.add(lblBaslik, BorderLayout.WEST);
        topBar.add(sagPanel, BorderLayout.EAST);
        root.add(topBar, BorderLayout.NORTH);

        // Sekmeler
        havalimaniPanel = new HavalimaniPanel();
        ucakPanel = new UcakPanel();
        yolcuPanel = new YolcuPanel();
        kullaniciPanel = new KullaniciPanel(kullanici.getId(), () -> yolcuPanel.verileriYukle());
        kapasiteKontrolPanel = new KapasiteKontrolPanel();
        raporPanel = new RaporPanel();
        bagajPanel = new BagajPanel(this::bagajDegisti);
        biletPanel = new BiletPanel(this::biletDegisti);
        ucusPanel = new UcusPanel(this::ucusDegisti);

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.addTab("Havalimanları", havalimaniPanel);
        tabbedPane.addTab("Uçaklar", ucakPanel);
        tabbedPane.addTab("Uçuşlar", ucusPanel);
        tabbedPane.addTab("Kullanıcılar", kullaniciPanel);
        tabbedPane.addTab("Yolcular", yolcuPanel);
        tabbedPane.addTab("Biletler", biletPanel);
        tabbedPane.addTab("Bagajlar", bagajPanel);
        tabbedPane.addTab("Kapasite & Fiyat Testi (SP & Function)", kapasiteKontrolPanel);
        tabbedPane.addTab("Raporlar ve Sorgular", raporPanel);

        tabbedPane.addChangeListener(e -> {
            Component selected = tabbedPane.getSelectedComponent();
            if (selected == havalimaniPanel) {
                havalimaniPanel.verileriYukle();
            } else if (selected == ucakPanel) {
                ucakPanel.verileriYukle();
            } else if (selected == ucusPanel) {
                ucusPanel.verileriYukle();
            } else if (selected == kullaniciPanel) {
                kullaniciPanel.verileriYukle();
            } else if (selected == yolcuPanel) {
                yolcuPanel.verileriYukle();
            } else if (selected == biletPanel) {
                biletPanel.verileriYukle();
            } else if (selected == bagajPanel) {
                bagajPanel.verileriYukle();
            } else if (selected == kapasiteKontrolPanel) {
                kapasiteKontrolPanel.verileriYukle();
            } else if (selected == raporPanel) {
                raporPanel.verileriYukle();
            }
        });

        root.add(tabbedPane, BorderLayout.CENTER);
        setContentPane(root);

        btnCikis.addActionListener(e -> {
            new LoginFrame().setVisible(true);
            dispose();
        });
    }

    private void bagajDegisti() {
        ucusPanel.verileriYukle();
        kapasiteKontrolPanel.verileriYukle();
    }

    private void biletDegisti() {
        ucusPanel.verileriYukle();
        bagajPanel.verileriYukle();
        kapasiteKontrolPanel.verileriYukle();
    }

    private void ucusDegisti() {
        biletPanel.verileriYukle();
        bagajPanel.verileriYukle();
        kapasiteKontrolPanel.verileriYukle();
        raporPanel.verileriYukle();
    }
}
