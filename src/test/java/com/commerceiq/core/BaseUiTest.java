package com.commerceiq.core;

import com.commerceiq.pages.ShopPage;
import org.testng.ITestContext;
import org.testng.annotations.*;
import java.lang.reflect.Method;

public abstract class BaseUiTest {
    @BeforeMethod(alwaysRun=true)
    public void startBrowser(Method test, ITestContext context) throws Exception {
        boolean mobile = java.util.Arrays.asList(test.getAnnotation(Test.class).groups()).contains("mobile");
        DriverFactory.start(RuntimeConfig.from(context,mobile));
        DriverFactory.current().get(StoreLifecycle.browserUrl(context));
    }
    protected ShopPage shop() { return new ShopPage(DriverFactory.current()); }
    @AfterMethod(alwaysRun=true) public void stopBrowser() { DriverFactory.stop(); }
}
