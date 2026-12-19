package com.commerceiq.core;

import com.commerceiq.store.DemoStore;
import org.testng.*;

public final class StoreLifecycle implements ISuiteListener {
    private static final String KEY = StoreLifecycle.class.getName();
    @Override public void onStart(ISuite suite) {
        try {
            suite.setAttribute(KEY,new DemoStore(0,System.getProperty("store.host","127.0.0.1")));
        } catch (Exception e) { throw new IllegalStateException("Could not start isolated store",e); }
    }
    @Override public void onFinish(ISuite suite) {
        Object store = suite.getAttribute(KEY);
        if(store instanceof DemoStore s) s.close();
        suite.removeAttribute(KEY);
    }
    public static DemoStore store(ITestContext context) {
        Object value = context.getSuite().getAttribute(KEY);
        if (!(value instanceof DemoStore store)) throw new IllegalStateException("Suite store is missing: use provided TestNG suite XML");
        return store;
    }
    public static String apiUrl(ITestContext context) { return "http://127.0.0.1:" + store(context).port(); }
    public static String browserUrl(ITestContext context) {
        return "http://" + System.getProperty("store.publicHost","127.0.0.1") + ":" + store(context).port();
    }
}
