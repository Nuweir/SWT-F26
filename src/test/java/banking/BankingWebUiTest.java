package banking;

import org.junit.jupiter.api.*;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Simple Selenium UI test suite using the real BankingWebServer Java backend
 * (Account, AccountService, ClientController, TransactionProcessor).
 */
class BankingWebUiTest {

    private static BankingWebServer server;
    private static String baseUrl;
    private static final Path SCREENSHOT_DIR = Path.of("reports/screenshots").toAbsolutePath();

    private WebDriver driver;
    private WebDriverWait wait;

    @BeforeAll
    static void startServer() throws IOException {
        Files.createDirectories(SCREENSHOT_DIR);
        server = new BankingWebServer(0);
        server.start();
        baseUrl = server.getBaseUrl();
    }

    @AfterAll
    static void stopServer() {
        server.stop();
    }

    @BeforeEach
    void openBrowser() {
        server.resetData();
        driver = startBrowser();
        driver.manage().window().setSize(new Dimension(1366, 900));
        wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        driver.get(baseUrl + "/login.html");
        ((JavascriptExecutor) driver).executeScript("localStorage.clear();");
    }

    @AfterEach
    void closeBrowser() {
        if (driver != null) driver.quit();
    }

    // Uses Firefox if installed (Linux), otherwise Chrome.
    private WebDriver startBrowser() {
        String browser = System.getProperty("browser", "").toLowerCase();
        boolean headless = Boolean.parseBoolean(System.getProperty("headless", "true"));

        if (browser.equals("firefox") || (browser.isEmpty() && Files.isExecutable(Path.of("/usr/bin/firefox")))) {
            FirefoxOptions opts = new FirefoxOptions();
            if (headless) opts.addArguments("-headless");
            return new FirefoxDriver(opts);
        }
        ChromeOptions opts = new ChromeOptions();
        if (headless) opts.addArguments("--headless=new");
        return new ChromeDriver(opts);
    }

    private String textOf(String id) {
        return driver.findElement(By.id(id)).getText();
    }

    private void waitForText(String id, String expected) {
        wait.until(ExpectedConditions.textToBe(By.id(id), expected));
    }

    private boolean isEnabled(String id) {
        return driver.findElement(By.id(id)).isEnabled();
    }

    private void login(String id, String password, String role) {
        driver.get(baseUrl + "/login.html");
        driver.findElement(By.id("client-id")).sendKeys(id);
        driver.findElement(By.id("password")).sendKeys(password);
        if ("Client".equals(role)) driver.findElement(By.id("role-client")).click();
        if ("Administrator".equals(role)) driver.findElement(By.id("role-admin")).click();
        driver.findElement(By.id("login-btn")).click();
    }

    private void screenshot(String fileName) {
        try {
            byte[] png = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
            Files.write(SCREENSHOT_DIR.resolve(fileName), png);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    // --- Login Tests ---

    @Test
    @DisplayName("UI-LOGIN-01: Blank fields show required error messages")
    void loginBlankFields() {
        driver.findElement(By.id("login-btn")).click();
        waitForText("client-id-error", "Client ID cannot be blank.");
        assertEquals("Password cannot be blank.", textOf("password-error"));
        assertEquals("Please select a user role.", textOf("role-error"));
        screenshot("01_login_validation_errors.png");
    }

    @Test
    @DisplayName("UI-LOGIN-02: Bad Client ID format is rejected")
    void loginBadClientId() {
        login("123456789", "pass123", "Client");
        waitForText("client-id-error", "Invalid format. Expected format: ACC-XXXX.");
    }

    @Test
    @DisplayName("UI-LOGIN-03: Password length and special-char rules work")
    void loginPasswordRules() {
        login("ACC-1001", "ab1", "Client");
        waitForText("password-error", "Password must be at least 4 characters long.");

        login("ACC-1001", "abcdef123", "Client");
        waitForText("password-error", "Password cannot exceed 8 characters.");

        login("ACC-1001", "pass@1", "Client");
        waitForText("password-error", "Password must contain alphanumeric characters only.");
    }

    @Test
    @DisplayName("UI-LOGIN-04: Valid roles route to the right pages")
    void loginRouting() {
        login("ACC-1001", "pass1234", "Client");
        wait.until(ExpectedConditions.urlContains("dashboard.html"));
        waitForText("account-number", "ACC-1001");

        driver.findElement(By.id("logout-btn")).click();
        login("ACC-9999", "admin123", "Administrator");
        wait.until(ExpectedConditions.urlContains("admin.html"));
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("tr[data-account-row='ACC-1001']")));
    }

