package bai1;

import javacard.framework.*;

/**
 * Bai 1: Nhan chuoi "maNV;hoTen;phongBan;ngayVaoLam" tu may chu va gui tra lai
 * AID: 11 22 33 44 55 01 01
 */
public class Bai1 extends Applet {

    private static final byte CLA_APPLET = (byte) 0x80;

    private static final byte INS_GUI_LAI   = (byte) 0x00; // Nhan chuoi va tra lai dung chuoi do
    private static final byte INS_IN_TRUONG = (byte) 0x01; // In rieng 1 truong, P1 = 1..4

    private static final byte SEPARATOR = (byte) ';';
    private static final short MAX_SIZE = (short) 255;

    // Chuoi vua nhan, luu tren RAM
    private byte[] tempBuffer;
    private short[] dataLength;

    private Bai1() {
        tempBuffer = JCSystem.makeTransientByteArray(MAX_SIZE, JCSystem.CLEAR_ON_DESELECT);
        dataLength = JCSystem.makeTransientShortArray((short) 1, JCSystem.CLEAR_ON_DESELECT);
    }

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new Bai1().register(bArray, (short) (bOffset + 1), bArray[bOffset]);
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
            case INS_GUI_LAI:
                guiLai(apdu);
                break;

            case INS_IN_TRUONG:
                if (dataLength[0] == 0) {
                    ISOException.throwIt(ISO7816.SW_CONDITIONS_NOT_SATISFIED);
                }
                byte p1 = buf[ISO7816.OFFSET_P1];
                if (p1 < 1 || p1 > 4) {
                    ISOException.throwIt(ISO7816.SW_WRONG_P1P2);
                }
                sendField(apdu, (byte) (p1 - 1));
                break;

            default:
                ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }

    private void guiLai(APDU apdu) {
        dataLength[0] = 0;
        dataLength[0] = receiveData(apdu);

        apdu.setOutgoing();
        apdu.setOutgoingLength(dataLength[0]);
        apdu.sendBytesLong(tempBuffer, (short) 0, dataLength[0]);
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
        short len = dataLength[0];
        byte currentField = 0;
        short start = 0;
        short end = len;

        for (short i = 0; i < len; i++) {
            if (tempBuffer[i] == SEPARATOR) {
                if (currentField == targetField) {
                    end = i;
                    break;
                }
                currentField++;
                start = (short) (i + 1);
            }
        }

        if (currentField != targetField) {
            ISOException.throwIt(ISO7816.SW_DATA_INVALID); // 69 84: chuoi thieu truong
        }

        short fieldLen = (short) (end - start);
        Util.arrayCopyNonAtomic(tempBuffer, start, buf, (short) 0, fieldLen);
        apdu.setOutgoingAndSend((short) 0, fieldLen);
    }
}
