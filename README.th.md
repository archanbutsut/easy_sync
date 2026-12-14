# Easy Sync

ไทย | [English](README.md)

Easy Sync คือแอป Android สำหรับติดตั้งบนเครื่องที่เจ้าของเครื่องอนุญาตให้ใช้อ่านการแจ้งเตือน Mobile Banking เพื่อซิงค์ข้อมูลเงินเข้า/ออกไปยัง API ที่กำหนด

- มือถือที่ติดตั้งแอปต้องเปิดอินเทอร์เน็ตตลอดเวลา
- เชื่อม API ด้วย endpoint ที่กรอกในแอป ไม่ต้องใช้ accode
- แอปอ่าน notification เฉพาะเมื่อผู้ใช้เปิด `Notification Access` ให้เอง
- ควรใช้กับเครื่องและบัญชีที่ได้รับอนุญาตเท่านั้น

## ทำงานจริงแล้ว

- มี `NotificationListenerService` สำหรับรับแจ้งเตือนจากแอปธนาคาร
- Parse ข้อความหาเงินเข้า/เงินออก, ยอดเงิน, ชื่อแอป, title/text และเวลา
- ส่งข้อมูลไป API ด้วย `POST JSON`
- ถ้า endpoint เป็น Discord webhook จะส่งเป็น Discord embed อัตโนมัติ
- ถ้ายังไม่ได้ตั้ง endpoint หรือส่งไม่สำเร็จ แอปจะเก็บคิวไว้ในเครื่องแล้ว retry ภายหลัง
- กัน webhook loop จาก Discord notification และข้ามรายการซ้ำภายใน 3 นาที
- รับเฉพาะ notification จากแอปธนาคาร/วอลเล็ตที่รู้จัก ตัดแอปช้อปปิ้งและโซเชียล (Shopee, TikTok ฯลฯ) ออก
- กรองข้อความโฆษณา/โปรโมชั่น และรายการที่ไม่สำเร็จ (บัตรถูกปฏิเสธ) ออกก่อนบันทึก
- ข้อความที่ส่งไม่มีประโยคซ้ำ และเลือกยอดเงินจากบริบท (จำนวนเงิน, ยอด, โอน) แทนราคาในคำโฆษณา
- ข้ามรายการเดียวกันที่ธนาคารสองแอปรายงานซ้ำภายใน 2 นาที
- มีปุ่มเคลียร์รายการและคิวรอส่ง
- UI แยกเป็นหลายหน้า: หน้าแรก, API, รายการ, ตั้งค่า
- หน้าแรกมีบัตรยอดสุทธิวันนี้ พร้อมสัดส่วนเงินเข้า/ออก และกิจกรรมล่าสุด 3 รายการ
- หน้ารายการกรองได้ทั้งหมด/เงินเข้า/เงินออก และแบ่งกลุ่มตามวัน (วันนี้, เมื่อวาน)
- Dashboard แสดงยอดเงินเข้า/ออก, จำนวนรายการ, จำนวนส่งสำเร็จ, คิวรอส่ง, error, และดีเลย์เฉลี่ย
- Animation ปรับใหม่ให้เรียบขึ้น: background นิ่ง, card fade-in สั้น, และ status dot หายใจเบา ๆ
- มีปุ่ม `ส่งทดสอบ` เพื่อยิง payload ตัวอย่างไป API
- มีปุ่มเปิดหน้า `Notification Access`

## Android Studio ที่แนะนำ

ใช้ Android Studio เวอร์ชันล่าสุดสาย Stable:

`Android Studio Quail 1 | 2026.1.1 Patch 2`

ดาวน์โหลดจากหน้า official: <https://developer.android.com/studio>

## Build ที่ยืนยันแล้ว

โปรเจกต์นี้บิ้วผ่านแล้วบนเครื่องนี้ด้วย:

- Gradle Wrapper `9.5.1`
- Android Gradle Plugin `9.2.1`
- Compile SDK `36`
- Build Tools `36.0.0`
- Java `17+` (build ล่าสุดใช้ Java 25)
- App version `1.5.0`
- WorkManager `2.9.1` (คิวและ retry เบื้องหลัง)
- JUnit `4.13.2` (unit test)

คำสั่ง build และ test:

