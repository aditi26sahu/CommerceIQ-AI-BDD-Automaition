package com.commerceiq.pages;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;
import java.time.Duration;
import java.util.List;
import java.util.regex.Pattern;

/** Stable test IDs + explicit conditions. No sleeps, shared driver, or hidden assertions. */
public final class ShopPage {
    private final WebDriver driver;
    private final WebDriverWait wait;
    private static final Pattern SKU = Pattern.compile("[A-Z0-9_-]+");
    public ShopPage(WebDriver driver) {
        this.driver=driver; this.wait=new WebDriverWait(driver,Duration.ofSeconds(Long.getLong("wait.seconds",12L)));
    }
    private By id(String id){ return By.cssSelector("[data-testid='"+id+"']"); }
    private String sku(String value){ if(!SKU.matcher(value).matches()) throw new IllegalArgumentException("Invalid test SKU"); return value; }
    private WebElement visible(String testId){ return wait.until(ExpectedConditions.visibilityOfElementLocated(id(testId))); }
    private void click(String testId){ wait.until(ExpectedConditions.elementToBeClickable(id(testId))).click(); }
    private void fill(String testId, String value){ WebElement field=visible(testId); field.clear(); field.sendKeys(value); }
    public ShopPage ready(){ visible("product-BAG"); return this; }
    public ShopPage search(String term){ fill("search",term); return this; }
    public List<String> visibleProducts(){
        return driver.findElements(By.cssSelector("[data-testid^='product-']")).stream()
                .filter(WebElement::isDisplayed).map(e->e.getDomAttribute("data-testid").substring(8)).sorted().toList();
    }
    public boolean isAddEnabled(String sku){ return visible("add-"+sku(sku)).isEnabled(); }
    public ShopPage add(String sku){ click("add-"+sku(sku)); visible("line-"+sku); return this; }
    public ShopPage removeOne(String sku){ click("minus-"+sku(sku)); return this; }
    public int quantity(String sku){ return Integer.parseInt(visible("quantity-"+sku(sku)).getText()); }
    public int totalCents(){ return Integer.parseInt(visible("cart-total").getDomAttribute("data-cents")); }
    public ShopPage checkout(String email){ fill("email",email); click("checkout"); return this; }
    public String error(){
        return wait.until(d->{ WebElement e=d.findElement(id("status")); return e.isDisplayed() && "error".equals(e.getDomAttribute("data-state")) ? e.getText() : null; });
    }
    public String orderId(){
        return wait.until(d->{ WebElement e=d.findElement(id("status")); return e.isDisplayed() && "confirmed".equals(e.getDomAttribute("data-state")) ? e.getDomAttribute("data-order-id") : null; });
    }
    public boolean checkoutEnabled(){ return visible("checkout").isEnabled(); }
    public long viewportWidth(){ return ((Number)((JavascriptExecutor)driver).executeScript("return window.innerWidth")).longValue(); }
    public boolean hasHorizontalOverflow(){ return Boolean.TRUE.equals(((JavascriptExecutor)driver).executeScript("return document.documentElement.scrollWidth > window.innerWidth+1")); }
}
