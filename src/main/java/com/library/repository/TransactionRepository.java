package com.library.repository;

import com.library.model.BorrowTransaction;

import java.util.List;
import java.util.Optional;

/**
 * Persistence operations for borrow/return transactions.
 */
public interface TransactionRepository {
    BorrowTransaction save(BorrowTransaction transaction) throws RepositoryException;

    Optional<BorrowTransaction> findById(long transactionId) throws RepositoryException;

    List<BorrowTransaction> findByBookId(long bookId) throws RepositoryException;

    List<BorrowTransaction> findByMemberId(long memberId) throws RepositoryException;

    List<BorrowTransaction> findActiveByMember(long memberId) throws RepositoryException;

    List<BorrowTransaction> findActiveByBook(long bookId) throws RepositoryException;

    List<BorrowTransaction> findAll() throws RepositoryException;

    BorrowTransaction update(BorrowTransaction transaction) throws RepositoryException;
}
