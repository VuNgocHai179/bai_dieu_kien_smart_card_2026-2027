import java.nio.charset.StandardCharsets;

/**
 * Bai 1 - Chuong trinh host: gui chuoi thong tin nhan vien xuong the, nhan lai va in rieng tung thong tin.
 * Cach chay: java HostBai1 ["maNV;hoTen;phongBan;ngayVaoLam"]
 */
public class HostBai1 {

    private static final String[] TEN_TRUONG = { "Ma nhan vien", "Ho ten      ", "Phong ban   ", "Ngay vao lam" };

    public static void main(String[] args) throws Exception {
        String gui = args.length > 0 ? args[0] : "CT070318;Vu Ngoc Hai;Phong Ky Thuat;01/09/2026";

        TheCard the = new TheCard(0x11, 0x22, 0x33, 0x44, 0x55, 0x01, 0x01);
        try {
            String nhan = new String(the.sendOk(0x00, 0x00, gui.getBytes(StandardCharsets.UTF_8)), StandardCharsets.UTF_8);
            System.out.println("Gui : " + gui);
            System.out.println("Nhan: " + nhan);
            System.out.println("Chuoi nhan " + (nhan.equals(gui) ? "GIONG" : "KHAC") + " chuoi gui");

            String[] truong = nhan.split(";", -1);
            if (truong.length != TEN_TRUONG.length) {
                System.out.println("Chuoi khong du 4 thong tin");
                return;
            }
            for (int i = 0; i < truong.length; i++) {
                System.out.println(TEN_TRUONG[i] + ": " + truong[i]);
            }
        } finally {
            the.close();
        }
    }
}
