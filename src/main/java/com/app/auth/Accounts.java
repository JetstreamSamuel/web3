package com.app.auth;

import jakarta.annotation.PostConstruct;
import com.app.entity.Account;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import jakarta.enterprise.context.ApplicationScoped;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.io.Serializable;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.UUID;

@ApplicationScoped
public class Accounts {
    private static final String HASH_FORMAT = "pbkdf2-sha256:600000:";
    private static final int ITERATIONS = 600_000;
    private static final SecureRandom RANDOM = new SecureRandom();

    @PersistenceContext(unitName = "pointCheck")
    private EntityManager em;

    private String dummyHash;

    @PostConstruct
    void init() {
        dummyHash = hash(UUID.randomUUID().toString());
    }

    @Transactional
    public void seed(String username, String role, String variable) {
        String password = System.getenv(variable);
        if (password == null || password.isEmpty()) return;
        if (password.length() < 12 || password.length() > 128) {
            throw new IllegalStateException(variable + ": пароль должен содержать 12–128 символов");
        }
        insertAccount(username, role, password);
    }

    @Transactional
    public void seedLocalDemo() {
        insertAccount("lab3", "USER", "lab3");
    }

    private void insertAccount(String username, String role, String password) {
        em.createNativeQuery("""
                INSERT INTO account (username, password_hash, role)
                VALUES (?1, ?2, ?3)
                ON CONFLICT (username) DO NOTHING
                """)
                .setParameter(1, username).setParameter(2, hash(password)).setParameter(3, role)
                .executeUpdate();
    }

    public Identity login(String username, String password) {
        if (username == null || !username.matches("[a-zA-Z0-9._-]{1,64}")
                || password == null || password.isEmpty() || password.length() > 128) {
            return null;
        }
        Account account = em.createQuery("select a from Account a where a.username = :login", Account.class)
                .setParameter("login", username).getResultList().stream().findFirst().orElse(null);
        String stored = account == null ? dummyHash : account.passwordHash();
        if (!matches(password, stored) || account == null) return null;
        return new Identity(account.id(), account.username(), account.role());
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