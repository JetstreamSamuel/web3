package com.app.auth;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.enterprise.context.ApplicationScoped;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.sql.DataSource;
import java.io.Serializable;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Base64;
import java.util.UUID;

@ApplicationScoped
public class Accounts {
    private static final String HASH_FORMAT = "pbkdf2-sha256:600000:";
    private static final int ITERATIONS = 600000;
    private static final SecureRandom RANDOM = new SecureRandom();

    @Resource(lookup = "java:jboss/datasources/lab3")
    DataSource source;

    private String dummyHash;

    @PostConstruct
    void init() {
        dummyHash = hash(UUID.randomUUID().toString());
    }

    public void seed(String username, String role, String variable) throws SQLException {
        String password = System.getenv(variable);
        if (password == null || password.isEmpty()) return;
        if (password.length() < 12 || password.length() > 128) {
            throw new IllegalStateException(variable + ": пароль должен содержать 12–128 символов");
        }
        insertAccount(username, role, password);
    }

    public void seedLocalDemo() throws SQLException {
        insertAccount("lab3", "USER", "lab3");
    }

    private void insertAccount(String username, String role, String password) throws SQLException {
        try (var connection = source.getConnection();
             var statement = connection.prepareStatement("""
                     INSERT INTO account (username, password_hash, role)
                     VALUES (?, ?, ?)
                     ON CONFLICT (username) DO NOTHING
                     """)) {
            statement.setString(1, username);
            statement.setString(2, hash(password));
            statement.setString(3, role);
            statement.executeUpdate();
        }
    }

    public Identity login(String username, String password) {
        if (username == null || !username.matches("[a-zA-Z0-9._-]{1,64}")
                || password == null || password.isEmpty() || password.length() > 128) {
            return null;
        }
        Identity identity = null;
        String stored = dummyHash;
        try (var connection = source.getConnection();
             var statement = connection.prepareStatement(
                     "SELECT id, username, role, password_hash FROM account WHERE username = ?")) {
            statement.setString(1, username);
            try (var rows = statement.executeQuery()) {
                if (rows.next()) {
                    identity = new Identity(rows.getLong("id"), rows.getString("username"),
                            rows.getString("role"));
                    stored = rows.getString("password_hash");
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось прочитать учётную запись", e);
        }
        return matches(password, stored) ? identity : null;
    }

    private static String hash(String password) {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        var encoder = Base64.getEncoder();
        return HASH_FORMAT + encoder.encodeToString(salt) + ":"
                + encoder.encodeToString(derive(password, salt));
    }

    private static boolean matches(String password, String stored) {
        if (!stored.startsWith(HASH_FORMAT)) return false;
        String[] parts = stored.substring(HASH_FORMAT.length()).split(":", -1);
        if (parts.length != 2) return false;
        try {
            var decoder = Base64.getDecoder();
            byte[] salt = decoder.decode(parts[0]);
            byte[] expected = decoder.decode(parts[1]);
            return salt.length == 16 && expected.length == 32
                    && MessageDigest.isEqual(expected, derive(password, salt));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static byte[] derive(String password, byte[] salt) {
        char[] chars = password.toCharArray();
        var spec = new PBEKeySpec(chars, salt, ITERATIONS, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Не удалось вычислить хеш пароля", e);
        } finally {
            spec.clearPassword();
            Arrays.fill(chars, '\0');
        }
    }

    public record Identity(long id, String username, String role) implements Serializable {}
}