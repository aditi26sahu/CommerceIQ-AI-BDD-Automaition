package com.commerceiq.store;

import com.fasterxml.jackson.databind.*;
import com.sun.net.httpserver.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.Pattern;

/** Local, deliberately small system under test. All checkout writes are transactional. */
public final class DemoStore implements AutoCloseable {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final Pattern KEY = Pattern.compile("[A-Za-z0-9_-]{1,100}");
    private final String jdbcUrl;
    private final HttpServer server;
    private final ExecutorService workers = Executors.newFixedThreadPool(12);

    public DemoStore(int port, String host) throws IOException, SQLException {
        jdbcUrl = "jdbc:h2:mem:shop_" + UUID.randomUUID().toString().replace("-", "") + ";DB_CLOSE_DELAY=-1";
        seed();
        server = HttpServer.create(new InetSocketAddress(host, port), 0);
        server.createContext("/", this::handle);
        server.setExecutor(workers);
        server.start();
    }
    public String jdbcUrl() { return jdbcUrl; }
    public int port() { return server.getAddress().getPort(); }

    private void seed() throws SQLException {
        try (Connection c = DriverManager.getConnection(jdbcUrl, "sa", ""); Statement s = c.createStatement()) {
            s.execute("CREATE TABLE products(sku VARCHAR(40) PRIMARY KEY, name VARCHAR(120), category VARCHAR(40), price_cents INT CHECK(price_cents>=0), stock INT CHECK(stock>=0))");
            s.execute("CREATE TABLE orders(id VARCHAR(40) PRIMARY KEY, request_id VARCHAR(100) UNIQUE NOT NULL, fingerprint VARCHAR(1000) NOT NULL, email VARCHAR(200), total_cents INT, status VARCHAR(20))");
            s.execute("CREATE TABLE order_items(order_id VARCHAR(40) REFERENCES orders(id), sku VARCHAR(40) REFERENCES products(sku), quantity INT, unit_cents INT, PRIMARY KEY(order_id,sku))");
            s.execute("INSERT INTO products VALUES ('BAG','Canvas travel bag','Travel',499900,10000),('MUG','Insulated mug','Home',129900,10000),('KEY','Mechanical keyboard','Tech',699900,10000),('SOLD','Limited headphones','Tech',899900,0)");
        }
    }

