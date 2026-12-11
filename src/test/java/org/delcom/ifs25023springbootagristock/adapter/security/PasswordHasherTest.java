package org.delcom.ifs25023springbootagristock.adapter.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordHasherTest {

    @Test
    void hashIsBcryptSaltedAndVerifiable() {
        PasswordHasher hasher = new PasswordHasher(4);
        String first = hasher.hash("password123");
        String second = hasher.hash("password123");
        assertTrue(first.startsWith("$2"));
        assertEquals(60, first.length());
        assertNotEquals(first, second);
        assertTrue(hasher.matches("password123", first));
        assertTrue(hasher.matches("password123", second));
        assertFalse(hasher.matches("salah", first));
        assertFalse(hasher.matches("password123", "bukan-bcrypt"));
    }

    @Test
    void defaultConstructorUsesDefaultStrength() {
        PasswordHasher hasher = new PasswordHasher();
        String hash = hasher.hash("rahasia123");
        assertTrue(hash.startsWith("$2a$" + PasswordHasher.DEFAULT_STRENGTH + "$")
                || hash.startsWith("$2b$" + PasswordHasher.DEFAULT_STRENGTH + "$")
                || hash.startsWith("$2y$" + PasswordHasher.DEFAULT_STRENGTH + "$"));
        assertTrue(hasher.matches("rahasia123", hash));
    }
}
