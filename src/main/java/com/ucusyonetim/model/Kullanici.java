package com.ucusyonetim.model;

import java.sql.Timestamp;

public class Kullanici {
    private int id;
    private String kullaniciAdi;
    private String sifre;
    private String adSoyad;
    private String rol;
    private Timestamp olusturmaTarihi;

    public Kullanici() {
    }

    public Kullanici(int id, String kullaniciAdi, String sifre, String adSoyad, String rol, Timestamp olusturmaTarihi) {
        this.id = id;
        this.kullaniciAdi = kullaniciAdi;
        this.sifre = sifre;
        this.adSoyad = adSoyad;
        this.rol = rol;
        this.olusturmaTarihi = olusturmaTarihi;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getKullaniciAdi() {
        return kullaniciAdi;
    }

    public void setKullaniciAdi(String kullaniciAdi) {
        this.kullaniciAdi = kullaniciAdi;
    }

    public String getSifre() {
        return sifre;
    }

    public void setSifre(String sifre) {
        this.sifre = sifre;
    }

    public String getAdSoyad() {
        return adSoyad;
    }

    public void setAdSoyad(String adSoyad) {
        this.adSoyad = adSoyad;
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }

    public Timestamp getOlusturmaTarihi() {
        return olusturmaTarihi;
    }

    public void setOlusturmaTarihi(Timestamp olusturmaTarihi) {
        this.olusturmaTarihi = olusturmaTarihi;
    }

    public boolean isKontrolGorevlisi() {
        return "KONTROL_GOREVLISI".equals(rol);
    }

    public boolean isBagajPersoneli() {
        return "BAGAJ_PERSONELI".equals(rol);
    }

    public boolean isYolcu() {
        return "YOLCU".equals(rol);
    }

    @Override
    public String toString() {
        return adSoyad + " (" + kullaniciAdi + ")";
    }
}
