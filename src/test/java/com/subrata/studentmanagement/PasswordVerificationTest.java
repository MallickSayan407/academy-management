package com.subrata.studentmanagement;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
class PasswordVerificationTest {
    @Test
    void checkStudentPassword() throws Exception {
        Assumptions.assumeTrue(
                "true".equalsIgnoreCase(
                        System.getenv("RUN_MYSQL_PASSWORD_CHECK")
                ),
                "Set RUN_MYSQL_PASSWORD_CHECK=true to run this MySQL test"
        );
        String dbPassword = System.getenv("DB_PASSWORD");
        String studentPassword =
                System.getenv("TEST_STUDENT_PASSWORD");
        assertNotNull(dbPassword,
                "DB_PASSWORD environment variable is required");
        assertNotNull(studentPassword,
                "TEST_STUDENT_PASSWORD environment variable is required");
        String url = System.getenv().getOrDefault(
                "DB_URL",
                "jdbc:mysql://localhost:3306/student_management"
        );
        String username = System.getenv().getOrDefault(
                "DB_USERNAME",
                "root"
        );
        String sql = """
                SELECT password_hash
                FROM user_accounts
                WHERE login_id = ?
                """;
        try (Connection connection = DriverManager.getConnection(
                    url, username, dbPassword);
             PreparedStatement statement =
                    connection.prepareStatement(sql)) {
            statement.setString(1, "s1001");
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalStateException(
                            "Student account s1001 was not found in MySQL"
                    );
                }
                String hash = result.getString("password_hash");
                assertNotNull(hash,
                        "Student password hash must not be null");
                boolean matches = new BCryptPasswordEncoder()
                        .matches(studentPassword, hash);
                System.out.println(
                        "STUDENT PASSWORD CHECK: "
                                + (matches ? "MATCH" : "NO MATCH")
                );
                assertTrue(matches,
                        "The supplied password does not match student s1001");
            }
        }
    }
}