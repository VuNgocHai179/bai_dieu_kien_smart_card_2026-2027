package bai5;

import javacard.framework.*;
import javacard.security.*;

/**
 * Bai 5: Xac thuc PIN, ky so RSA-1024 va xuat khoa cong khai de host kiem tra chu ky
 * AID: 11 22 33 44 55 05 01
 */
public class Bai5 extends Applet {

    private static final byte CLA_APPLET = (byte) 0x80;

    private static final byte INS_VERIFY_PIN     = (byte) 0x20; // Xac thuc PIN (4 chu so ASCII)
    private static final byte INS_GET_TRIES      = (byte) 0x21; // Doc so lan thu con lai
    private static final byte INS_SIGN           = (byte) 0x30; // Ky du lieu host gui xuong
    private static final byte INS_GET_PUBLIC_KEY = (byte) 0x40; // Xuat khoa cong khai

    private static final byte P1_MODULUS  = (byte) 0x01;
    private static final byte P1_EXPONENT = (byte) 0x02;

    private static final byte PIN_LENGTH = (byte) 4;
    private static final byte PIN_TRY_LIMIT = (byte) 3;
    private static final byte[] DEFAULT_PIN = { '1', '2', '3', '4' };

    // 63 Cx: sai PIN, con x lan thu
    private static final short SW_PIN_FAILED = (short) 0x63C0;

    private static final short RSA_BYTES = (short) (KeyBuilder.LENGTH_RSA_1024 / 8);

    private OwnerPIN pin;
    private RSAPrivateKey rsaPrivKey; // Khong co lenh nao xuat khoa nay ra ngoai
    private RSAPublicKey rsaPubKey;
    private Signature rsaSig;
    private byte[] sigBuffer; // Chu ky tam thoi (RAM)

    private Bai5() {
        pin = new OwnerPIN(PIN_TRY_LIMIT, PIN_LENGTH);
        pin.update(DEFAULT_PIN, (short) 0, PIN_LENGTH);

        rsaSig = Signature.getInstance(Signature.ALG_RSA_SHA_PKCS1, false);
        sigBuffer = JCSystem.makeTransientByteArray(RSA_BYTES, JCSystem.CLEAR_ON_DESELECT);

        // Ham tao chi chay khi install nen cap khoa duoc sinh dung 1 lan.
        // Khoa nam trong EEPROM, reset the khong lam mat va khong sinh lai.
        KeyPair keyPair = new KeyPair(KeyPair.ALG_RSA, KeyBuilder.LENGTH_RSA_1024);
        keyPair.genKeyPair();
        rsaPrivKey = (RSAPrivateKey) keyPair.getPrivate();
        rsaPubKey = (RSAPublicKey) keyPair.getPublic();
    }

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new Bai5().register(bArray, (short) (bOffset + 1), bArray[bOffset]);
    }

    // Chon Applet khac thi phai xac thuc PIN lai
    public void deselect() {
        pin.reset();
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
            case INS_VERIFY_PIN:
                verifyPin(apdu);
                break;
            case INS_GET_TRIES:
                buf[0] = pin.getTriesRemaining();
                apdu.setOutgoingAndSend((short) 0, (short) 1);
                break;
            case INS_SIGN:
                sign(apdu);
                break;
            case INS_GET_PUBLIC_KEY:
                getPublicKey(apdu);
                break;
            default:
                ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }

    private void verifyPin(APDU apdu) {
        byte[] buf = apdu.getBuffer();
        if (pin.getTriesRemaining() == 0) {
            ISOException.throwIt(ISO7816.SW_FILE_INVALID); // 69 83: the da bi khoa
        }

        // Sai dinh dang (khong phai 4 chu so) thi bao loi, khong tru so lan thu
        if (buf[ISO7816.OFFSET_LC] != PIN_LENGTH || apdu.setIncomingAndReceive() != PIN_LENGTH) {
            ISOException.throwIt(ISO7816.SW_WRONG_LENGTH);
        }
        for (short i = 0; i < PIN_LENGTH; i++) {
            byte c = buf[(short) (ISO7816.OFFSET_CDATA + i)];
            if (c < (byte) '0' || c > (byte) '9') {
                ISOException.throwIt(ISO7816.SW_WRONG_DATA);
            }
        }

        if (!pin.check(buf, ISO7816.OFFSET_CDATA, PIN_LENGTH)) {
            ISOException.throwIt((short) (SW_PIN_FAILED | pin.getTriesRemaining()));
        }
    }

    private void sign(APDU apdu) {
        byte[] buf = apdu.getBuffer();
        if (!pin.isValidated()) {
            ISOException.throwIt(pin.getTriesRemaining() == 0
                    ? ISO7816.SW_FILE_INVALID                     // 69 83: the da bi khoa
                    : ISO7816.SW_SECURITY_STATUS_NOT_SATISFIED);  // 69 82: chua xac thuc PIN
        }
        if (buf[ISO7816.OFFSET_LC] == 0) {
            ISOException.throwIt(ISO7816.SW_WRONG_LENGTH);
        }

        rsaSig.init(rsaPrivKey, Signature.MODE_SIGN);
        short bytesRead = apdu.setIncomingAndReceive();
        while (bytesRead > 0) {
            rsaSig.update(buf, ISO7816.OFFSET_CDATA, bytesRead);
            bytesRead = apdu.receiveBytes(ISO7816.OFFSET_CDATA);
        }
        short sigLen = rsaSig.sign(buf, (short) 0, (short) 0, sigBuffer, (short) 0);

        apdu.setOutgoing();
        apdu.setOutgoingLength(sigLen);
        apdu.sendBytesLong(sigBuffer, (short) 0, sigLen);
    }

    private void getPublicKey(APDU apdu) {
        byte[] buf = apdu.getBuffer();
        short len = 0;
        switch (buf[ISO7816.OFFSET_P1]) {
            case P1_MODULUS:
                len = rsaPubKey.getModulus(buf, (short) 0);
                break;
            case P1_EXPONENT:
                len = rsaPubKey.getExponent(buf, (short) 0);
                break;
            default:
                ISOException.throwIt(ISO7816.SW_WRONG_P1P2);
        }
        apdu.setOutgoingAndSend((short) 0, len);
    }
}
