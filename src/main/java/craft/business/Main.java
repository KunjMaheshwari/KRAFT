package craft.business;

import craft.config.Settings;
import craft.pages.DemoApplicationPage;
import org.openqa.selenium.WebDriver;

import java.util.Map;

/** Business workflows. The demo-prefixed workflow is fixture-only; production CRAFT locators remain an integration point. */
public final class Main {
    private final DemoApplicationPage page;
    private final Settings settings;
    public Main(WebDriver driver, Settings settings) {
        this.page = new DemoApplicationPage(driver, settings.execution().objectSyncTimeout());
        this.settings = settings;
    }
    public void execute(String keyword, Map<String, String> data) {
        switch (keyword) {
            case "demoOpenApplication" -> page.open(value(data, "URL", ""));
            case "demoLogin" -> page.login(value(data, "Username", ""), value(data, "Password", ""));
            case "demoSubmitLogin" -> { /* demoLogin submits through the page form */ }
            case "demoVerifyLoginSuccess" -> require("Welcome", page.status(), keyword);
            case "demoVerifyLoginFailure" -> require(value(data, "ExpectedMessage", "Invalid credentials"), page.status(), keyword);
            case "demoNavigateAbout" -> page.navigate("about");
            case "demoVerifyVersion" -> require(value(data, "ExpectedVersion", "CRAFT Demo 1.0"), page.content(), keyword);
            case "demoCloseAbout" -> page.navigate("home");
            case "demoLogout" -> page.logout();
            case "demoVerifyHome" -> {
                if (page.title().isBlank()) throw new AssertionError("Demo application title is empty");
                require("Home", page.content(), keyword);
            }
            case "demoSubmitForm" -> page.navigate("form");
            case "demoVerifyForm" -> require(value(data, "ExpectedMessage", "Form ready"), page.content(), keyword);
            default -> throw new UnsupportedOperationException("Keyword '" + keyword + "' has no registered business component method. Test case data is not executed with a false pass.");
        }
    }
    private static String value(Map<String, String> data, String key, String fallback) {
        String v = data.get(key); return v == null || v.isBlank() ? fallback : v;
    }
    private static void require(String expected, String actual, String keyword) {
        if (expected == null || !actual.contains(expected))
            throw new AssertionError(keyword + " expected text '" + expected + "' but received '" + actual + "'");
    }
}
