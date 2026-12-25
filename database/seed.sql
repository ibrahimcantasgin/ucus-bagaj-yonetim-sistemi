-- =============================================================================
-- İç Hatlar Uçuş Operasyon ve Bagaj Yönetim Sistemi
-- Zengin Örnek Başlangıç Verileri (Seed Data — Tamamen Idempotent)
-- =============================================================================

-- 1. KULLANICILAR (3NF: Yolcuların ad-soyad bilgisi yolcular tablosunda tutulur)
INSERT INTO kullanicilar (kullanici_adi, sifre, ad_soyad, rol) VALUES
    ('admin',    '1234', 'Ahmet Yılmaz', 'KONTROL_GOREVLISI'),
    ('gorevli2', '1234', 'Selin Arslan', 'KONTROL_GOREVLISI'),
    ('yolcu1',   '1234', NULL,           'YOLCU'),
    ('yolcu2',   '1234', NULL,           'YOLCU'),
    ('yolcu3',   '1234', NULL,           'YOLCU'),
    ('yolcu4',   '1234', NULL,           'YOLCU'),
    ('yolcu5',   '1234', NULL,           'YOLCU'),
    ('yolcu6',   '1234', NULL,           'YOLCU')
ON CONFLICT (kullanici_adi) DO NOTHING;

-- 2. HAVALİMANLARI (17 Türkiye İç Hat Havalimanı)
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

-- 3. UÇAKLAR (7 Uçak — Büyük gövde + üst sınır testleri için küçük bölgesel uçaklar)
INSERT INTO ucaklar (kuyruk_no, model, koltuk_kapasitesi, max_kargo_kapasitesi_kg) VALUES
    ('TC-JRA', 'Boeing 737-800',   189, 2000.00),
    ('TC-JRB', 'Airbus A320',      180, 1800.00),
    ('TC-JRC', 'ATR 72',            70,  500.00),
    ('TC-JRD', 'Airbus A321neo',   220, 2400.00),
    ('TC-JRE', 'Boeing 737 MAX 8', 189, 2100.00),
    ('TC-JRF', 'Embraer E190',     100,  450.00),
    ('TC-JRG', 'Airbus A319',      144, 1200.00)
ON CONFLICT (kuyruk_no) DO NOTHING;

-- 4. UÇUŞLAR (10 Sefer — Tarihler 28, 29, 30, 31 Aralık 2026)
-- Mevcut eski tarihli seferler 28-31 Aralık 2026 tarihlerine bir kez otomatik güncellenir
INSERT INTO ucuslar (ucus_kodu, ucak_id, kalkis_havalimani_id, varis_havalimani_id, kalkis_zamani, varis_zamani, durum)
VALUES
    (
        'TK2104',
        (SELECT id FROM ucaklar WHERE kuyruk_no = 'TC-JRA'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'IST'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'ESB'),
        TIMESTAMP '2026-12-28 09:30:00',
        TIMESTAMP '2026-12-28 10:40:00',
        'AKTIF'
    ),
    (
        'TK2310',
        (SELECT id FROM ucaklar WHERE kuyruk_no = 'TC-JRB'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'IST'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'ADB'),
        TIMESTAMP '2026-12-28 13:15:00',
        TIMESTAMP '2026-12-28 14:30:00',
        'AKTIF'
    ),
    (
        'AJ4050',
        (SELECT id FROM ucaklar WHERE kuyruk_no = 'TC-JRC'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'ADB'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'DLM'),
        TIMESTAMP '2026-12-28 16:00:00',
        TIMESTAMP '2026-12-28 17:00:00',
        'AKTIF'
    ),
    (
        'PC2012',
        (SELECT id FROM ucaklar WHERE kuyruk_no = 'TC-JRA'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'ESB'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'AYT'),
        TIMESTAMP '2026-12-29 10:00:00',
        TIMESTAMP '2026-12-29 11:10:00',
        'PLANLANDI'
    ),
    (
        'PC2480',
        (SELECT id FROM ucaklar WHERE kuyruk_no = 'TC-JRF'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'IST'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'GZT'),
        TIMESTAMP '2026-12-29 14:20:00',
        TIMESTAMP '2026-12-29 16:05:00',
        'AKTIF'
    ),
    (
        'TK2540',
        (SELECT id FROM ucaklar WHERE kuyruk_no = 'TC-JRD'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'SAW'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'COV'),
        TIMESTAMP '2026-12-29 18:30:00',
        TIMESTAMP '2026-12-29 20:05:00',
        'PLANLANDI'
    ),
    (
        'VF3120',
        (SELECT id FROM ucaklar WHERE kuyruk_no = 'TC-JRC'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'GZT'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'ESB'),
        TIMESTAMP '2026-12-30 08:45:00',
        TIMESTAMP '2026-12-30 10:05:00',
        'AKTIF'
    ),
    (
        'TK2618',
        (SELECT id FROM ucaklar WHERE kuyruk_no = 'TC-JRE'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'IST'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'GNY'),
        TIMESTAMP '2026-12-30 12:10:00',
        TIMESTAMP '2026-12-30 14:05:00',
        'PLANLANDI'
    ),
    (
        'PC2790',
        (SELECT id FROM ucaklar WHERE kuyruk_no = 'TC-JRG'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'ESB'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'ASR'),
        TIMESTAMP '2026-12-31 11:00:00',
        TIMESTAMP '2026-12-31 11:55:00',
        'PLANLANDI'
    ),
    (
        'TK2890',
        (SELECT id FROM ucaklar WHERE kuyruk_no = 'TC-JRD'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'IST'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'TZX'),
        TIMESTAMP '2026-12-31 15:40:00',
        TIMESTAMP '2026-12-31 17:25:00',
        'AKTIF'
    )
