package org.delcom.ifs25023springbootagristock.usecase;

import org.delcom.ifs25023springbootagristock.adapter.security.PasswordHasher;
import org.delcom.ifs25023springbootagristock.adapter.repository.UserRepository;
import org.delcom.ifs25023springbootagristock.domain.entity.Role;
import org.delcom.ifs25023springbootagristock.domain.entity.User;
import org.delcom.ifs25023springbootagristock.domain.exception.EntityNotFoundException;
import org.delcom.ifs25023springbootagristock.domain.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UseCaseTest {

    private UserRepository userRepository;
    private AuthUseCase auth;
    private UserUseCase users;

    @BeforeEach
    void setUp() {
        userRepository = new UserRepository();
        auth = new AuthUseCase(userRepository, new PasswordHasher(4));
        users = new UserUseCase(userRepository, new PasswordHasher(4));
    }

    // ---------- Auth ----------

    @Test
    void registerAndLoginHappyPath() throws Exception {
        User user = auth.register("  budi_1 ", "rahasia123", " Budi Santoso ");
        assertEquals("budi_1", user.getUsername());
        assertEquals("Budi Santoso", user.getFullName());
        assertEquals(Role.USER, user.getRole());
        assertEquals(user.getId(), auth.login("budi_1", "rahasia123").getId());
        assertEquals(user.getId(), auth.login("BUDI_1", "rahasia123").getId());
        assertNotEquals("rahasia123", user.getPasswordHash());
        assertTrue(user.getPasswordHash().startsWith("$2"));
    }

    @Test
    void registerValidatesInput() throws Exception {
        auth.register("budi", "rahasia123", "Budi");
        assertThrows(ValidationException.class, () -> auth.register("budi2", "rahasia123", " "));
        assertThrows(ValidationException.class, () -> auth.register("budi2", "rahasia123", null));
        assertThrows(ValidationException.class, () -> auth.register("ab", "rahasia123", "Budi"));
        assertThrows(ValidationException.class, () -> auth.register(null, "rahasia123", "Budi"));
        assertThrows(ValidationException.class, () -> auth.register("bud i", "rahasia123", "Budi"));
        assertThrows(ValidationException.class, () -> auth.register("budi3", "abc", "Budi"));
        assertThrows(ValidationException.class, () -> auth.register("budi3", "1234567", "Budi"));
        assertEquals("budi4", auth.register("budi4", "12345678", "Budi").getUsername());
        assertThrows(ValidationException.class, () -> auth.register("budi3", null, "Budi"));
        assertThrows(ValidationException.class, () -> auth.register("BUDI", "rahasia123", "Budi"));
    }

    @Test
    void loginRejectsWrongCredentials() throws Exception {
        auth.register("budi", "rahasia123", "Budi");
        assertThrows(ValidationException.class, () -> auth.login("budi", "salahsekali"));
        assertThrows(ValidationException.class, () -> auth.login("tidak-ada", "rahasia123"));
        assertThrows(ValidationException.class, () -> auth.login(" ", "rahasia123"));
        assertThrows(ValidationException.class, () -> auth.login(null, "rahasia123"));
        assertThrows(ValidationException.class, () -> auth.login("budi", ""));
        assertThrows(ValidationException.class, () -> auth.login("budi", null));
    }

    @Test
    void ensureRootAdminSeedsOnceAndValidates() throws Exception {
        User first = auth.ensureRootAdmin("admin", "admin");
        String firstHash = first.getPasswordHash();
        User same = auth.ensureRootAdmin("admin", "admin");
        assertEquals(firstHash, same.getPasswordHash());
        User second = auth.ensureRootAdmin("admin", "lain-lagi");
        assertEquals(Role.ADMIN, first.getRole());
        assertEquals(first.getId(), second.getId());
        assertEquals(1, users.listUsers().size());
        assertNotEquals(firstHash, second.getPasswordHash());
        assertEquals(first.getId(), auth.login("admin", "lain-lagi").getId());
        assertThrows(ValidationException.class, () -> auth.login("admin", "admin"));
        assertThrows(ValidationException.class, () -> auth.ensureRootAdmin(" ", "x"));
        assertThrows(ValidationException.class, () -> auth.ensureRootAdmin(null, "x"));
        assertThrows(ValidationException.class, () -> auth.ensureRootAdmin("a", " "));
        assertThrows(ValidationException.class, () -> auth.ensureRootAdmin("a", null));
    }

    @Test
    void ensureRootAdminUpgradesLegacyHash() throws Exception {
        User legacy = userRepository.save("admin", "bukan-bcrypt-hash-lama", "Administrator", Role.ADMIN);
        User fixed = auth.ensureRootAdmin("admin", "admin12345");
        assertEquals(legacy.getId(), fixed.getId());
        assertEquals(legacy.getId(), auth.login("admin", "admin12345").getId());
    }

    // ---------- User ----------

    @Test
    void userUseCaseProfileAndPhoto() throws Exception {
        User user = auth.register("budi", "rahasia123", "Budi");
        auth.register("sari", "rahasia123", "Sari");
        assertEquals(List.of("budi", "sari"), users.listUsers().stream().map(User::getUsername).toList());
        assertEquals("Budi", users.getUser(user.getId()).getFullName());

        User updated = users.updateProfile(user.getId(), " Budi Baru ", "");
        assertEquals("Budi Baru", updated.getFullName());
        assertEquals(user.getId(), auth.login("budi", "rahasia123").getId());

        users.updateProfile(user.getId(), "Budi Baru", null);
        assertEquals(user.getId(), auth.login("budi", "rahasia123").getId());

        users.updateProfile(user.getId(), "Budi Baru", "passbaru123");
        assertEquals(user.getId(), auth.login("budi", "passbaru123").getId());

        assertEquals("profiles/a.png", users.updatePhoto(user.getId(), "profiles/a.png").getPhotoPath());
    }

    @Test
    void userUseCaseErrors() throws Exception {
        User user = auth.register("budi", "rahasia123", "Budi");
        assertThrows(EntityNotFoundException.class, () -> users.getUser(99));
        assertThrows(EntityNotFoundException.class, () -> users.getUser(null));
        assertThrows(EntityNotFoundException.class, () -> users.updateProfile(99, "x", null));
        assertThrows(EntityNotFoundException.class, () -> users.updatePhoto(99, "x"));
        assertThrows(ValidationException.class, () -> users.updateProfile(user.getId(), " ", null));
        assertThrows(ValidationException.class, () -> users.updateProfile(user.getId(), null, null));
        assertThrows(ValidationException.class, () -> users.updateProfile(user.getId(), "Budi", "abc"));
    }
}