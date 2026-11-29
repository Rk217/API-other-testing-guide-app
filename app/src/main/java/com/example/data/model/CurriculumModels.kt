package com.example.data.model

data class QaLesson(
    val id: String,
    val moduleId: String,
    val title: String,
    val durationMinutes: Int,
    val xpReward: Int,
    val summary: String,
    val keyPoints: List<String>,
    val practicalTask: String,
    val targetRoute: String,
    val checkQuestion: String,
    val checkOptions: List<String>,
    val correctOptionIndex: Int
)

data class QaLearningModule(
    val id: String,
    val title: String,
    val subtitle: String,
    val targetRoute: String,
    val lessons: List<QaLesson>
)

data class QaChallenge(
    val id: String,
    val title: String,
    val description: String,
    val type: String, // DAILY or WEEKLY
    val xpReward: Int,
    val targetRoute: String
)

data class QaAchievement(
    val id: String,
    val title: String,
    val description: String,
    val badgeCode: String
)

data class PracticalProjectSpec(
    val id: String,
    val title: String,
    val domain: String,
    val difficulty: String,
    val xpReward: Int,
    val overview: String,
    val requirements: List<String>,
    val testScenarios: List<String>,
    val hiddenDefects: List<String>,
    val recommendedTools: List<String>,
    val assessmentQuestion: String,
    val assessmentOptions: List<String>,
    val assessmentCorrectIndex: Int
)

data class CicdStepAnnotation(
    val stepName: String,
    val yamlSnippet: String,
    val explanation: String
)

data class TestingProcessStep(
    val stepNumber: Int,
    val phase: String,
    val instruction: String,
    val proTip: String
)

data class QaTestingTypeGuide(
    val id: String,
    val name: String,
    val level: String,
    val summary: String,
    val howItWorks: String,
    val stepByStepProcess: List<TestingProcessStep>,
    val exitCriteria: String,
    val exampleScenario: String,
    val toolUsed: String,
    val targetRoute: String,
    val openSelenium: Boolean = false
)

