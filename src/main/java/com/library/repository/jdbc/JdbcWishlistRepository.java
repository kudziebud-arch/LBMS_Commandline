package com.library.repository.jdbc;

import com.library.config.Database;
import com.library.model.WishlistItem;
import com.library.repository.RepositoryException;
import com.library.repository.WishlistRepository;

import javax.sql.DataSource;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC-backed wishlist repository.
 */
public class JdbcWishlistRepository implements WishlistRepository {
    private final DataSource dataSource;

    public JdbcWishlistRepository() {
        this.dataSource = Database.getDataSource();
    }

    @Override
    public WishlistItem save(WishlistItem item) {
        String sql = "INSERT INTO wishlists (member_id, book_id, added_at) VALUES (?, ?, ?)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, item.getMemberId());
            ps.setLong(2, item.getBookId());
            ps.setTimestamp(3, Timestamp.valueOf(item.getAddedAt()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    item.setId(keys.getLong(1));
                    return item;
                }
            }
            throw new RepositoryException("Failed to obtain generated wishlist id");
        } catch (SQLException e) {
            throw new RepositoryException("Failed to save wishlist item", e);
        }
    }

    @Override
    public Optional<WishlistItem> findById(long id) {
        String sql = "SELECT * FROM wishlists WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Failed to find wishlist item by id", e);
        }
    }

    @Override
    public List<WishlistItem> findByMemberId(long memberId) {
        String sql = "SELECT * FROM wishlists WHERE member_id = ? ORDER BY added_at DESC";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                List<WishlistItem> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(mapRow(rs));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new RepositoryException("Failed to find wishlist items by member id", e);
        }
    }

    @Override
    public boolean delete(long wishlistId) {
        String sql = "DELETE FROM wishlists WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, wishlistId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new RepositoryException("Failed to delete wishlist item", e);
        }
    }

    @Override
    public List<WishlistItem> findAll() {
        String sql = "SELECT * FROM wishlists ORDER BY added_at DESC";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<WishlistItem> result = new ArrayList<>();
            while (rs.next()) {
                result.add(mapRow(rs));
            }
            return result;
        } catch (SQLException e) {
            throw new RepositoryException("Failed to fetch all wishlist items", e);
        }
    }

    private WishlistItem mapRow(ResultSet rs) throws SQLException {
        return new WishlistItem(
                rs.getLong("id"),
                rs.getLong("member_id"),
                rs.getLong("book_id"),
                rs.getTimestamp("added_at").toLocalDateTime()
        );
    }
}
