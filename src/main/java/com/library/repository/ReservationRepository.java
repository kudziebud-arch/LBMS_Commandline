package com.library.repository;

import com.library.model.Reservation;

import java.util.List;
import java.util.Optional;

/**
 * Repository for reservation queues.
 */
public interface ReservationRepository {
    Reservation save(Reservation reservation) throws RepositoryException;

    Optional<Reservation> findById(long id) throws RepositoryException;

    List<Reservation> findByBookId(long bookId) throws RepositoryException;

    List<Reservation> findByMemberId(long memberId) throws RepositoryException;

    List<Reservation> findAll() throws RepositoryException;

    boolean delete(long reservationId) throws RepositoryException;
}
