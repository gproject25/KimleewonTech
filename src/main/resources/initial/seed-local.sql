-- SUPER 관리자 (비밀번호: "admin1234")
INSERT IGNORE INTO users (name, email, password, phone, created_at, created_by, updated_at, updated_by)
VALUES ('슈퍼관리자', 'admin@admin.com', '$2a$10$vqmtVZJ77Y9atzOVCEGTEuOLwQIxoUv87e2qWhkX/QDRuV7CVUbna', '01012345678',
        NOW(), 0, NOW(), 0);

INSERT IGNORE INTO admins (user_id, admin_level, appointed_at, created_at, created_by, updated_at, updated_by)
VALUES ((SELECT id FROM users WHERE email = 'admin@admin.com'), 'SUPER', NOW(), NOW(), 0, NOW(), 0);

-- 상품 데이터 (id 고정 → 재시작 시 중복 없이 image_url만 갱신)
SET @admin_id = (SELECT a.id FROM admins a JOIN users u ON a.user_id = u.id WHERE u.email = 'admin@admin.com');

INSERT INTO products (id, admin_id, name, price, stock, status, description, image_url, created_at, updated_at)
VALUES (1,  @admin_id, '게이밍 노트북 15인치', 1000, 15, 'ON_SALE', 'RTX 그래픽과 165Hz 디스플레이를 갖춘 고성능 게이밍 노트북.', 'https://images.kimleewontech.click/products/laptop-gaming.png', NOW(), NOW()),
       (2,  @admin_id, '울트라북 13인치', 2000, 30, 'ON_SALE', '1kg 초경량 바디에 18시간 배터리로 이동이 잦은 분께 추천.', 'https://images.kimleewontech.click/products/laptop-ultra.png', NOW(), NOW()),
       (3,  @admin_id, '27인치 QHD 모니터', 3000, 40, 'ON_SALE', 'IPS 패널과 144Hz 주사율로 작업과 게임 모두 쾌적한 모니터.', 'https://images.kimleewontech.click/products/monitor-27.png', NOW(), NOW()),
       (4,  @admin_id, '기계식 키보드 (갈축)', 1000, 80, 'ON_SALE', '텐키리스 배열의 무선 기계식 키보드. 부드러운 갈축 타건감.', 'https://images.kimleewontech.click/products/keyboard-brown.png', NOW(), NOW()),
       (5,  @admin_id, '무선 게이밍 마우스', 1000, 120, 'ON_SALE', '60g 초경량 무선 마우스. 26000 DPI 센서로 정밀한 컨트롤.', 'https://images.kimleewontech.click/products/mouse-wireless.png', NOW(), NOW()),
       (6,  @admin_id, 'USB-C 멀티 허브', 4000, 200, 'ON_SALE', 'HDMI, USB 3.2, SD 카드 슬롯을 하나로 연결하는 멀티 허브.', 'https://images.kimleewontech.click/products/hub-usbc.png', NOW(), NOW()),
       (7,  @admin_id, 'NVMe SSD 1TB', 3000, 60, 'ON_SALE', 'PCIe 4.0 지원, 최대 읽기 7000MB/s의 고속 SSD.', 'https://images.kimleewontech.click/products/ssd-1tb.png', NOW(), NOW()),
       (8,  @admin_id, '노이즈캔슬링 헤드셋', 2000, 3, 'ON_SALE', '액티브 노이즈 캔슬링과 30시간 재생을 지원하는 무선 헤드셋.', 'https://images.kimleewontech.click/products/headset-anc.png', NOW(), NOW()),
       (9,  @admin_id, '4K 웹캠', 1000, 5, 'ON_SALE', '오토포커스와 듀얼 마이크로 화상회의에 최적화된 웹캠.', 'https://images.kimleewontech.click/products/webcam-4k.png', NOW(), NOW()),
       (10, @admin_id, '그래픽카드 RTX 시리즈', 5000, 0, 'SOLDOUT', '12GB GDDR6X 메모리를 탑재한 고성능 그래픽카드.', 'https://images.kimleewontech.click/products/gpu.png', NOW(), NOW()),
       (11, @admin_id, '구형 블루투스 스피커', 3000, 10, 'DISCONTINUED', '단종된 휴대용 블루투스 스피커.', 'https://images.kimleewontech.click/products/speaker-old.png', NOW(), NOW()),
       (12, @admin_id, '블루투스 스피커', 2000, 45, 'ON_SALE', '360도 입체 사운드와 강력한 저음을 제공하는 휴대용 블루투스 스피커.', 'https://images.kimleewontech.click/products/speaker-bluetooth.png', NOW(), NOW()),
       (13, @admin_id, '27인치 게이밍 모니터', 3000, 25, 'ON_SALE', 'QHD 해상도와 180Hz 주사율, 1ms 응답속도를 지원하는 게이밍 모니터.', 'https://images.kimleewontech.click/products/monitor-gaming.png', NOW(), NOW()),
       (14, @admin_id, '무선 기계식 키보드 (적축)', 1000, 60, 'ON_SALE', '저소음 적축 스위치와 RGB 백라이트를 탑재한 무선 기계식 키보드.', 'https://images.kimleewontech.click/products/keyboard-red.png', NOW(), NOW()),
       (15, @admin_id, '인체공학 버티컬 마우스', 5000, 35, 'ON_SALE', '손목 부담을 줄여주는 인체공학적 디자인과 무선 연결을 지원하는 마우스.', 'https://images.kimleewontech.click/products/mouse-vertical.png', NOW(), NOW()),
       (16, @admin_id, '외장 SSD 2TB', 2000, 18, 'ON_SALE', 'USB 3.2 Gen 2 인터페이스로 대용량 파일을 빠르게 전송하는 외장 SSD.', 'https://images.kimleewontech.click/products/ssd-external.png', NOW(), NOW()),
       (17, @admin_id, '무선 이어버드', 1000, 0, 'SOLDOUT', '액티브 노이즈 캔슬링과 주변 소리 듣기 기능을 지원하는 프리미엄 이어버드.', 'https://images.kimleewontech.click/products/earbuds.png', NOW(), NOW()),
       (18, @admin_id, '울트라와이드 모니터 34인치', 5000, 12, 'ON_SALE', '21:9 화면비와 UWQHD 해상도로 넓은 작업 공간을 제공하는 모니터.', 'https://images.kimleewontech.click/products/monitor-ultrawide.png', NOW(), NOW()),
       (19, @admin_id, '게이밍 장패드', 2000, 100, 'ON_SALE', '책상 전체를 덮는 넓은 사이즈와 미끄럼 방지 고무 베이스를 갖춘 마우스 패드.', 'https://images.kimleewontech.click/products/mousepad.png', NOW(), NOW()),
       (20, @admin_id, '노트북 거치대', 3000, 75, 'ON_SALE', '높이와 각도 조절이 가능하며 알루미늄 소재로 제작된 노트북 거치대.', 'https://images.kimleewontech.click/products/laptop-stand.png', NOW(), NOW()),
       (21, @admin_id, '65W GaN 고속 충전기', 4000, 50, 'ON_SALE', 'USB-C PD 충전을 지원하며 노트북과 스마트폰을 동시에 충전할 수 있는 충전기.', 'https://images.kimleewontech.click/products/charger-gan.png', NOW(), NOW()),
       (22, @admin_id, 'USB-C 고속 충전 케이블', 5000, 200, 'ON_SALE', '100W PD 충전과 데이터 전송을 지원하는 내구성 높은 USB-C 케이블.', 'https://images.kimleewontech.click/products/cable-usbc.png', NOW(), NOW()),
       (23, @admin_id, '스마트워치', 2000, 20, 'ON_SALE', '심박수 측정과 수면 분석, GPS 기능을 지원하는 스마트워치.', 'https://images.kimleewontech.click/products/smartwatch.png', NOW(), NOW()),
       (24, @admin_id, '태블릿 PC 11인치', 4000, 15, 'ON_SALE', '선명한 디스플레이와 스타일러스 펜을 지원하는 휴대용 태블릿.', 'https://images.kimleewontech.click/products/tablet-11.png', NOW(), NOW()),
       (25, @admin_id, '외장 하드디스크 4TB', 3000, 0, 'SOLDOUT', '대용량 데이터 백업과 보관에 적합한 USB 3.0 외장 하드디스크.', 'https://images.kimleewontech.click/products/hdd-external.png', NOW(), NOW()),
       (26, @admin_id, 'Wi-Fi 6 공유기', 1000, 30, 'ON_SALE', '고속 무선 네트워크와 다중 기기 연결을 지원하는 듀얼 밴드 공유기.', 'https://images.kimleewontech.click/products/router-wifi6.png', NOW(), NOW()),
       (27, @admin_id, 'USB 콘덴서 마이크', 3000, 22, 'ON_SALE', '노이즈 감소 기능과 고음질 녹음을 지원하는 스트리밍 및 화상회의용 마이크.', 'https://images.kimleewontech.click/products/microphone-usb.png', NOW(), NOW()),
       (28, @admin_id, '27인치 4K 모니터', 2000, 0, 'SOLDOUT', '4K UHD 해상도와 IPS 패널을 탑재해 선명한 색상과 디테일을 제공하는 모니터.', 'https://images.kimleewontech.click/products/monitor-4k.png', NOW(), NOW()),
       (29, @admin_id, '게이밍 헤드셋 스탠드', 3000, 40, 'ON_SALE', '책상 위 헤드셋을 깔끔하게 보관할 수 있는 RGB 조명 지원 스탠드.', 'https://images.kimleewontech.click/products/headset-stand.png', NOW(), NOW()),
       (30, @admin_id, 'PCIe 4.0 NVMe SSD 2TB', 2000, 8, 'ON_SALE', '최대 7400MB/s 읽기 속도를 지원하는 고성능 내부 저장장치.', 'https://images.kimleewontech.click/products/ssd-2tb.png', NOW(), NOW()),
       (31, @admin_id, '웹캠 조명 키트', 3000, 0, 'SOLDOUT', '밝기와 색온도 조절이 가능한 LED 조명으로 화상회의와 방송 환경을 개선하는 키트.', 'https://images.kimleewontech.click/products/webcam-light.png', NOW(), NOW())
AS new
ON DUPLICATE KEY UPDATE
    image_url  = new.image_url,
    updated_at = NOW();