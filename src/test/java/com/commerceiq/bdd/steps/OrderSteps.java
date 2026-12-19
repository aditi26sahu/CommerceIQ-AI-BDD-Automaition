package com.commerceiq.bdd.steps;

import com.commerceiq.api.*;
import com.commerceiq.bdd.ScenarioContext;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.*;
import io.restassured.response.Response;
import java.util.*;
import java.util.concurrent.*;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.*;
import static org.testng.Assert.*;

public final class OrderSteps {
    private final ScenarioContext ctx;
    public OrderSteps(ScenarioContext ctx) { this.ctx = ctx; }

    @Given("a new checkout request for {string} with quantity {int}")
    public void newRequest(String sku,int count) {
        ctx.requestKey = OrdersApi.key(); ctx.email = OrdersApi.email();
        ctx.payload = OrdersApi.payload(ctx.requestKey,ctx.email,OrdersApi.line(sku,count));
    }
    @Given("a new checkout request containing:")
    public void newRequest(DataTable table) {
        ctx.requestKey = OrdersApi.key(); ctx.email = OrdersApi.email();
        List<Map<String,Object>> items = table.asMaps().stream()
                .map(row -> OrdersApi.line(row.get("sku"),Integer.parseInt(row.get("quantity")))).toList();
        ctx.payload = Map.of("requestId",ctx.requestKey,"email",ctx.email,"items",items);
    }

    @When("the checkout API receives the request")
    public void submit() { ctx.response = ctx.api.submit(ctx.payload); }

    @When("the order API retrieves the confirmed order")
    public void retrieve() { ctx.response = ctx.api.order(ctx.orderId); }

    @When("the order API retrieves an unknown order")
    public void unknownOrder() { ctx.response = ctx.api.order(UUID.randomUUID().toString()); }

    @Then("the API returns HTTP {int}")
    public void status(int code) { ctx.response.then().statusCode(code); }

    @Then("the API returns error {string}")
    public void error(String error) { ctx.response.then().body("error",equalTo(error)); }

    @Then("the order matches its JSON schema and totals {int} minor units")
    public void contract(int total) {
        String returnedId = ctx.response.then().body(matchesJsonSchemaInClasspath("order-schema.json"))
                .body("totalCents",equalTo(total)).body("status",equalTo("CONFIRMED"))
                .body("email",equalTo(ctx.email)).extract().path("id");
        assertNotNull(returnedId);
        if (ctx.orderId != null) assertEquals(returnedId,ctx.orderId,"UI and API correlation IDs differ");
        ctx.orderId = returnedId;
    }

    @Then("the database stores a confirmed order totaling {int} minor units")
    public void persistedOrder(int total) throws Exception {
        assertEquals(ctx.db.order(ctx.orderId), new OrderRepository.OrderRow("CONFIRMED",total,ctx.email));
    }

    @Then("the database contains these exact order items:")
    public void persistedItems(DataTable table) throws Exception {
        Map<String,OrderRepository.ItemRow> expected = new TreeMap<>();
        for (Map<String,String> row : table.asMaps()) {
            var item = new OrderRepository.ItemRow(Integer.parseInt(row.get("quantity")), Integer.parseInt(row.get("unit_cents")));
            assertNull(expected.put(row.get("sku"),item),"Duplicate expected SKU in feature data");
        }
        assertEquals(ctx.db.items(ctx.orderId),expected);
    }

    @Then("no order is persisted for the request")
    public void noOrder() throws Exception { assertEquals(ctx.db.countByRequest(ctx.requestKey),0); }

    @When("the catalog API is queried")
    public void catalog() { ctx.response = ctx.api.products(); }

    @Then("the catalog contains {int} products and {string} has zero stock")
    public void catalogContract(int count,String soldSku) {
        assertEquals(soldSku,"SOLD","Test fixture only has SOLD inventory exhausted");
        ctx.response.then().body("size()",equalTo(count)).body("sku",hasItems("BAG","MUG","KEY","SOLD"))
                .body("find { it.sku == 'SOLD' }.stock",equalTo(0));
    }

    @When("two identical checkout requests arrive concurrently")
    public void concurrentCheckout() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch gate = new CountDownLatch(1);
        try {
            Callable<Response> action = () -> { gate.await(); return ctx.api.submit(ctx.payload); };
            Future<Response> a = pool.submit(action), b = pool.submit(action);
            gate.countDown();
            ctx.response = a.get(20,TimeUnit.SECONDS);
            ctx.duplicateResponse = b.get(20,TimeUnit.SECONDS);
        } finally { pool.shutdownNow(); }
    }

    @Then("one request creates the order and the other returns the same order")
    public void idempotentResponses() {
        assertEquals(Set.of(ctx.response.statusCode(),ctx.duplicateResponse.statusCode()),Set.of(200,201));
        ctx.orderId = ctx.response.jsonPath().getString("id");
        assertEquals(ctx.duplicateResponse.jsonPath().getString("id"),ctx.orderId);
    }

    @Then("exactly one order is persisted for the request")
    public void oneOrder() throws Exception { assertEquals(ctx.db.countByRequest(ctx.requestKey),1); }

    @When("the same request ID is reused with {string} quantity {int}")
    public void conflict(String sku,int quantity) {
        ctx.response = ctx.api.submit(OrdersApi.payload(ctx.requestKey,ctx.email,OrdersApi.line(sku,quantity)));
    }
}
