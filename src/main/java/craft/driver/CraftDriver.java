package craft.driver;

import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.Objects;

/** Managed per-test WebDriver session and common explicit-wait/screenshot access. */
public final class CraftDriver implements AutoCloseable {
    private final WebDriver driver;
    private final WebDriverWait wait;
    private boolean closed;
    public CraftDriver(WebDriver driver, int timeoutSeconds) {
        this.driver = Objects.requireNonNull(driver, "driver");
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds));
    }
    public WebDriver get() { if (closed) throw new IllegalStateException("CraftDriver is already closed"); return driver; }
    public WebDriverWait waitFor() { return wait; }
    public byte[] screenshot() {
        if (!(driver instanceof TakesScreenshot camera)) throw new IllegalStateException("This WebDriver does not support screenshots");
        return camera.getScreenshotAs(OutputType.BYTES);
    }
    @Override public void close() { if (!closed) { closed = true; driver.quit(); } }
}
