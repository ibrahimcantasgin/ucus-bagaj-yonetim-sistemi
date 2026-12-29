-- =============================================================================
-- Uluslararası Uçuş Operasyon ve Bagaj Yönetim Sistemi
-- Veritabanı Şeması (3NF Normalizasyon, Function, Stored Procedure ve Trigger'lar)
-- =============================================================================

-- 0. SİSTEM AYARLARI TABLOSU (Başlangıç verisinin tekrar silinen kayıtları geri getirmemesi için)
CREATE TABLE IF NOT EXISTS sistem_ayarlari (
    anahtar VARCHAR(50) PRIMARY KEY,
    deger TEXT NOT NULL,
    guncelleme_zamani TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 1. KULLANICILAR TABLOSU
-- 3NF: Yolcu profiline bağlı (YOLCU) kullanıcıların ad-soyad bilgisi tekrar saklanmaz (NULL tutulur),
-- tek doğruluk kaynağı olarak yolcular tablosundan LEFT JOIN ile okunur.
CREATE TABLE IF NOT EXISTS kullanicilar (
    id SERIAL PRIMARY KEY,
    kullanici_adi VARCHAR(50) UNIQUE NOT NULL,
    sifre VARCHAR(100) NOT NULL,
    ad_soyad VARCHAR(100),
    rol VARCHAR(30) NOT NULL CHECK (rol IN ('KONTROL_GOREVLISI', 'BAGAJ_PERSONELI', 'YOLCU')),
    olusturma_tarihi TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_gorevli_ad_soyad CHECK (
        rol = 'YOLCU' OR (ad_soyad IS NOT NULL AND LENGTH(TRIM(ad_soyad)) > 0)
    )
);

ALTER TABLE kullanicilar ALTER COLUMN ad_soyad DROP NOT NULL;
ALTER TABLE kullanicilar DROP CONSTRAINT IF EXISTS kullanicilar_rol_check;
ALTER TABLE kullanicilar ADD CONSTRAINT kullanicilar_rol_check CHECK (
    rol IN ('KONTROL_GOREVLISI', 'BAGAJ_PERSONELI', 'YOLCU')
);
ALTER TABLE kullanicilar DROP CONSTRAINT IF EXISTS chk_gorevli_ad_soyad;
ALTER TABLE kullanicilar ADD CONSTRAINT chk_gorevli_ad_soyad CHECK (
    rol = 'YOLCU' OR (ad_soyad IS NOT NULL AND LENGTH(TRIM(ad_soyad)) > 0)
);
ALTER TABLE kullanicilar DROP CONSTRAINT IF EXISTS chk_kullanici_adi_format;
ALTER TABLE kullanicilar ADD CONSTRAINT chk_kullanici_adi_format CHECK (
    kullanici_adi ~ '^[a-zA-Z0-9._-]{3,50}$'
) NOT VALID;

-- 2. HAVALİMANLARI TABLOSU (3NF: Şehir bilgisi uçuş tablosundan ayrılmıştır)
CREATE TABLE IF NOT EXISTS havalimanlari (
    id SERIAL PRIMARY KEY,
    iata_kodu VARCHAR(3) UNIQUE NOT NULL,
    ad VARCHAR(100) NOT NULL,
    sehir VARCHAR(60) NOT NULL
);

ALTER TABLE havalimanlari DROP CONSTRAINT IF EXISTS chk_havalimani_iata_format;
ALTER TABLE havalimanlari ADD CONSTRAINT chk_havalimani_iata_format CHECK (
    iata_kodu ~ '^[A-Z]{3}$'
) NOT VALID;

-- 3. UÇAKLAR TABLOSU (3NF: Fiziksel kapasite bilgileri uçak düzeyinde tutulur)
CREATE TABLE IF NOT EXISTS ucaklar (
    id SERIAL PRIMARY KEY,
    kuyruk_no VARCHAR(20) UNIQUE NOT NULL,
    model VARCHAR(60) NOT NULL,
    koltuk_kapasitesi INT NOT NULL CHECK (koltuk_kapasitesi > 0),
    max_kargo_kapasitesi_kg NUMERIC(10,2) NOT NULL CHECK (max_kargo_kapasitesi_kg > 0)
);

ALTER TABLE ucaklar DROP CONSTRAINT IF EXISTS chk_ucak_kapasite_sinir;
ALTER TABLE ucaklar ADD CONSTRAINT chk_ucak_kapasite_sinir CHECK (
    koltuk_kapasitesi BETWEEN 1 AND 850
    AND max_kargo_kapasitesi_kg BETWEEN 50 AND 250000
) NOT VALID;

-- 4. UÇUŞLAR TABLOSU (Anlık kargo yükü, anlık yolcu sayısı ve taban fiyat burada tutulur)
CREATE TABLE IF NOT EXISTS ucuslar (
    id SERIAL PRIMARY KEY,
    ucus_kodu VARCHAR(20) NOT NULL,
    ucak_id INT NOT NULL REFERENCES ucaklar(id) ON DELETE RESTRICT,
    kalkis_havalimani_id INT NOT NULL REFERENCES havalimanlari(id) ON DELETE RESTRICT,
    varis_havalimani_id INT NOT NULL REFERENCES havalimanlari(id) ON DELETE RESTRICT,
    kalkis_zamani TIMESTAMP NOT NULL,
    varis_zamani TIMESTAMP NOT NULL,
    mevcut_kargo_yuku_kg NUMERIC(10,2) NOT NULL DEFAULT 0 CHECK (mevcut_kargo_yuku_kg >= 0),
    mevcut_yolcu_sayisi INT NOT NULL DEFAULT 0 CHECK (mevcut_yolcu_sayisi >= 0),
    bilet_fiyati NUMERIC(10,2) NOT NULL DEFAULT 3000.00 CHECK (bilet_fiyati > 0),
    durum VARCHAR(20) NOT NULL DEFAULT 'PLANLANDI' CHECK (durum IN ('PLANLANDI', 'AKTIF', 'TAMAMLANDI', 'IPTAL')),
    CONSTRAINT chk_farkli_havalimani CHECK (kalkis_havalimani_id <> varis_havalimani_id),
    CONSTRAINT chk_zaman_sirasi CHECK (varis_zamani > kalkis_zamani)
);

-- Mevcut veritabanı yükseltmesi: yolcu sayısı, bilet fiyatı ve aynı sefer kodunun farklı günlerde açılabilmesi
ALTER TABLE ucuslar ADD COLUMN IF NOT EXISTS mevcut_yolcu_sayisi INT NOT NULL DEFAULT 0;
ALTER TABLE ucuslar ADD COLUMN IF NOT EXISTS bilet_fiyati NUMERIC(10,2) NOT NULL DEFAULT 3000.00;
ALTER TABLE ucuslar DROP CONSTRAINT IF EXISTS ucuslar_mevcut_yolcu_sayisi_check;
ALTER TABLE ucuslar ADD CONSTRAINT ucuslar_mevcut_yolcu_sayisi_check CHECK (mevcut_yolcu_sayisi >= 0);
ALTER TABLE ucuslar DROP CONSTRAINT IF EXISTS ucuslar_bilet_fiyati_check;
ALTER TABLE ucuslar ADD CONSTRAINT ucuslar_bilet_fiyati_check CHECK (bilet_fiyati > 0);
ALTER TABLE ucuslar DROP CONSTRAINT IF EXISTS chk_ucus_fiyat_sinir;
ALTER TABLE ucuslar ADD CONSTRAINT chk_ucus_fiyat_sinir CHECK (bilet_fiyati BETWEEN 100 AND 500000) NOT VALID;
ALTER TABLE ucuslar DROP CONSTRAINT IF EXISTS ucuslar_ucus_kodu_key;
CREATE UNIQUE INDEX IF NOT EXISTS uq_ucus_kodu_tarih
    ON ucuslar (ucus_kodu, (CAST(kalkis_zamani AS DATE)));

-- 5. YOLCULAR TABLOSU
CREATE TABLE IF NOT EXISTS yolcular (
    id SERIAL PRIMARY KEY,
    kullanici_id INT UNIQUE REFERENCES kullanicilar(id) ON DELETE SET NULL,
    tc_kimlik_no VARCHAR(11) UNIQUE NOT NULL,
    ad VARCHAR(50) NOT NULL,
    soyad VARCHAR(50) NOT NULL,
    telefon VARCHAR(20),
    email VARCHAR(100)
);

ALTER TABLE yolcular DROP CONSTRAINT IF EXISTS chk_yolcu_tc_format;
ALTER TABLE yolcular ADD CONSTRAINT chk_yolcu_tc_format CHECK (
    tc_kimlik_no ~ '^[1-9][0-9]{10}$' AND tc_kimlik_no !~ '^([0-9])\1{10}$'
) NOT VALID;

ALTER TABLE yolcular DROP CONSTRAINT IF EXISTS chk_yolcu_telefon_format;
ALTER TABLE yolcular ADD CONSTRAINT chk_yolcu_telefon_format CHECK (
    telefon IS NOT NULL
    AND LENGTH(TRIM(telefon)) >= 10
    AND telefon ~ '^\+?[0-9][0-9\s\-()]{8,18}[0-9]$'
) NOT VALID;

ALTER TABLE yolcular DROP CONSTRAINT IF EXISTS chk_yolcu_email_format;
ALTER TABLE yolcular ADD CONSTRAINT chk_yolcu_email_format CHECK (
    email IS NOT NULL
    AND email ~* '^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$'
) NOT VALID;

-- 6. BİLETLER TABLOSU (Yolcu ve Uçuş arasındaki N:M ilişkiyi çözen tablo + beyan bagaj & dinamik fiyat)
CREATE TABLE IF NOT EXISTS biletler (
    id SERIAL PRIMARY KEY,
    pnr_kodu VARCHAR(10) UNIQUE NOT NULL,
    ucus_id INT NOT NULL REFERENCES ucuslar(id) ON DELETE RESTRICT,
    yolcu_id INT NOT NULL REFERENCES yolcular(id) ON DELETE RESTRICT,
    koltuk_no VARCHAR(5) NOT NULL,
    bilet_durumu VARCHAR(20) NOT NULL DEFAULT 'ONAYLI' CHECK (bilet_durumu IN ('ONAYLI', 'IPTAL')),
    beyan_bagaj_kg NUMERIC(8,2) NOT NULL DEFAULT 20.00 CHECK (beyan_bagaj_kg >= 0 AND beyan_bagaj_kg <= 100),
    baz_fiyat NUMERIC(10,2) NOT NULL DEFAULT 3000.00 CHECK (baz_fiyat > 0),
    indirim_orani INT NOT NULL DEFAULT 0 CHECK (indirim_orani IN (0, 20, 30)),
    ek_bagaj_ucreti NUMERIC(10,2) NOT NULL DEFAULT 0.00 CHECK (ek_bagaj_ucreti >= 0),
    odenen_fiyat NUMERIC(10,2) NOT NULL DEFAULT 3000.00 CHECK (odenen_fiyat > 0),
    indirim_aciklamasi TEXT NOT NULL DEFAULT 'İndirim uygulanmadı'
);

ALTER TABLE biletler ADD COLUMN IF NOT EXISTS beyan_bagaj_kg NUMERIC(8,2) NOT NULL DEFAULT 20.00;
ALTER TABLE biletler ADD COLUMN IF NOT EXISTS baz_fiyat NUMERIC(10,2) NOT NULL DEFAULT 3000.00;
ALTER TABLE biletler ADD COLUMN IF NOT EXISTS indirim_orani INT NOT NULL DEFAULT 0;
ALTER TABLE biletler ADD COLUMN IF NOT EXISTS ek_bagaj_ucreti NUMERIC(10,2) NOT NULL DEFAULT 0.00;
ALTER TABLE biletler ADD COLUMN IF NOT EXISTS odenen_fiyat NUMERIC(10,2) NOT NULL DEFAULT 3000.00;
ALTER TABLE biletler ADD COLUMN IF NOT EXISTS indirim_aciklamasi TEXT NOT NULL DEFAULT 'İndirim uygulanmadı';

-- Eski seed verisinde 100 kg üzeri beyan kalmışsa yeni 100 kg kuralına geçiş için temizle
DELETE FROM biletler WHERE beyan_bagaj_kg > 100;

-- Geçmiş bilet ve gelir kayıtlarının yanlışlıkla silinmemesi için RESTRICT bütünlüğü
ALTER TABLE biletler DROP CONSTRAINT IF EXISTS biletler_ucus_id_fkey;
ALTER TABLE biletler ADD CONSTRAINT biletler_ucus_id_fkey
    FOREIGN KEY (ucus_id) REFERENCES ucuslar(id) ON DELETE RESTRICT;
ALTER TABLE biletler DROP CONSTRAINT IF EXISTS biletler_yolcu_id_fkey;
ALTER TABLE biletler ADD CONSTRAINT biletler_yolcu_id_fkey
    FOREIGN KEY (yolcu_id) REFERENCES yolcular(id) ON DELETE RESTRICT;

ALTER TABLE biletler DROP CONSTRAINT IF EXISTS biletler_beyan_bagaj_kg_check;
ALTER TABLE biletler ADD CONSTRAINT biletler_beyan_bagaj_kg_check CHECK (beyan_bagaj_kg >= 0 AND beyan_bagaj_kg <= 100);
ALTER TABLE biletler DROP CONSTRAINT IF EXISTS biletler_ek_bagaj_ucreti_check;
ALTER TABLE biletler ADD CONSTRAINT biletler_ek_bagaj_ucreti_check CHECK (ek_bagaj_ucreti >= 0);

-- Koltuk numarası format kısıtı (Sıra no + A-F arası harf; örn: 12A, 15F)
ALTER TABLE biletler DROP CONSTRAINT IF EXISTS chk_bilet_koltuk_format;
ALTER TABLE biletler ADD CONSTRAINT chk_bilet_koltuk_format CHECK (
    koltuk_no ~ '^[1-9][0-9]*[A-F]$'
) NOT VALID;

ALTER TABLE biletler DROP CONSTRAINT IF EXISTS uq_ucus_koltuk;
CREATE UNIQUE INDEX IF NOT EXISTS uq_ucus_koltuk_onayli
    ON biletler (ucus_id, koltuk_no)
    WHERE bilet_durumu = 'ONAYLI';

-- 7. BAGAJLAR TABLOSU (Bileti olmayan yolcuya bagaj eklenmesini engeller)
CREATE TABLE IF NOT EXISTS bagajlar (
    id SERIAL PRIMARY KEY,
    bilet_id INT NOT NULL REFERENCES biletler(id) ON DELETE CASCADE,
    bagaj_etiket_no VARCHAR(20) UNIQUE NOT NULL,
    agirlik_kg NUMERIC(8,2) NOT NULL CHECK (agirlik_kg > 0),
    bagaj_tipi VARCHAR(20) NOT NULL DEFAULT 'KABIN_DISI' CHECK (bagaj_tipi IN ('KABIN', 'KABIN_DISI', 'OZEL_KARGO')),
    durum VARCHAR(20) NOT NULL DEFAULT 'TESLIM_ALINDI' CHECK (durum IN ('TESLIM_ALINDI', 'YUKLENDI', 'TESLIM_EDILDI', 'IPTAL'))
);

ALTER TABLE bagajlar DROP CONSTRAINT IF EXISTS bagajlar_durum_check;
ALTER TABLE bagajlar ADD CONSTRAINT bagajlar_durum_check
    CHECK (durum IN ('TESLIM_ALINDI', 'YUKLENDI', 'TESLIM_EDILDI', 'IPTAL'));

-- 8. İŞLEM LOGLARI TABLOSU (Audit / Denetim Kayıtları)
CREATE TABLE IF NOT EXISTS islem_loglari (
    id SERIAL PRIMARY KEY,
    tablo_adi VARCHAR(50) NOT NULL,
    islem_tipi VARCHAR(10) NOT NULL CHECK (islem_tipi IN ('INSERT', 'UPDATE', 'DELETE')),
    kayit_id INT NOT NULL,
    aciklama TEXT NOT NULL,
    islem_yapan VARCHAR(50) NOT NULL DEFAULT 'SISTEM',
    islem_zamani TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER TABLE islem_loglari ADD COLUMN IF NOT EXISTS islem_yapan VARCHAR(50) NOT NULL DEFAULT 'SISTEM';

-- 3NF: Yolcu profiline bağlı kullanıcıların tekrarlı ad_soyad alanını temizle
UPDATE kullanicilar k
SET ad_soyad = NULL
WHERE k.rol = 'YOLCU'
  AND k.ad_soyad IS NOT NULL
  AND EXISTS (SELECT 1 FROM yolcular y WHERE y.kullanici_id = k.id);

-- Şifre Güvenliği: Mevcut düz metin şifreleri tek seferlik SHA-256 (64 hane hex) özetine dönüştür
UPDATE kullanicilar
SET sifre = encode(sha256(convert_to(sifre, 'UTF8')), 'hex')
WHERE sifre !~ '^[0-9a-f]{64}$';

-- Yalnızca sayaçları tutarsız olan uçuş satırlarını senkronize et (sahte audit log oluşturmaz)
UPDATE ucuslar u
SET mevcut_yolcu_sayisi = s.yolcu_sayisi,
    mevcut_kargo_yuku_kg = s.kargo_yuku
FROM (
    SELECT u2.id,
           (SELECT COUNT(*) FROM biletler b WHERE b.ucus_id = u2.id AND b.bilet_durumu = 'ONAYLI') AS yolcu_sayisi,
           (SELECT COALESCE(SUM(bg.agirlik_kg), 0)
            FROM bagajlar bg
            INNER JOIN biletler b ON bg.bilet_id = b.id
            WHERE b.ucus_id = u2.id AND bg.durum <> 'IPTAL') AS kargo_yuku
    FROM ucuslar u2
) s
WHERE u.id = s.id
  AND (u.mevcut_yolcu_sayisi IS DISTINCT FROM s.yolcu_sayisi
       OR u.mevcut_kargo_yuku_kg IS DISTINCT FROM s.kargo_yuku);

-- =============================================================================
-- FUNCTION (Zorunlu Fonksiyon): Dinamik Bilet Fiyatı, Kapasite İndirimi ve Kademeli Bagaj Ücreti
-- Kapasite İndirim Kuralları:
--   * Kargo <%50 VE Yolcu <%50 => %30 indirim
--   * Yalnızca biri <%50       => %20 indirim
--   * Her ikisi de >=%50       => %0 indirim
-- Kademeli Bagaj Ücreti Kuralları (Kabin + Kabin Altı Beyan Ağırlığı):
--   *      kg = 0    => +0 TL (Bagajsız uçuş)
--   *  0 < kg <= 40  => +0 TL (Standart üst sınır)
--   * 40 < kg <= 60  => +2000 TL
--   * 60 < kg <= 80  => +4000 TL
--   * 80 < kg <= 100 => +6000 TL
--   *      kg > 100  => İZİN VERİLMEZ (HATA)
-- =============================================================================
DROP FUNCTION IF EXISTS fn_bilet_fiyat_hesapla(INT);
DROP FUNCTION IF EXISTS fn_bilet_fiyat_hesapla(INT, NUMERIC);

CREATE OR REPLACE FUNCTION fn_bilet_fiyat_hesapla(
    p_ucus_id INT,
    p_beyan_bagaj_kg NUMERIC DEFAULT 40.00
)
RETURNS TABLE (
    baz_fiyat NUMERIC(10,2),
    kargo_doluluk_yuzde NUMERIC(5,2),
    yolcu_doluluk_yuzde NUMERIC(5,2),
    indirim_orani INT,
    ek_bagaj_ucreti NUMERIC(10,2),
    odenen_fiyat NUMERIC(10,2),
    indirim_aciklamasi TEXT
)
LANGUAGE plpgsql
AS $$
DECLARE
    v_baz_fiyat NUMERIC(10,2);
    v_mevcut_yuk NUMERIC(10,2);
    v_max_kargo NUMERIC(10,2);
    v_mevcut_yolcu INT;
    v_koltuk_kap INT;
    v_kargo_yuzde NUMERIC(5,2);
    v_yolcu_yuzde NUMERIC(5,2);
    v_kargo_uygun BOOLEAN;
    v_yolcu_uygun BOOLEAN;
    v_indirim INT;
    v_ek_ucret NUMERIC(10,2) := 0.00;
    v_bagaj_not TEXT := '';
    v_aciklama TEXT;
    v_indirimli_bilet NUMERIC(10,2);
BEGIN
    IF p_beyan_bagaj_kg IS NULL OR p_beyan_bagaj_kg < 0 THEN
        RAISE EXCEPTION 'HATA: Beyan edilen bagaj ağırlığı 0 veya daha büyük olmalıdır.';
    END IF;

    IF p_beyan_bagaj_kg > 100 THEN
        RAISE EXCEPTION 'HATA: 100 kg üzeri bagaj getirilmesine izin verilmemektedir! (Girilen: % kg)', p_beyan_bagaj_kg;
    END IF;

    SELECT u.bilet_fiyati, u.mevcut_kargo_yuku_kg, a.max_kargo_kapasitesi_kg,
           u.mevcut_yolcu_sayisi, a.koltuk_kapasitesi
    INTO v_baz_fiyat, v_mevcut_yuk, v_max_kargo, v_mevcut_yolcu, v_koltuk_kap
    FROM ucuslar u
    INNER JOIN ucaklar a ON u.ucak_id = a.id
    WHERE u.id = p_ucus_id;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'HATA: Fiyat hesaplanacak uçuş bulunamadı (id=%).', p_ucus_id;
    END IF;

    v_kargo_yuzde := ROUND((v_mevcut_yuk / v_max_kargo) * 100.0, 2);
    v_yolcu_yuzde := ROUND((v_mevcut_yolcu::NUMERIC / v_koltuk_kap::NUMERIC) * 100.0, 2);

    v_kargo_uygun := (v_kargo_yuzde < 50.00);
    v_yolcu_uygun := (v_yolcu_yuzde < 50.00);

    IF v_kargo_uygun AND v_yolcu_uygun THEN
        v_indirim := 30;
        v_aciklama := format('%%30 İndirim (Kargo %%%s < %%50 ve Yolcu %%%s < %%50)', v_kargo_yuzde, v_yolcu_yuzde);
    ELSIF v_kargo_uygun THEN
        v_indirim := 20;
        v_aciklama := format('%%20 İndirim (Kargo %%%s < %%50; Yolcu %%%s)', v_kargo_yuzde, v_yolcu_yuzde);
    ELSIF v_yolcu_uygun THEN
        v_indirim := 20;
        v_aciklama := format('%%20 İndirim (Yolcu %%%s < %%50; Kargo %%%s)', v_yolcu_yuzde, v_kargo_yuzde);
    ELSE
        v_indirim := 0;
        v_aciklama := format('İndirim yok (Kargo %%%s ve Yolcu %%%s >= %%50)', v_kargo_yuzde, v_yolcu_yuzde);
    END IF;

    -- Kademeli ekstra bagaj ücreti (0 kg bagajsız; <=40 kg standart; 40-60:+2000, 60-80:+4000, 80-100:+6000)
    IF p_beyan_bagaj_kg = 0 THEN
        v_ek_ucret := 0.00;
        v_bagaj_not := 'Bagajsız Uçuş (0 kg: +0 TL)';
    ELSIF p_beyan_bagaj_kg <= 40 THEN
        v_ek_ucret := 0.00;
        v_bagaj_not := 'Standart Bagaj (<=40 kg: +0 TL)';
    ELSIF p_beyan_bagaj_kg <= 60 THEN
        v_ek_ucret := 2000.00;
        v_bagaj_not := format('Ek Bagaj (%s kg, 40-60 kg: +2000 TL)', p_beyan_bagaj_kg);
    ELSIF p_beyan_bagaj_kg <= 80 THEN
        v_ek_ucret := 4000.00;
        v_bagaj_not := format('Ek Bagaj (%s kg, 60-80 kg: +4000 TL)', p_beyan_bagaj_kg);
    ELSE
        v_ek_ucret := 6000.00;
        v_bagaj_not := format('Ek Bagaj (%s kg, 80-100 kg: +6000 TL)', p_beyan_bagaj_kg);
    END IF;

    v_indirimli_bilet := ROUND(v_baz_fiyat * (100 - v_indirim) / 100.0, 2);

    RETURN QUERY SELECT
        v_baz_fiyat,
        v_kargo_yuzde,
        v_yolcu_yuzde,
        v_indirim,
        v_ek_ucret,
        v_indirimli_bilet + v_ek_ucret,
        v_aciklama || ' | ' || v_bagaj_not;
END;
$$;

-- =============================================================================
-- TRIGGER 0A: Kullanıcı Doğrulama & Rol Değişiminde Yolcu Bağı Temizliği
-- =============================================================================
CREATE OR REPLACE FUNCTION fn_kullanici_dogrula()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    NEW.kullanici_adi := TRIM(NEW.kullanici_adi);

    IF EXISTS (
        SELECT 1 FROM kullanicilar
        WHERE LOWER(kullanici_adi) = LOWER(NEW.kullanici_adi)
          AND (TG_OP = 'INSERT' OR id <> NEW.id)
    ) THEN
        RAISE EXCEPTION 'HATA: ''%'' kullanıcı adı zaten kayıtlı (büyük/küçük harf duyarsız)!', NEW.kullanici_adi;
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_kullanici_dogrula ON kullanicilar;
CREATE TRIGGER trg_kullanici_dogrula
BEFORE INSERT OR UPDATE OF kullanici_adi ON kullanicilar
FOR EACH ROW EXECUTE FUNCTION fn_kullanici_dogrula();

CREATE OR REPLACE FUNCTION fn_kullanici_rol_degisim_senkron()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    -- Bir YOLCU hesabı personel/admin rolüne geçirilirse yolcu profili bağı koparılır
    IF OLD.rol = 'YOLCU' AND NEW.rol <> 'YOLCU' THEN
        UPDATE yolcular
        SET kullanici_id = NULL
        WHERE kullanici_id = NEW.id;
    END IF;
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_kullanici_rol_degisim_senkron ON kullanicilar;
CREATE TRIGGER trg_kullanici_rol_degisim_senkron
AFTER UPDATE OF rol ON kullanicilar
FOR EACH ROW EXECUTE FUNCTION fn_kullanici_rol_degisim_senkron();

-- =============================================================================
-- TRIGGER 0B: Yolcu Doğrulama (Rol Uyumu + E-posta Tekilliği) ve 3NF Ad-Soyad Tekillik Koruması
-- =============================================================================
CREATE OR REPLACE FUNCTION fn_yolcu_dogrula()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_rol VARCHAR(30);
BEGIN
    NEW.tc_kimlik_no := TRIM(NEW.tc_kimlik_no);
    NEW.ad := TRIM(NEW.ad);
    NEW.soyad := TRIM(NEW.soyad);
    IF NEW.telefon IS NOT NULL THEN NEW.telefon := TRIM(NEW.telefon); END IF;
    IF NEW.email IS NOT NULL THEN NEW.email := TRIM(NEW.email); END IF;

    IF NEW.kullanici_id IS NOT NULL THEN
        SELECT rol INTO v_rol FROM kullanicilar WHERE id = NEW.kullanici_id;
        IF NOT FOUND THEN
            RAISE EXCEPTION 'HATA: Bağlanacak kullanıcı hesabı bulunamadı.';
        END IF;
        IF v_rol <> 'YOLCU' THEN
            RAISE EXCEPTION 'HATA: Yolcu profili yalnızca YOLCU rolündeki bir kullanıcı hesabına bağlanabilir! (Seçilen rol: %)', v_rol;
        END IF;
    END IF;

    IF NEW.email IS NOT NULL AND LENGTH(NEW.email) > 0 THEN
        IF EXISTS (
            SELECT 1 FROM yolcular
            WHERE LOWER(email) = LOWER(NEW.email)
              AND (TG_OP = 'INSERT' OR id <> NEW.id)
        ) THEN
            RAISE EXCEPTION 'HATA: ''%'' e-posta adresi başka bir yolcuda zaten kayıtlı!', NEW.email;
        END IF;
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_yolcu_dogrula ON yolcular;
CREATE TRIGGER trg_yolcu_dogrula
BEFORE INSERT OR UPDATE ON yolcular
FOR EACH ROW EXECUTE FUNCTION fn_yolcu_dogrula();

CREATE OR REPLACE FUNCTION fn_yolcu_kullanici_ad_tekillik()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF TG_OP = 'INSERT' THEN
        IF NEW.kullanici_id IS NOT NULL THEN
            UPDATE kullanicilar
            SET ad_soyad = NULL
            WHERE id = NEW.kullanici_id AND rol = 'YOLCU' AND ad_soyad IS NOT NULL;
        END IF;
        RETURN NEW;

    ELSIF TG_OP = 'UPDATE' THEN
        IF OLD.kullanici_id IS NOT NULL AND OLD.kullanici_id IS DISTINCT FROM NEW.kullanici_id THEN
            UPDATE kullanicilar
            SET ad_soyad = COALESCE(ad_soyad, OLD.ad || ' ' || OLD.soyad)
            WHERE id = OLD.kullanici_id AND rol = 'YOLCU';
        END IF;

        IF NEW.kullanici_id IS NOT NULL THEN
            UPDATE kullanicilar
            SET ad_soyad = NULL
            WHERE id = NEW.kullanici_id AND rol = 'YOLCU' AND ad_soyad IS NOT NULL;
        END IF;
        RETURN NEW;

    ELSIF TG_OP = 'DELETE' THEN
        IF OLD.kullanici_id IS NOT NULL THEN
            UPDATE kullanicilar
            SET ad_soyad = COALESCE(ad_soyad, OLD.ad || ' ' || OLD.soyad)
            WHERE id = OLD.kullanici_id AND rol = 'YOLCU';
        END IF;
        RETURN OLD;
    END IF;

    RETURN NULL;
END;
$$;

DROP TRIGGER IF EXISTS trg_yolcu_kullanici_ad_tekillik ON yolcular;
CREATE TRIGGER trg_yolcu_kullanici_ad_tekillik
AFTER INSERT OR UPDATE OF kullanici_id OR DELETE ON yolcular
FOR EACH ROW EXECUTE FUNCTION fn_yolcu_kullanici_ad_tekillik();

-- =============================================================================
-- TRIGGER 1: Bagaj İş Kuralları, Durum Makinesi, Kabin Sınırı, Kargo Kapasitesi ve Silme Koruması
-- =============================================================================
CREATE OR REPLACE FUNCTION fn_bagaj_dogrula()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_seed_mode BOOLEAN := (COALESCE(current_setting('ucus.seed_mode', true), 'off') = 'on');
    v_ticket_cancelling BOOLEAN := (COALESCE(current_setting('ucus.ticket_cancelling', true), 'off') = 'on');
    v_ticket_deleting BOOLEAN := (COALESCE(current_setting('ucus.ticket_deleting', true), 'off') = 'on');
    v_bilet_durumu VARCHAR(20);
    v_ucus_id INT;
    v_eski_ucus_id INT;
    v_ucus_durumu VARCHAR(20);
    v_kalkis_zamani TIMESTAMP;
    v_mevcut_yuk NUMERIC(10,2);
    v_max_kargo NUMERIC(10,2);
    v_beyan_kg NUMERIC(8,2);
    v_diger_bagaj_toplam NUMERIC(10,2);
    v_diger_kabin_toplam NUMERIC(10,2);
    v_yeni_toplam NUMERIC(10,2);
    v_min_kg NUMERIC(8,2);
    v_eski_etkin NUMERIC(10,2) := 0;
    v_net_artis NUMERIC(10,2) := 0;
    v_yuklu_var BOOLEAN := FALSE;
BEGIN
    -- SİLME KORUMASI
    IF TG_OP = 'DELETE' THEN
        IF NOT v_ticket_deleting AND NOT v_seed_mode THEN
            SELECT u.durum, b.beyan_bagaj_kg
            INTO v_ucus_durumu, v_beyan_kg
            FROM biletler b
            INNER JOIN ucuslar u ON b.ucus_id = u.id
            WHERE b.id = OLD.bilet_id;

            IF FOUND THEN
                IF OLD.durum = 'TESLIM_EDILDI' OR v_ucus_durumu = 'TAMAMLANDI' THEN
                    RAISE EXCEPTION 'HATA: Teslim edilmiş veya tamamlanmış uçuşa ait bagaj kaydı silinemez!';
                END IF;

                IF OLD.durum <> 'IPTAL' THEN
                    SELECT EXISTS (
                        SELECT 1 FROM bagajlar
                        WHERE bilet_id = OLD.bilet_id AND id <> OLD.id AND durum = 'YUKLENDI'
                    ) INTO v_yuklu_var;

                    IF v_yuklu_var THEN
                        SELECT COALESCE(SUM(agirlik_kg), 0)
                        INTO v_diger_bagaj_toplam
                        FROM bagajlar
                        WHERE bilet_id = OLD.bilet_id AND id <> OLD.id AND durum <> 'IPTAL';

                        v_min_kg := GREATEST(0, v_beyan_kg - 5);
                        IF v_diger_bagaj_toplam < v_min_kg THEN
                            RAISE EXCEPTION 'HATA: Bu bagaj silinirse kalan yüklü bagaj toplamı (% kg), beyan edilen alt sınırın (% kg) altına düşer!',
                                v_diger_bagaj_toplam, v_min_kg;
                        END IF;
                    END IF;
                END IF;
            END IF;
        END IF;
        RETURN OLD;
    END IF;

    NEW.bagaj_etiket_no := UPPER(TRIM(NEW.bagaj_etiket_no));

    -- İlgili bilet, uçuş ve uçak bilgisini kilitleyerek oku
    SELECT b.bilet_durumu, b.beyan_bagaj_kg, u.id, u.durum, u.kalkis_zamani,
           u.mevcut_kargo_yuku_kg, a.max_kargo_kapasitesi_kg
    INTO v_bilet_durumu, v_beyan_kg, v_ucus_id, v_ucus_durumu, v_kalkis_zamani,
         v_mevcut_yuk, v_max_kargo
    FROM biletler b
    INNER JOIN ucuslar u ON b.ucus_id = u.id
    INNER JOIN ucaklar a ON u.ucak_id = a.id
    WHERE b.id = NEW.bilet_id
    FOR UPDATE OF u;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'HATA: Seçilen bilet bulunamadı.';
    END IF;

    -- YENİ BAGAJ DURUM KONTROLÜ
    IF TG_OP = 'INSERT' THEN
        IF NEW.durum IN ('TESLIM_EDILDI', 'IPTAL') THEN
            RAISE EXCEPTION 'HATA: Yeni bagaj kaydı yalnızca TESLIM_ALINDI veya YUKLENDI durumunda oluşturulabilir.';
        END IF;
    END IF;

    -- DURUM MAKİNESİ KONTROLÜ (UPDATE)
    IF TG_OP = 'UPDATE' THEN
        IF OLD.durum = 'TESLIM_EDILDI' AND (
            NEW.durum <> 'TESLIM_EDILDI'
            OR OLD.bilet_id <> NEW.bilet_id
            OR OLD.agirlik_kg <> NEW.agirlik_kg
            OR OLD.bagaj_tipi <> NEW.bagaj_tipi
        ) THEN
            RAISE EXCEPTION 'HATA: TESLIM_EDILDI durumundaki bir bagaj değiştirilemez veya durumu geri alınamaz!';
        END IF;

        IF OLD.durum IS DISTINCT FROM NEW.durum THEN
            IF NEW.durum = 'TESLIM_EDILDI' AND OLD.durum <> 'YUKLENDI' THEN
                RAISE EXCEPTION 'HATA: Yalnızca uçağa yüklenmiş (YUKLENDI) bagajlar TESLIM_EDILDI durumuna geçirilebilir!';
            END IF;

            IF OLD.durum = 'IPTAL' AND NEW.durum <> 'TESLIM_ALINDI' THEN
                RAISE EXCEPTION 'HATA: İptal edilmiş bir bagaj önce TESLIM_ALINDI durumuna alınmalıdır.';
            END IF;

            IF NEW.durum = 'IPTAL' AND NOT v_ticket_cancelling THEN
                IF v_ucus_durumu = 'TAMAMLANDI' THEN
                    RAISE EXCEPTION 'HATA: Tamamlanmış uçuşun bagajı iptal edilemez!';
                END IF;
                IF NOT v_seed_mode AND v_kalkis_zamani <= CURRENT_TIMESTAMP THEN
                    RAISE EXCEPTION 'HATA: Kalkış saati geçmiş uçuşun bagajı iptal edilemez!';
                END IF;
            END IF;
        END IF;
    END IF;

    IF NEW.durum <> 'IPTAL' THEN
        IF v_bilet_durumu <> 'ONAYLI' THEN
            RAISE EXCEPTION 'HATA: İptal edilmiş bilete aktif bagaj eklenemez veya güncellenemez.';
        END IF;

        IF v_ucus_durumu = 'IPTAL' THEN
            RAISE EXCEPTION 'HATA: İptal edilmiş uçuşa bagaj eklenemez veya güncellenemez.';
        END IF;

        IF NEW.durum = 'TESLIM_EDILDI' AND v_ucus_durumu <> 'TAMAMLANDI' THEN
            RAISE EXCEPTION 'HATA: Bagaj teslimi yalnızca inmiş (TAMAMLANDI) uçuşlar için yapılabilir! (Uçuş durumu: %)', v_ucus_durumu;
        END IF;

        IF v_ucus_durumu = 'TAMAMLANDI' THEN
            IF TG_OP = 'INSERT'
               OR OLD.bilet_id <> NEW.bilet_id
               OR OLD.agirlik_kg <> NEW.agirlik_kg
               OR OLD.bagaj_tipi <> NEW.bagaj_tipi
               OR OLD.durum <> 'YUKLENDI'
               OR NEW.durum <> 'TESLIM_EDILDI' THEN
                RAISE EXCEPTION 'HATA: Tamamlanmış uçuşta yalnızca YUKLENDI bagajlar TESLIM_EDILDI yapılabilir; ağırlık veya bilet değiştirilemez.';
            END IF;
        END IF;

        IF TG_OP = 'INSERT' AND NOT v_seed_mode AND v_kalkis_zamani <= CURRENT_TIMESTAMP THEN
            RAISE EXCEPTION 'HATA: Kalkış saati geçmiş veya başlamış uçuşa yeni bagaj eklenemez!';
        END IF;

        IF v_beyan_kg = 0 THEN
            RAISE EXCEPTION 'HATA: Bu bilet bagajsız (0 kg) olarak alınmıştır; bagaj eklenemez!';
        END IF;

        -- Kabin (el) bagajı toplam 10 kg üst sınırı
        IF NEW.bagaj_tipi = 'KABIN' THEN
            SELECT COALESCE(SUM(agirlik_kg), 0)
            INTO v_diger_kabin_toplam
            FROM bagajlar
            WHERE bilet_id = NEW.bilet_id
              AND bagaj_tipi = 'KABIN'
              AND durum <> 'IPTAL'
              AND (TG_OP = 'INSERT' OR id <> NEW.id);

            IF (v_diger_kabin_toplam + NEW.agirlik_kg) > 10 THEN
                RAISE EXCEPTION 'HATA: Bir bilet için kabin (el) bagajı toplamı en fazla 10 kg olabilir! (Mevcut+Yeni: % kg). Daha ağır bagajlar için KABIN_DISI seçiniz.',
                    (v_diger_kabin_toplam + NEW.agirlik_kg);
            END IF;
        END IF;

        -- Biletin (kabin + kabin altı + özel kargo) toplam ağırlık kontrolü:
        -- Üst sınır: beyan_bagaj_kg aşılamaz!
        SELECT COALESCE(SUM(agirlik_kg), 0)
        INTO v_diger_bagaj_toplam
        FROM bagajlar
        WHERE bilet_id = NEW.bilet_id
          AND durum <> 'IPTAL'
          AND (TG_OP = 'INSERT' OR id <> NEW.id);

        v_yeni_toplam := v_diger_bagaj_toplam + NEW.agirlik_kg;
        v_min_kg := GREATEST(0, v_beyan_kg - 5);

        IF v_yeni_toplam > v_beyan_kg THEN
            RAISE EXCEPTION 'HATA: Bu bilet için beyan edilen toplam bagaj üst sınırı (% kg) aşılıyor! (Mevcut diğer parçalar: % kg + Yeni: % kg = % kg)',
                v_beyan_kg, v_diger_bagaj_toplam, NEW.agirlik_kg, v_yeni_toplam;
        END IF;

        -- Bagaj uçağa YUKLENDI durumuna geçirilirken alt sınır (beyan - 5 kg) doğrulanır
        IF NEW.durum = 'YUKLENDI' AND v_yeni_toplam < v_min_kg THEN
            RAISE EXCEPTION 'HATA: Yolcunun toplam bagajı (kabin + kabin altı) en az % kg olmalıdır (Beyan: % kg, Aralık: % - % kg, Mevcut toplam: % kg)!',
                v_min_kg, v_beyan_kg, v_min_kg, v_beyan_kg, v_yeni_toplam;
        END IF;

        -- Uçağın maksimum kargo kapasitesi kontrolü (hızlı durum butonları dahil hiçbir yol atlayamaz)
        IF TG_OP = 'INSERT' THEN
            v_net_artis := NEW.agirlik_kg;
        ELSE
            IF OLD.durum <> 'IPTAL' THEN
                v_eski_etkin := OLD.agirlik_kg;
            END IF;
            SELECT ucus_id INTO v_eski_ucus_id FROM biletler WHERE id = OLD.bilet_id;
            IF v_eski_ucus_id = v_ucus_id THEN
                v_net_artis := NEW.agirlik_kg - v_eski_etkin;
            ELSE
                v_net_artis := NEW.agirlik_kg;
            END IF;
        END IF;

        IF v_net_artis > 0 AND (v_mevcut_yuk + v_net_artis) > v_max_kargo THEN
            RAISE EXCEPTION 'HATA: Uçağın maksimum kargo kapasitesi (% kg) aşılıyor! (Mevcut yük: % kg, Kalan: % kg)',
                v_max_kargo, v_mevcut_yuk, GREATEST(0, v_max_kargo - v_mevcut_yuk);
        END IF;
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_bagaj_dogrula ON bagajlar;
CREATE TRIGGER trg_bagaj_dogrula
BEFORE INSERT OR UPDATE OR DELETE ON bagajlar
FOR EACH ROW EXECUTE FUNCTION fn_bagaj_dogrula();

-- =============================================================================
-- TRIGGER 2: Bagaj Kargo Yükü Senkronizasyonu (INSERT, UPDATE, DELETE, IPTAL)
-- =============================================================================
CREATE OR REPLACE FUNCTION fn_bagaj_kargo_yuku_guncelle()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_eski_ucus_id INT;
    v_yeni_ucus_id INT;
    v_eski_etkin NUMERIC(10,2) := 0;
    v_yeni_etkin NUMERIC(10,2) := 0;
    v_fark NUMERIC(10,2);
BEGIN
    IF TG_OP = 'INSERT' THEN
        IF NEW.durum <> 'IPTAL' THEN
            SELECT ucus_id INTO v_yeni_ucus_id FROM biletler WHERE id = NEW.bilet_id;
            IF v_yeni_ucus_id IS NOT NULL THEN
                UPDATE ucuslar
                SET mevcut_kargo_yuku_kg = mevcut_kargo_yuku_kg + NEW.agirlik_kg
                WHERE id = v_yeni_ucus_id;
            END IF;
        END IF;
        RETURN NEW;

    ELSIF TG_OP = 'DELETE' THEN
        IF OLD.durum <> 'IPTAL' THEN
            SELECT ucus_id INTO v_eski_ucus_id FROM biletler WHERE id = OLD.bilet_id;
            IF v_eski_ucus_id IS NOT NULL THEN
                UPDATE ucuslar
                SET mevcut_kargo_yuku_kg = GREATEST(0, mevcut_kargo_yuku_kg - OLD.agirlik_kg)
                WHERE id = v_eski_ucus_id;
            END IF;
        END IF;
        RETURN OLD;

    ELSIF TG_OP = 'UPDATE' THEN
        IF OLD.durum <> 'IPTAL' THEN v_eski_etkin := OLD.agirlik_kg; END IF;
        IF NEW.durum <> 'IPTAL' THEN v_yeni_etkin := NEW.agirlik_kg; END IF;

        SELECT ucus_id INTO v_eski_ucus_id FROM biletler WHERE id = OLD.bilet_id;
        IF OLD.bilet_id = NEW.bilet_id THEN
            v_yeni_ucus_id := v_eski_ucus_id;
        ELSE
            SELECT ucus_id INTO v_yeni_ucus_id FROM biletler WHERE id = NEW.bilet_id;
        END IF;

        IF v_eski_ucus_id IS NOT NULL AND v_eski_ucus_id = v_yeni_ucus_id THEN
            v_fark := v_yeni_etkin - v_eski_etkin;
            IF v_fark <> 0 THEN
                UPDATE ucuslar
                SET mevcut_kargo_yuku_kg = GREATEST(0, mevcut_kargo_yuku_kg + v_fark)
                WHERE id = v_yeni_ucus_id;
            END IF;
        ELSE
            IF v_eski_ucus_id IS NOT NULL AND v_eski_etkin > 0 THEN
                UPDATE ucuslar
                SET mevcut_kargo_yuku_kg = GREATEST(0, mevcut_kargo_yuku_kg - v_eski_etkin)
                WHERE id = v_eski_ucus_id;
            END IF;
            IF v_yeni_ucus_id IS NOT NULL AND v_yeni_etkin > 0 THEN
                UPDATE ucuslar
                SET mevcut_kargo_yuku_kg = mevcut_kargo_yuku_kg + v_yeni_etkin
                WHERE id = v_yeni_ucus_id;
            END IF;
        END IF;
        RETURN NEW;
    END IF;

    RETURN NULL;
END;
$$;

DROP TRIGGER IF EXISTS trg_bagaj_kargo_yuku_guncelle ON bagajlar;
CREATE TRIGGER trg_bagaj_kargo_yuku_guncelle
AFTER INSERT OR UPDATE OR DELETE ON bagajlar
FOR EACH ROW EXECUTE FUNCTION fn_bagaj_kargo_yuku_guncelle();

-- =============================================================================
-- TRIGGER 3: Bilet Koltuk Doğrulaması, Kapasite, Beyan Kargo Rezervasyonu,
-- Dinamik Fiyatlandırma (fn_bilet_fiyat_hesapla) ve İptal/Uçuş Değişimi Senkronizasyonu
-- =============================================================================
CREATE OR REPLACE FUNCTION fn_bilet_kontrol_ve_kargo_senkron()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_seed_mode BOOLEAN := (COALESCE(current_setting('ucus.seed_mode', true), 'off') = 'on');
    v_flight_cancelling BOOLEAN := (COALESCE(current_setting('ucus.flight_cancelling', true), 'off') = 'on');
    v_ucus_durumu VARCHAR(20);
    v_kalkis_zamani TIMESTAMP;
    v_eski_ucus_durumu VARCHAR(20);
    v_eski_kalkis TIMESTAMP;
    v_koltuk_kapasitesi INT;
    v_yeni_mevcut_yuk NUMERIC(10,2);
    v_yeni_max_kargo NUMERIC(10,2);
    v_dolu_koltuk INT;
    v_diger_beyan_toplam NUMERIC(10,2);
    v_bagaj_toplam NUMERIC(10,2);
    v_fiyat RECORD;
    v_sira INT;
    v_harf CHAR(1);
    v_harf_idx INT;
    v_siradaki INT;
BEGIN
    -- Bilet silinmeden önce tamamlanmış uçuş kontrolü yap ve bağlı bagajları sil
    IF TG_OP = 'DELETE' THEN
        SELECT durum INTO v_ucus_durumu FROM ucuslar WHERE id = OLD.ucus_id;
        IF NOT v_seed_mode AND v_ucus_durumu = 'TAMAMLANDI' THEN
            RAISE EXCEPTION 'HATA: Tamamlanmış uçuşa ait bilet kaydı silinemez!';
        END IF;

        PERFORM set_config('ucus.ticket_deleting', 'on', true);
        DELETE FROM bagajlar WHERE bilet_id = OLD.id;
        PERFORM set_config('ucus.ticket_deleting', 'off', true);
        RETURN OLD;
    END IF;

    NEW.pnr_kodu := UPPER(TRIM(NEW.pnr_kodu));
    NEW.koltuk_no := UPPER(TRIM(NEW.koltuk_no));

    IF TG_OP = 'INSERT' AND NEW.bilet_durumu <> 'ONAYLI' THEN
        RAISE EXCEPTION 'HATA: Yeni bilet yalnızca ONAYLI durumunda oluşturulabilir.';
    END IF;

    IF NEW.beyan_bagaj_kg IS NULL OR NEW.beyan_bagaj_kg < 0 THEN
        RAISE EXCEPTION 'HATA: Bilet alırken beyan edilen bagaj ağırlığı 0 veya daha büyük olmalıdır.';
    END IF;

    IF NEW.beyan_bagaj_kg > 100 THEN
        RAISE EXCEPTION 'HATA: 100 kg üzeri bagaj getirilmesine izin verilmemektedir! (Beyan: % kg)', NEW.beyan_bagaj_kg;
    END IF;

    -- Koltuk numarası format doğrulaması (örn: 12A, 15F)
    IF NEW.koltuk_no !~ '^[1-9][0-9]*[A-F]$' THEN
        RAISE EXCEPTION 'HATA: Geçersiz koltuk numarası (%)! Sıra numarası ve A-F arası harf girilmelidir (örn: 15A).', NEW.koltuk_no;
    END IF;

    -- Uçuş ve uçak bilgilerini satır kilidi ile al
    SELECT u.durum, u.kalkis_zamani, a.koltuk_kapasitesi, u.mevcut_kargo_yuku_kg, a.max_kargo_kapasitesi_kg
    INTO v_ucus_durumu, v_kalkis_zamani, v_koltuk_kapasitesi, v_yeni_mevcut_yuk, v_yeni_max_kargo
    FROM ucuslar u
    INNER JOIN ucaklar a ON u.ucak_id = a.id
    WHERE u.id = NEW.ucus_id
    FOR UPDATE OF u;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'HATA: Seçilen uçuş bulunamadı.';
    END IF;

    -- Koltuk numarasının seçili uçağın koltuk kapasitesi ve düzenine uygunluğunu kontrol et
    IF TG_OP = 'INSERT' OR OLD.koltuk_no IS DISTINCT FROM NEW.koltuk_no OR OLD.ucus_id IS DISTINCT FROM NEW.ucus_id THEN
        v_sira := CAST(substring(NEW.koltuk_no FROM '^([0-9]+)') AS INT);
        v_harf := substring(NEW.koltuk_no FROM '([A-F])$');
        v_harf_idx := ASCII(v_harf) - ASCII('A') + 1;
        v_siradaki := CASE WHEN v_koltuk_kapasitesi <= 12 THEN 2 ELSE 6 END;

        IF v_harf_idx > v_siradaki OR ((v_sira - 1) * v_siradaki + v_harf_idx) > v_koltuk_kapasitesi THEN
            RAISE EXCEPTION 'HATA: % koltuğu bu uçağın (% koltuk, % düzeni) kapasitesi dışındadır!',
                NEW.koltuk_no, v_koltuk_kapasitesi, (CASE WHEN v_siradaki = 2 THEN 'A-B' ELSE 'A-F' END);
        END IF;
    END IF;

    IF TG_OP = 'UPDATE' THEN
        IF OLD.yolcu_id <> NEW.yolcu_id THEN
            RAISE EXCEPTION 'HATA: Kesilmiş bir bilet başka bir yolcuya devredilemez!';
        END IF;

        IF OLD.ucus_id = NEW.ucus_id THEN
            v_eski_ucus_durumu := v_ucus_durumu;
            v_eski_kalkis := v_kalkis_zamani;
        ELSE
            SELECT durum, kalkis_zamani INTO v_eski_ucus_durumu, v_eski_kalkis FROM ucuslar WHERE id = OLD.ucus_id;
        END IF;

        IF NOT v_flight_cancelling AND v_eski_ucus_durumu = 'TAMAMLANDI' THEN
            RAISE EXCEPTION 'HATA: Tamamlanmış (inmiş) uçuşun bileti değiştirilemez veya iptal edilemez!';
        END IF;

        IF OLD.bilet_durumu = 'ONAYLI' AND NEW.bilet_durumu = 'IPTAL' AND NOT v_flight_cancelling THEN
            IF v_eski_ucus_durumu = 'IPTAL' THEN
                RAISE EXCEPTION 'HATA: İptal edilmiş uçuşun bileti üzerinde işlem yapılamaz.';
            END IF;
            IF NOT v_seed_mode AND v_eski_kalkis <= CURRENT_TIMESTAMP THEN
                RAISE EXCEPTION 'HATA: Kalkış saati geçmiş uçuşun bileti iptal edilemez!';
            END IF;
        END IF;
    END IF;

    IF NEW.bilet_durumu = 'ONAYLI' AND (
        TG_OP = 'INSERT'
        OR OLD.bilet_durumu <> 'ONAYLI'
        OR OLD.ucus_id <> NEW.ucus_id
    ) THEN
        IF v_ucus_durumu NOT IN ('PLANLANDI', 'AKTIF') THEN
            RAISE EXCEPTION 'HATA: İptal edilmiş veya tamamlanmış uçuşa onaylı bilet kesilemez.';
        END IF;

        IF NOT v_seed_mode AND v_kalkis_zamani <= CURRENT_TIMESTAMP THEN
            RAISE EXCEPTION 'HATA: Kalkış saati geçmiş veya başlamış uçuşa yeni bilet kesilemez!';
        END IF;

        SELECT COUNT(*)
        INTO v_dolu_koltuk
        FROM biletler
        WHERE ucus_id = NEW.ucus_id
          AND bilet_durumu = 'ONAYLI'
          AND (TG_OP = 'INSERT' OR id <> NEW.id);

        IF v_dolu_koltuk >= v_koltuk_kapasitesi THEN
            RAISE EXCEPTION 'HATA: Uçağın yolcu/koltuk kapasitesi (% koltuk) dolmuştur!', v_koltuk_kapasitesi;
        END IF;

        -- Yeni bilet kesilirken, başka uçuşa taşınırken veya IPTAL->ONAYLI yapılırken dinamik fiyatı hesapla
        SELECT * INTO v_fiyat FROM fn_bilet_fiyat_hesapla(NEW.ucus_id, NEW.beyan_bagaj_kg);
        NEW.baz_fiyat := v_fiyat.baz_fiyat;
        NEW.indirim_orani := v_fiyat.indirim_orani;
        NEW.ek_bagaj_ucreti := v_fiyat.ek_bagaj_ucreti;
        NEW.odenen_fiyat := v_fiyat.odenen_fiyat;
        NEW.indirim_aciklamasi := v_fiyat.indirim_aciklamasi;
    END IF;

    -- Beyan edilen bagajın uçağın kalan kargo rezervasyon kapasitesine sığıp sığmadığını doğrula
    IF NEW.bilet_durumu = 'ONAYLI' AND (
        TG_OP = 'INSERT'
        OR OLD.bilet_durumu <> 'ONAYLI'
        OR OLD.ucus_id <> NEW.ucus_id
        OR OLD.beyan_bagaj_kg IS DISTINCT FROM NEW.beyan_bagaj_kg
    ) THEN
        SELECT COALESCE(SUM(beyan_bagaj_kg), 0)
        INTO v_diger_beyan_toplam
        FROM biletler
        WHERE ucus_id = NEW.ucus_id
          AND bilet_durumu = 'ONAYLI'
          AND (TG_OP = 'INSERT' OR id <> NEW.id);

        IF (v_diger_beyan_toplam + NEW.beyan_bagaj_kg) > v_yeni_max_kargo THEN
            RAISE EXCEPTION 'HATA: Uçağın kalan kargo kapasitesi (% kg) beyan edilen % kg bagaj için yetersiz! (0 kg ile bagajsız bilet alabilirsiniz.)',
                GREATEST(0, v_yeni_max_kargo - v_diger_beyan_toplam), NEW.beyan_bagaj_kg;
        END IF;
    END IF;

    IF TG_OP = 'UPDATE' THEN
        -- Biletin beyan bagaj ağırlığı değiştiyse yalnız ek bagaj ücretini ve açıklamanın bagaj kısmını güncelle
        IF OLD.beyan_bagaj_kg IS DISTINCT FROM NEW.beyan_bagaj_kg
           AND OLD.ucus_id = NEW.ucus_id
           AND OLD.bilet_durumu = 'ONAYLI'
           AND NEW.bilet_durumu = 'ONAYLI' THEN
            SELECT * INTO v_fiyat FROM fn_bilet_fiyat_hesapla(NEW.ucus_id, NEW.beyan_bagaj_kg);
            NEW.ek_bagaj_ucreti := v_fiyat.ek_bagaj_ucreti;
            NEW.odenen_fiyat := ROUND(NEW.baz_fiyat * (100 - NEW.indirim_orani) / 100.0, 2) + v_fiyat.ek_bagaj_ucreti;
            IF position(' | ' in OLD.indirim_aciklamasi) > 0 THEN
                NEW.indirim_aciklamasi := split_part(OLD.indirim_aciklamasi, ' | ', 1) || ' | ' || split_part(v_fiyat.indirim_aciklamasi, ' | ', 2);
            ELSE
                NEW.indirim_aciklamasi := OLD.indirim_aciklamasi || ' | ' || split_part(v_fiyat.indirim_aciklamasi, ' | ', 2);
            END IF;
        END IF;

        -- Biletin beyan edilen bagaj üst sınırı, mevcut aktif bagajlarının toplamının altına düşürülemez
        IF NEW.beyan_bagaj_kg < OLD.beyan_bagaj_kg THEN
            SELECT COALESCE(SUM(agirlik_kg), 0)
            INTO v_bagaj_toplam
            FROM bagajlar
            WHERE bilet_id = OLD.id AND durum <> 'IPTAL';

            IF v_bagaj_toplam > NEW.beyan_bagaj_kg THEN
                RAISE EXCEPTION 'HATA: Biletin mevcut bagaj toplamı (% kg), yeni beyan üst sınırından (% kg) büyük!',
                    v_bagaj_toplam, NEW.beyan_bagaj_kg;
            END IF;
        END IF;

        -- Bilet ONAYLI -> IPTAL yapıldığında bağlı aktif bagajları da IPTAL et
        IF OLD.bilet_durumu = 'ONAYLI' AND NEW.bilet_durumu = 'IPTAL' THEN
            PERFORM set_config('ucus.ticket_cancelling', 'on', true);
            UPDATE bagajlar
            SET durum = 'IPTAL'
            WHERE bilet_id = OLD.id AND durum <> 'IPTAL';
            PERFORM set_config('ucus.ticket_cancelling', 'off', true);

        -- Onaylı biletin uçuşu değiştirildiyse aktif bagaj ağırlığını eski uçuştan yeni uçuşa taşı
        ELSIF OLD.bilet_durumu = 'ONAYLI' AND NEW.bilet_durumu = 'ONAYLI' AND OLD.ucus_id <> NEW.ucus_id THEN
            SELECT COALESCE(SUM(agirlik_kg), 0)
            INTO v_bagaj_toplam
            FROM bagajlar
            WHERE bilet_id = OLD.id AND durum <> 'IPTAL';

            IF v_bagaj_toplam > 0 THEN
                IF (v_yeni_mevcut_yuk + v_bagaj_toplam) > v_yeni_max_kargo THEN
                    RAISE EXCEPTION 'HATA: Yeni uçuşun kargo kapasitesi bu biletin mevcut bagajları (% kg) için yetersiz!', v_bagaj_toplam;
                END IF;

                UPDATE ucuslar
                SET mevcut_kargo_yuku_kg = GREATEST(0, mevcut_kargo_yuku_kg - v_bagaj_toplam)
                WHERE id = OLD.ucus_id;

                UPDATE ucuslar
                SET mevcut_kargo_yuku_kg = mevcut_kargo_yuku_kg + v_bagaj_toplam
                WHERE id = NEW.ucus_id;
            END IF;
        END IF;
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_bilet_kontrol_ve_kargo_senkron ON biletler;
CREATE TRIGGER trg_bilet_kontrol_ve_kargo_senkron
BEFORE INSERT OR UPDATE OR DELETE ON biletler
FOR EACH ROW EXECUTE FUNCTION fn_bilet_kontrol_ve_kargo_senkron();

-- =============================================================================
-- TRIGGER 3B: Uçuş Mevcut Yolcu Sayısı Senkronizasyonu (AFTER I/U/D ON biletler)
-- =============================================================================
CREATE OR REPLACE FUNCTION fn_bilet_yolcu_sayisi_guncelle()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF TG_OP = 'INSERT' THEN
        IF NEW.bilet_durumu = 'ONAYLI' THEN
            UPDATE ucuslar SET mevcut_yolcu_sayisi = mevcut_yolcu_sayisi + 1 WHERE id = NEW.ucus_id;
        END IF;
        RETURN NEW;

    ELSIF TG_OP = 'DELETE' THEN
        IF OLD.bilet_durumu = 'ONAYLI' THEN
            UPDATE ucuslar SET mevcut_yolcu_sayisi = GREATEST(0, mevcut_yolcu_sayisi - 1) WHERE id = OLD.ucus_id;
        END IF;
        RETURN OLD;

    ELSIF TG_OP = 'UPDATE' THEN
        IF OLD.ucus_id = NEW.ucus_id THEN
            IF OLD.bilet_durumu = 'ONAYLI' AND NEW.bilet_durumu <> 'ONAYLI' THEN
                UPDATE ucuslar SET mevcut_yolcu_sayisi = GREATEST(0, mevcut_yolcu_sayisi - 1) WHERE id = NEW.ucus_id;
            ELSIF OLD.bilet_durumu <> 'ONAYLI' AND NEW.bilet_durumu = 'ONAYLI' THEN
                UPDATE ucuslar SET mevcut_yolcu_sayisi = mevcut_yolcu_sayisi + 1 WHERE id = NEW.ucus_id;
            END IF;
        ELSE
            IF OLD.bilet_durumu = 'ONAYLI' THEN
                UPDATE ucuslar SET mevcut_yolcu_sayisi = GREATEST(0, mevcut_yolcu_sayisi - 1) WHERE id = OLD.ucus_id;
            END IF;
            IF NEW.bilet_durumu = 'ONAYLI' THEN
                UPDATE ucuslar SET mevcut_yolcu_sayisi = mevcut_yolcu_sayisi + 1 WHERE id = NEW.ucus_id;
            END IF;
        END IF;
        RETURN NEW;
    END IF;

    RETURN NULL;
END;
$$;

DROP TRIGGER IF EXISTS trg_bilet_yolcu_sayisi_guncelle ON biletler;
CREATE TRIGGER trg_bilet_yolcu_sayisi_guncelle
AFTER INSERT OR UPDATE OR DELETE ON biletler
FOR EACH ROW EXECUTE FUNCTION fn_bilet_yolcu_sayisi_guncelle();

-- =============================================================================
-- TRIGGER 3C: Yolcu Bilet Zaman Çakışması Koruması (BEFORE INSERT/UPDATE ON biletler)
-- Aynı yolcunun aynı uçuşa veya zaman aralığı çakışan (2 saat aktarma tamponlu)
-- başka bir aktif/planlı uçuşa ikinci onaylı bilet almasını engeller.
-- =============================================================================
CREATE OR REPLACE FUNCTION fn_bilet_zaman_cakisma_kontrol()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_yeni_kalkis TIMESTAMP;
    v_yeni_varis TIMESTAMP;
    v_cakisan RECORD;
BEGIN
    IF NEW.bilet_durumu = 'ONAYLI' AND (
        TG_OP = 'INSERT'
        OR OLD.bilet_durumu <> 'ONAYLI'
        OR OLD.ucus_id <> NEW.ucus_id
        OR OLD.yolcu_id <> NEW.yolcu_id
    ) THEN
        SELECT kalkis_zamani, varis_zamani
        INTO v_yeni_kalkis, v_yeni_varis
        FROM ucuslar
        WHERE id = NEW.ucus_id;

        IF FOUND THEN
            SELECT b.pnr_kodu, u.ucus_kodu, u.kalkis_zamani, u.varis_zamani
            INTO v_cakisan
            FROM biletler b
            INNER JOIN ucuslar u ON b.ucus_id = u.id
            WHERE b.yolcu_id = NEW.yolcu_id
              AND b.bilet_durumu = 'ONAYLI'
              AND (TG_OP = 'INSERT' OR b.id <> NEW.id)
              AND u.durum IN ('PLANLANDI', 'AKTIF')
              AND (
                  b.ucus_id = NEW.ucus_id
                  OR (
                      u.kalkis_zamani < (v_yeni_varis + INTERVAL '2 hours')
                      AND u.varis_zamani > (v_yeni_kalkis - INTERVAL '2 hours')
                  )
              )
            LIMIT 1;

            IF FOUND THEN
                RAISE EXCEPTION 'HATA: Yolcunun bu tarih/saat aralığında çakışan başka bir onaylı bileti var! (Mevcut: % | Uçuş: % | % - %)',
                    v_cakisan.pnr_kodu,
                    v_cakisan.ucus_kodu,
                    to_char(v_cakisan.kalkis_zamani, 'YYYY-MM-DD HH24:MI'),
                    to_char(v_cakisan.varis_zamani, 'YYYY-MM-DD HH24:MI');
            END IF;
        END IF;
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_bilet_zaman_cakisma_kontrol ON biletler;
CREATE TRIGGER trg_bilet_zaman_cakisma_kontrol
BEFORE INSERT OR UPDATE OF ucus_id, yolcu_id, bilet_durumu ON biletler
FOR EACH ROW EXECUTE FUNCTION fn_bilet_zaman_cakisma_kontrol();

-- =============================================================================
-- TRIGGER 4: Uçak Kapasite Küçültme Koruması
-- =============================================================================
CREATE OR REPLACE FUNCTION fn_ucak_kapasite_kontrol()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_max_yuk NUMERIC(10,2);
    v_max_beyan NUMERIC(10,2);
    v_max_bilet INT;
BEGIN
    SELECT COALESCE(MAX(mevcut_kargo_yuku_kg), 0)
    INTO v_max_yuk
    FROM ucuslar
    WHERE ucak_id = NEW.id AND durum IN ('PLANLANDI', 'AKTIF');

    SELECT COALESCE(MAX(t.toplam_beyan), 0)
    INTO v_max_beyan
    FROM (
        SELECT SUM(b.beyan_bagaj_kg) AS toplam_beyan
        FROM ucuslar u
        INNER JOIN biletler b ON b.ucus_id = u.id AND b.bilet_durumu = 'ONAYLI'
        WHERE u.ucak_id = NEW.id AND u.durum IN ('PLANLANDI', 'AKTIF')
        GROUP BY u.id
    ) t;

    IF NEW.max_kargo_kapasitesi_kg < GREATEST(v_max_yuk, v_max_beyan) THEN
        RAISE EXCEPTION 'HATA: Bu uçağa bağlı aktif/planlı uçuşlarda % kg kargo/beyan rezervasyonu bulunuyor; maksimum kargo kapasitesi bunun altına düşürülemez!',
            GREATEST(v_max_yuk, v_max_beyan);
    END IF;

    SELECT COALESCE(MAX(mevcut_yolcu_sayisi), 0)
    INTO v_max_bilet
    FROM ucuslar
    WHERE ucak_id = NEW.id AND durum IN ('PLANLANDI', 'AKTIF');

    IF NEW.koltuk_kapasitesi < v_max_bilet THEN
        RAISE EXCEPTION 'HATA: Bu uçağa bağlı uçuşlarda % onaylı yolcu bulunuyor; koltuk kapasitesi bunun altına düşürülemez!', v_max_bilet;
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_ucak_kapasite_kontrol ON ucaklar;
CREATE TRIGGER trg_ucak_kapasite_kontrol
BEFORE UPDATE OF max_kargo_kapasitesi_kg, koltuk_kapasitesi ON ucaklar
FOR EACH ROW EXECUTE FUNCTION fn_ucak_kapasite_kontrol();

-- =============================================================================
-- TRIGGER 5: Uçuş İş Kuralları (Geçmiş Tarih, Süre, Uçak Çakışması, Durum Makinesi,
-- Yolcu Çakışması, Uçak Kapasitesi ve Uçuş İptalinde Bilet/Bagaj Senkronizasyonu)
-- =============================================================================
CREATE OR REPLACE FUNCTION fn_ucus_ucak_kapasite_kontrol()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_yeni_max_kargo NUMERIC(10,2);
    v_yeni_koltuk INT;
    v_toplam_beyan NUMERIC(10,2);
BEGIN
    IF OLD.ucak_id <> NEW.ucak_id THEN
        SELECT max_kargo_kapasitesi_kg, koltuk_kapasitesi
        INTO v_yeni_max_kargo, v_yeni_koltuk
        FROM ucaklar
        WHERE id = NEW.ucak_id;

        IF NOT FOUND THEN
            RAISE EXCEPTION 'HATA: Seçilen uçak bulunamadı.';
        END IF;

        SELECT COALESCE(SUM(beyan_bagaj_kg), 0)
        INTO v_toplam_beyan
        FROM biletler
        WHERE ucus_id = NEW.id AND bilet_durumu = 'ONAYLI';

        IF GREATEST(NEW.mevcut_kargo_yuku_kg, v_toplam_beyan) > v_yeni_max_kargo THEN
            RAISE EXCEPTION 'HATA: Seçilen uçağın kargo kapasitesi (% kg), uçuşun mevcut kargo/beyan yükünden (% kg) küçük!',
                v_yeni_max_kargo, GREATEST(NEW.mevcut_kargo_yuku_kg, v_toplam_beyan);
        END IF;

        IF NEW.mevcut_yolcu_sayisi > v_yeni_koltuk THEN
            RAISE EXCEPTION 'HATA: Seçilen uçağın koltuk kapasitesi (% koltuk), uçuşun mevcut yolcu sayısından (% yolcu) küçük!',
                v_yeni_koltuk, NEW.mevcut_yolcu_sayisi;
        END IF;
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_ucus_ucak_kapasite_kontrol ON ucuslar;
CREATE TRIGGER trg_ucus_ucak_kapasite_kontrol
BEFORE UPDATE OF ucak_id ON ucuslar
FOR EACH ROW EXECUTE FUNCTION fn_ucus_ucak_kapasite_kontrol();

CREATE OR REPLACE FUNCTION fn_ucus_dogrula()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_seed_mode BOOLEAN := (COALESCE(current_setting('ucus.seed_mode', true), 'off') = 'on');
    v_sure INTERVAL;
    v_cakisan_ucus RECORD;
    v_cakisan_yolcu RECORD;
BEGIN
    NEW.ucus_kodu := UPPER(TRIM(NEW.ucus_kodu));
    v_sure := NEW.varis_zamani - NEW.kalkis_zamani;

    IF TG_OP = 'INSERT' OR OLD.kalkis_zamani IS DISTINCT FROM NEW.kalkis_zamani OR OLD.varis_zamani IS DISTINCT FROM NEW.varis_zamani THEN
        IF v_sure < INTERVAL '20 minutes' OR v_sure > INTERVAL '24 hours' THEN
            RAISE EXCEPTION 'HATA: Uçuş süresi en az 20 dakika ve en fazla 24 saat olmalıdır!';
        END IF;
    END IF;

    IF TG_OP = 'INSERT' THEN
        IF NOT v_seed_mode AND NEW.durum IN ('PLANLANDI', 'AKTIF') AND NEW.kalkis_zamani <= CURRENT_TIMESTAMP THEN
            RAISE EXCEPTION 'HATA: Geçmiş bir tarih/saat için aktif veya planlı yeni uçuş oluşturulamaz!';
        END IF;
        IF NOT v_seed_mode AND NEW.durum = 'TAMAMLANDI' AND NEW.varis_zamani > CURRENT_TIMESTAMP THEN
            RAISE EXCEPTION 'HATA: Varış zamanı henüz gelmemiş bir uçuş TAMAMLANDI olarak eklenemez!';
        END IF;
    ELSE
        -- Durum makinesi koruması
        IF OLD.durum = 'TAMAMLANDI' THEN
            RAISE EXCEPTION 'HATA: Tamamlanmış (inmiş) bir uçuş güncellenemez veya durumu geri alınamaz!';
        END IF;

        IF OLD.durum = 'IPTAL' THEN
            RAISE EXCEPTION 'HATA: İptal edilmiş bir uçuş güncellenemez veya yeniden aktif edilemez!';
        END IF;

        IF NOT v_seed_mode AND NEW.durum = 'TAMAMLANDI' AND NEW.kalkis_zamani > CURRENT_TIMESTAMP THEN
            RAISE EXCEPTION 'HATA: Henüz kalkış saati gelmemiş bir uçuş TAMAMLANDI olarak işaretlenemez!';
        END IF;

        IF NOT v_seed_mode AND NEW.durum = 'IPTAL' AND OLD.kalkis_zamani <= CURRENT_TIMESTAMP THEN
            RAISE EXCEPTION 'HATA: Kalkış saati geçmiş (havadaki) bir uçuş iptal edilemez!';
        END IF;

        IF NOT v_seed_mode
           AND NEW.durum IN ('PLANLANDI', 'AKTIF')
           AND (OLD.kalkis_zamani IS DISTINCT FROM NEW.kalkis_zamani OR OLD.varis_zamani IS DISTINCT FROM NEW.varis_zamani)
           AND NEW.kalkis_zamani <= CURRENT_TIMESTAMP THEN
            RAISE EXCEPTION 'HATA: Uçuşun kalkış zamanı geçmiş bir tarihe çekilemez!';
        END IF;
    END IF;

    -- Uçak (kuyruk no) zaman çakışması koruması (1 saat dönüş/bakım tamponlu)
    IF NEW.durum IN ('PLANLANDI', 'AKTIF') THEN
        SELECT ucus_kodu, kalkis_zamani, varis_zamani
        INTO v_cakisan_ucus
        FROM ucuslar
        WHERE ucak_id = NEW.ucak_id
          AND durum IN ('PLANLANDI', 'AKTIF')
          AND (TG_OP = 'INSERT' OR id <> NEW.id)
          AND kalkis_zamani < (NEW.varis_zamani + INTERVAL '1 hour')
          AND varis_zamani > (NEW.kalkis_zamani - INTERVAL '1 hour')
        LIMIT 1;

        IF FOUND THEN
            RAISE EXCEPTION 'HATA: Seçilen uçak bu saat aralığında başka bir uçuşa atanmış! (Çakışan: % | % - %)',
                v_cakisan_ucus.ucus_kodu,
                to_char(v_cakisan_ucus.kalkis_zamani, 'YYYY-MM-DD HH24:MI'),
                to_char(v_cakisan_ucus.varis_zamani, 'YYYY-MM-DD HH24:MI');
        END IF;
    END IF;

    -- Uçuş saati değiştiğinde (manuel güncelleme veya rötar) yolcu bilet zaman çakışmasını kontrol et
    IF TG_OP = 'UPDATE'
       AND NEW.durum IN ('PLANLANDI', 'AKTIF')
       AND (OLD.kalkis_zamani IS DISTINCT FROM NEW.kalkis_zamani OR OLD.varis_zamani IS DISTINCT FROM NEW.varis_zamani) THEN
        SELECT (y.ad || ' ' || y.soyad) AS yolcu_adi, b2.pnr_kodu, u2.ucus_kodu, u2.kalkis_zamani, u2.varis_zamani
        INTO v_cakisan_yolcu
        FROM biletler b1
        INNER JOIN biletler b2 ON b1.yolcu_id = b2.yolcu_id AND b2.id <> b1.id AND b2.bilet_durumu = 'ONAYLI'
        INNER JOIN ucuslar u2 ON b2.ucus_id = u2.id AND u2.id <> NEW.id AND u2.durum IN ('PLANLANDI', 'AKTIF')
        INNER JOIN yolcular y ON b1.yolcu_id = y.id
        WHERE b1.ucus_id = NEW.id
          AND b1.bilet_durumu = 'ONAYLI'
          AND u2.kalkis_zamani < (NEW.varis_zamani + INTERVAL '2 hours')
          AND u2.varis_zamani > (NEW.kalkis_zamani - INTERVAL '2 hours')
        LIMIT 1;

        IF FOUND THEN
            RAISE EXCEPTION 'HATA: Yeni uçuş saati, % yolcusunun diğer onaylı biletiyle (% / % | % - %) çakışıyor!',
                v_cakisan_yolcu.yolcu_adi,
                v_cakisan_yolcu.pnr_kodu,
                v_cakisan_yolcu.ucus_kodu,
                to_char(v_cakisan_yolcu.kalkis_zamani, 'YYYY-MM-DD HH24:MI'),
                to_char(v_cakisan_yolcu.varis_zamani, 'YYYY-MM-DD HH24:MI');
        END IF;
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_ucus_dogrula ON ucuslar;
CREATE TRIGGER trg_ucus_dogrula
BEFORE INSERT OR UPDATE OF ucus_kodu, ucak_id, kalkis_havalimani_id, varis_havalimani_id, kalkis_zamani, varis_zamani, bilet_fiyati, durum ON ucuslar
FOR EACH ROW EXECUTE FUNCTION fn_ucus_dogrula();

CREATE OR REPLACE FUNCTION fn_ucus_iptal_senkron()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF OLD.durum <> 'IPTAL' AND NEW.durum = 'IPTAL' THEN
        PERFORM set_config('ucus.flight_cancelling', 'on', true);
        UPDATE biletler
        SET bilet_durumu = 'IPTAL'
        WHERE ucus_id = NEW.id AND bilet_durumu = 'ONAYLI';
        PERFORM set_config('ucus.flight_cancelling', 'off', true);
    END IF;
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_ucus_iptal_senkron ON ucuslar;
CREATE TRIGGER trg_ucus_iptal_senkron
AFTER UPDATE OF durum ON ucuslar
FOR EACH ROW EXECUTE FUNCTION fn_ucus_iptal_senkron();

-- =============================================================================
-- STORED PROCEDURE 1: Ağırlık ve Kargo Kapasite Kontrolü
-- =============================================================================
CREATE OR REPLACE PROCEDURE sp_agirlik_kapasite_kontrol(
    IN p_ucus_id INT,
    IN p_eklenecek_agirlik NUMERIC,
    INOUT p_onay BOOLEAN DEFAULT FALSE,
    INOUT p_kalan_kapasite NUMERIC DEFAULT 0,
    INOUT p_mesaj TEXT DEFAULT ''
)
LANGUAGE plpgsql
AS $$
DECLARE
    v_mevcut_yuk NUMERIC(10,2);
    v_max_kapasite NUMERIC(10,2);
    v_ucus_durumu VARCHAR(20);
BEGIN
    SELECT u.mevcut_kargo_yuku_kg, a.max_kargo_kapasitesi_kg, u.durum
    INTO v_mevcut_yuk, v_max_kapasite, v_ucus_durumu
    FROM ucuslar u
    INNER JOIN ucaklar a ON u.ucak_id = a.id
    WHERE u.id = p_ucus_id;

    IF NOT FOUND THEN
        p_onay := FALSE;
        p_kalan_kapasite := 0;
        p_mesaj := 'HATA: Uçuş bulunamadı.';
        RETURN;
    END IF;

    IF p_eklenecek_agirlik IS NULL OR p_eklenecek_agirlik <= 0 THEN
        p_onay := FALSE;
        p_kalan_kapasite := GREATEST(0, v_max_kapasite - v_mevcut_yuk);
        p_mesaj := 'HATA: Eklenecek ağırlık 0''dan büyük olmalıdır.';
        RETURN;
    END IF;

    IF v_ucus_durumu NOT IN ('PLANLANDI', 'AKTIF') THEN
        p_onay := FALSE;
        p_kalan_kapasite := GREATEST(0, v_max_kapasite - v_mevcut_yuk);
        p_mesaj := 'HATA: İptal edilmiş veya tamamlanmış uçuşa bagaj eklenemez.';
        RETURN;
    END IF;

    IF (v_mevcut_yuk + p_eklenecek_agirlik) <= v_max_kapasite THEN
        p_onay := TRUE;
        p_kalan_kapasite := v_max_kapasite - (v_mevcut_yuk + p_eklenecek_agirlik);
        p_mesaj := 'Kapasite uygun. Bagaj eklenebilir.';
    ELSE
        p_onay := FALSE;
        p_kalan_kapasite := GREATEST(0, v_max_kapasite - v_mevcut_yuk);
        p_mesaj := 'HATA: Uçağın maksimum kargo kapasitesi aşılıyor!';
    END IF;
END;
$$;

DROP PROCEDURE IF EXISTS sp_ucus_tamamla(INT, BOOLEAN, INT, INT, NUMERIC, NUMERIC, TEXT);

-- =============================================================================
-- STORED PROCEDURE 2: Uçuş Rötar Ekleme Prosedürü (Kontrol Görevlisi Yetkisi)
-- Planlı veya aktif (henüz kalkmamış) bir uçuşun kalkış ve varış zamanlarını
-- belirtilen saat kadar ileri kaydırır; uçak ve yolcu zaman çakışmalarını denetler.
-- =============================================================================
CREATE OR REPLACE PROCEDURE sp_ucus_rotar_ekle(
    IN p_ucus_id INT,
    IN p_rotar_saat NUMERIC,
    INOUT p_basarili BOOLEAN DEFAULT FALSE,
    INOUT p_yeni_kalkis TIMESTAMP DEFAULT NULL,
    INOUT p_yeni_varis TIMESTAMP DEFAULT NULL,
    INOUT p_mesaj TEXT DEFAULT ''
)
LANGUAGE plpgsql
AS $$
DECLARE
    v_ucus_kodu VARCHAR(20);
    v_durum VARCHAR(20);
    v_kalkis TIMESTAMP;
    v_varis TIMESTAMP;
BEGIN
    IF p_rotar_saat IS NULL OR p_rotar_saat <= 0 THEN
        p_basarili := FALSE;
        p_mesaj := 'HATA: Rötar süresi 0''dan büyük olmalıdır (örn: 1, 2 veya 1.5 saat).';
        RETURN;
    END IF;

    IF p_rotar_saat > 48 THEN
        p_basarili := FALSE;
        p_mesaj := 'HATA: Tek seferde en fazla 48 saat rötar eklenebilir.';
        RETURN;
    END IF;

    SELECT ucus_kodu, durum, kalkis_zamani, varis_zamani
    INTO v_ucus_kodu, v_durum, v_kalkis, v_varis
    FROM ucuslar
    WHERE id = p_ucus_id
    FOR UPDATE;

    IF NOT FOUND THEN
        p_basarili := FALSE;
        p_mesaj := 'HATA: Rötar eklenecek uçuş bulunamadı.';
        RETURN;
    END IF;

    IF v_durum NOT IN ('PLANLANDI', 'AKTIF') THEN
        p_basarili := FALSE;
        p_yeni_kalkis := v_kalkis;
        p_yeni_varis := v_varis;
        p_mesaj := format('HATA: %s uçuşu %s durumunda olduğu için rötar eklenemez.', v_ucus_kodu, v_durum);
        RETURN;
    END IF;

    IF v_kalkis <= CURRENT_TIMESTAMP THEN
        p_basarili := FALSE;
        p_yeni_kalkis := v_kalkis;
        p_yeni_varis := v_varis;
        p_mesaj := format('HATA: %s uçuşunun kalkış saati geçtiği için rötar eklenemez.', v_ucus_kodu);
        RETURN;
    END IF;

    p_yeni_kalkis := v_kalkis + (p_rotar_saat * INTERVAL '1 hour');
    p_yeni_varis := v_varis + (p_rotar_saat * INTERVAL '1 hour');

    BEGIN
        UPDATE ucuslar
        SET kalkis_zamani = p_yeni_kalkis,
            varis_zamani = p_yeni_varis
        WHERE id = p_ucus_id;
    EXCEPTION WHEN OTHERS THEN
        p_basarili := FALSE;
        p_yeni_kalkis := v_kalkis;
        p_yeni_varis := v_varis;
        p_mesaj := SQLERRM;
        RETURN;
    END;

    p_basarili := TRUE;
    p_mesaj := format('%s uçuşuna +%s saat rötar eklendi. Yeni kalkış: %s, Yeni varış: %s',
        v_ucus_kodu,
        p_rotar_saat,
        to_char(p_yeni_kalkis, 'YYYY-MM-DD HH24:MI'),
        to_char(p_yeni_varis, 'YYYY-MM-DD HH24:MI'));
END;
$$;

-- =============================================================================
-- STORED PROCEDURE 3: İnmiş Uçuş Bagajlarını Toplu Teslim Etme Prosedürü
-- (Bagaj Personeli Yetkisi)
-- Yalnızca inmiş (TAMAMLANDI) uçuşlardaki onaylı biletlere ait uçağa yüklenmiş
-- (YUKLENDI) bagajları atomik olarak TESLIM_EDILDI yapar.
-- =============================================================================
CREATE OR REPLACE PROCEDURE sp_ucus_bagajlarini_teslim_et(
    IN p_ucus_id INT,
    INOUT p_basarili BOOLEAN DEFAULT FALSE,
    INOUT p_yolcu_sayisi INT DEFAULT 0,
    INOUT p_teslim_edilen_bagaj INT DEFAULT 0,
    INOUT p_toplam_kargo_kg NUMERIC DEFAULT 0,
    INOUT p_mesaj TEXT DEFAULT ''
)
LANGUAGE plpgsql
AS $$
DECLARE
    v_ucus_kodu VARCHAR(20);
    v_durum VARCHAR(20);
    v_mevcut_yuk NUMERIC(10,2);
BEGIN
    SELECT ucus_kodu, durum, mevcut_kargo_yuku_kg
    INTO v_ucus_kodu, v_durum, v_mevcut_yuk
    FROM ucuslar
    WHERE id = p_ucus_id
    FOR UPDATE;

    IF NOT FOUND THEN
        p_basarili := FALSE;
        p_mesaj := 'HATA: Seçilen uçuş bulunamadı.';
        RETURN;
    END IF;

    IF v_durum <> 'TAMAMLANDI' THEN
        p_basarili := FALSE;
        p_toplam_kargo_kg := v_mevcut_yuk;
        p_mesaj := format('HATA: Toplu bagaj teslimi yalnızca inmiş (TAMAMLANDI) uçuşlar için yapılabilir. (%s şu an %s)',
            v_ucus_kodu, v_durum);
        RETURN;
    END IF;

    UPDATE bagajlar bg
    SET durum = 'TESLIM_EDILDI'
    FROM biletler b
    WHERE bg.bilet_id = b.id
      AND b.ucus_id = p_ucus_id
      AND b.bilet_durumu = 'ONAYLI'
      AND bg.durum = 'YUKLENDI';

    GET DIAGNOSTICS p_teslim_edilen_bagaj = ROW_COUNT;

    SELECT COUNT(*)
    INTO p_yolcu_sayisi
    FROM biletler
    WHERE ucus_id = p_ucus_id AND bilet_durumu = 'ONAYLI';

    p_toplam_kargo_kg := v_mevcut_yuk;

    IF p_teslim_edilen_bagaj = 0 THEN
        p_basarili := FALSE;
        p_mesaj := format('%s uçuşunda teslim bekleyen (YUKLENDI) bagaj bulunmamaktadır.', v_ucus_kodu);
        RETURN;
    END IF;

    p_basarili := TRUE;
    p_mesaj := format('%s uçuşuna ait %s bagaj başarıyla teslim edildi (%s yolcu, %s kg toplam kargo).',
        v_ucus_kodu, p_teslim_edilen_bagaj, p_yolcu_sayisi, p_toplam_kargo_kg);
END;
$$;

-- =============================================================================
-- TRIGGER 6: Audit / İşlem Loglama Trigger'ı
-- (ucuslar, biletler, bagajlar, kullanicilar, yolcular, ucaklar, havalimanlari)
-- =============================================================================
CREATE OR REPLACE FUNCTION fn_islem_logla()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_kayit_id INT;
    v_aciklama TEXT;
    v_islem_yapan VARCHAR(50);
BEGIN
    -- Başlangıç senkronizasyonu (seed_mode) sırasında sahte log üretme
    IF COALESCE(current_setting('ucus.seed_mode', true), 'off') = 'on' THEN
        IF TG_OP = 'DELETE' THEN
            RETURN OLD;
        END IF;
        RETURN NEW;
    END IF;

    v_islem_yapan := COALESCE(NULLIF(TRIM(current_setting('application_name', true)), ''), 'SISTEM');
    IF v_islem_yapan = 'PostgreSQL JDBC Driver' THEN
        v_islem_yapan := 'SISTEM';
    END IF;

    IF TG_TABLE_NAME = 'ucuslar' THEN
        IF TG_OP = 'INSERT' THEN
            v_kayit_id := NEW.id;
            v_aciklama := format('Yeni uçuş eklendi: %s (Fiyat: %s TL, Durum: %s)', NEW.ucus_kodu, NEW.bilet_fiyati, NEW.durum);
        ELSIF TG_OP = 'UPDATE' THEN
            v_kayit_id := NEW.id;
            IF OLD.kalkis_zamani IS DISTINCT FROM NEW.kalkis_zamani
               OR OLD.varis_zamani IS DISTINCT FROM NEW.varis_zamani THEN
                v_aciklama := format('Uçuş zamanı güncellendi/rötar: %s | Kalkış: %s -> %s | Varış: %s -> %s',
                    NEW.ucus_kodu,
                    to_char(OLD.kalkis_zamani, 'YYYY-MM-DD HH24:MI'),
                    to_char(NEW.kalkis_zamani, 'YYYY-MM-DD HH24:MI'),
                    to_char(OLD.varis_zamani, 'YYYY-MM-DD HH24:MI'),
                    to_char(NEW.varis_zamani, 'YYYY-MM-DD HH24:MI'));
            ELSE
                v_aciklama := format('Uçuş güncellendi: %s | Yolcu: %s->%s | Kargo: %s->%s kg | Durum: %s->%s',
                    NEW.ucus_kodu, OLD.mevcut_yolcu_sayisi, NEW.mevcut_yolcu_sayisi,
                    OLD.mevcut_kargo_yuku_kg, NEW.mevcut_kargo_yuku_kg, OLD.durum, NEW.durum);
            END IF;
        ELSIF TG_OP = 'DELETE' THEN
            v_kayit_id := OLD.id;
            v_aciklama := format('Uçuş silindi: %s (Son kargo yükü: %s kg)', OLD.ucus_kodu, OLD.mevcut_kargo_yuku_kg);
        END IF;

    ELSIF TG_TABLE_NAME = 'biletler' THEN
        IF TG_OP = 'INSERT' THEN
            v_kayit_id := NEW.id;
            v_aciklama := format('Yeni bilet: PNR=%s | Koltuk=%s | Beyan=%s kg | Fiyat=%s TL (%%%s indirim)',
                NEW.pnr_kodu, NEW.koltuk_no, NEW.beyan_bagaj_kg, NEW.odenen_fiyat, NEW.indirim_orani);
        ELSIF TG_OP = 'UPDATE' THEN
            v_kayit_id := NEW.id;
            v_aciklama := format('Bilet güncellendi: PNR=%s | Koltuk=%s->%s | Beyan=%s kg | Durum=%s->%s',
                NEW.pnr_kodu, OLD.koltuk_no, NEW.koltuk_no, NEW.beyan_bagaj_kg, OLD.bilet_durumu, NEW.bilet_durumu);
        ELSIF TG_OP = 'DELETE' THEN
            v_kayit_id := OLD.id;
            v_aciklama := format('Bilet silindi: PNR=%s | Uçuş#%s | Koltuk=%s',
                OLD.pnr_kodu, OLD.ucus_id, OLD.koltuk_no);
        END IF;

    ELSIF TG_TABLE_NAME = 'bagajlar' THEN
        IF TG_OP = 'INSERT' THEN
            v_kayit_id := NEW.id;
            v_aciklama := format('Yeni bagaj: %s | Bilet#%s | Ağırlık=%s kg | Tip=%s | Durum=%s',
                NEW.bagaj_etiket_no, NEW.bilet_id, NEW.agirlik_kg, NEW.bagaj_tipi, NEW.durum);
        ELSIF TG_OP = 'UPDATE' THEN
            v_kayit_id := NEW.id;
            v_aciklama := format('Bagaj güncellendi: %s | Ağırlık=%s->%s kg | Durum=%s->%s',
                NEW.bagaj_etiket_no, OLD.agirlik_kg, NEW.agirlik_kg, OLD.durum, NEW.durum);
        ELSIF TG_OP = 'DELETE' THEN
            v_kayit_id := OLD.id;
            v_aciklama := format('Bagaj silindi: %s | Bilet#%s | Ağırlık=%s kg',
                OLD.bagaj_etiket_no, OLD.bilet_id, OLD.agirlik_kg);
        END IF;

    ELSIF TG_TABLE_NAME = 'kullanicilar' THEN
        IF TG_OP = 'INSERT' THEN
            v_kayit_id := NEW.id;
            v_aciklama := format('Yeni kullanıcı oluşturuldu: %s (Rol: %s)', NEW.kullanici_adi, NEW.rol);
        ELSIF TG_OP = 'UPDATE' THEN
            IF OLD.kullanici_adi = NEW.kullanici_adi
               AND OLD.rol = NEW.rol
               AND OLD.sifre = NEW.sifre
               AND NEW.ad_soyad IS NULL THEN
                RETURN NEW;
            END IF;
            v_kayit_id := NEW.id;
            IF OLD.kullanici_adi = NEW.kullanici_adi
               AND OLD.rol = NEW.rol
               AND OLD.ad_soyad IS NOT DISTINCT FROM NEW.ad_soyad
               AND OLD.sifre <> NEW.sifre THEN
                v_aciklama := format('Kullanıcı şifresi güncellendi (SHA-256): %s', NEW.kullanici_adi);
            ELSE
                v_aciklama := format('Kullanıcı güncellendi: %s (Rol: %s -> %s)', NEW.kullanici_adi, OLD.rol, NEW.rol);
            END IF;
        ELSIF TG_OP = 'DELETE' THEN
            v_kayit_id := OLD.id;
            v_aciklama := format('Kullanıcı silindi: %s (Rol: %s)', OLD.kullanici_adi, OLD.rol);
        END IF;

    ELSIF TG_TABLE_NAME = 'yolcular' THEN
        IF TG_OP = 'INSERT' THEN
            v_kayit_id := NEW.id;
            v_aciklama := format('Yeni yolcu eklendi: %s %s (TC: %s)', NEW.ad, NEW.soyad, NEW.tc_kimlik_no);
        ELSIF TG_OP = 'UPDATE' THEN
            v_kayit_id := NEW.id;
            v_aciklama := format('Yolcu güncellendi: %s %s (TC: %s, Hesap#%s)',
                NEW.ad, NEW.soyad, NEW.tc_kimlik_no, COALESCE(NEW.kullanici_id::TEXT, '-'));
        ELSIF TG_OP = 'DELETE' THEN
            v_kayit_id := OLD.id;
            v_aciklama := format('Yolcu silindi: %s %s (TC: %s)', OLD.ad, OLD.soyad, OLD.tc_kimlik_no);
        END IF;

    ELSIF TG_TABLE_NAME = 'ucaklar' THEN
        IF TG_OP = 'INSERT' THEN
            v_kayit_id := NEW.id;
            v_aciklama := format('Yeni uçak eklendi: %s (%s, %s koltuk, %s kg)',
                NEW.kuyruk_no, NEW.model, NEW.koltuk_kapasitesi, NEW.max_kargo_kapasitesi_kg);
        ELSIF TG_OP = 'UPDATE' THEN
            v_kayit_id := NEW.id;
            v_aciklama := format('Uçak güncellendi: %s (%s koltuk, %s kg)',
                NEW.kuyruk_no, NEW.koltuk_kapasitesi, NEW.max_kargo_kapasitesi_kg);
        ELSIF TG_OP = 'DELETE' THEN
            v_kayit_id := OLD.id;
            v_aciklama := format('Uçak silindi: %s (%s)', OLD.kuyruk_no, OLD.model);
        END IF;

    ELSIF TG_TABLE_NAME = 'havalimanlari' THEN
        IF TG_OP = 'INSERT' THEN
            v_kayit_id := NEW.id;
            v_aciklama := format('Yeni havalimanı eklendi: %s - %s (%s)', NEW.iata_kodu, NEW.ad, NEW.sehir);
        ELSIF TG_OP = 'UPDATE' THEN
            v_kayit_id := NEW.id;
            v_aciklama := format('Havalimanı güncellendi: %s - %s (%s)', NEW.iata_kodu, NEW.ad, NEW.sehir);
        ELSIF TG_OP = 'DELETE' THEN
            v_kayit_id := OLD.id;
            v_aciklama := format('Havalimanı silindi: %s - %s', OLD.iata_kodu, OLD.ad);
        END IF;
    END IF;

    IF v_kayit_id IS NOT NULL THEN
        INSERT INTO islem_loglari (tablo_adi, islem_tipi, kayit_id, aciklama, islem_yapan)
        VALUES (TG_TABLE_NAME, TG_OP, v_kayit_id, v_aciklama, v_islem_yapan);
    END IF;

    IF TG_OP = 'DELETE' THEN
        RETURN OLD;
    END IF;
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_log_ucuslar ON ucuslar;
CREATE TRIGGER trg_log_ucuslar
AFTER INSERT OR UPDATE OR DELETE ON ucuslar
FOR EACH ROW EXECUTE FUNCTION fn_islem_logla();

DROP TRIGGER IF EXISTS trg_log_biletler ON biletler;
CREATE TRIGGER trg_log_biletler
AFTER INSERT OR UPDATE OR DELETE ON biletler
FOR EACH ROW EXECUTE FUNCTION fn_islem_logla();

DROP TRIGGER IF EXISTS trg_log_bagajlar ON bagajlar;
CREATE TRIGGER trg_log_bagajlar
AFTER INSERT OR UPDATE OR DELETE ON bagajlar
FOR EACH ROW EXECUTE FUNCTION fn_islem_logla();

DROP TRIGGER IF EXISTS trg_log_kullanicilar ON kullanicilar;
CREATE TRIGGER trg_log_kullanicilar
AFTER INSERT OR UPDATE OR DELETE ON kullanicilar
FOR EACH ROW EXECUTE FUNCTION fn_islem_logla();

DROP TRIGGER IF EXISTS trg_log_yolcular ON yolcular;
CREATE TRIGGER trg_log_yolcular
AFTER INSERT OR UPDATE OR DELETE ON yolcular
FOR EACH ROW EXECUTE FUNCTION fn_islem_logla();

DROP TRIGGER IF EXISTS trg_log_ucaklar ON ucaklar;
CREATE TRIGGER trg_log_ucaklar
AFTER INSERT OR UPDATE OR DELETE ON ucaklar
FOR EACH ROW EXECUTE FUNCTION fn_islem_logla();

DROP TRIGGER IF EXISTS trg_log_havalimanlari ON havalimanlari;
CREATE TRIGGER trg_log_havalimanlari
AFTER INSERT OR UPDATE OR DELETE ON havalimanlari
FOR EACH ROW EXECUTE FUNCTION fn_islem_logla();
