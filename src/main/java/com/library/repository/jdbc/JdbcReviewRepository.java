package com.library.repository.jdbc;

import com.library.config.Database;
import com.library.model.Review;
import com.library.repository.RepositoryException;
import com.library.repository.ReviewRepository;

import javax.sql.DataSource;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation for reviews.
 */
public class JdbcReviewRepository implements ReviewRepository {
    private final DataSource dataSource;

    public JdbcReviewRepository() {
        this.dataSource = Database.getDataSource();
    }

    @Override
    public Review save(Review review) {
        String sql = "INSERT INTO reviews (book_id, member_id, rating, comment, created_at) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, review.getBookId());
            ps.setLong(2, review.getMemberId());
            ps.setInt(3, review.getRating());
            ps.setString(4, review.getComment());
            ps.setTimestamp(5, Timestamp.valueOf(review.getCreatedAt()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    review.setId(keys.getLong(1));
                    return review;
                }
            }
            throw new RepositoryException("Failed to obtain generated review id");
        } catch (SQLException e) {
            throw new RepositoryException("Failed to save review", e);
        }
    }

    @Override
    public Optional<Review> findById(long id) {
        String sql = "SELECT * FROM reviews WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Failed to find review by id", e);
        }
    }

    @Override
    public List<Review> findByBookId(long bookId) {
        String sql = "SELECT * FROM reviews WHERE book_id = ? ORDER BY created_at DESC";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Review> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(mapRow(rs));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new RepositoryException("Failed to find reviews by book id", e);
        }
    }

    @Override
    public List<Review> findByMemberId(long memberId) {
        String sql = "SELECT * FROM reviews WHERE member_id = ? ORDER BY created_at DESC";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Review> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(mapRow(rs));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new RepositoryException("Failed to find reviews by member id", e);
        }
    }

    @Override
    public List<Review> findAll() {
        String sql = "SELECT * FROM reviews ORDER BY created_at DESC";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Review> result = new ArrayList<>();
            while (rs.next()) {
                result.add(mapRow(rs));
            }
            return result;
        } catch (SQLException e) {
            throw new RepositoryException("Failed to fetch all reviews", e);
        }
    }

    private Review mapRow(ResultSet rs) throws SQLException {
        return new Review(
                rs.getLong("id"),
                rs.getLong("book_id"),
                rs.getLong("member_id"),
                rs.getInt("rating"),
                rs.getString("comment"),
                rs.getTimestamp("created_at").toLocalDateTime()
        );
    }
}
