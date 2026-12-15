package org.delcom.ifs25023springbootagristock.usecase;

import org.delcom.ifs25023springbootagristock.TestSecrets;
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
    private String password;

    @BeforeEach
    void setUp() {
        userRepository = new UserRepository();
        auth = new AuthUseCase(userRepository, new PasswordHasher(4));
        users = new UserUseCase(userRepository, new PasswordHasher(4));
        password = TestSecrets.random();
    }

    // ---------- Auth ----------

    @Test
    void registerAndLoginHappyPath() throws Exception {
        User user = auth.register("  budi_1 ", password, " Budi Santoso ");
        assertEquals("budi_1", user.getUsername());
        assertEquals("Budi Santoso", user.getFullName());
        assertEquals(Role.USER, user.getRole());
        assertEquals(user.getId(), auth.login("budi_1", password).getId());
        assertEquals(user.getId(), auth.login("BUDI_1", password).getId());
        assertNotEquals(password, user.getPasswordHash());
        assertTrue(user.getPasswordHash().startsWith("$2"));
    }

    @Test
    void registerValidatesInput() throws Exception {
        String minimumLengthPassword = TestSecrets.random().substring(0, AuthUseCase.MIN_PASSWORD_LENGTH);
        auth.register("budi", password, "Budi");
        assertThrows(ValidationException.class, () -> auth.register("budi2", password, " "));
        assertThrows(ValidationException.class, () -> auth.register("budi2", password, null));
        assertThrows(ValidationException.class, () -> auth.register("ab", password, "Budi"));
        assertThrows(ValidationException.class, () -> auth.register(null, password, "Budi"));
        assertThrows(ValidationException.class, () -> auth.register("bud i", password, "Budi"));
        assertThrows(ValidationException.class, () -> auth.register("budi3", "abc", "Budi"));
        assertThrows(ValidationException.class, () -> auth.register("budi3", "1234567", "Budi"));
        assertEquals("budi4", auth.register("budi4", minimumLengthPassword, "Budi").getUsername());
        assertThrows(ValidationException.class, () -> auth.register("budi3", null, "Budi"));
        assertThrows(ValidationException.class, () -> auth.register("BUDI", password, "Budi"));
    }

    @Test
    void loginRejectsWrongCredentials() throws Exception {
        String wrongPassword = TestSecrets.random();
        auth.register("budi", password, "Budi");
        assertThrows(ValidationException.class, () -> auth.login("budi", wrongPassword));
        assertThrows(ValidationException.class, () -> auth.login("tidak-ada", password));
        assertThrows(ValidationException.class, () -> auth.login(" ", password));
        assertThrows(ValidationException.class, () -> auth.login(null, password));
        assertThrows(ValidationException.class, () -> auth.login("budi", ""));
        assertThrows(ValidationException.class, () -> auth.login("budi", null));
    }

    @Test
    void ensureRootAdminSeedsOnceAndValidates() throws Exception {
        String rootPassword = TestSecrets.random();
        String replacementPassword = TestSecrets.random();
        User first = auth.ensureRootAdmin("admin", rootPassword);
        String firstHash = first.getPasswordHash();
        User same = auth.ensureRootAdmin("admin", rootPassword);
        assertEquals(firstHash, same.getPasswordHash());
        User second = auth.ensureRootAdmin("admin", replacementPassword);
        assertEquals(Role.ADMIN, first.getRole());
        assertEquals(first.getId(), second.getId());
        assertEquals(1, users.listUsers().size());
        assertNotEquals(firstHash, second.getPasswordHash());
        assertEquals(first.getId(), auth.login("admin", replacementPassword).getId());
        assertThrows(ValidationException.class, () -> auth.login("admin", rootPassword));
        assertThrows(ValidationException.class, () -> auth.ensureRootAdmin(" ", "x"));
        assertThrows(ValidationException.class, () -> auth.ensureRootAdmin(null, "x"));
        assertThrows(ValidationException.class, () -> auth.ensureRootAdmin("a", " "));
        assertThrows(ValidationException.class, () -> auth.ensureRootAdmin("a", null));
    }

    @Test
    void ensureRootAdminUpgradesLegacyHash() throws Exception {
        User legacy = userRepository.save("admin", "bukan-bcrypt-hash-lama", "Administrator", Role.ADMIN);
        String rootPassword = TestSecrets.random();
        User fixed = auth.ensureRootAdmin("admin", rootPassword);
        assertEquals(legacy.getId(), fixed.getId());
        assertEquals(legacy.getId(), auth.login("admin", rootPassword).getId());
    }

    // ---------- User ----------

    @Test
    void userUseCaseProfileAndPhoto() throws Exception {
        User user = auth.register("budi", password, "Budi");
        auth.register("sari", password, "Sari");
        assertEquals(List.of("budi", "sari"), users.listUsers().stream().map(User::getUsername).toList());
        assertEquals("Budi", users.getUser(user.getId()).getFullName());

        User updated = users.updateProfile(user.getId(), " Budi Baru ", "");
        assertEquals("Budi Baru", updated.getFullName());
        assertEquals(user.getId(), auth.login("budi", password).getId());

        users.updateProfile(user.getId(), "Budi Baru", null);
        assertEquals(user.getId(), auth.login("budi", password).getId());

        String newPassword = TestSecrets.random();
        users.updateProfile(user.getId(), "Budi Baru", newPassword);
        assertEquals(user.getId(), auth.login("budi", newPassword).getId());

        assertEquals("profiles/a.png", users.updatePhoto(user.getId(), "profiles/a.png").getPhotoPath());
    }

    @Test
    void userUseCaseErrors() throws Exception {
        User user = auth.register("budi", password, "Budi");
        assertThrows(EntityNotFoundException.class, () -> users.getUser(99));
        assertThrows(EntityNotFoundException.class, () -> users.getUser(null));
        assertThrows(EntityNotFoundException.class, () -> users.updateProfile(99, "x", null));
        assertThrows(EntityNotFoundException.class, () -> users.updatePhoto(99, "x"));
        assertThrows(ValidationException.class, () -> users.updateProfile(user.getId(), " ", null));
        assertThrows(ValidationException.class, () -> users.updateProfile(user.getId(), null, null));
        assertThrows(ValidationException.class, () -> users.updateProfile(user.getId(), "Budi", "abc"));
    }
}