package com.ucusyonetim.model;

import java.math.BigDecimal;

public class Ucak {
    private int id;
    private String kuyrukNo;
    private String model;
    private int koltukKapasitesi;
    private BigDecimal maxKargoKapasitesiKg;

    public Ucak() {
    }

    public Ucak(int id, String kuyrukNo, String model, int koltukKapasitesi, BigDecimal maxKargoKapasitesiKg) {
        this.id = id;
        this.kuyrukNo = kuyrukNo;
        this.model = model;
        this.koltukKapasitesi = koltukKapasitesi;
        this.maxKargoKapasitesiKg = maxKargoKapasitesiKg;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getKuyrukNo() {
        return kuyrukNo;
    }

    public void setKuyrukNo(String kuyrukNo) {
        this.kuyrukNo = kuyrukNo;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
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

    @Override
    public String toString() {
        return kuyrukNo + " - " + model + " (Max Kargo: " + maxKargoKapasitesiKg + " kg)";
    }
}
