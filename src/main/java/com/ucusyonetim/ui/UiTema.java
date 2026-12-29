package com.ucusyonetim.ui;

import com.ucusyonetim.model.Bilet;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Uygulama genelinde sade, ferah ve tutarlı bir görünüm sağlayan ortak arayüz yardımcısı.
 */
public final class UiTema {

    public static final Color CANVAS_BG = new Color(244, 246, 249);
    public static final Color CARD_BG = Color.WHITE;
    public static final Color CARD_BORDER = new Color(218, 226, 236);
    public static final Color NAVY = new Color(27, 54, 93);
    public static final Color TEAL = new Color(20, 83, 78);
    public static final Color SLATE_BLUE = new Color(31, 64, 104);
    public static final Color ACCENT = new Color(37, 99, 175);
    public static final Color SUCCESS = new Color(21, 128, 61);
    public static final Color DANGER = new Color(185, 28, 28);
    public static final Color TEXT_DARK = new Color(30, 41, 59);
    public static final Color TEXT_MUTED = new Color(100, 116, 139);
    public static final Color TABLE_HEADER_BG = new Color(238, 243, 249);
    public static final Color TABLE_ALT_ROW = new Color(248, 250, 252);
    public static final Color TABLE_SEL_BG = new Color(221, 235, 252);

    private UiTema() {
    }

    /**
     * FlatLaf üzerinde yumuşak köşeler, sade tablo ve temiz sekme ayarlarını etkinleştirir.
     */
    public static void uygula() {
        UIManager.put("Button.arc", 8);
        UIManager.put("Component.arc", 8);
        UIManager.put("TextComponent.arc", 8);
        UIManager.put("Panel.background", CANVAS_BG);
        UIManager.put("TabbedPane.background", CANVAS_BG);
        UIManager.put("TabbedPane.underlineColor", NAVY);
        UIManager.put("TabbedPane.selectedForeground", NAVY);
        UIManager.put("TabbedPane.tabHeight", 34);
        UIManager.put("Table.rowHeight", 28);
        UIManager.put("Table.alternateRowColor", TABLE_ALT_ROW);
        UIManager.put("Table.selectionBackground", TABLE_SEL_BG);
        UIManager.put("Table.selectionForeground", TEXT_DARK);
        UIManager.put("Table.gridColor", new Color(232, 237, 243));
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("TableHeader.background", TABLE_HEADER_BG);
        UIManager.put("TableHeader.foreground", NAVY);
        UIManager.put("TableHeader.height", 32);
        UIManager.put("ScrollPane.border", new LineBorder(CARD_BORDER, 1, true));
    }

    /**
     * Tüm ana panellerde kullanılan sade ve şık üst başlık çubuğunu oluşturur.
     */
    public static JPanel ustBaslikOlustur(String baslik, String rolEtiketi, String kullaniciAdi,
                                          Color arkaplan, Runnable onCikis) {
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(arkaplan);
        topBar.setBorder(new EmptyBorder(11, 18, 11, 18));

        JPanel sol = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        sol.setOpaque(false);
        JLabel lblBaslik = new JLabel(baslik);
        lblBaslik.setFont(lblBaslik.getFont().deriveFont(Font.BOLD, 15f));
        lblBaslik.setForeground(Color.WHITE);
        lblBaslik.setBorder(new EmptyBorder(0, 0, 0, 8));
        sol.add(lblBaslik);

        if (rolEtiketi != null && !rolEtiketi.isBlank()) {
            JLabel lblRol = new JLabel(rolEtiketi);
            lblRol.setFont(lblRol.getFont().deriveFont(Font.PLAIN, 11.5f));
            lblRol.setForeground(new Color(214, 228, 245));
            lblRol.setBorder(new CompoundBorder(
                    new LineBorder(new Color(255, 255, 255, 75), 1, true),
                    new EmptyBorder(2, 8, 2, 8)
            ));
            sol.add(lblRol);
        }

        JPanel sag = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        sag.setOpaque(false);
        JLabel lblKullanici = new JLabel(kullaniciAdi);
        lblKullanici.setFont(lblKullanici.getFont().deriveFont(Font.PLAIN, 13f));
        lblKullanici.setForeground(new Color(235, 243, 252));
        lblKullanici.setBorder(new EmptyBorder(0, 0, 0, 6));

        JButton btnCikis = new JButton("Çıkış Yap");
        btnCikis.setFocusPainted(false);
        btnCikis.addActionListener(e -> {
            if (onCikis != null) {
                onCikis.run();
            }
        });

        sag.add(lblKullanici);
        sag.add(btnCikis);

        topBar.add(sol, BorderLayout.WEST);
        topBar.add(sag, BorderLayout.EAST);
        return topBar;
    }

