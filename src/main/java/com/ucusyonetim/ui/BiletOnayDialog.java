package com.ucusyonetim.ui;

import com.ucusyonetim.model.Bilet;
import com.ucusyonetim.model.Ucus;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.geom.Arc2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Bilet oluşturma sonrası gösterilen sade ve şık E-Bilet / Biniş Kartı penceresi.
 */
public class BiletOnayDialog extends JDialog {

    private static final Color BG_CANVAS = new Color(238, 242, 246);
    private static final Color NAVY = new Color(27, 54, 93);
    private static final Color NAVY_LIGHT = new Color(43, 108, 176);
    private static final Color GREEN = new Color(18, 128, 72);
    private static final Color GREEN_SOFT = new Color(225, 246, 235);
    private static final Color TEXT_DARK = new Color(26, 32, 44);
    private static final Color TEXT_MUTED = new Color(100, 116, 139);
    private static final Color BORDER_SUBTLE = new Color(213, 222, 233);
    private static final Color PRICE_BG = new Color(245, 248, 252);

    private static final DateTimeFormatter TARIH_FORMAT =
            DateTimeFormatter.ofPattern("d MMM yyyy", new Locale("tr", "TR"));
    private static final DateTimeFormatter SAAT_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm");

    public BiletOnayDialog(Window owner, Bilet bilet, Ucus ucus, String yolcuAdSoyad) {
        this(owner, bilet, ucus, yolcuAdSoyad, "Biletiniz onaylandı ve Biletlerim sekmesine eklendi.");
    }

