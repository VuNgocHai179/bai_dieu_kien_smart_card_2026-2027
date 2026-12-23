package bai4_host;

import javacard.framework.Shareable;

/**
 * Bai 4 - Giao dien chia se giua Applet may chu (host) va Applet khach (card)
 */
public interface LuongInterface extends Shareable {

    // Gia tri tra ve khi ma nhan vien khong co trong danh sach
    public static final byte KHONG_TON_TAI = (byte) -1;

    // Tra ve muc luong (trieu dong/thang) cua nhan vien maNV
    public byte xemLuong(byte maNV);
}
