package com.commerceiq.api;

import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import java.util.*;
import static io.restassured.RestAssured.given;
import static io.restassured.http.ContentType.JSON;

public record OrdersApi(String baseUrl) {
    private RequestSpecification request(){ return given().baseUri(baseUrl).contentType(JSON).accept(JSON); }
    public Response products(){ return request().get("/api/products"); }
    public Response submit(Map<String,Object> order){ return request().body(order).post("/api/orders"); }
    public Response order(String id){ return request().pathParam("id",id).get("/api/orders/{id}"); }
    public static Map<String,Object> line(String sku,int quantity){ return Map.of("sku",sku,"quantity",quantity); }
    @SafeVarargs public static Map<String,Object> payload(String key,String email,Map<String,Object>... items){
        return Map.of("requestId",key,"email",email,"items",List.of(items));
    }
    public static String key(){ return UUID.randomUUID().toString(); }
    public static String email(){ return "qa+"+UUID.randomUUID()+"@example.test"; }
}
