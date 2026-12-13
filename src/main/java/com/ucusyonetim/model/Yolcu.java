package com.ucusyonetim.model;

public class Yolcu {
    private int id;
    private Integer kullaniciId;
    private String tcKimlikNo;
    private String ad;
    private String soyad;
    private String telefon;
    private String email;

    public Yolcu() {
    }

    public Yolcu(int id, Integer kullaniciId, String tcKimlikNo, String ad, String soyad, String telefon, String email) {
        this.id = id;
        this.kullaniciId = kullaniciId;
        this.tcKimlikNo = tcKimlikNo;
        this.ad = ad;
        this.soyad = soyad;
        this.telefon = telefon;
        this.email = email;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Integer getKullaniciId() {
        return kullaniciId;
    }

    public void setKullaniciId(Integer kullaniciId) {
        this.kullaniciId = kullaniciId;
    }

    public String getTcKimlikNo() {
        return tcKimlikNo;
    }

    public void setTcKimlikNo(String tcKimlikNo) {
        this.tcKimlikNo = tcKimlikNo;
    }

    public String getAd() {
        return ad;
    }

    public void setAd(String ad) {
        this.ad = ad;
    }

    public String getSoyad() {
        return soyad;
    }

    public void setSoyad(String soyad) {
        this.soyad = soyad;
    }

    public String getTelefon() {
        return telefon;
    }

    public void setTelefon(String telefon) {
        this.telefon = telefon;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getAdSoyad() {
        return ad + " " + soyad;
    }

    @Override
    public String toString() {
        return ad + " " + soyad + " (TC: " + tcKimlikNo + ")";
    }
}
