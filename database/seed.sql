-- =============================================================================
-- Uluslararası Uçuş Operasyon ve Bagaj Yönetim Sistemi
-- Zengin Demo Verileri (Tüm Uçuşlar >= 29 Aralık 2026 ve Ocak 2027,
-- 1000'erli Fiyatlar, %30 / %20 / %0 İndirim, %100 Yolcu & %100 Kargo Sınırları)
-- =============================================================================

-- Eski iç hat demo seferleri varsa bir kez temizle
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

-- 1. KULLANICILAR (3NF: Yolcuların ad-soyad bilgisi yolcular tablosunda tutulur; şifreler SHA-256 ile özetlenir)
INSERT INTO kullanicilar (kullanici_adi, sifre, ad_soyad, rol) VALUES
    ('admin',    encode(sha256(convert_to('1234', 'UTF8')), 'hex'), 'Ahmet Yılmaz',   'KONTROL_GOREVLISI'),
    ('gorevli2', encode(sha256(convert_to('1234', 'UTF8')), 'hex'), 'Selin Arslan',   'KONTROL_GOREVLISI'),
    ('bagaj1',   encode(sha256(convert_to('1234', 'UTF8')), 'hex'), 'Murat Demirtaş', 'BAGAJ_PERSONELI'),
    ('bagaj2',   encode(sha256(convert_to('1234', 'UTF8')), 'hex'), 'Zehra Kaya',     'BAGAJ_PERSONELI'),
    ('yolcu1',   encode(sha256(convert_to('1234', 'UTF8')), 'hex'), NULL,             'YOLCU'),
    ('yolcu2',   encode(sha256(convert_to('1234', 'UTF8')), 'hex'), NULL,             'YOLCU'),
    ('yolcu3',   encode(sha256(convert_to('1234', 'UTF8')), 'hex'), NULL,             'YOLCU'),
    ('yolcu4',   encode(sha256(convert_to('1234', 'UTF8')), 'hex'), NULL,             'YOLCU'),
    ('yolcu5',   encode(sha256(convert_to('1234', 'UTF8')), 'hex'), NULL,             'YOLCU'),
    ('yolcu6',   encode(sha256(convert_to('1234', 'UTF8')), 'hex'), NULL,             'YOLCU'),
    ('yolcu7',   encode(sha256(convert_to('1234', 'UTF8')), 'hex'), NULL,             'YOLCU'),
    ('yolcu8',   encode(sha256(convert_to('1234', 'UTF8')), 'hex'), NULL,             'YOLCU')
ON CONFLICT (kullanici_adi) DO NOTHING;

-- 2. HAVALİMANLARI (17 Türkiye + 17 Uluslararası = 34 Havalimanı)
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
    ('JFK', 'John F. Kennedy International', 'New York (ABD)'),
    ('MXP', 'Milan Malpensa Airport', 'Milano (İtalya)'),
    ('PRG', 'Václav Havel Airport Prague', 'Prag (Çekya)'),
    ('ATH', 'Athens International Airport', 'Atina (Yunanistan)'),
    ('BCN', 'Barcelona-El Prat Airport', 'Barselona (İspanya)'),
    ('ZRH', 'Zurich Airport', 'Zürih (İsviçre)'),
    ('DOH', 'Hamad International Airport', 'Doha (Katar)'),
    ('BER', 'Berlin Brandenburg Airport', 'Berlin (Almanya)')
ON CONFLICT (iata_kodu) DO NOTHING;

-- 3. UÇAKLAR (12 Uçak — Büyük gövdeler + 6 koltuklu/küçük kargolu canlı test jetleri)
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
    ('TC-JRJ', 'Cessna Citation X',   6,  500.00),
    ('TC-JRK', 'Dassault Falcon 8X',  6, 1200.00),
    ('TC-JRL', 'Learjet 75 VIP',      6, 1200.00)
ON CONFLICT (kuyruk_no) DO NOTHING;

-- 4. YURTDIŞI UÇUŞLAR (17 Uluslararası Sefer — 29 Aralık 2026 - 27 Ocak 2027)
-- Her uçuş farklı güne yerleştirilmiş; hiçbir yolcunun ve hiçbir uçağın seferleri arasında
-- aynı gün veya yakın çakışma kalmayacak şekilde en az ~4 gün aralık bırakılmıştır.
-- Kalkış ve varış zamanları uçuş süreleri korunarak birlikte güncellenir.
INSERT INTO ucuslar (ucus_kodu, ucak_id, kalkis_havalimani_id, varis_havalimani_id, kalkis_zamani, varis_zamani, bilet_fiyati, durum)
VALUES
    -- 29 Aralık 2026 (Londra %30)
    ('TK1981', (SELECT id FROM ucaklar WHERE kuyruk_no='TC-JRA'), (SELECT id FROM havalimanlari WHERE iata_kodu='IST'), (SELECT id FROM havalimanlari WHERE iata_kodu='LHR'), TIMESTAMP '2026-12-29 09:30:00', TIMESTAMP '2026-12-29 13:35:00',  5000.00, 'AKTIF'),
    -- 30 Aralık 2026 (Viyana: Yolcu 4/6 %66.7, Kargo 320/500 kg %64 -> %0 İndirimsiz)
    ('PC1271', (SELECT id FROM ucaklar WHERE kuyruk_no='TC-JRJ'), (SELECT id FROM havalimanlari WHERE iata_kodu='ESB'), (SELECT id FROM havalimanlari WHERE iata_kodu='VIE'), TIMESTAMP '2026-12-30 11:10:00', TIMESTAMP '2026-12-30 13:45:00',  3000.00, 'AKTIF'),
    -- 31 Aralık 2026 (Atina 2/6 CANLI %30 -> %20 GEÇİŞ DEMOSU!)
    ('PC1620', (SELECT id FROM ucaklar WHERE kuyruk_no='TC-JRH'), (SELECT id FROM havalimanlari WHERE iata_kodu='IST'), (SELECT id FROM havalimanlari WHERE iata_kodu='ATH'), TIMESTAMP '2026-12-31 11:00:00', TIMESTAMP '2026-12-31 12:30:00',  2000.00, 'AKTIF'),
    -- 02 Ocak 2027 (Paris %30)
    ('TK1821', (SELECT id FROM ucaklar WHERE kuyruk_no='TC-JRB'), (SELECT id FROM havalimanlari WHERE iata_kodu='IST'), (SELECT id FROM havalimanlari WHERE iata_kodu='CDG'), TIMESTAMP '2027-01-02 13:15:00', TIMESTAMP '2027-01-02 16:50:00',  4000.00, 'AKTIF'),
    -- 03 Ocak 2027 (Frankfurt: 490/500 kg %98 -> %20 + 10 kg kalan!)
    ('TK1587', (SELECT id FROM ucaklar WHERE kuyruk_no='TC-JRC'), (SELECT id FROM havalimanlari WHERE iata_kodu='IST'), (SELECT id FROM havalimanlari WHERE iata_kodu='FRA'), TIMESTAMP '2027-01-03 16:40:00', TIMESTAMP '2027-01-03 19:55:00',  4000.00, 'AKTIF'),
    -- 07 Ocak 2027 (Amsterdam: Yolcu 4/6 %66.7, Kargo 110/1200 kg -> %20)
    ('PC1143', (SELECT id FROM ucaklar WHERE kuyruk_no='TC-JRH'), (SELECT id FROM havalimanlari WHERE iata_kodu='SAW'), (SELECT id FROM havalimanlari WHERE iata_kodu='AMS'), TIMESTAMP '2027-01-07 10:00:00', TIMESTAMP '2027-01-07 13:40:00',  3000.00, 'AKTIF'),
    -- 11 Ocak 2027 (Roma: 5/6 yolcu, 450/450 kg %100 TAM DOLU -> %0 + 0 kg kalan!)
    ('TK1865', (SELECT id FROM ucaklar WHERE kuyruk_no='TC-JRI'), (SELECT id FROM havalimanlari WHERE iata_kodu='IST'), (SELECT id FROM havalimanlari WHERE iata_kodu='FCO'), TIMESTAMP '2027-01-11 14:20:00', TIMESTAMP '2027-01-11 17:00:00',  3000.00, 'AKTIF'),
    -- 12 Ocak 2027 (Milano: 6/6 %100 YOLCU DOLU — Trigger koltuk engeli demosu!)
    ('PC1990', (SELECT id FROM ucaklar WHERE kuyruk_no='TC-JRK'), (SELECT id FROM havalimanlari WHERE iata_kodu='IST'), (SELECT id FROM havalimanlari WHERE iata_kodu='MXP'), TIMESTAMP '2027-01-12 10:15:00', TIMESTAMP '2027-01-12 13:10:00',  3000.00, 'AKTIF'),
    -- 16 Ocak 2027 (Prag: 5/6 SON 1 KOLTUK + %20 Kargo indirimi!)
    ('PC1510', (SELECT id FROM ucaklar WHERE kuyruk_no='TC-JRL'), (SELECT id FROM havalimanlari WHERE iata_kodu='AYT'), (SELECT id FROM havalimanlari WHERE iata_kodu='PRG'), TIMESTAMP '2027-01-16 09:40:00', TIMESTAMP '2027-01-16 12:55:00',  3000.00, 'AKTIF'),
    -- 17 Ocak 2027 (Münih: 480/500 kg %96 -> %20 + 20 kg kalan!)
    ('VF5020', (SELECT id FROM ucaklar WHERE kuyruk_no='TC-JRC'), (SELECT id FROM havalimanlari WHERE iata_kodu='GZT'), (SELECT id FROM havalimanlari WHERE iata_kodu='MUC'), TIMESTAMP '2027-01-17 18:45:00', TIMESTAMP '2027-01-17 22:15:00',  4000.00, 'AKTIF'),
    -- 20 Ocak 2027 (New York %30)
    ('TK0001', (SELECT id FROM ucaklar WHERE kuyruk_no='TC-JRD'), (SELECT id FROM havalimanlari WHERE iata_kodu='IST'), (SELECT id FROM havalimanlari WHERE iata_kodu='JFK'), TIMESTAMP '2027-01-20 15:40:00', TIMESTAMP '2027-01-20 23:55:00', 10000.00, 'AKTIF'),
    -- 21 Ocak 2027 (Barselona: Kargo %72 >=%50, Yolcu %5.7 <%50 -> %20 YOLCU İNDİRİMİ + 140 kg kargo boş!)
    ('TK1661', (SELECT id FROM ucaklar WHERE kuyruk_no='TC-JRC'), (SELECT id FROM havalimanlari WHERE iata_kodu='ADB'), (SELECT id FROM havalimanlari WHERE iata_kodu='BCN'), TIMESTAMP '2027-01-21 12:20:00', TIMESTAMP '2027-01-21 16:05:00',  5000.00, 'AKTIF'),
    -- 22, 24, 25, 26, 27 Ocak 2027 (Planlı seferler — Madrid, Dubai, Zürih, Doha, Berlin)
    ('TK1857', (SELECT id FROM ucaklar WHERE kuyruk_no='TC-JRE'), (SELECT id FROM havalimanlari WHERE iata_kodu='IST'), (SELECT id FROM havalimanlari WHERE iata_kodu='MAD'), TIMESTAMP '2027-01-22 14:00:00', TIMESTAMP '2027-01-22 18:25:00',  5000.00, 'PLANLANDI'),
    ('TK0760', (SELECT id FROM ucaklar WHERE kuyruk_no='TC-JRD'), (SELECT id FROM havalimanlari WHERE iata_kodu='IST'), (SELECT id FROM havalimanlari WHERE iata_kodu='DXB'), TIMESTAMP '2027-01-24 15:30:00', TIMESTAMP '2027-01-24 20:00:00',  6000.00, 'PLANLANDI'),
    ('TK1907', (SELECT id FROM ucaklar WHERE kuyruk_no='TC-JRG'), (SELECT id FROM havalimanlari WHERE iata_kodu='IST'), (SELECT id FROM havalimanlari WHERE iata_kodu='ZRH'), TIMESTAMP '2027-01-25 10:30:00', TIMESTAMP '2027-01-25 13:35:00',  4000.00, 'PLANLANDI'),
    ('TK0780', (SELECT id FROM ucaklar WHERE kuyruk_no='TC-JRE'), (SELECT id FROM havalimanlari WHERE iata_kodu='SAW'), (SELECT id FROM havalimanlari WHERE iata_kodu='DOH'), TIMESTAMP '2027-01-26 16:15:00', TIMESTAMP '2027-01-26 20:30:00',  6000.00, 'PLANLANDI'),
    ('TK1721', (SELECT id FROM ucaklar WHERE kuyruk_no='TC-JRA'), (SELECT id FROM havalimanlari WHERE iata_kodu='ESB'), (SELECT id FROM havalimanlari WHERE iata_kodu='BER'), TIMESTAMP '2027-01-27 09:00:00', TIMESTAMP '2027-01-27 12:20:00',  4000.00, 'PLANLANDI')
ON CONFLICT (ucus_kodu) DO UPDATE
SET kalkis_zamani = EXCLUDED.kalkis_zamani,
    varis_zamani  = EXCLUDED.varis_zamani
WHERE (ucuslar.kalkis_zamani < TIMESTAMP '2026-12-29 00:00:00'
   OR (ucuslar.ucus_kodu, ucuslar.kalkis_zamani) IN (
        ('TK1821', TIMESTAMP '2026-12-29 13:15:00'),
        ('TK1587', TIMESTAMP '2026-12-29 16:40:00'),
        ('PC1143', TIMESTAMP '2026-12-30 10:00:00'),
        ('TK1865', TIMESTAMP '2026-12-30 14:20:00'),
        ('VF5020', TIMESTAMP '2026-12-30 18:45:00'),
        ('PC1271', TIMESTAMP '2026-12-31 11:10:00'),
        ('TK0760', TIMESTAMP '2026-12-31 15:30:00'),
        ('PC1990', TIMESTAMP '2027-01-01 10:15:00'),
        ('PC1510', TIMESTAMP '2027-01-02 09:40:00'),
        ('TK1857', TIMESTAMP '2027-01-02 14:00:00'),
        ('PC1620', TIMESTAMP '2027-01-03 11:00:00'),
        ('TK0001', TIMESTAMP '2027-01-03 15:40:00'),
        ('TK1661', TIMESTAMP '2027-01-04 12:20:00'),
        ('TK1907', TIMESTAMP '2027-01-05 10:30:00'),
        ('TK0780', TIMESTAMP '2027-01-07 16:15:00'),
        ('TK1721', TIMESTAMP '2027-01-10 09:00:00')
   ))
  AND (ucuslar.kalkis_zamani IS DISTINCT FROM EXCLUDED.kalkis_zamani
       OR ucuslar.varis_zamani IS DISTINCT FROM EXCLUDED.varis_zamani);

-- 4B. İNMİŞ (VARIS SAATİ GEÇMİŞ) DEMO UÇUŞLARI — Otomatik TAMAMLANDI + Bagaj Personeli Toplu Teslim Demosu
-- Başlangıçta AKTIF eklenir, bilet ve YUKLENDI bagajları yüklendikten sonra otomatik zaman kontrolü
-- ile TAMAMLANDI durumuna geçer; böylece Bagaj Personeli inmiş uçuşun bagajlarını teslim edebilir.
INSERT INTO ucuslar (ucus_kodu, ucak_id, kalkis_havalimani_id, varis_havalimani_id, kalkis_zamani, varis_zamani, bilet_fiyati, durum)
VALUES
    ('TK1401', (SELECT id FROM ucaklar WHERE kuyruk_no='TC-JRG'), (SELECT id FROM havalimanlari WHERE iata_kodu='IST'), (SELECT id FROM havalimanlari WHERE iata_kodu='FRA'), TIMESTAMP '2026-12-28 08:30:00', TIMESTAMP '2026-12-28 11:45:00', 4000.00, 'AKTIF'),
    ('PC1402', (SELECT id FROM ucaklar WHERE kuyruk_no='TC-JRB'), (SELECT id FROM havalimanlari WHERE iata_kodu='SAW'), (SELECT id FROM havalimanlari WHERE iata_kodu='LHR'), TIMESTAMP '2026-12-28 12:15:00', TIMESTAMP '2026-12-28 16:20:00', 5000.00, 'AKTIF')
ON CONFLICT (ucus_kodu) DO NOTHING;

-- 5. YOLCULAR (12 Yolcu: 8 kullanıcı hesabına bağlı + 4 gişe/hesapsız yolcu)
INSERT INTO yolcular (kullanici_id, tc_kimlik_no, ad, soyad, telefon, email)
VALUES
    ((SELECT id FROM kullanicilar WHERE kullanici_adi = 'yolcu1'), '12345678901', 'Ayşe',    'Demir',   '0532 111 22 33', 'ayse.demir@ornek.com'),
    ((SELECT id FROM kullanicilar WHERE kullanici_adi = 'yolcu2'), '23456789012', 'Mehmet',  'Kaya',    '0533 222 33 44', 'mehmet.kaya@ornek.com'),
    (NULL,                                                         '34567890123', 'Zeynep',  'Çelik',   '0535 333 44 55', 'zeynep.celik@ornek.com'),
    ((SELECT id FROM kullanicilar WHERE kullanici_adi = 'yolcu3'), '45678901234', 'Caner',   'Öztürk',  '0536 444 55 66', 'caner.ozturk@ornek.com'),
    ((SELECT id FROM kullanicilar WHERE kullanici_adi = 'yolcu4'), '56789012345', 'Elif',    'Şahin',   '0537 555 66 77', 'elif.sahin@ornek.com'),
    ((SELECT id FROM kullanicilar WHERE kullanici_adi = 'yolcu5'), '67890123456', 'Burak',   'Yıldız',  '0538 666 77 88', 'burak.yildiz@ornek.com'),
    ((SELECT id FROM kullanicilar WHERE kullanici_adi = 'yolcu6'), '78901234567', 'Deniz',   'Karahan', '0539 777 88 99', 'deniz.karahan@ornek.com'),
    (NULL,                                                         '89012345678', 'Fatma',   'Aksoy',   '0541 888 99 00', 'fatma.aksoy@ornek.com'),
    (NULL,                                                         '90123456789', 'Emre',    'Koç',     '0542 999 00 11', 'emre.koc@ornek.com'),
    ((SELECT id FROM kullanicilar WHERE kullanici_adi = 'yolcu7'), '11223344556', 'Merve',   'Yılmaz',  '0543 123 45 67', 'merve.yilmaz@ornek.com'),
    ((SELECT id FROM kullanicilar WHERE kullanici_adi = 'yolcu8'), '22334455667', 'Kerem',   'Aydın',   '0544 234 56 78', 'kerem.aydin@ornek.com'),
    (NULL,                                                         '33445566778', 'Seda',    'Korkmaz', '0545 345 67 89', 'seda.korkmaz@ornek.com')
ON CONFLICT (tc_kimlik_no) DO NOTHING;

-- 6. BİLETLER (49 Bilet — Tüm indirim, ek ücret ve %100 kapasite sınır senaryoları!)
INSERT INTO biletler (pnr_kodu, ucus_id, yolcu_id, koltuk_no, bilet_durumu, beyan_bagaj_kg)
SELECT v.pnr, u.id, y.id, v.koltuk, 'ONAYLI', v.beyan
FROM (VALUES
    -- TK1981 (29.12.2026 IST->LHR, 5000 TL -> %30 = 3500 TL)
    ('PNR2001', 'TK1981', '12345678901', '12A',  40.00::NUMERIC),
    ('PNR2002', 'TK1981', '23456789012', '12B',  55.00::NUMERIC),
    -- TK1821 (02.01.2027 IST->CDG, 4000 TL -> %30 = 2800 TL)
    ('PNR2003', 'TK1821', '12345678901', '8C',   40.00::NUMERIC),
    -- TK1587 (03.01.2027 IST->FRA, 4000 TL, 5/70 yolcu <%50, 490/500 kg %98 -> %20 = 3200 TL + 10 kg kalan!)
    ('PNR2004', 'TK1587', '23456789012', '4A',  100.00::NUMERIC),
    ('PNR2005', 'TK1587', '45678901234', '5B',  100.00::NUMERIC),
    ('PNR2006', 'TK1587', '56789012345', '6C',  100.00::NUMERIC),
    ('PNR2024', 'TK1587', '67890123456', '7A',  100.00::NUMERIC),
    ('PNR2025', 'TK1587', '78901234567', '7B',   90.00::NUMERIC),
    -- PC1143 (07.01.2027 SAW->AMS, 3000 TL, 4/6 yolcu %66.7, 110/1200 kg -> %20 = 2400 TL!)
    ('PNR2007', 'PC1143', '12345678901', '1A',   30.00::NUMERIC),
    ('PNR2008', 'PC1143', '34567890123', '1B',   30.00::NUMERIC),
    ('PNR2009', 'PC1143', '67890123456', '2A',   25.00::NUMERIC),
    ('PNR2010', 'PC1143', '78901234567', '2B',   30.00::NUMERIC),
    -- TK1865 (11.01.2027 IST->FCO, 3000 TL, 5/6 yolcu %83.3, 450/450 kg %100 TAM DOLU -> %0 + 0 kg kalan!)
    ('PNR2011', 'TK1865', '67890123456', '1A',   95.00::NUMERIC),
    ('PNR2012', 'TK1865', '78901234567', '1B',   95.00::NUMERIC),
    ('PNR2013', 'TK1865', '89012345678', '2A',   90.00::NUMERIC),
    ('PNR2014', 'TK1865', '90123456789', '2B',   85.00::NUMERIC),
    ('PNR2026', 'TK1865', '34567890123', '3A',   85.00::NUMERIC),
    -- VF5020 (17.01.2027 GZT->MUC, 4000 TL, 5/70 yolcu <%50, 480/500 kg %96 -> %20 = 3200 TL + 20 kg kalan!)
    ('PNR2019', 'VF5020', '45678901234', '2A',  100.00::NUMERIC),
    ('PNR2020', 'VF5020', '56789012345', '2B',  100.00::NUMERIC),
    ('PNR2027', 'VF5020', '12345678901', '3A',  100.00::NUMERIC),
    ('PNR2028', 'VF5020', '23456789012', '3B',   90.00::NUMERIC),
    ('PNR2029', 'VF5020', '89012345678', '4A',   90.00::NUMERIC),
    -- PC1271 (30.12.2026 ESB->VIE, 3000 TL, 4/6 yolcu %66.7, 320/500 kg %64 -> %0 İNDİRİMSİZ = 3000 TL!)
    ('PNR2015', 'PC1271', '34567890123', '1A',   80.00::NUMERIC),
    ('PNR2016', 'PC1271', '45678901234', '1B',   80.00::NUMERIC),
    ('PNR2017', 'PC1271', '89012345678', '2A',   80.00::NUMERIC),
    ('PNR2018', 'PC1271', '90123456789', '2B',   80.00::NUMERIC),
    -- TK0760 (24.01.2027 IST->DXB, 6000 TL -> %30 = 4200 TL + 75 kg = +4000 TL)
    ('PNR2021', 'TK0760', '56789012345', '11A',  75.00::NUMERIC),
    -- PC1990 (12.01.2027 IST->MXP, 6/6 %100 YOLCU KAPASİTESİ TAM DOLU — Trigger koltuk engeli demosu!)
    ('PNR2030', 'PC1990', '12345678901', '1A',   30.00::NUMERIC),
    ('PNR2031', 'PC1990', '23456789012', '1B',   30.00::NUMERIC),
    ('PNR2032', 'PC1990', '45678901234', '2A',   30.00::NUMERIC),
    ('PNR2033', 'PC1990', '56789012345', '2B',   30.00::NUMERIC),
    ('PNR2034', 'PC1990', '11223344556', '3A',   30.00::NUMERIC),
    ('PNR2035', 'PC1990', '22334455667', '3B',   30.00::NUMERIC),
    -- PC1510 (16.01.2027 AYT->PRG, 5/6 SON 1 KOLTUK + Kargo <%50 -> %20 = 2400 TL; 1 bilet sonra 6/6 dolar!)
    ('PNR2036', 'PC1510', '34567890123', '1A',   30.00::NUMERIC),
    ('PNR2037', 'PC1510', '67890123456', '1B',   30.00::NUMERIC),
    ('PNR2038', 'PC1510', '78901234567', '2A',   25.00::NUMERIC),
    ('PNR2039', 'PC1510', '11223344556', '2B',   30.00::NUMERIC),
    ('PNR2040', 'PC1510', '33445566778', '3A',   25.00::NUMERIC),
    -- TK1857 (22.01.2027 IST->MAD, 5000 TL -> %30 = 3500 TL)
    ('PNR2022', 'TK1857', '67890123456', '9D',   25.00::NUMERIC),
    -- PC1620 (31.12.2026 IST->ATH, 2/6 %33.3 -> İLK BİLET %30 (1400 TL), 3/6 OLUNCA SONRAKİ %20 (1600 TL)!)
    ('PNR2041', 'PC1620', '11223344556', '1A',   30.00::NUMERIC),
    ('PNR2042', 'PC1620', '22334455667', '1B',   30.00::NUMERIC),
    -- TK0001 (20.01.2027 IST->JFK, 10000 TL -> %30 = 7000 TL + 95 kg = +6000 TL)
    ('PNR2023', 'TK0001', '78901234567', '10F',  95.00::NUMERIC),
    -- TK1661 (21.01.2027 ADB->BCN, 5000 TL, 4/70 yolcu <%50, 360/500 kg %72 -> %20 = 4000 TL + 140 kg kargo boş!)
    ('PNR2043', 'TK1661', '12345678901', '4A',   90.00::NUMERIC),
    ('PNR2044', 'TK1661', '45678901234', '4B',   90.00::NUMERIC),
    ('PNR2045', 'TK1661', '11223344556', '5A',   90.00::NUMERIC),
    ('PNR2046', 'TK1661', '22334455667', '5B',   90.00::NUMERIC),
    -- TK1907 (25.01 ZRH), TK0780 (26.01 DOH), TK1721 (27.01 BER) -> %30 İndirimli Ocak 2027 seferleri
    ('PNR2047', 'TK1907', '22334455667', '7C',   35.00::NUMERIC),
    ('PNR2048', 'TK0780', '33445566778', '14A',  50.00::NUMERIC),
    ('PNR2049', 'TK1721', '11223344556', '6F',   40.00::NUMERIC),
    -- İnmiş Demo Uçuşları (28.12.2026 TK1401 & PC1402 — Bagaj Personeli Toplu Teslim Demosu!)
    ('PNR2050', 'TK1401', '12345678901', '5A',   30.00::NUMERIC),
    ('PNR2051', 'TK1401', '23456789012', '5B',   35.00::NUMERIC),
    ('PNR2052', 'TK1401', '45678901234', '5C',   25.00::NUMERIC),
    ('PNR2053', 'PC1402', '56789012345', '9A',   40.00::NUMERIC),
    ('PNR2054', 'PC1402', '67890123456', '9B',   30.00::NUMERIC)
) AS v(pnr, ucus_kodu, tc, koltuk, beyan)
INNER JOIN ucuslar u ON u.ucus_kodu = v.ucus_kodu
INNER JOIN yolcular y ON y.tc_kimlik_no = v.tc
WHERE u.durum IN ('PLANLANDI', 'AKTIF')
  AND NOT EXISTS (SELECT 1 FROM biletler b WHERE b.pnr_kodu = v.pnr)
  AND NOT EXISTS (
      SELECT 1 FROM biletler b
      WHERE b.ucus_id = u.id AND b.koltuk_no = v.koltuk AND b.bilet_durumu = 'ONAYLI'
  );

-- 7. BAGAJLAR (52 Bagaj — Her biletin kabin+kabin altı toplamı [beyan-5, beyan] aralığında ve max 100 kg!)
INSERT INTO bagajlar (bilet_id, bagaj_etiket_no, agirlik_kg, bagaj_tipi, durum)
SELECT b.id, v.etiket, v.agirlik, v.tip, v.durum
FROM (VALUES
    ('PNR2001', 'BGJ-2026-1001',  10.00::NUMERIC, 'KABIN',      'TESLIM_ALINDI'),
    ('PNR2001', 'BGJ-2026-1002',  28.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    ('PNR2002', 'BGJ-2026-1003',  53.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    ('PNR2003', 'BGJ-2026-1004',   8.00::NUMERIC, 'KABIN',      'TESLIM_ALINDI'),
    ('PNR2003', 'BGJ-2026-1005',  30.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    -- TK1587 (490/500 kg %98)
    ('PNR2004', 'BGJ-2026-1006', 100.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR2005', 'BGJ-2026-1007', 100.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR2006', 'BGJ-2026-1008', 100.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR2024', 'BGJ-2026-1027', 100.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR2025', 'BGJ-2026-1028',  90.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    -- PC1143 (110/1200 kg %9.2, Yolcu 4/6)
    ('PNR2007', 'BGJ-2026-1009',  28.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    ('PNR2008', 'BGJ-2026-1010',  28.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    ('PNR2009', 'BGJ-2026-1011',  24.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    ('PNR2010', 'BGJ-2026-1012',  30.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    -- TK1865 (450/450 kg %100 TAM DOLU!)
    ('PNR2011', 'BGJ-2026-1013',  95.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR2012', 'BGJ-2026-1014',  95.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR2013', 'BGJ-2026-1015',  90.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR2014', 'BGJ-2026-1016',  85.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR2026', 'BGJ-2026-1029',  85.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    -- PC1271 (320/500 kg %64, Yolcu 4/6 %66.7 -> %0 İndirimsiz)
    ('PNR2015', 'BGJ-2026-1017',  80.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR2016', 'BGJ-2026-1018',  80.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR2017', 'BGJ-2026-1019',  80.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR2018', 'BGJ-2026-1020',  80.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    -- VF5020 (480/500 kg %96)
    ('PNR2019', 'BGJ-2026-1021', 100.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR2020', 'BGJ-2026-1022', 100.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR2027', 'BGJ-2026-1030', 100.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR2028', 'BGJ-2026-1031',  90.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR2029', 'BGJ-2026-1032',  90.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    -- TK0760, TK1857, TK0001
    ('PNR2021', 'BGJ-2026-1023',  72.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    ('PNR2022', 'BGJ-2026-1024',  25.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    ('PNR2023', 'BGJ-2026-1025',  10.00::NUMERIC, 'KABIN',      'TESLIM_ALINDI'),
    ('PNR2023', 'BGJ-2026-1026',  82.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    -- PC1990 (12.01 Milano, 6/6 %100 YOLCU DOLU, 180/1200 kg)
    ('PNR2030', 'BGJ-2027-2001',  30.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    ('PNR2031', 'BGJ-2027-2002',  30.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    ('PNR2032', 'BGJ-2027-2003',  30.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    ('PNR2033', 'BGJ-2027-2004',  30.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    ('PNR2034', 'BGJ-2027-2005',  30.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    ('PNR2035', 'BGJ-2027-2006',  30.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    -- PC1510 (16.01 Prag, 5/6 SON 1 KOLTUK, 140/1200 kg -> %20 Kargo İndirimi)
    ('PNR2036', 'BGJ-2027-2007',  30.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    ('PNR2037', 'BGJ-2027-2008',  30.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    ('PNR2038', 'BGJ-2027-2009',  25.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    ('PNR2039', 'BGJ-2027-2010',  30.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    ('PNR2040', 'BGJ-2027-2011',  25.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    -- PC1620 (31.12 Atina, 2/6 %33.3 -> CANLI %30 -> %20 GEÇİŞ!)
    ('PNR2041', 'BGJ-2027-2012',  30.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    ('PNR2042', 'BGJ-2027-2013',  30.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    -- TK1661 (21.01 Barselona, 4/70 yolcu, 360/500 kg %72 -> %20 Yolcu İndirimi + 140 kg kargo boş!)
    ('PNR2043', 'BGJ-2027-2014',  90.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR2044', 'BGJ-2027-2015',  90.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR2045', 'BGJ-2027-2016',  90.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    ('PNR2046', 'BGJ-2027-2017',  90.00::NUMERIC, 'OZEL_KARGO', 'YUKLENDI'),
    -- TK1907 (25.01 Zürih), TK0780 (26.01 Doha), TK1721 (27.01 Berlin)
    ('PNR2047', 'BGJ-2027-2018',  33.00::NUMERIC, 'KABIN_DISI', 'TESLIM_ALINDI'),
    ('PNR2048', 'BGJ-2027-2019',  48.00::NUMERIC, 'KABIN_DISI', 'TESLIM_ALINDI'),
    ('PNR2049', 'BGJ-2027-2020',  38.00::NUMERIC, 'KABIN_DISI', 'TESLIM_ALINDI'),
    -- İnmiş Demo Uçuşları (TK1401 & PC1402 — Teslim Bekleyen YUKLENDI Bagajlar)
    ('PNR2050', 'BGJ-2026-1033',  28.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    ('PNR2051', 'BGJ-2026-1034',  33.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    ('PNR2052', 'BGJ-2026-1035',  24.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    ('PNR2053', 'BGJ-2026-1036',  38.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI'),
    ('PNR2054', 'BGJ-2026-1037',  28.00::NUMERIC, 'KABIN_DISI', 'YUKLENDI')
) AS v(pnr, etiket, agirlik, tip, durum)
INNER JOIN biletler b ON b.pnr_kodu = v.pnr
INNER JOIN ucuslar u ON b.ucus_id = u.id
WHERE b.bilet_durumu = 'ONAYLI'
  AND u.durum IN ('PLANLANDI', 'AKTIF')
  AND NOT EXISTS (SELECT 1 FROM bagajlar bg WHERE bg.bagaj_etiket_no = v.etiket);
