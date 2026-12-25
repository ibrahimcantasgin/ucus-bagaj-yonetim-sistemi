-- =============================================================================
-- Uluslararası Uçuş Operasyon ve Bagaj Yönetim Sistemi
-- Zengin Örnek Başlangıç Verileri (Yurtdışı Uçuşlar, 28-31 Aralık 2026,
-- 1000'erli Fiyatlar, Tüm %30 / %20 / %0 İndirim ve Üst Sınır Senaryoları)
-- =============================================================================

-- Eski iç hat demo seferleri varsa bir kez temizleyip yurtdışı seferlere geçiş yap
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM ucuslar WHERE ucus_kodu = 'TK1981') THEN
        DELETE FROM ucuslar
        WHERE ucus_kodu IN (
            'TK2104', 'TK2310', 'PC2012', 'AJ4050', 'PC2480',
            'TK2540', 'VF3120', 'TK2618', 'PC2790', 'TK2890'
        );
    END IF;
END $$;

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

-- 2. HAVALİMANLARI (Türkiye Kalkış Merkezleri + Uluslararası Varış Havalimanları)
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
    ('VAN', 'Van Ferit Melen Havalimanı', 'Van'),
    -- Uluslararası Havalimanları
    ('LHR', 'London Heathrow Airport', 'Londra (İngiltere)'),
    ('CDG', 'Paris Charles de Gaulle Airport', 'Paris (Fransa)'),
    ('FRA', 'Frankfurt Airport', 'Frankfurt (Almanya)'),
    ('AMS', 'Amsterdam Schiphol Airport', 'Amsterdam (Hollanda)'),
    ('FCO', 'Roma Fiumicino Airport', 'Roma (İtalya)'),
    ('VIE', 'Vienna International Airport', 'Viyana (Avusturya)'),
    ('MUC', 'Munich Airport', 'Münih (Almanya)'),
    ('DXB', 'Dubai International Airport', 'Dubai (BAE)'),
    ('MAD', 'Adolfo Suárez Madrid-Barajas', 'Madrid (İspanya)'),
    ('JFK', 'John F. Kennedy International', 'New York (ABD)')
ON CONFLICT (iata_kodu) DO NOTHING;

-- 3. UÇAKLAR (Büyük gövdeli uçaklar + %50 yolcu / %100 kargo indirim senaryoları için VIP jetler)
INSERT INTO ucaklar (kuyruk_no, model, koltuk_kapasitesi, max_kargo_kapasitesi_kg) VALUES
    ('TC-JRA', 'Boeing 737-800',    189, 2000.00),
    ('TC-JRB', 'Airbus A320',       180, 1800.00),
    ('TC-JRC', 'ATR 72 Cargo',       70,  500.00),
    ('TC-JRD', 'Airbus A321neo',    220, 2400.00),
    ('TC-JRE', 'Boeing 737 MAX 8',  189, 2100.00),
    ('TC-JRF', 'Embraer E190',      100,  450.00),
    ('TC-JRG', 'Airbus A319',       144, 1200.00),
    ('TC-JRH', 'Bombardier Global',   6, 1200.00),
    ('TC-JRI', 'Gulfstream G650',     6,  450.00),
    ('TC-JRJ', 'Cessna Citation X',   6,  500.00)
ON CONFLICT (kuyruk_no) DO NOTHING;

