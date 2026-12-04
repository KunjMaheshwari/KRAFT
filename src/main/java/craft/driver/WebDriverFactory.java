package craft.driver;

import craft.config.Settings;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.*;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import java.time.Duration;

public final class WebDriverFactory {
    private final Settings settings;
    public WebDriverFactory(Settings settings) { this.settings = settings; }

    public WebDriver create() {
        String browser = settings.get("DefaultBrowser", "Chrome").toLowerCase();
        boolean headless = settings.getBoolean("Headless", false);
        WebDriver driver;
        switch (browser) {
            case "chrome" -> {
                ChromeOptions options = new ChromeOptions();
                if (headless) options.addArguments("--headless=new");
                options.addArguments("--disable-notifications", "--start-maximized");
                driver = new ChromeDriver(options);
            }
            case "firefox" -> driver = new FirefoxDriver();
            case "edge" -> driver = new EdgeDriver();
            default -> throw new IllegalArgumentException("Unsupported browser: " + browser);
        }
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(settings.getInt("ObjectSyncTimeout", 10)));
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(settings.getInt("PageLoadTimeout", 60)));
        return driver;
    }
}
