package craft;

import craft.config.Settings;
import craft.execution.RunManagerExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

/**
 * Main entry point corresponding to the original CRAFT {@code Allocator}.
 *
 * <p>In Phase 2, {@code Allocator} initializes and validates {@link Settings}, reads
 * {@code Run Manager.xlsx}, and resolves {@code General_Data} and {@code Business_Flow}
 * sequences through {@link RunManagerExecutor} without launching browser sessions.
 */
public final class Allocator {
    private static final Logger log = LoggerFactory.getLogger(Allocator.class);

    private Allocator() {}

    public static void main(String[] args) {
        Path root = Path.of(System.getProperty("craft.home", ".")).toAbsolutePath().normalize();
        try {
            log.info("Initializing CRAFT framework from root '{}'", root);
            Settings settings = Settings.loadAndValidateFromRoot(root);
            RunManagerExecutor executor = new RunManagerExecutor(root, settings);
            executor.execute();
        } catch (Exception e) {
            log.error("CRAFT initialization/orchestration failed: {}", e.getMessage(), e);
            System.exit(1);
        }
    }
}
