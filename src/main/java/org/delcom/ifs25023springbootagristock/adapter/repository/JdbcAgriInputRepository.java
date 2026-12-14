package org.delcom.ifs25023springbootagristock.adapter.repository;

import org.delcom.ifs25023springbootagristock.domain.entity.AgriInput;
import org.delcom.ifs25023springbootagristock.domain.repository.IAgriInputRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/** Repository katalog benih & pupuk berbasis JDBC (PostgreSQL / H2). */
public class JdbcAgriInputRepository implements IAgriInputRepository {
    private static final String COLUMNS =
            "id, name, category, unit, stock, min_stock, expiry_date, image_path, updated_at";

    private final DataSource dataSource;

    public JdbcAgriInputRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public AgriInput save(AgriInput input) {
        return input.getId() == null ? insert(input) : update(input);
    }

    private AgriInput insert(AgriInput input) {
        String sql = "INSERT INTO agri_inputs (name, category, unit, stock, min_stock, expiry_date, image_path, "
                + "updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, input);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    input.setId(keys.getInt("id"));
                }
            }
            return input;
        } catch (SQLException ex) {
            throw new RepositoryException("Gagal menyimpan item katalog", ex);
        }
    }

    private AgriInput update(AgriInput input) {
        String sql = "UPDATE agri_inputs SET name = ?, category = ?, unit = ?, stock = ?, min_stock = ?, "
                + "expiry_date = ?, image_path = ?, updated_at = ? WHERE id = ?";
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, input);
            ps.setInt(9, input.getId());
            ps.executeUpdate();
            return input;
        } catch (SQLException ex) {
            throw new RepositoryException("Gagal memperbarui item katalog", ex);
        }
    }

    private static void bind(PreparedStatement ps, AgriInput input) throws SQLException {
        ps.setString(1, input.getName());
        ps.setString(2, input.getCategory());
        ps.setString(3, input.getUnit());
        ps.setInt(4, input.getStock());
        ps.setInt(5, input.getMinStock());
        ps.setObject(6, input.getExpiryDate(), Types.DATE);
        ps.setString(7, input.getImagePath());
        ps.setTimestamp(8, Timestamp.valueOf(input.getUpdatedAt()));
    }

    @Override
    public Optional<AgriInput> findById(Integer id) {
        String sql = "SELECT " + COLUMNS + " FROM agri_inputs WHERE id = ?";
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new RepositoryException("Gagal membaca item katalog", ex);
        }
    }

    @Override
    public List<AgriInput> findAll() {
        String sql = "SELECT " + COLUMNS + " FROM agri_inputs ORDER BY id";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<AgriInput> result = new ArrayList<>();
            while (rs.next()) {
                result.add(map(rs));
            }
            return result;
        } catch (SQLException ex) {
            throw new RepositoryException("Gagal membaca item katalog", ex);
        }
    }

    @Override
    public List<AgriInput> findBy(Predicate<AgriInput> predicate) {
        return findAll().stream().filter(predicate).toList();
    }

    @Override
    public boolean deleteById(Integer id) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM agri_inputs WHERE id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new RepositoryException("Gagal menghapus item katalog", ex);
        }
    }

    private static AgriInput map(ResultSet rs) throws SQLException {
        AgriInput input = new AgriInput();
        input.setId(rs.getInt("id"));
        input.setName(rs.getString("name"));
        input.setCategory(rs.getString("category"));
        input.setUnit(rs.getString("unit"));
        input.setStock(rs.getInt("stock"));
        input.setMinStock(rs.getInt("min_stock"));
        input.setExpiryDate(rs.getObject("expiry_date", LocalDate.class));
        input.setImagePath(rs.getString("image_path"));
        input.setUpdatedAt(rs.getTimestamp("updated_at").toLocalDateTime());
        return input;
    }
}
