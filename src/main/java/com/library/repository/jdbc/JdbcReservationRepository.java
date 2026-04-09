package com.library.repository.jdbc;

import com.library.config.Database;
import com.library.model.Reservation;
import com.library.repository.RepositoryException;
import com.library.repository.ReservationRepository;

import javax.sql.DataSource;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC backed reservation repository.
 */
public class JdbcReservationRepository implements ReservationRepository {
    private final DataSource dataSource;

    public JdbcReservationRepository() {
        this.dataSource = Database.getDataSource();
    }

    @Override
    public Reservation save(Reservation reservation) {
        String sql = "INSERT INTO reservations (book_id, member_id, reserved_at, notified) VALUES (?, ?, ?, ?)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, reservation.getBookId());
            ps.setLong(2, reservation.getMemberId());
            ps.setTimestamp(3, Timestamp.valueOf(reservation.getReservedAt()));
            ps.setBoolean(4, reservation.isNotified());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    reservation.setId(keys.getLong(1));
                    return reservation;
                }
            }
            throw new RepositoryException("Failed to obtain generated reservation id");
        } catch (SQLException e) {
            throw new RepositoryException("Failed to save reservation", e);
        }
    }

    @Override
    public Optional<Reservation> findById(long id) {
        String sql = "SELECT * FROM reservations WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Failed to find reservation by id", e);
        }
    }

    @Override
    public List<Reservation> findByBookId(long bookId) {
        String sql = "SELECT * FROM reservations WHERE book_id = ? ORDER BY reserved_at ASC";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Reservation> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(mapRow(rs));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new RepositoryException("Failed to find reservations by book id", e);
        }
    }

    @Override
    public List<Reservation> findByMemberId(long memberId) {
        String sql = "SELECT * FROM reservations WHERE member_id = ? ORDER BY reserved_at ASC";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Reservation> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(mapRow(rs));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new RepositoryException("Failed to find reservations by member id", e);
        }
    }

    @Override
    public List<Reservation> findAll() {
        String sql = "SELECT * FROM reservations ORDER BY reserved_at ASC";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Reservation> result = new ArrayList<>();
            while (rs.next()) {
                result.add(mapRow(rs));
            }
            return result;
        } catch (SQLException e) {
            throw new RepositoryException("Failed to fetch all reservations", e);
        }
    }

    @Override
    public boolean delete(long reservationId) {
        String sql = "DELETE FROM reservations WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, reservationId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new RepositoryException("Failed to delete reservation", e);
        }
    }

    private Reservation mapRow(ResultSet rs) throws SQLException {
        return new Reservation(
                rs.getLong("id"),
                rs.getLong("book_id"),
                rs.getLong("member_id"),
                rs.getTimestamp("reserved_at").toLocalDateTime(),
                rs.getBoolean("notified")
        );
    }
}
