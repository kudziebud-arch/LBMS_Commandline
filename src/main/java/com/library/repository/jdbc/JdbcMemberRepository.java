package com.library.repository.jdbc;

import com.library.config.Database;
import com.library.model.Member;
import com.library.model.MemberType;
import com.library.repository.MemberRepository;
import com.library.repository.RepositoryException;

import javax.sql.DataSource;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC-based implementation of {@link MemberRepository}.
 */
public class JdbcMemberRepository implements MemberRepository {
    private final DataSource dataSource;

    public JdbcMemberRepository() {
        this.dataSource = Database.getDataSource();
    }

    @Override
    public Member save(Member member) {
        String sql = "INSERT INTO members (name, email, phone, member_type, join_date, pin_hash, active) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, member.getName());
            ps.setString(2, member.getEmail());
            ps.setString(3, member.getPhone());
            ps.setString(4, member.getMemberType().name());
            ps.setDate(5, Date.valueOf(member.getJoinDate()));
            ps.setString(6, member.getPinHash());
            ps.setBoolean(7, member.isActive());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    member.setId(keys.getLong(1));
                    return member;
                }
            }
            throw new RepositoryException("Failed to obtain generated member id");
        } catch (SQLException e) {
            throw new RepositoryException("Failed to save member", e);
        }
    }

    @Override
    public Optional<Member> findById(long memberId) {
        String sql = "SELECT * FROM members WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Failed to find member by id", e);
        }
    }

    @Override
    public Optional<Member> findByEmail(String email) {
        String sql = "SELECT * FROM members WHERE email = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Failed to find member by email", e);
        }
    }

    @Override
    public List<Member> findAll() {
        String sql = "SELECT * FROM members";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Member> result = new ArrayList<>();
            while (rs.next()) {
                result.add(mapRow(rs));
            }
            return result;
        } catch (SQLException e) {
            throw new RepositoryException("Failed to fetch all members", e);
        }
    }

    @Override
    public Member update(Member member) {
        String sql = "UPDATE members SET name=?, email=?, phone=?, member_type=?, join_date=?, pin_hash=?, active=? WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, member.getName());
            ps.setString(2, member.getEmail());
            ps.setString(3, member.getPhone());
            ps.setString(4, member.getMemberType().name());
            ps.setDate(5, Date.valueOf(member.getJoinDate()));
            ps.setString(6, member.getPinHash());
            ps.setBoolean(7, member.isActive());
            ps.setLong(8, member.getId());
            ps.executeUpdate();
            return member;
        } catch (SQLException e) {
            throw new RepositoryException("Failed to update member", e);
        }
    }

    private Member mapRow(ResultSet rs) throws SQLException {
        return new Member(
                rs.getLong("id"),
                rs.getString("name"),
                rs.getString("email"),
                rs.getString("phone"),
                MemberType.valueOf(rs.getString("member_type")),
                rs.getDate("join_date").toLocalDate(),
                rs.getString("pin_hash"),
                rs.getBoolean("active")
        );
    }
}