ON CONFLICT (ucus_kodu) DO UPDATE
SET kalkis_zamani = EXCLUDED.kalkis_zamani,
    varis_zamani  = EXCLUDED.varis_zamani
WHERE ucuslar.kalkis_zamani < TIMESTAMP '2026-12-28 00:00:00';

-- 5. YOLCULAR (9 Yolcu: 6 hesaba bağlı + 3 gişe/hesapsız yolcu)
INSERT INTO yolcular (kullanici_id, tc_kimlik_no, ad, soyad, telefon, email)
VALUES
    ((SELECT id FROM kullanicilar WHERE kullanici_adi = 'yolcu1'), '12345678901', 'Ayşe',   'Demir',   '0532 111 22 33', 'ayse.demir@ornek.com'),
    ((SELECT id FROM kullanicilar WHERE kullanici_adi = 'yolcu2'), '23456789012', 'Mehmet', 'Kaya',    '0533 222 33 44', 'mehmet.kaya@ornek.com'),
    (NULL,                                                         '34567890123', 'Zeynep', 'Çelik',   '0535 333 44 55', 'zeynep.celik@ornek.com'),
    ((SELECT id FROM kullanicilar WHERE kullanici_adi = 'yolcu3'), '45678901234', 'Caner',  'Öztürk',  '0536 444 55 66', 'caner.ozturk@ornek.com'),
    ((SELECT id FROM kullanicilar WHERE kullanici_adi = 'yolcu4'), '56789012345', 'Elif',   'Şahin',   '0537 555 66 77', 'elif.sahin@ornek.com'),
    ((SELECT id FROM kullanicilar WHERE kullanici_adi = 'yolcu5'), '67890123456', 'Burak',  'Yıldız',  '0538 666 77 88', 'burak.yildiz@ornek.com'),
    ((SELECT id FROM kullanicilar WHERE kullanici_adi = 'yolcu6'), '78901234567', 'Deniz',  'Karahan', '0539 777 88 99', 'deniz.karahan@ornek.com'),
    (NULL,                                                         '89012345678', 'Fatma',  'Aksoy',   '0541 888 99 00', 'fatma.aksoy@ornek.com'),
    (NULL,                                                         '90123456789', 'Emre',   'Koç',     '0542 999 00 11', 'emre.koc@ornek.com')
ON CONFLICT (tc_kimlik_no) DO NOTHING;

