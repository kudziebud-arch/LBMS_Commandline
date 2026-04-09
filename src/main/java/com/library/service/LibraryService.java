package com.library.service;

import com.library.model.*;
import com.library.repository.*;
import com.library.repository.jdbc.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Main business service for library operations.
 */
public class LibraryService {
    public static final String DEFAULT_ADMIN_USERNAME = "admin";
    public static final String DEFAULT_ADMIN_PASSWORD = "admin";

    // fine per day after due date
    private static final double DEFAULT_FINE_PER_DAY = 5.0;
    // maximum renewals per transaction
    private static final int MAX_RENEWALS = 2;

    private final BookRepository bookRepository;
    private final MemberRepository memberRepository;
    private final TransactionRepository transactionRepository;
    private final ReservationRepository reservationRepository;
    private final ReviewRepository reviewRepository;
    private final WishlistRepository wishlistRepository;

    public LibraryService() {
        this.bookRepository = new JdbcBookRepository();
        this.memberRepository = new JdbcMemberRepository();
        this.transactionRepository = new JdbcTransactionRepository();
        this.reservationRepository = new JdbcReservationRepository();
        this.reviewRepository = new JdbcReviewRepository();
        this.wishlistRepository = new JdbcWishlistRepository();

        ensureDefaultAdmin();
    }

    // --- Authentication ---

    public boolean authenticateAdmin(String username, String password) {
        return DEFAULT_ADMIN_USERNAME.equals(username) && DEFAULT_ADMIN_PASSWORD.equals(password);
    }

    public Optional<Member> authenticateMember(long memberId, String pin) {
        return memberRepository.findById(memberId)
                .filter(Member::isActive)
                .filter(member -> Objects.equals(member.getPinHash(), hashPin(pin)));
    }

    // --- Member Management ---

