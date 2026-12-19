package com.commerceiq.tests;

import com.commerceiq.ai.*;
import com.sun.net.httpserver.HttpServer;
import org.testng.annotations.Test;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import static org.testng.Assert.*;

public final class AiTriageTest {
    @Test(groups={"ai","unit"})
    public void noSecretsOrRawExceptionMessagesInEvidence() {
        FailureEvidence e=FailureEvidence.from("checkout","chrome",new AssertionError("password=hunter2; user@domain.test"));
        assertEquals(e.category(),"ASSERTION");
        assertFalse(e.toString().contains("hunter2"));assertFalse(e.toString().contains("domain.test"));
        var d=new FailureTriage(false,URI.create("https://example.test"),"","").diagnose(e);
        assertEquals(d.mode(),"OFFLINE_RULES");assertTrue(d.guidance().contains("business rule"));
    }
    @Test(groups={"ai","unit"})
    public void optionalLLMIntegrationUsesAllowlistedMetadataAndReturnsAdvice() throws Exception {
        HttpServer stub=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        AtomicReference<String> request=new AtomicReference<>(), auth=new AtomicReference<>();
        stub.createContext("/chat",ex->{
            request.set(new String(ex.getRequestBody().readAllBytes(),StandardCharsets.UTF_8));
            auth.set(ex.getRequestHeaders().getFirst("Authorization"));
            byte[] response="{\"choices\":[{\"message\":{\"content\":\"Inspect test evidence and confirm expected totals.\"}}]}".getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().set("Content-Type","application/json");
            ex.sendResponseHeaders(200,response.length);
            ex.getResponseBody().write(response);ex.close();
        });stub.start();
        try{
            var triage=new FailureTriage(true,URI.create("http://127.0.0.1:"+stub.getAddress().getPort()+"/chat"),"mock-key","mock-model");
            var diagnosis=triage.diagnose(FailureEvidence.from("checkout","chrome",new AssertionError("never-send-secret")));
            assertEquals(diagnosis.mode(),"LLM_ADVISORY");
            assertTrue(diagnosis.guidance().contains("expected totals"));
            assertEquals(auth.get(),"Bearer mock-key");
            assertTrue(request.get().contains("ASSERTION"));assertFalse(request.get().contains("never-send-secret"));assertFalse(request.get().contains("mock-key"));
        }finally{stub.stop(0);}
    }
    @Test(groups={"ai","unit"})
    public void unavailableLLMDoesNotBreakFallback() throws Exception {
        HttpServer stub=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        stub.createContext("/chat",ex->{ex.sendResponseHeaders(503,-1);ex.close();});stub.start();
        try{
            var d=new FailureTriage(true,URI.create("http://127.0.0.1:"+stub.getAddress().getPort()+"/chat"),"mock-key","mock-model")
                .diagnose(FailureEvidence.from("checkout","chrome",new AssertionError("example")));
            assertEquals(d.mode(),"OFFLINE_AI_UNAVAILABLE");
            assertTrue(d.guidance().contains("503"));
        }finally{stub.stop(0);}
    }
}