```powershell
.\gradlew.bat --no-daemon assembleDebug testDebugUnitTest
```

APK ที่ได้:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## API ที่ต้องเตรียม

ตั้ง endpoint ในแอปเป็น URL ที่รับ `POST` ได้ เช่น:

```text
https://your-domain.example/easysync/webhook
```

Header ที่แอปส่ง:

```text
Content-Type: application/json; charset=utf-8
User-Agent: EasySync-Android/1.2
```

ตัวอย่าง payload:

```json
{
  "event_id": "com.scb.phone:abcd1234:1783500000000",
  "source": "notification",
  "package_name": "com.scb.phone",
  "app_name": "SCB EASY",
  "title": "เงินเข้า",
  "text": "รับโอน 1,234.56 บาท",
  "raw_text": "เงินเข้า รับโอน 1,234.56 บาท",
  "direction": "IN",
  "amount": 1234.56,
  "amount_cents": 123456,
  "amount_text": "1,234.56",
  "currency": "THB",
  "occurred_at": 1783500000000,
  "received_at": 1783500000123,
  "device_id": "generated-device-id",
  "app_version": "1.5.0",
  "idempotency_key": "com.scb.phone:abcd1234:1783500000000"
}
```

ค่า `direction` มี `IN`, `OUT`, หรือ `UNKNOWN`

## Discord Webhook

ถ้าอยากให้ส่งเข้า Discord ให้สร้าง webhook ใน Discord แล้วเอา URL มากรอกในช่อง API endpoint ได้เลย

URL ที่รองรับ:

```text
https://discord.com/api/webhooks/...
https://discordapp.com/api/webhooks/...
```

เมื่อ endpoint เป็น Discord webhook แอปจะส่ง payload แบบ embed อัตโนมัติ ไม่ใช่ raw JSON ปกติ ตัว embed จะมี:

- สีเขียวสำหรับเงินเข้า
- สีแดงสำหรับเงินออก
- ยอดเงิน
- ประเภทเงินเข้า/ออก
- ชื่อแอปธนาคาร
- Package name
- Device ID
- Event ID
- ข้อความแจ้งเตือนเต็ม

ตัวอย่าง payload Discord:

```json
{
  "username": "Easy Sync",
  "allowed_mentions": {
    "parse": []
  },
  "embeds": [
    {
      "title": "Easy Sync • เงินเข้า",
      "description": "เงินเข้า\nรับโอน 1,234.56 บาท",
      "color": 1482885,
      "fields": [
        {
          "name": "ยอดเงิน",
          "value": "+฿1,234.56",
          "inline": true
        },
        {
          "name": "ประเภท",
          "value": "เงินเข้า",
          "inline": true
        }
      ]
    }
  ]
}
```

## ไม่มี API ให้ใช้ Mock API ก่อน

ในโปรเจกต์มี API ตัวอย่างให้แล้ว อยู่ที่ `mock-api/` ใช้สำหรับทดสอบบนคอมเครื่องนี้

เริ่ม API:

```powershell
powershell -ExecutionPolicy Bypass -File .\mock-api\start.ps1
```

เช็ก API:

```powershell
Invoke-RestMethod http://127.0.0.1:3000/health
```

ถ้าต่อมือถือผ่าน ADB ให้ทำ reverse port:

```powershell
.\.android-sdk\platform-tools\adb.exe reverse tcp:3000 tcp:3000
```

จากนั้นกรอก endpoint นี้ในแอป Easy Sync บนมือถือ:

```text
http://127.0.0.1:3000/easysync/webhook
```

หรือกดปุ่ม `ใช้ Mock API ผ่าน ADB` ในแอปเพื่อใส่ endpoint นี้ให้อัตโนมัติ

กด `ส่งทดสอบ` ในแอป ข้อมูลที่รับได้จะถูกบันทึกที่:

```text
mock-api/logs/events.jsonl
```

หยุด API:

```powershell
powershell -ExecutionPolicy Bypass -File .\mock-api\stop.ps1
```

## ติดตั้งและตั้งค่าบนมือถือ

