package com.library.service;

import com.library.model.Book;
import com.library.model.Member;
import com.library.model.MemberType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Simple unit tests for {@link LibraryService}.
 */
class LibraryServiceTest {
    private LibraryService libraryService;

    @BeforeEach
    void setUp() {
        libraryService = new LibraryService();
    }

    @AfterEach
    void tearDown() {
        // cleanup persisted files if any created by the service
        File dataDir = new File("data");
        if (dataDir.exists() && dataDir.isDirectory()) {
            for (File file : dataDir.listFiles()) {
                file.delete();
            }
        }
    }

    @Test
    void registerMemberAndAuthenticate() {
        Member member = libraryService.registerMember("Test User", "test@example.com", "9999999999", MemberType.STUDENT, "1234");
        assertNotNull(member);
        assertTrue(member.getId() > 0);

        assertTrue(libraryService.authenticateMember(member.getId(), "1234").isPresent());
        assertTrue(libraryService.authenticateMember(member.getId(), "wrong").isEmpty());
    }

    @Test
    void addBookAndSearch() {
        Book book = libraryService.addBook("Test Book", "Author", "ISBN-123", 2020, null, "Pub", 100, 2);
        assertNotNull(book);
        assertTrue(book.getId() > 0);

        List<Book> results = libraryService.searchBooks("Test", null, null, null, null, null, null);
        assertFalse(results.isEmpty());
        assertEquals("Test Book", results.get(0).getTitle());
    }

    @Test
    void issueAndReturnBookGeneratesFine() {
        Member member = libraryService.registerMember("Fine User", "fine@example.com", "8888888888", MemberType.STUDENT, "5555");
        Book book = libraryService.addBook("Fine Book", "Author", "ISBN-FINE", 2019, null, "Pub", 200, 1);

        libraryService.issueBook(book.getId(), member.getId());
        double fine = libraryService.returnBook(book.getId(), member.getId());
        assertTrue(fine >= 0);
    }

    @Test
    void generateBackupJsonFile() throws Exception {
        Member member = libraryService.registerMember("Backup User", "backup@example.com", "1111111111", MemberType.STUDENT, "0000");
        libraryService.addBook("Backup Book", "Author", "ISBN-BACKUP", 2021, null, "Pub", 120, 1);

        BackupService backupService = new BackupService(libraryService);
        Path temp = Files.createTempFile("library-backup", ".json");
        backupService.exportToJson(temp);
        assertTrue(Files.size(temp) > 0);
        Files.deleteIfExists(temp);
    }
}
