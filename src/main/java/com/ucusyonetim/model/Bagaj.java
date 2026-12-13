package com.ucusyonetim.model;

import java.math.BigDecimal;

public class Bagaj {
    private int id;
    private int biletId;
    private String bagajEtiketNo;
    private BigDecimal agirlikKg;
    private String bagajTipi;
    private String durum;

    // JOIN ile gelen görüntüleme alanları
    private String pnrKodu;
    private int ucusId;
    private String ucusKodu;
    private String yolcuAdSoyad;
    private String koltukNo;

    public Bagaj() {
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getBiletId() {
        return biletId;
    }

    public void setBiletId(int biletId) {
        this.biletId = biletId;
    }

    public String getBagajEtiketNo() {
        return bagajEtiketNo;
    }

    public void setBagajEtiketNo(String bagajEtiketNo) {
        this.bagajEtiketNo = bagajEtiketNo;
    }

    public BigDecimal getAgirlikKg() {
        return agirlikKg;
    }

    public void setAgirlikKg(BigDecimal agirlikKg) {
        this.agirlikKg = agirlikKg;
    }

    public String getBagajTipi() {
        return bagajTipi;
    }

    public void setBagajTipi(String bagajTipi) {
        this.bagajTipi = bagajTipi;
    }

    public String getDurum() {
        return durum;
    }

    public void setDurum(String durum) {
        this.durum = durum;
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

    public String getUcusKodu() {
        return ucusKodu;
    }

    public void setUcusKodu(String ucusKodu) {
        this.ucusKodu = ucusKodu;
    }

    public String getYolcuAdSoyad() {
        return yolcuAdSoyad;
    }

    public void setYolcuAdSoyad(String yolcuAdSoyad) {
        this.yolcuAdSoyad = yolcuAdSoyad;
    }

    public String getKoltukNo() {
        return koltukNo;
    }

    public void setKoltukNo(String koltukNo) {
        this.koltukNo = koltukNo;
    }

    @Override
    public String toString() {
        return bagajEtiketNo + " (" + agirlikKg + " kg)";
    }
}
