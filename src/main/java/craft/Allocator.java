package craft;

import craft.config.Settings;
import craft.execution.RunManagerExecutor;
import craft.execution.FrameworkExecutionEngine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

/**
 * Main entry point corresponding to the original CRAFT {@code Allocator}.
 *
 * <p>Loads settings, selects Excel scenarios, resolves their data and keywords, then executes
 * each selected test through the Selenium and business-component layers.
 */
public final class Allocator {
    private static final Logger log = LoggerFactory.getLogger(Allocator.class);

    private Allocator() {}

    public static void main(String[] args) {
        Path root = Path.of(System.getProperty("craft.home", ".")).toAbsolutePath().normalize();
        try {
            log.info("Initializing CRAFT framework from root '{}'", root);
            run(root);
        } catch (Exception e) {
            log.error("CRAFT initialization/orchestration failed: {}", e.getMessage(), e);
            System.exit(1);
        }
    }

    /** Programmatic Allocator entry point, also used by isolated end-to-end validation. */
    public static FrameworkExecutionEngine.Summary run(Path root) {
        Path normalized = root.toAbsolutePath().normalize();
        Settings settings = Settings.loadAndValidateFromRoot(normalized);
        RunManagerExecutor executor = new RunManagerExecutor(normalized, settings);
        var tests = executor.resolveSelectedTestCases();
        return new FrameworkExecutionEngine(normalized, settings).execute(tests);
    }
}
