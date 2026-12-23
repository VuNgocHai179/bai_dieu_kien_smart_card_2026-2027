# Bài 5 – Xác thực PIN và ký số RSA

| | |
|---|---|
| **Sinh viên** | Vu Ngoc Hai |
| **Ngày sinh** | 17/09/2004 |
| **Mã sinh viên** | CT070318 |
| **Lớp** | CT7C |

## 1. Danh sách applet

| Package (AID) | Applet | AID applet |
|---|---|---|
| `bai5` (`112233445505`) | `Bai5` | `11223344550501` |

## 2. Cách chạy

1. Mở `bai5.jcsln` bằng JCIDE.
2. Bấm **Build**, rồi **Run** hoặc **Debug** để nạp applet vào thẻ mô phỏng.
3. Trong cửa sổ `solution:bai5`, tab **Apdu**, chọn **Binary**, dán từng dòng lệnh vào ô rồi bấm **Send**. Kết quả hiện ở tab **Information**. Dòng `00 A4 04 00 ...` là lệnh chọn applet, phải gửi trước.
   Với phiên bản JCIDE dùng được **Debug Shell**: chọn applet bằng `/select <AID>` rồi gửi lệnh bằng `/send <hex>`.

**Cấu trúc lệnh:** `CLA INS P1 P2 [Lc Data] [Le]`, viết ở dạng hex. **CLA = `80`**, P2 = `00`.

**Chạy chương trình host** với thẻ mô phỏng trong JCIDE:

1. Mở **Tool > IDE Options > Run/Debug > Configuration**, tích **Enable PCSC Interface**, bấm **OK**. Mỗi lần mở lại JCIDE phải tích lại.
2. Nếu đang Run thì bấm **Terminate**, rồi **Run** lại. Tuỳ chọn chỉ có tác dụng với lần Run sau khi tích.
3. Giữ JCIDE đang Run, mở cửa sổ lệnh và chạy:

```text
cd host
javac *.java
java HostBai5
```

## 3. Hướng dẫn

PIN mặc định là `1234` (ASCII `31 32 33 34`).

| INS | P1 | Chức năng | Trả về |
|---|---|---|---|
| `20` | `00` | Xác thực PIN (4 chữ số ASCII) | `9000` nếu đúng, `63Cx` nếu sai (còn x lần thử) |
| `21` | `00` | Đọc số lần thử còn lại | 1 byte |
| `30` | `00` | Ký dữ liệu (1 đến 255 byte), cần PIN | 128 byte chữ ký |
| `40` | `01` / `02` | Xuất khoá công khai: modulus n / số mũ e | 128 byte / `01 00 01` |

```text
00 A4 04 00 07 11 22 33 44 55 05 01 00
80 40 01 00 00
80 40 02 00 00
80 30 00 00 11 48 6F 70 20 64 6F 6E 67 20 6C 61 6F 20 64 6F 6E 67 00
80 20 00 00 04 30 30 30 30
80 20 00 00 04 31 32 33 34
80 30 00 00 11 48 6F 70 20 64 6F 6E 67 20 6C 61 6F 20 64 6F 6E 67 00
```

Trong Debug Shell:

```text
/select 11223344550501
/send 8040010000
/send 8040020000
/send 8030000011486F7020646F6E67206C616F20646F6E6700
/send 802000000430303030
/send 802000000431323334
/send 8030000011486F7020646F6E67206C616F20646F6E6700
```

Kết quả lần lượt: n, e, `6982` (chưa xác thực PIN), `63C2` (sai, còn 2 lần), `9000`, 128 byte chữ ký + `9000`.

**Khoá thẻ:** ba lần sai liên tiếp trả về `63C2`, `63C1`, `63C0`. Từ đó nhập PIN (kể cả đúng) hoặc ký đều trả về `6983`, reset cũng không mở được. Muốn dùng lại phải xoá và cài lại applet, khi đó cặp khoá cũng đổi. PIN sai định dạng trả về `6700` hoặc `6A80` và không bị trừ lượt.

**Kiểm tra chữ ký trên host:** `HostBai5` đọc n và e từ thẻ, tự kiểm tra bằng `SHA1withRSA` của Java:

```text
Khoa cong khai n = DE6B64AFCBE58E43...
Khoa cong khai e = 65537
Nhap PIN (4 chu so): 0000
Sai PIN, con 2 lan thu
Nhap PIN (4 chu so): 1234
PIN dung
Du lieu can ky: Hop dong lao dong
Chu ky (128 byte) = 0376231A6EF48A00...
Kiem tra chu ky: HOP LE
Kiem tra khi du lieu bi sua 1 bit: KHONG HOP LE
```

**Khoá riêng và cặp khoá**

- `genKeyPair()` nằm trong hàm tạo, chỉ chạy khi `install`. Khoá nằm trong EEPROM nên reset không mất và không sinh lại. Để kiểm tra: đọc n, reset thẻ (tab **JCVM**, nút **Reset**), chọn lại applet rồi đọc lại n, hai giá trị giống nhau.
- Không có lệnh nào đọc `rsaPrivKey`, thẻ chỉ xuất n và e.
- `OwnerPIN` lưu số lần thử trong EEPROM nên reset không khôi phục lượt thử. Trạng thái đã xác thực mất khi reset hoặc chọn applet khác.
- Dùng RSA-1024 với SHA-1 (`ALG_RSA_SHA_PKCS1`) như bài thực hành số 6, vì Java Card 2.2.2 không có hằng RSA với SHA-256. Hệ thống thật nên dùng RSA-2048 và SHA-256.

## 4. Bảng mã trạng thái (SW)

| SW | Ý nghĩa |
|---|---|
| `9000` | Thành công |
| `6E00` / `6D00` | CLA / INS không được hỗ trợ |
| `6700` | Sai độ dài dữ liệu |
| `6B00` | Sai P1/P2 |
| `6A80` | Dữ liệu sai định dạng |
| `63Cx` | Sai PIN, còn x lần thử |
| `6982` | Chưa xác thực PIN |
| `6983` | Thẻ đã bị khoá |
