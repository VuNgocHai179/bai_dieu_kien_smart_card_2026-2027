# Bài 4 – Applet máy chủ và Applet khách

| | |
|---|---|
| **Sinh viên** | Vu Ngoc Hai |
| **Ngày sinh** | 17/09/2004 |
| **Mã sinh viên** | CT070318 |
| **Lớp** | CT7C |

## 1. Danh sách applet

| Package (AID) | Applet | AID applet |
|---|---|---|
| `bai4_host` (`11223344550400`) | `MayChu` | `1122334455040000` |
| `bai4_card` (`11223344550401`) | `Khach` | `1122334455040101` |

## 2. Cách chạy

1. Mở `bai4.jcsln` bằng JCIDE.
2. Bấm **Build**, rồi **Run** hoặc **Debug** để nạp applet vào thẻ mô phỏng. `bai4_host` phải được cài trước `bai4_card`.
3. Trong cửa sổ `solution:bai4`, tab **Apdu**, chọn **Binary**, dán từng dòng lệnh vào ô rồi bấm **Send**. Kết quả hiện ở tab **Information**. Dòng `00 A4 04 00 ...` là lệnh chọn applet, phải gửi trước.
   Với phiên bản JCIDE dùng được **Debug Shell**: chọn applet bằng `/select <AID>` rồi gửi lệnh bằng `/send <hex>`.

**Cấu trúc lệnh:** `CLA INS P1 P2 [Lc Data] [Le]`, viết ở dạng hex. **CLA = `80`**, P2 = `00`.

## 3. Hướng dẫn

Hai applet ở hai package khác nhau nên bị tường lửa ngăn cách. Applet khách gọi `xemLuong` qua giao diện chia sẻ `LuongInterface`.

**Lệnh xem lương (applet khách)**

| CLA | INS | P1 | P2 | Le | Trả về |
|---|---|---|---|---|---|
| `80` | `10` | Mã nhân viên | `00` | `01` | 1 byte mức lương (triệu đồng/tháng, hex) |

`P1` chỉ có 1 byte nên mã nhân viên lấy 2 số cuối: CT070318 → 18 = `12` hex.

| Mã NV (hex) | `12` (CT070318) | `01` | `02` | `03` | `04` |
|---|---|---|---|---|---|
| Lương (triệu) | 25 = `19` | 15 = `0F` | 12 = `0C` | 18 = `12` | 10 = `0A` |

```text
00 A4 04 00 08 11 22 33 44 55 04 01 01 00
80 10 12 00 01
80 10 99 00 01
```

Trong Debug Shell:

```text
/select 1122334455040101
/send 8010120001
/send 8010990001
```

Kết quả: `19 90 00` (25 triệu), rồi `6A 83` vì mã `99` không tồn tại.

**Lệnh điểm danh (applet máy chủ)**

| INS | P1 | Chức năng | Trả về |
|---|---|---|---|
| `00` | `00` | In danh sách điểm danh | Các cặp `[mã NV, số ngày công]` |
| `01` | Mã NV | Điểm danh, cộng 1 ngày công (tối đa 31) | `[mã NV, số ngày công mới]` |

```text
00 A4 04 00 08 11 22 33 44 55 04 00 00 00
80 01 12 00 00
80 00 00 00 00
```

Trong Debug Shell:

```text
/select 1122334455040000
/send 8001120000
/send 8000000000
```

Kết quả (vừa cài): `12 01 90 00`, rồi `12 01 01 00 02 00 03 00 04 00 90 00`.

**Luồng gọi:** `Khach` gọi `JCSystem.lookupAID` → `getAppletShareableInterfaceObject` → `MayChu.getShareableInterfaceObject` kiểm tra AID của bên gọi (chỉ chấp nhận `Khach`) và trả về SIO → `Khach` gọi `xemLuong(P1)`. Mã không tồn tại thì `xemLuong` trả về `-1` và `Khach` báo `6A83`.

> Không đổi Instance AID của hai applet này, vì chúng nhận ra nhau theo AID ghi trong code.

## 4. Bảng mã trạng thái (SW)

| SW | Ý nghĩa |
|---|---|
| `9000` | Thành công |
| `6E00` / `6D00` | CLA / INS không được hỗ trợ |
| `6B00` | Sai P1/P2 |
| `6985` | Đã đủ 31 ngày công, hoặc chưa cài applet máy chủ |
| `6A83` | Mã nhân viên không tồn tại |
