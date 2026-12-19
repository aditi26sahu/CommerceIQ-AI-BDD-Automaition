package com.commerceiq.bdd.steps;

import com.commerceiq.api.OrdersApi;
import com.commerceiq.bdd.ScenarioContext;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.*;
import java.util.*;
import static org.testng.Assert.*;

public final class ShopSteps {
    private final ScenarioContext ctx;
    public ShopSteps(ScenarioContext ctx) { this.ctx = ctx; }

    @Given("the shopper opens the catalog")
    public void catalogReady() { ctx.page.ready(); }

    @When("the shopper adds these items to the cart:")
    public void addItems(DataTable table) {
        for (Map<String,String> row : table.asMaps()) {
            int count = Integer.parseInt(row.get("quantity"));
            for (int i = 0; i < count; i++) ctx.page.add(row.get("sku"));
        }
    }

    @When("the shopper adds {string} to the cart {int} time(s)")
    public void addSku(String sku,int count) { for (int i=0;i<count;i++) ctx.page.add(sku); }

    @When("the shopper removes one {string} from the cart")
    public void removeSku(String sku) { ctx.page.removeOne(sku); }

    @Then("the cart contains {int} unit(s) of {string}")
    public void cartQuantity(int quantity,String sku) { assertEquals(ctx.page.quantity(sku),quantity); }

    @Then("the cart total is {int} minor units")
    public void cartTotal(int total) { assertEquals(ctx.page.totalCents(),total); }

    @When("the shopper checks out with a generated email")
    public void submitCheckout() {
        ctx.email = OrdersApi.email();
        ctx.page.checkout(ctx.email);
    }

    @When("the shopper attempts checkout with email {string}")
    public void submitInvalidEmail(String email) { ctx.page.checkout(email); }

    @Then("the storefront confirms the order")
    public void confirmation() {
        ctx.orderId = ctx.page.orderId();
        assertFalse(ctx.orderId.isBlank(),"Order correlation ID is mandatory");
    }

    @Then("the cart is empty and checkout is disabled")
    public void emptyCart() { assertEquals(ctx.page.totalCents(),0); assertFalse(ctx.page.checkoutEnabled()); }

    @Then("the storefront displays error {string}")
    public void storefrontError(String expected) { assertEquals(ctx.page.error(),expected); }

    @When("the shopper searches for {string}")
    public void search(String term) { ctx.page.search(term); }

    @Then("the visible product SKUs are {string}")
    public void seeSkus(String csv) {
        List<String> expected = csv.isBlank() ? List.of() : Arrays.stream(csv.split(",")).map(String::trim).sorted().toList();
        assertEquals(ctx.page.visibleProducts(),expected);
    }

    @Then("the shopper cannot add the sold out product {string}")
    public void soldOut(String sku) { assertFalse(ctx.page.isAddEnabled(sku)); }

    @Then("the viewport is responsive without horizontal overflow")
    public void mobileViewport() {
        assertTrue(ctx.page.viewportWidth() <= 740, "Mobile viewport expected");
        assertFalse(ctx.page.hasHorizontalOverflow(),"Unexpected horizontal overflow");
    }
}
