// package com.commerceiq.core;

// import org.openqa.selenium.*;
// import org.openqa.selenium.chrome.*;
// import org.openqa.selenium.edge.*;
// import org.openqa.selenium.firefox.*;
// import org.openqa.selenium.remote.RemoteWebDriver;
// import org.openqa.selenium.safari.*;
// import java.net.URI;
// import java.time.Duration;
// import java.util.Map;

// public final class DriverFactory {
//     private static final ThreadLocal<WebDriver> DRIVER = new ThreadLocal<>();
//     private DriverFactory() {}
//     public static WebDriver start(RuntimeConfig config) throws Exception {
//         if (DRIVER.get()!=null) throw new IllegalStateException("Leaked browser session");
//         MutableCapabilities options = switch(config.browser()) {
//             case "chrome" -> {
//                 ChromeOptions o = new ChromeOptions();
//                 String binary=System.getProperty("chrome.binary","").trim();
//                 if(!binary.isBlank()) o.setBinary(binary);
//                 if(Boolean.getBoolean("chrome.no.sandbox")) o.addArguments("--no-sandbox");
//                 if(config.headless()) o.addArguments("--headless=new");
//                 o.addArguments("--disable-dev-shm-usage");
//                 if(config.mobile()) o.setExperimentalOption("mobileEmulation", Map.of("deviceMetrics",Map.of("width",390,"height",844,"pixelRatio",3),"userAgent","Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120.0.0.0 Mobile Safari/537.36"));
//                 yield o;
//             }
//             case "edge" -> {
//                 EdgeOptions o = new EdgeOptions();
//                 if(config.headless()) o.addArguments("--headless=new");
//                 o.addArguments("--disable-dev-shm-usage");
//                 if(config.mobile()) o.setExperimentalOption("mobileEmulation",Map.of("deviceMetrics",Map.of("width",390,"height",844,"pixelRatio",3),"userAgent","Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120.0.0.0 Mobile Safari/537.36"));
//                 yield o;
//             }
//             case "firefox" -> {
//                 FirefoxOptions o = new FirefoxOptions();
//                 String binary=System.getProperty("firefox.binary","").trim();
//                 if(!binary.isBlank()) o.setBinary(binary);
//                 if(config.headless()) o.addArguments("-headless");
//                 yield o;
//             }
//             case "safari" -> {
//                 if(config.headless()) throw new IllegalArgumentException("Safari requires -Dheadless=false and a macOS host with Remote Automation enabled");
//                 yield new SafariOptions();
//             }
//             default -> throw new IllegalArgumentException("Unsupported browser");
//         };
//         WebDriver driver = config.gridUrl().isBlank() ? switch(config.browser()) {
//             case "chrome" -> new ChromeDriver((ChromeOptions)options);
//             case "edge" -> new EdgeDriver((EdgeOptions)options);
//             case "firefox" -> new FirefoxDriver((FirefoxOptions)options);
//             case "safari" -> new SafariDriver((SafariOptions)options);
//             default -> throw new IllegalArgumentException("Unsupported browser");
//         } : new RemoteWebDriver(URI.create(config.gridUrl()).toURL(), options);
//         DRIVER.set(driver);
//         try {
//             driver.manage().timeouts().implicitlyWait(Duration.ZERO);
//             driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(30));
//             if (!config.mobile()) driver.manage().window().setSize(new Dimension(1440,1000));
//             else if (!config.browser().equals("chrome") && !config.browser().equals("edge")) driver.manage().window().setSize(new Dimension(500,900));
//             return driver;
//         } catch(RuntimeException e) { stop(); throw e; }
//     }
//     public static WebDriver current() {
//         WebDriver driver=DRIVER.get();
//         if(driver==null) throw new IllegalStateException("No WebDriver for current thread");
//         return driver;
//     }
//     public static WebDriver maybe() { return DRIVER.get(); }
//     public static void stop() {
//         WebDriver d=DRIVER.get();
//         try { if(d!=null) d.quit(); }
//         finally { DRIVER.remove(); }
//     }
// }

package com.commerceiq.core;

