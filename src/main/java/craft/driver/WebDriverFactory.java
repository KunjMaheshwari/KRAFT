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
import org.openqa.selenium.remote.HttpCommandExecutor;
import org.openqa.selenium.remote.http.ClientConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.MalformedURLException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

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
        boolean grid=isGridExecution(entry);
        switch (key) {
            case "chrome" -> {
                ChromeOptions chrome = new ChromeOptions();
                chrome.addArguments("--disable-notifications", "--window-size=1440,1000");
                if (settings.browser().headless()) chrome.addArguments("--headless=new");
                if (settings.browser().incognitoMode()) chrome.addArguments("--incognito");
                java.util.Map<String,Object> chromePrefs=new java.util.HashMap<>();
                if(!grid)chromePrefs.put("download.default_directory",downloads.toString());
                chromePrefs.put("download.prompt_for_download",false);chromePrefs.put("safebrowsing.enabled",true);
                chrome.setExperimentalOption("prefs",chromePrefs);
                options = chrome;
            }
            case "firefox" -> {
                FirefoxOptions firefox = new FirefoxOptions();
                if (settings.browser().headless()) firefox.addArguments("-headless");
                if (settings.browser().incognitoMode()) firefox.addArguments("-private");
                if(!grid){firefox.addPreference("browser.download.folderList",2);firefox.addPreference("browser.download.dir",downloads.toString());firefox.addPreference("browser.download.useDownloadDir",true);}
                options = firefox;
            }
            case "edge" -> {
                EdgeOptions edge = new EdgeOptions();
                edge.addArguments("--disable-notifications", "--window-size=1440,1000");
                if (settings.browser().headless()) edge.addArguments("--headless=new");
                if (settings.browser().incognitoMode()) edge.addArguments("--inprivate");
                java.util.Map<String,Object> edgePrefs=new java.util.HashMap<>();
                if(!grid)edgePrefs.put("download.default_directory",downloads.toString());
                edgePrefs.put("download.prompt_for_download",false);edge.setExperimentalOption("prefs",edgePrefs);
                options = edge;
            }
            default -> throw new IllegalArgumentException("Unsupported browser '" + browser + "'. Supported: Chrome, Firefox, Edge.");
        }

        if (entry != null) {
            entry.browserVersion().ifPresent(v -> options.setCapability("browserVersion", v));
        }

        WebDriver driver;
        if (grid) {
            String platform=entry==null?settings.remoteGrid().defaultPlatform():entry.platform().orElse(settings.remoteGrid().defaultPlatform());
            options.setCapability("platformName", platform);
            options.setCapability("se:downloadsEnabled", true);
            String remote = settings.remoteGrid().remoteUrl().orElseThrow(
                    () -> new IllegalArgumentException("RemoteUrl is required for Grid execution"));
            try {
                URL remoteUrl=new URL(remote);
                if(remoteUrl.getUserInfo()!=null||remoteUrl.getQuery()!=null)
                    throw new IllegalArgumentException("RemoteUrl must not contain inline credentials or query tokens");
                int connectSeconds=settings.getInt("GridConnectTimeout",30), readSeconds=settings.getInt("GridReadTimeout",120);
                ClientConfig clientConfig=ClientConfig.defaultConfig().baseUrl(remoteUrl)
                        .connectionTimeout(Duration.ofSeconds(connectSeconds)).readTimeout(Duration.ofSeconds(readSeconds));
                // The builder auto-augments remote sessions with CDP. Use the W3C command executor directly;
                // it avoids attempting a node-internal CDP websocket from the client host.
                driver = new RemoteWebDriver(new HttpCommandExecutor(clientConfig),options);
            }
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
        try {
            driver.manage().timeouts().implicitlyWait(Duration.ZERO);
            driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(settings.execution().pageLoadTimeout()));
            driver.manage().timeouts().scriptTimeout(Duration.ofSeconds(settings.execution().pageLoadTimeout()));
            return driver;
        } catch (RuntimeException setupFailure) {
            try { driver.quit(); } catch (RuntimeException closeFailure) { setupFailure.addSuppressed(closeFailure); }
            throw new IllegalStateException("Failed to configure browser timeouts; started session was closed", setupFailure);
        }
    }

    public boolean isGridExecution(RunManagerEntry entry) {
        String mode=entry==null?settings.execution().defaultExecutionMode():entry.executionMode().orElse(settings.execution().defaultExecutionMode());
        return mode.equalsIgnoreCase("GRID") || (entry==null||entry.executionMode().isEmpty())&&settings.remoteGrid().gridExecution();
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
