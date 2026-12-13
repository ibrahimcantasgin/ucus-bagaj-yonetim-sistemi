package com.ucusyonetim.model;

public class Havalimani {
    private int id;
    private String iataKodu;
    private String ad;
    private String sehir;

    public Havalimani() {
    }

    public Havalimani(int id, String iataKodu, String ad, String sehir) {
        this.id = id;
        this.iataKodu = iataKodu;
        this.ad = ad;
        this.sehir = sehir;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getIataKodu() {
        return iataKodu;
    }

    public void setIataKodu(String iataKodu) {
        this.iataKodu = iataKodu;
    }

    public String getAd() {
        return ad;
    }

    public void setAd(String ad) {
        this.ad = ad;
    }

    public String getSehir() {
        return sehir;
    }

    public void setSehir(String sehir) {
        this.sehir = sehir;
    }

    @Override
    public String toString() {
        return iataKodu + " - " + sehir + " (" + ad + ")";
    }
}
