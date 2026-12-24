package com.ass.repositories;

import com.ass.exceptions.DatabaseExportException;
import com.ass.genericrepositories.DatabaseExporter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

/**
 * Runs pg_dump, PostgreSQL's own backup tool, which the Docker image installs. It reads from one snapshot and blocks
 * nobody, so a backup made during an event is consistent. Its version must not be older than the database's.
 */
@Repository
public class PgDumpDatabaseExporter implements DatabaseExporter {

    @Value("${spring.datasource.url}")
    private String url;

    @Value("${spring.datasource.username}")
    private String username;

    @Value("${spring.datasource.password}")
    private String password;

    @Override
    public Path export() {
        Path file = null;
        try {
            file = Files.createTempFile("backup-", ".dump");
            run(command(url, username, file));
            return file;
        } catch (IOException exception) {
            delete(file);
            throw new DatabaseExportException("pg_dump could not be run", exception);
        } catch (DatabaseExportException exception) {
            delete(file);
            throw exception;
        }
    }

    static List<String> command(String jdbcUrl, String username, Path file) {
        // pg_dump takes the same address without "jdbc:" and without the driver's own options.
        String address = jdbcUrl.replaceFirst("^jdbc:", "").replaceFirst("\\?.*$", "");
        return List.of(
                "pg_dump",
                "--format=custom",
                "--no-password",
                "--username=" + username,
                "--file=" + file,
                "--dbname=" + address);
    }

    private void run(List<String> command) throws IOException {
        ProcessBuilder processBuilder = new ProcessBuilder(command).redirectErrorStream(true);
        // Not an argument: those are visible to every process on the machine.
        processBuilder.environment().put("PGPASSWORD", password);
        Process process = processBuilder.start();
        try {
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            int exitCode = process.waitFor();
            if (exitCode != 0) {
                throw new DatabaseExportException("pg_dump stopped with exit code " + exitCode + ": " + output);
            }
        } catch (InterruptedException exception) {
            process.destroy();
            Thread.currentThread().interrupt();
            throw new DatabaseExportException("Interrupted while pg_dump was running", exception);
        }
    }

    private static void delete(Path file) {
        try {
            if (file != null) {
                Files.deleteIfExists(file);
            }
        } catch (IOException ignored) {
            // Only a leftover temporary file: the failure that led here matters more.
        }
    }
}
