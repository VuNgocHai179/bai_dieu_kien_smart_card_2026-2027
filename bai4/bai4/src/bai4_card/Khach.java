package bai4_card;

import javacard.framework.*;
import bai4_host.LuongInterface;

/**
 * Bai 4 - Applet khach (card): in muc luong cua nhan vien bang cach goi xemLuong cua may chu
 * AID: 11 22 33 44 55 04 01 01
 *
 * Lenh: CLA = 80, INS = 10, P1 = ma nhan vien, P2 = 00, Le = 01
 */
public class Khach extends Applet {

    private static final byte CLA_APPLET   = (byte) 0x80;
    private static final byte INS_XEM_LUONG = (byte) 0x10;

    private static final byte[] SERVER_AID = {
        (byte) 0x11, (byte) 0x22, (byte) 0x33, (byte) 0x44,
        (byte) 0x55, (byte) 0x04, (byte) 0x00, (byte) 0x00
    };

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new Khach().register(bArray, (short) (bOffset + 1), bArray[bOffset]);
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
            case INS_XEM_LUONG:
                if (buf[ISO7816.OFFSET_P2] != (byte) 0x00) {
                    ISOException.throwIt(ISO7816.SW_WRONG_P1P2);
                }
                inLuong(apdu, buf[ISO7816.OFFSET_P1]);
                break;
            default:
                ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }

    private void inLuong(APDU apdu, byte maNV) {
        byte luong = layMayChu().xemLuong(maNV);
        if (luong == LuongInterface.KHONG_TON_TAI) {
            ISOException.throwIt(ISO7816.SW_RECORD_NOT_FOUND); // 6A 83: ma nhan vien khong ton tai
        }

        byte[] buf = apdu.getBuffer();
        buf[0] = luong;
        apdu.setOutgoingAndSend((short) 0, (short) 1);
    }

    // Lay doi tuong chia se cua Applet may chu
    private LuongInterface layMayChu() {
        AID serverAID = JCSystem.lookupAID(SERVER_AID, (short) 0, (byte) SERVER_AID.length);
        if (serverAID == null) {
            ISOException.throwIt(ISO7816.SW_CONDITIONS_NOT_SATISFIED); // Chua cai Applet may chu
        }
        LuongInterface sio = (LuongInterface) JCSystem.getAppletShareableInterfaceObject(serverAID, (byte) 0x00);
        if (sio == null) {
            ISOException.throwIt(ISO7816.SW_CONDITIONS_NOT_SATISFIED); // May chu tu choi
        }
        return sio;
    }
}
