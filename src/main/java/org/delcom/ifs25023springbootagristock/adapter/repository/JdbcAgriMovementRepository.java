package org.delcom.ifs25023springbootagristock.adapter.repository;

import org.delcom.ifs25023springbootagristock.domain.entity.AgriMovement;
import org.delcom.ifs25023springbootagristock.domain.entity.MovementType;
import org.delcom.ifs25023springbootagristock.domain.repository.IAgriMovementRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/** Repository pergerakan stok berbasis JDBC (PostgreSQL / H2). */
public class JdbcAgriMovementRepository implements IAgriMovementRepository {
    private static final String SELECT = "SELECT ";

    private static final String COLUMNS = "id, agri_input_id, user_id, type, quantity, note, proof_path, created_at";

    private final DataSource dataSource;

    public JdbcAgriMovementRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public AgriMovement save(AgriMovement movement) {
        return movement.getId() == null ? insert(movement) : update(movement);
    }

    private AgriMovement insert(AgriMovement m) {
        String sql = "INSERT INTO agri_movements (agri_input_id, user_id, type, quantity, note, proof_path, "
                + "created_at) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, m);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    m.setId(keys.getInt("id"));
                }
            }
            return m;
        } catch (SQLException ex) {
            throw new RepositoryException("Gagal menyimpan pergerakan stok", ex);
        }
    }

    private AgriMovement update(AgriMovement m) {
        String sql = "UPDATE agri_movements SET agri_input_id = ?, user_id = ?, type = ?, quantity = ?, note = ?, "
                + "proof_path = ?, created_at = ? WHERE id = ?";
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, m);
            ps.setInt(8, m.getId());
            ps.executeUpdate();
            return m;
        } catch (SQLException ex) {
            throw new RepositoryException("Gagal memperbarui pergerakan stok", ex);
        }
    }

    private static void bind(PreparedStatement ps, AgriMovement m) throws SQLException {
        ps.setInt(1, m.getAgriInputId());
        ps.setInt(2, m.getUserId());
        ps.setString(3, m.getType().name());
        ps.setInt(4, m.getQuantity());
        ps.setString(5, m.getNote());
        ps.setString(6, m.getProofPath());
        ps.setTimestamp(7, Timestamp.valueOf(m.getCreatedAt()));
    }

    @Override
    public Optional<AgriMovement> findById(Integer id) {
        String sql = SELECT + COLUMNS + " FROM agri_movements WHERE id = ?";
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new RepositoryException("Gagal membaca pergerakan stok", ex);
        }
    }

    @Override
    public List<AgriMovement> findAll() {
        return query(SELECT + COLUMNS + " FROM agri_movements ORDER BY id", null);
    }

    @Override
    public List<AgriMovement> findByUserId(int userId) {
        return query(SELECT + COLUMNS + " FROM agri_movements WHERE user_id = ? ORDER BY id", userId);
    }

    @Override
    public List<AgriMovement> findBy(Predicate<AgriMovement> predicate) {
        return findAll().stream().filter(predicate).toList();
    }

    @Override
    public boolean deleteById(Integer id) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM agri_movements WHERE id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new RepositoryException("Gagal menghapus pergerakan stok", ex);
        }
    }

    private List<AgriMovement> query(String sql, Integer userId) {
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (userId != null) {
                ps.setInt(1, userId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<AgriMovement> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(map(rs));
                }
                return result;
            }
        } catch (SQLException ex) {
            throw new RepositoryException("Gagal membaca pergerakan stok", ex);
        }
    }

    private static AgriMovement map(ResultSet rs) throws SQLException {
        AgriMovement movement = new AgriMovement();
        movement.setId(rs.getInt("id"));
        movement.setAgriInputId(rs.getInt("agri_input_id"));
        movement.setUserId(rs.getInt("user_id"));
        movement.setType(MovementType.valueOf(rs.getString("type")));
        movement.setQuantity(rs.getInt("quantity"));
        movement.setNote(rs.getString("note"));
        movement.setProofPath(rs.getString("proof_path"));
        movement.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        return movement;
    }
}