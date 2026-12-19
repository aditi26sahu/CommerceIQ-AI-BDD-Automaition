package com.commerceiq.bdd.hooks;

import com.commerceiq.ai.*;
import com.commerceiq.bdd.ScenarioContext;
import com.commerceiq.core.*;
import com.commerceiq.pages.ShopPage;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.cucumber.java.*;
import io.qameta.allure.Allure;
import org.openqa.selenium.*;
import java.io.ByteArrayInputStream;
import java.nio.file.*;
import java.util.UUID;

/** Tagged setup creates browsers only for UI scenarios. Evidence is gathered before teardown. */
public final class BddHooks {
    private final ScenarioContext ctx;
    public BddHooks(ScenarioContext ctx) { this.ctx = ctx; }

    @Before(order = 0)
    public void startStore() throws Exception { ctx.startStore(); }

    @Before(value = "@ui", order = 1)
    public void startBrowser(Scenario scenario) throws Exception {
        RuntimeConfig config = RuntimeConfig.fromSystem(scenario.getSourceTagNames().contains("@mobile"));
        ctx.browser = config.browser();
        DriverFactory.start(config).get(ctx.browserUrl());
        ctx.page = new ShopPage(DriverFactory.current());
    }

    @After
    public void recordEvidenceAndClose(Scenario scenario) {
        try {
            if (ctx.orderId != null) scenario.attach(ctx.orderId, "text/plain", "Synthetic order correlation ID");
            if (scenario.isFailed()) collectFailure(scenario);
        } catch (Exception e) {
            // Evidence collection is advisory; never changes the test verdict.
            System.err.println("BDD evidence unavailable: " + e.getClass().getSimpleName());
        } finally {
            ctx.close();
        }
    }

    private void collectFailure(Scenario scenario) throws Exception {
        FailureEvidence evidence = FailureEvidence.from("bdd_" + scenario.getName(), ctx.browser, BddFailureCapture.current());
        Path dir = Path.of("target","failure-evidence","bdd-"+UUID.randomUUID());
        Files.createDirectories(dir);
        if (DriverFactory.maybe() instanceof TakesScreenshot camera) {
            try {
                byte[] png = camera.getScreenshotAs(OutputType.BYTES);
                Files.write(dir.resolve("screenshot.png"), png);
                scenario.attach(png, "image/png", "Failure screenshot");
                Allure.addAttachment("BDD failure screenshot", "image/png", new ByteArrayInputStream(png), ".png");
            } catch (Exception e) { Files.writeString(dir.resolve("screenshot-unavailable.txt"), e.getClass().getSimpleName()); }
        }
        String metadata = new ObjectMapper().writerWithDefaultPrettyPrinter().writeValueAsString(evidence);
        FailureTriage.Diagnosis diagnosis;
        try { diagnosis = FailureTriage.fromEnvironment().diagnose(evidence); }
        catch (Exception e) { diagnosis = new FailureTriage.Diagnosis("OFFLINE_CONFIG_ERROR","AI configuration invalid; inspect local evidence."); }
        String note = "Mode: "+diagnosis.mode()+"\nAdvisory only; the original scenario remains FAILED.\n\n"+diagnosis.guidance();
        Files.writeString(dir.resolve("metadata.json"),metadata);
        Files.writeString(dir.resolve("triage.txt"),note);
        scenario.attach(metadata,"application/json","Sanitized failure metadata");
        scenario.attach(note,"text/plain","AI / offline diagnostic");
        Allure.addAttachment("BDD sanitized failure metadata","application/json",metadata,".json");
        Allure.addAttachment("BDD AI / offline diagnostic","text/plain",note,".txt");
    }
}
