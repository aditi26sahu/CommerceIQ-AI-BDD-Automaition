package com.commerceiq.bdd.runner;

import io.cucumber.testng.AbstractTestNGCucumberTests;
import io.cucumber.testng.CucumberOptions;
import org.testng.annotations.DataProvider;

@CucumberOptions(
    features = "classpath:features",
    glue = {"com.commerceiq.bdd.steps", "com.commerceiq.bdd.hooks"},
    monochrome = true,
    publish = false,
    plugin = {
        "summary",
        "html:target/cucumber/report.html",
        "json:target/cucumber/cucumber.json",
        "junit:target/cucumber/cucumber.xml",
        "rerun:target/cucumber/rerun.txt",
        "com.commerceiq.bdd.hooks.BddFailureCapture"
    }
)
public final class BddTestRunner extends AbstractTestNGCucumberTests {
    /** TestNG executes independent Gherkin scenarios concurrently. */
    @Override
    @DataProvider(parallel = true)
    public Object[][] scenarios() { return super.scenarios(); }
}
