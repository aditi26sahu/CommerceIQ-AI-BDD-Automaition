package com.commerceiq.tests;

import com.commerceiq.core.StoreLifecycle;
import io.qameta.allure.Allure;
import org.testng.ITestContext;
import org.testng.annotations.Test;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.nio.file.*;
import static org.testng.Assert.*;

public final class PerformanceTest {
    @Test(groups={"performance"})
    public void boundedCatalogLoadAndLatencyGate(ITestContext context) throws Exception {
        int users=8, perUser=15;
        HttpClient client=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        HttpRequest req=HttpRequest.newBuilder(URI.create(StoreLifecycle.apiUrl(context)+"/api/products")).timeout(Duration.ofSeconds(10)).GET().build();
        for(int i=0;i<5;i++) assertEquals(client.send(req,HttpResponse.BodyHandlers.discarding()).statusCode(),200);
        ExecutorService pool=Executors.newFixedThreadPool(users);
        List<Long> times=new ArrayList<>(); List<Future<List<Long>>> tasks=new ArrayList<>();
        try{
            for(int i=0;i<users;i++) tasks.add(pool.submit(()->{
                List<Long> userTimes=new ArrayList<>();
                for(int j=0;j<perUser;j++){
                    long start=System.nanoTime();
                    int status=client.send(req,HttpResponse.BodyHandlers.discarding()).statusCode();
                    if(status!=200) throw new AssertionError("Unexpected HTTP "+status);
                    userTimes.add(TimeUnit.NANOSECONDS.toMillis(System.nanoTime()-start));
                }
                return userTimes;
            }));
            for(var task:tasks) times.addAll(task.get(60,TimeUnit.SECONDS));
        }finally{pool.shutdownNow();}
        Collections.sort(times);
        long p95=times.get((int)Math.ceil(times.size()*.95)-1), limit=Long.getLong("perf.p95.ms",1500L);
        String summary="requests,concurrency,p95_ms,max_ms,threshold_ms\n"+times.size()+","+users+","+p95+","+times.get(times.size()-1)+","+limit+"\n";
        Files.createDirectories(Path.of("target","performance"));
        Files.writeString(Path.of("target","performance","summary.csv"),summary);
        Allure.addAttachment("Catalog performance summary","text/csv",summary,".csv");
        assertEquals(times.size(),users*perUser);
        assertTrue(p95<=limit,"p95 "+p95+"ms exceeded budget "+limit+"ms");
    }
}
