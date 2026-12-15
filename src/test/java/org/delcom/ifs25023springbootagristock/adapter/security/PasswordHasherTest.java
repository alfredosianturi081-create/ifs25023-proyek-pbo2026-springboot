package org.delcom.ifs25023springbootagristock.adapter.security;

import org.delcom.ifs25023springbootagristock.TestSecrets;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordHasherTest {

    @Test
    void hashIsBcryptSaltedAndVerifiable() {
        PasswordHasher hasher = new PasswordHasher(4);
        String password = TestSecrets.random();
        String first = hasher.hash(password);
        String second = hasher.hash(password);
        assertTrue(first.startsWith("$2"));
        assertEquals(60, first.length());
        assertNotEquals(first, second);
        assertTrue(hasher.matches(password, first));
        assertTrue(hasher.matches(password, second));
        assertFalse(hasher.matches(TestSecrets.random(), first));
        assertFalse(hasher.matches(password, "bukan-bcrypt"));
    }

    @Test
    void defaultConstructorUsesDefaultStrength() {
        PasswordHasher hasher = new PasswordHasher();
        String password = TestSecrets.random();
        String hash = hasher.hash(password);
        assertTrue(hash.startsWith("$2a$" + PasswordHasher.DEFAULT_STRENGTH + "$")
                || hash.startsWith("$2b$" + PasswordHasher.DEFAULT_STRENGTH + "$")
                || hash.startsWith("$2y$" + PasswordHasher.DEFAULT_STRENGTH + "$"));
        assertTrue(hasher.matches(password, hash));
    }
}