-- 6. BİLETLER (16 Bilet — PNR veya aktif koltuk çakışması varsa güvenle atlar)
INSERT INTO biletler (pnr_kodu, ucus_id, yolcu_id, koltuk_no, bilet_durumu)
SELECT v.pnr, u.id, y.id, v.koltuk, 'ONAYLI'
FROM (VALUES
    ('PNR1001', 'TK2104', '12345678901', '12A'),
    ('PNR1002', 'TK2310', '12345678901', '8C'),
    ('PNR1003', 'TK2104', '23456789012', '14B'),
    ('PNR1004', 'AJ4050', '23456789012', '4A'),
    ('PNR1005', 'PC2012', '34567890123', '18F'),
    ('PNR1006', 'AJ4050', '45678901234', '5B'),
    ('PNR1007', 'AJ4050', '56789012345', '6C'),
    ('PNR1008', 'PC2480', '67890123456', '3A'),
    ('PNR1009', 'PC2480', '78901234567', '3B'),
    ('PNR1010', 'PC2480', '89012345678', '7D'),
    ('PNR1011', 'VF3120', '90123456789', '2A'),
    ('PNR1012', 'VF3120', '45678901234', '2B'),
    ('PNR1013', 'TK2540', '56789012345', '11A'),
    ('PNR1014', 'TK2618', '12345678901', '9D'),
    ('PNR1015', 'PC2790', '67890123456', '15C'),
    ('PNR1016', 'TK2890', '78901234567', '10F')
) AS v(pnr, ucus_kodu, tc, koltuk)
INNER JOIN ucuslar u ON u.ucus_kodu = v.ucus_kodu
INNER JOIN yolcular y ON y.tc_kimlik_no = v.tc
WHERE NOT EXISTS (SELECT 1 FROM biletler b WHERE b.pnr_kodu = v.pnr)
  AND NOT EXISTS (
      SELECT 1 FROM biletler b
      WHERE b.ucus_id = u.id AND b.koltuk_no = v.koltuk AND b.bilet_durumu = 'ONAYLI'
  );

-- 7. BAGAJLAR (18 Bagaj — Trigger çalışarak ucuslar.mevcut_kargo_yuku_kg alanını otomatik günceller)
-- Kapasite üst sınır demo örnekleri:
--   * PC2480 (IST->GZT, TC-JRF max 450 kg): 180 + 155 + 115 = 450.00 kg (%100 TAM DOLU — 0 kg kalan!)
--   * AJ4050 (ADB->DLM, TC-JRC max 500 kg):  32 + 240 + 218 = 490.00 kg (%98 DOLU — 10 kg kalan!)
--   * VF3120 (GZT->ESB, TC-JRC max 500 kg): 260 + 220       = 480.00 kg (%96 DOLU — 20 kg kalan!)
INSERT INTO bagajlar (bilet_id, bagaj_etiket_no, agirlik_kg, bagaj_tipi, durum)
SELECT b.id, v.etiket, v.agirlik, v.tip, v.durum
FROM (VALUES
    ('PNR1001', 'BGJ-2026-0001',  18.50::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    ('PNR1001', 'BGJ-2026-0002',   7.50::NUMERIC, 'KABIN',      'TESLIM_ALINDI'),
    ('PNR1002', 'BGJ-2026-0003',  22.00::NUMERIC, 'KABIN_DISI', 'TESLIM_ALINDI'),
    ('PNR1003', 'BGJ-2026-0004',  25.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    ('PNR1004', 'BGJ-2026-0005',  32.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR1005', 'BGJ-2026-0006',  15.00::NUMERIC, 'KABIN_DISI', 'TESLIM_ALINDI'),
    ('PNR1006', 'BGJ-2026-0007', 240.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR1007', 'BGJ-2026-0008', 218.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR1008', 'BGJ-2026-0009', 180.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR1009', 'BGJ-2026-0010', 155.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR1010', 'BGJ-2026-0011', 115.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    ('PNR1011', 'BGJ-2026-0012', 260.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR1012', 'BGJ-2026-0013', 220.00::NUMERIC, 'OZEL_KARGO', 'TESLIM_ALINDI'),
    ('PNR1013', 'BGJ-2026-0014',  28.50::NUMERIC, 'KABIN_DISI', 'TESLIM_ALINDI'),
    ('PNR1013', 'BGJ-2026-0015',   8.00::NUMERIC, 'KABIN',      'TESLIM_ALINDI'),
    ('PNR1014', 'BGJ-2026-0016',  24.00::NUMERIC, 'KABIN_DISI', 'TESLIM_ALINDI'),
    ('PNR1015', 'BGJ-2026-0017',  19.50::NUMERIC, 'KABIN_DISI', 'TESLIM_ALINDI'),
    ('PNR1016', 'BGJ-2026-0018',  35.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI')
) AS v(pnr, etiket, agirlik, tip, durum)
INNER JOIN biletler b ON b.pnr_kodu = v.pnr
WHERE b.bilet_durumu = 'ONAYLI'
  AND NOT EXISTS (SELECT 1 FROM bagajlar bg WHERE bg.bagaj_etiket_no = v.etiket);