    private void handle(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath(), method = ex.getRequestMethod();
        try {
            if (method.equals("GET") && path.equals("/")) {
                try (InputStream in = DemoStore.class.getResourceAsStream("/store/index.html")) {
                    byte[] bytes = Objects.requireNonNull(in).readAllBytes();
                    ex.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
                    ex.getResponseHeaders().set("Cache-Control", "no-store");
                    ex.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
                    ex.sendResponseHeaders(200, bytes.length);
                    ex.getResponseBody().write(bytes);
                }
            } else if (method.equals("GET") && path.equals("/health")) {
                json(ex, 200, Map.of("status", "UP"));
            } else if (method.equals("GET") && path.equals("/api/products")) {
                json(ex, 200, products());
            } else if (method.equals("POST") && path.equals("/api/orders")) {
                byte[] bytes = ex.getRequestBody().readNBytes(16385);
                if (bytes.length > 16384) throw new ShopError(413, "REQUEST_TOO_LARGE");
                JsonNode payload;
                try { payload = JSON.readTree(bytes); } catch (IOException e) { throw new ShopError(400, "INVALID_JSON"); }
                CheckoutResult order = checkout(payload);
                json(ex, order.created() ? 201 : 200, order.body());
            } else if (method.equals("GET") && path.startsWith("/api/orders/")) {
                try (Connection c = DriverManager.getConnection(jdbcUrl, "sa", "")) {
                    json(ex, 200, order(c, path.substring("/api/orders/".length())));
                }
            } else json(ex, 404, Map.of("error", "NOT_FOUND"));
        } catch (ShopError e) {
            json(ex, e.status, Map.of("error", e.getMessage()));
        } catch (Exception e) {
            System.err.println("Store error: " + e.getClass().getSimpleName());
            json(ex, 500, Map.of("error", "INTERNAL_ERROR"));
        } finally { ex.close(); }
    }
    private static void json(HttpExchange ex, int status, Object data) throws IOException {
        byte[] bytes = JSON.writeValueAsBytes(data);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(status, bytes.length);
        ex.getResponseBody().write(bytes);
    }
    private List<Map<String,Object>> products() throws SQLException {
        List<Map<String,Object>> out = new ArrayList<>();
        try (Connection c = DriverManager.getConnection(jdbcUrl, "sa", "");
             Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT * FROM products ORDER BY sku")) {
            while (r.next()) out.add(Map.of("sku",r.getString("sku"),"name",r.getString("name"),"category",r.getString("category"),
                    "priceCents",r.getInt("price_cents"),"stock",r.getInt("stock")));
        }
        return out;
    }
    private record CheckoutResult(boolean created, Map<String,Object> body) {}
    /** Serialize checkout within this single-instance demo; database constraints are the second line of defense. */
    private synchronized CheckoutResult checkout(JsonNode p) throws SQLException, ShopError {
        if (p == null || !p.isObject()) throw new ShopError(400, "INVALID_ORDER");
        String key = p.path("requestId").asText(""), email = p.path("email").asText("");
        if (!KEY.matcher(key).matches() || email.length() > 200 || !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) throw new ShopError(400, "INVALID_CUSTOMER");
        JsonNode lines = p.path("items");
        if (!lines.isArray() || lines.isEmpty() || lines.size() > 10) throw new ShopError(400, "INVALID_CART");
        TreeMap<String,Integer> cart = new TreeMap<>();
        for (JsonNode line : lines) {
            String sku = line.path("sku").asText("");
            JsonNode quantity = line.path("quantity");
            if (!KEY.matcher(sku).matches() || !quantity.isIntegralNumber() || !quantity.canConvertToInt()
                    || quantity.asInt() < 1 || quantity.asInt() > 5 || cart.put(sku, quantity.asInt()) != null) throw new ShopError(400, "INVALID_CART");
        }
        String fingerprint = email + "|" + cart;
        try (Connection c = DriverManager.getConnection(jdbcUrl,"sa","")) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement("SELECT id,fingerprint FROM orders WHERE request_id=?")) {
                    ps.setString(1,key);
                    try (ResultSet r = ps.executeQuery()) {
                        if (r.next()) {
                            if (!fingerprint.equals(r.getString(2))) throw new ShopError(409, "IDEMPOTENCY_CONFLICT");
                            Map<String,Object> existing = order(c,r.getString(1));
                            c.commit();
                            return new CheckoutResult(false, existing);
                        }
                    }
                }
                Map<String,Integer> prices = new TreeMap<>();
                int total = 0;
                for (var line : cart.entrySet()) {
                    try (PreparedStatement ps = c.prepareStatement("SELECT price_cents,stock FROM products WHERE sku=? FOR UPDATE")) {
                        ps.setString(1,line.getKey());
                        try (ResultSet r = ps.executeQuery()) {
                            if (!r.next()) throw new ShopError(400,"UNKNOWN_SKU");
                            if (r.getInt(2) < line.getValue()) throw new ShopError(409,"OUT_OF_STOCK");
                            prices.put(line.getKey(),r.getInt(1));
                            total = Math.addExact(total, Math.multiplyExact(r.getInt(1),line.getValue()));
                        }
                    }
                }
                String id = UUID.randomUUID().toString();
                try (PreparedStatement ps = c.prepareStatement("INSERT INTO orders VALUES (?,?,?,?,?,?)")) {
                    ps.setString(1,id); ps.setString(2,key); ps.setString(3,fingerprint); ps.setString(4,email); ps.setInt(5,total); ps.setString(6,"CONFIRMED"); ps.executeUpdate();
                }
                for (var line : cart.entrySet()) {
                    try (PreparedStatement ps = c.prepareStatement("UPDATE products SET stock=stock-? WHERE sku=? AND stock>=?")) {
                        ps.setInt(1,line.getValue()); ps.setString(2,line.getKey()); ps.setInt(3,line.getValue());
                        if (ps.executeUpdate()!=1) throw new ShopError(409,"OUT_OF_STOCK");
                    }
                    try (PreparedStatement ps = c.prepareStatement("INSERT INTO order_items VALUES (?,?,?,?)")) {
                        ps.setString(1,id); ps.setString(2,line.getKey()); ps.setInt(3,line.getValue()); ps.setInt(4,prices.get(line.getKey())); ps.executeUpdate();
                    }
                }
                Map<String,Object> saved = order(c,id);
                c.commit();
                return new CheckoutResult(true,saved);
            } catch (SQLException | ShopError | RuntimeException e) { c.rollback(); throw e; }
        }
    }
    private Map<String,Object> order(Connection c,String id) throws SQLException, ShopError {
        try (PreparedStatement ps = c.prepareStatement("SELECT id,request_id,email,total_cents,status FROM orders WHERE id=?")) {
            ps.setString(1,id);
            try (ResultSet r = ps.executeQuery()) {
                if (!r.next()) throw new ShopError(404,"ORDER_NOT_FOUND");
                List<Map<String,Object>> items = new ArrayList<>();
                try (PreparedStatement lines = c.prepareStatement("SELECT sku,quantity,unit_cents FROM order_items WHERE order_id=? ORDER BY sku")) {
                    lines.setString(1,id);
                    try (ResultSet i = lines.executeQuery()) {
                        while (i.next()) items.add(Map.of("sku",i.getString(1),"quantity",i.getInt(2),"unitCents",i.getInt(3)));
                    }
                }
                return Map.of("id",r.getString(1),"requestId",r.getString(2),"email",r.getString(3),"totalCents",r.getInt(4),"status",r.getString(5),"items",items);
            }
        }
    }
    private static final class ShopError extends Exception {
        final int status;
        ShopError(int status,String message) { super(message); this.status=status; }
    }
    @Override public void close() {
        server.stop(0); workers.shutdownNow();
        try (Connection c = DriverManager.getConnection(jdbcUrl,"sa",""); Statement s=c.createStatement()) { s.execute("SHUTDOWN"); }
        catch(SQLException ignored) {}
    }
    public static void main(String[] args) throws Exception {
        try (DemoStore s = new DemoStore(Integer.getInteger("store.port",8080),System.getProperty("store.host","127.0.0.1"))) {
            System.out.println("Demo store ready on port "+s.port()+" (synthetic data only)");
            new CountDownLatch(1).await();
        }
    }
}
