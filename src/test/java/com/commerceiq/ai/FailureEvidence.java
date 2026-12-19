package com.commerceiq.ai;

import java.util.*;

/** Explicit allowlist: no exception messages, test data, DOM, URLs, secrets or screenshots leave the runner. */
public record FailureEvidence(String test, String browser, String category, String exceptionType, List<String> projectFrames) {
    public static FailureEvidence from(String test,String browser,Throwable error) {
        List<String> frames=error==null?List.of():Arrays.stream(error.getStackTrace())
            .filter(f->f.getClassName().startsWith("com.commerceiq."))
            .limit(6).map(f->safe(f.getClassName()+"."+f.getMethodName()+":"+f.getLineNumber())).toList();
        String kind="UNKNOWN", type="Unknown";
        if(error!=null){
            type=safe(error.getClass().getSimpleName());
            kind=classify(error);
        }
        return new FailureEvidence(safe(test),safe(browser),kind,type,frames);
    }
    private static String classify(Throwable error){
        Set<String> seen=new HashSet<>();
        for(Throwable t=error;t!=null && seen.size()<10;t=t.getCause()){
            String type=t.getClass().getSimpleName(); if(!seen.add(type)) break;
            if(type.equals("SessionNotCreatedException")||type.equals("NoSuchDriverException")||type.equals("UnreachableBrowserException")) return "BROWSER_INFRA";
            if(type.equals("TimeoutException")||type.equals("NoSuchElementException")||type.equals("StaleElementReferenceException")) return "UI_TIMING_OR_LOCATOR";
            if(t instanceof java.sql.SQLException) return "DATABASE";
            if(t instanceof AssertionError) return "ASSERTION";
            if(t instanceof java.net.ConnectException || t instanceof java.net.SocketTimeoutException) return "NETWORK";
        }
        return "UNKNOWN";
    }
    private static String safe(String s){
        if(s==null) return "unknown";
        String sanitized=s.replaceAll("[^A-Za-z0-9_.$:-]","_");
        return sanitized.substring(0,Math.min(180,sanitized.length()));
    }
}
