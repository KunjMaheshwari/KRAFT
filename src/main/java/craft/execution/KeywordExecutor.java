package craft.execution;

import craft.config.Settings;
import org.openqa.selenium.WebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.Map;

/** Keyword dispatcher. Add real application-specific implementations as evidence becomes available. */
public final class KeywordExecutor {
    private static final Logger log = LoggerFactory.getLogger(KeywordExecutor.class);
    private final WebDriver driver;
    private final Settings settings;
    public KeywordExecutor(WebDriver driver, Settings settings) { this.driver = driver; this.settings = settings; }

    public void execute(String keyword, Map<String,String> testData) {
        if (keyword == null || keyword.isBlank()) return;
        log.info("Executing keyword: {}", keyword);
        switch (keyword.trim()) {
            case "invokeApplicationRegen" -> {
                String url = value(testData, "URL", settings.get("ApplicationUrl", ""));
                if (url.isBlank() || url.contains("example.invalid"))
                    throw new IllegalStateException("Set ApplicationUrl in General_Data / Global Settings before running.");
                driver.get(url);
            }
            case "verifyHomePageInfo" -> {
                if (driver.getTitle() == null || driver.getTitle().isBlank())
                    throw new AssertionError("Browser title is empty after navigation");
            }
            default -> throw new UnsupportedOperationException(
                "Keyword '" + keyword + "' is present in the reference workbook but its original implementation/locator is not visible yet. Implement it in craft.business / craft.pages; no fake pass is reported.");
        }
    }
    private String value(Map<String,String> row, String key, String fallback) {
        String v = row.get(key); return v == null || v.isBlank() ? fallback : v;
    }
}
