package org.delcom.ifs25023springbootagristock.adapter;

import org.delcom.ifs25023springbootagristock.TestData;
import org.delcom.ifs25023springbootagristock.adapter.repository.AgriInputRepository;
import org.delcom.ifs25023springbootagristock.adapter.repository.AgriMovementRepository;
import org.delcom.ifs25023springbootagristock.adapter.repository.JdbcAgriInputRepository;
import org.delcom.ifs25023springbootagristock.adapter.repository.JdbcAgriMovementRepository;
import org.delcom.ifs25023springbootagristock.adapter.repository.JdbcUserRepository;
import org.delcom.ifs25023springbootagristock.adapter.repository.RepositoryException;
import org.delcom.ifs25023springbootagristock.adapter.repository.SchemaInitializer;
import org.delcom.ifs25023springbootagristock.adapter.repository.UserRepository;
import org.delcom.ifs25023springbootagristock.domain.entity.AgriInput;
import org.delcom.ifs25023springbootagristock.domain.entity.AgriMovement;
import org.delcom.ifs25023springbootagristock.domain.entity.MovementType;
import org.delcom.ifs25023springbootagristock.domain.entity.Role;
import org.delcom.ifs25023springbootagristock.domain.entity.User;
import org.delcom.ifs25023springbootagristock.domain.repository.IAgriInputRepository;
import org.delcom.ifs25023springbootagristock.domain.repository.IAgriMovementRepository;
import org.delcom.ifs25023springbootagristock.domain.repository.IUserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import javax.sql.DataSource;
import java.lang.reflect.Constructor;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RepositoryTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 10, 8, 30, 15);

    private static DataSource h2() {
        DriverManagerDataSource ds = new DriverManagerDataSource(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
                "sa", "");
        SchemaInitializer.initialize(ds);
        return ds;
    }

    private static AgriInput newInput(String name, int stock, LocalDate expiry) {
        return TestData.agriInput(null, name, "Benih", "sak", stock, 2, expiry, null, NOW);
    }

    private static void exerciseUsers(IUserRepository repo) {
        User saved = repo.save("Budi", "hash", "Budi Santoso", Role.USER);
        assertNotNull(saved.getId());
        assertEquals("Budi", repo.findByUsername("budi").orElseThrow().getUsername());
        assertTrue(repo.findByUsername("tidak-ada").isEmpty());

        saved.setFullName("Budi S");
        saved.setPhotoPath("profiles/a.png");
        repo.save(saved);
        User reloaded = repo.findById(saved.getId()).orElseThrow();
        assertEquals("Budi S", reloaded.getFullName());
        assertEquals("profiles/a.png", reloaded.getPhotoPath());

        repo.save("Admin", "hash", "Admin", Role.ADMIN);
        User viaEntity = repo.save(new User(null, "Citra", "hash", "Citra", Role.USER, null));
        assertNotNull(viaEntity.getId());
        assertTrue(repo.deleteById(viaEntity.getId()));
        assertEquals(2, repo.findAll().size());
        assertEquals(1, repo.findBy(User::isAdmin).size());
        assertTrue(repo.findById(999).isEmpty());
        assertTrue(repo.deleteById(saved.getId()));
        assertFalse(repo.deleteById(saved.getId()));
    }

    private static void exerciseInputs(IAgriInputRepository repo) {
        AgriInput a = repo.save(newInput("Benih Padi", 3, LocalDate.of(2027, 3, 12)));
        AgriInput b = repo.save(newInput("Mulsa", 15, null));
        assertNotNull(a.getId());
        assertNotNull(b.getId());
        assertEquals(2, repo.findAll().size());

        AgriInput loadedA = repo.findById(a.getId()).orElseThrow();
        assertEquals("Benih Padi", loadedA.getName());
        assertEquals("Benih", loadedA.getCategory());
        assertEquals("sak", loadedA.getUnit());
        assertEquals(3, loadedA.getStock());
        assertEquals(2, loadedA.getMinStock());
        assertEquals(LocalDate.of(2027, 3, 12), loadedA.getExpiryDate());
        assertNull(loadedA.getImagePath());
        assertEquals(NOW, loadedA.getUpdatedAt());
        assertNull(repo.findById(b.getId()).orElseThrow().getExpiryDate());

        a.setStock(9);
        a.setExpiryDate(null);
        a.setImagePath("inputs/a.png");
        repo.save(a);
        AgriInput updated = repo.findById(a.getId()).orElseThrow();
        assertEquals(9, updated.getStock());
        assertNull(updated.getExpiryDate());
        assertEquals("inputs/a.png", updated.getImagePath());

        assertEquals(1, repo.findBy(i -> i.getStock() > 10).size());
        assertTrue(repo.findById(999).isEmpty());
        assertTrue(repo.deleteById(a.getId()));
        assertFalse(repo.deleteById(a.getId()));
    }

    private static void exerciseMovements(IAgriMovementRepository repo, int inputId, int userId, int otherUserId) {
        AgriMovement a = repo.save(TestData.agriMovement(null, inputId, userId, MovementType.IN, 10, "restock", null, NOW));
        repo.save(TestData.agriMovement(null, inputId, userId, MovementType.OUT, 2, null, "proofs/x.png", NOW));
        repo.save(TestData.agriMovement(null, inputId, otherUserId, MovementType.IN, 1, null, null, NOW));

        assertNotNull(a.getId());
        assertEquals(2, repo.findByUserId(userId).size());
        assertEquals(3, repo.findAll().size());
        assertEquals(2, repo.findBy(m -> m.getType() == MovementType.IN).size());

        AgriMovement loaded = repo.findById(a.getId()).orElseThrow();
        assertEquals(inputId, loaded.getAgriInputId());
        assertEquals(userId, loaded.getUserId());
        assertEquals(MovementType.IN, loaded.getType());
        assertEquals(10, loaded.getQuantity());
        assertEquals("restock", loaded.getNote());
        assertNull(loaded.getProofPath());
        assertEquals(NOW, loaded.getCreatedAt());

        a.setQuantity(11);
        a.setNote("revisi");
        a.setProofPath("proofs/y.png");
        repo.save(a);
        AgriMovement reloaded = repo.findById(a.getId()).orElseThrow();
        assertEquals(11, reloaded.getQuantity());
        assertEquals("revisi", reloaded.getNote());
        assertEquals("proofs/y.png", reloaded.getProofPath());

        assertTrue(repo.findById(999).isEmpty());
        assertTrue(repo.deleteById(a.getId()));
        assertFalse(repo.deleteById(a.getId()));
    }

    @Test
    void inMemoryRepositoriesWork() {
        UserRepository users = new UserRepository();
        exerciseUsers(users);
        User u = users.save("u1", "h", "U Satu", Role.USER);
        User other = users.save("u2", "h", "U Dua", Role.USER);
        exerciseInputs(new AgriInputRepository());
        exerciseMovements(new AgriMovementRepository(), 1, u.getId(), other.getId());
    }

    @Test
    void jdbcRepositoriesWorkOnH2() {
        DataSource ds = h2();
        exerciseUsers(new JdbcUserRepository(ds));
        JdbcUserRepository users = new JdbcUserRepository(ds);
        User u = users.save("u1", "h", "U Satu", Role.USER);
        User other = users.save("u2", "h", "U Dua", Role.USER);
        JdbcAgriInputRepository inputs = new JdbcAgriInputRepository(ds);
        exerciseInputs(inputs);
        AgriInput parent = inputs.save(newInput("Induk", 1, null));
        exerciseMovements(new JdbcAgriMovementRepository(ds), parent.getId(), u.getId(), other.getId());
    }

    @Test
    void foreignKeysAreEnforced() {
        DataSource ds = h2();
        JdbcUserRepository users = new JdbcUserRepository(ds);
        User u = users.save("u1", "h", "U Satu", Role.USER);
        JdbcAgriMovementRepository movements = new JdbcAgriMovementRepository(ds);
        AgriMovement orphan = TestData.agriMovement(null, 999, u.getId(), MovementType.IN, 1, null, null, NOW);
        assertThrows(RepositoryException.class, () -> movements.save(orphan));
    }

    @Test
    void schemaInitializerIsIdempotent() {
        DataSource ds = h2();
        SchemaInitializer.initialize(ds);
        assertTrue(new JdbcUserRepository(ds).findAll().isEmpty());
        assertTrue(new JdbcAgriInputRepository(ds).findAll().isEmpty());
        assertTrue(new JdbcAgriMovementRepository(ds).findAll().isEmpty());
    }

    /** DataSource tiruan yang INSERT-nya berhasil tetapi tidak mengembalikan generated key. */
    private static DataSource dataSourceWithoutGeneratedKeys() throws SQLException {
        DataSource ds = mock(DataSource.class);
        Connection connection = mock(Connection.class);
        PreparedStatement statement = mock(PreparedStatement.class);
        ResultSet keys = mock(ResultSet.class);
        when(ds.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString(), eq(Statement.RETURN_GENERATED_KEYS))).thenReturn(statement);
        when(statement.getGeneratedKeys()).thenReturn(keys);
        when(keys.next()).thenReturn(false);
        return ds;
    }

    @Test
    void insertWithoutGeneratedKeyLeavesIdUntouched() throws Exception {
        DataSource ds = dataSourceWithoutGeneratedKeys();
        assertNull(new JdbcUserRepository(ds).save("a", "h", "A", Role.USER).getId());
        assertNull(new JdbcAgriInputRepository(ds).save(newInput("x", 1, null)).getId());
        assertNull(new JdbcAgriMovementRepository(ds)
                .save(TestData.agriMovement(null, 1, 1, MovementType.IN, 1, null, null, NOW)).getId());
    }

    @Test
    void failuresAreWrappedInRepositoryException() throws Exception {
        DataSource broken = new DriverManagerDataSource("jdbc:h2:mem:kosong-" + UUID.randomUUID(), "sa", "") {
            @Override
            public Connection getConnection() throws SQLException {
                throw new SQLException("koneksi putus");
            }
        };
        assertThrows(RepositoryException.class, () -> SchemaInitializer.initialize(broken));

        JdbcUserRepository users = new JdbcUserRepository(broken);
        User probe = new User(1, "a", "h", "A", Role.USER, null);
        assertThrows(RepositoryException.class, () -> users.save("a", "h", "A", Role.USER));
        assertThrows(RepositoryException.class, () -> users.save(probe));
        assertThrows(RepositoryException.class, () -> users.findById(1));
        assertThrows(RepositoryException.class, () -> users.findByUsername("a"));
        assertThrows(RepositoryException.class, users::findAll);
        assertThrows(RepositoryException.class, () -> users.deleteById(1));

        JdbcAgriInputRepository inputs = new JdbcAgriInputRepository(broken);
        AgriInput withoutId = newInput("x", 1, null);
        AgriInput withId = newInput("x", 1, null);
        withId.setId(1);
        assertThrows(RepositoryException.class, () -> inputs.save(withoutId));
        assertThrows(RepositoryException.class, () -> inputs.save(withId));
        assertThrows(RepositoryException.class, () -> inputs.findById(1));
        assertThrows(RepositoryException.class, inputs::findAll);
        assertThrows(RepositoryException.class, () -> inputs.findBy(i -> true));
        assertThrows(RepositoryException.class, () -> inputs.deleteById(1));

        JdbcAgriMovementRepository movements = new JdbcAgriMovementRepository(broken);
        AgriMovement newMovement = TestData.agriMovement(null, 1, 1, MovementType.IN, 1, null, null, NOW);
        AgriMovement oldMovement = TestData.agriMovement(1, 1, 1, MovementType.IN, 1, null, null, NOW);
        assertThrows(RepositoryException.class, () -> movements.save(newMovement));
        assertThrows(RepositoryException.class, () -> movements.save(oldMovement));
        assertThrows(RepositoryException.class, () -> movements.findById(1));
        assertThrows(RepositoryException.class, movements::findAll);
        assertThrows(RepositoryException.class, () -> movements.findByUserId(1));
        assertThrows(RepositoryException.class, () -> movements.deleteById(1));

        Constructor<SchemaInitializer> c = SchemaInitializer.class.getDeclaredConstructor();
        c.setAccessible(true);
        c.newInstance();
    }
}