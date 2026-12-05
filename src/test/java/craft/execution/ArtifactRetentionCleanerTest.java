package craft.execution;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArtifactRetentionCleanerTest {
    @Test void removesOnlyExpiredCompletedExecutionDirectories(@TempDir Path root) throws Exception {
        Instant now = Instant.parse("2026-12-05T08:00:00Z");
        Path expired = runDirectory(root, now, "expired");
        Files.writeString(expired.resolve("execution-metadata.properties"),
                "endedAt=2026-10-01T00:00:00Z\n");
        Path recent = runDirectory(root, now, "recent");
        Files.writeString(recent.resolve("execution-metadata.properties"),
                "endedAt=2026-12-01T00:00:00Z\n");
        Path active = runDirectory(root, now, "active");
        Path unrelated = Files.createDirectory(root.resolve("archive-forever"));
        Path legacyReport = Files.writeString(root.resolve("craft-report.html"), "keep");

        ArtifactRetentionCleaner.removeExpiredCompletedRuns(root, 30, now);

        assertFalse(Files.exists(expired));
        assertTrue(Files.exists(recent.resolve("execution-metadata.properties")));
        assertTrue(Files.exists(active));
        assertTrue(Files.exists(unrelated));
        assertTrue(Files.exists(legacyReport));
    }

    @Test void disabledRetentionLeavesExpiredDirectoriesUntouched(@TempDir Path root) throws Exception {
        Path expired = runDirectory(root, Instant.now(), "expired");
        Files.writeString(expired.resolve("execution-metadata.properties"),
                "endedAt=2000-01-01T00:00:00Z\n");

        ArtifactRetentionCleaner.removeExpiredCompletedRuns(root, 0, Instant.now());

        assertTrue(Files.exists(expired));
    }

    private static Path runDirectory(Path root, Instant instant, String suffix) throws Exception {
        String id = "20261001T000000.000Z-" + UUID.randomUUID();
        Path directory = Files.createDirectory(root.resolve(id));
        Files.writeString(directory.resolve("artifact-" + suffix + ".txt"), suffix);
        return directory;
    }
}
