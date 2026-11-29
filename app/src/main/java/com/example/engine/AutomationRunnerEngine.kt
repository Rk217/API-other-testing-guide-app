package com.example.engine

import com.example.data.model.AutomationFramework

data class DomElementNode(
    val id: String,
    val tag: String,
    val cssSelector: String,
    val xpath: String,
    val testId: String,
    val label: String
)

data class AutomationStepLog(
    val stepNumber: Int,
    val command: String,
    val passed: Boolean,
    val message: String
)

data class AutomationExecutionReport(
    val framework: AutomationFramework,
    val passed: Boolean,
    val durationMs: Long,
    val finalUrl: String,
    val logs: List<AutomationStepLog>,
    val hint: String
)

data class AutomationScenarioPreset(
    val id: String,
    val title: String,
    val framework: AutomationFramework,
    val code: String
)

class AutomationRunnerEngine {

    val simulatedDomNodes = listOf(
        DomElementNode("username", "input", "#username", "//input[@id='username']", "login-username", "Username Input"),
        DomElementNode("password", "input", "#password", "//input[@id='password']", "login-password", "Password Input"),
        DomElementNode("login-button", "button", "#login-button", "//button[@id='login-button']", "login-submit", "Sign In Button"),
        DomElementNode("error-banner", "div", ".error-banner", "//div[contains(@class,'error-banner')]", "auth-error", "Error Banner"),
        DomElementNode("search-box", "input", "#search-box", "//input[@placeholder='Search products']", "catalog-search", "Search Box"),
        DomElementNode("add-to-cart", "button", "[data-testid='add-to-cart']", "//button[@data-testid='add-to-cart']", "add-to-cart", "Add to Cart Button")
    )

