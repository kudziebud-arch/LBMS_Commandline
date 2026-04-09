package com.library.repository;

import com.library.model.Review;

import java.util.List;
import java.util.Optional;

/**
 * Repository for book reviews and ratings.
 */
public interface ReviewRepository {
    Review save(Review review) throws RepositoryException;

    Optional<Review> findById(long id) throws RepositoryException;

    List<Review> findByBookId(long bookId) throws RepositoryException;

    List<Review> findByMemberId(long memberId) throws RepositoryException;

    List<Review> findAll() throws RepositoryException;
}