object QaCurriculumCatalog {
    val testingTypes: List<QaTestingTypeGuide> = listOf(
        QaTestingTypeGuide(
            id = "type_manual_functional",
            name = "Manual & Functional Testing",
            level = "Beginner",
            summary = "Verify UI features, forms, and user journeys against requirements without code scripts.",
            howItWorks = "A QA engineer interacts with the live Application Under Test (AUT) like an end user, comparing actual UI behavior, validation messages, and state changes against documented acceptance criteria.",
            stepByStepProcess = listOf(
                TestingProcessStep(1, "Analyze Requirements", "Read the user story and list positive, negative, and boundary scenarios.", "Never test only the 'happy path'—defects hide in empty and invalid inputs."),
                TestingProcessStep(2, "Author Test Case", "Write clear Preconditions, Test Data, numbered Steps, and Expected Result.", "Include exact values like qty = -1 or blank password so anyone can reproduce."),
                TestingProcessStep(3, "Execute Against AUT", "Perform each step on the simulated app and observe actual UI output.", "Test state transitions like password eye-toggle preserving typed text."),
                TestingProcessStep(4, "Record Verdict", "Mark the case PASS, FAIL, or BLOCKED with concrete execution notes.", "Mark BLOCKED only when an upstream blocker prevents running the test."),
                TestingProcessStep(5, "Log Defect Report", "On FAIL, attach a Jira-grade bug report with repro steps and severity.", "Link the failed Test Case ID directly to the Bug Report for traceability.")
            ),
            exitCriteria = "All planned functional cases executed, PASS/FAIL logged, and every failure linked to a defect ticket.",
            exampleScenario = "Check login behavior with valid, invalid, and blank passwords.",
            toolUsed = "Manual Test Runner",
            targetRoute = "manual"
        ),
        QaTestingTypeGuide(
            id = "type_smoke_regression",
            name = "Smoke & Regression Testing",
            level = "Beginner",
            summary = "Smoke confirms critical paths work after a build; Regression ensures new fixes do not break old features.",
            howItWorks = "Smoke testing runs a shallow, fast sanity suite on every new build to confirm basic stability. Regression testing re-runs core test suites across unchanged modules after bug fixes or feature merges.",
            stepByStepProcess = listOf(
                TestingProcessStep(1, "Select Build & Scope", "Identify the new build version and list changed modules plus adjacent risks.", "Keep smoke suites under 15 minutes focusing on launch, auth, and checkout."),
                TestingProcessStep(2, "Run Smoke Gate", "Execute critical-path smoke cases first; reject unstable builds immediately.", "If login or app startup fails smoke, halt deeper testing to save team time."),
                TestingProcessStep(3, "Execute Regression Suite", "Run existing test suites covering impacted and shared workflows.", "Prioritize high-traffic P0/P1 user flows before low-risk UI polish checks."),
                TestingProcessStep(4, "Track Coverage Metrics", "Monitor Passed, Failed, and Blocked percentages inside Test Management.", "Compare pass rate against your release exit threshold (e.g. >= 90%)."),
                TestingProcessStep(5, "Generate Sign-Off Report", "Export the Test Execution Summary and evaluate Go / No-Go readiness.", "Highlight open critical bugs and blocked cases clearly for stakeholders.")
            ),
            exitCriteria = "Smoke suite 100% green and Regression pass rate meets release Quality Gate thresholds.",
            exampleScenario = "Run checkout and login test cases after fixing a cart discount bug.",
            toolUsed = "Test Management & Suites",
            targetRoute = "test_mgmt"
        ),
        QaTestingTypeGuide(
            id = "type_api",
            name = "API & Contract Testing",
            level = "Intermediate",
            summary = "Validate HTTP methods, headers, auth tokens, status codes, response latency, and JSON payloads directly.",
            howItWorks = "An HTTP client sends structured requests (method, URL, query params, headers, auth token, JSON body) directly to backend endpoints, bypassing the UI to assert status codes, latency, and JSON schema contracts.",
            stepByStepProcess = listOf(
                TestingProcessStep(1, "Configure Endpoint & Method", "Choose GET/POST/PUT/PATCH/DELETE and set URL using {{baseUrl}} variables.", "Check query parameters and Content-Type: application/json headers."),
                TestingProcessStep(2, "Set Authorization", "Configure No Auth, Basic, Bearer Token, or API Key for protected routes.", "Verify unauthenticated calls return 401 before testing authorized 200."),
                TestingProcessStep(3, "Craft & Format Body", "Write valid JSON payloads for POST/PUT/PATCH and format syntax.", "Test malformed JSON or missing required fields for proper 400 errors."),
                TestingProcessStep(4, "Write Automated Assertions", "Add checks for status code, valid JSON, key presence, and responseTime < SLA.", "Never rely on HTTP 200 alone—verify expected JSON field types and values."),
                TestingProcessStep(5, "Save & Diff Schema", "Save requests into Collections and compare response against expected JSON contract.", "Export cURL commands to share exact reproducible API calls with backend devs.")
            ),
            exitCriteria = "All positive and 401/400/404 negative contract assertions pass under latency SLA.",
            exampleScenario = "Assert POST /api/auth/login returns 200 + Bearer token and GET /api/orders enforces 401 without token.",
            toolUsed = "API Workbench",
            targetRoute = "api"
        ),
        QaTestingTypeGuide(
            id = "type_selenium",
            name = "Selenium WebDriver Testing",
            level = "Intermediate",
            summary = "Automate browser actions in WebDriver using By.id, By.cssSelector, By.xpath, and WebDriverWait.",
            howItWorks = "Selenium WebDriver translates test commands into W3C WebDriver protocol calls that drive a real browser DOM—locating elements, waiting for visibility/clickability, dispatching user events, and asserting URL or element state.",
            stepByStepProcess = listOf(
                TestingProcessStep(1, "Open Target URL", "Call driver.get(\"...\") to navigate the browser session to the AUT.", "Start each test in a clean session with deterministic test data."),
                TestingProcessStep(2, "Inspect & Choose Locators", "Locate elements using By.id(), By.cssSelector(), or attribute By.xpath().", "Verify locator uniqueness and resilience in the Locator Inspector first."),
                TestingProcessStep(3, "Synchronize with Explicit Waits", "Use WebDriverWait(..., 10) until elements are clickable or visible.", "Never use Thread.sleep()—explicit waits prevent flaky timing failures."),
                TestingProcessStep(4, "Simulate User Actions", "Chain .sendKeys(\"...\") for inputs and .click() for buttons/links.", "Test both valid login redirects and invalid-credential error banners."),
                TestingProcessStep(5, "Assert Resulting State", "Validate outcomes with assertTrue(driver.getCurrentUrl().contains(...)).", "Always assert user-visible state changes rather than assuming clicks worked.")
            ),
            exitCriteria = "All WebDriver steps execute cleanly with resilient locators, explicit waits, and passing assertions.",
            exampleScenario = "Locate #username and #password, click #login-button, and assert driver.getCurrentUrl().contains('dashboard').",
            toolUsed = "Selenium Lab",
            targetRoute = "automation",
            openSelenium = true
        ),
        QaTestingTypeGuide(
            id = "type_automation",
            name = "Modern E2E Automation (Playwright & Cypress)",
            level = "Intermediate",
            summary = "Write fast auto-waiting end-to-end browser scripts using data-testid locators and URL/DOM assertions.",
            howItWorks = "Modern runners like Playwright and Cypress connect directly over browser devtools or in-browser event loops, automatically waiting for elements to become actionable before executing assertions.",
            stepByStepProcess = listOf(
                TestingProcessStep(1, "Navigate & Isolate State", "Use page.goto() or cy.visit() to open the starting route cleanly.", "Keep E2E tests independent so they can run in any order in CI."),
                TestingProcessStep(2, "Prefer TestID Selectors", "Target stable [data-testid='...'] or #id hooks instead of deep CSS paths.", "Check the Locator Resilience Score—aim for 85+ before committing."),
                TestingProcessStep(3, "Drive Flow Interactions", "Use page.fill() / cy.type() and .click() to walk through user journeys.", "Combine search, cart, and login flows into concise smoke suites."),
                TestingProcessStep(4, "Add Web-First Assertions", "Assert URL transitions (toHaveURL) or visible banners (toBeVisible).", "Web-first assertions retry automatically until timeout, eliminating flakes."),
                TestingProcessStep(5, "Debug Broken Selectors", "Read step-by-step trace failures and fix mismatched selectors immediately.", "Save passing scripts to your cloud suite for regression reuse.")
            ),
            exitCriteria = "End-to-end assertions pass reliably across repeated runs with zero brittle positional XPaths.",
            exampleScenario = "Execute await page.fill('#username', 'testuser') and verify /dashboard navigation.",
            toolUsed = "Automation Studio",
            targetRoute = "automation"
        ),
        QaTestingTypeGuide(
            id = "type_bugs",
            name = "Defect Triage & Jira Bug Reporting",
            level = "Beginner",
            summary = "Document defects with deterministic repro steps, severity/priority classification, and lifecycle tracking.",
            howItWorks = "When actual behavior deviates from expected behavior, QA packages environment details, minimal reproduction steps, and impact classification so developers can reproduce in under 60 seconds and verify fixes through a strict status lifecycle.",
            stepByStepProcess = listOf(
                TestingProcessStep(1, "Isolate Minimal Repro", "Re-run the failure to find the shortest reliable sequence that triggers it.", "Record exact inputs, user role, and app screen/API endpoint."),
                TestingProcessStep(2, "Write Clear Summary", "Use [Area] Symptom under condition format for searchable triage.", "Avoid vague titles like 'Login broken'—specify 'Blank password allows login'."),
                TestingProcessStep(3, "Classify Severity & Priority", "Set Severity (system/business impact) independently from Priority (fix urgency).", "A typo on the checkout logo is Low Severity but High Priority."),
                TestingProcessStep(4, "Verify Quality Score", "Check that Description, Steps, Expected, Actual, and Environment are complete.", "Aim for 85+ Quality Score before submitting to engineering."),
                TestingProcessStep(5, "Retest & Close Lifecycle", "Move NEW -> OPEN -> IN PROGRESS -> FIXED -> RETEST -> CLOSED (or REOPENED).", "Never mark a bug CLOSED without re-executing the repro steps on a new build.")
            ),
            exitCriteria = "Defect reproduced, scored >= 80, triaged with Severity/Priority, and verified through Retest.",
            exampleScenario = "Log the blank-password login bypass as Critical / P0 with full repro steps.",
            toolUsed = "Bug Tracker",
            targetRoute = "bugs"
        ),
        QaTestingTypeGuide(
            id = "type_database",
            name = "Database & Data Integrity Testing",
            level = "Intermediate",
            summary = "Write SQL queries to verify backend persistence, foreign-key integrity, and orphan/duplicate anomalies.",
            howItWorks = "Database testing inspects relational tables directly using SQL SELECT, JOIN, GROUP BY, and HAVING queries to uncover silent corruption that UI screens might mask—such as orphan rows, negative balances, or duplicate charges.",
            stepByStepProcess = listOf(
                TestingProcessStep(1, "Inspect Table Schemas", "Review table columns, primary keys, and foreign-key relationships.", "Map which UI actions write to users, orders, payments, and transactions."),
                TestingProcessStep(2, "Verify Persistence After UI/API", "Query rows immediately after a POST or checkout action to confirm writes.", "Check exact column types, timestamps, and calculated totals."),
                TestingProcessStep(3, "Hunt Orphan Records", "Run LEFT JOIN orders -> users WHERE users.id IS NULL to find broken links.", "Orphan rows cause crashes in downstream analytics and order history."),
                TestingProcessStep(4, "Detect Duplicates & Constraints", "Use GROUP BY order_id HAVING COUNT(*) > 1 and amount <= 0 filters.", "Remember: HAVING filters aggregated groups, whereas WHERE filters rows."),
                TestingProcessStep(5, "Cross-Table Reconciliation", "INNER JOIN orders and payments to verify statuses match across tables.", "Reset sandbox data cleanly after practicing destructive/mutation queries.")
            ),
            exitCriteria = "All integrity, orphan, duplicate, and cross-table reconciliation queries verified.",
            exampleScenario = "Detect duplicate order_id payments with GROUP BY order_id HAVING COUNT(*) > 1.",
            toolUsed = "SQLite Sandbox",
            targetRoute = "database"
        ),
        QaTestingTypeGuide(
            id = "type_performance",
            name = "Performance & Load Testing",
            level = "Advanced",
            summary = "Simulate concurrent virtual users to measure throughput (req/s), p95 latency, and error thresholds.",
            howItWorks = "A load generator spawns concurrent Virtual Users (VUs) firing parallel HTTP requests over a window, recording per-request response times to compute Min, Avg, Max, p95 tail latency, throughput (req/sec), and HTTP error rates.",
            stepByStepProcess = listOf(
                TestingProcessStep(1, "Select Mode & Target", "Choose Load Testing (expected traffic) or Stress Testing (breaking point).", "Always baseline /api/health before testing heavier endpoints."),
                TestingProcessStep(2, "Configure Virtual Users", "Set concurrent VUs and requests per VU to match target concurrency.", "Increase concurrency gradually so you can pinpoint saturation thresholds."),
                TestingProcessStep(3, "Execute Concurrent Run", "Dispatch parallel OkHttp workers against the controlled backend.", "Watch both total elapsed duration and individual request spikes."),
                TestingProcessStep(4, "Analyze p95 & Throughput", "Compare Avg vs p95 latency and inspect the Latency Line Chart.", "Averages look healthy even when 5% of users experience severe tail spikes."),
                TestingProcessStep(5, "Check Error Rate & Bottlenecks", "Ensure HTTP 5xx/timeout errors stay at 0% under target Load SLA.", "Log performance bugs when p95 exceeds SLA or throughput collapses.")
            ),
            exitCriteria = "Target VU concurrency sustains throughput with p95 latency under SLA and 0% unexpected errors.",
            exampleScenario = "Run 10 virtual users against /api/users and verify error rate stays 0%.",
            toolUsed = "Load & Stress Runner",
            targetRoute = "performance"
        ),
        QaTestingTypeGuide(
            id = "type_advanced_bva",
            name = "Boundary Value, Pairwise & Security Testing",
            level = "Advanced",
            summary = "Systematically design high-yield test inputs with BVA, Pairwise matrices, Schema Diffs & Quality Gates.",
            howItWorks = "Instead of guessing inputs or testing every exhaustive combination, QA engineers apply Boundary Value Analysis (min-1, min, max, max+1), All-Pairs combinatorial reduction, OWASP injection probes, and JSON contract diffs.",
            stepByStepProcess = listOf(
                TestingProcessStep(1, "Generate BVA & OWASP Inputs", "Produce min-1/min/max/max+1 values plus SQLi & XSS payloads.", "Verify forms reject out-of-range values and escape script/SQL characters."),
                TestingProcessStep(2, "Build Pairwise Test Matrix", "Combine Browser x Auth x Network factors into minimal all-pairs coverage.", "Pairwise testing typically cuts test combinations by 40–60% with high defect yield."),
                TestingProcessStep(3, "Diff API JSON Contracts", "Compare Expected JSON schema types against Actual API response payloads.", "Catch silent type changes (Number -> String) and missing keys early."),
                TestingProcessStep(4, "Evaluate Release Quality Gate", "Audit pass rate, open Critical/High bugs, and blocked cases for Go / No-Go.", "Never ship with open P0/Critical security or data-loss defects.")
            ),
            exitCriteria = "Boundary/security probes validated, contract diff clean, and Release Quality Gate reads GO.",
            exampleScenario = "Generate 1..99 BVA inputs, run a 3-factor pairwise matrix, and audit Release Go/No-Go.",
            toolUsed = "Advanced QA Lab",
            targetRoute = "advanced_qa"
        ),
        QaTestingTypeGuide(
            id = "type_cicd",
            name = "CI/CD Continuous Testing",
            level = "Advanced",
            summary = "Automate linting, unit tests, API contracts, and E2E suites on every pull request in GitHub Actions.",
            howItWorks = "Every git push or pull request triggers an automated workflow runner (e.g., GitHub Actions) that checks out code, runs fast static gates first, executes unit/API/UI test suites, and archives reports even when tests fail.",
            stepByStepProcess = listOf(
                TestingProcessStep(1, "Define Workflow Triggers", "Configure on: [push, pull_request] targeting main and release branches.", "Run fast smoke/unit suites on PRs and full E2E suites nightly or pre-release."),
                TestingProcessStep(2, "Checkout & Lock Dependencies", "Use actions/checkout and deterministic installs (npm ci / gradle).", "Reproducible environments prevent 'works on my machine' CI failures."),
                TestingProcessStep(3, "Enforce Fail-Fast Gates", "Run linting and unit tests before spinning up slow browser containers.", "Failing fast gives developers feedback in seconds rather than 15 minutes."),
                TestingProcessStep(4, "Execute API & E2E Suites", "Run headless Playwright/Selenium tests and emit JUnit/HTML reports.", "Inspect pipeline stage logs to isolate which stage failed."),
                TestingProcessStep(5, "Upload Artifacts Always", "Set `if: always()` on upload-artifact so failure screenshots/traces persist.", "Without `if: always()`, CI skips uploading logs right when you need them most!")
            ),
            exitCriteria = "All CI pipeline stages green and test execution artifacts archived on every run.",
            exampleScenario = "Configure pipeline gates with JUnit & Playwright report artifact uploads.",
            toolUsed = "CI/CD Pipeline Lab",
            targetRoute = "cicd"
        )
    )

