# Bài 2 – Bộ đệm tạm tempBuffer

| | |
|---|---|
| **Sinh viên** | Vu Ngoc Hai |
| **Ngày sinh** | 17/09/2004 |
| **Mã sinh viên** | CT070318 |
| **Lớp** | CT7C |

## 1. Danh sách applet

| Package (AID) | Applet | AID applet |
|---|---|---|
| `bai2` (`112233445502`) | `Bai2` | `11223344550201` |

## 2. Cách chạy

1. Mở `bai2.jcsln` bằng JCIDE.
2. Bấm **Build**, rồi **Run** hoặc **Debug** để nạp applet vào thẻ mô phỏng.
3. Trong cửa sổ `solution:bai2`, tab **Apdu**, chọn **Binary**, dán từng dòng lệnh vào ô rồi bấm **Send**. Kết quả hiện ở tab **Information**. Dòng `00 A4 04 00 ...` là lệnh chọn applet, phải gửi trước.
   Với phiên bản JCIDE dùng được **Debug Shell**: chọn applet bằng `/select <AID>` rồi gửi lệnh bằng `/send <hex>`.

**Cấu trúc lệnh:** `CLA INS P1 P2 [Lc Data] [Le]`, viết ở dạng hex. **CLA = `80`**, P2 = `00`.

Dữ liệu mẫu (ASCII không dấu, 46 byte nên Lc = `2E`): `CT070318;Vu Ngoc Hai;Phong Ky Thuat;01/09/2026`

## 3. Hướng dẫn

| INS | Chức năng | Trả về |
|---|---|---|
| `00` | Nhập `maNV;hoTenNV;phongBan;ngayVaoLam` vào `tempBuffer` | Không có dữ liệu |
| `01` | In dữ liệu đang có trong bộ đệm | Chuỗi đã nhập, hoặc `6985` nếu bộ đệm trống |
| `02` | Xoá bộ đệm | Không có dữ liệu |

```text
00 A4 04 00 07 11 22 33 44 55 02 01 00
80 00 00 00 2E 43 54 30 37 30 33 31 38 3B 56 75 20 4E 67 6F 63 20 48 61 69 3B 50 68 6F 6E 67 20 4B 79 20 54 68 75 61 74 3B 30 31 2F 30 39 2F 32 30 32 36
80 01 00 00 00
80 02 00 00
80 01 00 00 00
```

Trong Debug Shell:

```text
/select 11223344550201
/send 800000002E43543037303331383B5675204E676F63204861693B50686F6E67204B792054687561743B30312F30392F32303236
/send 8001000000
/send 80020000
/send 8001000000
```

Kết quả lần lượt: `9000`, chuỗi đã nhập + `9000`, `9000`, `6985` (bộ đệm đã xoá).

**a) Lệnh xoá dữ liệu trong bộ đệm**

```java
Util.arrayFillNonAtomic(tempBuffer, (short) 0, MAX_SIZE, (byte) 0x00);
dataLength[0] = 0;
```

"Giải phóng" ở đây là ghi đè nội dung bằng `00`. Vùng RAM vẫn thuộc về applet để dùng lại cho lần sau. Không dùng `tempBuffer = null`, vì lệnh đó chỉ bỏ tham chiếu: dữ liệu vẫn còn trong bộ nhớ.

**b) Vì sao không khai báo bộ đệm bằng `new byte[...]` trong `process()`?**

- **Cạn bộ nhớ:** `new` cấp phát mảng trong EEPROM. `process()` chạy lại với mỗi APDU nên mỗi lệnh chiếm thêm một mảng. Java Card không bắt buộc có bộ gom rác tự động, nên thẻ sẽ hết bộ nhớ.
- **Chậm và hao mòn:** ghi EEPROM chậm hơn RAM nhiều lần và số lần ghi có giới hạn.
- **Lộ dữ liệu:** EEPROM giữ dữ liệu khi mất nguồn, nên thông tin cá nhân còn lại trên thẻ sau khi dùng xong.

**Khai báo ở đâu, dùng bộ nhớ nào?** Khai báo là thuộc tính của applet và cấp phát một lần trong hàm tạo (chạy khi `install`), dùng mảng **transient trên RAM**:

```java
tempBuffer = JCSystem.makeTransientByteArray(MAX_SIZE, JCSystem.CLEAR_ON_DESELECT);
```

Loại `CLEAR_ON_DESELECT` tự xoá nội dung khi chọn applet khác hoặc reset thẻ. Loại `CLEAR_ON_RESET` chỉ xoá khi reset, phù hợp với dữ liệu cần giữ khi chuyển applet.

## 4. Bảng mã trạng thái (SW)

| SW | Ý nghĩa |
|---|---|
| `9000` | Thành công |
| `6E00` / `6D00` | CLA / INS không được hỗ trợ |
| `6700` | Sai độ dài dữ liệu |
| `6985` | Bộ đệm trống |
