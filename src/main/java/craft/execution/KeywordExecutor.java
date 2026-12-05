package craft.execution;

import craft.business.Main;
import craft.config.Settings;
import org.openqa.selenium.WebDriver;

import java.util.Map;
import java.util.Objects;

/** Controlled keyword registry backed by the Business Component layer. */
public final class KeywordExecutor {
    private final Main business;
    public KeywordExecutor(WebDriver driver, Settings settings) {
        this.business = new Main(Objects.requireNonNull(driver), Objects.requireNonNull(settings));
    }
    public void execute(String keyword, Map<String, String> testData) {
        if (keyword == null || keyword.isBlank()) return;
        try { business.execute(keyword.trim(), Map.copyOf(testData)); }
        catch (RuntimeException | AssertionError e) {
            String tc=testData.getOrDefault("TC_ID","unknown");
            throw new KeywordExecutionException("Keyword '"+keyword.trim()+"' failed for TC_ID='"+tc+"'",e);
        }
    }
}
