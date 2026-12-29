package com.ucusyonetim.config;

import com.ucusyonetim.util.SessionContext;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * PostgreSQL JDBC bağlantı yöneticisi.
 * Bağlantı bilgilerini src/main/resources/db.properties dosyasından okur.
 */
public final class DatabaseConnection {

    private static final String PROPERTIES_FILE = "db.properties";

    private static final String host;
    private static final String port;
    private static final String dbName;
    private static final String user;
    private static final String password;

    static {
        Properties props = new Properties();
        boolean loaded = false;

        try (InputStream is = DatabaseConnection.class.getClassLoader().getResourceAsStream(PROPERTIES_FILE)) {
            if (is != null) {
                props.load(is);
                loaded = true;
            }
        } catch (IOException e) {
            throw new ExceptionInInitializerError("db.properties dosyası okunamadı: " + e.getMessage());
        }

        if (!loaded) {
            Path fallback = Paths.get("src", "main", "resources", PROPERTIES_FILE);
            if (Files.exists(fallback)) {
                try (InputStream is = Files.newInputStream(fallback)) {
                    props.load(is);
                    loaded = true;
                } catch (IOException e) {
                    throw new ExceptionInInitializerError("db.properties yedek dosyası okunamadı: " + e.getMessage());
                }
            }
        }

        if (!loaded) {
            throw new ExceptionInInitializerError("db.properties dosyası bulunamadı!");
        }

        host = props.getProperty("db.host", "localhost").trim();
        port = props.getProperty("db.port", "5432").trim();
        dbName = props.getProperty("db.name", "ucus_bagaj_db").trim();
        user = props.getProperty("db.user", "postgres").trim();
        password = props.getProperty("db.password", "postgres").trim();

        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            throw new ExceptionInInitializerError("PostgreSQL JDBC sürücüsü yüklenemedi: " + e.getMessage());
        }
    }

    private DatabaseConnection() {
    }

    public static String getHost() {
        return host;
    }

    public static String getPort() {
        return port;
    }

    public static String getDbName() {
        return dbName;
    }

    public static String getUser() {
        return user;
    }

    public static String getPassword() {
        return password;
    }

    /**
     * Uygulama veritabanına (ucus_bagaj_db) yeni bir JDBC bağlantısı açar.
     * Aktif kullanıcı adı ApplicationName olarak gönderilir; audit trigger'ları bunu kaydeder.
     */
    public static Connection getConnection() throws SQLException {
        String url = String.format("jdbc:postgresql://%s:%s/%s", host, port, dbName);
        Properties props = new Properties();
        props.setProperty("user", user);
        props.setProperty("password", password);
        props.setProperty("ApplicationName", SessionContext.getAktifKullaniciAdi());
        return DriverManager.getConnection(url, props);
    }

    /**
     * Veritabanı oluşturma kontrolü için PostgreSQL varsayılan 'postgres' veritabanına bağlanır.
     */
    public static Connection getDefaultPostgresConnection() throws SQLException {
        String url = String.format("jdbc:postgresql://%s:%s/postgres", host, port);
        return DriverManager.getConnection(url, user, password);
    }
}
