package bai3;

import javacard.framework.*;

/**
 * Bai 3: Luu thong tin nhan vien va in theo menu
 * AID: 'E' 'M' 'P' 'C' 'A' 'R' 'D' '0' '1' (45 4D 50 43 41 52 44 30 31)
 * ID nhan vien mac dinh: CT070318
 */
public class Bai3 extends Applet {

    private static final byte CLA_APPLET = (byte) 0x80;

    private static final byte INS_NHAP = (byte) 0x00; // Nhap maNV;hoTen;phongBan;ngayVaoLam
    private static final byte INS_IN   = (byte) 0x01; // In thong tin, P1 = muc trong menu

    // Cac muc cua menu in (P1)
    private static final byte MENU_MA_NV     = (byte) 1;
    private static final byte MENU_HO_TEN    = (byte) 2;
    private static final byte MENU_PHONG_BAN = (byte) 3;
    private static final byte MENU_TAT_CA    = (byte) 4;

    private static final byte SEPARATOR = (byte) ';';
    private static final byte SO_DAU_PHAN_CACH = (byte) 3;
    private static final short MAX_SIZE = (short) 128;
    private static final byte MAX_ID = (byte) 16;

    // ID cua nhan vien (tham so cai dat mac dinh)
    private static final byte[] DEFAULT_ID = { 'C', 'T', '0', '7', '0', '3', '1', '8' };

    private byte[] idNhanVien;  // ID dat khi cai dat (EEPROM)
    private byte[] infoBuffer;  // Thong tin da nhap (EEPROM, khong mat khi reset)
    private short infoLen;
    private byte[] tempBuffer;  // Du lieu dang nhan (RAM)

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new Bai3(bArray, bOffset, bLength);
    }

    private Bai3(byte[] bArray, short bOffset, byte bLength) {
        infoBuffer = new byte[MAX_SIZE];
        infoLen = 0;
        tempBuffer = JCSystem.makeTransientByteArray(MAX_SIZE, JCSystem.CLEAR_ON_DESELECT);

        // bArray: [iLen][AID][cLen][thong tin dieu khien][aLen][du lieu Applet]
        byte iLen = bArray[bOffset];
        short offset = (short) (bOffset + iLen + 1);
        byte cLen = bArray[offset];
        offset = (short) (offset + cLen + 1);
        byte aLen = bArray[offset];
        offset = (short) (offset + 1);

        if (aLen > 0 && aLen <= MAX_ID) {
            // ID truyen qua tham so cai dat
            idNhanVien = new byte[aLen];
            Util.arrayCopy(bArray, offset, idNhanVien, (short) 0, aLen);
        } else {
            idNhanVien = DEFAULT_ID;
        }

        if (iLen == 0) {
            register();
        } else {
            register(bArray, (short) (bOffset + 1), iLen);
        }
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
                nhapThongTin(apdu);
                break;
            case INS_IN:
                inThongTin(apdu, buf[ISO7816.OFFSET_P1]);
                break;
            default:
                ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }

    private void nhapThongTin(APDU apdu) {
        short len = receiveData(apdu);
        kiemTraDinhDang(len);

        // Noi dung va do dai phai doi cung nhau, ke ca khi mat nguon giua chung
        JCSystem.beginTransaction();
        Util.arrayCopy(tempBuffer, (short) 0, infoBuffer, (short) 0, len);
        infoLen = len;
        JCSystem.commitTransaction();
    }

    // Phai co dung 4 truong va khong truong nao rong
    private void kiemTraDinhDang(short len) {
        byte soDau = 0;
        short start = 0;
        for (short i = 0; i <= len; i++) {
            if (i == len || tempBuffer[i] == SEPARATOR) {
                if (i == start) {
                    ISOException.throwIt(ISO7816.SW_WRONG_DATA);
                }
                start = (short) (i + 1);
                if (i < len) {
                    soDau++;
                }
            }
        }
        if (soDau != SO_DAU_PHAN_CACH) {
            ISOException.throwIt(ISO7816.SW_WRONG_DATA);
        }
    }

    private void inThongTin(APDU apdu, byte menu) {
        byte[] buf = apdu.getBuffer();

        // Chua nhap thong tin: chi in duoc ID mac dinh
        if (infoLen == 0 && menu == MENU_MA_NV) {
            short idLen = (short) idNhanVien.length;
            Util.arrayCopyNonAtomic(idNhanVien, (short) 0, buf, (short) 0, idLen);
            apdu.setOutgoingAndSend((short) 0, idLen);
            return;
        }

        switch (menu) {
            case MENU_MA_NV:     // Case 1: In ma nhan vien
                sendField(apdu, (byte) 0);
                break;
            case MENU_HO_TEN:    // Case 2: In ho ten
                kiemTraDaNhap();
                sendField(apdu, (byte) 1);
                break;
            case MENU_PHONG_BAN: // Case 3: In phong ban
                kiemTraDaNhap();
                sendField(apdu, (byte) 2);
                break;
            case MENU_TAT_CA:    // Case 4: In toan bo thong tin
                kiemTraDaNhap();
                Util.arrayCopyNonAtomic(infoBuffer, (short) 0, buf, (short) 0, infoLen);
                apdu.setOutgoingAndSend((short) 0, infoLen);
                break;
            default:
                ISOException.throwIt(ISO7816.SW_WRONG_P1P2);
        }
    }

    private void kiemTraDaNhap() {
        if (infoLen == 0) {
            ISOException.throwIt(ISO7816.SW_CONDITIONS_NOT_SATISFIED);
        }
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

    // Tim va gui truong thu targetField (0: maNV, 1: ho ten, 2: phong ban, 3: ngay vao lam)
    private void sendField(APDU apdu, byte targetField) {
        byte[] buf = apdu.getBuffer();
        short len = infoLen;
        byte currentField = 0;
        short start = 0;
        short end = len;

        for (short i = 0; i < len; i++) {
            if (infoBuffer[i] == SEPARATOR) {
                if (currentField == targetField) {
                    end = i;
                    break;
                }
                currentField++;
                start = (short) (i + 1);
            }
        }

        short fieldLen = (short) (end - start);
        Util.arrayCopyNonAtomic(infoBuffer, start, buf, (short) 0, fieldLen);
        apdu.setOutgoingAndSend((short) 0, fieldLen);
    }
}
