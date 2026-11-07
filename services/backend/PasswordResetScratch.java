import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;

public class PasswordResetScratch {
    public static void main(String[] args) throws Exception {
        String url = "jdbc:postgresql://localhost:5432/veltrizkart?options=-c%20TimeZone=Asia/Kolkata";
        String user = "veltrizkart";
        String password = "veltrizkart_local_password";
        
        // This is the BCrypt hash for "admin123"
        String hash = "$2a$10$n5xiH7MuvSVcVG1KybMUAOIeSVWVPuFfzIoM9rzs1MDiDCqOXOfBa"; 

        try (Connection conn = DriverManager.getConnection(url, user, password)) {
            String sql = "UPDATE users SET password_hash = ? WHERE email = ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, hash);
                stmt.setString(2, "test.seller.20260906@example.com");
                int rows = stmt.executeUpdate();
                if (rows > 0) {
                    System.out.println("SUCCESS: Password for test.seller.20260906@example.com has been updated.");
                } else {
                    System.out.println("ERROR: Could not find user test.seller.20260906@example.com in the database.");
                }
            }
        }
    }
}
