package com.library.app;

import com.library.model.*;
import com.library.service.BackupService;
import com.library.service.LibraryService;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;

/**
 * Console based entry point for the Library Management System.
 */
public class LibraryManagementSystem {
    private static final String ANSI_RESET = "\u001B[0m";
    private static final String ANSI_RED = "\u001B[31m";
    private static final String ANSI_GREEN = "\u001B[32m";
    private static final String ANSI_YELLOW = "\u001B[33m";
    private static final String ANSI_CYAN = "\u001B[36m";

    private final LibraryService library;
    private final BackupService backupService;
    private final Scanner scanner;

    private UserSession session;

    public LibraryManagementSystem() {
        library = new LibraryService();
        backupService = new BackupService(library);
        scanner = new Scanner(System.in);
    }

    public static void main(String[] args) {
        LibraryManagementSystem system = new LibraryManagementSystem();
        system.start();
    }

    private void start() {
        printHeader();
        printDemoData();
        while (true) {
            printMainMenu();
            int choice = readInt("Select an option: ");

            switch (choice) {
                case 1 -> loginAdmin();
                case 2 -> loginMember();
                case 0 -> {
                    println(ANSI_CYAN + "Thanks for using the Library Management System. Goodbye!" + ANSI_RESET);
                    scanner.close();
                    return;
                }
                default -> println(ANSI_RED + "Invalid choice. Please try again." + ANSI_RESET);
            }
        }
    }

    private void printHeader() {
        println(ANSI_CYAN + "===========================================" + ANSI_RESET);
        println(ANSI_CYAN + "   Library Management System (v1.0)" + ANSI_RESET);
        println(ANSI_CYAN + "===========================================" + ANSI_RESET);
    }

    private void printMainMenu() {
        println("\n" + ANSI_YELLOW + "--- Main Menu ---" + ANSI_RESET);
        println("1. Login as Admin");
        println("2. Login as Member");
        println("0. Exit");
    }

    private void printDemoData() {
        println(ANSI_CYAN + "\n--- Demo Data (auto seeded) ---" + ANSI_RESET);
        println("Admin login: admin / admin");
        println("Member login: Member ID=1, PIN=1234 (John Doe)");
        println("\nStored members:");
        library.listMembers().forEach(member -> println(member.toString()));

        println("\nStored books:");
        library.listAllBooks().forEach(book -> println(book.toString()));

        println("\nActive loans (should include issued + overdue):");
        library.listAllTransactions().forEach(tx -> println(tx.toString()));

        println("\nReservations:");
        library.listAllReservations().forEach(res -> println(res.toString()));

        println("\nWishlist items:");
        library.listAllWishlistItems().forEach(w -> println(w.toString()));

        println("\nReviews:");
        library.listAllReviews().forEach(r -> println(r.toString()));
        println(ANSI_CYAN + "--- End demo data ---\n" + ANSI_RESET);
    }

    private void loginAdmin() {
        println(ANSI_GREEN + "-- Admin Login --" + ANSI_RESET);
        String username = readString("Username: ");
        String password = readString("Password: ");
        if (library.authenticateAdmin(username, password)) {
            this.session = new UserSession(UserRole.ADMIN, -1);
            println(ANSI_GREEN + "Logged in as admin." + ANSI_RESET);
            adminLoop();
        } else {
            println(ANSI_RED + "Invalid admin credentials." + ANSI_RESET);
        }
    }

    private void loginMember() {
        println(ANSI_GREEN + "-- Member Login --" + ANSI_RESET);
        long memberId = readLong("Member ID: ");
        String pin = readString("PIN: ");
        Optional<Member> member = library.authenticateMember(memberId, pin);
        if (member.isPresent()) {
            this.session = new UserSession(UserRole.MEMBER, memberId);
            println(ANSI_GREEN + "Welcome, " + member.get().getName() + "!" + ANSI_RESET);
            memberLoop(member.get());
        } else {
            println(ANSI_RED + "Invalid member credentials or account inactive." + ANSI_RESET);
        }
    }

