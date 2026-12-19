package com.commerceiq.api;

import java.sql.*;
import java.util.*;
import static org.testng.Assert.*;

public record OrderRepository(String url) {
    public record OrderRow(String status,int total,String email) {}
    public record ItemRow(int quantity,int unitCents) {}
    private Connection connect() throws SQLException { return DriverManager.getConnection(url,"sa",""); }
    public OrderRow order(String id) throws SQLException {
        try(Connection c=connect(); PreparedStatement p=c.prepareStatement("SELECT status,total_cents,email FROM orders WHERE id=?")){
            p.setString(1,id); try(ResultSet r=p.executeQuery()){
                assertTrue(r.next(),"Order must exist in DB");
                return new OrderRow(r.getString(1),r.getInt(2),r.getString(3));
            }
        }
    }
    public Map<String,ItemRow> items(String id) throws SQLException {
        Map<String,ItemRow> out=new TreeMap<>();
        try(Connection c=connect(); PreparedStatement p=c.prepareStatement("SELECT sku,quantity,unit_cents FROM order_items WHERE order_id=?")){
            p.setString(1,id); try(ResultSet r=p.executeQuery()){
                while(r.next()) out.put(r.getString(1),new ItemRow(r.getInt(2),r.getInt(3)));
            }
        }
        return out;
    }
    public int countByRequest(String key) throws SQLException {
        try(Connection c=connect(); PreparedStatement p=c.prepareStatement("SELECT COUNT(*) FROM orders WHERE request_id=?")){
            p.setString(1,key); try(ResultSet r=p.executeQuery()){r.next(); return r.getInt(1);}
        }
    }
}
