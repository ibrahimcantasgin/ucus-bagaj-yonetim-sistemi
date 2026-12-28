package com.ucusyonetim.model;

import java.math.BigDecimal;
import java.sql.Timestamp;

public class Ucus {
    private int id;
    private String ucusKodu;
    private int ucakId;
    private int kalkisHavalimaniId;
    private int varisHavalimaniId;
    private Timestamp kalkisZamani;
    private Timestamp varisZamani;
    private BigDecimal mevcutKargoYukuKg;
    private int mevcutYolcuSayisi;
    private BigDecimal biletFiyati;
    private String durum;

    // JOIN ile gelen görüntüleme alanları
    private String ucakKuyrukNo;
    private String ucakModel;
    private int koltukKapasitesi;
    private BigDecimal maxKargoKapasitesiKg;
    private String kalkisIata;
    private String kalkisSehir;
    private String varisIata;
    private String varisSehir;
    private int teslimBekleyenBagajSayisi;

    public Ucus() {
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getUcusKodu() {
        return ucusKodu;
    }

    public void setUcusKodu(String ucusKodu) {
        this.ucusKodu = ucusKodu;
    }

    public int getUcakId() {
        return ucakId;
    }

    public void setUcakId(int ucakId) {
        this.ucakId = ucakId;
    }

    public int getKalkisHavalimaniId() {
        return kalkisHavalimaniId;
    }

    public void setKalkisHavalimaniId(int kalkisHavalimaniId) {
        this.kalkisHavalimaniId = kalkisHavalimaniId;
    }

    public int getVarisHavalimaniId() {
        return varisHavalimaniId;
    }

    public void setVarisHavalimaniId(int varisHavalimaniId) {
        this.varisHavalimaniId = varisHavalimaniId;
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

    public BigDecimal getMevcutKargoYukuKg() {
        return mevcutKargoYukuKg;
    }

    public void setMevcutKargoYukuKg(BigDecimal mevcutKargoYukuKg) {
        this.mevcutKargoYukuKg = mevcutKargoYukuKg;
    }

    public int getMevcutYolcuSayisi() {
        return mevcutYolcuSayisi;
    }

    public void setMevcutYolcuSayisi(int mevcutYolcuSayisi) {
        this.mevcutYolcuSayisi = mevcutYolcuSayisi;
    }

    public BigDecimal getBiletFiyati() {
        return biletFiyati;
    }

    public void setBiletFiyati(BigDecimal biletFiyati) {
        this.biletFiyati = biletFiyati;
    }

    public String getDurum() {
        return durum;
    }

    public void setDurum(String durum) {
        this.durum = durum;
    }

    public String getUcakKuyrukNo() {
        return ucakKuyrukNo;
    }

    public void setUcakKuyrukNo(String ucakKuyrukNo) {
        this.ucakKuyrukNo = ucakKuyrukNo;
    }

    public String getUcakModel() {
        return ucakModel;
    }

    public void setUcakModel(String ucakModel) {
        this.ucakModel = ucakModel;
    }

    public int getKoltukKapasitesi() {
        return koltukKapasitesi;
    }

    public void setKoltukKapasitesi(int koltukKapasitesi) {
        this.koltukKapasitesi = koltukKapasitesi;
    }

    public BigDecimal getMaxKargoKapasitesiKg() {
        return maxKargoKapasitesiKg;
    }

    public void setMaxKargoKapasitesiKg(BigDecimal maxKargoKapasitesiKg) {
        this.maxKargoKapasitesiKg = maxKargoKapasitesiKg;
    }

    public String getKalkisIata() {
        return kalkisIata;
    }

    public void setKalkisIata(String kalkisIata) {
        this.kalkisIata = kalkisIata;
    }

    public String getKalkisSehir() {
        return kalkisSehir;
    }

    public void setKalkisSehir(String kalkisSehir) {
        this.kalkisSehir = kalkisSehir;
    }

    public String getVarisIata() {
        return varisIata;
    }

    public void setVarisIata(String varisIata) {
        this.varisIata = varisIata;
    }

    public String getVarisSehir() {
        return varisSehir;
    }

    public void setVarisSehir(String varisSehir) {
        this.varisSehir = varisSehir;
    }

    public int getTeslimBekleyenBagajSayisi() {
        return teslimBekleyenBagajSayisi;
    }

    public void setTeslimBekleyenBagajSayisi(int teslimBekleyenBagajSayisi) {
        this.teslimBekleyenBagajSayisi = teslimBekleyenBagajSayisi;
    }

    public String getGuzergah() {
        if (kalkisIata != null && varisIata != null) {
            return kalkisIata + " (" + kalkisSehir + ") -> " + varisIata + " (" + varisSehir + ")";
        }
        return kalkisHavalimaniId + " -> " + varisHavalimaniId;
    }

    @Override
    public String toString() {
        String rota = (kalkisIata != null && varisIata != null) ? (kalkisIata + " -> " + varisIata) : "";
        String yolcu = (koltukKapasitesi > 0) ? String.format(" | Yolcu: %d/%d", mevcutYolcuSayisi, koltukKapasitesi) : "";
        String kargo = (mevcutKargoYukuKg != null && maxKargoKapasitesiKg != null)
                ? String.format(" | Kargo: %s/%s kg", mevcutKargoYukuKg, maxKargoKapasitesiKg)
                : "";
        String fiyat = (biletFiyati != null) ? (" | " + biletFiyati + " TL") : "";
        return ucusKodu + (rota.isEmpty() ? "" : " (" + rota + ")") + yolcu + kargo + fiyat;
    }
}
