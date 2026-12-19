# CommerceIQ — AI-Assisted E-commerce Quality Engineering

> Portfolio-grade SDET project | Selenium 4 + Java 17 + Cucumber BDD + TestNG | UI • API • SQL • AI • CI/CD • Performance

CommerceIQ is a **runnable quality engineering repository**, not a collection of Selenium scripts. It ships with an original sandbox e-commerce application and an isolated H2 database, so you can reproduce the entire checkout journey without relying on an unstable public demo site or using real credentials, shoppers or payments.

The flagship scenario proves a single business transaction across three layers: a Selenium checkout creates an order, REST Assured retrieves that order by its correlation ID, and JDBC checks the persisted order and line items. The same repository tests negative paths, concurrent duplicate requests and latency budgets. AI provides *advisory* failure diagnosis rather than hiding defects.

## Quick start (Windows, macOS or Linux)

**Prerequisites:** full JDK 17 or newer (not just a JRE), Maven 3.9+, a supported installed browser for UI tests, and network access the first time Maven/Selenium Manager downloads dependencies and drivers. No external database or application is required.

1. Extract the ZIP. Open the **CommerceIQ** directory (the one containing `pom.xml`) in IntelliJ IDEA as a Maven project.
2. In the terminal, check `java -version`, `javac -version`, and `mvn -version`. Ensure Maven points to your JDK.
3. Start with the browser-free tests, then run the Cucumber BDD regression (recommended portfolio demo). The original native TestNG suite remains available.

```bash
mvn clean test -Papi
mvn clean test -Pbdd -Dbrowser=chrome -Dheadless=true
mvn allure:report
```

Open `target/surefire-reports/emailable-report.html` for a built-in TestNG report. When the Allure Maven goal completes, open `target/site/allure-maven-plugin/index.html`, or use `mvn allure:serve` for a temporary local report server. CI uploads the raw Allure results and evidence as build artifacts.

### Cucumber BDD + TestNG (new)

The BDD edition uses executable Gherkin features, reusable step definitions, a TestNG runner with parallel scenario data providers, scenario-scoped PicoContainer dependency injection, and tagged hooks. It shares the original Selenium page objects, REST Assured client, JDBC repository, store and advisory AI triage. Native TestNG unit/regression/performance suites are retained.

Example from the checkout feature:

```gherkin
@smoke @e2e @api @db
Scenario: Confirm a multi-item checkout across UI, API and SQL
  When the shopper adds these items to the cart:
    | sku | quantity |
    | BAG | 1        |
    | MUG | 2        |
  Then the cart total is 759700 minor units
  When the shopper checks out with a generated email
  Then the storefront confirms the order
  When the order API retrieves the confirmed order
  Then the API returns HTTP 200
  And the order matches its JSON schema and totals 759700 minor units
  And the database stores a confirmed order totaling 759700 minor units
```

The full feature has additional assertions. The BDD profile reports to `target/cucumber/report.html`, `cucumber.json`, `cucumber.xml`, and `rerun.txt` (failed scenario references for investigation, **not automatic retries**). The TestNG Allure adapter also reports BDD runner invocations, with attached failure evidence.

| BDD execution | Command |
|---|---|
| Complete BDD suite | `mvn clean test -Pbdd` |
| Smoke scenarios | `mvn clean test -Pbdd -Dcucumber.filter.tags="@smoke and not @demo"` |
| Browser-free API + DB | `mvn clean test -Pbdd -Dcucumber.filter.tags="@api and not @ui and not @demo"` |
| UI BDD in Firefox | `mvn clean test -Pbdd -Dbrowser=firefox -Dcucumber.filter.tags="@ui and not @demo"` |
| Safari (serial, macOS) | `mvn clean test -Pbdd -Dsuite=src/test/resources/bdd-serial.xml -Dbrowser=safari -Dheadless=false` |
| Deliberate red AI demo | `mvn clean test -Pbdd -Dcucumber.filter.tags="@demo"` |

The deliberately failing demo is excluded by default. To opt into live AI, add `-Dai.enabled=true` with the documented API credentials. See [BDD guide](docs/BDD_GUIDE.md) for architecture and scenario coverage.

### Run configurations

| Purpose | Command |
|---|---|
| All UI + API + DB + AI unit tests | `mvn clean test` |
| No browser needed | `mvn clean test -Papi` |
| UI only, visible Chrome | `mvn clean test -Pui -Dbrowser=chrome -Dheadless=false` |
| Firefox | `mvn clean test -Pui -Dbrowser=firefox` |
| Edge | `mvn clean test -Pui -Dbrowser=edge` |
| Chrome + Firefox, concurrent browser suites | `mvn clean test -Pcross-browser` |
| Safari (macOS only; serial, headed) | `mvn clean test -Dsuite=src/test/resources/safari.xml -Dheadless=false` |
| Latency gate | `mvn clean test -Pperformance -Dperf.p95.ms=1500` |
| Intentional failing test for demo | `mvn clean test -Dsuite=src/test/resources/demo-failure.xml` |

