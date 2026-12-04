package craft.driver;

import org.openqa.selenium.WebDriver;

/** Small lifecycle holder; business/page classes receive the same driver instance. */
public final class CraftDriver implements AutoCloseable {
    private final WebDriver driver;
    public CraftDriver(WebDriver driver) { this.driver = driver; }
    public WebDriver get() { return driver; }
    @Override public void close() { if (driver != null) driver.quit(); }
}
