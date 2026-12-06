package com.poly.quanlyamnhac.register;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.poly.quanlyamnhac.register.AppClient.Resp;
import com.poly.quanlyamnhac.register.UserDb.Row;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mindrot.jbcrypt.BCrypt;

/**
 * Test tích hợp module ĐĂNG KÝ (BR-REG-01 → BR-REG-12), 1 phương thức = 1 test case REG-xx
 * trong file Test_Case_Module_Dang_Ky.xlsx. Yêu cầu: Tomcat đang chạy ứng dụng, CSDL test sẵn sàng.
 * Gửi request thật tới POST /register và đối chiếu bảng Users.
 */
class RegisterIntegrationTest {

    // ===== Bộ dữ liệu gốc BASE (xem sheet "Quy ước") =====
    static final String B_USER = "newuser01";
    static final String B_PASS = "Abcd1234";
    static final String B_NAME = "Nguyen Van A";
    static final String B_EMAIL = "newuser01@gmail.com";

    private final UserDb db = new UserDb();
    private AppClient app;
    private final Set<String> usernames = new HashSet<>();
    private final Set<String> emails = new HashSet<>();

    // ---------------------------------------------------------------- vòng đời
    @BeforeAll
    static void kiemTraMoiTruong() {
        assumeTrue(TestEnv.isIsolatedTestDatabase(),
                "Suite có thao tác xóa dữ liệu Users; chỉ chạy với -Ddb.url trỏ tới database có tên chứa test.");
        try {
            Resp r = new AppClient().get(TestEnv.P_LOGIN);
            assumeTrue(r.status() < 500, "Ứng dụng trả HTTP " + r.status() + " tại " + TestEnv.BASE_URL);
        } catch (Exception e) {
            assumeTrue(false, "Không kết nối được ứng dụng tại " + TestEnv.BASE_URL + " (" + e + ")");
        }
        try {
            new UserDb().count();
        } catch (Exception e) {
            assumeTrue(false, "Không kết nối được CSDL (" + e.getMessage() + "). Kiểm tra -Ddb.url/-Ddb.user/-Ddb.pass");
        }
    }

    @BeforeEach
    void batDau() throws Exception {
        app = new AppClient();
        usernames.clear();
        emails.clear();
        usernames.add(B_USER);
        emails.add(B_EMAIL);
        db.cleanup(usernames, emails);          // đảm bảo chưa có newuser01
    }

    @AfterEach
    void don() throws Exception {
        db.cleanup(usernames, emails);          // xóa tài khoản test (không đụng tới tài khoản demo)
    }

