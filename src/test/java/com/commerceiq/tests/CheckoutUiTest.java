package com.commerceiq.tests;

import com.commerceiq.api.*;
import com.commerceiq.core.*;
import com.commerceiq.pages.ShopPage;
import io.qameta.allure.Allure;
import org.testng.ITestContext;
import org.testng.annotations.*;
import java.util.*;
import static org.testng.Assert.*;
import static org.hamcrest.Matchers.*;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;

public final class CheckoutUiTest extends BaseUiTest {
    @Test(groups={"smoke","ui","e2e"})
    public void checkoutReconcilesUiApiAndDatabase(ITestContext context) throws Exception {
        ShopPage p=shop().ready();
        String email=OrdersApi.email();
        p.add("BAG").add("MUG").add("MUG");
        assertEquals(p.quantity("MUG"),2);
        int expected=499900+2*129900;
        assertEquals(p.totalCents(),expected);
        p.checkout(email);
        String id=p.orderId();
        Allure.addAttachment("Order correlation ID",id);
        new OrdersApi(StoreLifecycle.apiUrl(context)).order(id).then().statusCode(200)
            .body(matchesJsonSchemaInClasspath("order-schema.json")).body("totalCents",equalTo(expected))
            .body("status",equalTo("CONFIRMED")).body("email",equalTo(email))
            .body("items.size()",equalTo(2));
        OrderRepository db=new OrderRepository(StoreLifecycle.store(context).jdbcUrl());
        assertEquals(db.order(id),new OrderRepository.OrderRow("CONFIRMED",expected,email));
        assertEquals(db.items(id),Map.of("BAG",new OrderRepository.ItemRow(1,499900),"MUG",new OrderRepository.ItemRow(2,129900)));
        assertEquals(p.totalCents(),0); assertFalse(p.checkoutEnabled());
    }
    @DataProvider(name="searches",parallel=true)
    public Object[][] searches(){return new Object[][]{{"travel",List.of("BAG")},{"TECH",List.of("KEY","SOLD")},{"missing item",List.of()}};}
    @Test(dataProvider="searches",groups={"ui","regression"})
    public void searchableCatalog(String term,List<String> expected){
        ShopPage p=shop().ready().search(term); assertEquals(p.visibleProducts(),expected);
    }
    @Test(groups={"ui","regression"})
    public void changingCartAndSoldOutBehavior(){
        ShopPage p=shop().ready();
        assertFalse(p.isAddEnabled("SOLD"));
        assertFalse(p.checkoutEnabled());
        p.add("KEY").add("KEY").removeOne("KEY");
        assertEquals(p.quantity("KEY"),1); assertEquals(p.totalCents(),699900);
        p.removeOne("KEY"); assertEquals(p.totalCents(),0); assertFalse(p.checkoutEnabled());
    }
    @Test(groups={"ui","regression"})
    public void invalidEmailPreservesCart(){
        ShopPage p=shop().ready().add("MUG").checkout("not-an-email");
        assertEquals(p.error(),"Enter a valid email address.");
        assertEquals(p.quantity("MUG"),1); assertEquals(p.totalCents(),129900);
    }
    @Test(groups={"ui","mobile"})
    public void mobileResponsiveCheckout(){
        ShopPage p=shop().ready();
        assertTrue(p.viewportWidth()<=740,"Expected mobile/narrow viewport, actual "+p.viewportWidth());
        assertFalse(p.hasHorizontalOverflow(),"Store must not horizontally overflow");
        p.add("MUG").checkout(OrdersApi.email());
        assertFalse(p.orderId().isBlank()); assertFalse(p.hasHorizontalOverflow());
    }
}
