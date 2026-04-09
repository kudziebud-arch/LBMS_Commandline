package com.library.repository;

import com.library.model.WishlistItem;

import java.util.List;
import java.util.Optional;

/**
 * Repository for member wishlists.
 */
public interface WishlistRepository {
    WishlistItem save(WishlistItem item) throws RepositoryException;

    Optional<WishlistItem> findById(long id) throws RepositoryException;

    List<WishlistItem> findByMemberId(long memberId) throws RepositoryException;

    boolean delete(long wishlistId) throws RepositoryException;

    List<WishlistItem> findAll() throws RepositoryException;
}