1. ติดตั้ง APK บนเครื่อง Android ที่ต้องการใช้งาน
2. เปิดอินเทอร์เน็ตไว้ตลอดเวลา
3. เปิดแอป Easy Sync แล้วกรอก API endpoint
4. กด `ส่งทดสอบ` เพื่อเช็กว่า API รับข้อมูลได้
5. เปิดสิทธิ์ `Notification Access` ให้แอป
6. ตั้งค่า Battery เป็น `Unrestricted` หรือปิด battery optimization สำหรับแอป เพื่อให้ซิงค์เบื้องหลังได้ต่อเนื่อง
7. ทดสอบด้วยการให้แอป Mobile Banking ส่ง notification เงินเข้า/ออกจริง

## คิวถาวรและ Retry อัตโนมัติ (1.5.0)

- รายการและสถานะการส่งเก็บใน SQLite (`easy_sync_events.db`) ไม่ใช่ SharedPreferences แล้ว
- คิวไม่ถูกตัดที่ 80 รายการ และแอปไม่ลบรายการเก่าให้เอง
- สถานะต่อรายการ: `PENDING`, `SENDING`, `SUCCESS`, `FAILED` พร้อมจำนวนครั้งที่ลองและ error ล่าสุด
- `WorkManager` ส่งซ้ำเบื้องหลังแบบ exponential backoff (15 วินาที ถึง 3 ชั่วโมง) และรอจนมีอินเทอร์เน็ต
- งานส่งเป็น unique work จึงไม่ทำงานซ้อนกัน และอยู่ต่อหลังปิดแอปหรือรีสตาร์ทเครื่อง
- รายการที่ค้างสถานะ `SENDING` หลังแอปถูกปิดกะทันหัน จะถูกตีกลับเป็น `PENDING` อัตโนมัติ
- ความผิดพลาดถาวร (เช่น HTTP 400) จะหยุด retry อัตโนมัติ และรอให้ผู้ใช้กด "ลองส่งคิวอีกครั้ง"
- ข้อมูลคิวเดิมจากเวอร์ชันก่อนถูก import ครั้งเดียวโดยไม่ลบข้อมูล

### Idempotency

แอปส่ง header `Idempotency-Key` และฟิลด์ `idempotency_key` เท่ากับ `event_id`

ข้อจำกัด: ฝั่ง server ต้องตรวจ key นี้และไม่บันทึกซ้ำเอง ถ้า server ไม่รองรับ แอปยังกันการส่งซ้ำในเครื่องได้
(claim รายการก่อนส่งและไม่ส่งรายการที่ `SUCCESS` แล้ว) แต่รับประกันทั้งระบบไม่ได้

## การทดสอบ

```powershell
.\gradlew.bat --no-daemon testDebugUnitTest
```

Unit test ครอบคลุม: การแยกเงินเข้า/ออก, การเลือกยอดเงิน, การกรองโฆษณา, การกรองรายการไม่สำเร็จ,
duplicate detection, retry/backoff, queue thresholds, HTTPS policy และการอ่านผลตอบกลับ API

## ภาพหน้าจอ

ถ่ายจากเครื่องจริง (Android 16, 720x1608) ปิดข้อมูลส่วนตัวแล้ว: ชื่อบัญชี, endpoint, device ID และเลขบัญชี

| หน้าแรก | API |
| --- | --- |
| <img src="docs/screenshots/01-home.png" width="260" alt="หน้าแรก แสดงยอดสุทธิวันนี้"> | <img src="docs/screenshots/02-api.png" width="260" alt="หน้า API แสดงช่อง endpoint"> |
| **รายการ** | **ตั้งค่า** |
| <img src="docs/screenshots/03-records.png" width="260" alt="หน้ารายการ แบ่งกลุ่มตามวัน"> | <img src="docs/screenshots/04-settings.png" width="260" alt="หน้าตั้งค่า แสดงสถานะคิว"> |

## สัญญาอนุญาต

MIT ดูที่ [LICENSE](LICENSE)

## หมายเหตุความปลอดภัย

ไม่แนะนำให้ปิด Play Protect บนเครื่องใช้งานจริง ควร build เป็น APK ที่ sign ถูกต้อง ติดตั้งจากแหล่งที่เชื่อถือได้ และตรวจสอบเหตุผลหากระบบเตือนความปลอดภัยก่อนใช้งานจริง