    private void adminLoop() {
        while (true) {
            printAdminMenu();
            int choice = readInt("Select an option: ");
            switch (choice) {
                case 1 -> manageBooks();
                case 2 -> manageMembers();
                case 3 -> circulationMenu();
                case 4 -> reportingMenu();
                case 5 -> backupMenu();
                case 0 -> {
                    println(ANSI_CYAN + "Logging out from admin account." + ANSI_RESET);
                    session = null;
                    return;
                }
                default -> println(ANSI_RED + "Invalid choice." + ANSI_RESET);
            }
        }
    }

    private void memberLoop(Member member) {
        while (true) {
            printMemberMenu();
            int choice = readInt("Select an option: ");
            switch (choice) {
                case 1 -> searchBooksMenu();
                case 2 -> viewBorrowedBooks(member);
                case 3 -> renewBook(member);
                case 4 -> returnBook(member);
                case 5 -> reserveBook(member);
                case 6 -> wishlistMenu(member);
                case 7 -> viewNotifications(member);
                case 8 -> reviewBook(member);
                case 9 -> viewFine(member);
                case 0 -> {
                    println(ANSI_CYAN + "Logging out." + ANSI_RESET);
                    session = null;
                    return;
                }
                default -> println(ANSI_RED + "Invalid choice." + ANSI_RESET);
            }
        }
    }

    // --- Admin Menus ---

    private void printAdminMenu() {
        println("\n" + ANSI_YELLOW + "-- Admin Dashboard --" + ANSI_RESET);
        println("1. Manage Books");
        println("2. Manage Members");
        println("3. Circulation (issue/return)");
        println("4. Reports & Analytics");
        println("5. Backup / Restore");
        println("0. Logout");
    }

    private void manageBooks() {
        while (true) {
            println("\n" + ANSI_YELLOW + "-- Book Management --" + ANSI_RESET);
            println("1. Add new book");
            println("2. Update book");
            println("3. List all books");
            println("4. Search books");
            println("5. Soft delete book");
            println("6. Restore book");
            println("0. Back");

            int choice = readInt("Select an option: ");
            switch (choice) {
                case 1 -> addBookFlow();
                case 2 -> updateBookFlow();
                case 3 -> listBooks(library.listAllBooks());
                case 4 -> searchBooksMenu();
                case 5 -> softDeleteBookFlow();
                case 6 -> restoreBookFlow();
                case 0 -> {
                    return;
                }
                default -> println(ANSI_RED + "Invalid choice." + ANSI_RESET);
            }
        }
    }

    private void manageMembers() {
        while (true) {
            println("\n" + ANSI_YELLOW + "-- Member Management --" + ANSI_RESET);
            println("1. Register new member");
            println("2. List members");
            println("3. Deactivate member");
            println("0. Back");

            int choice = readInt("Select an option: ");
            switch (choice) {
                case 1 -> registerMemberFlow();
                case 2 -> listMembers(library.listMembers());
                case 3 -> deactivateMemberFlow();
                case 0 -> {
                    return;
                }
                default -> println(ANSI_RED + "Invalid choice." + ANSI_RESET);
            }
        }
    }

    private void circulationMenu() {
        while (true) {
            println("\n" + ANSI_YELLOW + "-- Circulation --" + ANSI_RESET);
            println("1. Issue book");
            println("2. Return book");
            println("3. Renew book");
            println("4. Reserve book");
            println("0. Back");

            int choice = readInt("Select an option: ");
            switch (choice) {
                case 1 -> issueBookFlow();
                case 2 -> returnBookFlow();
                case 3 -> renewBookFlow();
                case 4 -> reserveBookFlow();
                case 0 -> {
                    return;
                }
                default -> println(ANSI_RED + "Invalid choice." + ANSI_RESET);
            }
        }
    }

    private void reportingMenu() {
        while (true) {
            println("\n" + ANSI_YELLOW + "-- Reports & Analytics --" + ANSI_RESET);
            println("1. Top borrowed books");
            println("2. Overdue books");
            println("3. Member borrowing history");
            println("4. Never borrowed books");
            println("5. Daily circulation summary (last 7 days)");
            println("0. Back");

            int choice = readInt("Select an option: ");
            switch (choice) {
                case 1 -> showTopBorrowedBooks();
                case 2 -> showOverdueBooks();
                case 3 -> showMemberHistory();
                case 4 -> showNeverBorrowedBooks();
                case 5 -> showCirculationSummary();
                case 0 -> {
                    return;
                }
                default -> println(ANSI_RED + "Invalid choice." + ANSI_RESET);
            }
        }
    }

