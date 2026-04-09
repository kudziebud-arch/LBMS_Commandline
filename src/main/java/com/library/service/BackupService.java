package com.library.service;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.library.model.*;

import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Simple JSON backup and restore facility.
 */
public class BackupService {
    private final LibraryService libraryService;
    private final Gson gson;

    public BackupService(LibraryService libraryService) {
        this.libraryService = libraryService;
        this.gson = new GsonBuilder().setPrettyPrinting().create();
    }

    public void exportToJson(Path destination) {
        Map<String, Object> export = new HashMap<>();
        export.put("books", libraryService.listAllBooks());
        export.put("members", libraryService.listMembers());
        export.put("transactions", libraryService.listAllTransactions());
        export.put("reservations", libraryService.listAllReservations());
        export.put("wishlists", libraryService.listAllWishlistItems());
        export.put("reviews", libraryService.listAllReviews());

        try (FileWriter writer = new FileWriter(destination.toFile())) {
            gson.toJson(export, writer);
        } catch (IOException e) {
            throw new RuntimeException("Failed to export backup", e);
        }
    }

    public void importFromJson(Path source) {
        try (FileReader reader = new FileReader(source.toFile())) {
            Map<?, ?> data = gson.fromJson(reader, Map.class);
            // This is a simplified import that just prints counts. In a full restore we'd create objects and save them.
            System.out.println("Backup file contains: " + data.keySet());
        } catch (IOException e) {
            throw new RuntimeException("Failed to import backup", e);
        }
    }
}
