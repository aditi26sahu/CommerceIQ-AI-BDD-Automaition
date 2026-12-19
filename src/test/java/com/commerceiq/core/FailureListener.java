package com.commerceiq.core;

import com.commerceiq.ai.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.qameta.allure.Allure;
import org.openqa.selenium.*;
import org.testng.*;
import java.io.*;
import java.nio.file.*;
import java.util.UUID;

/** Run before driver teardown. Evidence failures cannot change the original verdict. */
public final class FailureListener implements IInvokedMethodListener {
    @Override public void afterInvocation(IInvokedMethod method,ITestResult result){
        if(result.getStatus()!=ITestResult.FAILURE) return;
        try{
            String name=result.getMethod().getMethodName();
            String browser=result.getTestContext().getCurrentXmlTest().getParameter("browser");
            if(browser==null) browser=System.getProperty("browser","chrome");
            if(DriverFactory.maybe()==null && !result.getMethod().getRealClass().getName().contains("UiTest")) browser="none";
            FailureEvidence evidence=FailureEvidence.from(name,browser,result.getThrowable());
            FailureTriage.Diagnosis diagnosis;
            try{diagnosis=FailureTriage.fromEnvironment().diagnose(evidence);}
            catch(Exception e){diagnosis=new FailureTriage.Diagnosis("OFFLINE_CONFIG_ERROR","AI configuration invalid; inspect local evidence.");}
            var dir=Path.of("target","failure-evidence",name.replaceAll("[^A-Za-z0-9_-]","_")+"-"+UUID.randomUUID());
            Files.createDirectories(dir);
            String metadata=new ObjectMapper().writerWithDefaultPrettyPrinter().writeValueAsString(evidence);
            String note="Mode: "+diagnosis.mode()+"\nAdvisory only; the original test remains FAILED.\n\n"+diagnosis.guidance();
            Files.writeString(dir.resolve("metadata.json"),metadata);
            Files.writeString(dir.resolve("triage.txt"),note);
            Allure.addAttachment("Sanitized failure metadata","application/json",metadata,".json");
            Allure.addAttachment("AI / offline failure triage","text/plain",note,".txt");
            if(DriverFactory.maybe() instanceof TakesScreenshot camera){
                try {
                    byte[] png=camera.getScreenshotAs(OutputType.BYTES);
                    Files.write(dir.resolve("screenshot.png"),png);
                    Allure.addAttachment("Local screenshot","image/png",new ByteArrayInputStream(png),".png");
                }catch(Exception ex){Files.writeString(dir.resolve("screenshot-unavailable.txt"),ex.getClass().getSimpleName());}
            }
        }catch(Exception e){System.err.println("Failure evidence could not be collected: "+e.getClass().getSimpleName());}
    }
}
