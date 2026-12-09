import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * MySQL connection for Royal Gambit (XAMPP / phpMyAdmin on localhost).
 *
 * Defaults match a fresh XAMPP install: host 127.0.0.1, port 3306, user "root", empty password.
 * Override without editing code:  java -DDB_PASS=secret -DDB_PORT=3307 -cp ".;mysql-connector-j.jar" RoyalGambit
 * (or environment variables DB_HOST, DB_PORT, DB_NAME, DB_USER, DB_PASS).
 */
public class Database {
    static String cfg(String key, String def) {
        String v = System.getProperty(key);
        if (v == null) v = System.getenv(key);
        return v == null ? def : v;
    }

    static final String HOST = cfg("DB_HOST", "127.0.0.1");
    static final String PORT = cfg("DB_PORT", "3306");
    static final String NAME = cfg("DB_NAME", "royal_gambit");
    static final String USER = cfg("DB_USER", "root");
    static final String PASS = cfg("DB_PASS", "");

    private static boolean ready;

    /** Opens a connection; on first use creates the database and tables if they do not exist yet. */
    public static synchronized Connection getConnection() throws SQLException {
        if (!ready) { init(); ready = true; }
        return DriverManager.getConnection(url(NAME), USER, PASS);
    }

    private static String url(String db) {
        return "jdbc:mysql://" + HOST + ":" + PORT + "/" + db
                + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8";
    }

    private static void init() throws SQLException {
        try { Class.forName("com.mysql.cj.jdbc.Driver"); }
        catch (ClassNotFoundException e) {
            throw new SQLException("MySQL driver not found. Put mysql-connector-j-x.x.x.jar on the classpath.");
        }
        try (Connection c = DriverManager.getConnection(url(""), USER, PASS);
             Statement st = c.createStatement()) {
            st.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + NAME + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
        } catch (SQLException e) {
            throw new SQLException("Cannot reach MySQL at " + HOST + ":" + PORT
                    + " - start MySQL in the XAMPP Control Panel. (" + e.getMessage() + ")", e);
        }
        try (Connection c = DriverManager.getConnection(url(NAME), USER, PASS);
             Statement st = c.createStatement()) {
            st.executeUpdate("CREATE TABLE IF NOT EXISTS accounts ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY,"
                    + "username VARCHAR(16) NOT NULL,"
                    + "username_key VARCHAR(16) NOT NULL,"
                    + "nickname VARCHAR(32) NOT NULL,"
                    + "email VARCHAR(255) NOT NULL,"
                    + "pw_hash VARCHAR(255) NOT NULL,"
                    + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,"
                    + "last_login_at TIMESTAMP NULL DEFAULT NULL,"
                    + "UNIQUE KEY uq_username_key (username_key),"
                    + "UNIQUE KEY uq_email (email)"
                    + ") ENGINE=InnoDB");
            st.executeUpdate("CREATE TABLE IF NOT EXISTS user_stats ("
                    + "account_id INT PRIMARY KEY,"
                    + "FOREIGN KEY (account_id) REFERENCES accounts(id) ON DELETE CASCADE"
                    + ") ENGINE=InnoDB");
            st.executeUpdate("CREATE TABLE IF NOT EXISTS login_streaks ("
                    + "account_id INT PRIMARY KEY,"
                    + "FOREIGN KEY (account_id) REFERENCES accounts(id) ON DELETE CASCADE"
                    + ") ENGINE=InnoDB");
            st.executeUpdate("CREATE TABLE IF NOT EXISTS password_resets ("
                    + "account_id INT PRIMARY KEY,"
                    + "code_hash VARCHAR(255) NOT NULL,"
                    + "expires_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,"
                    + "tries INT NOT NULL DEFAULT 0,"
                    + "FOREIGN KEY (account_id) REFERENCES accounts(id) ON DELETE CASCADE"
                    + ") ENGINE=InnoDB");
        }
    }
}