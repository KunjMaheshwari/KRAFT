package craft;

import craft.config.Settings;
import craft.data.WorkbookRepository;
import craft.driver.WebDriverFactory;
import craft.execution.RunManagerExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

/** Main entry point corresponding to the original CRAFT Allocator. */
public final class Allocator {
    private static final Logger log = LoggerFactory.getLogger(Allocator.class);
    private Allocator() {}

    public static void main(String[] args) {
        Path root = Path.of(System.getProperty("craft.home", ".")).toAbsolutePath().normalize();
        try {
            Settings settings = Settings.load(root.resolve("Global Settings.properties"));
            WorkbookRepository workbooks = new WorkbookRepository(root);
            new RunManagerExecutor(root, settings, workbooks, new WebDriverFactory(settings)).execute();
        } catch (Exception e) {
            log.error("CRAFT execution could not start: {}", e.getMessage(), e);
            System.exit(1);
        }
    }
}
