# Recruiter-ready story and interview preparation

**BDD edition:** see [BDD guide](BDD_GUIDE.md) for Cucumber/TestNG, Gherkin, tagged hooks and PicoContainer-specific interview questions and resume wording.

## Suggested repository name and description

**commerceiq-sdet-ai-automation**

Java Selenium 4/TestNG full-stack e-commerce quality engineering: parallel cross-browser UI, REST Assured API contracts, H2 JDBC reconciliation, idempotent checkout concurrency, AI-assisted triage, Allure, Jenkins, GitHub Actions and JMeter.

## Resume project (adapt after running it yourself)

**CommerceIQ | AI-Assisted E-commerce Quality Engineering**  
Java, Selenium WebDriver, TestNG, Maven, REST Assured, JDBC/H2, Allure, Jenkins, GitHub Actions, JMeter

- Built a layered Selenium Java/TestNG framework using Page Object Model, explicit waits, parameterized data and ThreadLocal WebDriver sessions for parallel browser execution.
- Automated end-to-end checkout validation across UI, API and SQL, reconciling order IDs, totals and line items; tested duplicate checkout idempotency, invalid inventory and API response contracts.
- Integrated Allure evidence and optional LLM-assisted failure diagnosis with sanitized inputs and deterministic fallback; kept failures auditable without automatically changing assertions.
- Configured Jenkins and GitHub Actions quality gates with browser matrices, archived test evidence and configurable p95 API latency checks; authored a JMeter load plan for the demo store.

Do not invent savings percentages, coverage percentages, production scale, number of browsers actually passed, years of experience, or time reductions. Update claims with measured results from your own repo. If you used AI to build the initial project, explain how you reviewed, ran, understood and extended it.

## 90-second project pitch

"I wanted to go beyond a UI-only smoke suite, so I built a quality-engineering repository with a local e-commerce system under test. The framework starts an isolated HTTP fixture backed by H2. Selenium tests interact through Page Objects with explicit waits and independent browser sessions. My flagship test completes checkout and reconciles the same order in REST Assured and JDBC. I also cover validation failures and duplicate checkout under concurrent requests, which addresses a practical business risk. The CI design starts with fast API/DB and unit gates, then browser regression, then a bounded latency gate. Test failures produce local screenshots and sanitized metadata. An optional LLM proposes diagnostic checks, with an offline fallback and no automatic changes to the verdict. I can explain the design, run the suite and extend it."

## Technical interview questions and defensible answers

**Why Page Objects rather than putting locators inside each test?**  
Separate interaction implementation from business assertions. Stable test IDs reduce coupling to layout; explicit waits model readiness.

**Why ThreadLocal?**  
TestNG can invoke methods concurrently. ThreadLocal prevents one test from sharing another's browser; always-run teardown removes the value even if quit throws.

**How do you handle flaky tests?**  
Use explicit waits, deterministic local data, bounded parallelism, fresh sessions and evidence. Investigate network, data and locator/timing causes rather than retrying assertion failures blindly.

**How do you ensure data consistency?**  
Calculate expected minor units independently; verify UI total, retrieve the API order by its ID, then compare SQL order and item rows. Query by per-test request key to avoid shared parallel-state assumptions.

**What is idempotency?**  
Repeated equivalent checkout requests with the same key create one logical order. Assert one HTTP 201, one 200, the same order ID and one database row; a different cart for the same key returns 409.

**What's your AI architecture?**  
Allowlisted structured metadata goes into a pluggable HTTP-compatible LLM request only with explicit opt-in and credentials. Model output is advisory, stored in evidence; unavailable model falls back to deterministic rules. Unit/stub tests prove metadata privacy and fallback.

**How does this differ from self-healing selenium?**  
It deliberately does not silently heal a locator. Suggested diagnostics require human review, because blindly swapping elements could make a broken user journey look green.

**Why SQL prepared statements?**  
Avoid concatenating dynamic test values into queries; validate persisted data independently of the UI and API client. Named H2 databases provide isolation.

**What does p95 measure?**  
The nearest-rank 95th percentile of observed end-to-end HTTP request latency in the bounded local sample. It is a regression budget, not a claim about real-world capacity.

**How does the pipeline work?**  
Fast browser-free checks gate expensive UI tests. Browser jobs are parameterized or matrixed; a performance gate runs independently. Archive reports even on failure and keep AI disabled unless intentionally authorized.

## Suggested personal extensions (make the repo your own)

1. Add a discount/coupon feature and tests with boundary data.
2. Add an authentication flow and isolated users.
3. Replace H2 with Testcontainers PostgreSQL and run reconciliation against a production-like database.
4. Add a payment stub and failure/retry contracts.
5. Run the same tests on your actual Windows/macOS browsers and record genuine pipeline history.
6. Refine AI metadata categories based on real failures (never commit secrets or customer data).