    val modules: List<QaLearningModule> = listOf(
        QaLearningModule(
            id = "mod_foundations",
            title = "0. Types of Software Testing Bootcamp",
            subtitle = "Understand Manual, Smoke, Regression, Integration, API, Selenium & Performance testing",
            targetRoute = "learning_path",
            lessons = listOf(
                QaLesson(
                    id = "les_found_1",
                    moduleId = "mod_foundations",
                    title = "The QA Testing Pyramid & Testing Types",
                    durationMinutes = 7,
                    xpReward = 45,
                    summary = "Learn when to apply Unit, Integration, API, Manual Exploratory, Smoke, Regression, and E2E UI Automation tests.",
                    keyPoints = listOf(
                        "Smoke Testing verifies core build stability before deep testing begins.",
                        "Regression Testing protects existing features after new code changes.",
                        "API and Unit tests run fastest at the base; UI/Selenium E2E tests validate full user journeys."
                    ),
                    practicalTask = "Explore the Testing Types Matrix above and launch either Manual Testing or API Testing.",
                    targetRoute = "manual",
                    checkQuestion = "Which type of testing quickly checks whether core login and checkout still launch right after a new build?",
                    checkOptions = listOf(
                        "Smoke Testing",
                        "Stress Testing",
                        "Volume Database Migration"
                    ),
                    correctOptionIndex = 0
                )
            )
        ),
        QaLearningModule(
            id = "mod_manual",
            title = "1. Manual Testing Fundamentals",
            subtitle = "Test design, boundary values, equivalence partitioning & exploratory testing",
            targetRoute = "manual",
            lessons = listOf(
                QaLesson(
                    id = "les_manual_1",
                    moduleId = "mod_manual",
                    title = "Writing Effective Test Cases",
                    durationMinutes = 8,
                    xpReward = 40,
                    summary = "Structure test cases with unambiguous preconditions, deterministic test data, atomic steps, and observable expected results.",
                    keyPoints = listOf(
                        "Always isolate one verification objective per test case.",
                        "Include exact test data (e.g., email='qa@lab.dev', qty=-1) rather than vague inputs.",
                        "Separate Expected Result from Actual Result during execution."
                    ),
                    practicalTask = "Open Manual Testing -> Login Portal and author a negative test case for blank password submission.",
                    targetRoute = "manual",
                    checkQuestion = "Which element makes a manual test case reproducible across different QA engineers?",
                    checkOptions = listOf(
                        "Explicit preconditions, concrete test data, and numbered steps",
                        "Writing 'test everything works' in the description",
                        "Skipping expected results until after execution"
                    ),
                    correctOptionIndex = 0
                ),
                QaLesson(
                    id = "les_manual_2",
                    moduleId = "mod_manual",
                    title = "Boundary & Negative Testing",
                    durationMinutes = 10,
                    xpReward = 50,
                    summary = "Defects cluster at input boundaries: empty strings, zero/negative quantities, max lengths, and invalid formats.",
                    keyPoints = listOf(
                        "Test min-1, min, max, and max+1 boundaries on numeric and string inputs.",
                        "Verify state toggles (like Show/Hide Password) preserve user input.",
                        "Test special characters and whitespace-only strings."
                    ),
                    practicalTask = "Test the Shopping Cart Simulator with quantity = -1 and promo code SAVE20.",
                    targetRoute = "manual",
                    checkQuestion = "For an order quantity field allowing 1 to 99 items, which boundary pair tests just outside valid limits?",
                    checkOptions = listOf("0 and 100", "25 and 50", "1 and 99"),
                    correctOptionIndex = 0
                )
            )
        ),
        QaLearningModule(
            id = "mod_api",
            title = "2. API Testing & Contracts",
            subtitle = "REST methods, HTTP status codes, auth headers & automated JSON assertions",
            targetRoute = "api",
            lessons = listOf(
                QaLesson(
                    id = "les_api_1",
                    moduleId = "mod_api",
                    title = "REST Methods & Status Codes",
                    durationMinutes = 10,
                    xpReward = 50,
                    summary = "Validate CRUD semantics: 200 OK, 201 Created, 400 Bad Request, 401 Unauthorized, 404 Not Found, and 500 Server Error.",
                    keyPoints = listOf(
                        "GET should be safe and idempotent; POST creates resources (201).",
                        "Never trust a 200 status alone—assert response schema, types, and latency.",
                        "Test missing or malformed Authorization headers for 401 enforcement."
                    ),
                    practicalTask = "Execute GET /api/users and POST /api/users against the Local Controlled Backend.",
                    targetRoute = "api",
                    checkQuestion = "Which HTTP status code should a secure endpoint return when a Bearer token is missing or invalid?",
                    checkOptions = listOf("401 Unauthorized", "200 OK", "302 Found"),
                    correctOptionIndex = 0
                ),
                QaLesson(
                    id = "les_api_2",
                    moduleId = "mod_api",
                    title = "Automated Response Assertions",
                    durationMinutes = 9,
                    xpReward = 55,
                    summary = "Write deterministic assertion scripts checking status codes, JSON structure, field values, and SLA latency thresholds.",
                    keyPoints = listOf(
                        "Assert responseTime < 500ms to catch regressions early.",
                        "Validate response body is valid JSON before reading nested keys.",
                        "Use environment variables like {{baseUrl}} for portable collections."
                    ),
                    practicalTask = "Run an assertion script verifying status == 200 and response contains 'users'.",
                    targetRoute = "api",
                    checkQuestion = "Why assert both status code AND JSON keys in API regression tests?",
                    checkOptions = listOf(
                        "An API can return 200 OK with an empty or broken error payload",
                        "Headers cannot be inspected on GET requests",
                        "JSON validation automatically encrypts the request"
                    ),
                    correctOptionIndex = 0
                )
            )
        ),
        QaLearningModule(
            id = "mod_automation",
            title = "3. UI Automation Engineering",
            subtitle = "Playwright, Selenium, Cypress, resilient locators & explicit waits",
            targetRoute = "automation",
            lessons = listOf(
                QaLesson(
                    id = "les_auto_1",
                    moduleId = "mod_automation",
                    title = "Resilient Locators: CSS, XPath & Test IDs",
                    durationMinutes = 10,
                    xpReward = 55,
                    summary = "Avoid brittle index-based XPaths. Prefer semantic data-testid attributes, accessible roles, and stable IDs.",
                    keyPoints = listOf(
                        "Prefer [data-testid='login-btn'] or #login-button over div > div:nth-child(3).",
                        "Use explicit waits (waitForSelector / WebDriverWait) instead of fixed sleep().",
                        "Keep assertions focused on user-visible state and URL transitions."
                    ),
                    practicalTask = "Write and execute a Playwright login script in Automation Studio.",
                    targetRoute = "automation",
                    checkQuestion = "Which selector strategy is least likely to break during a CSS layout refactor?",
                    checkOptions = listOf(
                        "[data-testid='submit-order']",
                        "div.container > div:nth-child(4) > button",
                        "//html/body/div[2]/span[1]"
                    ),
                    correctOptionIndex = 0
                ),
                QaLesson(
                    id = "les_auto_2",
                    moduleId = "mod_automation",
                    title = "Selenium WebDriver: Locators, Waits & Assertions",
                    durationMinutes = 12,
                    xpReward = 60,
                    summary = "Master WebDriver commands: driver.get(), By.id / By.cssSelector / By.xpath, WebDriverWait, sendKeys(), click(), and URL/text assertions.",
                    keyPoints = listOf(
                        "Prefer By.id() or By.cssSelector(\"[data-testid='...']\") before complex XPath.",
                        "Use WebDriverWait instead of Thread.sleep() to avoid flaky synchronization bugs.",
                        "Always end Selenium scripts with assertTrue or assertEquals on the resulting URL or DOM state."
                    ),
                    practicalTask = "Open Selenium Testing in Automation Studio and run the WebDriver Login or Search suite.",
                    targetRoute = "automation",
                    checkQuestion = "In Selenium WebDriver, why should you choose WebDriverWait over Thread.sleep(5000)?",
                    checkOptions = listOf(
                        "WebDriverWait proceeds immediately once the condition is met, reducing flakiness and execution time",
                        "Thread.sleep() cannot be used inside Java or Kotlin",
                        "WebDriverWait automatically bypasses login authentication"
                    ),
                    correctOptionIndex = 0
                )
            )
        ),
        QaLearningModule(
            id = "mod_bugs",
            title = "4. Defect Triage & Bug Reporting",
            subtitle = "Jira-grade bug reports, severity vs priority & lifecycle workflows",
            targetRoute = "bugs",
            lessons = listOf(
                QaLesson(
                    id = "les_bug_1",
                    moduleId = "mod_bugs",
                    title = "Severity vs Priority & Reproduction Clarity",
                    durationMinutes = 8,
                    xpReward = 45,
                    summary = "Severity measures technical/business impact; Priority measures fix urgency. Great reports let engineers reproduce in 60 seconds.",
                    keyPoints = listOf(
                        "Title format: [Area] Concise symptom under specific condition.",
                        "Always state Environment, Steps to Reproduce, Expected Result, and Actual Result.",
                        "Verify Fixed bugs in Retest before moving status to Closed."
                    ),
                    practicalTask = "Log a defect in Bug Reporting and achieve a 85+ Quality Score.",
                    targetRoute = "bugs",
                    checkQuestion = "A typo in the company logo on the checkout page is typically:",
                    checkOptions = listOf(
                        "Low Severity, High Priority",
                        "Critical Severity, Low Priority",
                        "Enhancement with no priority"
                    ),
                    correctOptionIndex = 0
                )
            )
        ),
        QaLearningModule(
            id = "mod_db",
            title = "5. SQL & Database Validation",
            subtitle = "SQLite/SQL queries, JOIN integrity checks & orphan record detection",
            targetRoute = "database",
            lessons = listOf(
                QaLesson(
                    id = "les_db_1",
                    moduleId = "mod_db",
                    title = "Data Integrity & Anomaly Detection",
                    durationMinutes = 12,
                    xpReward = 60,
                    summary = "UI tests miss silent backend corruption. Use JOINs, GROUP BY, and HAVING to catch orphaned orders, negative balances, and duplicate payments.",
                    keyPoints = listOf(
                        "LEFT JOIN orders -> users WHERE users.id IS NULL reveals orphan records.",
                        "GROUP BY order_id HAVING COUNT(*) > 1 detects duplicate payments.",
                        "Compare order status against payment status across tables."
                    ),
                    practicalTask = "Run SQL Detective queries in the SQLite Sandbox to find corrupt rows.",
                    targetRoute = "database",
                    checkQuestion = "Which SQL clause filters aggregated groups such as duplicate payments?",
                    checkOptions = listOf("HAVING COUNT(*) > 1", "WHERE COUNT(*) > 1", "ORDER BY COUNT(*)"),
                    correctOptionIndex = 0
                )
            )
        ),
        QaLearningModule(
            id = "mod_perf",
            title = "6. Performance & Load Testing",
            subtitle = "Virtual users, throughput, latency percentiles & stress breaking points",
            targetRoute = "performance",
            lessons = listOf(
                QaLesson(
                    id = "les_perf_1",
                    moduleId = "mod_perf",
                    title = "Load vs Stress Testing Metrics",
                    durationMinutes = 9,
                    xpReward = 50,
                    summary = "Load testing validates expected concurrent traffic; stress testing pushes past capacity to observe degradation and error rates.",
                    keyPoints = listOf(
                        "Monitor average, min, max, and p95 latency—averages hide tail spikes.",
                        "Throughput (req/sec) plateaus or drops when thread pools saturate.",
                        "Track HTTP 5xx / timeout error percentage under concurrency."
                    ),
                    practicalTask = "Run a 10-VU Load Test against the Local Mock API server.",
                    targetRoute = "performance",
                    checkQuestion = "Why is p95 latency often more informative than average latency?",
                    checkOptions = listOf(
                        "It exposes slow tail requests affecting 5% of users that averages hide",
                        "It ignores all failed requests",
                        "It always equals the minimum response time"
                    ),
                    correctOptionIndex = 0
                )
            )
        ),
        QaLearningModule(
            id = "mod_mgmt",
            title = "7. Test Management & Strategy",
            subtitle = "Test plans, suites, traceability, coverage metrics & release sign-off",
            targetRoute = "test_mgmt",
            lessons = listOf(
                QaLesson(
                    id = "les_mgmt_1",
                    moduleId = "mod_mgmt",
                    title = "Test Plans, Coverage & Exit Criteria",
                    durationMinutes = 8,
                    xpReward = 45,
                    summary = "Coordinate test suites across features, monitor pass/fail/blocked ratios, and evaluate release readiness with objective exit criteria.",
                    keyPoints = listOf(
                        "Define scope, out-of-scope, risks, and entry/exit criteria in a Test Plan.",
                        "Track Blocked cases separately from Failed cases to unblock dependencies fast.",
                        "Publish concise Test Execution Reports for stakeholders."
                    ),
                    practicalTask = "Inspect the Banking or E-commerce project and generate a Test Execution Report.",
                    targetRoute = "test_mgmt",
                    checkQuestion = "When should a test case be marked BLOCKED instead of FAIL?",
                    checkOptions = listOf(
                        "When a prerequisite environment or upstream dependency prevents execution",
                        "When the feature behaves differently from the specification",
                        "When the tester runs out of time"
                    ),
                    correctOptionIndex = 0
                )
            )
        ),
        QaLearningModule(
            id = "mod_cicd",
            title = "8. CI/CD Quality Gates",
            subtitle = "Git workflows, GitHub Actions pipelines & automated test reporting",
            targetRoute = "cicd",
            lessons = listOf(
                QaLesson(
                    id = "les_cicd_1",
                    moduleId = "mod_cicd",
                    title = "Automated Test Pipelines in GitHub Actions",
                    durationMinutes = 10,
                    xpReward = 55,
                    summary = "Integrate linting, unit tests, API contracts, and UI smoke suites into every pull request to prevent broken merges.",
                    keyPoints = listOf(
                        "Trigger CI on pull_request and push to main.",
                        "Upload JUnit/Playwright HTML artifacts with if: always() so failure reports persist.",
                        "Fail fast on build/lint before spinning up heavy browser suites."
                    ),
                    practicalTask = "Inspect the GitHub Actions YAML steps and execute the local Pipeline Simulator.",
                    targetRoute = "cicd",
                    checkQuestion = "Why add `if: always()` on the test report upload step in GitHub Actions?",
                    checkOptions = listOf(
                        "So failure screenshots and logs are still uploaded when tests fail",
                        "To skip running tests on weekends",
                        "To bypass branch protection rules"
                    ),
                    correctOptionIndex = 0
                )
            )
        )
    )