    private void backupMenu() {
        while (true) {
            println("\n" + ANSI_YELLOW + "-- Backup & Restore --" + ANSI_RESET);
            println("1. Export library data to JSON");
            println("2. Import library data from JSON");
            println("0. Back");

            int choice = readInt("Select an option: ");
            switch (choice) {
                case 1 -> exportData();
                case 2 -> importData();
                case 0 -> {
                    return;
                }
                default -> println(ANSI_RED + "Invalid choice." + ANSI_RESET);
            }
        }
    }

    // --- Member Menus ---

    private void printMemberMenu() {
        println("\n" + ANSI_YELLOW + "-- Member Dashboard --" + ANSI_RESET);
        println("1. Search books");
        println("2. View borrowed books");
        println("3. Renew a book");
        println("4. Return a book");
        println("5. Reserve a book");
        println("6. Wishlist");
        println("7. View notifications");
        println("8. Add review");
        println("9. View outstanding fines");
        println("0. Logout");
    }

    // --- Flows & Actions ---

    private void addBookFlow() {
        println(ANSI_GREEN + "-- Add New Book --" + ANSI_RESET);
        String title = readString("Title: ");
        String author = readString("Author: ");
        String isbn = readString("ISBN: ");
        int year = readInt("Publication year (e.g. 2020): ");
        String genre = readString("Genre (e.g. FICTION): ");
        String publisher = readString("Publisher: ");
        int pages = readInt("Number of pages: ");
        int copies = readInt("Total copies: ");
        try {
            Book book = library.addBook(title, author, isbn, year, parseGenre(genre), publisher, pages, copies);
            println(ANSI_GREEN + "Book added: " + book.getTitle() + ANSI_RESET);
        } catch (Exception ex) {
            println(ANSI_RED + "Failed to add book: " + ex.getMessage() + ANSI_RESET);
        }
    }

    private void updateBookFlow() {
        println(ANSI_GREEN + "-- Update Book --" + ANSI_RESET);
        long bookId = readLong("Book ID: ");
        Optional<Book> opt = library.findBookById(bookId);
        if (opt.isEmpty()) {
            println(ANSI_RED + "Book not found." + ANSI_RESET);
            return;
        }
        Book book = opt.get();
        println("Current: " + book);
        String title = readString("New title (leave blank to keep): ");
        if (!title.isBlank()) {
            book.setTitle(title);
        }
        String author = readString("New author (leave blank to keep): ");
        if (!author.isBlank()) {
            book.setAuthor(author);
        }
        String isbn = readString("New ISBN (leave blank to keep): ");
        if (!isbn.isBlank()) {
            book.setIsbn(isbn);
        }
        String yearText = readString("New publication year (leave blank to keep): ");
        if (!yearText.isBlank()) {
            try {
                book.setPublicationYear(Integer.parseInt(yearText));
            } catch (NumberFormatException ignored) {
            }
        }
        String genre = readString("New genre (leave blank to keep): ");
        if (!genre.isBlank()) {
            book.setGenre(parseGenre(genre));
        }
        String publisher = readString("New publisher (leave blank to keep): ");
        if (!publisher.isBlank()) {
            book.setPublisher(publisher);
        }
        String pagesText = readString("New page count (leave blank to keep): ");
        if (!pagesText.isBlank()) {
            try {
                book.setPages(Integer.parseInt(pagesText));
            } catch (NumberFormatException ignored) {
            }
        }
        try {
            library.updateBook(book);
            println(ANSI_GREEN + "Book updated." + ANSI_RESET);
        } catch (Exception ex) {
            println(ANSI_RED + "Failed to update book: " + ex.getMessage() + ANSI_RESET);
        }
    }

    private void softDeleteBookFlow() {
        long bookId = readLong("Book ID to delete: ");
        boolean ok = library.softDeleteBook(bookId);
        if (ok) {
            println(ANSI_GREEN + "Book soft-deleted." + ANSI_RESET);
        } else {
            println(ANSI_RED + "Failed to delete book. It may not exist." + ANSI_RESET);
        }
    }

    private void restoreBookFlow() {
        long bookId = readLong("Book ID to restore: ");
        boolean ok = library.restoreBook(bookId);
        if (ok) {
            println(ANSI_GREEN + "Book restored." + ANSI_RESET);
        } else {
            println(ANSI_RED + "Failed to restore book. It may not exist." + ANSI_RESET);
        }
    }

