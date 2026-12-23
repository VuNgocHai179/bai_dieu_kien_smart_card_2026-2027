import javax.smartcardio.*;

/**
 * Ket noi PC/SC toi the (the mo phong cua JCIDE hoac the that).
 */
public class TheCard {

    private final Card card;
    private final CardChannel channel;

    public TheCard(int... aid) throws CardException {
        CardTerminal found = null;
        for (CardTerminal t : TerminalFactory.getDefault().terminals().list()) {
            if (t.isCardPresent()) {
                found = t;
                break;
            }
        }
        if (found == null) {
            throw new CardException("Khong thay the nao tren dau doc. Trong JCIDE: Tool > IDE Options > tich Enable PCSC Interface, roi Terminate va Run lai.");
        }
        System.out.println("Dau doc: " + found.getName());
        card = found.connect("*");
        channel = card.getBasicChannel();

        byte[] aidBytes = new byte[aid.length];
        for (int i = 0; i < aid.length; i++) {
            aidBytes[i] = (byte) aid[i];
        }
        ResponseAPDU r = channel.transmit(new CommandAPDU(0x00, 0xA4, 0x04, 0x00, aidBytes, 256));
        if (r.getSW() != 0x9000) {
            throw new CardException("Khong chon duoc Applet, SW = " + sw(r));
        }
    }

    public ResponseAPDU send(int ins, int p1, byte[] data) throws CardException {
        return channel.transmit(new CommandAPDU(0x80, ins, p1, 0x00, data, 256));
    }

    /** Gui lenh, bao loi neu SW khac 90 00. */
    public byte[] sendOk(int ins, int p1, byte[] data) throws CardException {
        ResponseAPDU r = send(ins, p1, data);
        if (r.getSW() != 0x9000) {
            throw new CardException(String.format("Lenh INS %02X loi, SW = %s", ins, sw(r)));
        }
        return r.getData();
    }

    public void close() throws CardException {
        card.disconnect(false);
    }

    public static String sw(ResponseAPDU r) {
        return String.format("%02X %02X", r.getSW1(), r.getSW2());
    }

    public static String hex(byte[] data) {
        StringBuilder s = new StringBuilder();
        for (byte b : data) {
            s.append(String.format("%02X", b));
        }
        return s.toString();
    }
}
