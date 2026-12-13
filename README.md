# İç Hatlar Uçuş Operasyon ve Bagaj Yönetim Sistemi

Java 17, saf JDBC (PostgreSQL), Java Swing ve FlatLaf kullanılarak geliştirilmiş, 3NF normalizasyona uygun, **Trigger** ve **Stored Procedure** destekli masaüstü uçuş operasyon ve bagaj yönetim uygulamasıdır.

## Özellikler

- **Saf JDBC Mimarisi:** ORM (Hibernate/JPA) kullanılmadan tüm CRUD, JOIN, Trigger ve `CALL` Stored Procedure işlemleri doğrudan JDBC ile gerçekleştirilir.
- **Otomatik Veritabanı Kurulumu (`DatabaseInitializer`):** Uygulama ilk kez çalıştırıldığında `ucus_bagaj_db` veritabanını, `database/schema.sql` şemasını (tablolar, trigger ve stored procedure) ve `database/seed.sql` başlangıç verilerini otomatik olarak oluşturur.
- **3NF Normalizasyon:** `kullanicilar`, `havalimanlari`, `ucaklar`, `ucuslar`, `yolcular`, `biletler`, `bagajlar` tabloları ilişkisel bütünlük ve kısıtlarla (`CHECK`, `UNIQUE`, `FOREIGN KEY`) tasarlanmıştır.
- **Trigger (`trg_bagaj_kargo_yuku_guncelle`):** `bagajlar` tablosundaki her `INSERT`, `UPDATE` ve `DELETE` işleminde ilgili uçuşun `mevcut_kargo_yuku_kg` değeri otomatik güncellenir.
- **Stored Procedure (`sp_agirlik_kapasite_kontrol`):** Yeni bagaj ekleme veya ağırlık güncelleme öncesinde `CALL sp_agirlik_kapasite_kontrol(?, ?, ?, ?, ?)` prosedürü çağrılır; uçağın maksimum kargo kapasitesi aşılıyorsa işlem engellenir.
- **Rol Bazlı Arayüz Ayrımı:**
  - **Kontrol Görevlisi (`KONTROL_GOREVLISI`):** Havalimanları, Uçaklar, Uçuşlar, Yolcular, Biletler, Bagajlar (tam CRUD), Kapasite Kontrol (Stored Procedure test paneli) ve Raporlar & Sorgular sekmelerine erişir.
  - **Yolcu (`YOLCU`):** Yalnızca Aktif Uçuşlar (bilet alma), Biletlerim (görüntüleme/iptal) ve Bagajlarım (kapasite kontrollü ekleme, güncelleme, silme) sekmelerine erişebilir.

## Gereksinimler

- **Java JDK:** 17 veya üzeri
- **Apache Maven:** 3.8+
- **PostgreSQL:** 13 veya üzeri (`localhost:5432`)

## PostgreSQL Şifre ve Bağlantı Ayarı

Uygulamayı çalıştırmadan önce `src/main/resources/db.properties` dosyasını kendi yerel PostgreSQL ayarlarınıza göre düzenleyin:

```properties
db.host=localhost
db.port=5432
db.name=ucus_bagaj_db
db.user=postgres
db.password=postgres
```

> **Not:** Yerel PostgreSQL şifreniz `postgres` değilse `db.password` değerini kendi şifrenizle değiştirin. Uygulama açıldığında `ucus_bagaj_db` veritabanı mevcut değilse otomatik olarak oluşturulur.

## Derleme ve Çalıştırma

### 1. Derleme (Maven)

```bash
cd ucus-bagaj-yonetim-sistemi
mvn clean compile
```

### 2. Çalıştırma

Maven `exec` eklentisi ile:

```bash
mvn exec:java
```

veya **IntelliJ IDEA** üzerinden `ucus-bagaj-yonetim-sistemi/pom.xml` dosyasını Maven projesi olarak açıp `com.ucusyonetim.Main` sınıfını çalıştırabilirsiniz.

## Demo Giriş Bilgileri

| Rol | Kullanıcı Adı | Şifre | Açıklama |
| :--- | :--- | :--- | :--- |
| Kontrol Görevlisi (Admin) | `admin` | `1234` | Tüm yönetim, SP test ve rapor ekranları |
| Yolcu 1 | `yolcu1` | `1234` | Ayşe Demir — kısıtlı yolcu paneli |
| Yolcu 2 | `yolcu2` | `1234` | Mehmet Kaya — kısıtlı yolcu paneli |

## Proje Dizin Yapısı

```text
ucus-bagaj-yonetim-sistemi/
├── pom.xml
├── README.md
├── database/
│   ├── schema.sql
│   └── seed.sql
└── src/
    └── main/
        ├── resources/
        │   └── db.properties
        └── java/
            └── com/ucusyonetim/
                ├── Main.java
                ├── config/
                ├── model/
                ├── dao/
                └── ui/
                    └── panels/
```
