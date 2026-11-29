package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.TestCaseRecord
import com.example.data.model.TestCaseStatus
import com.example.ui.components.EnvironmentNoticeBanner
import com.example.ui.components.QaSectionCard
import com.example.ui.components.QaStatusBadge
import com.example.ui.components.statusColorFor
import com.example.ui.theme.QaError
import com.example.ui.theme.QaPrimary
import com.example.ui.theme.QaSuccess
import com.example.ui.theme.QaWarning

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManualTestingScreen(
    testCases: List<TestCaseRecord>,
    completedChallenges: List<String>,
    onSaveTestCase: (TestCaseRecord, Boolean) -> Unit,
    onDeleteTestCase: (String) -> Unit,
    onAttachBug: (TestCaseRecord) -> Unit,
    onCompleteChallenge: (String, String, Long, String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val autApps = listOf("Login Portal", "Registration", "Password Reset", "Cart & Checkout")
    var selectedAut by remember { mutableIntStateOf(0) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        item {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("App Under Test (AUT)") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Test Cases (${testCases.size})") })
            }
        }

        if (selectedTab == 0) {
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    autApps.forEachIndexed { idx, label ->
                        FilterChip(
                            selected = selectedAut == idx,
                            onClick = { selectedAut = idx },
                            label = { Text(label) }
                        )
                    }
                }
            }

            item {
                when (selectedAut) {
                    0 -> BuggyLoginAutCard(
                        alreadySolved = "daily_login_defect" in completedChallenges,
                        onDefectVerified = {
                            onCompleteChallenge("daily_login_defect", "Daily Defect Hunt: Auth Bypass", 75L, "Manual Testing")
                        },
                        onQuickCreateTestCase = { tc ->
                            onSaveTestCase(tc, true)
                        }
                    )
                    1 -> BuggyRegistrationAutCard(onQuickCreateTestCase = { onSaveTestCase(it, true) })
                    2 -> BuggyPasswordResetAutCard(onQuickCreateTestCase = { onSaveTestCase(it, true) })
                    else -> BuggyEcommerceAutCard(onQuickCreateTestCase = { onSaveTestCase(it, true) })
                }
            }
        } else {
            item {
                TestCaseAuthoringCard(
                    defaultModule = autApps[selectedAut],
                    onSave = { tc -> onSaveTestCase(tc, false) }
                )
            }

            if (testCases.isEmpty()) {
                item {
                    QaSectionCard(title = "No Test Cases Yet") {
                        Text(
                            text = "Create a test case above or test the buggy apps in the AUT tab to log your first test execution.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(testCases, key = { it.id }) { tc ->
                    TestCaseExecutionItem(
                        tc = tc,
                        onExecuteStatus = { newStatus, comment ->
                            onSaveTestCase(tc.copy(status = newStatus.name, comment = comment), true)
                        },
                        onAttachBug = { onAttachBug(tc) },
                        onDelete = { onDeleteTestCase(tc.id) }
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun BuggyLoginAutCard(
    alreadySolved: Boolean,
    onDefectVerified: () -> Unit,
    onQuickCreateTestCase: (TestCaseRecord) -> Unit
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var autStatusMsg by remember { mutableStateOf("Ready to test. Try valid, invalid, empty password, and visibility toggle!") }
    var foundDefects by remember { mutableStateOf(setOf<String>()) }

    QaSectionCard(
        title = "AUT 1: Login Portal (Intentional Defects)",
        subtitle = "Test Credentials: qa@qalab.dev / Tester#2026",
        trailing = { EnvironmentNoticeBanner(isSimulated = true, label = "BUGGY AUT") }
    ) {
        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text("Email / Username") },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("aut_login_email"),
            singleLine = true
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = {
                    // Intentional Defect #2: Toggling password visibility clears the password input!
                    passwordVisible = !passwordVisible
                    if (password.isNotEmpty()) {
                        password = ""
                        autStatusMsg = "DEFECT TRIGGERED: Password input was unexpectedly wiped when toggling visibility!"
                        foundDefects = foundDefects + "toggle_clears_password"
                    }
                }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = "Toggle password visibility"
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("aut_login_password"),
            singleLine = true
        )
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = {
                when {
                    username.isBlank() && password.isBlank() -> {
                        // Intentional Defect #1: Empty submit throws unhandled style error text
                        autStatusMsg = "DEFECT TRIGGERED: Raw NullPointerException shown to user instead of field validation!"
                        foundDefects = foundDefects + "empty_submit_crash"
                    }
                    username.trim() == "qa@qalab.dev" && password.isBlank() -> {
                        // Intentional Defect #3: Blank password with valid email logs in!
                        autStatusMsg = "CRITICAL DEFECT TRIGGERED: Logged in with BLANK password!"
                        foundDefects = foundDefects + "blank_password_bypass"
                        if (!alreadySolved) onDefectVerified()
                    }
                    username.trim() == "qa@qalab.dev" && password == "Tester#2026" -> {
                        autStatusMsg = "SUCCESS: Authenticated as qa@qalab.dev"
                    }
                    else -> {
                        autStatusMsg = "401 Error: Invalid credentials for '$username'"
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("aut_login_submit")
        ) {
            Text("Sign In to Portal")
        }

        Spacer(modifier = Modifier.height(10.dp))
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("AUT Output:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(4.dp))
                Text(autStatusMsg, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Defects Discovered Here: ${foundDefects.size}/3",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (foundDefects.size >= 2) QaSuccess else QaWarning
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = {
                onQuickCreateTestCase(
                    TestCaseRecord(
                        title = "Verify blank password rejection on Login",
                        scenario = "Negative authentication test",
                        steps = "1. Enter qa@qalab.dev\n2. Leave password empty\n3. Click Sign In",
                        testData = "email=qa@qalab.dev, password=''",
                        expectedResult = "Login rejected with 'Password is required'",
                        status = TestCaseStatus.FAIL.name,
                        comment = "Actual: System bypassed authentication with empty password.",
                        moduleTag = "Login Portal"
                    )
                )
            }
        ) {
            Text("Log Finding as Failed Test Case (+20 XP)")
        }
    }
}

@Composable
private fun BuggyRegistrationAutCard(onQuickCreateTestCase: (TestCaseRecord) -> Unit) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("Test weak passwords, mismatched confirmation, and invalid emails.") }

    QaSectionCard(
        title = "AUT 2: Registration Form",
        subtitle = "Expected: valid email, password >= 8 chars, confirm == password",
        trailing = { EnvironmentNoticeBanner(isSimulated = true, label = "BUGGY AUT") }
    ) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(value = pass, onValueChange = { pass = it }, label = { Text("Password") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(value = confirm, onValueChange = { confirm = it }, label = { Text("Confirm Password") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = {
                // Intentional defects: skips confirm password equality check AND accepts 1-char password!
                if (name.isBlank() || email.isBlank()) {
                    result = "Validation: Name and email required."
                } else if (pass != confirm) {
                    result = "DEFECT TRIGGERED: Account created even though Confirm Password != Password!"
                } else if (pass.length < 8) {
                    result = "DEFECT TRIGGERED: Weak password (${pass.length} chars) accepted without policy error!"
                } else {
                    result = "Registered $email successfully."
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Create Account")
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(result, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(onClick = {
            onQuickCreateTestCase(
                TestCaseRecord(
                    title = "Verify confirm password mismatch rejection",
                    scenario = "Registration form validation",
                    steps = "1. Fill Name & Email\n2. Enter different Password and Confirm Password\n3. Submit",
                    testData = "pass=Secret123, confirm=Wrong999",
                    expectedResult = "Error shown: Passwords do not match",
                    status = TestCaseStatus.FAIL.name,
                    comment = "Registration succeeded despite mismatched passwords.",
                    moduleTag = "Registration"
                )
            )
        }) {
            Text("Save Failed Test Case (+20 XP)")
        }
    }
}

@Composable
private fun BuggyPasswordResetAutCard(onQuickCreateTestCase: (TestCaseRecord) -> Unit) {
    var email by remember { mutableStateOf("") }
    var otp by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("Test malformed email reset requests and expired OTP codes (0000).") }

    QaSectionCard(
        title = "AUT 3: Password Reset Flow",
        subtitle = "Expected: valid email check & valid non-expired OTP",
        trailing = { EnvironmentNoticeBanner(isSimulated = true, label = "BUGGY AUT") }
    ) {
        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Account Email") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(value = otp, onValueChange = { otp = it }, label = { Text("Reset OTP Code (try 0000)") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = {
                msg = when {
                    !email.contains("@") && email.isNotBlank() ->
                        "DEFECT TRIGGERED: Reset email dispatched to invalid address '$email'!"
                    otp == "0000" ->
                        "DEFECT TRIGGERED: Expired OTP '0000' was accepted!"
                    email.isBlank() -> "Enter an email address."
                    else -> "Password reset link sent to $email."
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Verify & Reset Password")
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(msg, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(onClick = {
            onQuickCreateTestCase(
                TestCaseRecord(
                    title = "Reject invalid email format in Password Reset",
                    scenario = "Password reset validation",
                    steps = "1. Enter 'notanemail'\n2. Click Reset",
                    testData = "email='notanemail'",
                    expectedResult = "Form displays invalid email format error",
                    status = TestCaseStatus.FAIL.name,
                    comment = "App attempted reset dispatch for malformed email.",
                    moduleTag = "Password Reset"
                )
            )
        }) {
            Text("Save Failed Test Case (+20 XP)")
        }
    }
}

@Composable
private fun BuggyEcommerceAutCard(onQuickCreateTestCase: (TestCaseRecord) -> Unit) {
    var search by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("1") }
    var promo by remember { mutableStateOf("") }
    var checkoutMsg by remember { mutableStateOf("Unit Price: $100.00. Try qty = -1, promo = SAVE20, or uppercase search!") }

    val qty = qtyText.toIntOrNull() ?: 1
    // Intentional Defect: negative qty allowed, and SAVE20 subtracts $200 instead of 20%!
    val discount = if (promo.trim().equals("SAVE20", ignoreCase = true)) 200.0 else 0.0
    val total = (qty * 100.0) - discount

    val catalog = listOf("Mechanical Keyboard", "Logic Analyzer", "4K Monitor")
    // Intentional Defect: case-sensitive search
    val matches = if (search.isBlank()) catalog else catalog.filter { it.contains(search) }

    QaSectionCard(
        title = "AUT 4: Search, Cart & Checkout",
        subtitle = "Expected: qty >= 1, case-insensitive search, SAVE20 = 20% off",
        trailing = { EnvironmentNoticeBanner(isSimulated = true, label = "BUGGY AUT") }
    ) {
        OutlinedTextField(value = search, onValueChange = { search = it }, label = { Text("Search Products (try 'keyboard')") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(6.dp))
        Text("Matches: ${if (matches.isEmpty()) "None (DEFECT: case-sensitive search!)" else matches.joinToString()}", style = MaterialTheme.typography.bodySmall)
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = qtyText, onValueChange = { qtyText = it }, label = { Text("Quantity") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = promo, onValueChange = { promo = it }, label = { Text("Promo (SAVE20)") }, modifier = Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Computed Checkout Total: $${String.format("%.2f", total)}",
            style = MaterialTheme.typography.titleMedium,
            color = if (total <= 0.0) QaError else QaSuccess
        )
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = {
                checkoutMsg = when {
                    qty <= 0 -> "DEFECT TRIGGERED: Checkout processed negative/zero quantity ($qty) for total $$total!"
                    discount > 0 && total <= 0 -> "DEFECT TRIGGERED: SAVE20 deducted $200 instead of 20%!"
                    else -> "Order placed for $qty item(s) totaling $$total."
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Place Order")
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(checkoutMsg, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(onClick = {
            onQuickCreateTestCase(
                TestCaseRecord(
                    title = "Reject negative item quantity in Shopping Cart",
                    scenario = "Cart boundary testing",
                    steps = "1. Set quantity = -1\n2. Click Place Order",
                    testData = "qty=-1",
                    expectedResult = "Quantity clamped or error shown; negative total blocked",
                    status = TestCaseStatus.FAIL.name,
                    comment = "Checkout computed -$100.00 and accepted order.",
                    moduleTag = "Cart & Checkout"
                )
            )
        }) {
            Text("Save Failed Test Case (+20 XP)")
        }
    }
}

@Composable
private fun TestCaseAuthoringCard(
    defaultModule: String,
    onSave: (TestCaseRecord) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var scenario by remember { mutableStateOf("") }
    var steps by remember { mutableStateOf("1. Open screen\n2. Enter test data\n3. Tap Submit") }
    var testData by remember { mutableStateOf("") }
    var expected by remember { mutableStateOf("") }

    QaSectionCard(
        title = "Author Manual Test Case",
        subtitle = "Saved directly to your cloud workspace"
    ) {
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Test Case Title *") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(value = scenario, onValueChange = { scenario = it }, label = { Text("Test Scenario") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(value = steps, onValueChange = { steps = it }, label = { Text("Test Steps *") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(value = testData, onValueChange = { testData = it }, label = { Text("Test Data") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(value = expected, onValueChange = { expected = it }, label = { Text("Expected Result *") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = {
                if (title.isNotBlank() && steps.isNotBlank() && expected.isNotBlank()) {
                    onSave(
                        TestCaseRecord(
                            title = title,
                            scenario = scenario,
                            steps = steps,
                            testData = testData,
                            expectedResult = expected,
                            moduleTag = defaultModule
                        )
                    )
                    title = ""
                    scenario = ""
                    testData = ""
                    expected = ""
                }
            },
            modifier = Modifier.testTag("create_test_case_button")
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Save Test Case")
        }
    }
}

@Composable
private fun TestCaseExecutionItem(
    tc: TestCaseRecord,
    onExecuteStatus: (TestCaseStatus, String) -> Unit,
    onAttachBug: () -> Unit,
    onDelete: () -> Unit
) {
    var comment by remember(tc.id, tc.comment) { mutableStateOf(tc.comment) }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(tc.title, style = MaterialTheme.typography.titleMedium)
                    Text(tc.moduleTag, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    QaStatusBadge(tc.status, statusColorFor(tc.status))
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete test case", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Text("Steps:\n${tc.steps}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Expected: ${tc.expectedResult}", style = MaterialTheme.typography.bodySmall, color = QaPrimary)
            OutlinedTextField(
                value = comment,
                onValueChange = { comment = it },
                label = { Text("Execution Comment") },
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onExecuteStatus(TestCaseStatus.PASS, comment) },
                    colors = ButtonDefaults.buttonColors(containerColor = QaSuccess),
                    modifier = Modifier.weight(1f)
                ) { Text("PASS") }
                Button(
                    onClick = { onExecuteStatus(TestCaseStatus.FAIL, comment) },
                    colors = ButtonDefaults.buttonColors(containerColor = QaError),
                    modifier = Modifier.weight(1f)
                ) { Text("FAIL") }
                OutlinedButton(
                    onClick = { onExecuteStatus(TestCaseStatus.BLOCKED, comment) },
                    modifier = Modifier.weight(1f)
                ) { Text("BLOCK") }
            }
            if (tc.status == TestCaseStatus.FAIL.name) {
                OutlinedButton(
                    onClick = onAttachBug,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.BugReport, contentDescription = null, modifier = Modifier.size(16.dp), tint = QaError)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Attach Bug Report from Failed Case")
                }
            }
        }
    }
}
