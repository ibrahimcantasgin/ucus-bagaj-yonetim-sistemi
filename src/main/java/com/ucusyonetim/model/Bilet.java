package com.ucusyonetim.model;

public class Bilet {
    private int id;
    private String pnrKodu;
    private int ucusId;
    private int yolcuId;
    private String koltukNo;
    private String biletDurumu;

    // JOIN ile gelen görüntüleme alanları
    private String ucusKodu;
    private String guzergah;
    private String yolcuAdSoyad;
    private String yolcuTc;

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

    public String getUcusKodu() {
        return ucusKodu;
    }

    public void setUcusKodu(String ucusKodu) {
        this.ucusKodu = ucusKodu;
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

    @Override
    public String toString() {
        String ucusBilgi = (ucusKodu != null) ? ucusKodu : ("Uçuş#" + ucusId);
        String yolcuBilgi = (yolcuAdSoyad != null) ? (" - " + yolcuAdSoyad) : "";
        return pnrKodu + " | " + ucusBilgi + " | Koltuk: " + koltukNo + yolcuBilgi;
    }
}
