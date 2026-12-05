package craft.execution;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Properties;
import java.util.regex.Pattern;

/** Removes only expired, completed KRAFT execution directories under the configured report root. */
final class ArtifactRetentionCleaner {
    private static final Logger log = LoggerFactory.getLogger(ArtifactRetentionCleaner.class);
    private static final Pattern EXECUTION_DIRECTORY = Pattern.compile(
            "\\d{8}T\\d{6}\\.\\d{3}Z-[0-9a-fA-F-]{36}");

    private ArtifactRetentionCleaner() {}

    static void removeExpiredCompletedRuns(Path reportRoot, int retentionDays, Instant now) {
        if (retentionDays <= 0 || !Files.isDirectory(reportRoot, LinkOption.NOFOLLOW_LINKS)) return;
        Instant cutoff = now.minus(retentionDays, ChronoUnit.DAYS);
        try (var children = Files.list(reportRoot)) {
            children.filter(path -> Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS))
                    .filter(path -> EXECUTION_DIRECTORY.matcher(path.getFileName().toString()).matches())
                    .filter(path -> completedBefore(path, cutoff))
                    .forEach(ArtifactRetentionCleaner::deleteTree);
        } catch (IOException e) {
            log.warn("Unable to inspect expired execution artifacts under '{}': {}", reportRoot, e.getMessage());
        }
    }

    private static boolean completedBefore(Path directory, Instant cutoff) {
        Path metadata = directory.resolve("execution-metadata.properties");
        if (!Files.isRegularFile(metadata, LinkOption.NOFOLLOW_LINKS)) return false;
        Properties values = new Properties();
        try (InputStream input = Files.newInputStream(metadata)) {
            values.load(input);
            return Instant.parse(values.getProperty("endedAt")).isBefore(cutoff);
        } catch (IOException | RuntimeException e) {
            // Incomplete or malformed metadata is retained for investigation.
            return false;
        }
    }

    private static void deleteTree(Path directory) {
        try {
            Files.walkFileTree(directory, new SimpleFileVisitor<>() {
                @Override public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    Files.deleteIfExists(file);
                    return FileVisitResult.CONTINUE;
                }

                @Override public FileVisitResult postVisitDirectory(Path dir, IOException error) throws IOException {
                    if (error != null) throw error;
                    Files.deleteIfExists(dir);
                    return FileVisitResult.CONTINUE;
                }
            });
            log.info("Removed expired completed execution artifacts from '{}'", directory);
        } catch (IOException e) {
            log.warn("Unable to remove expired execution artifacts under '{}': {}", directory, e.getMessage());
        }
    }
}
