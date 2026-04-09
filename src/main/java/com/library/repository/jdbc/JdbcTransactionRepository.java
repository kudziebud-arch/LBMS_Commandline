package com.library.repository.jdbc;

import com.library.config.Database;
import com.library.model.BorrowTransaction;
import com.library.repository.RepositoryException;
import com.library.repository.TransactionRepository;

import javax.sql.DataSource;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation for transaction persistence.
 */
public class JdbcTransactionRepository implements TransactionRepository {
    private final DataSource dataSource;

    public JdbcTransactionRepository() {
        this.dataSource = Database.getDataSource();
    }

    @Override
    public BorrowTransaction save(BorrowTransaction transaction) {
        String sql = "INSERT INTO transactions (book_id, member_id, issue_date, due_date, return_date, renew_count, fine_paid) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, transaction.getBookId());
            ps.setLong(2, transaction.getMemberId());
            ps.setDate(3, Date.valueOf(transaction.getIssueDate()));
            ps.setDate(4, Date.valueOf(transaction.getDueDate()));
            ps.setDate(5, transaction.getReturnDate() != null ? Date.valueOf(transaction.getReturnDate()) : null);
            ps.setInt(6, transaction.getRenewCount());
            ps.setDouble(7, transaction.getFinePaid());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    transaction.setId(keys.getLong(1));
                    return transaction;
                }
            }
            throw new RepositoryException("Failed to obtain generated transaction id");
        } catch (SQLException e) {
            throw new RepositoryException("Failed to save transaction", e);
        }
    }

    @Override
    public Optional<BorrowTransaction> findById(long transactionId) {
        String sql = "SELECT * FROM transactions WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, transactionId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Failed to find transaction by id", e);
        }
    }

    @Override
    public List<BorrowTransaction> findByBookId(long bookId) {
        String sql = "SELECT * FROM transactions WHERE book_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                List<BorrowTransaction> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(mapRow(rs));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new RepositoryException("Failed to find transactions by book id", e);
        }
    }

    @Override
    public List<BorrowTransaction> findByMemberId(long memberId) {
        String sql = "SELECT * FROM transactions WHERE member_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                List<BorrowTransaction> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(mapRow(rs));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new RepositoryException("Failed to find transactions by member id", e);
        }
    }

    @Override
    public List<BorrowTransaction> findActiveByMember(long memberId) {
        String sql = "SELECT * FROM transactions WHERE member_id = ? AND return_date IS NULL";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                List<BorrowTransaction> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(mapRow(rs));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new RepositoryException("Failed to find active transactions by member id", e);
        }
    }

    @Override
    public List<BorrowTransaction> findActiveByBook(long bookId) {
        String sql = "SELECT * FROM transactions WHERE book_id = ? AND return_date IS NULL";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                List<BorrowTransaction> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(mapRow(rs));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new RepositoryException("Failed to find active transactions by book id", e);
        }
    }

    @Override
    public List<BorrowTransaction> findAll() {
        String sql = "SELECT * FROM transactions";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<BorrowTransaction> result = new ArrayList<>();
            while (rs.next()) {
                result.add(mapRow(rs));
            }
            return result;
        } catch (SQLException e) {
            throw new RepositoryException("Failed to fetch all transactions", e);
        }
    }

    @Override
    public BorrowTransaction update(BorrowTransaction transaction) {
        String sql = "UPDATE transactions SET return_date = ?, renew_count = ?, fine_paid = ? WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, transaction.getReturnDate() != null ? Date.valueOf(transaction.getReturnDate()) : null);
            ps.setInt(2, transaction.getRenewCount());
            ps.setDouble(3, transaction.getFinePaid());
            ps.setLong(4, transaction.getId());
            ps.executeUpdate();
            return transaction;
        } catch (SQLException e) {
            throw new RepositoryException("Failed to update transaction", e);
        }
    }

    private BorrowTransaction mapRow(ResultSet rs) throws SQLException {
        return new BorrowTransaction(
                rs.getLong("id"),
                rs.getLong("book_id"),
                rs.getLong("member_id"),
                rs.getDate("issue_date").toLocalDate(),
                rs.getDate("due_date").toLocalDate(),
                rs.getDate("return_date") != null ? rs.getDate("return_date").toLocalDate() : null,
                rs.getInt("renew_count"),
                rs.getDouble("fine_paid")
        );
    }
}