    val challenges: List<QaChallenge> = listOf(
        QaChallenge(
            id = "daily_login_defect",
            title = "Daily Defect Hunt: Auth Bypass",
            description = "Discover and log the critical blank-password defect in the simulated Login Portal.",
            type = "DAILY",
            xpReward = 75,
            targetRoute = "manual"
        ),
        QaChallenge(
            id = "daily_api_assert",
            title = "Daily API Check: Users Contract",
            description = "Send GET /api/users to the Local Backend and pass all 3 automated assertions.",
            type = "DAILY",
            xpReward = 65,
            targetRoute = "api"
        ),
        QaChallenge(
            id = "weekly_sql_audit",
            title = "Weekly SQL Audit: Orphan & Negative Rows",
            description = "Write SQL queries in Database Testing to surface inconsistent transactions.",
            type = "WEEKLY",
            xpReward = 150,
            targetRoute = "database"
        ),
        QaChallenge(
            id = "weekly_e2e_suite",
            title = "Weekly Automation: Playwright Checkout Flow",
            description = "Complete and pass a multi-step Playwright assertion script in Automation Studio.",
            type = "WEEKLY",
            xpReward = 180,
            targetRoute = "automation"
        )
    )

    val achievements: List<QaAchievement> = listOf(
        QaAchievement("first_test_run", "First Execution", "Executed your first manual, API, or SQL test", "EXP-01"),
        QaAchievement("bug_hunter", "Bug Hunter", "Logged a structured Jira-grade bug report", "BUG-01"),
        QaAchievement("automation_rookie", "Script Runner", "Executed an automated UI test script", "AUT-01"),
        QaAchievement("sql_detective", "SQL Detective", "Identified corrupt database records via SQL", "SQL-01"),
        QaAchievement("api_verifier", "Contract Guardian", "Passed automated HTTP response assertions", "API-01"),
        QaAchievement("level_3_api_tester", "Rising QA Pro", "Reached 400+ XP (Level 3+)", "LVL-03"),
        QaAchievement("capstone_finisher", "Capstone Graduate", "Completed an end-to-end Practical Project", "CAP-01")
    )

