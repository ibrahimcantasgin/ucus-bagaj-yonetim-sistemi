# Uluslararası Uçuş Operasyon ve Bagaj Yönetim Sistemi

Java 17, saf JDBC (PostgreSQL), Java Swing ve FlatLaf kullanılarak geliştirilmiş; **3NF normalizasyona** uygun, **Stored Procedure**, **SQL Function**, **Trigger**, **SHA-256 şifre güvenliği** ve **3 farklı kullanıcı yetki rolü** içeren masaüstü uçuş operasyon ve bagaj yönetim uygulamasıdır.

## Öne Çıkan Özellikler

- **Saf JDBC Mimarisi:** ORM (Hibernate/JPA) kullanılmadan tüm CRUD, JOIN, `FUNCTION` ve `CALL` Stored Procedure işlemleri doğrudan JDBC ile yürütülür.
- **Otomatik & İdempotent Veritabanı Kurulumu (`DatabaseInitializer`):** Uygulama açıldığında `ucus_bagaj_db` veritabanını, `database/schema.sql` şemasını ve `database/seed.sql` başlangıç verilerini otomatik kurar ve senkronize eder.
- **3NF Normalizasyon (8 Tablo):** `kullanicilar`, `havalimanlari`, `ucaklar`, `ucuslar`, `yolcular`, `biletler`, `bagajlar` ve `islem_loglari` tabloları ilişkisel bütünlük kısıtları (`CHECK`, `UNIQUE`, `FOREIGN KEY`) ile tasarlanmıştır. Yolcu profiline bağlı hesaplarda ad-soyad tekrarı `trg_yolcu_kullanici_ad_tekillik` trigger'ı ile engellenir.
- **Dinamik Fiyatlandırma & Kademeli Bagaj Ücretlendirmesi (`fn_bilet_fiyat_hesapla`):**
  - Yolcu ve kargo doluluk oranlarının her ikisi de `< %50` ise **%30**, yalnızca biri `< %50` ise **%20**, ikisi de `>= %50` ise **%0** indirim uygulanır.
  - Bilet alımında beyan edilen bagaj ağırlığına göre kademeli ek ücret hesaplanır (`0 kg: bagajsız +0 TL`, `1-40 kg: +0 TL`, `40-60 kg: +2000 TL`, `60-80 kg: +4000 TL`, `80-100 kg: +6000 TL`, `>100 kg` yasak), uçağın kalan kargo rezervasyonu doğrulanır ve yükleme anında `[beyan - 5, beyan]` aralığı ile kabin bagajı `<= 10 kg` sınırı trigger ile denetlenir.
- **3 Stored Procedure (`CALL`):**
  - `sp_agirlik_kapasite_kontrol`: Yeni bagaj ekleme/güncelleme öncesinde uçuşun maksimum kargo kapasitesini satır kilidi (`FOR UPDATE`) ile denetler.
  - `sp_ucus_rotar_ekle`: Henüz kalkmamış aktif/planlı bir uçuşun kalkış ve varış saatlerini (1–48 saat arası) atomik olarak ileri kaydırır; uçak ve yolcu zaman çakışmalarını denetler.
  - `sp_ucus_bagajlarini_teslim_et`: İnmiş (`TAMAMLANDI`) bir uçuşa ait uçağa yüklenmiş (`YUKLENDI`) bagajları toplu olarak `TESLIM_EDILDI` durumuna geçirir.
