package ch.tbz.m450.testing.tools;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.net.HttpURLConnection;
import java.net.URL;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Übung 2: End-to-End-Test des Angular-GUIs mit Selenium im Chrome-Browser.
 *
 * Voraussetzung: Backend (Port 8081) und Angular (Port 4200) laufen.
 * Läuft das Frontend nicht, wird der Test übersprungen (nicht rot).
 */
class StudentE2ETest {

    private static final String FRONTEND = "http://localhost:4200";

    private WebDriver driver;
    private WebDriverWait wait;

    @BeforeEach
    void setUp() {
        // Angular läuft je nach PC auf IPv4 (127.0.0.1) oder IPv6 ([::1]), darum beide prüfen
        assumeTrue(isRunning("http://127.0.0.1:4200") || isRunning("http://[::1]:4200"),
                "Frontend läuft nicht auf " + FRONTEND + ", Test übersprungen");

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--window-size=1400,1000");   // gross genug, damit alle Buttons sichtbar sind
        if (Boolean.getBoolean("headless")) {   // mvn test -Dheadless=true → ohne sichtbares Fenster
            options.addArguments("--headless=new");
        }
        driver = new ChromeDriver(options);     // Selenium lädt den passenden ChromeDriver automatisch
        wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }

    @AfterEach
    void tearDown() {
        if (driver != null) {
            driver.quit();
        }
    }

    @Test
    void listShowsStudents() {
        driver.get(FRONTEND);

        driver.findElement(By.linkText("List Students")).click();

        wait.until(ExpectedConditions.textToBePresentInElementLocated(By.tagName("tbody"), "Jonas"));
        String table = driver.findElement(By.tagName("tbody")).getText();
        assertTrue(table.contains("Jonas"));
        assertTrue(table.contains("ann@tbz.ch"));
    }

    @Test
    void addStudentViaForm() {
        driver.get(FRONTEND);

        // Formular öffnen und ausfüllen
        driver.findElement(By.linkText("Add Students")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("name")));
        driver.findElement(By.id("name")).sendKeys("Selenium");
        driver.findElement(By.id("email")).sendKeys("selenium@tbz.ch");
        driver.findElement(By.cssSelector("button[type=submit]")).click();

        // Nach dem Speichern wird automatisch die Liste angezeigt
        wait.until(ExpectedConditions.urlContains("/students"));
        wait.until(ExpectedConditions.textToBePresentInElementLocated(By.tagName("tbody"), "Selenium"));
        assertTrue(driver.findElement(By.tagName("tbody")).getText().contains("selenium@tbz.ch"));
    }

    @Test
    void submitButtonDisabledWhenFormEmpty() {
        driver.get(FRONTEND + "/addstudents");

        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("name")));
        assertTrue(!driver.findElement(By.cssSelector("button[type=submit]")).isEnabled());
    }

    private static boolean isRunning(String url) {
        try {
            HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
            connection.setConnectTimeout(1000);
            return connection.getResponseCode() == 200;
        } catch (Exception e) {
            return false;
        }
    }
}
