import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.RSAPublicKeySpec;
import java.util.Scanner;
import javax.smartcardio.ResponseAPDU;

/**
 * Bai 5 - Chuong trinh host: gui PIN, nho the ky du lieu, kiem tra chu ky bang khoa cong khai cua the.
 * Viec kiem tra chu ky chay hoan toan tren host, the chi xuat khoa cong khai.
 * Cach chay: java HostBai5
 */
public class HostBai5 {

    public static void main(String[] args) throws Exception {
        Scanner in = new Scanner(System.in, "UTF-8");
        TheCard the = new TheCard(0x11, 0x22, 0x33, 0x44, 0x55, 0x05, 0x01);
        try {
            BigInteger n = new BigInteger(1, the.sendOk(0x40, 0x01, new byte[0]));
            BigInteger e = new BigInteger(1, the.sendOk(0x40, 0x02, new byte[0]));
            PublicKey khoaCongKhai = KeyFactory.getInstance("RSA").generatePublic(new RSAPublicKeySpec(n, e));
            System.out.println("Khoa cong khai n = " + n.toString(16).toUpperCase());
            System.out.println("Khoa cong khai e = " + e);

            if (!xacThucPin(the, in)) {
                return;
            }

            System.out.print("Du lieu can ky: ");
            byte[] duLieu = in.nextLine().getBytes(StandardCharsets.UTF_8);
            if (duLieu.length == 0 || duLieu.length > 255) {
                System.out.println("Du lieu phai dai tu 1 den 255 byte");
                return;
            }
            byte[] chuKy = the.sendOk(0x30, 0x00, duLieu);
            System.out.println("Chu ky (" + chuKy.length + " byte) = " + TheCard.hex(chuKy));
            System.out.println("Kiem tra chu ky: " + ketQua(kiemTra(khoaCongKhai, duLieu, chuKy)));

            duLieu[0] ^= 0x01;
            System.out.println("Kiem tra khi du lieu bi sua 1 bit: " + ketQua(kiemTra(khoaCongKhai, duLieu, chuKy)));
        } finally {
            the.close();
        }
    }

    private static boolean xacThucPin(TheCard the, Scanner in) throws Exception {
        while (true) {
            System.out.print("Nhap PIN (4 chu so): ");
            ResponseAPDU r = the.send(0x20, 0x00, in.nextLine().trim().getBytes(StandardCharsets.UTF_8));
            int sw = r.getSW();
            if (sw == 0x9000) {
                System.out.println("PIN dung");
                return true;
            }
            if (sw == 0x6983 || sw == 0x63C0) {
                System.out.println("The da bi khoa (SW = " + TheCard.sw(r) + ")");
                return false;
            }
            if ((sw & 0xFFF0) == 0x63C0) {
                System.out.println("Sai PIN, con " + (sw & 0x0F) + " lan thu");
            } else {
                System.out.println("PIN phai gom dung 4 chu so (SW = " + TheCard.sw(r) + ")");
            }
        }
    }

    private static boolean kiemTra(PublicKey khoa, byte[] duLieu, byte[] chuKy) throws Exception {
        Signature sig = Signature.getInstance("SHA1withRSA"); // Khop voi ALG_RSA_SHA_PKCS1 tren the
        sig.initVerify(khoa);
        sig.update(duLieu);
        return sig.verify(chuKy);
    }

    private static String ketQua(boolean hopLe) {
        return hopLe ? "HOP LE" : "KHONG HOP LE";
    }
}
