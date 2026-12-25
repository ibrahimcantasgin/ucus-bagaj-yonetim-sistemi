-- =============================================================================
-- İç Hatlar Uçuş Operasyon ve Bagaj Yönetim Sistemi
-- Örnek Başlangıç Verileri (Seed Data)
-- =============================================================================

-- 1. KULLANICILAR (3NF: Yolcuların ad-soyad bilgisi yolcular tablosunda tutulur)
INSERT INTO kullanicilar (kullanici_adi, sifre, ad_soyad, rol) VALUES
    ('admin', '1234', 'Ahmet Yılmaz', 'KONTROL_GOREVLISI'),
    ('yolcu1', '1234', NULL, 'YOLCU'),
    ('yolcu2', '1234', NULL, 'YOLCU')
ON CONFLICT (kullanici_adi) DO NOTHING;

-- 2. HAVALİMANLARI
INSERT INTO havalimanlari (iata_kodu, ad, sehir) VALUES
    ('IST', 'İstanbul Havalimanı', 'İstanbul'),
    ('SAW', 'Sabiha Gökçen Havalimanı', 'İstanbul'),
    ('ESB', 'Ankara Esenboğa Havalimanı', 'Ankara'),
    ('ADB', 'İzmir Adnan Menderes Havalimanı', 'İzmir'),
    ('AYT', 'Antalya Havalimanı', 'Antalya'),
    ('DLM', 'Dalaman Havalimanı', 'Muğla'),
    ('BJV', 'Milas-Bodrum Havalimanı', 'Muğla'),
    ('GZT', 'Gaziantep Havalimanı', 'Gaziantep'),
    ('COV', 'Çukurova Uluslararası Havalimanı', 'Adana'),
    ('GNY', 'Şanlıurfa GAP Havalimanı', 'Şanlıurfa'),
    ('ASR', 'Kayseri Erkilet Havalimanı', 'Kayseri'),
    ('TZX', 'Trabzon Havalimanı', 'Trabzon'),
    ('DIY', 'Diyarbakır Havalimanı', 'Diyarbakır'),
    ('SZF', 'Samsun Çarşamba Havalimanı', 'Samsun'),
    ('ERZ', 'Erzurum Havalimanı', 'Erzurum'),
    ('KYA', 'Konya Havalimanı', 'Konya'),
    ('VAN', 'Van Ferit Melen Havalimanı', 'Van')
ON CONFLICT (iata_kodu) DO NOTHING;

-- 3. UÇAKLAR
INSERT INTO ucaklar (kuyruk_no, model, koltuk_kapasitesi, max_kargo_kapasitesi_kg) VALUES
    ('TC-JRA', 'Boeing 737-800', 189, 2000.00),
    ('TC-JRB', 'Airbus A320', 180, 1800.00),
    ('TC-JRC', 'ATR 72', 70, 500.00)
ON CONFLICT (kuyruk_no) DO NOTHING;

-- 4. UÇUŞLAR
INSERT INTO ucuslar (ucus_kodu, ucak_id, kalkis_havalimani_id, varis_havalimani_id, kalkis_zamani, varis_zamani, durum)
VALUES
    (
        'TK2104',
        (SELECT id FROM ucaklar WHERE kuyruk_no = 'TC-JRA'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'IST'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'ESB'),
        CURRENT_TIMESTAMP + INTERVAL '2 hours',
        CURRENT_TIMESTAMP + INTERVAL '3 hours 10 minutes',
        'AKTIF'
    ),
    (
        'TK2310',
        (SELECT id FROM ucaklar WHERE kuyruk_no = 'TC-JRB'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'IST'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'ADB'),
        CURRENT_TIMESTAMP + INTERVAL '4 hours',
        CURRENT_TIMESTAMP + INTERVAL '5 hours 15 minutes',
        'PLANLANDI'
    ),
    (
        'PC2012',
        (SELECT id FROM ucaklar WHERE kuyruk_no = 'TC-JRA'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'ESB'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'AYT'),
        CURRENT_TIMESTAMP + INTERVAL '6 hours',
        CURRENT_TIMESTAMP + INTERVAL '7 hours 10 minutes',
        'PLANLANDI'
    ),
    (
        'AJ4050',
        (SELECT id FROM ucaklar WHERE kuyruk_no = 'TC-JRC'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'ADB'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'DLM'),
        CURRENT_TIMESTAMP + INTERVAL '8 hours',
        CURRENT_TIMESTAMP + INTERVAL '9 hours',
        'AKTIF'
    )
