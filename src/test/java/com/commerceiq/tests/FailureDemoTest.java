package com.commerceiq.tests;

import com.commerceiq.core.BaseUiTest;
import org.testng.annotations.Test;
import static org.testng.Assert.assertEquals;

/** Explicit opt-in demo. This failure is deliberate and MUST remain red. */
public final class FailureDemoTest extends BaseUiTest {
    @Test(groups={"intentional-demo"})
    public void demonstrateFailureEvidence(){
        assertEquals(shop().ready().add("MUG").totalCents(),1,"Intentional demo: incorrect expected total");
    }
}
