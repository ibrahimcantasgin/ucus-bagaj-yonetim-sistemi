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
import com.ucusyonetim.util.SessionContext;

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
        root.setBackground(UiTema.CANVAS_BG);

        // Üst Bilgi ve Çıkış Çubuğu
        JPanel topBar = UiTema.ustBaslikOlustur(
                "Uçuş Operasyon ve Bagaj Yönetimi",
                "Kontrol Görevlisi",
                kullanici.getAdSoyad(),
                UiTema.NAVY,
                () -> {
                    SessionContext.temizle();
                    new LoginFrame().setVisible(true);
                    dispose();
                }
        );
        root.add(topBar, BorderLayout.NORTH);

        // Sekmeler
        havalimaniPanel = new HavalimaniPanel();
        ucakPanel = new UcakPanel();
        yolcuPanel = new YolcuPanel(this::yolcuDegisti);
        kullaniciPanel = new KullaniciPanel(kullanici.getId(), () -> yolcuPanel.verileriYukle());
        kapasiteKontrolPanel = new KapasiteKontrolPanel();
        raporPanel = new RaporPanel();
        bagajPanel = new BagajPanel(this::bagajDegisti);
        biletPanel = new BiletPanel(this::biletDegisti);
        ucusPanel = new UcusPanel(this::ucusDegisti);

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setBorder(new EmptyBorder(6, 10, 10, 10));
        tabbedPane.addTab("Havalimanları", havalimaniPanel);
        tabbedPane.addTab("Uçaklar", ucakPanel);
        tabbedPane.addTab("Uçuşlar", ucusPanel);
        tabbedPane.addTab("Kullanıcılar", kullaniciPanel);
        tabbedPane.addTab("Yolcular", yolcuPanel);
        tabbedPane.addTab("Biletler", biletPanel);
        tabbedPane.addTab("Bagajlar", bagajPanel);
        tabbedPane.addTab("Kapasite & Fiyat", kapasiteKontrolPanel);
        tabbedPane.addTab("Raporlar", raporPanel);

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

    private void yolcuDegisti() {
        kullaniciPanel.verileriYukle();
        biletPanel.verileriYukle();
        bagajPanel.verileriYukle();
    }
}