Each native TestNG quality suite starts an independent HTTP server on a free port with a newly seeded in-memory H2 database. It stops the server and closes the DB at suite completion. BDD creates and closes its own isolated fixture per scenario instead. All test data is synthetic. Browser sessions are one per test invocation, held in ThreadLocal and released in an always-run teardown.

For Safari, enable **Develop → Allow Remote Automation** on your Mac and configure the system Safari driver as required. Safari does not support headless mode in this framework. Chrome/Edge mobile uses Chromium device emulation; Firefox/Safari use a narrow desktop window, so these are responsive web checks, **not real-device testing**.

If Chrome is installed at a nonstandard location, add `-Dchrome.binary=/absolute/path/to/chrome`; if using a preinstalled matching driver, supply `-Dwebdriver.chrome.driver=/absolute/path/to/chromedriver`. For a custom Firefox installation, use `-Dfirefox.binary=/absolute/path/to/firefox` and optionally `-Dwebdriver.gecko.driver=/absolute/path/to/geckodriver`. Selenium Manager normally handles the driver. The optional `-Dchrome.no.sandbox=true` is for an isolated environment that cannot launch the browser sandbox; do not enable it for normal use.

### Explore the sandbox manually

In one terminal, start the demo application:

```bash
mvn compile exec:java -Dstore.port=8080
```

Visit `http://127.0.0.1:8080`. Search products, change the cart, and checkout using a synthetic address such as `qa@example.test`. The app has no real payment integration. Stop with Ctrl+C. The Python script and JMeter plan below use this standalone server; normal TestNG suites start their own independent fixture.

## Architecture

```mermaid
flowchart LR
  X[Gherkin Features] --> Y[Cucumber runner + PicoContext]
  Y --> A[TestNG suite / data providers]
  A --> B[ThreadLocal DriverFactory]
  A --> C[REST Assured client]
  A --> D[JDBC read assertions]
  B --> E[Page Object: ShopPage]
  E --> F[Browser / Selenium Grid]
  F --> G[Local CommerceIQ store]
  C --> G
  G --> H[(H2 transactional orders)]
  D --> H
  A --> I[Failure listener]
  I --> J[Local screenshot + metadata]
  I --> K[Offline triage / optional LLM]
  J --> L[Allure + CI artifacts]
  K --> L
```

```text
CommerceIQ/
├── pom.xml
├── Jenkinsfile
├── docker-compose.yml
├── .github/workflows/quality.yml
├── src/main/
│   ├── java/com/commerceiq/store/DemoStore.java
│   └── resources/store/index.html
├── src/test/java/com/commerceiq/
│   ├── bdd/     # runner, hooks, isolated scenario context and reusable steps
│   ├── core/    # lifecycle, configuration, thread-local drivers, failure evidence
│   ├── pages/   # Page Object Model with explicit waits and semantic test IDs
│   ├── api/     # REST client and typed JDBC repository
│   ├── ai/      # sanitized evidence, rules and optional LLM adapter
│   └── tests/   # checkout, contracts, concurrency, AI and performance
├── src/test/resources/     # Gherkin features, TestNG suites + JSON Schema
├── performance/catalog.jmx
├── scripts/    # JMeter launcher and gate
└── docs/       # test cases, interview walkthrough, verification
```

### What makes this advanced?

| Area | Concrete implementation |
|---|---|
| Selenium 4 + TestNG | Typed browser factory; ThreadLocal sessions; parameterization and parallel suites/data providers |
| Page Object Model | Encapsulated selectors and interaction methods; explicit waits, no blanket sleeps |
| Core e-commerce | Search, stock state, quantity changes, rounding-safe integer minor-unit totals, invalid email, checkout |
| Full-stack quality | UI order confirmation correlated to independently retrieved API and SQL records |
| API contracts | REST Assured response schema, HTTP status, business rules and rejected writes |
| Concurrency | Two simultaneous checkout requests with one idempotency key produce one order; changed payload is rejected |
| Mobile | Chromium mobile emulation and narrow viewport checks for other browsers |
| Cross-browser | Local Chrome, Firefox, Edge and Safari options, plus Grid topology |
| Database integrity | Transactional checkout, prepared JDBC queries, order/line reconciliation and no rejected records |
| Reporting & diagnostics | Allure results, TestNG reports, failure screenshot and sanitized metadata |
| AI-assisted triage | Real optional chat-completions integration, deterministic fallback, mocked contract tests, no automatic assertion changes |
| CI/CD | Jenkins pipeline + GitHub Actions, stage gates and archived evidence |
| Performance | Bounded concurrent catalog test with p95 budget + JMeter load plan and CSV gate |

## Why the end-to-end check matters

The UI can show a confirmation while a backend record is wrong. The checkout test independently calculates an expected cart total, verifies its UI display, completes checkout, obtains the unique order ID, retrieves the API representation and checks SQL order/line-item values. A disagreement at any layer fails the test.

