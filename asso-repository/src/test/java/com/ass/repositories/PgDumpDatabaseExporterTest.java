package com.ass.repositories;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;

// Making and restoring a real backup is tested on the whole stack (e2e/backup_e2e.py in the stack repository).
class PgDumpDatabaseExporterTest {

    private static final Path FILE = Path.of("backup.dump");

    @Test
    void theJdbcAddressBecomesOneThatPgDumpUnderstands() {
        assertThat(PgDumpDatabaseExporter.command("jdbc:postgresql://db:5432/arcade", "arcade", FILE))
                .containsExactly(
                        "pg_dump",
                        "--format=custom",
                        "--no-password",
                        "--username=arcade",
                        "--file=backup.dump",
                        "--dbname=postgresql://db:5432/arcade");
    }

    @Test
    void optionsOfTheJdbcDriverAreLeftOut() {
        assertThat(PgDumpDatabaseExporter.command("jdbc:postgresql://db/arcade?loggerLevel=OFF", "arcade", FILE))
                .contains("--dbname=postgresql://db/arcade");
    }
}