    /**
     * Beyaz arka planlı, ince kenarlıklı ve sade başlıklı kart paneli oluşturur.
     */
    public static JPanel kartPanel(String baslik, JComponent icerik) {
        JPanel kart = new JPanel(new BorderLayout(0, 6));
        kart.setBackground(CARD_BG);
        kart.setBorder(new CompoundBorder(
                new LineBorder(CARD_BORDER, 1, true),
                new EmptyBorder(10, 12, 10, 12)
        ));

        if (baslik != null && !baslik.isBlank()) {
            JLabel lbl = new JLabel(baslik);
            lbl.setFont(lbl.getFont().deriveFont(Font.BOLD, 12.5f));
            lbl.setForeground(NAVY);
            lbl.setBorder(new CompoundBorder(
                    new MatteBorder(0, 0, 1, 0, new Color(236, 241, 246)),
                    new EmptyBorder(0, 0, 5, 0)
            ));
            kart.add(lbl, BorderLayout.NORTH);
        }

        if (icerik instanceof JPanel p) {
            p.setOpaque(false);
        }
        kart.add(icerik, BorderLayout.CENTER);
        return kart;
    }

    public static void birincilButon(JButton btn) {
        btn.setBackground(NAVY);
        btn.setForeground(Color.WHITE);
        btn.setFont(btn.getFont().deriveFont(Font.BOLD, 12f));
        btn.setFocusPainted(false);
    }

    public static void basariButon(JButton btn) {
        btn.setBackground(SUCCESS);
        btn.setForeground(Color.WHITE);
        btn.setFont(btn.getFont().deriveFont(Font.BOLD, 12f));
        btn.setFocusPainted(false);
    }

    public static void tehlikeButon(JButton btn) {
        btn.setForeground(DANGER);
        btn.setFocusPainted(false);
    }

    public static void yerTutucu(JTextField field, String metin) {
        field.putClientProperty("JTextField.placeholderText", metin);
    }

    public static void tabloStil(JTable table) {
        table.setRowHeight(28);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(6, 1));
        table.setFillsViewportHeight(true);
        if (table.getTableHeader() != null) {
            table.getTableHeader().setFont(table.getTableHeader().getFont().deriveFont(Font.BOLD, 12f));
            table.getTableHeader().setReorderingAllowed(false);
        }
    }

    /**
     * Bilet indirim açıklamasını teknik yüzde ve küçüktür ifadelerinden arındırıp
     * kısa, öz ve insan dostu bir metne çevirir.
     */
    public static String kisaIndirimAciklamasi(Bilet b) {
        if (b == null) {
            return "-";
        }
        int oran = b.getIndirimOrani();
        String ham = b.getIndirimAciklamasi() != null ? b.getIndirimAciklamasi().toLowerCase(new Locale("tr", "TR")) : "";
        if (oran >= 30) {
            return "%30 İndirim (Yolcu ve kargo doluluğu düşük)";
        }
        if (oran == 20) {
            if (ham.contains("(kargo")) {
                return "%20 İndirim (Kargo doluluğu düşük)";
            }
            if (ham.contains("(yolcu")) {
                return "%20 İndirim (Yolcu doluluğu düşük)";
            }
            return "%20 İndirim (Doluluk düşük)";
        }
        return "İndirim yok (Doluluk yüksek)";
    }

    /**
     * Yolcunun beyan ettiği bagaj hakkını ve otomatik hesaplanan kabul aralığını sade biçimde döndürür.
     * Örnek: "40 kg (35–40)" veya "Bagajsız (0 kg)"
     */
    public static String beyanBagajMetni(Bilet b) {
        if (b == null || b.getBeyanBagajKg() == null) {
            return "-";
        }
        if (b.getBeyanBagajKg().compareTo(BigDecimal.ZERO) == 0) {
            return "Bagajsız (0 kg)";
        }
        return sayiFormatla(b.getBeyanBagajKg()) + " kg ("
                + sayiFormatla(b.getMinBagajKg()) + "–" + sayiFormatla(b.getBeyanBagajKg()) + ")";
    }

    public static String paraFormatla(BigDecimal tutar) {
        if (tutar == null) {
            return "-";
        }
        return sayiFormatla(tutar) + " TL";
    }

    public static String sayiFormatla(BigDecimal deger) {
        if (deger == null) {
            return "-";
        }
        DecimalFormatSymbols sym = new DecimalFormatSymbols(new Locale("tr", "TR"));
        sym.setGroupingSeparator('.');
        sym.setDecimalSeparator(',');
        BigDecimal stripped = deger.stripTrailingZeros();
        DecimalFormat df = (stripped.scale() <= 0)
                ? new DecimalFormat("#,##0", sym)
                : new DecimalFormat("#,##0.##", sym);
        return df.format(deger);
    }
}