    // --- Dashboard Tests ---

    @Test
    @DisplayName("UI-DASH-01: Verified deposit, withdraw, green badge, and statement modal")
    void dashboardVerifiedFlow() {
        login("ACC-1001", "pass1234", "Client");
        wait.until(ExpectedConditions.urlContains("dashboard.html"));
        waitForText("account-number", "ACC-1001");

        WebElement badge = driver.findElement(By.id("account-status"));
        assertEquals("Verified", badge.getText());
        assertTrue(badge.getCssValue("color").contains("21, 128, 61")); // green
        assertTrue(isEnabled("deposit-btn") && isEnabled("withdraw-btn") && isEnabled("transfer-btn"));
        screenshot("02_dashboard_verified.png");

        driver.findElement(By.id("tx-amount")).sendKeys("250");
        driver.findElement(By.id("deposit-btn")).click();
        waitForText("account-balance", "$1,250.00");

        driver.findElement(By.id("tx-amount")).sendKeys("100");
        driver.findElement(By.id("withdraw-btn")).click();
        waitForText("account-balance", "$1,150.00");

        driver.findElement(By.id("view-statement-btn")).click();
        wait.until(ExpectedConditions.textToBePresentInElementLocated(By.id("statement-body"), "Withdrawal"));
        screenshot("06_dashboard_statement_modal.png");
    }

    @Test
    @DisplayName("UI-DASH-02: Negative, zero, and text amounts show inline errors")
    void dashboardBadAmounts() {
        login("ACC-1001", "pass1234", "Client");
        wait.until(ExpectedConditions.urlContains("dashboard.html"));
        waitForText("account-number", "ACC-1001");

        driver.findElement(By.id("tx-amount")).sendKeys("-50");
        driver.findElement(By.id("deposit-btn")).click();
        wait.until(ExpectedConditions.textToBePresentInElementLocated(By.id("tx-amount-error"), "greater than zero"));
        screenshot("05_dashboard_validation_error.png");

        driver.findElement(By.id("tx-amount")).clear();
        driver.findElement(By.id("tx-amount")).sendKeys("0");
        driver.findElement(By.id("deposit-btn")).click();
        assertTrue(textOf("tx-amount-error").contains("greater than zero"));

        driver.findElement(By.id("tx-amount")).clear();
        driver.findElement(By.id("tx-amount")).sendKeys("abc");
        driver.findElement(By.id("deposit-btn")).click();
        assertTrue(textOf("tx-amount-error").contains("numeric values only"));
    }

    @Test
    @DisplayName("UI-DASH-03: Transfer limit ($1,000) and Credit Score check (> $500, score < 600)")
    void dashboardTransferAndCreditScore() {
        login("ACC-1002", "pass1234", "Client"); // balance $2,500, creditScore 550
        wait.until(ExpectedConditions.urlContains("dashboard.html"));
        waitForText("account-number", "ACC-1002");

        driver.findElement(By.id("tx-amount")).sendKeys("1200");
        driver.findElement(By.id("target-account")).sendKeys("ACC-1001");
        driver.findElement(By.id("transfer-btn")).click();
        waitForText("toast-box", "Transfer failed: Check status, balance, or transfer limit ($1,000.00)");

        driver.findElement(By.id("tx-amount")).clear();
        driver.findElement(By.id("tx-amount")).sendKeys("600");
        driver.findElement(By.id("target-account")).clear();
        driver.findElement(By.id("target-account")).sendKeys("ACC-1001");
        driver.findElement(By.id("transfer-btn")).click();
        waitForText("toast-box", "Transaction denied: Credit score below 600 threshold for high-value requests.");

        driver.findElement(By.id("tx-amount")).clear();
        driver.findElement(By.id("tx-amount")).sendKeys("200");
        driver.findElement(By.id("target-account")).clear();
        driver.findElement(By.id("target-account")).sendKeys("ACC-1001");
        driver.findElement(By.id("transfer-btn")).click();
        waitForText("account-balance", "$2,300.00");
    }