-- 4. YURTDIŞI UÇUŞLAR (10 Uluslararası Sefer — 28, 29, 30, 31 Aralık 2026 — 1000'erli Fiyatlar)
-- İndirim Test Senaryoları:
--   * %30 İndirim (Kargo <%50 VE Yolcu <%50): TK1981 (5000->3500), TK1821 (4000->2800), TK0760 (6000->4200), TK1857 (5000->3500), TK0001 (10000->7000)
--   * %20 İndirim (Sadece Yolcu <%50, Kargo >=%50): TK1587 (4000->3200, 490/500 kg %98!), VF5020 (4000->3200, 480/500 kg %96!)
--   * %20 İndirim (Sadece Kargo <%50, Yolcu >=%50): PC1143 (3000->2400, 4/6 koltuk %66.7!)
--   * %0  İndirim (Hem Kargo >=%50 HEM Yolcu >=%50): PC1271 (3000->3000, 4/6 koltuk %66.7, 320/500 kg %64!), TK1865 (3000->3000, 4/6 koltuk, 450/450 kg %100!)
INSERT INTO ucuslar (ucus_kodu, ucak_id, kalkis_havalimani_id, varis_havalimani_id, kalkis_zamani, varis_zamani, bilet_fiyati, durum)
VALUES
    (
        'TK1981',
        (SELECT id FROM ucaklar WHERE kuyruk_no = 'TC-JRA'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'IST'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'LHR'),
        TIMESTAMP '2026-12-28 09:30:00',
        TIMESTAMP '2026-12-28 13:35:00',
        5000.00,
        'AKTIF'
    ),
    (
        'TK1821',
        (SELECT id FROM ucaklar WHERE kuyruk_no = 'TC-JRB'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'IST'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'CDG'),
        TIMESTAMP '2026-12-28 13:15:00',
        TIMESTAMP '2026-12-28 16:50:00',
        4000.00,
        'AKTIF'
    ),
    (
        'TK1587',
        (SELECT id FROM ucaklar WHERE kuyruk_no = 'TC-JRC'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'IST'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'FRA'),
        TIMESTAMP '2026-12-28 16:40:00',
        TIMESTAMP '2026-12-28 19:55:00',
        4000.00,
        'AKTIF'
    ),
    (
        'PC1143',
        (SELECT id FROM ucaklar WHERE kuyruk_no = 'TC-JRH'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'SAW'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'AMS'),
        TIMESTAMP '2026-12-29 10:00:00',
        TIMESTAMP '2026-12-29 13:40:00',
        3000.00,
        'AKTIF'
    ),
    (
        'TK1865',
        (SELECT id FROM ucaklar WHERE kuyruk_no = 'TC-JRI'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'IST'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'FCO'),
        TIMESTAMP '2026-12-29 14:20:00',
        TIMESTAMP '2026-12-29 17:00:00',
        3000.00,
        'AKTIF'
    ),
    (
        'PC1271',
        (SELECT id FROM ucaklar WHERE kuyruk_no = 'TC-JRJ'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'ESB'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'VIE'),
        TIMESTAMP '2026-12-29 18:10:00',
        TIMESTAMP '2026-12-29 20:45:00',
        3000.00,
        'PLANLANDI'
    ),
    (
        'VF5020',
        (SELECT id FROM ucaklar WHERE kuyruk_no = 'TC-JRC'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'GZT'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'MUC'),
        TIMESTAMP '2026-12-30 08:45:00',
        TIMESTAMP '2026-12-30 12:15:00',
        4000.00,
        'AKTIF'
    ),
    (
        'TK0760',
        (SELECT id FROM ucaklar WHERE kuyruk_no = 'TC-JRD'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'IST'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'DXB'),
        TIMESTAMP '2026-12-30 12:30:00',
        TIMESTAMP '2026-12-30 17:00:00',
        6000.00,
        'PLANLANDI'
    ),
    (
        'TK1857',
        (SELECT id FROM ucaklar WHERE kuyruk_no = 'TC-JRE'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'IST'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'MAD'),
        TIMESTAMP '2026-12-31 11:00:00',
        TIMESTAMP '2026-12-31 15:25:00',
        5000.00,
        'PLANLANDI'
    ),
    (
        'TK0001',
        (SELECT id FROM ucaklar WHERE kuyruk_no = 'TC-JRD'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'IST'),
        (SELECT id FROM havalimanlari WHERE iata_kodu = 'JFK'),
        TIMESTAMP '2026-12-31 15:40:00',
        TIMESTAMP '2026-12-31 23:55:00',
        10000.00,
        'AKTIF'
    )
ON CONFLICT (ucus_kodu) DO NOTHING;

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

-- 6. BİLETLER (Her yolcu en fazla 100 kg beyan edebilir! 40-60:+2000, 60-80:+4000, 80-100:+6000 TL)
INSERT INTO biletler (pnr_kodu, ucus_id, yolcu_id, koltuk_no, bilet_durumu, beyan_bagaj_kg)
SELECT v.pnr, u.id, y.id, v.koltuk, 'ONAYLI', v.beyan
FROM (VALUES
    -- TK1981 (IST->LHR, 5000 TL, 2/189 yolcu, 93/2000 kg -> %30 indirim; 40 kg +0 TL ve 55 kg +2000 TL!)
    ('PNR2001', 'TK1981', '12345678901', '12A',  40.00::NUMERIC),
    ('PNR2002', 'TK1981', '23456789012', '12B',  55.00::NUMERIC),
    -- TK1821 (IST->CDG, 4000 TL -> %30 indirim, 40 kg +0 TL)
    ('PNR2003', 'TK1821', '12345678901', '8C',   40.00::NUMERIC),
    -- TK1587 (IST->FRA, 4000 TL, 5/70 yolcu <%50, 490/500 kg %98 -> yeni bilette %20 indirim + 10 kg kalan!)
    ('PNR2004', 'TK1587', '23456789012', '4A',  100.00::NUMERIC),
    ('PNR2005', 'TK1587', '45678901234', '5B',  100.00::NUMERIC),
    ('PNR2006', 'TK1587', '56789012345', '6C',  100.00::NUMERIC),
    ('PNR2024', 'TK1587', '67890123456', '7A',  100.00::NUMERIC),
    ('PNR2025', 'TK1587', '78901234567', '7B',   90.00::NUMERIC),
    -- PC1143 (SAW->AMS, 3000 TL, 4/6 yolcu %66.7, 110/1200 kg -> yeni bilette %20 indirim!)
    ('PNR2007', 'PC1143', '12345678901', '1A',   30.00::NUMERIC),
    ('PNR2008', 'PC1143', '34567890123', '1B',   30.00::NUMERIC),
    ('PNR2009', 'PC1143', '67890123456', '2A',   25.00::NUMERIC),
    ('PNR2010', 'PC1143', '78901234567', '2B',   30.00::NUMERIC),
    -- TK1865 (IST->FCO, 3000 TL, 5/6 yolcu %83.3, 450/450 kg %100 TAM DOLU -> %0 indirim + 0 kg kalan!)
    ('PNR2011', 'TK1865', '67890123456', '1A',   95.00::NUMERIC),
    ('PNR2012', 'TK1865', '78901234567', '1B',   95.00::NUMERIC),
    ('PNR2013', 'TK1865', '89012345678', '2A',   90.00::NUMERIC),
    ('PNR2014', 'TK1865', '90123456789', '2B',   85.00::NUMERIC),
    ('PNR2026', 'TK1865', '34567890123', '3A',   85.00::NUMERIC),
    -- PC1271 (ESB->VIE, 3000 TL, 4/6 yolcu %66.7, 320/500 kg %64 -> %0 indirim + 180 kg kalan!)
    ('PNR2015', 'PC1271', '34567890123', '1A',   80.00::NUMERIC),
    ('PNR2016', 'PC1271', '45678901234', '1B',   80.00::NUMERIC),
    ('PNR2017', 'PC1271', '89012345678', '2A',   80.00::NUMERIC),
    ('PNR2018', 'PC1271', '90123456789', '2B',   80.00::NUMERIC),
    -- VF5020 (GZT->MUC, 4000 TL, 5/70 yolcu <%50, 480/500 kg %96 -> yeni bilette %20 indirim + 20 kg kalan!)
    ('PNR2019', 'VF5020', '45678901234', '2A',  100.00::NUMERIC),
    ('PNR2020', 'VF5020', '56789012345', '2B',  100.00::NUMERIC),
    ('PNR2027', 'VF5020', '12345678901', '3A',  100.00::NUMERIC),
    ('PNR2028', 'VF5020', '23456789012', '3B',   90.00::NUMERIC),
    ('PNR2029', 'VF5020', '89012345678', '4A',   90.00::NUMERIC),
    -- TK0760 (IST->DXB, 6000 TL -> %30 indirim + 75 kg = +4000 TL ek bagaj örneği!)
    ('PNR2021', 'TK0760', '56789012345', '11A',  75.00::NUMERIC),
    -- TK1857 (IST->MAD, 5000 TL -> %30 indirim, 25 kg +0 TL)
    ('PNR2022', 'TK1857', '67890123456', '9D',   25.00::NUMERIC),
    -- TK0001 (IST->JFK, 10000 TL -> %30 indirim + 95 kg = +6000 TL ek bagaj örneği!)
    ('PNR2023', 'TK0001', '78901234567', '10F',  95.00::NUMERIC)
) AS v(pnr, ucus_kodu, tc, koltuk, beyan)
INNER JOIN ucuslar u ON u.ucus_kodu = v.ucus_kodu
INNER JOIN yolcular y ON y.tc_kimlik_no = v.tc
WHERE NOT EXISTS (SELECT 1 FROM biletler b WHERE b.pnr_kodu = v.pnr)
  AND NOT EXISTS (
      SELECT 1 FROM biletler b
      WHERE b.ucus_id = u.id AND b.koltuk_no = v.koltuk AND b.bilet_durumu = 'ONAYLI'
  );

-- 7. BAGAJLAR (Her biletin kabin + kabin altı toplamı [beyan-5, beyan] aralığında ve max 100 kg!)
INSERT INTO bagajlar (bilet_id, bagaj_etiket_no, agirlik_kg, bagaj_tipi, durum)
SELECT b.id, v.etiket, v.agirlik, v.tip, v.durum
FROM (VALUES
    -- PNR2001 (TK1981, beyan=40 kg -> 10 + 28 = 38 kg, [35-40] aralığında!)
    ('PNR2001', 'BGJ-2026-1001',  10.00::NUMERIC, 'KABIN',      'TESLIM_ALINDI'),
    ('PNR2001', 'BGJ-2026-1002',  28.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    -- PNR2002 (TK1981, beyan=55 kg -> 53 kg, [50-55] aralığında, +2000 TL)
    ('PNR2002', 'BGJ-2026-1003',  53.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    -- PNR2003 (TK1821, beyan=40 kg -> 8 + 30 = 38 kg)
    ('PNR2003', 'BGJ-2026-1004',   8.00::NUMERIC, 'KABIN',      'TESLIM_ALINDI'),
    ('PNR2003', 'BGJ-2026-1005',  30.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    -- TK1587 (IST->FRA, max 500 kg -> 100+100+100+100+90 = 490.00 kg / %98 DOLU, kalan 10 kg!)
    ('PNR2004', 'BGJ-2026-1006', 100.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR2005', 'BGJ-2026-1007', 100.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR2006', 'BGJ-2026-1008', 100.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR2024', 'BGJ-2026-1027', 100.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR2025', 'BGJ-2026-1028',  90.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    -- PC1143 (SAW->AMS, max 1200 kg -> 28+28+24+30 = 110 kg / %9.2, Yolcu 4/6 = %66.7)
    ('PNR2007', 'BGJ-2026-1009',  28.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    ('PNR2008', 'BGJ-2026-1010',  28.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    ('PNR2009', 'BGJ-2026-1011',  24.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    ('PNR2010', 'BGJ-2026-1012',  30.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    -- TK1865 (IST->FCO, max 450 kg -> 95+95+90+85+85 = 450.00 kg / %100 TAM DOLU, kalan 0 kg!)
    ('PNR2011', 'BGJ-2026-1013',  95.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR2012', 'BGJ-2026-1014',  95.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR2013', 'BGJ-2026-1015',  90.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR2014', 'BGJ-2026-1016',  85.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR2026', 'BGJ-2026-1029',  85.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    -- PC1271 (ESB->VIE, max 500 kg -> 80*4 = 320.00 kg / %64, Yolcu 4/6 = %66.7 -> %0 İNDİRİM!)
    ('PNR2015', 'BGJ-2026-1017',  80.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR2016', 'BGJ-2026-1018',  80.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR2017', 'BGJ-2026-1019',  80.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR2018', 'BGJ-2026-1020',  80.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    -- VF5020 (GZT->MUC, max 500 kg -> 100+100+100+90+90 = 480.00 kg / %96 DOLU, kalan 20 kg!)
    ('PNR2019', 'BGJ-2026-1021', 100.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR2020', 'BGJ-2026-1022', 100.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR2027', 'BGJ-2026-1030', 100.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR2028', 'BGJ-2026-1031',  90.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR2029', 'BGJ-2026-1032',  90.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    -- TK0760 (75 kg -> +4000 TL), TK1857 (25 kg -> +0 TL), TK0001 (95 kg -> +6000 TL)
    ('PNR2021', 'BGJ-2026-1023',  72.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    ('PNR2022', 'BGJ-2026-1024',  25.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    ('PNR2023', 'BGJ-2026-1025',  10.00::NUMERIC, 'KABIN',      'TESLIM_ALINDI'),
    ('PNR2023', 'BGJ-2026-1026',  82.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI')
) AS v(pnr, etiket, agirlik, tip, durum)
INNER JOIN biletler b ON b.pnr_kodu = v.pnr
WHERE b.bilet_durumu = 'ONAYLI'
  AND NOT EXISTS (SELECT 1 FROM bagajlar bg WHERE bg.bagaj_etiket_no = v.etiket);