import org.openqa.selenium.*;
import org.openqa.selenium.chrome.*;
import org.openqa.selenium.edge.*;
import org.openqa.selenium.firefox.*;
import org.openqa.selenium.remote.RemoteWebDriver;
import org.openqa.selenium.safari.*;

import java.net.URI;
import java.time.Duration;
import java.util.Map;

public final class DriverFactory {

    private static final ThreadLocal<WebDriver> DRIVER = new ThreadLocal<>();

    private DriverFactory() {}

    public static WebDriver start(RuntimeConfig config) throws Exception {

        if (DRIVER.get() != null) {
            throw new IllegalStateException("Leaked browser session");
        }

        // Browser configuration - HEADED MODE
        MutableCapabilities options = switch (config.browser()) {

            case "chrome" -> {
                ChromeOptions o = new ChromeOptions();

                String binary = System.getProperty("chrome.binary", "").trim();

                if (!binary.isBlank()) {
                    o.setBinary(binary);
                }

                if (Boolean.getBoolean("chrome.no.sandbox")) {
                    o.addArguments("--no-sandbox");
                }

                o.addArguments("--disable-dev-shm-usage");

                if (config.mobile()) {
                    o.setExperimentalOption(
                        "mobileEmulation",
                        Map.of(
                            "deviceMetrics",
                            Map.of(
                                "width", 390,
                                "height", 844,
                                "pixelRatio", 3
                            ),
                            "userAgent",
                            "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120.0.0.0 Mobile Safari/537.36"
                        )
                    );
                }

                yield o;
            }

            case "edge" -> {
                EdgeOptions o = new EdgeOptions();

                o.addArguments("--disable-dev-shm-usage");

                if (config.mobile()) {
                    o.setExperimentalOption(
                        "mobileEmulation",
                        Map.of(
                            "deviceMetrics",
                            Map.of(
                                "width", 390,
                                "height", 844,
                                "pixelRatio", 3
                            ),
                            "userAgent",
                            "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120.0.0.0 Mobile Safari/537.36"
                        )
                    );
                }

                yield o;
            }

            case "firefox" -> {
                FirefoxOptions o = new FirefoxOptions();

                String binary = System.getProperty("firefox.binary", "").trim();

                if (!binary.isBlank()) {
                    o.setBinary(binary);
                }

                yield o;
            }

            case "safari" -> new SafariOptions();

            default -> throw new IllegalArgumentException(
                "Unsupported browser: " + config.browser()
            );
        };

        // Launch browser in visible mode
        WebDriver driver = config.gridUrl().isBlank()
            ? switch (config.browser()) {
                case "chrome" ->
                    new ChromeDriver((ChromeOptions) options);

                case "edge" ->
                    new EdgeDriver((EdgeOptions) options);

                case "firefox" ->
                    new FirefoxDriver((FirefoxOptions) options);

                case "safari" ->
                    new SafariDriver((SafariOptions) options);

                default ->
                    throw new IllegalArgumentException("Unsupported browser");
            }
            : new RemoteWebDriver(
                URI.create(config.gridUrl()).toURL(),
                options
            );

        DRIVER.set(driver);

        try {

            driver.manage().timeouts()
                .implicitlyWait(Duration.ZERO);

            driver.manage().timeouts()
                .pageLoadTimeout(Duration.ofSeconds(30));

            if (!config.mobile()) {
                driver.manage().window()
                    .setSize(new Dimension(1440, 1000));
            } else if (
                !config.browser().equals("chrome") &&
                !config.browser().equals("edge")
            ) {
                driver.manage().window()
                    .setSize(new Dimension(500, 900));
            }

            return driver;

        } catch (RuntimeException e) {
            stop();
            throw e;
        }
    }

    public static WebDriver current() {
        WebDriver driver = DRIVER.get();

        if (driver == null) {
            throw new IllegalStateException(
                "No WebDriver for current thread"
            );
        }

        return driver;
    }

    public static WebDriver maybe() {
        return DRIVER.get();
    }

    public static void stop() {
        WebDriver driver = DRIVER.get();

        try {
            if (driver != null) {
                driver.quit();
            }
        } finally {
            DRIVER.remove();
        }
    }
}