    @Test
    @DisplayName("UI-DASH-04: Suspended disables Withdraw/Transfer; Closed disables all buttons")
    void dashboardDisabledStates() {
        login("ACC-1003", "pass1234", "Client"); // Suspended
        wait.until(ExpectedConditions.urlContains("dashboard.html"));
        waitForText("account-status", "Suspended");
        assertFalse(isEnabled("withdraw-btn"));
        assertFalse(isEnabled("transfer-btn"));
        Boolean withdrawBlocked = (Boolean) ((JavascriptExecutor) driver).executeAsyncScript(
                "const done = arguments[0]; BankingApp.withdraw('ACC-1003', '50').then(r => done(r.ok));");
        assertFalse(withdrawBlocked);
        screenshot("03_dashboard_suspended.png");

        login("ACC-1005", "pass1234", "Client"); // Closed
        wait.until(ExpectedConditions.urlContains("dashboard.html"));
        waitForText("account-status", "Closed");
        assertFalse(isEnabled("deposit-btn") || isEnabled("withdraw-btn") || isEnabled("transfer-btn"));
        screenshot("04_dashboard_closed.png");
    }

    // --- Admin Tests ---

    @Test
    @DisplayName("UI-ADMIN-01: Illegal transitions disabled; legal transitions logged")
    void adminTransitionsAndLog() {
        login("ACC-9999", "admin123", "Administrator");
        wait.until(ExpectedConditions.urlContains("admin.html"));
        WebElement closedRow = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("tr[data-account-row='ACC-1005']")));

        for (WebElement btn : closedRow.findElements(By.tagName("button"))) {
            assertFalse(btn.isEnabled());
        }

        WebElement row = driver.findElement(By.cssSelector("tr[data-account-row='ACC-1004']"));
        assertTrue(row.findElement(By.cssSelector("button[data-trigger='AdminVerify']")).isEnabled());
        assertTrue(row.findElement(By.cssSelector("button[data-trigger='AdminReject']")).isEnabled());
        assertFalse(row.findElement(By.cssSelector("button[data-trigger='Violation']")).isEnabled());
        assertFalse(row.findElement(By.cssSelector("button[data-trigger='Appeal']")).isEnabled());
        screenshot("07_admin_console.png");

        Boolean illegalOk = (Boolean) ((JavascriptExecutor) driver).executeAsyncScript(
                "const done = arguments[0]; BankingApp.transition('ACC-1005', 'Appeal', 'ACC-9999').then(r => done(r.ok));");
        assertFalse(illegalOk);

        row.findElement(By.cssSelector("button[data-trigger='AdminVerify']")).click();
        wait.until(ExpectedConditions.textToBe(
                By.cssSelector("tr[data-account-row='ACC-1004'] .status-badge"), "Verified"));
        assertTrue(textOf("audit-log-list").contains("Unverified -> Verified"));
    }

    @Test
    @DisplayName("UI-ADMIN-02: Suspending in Admin tab updates open Client tab live")
    void adminSuspendLiveSync() {
        login("ACC-1001", "pass1234", "Client");
        wait.until(ExpectedConditions.urlContains("dashboard.html"));
        waitForText("account-status", "Verified");
        String clientTab = driver.getWindowHandle();

        driver.switchTo().newWindow(WindowType.TAB);
        driver.get(baseUrl + "/admin.html");
        WebElement row = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("tr[data-account-row='ACC-1001']")));
        row.findElement(By.cssSelector("button[data-trigger='Violation']")).click();
        wait.until(ExpectedConditions.textToBe(
                By.cssSelector("tr[data-account-row='ACC-1001'] .status-badge"), "Suspended"));
        screenshot("08_admin_after_suspend.png");

        driver.switchTo().window(clientTab);
        waitForText("account-status", "Suspended");
        assertFalse(isEnabled("withdraw-btn"));
        assertFalse(isEnabled("transfer-btn"));
    }
}
