package com.commerceiq.core;

import org.testng.ITestContext;
import java.time.Duration;
import java.util.Locale;

public record RuntimeConfig(String browser, boolean headless, String gridUrl, boolean mobile, Duration timeout) {
    public static RuntimeConfig from(ITestContext ctx, boolean mobile) {
        String suiteBrowser = ctx.getCurrentXmlTest().getParameter("browser");
        return resolve(suiteBrowser == null ? System.getProperty("browser","chrome") : suiteBrowser,mobile);
    }
    public static RuntimeConfig fromSystem(boolean mobile) { return resolve(System.getProperty("browser","chrome"),mobile); }
    private static RuntimeConfig resolve(String selected,boolean mobile) {
        String browser=selected.toLowerCase(Locale.ROOT);
        if (!java.util.Set.of("chrome","firefox","edge","safari").contains(browser))
            throw new IllegalArgumentException("Unsupported browser: " + browser);
        return new RuntimeConfig(browser, Boolean.parseBoolean(System.getProperty("headless","true")),
                System.getProperty("grid.url","").trim(),mobile,Duration.ofSeconds(Long.getLong("wait.seconds",12L)));
    }
}
