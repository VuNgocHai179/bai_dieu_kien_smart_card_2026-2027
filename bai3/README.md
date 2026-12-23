# Bài 3 – Lưu thông tin nhân viên, in theo menu

| | |
|---|---|
| **Sinh viên** | Vu Ngoc Hai |
| **Ngày sinh** | 17/09/2004 |
| **Mã sinh viên** | CT070318 |
| **Lớp** | CT7C |

## 1. Danh sách applet

| Package (AID) | Applet | AID applet |
|---|---|---|
| `bai3` (`454D504341524430`) | `Bai3` | `454D50434152443031` |

## 2. Cách chạy

1. Mở `bai3.jcsln` bằng JCIDE.
2. Bấm **Build**, rồi **Run** hoặc **Debug** để nạp applet vào thẻ mô phỏng.
3. Trong cửa sổ `solution:bai3`, tab **Apdu**, chọn **Binary**, dán từng dòng lệnh vào ô rồi bấm **Send**. Kết quả hiện ở tab **Information**. Dòng `00 A4 04 00 ...` là lệnh chọn applet, phải gửi trước.
   Với phiên bản JCIDE dùng được **Debug Shell**: chọn applet bằng `/select <AID>` rồi gửi lệnh bằng `/send <hex>`.

**Cấu trúc lệnh:** `CLA INS P1 P2 [Lc Data] [Le]`, viết ở dạng hex. **CLA = `80`**, P2 = `00`.

Dữ liệu mẫu (ASCII không dấu, 46 byte nên Lc = `2E`): `CT070318;Vu Ngoc Hai;Phong Ky Thuat;01/09/2026`

## 3. Hướng dẫn

- AID: `'E','M','P','C','A','R','D','0','1'` = `45 4D 50 43 41 52 44 30 31`.
- ID nhân viên mặc định: `CT070318`. Có thể đổi bằng tham số cài đặt (1 đến 16 byte, ô `parameter` của applet).

| INS | P1 | Chức năng |
|---|---|---|
| `00` | `00` | Nhập `maNV;hoTen;phongBan;ngayVaoLam` (tối đa 128 byte) |
| `01` | `01` | Case 1: in mã nhân viên |
| `01` | `02` | Case 2: in họ tên |
| `01` | `03` | Case 3: in phòng ban |
| `01` | `04` | Case 4: in toàn bộ thông tin |

```text
00 A4 04 00 09 45 4D 50 43 41 52 44 30 31 00
80 00 00 00 2E 43 54 30 37 30 33 31 38 3B 56 75 20 4E 67 6F 63 20 48 61 69 3B 50 68 6F 6E 67 20 4B 79 20 54 68 75 61 74 3B 30 31 2F 30 39 2F 32 30 32 36
80 01 01 00 00
80 01 02 00 00
80 01 03 00 00
80 01 04 00 00
```

Trong Debug Shell:

```text
/select 454D50434152443031
/send 800000002E43543037303331383B5675204E676F63204861693B50686F6E67204B792054687561743B30312F30392F32303236
/send 8001010000
/send 8001020000
/send 8001030000
/send 8001040000
```

- Trước khi nhập: case 1 trả về ID mặc định, case 2 đến 4 trả về `6985`.
- Chuỗi không đủ đúng 4 trường hoặc có trường rỗng trả về `6A80`, dữ liệu cũ được giữ nguyên.
- Thông tin nằm trong EEPROM nên không mất khi reset. Nội dung và độ dài được ghi trong một giao dịch, mất nguồn giữa chừng cũng không bị lệch.

## 4. Bảng mã trạng thái (SW)

| SW | Ý nghĩa |
|---|---|
| `9000` | Thành công |
| `6E00` / `6D00` | CLA / INS không được hỗ trợ |
| `6700` | Sai độ dài dữ liệu |
| `6B00` | Sai P1/P2 |
| `6985` | Chưa nhập thông tin |
| `6A80` | Dữ liệu sai định dạng |