The concurrency test uses two independent HTTP requests released from a latch with the same idempotency key. Exactly one request must create the order (201), the other receives the same order (200), and SQL must show exactly one saved order. Reusing that key with changed items must return 409. This is deliberate coverage of double-click/retry risk.

## AI-powered failure intelligence

Default mode requires **no API key and no model**. On a real failure, the listener creates:

- `target/failure-evidence/<test>-<uuid>/metadata.json` — test name, browser/category, exception class and limited project stack frames.
- `triage.txt` — suggested diagnostic checks and the actual mode.
- `screenshot.png` when a live browser supports screenshots (local attachment, not sent to the model).

Optionally configure a compatible chat-completions provider. In your shell or CI secret manager set `AI_API_KEY`, `AI_MODEL` (your authorized model), and optionally `AI_CHAT_ENDPOINT` (default: `https://api.openai.com/v1/chat/completions`). Then run:

```bash
mvn clean test -Dsuite=src/test/resources/demo-failure.xml -Dai.enabled=true
```

The demonstration intentionally asserts a wrong cart total, so **a red test and non-zero Maven exit are expected**. Run without `-Dai.enabled=true` to see offline diagnostics. The AI feature is operational only for failures and only when enabled with credentials. Do not paste your real key into the code, a Git commit, or a report. Provider usage may incur cost. The local mock tests verify the request/response shape, omission of raw exception messages and fallback after provider failure without using an external service.

The LLM receives allowlisted metadata only; raw error messages, screenshots, DOM, addresses, order IDs and secrets are not included in its request body. It does not execute returned text. The model can be wrong or uncertain, so use its output as a starting point and verify the local evidence. No automatic self-healing or retry marks a broken test green.

## Selenium Grid (optional)

With Docker and Compose installed, start the supplied local hub and nodes. Wait until Grid shows Chrome and Firefox nodes at `http://127.0.0.1:4444/ui`.

```bash
docker compose up -d
mvn clean test -Pcross-browser -Dgrid.url=http://127.0.0.1:4444 -Dstore.host=0.0.0.0 -Dstore.publicHost=host.docker.internal
docker compose down
```

The Java process starts the synthetic fixture locally; the container browsers access it via the host gateway. Restrict your firewall to a trusted local network; binding the fixture to all interfaces is needed for this topology, not for normal tests. On Linux the Compose file adds host-gateway entries. On other Grid hosts, use a reachable host/IP in `store.publicHost`. The included Docker Grid has Chrome and Firefox nodes; Edge/Safari can be configured as appropriate nodes separately.

## Performance testing

`mvn clean test -Pperformance` warms the local catalog endpoint and records 120 samples at 8 concurrent virtual clients. It fails for any unsuccessful status or p95 greater than the configurable budget (default 1,500 ms). The CSV summary is archived/attached to Allure.

For an independent JMeter demonstration, install JMeter 5.6.x and Python 3, start the standalone fixture on port 8080 (as above), then in another terminal run:

```bash
bash scripts/run-jmeter.sh
```

Defaults: ten threads x twenty iterations, local catalog only, 3-second ramp-up. `STORE_PORT`, `USERS`, `LOOPS`, and `P95_MS` override the defaults. The script creates a fresh timestamped JTL and HTML dashboard under `target/`, then returns non-zero if there is any failed request or p95 exceeds the budget. On Windows you can use Git Bash, or execute the JMeter CLI and Python gate directly. These are small, local regression gates, **not production capacity claims**.

## CI/CD setup

**Jenkins:** create a Pipeline from SCM for your Git repository. Provide Linux agents labelled `qa-java` (JDK + Maven) and `qa-browser` (JDK + Maven + requested browser(s)). The Jenkinsfile gates API/database/AI unit tests first, then native browser regression, then Cucumber BDD, then optional performance. Even on failed stages it publishes JUnit XML and archives Allure results/evidence. Install the Jenkins Allure plugin if you want a custom report link, or generate Allure locally from downloaded results. AI is disabled in CI by default.

**GitHub:** push this folder as a new repository; the workflow uses a Java 17 Maven runner, native and BDD Chrome/Firefox matrices and a performance job. Check that requested browsers/driver downloads are present on the selected runner. View workflow artifacts for every run and retain actual green run history. Use protected branch checks when you configure your repository.

## Portfolio demo

1. Run `mvn clean test -Papi` and show the contract/concurrency/database results.
2. Run the UI suite in headed mode and show checkout with the generated order ID.
3. Run `mvn clean test -Pperformance` and show the real CSV and threshold.
4. Run the intentional failure demo with offline triage, then (optionally) with configured AI; compare the advisory output.
5. Push to your own GitHub repository and show the real CI results, rather than a static badge.

To explore the actual reference Allure dashboard without rebuilding, serve the included report folder: `python3 -m http.server 8000 --directory docs/evidence/allure-html-report --bind 127.0.0.1`, then open `http://127.0.0.1:8000`.

Read `docs/TEST_CASES.md` for coverage and `docs/INTERVIEW_GUIDE.md` for questions and resume wording. `docs/VERIFICATION.md` records the actual checks performed for this delivery.
