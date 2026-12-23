package bai4_host;

import javacard.framework.*;

/**
 * Bai 4 - Applet may chu (host): giu danh sach diem danh va muc luong cua nhan vien
 * AID: 11 22 33 44 55 04 00 00
 */
public class MayChu extends Applet implements LuongInterface {

    private static final byte CLA_APPLET = (byte) 0x80;

    private static final byte INS_IN_DANH_SACH = (byte) 0x00; // In [maNV, soNgayCong] cua moi nhan vien
    private static final byte INS_DIEM_DANH    = (byte) 0x01; // Diem danh nhan vien P1 = maNV

    private static final byte SO_NGAY_TOI_DA = (byte) 31;

    // Chi Applet khach nay duoc lay doi tuong chia se
    private static final byte[] CLIENT_AID = {
        (byte) 0x11, (byte) 0x22, (byte) 0x33, (byte) 0x44,
        (byte) 0x55, (byte) 0x04, (byte) 0x01, (byte) 0x01
    };

    // Ma nhan vien dai 1 byte (truyen qua P1): lay 2 so cuoi, CT070318 -> 18 = 0x12
    private byte[] maNV;
    private byte[] soNgayCong; // Danh sach diem danh
    private byte[] mucLuong;   // Trieu dong/thang

    private MayChu() {
        maNV       = new byte[] { 0x12, 0x01, 0x02, 0x03, 0x04 };
        mucLuong   = new byte[] { 25, 15, 12, 18, 10 };
        soNgayCong = new byte[(short) maNV.length];
    }

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new MayChu().register(bArray, (short) (bOffset + 1), bArray[bOffset]);
    }

    public void process(APDU apdu) {
        if (selectingApplet()) {
            return;
        }

        byte[] buf = apdu.getBuffer();
        if (buf[ISO7816.OFFSET_CLA] != CLA_APPLET) {
            ISOException.throwIt(ISO7816.SW_CLA_NOT_SUPPORTED);
        }

        switch (buf[ISO7816.OFFSET_INS]) {
            case INS_IN_DANH_SACH:
                inDanhSach(apdu);
                break;
            case INS_DIEM_DANH:
                diemDanh(apdu, buf[ISO7816.OFFSET_P1]);
                break;
            default:
                ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }

    public Shareable getShareableInterfaceObject(AID clientAID, byte parameter) {
        if (parameter != (byte) 0x00
                || !clientAID.equals(CLIENT_AID, (short) 0, (byte) CLIENT_AID.length)) {
            return null;
        }
        return this;
    }

    public byte xemLuong(byte ma) {
        short viTri = timNhanVien(ma);
        if (viTri == (short) -1) {
            return KHONG_TON_TAI;
        }
        return mucLuong[viTri];
    }

    // Tra ve vi tri cua nhan vien trong danh sach, -1 neu khong co
    private short timNhanVien(byte ma) {
        for (short i = 0; i < (short) maNV.length; i++) {
            if (maNV[i] == ma) {
                return i;
            }
        }
        return (short) -1;
    }

    private void inDanhSach(APDU apdu) {
        byte[] buf = apdu.getBuffer();
        short len = 0;
        for (short i = 0; i < (short) maNV.length; i++) {
            buf[len++] = maNV[i];
            buf[len++] = soNgayCong[i];
        }
        apdu.setOutgoingAndSend((short) 0, len);
    }

    private void diemDanh(APDU apdu, byte ma) {
        byte[] buf = apdu.getBuffer();
        short viTri = timNhanVien(ma);
        if (viTri == (short) -1) {
            ISOException.throwIt(ISO7816.SW_RECORD_NOT_FOUND);
        }
        if (soNgayCong[viTri] >= SO_NGAY_TOI_DA) {
            ISOException.throwIt(ISO7816.SW_CONDITIONS_NOT_SATISFIED);
        }
        soNgayCong[viTri]++;

        buf[0] = ma;
        buf[1] = soNgayCong[viTri];
        apdu.setOutgoingAndSend((short) 0, (short) 2);
    }
}
