# Cucumber BDD + TestNG: interview walkthrough

The BDD layer is executable acceptance coverage, not just prose. The native TestNG suite continues to cover UI/API tests, AI integration unit checks and performance gates; `-Pbdd` runs the business-facing Gherkin suite. The shared implementation avoids duplicate browser/API/database utility layers.

## BDD architecture

```mermaid
flowchart TD
  F[Feature files and Examples] --> R[Cucumber-TestNG runner]
  R --> DP[Parallel TestNG data provider]
  DP --> H[Tagged Cucumber hooks]
  H --> C[PicoContainer scenario context]
  C --> U[Shop steps → Page Object → Selenium]
  C --> A[Order steps → REST Assured + JDBC]
  U --> S[Isolated DemoStore / H2]
  A --> S
  E[Step failure event] --> T[After hook: screenshot + sanitized AI advice]
  T --> P[Cucumber HTML / JSON / JUnit + Allure]
```

**Why BDD?** Product, QA and developers can read a shared specification. Gherkin scenarios describe business behavior and precise outcomes; step definitions translate that language into code. Page objects manage UI interactions only. API and JDBC clients remain reusable. Screenshots and advisory AI output explain a failing scenario rather than changing its verdict.

**Why TestNG?** `AbstractTestNGCucumberTests` exposes one invocation per Gherkin scenario or Examples row. Its overridden `@DataProvider(parallel=true)` runs scenarios across three workers from the TestNG suite XML. A one-thread serial suite supports Safari.

**Why PicoContainer?** Every scenario gets distinct injected state (its own DemoStore, H2 database, request IDs, responses and order correlation ID), preventing parallel scenarios from corrupting one another. The shared DriverFactory uses ThreadLocal for browser isolation and always removes sessions. API-only scenarios do not launch a browser. All test data is synthetic.

**What is the AI design?** A Cucumber event listener captures the first actual failed step/hook exception. The after hook captures a local screenshot before teardown, builds metadata using the same allowlist as the native TestNG listener, and runs rule-based or optional real LLM diagnosis. The failure and non-zero exit remain intact. No automatic locator healing or retry.

## Coverage — 16 default scenario invocations

| Feature | Scenario variants | Coverage |
|---|---:|---|
| checkout.feature | 1 | multi-item UI/API/SQL reconciliation using DataTables |
| checkout.feature | 3 | search Scenario Outline with Examples |
| checkout.feature | 1 | sold-out state, quantity edit, empty cart |
| checkout.feature | 1 | invalid email without losing items |
| checkout.feature | 1 | responsive mobile checkout |
| order_api.feature | 1 | catalog and inventory contract |
| order_api.feature | 1 | order contract and persisted total/lines |
| order_api.feature | 4 | invalid orders Scenario Outline with Examples |
| order_api.feature | 1 | atomic mixed-cart rejection |
| order_api.feature | 1 | unknown order, HTTP 404 |
| order_api.feature | 1 | concurrent idempotency and conflicting payload |
| failure_demo.feature | 1 (excluded) | intentional failure and evidence demo |

The nominal suite has seven UI and nine browser-free API scenario invocations. The flagship UI scenario carries API/DB tags because it crosses all three layers; filter `@api and not @ui and not @demo` for a strictly browser-free run. Tags also support smoke, regression, contract, negative, mobile, database and concurrency selections.

## Run and report

```bash
mvn clean test -Pbdd
mvn clean test -Pbdd -Dcucumber.filter.tags="@smoke and not @demo"
mvn clean test -Pbdd -Dcucumber.filter.tags="@api and not @ui and not @demo"
mvn clean test -Pbdd -Dbrowser=firefox
mvn allure:report
```

Open `target/cucumber/report.html` and `target/surefire-reports/emailable-report.html`. Cucumber writes structured JSON and JUnit XML, and a rerun file that identifies failed scenario locations. Allure TestNG reports the runner invocations (the detailed step-by-step report is Cucumber HTML). CI uploads all these results. No online report publication is configured.

For a real red-run demo, execute:

```bash
mvn clean test -Pbdd -Dcucumber.filter.tags="@demo"
```

It must exit non-zero because the expected total is deliberately wrong. The after hook writes screenshot/metadata/triage evidence under `target/failure-evidence` and attaches it to Cucumber and Allure.

## Resume-friendly description

- Implemented a hybrid Java Selenium/Cucumber BDD and TestNG automation framework using Gherkin Features, Scenario Outlines, Examples, DataTables, reusable step definitions, tagged hooks, and PicoContainer dependency injection for parallel, scenario-isolated execution.
- Automated business acceptance scenarios across UI, API and SQL layers, with order correlation, JSON Schema validation, transactional integrity and concurrent idempotency checks.
- Integrated Cucumber report artifacts, TestNG/Allure evidence, Jenkins, GitHub Actions and optional AI-assisted failure triage that preserves the original failed verdict.

Technical interview: be prepared to explain the difference between Gherkin (language), Cucumber (BDD execution engine) and TestNG (test runner/orchestrator), and demonstrate a genuine red run and a genuine green run.
