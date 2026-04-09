package com.library.repository.jdbc;

import com.library.config.Database;
import com.library.model.Book;
import com.library.model.Genre;
import com.library.repository.BookRepository;
import com.library.repository.RepositoryException;

import javax.sql.DataSource;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC-backed implementation of {@link BookRepository} using embedded H2.
 */
public class JdbcBookRepository implements BookRepository {
    private final DataSource dataSource;

    public JdbcBookRepository() {
        this.dataSource = Database.getDataSource();
    }

    @Override
    public Book save(Book book) {
        String sql = "INSERT INTO books (title, author, isbn, publication_year, genre, publisher, pages, total_copies, available_copies, active, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, book.getTitle());
            ps.setString(2, book.getAuthor());
            ps.setString(3, book.getIsbn());
            ps.setObject(4, book.getPublicationYear() > 0 ? book.getPublicationYear() : null);
            ps.setString(5, book.getGenre() != null ? book.getGenre().name() : null);
            ps.setString(6, book.getPublisher());
            ps.setObject(7, book.getPages() > 0 ? book.getPages() : null);
            ps.setInt(8, Math.max(1, book.getTotalCopies()));
            ps.setInt(9, Math.max(0, book.getAvailableCopies()));
            ps.setBoolean(10, book.isActive());
            ps.setTimestamp(11, Timestamp.valueOf(book.getCreatedAt()));
            ps.setTimestamp(12, book.getUpdatedAt() != null ? Timestamp.valueOf(book.getUpdatedAt()) : null);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    long id = keys.getLong(1);
                    book.setId(id);
                    return book;
                }
            }
            throw new RepositoryException("Failed to obtain generated book id");
        } catch (SQLException e) {
            throw new RepositoryException("Failed to save book", e);
        }
    }

    @Override
    public Optional<Book> findById(long id) {
        String sql = "SELECT * FROM books WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Failed to find book by id", e);
        }
    }

    @Override
    public Optional<Book> findByIsbn(String isbn) {
        String sql = "SELECT * FROM books WHERE isbn = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, isbn);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Failed to find book by ISBN", e);
        }
    }

    @Override
    public List<Book> findAll() {
        String sql = "SELECT * FROM books";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Book> result = new ArrayList<>();
            while (rs.next()) {
                result.add(mapRow(rs));
            }
            return result;
        } catch (SQLException e) {
            throw new RepositoryException("Failed to fetch all books", e);
        }
    }

    @Override
    public List<Book> search(String title,
                             String author,
                             String isbn,
                             String genre,
                             Integer yearFrom,
                             Integer yearTo,
                             Boolean availableOnly) {
        StringBuilder sql = new StringBuilder("SELECT * FROM books WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (title != null && !title.isBlank()) {
            sql.append(" AND LOWER(title) LIKE ?");
            params.add("%" + title.trim().toLowerCase() + "%");
        }
        if (author != null && !author.isBlank()) {
            sql.append(" AND LOWER(author) LIKE ?");
            params.add("%" + author.trim().toLowerCase() + "%");
        }
        if (isbn != null && !isbn.isBlank()) {
            sql.append(" AND isbn = ?");
            params.add(isbn.trim());
        }
        if (genre != null && !genre.isBlank()) {
            sql.append(" AND genre = ?");
            params.add(genre.trim().toUpperCase());
        }
        if (yearFrom != null) {
            sql.append(" AND publication_year >= ?");
            params.add(yearFrom);
        }
        if (yearTo != null) {
            sql.append(" AND publication_year <= ?");
            params.add(yearTo);
        }
        if (availableOnly != null && availableOnly) {
            sql.append(" AND available_copies > 0");
        }

        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Book> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(mapRow(rs));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new RepositoryException("Failed to search books", e);
        }
    }

    @Override
    public Book update(Book book) {
        String sql = "UPDATE books SET title=?, author=?, isbn=?, publication_year=?, genre=?, publisher=?, pages=?, total_copies=?, available_copies=?, active=?, updated_at=? WHERE id=?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, book.getTitle());
            ps.setString(2, book.getAuthor());
            ps.setString(3, book.getIsbn());
            ps.setObject(4, book.getPublicationYear() > 0 ? book.getPublicationYear() : null);
            ps.setString(5, book.getGenre() != null ? book.getGenre().name() : null);
            ps.setString(6, book.getPublisher());
            ps.setObject(7, book.getPages() > 0 ? book.getPages() : null);
            ps.setInt(8, book.getTotalCopies());
            ps.setInt(9, book.getAvailableCopies());
            ps.setBoolean(10, book.isActive());
            ps.setTimestamp(11, book.getUpdatedAt() != null ? Timestamp.valueOf(book.getUpdatedAt()) : Timestamp.valueOf(LocalDateTime.now()));
            ps.setLong(12, book.getId());
            ps.executeUpdate();
            return book;
        } catch (SQLException e) {
            throw new RepositoryException("Failed to update book", e);
        }
    }

    @Override
    public boolean softDelete(long bookId) {
        String sql = "UPDATE books SET active = FALSE, updated_at = ? WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
            ps.setLong(2, bookId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new RepositoryException("Failed to soft delete book", e);
        }
    }

    @Override
    public boolean restore(long bookId) {
        String sql = "UPDATE books SET active = TRUE, updated_at = ? WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
            ps.setLong(2, bookId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new RepositoryException("Failed to restore book", e);
        }
    }

    private Book mapRow(ResultSet rs) throws SQLException {
        return new Book(
                rs.getLong("id"),
                rs.getString("title"),
                rs.getString("author"),
                rs.getString("isbn"),
                rs.getInt("publication_year"),
                getGenre(rs.getString("genre")),
                rs.getString("publisher"),
                rs.getInt("pages"),
                rs.getInt("total_copies"),
                rs.getInt("available_copies"),
                rs.getBoolean("active"),
                rs.getTimestamp("created_at").toLocalDateTime(),
                rs.getTimestamp("updated_at") != null ? rs.getTimestamp("updated_at").toLocalDateTime() : null
        );
    }

    private Genre getGenre(String genre) {
        if (genre == null) {
            return null;
        }
        try {
            return Genre.valueOf(genre);
        } catch (IllegalArgumentException e) {
            return Genre.OTHER;
        }
    }
}
