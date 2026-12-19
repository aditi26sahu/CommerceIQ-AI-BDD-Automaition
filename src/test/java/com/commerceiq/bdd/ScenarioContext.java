package com.commerceiq.bdd;

import com.commerceiq.store.DemoStore;
import com.commerceiq.core.DriverFactory;
import com.commerceiq.api.*;
import com.commerceiq.pages.ShopPage;
import io.restassured.response.Response;
import java.util.Map;

/** PicoContainer creates one context per scenario (including every Examples row).
 *  No static mutable cart, request, response, database or order state.
 */
public final class ScenarioContext {
    public DemoStore store;
    public ShopPage page;
    public OrdersApi api;
    public OrderRepository db;
    public String browser = "none";
    public String email;
    public String requestKey;
    public String orderId;
    public Map<String,Object> payload;
    public Response response;
    public Response duplicateResponse;

    public void startStore() throws Exception {
        store = new DemoStore(0, System.getProperty("store.host","127.0.0.1"));
        api = new OrdersApi("http://127.0.0.1:" + store.port());
        db = new OrderRepository(store.jdbcUrl());
    }
    public String browserUrl() {
        return "http://" + System.getProperty("store.publicHost","127.0.0.1") + ":" + store.port();
    }
    public void close() {
        try { DriverFactory.stop(); }
        finally { if (store != null) { store.close(); store = null; } }
    }
}
