package craft.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/** Page helper for the deterministic local fixture only. Real application locators belong in their own page helpers. */
public final class DemoApplicationPage {
    private final WebDriver driver;
    private final WebDriverWait wait;

    public DemoApplicationPage(WebDriver driver, int timeoutSeconds) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds));
    }
    public void open(String url) { driver.get(url); }
    public void login(String username, String password) {
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("username"))).sendKeys(username);
        driver.findElement(By.id("password")).sendKeys(password);
        driver.findElement(By.id("login")).click();
    }
    public String status() { return wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("status"))).getText(); }
    public String title() { return driver.getTitle(); }
    public void navigate(String page) {
        WebElement link = wait.until(ExpectedConditions.elementToBeClickable(By.id("nav-" + page)));
        link.click();
    }
    public String content() { return wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("content"))).getText(); }
    public void logout() { wait.until(ExpectedConditions.elementToBeClickable(By.id("logout"))).click(); }
}
