package com.library.repository;

import com.library.model.Book;

import java.util.List;
import java.util.Optional;

/**
 * Repository abstraction for book CRUD + search.
 */
public interface BookRepository {
    Book save(Book book) throws RepositoryException;

    Optional<Book> findById(long id) throws RepositoryException;

    Optional<Book> findByIsbn(String isbn) throws RepositoryException;

    List<Book> findAll() throws RepositoryException;

    List<Book> search(String title, String author, String isbn, String genre, Integer yearFrom, Integer yearTo, Boolean availableOnly) throws RepositoryException;

    Book update(Book book) throws RepositoryException;

    boolean softDelete(long bookId) throws RepositoryException;

    boolean restore(long bookId) throws RepositoryException;
}