ON CONFLICT (ucus_kodu) DO NOTHING;

-- 5. YOLCULAR
INSERT INTO yolcular (kullanici_id, tc_kimlik_no, ad, soyad, telefon, email)
VALUES
    (
        (SELECT id FROM kullanicilar WHERE kullanici_adi = 'yolcu1'),
        '12345678901',
        'Ayşe',
        'Demir',
        '0532 111 22 33',
        'ayse.demir@ornek.com'
    ),
    (
        (SELECT id FROM kullanicilar WHERE kullanici_adi = 'yolcu2'),
        '23456789012',
        'Mehmet',
        'Kaya',
        '0533 222 33 44',
        'mehmet.kaya@ornek.com'
    ),
    (
        NULL,
        '34567890123',
        'Zeynep',
        'Çelik',
        '0535 333 44 55',
        'zeynep.celik@ornek.com'
    )
ON CONFLICT (tc_kimlik_no) DO NOTHING;

-- 6. BİLETLER
INSERT INTO biletler (pnr_kodu, ucus_id, yolcu_id, koltuk_no, bilet_durumu)
VALUES
    (
        'PNR1001',
        (SELECT id FROM ucuslar WHERE ucus_kodu = 'TK2104'),
        (SELECT id FROM yolcular WHERE tc_kimlik_no = '12345678901'),
        '12A',
        'ONAYLI'
    ),
    (
        'PNR1002',
        (SELECT id FROM ucuslar WHERE ucus_kodu = 'TK2310'),
        (SELECT id FROM yolcular WHERE tc_kimlik_no = '12345678901'),
        '8C',
        'ONAYLI'
    ),
    (
        'PNR1003',
        (SELECT id FROM ucuslar WHERE ucus_kodu = 'TK2104'),
        (SELECT id FROM yolcular WHERE tc_kimlik_no = '23456789012'),
        '14B',
        'ONAYLI'
    ),
    (
        'PNR1004',
        (SELECT id FROM ucuslar WHERE ucus_kodu = 'AJ4050'),
        (SELECT id FROM yolcular WHERE tc_kimlik_no = '23456789012'),
        '4A',
        'ONAYLI'
    ),
    (
        'PNR1005',
        (SELECT id FROM ucuslar WHERE ucus_kodu = 'PC2012'),
        (SELECT id FROM yolcular WHERE tc_kimlik_no = '34567890123'),
        '18F',
        'ONAYLI'
    )
ON CONFLICT (pnr_kodu) DO NOTHING;

-- 7. BAGAJLAR (Trigger çalışarak ucuslar.mevcut_kargo_yuku_kg alanını otomatik günceller)
INSERT INTO bagajlar (bilet_id, bagaj_etiket_no, agirlik_kg, bagaj_tipi, durum)
VALUES
    (
        (SELECT id FROM biletler WHERE pnr_kodu = 'PNR1001'),
        'BGJ-2026-0001',
        18.50,
        'KABIN_DISI',
        'YUKLENDI'
    ),
    (
        (SELECT id FROM biletler WHERE pnr_kodu = 'PNR1001'),
        'BGJ-2026-0002',
        7.50,
        'KABIN',
        'TESLIM_ALINDI'
    ),
    (
        (SELECT id FROM biletler WHERE pnr_kodu = 'PNR1002'),
        'BGJ-2026-0003',
        22.00,
        'KABIN_DISI',
        'TESLIM_ALINDI'
    ),
    (
        (SELECT id FROM biletler WHERE pnr_kodu = 'PNR1003'),
        'BGJ-2026-0004',
        25.00,
        'KABIN_DISI',
        'YUKLENDI'
    ),
    (
        (SELECT id FROM biletler WHERE pnr_kodu = 'PNR1004'),
        'BGJ-2026-0005',
        32.00,
        'OZEL_KARGO',
        'TESLIM_ALINDI'
    ),
    (
        (SELECT id FROM biletler WHERE pnr_kodu = 'PNR1005'),
        'BGJ-2026-0006',
        15.00,
        'KABIN_DISI',
        'TESLIM_ALINDI'
    )
ON CONFLICT (bagaj_etiket_no) DO NOTHING;
