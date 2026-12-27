package com.ucusyonetim.model;

import java.math.BigDecimal;
import java.sql.Timestamp;

public class Bilet {
    private int id;
    private String pnrKodu;
    private int ucusId;
    private int yolcuId;
    private String koltukNo;
    private String biletDurumu;
    private BigDecimal beyanBagajKg;
    private BigDecimal bazFiyat;
    private int indirimOrani;
    private BigDecimal ekBagajUcreti;
    private BigDecimal odenenFiyat;
    private String indirimAciklamasi;

    // JOIN / alt sorgu ile gelen görüntüleme alanları
    private String ucusKodu;
    private Timestamp kalkisZamani;
    private Timestamp varisZamani;
    private String ucusDurumu;
    private String guzergah;
    private String yolcuAdSoyad;
    private String yolcuTc;
    private BigDecimal mevcutBagajToplamKg;

    public Bilet() {
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getPnrKodu() {
        return pnrKodu;
    }

    public void setPnrKodu(String pnrKodu) {
        this.pnrKodu = pnrKodu;
    }

    public int getUcusId() {
        return ucusId;
    }

    public void setUcusId(int ucusId) {
        this.ucusId = ucusId;
    }

    public int getYolcuId() {
        return yolcuId;
    }

    public void setYolcuId(int yolcuId) {
        this.yolcuId = yolcuId;
    }

    public String getKoltukNo() {
        return koltukNo;
    }

    public void setKoltukNo(String koltukNo) {
        this.koltukNo = koltukNo;
    }

    public String getBiletDurumu() {
        return biletDurumu;
    }

    public void setBiletDurumu(String biletDurumu) {
        this.biletDurumu = biletDurumu;
    }

    public BigDecimal getBeyanBagajKg() {
        return beyanBagajKg;
    }

    public void setBeyanBagajKg(BigDecimal beyanBagajKg) {
        this.beyanBagajKg = beyanBagajKg;
    }

    public BigDecimal getMinBagajKg() {
        if (beyanBagajKg == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal min = beyanBagajKg.subtract(BigDecimal.valueOf(5));
        return min.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : min;
    }

    public String getBagajAraligiMetni() {
        if (beyanBagajKg == null) {
            return "-";
        }
        return getMinBagajKg() + " - " + beyanBagajKg + " kg";
    }

    public BigDecimal getBazFiyat() {
        return bazFiyat;
    }

    public void setBazFiyat(BigDecimal bazFiyat) {
        this.bazFiyat = bazFiyat;
    }

    public int getIndirimOrani() {
        return indirimOrani;
    }

    public void setIndirimOrani(int indirimOrani) {
        this.indirimOrani = indirimOrani;
    }

    public BigDecimal getEkBagajUcreti() {
        return ekBagajUcreti;
    }

    public void setEkBagajUcreti(BigDecimal ekBagajUcreti) {
        this.ekBagajUcreti = ekBagajUcreti;
    }

    public BigDecimal getOdenenFiyat() {
        return odenenFiyat;
    }

    public void setOdenenFiyat(BigDecimal odenenFiyat) {
        this.odenenFiyat = odenenFiyat;
    }

    public String getIndirimAciklamasi() {
        return indirimAciklamasi;
    }

    public void setIndirimAciklamasi(String indirimAciklamasi) {
        this.indirimAciklamasi = indirimAciklamasi;
    }

    public String getUcusKodu() {
        return ucusKodu;
    }

    public void setUcusKodu(String ucusKodu) {
        this.ucusKodu = ucusKodu;
    }

    public Timestamp getKalkisZamani() {
        return kalkisZamani;
    }

    public void setKalkisZamani(Timestamp kalkisZamani) {
        this.kalkisZamani = kalkisZamani;
    }

    public Timestamp getVarisZamani() {
        return varisZamani;
    }

    public void setVarisZamani(Timestamp varisZamani) {
        this.varisZamani = varisZamani;
    }

    public String getUcusDurumu() {
        return ucusDurumu;
    }

    public void setUcusDurumu(String ucusDurumu) {
        this.ucusDurumu = ucusDurumu;
    }

    public String getGuzergah() {
        return guzergah;
    }

    public void setGuzergah(String guzergah) {
        this.guzergah = guzergah;
    }

    public String getYolcuAdSoyad() {
        return yolcuAdSoyad;
    }

    public void setYolcuAdSoyad(String yolcuAdSoyad) {
        this.yolcuAdSoyad = yolcuAdSoyad;
    }

    public String getYolcuTc() {
        return yolcuTc;
    }

    public void setYolcuTc(String yolcuTc) {
        this.yolcuTc = yolcuTc;
    }

    public BigDecimal getMevcutBagajToplamKg() {
        return mevcutBagajToplamKg;
    }

    public void setMevcutBagajToplamKg(BigDecimal mevcutBagajToplamKg) {
        this.mevcutBagajToplamKg = mevcutBagajToplamKg;
    }

    @Override
    public String toString() {
        String ucusBilgi = (ucusKodu != null) ? ucusKodu : ("Uçuş#" + ucusId);
        String yolcuBilgi = (yolcuAdSoyad != null) ? (" - " + yolcuAdSoyad) : "";
        String beyanBilgi = (beyanBagajKg != null)
                ? (" [Aralık: " + getMinBagajKg() + "-" + beyanBagajKg + " kg | Mevcut: "
                + (mevcutBagajToplamKg != null ? mevcutBagajToplamKg : BigDecimal.ZERO) + " kg]")
                : "";
        return pnrKodu + " | " + ucusBilgi + " | Koltuk: " + koltukNo + yolcuBilgi + beyanBilgi;
    }
}
