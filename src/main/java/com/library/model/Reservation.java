package com.library.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Represents a reservation/hold placed by a member on a book.
 */
public class Reservation {
    private long id;
    private long bookId;
    private long memberId;
    private LocalDateTime reservedAt;
    private boolean notified;

    public Reservation(long id, long bookId, long memberId, LocalDateTime reservedAt, boolean notified) {
        this.id = id;
        this.bookId = bookId;
        this.memberId = memberId;
        this.reservedAt = reservedAt;
        this.notified = notified;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getBookId() {
        return bookId;
    }

    public void setBookId(long bookId) {
        this.bookId = bookId;
    }

    public long getMemberId() {
        return memberId;
    }

    public void setMemberId(long memberId) {
        this.memberId = memberId;
    }

    public LocalDateTime getReservedAt() {
        return reservedAt;
    }

    public void setReservedAt(LocalDateTime reservedAt) {
        this.reservedAt = reservedAt;
    }

    public boolean isNotified() {
        return notified;
    }

    public void setNotified(boolean notified) {
        this.notified = notified;
    }

    @Override
    public String toString() {
        return "Reservation{" +
                "id=" + id +
                ", bookId=" + bookId +
                ", memberId=" + memberId +
                ", reservedAt=" + reservedAt +
                ", notified=" + notified +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Reservation)) return false;
        Reservation that = (Reservation) o;
        return id == that.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