    public BiletOnayDialog(Window owner, Bilet bilet, Ucus ucus, String yolcuAdSoyad, String altMesaj) {
        super(owner, "E-Bilet / Biniş Kartı — " + bilet.getPnrKodu(), ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(BG_CANVAS);
        root.setBorder(new EmptyBorder(16, 18, 14, 18));

        BoardingPassPanel kart = new BoardingPassPanel(bilet, ucus, yolcuAdSoyad);
        root.add(kart, BorderLayout.CENTER);

        // Alt çubuk: sade bilgi + Tamam butonu
        JPanel altBar = new JPanel(new BorderLayout());
        altBar.setOpaque(false);

        JLabel lblBilgi = new JLabel(altMesaj != null ? altMesaj : "Bilet işlemi tamamlandı.");
        lblBilgi.setFont(lblBilgi.getFont().deriveFont(Font.PLAIN, 12f));
        lblBilgi.setForeground(TEXT_MUTED);

        JButton btnTamam = new JButton("Tamam");
        btnTamam.setFont(btnTamam.getFont().deriveFont(Font.BOLD, 12.5f));
        btnTamam.setPreferredSize(new Dimension(110, 32));
        btnTamam.addActionListener(e -> dispose());

        altBar.add(lblBilgi, BorderLayout.WEST);
        altBar.add(btnTamam, BorderLayout.EAST);
        root.add(altBar, BorderLayout.SOUTH);

        setContentPane(root);
        getRootPane().setDefaultButton(btnTamam);
        getRootPane().registerKeyboardAction(
                e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW
        );

        pack();
        setLocationRelativeTo(owner);
    }

    private static class BoardingPassPanel extends JPanel {
        private final Bilet bilet;
        private final Ucus ucus;
        private final String yolcuAdSoyad;

        BoardingPassPanel(Bilet bilet, Ucus ucus, String yolcuAdSoyad) {
            this.bilet = bilet;
            this.ucus = ucus;
            this.yolcuAdSoyad = (yolcuAdSoyad != null && !yolcuAdSoyad.isBlank()) ? yolcuAdSoyad : "-";
            setPreferredSize(new Dimension(560, 372));
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);

            int w = getWidth();
            int h = getHeight();
            int r = 14;
            int headerH = 56;
            int perfY = 170;

            // Hafif kart gölgesi
            g2.setColor(new Color(15, 23, 42, 18));
            g2.fill(new RoundRectangle2D.Double(2, 4, w - 4, h - 5, r, r));

            // Beyaz bilet gövdesi
            Shape cardShape = new RoundRectangle2D.Double(0, 0, w - 2, h - 4, r, r);
            g2.setColor(Color.WHITE);
            g2.fill(cardShape);

            // Üst lacivert başlık şeridi (kart şekline kırpılmış)
            Shape oldClip = g2.getClip();
            g2.setClip(cardShape);
            GradientPaint gp = new GradientPaint(0, 0, NAVY, w, headerH, new Color(36, 76, 130));
            g2.setPaint(gp);
            g2.fillRect(0, 0, w, headerH);

            // Başlık metinleri
            g2.setColor(Color.WHITE);
            drawPlaneIcon(g2, 22, 20, 16, Color.WHITE);
            g2.setFont(new Font("SansSerif", Font.BOLD, 14));
            g2.drawString("E-BİLET  /  BİNİŞ KARTI", 46, 28);
            g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
            g2.setColor(new Color(205, 220, 240));
            g2.drawString("ULUSLARARASI UÇUŞ OPERASYONU", 46, 44);

            // Sağ üst: Uçuş kodu + ONAYLI rozeti
            String ucusKodu = (ucus != null && ucus.getUcusKodu() != null)
                    ? ucus.getUcusKodu() : safe(bilet.getUcusKodu());
            g2.setFont(new Font("SansSerif", Font.BOLD, 15));
            FontMetrics fmCode = g2.getFontMetrics();
            int badgeW = 68;
            int badgeH = 22;
            int badgeX = w - badgeW - 20;
            int badgeY = 17;

            g2.setColor(Color.WHITE);
            g2.drawString(ucusKodu, badgeX - fmCode.stringWidth(ucusKodu) - 14, 34);

            String durumTxt = (bilet.getBiletDurumu() != null && !bilet.getBiletDurumu().isBlank())
                    ? bilet.getBiletDurumu() : "ONAYLI";
            boolean iptal = "IPTAL".equals(durumTxt);
            g2.setColor(iptal ? new Color(254, 226, 226) : GREEN_SOFT);
            g2.fill(new RoundRectangle2D.Double(badgeX, badgeY, badgeW, badgeH, 11, 11));
            g2.setColor(iptal ? new Color(185, 28, 28) : GREEN);
            g2.setFont(new Font("SansSerif", Font.BOLD, 10));
            FontMetrics fmBadge = g2.getFontMetrics();
            g2.drawString(durumTxt,
                    badgeX + (badgeW - fmBadge.stringWidth(durumTxt)) / 2,
                    badgeY + 15);

            // ROTA BÖLÜMÜ (Kalkış IATA ---> Varış IATA)
            String kalkisIata = (ucus != null && ucus.getKalkisIata() != null) ? ucus.getKalkisIata() : "---";
            String kalkisSehir = (ucus != null && ucus.getKalkisSehir() != null) ? ucus.getKalkisSehir() : "";
            String varisIata = (ucus != null && ucus.getVarisIata() != null) ? ucus.getVarisIata() : "---";
            String varisSehir = (ucus != null && ucus.getVarisSehir() != null) ? ucus.getVarisSehir() : "";

            // Sol IATA
            g2.setColor(NAVY);
            g2.setFont(new Font("SansSerif", Font.BOLD, 30));
            g2.drawString(kalkisIata, 28, 112);
            g2.setColor(TEXT_MUTED);
            g2.setFont(new Font("SansSerif", Font.PLAIN, 12));
            g2.drawString(kalkisSehir, 28, 132);

            // Sağ IATA (sağa hizalı)
            g2.setColor(NAVY);
            g2.setFont(new Font("SansSerif", Font.BOLD, 30));
            FontMetrics fmIata = g2.getFontMetrics();
            g2.drawString(varisIata, w - 30 - fmIata.stringWidth(varisIata), 112);
            g2.setColor(TEXT_MUTED);
            g2.setFont(new Font("SansSerif", Font.PLAIN, 12));
            FontMetrics fmCity = g2.getFontMetrics();
            g2.drawString(varisSehir, w - 30 - fmCity.stringWidth(varisSehir), 132);

            // Orta rota çizgisi, uçak ikonu ve tarih/saat
            int lineStartX = 148;
            int lineEndX = w - 150;
            int lineY = 102;
            Stroke origStroke = g2.getStroke();
            g2.setColor(new Color(180, 195, 215));
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 0, new float[]{5, 5}, 0));
            g2.drawLine(lineStartX, lineY, lineEndX, lineY);
            g2.setStroke(origStroke);

            // Başlangıç/bitiş noktaları
            g2.setColor(NAVY_LIGHT);
            g2.fillOval(lineStartX - 3, lineY - 3, 7, 7);
            g2.fillOval(lineEndX - 3, lineY - 3, 7, 7);

            // Ortadaki küçük uçak
            int midX = (lineStartX + lineEndX) / 2;
            g2.setColor(Color.WHITE);
            g2.fillRect(midX - 13, lineY - 10, 26, 20);
            drawPlaneIcon(g2, midX - 9, lineY - 8, 17, NAVY_LIGHT);

