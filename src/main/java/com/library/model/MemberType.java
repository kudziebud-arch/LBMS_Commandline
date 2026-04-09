package com.library.model;

/**
 * Defines different member categories and their borrowing rules.
 */
public enum MemberType {
    STUDENT(3, 7),
    TEACHER(10, 30),
    STAFF(5, 14);

    private final int borrowLimit;
    private final int borrowDays;

    MemberType(int borrowLimit, int borrowDays) {
        this.borrowLimit = borrowLimit;
        this.borrowDays = borrowDays;
    }

    /**
     * Maximum number of books that can be borrowed at the same time.
     */
    public int getBorrowLimit() {
        return borrowLimit;
    }

    /**
     * Standard borrowing duration in days.
     */
    public int getBorrowDays() {
        return borrowDays;
    }
}
