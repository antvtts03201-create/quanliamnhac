package com.poly.quanlyamnhac.register;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Cấu hình môi trường test. Có thể ghi đè bằng tham số -D khi chạy Maven. */
final class TestEnv {
    private TestEnv() {}

    private static String prop(String key, String def) {
        String v = System.getProperty(key);
        return (v == null || v.isEmpty()) ? def : v;
    }

    static final String BASE_URL = prop("app.base", "http://localhost:8080/QuanLyAmNhac");

    // Cố ý để trống mặc định để suite không thể xóa dữ liệu trong MusicWeb thật.
    static final String DB_URL = prop("db.url", System.getenv().getOrDefault("MUSICWEB_TEST_DB_URL", ""));
    static final String DB_USER = prop("db.user", System.getenv().getOrDefault("MUSICWEB_TEST_DB_USER", "sa"));
    static final String DB_PASS = prop("db.pass", System.getenv().getOrDefault("MUSICWEB_TEST_DB_PASS", ""));

    static final String T_USERS = prop("db.table", "Users");
    static final String C_USERNAME = prop("db.col.username", "username");
    static final String C_PASSWORD = prop("db.col.password", "password");
    static final String C_FULLNAME = prop("db.col.fullname", "fullname");
    static final String C_EMAIL = prop("db.col.email", "email");
    static final String C_ROLE = prop("db.col.role", "role");

    /** Chỉ cho phép chạy suite có thao tác dọn Users trên DB có tên chứa "test". */
    static boolean isIsolatedTestDatabase() {
        Matcher m = Pattern.compile("(?i)(?:databaseName|database)\\s*=\\s*([^;]+)").matcher(DB_URL);
        return m.find() && m.group(1).toLowerCase(Locale.ROOT).contains("test");
    }

    static final String P_REGISTER = "/register";
    static final String P_LOGIN = "/login";
    static final String P_HOME = "/home";
    static final String P_PROFILE = "/profile";

    static final String MSG_DUP_USER = "Tên đăng nhập đã tồn tại!";
    static final String MSG_DUP_EMAIL = "Email đã được sử dụng!";
    static final String MSG_SUCCESS = "Đăng ký thành công! Hãy đăng nhập.";
}