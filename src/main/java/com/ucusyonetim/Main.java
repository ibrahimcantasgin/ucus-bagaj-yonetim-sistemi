package com.ucusyonetim;

import com.formdev.flatlaf.FlatLightLaf;
import com.ucusyonetim.config.DatabaseInitializer;
import com.ucusyonetim.ui.LoginFrame;
import com.ucusyonetim.ui.UiTema;

import javax.swing.*;

public class Main {

    public static void main(String[] args) {
        // Modern FlatLaf temasını ve ortak arayüz stilini etkinleştir
        FlatLightLaf.setup();
        UiTema.uygula();

        // Veritabanı ve tabloları otomatik kur / kontrol et
        try {
            DatabaseInitializer.initialize();
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(null,
                    "Veritabanı başlatılırken hata oluştu!\n\n" +
                            "Lütfen PostgreSQL sunucusunun çalıştığından ve\n" +
                            "src/main/resources/db.properties dosyasındaki kullanıcı adı / şifre bilgilerinin doğru olduğundan emin olun.\n\n" +
                            "Hata Detayı:\n" + ex.getMessage(),
                    "Veritabanı Bağlantı Hatası",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        SwingUtilities.invokeLater(() -> {
            LoginFrame loginFrame = new LoginFrame();
            loginFrame.setVisible(true);
        });
    }
}
