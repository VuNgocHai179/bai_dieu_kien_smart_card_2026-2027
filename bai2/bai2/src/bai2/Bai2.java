package bai2;

import javacard.framework.*;

/**
 * Bai 2: Nhap thong tin nhan vien vao bo dem tam tempBuffer (RAM), in ra va xoa bo dem
 * AID: 11 22 33 44 55 02 01
 */
public class Bai2 extends Applet {

    private static final byte CLA_APPLET = (byte) 0x80;

    private static final byte INS_NHAP = (byte) 0x00; // Nhap maNV;hoTenNV;phongBan;ngayVaoLam
    private static final byte INS_IN   = (byte) 0x01; // In du lieu dang co trong bo dem
    private static final byte INS_XOA  = (byte) 0x02; // Xoa (giai phong) bo dem

    private static final short MAX_SIZE = (short) 255;

    // Cap phat dung 1 lan trong ham tao, noi dung nam tren RAM (transient).
    // Khong dung new byte[] trong process(): moi APDU se chiem them EEPROM.
    private byte[] tempBuffer;
    // Do dai du lieu, cung nam tren RAM de mat cung luc voi tempBuffer
    private short[] dataLength;

    private Bai2() {
        tempBuffer = JCSystem.makeTransientByteArray(MAX_SIZE, JCSystem.CLEAR_ON_DESELECT);
        dataLength = JCSystem.makeTransientShortArray((short) 1, JCSystem.CLEAR_ON_DESELECT);
    }

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new Bai2().register(bArray, (short) (bOffset + 1), bArray[bOffset]);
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
            case INS_NHAP:
                xoaBoDem(); // Khong de sot du lieu cua lan nhap truoc
                dataLength[0] = receiveData(apdu);
                break;

            case INS_IN:
                inBoDem(apdu);
                break;

            case INS_XOA:
                xoaBoDem();
                break;

            default:
                ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }

    private void inBoDem(APDU apdu) {
        short len = dataLength[0];
        if (len == 0) {
            ISOException.throwIt(ISO7816.SW_CONDITIONS_NOT_SATISFIED);
        }
        apdu.setOutgoing();
        apdu.setOutgoingLength(len);
        apdu.sendBytesLong(tempBuffer, (short) 0, len);
    }

    // Cau a: lenh xoa du lieu trong bo dem
    private void xoaBoDem() {
        Util.arrayFillNonAtomic(tempBuffer, (short) 0, MAX_SIZE, (byte) 0x00);
        dataLength[0] = 0;
    }

    // Kiem tra Lc, nhan du lieu (co the den thanh nhieu phan) vao tempBuffer, tra ve do dai
    private short receiveData(APDU apdu) {
        byte[] buf = apdu.getBuffer();
        short lc = (short) (buf[ISO7816.OFFSET_LC] & 0xFF);
        if (lc == 0 || lc > MAX_SIZE) {
            ISOException.throwIt(ISO7816.SW_WRONG_LENGTH);
        }

        short bytesRead = apdu.setIncomingAndReceive();
        short offset = 0;
        while (bytesRead > 0) {
            Util.arrayCopyNonAtomic(buf, ISO7816.OFFSET_CDATA, tempBuffer, offset, bytesRead);
            offset += bytesRead;
            bytesRead = apdu.receiveBytes(ISO7816.OFFSET_CDATA);
        }
        return offset;
    }
}
