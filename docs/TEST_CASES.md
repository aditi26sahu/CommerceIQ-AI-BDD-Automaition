# Coverage inventory and test strategy

Risk-based, synthetic sandbox testing. TestNG counts data-provider rows as separate invocations. The default suite has 19 invocations (7 UI, 9 API/DB and 3 AI tests). The performance suite adds 1 separate test; the intentional-failure suite is explicitly excluded from regression.

| ID | Risk | Scenario | Expected evidence | Layer |
|---|---|---|---|---|
| UI-01 | Critical | Buy BAG x1, MUG x2 | UI total 759700 minor units; API 200/schema/order status; SQL exact line items, total and email; cart cleared | UI/API/DB |
| UI-02a | Medium | Search travel | BAG only | UI |
| UI-02b | Medium | Search uppercase TECH | KEY and SOLD | UI |
| UI-02c | Medium | Search unknown term | Empty catalog result | UI |
| UI-03 | High | Sold-out item and quantity decrement/removal | SOLD cannot be added; exact quantities/totals; empty cart cannot checkout | UI |
| UI-04 | High | Invalid email | Inline error; cart preserved | UI |
| UI-05 | High | Responsive checkout | Narrow viewport, no horizontal overflow, successful order | UI |
| API-01 | High | Read catalog | Four products, known SKU set, SOLD stock 0 | API |
| API-02 | Critical | Valid purchase | 201; server-calculated price; JSON Schema; persisted correct order and item | API/DB |
| API-03a | High | Zero inventory | 409 OUT_OF_STOCK; no order by request key | API/DB |
| API-03b | High | Unknown SKU | 400 UNKNOWN_SKU; no rejected order | API/DB |
| API-03c | High | Quantity zero | 400 INVALID_CART; no rejected order | API/DB |
| API-03d | High | Quantity >5 | 400 INVALID_CART; no rejected order | API/DB |
| API-04 | Critical | Mixed valid and out-of-stock cart | 409; no order persisted | API/DB |
| API-05 | Medium | Missing order ID | 404 ORDER_NOT_FOUND | API |
| API-06 | Critical | Simultaneous identical checkout; changed-payload replay | 201+200, same ID, one SQL order, exact line; changed payload 409 | API/DB/concurrency |
| AI-01 | High | Exception contains sensitive example text | Metadata excludes raw exception details; offline advice works | Unit |
| AI-02 | High | Mock model responds to allowlisted metadata | Advisory returned; mock API key in header, not JSON | Integration stub |
| AI-03 | High | Mock provider returns 503 | Graceful offline fallback, no third-party call | Integration stub |
| PERF-01 | High | 8 concurrent clients x 15 requests | 120 successful responses; p95 budget satisfied; CSV | Performance |
| DEMO-01 | N/A | Deliberately wrong total assertion | Failed test; local evidence and triage | Diagnostic demo |

## Execution and test isolation

- Each suite uses a unique H2 database and dynamic localhost port. Test users and request keys use UUIDs.
- Independent method-level WebDriver instances are isolated using ThreadLocal. Test data and clients are method-scoped.
- TestNG runs bounded parallel methods/data providers; Safari runs serially.
- Tests assert order-scoped SQL state rather than shared global row counts; stock is deliberately seeded generously for concurrent positive cases.
- No automatic retry of assertion failures. A timeout is evidence to investigate, not a reason to weaken the assertion.

## Out of scope / future extensions

Real payments, authentication, third-party shipping, promotions, production rate limits, actual mobile devices, production throughput, comprehensive accessibility audits, multi-tenant security testing and multi-instance DB concurrency are beyond this synthetic fixture. Useful extensions: role-based auth, WireMock payment provider simulations, Testcontainers PostgreSQL, Pact consumer contracts, visual diffs with baselines, and Appium real-device checks. Do not present these roadmap items as completed features.