    fun inspectSelector(selector: String): List<DomElementNode> {
        val q = selector.trim()
        if (q.isEmpty()) return emptyList()
        return simulatedDomNodes.filter { node ->
            q == node.cssSelector ||
                q == node.xpath ||
                q == node.id ||
                q == "[data-testid='${node.testId}']" ||
                q == "#${node.id}" ||
                (q.startsWith("//") && !q.contains("[") && node.xpath.startsWith("//${q.removePrefix("//")}"))
        }
    }

    private fun extractQuotedStrings(text: String): List<String> =
        Regex(""""([^"]*)"|'([^']*)'""").findAll(text).map {
            it.groupValues[1].ifEmpty { it.groupValues[2] }
        }.toList()

    private fun extractLocatorFromLine(line: String): String {
        val byMatch = Regex("""By\.(?:id|cssSelector|xpath|name)\(\s*(?:"([^"]*)"|'([^']*)')\s*\)""").find(line)
        if (byMatch != null) return byMatch.groupValues[1].ifEmpty { byMatch.groupValues[2] }
        val firstArg = Regex("""(?:click|fill|get|findElement)\(\s*(?:"([^"]*)"|'([^']*)')""").find(line)
        return firstArg?.let { it.groupValues[1].ifEmpty { it.groupValues[2] } }.orEmpty()
    }

    fun executeScript(framework: AutomationFramework, code: String): AutomationExecutionReport {
        val start = System.currentTimeMillis()
        val logs = mutableListOf<AutomationStepLog>()
        var currentUrl = "about:blank"
        val filledValues = mutableMapOf<String, String>()
        var cartCount = 0
        var errorBannerVisible = false
        var allPassed = true
        var hint = "All assertions passed in the controlled DOM sandbox."
        var stepNum = 1

        val lines = code.lines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("//") }
        if (lines.isEmpty()) {
            return AutomationExecutionReport(
                framework = framework,
                passed = false,
                durationMs = 5,
                finalUrl = currentUrl,
                logs = listOf(AutomationStepLog(1, "parse", false, "Script is empty")),
                hint = "Add navigation, interaction, and assertion commands to run the test."
            )
        }

        for (line in lines) {
            when {
                // Explicit wait (check before locator clicks if combined)
                line.contains("waitForSelector") || line.contains("WebDriverWait") -> {
                    logs.add(AutomationStepLog(stepNum++, "WAIT", true, "Explicit wait condition satisfied"))
                }

                // Navigation
                line.contains(".goto(") || line.contains(".visit(") || line.contains("driver.get(") -> {
                    val target = extractQuotedStrings(line).firstOrNull().orEmpty()
                    if (target.isBlank()) {
                        allPassed = false
                        logs.add(AutomationStepLog(stepNum++, line, false, "NavigationError: Empty URL"))
                        hint = "Provide a valid target URL such as 'http://localhost:3000/login'."
                        break
                    } else {
                        currentUrl = target
                        logs.add(AutomationStepLog(stepNum++, "NAVIGATE -> $target", true, "Page loaded (DOM ready)"))
                    }
                }

                // Fill / Type / SendKeys
                line.contains(".fill(") || line.contains(".type(") || line.contains("sendKeys(") -> {
                    val strings = extractQuotedStrings(line)
                    val selector = extractLocatorFromLine(line).ifBlank { strings.getOrNull(0).orEmpty() }
                    val value = if (line.contains("sendKeys(")) {
                        val afterSendKeys = line.substringAfter("sendKeys(")
                        extractQuotedStrings(afterSendKeys).firstOrNull() ?: strings.lastOrNull().orEmpty()
                    } else {
                        strings.getOrNull(1) ?: strings.getOrNull(0).orEmpty()
                    }
                    val matched = inspectSelector(selector)
                    if (matched.isEmpty()) {
                        allPassed = false
                        logs.add(AutomationStepLog(stepNum++, "INPUT $selector", false, "NoSuchElementException: Locator '$selector' did not match any DOM element"))
                        hint = "Check the Locator Inspector! Valid selectors include #username, #password, #search-box, or By.id(\"username\")."
                        break
                    } else {
                        val key = matched.first().id
                        filledValues[key] = value
                        if (key == "search-box" && value.isNotBlank()) {
                            currentUrl = "http://localhost:3000/catalog?q=$value"
                        }
                        logs.add(AutomationStepLog(stepNum++, "INPUT '$selector' = '${if (key == "password") "••••••" else value}'", true, "Input value updated on <${matched.first().tag}>"))
                    }
                }

                // Click
                line.contains(".click(") -> {
                    val selector = extractLocatorFromLine(line)
                    val matched = if (selector.isNotEmpty()) inspectSelector(selector) else emptyList()
                    if (matched.isEmpty()) {
                        allPassed = false
                        logs.add(AutomationStepLog(stepNum++, "CLICK $selector", false, "NoSuchElementException: Element '$selector' not found in DOM"))
                        hint = "Broken selector! Use #login-button, By.id(\"login-button\"), or [data-testid='add-to-cart'] instead of '$selector'."
                        break
                    } else {
                        val targetNode = matched.first()
                        when (targetNode.id) {
                            "login-button" -> {
                                val u = filledValues["username"].orEmpty()
                                val p = filledValues["password"].orEmpty()
                                if (u.isNotBlank() && p.isNotBlank() && p != "wrongpass") {
                                    currentUrl = "http://localhost:3000/dashboard"
                                    errorBannerVisible = false
                                    logs.add(AutomationStepLog(stepNum++, "CLICK #login-button", true, "Form submitted -> redirected to /dashboard"))
                                } else {
                                    errorBannerVisible = true
                                    logs.add(AutomationStepLog(stepNum++, "CLICK #login-button", true, "Clicked #login-button (invalid/missing credentials -> .error-banner shown)"))
                                }
                            }
                            "add-to-cart" -> {
                                cartCount += 1
                                currentUrl = "http://localhost:3000/cart?items=$cartCount"
                                logs.add(AutomationStepLog(stepNum++, "CLICK ${targetNode.cssSelector}", true, "Item added -> cart items = $cartCount"))
                            }
                            else -> {
                                logs.add(AutomationStepLog(stepNum++, "CLICK ${targetNode.cssSelector}", true, "Element clicked"))
                            }
                        }
                    }
                }

                // Error banner / visibility assertion
                line.contains(".error-banner") && (line.contains("toBeVisible") || line.contains("isDisplayed") || line.contains("should('be.visible')")) -> {
                    if (errorBannerVisible) {
                        logs.add(AutomationStepLog(stepNum++, "ASSERT .error-banner visible", true, "Error banner is displayed on login screen"))
                    } else {
                        allPassed = false
                        logs.add(AutomationStepLog(stepNum++, "ASSERT .error-banner visible", false, "AssertionError: Expected .error-banner to be visible"))
                        hint = "Submit invalid or empty credentials before asserting .error-banner visibility."
                        break
                    }
                }

                // URL / Cart assertion
                line.contains("toHaveURL") || line.contains("url().should") || line.contains("getCurrentUrl") || line.contains("assertEquals") -> {
                    val regexToken = Regex("""/([^/]+)/""").find(line)?.groupValues?.get(1)
                    val expectedToken = regexToken ?: extractQuotedStrings(line).lastOrNull() ?: "dashboard"
                    val ok = currentUrl.contains(expectedToken, ignoreCase = true)
                    if (!ok) {
                        allPassed = false
                        logs.add(AutomationStepLog(stepNum++, "ASSERT URL contains '$expectedToken'", false, "AssertionError: Expected URL matching '$expectedToken', actual '$currentUrl'"))
                        hint = "Ensure inputs are filled and submitted before asserting '$expectedToken'."
                        break
                    } else {
                        logs.add(AutomationStepLog(stepNum++, "ASSERT URL contains '$expectedToken'", true, "Matched '$currentUrl'"))
                    }
                }
            }
        }

        if (logs.isEmpty()) {
            allPassed = false
            logs.add(AutomationStepLog(1, "runner", false, "No recognized Playwright/Selenium/Cypress commands found"))
            hint = "Include commands like driver.get(...), page.goto(...), sendKeys(...), page.fill(...), click(), and URL assertions."
        }

        val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(18L)
        return AutomationExecutionReport(
            framework = framework,
            passed = allPassed,
            durationMs = elapsed,
            finalUrl = currentUrl,
            logs = logs,
            hint = hint
        )
    }

    fun presetsFor(framework: AutomationFramework): List<AutomationScenarioPreset> = when (framework) {
        AutomationFramework.SELENIUM -> listOf(
            AutomationScenarioPreset(
                id = "sel_login",
                title = "Selenium Login Flow",
                framework = AutomationFramework.SELENIUM,
                code = """
driver.get("http://localhost:3000/login");
driver.findElement(By.id("username")).sendKeys("testuser");
driver.findElement(By.id("password")).sendKeys("password123");
WebDriverWait(driver, 10).until(ExpectedConditions.elementToBeClickable(By.id("login-button")));
driver.findElement(By.cssSelector("#login-button")).click();
assertTrue(driver.getCurrentUrl().contains("dashboard"));
                """.trimIndent()
            ),
            AutomationScenarioPreset(
                id = "sel_search_cart",
                title = "Selenium Search & Cart",
                framework = AutomationFramework.SELENIUM,
                code = """
driver.get("http://localhost:3000/catalog");
driver.findElement(By.cssSelector("#search-box")).sendKeys("mechanical-keyboard");
driver.findElement(By.xpath("//button[@data-testid='add-to-cart']")).click();
assertTrue(driver.getCurrentUrl().contains("cart"));
                """.trimIndent()
            ),
            AutomationScenarioPreset(
                id = "sel_invalid_auth",
                title = "Selenium Invalid Auth",
                framework = AutomationFramework.SELENIUM,
                code = """
driver.get("http://localhost:3000/login");
driver.findElement(By.id("username")).sendKeys("testuser");
driver.findElement(By.id("password")).sendKeys("wrongpass");
driver.findElement(By.id("login-button")).click();
assertTrue(driver.findElement(By.cssSelector(".error-banner")).isDisplayed());
                """.trimIndent()
            )
        )
        AutomationFramework.PLAYWRIGHT -> listOf(
            AutomationScenarioPreset(
                id = "pw_login",
                title = "Playwright Login Flow",
                framework = AutomationFramework.PLAYWRIGHT,
                code = """
test('Login Test', async ({ page }) => {
  await page.goto('http://localhost:3000/login');
  await page.fill('#username', 'testuser');
  await page.fill('#password', 'password123');
  await page.click('#login-button');
  await expect(page).toHaveURL(/dashboard/);
});
                """.trimIndent()
            ),
            AutomationScenarioPreset(
                id = "pw_cart",
                title = "Playwright Search & Cart",
                framework = AutomationFramework.PLAYWRIGHT,
                code = """
test('Catalog Add to Cart', async ({ page }) => {
  await page.goto('http://localhost:3000/catalog');
  await page.fill('#search-box', 'qa-hoodie');
  await page.click("[data-testid='add-to-cart']");
  await expect(page).toHaveURL(/cart/);
});
                """.trimIndent()
            )
        )
        AutomationFramework.CYPRESS -> listOf(
            AutomationScenarioPreset(
                id = "cy_login",
                title = "Cypress Login Suite",
                framework = AutomationFramework.CYPRESS,
                code = """
describe('Login Suite', () => {
  it('logs in with valid credentials', () => {
    cy.visit('http://localhost:3000/login');
    cy.get('#username').type('testuser');
    cy.get('#password').type('password123');
    cy.get('#login-button').click();
    cy.url().should('include', 'dashboard');
  });
});
                """.trimIndent()
            ),
            AutomationScenarioPreset(
                id = "cy_cart",
                title = "Cypress Cart Flow",
                framework = AutomationFramework.CYPRESS,
                code = """
describe('Catalog Suite', () => {
  it('searches and adds product to cart', () => {
    cy.visit('http://localhost:3000/catalog');
    cy.get('#search-box').type('usb-hub');
    cy.get("[data-testid='add-to-cart']").click();
    cy.url().should('include', 'cart');
  });
});
                """.trimIndent()
            )
        )
    }

    fun defaultTemplate(framework: AutomationFramework): String =
        presetsFor(framework).first().code
}