    // ---------------------------------------------------------------- tiện ích
    /** Tạo form đăng ký = BASE, ghi đè bằng các cặp (khóa, giá trị) truyền vào. */
    private static Map<String, String> f(String... kv) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("username", B_USER);
        m.put("password", B_PASS);
        m.put("fullname", B_NAME);
        m.put("email", B_EMAIL);
        for (int i = 0; i < kv.length; i += 2) m.put(kv[i], kv[i + 1]);
        return m;
    }

    private Resp submit(Map<String, String> form) throws Exception {
        return submit(app, form);
    }

    private Resp submit(AppClient c, Map<String, String> form) throws Exception {
        if (form.get("username") != null) usernames.add(form.get("username"));
        if (form.get("email") != null) emails.add(form.get("email"));
        return c.postForm(TestEnv.P_REGISTER, form);
    }

    /** Mong đợi BỊ TỪ CHỐI: không tạo tài khoản, ở lại trang đăng ký, không lỗi 404/500. */
    private Resp assertRejected(Map<String, String> form) throws Exception {
        long before = db.count();
        Resp r = submit(form);
        assertEquals(200, r.status(), "Mong đợi ở lại trang đăng ký (HTTP 200) nhưng nhận HTTP " + r.status()
                + " tại " + r.path());
        assertTrue(r.path().endsWith(TestEnv.P_REGISTER),
                "Không được chuyển trang khi dữ liệu sai; đang ở " + r.path());
        assertFalse(r.body().contains(TestEnv.MSG_SUCCESS), "Không được hiện thông báo đăng ký thành công");
        assertEquals(before, db.count(), "Số bản ghi Users bị thay đổi dù dữ liệu không hợp lệ");
        return r;
    }

    /** Mong đợi THÀNH CÔNG: chuyển về /login và có bản ghi trong Users. */
    private Row assertAccepted(Map<String, String> form) throws Exception {
        Resp r = submit(form);
        assertEquals(200, r.status(), "Mong đợi HTTP 200 sau khi chuyển về /login nhưng nhận " + r.status()
                + " tại " + r.path());
        assertTrue(r.path().endsWith(TestEnv.P_LOGIN), "Mong đợi chuyển về /login; đang ở " + r.path());
        Row row = db.find(form.get("username"));
        assertNotNull(row, "Không thấy bản ghi '" + form.get("username") + "' trong bảng Users");
        return row;
    }

    private static String rep(String s, int n) { return s.repeat(n); }

    // ================================================================ BR-REG-01 (bắt buộc)
    @Test @DisplayName("REG-01 Đăng ký hợp lệ (positive chính)")
    void REG_01_dangKyHopLe() throws Exception {
        Row row = assertAccepted(f());
        assertEquals(B_NAME, row.fullname());
        assertEquals(B_EMAIL, row.email());
    }

    @Test @DisplayName("REG-02 Bỏ trống username")
    void REG_02_trongUsername() throws Exception { assertRejected(f("username", "")); }

    @Test @DisplayName("REG-03 Bỏ trống password")
    void REG_03_trongPassword() throws Exception { assertRejected(f("password", "")); }

    @Test @DisplayName("REG-04 Bỏ trống fullname")
    void REG_04_trongFullname() throws Exception { assertRejected(f("fullname", "")); }

    @Test @DisplayName("REG-05 Bỏ trống email")
    void REG_05_trongEmail() throws Exception { assertRejected(f("email", "")); }

    @Test @DisplayName("REG-06 username chỉ gồm khoảng trắng")
    void REG_06_usernameKhoangTrang() throws Exception { assertRejected(f("username", "   ")); }

    @Test @DisplayName("REG-07 fullname chỉ gồm khoảng trắng")
    void REG_07_fullnameKhoangTrang() throws Exception { assertRejected(f("fullname", "   ")); }

    @Test @DisplayName("REG-08 email chỉ gồm khoảng trắng")
    void REG_08_emailKhoangTrang() throws Exception { assertRejected(f("email", "   ")); }

    @Test @DisplayName("REG-09 Bỏ trống cả 4 trường")
    void REG_09_trongTatCa() throws Exception {
        assertRejected(f("username", "", "password", "", "fullname", "", "email", ""));
    }

    // ================================================================ BR-REG-02, 03 (trùng)
    @Test @DisplayName("REG-10 username trùng tài khoản có sẵn (dat)")
    void REG_10_trungUsername() throws Exception {
        assumeTrue(db.exists("dat"), "Cần có tài khoản demo 'dat' trong CSDL");
        Resp r = assertRejected(f("username", "dat"));
        assertTrue(r.body().contains(TestEnv.MSG_DUP_USER), "Không thấy thông báo \"" + TestEnv.MSG_DUP_USER + "\"");
    }

    @Test @DisplayName("REG-11 email trùng tài khoản có sẵn")
    void REG_11_trungEmail() throws Exception {
        String e1 = db.emailOf("dat");
        assumeTrue(e1 != null, "Cần tài khoản demo 'dat' có email");
        Resp r = assertRejected(f("email", e1));
        assertTrue(r.body().contains(TestEnv.MSG_DUP_EMAIL), "Không thấy thông báo \"" + TestEnv.MSG_DUP_EMAIL + "\"");
    }

    @Test @Disabled("Tài liệu chưa quy định phân biệt hoa/thường (Q2): chạy thủ công và ghi hành vi thực tế")
    @DisplayName("REG-12 username trùng nhưng khác hoa/thường")
    void REG_12_trungKhacHoaThuong() { }

    // ================================================================ BR-REG-04 (username)
    @Test @DisplayName("REG-13 username 1 ký tự (dưới biên)")
    void REG_13_user1() throws Exception { assertRejected(f("username", "a")); }

    @Test @DisplayName("REG-14 username 2 ký tự (biên dưới)")
    void REG_14_user2() throws Exception { assertAccepted(f("username", "ab")); }

    @Test @DisplayName("REG-15 username 20 ký tự (biên trên)")
    void REG_15_user20() throws Exception { assertAccepted(f("username", rep("a", 20))); }

    @Test @DisplayName("REG-16 username 21 ký tự (trên biên)")
    void REG_16_user21() throws Exception { assertRejected(f("username", rep("a", 21))); }

    @Test @DisplayName("REG-17 username chứa ký tự đặc biệt")
    void REG_17_userKyTuDacBiet() throws Exception { assertRejected(f("username", "user@01")); }

    @Test @DisplayName("REG-18 username chứa khoảng trắng giữa chuỗi")
    void REG_18_userKhoangTrangGiua() throws Exception { assertRejected(f("username", "user 01")); }

    @Test @DisplayName("REG-19 username chứa chữ có dấu tiếng Việt")
    void REG_19_userCoDau() throws Exception { assertRejected(f("username", "đạt123")); }

    @Test @DisplayName("REG-20 username gồm chữ hoa, chữ thường, số, gạch dưới")
    void REG_20_userHonHop() throws Exception { assertAccepted(f("username", "User_01")); }

    @Test @DisplayName("REG-21 username chứa chuỗi SQL injection")
    void REG_21_userSqlInjection() throws Exception { assertRejected(f("username", "' OR 1=1 --")); }

    // ================================================================ BR-REG-05 (email)
    @Test @DisplayName("REG-22 email thiếu đuôi miền")
    void REG_22_emailThieuDuoi() throws Exception { assertRejected(f("email", "ten@gmail")); }

    @Test @DisplayName("REG-23 email thiếu ký tự @")
    void REG_23_emailThieuAt() throws Exception { assertRejected(f("email", "tengmail.com")); }

    @Test @DisplayName("REG-24 email thiếu phần trước @")
    void REG_24_emailThieuTruocAt() throws Exception { assertRejected(f("email", "@gmail.com")); }

    @Test @DisplayName("REG-25 email đúng 100 ký tự (biên trên)")
    void REG_25_email100() throws Exception {
        String email = rep("a", 90) + "@gmail.com";
        assertEquals(100, email.length());
        Row row = assertAccepted(f("email", email));
        assertEquals(email, row.email(), "Email bị cắt hoặc thay đổi khi lưu");
    }

    @Test @DisplayName("REG-26 email 101 ký tự (trên biên)")
    void REG_26_email101() throws Exception {
        String email = rep("a", 91) + "@gmail.com";
        assertEquals(101, email.length());
        assertRejected(f("email", email));
    }

    @Test @DisplayName("REG-27 email chứa khoảng trắng")
    void REG_27_emailKhoangTrang() throws Exception { assertRejected(f("email", "te n@gmail.com")); }

    // ================================================================ BR-REG-06 (fullname)
    @Test @DisplayName("REG-28 fullname đúng 100 ký tự (biên trên)")
    void REG_28_fullname100() throws Exception {
        Row row = assertAccepted(f("fullname", rep("A", 100)));
        assertEquals(100, row.fullname().length(), "Fullname bị cắt khi lưu");
    }

    @Test @DisplayName("REG-29 fullname 101 ký tự (trên biên)")
    void REG_29_fullname101() throws Exception { assertRejected(f("fullname", rep("A", 101))); }

    @Test @DisplayName("REG-30 fullname tiếng Việt có dấu, có khoảng trắng")
    void REG_30_fullnameTiengViet() throws Exception {
        Row row = assertAccepted(f("fullname", "Nguyễn Văn Đạt"));
        assertEquals("Nguyễn Văn Đạt", row.fullname(), "Họ tên bị sai dấu/lỗi font khi lưu");
    }

    // ================================================================ BR-REG-07, 09 (password)
    @Test @DisplayName("REG-31 password 7 ký tự (dưới biên)")
    void REG_31_pw7() throws Exception { assertRejected(f("password", "Abcdef1")); }

    @Test @DisplayName("REG-32 password 8 ký tự (biên dưới)")
    void REG_32_pw8() throws Exception { assertAccepted(f("password", "Abcdefg1")); }

    @Test @DisplayName("REG-33 password thiếu chữ hoa")
    void REG_33_pwThieuHoa() throws Exception { assertRejected(f("password", "abcdefg1")); }

    @Test @DisplayName("REG-34 password thiếu chữ thường")
    void REG_34_pwThieuThuong() throws Exception { assertRejected(f("password", "ABCDEFG1")); }

    @Test @DisplayName("REG-35 password thiếu chữ số")
    void REG_35_pwThieuSo() throws Exception { assertRejected(f("password", "Abcdefgh")); }

    @Test @DisplayName("REG-36 password yếu kiểu mật khẩu demo (123)")
    void REG_36_pw123() throws Exception { assertRejected(f("password", "123")); }

    @Test @DisplayName("REG-37 password đúng 255 ký tự (biên trên)")
    void REG_37_pw255() throws Exception {
        String pw = "Aa1" + rep("x", 252);
        assertEquals(255, pw.length());
        assertAccepted(f("password", pw));
    }

    @Test @DisplayName("REG-38 password 256 ký tự (trên biên)")
    void REG_38_pw256() throws Exception {
        String pw = "Aa1" + rep("x", 253);
        assertEquals(256, pw.length());
        assertRejected(f("password", pw));
    }

    @Test @DisplayName("REG-39 password có ký tự đặc biệt, thỏa luật độ mạnh")
    void REG_39_pwKyTuDacBiet() throws Exception { assertAccepted(f("password", "Abcd@123")); }

    // ================================================================ BR-REG-08 (xử lý lỗi)
    @Test @DisplayName("REG-40 Dữ liệu không hợp lệ thì không ghi DB và ở lại trang đăng ký")
    void REG_40_khongGhiDb() throws Exception {
        String longUser = rep("a", 21);
        assertRejected(f("username", longUser));
        assertNull(db.find(longUser), "Có bản ghi được tạo dù username không hợp lệ");
    }

    @Test @DisplayName("REG-41 Giữ lại dữ liệu đã nhập khi lỗi (trừ mật khẩu)")
    void REG_41_giuLaiDuLieu() throws Exception {
        Resp r = assertRejected(f("email", "ten@gmail"));
        assertTrue(r.body().contains(B_USER), "Form không giữ lại username");
        assertTrue(r.body().contains(B_NAME), "Form không giữ lại fullname");
        assertTrue(r.body().contains("ten@gmail"), "Form không giữ lại email");
        assertFalse(r.body().contains(B_PASS), "HTML trả về không được chứa mật khẩu đã nhập");
    }

    // ================================================================ BR-REG-10, 11, 12
    @Test @DisplayName("REG-42 Tài khoản mới có role = USER và mật khẩu băm BCrypt")
    void REG_42_roleVaBam() throws Exception {
        Row row = assertAccepted(f());
        assertEquals("USER", row.role(), "role phải là USER");
        assertTrue(row.password().startsWith("$2a$"), "Mật khẩu không phải chuỗi băm BCrypt ($2a$): " + row.password());
        assertFalse(row.password().equals(B_PASS), "Mật khẩu đang lưu dạng thô");
        assertTrue(BCrypt.checkpw(B_PASS, row.password()), "Chuỗi băm không khớp mật khẩu gốc");
    }

    @Test @DisplayName("REG-43 Không tự nâng quyền qua tham số thừa role=ADMIN")
    void REG_43_khongNangQuyen() throws Exception {
        Row row = assertAccepted(f("role", "ADMIN"));
        assertEquals("USER", row.role(), "Tham số role=ADMIN không được ảnh hưởng tới vai trò");
    }

    @Test @DisplayName("REG-44 Đăng ký thành công thì chuyển về /login kèm thông báo")
    void REG_44_thongBaoThanhCong() throws Exception {
        Resp r = submit(f());
        assertEquals(200, r.status(), "HTTP " + r.status() + " tại " + r.path());
        assertTrue(r.path().endsWith(TestEnv.P_LOGIN), "Mong đợi chuyển về /login; đang ở " + r.path());
        assertTrue(r.body().contains(TestEnv.MSG_SUCCESS), "Không thấy thông báo \"" + TestEnv.MSG_SUCCESS + "\"");
    }

    @Test @DisplayName("REG-45 Đăng nhập được ngay sau khi đăng ký")
    void REG_45_dangNhapNgay() throws Exception {
        assertAccepted(f());
        AppClient fresh = new AppClient();
        Resp r = fresh.postForm(TestEnv.P_LOGIN, Map.of("username", B_USER, "password", B_PASS));
        assertEquals(200, r.status(), "Đăng nhập trả HTTP " + r.status() + " tại " + r.path());
        assertTrue(r.path().endsWith(TestEnv.P_HOME), "Mong đợi vào /home sau đăng nhập; đang ở " + r.path());
    }

    // ================================================================ khác
    @Test @DisplayName("REG-46 Nhiều lỗi cùng lúc")
    void REG_46_nhieuLoi() throws Exception {
        assertRejected(f("username", "a", "email", "abc", "password", "123", "fullname", ""));
    }

    @Test @DisplayName("REG-47 Gửi form hai lần liên tiếp với cùng dữ liệu")
    void REG_47_guiHaiLan() throws Exception {
        usernames.add(B_USER);
        CompletableFuture<Resp> a = CompletableFuture.supplyAsync(() -> gui(new AppClient()));
        CompletableFuture<Resp> b = CompletableFuture.supplyAsync(() -> gui(new AppClient()));
        Resp r1 = a.get(), r2 = b.get();
        assertTrue(r1.status() < 500 && r2.status() < 500,
                "Có lần gửi trả lỗi máy chủ: " + r1.status() + " / " + r2.status());
        assertNotNull(db.find(B_USER), "Không có bản ghi nào được tạo");
        // Bảng Users không được có 2 bản ghi trùng username; nếu có, cleanup chỉ xóa theo username nên xem tay
    }

    private Resp gui(AppClient c) {
        try {
            return c.postForm(TestEnv.P_REGISTER, f());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test @DisplayName("REG-48 Ký tự script trong fullname khi hiển thị lại")
    void REG_48_scriptTrongFullname() throws Exception {
        String script = "<script>alert(1)</script>";
        Resp r = submit(f("fullname", script));
        assertTrue(r.status() < 500, "Lỗi máy chủ HTTP " + r.status());
        if (db.find(B_USER) == null) return;      // bị từ chối có kiểm soát: chấp nhận được (Q6)
        AppClient fresh = new AppClient();
        fresh.postForm(TestEnv.P_LOGIN, Map.of("username", B_USER, "password", B_PASS));
        Resp p = fresh.get(TestEnv.P_PROFILE);
        assertTrue(p.status() < 500, "Trang hồ sơ lỗi HTTP " + p.status());
        assertFalse(p.body().contains(script), "Chuỗi script xuất hiện nguyên văn trong trang hồ sơ (nguy cơ XSS)");
    }
}
