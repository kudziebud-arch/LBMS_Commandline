package com.library.repository;

import com.library.model.Member;

import java.util.List;
import java.util.Optional;

/**
 * Repository abstraction for member CRUD and lookup.
 */
public interface MemberRepository {
    Member save(Member member) throws RepositoryException;

    Optional<Member> findById(long memberId) throws RepositoryException;

    Optional<Member> findByEmail(String email) throws RepositoryException;

    List<Member> findAll() throws RepositoryException;

    Member update(Member member) throws RepositoryException;
}
