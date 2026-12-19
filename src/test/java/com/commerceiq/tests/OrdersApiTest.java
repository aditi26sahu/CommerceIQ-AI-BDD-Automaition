package com.commerceiq.tests;

import com.commerceiq.api.*;
import com.commerceiq.core.StoreLifecycle;
import io.restassured.response.Response;
import org.testng.ITestContext;
import org.testng.annotations.*;
import java.util.*;
import java.util.concurrent.*;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.*;
import static org.testng.Assert.*;

public final class OrdersApiTest {
    private OrdersApi api(ITestContext ctx){ return new OrdersApi(StoreLifecycle.apiUrl(ctx)); }
    private OrderRepository db(ITestContext ctx){ return new OrderRepository(StoreLifecycle.store(ctx).jdbcUrl()); }
    @Test(groups={"api","smoke"})
    public void catalogContract(ITestContext ctx) {
        api(ctx).products().then().statusCode(200).body("size()",equalTo(4))
            .body("sku",hasItems("BAG","MUG","KEY","SOLD"))
            .body("find { it.sku == 'SOLD' }.stock",equalTo(0));
    }
    @Test(groups={"api","contract"})
    public void createsOrderWithServerCalculatedPrice(ITestContext ctx) throws Exception {
        String key=OrdersApi.key(), email=OrdersApi.email();
        Response r=api(ctx).submit(OrdersApi.payload(key,email,OrdersApi.line("KEY",2)));
        String id=r.then().statusCode(201).body(matchesJsonSchemaInClasspath("order-schema.json"))
            .body("totalCents",equalTo(1399800)).extract().path("id");
        assertEquals(db(ctx).order(id),new OrderRepository.OrderRow("CONFIRMED",1399800,email));
        assertEquals(db(ctx).items(id),Map.of("KEY",new OrderRepository.ItemRow(2,699900)));
    }
    @DataProvider(name="invalid",parallel=true)
    public Object[][] invalid() {return new Object[][]{
        {"SOLD",1,409,"OUT_OF_STOCK"},{"UNKNOWN",1,400,"UNKNOWN_SKU"},{"MUG",0,400,"INVALID_CART"},{"MUG",6,400,"INVALID_CART"}};}
    @Test(dataProvider="invalid",groups={"api","negative"})
    public void rejectsInvalidOrdersWithoutPersisting(String sku,int n,int status,String code,ITestContext ctx) throws Exception {
        String key=OrdersApi.key();
        api(ctx).submit(OrdersApi.payload(key,OrdersApi.email(),OrdersApi.line(sku,n))).then().statusCode(status).body("error",equalTo(code));
        assertEquals(db(ctx).countByRequest(key),0,"Rejected request must not persist");
    }
    @Test(groups={"api","negative"})
    public void rejectsMixedCartAtomically(ITestContext ctx) throws Exception {
        String key=OrdersApi.key();
        api(ctx).submit(OrdersApi.payload(key,OrdersApi.email(),OrdersApi.line("BAG",1),OrdersApi.line("SOLD",1)))
            .then().statusCode(409).body("error",equalTo("OUT_OF_STOCK"));
        assertEquals(db(ctx).countByRequest(key),0);
    }
    @Test(groups={"api","negative"})
    public void rejectsUnknownOrder(ITestContext ctx){
        api(ctx).order(UUID.randomUUID().toString()).then().statusCode(404).body("error",equalTo("ORDER_NOT_FOUND"));
    }
    @Test(groups={"api","concurrency"})
    public void simultaneousDuplicateCheckoutIsIdempotent(ITestContext ctx) throws Exception {
        String key=OrdersApi.key(), email=OrdersApi.email();
        Map<String,Object> payload=OrdersApi.payload(key,email,OrdersApi.line("MUG",2));
        ExecutorService pool=Executors.newFixedThreadPool(2);
        CountDownLatch gate=new CountDownLatch(1);
        try{
            Callable<Response> task=()->{gate.await();return api(ctx).submit(payload);};
            Future<Response> a=pool.submit(task), b=pool.submit(task);gate.countDown();
            Response first=a.get(20,TimeUnit.SECONDS), second=b.get(20,TimeUnit.SECONDS);
            assertEquals(Set.of(first.statusCode(),second.statusCode()),Set.of(200,201));
            String id=first.jsonPath().getString("id");
            assertEquals(id,second.jsonPath().getString("id"));
            assertEquals(db(ctx).countByRequest(key),1);
            assertEquals(db(ctx).items(id),Map.of("MUG",new OrderRepository.ItemRow(2,129900)));
            api(ctx).submit(OrdersApi.payload(key,email,OrdersApi.line("MUG",1)))
                .then().statusCode(409).body("error",equalTo("IDEMPOTENCY_CONFLICT"));
        } finally{pool.shutdownNow();}
    }
}