            // Tarih ve saat bilgisi
            if (ucus != null && ucus.getKalkisZamani() != null && ucus.getVarisZamani() != null) {
                String tarihStr = ucus.getKalkisZamani().toLocalDateTime().format(TARIH_FORMAT);
                String saatStr = ucus.getKalkisZamani().toLocalDateTime().format(SAAT_FORMAT)
                        + "  →  " + ucus.getVarisZamani().toLocalDateTime().format(SAAT_FORMAT);

                g2.setFont(new Font("SansSerif", Font.BOLD, 12));
                g2.setColor(TEXT_DARK);
                FontMetrics fmT = g2.getFontMetrics();
                g2.drawString(tarihStr, midX - fmT.stringWidth(tarihStr) / 2, 84);

                g2.setFont(new Font("SansSerif", Font.PLAIN, 12));
                g2.setColor(TEXT_MUTED);
                FontMetrics fmS = g2.getFontMetrics();
                g2.drawString(saatStr, midX - fmS.stringWidth(saatStr) / 2, 126);
            }

            // Kesik bilet yırtma çizgisi
            g2.setColor(BORDER_SUBTLE);
            g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 0, new float[]{6, 5}, 0));
            g2.drawLine(14, perfY, w - 16, perfY);
            g2.setStroke(origStroke);

            // DETAY BİLGİLERİ (4 Sütun: Yolcu, PNR, Koltuk, Bagaj Hakkı)
            int labelY = perfY + 24;
            int valY = perfY + 43;
            int subY = perfY + 58;

            drawField(g2, "YOLCU", truncate(yolcuAdSoyad, 22), null, 28, labelY, valY, subY, TEXT_DARK, 13.5f);
            drawField(g2, "PNR KODU", safe(bilet.getPnrKodu()), null, 220, labelY, valY, subY, NAVY, 14f);
            drawField(g2, "KOLTUK", safe(bilet.getKoltukNo()), null, 342, labelY, valY, subY, NAVY, 15f);

            boolean bagajsiz = bilet.getBeyanBagajKg() != null && bilet.getBeyanBagajKg().compareTo(BigDecimal.ZERO) == 0;
            String beyanAna = bagajsiz ? "0 kg" : (sayiFormatla(bilet.getBeyanBagajKg()) + " kg");
            String beyanAlt = bagajsiz
                    ? "Bagajsız uçuş"
                    : ("İzinli: " + sayiFormatla(bilet.getMinBagajKg()) + "–" + sayiFormatla(bilet.getBeyanBagajKg()) + " kg");
            drawField(g2, "BAGAJ HAKKI", beyanAna, beyanAlt, 426, labelY, valY, subY, TEXT_DARK, 13.5f);

            // FİYAT ÖZET ŞERİDİ
            int priceX = 22;
            int priceY = perfY + 72;
            int priceW = w - 46;
            int priceH = 56;

            g2.setColor(PRICE_BG);
            g2.fill(new RoundRectangle2D.Double(priceX, priceY, priceW, priceH, 10, 10));
            g2.setColor(new Color(224, 232, 242));
            g2.draw(new RoundRectangle2D.Double(priceX, priceY, priceW, priceH, 10, 10));

            // Sol fiyat kalemleri
            int pLabelY = priceY + 20;
            int pValY = priceY + 41;
            drawField(g2, "BAZ FİYAT", paraFormatla(bilet.getBazFiyat()), null,
                    priceX + 16, pLabelY, pValY, 0, TEXT_DARK, 12.5f);

            String indStr = bilet.getIndirimOrani() > 0 ? ("%" + bilet.getIndirimOrani() + " İndirim") : "Yok";
            Color indCol = bilet.getIndirimOrani() > 0 ? GREEN : TEXT_MUTED;
            drawField(g2, "İNDİRİM", indStr, null,
                    priceX + 124, pLabelY, pValY, 0, indCol, 12.5f);

            drawField(g2, "EK BAGAJ", "+" + paraFormatla(bilet.getEkBagajUcreti()), null,
                    priceX + 232, pLabelY, pValY, 0, TEXT_DARK, 12.5f);

            // Sağ toplam tutar
            String toplamLabel = "ÖDENEN TOPLAM";
            String toplamVal = paraFormatla(bilet.getOdenenFiyat());
            g2.setFont(new Font("SansSerif", Font.BOLD, 10));
            g2.setColor(TEXT_MUTED);
            FontMetrics fmTL = g2.getFontMetrics();
            g2.drawString(toplamLabel, priceX + priceW - 16 - fmTL.stringWidth(toplamLabel), pLabelY);

            g2.setFont(new Font("SansSerif", Font.BOLD, 17));
            g2.setColor(bilet.getIndirimOrani() > 0 ? GREEN : NAVY);
            FontMetrics fmTV = g2.getFontMetrics();
            g2.drawString(toplamVal, priceX + priceW - 16 - fmTV.stringWidth(toplamVal), pValY + 2);

            // ALT MİNİ BARKOD ŞERİDİ (Sade, şık biniş kartı dokunuşu)
            drawBarcodeStrip(g2, safe(bilet.getPnrKodu()) + "-" + ucusKodu + "-" + safe(bilet.getKoltukNo()),
                    28, priceY + priceH + 14, w - 58, 28);

            // Dış çerçeve
            g2.setClip(oldClip);
            g2.setColor(BORDER_SUBTLE);
            g2.draw(cardShape);

            // Yan yarım daire bilet çentikleri
            int notchR = 9;
            g2.setColor(BG_CANVAS);
            g2.fill(new Arc2D.Double(-notchR, perfY - notchR, notchR * 2, notchR * 2, -90, 180, Arc2D.PIE));
            g2.fill(new Arc2D.Double(w - 2 - notchR, perfY - notchR, notchR * 2, notchR * 2, 90, 180, Arc2D.PIE));
            g2.setColor(BORDER_SUBTLE);
            g2.draw(new Arc2D.Double(-notchR, perfY - notchR, notchR * 2, notchR * 2, -90, 180, Arc2D.OPEN));
            g2.draw(new Arc2D.Double(w - 2 - notchR, perfY - notchR, notchR * 2, notchR * 2, 90, 180, Arc2D.OPEN));

            g2.dispose();
        }

        private void drawField(Graphics2D g2, String label, String value, String sub,
                               int x, int labelY, int valY, int subY, Color valColor, float valSize) {
            g2.setFont(new Font("SansSerif", Font.BOLD, 10));
            g2.setColor(TEXT_MUTED);
            g2.drawString(label, x, labelY);

            g2.setFont(new Font("SansSerif", Font.BOLD, Math.round(valSize)));
            g2.setColor(valColor);
            g2.drawString(value, x, valY);

            if (sub != null) {
                g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
                g2.setColor(TEXT_MUTED);
                g2.drawString(sub, x, subY);
            }
        }

        private void drawPlaneIcon(Graphics2D g2, int x, int y, int size, Color color) {
            Graphics2D pg = (Graphics2D) g2.create();
            pg.translate(x, y);
            double s = size / 24.0;
            pg.scale(s, s);
            Path2D plane = new Path2D.Double();
            plane.moveTo(22, 12);
            plane.lineTo(15, 9.5);
            plane.lineTo(10, 2);
            plane.lineTo(7.5, 2);
            plane.lineTo(10.5, 9.5);
            plane.lineTo(5, 10);
            plane.lineTo(2.5, 7);
            plane.lineTo(1, 7);
            plane.lineTo(2.5, 12);
            plane.lineTo(1, 17);
            plane.lineTo(2.5, 17);
            plane.lineTo(5, 14);
            plane.lineTo(10.5, 14.5);
            plane.lineTo(7.5, 22);
            plane.lineTo(10, 22);
            plane.lineTo(15, 14.5);
            plane.closePath();
            pg.setColor(color);
            pg.fill(plane);
            pg.dispose();
        }

        private void drawBarcodeStrip(Graphics2D g2, String seedText, int x, int y, int width, int height) {
            int barAreaW = 200;
            int bx = x;
            int hash = seedText.hashCode();
            g2.setColor(new Color(51, 65, 85));
            int i = 0;
            while (bx < x + barAreaW) {
                int v = Math.abs((hash + i * 31 + seedText.charAt(i % seedText.length()) * 17) % 7);
                int barW = (v < 2) ? 3 : (v < 5 ? 2 : 1);
                int gap = (v % 2 == 0) ? 2 : 3;
                if (bx + barW <= x + barAreaW) {
                    g2.fillRect(bx, y, barW, height);
                }
                bx += barW + gap;
                i++;
            }

            g2.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
            g2.setColor(TEXT_MUTED);
            FontMetrics fm = g2.getFontMetrics();
            String codeTxt = seedText;
            g2.drawString(codeTxt, x + width - fm.stringWidth(codeTxt), y + height - 8);
        }
    }

    private static String safe(String s) {
        return (s != null && !s.isBlank()) ? s : "-";
    }

    private static String truncate(String s, int max) {
        if (s == null) return "-";
        return s.length() <= max ? s : (s.substring(0, max - 1) + "…");
    }

    private static String paraFormatla(BigDecimal tutar) {
        if (tutar == null) return "-";
        return sayiFormatla(tutar) + " TL";
    }

    private static String sayiFormatla(BigDecimal deger) {
        if (deger == null) return "-";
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
