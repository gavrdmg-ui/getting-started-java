package base;

import com.codeborne.selenide.Configuration;
import com.codeborne.selenide.Selenide;
import com.codeborne.selenide.logevents.SelenideLogger;
import io.qameta.allure.selenide.AllureSelenide;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

/**
 * Base test class that configures Selenide before each test and closes the browser afterwards.
 *
 * <p>Configuration values are read from system properties to allow CLI overrides.
 * Default values are chosen to provide headless execution with a standard screen size.</p>
 */
public class TestBase {

    @BeforeEach
    void setUp() {
        // Browser configuration from system properties (passed via Gradle test task or CLI)
        Configuration.browser = System.getProperty("browser", "chrome");
        Configuration.headless = Boolean.parseBoolean(System.getProperty("headless", "true"));
        Configuration.browserSize = System.getProperty("browserSize", "1920x1080");
        // Optional: baseUrl can be set if tests use relative URLs
        String baseUrl = System.getProperty("baseUrl");
        if (baseUrl != null) {
            Configuration.baseUrl = baseUrl;
        }
        SelenideLogger.addListener("allure", new AllureSelenide()
                .screenshots(true)
                .savePageSource(true));
    }

    @AfterEach
    void tearDown() {
        SelenideLogger.removeListener("allure");
        // Ensure the browser is closed after each test to avoid side‑effects.
        Selenide.closeWebDriver();
    }
}
