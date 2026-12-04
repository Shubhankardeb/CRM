import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseConnection {
    private static final String URL = "jdbc:h2:file:./crm_db;MODE=MySQL;AUTO_SERVER=TRUE";
    private static final String USER = "sa";
    private static final String PASSWORD = "";
    private static boolean initialized = false;

    public static synchronized Connection getConnection() throws SQLException {
        try {
            Class.forName("org.h2.Driver");
            Connection conn = DriverManager.getConnection(URL, USER, PASSWORD);
            if (!initialized) {
                initializeSchema(conn);
                initialized = true;
            }
            return conn;
        } catch (ClassNotFoundException e) {
            throw new SQLException("H2 JDBC Driver not found. Ensure lib/h2-2.2.224.jar is in your classpath.", e);
        }
    }

    private static void initializeSchema(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            stmt.execute(
                "CREATE TABLE IF NOT EXISTS users (" +
                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                "username VARCHAR(50) UNIQUE NOT NULL, " +
                "password VARCHAR(255) NOT NULL, " +
                "email VARCHAR(100))"
            );

            stmt.execute(
                "CREATE TABLE IF NOT EXISTS projects (" +
                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                "project_name VARCHAR(100) UNIQUE NOT NULL, " +
                "task VARCHAR(255), " +
                "credentials VARCHAR(255), " +
                "documents VARCHAR(255), " +
                "project_date VARCHAR(50))"
            );

            stmt.execute(
                "CREATE TABLE IF NOT EXISTS project_notes (" +
                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                "project_id INT NOT NULL, " +
                "note_title VARCHAR(100) NOT NULL, " +
                "content TEXT, " +
                "UNIQUE (project_id, note_title), " +
                "FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE)"
            );

            stmt.execute(
                "CREATE TABLE IF NOT EXISTS announcements (" +
                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                "post_timestamp BIGINT NOT NULL, " +
                "category VARCHAR(50), " +
                "message TEXT)"
            );

            stmt.execute(
                "CREATE TABLE IF NOT EXISTS calendar_events (" +
                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                "event_date DATE NOT NULL, " +
                "description VARCHAR(255) NOT NULL)"
            );
        }

        try (PreparedStatement checkUser = conn.prepareStatement("SELECT COUNT(*) FROM users");
             ResultSet rs = checkUser.executeQuery()) {
            if (rs.next() && rs.getInt(1) == 0) {
                try (PreparedStatement insertDefault = conn.prepareStatement(
                        "INSERT INTO users (username, password, email) VALUES (?, ?, ?)")) {
                    insertDefault.setString(1, "Shubhankar");
                    insertDefault.setString(2, "admin123");
                    insertDefault.setString(3, "shubhankar@crm.local");
                    insertDefault.executeUpdate();
                }
            }
        }
    }
}
