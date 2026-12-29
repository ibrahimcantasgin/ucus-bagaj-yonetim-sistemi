package com.ucusyonetim.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Uygulama başlangıcında PostgreSQL veritabanını, şemayı (tablolar, trigger, stored procedure)
 * ve örnek başlangıç verilerini otomatik olarak kuran sınıf.
 */
public final class DatabaseInitializer {

    private DatabaseInitializer() {
    }

    public static void initialize() throws SQLException, IOException {
        ensureDatabaseExists();
        ensureSchemaAndSeedLoaded();
    }

    private static void ensureDatabaseExists() throws SQLException {
        String dbName = DatabaseConnection.getDbName();
        if (!dbName.matches("^[a-zA-Z0-9_]+$")) {
            throw new IllegalArgumentException("Geçersiz veritabanı adı: " + dbName);
        }

        try (Connection conn = DatabaseConnection.getDefaultPostgresConnection()) {
            boolean exists;
            String checkSql = "SELECT 1 FROM pg_database WHERE datname = ?";
            try (PreparedStatement ps = conn.prepareStatement(checkSql)) {
                ps.setString(1, dbName);
                try (ResultSet rs = ps.executeQuery()) {
                    exists = rs.next();
                }
            }

            if (!exists) {
                try (Statement stmt = conn.createStatement()) {
                    stmt.execute("CREATE DATABASE " + dbName);
                }
            }
        }
    }

    private static void ensureSchemaAndSeedLoaded() throws SQLException, IOException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            Path schemaPath = resolveSqlFile("schema.sql");
            Path seedPath = resolveSqlFile("seed.sql");

