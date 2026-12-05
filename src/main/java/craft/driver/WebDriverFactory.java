package craft.driver;

import craft.config.Settings;
import craft.execution.model.RunManagerEntry;
import org.openqa.selenium.MutableCapabilities;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.chrome.ChromeDriverService;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.edge.EdgeDriverService;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.firefox.GeckoDriverService;
import org.openqa.selenium.remote.RemoteWebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.MalformedURLException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Locale;
import java.util.Objects;

/** Creates isolated Selenium 4 sessions from global settings and optional Run Manager overrides. */
public final class WebDriverFactory {
    private static final Logger log=LoggerFactory.getLogger(WebDriverFactory.class);
    private final Settings settings;

    public WebDriverFactory(Settings settings) { this.settings = Objects.requireNonNull(settings); }

    public WebDriver create() { return create(null, settings.sourceFile().map(Path::getParent).orElse(Path.of(".")).resolve("Files")); }

    public WebDriver create(RunManagerEntry entry) { return create(entry,settings.sourceFile().map(Path::getParent).orElse(Path.of(".")).resolve("Files")); }

    public WebDriver create(RunManagerEntry entry,Path downloadDirectory) {
        String mode = entry == null ? settings.execution().defaultExecutionMode()
                : entry.executionMode().orElse(settings.execution().defaultExecutionMode());
        String browser = entry == null ? settings.browser().defaultBrowser()
                : entry.browser().orElse(settings.browser().defaultBrowser());
        String key = browser.trim().toLowerCase(Locale.ROOT);
        Path downloads = downloadDirectory.toAbsolutePath().normalize();
        try { Files.createDirectories(downloads); }
        catch (Exception e) { throw new IllegalStateException("Cannot create download directory '" + downloads + "'", e); }

        MutableCapabilities options;
        switch (key) {
            case "chrome" -> {
                ChromeOptions chrome = new ChromeOptions();
                chrome.addArguments("--disable-notifications", "--window-size=1440,1000");
                if (settings.browser().headless()) chrome.addArguments("--headless=new");
                if (settings.browser().incognitoMode()) chrome.addArguments("--incognito");
                chrome.setExperimentalOption("prefs", java.util.Map.of(
                        "download.default_directory", downloads.toString(),
                        "download.prompt_for_download", false,
                        "safebrowsing.enabled", true));
                options = chrome;
            }
            case "firefox" -> {
                FirefoxOptions firefox = new FirefoxOptions();
                if (settings.browser().headless()) firefox.addArguments("-headless");
                if (settings.browser().incognitoMode()) firefox.addArguments("-private");
                firefox.addPreference("browser.download.folderList",2);
                firefox.addPreference("browser.download.dir",downloads.toString());
                firefox.addPreference("browser.download.useDownloadDir",true);
                options = firefox;
            }
            case "edge" -> {
                EdgeOptions edge = new EdgeOptions();
                edge.addArguments("--disable-notifications", "--window-size=1440,1000");
                if (settings.browser().headless()) edge.addArguments("--headless=new");
                if (settings.browser().incognitoMode()) edge.addArguments("--inprivate");
                edge.setExperimentalOption("prefs",java.util.Map.of("download.default_directory",downloads.toString(),"download.prompt_for_download",false));
                options = edge;
            }
            default -> throw new IllegalArgumentException("Unsupported browser '" + browser + "'. Supported: Chrome, Firefox, Edge.");
        }

        if (entry != null) {
            entry.browserVersion().ifPresent(v -> options.setCapability("browserVersion", v));
            entry.platform().ifPresent(v -> options.setCapability("platformName", v));
        }

        WebDriver driver;
        boolean grid=mode.equalsIgnoreCase("GRID") || (entry==null||entry.executionMode().isEmpty())&&settings.remoteGrid().gridExecution();
        if (grid) {
            String remote = settings.remoteGrid().remoteUrl().orElseThrow(
                    () -> new IllegalArgumentException("RemoteUrl is required for Grid execution"));
            try { driver = new RemoteWebDriver(new URL(remote), options); }
            catch (MalformedURLException e) { throw new IllegalArgumentException("Invalid RemoteUrl: " + remote, e); }
        } else if (mode.equalsIgnoreCase("LOCAL")) {
            switch (key) {
                case "chrome" -> { var path=driverPath("ChromeDriverPath");
                    var service=path==null?new ChromeDriverService.Builder().build():new ChromeDriverService.Builder().usingDriverExecutable(path.toFile()).build();
                    driver = new ChromeDriver(service,(ChromeOptions) options); }
                case "firefox" -> { var path=driverPath("GeckoDriverPath");
                    var service=path==null?new GeckoDriverService.Builder().build():new GeckoDriverService.Builder().usingDriverExecutable(path.toFile()).build();
                    driver = new FirefoxDriver(service,(FirefoxOptions) options); }
                case "edge" -> { var path=driverPath("edgeDriverPath");
                    var service=path==null?new EdgeDriverService.Builder().build():new EdgeDriverService.Builder().usingDriverExecutable(path.toFile()).build();
                    driver = new EdgeDriver(service,(EdgeOptions) options); }
                default -> throw new IllegalStateException("Unsupported browser: " + browser);
            }
        } else {
            throw new IllegalArgumentException("Unsupported execution mode '" + mode + "'. Expected LOCAL or GRID.");
        }
        driver.manage().timeouts().implicitlyWait(Duration.ZERO);
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(settings.execution().pageLoadTimeout()));
        driver.manage().timeouts().scriptTimeout(Duration.ofSeconds(settings.execution().pageLoadTimeout()));
        return driver;
    }

    private Path driverPath(String key) {
        var configured=settings.getOptionalString(key);if(configured.isEmpty())return null;
        Path path=Path.of(configured.get());if(!path.isAbsolute())path=settings.sourceFile().map(Path::getParent).orElse(Path.of(".")).resolve(path);
        path=path.toAbsolutePath().normalize();
        if(Files.isRegularFile(path))return path;
        log.warn("Configured {} '{}' is missing; delegating driver discovery to Selenium Manager",key,path);
        return null;
    }
}
