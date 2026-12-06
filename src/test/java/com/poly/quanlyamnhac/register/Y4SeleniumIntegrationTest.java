package com.poly.quanlyamnhac.register;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.openqa.selenium.support.ui.ExpectedConditions.alertIsPresent;
import static org.openqa.selenium.support.ui.ExpectedConditions.elementToBeClickable;
import static org.openqa.selenium.support.ui.ExpectedConditions.visibilityOfElementLocated;

import com.poly.quanlyamnhac.register.UserDb.Row;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

/** Selenium UI checks for Y4: registration/login and user-management CRUD. */
class Y4SeleniumIntegrationTest {

    private static final Duration WAIT_TIME = Duration.ofSeconds(12);

    private final UserDb db = new UserDb();
    private final String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    private final String testUsername = "y4_" + suffix;
    private final String testEmail = "y4_" + suffix + "@example.test";

    private WebDriver driver;
    private WebDriverWait wait;

    @BeforeAll
    static void requireDedicatedTestDatabase() {
        assumeTrue(TestEnv.isIsolatedTestDatabase(),
                "Selenium suite có thể tạo/xóa tài khoản; chỉ chạy với database có tên chứa 'test'.");
    }

    @BeforeEach
    void openBrowser() throws Exception {
        db.cleanup(Set.of(testUsername), Set.of(testEmail));

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--window-size=1440,1000", "--disable-notifications");
        if (Boolean.parseBoolean(System.getProperty("selenium.headless", "false"))) {
            options.addArguments("--headless=new");
        }

        driver = new ChromeDriver(options);
        wait = new WebDriverWait(driver, WAIT_TIME);
    }

    @AfterEach
    void closeBrowserAndCleanTestUser() throws Exception {
        if (driver != null) {
            driver.quit();
        }
        db.cleanup(Set.of(testUsername), Set.of(testEmail));
    }

    @Test
    @DisplayName("Y4: Đăng ký tài khoản mới rồi đăng nhập bằng giao diện")
    void dangKyVaDangNhapBangSelenium() throws Exception {
        driver.get(TestEnv.BASE_URL + TestEnv.P_REGISTER);
        driver.findElement(By.name("username")).sendKeys(testUsername);
        driver.findElement(By.name("password")).sendKeys("Abcd1234");
        driver.findElement(By.name("fullname")).sendKeys("Nguyen Van Selenium");
        driver.findElement(By.name("email")).sendKeys(testEmail);
        driver.findElement(By.cssSelector("form button[type='submit']")).click();

        waitForPath(TestEnv.P_LOGIN);
        Row created = db.find(testUsername);
        assertNotNull(created, "Tài khoản đăng ký chưa được lưu vào database test");
        assertEquals("USER", created.role());

        driver.findElement(By.name("username")).sendKeys(testUsername);
        driver.findElement(By.name("password")).sendKeys("Abcd1234");
        driver.findElement(By.cssSelector("form button[type='submit']")).click();

        waitForPath(TestEnv.P_HOME);
        assertTrue(driver.getCurrentUrl().endsWith(TestEnv.P_HOME),
                "Đăng nhập thành công phải chuyển tới trang chủ");
    }

    @Test
    @DisplayName("Y4: Admin tạo, xem, sửa và xóa người dùng trên giao diện")
    void adminThucHienCrudNguoiDungBangSelenium() throws Exception {
        String adminUsername = System.getenv("MUSICWEB_TEST_ADMIN_USER");
        String adminPassword = System.getenv("MUSICWEB_TEST_ADMIN_PASS");
        assumeTrue(adminUsername != null && !adminUsername.isBlank()
                        && adminPassword != null && !adminPassword.isBlank(),
                "Cần MUSICWEB_TEST_ADMIN_USER và MUSICWEB_TEST_ADMIN_PASS của tài khoản ADMIN trong database test.");

        driver.get(TestEnv.BASE_URL + TestEnv.P_LOGIN);
        driver.findElement(By.name("username")).sendKeys(adminUsername);
        driver.findElement(By.name("password")).sendKeys(adminPassword);
        driver.findElement(By.cssSelector("form button[type='submit']")).click();
        waitForPath(TestEnv.P_HOME);

        driver.get(TestEnv.BASE_URL + "/users");
        wait.until(elementToBeClickable(By.id("toggleFormBtn"))).click();
        wait.until(visibilityOfElementLocated(By.id("f-username")));

        driver.findElement(By.id("f-username")).sendKeys(testUsername);
        driver.findElement(By.id("f-password")).sendKeys("Abcd1234");
        driver.findElement(By.id("f-fullname")).sendKeys("Nguyen Van Selenium");
        driver.findElement(By.id("f-email")).sendKeys(testEmail);
        new Select(driver.findElement(By.id("f-role"))).selectByValue("USER");
        driver.findElement(By.id("saveUserBtn")).click();

        waitForPath("/users");
        By rowByUser = userRow(testUsername);
        wait.until(d -> !d.findElements(rowByUser).isEmpty());
        WebElement row = driver.findElement(rowByUser);
        assertTrue(row.getText().contains(testEmail), "Danh sách phải hiển thị tài khoản vừa tạo");
        assertNotNull(db.find(testUsername), "Tài khoản vừa tạo chưa có trong database test");

        row.findElement(By.cssSelector("a[title='Edit']")).click();
        WebElement fullname = wait.until(visibilityOfElementLocated(By.id("f-fullname")));
        assertEquals("Nguyen Van Selenium", fullname.getAttribute("value"),
                "Form sửa cần nạp dữ liệu hiện tại của tài khoản");
        fullname.clear();
        fullname.sendKeys("Nguyen Van Selenium Updated");
        driver.findElement(By.id("f-email")).clear();
        driver.findElement(By.id("f-email")).sendKeys("updated_" + suffix + "@example.test");
        driver.findElement(By.id("saveUserBtn")).click();

        waitForPath("/users");
        By updatedRow = userRow(testUsername);
        wait.until(d -> !d.findElements(updatedRow).isEmpty());
        assertTrue(driver.findElement(updatedRow).getText().contains("Nguyen Van Selenium Updated"),
                "Danh sách phải hiển thị thông tin sau khi sửa");
        Row updated = db.find(testUsername);
        assertNotNull(updated);
        assertEquals("Nguyen Van Selenium Updated", updated.fullname());

        driver.findElement(updatedRow).findElement(By.cssSelector("button[title='Delete']")).click();
        wait.until(alertIsPresent()).accept();
        wait.until(d -> d.findElements(updatedRow).isEmpty());
        assertNull(db.find(testUsername), "Tài khoản thử phải được xóa khỏi database test");
    }

    private void waitForPath(String expectedPath) {
        wait.until(d -> URI.create(d.getCurrentUrl()).getPath().endsWith(expectedPath));
    }

    private static By userRow(String username) {
        return By.xpath("//tr[.//div[contains(@class,'user-info__handle') and normalize-space(.)='@"
                + username + "']]");
    }
}