    val practicalProjects: List<PracticalProjectSpec> = listOf(
        PracticalProjectSpec(
            id = "proj_ecommerce",
            title = "Project 1: E-Commerce Website Testing",
            domain = "E-Commerce",
            difficulty = "Beginner - Intermediate",
            xpReward = 200,
            overview = "Validate an end-to-end storefront across Manual Cart/Checkout, Product & Order APIs, SQLite order tables, and Jira bug reporting.",
            requirements = listOf(
                "Cart quantity must stay >= 1 and <= stock limit.",
                "Promo code SAVE20 applies exactly 20% discount on subtotal.",
                "POST /api/orders requires Bearer auth and positive quantity.",
                "Database orders must map to valid users and non-negative totals."
            ),
            testScenarios = listOf(
                "Verify adding/updating negative item quantities in Shopping Cart.",
                "Verify promo code SAVE20 calculation accuracy.",
                "Verify GET /api/products & POST /api/orders auth enforcement.",
                "Verify orders table has no orphaned user_id rows."
            ),
            hiddenDefects = listOf(
                "Cart allows negative quantity (-1) resulting in negative order total.",
                "Promo code SAVE20 subtracts $200 instead of 20%, zeroing out cart.",
                "SQL orders table contains an order referencing deleted user_id = 99."
            ),
            recommendedTools = listOf("Manual Testing", "API Testing", "Database Testing", "Bug Reporting"),
            assessmentQuestion = "Which combination of tests catches a checkout promo bug that only persists bad totals to the database?",
            assessmentOptions = listOf(
                "UI Cart test + API POST /api/orders assertion + SQL orders table verification",
                "Only checking the CSS color of the checkout button",
                "Running a GitHub YAML lint check"
            ),
            assessmentCorrectIndex = 0
        ),
        PracticalProjectSpec(
            id = "proj_auth",
            title = "Project 2: Authentication System Testing",
            domain = "Security & Auth",
            difficulty = "Intermediate",
            xpReward = 220,
            overview = "Audit login, registration, and password reset flows for functional, security, and automation regressions.",
            requirements = listOf(
                "Login must reject empty password or malformed email.",
                "Password visibility toggle must reveal/mask text without clearing it.",
                "Registration must enforce password >= 8 chars and matching confirmation.",
                "POST /api/auth/login must return 401 on invalid credentials."
            ),
            testScenarios = listOf(
                "Submit valid email with blank password on Login Portal.",
                "Toggle password visibility icon after typing password.",
                "Send invalid credentials to POST /api/auth/login.",
                "Run Playwright Login Test script."
            ),
            hiddenDefects = listOf(
                "Login form accepts empty password when email matches demo user.",
                "Password visibility toggle clears the typed password text.",
                "Password reset accepts invalid email string without '@' symbol."
            ),
            recommendedTools = listOf("Manual Testing", "API Testing", "Automation Testing", "Bug Reporting"),
            assessmentQuestion = "If a user submits valid email with a blank password and gains access, how should the defect be classified?",
            assessmentOptions = listOf(
                "Critical Severity / P0 Priority security & authentication defect",
                "Low Severity cosmetic enhancement",
                "Blocked test case due to network latency"
            ),
            assessmentCorrectIndex = 0
        ),
        PracticalProjectSpec(
            id = "proj_banking",
            title = "Project 3: Banking Application Testing",
            domain = "FinTech / Banking",
            difficulty = "Intermediate - Advanced",
            xpReward = 250,
            overview = "Verify ledger accuracy, negative transfer rejection, API contract integrity, and SQL transaction consistency.",
            requirements = listOf(
                "Transactions must never have negative or zero transfer amounts.",
                "Every payment must have a unique transaction reference (no duplicates).",
                "Completed orders must match completed payment status."
            ),
            testScenarios = listOf(
                "Query SQLite transactions table for amount <= 0.",
                "Check payments table for duplicate order_id charges.",
                "Validate order vs payment status mismatch via INNER JOIN.",
                "Run Load Test against /api/orders under 10 virtual users."
            ),
            hiddenDefects = listOf(
                "Transaction ID 5003 in SQLite has negative amount (-150.00).",
                "Order #1002 has duplicate payment entries in payments table.",
                "Order #1004 shows status 'COMPLETED' while payment is 'FAILED'."
            ),
            recommendedTools = listOf("Database Testing", "API Testing", "Performance Testing", "Bug Reporting"),
            assessmentQuestion = "Which SQL query immediately detects duplicate payment rows for the same order_id?",
            assessmentOptions = listOf(
                "SELECT order_id, COUNT(*) FROM payments GROUP BY order_id HAVING COUNT(*) > 1;",
                "SELECT * FROM payments ORDER BY id DESC;",
                "DELETE FROM payments WHERE amount > 0;"
            ),
            assessmentCorrectIndex = 0
        ),
        PracticalProjectSpec(
            id = "proj_automation",
            title = "Project 4: Complete Automation Suite",
            domain = "Automation Engineering",
            difficulty = "Advanced",
            xpReward = 260,
            overview = "Build resilient Playwright, Selenium, and Cypress scripts with explicit waits, assertions, and CI/CD pipeline integration.",
            requirements = listOf(
                "Use semantic CSS/data-testid selectors instead of brittle positional XPaths.",
                "Include explicit URL and text assertions.",
                "Configure CI pipeline stage to execute tests and archive reports."
            ),
            testScenarios = listOf(
                "Validate CSS/XPath selectors in Locator Playground.",
                "Run Playwright Login suite and verify URL transition.",
                "Run Selenium / Cypress checkout assertion script.",
                "Execute CI/CD Pipeline Simulator and review report."
            ),
            hiddenDefects = listOf(
                "Broken locator #btn-signin-old causes TimeoutError in default starter snippet until fixed to #login-button.",
                "Missing assertion fails to catch wrong redirect target."
            ),
            recommendedTools = listOf("Automation Testing", "CI/CD Testing", "Test Management"),
            assessmentQuestion = "What is the primary cause of flaky UI automation tests across CI runs?",
            assessmentOptions = listOf(
                "Fixed sleep() delays and brittle positional XPaths instead of explicit waits and test IDs",
                "Using HTTPS instead of HTTP",
                "Running assertions after page navigation completes"
            ),
            assessmentCorrectIndex = 0
        )
    )