- **Trigger'lar:**
  - `trg_bagaj_kargo_yuku_guncelle` & `trg_bilet_yolcu_sayisi_guncelle`: Uçuşun anlık kargo yükü ve yolcu sayısını otomatik senkronize eder.
  - `trg_bilet_zaman_cakisma_kontrol`: Aynı yolcunun aynı uçuşa veya zaman aralığı çakışan (2 saat aktarma tamponlu) başka bir aktif/planlı uçuşa ikinci onaylı bilet almasını veritabanı düzeyinde engeller.
  - `trg_ucus_dogrula` & `trg_ucus_iptal_senkron`: Uçak zaman çakışması, geçmiş tarih, uçuş süresi, durum geçişleri ve uçuş iptalinde bağlı bilet/bagajların otomatik iptali.
  - `trg_bagaj_dogrula`, `trg_bilet_kontrol_ve_kargo_senkron` (koltuk A–F / kapasite ve kargo rezervasyonu dahil), `trg_ucak_kapasite_kontrol`, `trg_ucus_ucak_kapasite_kontrol`, `trg_yolcu_dogrula`, `trg_kullanici_dogrula` ve 7 tabloda kullanıcı bilgisini kaydeden denetim (`islem_loglari`) trigger'ları.
- **SHA-256 Şifre Güvenliği (`PasswordUtil` + PostgreSQL `sha256`):** Tüm kullanıcı şifreleri veritabanında 64 karakterlik SHA-256 özeti olarak saklanır ve doğrulanır.
- **3 Farklı Rol Bazlı Arayüz:**
  - **Kontrol Görevlisi (`KONTROL_GOREVLISI`):** Havalimanları, Uçaklar, Uçuşlar (tam CRUD + `sp_ucus_rotar_ekle`), Kullanıcılar, Yolcular, Biletler, Bagajlar, Kapasite & Fiyat Testi (SP & Function) ve Raporlar & Sorgular.
  - **Bagaj Personeli (`BAGAJ_PERSONELI`):** Yer hizmetleri/check-in operasyon paneli; bagaj kabul/tartım, hızlı durum akışı (`TESLIM_ALINDI → YUKLENDI → TESLIM_EDILDI`), PNR/etiket anlık bagaj takip ve uçuş kargo kapasite kontrolü.
  - **Yolcu (`YOLCU`):** Aktif Uçuşlar (canlı fiyat önizlemeli bilet alımı), Biletlerim (kalkış/varış zamanı, uçuş durumu ve Aktif/Geçmiş/İptal filtresi) ve Bagajlarım.

## Gereksinimler

- **Java JDK:** 17 veya üzeri
- **Apache Maven:** 3.8+
- **PostgreSQL:** 13 veya üzeri (`localhost:5432`)

## PostgreSQL Bağlantı Ayarı

`src/main/resources/db.properties.example` dosyasını `src/main/resources/db.properties` olarak kopyalayıp yerel PostgreSQL bilgilerinizi girin:

```properties
db.host=localhost
db.port=5432
db.name=ucus_bagaj_db
db.user=postgres
db.password=postgres
```

> **Not:** `src/main/resources/db.properties` dosyası güvenlik gereği `.gitignore` ile hariç tutulmuştur.

## Derleme ve Çalıştırma

```bash
mvn clean compile
mvn exec:java
```

veya **IntelliJ IDEA** üzerinden `pom.xml` dosyasını açıp `com.ucusyonetim.Main` sınıfını çalıştırabilirsiniz.

## Demo Giriş Bilgileri (Tüm Demo Şifreler: `1234`, SHA-256 Özetli)

| Rol | Kullanıcı Adı | Şifre | Açıklama |
| :--- | :--- | :--- | :--- |
| Kontrol Görevlisi (Admin) | `admin` / `gorevli2` | `1234` | Tüm yönetim, SP/Function testi ve rapor ekranları |
| Bagaj Personeli | `bagaj1` / `bagaj2` | `1234` | Yer hizmetleri, bagaj durum akışı ve PNR/etiket takip paneli |
| Yolcu | `yolcu1` .. `yolcu8` | `1234` | Self-servis yolcu paneli (`yolcu1`: Ayşe Demir) |

## Proje Dizin Yapısı

```text
ucus-bagaj-yonetim-sistemi-main/
├── pom.xml
├── README.md
├── database/
│   ├── schema.sql
│   └── seed.sql
└── src/
    └── main/
        ├── resources/
        │   └── db.properties.example
        └── java/
            └── com/ucusyonetim/
                ├── Main.java
                ├── config/
                ├── util/
                ├── model/
                ├── dao/
                └── ui/
                    └── panels/
```