    private void registerMemberFlow() {
        println(ANSI_GREEN + "-- Register Member --" + ANSI_RESET);
        String name = readString("Name: ");
        String email = readString("Email: ");
        String phone = readString("Phone: ");
        String type = readString("Membership type (STUDENT/TEACHER/STAFF): ");
        String pin = readString("4-digit PIN: ");
        try {
            Member member = library.registerMember(name, email, phone, parseMemberType(type), pin);
            println(ANSI_GREEN + "Member created. ID: " + member.getId() + ANSI_RESET);
        } catch (Exception ex) {
            println(ANSI_RED + "Failed to register member: " + ex.getMessage() + ANSI_RESET);
        }
    }

    private void deactivateMemberFlow() {
        long memberId = readLong("Member ID to deactivate: ");
        try {
            library.deactivateMember(memberId);
            println(ANSI_GREEN + "Member deactivated." + ANSI_RESET);
        } catch (Exception ex) {
            println(ANSI_RED + "Failed to deactivate member: " + ex.getMessage() + ANSI_RESET);
        }
    }

    private void issueBookFlow() {
        long bookId = readLong("Book ID: ");
        long memberId = readLong("Member ID: ");
        try {
            library.issueBook(bookId, memberId);
            println(ANSI_GREEN + "Book issued." + ANSI_RESET);
        } catch (Exception ex) {
            println(ANSI_RED + "Issue failed: " + ex.getMessage() + ANSI_RESET);
        }
    }

    private void returnBookFlow() {
        long bookId = readLong("Book ID: ");
        long memberId = readLong("Member ID: ");
        try {
            double fine = library.returnBook(bookId, memberId);
            if (fine > 0) {
                println(ANSI_YELLOW + "Returned with fine: ₹" + fine + ANSI_RESET);
            } else {
                println(ANSI_GREEN + "Returned successfully." + ANSI_RESET);
            }
        } catch (Exception ex) {
            println(ANSI_RED + "Return failed: " + ex.getMessage() + ANSI_RESET);
        }
    }

    private void renewBookFlow() {
        long bookId = readLong("Book ID: ");
        long memberId = readLong("Member ID: ");
        try {
            library.renewBook(bookId, memberId);
            println(ANSI_GREEN + "Book renewed." + ANSI_RESET);
        } catch (Exception ex) {
            println(ANSI_RED + "Renewal failed: " + ex.getMessage() + ANSI_RESET);
        }
    }

    private void reserveBookFlow() {
        long bookId = readLong("Book ID: ");
        long memberId = readLong("Member ID: ");
        try {
            library.reserveBook(bookId, memberId);
            println(ANSI_GREEN + "Reservation placed." + ANSI_RESET);
        } catch (Exception ex) {
            println(ANSI_RED + "Reservation failed: " + ex.getMessage() + ANSI_RESET);
        }
    }

    private void showTopBorrowedBooks() {
        List<Book> top = library.topBorrowedBooks(10);
        println(ANSI_GREEN + "-- Top Borrowed Books --" + ANSI_RESET);
        top.forEach(b -> println("* " + b.getTitle() + " by " + b.getAuthor()));
    }

    private void showOverdueBooks() {
        List<BorrowTransaction> overdue = library.overdueLoans();
        println(ANSI_GREEN + "-- Overdue Loans --" + ANSI_RESET);
        if (overdue.isEmpty()) {
            println(ANSI_YELLOW + "No overdue loans." + ANSI_RESET);
            return;
        }
        overdue.forEach(tx -> println("Book ID: " + tx.getBookId() + " Member ID: " + tx.getMemberId() + " Due: " + tx.getDueDate()));
    }

    private void showMemberHistory() {
        long memberId = readLong("Member ID: ");
        List<BorrowTransaction> history = library.memberHistory(memberId);
        if (history.isEmpty()) {
            println(ANSI_YELLOW + "No borrowing history for this member." + ANSI_RESET);
            return;
        }
        history.forEach(tx -> println(tx.toString()));
    }

