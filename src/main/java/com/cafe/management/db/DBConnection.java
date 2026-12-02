package com.cafe.management.db;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DBConnection {

    private static final Properties PROPS = new Properties();
    private static String jdbcUrl;
    private static String username;
    private static String password;
    private static volatile boolean initialized = false;
    private static volatile String initError = null;

    static {
        loadConfig();
    }

    public static synchronized void loadConfig() {
        try (InputStream in = DBConnection.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in != null) {
                PROPS.load(in);
            }
            String driver = PROPS.getProperty("db.driver", "com.mysql.cj.jdbc.Driver");
            Class.forName(driver);

            String host = PROPS.getProperty("db.host", "localhost");
            String port = PROPS.getProperty("db.port", "3306");
            String dbName = PROPS.getProperty("db.name", "cafe_management");
            String params = PROPS.getProperty("db.params",
                    "useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&createDatabaseIfNotExist=true");

            String envUrl = System.getenv("CAFE_DB_URL");
            String envUser = System.getenv("CAFE_DB_USER");
            String envPass = System.getenv("CAFE_DB_PASSWORD");

            jdbcUrl = (envUrl != null && !envUrl.trim().isEmpty())
                    ? envUrl.trim()
                    : "jdbc:mysql://" + host + ":" + port + "/" + dbName + "?" + params;
            username = (envUser != null && !envUser.trim().isEmpty())
                    ? envUser.trim()
                    : PROPS.getProperty("db.username", "root");
            password = (envPass != null)
                    ? envPass
                    : PROPS.getProperty("db.password", "");
        } catch (Exception e) {
            initError = "Failed to load MySQL JDBC driver/config: " + e.getMessage();
            e.printStackTrace();
        }
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(jdbcUrl, username, password);
    }

    public static String getJdbcUrl() {
        return jdbcUrl;
    }

    public static boolean isInitialized() {
        return initialized;
    }

    public static void setInitialized(boolean initialized) {
        DBConnection.initialized = initialized;
    }

    public static String getInitError() {
        return initError;
    }

    public static void setInitError(String initError) {
        DBConnection.initError = initError;
    }
}