    val cicdYamlSteps: List<CicdStepAnnotation> = listOf(
        CicdStepAnnotation(
            stepName = "on: [push, pull_request]",
            yamlSnippet = "on:\n  push:\n    branches: [ main ]\n  pull_request:\n    branches: [ main ]",
            explanation = "Triggers the quality pipeline automatically whenever code is pushed to main or a pull request is opened, catching regressions before merge."
        ),
        CicdStepAnnotation(
            stepName = "Checkout & Setup Runtime",
            yamlSnippet = "- uses: actions/checkout@v4\n- uses: actions/setup-node@v4\n  with:\n    node-version: 20",
            explanation = "Checks out the exact commit SHA and provisions a clean, reproducible build environment."
        ),
        CicdStepAnnotation(
            stepName = "Install & Lint Gate",
            yamlSnippet = "- name: Install & Lint\n  run: npm ci && npm run lint",
            explanation = "Installs locked dependencies (npm ci) and fails fast on static syntax or style violations before running expensive tests."
        ),
        CicdStepAnnotation(
            stepName = "Unit & API Contract Tests",
            yamlSnippet = "- name: Run Unit & API Tests\n  run: npm test -- --ci --reporters=junit",
            explanation = "Executes fast unit tests and API schema assertions, emitting JUnit XML for pipeline reporting."
        ),
        CicdStepAnnotation(
            stepName = "Playwright E2E Suite",
            yamlSnippet = "- name: Run Playwright Tests\n  run: npx playwright test --reporter=html",
            explanation = "Launches headless browsers against the staging build and verifies critical user journeys end-to-end."
        ),
        CicdStepAnnotation(
            stepName = "Upload Test Artifacts",
            yamlSnippet = "- uses: actions/upload-artifact@v4\n  if: always()\n  with:\n    name: qa-test-report\n    path: playwright-report/",
            explanation = "Uses `if: always()` so HTML reports, screenshots, and traces are preserved even when tests fail."
        )
    )
}