    public Member registerMember(String name,
                                 String email,
                                 String phone,
                                 MemberType memberType,
                                 String pin) {
        // validate
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Name cannot be empty");
        }
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email cannot be empty");
        }
        if (phone == null || phone.isBlank()) {
            throw new IllegalArgumentException("Phone cannot be empty");
        }
        if (memberType == null) {
            memberType = MemberType.STUDENT;
        }
        if (pin == null || pin.length() < 4) {
            throw new IllegalArgumentException("PIN must be at least 4 digits");
        }

        if (memberRepository.findByEmail(email).isPresent()) {
            throw new IllegalArgumentException("A member with this email already exists");
        }

        Member member = new Member(0,
                name.trim(),
                email.trim().toLowerCase(),
                phone.trim(),
                memberType,
                LocalDate.now(),
                hashPin(pin),
                true);
        return memberRepository.save(member);
    }

    public List<Member> listMembers() {
        return memberRepository.findAll();
    }

    public Optional<Member> findMemberById(long memberId) {
        return memberRepository.findById(memberId);
    }

    public Member deactivateMember(long memberId) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new IllegalArgumentException("Member not found"));
        member.setActive(false);
        return memberRepository.update(member);
    }

    // --- Book Management ---

    public Book addBook(String title,
                        String author,
                        String isbn,
                        int publicationYear,
                        Genre genre,
                        String publisher,
                        int pages,
                        int totalCopies) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Title cannot be empty");
        }
        if (author == null || author.isBlank()) {
            throw new IllegalArgumentException("Author cannot be empty");
        }
        if (isbn == null || isbn.isBlank()) {
            throw new IllegalArgumentException("ISBN cannot be empty");
        }
        if (totalCopies < 1) {
            totalCopies = 1;
        }

        if (bookRepository.findByIsbn(isbn).isPresent()) {
            throw new IllegalArgumentException("A book with this ISBN already exists");
        }

        Book book = new Book(0,
                title.trim(),
                author.trim(),
                isbn.trim(),
                publicationYear,
                genre,
                publisher == null ? null : publisher.trim(),
                pages,
                totalCopies,
                totalCopies,
                true,
                LocalDateTime.now(),
                null);

        return bookRepository.save(book);
    }

    public List<Book> listAllBooks() {
        return bookRepository.findAll();
    }

    public List<Book> searchBooks(String title,
                                  String author,
                                  String isbn,
                                  String genre,
                                  Integer yearFrom,
                                  Integer yearTo,
                                  Boolean availableOnly) {
        return bookRepository.search(title, author, isbn, genre, yearFrom, yearTo, availableOnly);
    }

    public Optional<Book> findBookById(long bookId) {
        return bookRepository.findById(bookId);
    }

    public Book updateBook(Book book) {
        book.setUpdatedAt(LocalDateTime.now());
        return bookRepository.update(book);
    }

    public boolean softDeleteBook(long bookId) {
        return bookRepository.softDelete(bookId);
    }

    public boolean restoreBook(long bookId) {
        return bookRepository.restore(bookId);
    }

    // --- Circulation ---

    public BorrowTransaction issueBook(long bookId, long memberId) {
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new IllegalArgumentException("Book not found"));
        if (!book.isActive()) {
            throw new IllegalStateException("Book is not active");
        }
        if (book.getAvailableCopies() <= 0) {
            throw new IllegalStateException("No copies available for issue");
        }

        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new IllegalArgumentException("Member not found"));
        if (!member.isActive()) {
            throw new IllegalStateException("Member is not active");
        }

        int currentlyBorrowed = transactionRepository.findActiveByMember(memberId).size();
        if (currentlyBorrowed >= member.getMemberType().getBorrowLimit()) {
            throw new IllegalStateException("Member reached borrow limit");
        }

        LocalDate issueDate = LocalDate.now();
        LocalDate dueDate = issueDate.plusDays(member.getMemberType().getBorrowDays());

        BorrowTransaction transaction = new BorrowTransaction(0, bookId, memberId, issueDate, dueDate, null, 0, 0);
        transaction = transactionRepository.save(transaction);

        book.setAvailableCopies(book.getAvailableCopies() - 1);
        bookRepository.update(book);

        return transaction;
    }

    public double returnBook(long bookId, long memberId) {
        List<BorrowTransaction> active = transactionRepository.findActiveByBook(bookId);
        Optional<BorrowTransaction> optTx = active.stream()
                .filter(t -> t.getMemberId() == memberId)
                .findFirst();

        BorrowTransaction tx = optTx.orElseThrow(() -> new IllegalStateException("No active loan found for this member and book"));
        LocalDate today = LocalDate.now();
        tx.setReturnDate(today);

        double fine = calculateFine(tx);
        tx.setFinePaid(fine);
        transactionRepository.update(tx);

        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new IllegalStateException("Book not found after return"));
        book.setAvailableCopies(book.getAvailableCopies() + 1);
        bookRepository.update(book);

        // notify next reservation
        notifyNextReservation(bookId);

        return fine;
    }

    public BorrowTransaction renewBook(long bookId, long memberId) {
        List<BorrowTransaction> active = transactionRepository.findActiveByBook(bookId);
        BorrowTransaction tx = active.stream()
                .filter(t -> t.getMemberId() == memberId)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No active loan found for this member and book"));

        if (tx.getRenewCount() >= MAX_RENEWALS) {
            throw new IllegalStateException("Maximum renewals reached");
        }

        // if there are pending reservations, cannot renew
        List<Reservation> reservations = reservationRepository.findByBookId(bookId);
        if (!reservations.isEmpty()) {
            throw new IllegalStateException("Cannot renew while reservations exist");
        }

        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new IllegalArgumentException("Member not found"));
        tx.setRenewCount(tx.getRenewCount() + 1);
        tx.setDueDate(tx.getDueDate().plusDays(member.getMemberType().getBorrowDays()));
        return transactionRepository.update(tx);
    }

    public Reservation reserveBook(long bookId, long memberId) {
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new IllegalArgumentException("Book not found"));

        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new IllegalArgumentException("Member not found"));

        // if book available, no need to reserve
        if (book.getAvailableCopies() > 0) {
            throw new IllegalStateException("Book is currently available; no reservation needed");
        }

        List<Reservation> existing = reservationRepository.findByBookId(bookId);
        boolean alreadyReserved = existing.stream().anyMatch(r -> r.getMemberId() == memberId);
        if (alreadyReserved) {
            throw new IllegalStateException("You already have a reservation for this book");
        }

        Reservation reservation = new Reservation(0, bookId, memberId, LocalDateTime.now(), false);
        return reservationRepository.save(reservation);
    }

    public List<Reservation> listReservations(long memberId) {
        return reservationRepository.findByMemberId(memberId);
    }

    public Review reviewBook(long bookId, long memberId, int rating, String comment) {
        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException("Rating must be between 1 and 5");
        }
        if (comment == null) {
            comment = "";
        }
        Review review = new Review(0, bookId, memberId, rating, comment.trim(), LocalDateTime.now());
        return reviewRepository.save(review);
    }

    public List<Review> getBookReviews(long bookId) {
        return reviewRepository.findByBookId(bookId);
    }

    public WishlistItem addToWishlist(long memberId, long bookId) {
        WishlistItem item = new WishlistItem(0, memberId, bookId, LocalDateTime.now());
        return wishlistRepository.save(item);
    }

    public List<WishlistItem> getWishlist(long memberId) {
        return wishlistRepository.findByMemberId(memberId);
    }

    public boolean removeFromWishlist(long wishlistId) {
        return wishlistRepository.delete(wishlistId);
    }

    // --- Reporting ---

    public List<Book> topBorrowedBooks(int limit) {
        List<BorrowTransaction> all = transactionRepository.findAll();
        Map<Long, Long> borrowCounts = all.stream()
                .collect(Collectors.groupingBy(BorrowTransaction::getBookId, Collectors.counting()));

        return borrowCounts.entrySet().stream()
                .sorted(Map.Entry.<Long, Long>comparingByValue(Comparator.reverseOrder()))
                .limit(limit)
                .map(Map.Entry::getKey)
                .map(bookRepository::findById)
                .filter(Optional::isPresent)
                .map(Optional::get)
                .collect(Collectors.toList());
    }

    public List<BorrowTransaction> overdueLoans() {
        LocalDate today = LocalDate.now();
        return transactionRepository.findAll().stream()
                .filter(tx -> tx.getReturnDate() == null)
                .filter(tx -> tx.getDueDate().isBefore(today))
                .collect(Collectors.toList());
    }

    public List<BorrowTransaction> memberHistory(long memberId) {
        return transactionRepository.findByMemberId(memberId);
    }

    public List<Book> neverBorrowedBooks() {
        Set<Long> borrowed = transactionRepository.findAll().stream()
                .map(BorrowTransaction::getBookId)
                .collect(Collectors.toSet());
        return bookRepository.findAll().stream()
                .filter(b -> !borrowed.contains(b.getId()))
                .collect(Collectors.toList());
    }

    public Map<String, Long> circulationSummary(LocalDate from, LocalDate to) {
        List<BorrowTransaction> all = transactionRepository.findAll();
        Map<String, Long> summary = new LinkedHashMap<>();
        LocalDate current = from;
        while (!current.isAfter(to)) {
            LocalDate day = current;
            long count = all.stream()
                    .filter(tx -> !tx.getIssueDate().isBefore(day) && !tx.getIssueDate().isAfter(day))
                    .count();
            summary.put(day.toString(), count);
            current = current.plusDays(1);
        }
        return summary;
    }

    public double calculateFine(BorrowTransaction transaction) {
        LocalDate today = LocalDate.now();
        if (transaction.getReturnDate() != null) {
            today = transaction.getReturnDate();
        }
        long overdueDays = ChronoUnit.DAYS.between(transaction.getDueDate(), today);
        if (overdueDays <= 0) {
            return 0;
        }
        return overdueDays * DEFAULT_FINE_PER_DAY;
    }

    public double getMemberOutstandingFine(long memberId) {
        return transactionRepository.findByMemberId(memberId).stream()
                .filter(tx -> tx.getFinePaid() > 0)
                .mapToDouble(BorrowTransaction::getFinePaid)
                .sum();
    }

    public List<BorrowTransaction> listAllTransactions() {
        return transactionRepository.findAll();
    }

    public List<Reservation> listAllReservations() {
        return reservationRepository.findAll();
    }

    public List<WishlistItem> listAllWishlistItems() {
        return wishlistRepository.findAll();
    }

    public List<Review> listAllReviews() {
        return reviewRepository.findAll();
    }

    private void ensureDefaultAdmin() {
        if (memberRepository.findAll().isEmpty()) {
            Member m1 = new Member(0, "John Doe", "john@example.com", "1234567890", MemberType.STUDENT, LocalDate.now(), hashPin("1234"), true);
            Member m2 = new Member(0, "Jane Smith", "jane@example.com", "0987654321", MemberType.TEACHER, LocalDate.now().minusDays(30), hashPin("4321"), true);
            memberRepository.save(m1);
            memberRepository.save(m2);
        }

        if (bookRepository.findAll().isEmpty()) {
            Book b1 = new Book(0, "Java Programming", "John Smith", "978-0123456789", 2020, Genre.TECHNOLOGY, "Tech Publishers", 500, 5, 5, true, LocalDateTime.now(), null);
            Book b2 = new Book(0, "Data Structures", "Jane Doe", "978-0987654321", 2019, Genre.TECHNOLOGY, "Edu Publishers", 400, 3, 3, true, LocalDateTime.now(), null);
            Book b3 = new Book(0, "Advanced Algorithms", "Alan Turing", "978-1111111111", 2018, Genre.TECHNOLOGY, "Algo House", 450, 1, 0, true, LocalDateTime.now(), null); // no copy for reservation
            bookRepository.save(b1);
            bookRepository.save(b2);
            bookRepository.save(b3);
        }

        // small dataset of circulation/reservation/wishlist/review
        List<Member> members = memberRepository.findAll();
        List<Book> books = bookRepository.findAll();
        Optional<Member> member1 = members.stream().filter(m -> "john@example.com".equals(m.getEmail())).findFirst();
        Optional<Book> book1 = books.stream().filter(b -> "978-0123456789".equals(b.getIsbn())).findFirst();
        Optional<Book> book2 = books.stream().filter(b -> "978-0987654321".equals(b.getIsbn())).findFirst();
        Optional<Book> book3 = books.stream().filter(b -> "978-1111111111".equals(b.getIsbn())).findFirst();

        if (member1.isPresent() && book1.isPresent() && book2.isPresent()) {
            if (transactionRepository.findAll().isEmpty()) {
                BorrowTransaction t1 = new BorrowTransaction(0, book1.get().getId(), member1.get().getId(), LocalDate.now().minusDays(2), LocalDate.now().plusDays(5), null, 0, 0);
                transactionRepository.save(t1);
                book1.get().setAvailableCopies(book1.get().getAvailableCopies() - 1);
                bookRepository.update(book1.get());

                BorrowTransaction t2 = new BorrowTransaction(0, book2.get().getId(), member1.get().getId(), LocalDate.now().minusDays(20), LocalDate.now().minusDays(6), null, 0, 0);
                transactionRepository.save(t2);
                book2.get().setAvailableCopies(book2.get().getAvailableCopies() - 1);
                bookRepository.update(book2.get());
            }
        }

        if (member1.isPresent() && book3.isPresent() && reservationRepository.findAll().isEmpty()) {
            Reservation r = new Reservation(0, book3.get().getId(), member1.get().getId(), LocalDateTime.now().minusDays(1), true);
            reservationRepository.save(r);
        }

        if (member1.isPresent() && book2.isPresent() && wishlistRepository.findAll().isEmpty()) {
            WishlistItem w = new WishlistItem(0, member1.get().getId(), book2.get().getId(), LocalDateTime.now().minusDays(2));
            wishlistRepository.save(w);
        }

        if (member1.isPresent() && book1.isPresent() && reviewRepository.findAll().isEmpty()) {
            Review rev = new Review(0, book1.get().getId(), member1.get().getId(), 5, "Great beginner book for Java!", LocalDateTime.now().minusDays(3));
            reviewRepository.save(rev);
        }
    }

    private void notifyNextReservation(long bookId) {
        List<Reservation> reservations = reservationRepository.findByBookId(bookId);
        if (reservations.isEmpty()) {
            return;
        }
        Reservation next = reservations.get(0);
        next.setNotified(true);
        reservationRepository.save(next);
        // In a real application we would send an email/notification; for console will show when member logs in.
    }

    private String hashPin(String pin) {
        // Simple one-way hashing using built-in hash; in production use a secure password hashing algorithm
        return Integer.toHexString(Objects.hash(pin));
    }
}
