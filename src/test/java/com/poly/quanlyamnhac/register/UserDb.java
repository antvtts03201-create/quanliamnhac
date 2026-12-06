package com.poly.quanlyamnhac.register;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;
import java.util.List;

/** Truy cập trực tiếp bảng Users để kiểm tra kết quả và dọn dữ liệu test. */
final class UserDb {

    /** Tài khoản demo: KHÔNG bao giờ bị xóa khi dọn dữ liệu. */
    static final List<String> DEMO = List.of("admin", "dat", "an", "minh", "huy", "tai");

    record Row(String username, String password, String fullname, String email, String role) {}

    private Connection open() throws SQLException {
        return DriverManager.getConnection(TestEnv.DB_URL, TestEnv.DB_USER, TestEnv.DB_PASS);
    }

    long count() throws SQLException {
        try (Connection c = open(); PreparedStatement ps = c.prepareStatement(
                "SELECT COUNT(*) FROM " + TestEnv.T_USERS);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getLong(1);
        }
    }

    boolean exists(String username) throws SQLException {
        return find(username) != null;
    }

    Row find(String username) throws SQLException {
        try (Connection c = open(); PreparedStatement ps = c.prepareStatement(
                "SELECT " + TestEnv.C_USERNAME + "," + TestEnv.C_PASSWORD + "," + TestEnv.C_FULLNAME + ","
                        + TestEnv.C_EMAIL + "," + TestEnv.C_ROLE
                        + " FROM " + TestEnv.T_USERS + " WHERE " + TestEnv.C_USERNAME + " = ?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                return new Row(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5));
            }
        }
    }

    String emailOf(String username) throws SQLException {
        Row r = find(username);
        return r == null ? null : r.email();
    }

    /** Xóa các tài khoản test (theo username/email đã ghi nhận), trừ tài khoản demo. */
    void cleanup(Collection<String> usernames, Collection<String> emails) throws SQLException {
        String notDemo = " AND " + TestEnv.C_USERNAME + " NOT IN (" + "?,".repeat(DEMO.size() - 1) + "?)";
        try (Connection c = open()) {
            for (String u : usernames) delete(c, TestEnv.C_USERNAME, u, notDemo);
            for (String e : emails) delete(c, TestEnv.C_EMAIL, e, notDemo);
        }
    }

    private void delete(Connection c, String col, String value, String notDemo) throws SQLException {
        if (value == null) return;
        try (PreparedStatement ps = c.prepareStatement(
                "DELETE FROM " + TestEnv.T_USERS + " WHERE " + col + " = ?" + notDemo)) {
            ps.setString(1, value);
            for (int i = 0; i < DEMO.size(); i++) ps.setString(i + 2, DEMO.get(i));
            ps.executeUpdate();
        }
    }
}
