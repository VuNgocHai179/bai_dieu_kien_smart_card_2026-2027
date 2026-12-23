# Bài 1 – Nhận chuỗi từ máy chủ và gửi trả lại

| | |
|---|---|
| **Sinh viên** | Vu Ngoc Hai |
| **Ngày sinh** | 17/09/2004 |
| **Mã sinh viên** | CT070318 |
| **Lớp** | CT7C |

## 1. Danh sách applet

| Package (AID) | Applet | AID applet |
|---|---|---|
| `bai1` (`112233445501`) | `Bai1` | `11223344550101` |

## 2. Cách chạy

1. Mở `bai1.jcsln` bằng JCIDE.
2. Bấm **Build**, rồi **Run** hoặc **Debug** để nạp applet vào thẻ mô phỏng.
3. Trong cửa sổ `solution:bai1`, tab **Apdu**, chọn **Binary**, dán từng dòng lệnh vào ô rồi bấm **Send**. Kết quả hiện ở tab **Information**. Dòng `00 A4 04 00 ...` là lệnh chọn applet, phải gửi trước.
   Với phiên bản JCIDE dùng được **Debug Shell**: chọn applet bằng `/select <AID>` rồi gửi lệnh bằng `/send <hex>`.

**Cấu trúc lệnh:** `CLA INS P1 P2 [Lc Data] [Le]`, viết ở dạng hex. **CLA = `80`**, P2 = `00`.

**Chạy chương trình host** với thẻ mô phỏng trong JCIDE:

1. Mở **Tool > IDE Options > Run/Debug > Configuration**, tích **Enable PCSC Interface**, bấm **OK**. Mỗi lần mở lại JCIDE phải tích lại.
2. Nếu đang Run thì bấm **Terminate**, rồi **Run** lại. Tuỳ chọn chỉ có tác dụng với lần Run sau khi tích.
3. Giữ JCIDE đang Run, mở cửa sổ lệnh và chạy:

```text
cd host
javac *.java
java HostBai1
```

Dữ liệu mẫu (ASCII không dấu, 46 byte nên Lc = `2E`): `CT070318;Vu Ngoc Hai;Phong Ky Thuat;01/09/2026`

## 3. Hướng dẫn

| INS | P1 | Chức năng | Trả về |
|---|---|---|---|
| `00` | `00` | Nhận chuỗi `maNV;hoTen;phongBan;ngayVaoLam` (1 đến 255 byte) | Đúng chuỗi đã gửi |
| `01` | `01` đến `04` | In riêng mã NV / họ tên / phòng ban / ngày vào làm | Một trường |

```text
00 A4 04 00 07 11 22 33 44 55 01 01 00
80 00 00 00 2E 43 54 30 37 30 33 31 38 3B 56 75 20 4E 67 6F 63 20 48 61 69 3B 50 68 6F 6E 67 20 4B 79 20 54 68 75 61 74 3B 30 31 2F 30 39 2F 32 30 32 36 00
80 01 01 00 00
80 01 02 00 00
80 01 03 00 00
80 01 04 00 00
```

Trong Debug Shell:

```text
/select 11223344550101
/send 800000002E43543037303331383B5675204E676F63204861693B50686F6E67204B792054687561743B30312F30392F3230323600
/send 8001010000
/send 8001020000
/send 8001030000
/send 8001040000
```

Kết quả lần lượt: cả chuỗi, `CT070318`, `Vu Ngoc Hai`, `Phong Ky Thuat`, `01/09/2026`, đều kèm `9000`.

`HostBai1` gửi chuỗi, so sánh chuỗi nhận về rồi tách và in từng thông tin ra màn hình:

```text
Gui : CT070318;Vu Ngoc Hai;Phong Ky Thuat;01/09/2026
Nhan: CT070318;Vu Ngoc Hai;Phong Ky Thuat;01/09/2026
Chuoi nhan GIONG chuoi gui
Ma nhan vien: CT070318
Ho ten      : Vu Ngoc Hai
Phong ban   : Phong Ky Thuat
Ngay vao lam: 01/09/2026
```

## 4. Bảng mã trạng thái (SW)

| SW | Ý nghĩa |
|---|---|
| `9000` | Thành công |
| `6E00` / `6D00` | CLA / INS không được hỗ trợ |
| `6700` | Sai độ dài dữ liệu |
| `6B00` | Sai P1/P2 |
| `6984` | Chuỗi thiếu trường cần in |
| `6985` | Chưa có dữ liệu |
