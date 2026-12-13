-- =============================================================================
-- İç Hatlar Uçuş Operasyon ve Bagaj Yönetim Sistemi
-- Veritabanı Şeması (3NF Normalizasyon, Trigger ve Stored Procedure)
-- =============================================================================

-- 1. KULLANICILAR TABLOSU
CREATE TABLE IF NOT EXISTS kullanicilar (
    id SERIAL PRIMARY KEY,
    kullanici_adi VARCHAR(50) UNIQUE NOT NULL,
    sifre VARCHAR(100) NOT NULL,
    ad_soyad VARCHAR(100) NOT NULL,
    rol VARCHAR(30) NOT NULL CHECK (rol IN ('KONTROL_GOREVLISI', 'YOLCU')),
    olusturma_tarihi TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 2. HAVALİMANLARI TABLOSU (3NF: Şehir bilgisi uçuş tablosundan ayrılmıştır)
CREATE TABLE IF NOT EXISTS havalimanlari (
    id SERIAL PRIMARY KEY,
    iata_kodu VARCHAR(3) UNIQUE NOT NULL,
    ad VARCHAR(100) NOT NULL,
    sehir VARCHAR(60) NOT NULL
);

-- 3. UÇAKLAR TABLOSU (3NF: Fiziksel kapasite bilgileri uçak düzeyinde tutulur)
CREATE TABLE IF NOT EXISTS ucaklar (
    id SERIAL PRIMARY KEY,
    kuyruk_no VARCHAR(20) UNIQUE NOT NULL,
    model VARCHAR(60) NOT NULL,
    koltuk_kapasitesi INT NOT NULL CHECK (koltuk_kapasitesi > 0),
    max_kargo_kapasitesi_kg NUMERIC(10,2) NOT NULL CHECK (max_kargo_kapasitesi_kg > 0)
);

-- 4. UÇUŞLAR TABLOSU (Anlık kargo yükü sefer bazlı burada tutulur)
CREATE TABLE IF NOT EXISTS ucuslar (
    id SERIAL PRIMARY KEY,
    ucus_kodu VARCHAR(20) UNIQUE NOT NULL,
    ucak_id INT NOT NULL REFERENCES ucaklar(id) ON DELETE RESTRICT,
    kalkis_havalimani_id INT NOT NULL REFERENCES havalimanlari(id) ON DELETE RESTRICT,
    varis_havalimani_id INT NOT NULL REFERENCES havalimanlari(id) ON DELETE RESTRICT,
    kalkis_zamani TIMESTAMP NOT NULL,
    varis_zamani TIMESTAMP NOT NULL,
    mevcut_kargo_yuku_kg NUMERIC(10,2) NOT NULL DEFAULT 0 CHECK (mevcut_kargo_yuku_kg >= 0),
    durum VARCHAR(20) NOT NULL DEFAULT 'PLANLANDI' CHECK (durum IN ('PLANLANDI', 'AKTIF', 'TAMAMLANDI', 'IPTAL')),
    CONSTRAINT chk_farkli_havalimani CHECK (kalkis_havalimani_id <> varis_havalimani_id),
    CONSTRAINT chk_zaman_sirasi CHECK (varis_zamani > kalkis_zamani)
);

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

-- 6. BİLETLER TABLOSU (Yolcu ve Uçuş arasındaki N:M ilişkiyi çözen tablo)
CREATE TABLE IF NOT EXISTS biletler (
    id SERIAL PRIMARY KEY,
    pnr_kodu VARCHAR(10) UNIQUE NOT NULL,
    ucus_id INT NOT NULL REFERENCES ucuslar(id) ON DELETE CASCADE,
    yolcu_id INT NOT NULL REFERENCES yolcular(id) ON DELETE CASCADE,
    koltuk_no VARCHAR(5) NOT NULL,
    bilet_durumu VARCHAR(20) NOT NULL DEFAULT 'ONAYLI' CHECK (bilet_durumu IN ('ONAYLI', 'IPTAL')),
    CONSTRAINT uq_ucus_koltuk UNIQUE (ucus_id, koltuk_no)
);

-- 7. BAGAJLAR TABLOSU (Bileti olmayan yolcuya bagaj eklenmesini engeller)
CREATE TABLE IF NOT EXISTS bagajlar (
    id SERIAL PRIMARY KEY,
    bilet_id INT NOT NULL REFERENCES biletler(id) ON DELETE CASCADE,
    bagaj_etiket_no VARCHAR(20) UNIQUE NOT NULL,
    agirlik_kg NUMERIC(8,2) NOT NULL CHECK (agirlik_kg > 0),
    bagaj_tipi VARCHAR(20) NOT NULL DEFAULT 'KABIN_DISI' CHECK (bagaj_tipi IN ('KABIN', 'KABIN_DISI', 'OZEL_KARGO')),
    durum VARCHAR(20) NOT NULL DEFAULT 'TESLIM_ALINDI' CHECK (durum IN ('TESLIM_ALINDI', 'YUKLENDI', 'TESLIM_EDILDI'))
);

-- =============================================================================
-- TRIGGER: INSERT, UPDATE ve DELETE Tam Tutarlılığı
-- =============================================================================
CREATE OR REPLACE FUNCTION fn_bagaj_kargo_yuku_guncelle()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_ucus_id INT;
    v_eski_ucus_id INT;
    v_yeni_ucus_id INT;
BEGIN
    IF TG_OP = 'INSERT' THEN
        SELECT ucus_id INTO v_ucus_id
        FROM biletler
        WHERE id = NEW.bilet_id;

        IF v_ucus_id IS NOT NULL THEN
            UPDATE ucuslar
            SET mevcut_kargo_yuku_kg = mevcut_kargo_yuku_kg + NEW.agirlik_kg
            WHERE id = v_ucus_id;
        END IF;

        RETURN NEW;

    ELSIF TG_OP = 'DELETE' THEN
        SELECT ucus_id INTO v_ucus_id
        FROM biletler
        WHERE id = OLD.bilet_id;

        IF v_ucus_id IS NOT NULL THEN
            UPDATE ucuslar
            SET mevcut_kargo_yuku_kg = GREATEST(0, mevcut_kargo_yuku_kg - OLD.agirlik_kg)
            WHERE id = v_ucus_id;
        END IF;

        RETURN OLD;

    ELSIF TG_OP = 'UPDATE' THEN
        IF OLD.bilet_id = NEW.bilet_id THEN
            SELECT ucus_id INTO v_ucus_id
            FROM biletler
            WHERE id = NEW.bilet_id;

            IF v_ucus_id IS NOT NULL THEN
                UPDATE ucuslar
                SET mevcut_kargo_yuku_kg = GREATEST(0, mevcut_kargo_yuku_kg + (NEW.agirlik_kg - OLD.agirlik_kg))
                WHERE id = v_ucus_id;
            END IF;
        ELSE
            SELECT ucus_id INTO v_eski_ucus_id
            FROM biletler
            WHERE id = OLD.bilet_id;

            SELECT ucus_id INTO v_yeni_ucus_id
            FROM biletler
            WHERE id = NEW.bilet_id;

            IF v_eski_ucus_id IS NOT NULL AND v_eski_ucus_id = v_yeni_ucus_id THEN
                UPDATE ucuslar
                SET mevcut_kargo_yuku_kg = GREATEST(0, mevcut_kargo_yuku_kg + (NEW.agirlik_kg - OLD.agirlik_kg))
                WHERE id = v_yeni_ucus_id;
            ELSE
                IF v_eski_ucus_id IS NOT NULL THEN
                    UPDATE ucuslar
                    SET mevcut_kargo_yuku_kg = GREATEST(0, mevcut_kargo_yuku_kg - OLD.agirlik_kg)
                    WHERE id = v_eski_ucus_id;
                END IF;

                IF v_yeni_ucus_id IS NOT NULL THEN
                    UPDATE ucuslar
                    SET mevcut_kargo_yuku_kg = mevcut_kargo_yuku_kg + NEW.agirlik_kg
                    WHERE id = v_yeni_ucus_id;
                END IF;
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
FOR EACH ROW
EXECUTE FUNCTION fn_bagaj_kargo_yuku_guncelle();

-- =============================================================================
-- STORED PROCEDURE: Ağırlık ve Kargo Kapasite Kontrolü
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
BEGIN
    SELECT u.mevcut_kargo_yuku_kg, a.max_kargo_kapasitesi_kg
    INTO v_mevcut_yuk, v_max_kapasite
    FROM ucuslar u
    INNER JOIN ucaklar a ON u.ucak_id = a.id
    WHERE u.id = p_ucus_id;

    IF NOT FOUND THEN
        p_onay := FALSE;
        p_kalan_kapasite := 0;
        p_mesaj := 'Uçuş bulunamadı.';
        RETURN;
    END IF;

    IF p_eklenecek_agirlik IS NULL THEN
        p_onay := FALSE;
        p_kalan_kapasite := v_max_kapasite - v_mevcut_yuk;
        p_mesaj := 'HATA: Geçersiz ağırlık değeri.';
        RETURN;
    END IF;

    IF (v_mevcut_yuk + p_eklenecek_agirlik) <= v_max_kapasite THEN
        p_onay := TRUE;
        p_kalan_kapasite := v_max_kapasite - (v_mevcut_yuk + p_eklenecek_agirlik);
        p_mesaj := 'Kapasite uygun. Bagaj eklenebilir.';
    ELSE
        p_onay := FALSE;
        p_kalan_kapasite := v_max_kapasite - v_mevcut_yuk;
        p_mesaj := 'HATA: Uçağın maksimum kargo kapasitesi aşılıyor!';
    END IF;
END;
$$;
