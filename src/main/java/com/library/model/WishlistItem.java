package com.library.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Represents a wishlist entry for a member.
 */
public class WishlistItem {
    private long id;
    private long memberId;
    private long bookId;
    private LocalDateTime addedAt;

    public WishlistItem(long id, long memberId, long bookId, LocalDateTime addedAt) {
        this.id = id;
        this.memberId = memberId;
        this.bookId = bookId;
        this.addedAt = addedAt;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getMemberId() {
        return memberId;
    }

    public void setMemberId(long memberId) {
        this.memberId = memberId;
    }

    public long getBookId() {
        return bookId;
    }

    public void setBookId(long bookId) {
        this.bookId = bookId;
    }

    public LocalDateTime getAddedAt() {
        return addedAt;
    }

    public void setAddedAt(LocalDateTime addedAt) {
        this.addedAt = addedAt;
    }

    @Override
    public String toString() {
        return "WishlistItem{" +
                "id=" + id +
                ", memberId=" + memberId +
                ", bookId=" + bookId +
                ", addedAt=" + addedAt +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof WishlistItem)) return false;
        WishlistItem that = (WishlistItem) o;
        return id == that.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
