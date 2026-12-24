package com.ass.controllers;

import com.ass.genericrepositories.DatabaseExporter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Backup (admin)")
public class AdminBackupController {

    @Autowired
    private DatabaseExporter databaseExporter;

    @GetMapping("/api/admin/backup")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Download the whole database, images included, as one PostgreSQL backup file")
    public ResponseEntity<InputStreamResource> download() throws IOException {
        Path file = databaseExporter.export();
        long size = Files.size(file);
        // The temporary file disappears as soon as it is sent, or as the browser gives up.
        InputStreamResource content =
                new InputStreamResource(Files.newInputStream(file, StandardOpenOption.DELETE_ON_CLOSE));
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .contentLength(size)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename("arcade-backup.dump")
                                .build()
                                .toString())
                .body(content);
    }
}