    private void showNeverBorrowedBooks() {
        List<Book> never = library.neverBorrowedBooks();
        println(ANSI_GREEN + "-- Never Borrowed Books --" + ANSI_RESET);
        if (never.isEmpty()) {
            println(ANSI_YELLOW + "All books have been borrowed at least once." + ANSI_RESET);
            return;
        }
        never.forEach(b -> println("* " + b.getTitle()));
    }

    private void showCirculationSummary() {
        LocalDate to = LocalDate.now();
        LocalDate from = to.minusDays(6);
        var summary = library.circulationSummary(from, to);
        println(ANSI_GREEN + "-- Circulation (last 7 days) --" + ANSI_RESET);
        summary.forEach((day, count) -> println(day + ": " + count + " issues"));
    }

    private void exportData() {
        String path = readString("Backup file path: ");
        try {
            backupService.exportToJson(Path.of(path));
            println(ANSI_GREEN + "Exported successfully." + ANSI_RESET);
        } catch (Exception ex) {
            println(ANSI_RED + "Export failed: " + ex.getMessage() + ANSI_RESET);
        }
    }

    private void importData() {
        String path = readString("Backup file path: ");
        try {
            backupService.importFromJson(Path.of(path));
            println(ANSI_GREEN + "Import completed." + ANSI_RESET);
        } catch (Exception ex) {
            println(ANSI_RED + "Import failed: " + ex.getMessage() + ANSI_RESET);
        }
    }

    private void searchBooksMenu() {
        println(ANSI_GREEN + "-- Book Search --" + ANSI_RESET);
        String title = readString("Title filter (press enter to skip): ");
        String author = readString("Author filter (press enter to skip): ");
        String isbn = readString("ISBN filter (press enter to skip): ");
        String genre = readString("Genre filter (press enter to skip): ");
        String yearFrom = readString("Year from (press enter to skip): ");
        String yearTo = readString("Year to (press enter to skip): ");
        String avail = readString("Only available (y/n): ");

        Integer from = null;
        Integer to = null;
        try {
            if (!yearFrom.isBlank()) {
                from = Integer.parseInt(yearFrom.trim());
            }
            if (!yearTo.isBlank()) {
                to = Integer.parseInt(yearTo.trim());
            }
        } catch (NumberFormatException ignored) {
        }

        Boolean onlyAvailable = null;
        if ("y".equalsIgnoreCase(avail)) {
            onlyAvailable = true;
        }
        List<Book> results = library.searchBooks(title, author, isbn, genre, from, to, onlyAvailable);
        listBooks(results);
    }

    private void viewBorrowedBooks(Member member) {
        List<BorrowTransaction> active = library.memberHistory(member.getId()).stream()
                .filter(tx -> tx.getReturnDate() == null)
                .toList();
        if (active.isEmpty()) {
            println(ANSI_YELLOW + "You have no borrowed books." + ANSI_RESET);
            return;
        }
        active.forEach(tx -> println(tx.toString()));
    }

    private void renewBook(Member member) {
        long bookId = readLong("Book ID to renew: ");
        try {
            library.renewBook(bookId, member.getId());
            println(ANSI_GREEN + "Renewed successfully." + ANSI_RESET);
        } catch (Exception ex) {
            println(ANSI_RED + "Renew failed: " + ex.getMessage() + ANSI_RESET);
        }
    }

    private void returnBook(Member member) {
        long bookId = readLong("Book ID to return: ");
        try {
            double fine = library.returnBook(bookId, member.getId());
            if (fine > 0) {
                println(ANSI_YELLOW + "Return successful. Fine: ₹" + fine + ANSI_RESET);
            } else {
                println(ANSI_GREEN + "Return successful." + ANSI_RESET);
            }
        } catch (Exception ex) {
            println(ANSI_RED + "Return failed: " + ex.getMessage() + ANSI_RESET);
        }
    }

    private void reserveBook(Member member) {
        long bookId = readLong("Book ID to reserve: ");
        try {
            library.reserveBook(bookId, member.getId());
            println(ANSI_GREEN + "Reservation placed." + ANSI_RESET);
        } catch (Exception ex) {
            println(ANSI_RED + "Reservation failed: " + ex.getMessage() + ANSI_RESET);
        }
    }