            // Başlangıç kurulumu sırasında sahte audit log ve tarih kısıtı takılmalarını önle
            setSeedMode(conn, true);
            try {
                // schema.sql tamamen idempotenttir; tablo, trigger, fonksiyon ve SP'leri senkronize eder
                executeSqlFile(conn, schemaPath);

                // seed.sql yalnızca ilk kurulumda (veritabanı boşken) çalıştırılır;
                // böylece silinen demo kayıtlar sonraki açılışlarda geri gelmez
                if (!seedDahaOnceYuklendiMi(conn)) {
                    if (!kullaniciMevcutMu(conn)) {
                        executeSqlFile(conn, seedPath);
                    }
                    seedYuklendiIsaretle(conn);
                }

                // Varış saati geçmiş aktif/planlı uçuşları otomatik olarak TAMAMLANDI yap
                try (Statement stmt = conn.createStatement()) {
                    stmt.executeUpdate(
                            "UPDATE ucuslar SET durum = 'TAMAMLANDI' " +
                            "WHERE durum IN ('PLANLANDI', 'AKTIF') AND varis_zamani <= CURRENT_TIMESTAMP"
                    );
                }
            } finally {
                setSeedMode(conn, false);
            }
        }
    }

    private static void setSeedMode(Connection conn, boolean aktif) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT set_config('ucus.seed_mode', ?, false)")) {
            ps.setString(1, aktif ? "on" : "off");
            ps.execute();
        }
    }

    private static boolean seedDahaOnceYuklendiMi(Connection conn) throws SQLException {
        String sql = "SELECT deger FROM sistem_ayarlari WHERE anahtar = 'seed_yuklendi'";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() && "true".equalsIgnoreCase(rs.getString(1));
        }
    }

    private static boolean kullaniciMevcutMu(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT EXISTS (SELECT 1 FROM kullanicilar)")) {
            return rs.next() && rs.getBoolean(1);
        }
    }

    private static void seedYuklendiIsaretle(Connection conn) throws SQLException {
        String sql = "INSERT INTO sistem_ayarlari (anahtar, deger) VALUES ('seed_yuklendi', 'true') " +
                "ON CONFLICT (anahtar) DO UPDATE SET deger = 'true', guncelleme_zamani = CURRENT_TIMESTAMP";
        try (Statement stmt = conn.createStatement()) {
            stmt.executeUpdate(sql);
        }
    }

    private static boolean tableExists(Connection conn, String tableName) throws SQLException {
        String sql = "SELECT EXISTS (" +
                "SELECT 1 FROM information_schema.tables " +
                "WHERE table_schema = 'public' AND table_name = ?" +
                ")";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tableName);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getBoolean(1);
            }
        }
    }

    private static Path resolveSqlFile(String fileName) throws IOException {
        Path direct = Paths.get("database", fileName);
        if (Files.exists(direct)) {
            return direct;
        }
        Path nested = Paths.get("ucus-bagaj-yonetim-sistemi", "database", fileName);
        if (Files.exists(nested)) {
            return nested;
        }
        Path nestedMain = Paths.get("ucus-bagaj-yonetim-sistemi-main", "database", fileName);
        if (Files.exists(nestedMain)) {
            return nestedMain;
        }
        throw new IOException("SQL dosyası bulunamadı: database/" + fileName);
    }

    private static void executeSqlFile(Connection conn, Path sqlFilePath) throws IOException, SQLException {
        String content = Files.readString(sqlFilePath, StandardCharsets.UTF_8);
        List<String> statements = splitSqlStatements(content);

        for (String sql : statements) {
            String trimmed = sql.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            try (Statement stmt = conn.createStatement()) {
                stmt.execute(trimmed);
            } catch (SQLException e) {
                throw new SQLException(
                        sqlFilePath.getFileName() + " çalıştırılırken hata oluştu:\n" + trimmed + "\nDetay: " + e.getMessage(),
                        e.getSQLState(),
                        e.getErrorCode(),
                        e
                );
            }
        }
    }

    /**
     * SQL dosyasını PL/pgSQL içindeki $$ (veya $tag$) bloklarını, tek tırnaklı metinleri
     * ve yorum satırlarını bozmadan bağımsız SQL ifadelerine böler.
     */
    public static List<String> splitSqlStatements(String sql) {
        List<String> statements = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        boolean inSingleQuote = false;
        boolean inLineComment = false;
        boolean inBlockComment = false;
        String dollarQuoteTag = null;

        int len = sql.length();
        int i = 0;

        while (i < len) {
            char c = sql.charAt(i);
            char next = (i + 1 < len) ? sql.charAt(i + 1) : '\0';

            if (inLineComment) {
                if (c == '\n') {
                    inLineComment = false;
                    current.append(c);
                }
                i++;
                continue;
            }

            if (inBlockComment) {
                if (c == '*' && next == '/') {
                    inBlockComment = false;
                    i += 2;
                } else {
                    i++;
                }
                continue;
            }

            if (dollarQuoteTag != null) {
                if (c == '$' && sql.startsWith(dollarQuoteTag, i)) {
                    current.append(dollarQuoteTag);
                    i += dollarQuoteTag.length();
                    dollarQuoteTag = null;
                } else {
                    current.append(c);
                    i++;
                }
                continue;
            }

            if (inSingleQuote) {
                current.append(c);
                if (c == '\'') {
                    if (next == '\'') {
                        current.append(next);
                        i += 2;
                        continue;
                    } else {
                        inSingleQuote = false;
                    }
                }
                i++;
                continue;
            }

            // Yorum başlangıçları
            if (c == '-' && next == '-') {
                inLineComment = true;
                i += 2;
                continue;
            }

            if (c == '/' && next == '*') {
                inBlockComment = true;
                i += 2;
                continue;
            }

            // Tek tırnaklı string başlangıcı
            if (c == '\'') {
                inSingleQuote = true;
                current.append(c);
                i++;
                continue;
            }

            // Dollar-quote ($$ veya $tag$) başlangıcı
            if (c == '$') {
                String tag = extractDollarTag(sql, i);
                if (tag != null) {
                    dollarQuoteTag = tag;
                    current.append(tag);
                    i += tag.length();
                    continue;
                }
            }

            // İfade sonlandırıcı noktalı virgül
            if (c == ';') {
                String stmt = current.toString().trim();
                if (!stmt.isEmpty()) {
                    statements.add(stmt);
                }
                current.setLength(0);
                i++;
                continue;
            }

            current.append(c);
            i++;
        }

        String remaining = current.toString().trim();
        if (!remaining.isEmpty()) {
            statements.add(remaining);
        }

        return statements;
    }

    private static String extractDollarTag(String sql, int startIndex) {
        int len = sql.length();
        if (startIndex >= len || sql.charAt(startIndex) != '$') {
            return null;
        }
        int j = startIndex + 1;
        while (j < len) {
            char ch = sql.charAt(j);
            if (ch == '$') {
                return sql.substring(startIndex, j + 1);
            }
            if (!(Character.isLetterOrDigit(ch) || ch == '_')) {
                return null;
            }
            j++;
        }
        return null;
    }
}