    private void wishlistMenu(Member member) {
        while (true) {
            println("\n" + ANSI_YELLOW + "-- Wishlist --" + ANSI_RESET);
            println("1. View wishlist");
            println("2. Add to wishlist");
            println("3. Remove from wishlist");
            println("0. Back");
            int choice = readInt("Select an option: ");
            switch (choice) {
                case 1 -> {
                    List<WishlistItem> items = library.getWishlist(member.getId());
                    if (items.isEmpty()) {
                        println(ANSI_YELLOW + "Your wishlist is empty." + ANSI_RESET);
                    } else {
                        items.forEach(i -> println(i.toString()));
                    }
                }
                case 2 -> {
                    long bookId = readLong("Book ID to add: ");
                    try {
                        library.addToWishlist(member.getId(), bookId);
                        println(ANSI_GREEN + "Added to wishlist." + ANSI_RESET);
                    } catch (Exception ex) {
                        println(ANSI_RED + "Failed: " + ex.getMessage() + ANSI_RESET);
                    }
                }
                case 3 -> {
                    long wishId = readLong("Wishlist item ID to remove: ");
                    if (library.removeFromWishlist(wishId)) {
                        println(ANSI_GREEN + "Removed." + ANSI_RESET);
                    } else {
                        println(ANSI_RED + "Failed to remove wishlist item." + ANSI_RESET);
                    }
                }
                case 0 -> {
                    return;
                }
                default -> println(ANSI_RED + "Invalid choice." + ANSI_RESET);
            }
        }
    }

    private void viewNotifications(Member member) {
        List<Reservation> reservations = library.listReservations(member.getId());
        if (reservations.isEmpty()) {
            println(ANSI_YELLOW + "No active reservations." + ANSI_RESET);
            return;
        }
        reservations.stream()
                .filter(Reservation::isNotified)
                .forEach(r -> println(ANSI_CYAN + "Notification: Your reserved book (ID=" + r.getBookId() + ") is now available." + ANSI_RESET));
    }

    private void reviewBook(Member member) {
        long bookId = readLong("Book ID to review: ");
        int rating = readInt("Rating (1-5): ");
        String comment = readString("Comments: ");
        try {
            library.reviewBook(bookId, member.getId(), rating, comment);
            println(ANSI_GREEN + "Review saved." + ANSI_RESET);
        } catch (Exception ex) {
            println(ANSI_RED + "Failed to save review: " + ex.getMessage() + ANSI_RESET);
        }
    }

    private void viewFine(Member member) {
        double fine = library.getMemberOutstandingFine(member.getId());
        println("Outstanding fine: ₹" + fine);
    }

    // --- Helpers ---

    private void listBooks(List<Book> books) {
        if (books.isEmpty()) {
            println(ANSI_YELLOW + "No books found." + ANSI_RESET);
            return;
        }
        books.forEach(b -> println(b.toString()));
    }

    private void listMembers(List<Member> members) {
        if (members.isEmpty()) {
            println(ANSI_YELLOW + "No members found." + ANSI_RESET);
            return;
        }
        members.forEach(m -> println(m.toString()));
    }

    private Genre parseGenre(String value) {
        if (value == null || value.isBlank()) {
            return Genre.OTHER;
        }
        try {
            return Genre.valueOf(value.trim().toUpperCase());
        } catch (Exception e) {
            return Genre.OTHER;
        }
    }

    private MemberType parseMemberType(String value) {
        if (value == null || value.isBlank()) {
            return MemberType.STUDENT;
        }
        try {
            return MemberType.valueOf(value.trim().toUpperCase());
        } catch (Exception e) {
            return MemberType.STUDENT;
        }
    }

    private int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return Integer.parseInt(scanner.nextLine().trim());
            } catch (NumberFormatException ex) {
                println(ANSI_RED + "Invalid input. Please enter a valid integer." + ANSI_RESET);
            }
        }
    }

    private long readLong(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return Long.parseLong(scanner.nextLine().trim());
            } catch (NumberFormatException ex) {
                println(ANSI_RED + "Invalid input. Please enter a valid number." + ANSI_RESET);
            }
        }
    }

    private String readString(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    private void println(String value) {
        System.out.println(value);
    }

    private static class UserSession {
        private final UserRole role;
        private final long memberId;

        public UserSession(UserRole role, long memberId) {
            this.role = role;
            this.memberId = memberId;
        }

        public UserRole getRole() {
            return role;
        }

        public long getMemberId() {
            return memberId;
        }
    }
}
